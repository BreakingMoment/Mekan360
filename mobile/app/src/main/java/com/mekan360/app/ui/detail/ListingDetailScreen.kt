package com.mekan360.app.ui.detail

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mekan360.app.model.Listing
import com.mekan360.app.model.UserRole
import com.mekan360.app.model.sampleListings
import com.mekan360.app.ui.components.LocalUriImage
import com.mekan360.app.ui.theme.*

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
    currentUserId: String? = null,
    isGuest: Boolean = false,
    isFavorite: Boolean = false,
    extras: ListingDetailExtras = ListingDetailExtras(),
    onBackClick: () -> Unit = {},
    onFavoriteToggle: () -> Unit = {},
    onStart360TourClick: () -> Unit = {},
    onRequestAppointmentOrOfferClick: () -> Unit = {},
    onContactSellerClick: () -> Unit = {},
    onRequireLoginClick: () -> Unit = {},
    onEditListingClick: () -> Unit = {},
    onChangeStatusClick: (String) -> Unit = {},
    onDeleteListingClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isAdmin = userRole == UserRole.ADMIN
    val isOwner = isAdmin && !currentUserId.isNullOrBlank() && listing.sellerId == currentUserId
    val displaySellerName = listing.sellerName.ifBlank { extras.sellerName }
    val displaySellerPhone = extras.sellerPhone
    val displayDescription = listing.description.ifBlank { extras.description }
    val displayPropertyType = listing.propertyTypeLabel.ifBlank { "Daire" }
    val displayBuildingAge = listing.buildingAge?.let {
        if (it == 0) "Sıfır (0)" else "$it Yaşında"
    } ?: "Belirtilmedi"
    val displayBalcony = listing.balconyCount?.let {
        if (it == 0) "Yok" else "$it Balkon"
    } ?: "Belirtilmedi"
    val displayHeating = listing.heatingType.ifBlank { "Belirtilmedi" }

    val photoPages = extras.photoTitles.ifEmpty { listOf("Kapak Fotoğrafı") }
    val hasRealPhotos = listing.photoUris.isNotEmpty()
    val totalPageCount = if (hasRealPhotos) listing.photoUris.size else photoPages.size
    val pagerState = rememberPagerState(pageCount = { totalPageCount })

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showContactInfoDialog by remember { mutableStateOf(false) }
    var showGuestLoginDialog by remember { mutableStateOf(false) }
    var showTourSoonDialog by remember { mutableStateOf(false) }
    var showFullScreenGallery by remember { mutableStateOf(false) }
    var pendingArchiveStatus by remember { mutableStateOf<String?>(null) }
    val initialStatus = listing.statusLabel.ifBlank { extras.statusLabel }
    var currentStatus by remember(listing.id, initialStatus) { mutableStateOf(initialStatus) }
    val isArchived = currentStatus == "Satıldı" || currentStatus == "Kiralandı"

    val galleryTints = listOf(
        Color(listing.coverTintHex),
        Color(0xFFDDE3E6),
        Color(0xFFE2E6DD),
        Color(0xFFE8E1DC)
    )

    val detailLocationText = listOf(listing.neighborhood, listing.district, listing.city)
        .filter { it.isNotBlank() }
        .joinToString(", ")

    val mapQuery = listOf(listing.address, listing.neighborhood, listing.district, listing.city)
        .filter { it.isNotBlank() }
        .joinToString(", ")

    val shareListing = {
        val shareText = buildString {
            appendLine(listing.title)
            appendLine("Fiyat: ${listing.priceText}")
            if (detailLocationText.isNotBlank()) {
                appendLine("Konum: $detailLocationText")
            }
            appendLine("Özellikler: ${listing.rooms} · ${listing.areaSqm} m² · ${listing.floor}")
            append("Mekan360 üzerinden paylaşıldı.")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, listing.title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "İlanı Paylaş"))
        }
    }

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
                    if (isOwner) {
                        if (!isArchived) {
                            Button(
                                onClick = onEditListingClick,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandInk,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Text(
                                    text = "Düzenle",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            OutlinedButton(
                                onClick = { showStatusDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMain),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Text(
                                    text = currentStatus,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Button(
                            onClick = { showDeleteDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DangerRed,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text(
                                text = if (isArchived) "Arşivden Kalıcı Sil" else "Sil",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (isAdmin) {
                        Surface(
                            color = SurfaceMuted,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Bu ilan $displaySellerName tarafından yayınlanmıştır.",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showContactInfoDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BrandInk),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandInk),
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

                        Button(
                            onClick = {
                                if (isGuest) {
                                    showGuestLoginDialog = true
                                } else {
                                    onRequestAppointmentOrOfferClick()
                                }
                            },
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
                                text = "Randevu Al",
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
                    .clickable(enabled = hasRealPhotos) { showFullScreenGallery = true }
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

                // Üst Geri, Paylaş ve Favori Butonları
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

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BackGroundWhite.copy(alpha = 0.92f))
                                .clickable { shareListing() }
                        ) {
                            Text(
                                text = "↗",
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
                                    .clickable {
                                        if (isGuest) {
                                            showGuestLoginDialog = true
                                        } else {
                                            onFavoriteToggle()
                                        }
                                    }
                            ) {
                                Text(
                                    text = if (isFavorite) "♥" else "♡",
                                    fontSize = 20.sp,
                                    color = if (isFavorite) BrandTerracotta else BrandInk
                                )
                            }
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
                    text = detailLocationText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextMuted
                )

                if (listing.address.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = listing.address,
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                }

                if (mapQuery.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        onClick = {
                            val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(mapQuery)}")
                            val intent = Intent(Intent.ACTION_VIEW, geoUri)
                            runCatching { context.startActivity(intent) }
                        },
                        color = SurfaceMuted,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text(
                            text = "Haritada Gör →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandInk,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 3. 360° Sanal Tur Kartı
                if (listing.has360Tour) {
                    Surface(
                        onClick = {
                            onStart360TourClick()
                            showTourSoonDialog = true
                        },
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
                            leftValue = displayPropertyType,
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
                            leftValue = displayBuildingAge,
                            rightLabel = "Balkon",
                            rightValue = displayBalcony
                        )
                        SpecDivider()
                        SpecRow(
                            leftLabel = "Isıtma Tipi",
                            leftValue = displayHeating,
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
                            text = displayDescription,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = TextMuted
                        )
                    }
                }

                // 6. İlan Sahibi Kartı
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
                                text = displaySellerName.firstOrNull()?.uppercase() ?: "M",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandInk
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displaySellerName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMain
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "İlan sahibi · Ara, WhatsApp veya randevu al",
                                fontSize = 12.sp,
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

    // Tam Ekran Fotoğraf Galerisi
    if (showFullScreenGallery && hasRealPhotos) {
        val fullPagerState = rememberPagerState(
            initialPage = pagerState.currentPage,
            pageCount = { listing.photoUris.size }
        )
        Dialog(
            onDismissRequest = { showFullScreenGallery = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                HorizontalPager(
                    state = fullPagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        LocalUriImage(
                            uriString = listing.photoUris[page],
                            contentDescription = "${listing.title} tam ekran ${page + 1}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.75f),
                            placeholderColor = Color.DarkGray
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${fullPagerState.currentPage + 1} / ${listing.photoUris.size}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Surface(
                        onClick = { showFullScreenGallery = false },
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Kapat",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    // 360° Tur Yakında Bilgilendirmesi
    if (showTourSoonDialog) {
        AlertDialog(
            onDismissRequest = { showTourSoonDialog = false },
            containerColor = BackGroundWhite,
            title = {
                Text(
                    text = "360° Sanal Tur",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
            },
            text = {
                Text(
                    text = "360° sanal tur görüntüleyici yakında aktif edilecektir. Bu sırada ilan fotoğraflarını inceleyebilir veya randevu talep edebilirsiniz.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = TextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = { showTourSoonDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandInk,
                        contentColor = Color.White
                    )
                ) {
                    Text("Tamam")
                }
            }
        )
    }

    // Misafir Kullanıcı Giriş Uyarısı
    if (showGuestLoginDialog) {
        AlertDialog(
            onDismissRequest = { showGuestLoginDialog = false },
            containerColor = BackGroundWhite,
            title = {
                Text(
                    text = "Giriş Yapmanız Gerekiyor",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
            },
            text = {
                Text(
                    text = "İlanı favorilere eklemek veya randevu talep etmek için hesabınıza giriş yapmalısınız.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = TextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGuestLoginDialog = false
                        onRequireLoginClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandInk,
                        contentColor = Color.White
                    )
                ) {
                    Text("Giriş Yap")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGuestLoginDialog = false }) {
                    Text("Vazgeç", color = TextMuted)
                }
            }
        )
    }

    // Yönetici: Durum Değiştirme Diyaloğu (Sadece aktif ilanlarda)
    if (showStatusDialog && !isArchived) {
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
                                showStatusDialog = false
                                if (option == "Satıldı" || option == "Kiralandı") {
                                    pendingArchiveStatus = option
                                } else if (option != currentStatus) {
                                    currentStatus = option
                                    onChangeStatusClick(option)
                                }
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

    // Yönetici: Satıldı / Kiralandı Geri Dönüşsüz Onay Diyaloğu
    val archiveTarget = pendingArchiveStatus
    if (archiveTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingArchiveStatus = null },
            containerColor = BackGroundWhite,
            title = {
                Text(
                    text = "İlanı \"$archiveTarget\" Yap?",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
            },
            text = {
                Text(
                    text = "Bu işlem geri alınamaz. İlan aktif ilanlar listesinden kaldırılacak ve salt-okunur olarak \"Geçmiş İlanlarım\" arşivine taşınacaktır. Devam etmek istiyor musunuz?",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = TextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        currentStatus = archiveTarget
                        pendingArchiveStatus = null
                        onChangeStatusClick(archiveTarget)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandTerracotta,
                        contentColor = Color.White
                    )
                ) {
                    Text("Evet, $archiveTarget Yap")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingArchiveStatus = null }) {
                    Text("Vazgeç", color = TextMuted)
                }
            }
        )
    }

    // Yönetici: Silme Onay Diyaloğu
    if (showDeleteDialog && isOwner) {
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

    // Kullanıcı: İletişim Seçenekleri (Ara / WhatsApp / Randevu)
    if (showContactInfoDialog) {
        val cleanDigits = displaySellerPhone.filter { it.isDigit() }
        val whatsappPhone = when {
            cleanDigits.startsWith("90") -> cleanDigits
            cleanDigits.startsWith("0") -> "9$cleanDigits"
            else -> "90$cleanDigits"
        }

        AlertDialog(
            onDismissRequest = { showContactInfoDialog = false },
            containerColor = BackGroundWhite,
            title = {
                Text(
                    text = displaySellerName,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "İlan sahibiyle doğrudan iletişime geçebilir veya randevu talebi oluşturabilirsiniz.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = TextMuted
                    )

                    if (cleanDigits.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                showContactInfoDialog = false
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanDigits"))
                                runCatching { context.startActivity(dialIntent) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMain),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(
                                text = "Telefonla Ara ($displaySellerPhone)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = {
                                showContactInfoDialog = false
                                val msg = "Merhaba, Mekan360'taki \"${listing.title}\" ilanınız için yazıyorum."
                                val waUri = Uri.parse("https://wa.me/$whatsappPhone?text=${Uri.encode(msg)}")
                                val waIntent = Intent(Intent.ACTION_VIEW, waUri)
                                runCatching { context.startActivity(waIntent) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF25D366),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(
                                text = "WhatsApp ile Yaz",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showContactInfoDialog = false
                        if (isGuest) {
                            showGuestLoginDialog = true
                        } else {
                            onContactSellerClick()
                            onRequestAppointmentOrOfferClick()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandInk,
                        contentColor = Color.White
                    )
                ) {
                    Text("Randevu Al")
                }
            },
            dismissButton = {
                TextButton(onClick = { showContactInfoDialog = false }) {
                    Text("Kapat", color = TextMuted)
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