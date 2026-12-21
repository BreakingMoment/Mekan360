package com.mekan360.app.ui.auth

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mekan360.app.data.model.UserRole as DbUserRole
import com.mekan360.app.data.repository.AuthRepository
import com.mekan360.app.model.UserRole as UiUserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = AuthRepository()
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        AuthUiState(
            rememberMe = prefs.getBoolean(KEY_REMEMBER_ME, true),
            savedEmail = prefs.getString(KEY_SAVED_EMAIL, "").orEmpty(),
            savedRole = readSavedRole()
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        checkExistingSession()
    }

    private fun readSavedRole(): UiUserRole {
        val raw = prefs.getString(KEY_SAVED_ROLE, UiUserRole.USER.name)
        return runCatching { UiUserRole.valueOf(raw ?: UiUserRole.USER.name) }
            .getOrDefault(UiUserRole.USER)
    }

    private fun checkExistingSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingSession = true) }

            val keepSession = prefs.getBoolean(KEY_REMEMBER_ME, true)
            if (!keepSession) {
                authRepository.clearStoredSession()
                _uiState.update { it.copy(isCheckingSession = false, currentProfile = null) }
                return@launch
            }

            authRepository.restoreSessionProfile()
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            isCheckingSession = false,
                            currentProfile = profile,
                            currentEmail = authRepository.getCurrentUserEmail().orEmpty()
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isCheckingSession = false) }
                }
        }
    }

    fun signIn(
        email: String,
        password: String,
        selectedRole: UiUserRole,
        rememberMe: Boolean = true
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, infoMessage = null)
            }

            val trimmedEmail = email.trim()
            authRepository.signIn(trimmedEmail, password)
                .onSuccess { profile ->
                    val isAuthorized = when (selectedRole) {
                        UiUserRole.ADMIN -> profile.role == DbUserRole.SELLER
                        UiUserRole.USER -> profile.role == DbUserRole.BUYER
                    }

                    if (!isAuthorized) {
                        authRepository.signOut()
                        val roleError = if (selectedRole == UiUserRole.ADMIN) {
                            "Bu hesap Satıcı yetkisine sahip değil."
                        } else {
                            "Satıcı hesabınızla lütfen 'Satıcı' sekmesinden giriş yapın."
                        }
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                currentProfile = null,
                                isGuest = false,
                                errorMessage = roleError
                            )
                        }
                        return@onSuccess
                    }

                    prefs.edit().apply {
                        putBoolean(KEY_REMEMBER_ME, rememberMe)
                        if (rememberMe) {
                            putString(KEY_SAVED_EMAIL, trimmedEmail)
                            putString(KEY_SAVED_ROLE, selectedRole.name)
                        } else {
                            remove(KEY_SAVED_EMAIL)
                            remove(KEY_SAVED_ROLE)
                        }
                    }.apply()

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentProfile = profile,
                            currentEmail = authRepository.getCurrentUserEmail().orEmpty(),
                            isGuest = false,
                            rememberMe = rememberMe,
                            savedEmail = if (rememberMe) trimmedEmail else "",
                            savedRole = if (rememberMe) selectedRole else UiUserRole.USER,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = mapErrorMessage(error)
                        )
                    }
                }
        }
    }

    fun signUp(
        email: String,
        password: String,
        fullName: String,
        phone: String?,
        selectedRole: UiUserRole = UiUserRole.USER,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, infoMessage = null)
            }

            val dbRole = if (selectedRole == UiUserRole.ADMIN) {
                DbUserRole.SELLER
            } else {
                DbUserRole.BUYER
            }

            authRepository.signUp(
                email = email.trim(),
                password = password,
                fullName = fullName.trim(),
                phone = phone?.trim()?.takeIf { it.isNotEmpty() },
                role = dbRole
            )
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = "Kayıt başarılı! Lütfen e-postanıza gelen doğrulama bağlantısına tıkladıktan sonra giriş yapın."
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = mapErrorMessage(error)
                        )
                    }
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.signOut()
            val remember = prefs.getBoolean(KEY_REMEMBER_ME, true)
            _uiState.update {
                AuthUiState(
                    isCheckingSession = false,
                    rememberMe = remember,
                    savedEmail = if (remember) prefs.getString(KEY_SAVED_EMAIL, "").orEmpty() else "",
                    savedRole = if (remember) readSavedRole() else UiUserRole.USER
                )
            }
        }
    }

    fun updateProfile(
        fullName: String,
        phone: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            authRepository.updateProfile(
                fullName = fullName.trim(),
                phone = phone?.trim()?.takeIf { it.isNotEmpty() }
            )
                .onSuccess { updatedProfile ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentProfile = updatedProfile,
                            errorMessage = null
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = mapErrorMessage(error)
                        )
                    }
                }
        }
    }

    fun resetPassword(email: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, infoMessage = null)
            }
            authRepository.resetPassword(email)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = "Şifre sıfırlama bağlantısı e-posta adresinize gönderildi."
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = mapErrorMessage(error)
                        )
                    }
                }
        }
    }

    fun continueAsGuest() {
        _uiState.update {
            it.copy(isGuest = true, errorMessage = null, infoMessage = null)
        }
    }

    fun showInfo(message: String) {
        _uiState.update { it.copy(infoMessage = message, errorMessage = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    private fun mapErrorMessage(error: Throwable): String {
        val raw = error.message.orEmpty()
        return when {
            raw.contains("Invalid login credentials", ignoreCase = true) ->
                "E-posta veya şifre hatalı."

            raw.contains("Email not confirmed", ignoreCase = true) ->
                "E-posta adresiniz henüz doğrulanmamış. Gelen kutunuzu kontrol edin."

            raw.contains("User already registered", ignoreCase = true) ->
                "Bu e-posta adresi zaten kayıtlı."

            raw.contains("rate limit", ignoreCase = true) ||
                    raw.contains("over_email_send_rate_limit", ignoreCase = true) ->
                "Çok fazla e-posta isteği gönderildi. Lütfen biraz bekleyip tekrar deneyin."

            raw.contains("permission denied", ignoreCase = true) ->
                "Veritabanı erişim yetkisi hatası oluştu."

            raw.contains("Unable to resolve host", ignoreCase = true) ||
                    raw.contains("timeout", ignoreCase = true) ->
                "Sunucuya ulaşılamadı. İnternet bağlantınızı kontrol edin."

            raw.contains("Profil bulunamadı", ignoreCase = true) ->
                "Kullanıcı profili veritabanında bulunamadı."

            else -> "İşlem sırasında bir hata oluştu. Lütfen tekrar deneyin."
        }
    }

    companion object {
        private const val PREFS_NAME = "mekan360_auth_prefs"
        private const val KEY_REMEMBER_ME = "remember_me"
        private const val KEY_SAVED_EMAIL = "saved_email"
        private const val KEY_SAVED_ROLE = "saved_role"
    }
}