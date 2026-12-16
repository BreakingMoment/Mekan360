package com.mekan360.app.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mekan360.app.model.Listing
import com.mekan360.app.model.UserRole
import com.mekan360.app.model.sampleListings
import com.mekan360.app.ui.theme.*
import com.mekan360.app.ui.components.LocalUriImage

data class ListingDetailExtras(
    val description: String = "Ferah yaşam alanları, gün boyu doğal ışık alan cephesi ve ulaşım noktalarına yakın konumuyla öne çıkan portföy. Detaylı inceleme için 360° sanal turu başlatabilir veya doğrudan randevu talep edebilirsiniz.",
    val propertyTypeLabel: String = "Daire",
    val buildingAge: String = "4 Yaşında",
    val heatingType: String = "Kombi (Doğalgaz)",
    val balconyCount: String = "2 Balkon",
    val address: String = "Mevlana Mah. Papatya Cad. No:14",
    val statusLabel: String = "Aktif",
    val sellerName: String = "Mekan360 Yetkili Danışman",
    val sellerPhone: String = "0532 000 00 00",
    val photoTitles: List<String> = listOf("Salon", "Mutfak", "Yatak Odası", "Balkon")
)

@Composable
fun ListingDetailScreen(
    listing: Listing,
    userRole: UserRole = UserRole.USER,
    isFavorite: Boolean = false,
    extras: ListingDetailExtras = ListingDetailExtras(),
    onBackClick: () -> Unit = {},
    onFavoriteToggle: () -> Unit = {},
    onStart360TourClick: () -> Unit = {},
    onRequestAppointmentOrOfferClick: () -> Unit = {},
    onContactSellerClick: () -> Unit = {},
    onChangeStatusClick: (String) -> Unit = {},
    onDeleteListingClick: () -> Unit = {}
) {
    val isAdmin = userRole == UserRole.ADMIN
    val photoPages = extras.photoTitles.ifEmpty { listOf("Kapak Fotoğrafı") }
    val hasRealPhotos = listing.photoUris.isNotEmpty()
    val totalPageCount = if (hasRealPhotos) listing.photoUris.size else photoPages.size
    val pagerState = rememberPagerState(pageCount = { totalPageCount })

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var currentStatus by remember(extras.statusLabel) { mutableStateOf(extras.statusLabel) }

    val galleryTints = listOf(
        Color(listing.coverTintHex),
        Color(0xFFDDE3E6),
        Color(0xFFE2E6DD),
        Color(0xFFE8E1DC)
    )

    Scaffold(
        containerColor = SurfaceMuted,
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
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isAdmin) {
                        OutlinedButton(
                            onClick = { showStatusDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMain),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text(
                                text = "Durum: $currentStatus",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = { showDeleteDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DangerRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text(
                                text = "İlanı Sil",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onRequestAppointmentOrOfferClick,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BrandInk),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandInk),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text(
                                text = "Teklif / Randevu",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = onContactSellerClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandInk,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text(
                                text = "İletişime Geç",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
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
        ) {
            // 1. Kaydırılabilir Fotoğraf Galerisi + Üst Kontroller
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    if (hasRealPhotos) {
                        LocalUriImage(
                            uriString = listing.photoUris[page],
                            contentDescription = "${listing.title} fotoğraf ${page + 1}",
                            modifier = Modifier.fillMaxSize(),
                            placeholderColor = galleryTints[page % galleryTints.size]
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(galleryTints[page % galleryTints.size]),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = photoPages[page],
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = BrandInk.copy(alpha = 0.55f)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Fotoğraf alanı",
                                    fontSize = 12.sp,
                                    color = BrandInk.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
                // Üst Geri ve Favori Butonları
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BackGroundWhite.copy(alpha = 0.92f))
                            .clickable { onBackClick() }
                    ) {
                        Text(
                            text = "←",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandInk
                        )
                    }

                    if (!isAdmin) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BackGroundWhite.copy(alpha = 0.92f))
                                .clickable { onFavoriteToggle() }
                        ) {
                            Text(
                                text = if (isFavorite) "♥" else "♡",
                                fontSize = 20.sp,
                                color = if (isFavorite) BrandTerracotta else BrandInk
                            )
                        }
                    }
                }

                // Sol Alt Rozetler
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Surface(
                        color = BrandInk,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = listing.type.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    if (listing.has360Tour) {
                        Surface(
                            color = BrandTerracotta,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "360° Tur",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Sağ Alt Sayfa Göstergesi
                Surface(
                    color = BrandInk.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / $totalPageCount",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // 2. Fiyat, Başlık ve Konum Kartı
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackGroundWhite)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = listing.priceText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        color = TextMain
                    )

                    Surface(
                        color = SurfaceMuted,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text(
                            text = currentStatus,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = listing.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 23.sp,
                    color = TextMain
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${listing.district}, ${listing.city}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextMuted
                )

                if (extras.address.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = extras.address,
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BorderSubtle)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 3. 360° Sanal Tur Kartı
                if (listing.has360Tour) {
                    Surface(
                        onClick = onStart360TourClick,
                        color = BrandInk,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "360° Sanal Tur Mevcut",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Odaları panoramik olarak yerinde gezer gibi inceleyin",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Surface(
                                color = BrandTerracotta,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Başlat →",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // 4. Teknik Özellikler Kartı
                Surface(
                    color = BackGroundWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "İlan Özellikleri",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        SpecRow(
                            leftLabel = "Mülk Tipi",
                            leftValue = extras.propertyTypeLabel,
                            rightLabel = "Oda Sayısı",
                            rightValue = listing.rooms
                        )
                        SpecDivider()
                        SpecRow(
                            leftLabel = "Alan (Net/Brüt)",
                            leftValue = "${listing.areaSqm} m²",
                            rightLabel = "Bulunduğu Kat",
                            rightValue = listing.floor
                        )
                        SpecDivider()
                        SpecRow(
                            leftLabel = "Bina Yaşı",
                            leftValue = extras.buildingAge,
                            rightLabel = "Balkon",
                            rightValue = extras.balconyCount
                        )
                        SpecDivider()
                        SpecRow(
                            leftLabel = "Isıtma Tipi",
                            leftValue = extras.heatingType,
                            rightLabel = "İşlem Türü",
                            rightValue = listing.type.label
                        )
                    }
                }

                // 5. İlan Açıklaması Kartı
                Surface(
                    color = BackGroundWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Açıklama",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = extras.description,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = TextMuted
                        )
                    }
                }

                // 6. Danışman / Satıcı Kartı
                Surface(
                    color = BackGroundWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SurfaceMuted)
                        ) {
                            Text(
                                text = extras.sellerName.firstOrNull()?.uppercase() ?: "M",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandInk
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = extras.sellerName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMain
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = extras.sellerPhone,
                                fontSize = 13.sp,
                                color = TextMuted
                            )
                        }

                        Surface(
                            color = SurfaceMuted,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text(
                                text = "Yetkili",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    // Yönetici: Durum Değiştirme Diyaloğu
    if (showStatusDialog) {
        val statusOptions = listOf("Aktif", "Satıldı", "Kiralandı")
        AlertDialog(
            onDismissRequest = { showStatusDialog = false },
            containerColor = BackGroundWhite,
            title = {
                Text(
                    text = "İlan Durumunu Güncelle",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    statusOptions.forEach { option ->
                        val selected = currentStatus == option
                        Surface(
                            onClick = {
                                currentStatus = option
                                showStatusDialog = false
                                onChangeStatusClick(option)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) BrandInk else SurfaceMuted,
                            border = if (selected) null else BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = option,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selected) Color.White else TextMain,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStatusDialog = false }) {
                    Text("Kapat", color = TextMuted)
                }
            }
        )
    }

    // Yönetici: Silme Onay Diyaloğu
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = BackGroundWhite,
            title = {
                Text(
                    text = "İlanı Sil",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
            },
            text = {
                Text(
                    text = "\"${listing.title}\" ilanını kalıcı olarak silmek istediğinize emin misiniz?",
                    fontSize = 14.sp,
                    color = TextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteListingClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Evet, Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("İptal", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun SpecRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = leftLabel, fontSize = 12.sp, color = TextMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = leftValue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextMain
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = rightLabel, fontSize = 12.sp, color = TextMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = rightValue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextMain
            )
        }
    }
}

@Composable
private fun SpecDivider() {
    Spacer(modifier = Modifier.height(10.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(BorderSubtle)
    )
    Spacer(modifier = Modifier.height(10.dp))
}

@Preview(name = "İlan Detay - Kullanıcı", showBackground = true, showSystemUi = true)
@Composable
fun ListingDetailUserPreview() {
    Mekan360Theme {
        ListingDetailScreen(
            listing = sampleListings.first(),
            userRole = UserRole.USER,
            isFavorite = true
        )
    }
}

@Preview(name = "İlan Detay - Yönetici", showBackground = true, showSystemUi = true)
@Composable
fun ListingDetailAdminPreview() {
    Mekan360Theme {
        ListingDetailScreen(
            listing = sampleListings.first(),
            userRole = UserRole.ADMIN
        )
    }
}

