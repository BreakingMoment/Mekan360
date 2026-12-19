package com.mekan360.app.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mekan360.app.model.UserRole
import com.mekan360.app.ui.theme.*

@Composable
fun LoginScreen(
    initialRole: UserRole = UserRole.USER,
    initialEmail: String = "",
    initialRememberMe: Boolean = true,
    isLoading: Boolean = false,
    serverError: String? = null,
    infoMessage: String? = null,
    onLoginClick: (email: String, password: String, role: UserRole, rememberMe: Boolean) -> Unit = { _, _, _, _ -> },
    onClearMessages: () -> Unit = {},
    onGuestContinue: () -> Unit = {},
    onNavigateToRegister: () -> Unit = {},
    onForgotPasswordClick: () -> Unit = {}
) {
    var selectedRole by remember(initialRole) { mutableStateOf(initialRole) }
    var email by remember(initialEmail) { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember(initialRememberMe) { mutableStateOf(initialRememberMe) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val isAdmin = selectedRole == UserRole.ADMIN
    val displayedError = validationError ?: serverError

    val inputColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = BackGroundWhite,
        unfocusedContainerColor = SurfaceMuted,
        focusedBorderColor = BrandInk,
        unfocusedBorderColor = BorderSubtle,
        cursorColor = BrandInk
    )

    Scaffold(
        containerColor = BackGroundWhite,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackGroundWhite)
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BorderSubtle)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isAdmin) {
                        Text(
                            text = "Satıcı hesapları yalnızca yetkili kişiler içindir.",
                            fontSize = 13.sp,
                            color = TextMuted
                        )
                    } else {
                        Text(
                            text = "Hesabın yok mu?",
                            fontSize = 14.sp,
                            color = TextMuted
                        )
                        Text(
                            text = " Kayıt ol",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandTerracotta,
                            modifier = Modifier.clickable(enabled = !isLoading) {
                                onNavigateToRegister()
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(28.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "Mekan",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = BrandInk
                )
                Text(
                    text = "360",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = BrandTerracotta
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            Text(
                text = if (isAdmin) "Satıcı girişi " else "Giriş yap",
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.6).sp,
                color = TextMain
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isAdmin) {
                    "Yetkili hesabınızla devam edin."
                } else {
                    "E-posta ve şifrenizle devam edin."
                },
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceMuted)
                    .padding(4.dp)
            ) {
                RoleTab(
                    title = "Kullanıcı",
                    selected = !isAdmin,
                    onClick = {
                        if (!isLoading) {
                            selectedRole = UserRole.USER
                            validationError = null
                            onClearMessages()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                RoleTab(
                    title = "Satıcı",
                    selected = isAdmin,
                    onClick = {
                        if (!isLoading) {
                            selectedRole = UserRole.ADMIN
                            validationError = null
                            onClearMessages()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // E-posta
            Text(
                text = if (isAdmin) "Satıcı e-posta" else "E-posta",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextMain
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    validationError = null
                    onClearMessages()
                },
                enabled = !isLoading,
                placeholder = {
                    Text(
                        text = "E-posta adresinizi girin",
                        color = TextMuted
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(10.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(20.dp))

            // Şifre
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Şifre",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextMain
                )
                if (!isAdmin) {
                    Text(
                        text = "Şifremi Unuttum",
                        fontSize = 13.sp,
                        color = TextMuted,
                        modifier = Modifier.clickable(enabled = !isLoading) {
                            onForgotPasswordClick()
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    validationError = null
                    onClearMessages()
                },
                enabled = !isLoading,
                placeholder = {
                    Text("Şifrenizi girin", color = TextMuted)
                },
                trailingIcon = {
                    TextButton(onClick = { passwordVisible = !passwordVisible }) {
                        Text(
                            text = if (passwordVisible) "Gizle" else "Göster",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMain
                        )
                    }
                },
                singleLine = true,
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(10.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Beni hatırla / Oturumu açık tut
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !isLoading) { rememberMe = !rememberMe }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = rememberMe,
                    onCheckedChange = if (isLoading) null else { checked -> rememberMe = checked },
                    colors = CheckboxDefaults.colors(
                        checkedColor = BrandInk,
                        uncheckedColor = TextMuted,
                        checkmarkColor = Color.White
                    ),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Beni hatırla",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMain
                    )
                    Text(
                        text = "Uygulamayı tekrar açtığınızda oturumunuz açık kalır",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }

            if (displayedError != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = displayedError,
                    fontSize = 13.sp,
                    color = DangerRed
                )
            }

            if (infoMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = infoMessage,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = BrandInk
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Giriş butonu
            Button(
                onClick = {
                    when {
                        email.isBlank() || !email.contains("@") -> {
                            validationError = "Geçerli bir e-posta adresi girin."
                        }
                        password.length < 6 -> {
                            validationError = "Şifre en az 6 karakter olmalı."
                        }
                        else -> {
                            validationError = null
                            onLoginClick(email.trim(), password, selectedRole, rememberMe)
                        }
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandInk,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (isAdmin) "Satıcı girişi yap" else "Giriş yap",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!isAdmin) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onGuestContinue,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMain),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "Üye olmadan ilanlara göz at",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RoleTab(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) BackGroundWhite else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, BorderSubtle) else null,
        modifier = modifier.height(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) TextMain else TextMuted
            )
        }
    }
}

@Preview(name = "Kullanıcı Girişi", showBackground = true, showSystemUi = true)
@Composable
fun UserLoginPreview() {
    Mekan360Theme {
        LoginScreen(initialRole = UserRole.USER)
    }
}

@Preview(name = "Satıcı Girişi", showBackground = true, showSystemUi = true)
@Composable
fun AdminLoginPreview() {
    Mekan360Theme {
        LoginScreen(initialRole = UserRole.ADMIN)
    }
}