package com.mekan360.app.data.repository

import com.mekan360.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class FavoriteRow(
    @SerialName("user_id")
    val userId: String,
    @SerialName("listing_id")
    val listingId: String
)

class FavoriteRepository {

    private val client = SupabaseClientProvider.client

    // 1. Giriş yapan kullanıcının tüm favori ilan ID'lerini getir
    suspend fun getMyFavoriteIds(): Result<Set<String>> = runCatching {
        val userId = client.auth.currentUserOrNull()?.id ?: return@runCatching emptySet()

        client.from("favorites")
            .select {
                filter {
                    eq("user_id", userId)
                }
            }
            .decodeList<FavoriteRow>()
            .map { it.listingId }
            .toSet()
    }

    // 2. İlan favorideyse çıkar (false döner), değilse ekle (true döner)
    suspend fun toggleFavorite(listingId: String): Result<Boolean> = runCatching {
        val userId = client.auth.currentUserOrNull()?.id
            ?: error("Favori eklemek için giriş yapmalısınız")

        val existing = client.from("favorites")
            .select {
                filter {
                    eq("user_id", userId)
                    eq("listing_id", listingId)
                }
            }
            .decodeSingleOrNull<FavoriteRow>()

        if (existing != null) {
            client.from("favorites").delete {
                filter {
                    eq("user_id", userId)
                    eq("listing_id", listingId)
                }
            }
            false
        } else {
            client.from("favorites").insert(
                FavoriteRow(userId = userId, listingId = listingId)
            )
            true
        }
    }
}