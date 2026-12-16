package com.mekan360.app.ui.addlisting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mekan360.app.model.Listing
import com.mekan360.app.model.ListingType
import com.mekan360.app.ui.theme.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import com.mekan360.app.ui.components.LocalUriImage

private val roomOptions = listOf("1+1", "2+1", "3+1", "4+1", "Diğer")
private val tourRoomOptions = listOf("Salon", "Mutfak", "Yatak Odası", "Banyo", "Balkon")

@Composable
fun AddListingScreen(
    onBackClick: () -> Unit = {},
    onPublishListing: (Listing) -> Unit = {}
) {
    var listingType by remember { mutableStateOf(ListingType.SALE) }
    var title by remember { mutableStateOf("") }
    var priceInput by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var selectedRoom by remember { mutableStateOf("3+1") }
    var customRoom by remember { mutableStateOf("") }
    var areaInput by remember { mutableStateOf("") }
    var floor by remember { mutableStateOf("") }
    var selectedPhotoUris by remember { mutableStateOf<List<String>>(emptyList()) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val newUris = uris.map { it.toString() }
            selectedPhotoUris = (selectedPhotoUris + newUris).distinct().take(10)
        }
    }
    var has360Tour by remember { mutableStateOf(true) }
    var selectedTourRooms by remember { mutableStateOf(setOf("Salon", "Mutfak")) }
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
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "← Geri",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMuted,
                        modifier = Modifier
                            .clickable { onBackClick() }
                            .padding(vertical = 4.dp)
                    )

                    Text(
                        text = "Yeni ilan ekle",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain
                    )

                    Surface(
                        color = SurfaceMuted,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text(
                            text = "Yönetici",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            fontSize = 13.sp,
                            color = DangerRed,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    Button(
                        onClick = {
                            val parsedPrice = priceInput.filter { it.isDigit() }.toLongOrNull()
                            val parsedArea = areaInput.filter { it.isDigit() }.toIntOrNull()
                            val finalRoom = if (selectedRoom == "Diğer") {
                                customRoom.trim()
                            } else {
                                selectedRoom
                            }

                            when {
                                title.trim().length < 5 -> {
                                    errorMessage = "İlan başlığı en az 5 karakter olmalıdır."
                                }

                                parsedPrice == null || parsedPrice <= 0L -> {
                                    errorMessage = "Geçerli bir fiyat girin."
                                }

                                city.isBlank() || district.isBlank() -> {
                                    errorMessage = "Şehir ve ilçe bilgilerini doldurun."
                                }

                                finalRoom.isBlank() -> {
                                    errorMessage = "Oda sayısını girin (örn. 6+2)."
                                }

                                parsedArea == null || parsedArea <= 0 -> {
                                    errorMessage = "Geçerli bir metrekare (m²) değeri girin."
                                }

                                floor.isBlank() -> {
                                    errorMessage = "Kat bilgisini girin."
                                }

                                has360Tour && selectedTourRooms.isEmpty() -> {
                                    errorMessage = "360° tur için en az 1 oda seçin."
                                }

                                else -> {
                                    errorMessage = null
                                    val newListing = Listing(
                                        id = System.currentTimeMillis().toString(),
                                        title = title.trim(),
                                        priceText = formatTurkishPrice(parsedPrice, listingType),
                                        priceValue = parsedPrice,
                                        type = listingType,
                                        city = city.trim(),
                                        district = district.trim(),
                                        rooms = finalRoom,
                                        areaSqm = parsedArea,
                                        floor = floor.trim(),
                                        has360Tour = has360Tour,
                                        coverTintHex = 0xFFE3E5E0,
                                        photoUris = selectedPhotoUris
                                    )
                                    onPublishListing(newListing)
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
                            text = "İlanı yayınla",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            FieldLabel("İşlem türü")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceMuted)
                    .padding(4.dp)
            ) {
                ListingType.entries.forEach { type ->
                    val isSelected = listingType == type
                    Surface(
                        onClick = { listingType = type },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) BackGroundWhite else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, BorderSubtle) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = type.label,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) TextMain else TextMuted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            FieldLabel("İlan başlığı")
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMessage = null
                },
                placeholder = { Text("Örn. Mevlana Mah. Geniş Balkonlu 3+1", color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Fiyat
            FieldLabel(if (listingType == ListingType.RENT) "Aylık kira (TL)" else "Satış fiyatı (TL)")
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = priceInput,
                onValueChange = { value ->
                    priceInput = value.filter { it.isDigit() }.take(10)
                    errorMessage = null
                },
                placeholder = {
                    Text(
                        text = if (listingType == ListingType.RENT) "Örn. 22000" else "Örn. 4650000",
                        color = TextMuted
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(10.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("Şehir")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = city,
                        onValueChange = {
                            city = it
                            errorMessage = null
                        },
                        placeholder = { Text("Kayseri", color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = inputColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("İlçe")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = district,
                        onValueChange = {
                            district = it
                            errorMessage = null
                        },
                        placeholder = { Text("Talas", color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = inputColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            FieldLabel("Oda sayısı")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                roomOptions.forEach { room ->
                    val isSelected = selectedRoom == room
                    Surface(
                        onClick = {
                            selectedRoom = room
                            errorMessage = null
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) BrandInk else SurfaceMuted,
                        border = if (isSelected) null else BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text(
                            text = room,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextMain,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            if (selectedRoom == "Diğer") {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = customRoom,
                    onValueChange = {
                        customRoom = it
                        errorMessage = null
                    },
                    placeholder = { Text("Örn. 6+2, 7+1", color = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = inputColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(18.dp))// Metrekare ve Kat yan yana
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("Alan (m²)")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = areaInput,
                        onValueChange = { value ->
                            areaInput = value.filter { it.isDigit() }.take(5)
                            errorMessage = null
                        },
                        placeholder = { Text("145", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(10.dp),
                        colors = inputColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("Bulunduğu kat")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = floor,
                        onValueChange = {
                            floor = it
                            errorMessage = null
                        },
                        placeholder = { Text("4. Kat", color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = inputColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            FieldLabel("İlan fotoğrafları")
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
            color = SurfaceMuted,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth()
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (selectedPhotoUris.isEmpty()) {
                            "+ Galeriden fotoğraf seç"
                        } else {
                            "${selectedPhotoUris.size} fotoğraf seçildi (Daha fazla ekle)"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMain
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "En fazla 10 fotoğraf eklenebilir",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }

                if (selectedPhotoUris.isNotEmpty()) {
                    Text(
                        text = "Temizle",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = BrandTerracotta,
                        modifier = Modifier.clickable { selectedPhotoUris = emptyList() }
                    )
                }
            }
        }

            if (selectedPhotoUris.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(selectedPhotoUris) { index, uri ->
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            LocalUriImage(
                                uriString = uri,
                                contentDescription = "Seçilen fotoğraf ${index + 1}",
                                modifier = Modifier.fillMaxSize()
                            )

                            if (index == 0) {
                                Surface(
                                    color = BrandInk.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(5.dp)
                                ) {
                                    Text(
                                        text = "Kapak",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(BrandInk.copy(alpha = 0.78f))
                                    .clickable {
                                        selectedPhotoUris = selectedPhotoUris.filterNot { it == uri }
                                    }
                            ) {
                                Text(
                                    text = "×",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 360° Sanal Tur bölümü
            Surface(
                color = SurfaceMuted,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "360° Sanal Tur",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMain
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "İlan için panoramik oda gezintisi ekle",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }

                        Switch(
                            checked = has360Tour,
                            onCheckedChange = {
                                has360Tour = it
                                errorMessage = null
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = BrandTerracotta
                            )
                        )
                    }

                    if (has360Tour) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "360° görsel eklenecek odalar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tourRoomOptions.forEach { room ->
                                val selected = room in selectedTourRooms
                                Surface(
                                    onClick = {
                                        selectedTourRooms = if (selected) {
                                            selectedTourRooms - room
                                        } else {
                                            selectedTourRooms + room
                                        }
                                        errorMessage = null
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) BrandInk else BackGroundWhite,
                                    border = if (selected) null else BorderStroke(
                                        1.dp,
                                        BorderSubtle
                                    )
                                ) {
                                    Text(
                                        text = room,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selected) Color.White else TextMain,
                                        modifier = Modifier.padding(
                                            horizontal = 12.dp,
                                            vertical = 7.dp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = TextMain
    )
}

private fun formatTurkishPrice(amount: Long, type: ListingType): String {
    val digits = amount.toString()
    val formatted = buildString {
        for (i in digits.indices) {
            append(digits[i])
            val remaining = digits.length - 1 - i
            if (remaining > 0 && remaining % 3 == 0) {
                append('.')
            }
        }
    }
    return if (type == ListingType.RENT) "$formatted TL / ay" else "$formatted TL"
}

@Preview(name = "İlan Ekle", showBackground = true, showSystemUi = true)
@Composable
fun AddListingScreenPreview() {
    Mekan360Theme {
        AddListingScreen()
    }
}