package com.mekan360.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mekan360.app.data.model.UserRole as DbUserRole
import com.mekan360.app.data.repository.AuthRepository
import com.mekan360.app.model.UserRole as UiUserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        checkExistingSession()
    }

    private fun checkExistingSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingSession = true) }
            authRepository.getCurrentProfile()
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

    fun signIn(email: String, password: String, selectedRole: UiUserRole) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, infoMessage = null)
            }

            authRepository.signIn(email.trim(), password)
                .onSuccess { profile ->
                    val isAuthorized = when (selectedRole) {
                        UiUserRole.ADMIN -> profile.role == DbUserRole.SELLER
                        UiUserRole.USER -> profile.role == DbUserRole.BUYER
                    }

                    if (!isAuthorized) {
                        authRepository.signOut()
                        val roleError = if (selectedRole == UiUserRole.ADMIN) {
                            "Bu hesap yönetici yetkisine sahip değil."
                        } else {
                            "Yönetici hesabınızla lütfen 'Yönetici' sekmesinden giriş yapın."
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

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentProfile = profile,
                            currentEmail = authRepository.getCurrentUserEmail().orEmpty(),
                            isGuest = false,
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
            _uiState.update {
                AuthUiState(isCheckingSession = false)
            }
        }
    }

    fun resetPassword(email: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, infoMessage = null)
            }
            authRepository.resetPassword(email).onSuccess {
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
}