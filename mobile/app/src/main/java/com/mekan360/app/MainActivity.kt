package com.mekan360.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.mekan360.app.data.model.UserRole as DbUserRole
import com.mekan360.app.model.UserRole as UiUserRole
import com.mekan360.app.ui.auth.AuthViewModel
import com.mekan360.app.ui.auth.LoginScreen
import com.mekan360.app.ui.auth.RegisterScreen
import com.mekan360.app.ui.home.HomeScreen
import com.mekan360.app.ui.home.HomeViewModel
import com.mekan360.app.ui.theme.Mekan360Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]
        val homeViewModel = ViewModelProvider(this)[HomeViewModel::class.java]

        setContent {
            Mekan360Theme {
                val uiState by authViewModel.uiState.collectAsState()
                val homeUiState by homeViewModel.uiState.collectAsState()
                var showRegisterScreen by remember { mutableStateOf(false) }
                var showForgotPasswordDialog by remember { mutableStateOf(false) }
                var showProfileDialog by remember { mutableStateOf(false) }

                when {
                    uiState.isCheckingSession -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    uiState.currentProfile != null || uiState.isGuest -> {
                        val uiRole = if (uiState.currentProfile?.role == DbUserRole.SELLER) {
                            UiUserRole.ADMIN
                        } else {
                            UiUserRole.USER
                        }

                        HomeScreen(
                            userRole = uiRole,
                            listings = homeUiState.listings,
                            onProfileClick = { showProfileDialog = true }
                        )

                        if (showProfileDialog) {
                            AlertDialog(
                                onDismissRequest = { showProfileDialog = false },
                                title = {
                                    Text(if (uiState.isGuest) "Misafir Modu" else "Hesap Bilgileri")
                                },
                                text = {
                                    val profile = uiState.currentProfile
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (profile != null) {
                                            Text("Ad Soyad: ${profile.fullName}")
                                            Text("Rol: ${profile.role.name}")
                                            if (!profile.phone.isNullOrBlank()) {
                                                Text("Telefon: ${profile.phone}")
                                            }
                                        } else {
                                            Text("Üye olmadan ilanlara göz atıyorsunuz.")
                                        }
                                    }
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            showProfileDialog = false
                                            authViewModel.signOut()
                                        }
                                    ) {
                                        Text(if (uiState.isGuest) "Giriş Ekranına Dön" else "Çıkış Yap")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showProfileDialog = false }) {
                                        Text("Kapat")
                                    }
                                }
                            )
                        }
                    }

                    showRegisterScreen -> {
                        BackHandler(enabled = !uiState.isLoading) {
                            authViewModel.clearMessages()
                            showRegisterScreen = false
                        }

                        RegisterScreen(
                            isLoading = uiState.isLoading,
                            serverError = uiState.errorMessage,
                            onClearMessages = { authViewModel.clearMessages() },
                            onBackToLogin = {
                                authViewModel.clearMessages()
                                showRegisterScreen = false
                            },
                            onRegisterClick = { fullName, email, phone, password ->
                                authViewModel.signUp(
                                    email = email,
                                    password = password,
                                    fullName = fullName,
                                    phone = phone,
                                    onSuccess = { showRegisterScreen = false }
                                )
                            }
                        )
                    }

                    else -> {
                        LoginScreen(
                            isLoading = uiState.isLoading,
                            serverError = if (showForgotPasswordDialog) null else uiState.errorMessage,
                            infoMessage = uiState.infoMessage,
                            onLoginClick = { email, password, role ->
                                authViewModel.signIn(email, password, role)
                            },
                            onClearMessages = { authViewModel.clearMessages() },
                            onGuestContinue = { authViewModel.continueAsGuest() },
                            onNavigateToRegister = {
                                authViewModel.clearMessages()
                                showRegisterScreen = true
                            },
                            onForgotPasswordClick = {
                                authViewModel.clearMessages()
                                showForgotPasswordDialog = true
                            }
                        )

                        if (showForgotPasswordDialog) {
                            ForgotPasswordDialog(
                                isLoading = uiState.isLoading,
                                serverError = uiState.errorMessage,
                                onClearMessages = { authViewModel.clearMessages() },
                                onDismiss = {
                                    showForgotPasswordDialog = false
                                    authViewModel.clearMessages()
                                },
                                onSendResetLink = { email ->
                                    authViewModel.resetPassword(
                                        email = email.trim(),
                                        onSuccess = { showForgotPasswordDialog = false }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    isLoading: Boolean,
    serverError: String?,
    onClearMessages: () -> Unit,
    onDismiss: () -> Unit,
    onSendResetLink: (String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val displayedError = localError ?: serverError

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Şifre Sıfırlama") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kayıtlı e-posta adresinizi girin, şifre sıfırlama bağlantısı gönderelim.",
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        localError = null
                        onClearMessages()
                    },
                    enabled = !isLoading,
                    label = { Text("E-posta") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                if (displayedError != null) {
                    Text(
                        text = displayedError,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading,
                onClick = {
                    if (email.isBlank() || !email.contains("@")) {
                        localError = "Geçerli bir e-posta adresi girin."
                    } else {
                        localError = null
                        onSendResetLink(email.trim())
                    }
                }
            ) {
                Text(if (isLoading) "Gönderiliyor..." else "Gönder")
            }
        },
        dismissButton = {
            TextButton(enabled = !isLoading, onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}