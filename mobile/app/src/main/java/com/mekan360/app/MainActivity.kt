package com.mekan360.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.mekan360.app.data.model.Profile
import com.mekan360.app.ui.auth.AuthViewModel
import com.mekan360.app.ui.auth.LoginScreen
import com.mekan360.app.ui.theme.Mekan360Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]

        setContent {
            Mekan360Theme {
                val uiState by authViewModel.uiState.collectAsState()
                var showRegisterDialog by remember { mutableStateOf(false) }
                var showForgotPasswordDialog by remember { mutableStateOf(false) }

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
                        TempHomeScreen(
                            profile = uiState.currentProfile,
                            isGuest = uiState.isGuest,
                            onSignOut = { authViewModel.signOut() }
                        )
                    }

                    else -> {
                        LoginScreen(
                            isLoading = uiState.isLoading,
                            serverError = uiState.errorMessage,
                            infoMessage = uiState.infoMessage,
                            onLoginClick = { email, password, role ->
                                authViewModel.signIn(email, password, role)
                            },
                            onClearMessages = { authViewModel.clearMessages() },
                            onGuestContinue = { authViewModel.continueAsGuest() },
                            onNavigateToRegister = {
                                authViewModel.clearMessages()
                                showRegisterDialog = true
                            },
                            onForgotPasswordClick = {
                                authViewModel.clearMessages()
                                showForgotPasswordDialog = true
                            }
                        )

                        if (showRegisterDialog) {
                            QuickRegisterDialog(
                                isLoading = uiState.isLoading,
                                onDismiss = { showRegisterDialog = false },
                                onRegister = { fullName, email, phone, password ->
                                    authViewModel.signUp(
                                        email = email,
                                        password = password,
                                        fullName = fullName,
                                        phone = phone,
                                        onSuccess = { showRegisterDialog = false }
                                    )
                                }
                            )
                        }

                        if (showForgotPasswordDialog) {
                            ForgotPasswordDialog(
                                isLoading = uiState.isLoading,
                                onDismiss = { showForgotPasswordDialog = false },
                                onSend = { email ->
                                    authViewModel.resetPassword(
                                        email = email,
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
private fun TempHomeScreen(
    profile: Profile?,
    isGuest: Boolean,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isGuest) "Misafir Girişi Başarılı" else "Giriş Başarılı!",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (profile != null) {
            Text(text = "Ad Soyad: ${profile.fullName}")
            Text(text = "Rol (DB): ${profile.role.name}")
            if (!profile.phone.isNullOrBlank()) {
                Text(text = "Telefon: ${profile.phone}")
            }
        } else {
            Text(text = "Üye olmadan ilanlara göz atma modu aktif.")
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = onSignOut) {
            Text(text = if (isGuest) "Giriş Ekranına Dön" else "Çıkış Yap")
        }
    }
}

@Composable
private fun QuickRegisterDialog(
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onRegister: (fullName: String, email: String, phone: String?, password: String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Hızlı Kayıt (Test)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; localError = null },
                    label = { Text("Ad Soyad") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; localError = null },
                    label = { Text("E-posta") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Telefon (Opsiyonel)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; localError = null },
                    label = { Text("Şifre (en az 6 karakter)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                if (localError != null) {
                    Text(text = localError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading,
                onClick = {
                    when {
                        fullName.isBlank() -> localError = "Ad soyad gerekli."
                        email.isBlank() || !email.contains("@") -> localError = "Geçerli e-posta girin."
                        password.length < 6 -> localError = "Şifre en az 6 karakter olmalı."
                        else -> onRegister(fullName, email, phone, password)
                    }
                }
            ) {
                Text(if (isLoading) "Kaydediliyor..." else "Kayıt Ol")
            }
        },
        dismissButton = {
            TextButton(enabled = !isLoading, onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
private fun ForgotPasswordDialog(
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSend: (email: String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Şifre Sıfırlama") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kayıtlı e-posta adresinizi girin, sıfırlama bağlantısı gönderelim.",
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; localError = null },
                    label = { Text("E-posta") },
                    singleLine = true
                )
                if (localError != null) {
                    Text(text = localError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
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
                        onSend(email.trim())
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