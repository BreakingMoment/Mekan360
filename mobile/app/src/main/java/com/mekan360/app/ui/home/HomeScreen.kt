package com.mekan360.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mekan360.app.model.Listing
import com.mekan360.app.model.ListingType
import com.mekan360.app.model.UserRole
import com.mekan360.app.model.sampleListings
import com.mekan360.app.ui.theme.*
import com.mekan360.app.ui.components.LocalUriImage

private enum class HomeFilter(val label: String) {
    ALL("Tümü"),
    SALE("Satılık"),
    RENT("Kiralık"),
    TOUR_360("360° Tur")
}

@Composable
fun HomeScreen(
    userRole: UserRole = UserRole.USER,
    listings: List<Listing> = sampleListings,
    favoriteIds: Set<String>? = null,
    pendingAppointmentCount: Int = 0,
    onFavoriteToggle: ((String) -> Unit)? = null,
    onListingClick: (Listing) -> Unit = {},
    onAddListingClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(HomeFilter.ALL) }
    var sortPriceAsc by remember { mutableStateOf<Boolean?>(null) }
    var localFavoriteIds by remember { mutableStateOf(setOf<String>()) }
    val effectiveFavoriteIds = favoriteIds ?: localFavoriteIds
    var showOnlyFavorites by remember { mutableStateOf(false) }

    val isAdmin = userRole == UserRole.ADMIN

    val filteredListings = remember(
        searchQuery,
        selectedFilter,
        sortPriceAsc,
        effectiveFavoriteIds,
        showOnlyFavorites,
        listings
    ) {
        listings
            .filter { item ->
                val matchesSearch = searchQuery.isBlank() ||
                        item.title.contains(searchQuery, ignoreCase = true) ||
                        item.neighborhood.contains(searchQuery, ignoreCase = true) ||
                        item.district.contains(searchQuery, ignoreCase = true) ||
                        item.city.contains(searchQuery, ignoreCase = true)

                val matchesFilter = when (selectedFilter) {
                    HomeFilter.ALL -> true
                    HomeFilter.SALE -> item.type == ListingType.SALE
                    HomeFilter.RENT -> item.type == ListingType.RENT
                    HomeFilter.TOUR_360 -> item.has360Tour
                }

                val matchesFavorite = !showOnlyFavorites || item.id in effectiveFavoriteIds

                matchesSearch && matchesFilter && matchesFavorite
            }
            .let { list ->
                when (sortPriceAsc) {
                    true -> list.sortedBy { it.priceValue }
                    false -> list.sortedByDescending { it.priceValue }
                    null -> list
                }
            }
    }

    Scaffold(
        containerColor = SurfaceMuted,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackGroundWhite)
                    .statusBarsPadding()
            ) {
                // Üst başlık satırı
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                        if (isAdmin) {
                            Spacer(modifier = Modifier.width(8.dp))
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
                    }

                    if (isAdmin) {
                        Surface(
                            onClick = onAddListingClick,
                            color = BrandInk,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "+ İlan ekle",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "İlçe, mahalle veya ilan ara...",
                            fontSize = 14.sp,
                            color = TextMuted
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            TextButton(onClick = { searchQuery = "" }) {
                                Text(
                                    text = "Temizle",
                                    fontSize = 12.sp,
                                    color = TextMuted
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = BackGroundWhite,
                        unfocusedContainerColor = SurfaceMuted,
                        focusedBorderColor = BrandInk,
                        unfocusedBorderColor = BorderSubtle,
                        cursorColor = BrandInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeFilter.entries.forEach { filter ->
                        val isSelected = selectedFilter == filter
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) BrandInk else BackGroundWhite,
                            border = if (isSelected) null else BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text(
                                text = filter.label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) Color.White else TextMain,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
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
                    BottomNavItem(
                        label = "İlanlar",
                        selected = !showOnlyFavorites,
                        onClick = { showOnlyFavorites = false }
                    )

                    if (isAdmin) {
                        BottomNavItem(
                            label = "+ İlan Ekle",
                            selected = false,
                            onClick = onAddListingClick
                        )
                    } else {
                        BottomNavItem(
                            label = "Favoriler",
                            selected = showOnlyFavorites,
                            onClick = { showOnlyFavorites = true }
                        )
                    }

                    BottomNavItem(
                        label = "Profil",
                        selected = false,
                        badgeCount = pendingAppointmentCount,
                        onClick = onProfileClick
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filteredListings.size} ilan",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMuted
                    )
                    Text(
                        text = when (sortPriceAsc) {
                            null -> "Sırala: Varsayılan"
                            true -> "Fiyat: Artan ↑"
                            false -> "Fiyat: Azalan ↓"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMain,
                        modifier = Modifier.clickable {
                            sortPriceAsc = when (sortPriceAsc) {
                                null -> true
                                true -> false
                                false -> null
                            }
                        }
                    )
                }
            }

            if (filteredListings.isEmpty()) {
                item {
                    Surface(
                        color = BackGroundWhite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 40.dp, horizontal = 24.dp)
                        ) {
                            Text(
                                text = if (showOnlyFavorites) {
                                    "Henüz favori ilanınız yok."
                                } else {
                                    "Aramanıza uygun ilan bulunamadı."
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextMain
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (showOnlyFavorites) {
                                    "İlanlardaki kalp butonuna basarak kaydedebilirsiniz."
                                } else {
                                    "Filtreleri temizleyip tekrar deneyin."
                                },
                                fontSize = 13.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            } else {
                items(filteredListings, key = { it.id }) { listing ->
                    val isFav = listing.id in effectiveFavoriteIds
                    ListingCard(
                        listing = listing,
                        isFavorite = isFav,
                        onFavoriteToggle = {
                            if (onFavoriteToggle != null) {
                                onFavoriteToggle(listing.id)
                            } else {
                                localFavoriteIds = if (isFav) {
                                    localFavoriteIds - listing.id
                                } else {
                                    localFavoriteIds + listing.id
                                }
                            }
                        },
                        onClick = { onListingClick(listing) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ListingCard(
    listing: Listing,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = BackGroundWhite,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(Color(listing.coverTintHex))
            ) {
                if (listing.photoUris.isNotEmpty()) {
                    LocalUriImage(
                        uriString = listing.photoUris.first(),
                        contentDescription = listing.title,
                        modifier = Modifier.fillMaxSize(),
                        placeholderColor = Color(listing.coverTintHex)
                    )
                } else {
                    Text(
                        text = "Fotoğraf alanı",
                        fontSize = 12.sp,
                        color = BrandInk.copy(alpha = 0.35f),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(BackGroundWhite.copy(alpha = 0.92f))
                        .clickable { onFavoriteToggle() }
                ) {
                    Text(
                        text = if (isFavorite) "♥" else "♡",
                        fontSize = 18.sp,
                        color = if (isFavorite) BrandTerracotta else BrandInk
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = listing.priceText,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMain
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = listing.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                val locationText = listOf(listing.neighborhood, listing.district, listing.city)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")

                Text(
                    text = locationText,
                    fontSize = 13.sp,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BorderSubtle)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${listing.rooms}  ·  ${listing.areaSqm} m²  ·  ${listing.floor}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextMain
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    badgeCount: Int = 0,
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) BrandInk else TextMuted
            )
            if (badgeCount > 0) {
                Surface(
                    color = BrandTerracotta,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "$badgeCount",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Preview(name = "Ana Sayfa - Kullanıcı", showBackground = true, showSystemUi = true)
@Composable
fun HomeUserPreview() {
    Mekan360Theme {
        HomeScreen(userRole = UserRole.USER, pendingAppointmentCount = 2)
    }
}

@Preview(name = "Ana Sayfa - Yönetici", showBackground = true, showSystemUi = true)
@Composable
fun HomeAdminPreview() {
    Mekan360Theme {
        HomeScreen(userRole = UserRole.ADMIN, pendingAppointmentCount = 1)
    }
}