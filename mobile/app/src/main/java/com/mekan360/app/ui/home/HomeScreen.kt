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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mekan360.app.model.Listing
import com.mekan360.app.model.AppCurrency
import com.mekan360.app.model.formatListingPrice
import com.mekan360.app.model.ListingType
import com.mekan360.app.model.UserRole
import com.mekan360.app.model.sampleListings
import com.mekan360.app.ui.components.LocalUriImage
import com.mekan360.app.ui.theme.*
import kotlinx.coroutines.launch

private enum class HomeFilter(val label: String) {
    ALL("Tümü"),
    SALE("Satılık"),
    RENT("Kiralık"),
    TOUR_360("360° Tur")
}

private val ALL_ROOM_OPTIONS = listOf(
    "Stüdyo (1+0)", "Suit", "Ofis", "Dükkan / Mağaza",
    "1+1", "1.5+1", "2+0", "2+1", "2.5+1", "2+2",
    "3+0", "3+1", "3.5+1", "3+2",
    "4+0", "4+1", "4.5+1", "4+2",
    "5+1", "5+2", "6+1", "6+2",
    "7+1", "7+2", "8+1", "8+2",
    "9+1", "10+ ve Üzeri"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userRole: UserRole = UserRole.USER,
    listings: List<Listing> = sampleListings,
    favoriteIds: Set<String>? = null,
    isGuest: Boolean = false,
    pendingAppointmentCount: Int = 0,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    currency: AppCurrency = AppCurrency.TRY,
    onRefresh: () -> Unit = {},
    onFavoriteToggle: ((String) -> Unit)? = null,
    onRequireLoginClick: () -> Unit = {},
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
    var showGuestLoginDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Detaylı filtre state'leri
    var showFilterSheet by remember { mutableStateOf(false) }
    var minPriceText by remember { mutableStateOf("") }
    var maxPriceText by remember { mutableStateOf("") }
    var selectedRoom by remember { mutableStateOf<String?>(null) }
    var selectedCity by remember { mutableStateOf<String?>(null) }
    var selectedDistrict by remember { mutableStateOf<String?>(null) }

    val availableRooms = remember(listings) {
        (ALL_ROOM_OPTIONS + listings.map { it.rooms.trim() }.filter { it.isNotBlank() }).distinct()
    }
    val availableCities = remember(listings) {
        (TURKEY_CITIES + listings.map { it.city.trim() }.filter { it.isNotBlank() }).distinct()
    }
    val districtsByCity = remember(listings) {
        val fromListings = listings
            .filter { it.city.isNotBlank() && it.district.isNotBlank() }
            .groupBy { it.city.normalizeTr() }
            .mapValues { (_, list) -> list.map { it.district.trim() } }

        val allKeys = TURKEY_DISTRICTS_NORMALIZED.keys + fromListings.keys
        allKeys.associateWith { key ->
            (TURKEY_DISTRICTS_NORMALIZED[key].orEmpty() + fromListings[key].orEmpty())
                .distinct()
        }
    }

    val activeDetailFilterCount = listOf(
        minPriceText.isNotBlank(),
        maxPriceText.isNotBlank(),
        selectedRoom != null,
        selectedCity != null,
        selectedDistrict != null
    ).count { it }

    val isAdmin = userRole == UserRole.ADMIN

    LaunchedEffect(isAdmin) {
        if (isAdmin) {
            showOnlyFavorites = false
        }
    }

    val filteredListings = remember(
        searchQuery,
        selectedFilter,
        sortPriceAsc,
        effectiveFavoriteIds,
        showOnlyFavorites,
        isAdmin,
        listings,
        minPriceText,
        maxPriceText,
        selectedRoom,
        selectedCity,
        selectedDistrict,
        currency
    ) {
        val minPrice = minPriceText.filter { it.isDigit() }.toLongOrNull()
        val maxPrice = maxPriceText.filter { it.isDigit() }.toLongOrNull()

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

                val matchesFavorite = isAdmin || !showOnlyFavorites || item.id in effectiveFavoriteIds

                val displayPrice = (item.priceValue / currency.tlPerUnit).toLong().coerceAtLeast(1L)
                val matchesMinPrice = minPrice == null || displayPrice >= minPrice
                val matchesMaxPrice = maxPrice == null || displayPrice <= maxPrice
                val matchesRoom = selectedRoom == null ||
                        item.rooms.normalizeTr() == selectedRoom!!.normalizeTr() ||
                        (selectedRoom == "Stüdyo (1+0)" && (
                                item.rooms.equals("1+0", ignoreCase = true) ||
                                        item.rooms.contains("Stüdyo", ignoreCase = true)
                                ))
                val matchesCity = selectedCity == null ||
                        item.city.normalizeTr() == selectedCity!!.normalizeTr()
                val matchesDistrict = selectedDistrict == null ||
                        item.district.normalizeTr() == selectedDistrict!!.normalizeTr()

                matchesSearch &&
                        matchesFilter &&
                        matchesFavorite &&
                        matchesMinPrice &&
                        matchesMaxPrice &&
                        matchesRoom &&
                        matchesCity &&
                        matchesDistrict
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
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = BrandInk,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        },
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
                                    text = "Satıcı",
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
                    Surface(
                        onClick = { showFilterSheet = true },
                        shape = RoundedCornerShape(8.dp),
                        color = if (activeDetailFilterCount > 0) BrandTerracotta else BackGroundWhite,
                        border = if (activeDetailFilterCount > 0) null else BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text(
                            text = if (activeDetailFilterCount > 0) {
                                "Filtrele ($activeDetailFilterCount)"
                            } else {
                                "Filtrele"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (activeDetailFilterCount > 0) Color.White else TextMain,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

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
        PullToRefreshBox(
            isRefreshing = isLoading && listings.isNotEmpty(),
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading && listings.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = BrandInk,
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = "İlanlar yükleniyor...",
                            fontSize = 14.sp,
                            color = TextMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!errorMessage.isNullOrBlank()) {
                        item {
                            Surface(
                                color = DangerRed.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = errorMessage,
                                        fontSize = 13.sp,
                                        color = DangerRed,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Tekrar Dene",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandTerracotta,
                                        modifier = Modifier
                                            .clickable { onRefresh() }
                                            .padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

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
                            val activeLocation = listOfNotNull(selectedCity, selectedDistrict).joinToString(", ")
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
                                        text = when {
                                            showOnlyFavorites -> "Henüz favori ilanınız yok."
                                            activeLocation.isNotBlank() -> "$activeLocation için aramanıza uygun ilan bulunamadı."
                                            else -> "Aramanıza uygun ilan bulunamadı."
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
                                currency = currency,
                                isFavorite = isFav,
                                showFavoriteButton = !isAdmin,
                                onFavoriteToggle = {
                                    if (!isAdmin) {
                                        if (isGuest) {
                                            showGuestLoginDialog = true
                                        } else {
                                            val wasFav = isFav
                                            if (onFavoriteToggle != null) {
                                                onFavoriteToggle(listing.id)
                                            } else {
                                                localFavoriteIds = if (wasFav) {
                                                    localFavoriteIds - listing.id
                                                } else {
                                                    localFavoriteIds + listing.id
                                                }
                                            }
                                            coroutineScope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(
                                                    message = if (wasFav) {
                                                        "İlan favorilerden çıkarıldı."
                                                    } else {
                                                        "İlan favorilerinize eklendi ♥"
                                                    },
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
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
    }

    if (showFilterSheet) {
        FilterBottomSheet(
            currency = currency,
            minPriceText = minPriceText,
            maxPriceText = maxPriceText,
            selectedRoom = selectedRoom,
            selectedCity = selectedCity,
            selectedDistrict = selectedDistrict,
            availableRooms = availableRooms,
            availableCities = availableCities,
            districtsByCity = districtsByCity,
            onDismiss = { showFilterSheet = false },
            onApply = { minP, maxP, room, city, district ->
                minPriceText = minP
                maxPriceText = maxP
                selectedRoom = room
                selectedCity = city
                selectedDistrict = district
                showFilterSheet = false
            },
            onClear = {
                minPriceText = ""
                maxPriceText = ""
                selectedRoom = null
                selectedCity = null
                selectedDistrict = null
                showFilterSheet = false
            }
        )
    }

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
                    text = "İlanları favorilere eklemek için hesabınıza giriş yapmalısınız.",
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterBottomSheet(
    currency: AppCurrency,
    minPriceText: String,
    maxPriceText: String,
    selectedRoom: String?,
    selectedCity: String?,
    selectedDistrict: String?,
    availableRooms: List<String>,
    availableCities: List<String>,
    districtsByCity: Map<String, List<String>>,
    onDismiss: () -> Unit,
    onApply: (String, String, String?, String?, String?) -> Unit,
    onClear: () -> Unit
) {
    var draftMin by remember { mutableStateOf(minPriceText) }
    var draftMax by remember { mutableStateOf(maxPriceText) }
    var draftRoom by remember { mutableStateOf(selectedRoom) }
    var draftCity by remember { mutableStateOf(selectedCity) }
    var draftDistrict by remember { mutableStateOf(selectedDistrict) }
    var citySearch by remember { mutableStateOf("") }
    var districtSearch by remember { mutableStateOf("") }

    val visibleCities = remember(availableCities, citySearch) {
        if (citySearch.isBlank()) {
            availableCities
        } else {
            val query = citySearch.normalizeTr()
            availableCities.filter { it.normalizeTr().contains(query) }
        }
    }

    val availableDistricts = remember(draftCity, districtsByCity) {
        val key = draftCity?.normalizeTr()
        if (key.isNullOrBlank()) emptyList() else districtsByCity[key].orEmpty()
    }

    val visibleDistricts = remember(availableDistricts, districtSearch) {
        if (districtSearch.isBlank()) {
            availableDistricts
        } else {
            val query = districtSearch.normalizeTr()
            availableDistricts.filter { it.normalizeTr().contains(query) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BackGroundWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Detaylı Filtreleme",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMain
                )
                TextButton(onClick = onClear) {
                    Text(
                        text = "Temizle",
                        fontSize = 13.sp,
                        color = BrandTerracotta,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Fiyat Aralığı
            Text(
                text = "Fiyat Aralığı (${currency.symbol})",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMain
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = draftMin,
                    onValueChange = { draftMin = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Min fiyat", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draftMax,
                    onValueChange = { draftMax = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Max fiyat", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            // Oda Sayısı / Tipi
            Text(
                text = if (draftRoom != null) "Oda Sayısı ($draftRoom)" else "Oda Sayısı",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMain
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChoiceChip(
                    label = "Tümü",
                    selected = draftRoom == null,
                    onClick = { draftRoom = null }
                )
                availableRooms.forEach { room ->
                    FilterChoiceChip(
                        label = room,
                        selected = draftRoom == room,
                        onClick = { draftRoom = if (draftRoom == room) null else room }
                    )
                }
            }

            // Şehir (81 İl + Arama)
            Text(
                text = if (draftCity != null) "Şehir ($draftCity)" else "Şehir (81 İl)",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMain
            )
            OutlinedTextField(
                value = citySearch,
                onValueChange = { citySearch = it },
                placeholder = { Text("Şehir ara (ör. Kayseri, İstanbul, Van)...", fontSize = 13.sp, color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChoiceChip(
                    label = "Tümü",
                    selected = draftCity == null,
                    onClick = {
                        draftCity = null
                        draftDistrict = null
                        districtSearch = ""
                    }
                )
                visibleCities.forEach { city ->
                    FilterChoiceChip(
                        label = city,
                        selected = draftCity == city,
                        onClick = {
                            val newCity = if (draftCity == city) null else city
                            draftCity = newCity
                            draftDistrict = null
                            districtSearch = ""
                        }
                    )
                }
            }

            // İlçe (Seçilen ilin tüm ilçeleri + arama)
            if (draftCity != null) {
                Text(
                    text = if (draftDistrict != null) "İlçe ($draftDistrict)" else "İlçe ($draftCity)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
                if (availableDistricts.size > 10) {
                    OutlinedTextField(
                        value = districtSearch,
                        onValueChange = { districtSearch = it },
                        placeholder = { Text("$draftCity ilçesi ara...", fontSize = 13.sp, color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChoiceChip(
                        label = "Tümü",
                        selected = draftDistrict == null,
                        onClick = { draftDistrict = null }
                    )
                    visibleDistricts.forEach { district ->
                        FilterChoiceChip(
                            label = district,
                            selected = draftDistrict == district,
                            onClick = {
                                draftDistrict = if (draftDistrict == district) null else district
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = { onApply(draftMin, draftMax, draftRoom, draftCity, draftDistrict) },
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
                    text = "Filtreleri Uygula",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun FilterChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) BrandInk else SurfaceMuted,
        border = if (selected) null else BorderStroke(1.dp, BorderSubtle)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else TextMain,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ListingCard(
    listing: Listing,
    currency: AppCurrency,
    isFavorite: Boolean,
    showFavoriteButton: Boolean = true,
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

                if (showFavoriteButton) {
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
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = formatListingPrice(listing.priceValue, listing.type, currency),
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

@Preview(name = "Ana Sayfa - Satıcı", showBackground = true, showSystemUi = true)
@Composable
fun HomeAdminPreview() {
    Mekan360Theme {
        HomeScreen(userRole = UserRole.ADMIN, pendingAppointmentCount = 1)
    }
}