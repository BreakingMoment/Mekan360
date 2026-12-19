package com.mekan360.app.ui.auth

import com.mekan360.app.data.model.Profile
import com.mekan360.app.model.UserRole

data class AuthUiState(
    val isLoading: Boolean = false,
    val isCheckingSession: Boolean = true,
    val currentProfile: Profile? = null,
    val currentEmail: String = "",
    val isGuest: Boolean = false,
    val rememberMe: Boolean = true,
    val savedEmail: String = "",
    val savedRole: UserRole = UserRole.USER,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)