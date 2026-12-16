package com.mekan360.app.ui.auth

import com.mekan360.app.data.model.Profile

data class AuthUiState(
    val isLoading: Boolean = false,
    val isCheckingSession: Boolean = true,
    val currentProfile: Profile? = null,
    val currentEmail: String = "",
    val isGuest: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)