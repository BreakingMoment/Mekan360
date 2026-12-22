package com.mekan360.app.ui.addlisting

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.mekan360.app.data.repository.DistrictItem
import com.mekan360.app.data.repository.LocationRepository
import com.mekan360.app.data.repository.NeighborhoodItem
import com.mekan360.app.model.Listing
import com.mekan360.app.model.ListingType
import com.mekan360.app.model.TourRoom
import com.mekan360.app.model.encodeTourRooms
import com.mekan360.app.model.parseTourRooms
import com.mekan360.app.ui.components.LocalUriImage
import com.mekan360.app.ui.theme.*
import java.util.Locale
import java.util.UUID

private const val MAX_LISTING_PHOTOS = 30

private val roomOptions = listOf("1+1", "2+1", "3+1", "4+1", "Diğer")
private val propertyTypeOptions = listOf("Daire", "Villa", "Arsa", "Ofis")
private val heatingOptions = listOf("Doğalgaz (Kombi)", "Merkezi", "Yerden Isıtma", "Klima", "Soba", "Yok")

private val tourRoomPresetRow1 = listOf(
    "Salon",
    "Mutfak",
    "Yatak Odası",
    "Çocuk Odası",
    "Çalışma Odası",
    "Oturma Odası",
    "Antre / Koridor"
)

private val tourRoomPresetRow2 = listOf(
    "Banyo",
    "Tuvalet (WC)",
    "Balkon",
    "Teras",
    "Giyinme Odası",
    "Bahçe",
    "Depo / Kiler"
)

private data class TourRoomDraft(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val photoUri: String? = null
)

@Composable
fun AddListingScreen(
    initialListing: Listing? = null,
    isSubmitting: Boolean = false,
    serverError: String? = null,
    onClearError: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onPublishListing: (Listing) -> Unit = {}
) {
    val isEditMode = initialListing != null
    val initialRoomInPresets = initialListing != null && initialListing.rooms in roomOptions

    var listingType by remember(initialListing?.id) {
        mutableStateOf(initialListing?.type ?: ListingType.SALE)
    }
    var title by remember(initialListing?.id) {
        mutableStateOf(initialListing?.title.orEmpty())
    }
    var priceInput by remember(initialListing?.id) {
        mutableStateOf(initialListing?.priceValue?.toString().orEmpty())
    }
    var city by remember(initialListing?.id) {
        mutableStateOf(initialListing?.city.orEmpty())
    }
    var district by remember(initialListing?.id) {
        mutableStateOf(initialListing?.district.orEmpty())
    }
    var neighborhood by remember(initialListing?.id) {
        mutableStateOf(initialListing?.neighborhood.orEmpty())
    }
    var address by remember(initialListing?.id) {
        mutableStateOf(initialListing?.address.orEmpty())
    }

    val locationRepository = remember { LocationRepository() }
    val provinces = remember { locationRepository.getProvinces() }
    var selectedProvince by remember(initialListing?.id) {
        mutableStateOf(
            initialListing?.city?.let { locationRepository.findProvinceByName(it) }
        )
    }
    var districts by remember(initialListing?.id) { mutableStateOf<List<DistrictItem>>(emptyList()) }
    var selectedDistrict by remember(initialListing?.id) { mutableStateOf<DistrictItem?>(null) }
    var isLoadingDistricts by remember { mutableStateOf(false) }

    var neighborhoods by remember(initialListing?.id) { mutableStateOf<List<NeighborhoodItem>>(emptyList()) }
    var isLoadingNeighborhoods by remember { mutableStateOf(false) }
    var neighborhoodApiFailed by remember { mutableStateOf(false) }

    var showProvincePicker by remember { mutableStateOf(false) }
    var showDistrictPicker by remember { mutableStateOf(false) }
    var showNeighborhoodPicker by remember { mutableStateOf(false) }

    // İl seçildiğinde o ilin ilçelerini otomatik yükle
    LaunchedEffect(selectedProvince?.id) {
        val prov = selectedProvince
        if (prov == null) {
            districts = emptyList()
            selectedDistrict = null
            neighborhoods = emptyList()
            return@LaunchedEffect
        }
        isLoadingDistricts = true
        val loaded = locationRepository.getDistricts(prov.id)
        districts = loaded
        isLoadingDistricts = false
        if (district.isNotBlank()) {
            selectedDistrict = loaded.firstOrNull { it.name.equals(district, ignoreCase = true) }
        }
    }

    // İlçe seçildiğinde o ilçenin mahallelerini canlı API'den yükle
    LaunchedEffect(selectedDistrict?.id) {
        val dist = selectedDistrict
        if (dist == null) {
            neighborhoods = emptyList()
            neighborhoodApiFailed = false
            return@LaunchedEffect
        }
        isLoadingNeighborhoods = true
        val loaded = locationRepository.getNeighborhoods(dist.id)
        neighborhoods = loaded
        neighborhoodApiFailed = loaded.isEmpty()
        isLoadingNeighborhoods = false
    }

    var selectedRoom by remember(initialListing?.id) {
        mutableStateOf(
            when {
                initialListing == null -> "3+1"
                initialRoomInPresets -> initialListing.rooms
                else -> "Diğer"
            }
        )
    }
    var customRoom by remember(initialListing?.id) {
        mutableStateOf(
            if (initialListing != null && !initialRoomInPresets) initialListing.rooms else ""
        )
    }
    var areaInput by remember(initialListing?.id) {
        mutableStateOf(
            initialListing?.areaSqm?.takeIf { it > 0 }?.toString().orEmpty()
        )
    }
    var floor by remember(initialListing?.id) {
        mutableStateOf(initialListing?.floor?.takeIf { it != "-" }.orEmpty())
    }
    var propertyTypeLabel by remember(initialListing?.id) {
        mutableStateOf(initialListing?.propertyTypeLabel?.ifBlank { "Daire" } ?: "Daire")
    }
    var buildingAgeInput by remember(initialListing?.id) {
        mutableStateOf(initialListing?.buildingAge?.toString().orEmpty())
    }
    var balconyCountInput by remember(initialListing?.id) {
        mutableStateOf(initialListing?.balconyCount?.toString().orEmpty())
    }
    var heatingType by remember(initialListing?.id) {
        mutableStateOf(initialListing?.heatingType?.ifBlank { "Doğalgaz (Kombi)" } ?: "Doğalgaz (Kombi)")
    }
    var description by remember(initialListing?.id) {
        mutableStateOf(initialListing?.description.orEmpty())
    }
    var selectedPhotoUris by remember(initialListing?.id) {
        mutableStateOf(initialListing?.photoUris.orEmpty())
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = MAX_LISTING_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val newUris = uris.map { it.toString() }
            selectedPhotoUris = (selectedPhotoUris + newUris).distinct().take(MAX_LISTING_PHOTOS)
        }
    }

    val initialTourRooms = remember(initialListing?.id) {
        parseTourRooms(initialListing?.tour360Url, fallbackToDemo = false)
    }
    var has360Tour by remember(initialListing?.id) {
        mutableStateOf(initialListing?.has360Tour ?: false)
    }
    var tourRoomDrafts by remember(initialListing?.id) {
        mutableStateOf(
            if (initialTourRooms.isNotEmpty()) {
                initialTourRooms.map { TourRoomDraft(name = it.name, photoUri = it.imageUrl) }
            } else {
                listOf(
                    TourRoomDraft(name = "Salon"),
                    TourRoomDraft(name = "Mutfak")
                )
            }
        )
    }
    var pendingTourPhotoRoomId by remember { mutableStateOf<String?>(null) }
    var showAddCustomRoomDialog by remember { mutableStateOf(false) }
    var renamingRoomDraft by remember { mutableStateOf<TourRoomDraft?>(null) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    val displayedError = errorMessage ?: serverError

    val tourPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetId = pendingTourPhotoRoomId
        if (uri != null && targetId != null) {
            tourRoomDrafts = tourRoomDrafts.map { draft ->
                if (draft.id == targetId) draft.copy(photoUri = uri.toString()) else draft
            }
            errorMessage = null
        }
        pendingTourPhotoRoomId = null
    }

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
                        text = if (isEditMode) "İlanı düzenle" else "Yeni ilan ekle",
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
                            text = "Satıcı",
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
                    if (displayedError != null) {
                        Text(
                            text = displayedError,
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

                            val missingTourRooms = if (has360Tour) {
                                tourRoomDrafts.filter { it.photoUri.isNullOrBlank() }.map { it.name }
                            } else {
                                emptyList()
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

                                has360Tour && tourRoomDrafts.isEmpty() -> {
                                    errorMessage = "360° tur için en az 1 oda ekleyin veya 360° turu kapatın."
                                }

                                has360Tour && missingTourRooms.isNotEmpty() -> {
                                    errorMessage = "360° tur için fotoğraf yüklemeniz gerekiyor (${missingTourRooms.joinToString(", ")}). Fotoğraf eklemeyecekseniz odayı kaldırın veya 360° turu kapatın."
                                }

                                else -> {
                                    errorMessage = null
                                    onClearError()
                                    val orderedRooms = tourRoomDrafts.mapNotNull { draft ->
                                        draft.photoUri?.takeIf { it.isNotBlank() }?.let { uri ->
                                            TourRoom(draft.name.trim(), uri)
                                        }
                                    }
                                    val encodedTour360 = if (!has360Tour) {
                                        null
                                    } else {
                                        encodeTourRooms(orderedRooms)
                                    }

                                    val newListing = Listing(
                                        id = initialListing?.id ?: System.currentTimeMillis().toString(),
                                        title = title.trim(),
                                        priceText = formatTurkishPrice(parsedPrice, listingType),
                                        priceValue = parsedPrice,
                                        type = listingType,
                                        city = city.trim(),
                                        district = district.trim(),
                                        neighborhood = neighborhood.trim(),
                                        rooms = finalRoom,
                                        areaSqm = parsedArea,
                                        floor = floor.trim(),
                                        has360Tour = has360Tour,
                                        tour360Url = encodedTour360,
                                        coverTintHex = initialListing?.coverTintHex ?: 0xFFE3E5E0,
                                        photoUris = selectedPhotoUris,
                                        statusLabel = initialListing?.statusLabel ?: "Aktif",
                                        sellerId = initialListing?.sellerId.orEmpty(),
                                        sellerName = initialListing?.sellerName.orEmpty(),
                                        sellerPhone = initialListing?.sellerPhone.orEmpty(),
                                        description = description.trim(),
                                        propertyTypeLabel = propertyTypeLabel,
                                        buildingAge = buildingAgeInput.filter { it.isDigit() }.toIntOrNull(),
                                        balconyCount = balconyCountInput.filter { it.isDigit() }.toIntOrNull(),
                                        heatingType = heatingType,
                                        address = address.trim()
                                    )
                                    onPublishListing(newListing)
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandInk,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (isEditMode) "Değişiklikleri kaydet" else "İlanı yayınla",
                                fontSize = 15.sp,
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
                    FieldLabel("İl")
                    Spacer(modifier = Modifier.height(8.dp))
                    LocationSelectBox(
                        value = city,
                        placeholder = "İl seçin",
                        enabled = true,
                        onClick = { showProvincePicker = true }
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("İlçe")
                    Spacer(modifier = Modifier.height(8.dp))
                    LocationSelectBox(
                        value = district,
                        placeholder = when {
                            city.isBlank() -> "Önce il seçin"
                            isLoadingDistricts -> "Yükleniyor..."
                            else -> "İlçe seçin"
                        },
                        enabled = city.isNotBlank() && !isLoadingDistricts,
                        onClick = { showDistrictPicker = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FieldLabel("Mahalle")
            Spacer(modifier = Modifier.height(8.dp))
            if (district.isNotBlank() && neighborhoodApiFailed) {
                OutlinedTextField(
                    value = neighborhood,
                    onValueChange = {
                        neighborhood = it
                        errorMessage = null
                    },
                    placeholder = { Text("Mahalle adını yazın (çevrimdışı yedek)", color = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = inputColors,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LocationSelectBox(
                    value = neighborhood,
                    placeholder = when {
                        district.isBlank() -> "Önce ilçe seçin"
                        isLoadingNeighborhoods -> "Mahalleler yükleniyor..."
                        else -> "Mahalle seçin (opsiyonel)"
                    },
                    enabled = district.isNotBlank() && !isLoadingNeighborhoods && neighborhoods.isNotEmpty(),
                    onClick = { showNeighborhoodPicker = true }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            FieldLabel("Açık adres (opsiyonel)")
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                placeholder = { Text("Örn. Papatya Cad. No:14 (Haritada Gör için)", color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth()
            )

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

            Spacer(modifier = Modifier.height(18.dp))

            // Metrekare ve Kat yan yana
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

            Spacer(modifier = Modifier.height(20.dp))

            FieldLabel("Mülk tipi")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                propertyTypeOptions.forEach { propType ->
                    val isSelected = propertyTypeLabel == propType
                    Surface(
                        onClick = { propertyTypeLabel = propType },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) BrandInk else SurfaceMuted,
                        border = if (isSelected) null else BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text(
                            text = propType,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextMain,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("Bina yaşı")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = buildingAgeInput,
                        onValueChange = { value ->
                            buildingAgeInput = value.filter { it.isDigit() }.take(3)
                        },
                        placeholder = { Text("Örn. 0, 5", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(10.dp),
                        colors = inputColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("Balkon sayısı")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = balconyCountInput,
                        onValueChange = { value ->
                            balconyCountInput = value.filter { it.isDigit() }.take(2)
                        },
                        placeholder = { Text("Örn. 2", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(10.dp),
                        colors = inputColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            FieldLabel("Isıtma tipi")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                heatingOptions.forEach { option ->
                    val isSelected = heatingType == option
                    Surface(
                        onClick = { heatingType = option },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) BrandInk else SurfaceMuted,
                        border = if (isSelected) null else BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text(
                            text = option,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextMain,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            FieldLabel("İlan açıklaması (opsiyonel)")
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = {
                    Text(
                        text = "İlan hakkında öne çıkan özellikleri yazın (boş bırakılırsa standart açıklama görünür)...",
                        color = TextMuted
                    )
                },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(10.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth()
            )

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
                            text = "En fazla $MAX_LISTING_PHOTOS fotoğraf eklenebilir",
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

            // 360° Sanal Tur bölümü (dinamik ve sınırsız oda ekleme)
            VirtualTourRoomsSection(
                has360Tour = has360Tour,
                rooms = tourRoomDrafts,
                onToggle360Tour = { enabled ->
                    has360Tour = enabled
                    errorMessage = null
                },
                onAddPresetRoom = { baseName ->
                    tourRoomDrafts = appendNumberedTourRoom(tourRoomDrafts, baseName)
                    errorMessage = null
                },
                onOpenCustomRoomDialog = {
                    showAddCustomRoomDialog = true
                },
                onPickPhoto = { roomId ->
                    pendingTourPhotoRoomId = roomId
                    tourPhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onRenameRoom = { draft ->
                    renamingRoomDraft = draft
                },
                onMoveRoom = { fromIndex, toIndex ->
                    if (toIndex in tourRoomDrafts.indices) {
                        tourRoomDrafts = tourRoomDrafts.toMutableList().apply {
                            val item = removeAt(fromIndex)
                            add(toIndex, item)
                        }
                    }
                },
                onRemoveRoom = { roomId ->
                    tourRoomDrafts = tourRoomDrafts.filterNot { it.id == roomId }
                    errorMessage = null
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showAddCustomRoomDialog) {
        TourRoomNameDialog(
            title = "Özel 360° Oda Ekle",
            initialName = "",
            confirmLabel = "Ekle",
            placeholder = "Örn. Ebeveyn Banyosu, Kış Bahçesi, Çatı Katı",
            onDismiss = { showAddCustomRoomDialog = false },
            onConfirm = { customName ->
                tourRoomDrafts = appendNumberedTourRoom(tourRoomDrafts, customName)
                errorMessage = null
                showAddCustomRoomDialog = false
            }
        )
    }

    renamingRoomDraft?.let { target ->
        TourRoomNameDialog(
            title = "Oda Adını Düzenle",
            initialName = target.name,
            confirmLabel = "Kaydet",
            placeholder = "Oda adını girin",
            onDismiss = { renamingRoomDraft = null },
            onConfirm = { newName ->
                tourRoomDrafts = tourRoomDrafts.map { draft ->
                    if (draft.id == target.id) draft.copy(name = newName) else draft
                }
                renamingRoomDraft = null
            }
        )
    }

    if (showProvincePicker) {
        SearchableLocationDialog(
            title = "İl Seçin",
            items = provinces.map { it.name },
            selectedItem = city,
            onDismiss = { showProvincePicker = false },
            onSelect = { chosenName ->
                val prov = provinces.firstOrNull { it.name == chosenName }
                if (prov?.id != selectedProvince?.id) {
                    selectedProvince = prov
                    city = chosenName
                    district = ""
                    selectedDistrict = null
                    neighborhood = ""
                    neighborhoods = emptyList()
                    neighborhoodApiFailed = false
                    errorMessage = null
                }
                showProvincePicker = false
            }
        )
    }

    if (showDistrictPicker) {
        SearchableLocationDialog(
            title = "$city — İlçe Seçin",
            items = districts.map { it.name },
            selectedItem = district,
            onDismiss = { showDistrictPicker = false },
            onSelect = { chosenName ->
                val dist = districts.firstOrNull { it.name == chosenName }
                if (dist?.id != selectedDistrict?.id) {
                    selectedDistrict = dist
                    district = chosenName
                    neighborhood = ""
                    neighborhoods = emptyList()
                    neighborhoodApiFailed = false
                    errorMessage = null
                }
                showDistrictPicker = false
            }
        )
    }

    if (showNeighborhoodPicker) {
        SearchableLocationDialog(
            title = "$district — Mahalle Seçin",
            items = neighborhoods.map { it.name },
            selectedItem = neighborhood,
            onDismiss = { showNeighborhoodPicker = false },
            onSelect = { chosenName ->
                neighborhood = chosenName
                errorMessage = null
                showNeighborhoodPicker = false
            }
        )
    }
}

@Composable
private fun VirtualTourRoomsSection(
    has360Tour: Boolean,
    rooms: List<TourRoomDraft>,
    onToggle360Tour: (Boolean) -> Unit,
    onAddPresetRoom: (String) -> Unit,
    onOpenCustomRoomDialog: () -> Unit,
    onPickPhoto: (String) -> Unit,
    onRenameRoom: (TourRoomDraft) -> Unit,
    onMoveRoom: (Int, Int) -> Unit,
    onRemoveRoom: (String) -> Unit
) {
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
                        text = "İstediğiniz kadar oda ve 360° fotoğraf ekleyin",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }

                Switch(
                    checked = has360Tour,
                    onCheckedChange = onToggle360Tour,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BrandTerracotta
                    )
                )
            }

            if (has360Tour) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Oda ekle (tekrar dokunarak çoğalt)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMuted
                    )
                    Surface(
                        onClick = onOpenCustomRoomDialog,
                        shape = RoundedCornerShape(8.dp),
                        color = BrandTerracotta
                    ) {
                        Text(
                            text = "+ Özel Oda",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                TourPresetChipRow(
                    presets = tourRoomPresetRow1,
                    rooms = rooms,
                    onAddPresetRoom = onAddPresetRoom
                )
                Spacer(modifier = Modifier.height(6.dp))
                TourPresetChipRow(
                    presets = tourRoomPresetRow2,
                    rooms = rooms,
                    onAddPresetRoom = onAddPresetRoom
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (rooms.isEmpty()) {
                        "Henüz 360° oda eklenmedi"
                    } else {
                        "Eklenen 360° odalar (${rooms.size}) — fotoğraf zorunlu"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextMuted
                )

                if (rooms.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rooms.forEachIndexed { index, draft ->
                            TourRoomDraftCard(
                                draft = draft,
                                canMoveUp = index > 0,
                                canMoveDown = index < rooms.lastIndex,
                                onPickPhoto = { onPickPhoto(draft.id) },
                                onRename = { onRenameRoom(draft) },
                                onMoveUp = { onMoveRoom(index, index - 1) },
                                onMoveDown = { onMoveRoom(index, index + 1) },
                                onRemove = { onRemoveRoom(draft.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TourPresetChipRow(
    presets: List<String>,
    rooms: List<TourRoomDraft>,
    onAddPresetRoom: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presets.forEach { preset ->
            val count = countRoomsByBaseName(rooms, preset)
            val isAdded = count > 0
            Surface(
                onClick = { onAddPresetRoom(preset) },
                shape = RoundedCornerShape(8.dp),
                color = if (isAdded) BrandInk else BackGroundWhite,
                border = if (isAdded) null else BorderStroke(1.dp, BorderSubtle)
            ) {
                Text(
                    text = if (isAdded) "+ $preset ($count)" else "+ $preset",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isAdded) Color.White else TextMain,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun TourRoomDraftCard(
    draft: TourRoomDraft,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onPickPhoto: () -> Unit,
    onRename: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val hasPhoto = !draft.photoUri.isNullOrBlank()
    Surface(
        color = BackGroundWhite,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (hasPhoto) {
                    LocalUriImage(
                        uriString = draft.photoUri.orEmpty(),
                        contentDescription = "${draft.name} 360 fotoğrafı",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
                Column(modifier = Modifier.clickable { onRename() }) {
                    Text(
                        text = draft.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain
                    )
                    Text(
                        text = if (hasPhoto) {
                            "360° görsel seçildi · Adı düzenlemek için dokun"
                        } else {
                            "360° fotoğraf seçilmedi (zorunlu)"
                        },
                        fontSize = 11.sp,
                        color = if (hasPhoto) TextMuted else DangerRed
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (canMoveUp) {
                    Text(
                        text = "↑",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        modifier = Modifier
                            .clickable { onMoveUp() }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
                if (canMoveDown) {
                    Text(
                        text = "↓",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        modifier = Modifier
                            .clickable { onMoveDown() }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = if (hasPhoto) "Değiştir" else "+ Seç",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandTerracotta,
                    modifier = Modifier
                        .clickable { onPickPhoto() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
                Text(
                    text = "×",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    modifier = Modifier
                        .clickable { onRemove() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun TourRoomNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var roomName by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackGroundWhite,
        title = {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMain
            )
        },
        text = {
            OutlinedTextField(
                value = roomName,
                onValueChange = { roomName = it.take(36) },
                placeholder = { Text(placeholder, fontSize = 13.sp, color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleaned = roomName.trim()
                    if (cleaned.isNotEmpty()) onConfirm(cleaned)
                },
                enabled = roomName.isNotBlank()
            ) {
                Text(confirmLabel, color = BrandTerracotta, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal", color = TextMuted)
            }
        }
    )
}

private fun countRoomsByBaseName(rooms: List<TourRoomDraft>, baseName: String): Int {
    val numberedRegex = Regex("^${Regex.escape(baseName)}\\s+\\d+$", RegexOption.IGNORE_CASE)
    return rooms.count { draft ->
        draft.name.equals(baseName, ignoreCase = true) || numberedRegex.matches(draft.name)
    }
}

private fun appendNumberedTourRoom(
    current: List<TourRoomDraft>,
    rawBaseName: String
): List<TourRoomDraft> {
    val baseName = rawBaseName.trim()
    if (baseName.isEmpty()) return current

    val numberedRegex = Regex("^${Regex.escape(baseName)}\\s+(\\d+)$", RegexOption.IGNORE_CASE)
    val exactIndex = current.indexOfFirst { it.name.equals(baseName, ignoreCase = true) }
    val existingNumbers = current.mapNotNull { draft ->
        numberedRegex.matchEntire(draft.name)?.groupValues?.get(1)?.toIntOrNull()
    }

    if (exactIndex == -1 && existingNumbers.isEmpty()) {
        return current + TourRoomDraft(name = baseName)
    }

    val updatedList = current.toMutableList()
    var maxNumber = existingNumbers.maxOrNull() ?: 0

    if (exactIndex != -1) {
        val renamedNum = if (1 !in existingNumbers) 1 else maxNumber + 1
        updatedList[exactIndex] = updatedList[exactIndex].copy(name = "$baseName $renamedNum")
        maxNumber = maxOf(maxNumber, renamedNum)
    }

    updatedList.add(TourRoomDraft(name = "$baseName ${maxNumber + 1}"))
    return updatedList
}

@Composable
private fun LocationSelectBox(
    value: String,
    placeholder: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = { if (enabled) onClick() },
        color = if (enabled) SurfaceMuted else SurfaceMuted.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value.ifBlank { placeholder },
                fontSize = 14.sp,
                color = if (value.isNotBlank()) TextMain else TextMuted,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "▾",
                fontSize = 14.sp,
                color = if (enabled) TextMain else TextMuted.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun SearchableLocationDialog(
    title: String,
    items: List<String>,
    selectedItem: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val filtered = remember(query, items) {
        if (query.isBlank()) {
            items
        } else {
            val q = query.trim().lowercase(trLocale)
            items.filter { it.lowercase(trLocale).contains(q) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackGroundWhite,
        title = {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMain
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Ara...", fontSize = 13.sp, color = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = "Sonuç bulunamadı.",
                                fontSize = 13.sp,
                                color = TextMuted,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        items(filtered) { item ->
                            val isSelected = item.equals(selectedItem, ignoreCase = true)
                            Surface(
                                onClick = { onSelect(item) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) BrandInk else Color.Transparent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = item,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else TextMain,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = TextMuted)
            }
        }
    )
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