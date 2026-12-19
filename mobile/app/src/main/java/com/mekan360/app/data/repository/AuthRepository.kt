package com.mekan360.app.data.repository

import com.mekan360.app.data.model.Profile
import com.mekan360.app.data.model.UserRole
import com.mekan360.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepository {

    private val client = SupabaseClientProvider.client

    // 1. Yeni kullanıcı kaydı
    suspend fun signUp(
        email: String,
        password: String,
        fullName: String,
        phone: String? = null,
        role: UserRole = UserRole.BUYER
    ): Result<Unit> = runCatching {
        val user = client.auth.signUpWith(
            provider = Email,
            redirectUrl = "https://breakingmoment.github.io/Mekan360/verified.html"
        ) {
            this.email = email
            this.password = password
            data = buildJsonObject {
                put("full_name", fullName)
                if (!phone.isNullOrBlank()) put("phone", phone)
                put("role", role.name.lowercase())
            }
        }
        if (user != null && user.identities.isNullOrEmpty()) {
            error("User already registered")
        }
    }

    // 2. E-posta ve şifre ile giriş yap, profili döndür
    suspend fun signIn(email: String, password: String): Result<Profile> = runCatching {
        client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        getCurrentProfile().getOrThrow() ?: error("Profil bulunamadı")
    }

    // 3. Çıkış yap
    suspend fun signOut(): Result<Unit> = runCatching {
        client.auth.signOut()
    }

    // 4. Aktif kullanıcının profilini veritabanından getir
    suspend fun getCurrentProfile(): Result<Profile?> = runCatching {
        val userId = client.auth.currentUserOrNull()?.id ?: return@runCatching null
        client.from("profiles")
            .select {
                filter {
                    eq("id", userId)
                }
            }
            .decodeSingleOrNull<Profile>()
    }

    // 4b. Uygulama açılışında kayıtlı oturumu geri yükle (gerekirse token yenile)
    suspend fun restoreSessionProfile(): Result<Profile?> = runCatching {
        client.auth.awaitInitialization()
        if (client.auth.currentSessionOrNull() == null) {
            return@runCatching null
        }

        val profile = getCurrentProfile().getOrNull()
        if (profile != null) {
            return@runCatching profile
        }

        runCatching { client.auth.refreshCurrentSession() }
        getCurrentProfile().getOrNull()
    }

    // 4c. "Beni hatırla" kapalıysa açılışta eski oturumu temizle
    suspend fun clearStoredSession(): Result<Unit> = runCatching {
        client.auth.awaitInitialization()
        if (client.auth.currentSessionOrNull() != null) {
            client.auth.signOut()
        }
    }

    // 5. Profil bilgilerini güncelle
    suspend fun updateProfile(fullName: String, phone: String?): Result<Profile> = runCatching {
        val userId = client.auth.currentUserOrNull()?.id ?: error("Oturum açık değil")
        client.from("profiles")
            .update({
                set("full_name", fullName)
                set("phone", phone)
            }) {
                filter {
                    eq("id", userId)
                }
                select()
            }
            .decodeSingle<Profile>()
    }

    // 6. Şifre sıfırlama bağlantısı gönder
    suspend fun resetPassword(email: String): Result<Unit> = runCatching {
        client.auth.resetPasswordForEmail(
            email = email.trim(),
            redirectUrl = "https://breakingmoment.github.io/Mekan360/reset-password.html"
        )
    }

    // 7. Aktif kullanıcının e-posta adresini döndür
    fun getCurrentUserEmail(): String? = client.auth.currentUserOrNull()?.email

    // 8. ID ile tek kullanıcı profili getir
    suspend fun getProfileById(userId: String): Result<Profile?> = runCatching {
        client.from("profiles")
            .select {
                filter {
                    eq("id", userId)
                }
            }
            .decodeSingleOrNull<Profile>()
    }

    // 8b. Birden fazla kullanıcının profilini tek sorguda getir
    suspend fun getProfilesByIds(userIds: List<String>) = runCatching {
        val uniqueIds = userIds.filter { it.isNotBlank() }.distinct()
        if (uniqueIds.isEmpty()) {
            emptyMap<String, Profile>()
        } else {
            client.from("profiles")
                .select {
                    filter {
                        isIn("id", uniqueIds)
                    }
                }
                .decodeList<Profile>()
                .associateBy { it.id }
        }
    }
}