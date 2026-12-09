package com.mekan360.app.ui.auth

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mekan360.app.ui.theme.*

@Composable
fun RegisterScreen(
    onRegisterSuccess: (fullName: String, email: String, phone: String) -> Unit = { _, _, _ -> },
    onBackToLogin: () -> Unit = {}
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var termsAccepted by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
                    Text(
                        text = "Zaten hesabınız var mı? ",
                        fontSize = 14.sp,
                        color = TextMuted
                    )
                    Text(
                        text = "Giriş yap",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandTerracotta,
                        modifier = Modifier.clickable { onBackToLogin() }
                    )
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
            Spacer(modifier = Modifier.height(20.dp))

            // Üst geri dön bağlantısı
            Text(
                text = "← Giriş ekranına dön",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextMuted,
                modifier = Modifier
                    .clickable { onBackToLogin() }
                    .padding(vertical = 6.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Başlık
            Text(
                text = "Hesap oluştur",
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.6).sp,
                color = TextMain
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Ad Soyad
            Text(
                text = "Ad Soyad",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextMain
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    errorMessage = null
                },
                placeholder = { Text("Adınız ve soyadınız", color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            // E-posta
            Text(
                text = "E-posta",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextMain
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    errorMessage = null
                },
                placeholder = { Text("E-posta adresinizi girin", color = TextMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(10.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Telefon
            Text(
                text = "Telefon",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextMain
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = {
                    if (it.length <= 15) {
                        phone = it
                        errorMessage = null
                    }
                },
                placeholder = { Text("05XX XXX XX XX", color = TextMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(10.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Şifre
            Text(
                text = "Şifre",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextMain
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = null
                },
                placeholder = { Text("En az 6 karakter", color = TextMuted) },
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

            Spacer(modifier = Modifier.height(18.dp))

            // Şifre tekrar
            Text(
                text = "Şifre tekrar",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextMain
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    errorMessage = null
                },
                placeholder = { Text("Şifrenizi tekrar girin", color = TextMuted) },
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

            Spacer(modifier = Modifier.height(16.dp))

            // Üyelik koşulları onayı
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        termsAccepted = !termsAccepted
                        errorMessage = null
                    }
            ) {
                Checkbox(
                    checked = termsAccepted,
                    onCheckedChange = {
                        termsAccepted = it
                        errorMessage = null
                    },
                    colors = CheckboxDefaults.colors(
                        checkedColor = BrandInk,
                        uncheckedColor = TextMuted
                    )
                )
                Text(
                    text = "Üyelik koşullarını ve gizlilik politikasını kabul ediyorum.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = TextMuted
                )
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage!!,
                    fontSize = 13.sp,
                    color = DangerRed
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Kayıt ol butonu
            Button(
                onClick = {
                    val digitsOnly = phone.filter { it.isDigit() }
                    when {
                        fullName.trim().length < 3 -> {
                            errorMessage = "Ad soyad en az 3 karakter olmalıdır."
                        }
                        email.isBlank() || !email.contains("@") -> {
                            errorMessage = "Geçerli bir e-posta adresi girin."
                        }
                        digitsOnly.length < 10 -> {
                            errorMessage = "Geçerli bir telefon numarası girin."
                        }
                        password.length < 6 -> {
                            errorMessage = "Şifre en az 6 karakter olmalıdır."
                        }
                        password != confirmPassword -> {
                            errorMessage = "Girilen şifreler eşleşmiyor."
                        }
                        !termsAccepted -> {
                            errorMessage = "Devam etmek için üyelik koşullarını onaylayın."
                        }
                        else -> {
                            errorMessage = null
                            onRegisterSuccess(fullName.trim(), email.trim(), phone.trim())
                        }
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandInk,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Hesap oluştur",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Preview(name = "Kayıt Ol", showBackground = true, showSystemUi = true)
@Composable
fun RegisterScreenPreview() {
    Mekan360Theme {
        RegisterScreen()
    }
}