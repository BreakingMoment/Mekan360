package com.mekan360.app.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mekan360.app.model.UserRole
import com.mekan360.app.model.AppCurrency
import com.mekan360.app.ui.theme.*


@Composable
fun ProfileScreen(
    userRole: UserRole = UserRole.USER,
    fullName: String = "",
    email: String = "",
    phone: String = "",
    totalListingCount: Int = 0,
    archivedListingCount: Int = 0,
    pendingAppointmentCount: Int = 0,
    isDarkTheme: Boolean = false,
    onDarkThemeChange: (Boolean) -> Unit = {},
    notificationsEnabled: Boolean = true,
    onNotificationsChange: (Boolean) -> Unit = {},
    selectedCurrency: AppCurrency = AppCurrency.TRY,
    onCurrencyChange: (AppCurrency) -> Unit = {},
    isUpdatingProfile: Boolean = false,
    profileError: String? = null,
    onUpdateProfile: (fullName: String, phone: String, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onClearProfileError: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onAddListingClick: () -> Unit = {},
    onMyActiveListingsClick: () -> Unit = {},
    onArchivedListingsClick: () -> Unit = {},
    onAppointmentsClick: () -> Unit = {},
    onLoginClick: () -> Unit = {},
    onRegisterClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
) {
    val isGuest = email.isBlank()
    val isAdmin = !isGuest && userRole == UserRole.ADMIN
    val displayName = when {
        fullName.isNotBlank() -> fullName
        email.isNotBlank() -> email.substringBefore("@").replaceFirstChar { it.uppercase() }
        else -> "Misafir"
    }
    val avatarLetter = displayName.firstOrNull()?.uppercase() ?: "M"
    var showEditProfileDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = SurfaceMuted,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackGroundWhite)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Profil",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMain
                    )
                    if (isAdmin) {
                        Surface(
                            color = BrandTerracotta.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Satıcı",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandTerracotta,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BorderSubtle)
                )
            }
        },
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
                        .height(56.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileNavItem(
                        label = "İlanlar",
                        selected = false,
                        onClick = onHomeClick
                    )
                    if (isAdmin) {
                        ProfileNavItem(
                            label = "+ İlan Ekle",
                            selected = false,
                            onClick = onAddListingClick
                        )
                    }
                    ProfileNavItem(
                        label = "Profil",
                        selected = true,
                        onClick = {}
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            if (isGuest) {
                Surface(
                    color = BackGroundWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Oturum açık değil",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "İlanları kaydetmek ve randevu almak için hesabınıza giriş yapın.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onLoginClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandInk,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Giriş yap",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRegisterClick,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMain),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Hesap oluştur",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            } else {
                Surface(
                    color = BackGroundWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(if (isAdmin) BrandTerracotta else BrandInk)
                        ) {
                            Text(
                                text = avatarLetter,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMain
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = email,
                                fontSize = 13.sp,
                                color = TextMuted
                            )
                        }
                        Surface(
                            onClick = {
                                onClearProfileError()
                                showEditProfileDialog = true
                            },
                            color = SurfaceMuted,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text(
                                text = "Düzenle",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                SectionHeader("Hesap bilgileri")
                Surface(
                    color = BackGroundWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ProfileInfoRow(label = "E-posta", value = email)
                        ProfileDivider()
                        ProfileInfoRow(
                            label = "Telefon",
                            value = phone.ifBlank { "Belirtilmedi" }
                        )
                        ProfileDivider()
                        ProfileInfoRow(
                            label = "Hesap türü",
                            value = if (isAdmin) "Satıcı" else "Kullanıcı"
                        )
                        if (isAdmin) {
                            ProfileDivider()
                            ProfileInfoRow(
                                label = "Yayındaki ilanlar",
                                value = "$totalListingCount ilan"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                SectionHeader("İşlemler")
                Surface(
                    color = BackGroundWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        if (isAdmin) {
                            ProfileActionRow(
                                title = "Yeni ilan ekle",
                                onClick = onAddListingClick
                            )
                            ProfileDivider()
                            ProfileActionRow(
                                title = "Aktif ilanlarım ($totalListingCount)",
                                onClick = onMyActiveListingsClick
                            )
                            ProfileDivider()
                            ProfileActionRow(
                                title = "Geçmiş ilanlarım ($archivedListingCount)",
                                onClick = onArchivedListingsClick
                            )
                            ProfileDivider()
                        }
                        ProfileActionRow(
                            title = if (isAdmin) "Randevu talepleri" else "Randevularım",
                            badgeCount = pendingAppointmentCount,
                            onClick = onAppointmentsClick
                        )
                        ProfileDivider()
                        ProfileActionRow(
                            title = "İlanlara dön",
                            onClick = onHomeClick
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Ayarlar (herkes için görünür)
            SectionHeader("Ayarlar")
            Surface(
                color = BackGroundWhite,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    ProfileSwitchRow(
                        title = "Karanlık tema",
                        subtitle = "Uygulama görünümünü koyu yap",
                        checked = isDarkTheme,
                        onCheckedChange = onDarkThemeChange
                    )
                    ProfileDivider()
                    ProfileSwitchRow(
                        title = "Bildirimler",
                        subtitle = "Yeni ilan ve randevu uyarıları",
                        checked = notificationsEnabled,
                        onCheckedChange = onNotificationsChange
                    )
                    ProfileDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val list = AppCurrency.entries
                                val next = list[(list.indexOf(selectedCurrency) + 1) % list.size]
                                onCurrencyChange(next)
                            }
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Para birimi",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMain
                        )
                        Text(
                            text = selectedCurrency.label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandTerracotta
                        )
                    }
                    ProfileDivider()
                    ProfileInfoRow(label = "Uygulama sürümü", value = "v1.0")
                }
            }

            if (!isGuest) {
                Spacer(modifier = Modifier.height(22.dp))
                OutlinedButton(
                    onClick = onLogoutClick,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "Çıkış yap",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showEditProfileDialog && !isGuest) {
        var editName by remember(fullName) { mutableStateOf(fullName) }
        var editPhone by remember(phone) { mutableStateOf(phone) }
        var localError by remember { mutableStateOf<String?>(null) }
        val displayedError = localError ?: profileError

        AlertDialog(
            onDismissRequest = {
                if (!isUpdatingProfile) {
                    onClearProfileError()
                    showEditProfileDialog = false
                }
            },
            containerColor = BackGroundWhite,
            title = {
                Text(
                    text = "Profili Düzenle",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = {
                            editName = it
                            localError = null
                            onClearProfileError()
                        },
                        enabled = !isUpdatingProfile,
                        label = { Text("Ad Soyad") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = {
                            if (it.length <= 15) {
                                editPhone = it
                                localError = null
                                onClearProfileError()
                            }
                        },
                        enabled = !isUpdatingProfile,
                        label = { Text("Telefon") },
                        placeholder = { Text("05XX XXX XX XX", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (displayedError != null) {
                        Text(
                            text = displayedError,
                            fontSize = 12.sp,
                            color = DangerRed
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isUpdatingProfile,
                    onClick = {
                        val trimmedName = editName.trim()
                        val trimmedPhone = editPhone.trim()
                        val digits = trimmedPhone.filter { it.isDigit() }
                        when {
                            trimmedName.length < 3 -> {
                                localError = "Ad soyad en az 3 karakter olmalıdır."
                            }
                            trimmedPhone.isNotBlank() && digits.length < 10 -> {
                                localError = "Geçerli bir telefon numarası girin."
                            }
                            else -> {
                                localError = null
                                onUpdateProfile(trimmedName, trimmedPhone) {
                                    showEditProfileDialog = false
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandInk,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isUpdatingProfile) "Kaydediliyor..." else "Kaydet")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isUpdatingProfile,
                    onClick = {
                        onClearProfileError()
                        showEditProfileDialog = false
                    }
                ) {
                    Text("İptal", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = TextMuted,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = TextMuted
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = TextMain
        )
    }
}

@Composable
private fun ProfileActionRow(
    title: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = TextMain
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (badgeCount > 0) {
                Surface(
                    color = BrandTerracotta,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "$badgeCount",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "›",
                fontSize = 18.sp,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun ProfileSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextMain
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = BrandTerracotta
            )
        )
    }
}

@Composable
private fun ProfileDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(BorderSubtle)
    )
}

@Composable
private fun ProfileNavItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(2.dp)
                .background(if (selected) BrandInk else Color.Transparent)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) BrandInk else TextMuted
        )
    }
}

@Preview(name = "Profil - Açık Tema", showBackground = true, showSystemUi = true)
@Composable
fun UserProfilePreview() {
    Mekan360Theme(darkTheme = false) {
        ProfileScreen(
            fullName = "Alper Demir",
            email = "alper@eposta.com",
            phone = "0532 000 00 00",
            pendingAppointmentCount = 1
        )
    }
}

@Preview(name = "Profil - Satıcı (Karanlık Tema)", showBackground = true, showSystemUi = true)
@Composable
fun AdminDarkProfilePreview() {
    Mekan360Theme(darkTheme = true) {
        ProfileScreen(
            userRole = UserRole.ADMIN,
            fullName = "Satıcı Hesabı",
            email = "yonetici@mekan360.com",
            totalListingCount = 5,
            pendingAppointmentCount = 2,
            isDarkTheme = true
        )
    }
}