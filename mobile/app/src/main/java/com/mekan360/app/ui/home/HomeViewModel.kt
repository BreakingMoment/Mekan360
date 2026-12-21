package com.mekan360.app.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mekan360.app.data.model.Listing as DbListing
import com.mekan360.app.data.model.ListingStatus as DbListingStatus
import com.mekan360.app.data.model.ListingType as DbListingType
import com.mekan360.app.data.model.Profile
import com.mekan360.app.data.model.PropertyType as DbPropertyType
import com.mekan360.app.data.repository.AuthRepository
import com.mekan360.app.data.repository.FavoriteRepository
import com.mekan360.app.data.repository.ListingRepository
import com.mekan360.app.data.repository.TourRoomUpload
import com.mekan360.app.model.Listing as UiListing
import com.mekan360.app.model.ListingType as UiListingType
import com.mekan360.app.model.parseTourRooms
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.util.Locale

data class HomeUiState(
    val isLoading: Boolean = false,
    val listings: List<UiListing> = emptyList(),
    val archivedListings: List<UiListing> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val errorMessage: String? = null
)

class HomeViewModel(
    private val listingRepository: ListingRepository = ListingRepository(),
    private val favoriteRepository: FavoriteRepository = FavoriteRepository(),
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadListings()
        loadFavorites()
        loadArchivedListings()
    }

    fun loadArchivedListings() {
        viewModelScope.launch {
            listingRepository.getArchivedListings()
                .onSuccess { dbListings ->
                    val imagesByListing = listingRepository.getAllListingImages()
                        .getOrDefault(emptyList())
                        .groupBy { it.listingId }
                    val profilesById = authRepository.getProfilesByIds(
                        dbListings.map { it.sellerId }
                    ).getOrDefault(emptyMap())

                    val uiListings = dbListings.mapIndexed { index, item ->
                        val urls = imagesByListing[item.id].orEmpty().map { it.imageUrl }
                        item.toUiListing(index, urls, profilesById[item.sellerId])
                    }
                    _uiState.update { it.copy(archivedListings = uiListings) }
                }
                .onFailure {
                    _uiState.update { it.copy(archivedListings = emptyList()) }
                }
        }
    }

    fun loadFavorites() {
        viewModelScope.launch {
            favoriteRepository.getMyFavoriteIds()
                .onSuccess { ids ->
                    _uiState.update { it.copy(favoriteIds = ids) }
                }
                .onFailure { error ->
                    Log.e("HomeViewModel", "Favoriler yuklenemedi", error)
                }
        }
    }

    fun toggleFavorite(listingId: String) {
        viewModelScope.launch {
            val previousIds = _uiState.value.favoriteIds
            val optimisticIds = if (listingId in previousIds) {
                previousIds - listingId
            } else {
                previousIds + listingId
            }
            _uiState.update { it.copy(favoriteIds = optimisticIds) }

            favoriteRepository.toggleFavorite(listingId)
                .onFailure { error ->
                    Log.e("HomeViewModel", "Favori guncellenemedi", error)
                    _uiState.update { it.copy(favoriteIds = previousIds) }
                }
        }
    }

    fun loadListings() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            listingRepository.getListings()
                .onSuccess { dbListings ->
                    Log.d("HomeViewModel", "Supabase ilan sayisi: ${dbListings.size}")
                    val imagesByListing = listingRepository.getAllListingImages()
                        .getOrDefault(emptyList())
                        .groupBy { it.listingId }
                    val profilesById = authRepository.getProfilesByIds(
                        dbListings.map { it.sellerId }
                    ).getOrDefault(emptyMap())

                    val uiListings = dbListings.mapIndexed { index, item ->
                        val urls = imagesByListing[item.id].orEmpty().map { it.imageUrl }
                        item.toUiListing(index, urls, profilesById[item.sellerId])
                    }
                    _uiState.update {
                        it.copy(isLoading = false, listings = uiListings)
                    }
                }
                .onFailure { error ->
                    Log.e("HomeViewModel", "Ilanlar yuklenemedi", error)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "İlanlar yüklenemedi."
                        )
                    }
                }
        }
    }

    fun publishListing(
        context: Context,
        uiListing: UiListing,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val imageBytesList = withContext(Dispatchers.IO) {
                uiListing.photoUris.mapNotNull { uriStr ->
                    readCompressedJpegBytes(context, uriStr)
                }
            }

            val tourRoomUploads = buildTourRoomUploads(context, uiListing)

            val dbListing = DbListing(
                sellerId = "",
                title = uiListing.title,
                description = uiListing.description.takeIf { it.isNotBlank() },
                price = uiListing.priceValue.toDouble(),
                listingType = if (uiListing.type == UiListingType.SALE) {
                    DbListingType.SALE
                } else {
                    DbListingType.RENT
                },
                propertyType = mapPropertyTypeLabelToDb(uiListing.propertyTypeLabel),
                roomCount = uiListing.rooms,
                areaSqm = uiListing.areaSqm,
                floor = uiListing.floor,
                buildingAge = uiListing.buildingAge,
                balconyCount = uiListing.balconyCount,
                heatingType = uiListing.heatingType.takeIf { it.isNotBlank() },
                city = uiListing.city,
                district = uiListing.district,
                neighborhood = uiListing.neighborhood.takeIf { it.isNotBlank() },
                address = uiListing.address.takeIf { it.isNotBlank() },
                tour360Url = null
            )

            listingRepository.createListing(dbListing, imageBytesList, tourRoomUploads)
                .onSuccess {
                    Log.d(
                        "HomeViewModel",
                        "Yeni ilan Supabase'e eklendi: ${it.id} (${imageBytesList.size} fotograf,${tourRoomUploads.size} 360 oda)"
                    )
                    loadListings()
                    onSuccess()
                }
                .onFailure { error ->
                    Log.e("HomeViewModel", "Ilan eklenemedi", error)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "İlan eklenemedi."
                        )
                    }
                }
        }
    }

    private suspend fun buildTourRoomUploads(
        context: Context,
        uiListing: UiListing
    ): List<TourRoomUpload> {
        if (!uiListing.has360Tour) return emptyList()
        val rawRooms = parseTourRooms(uiListing.tour360Url, fallbackToDemo = false)
        if (rawRooms.isEmpty()) return emptyList()

        return withContext(Dispatchers.IO) {
            rawRooms.mapNotNull { room ->
                if (room.imageUrl.startsWith("http://") || room.imageUrl.startsWith("https://")) {
                    TourRoomUpload(name = room.name, existingUrl = room.imageUrl)
                } else {
                    readCompressedJpegBytes(
                        context = context,
                        uriString = room.imageUrl,
                        maxSide = 4096,
                        quality = 90
                    )?.let { bytes ->
                        TourRoomUpload(name = room.name, newBytes = bytes)
                    }
                }
            }
        }
    }

    private fun readCompressedJpegBytes(
        context: Context,
        uriString: String,
        maxSide: Int = 1280,
        quality: Int = 80
    ): ByteArray? = runCatching {
        val uri = Uri.parse(uriString)
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val largest = maxOf(info.size.width, info.size.height)
                if (largest > maxSide) {
                    val scale = maxSide.toFloat() / largest
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } ?: return@runCatching null

        ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        }
    }.getOrNull()

    fun updateListing(
        context: Context,
        listingId: String,
        uiListing: UiListing,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val keptUrls = uiListing.photoUris.filter {
                it.startsWith("http://") || it.startsWith("https://")
            }
            val newLocalUris = uiListing.photoUris.filterNot {
                it.startsWith("http://") || it.startsWith("https://")
            }
            val newImageBytesList = withContext(Dispatchers.IO) {
                newLocalUris.mapNotNull { uriStr ->
                    readCompressedJpegBytes(context, uriStr)
                }
            }

            val tourRoomUploads = buildTourRoomUploads(context, uiListing)

            val dbListing = DbListing(
                id = listingId,
                sellerId = "",
                title = uiListing.title,
                description = uiListing.description.takeIf { it.isNotBlank() },
                price = uiListing.priceValue.toDouble(),
                listingType = if (uiListing.type == UiListingType.SALE) {
                    DbListingType.SALE
                } else {
                    DbListingType.RENT
                },
                propertyType = mapPropertyTypeLabelToDb(uiListing.propertyTypeLabel),
                roomCount = uiListing.rooms,
                areaSqm = uiListing.areaSqm,
                floor = uiListing.floor,
                buildingAge = uiListing.buildingAge,
                balconyCount = uiListing.balconyCount,
                heatingType = uiListing.heatingType.takeIf { it.isNotBlank() },
                city = uiListing.city,
                district = uiListing.district,
                neighborhood = uiListing.neighborhood.takeIf { it.isNotBlank() },
                address = uiListing.address.takeIf { it.isNotBlank() },
                tour360Url = null
            )

            listingRepository.updateListing(
                listingId = listingId,
                updatedListing = dbListing,
                keptImageUrls = keptUrls,
                newImageBytesList = newImageBytesList,
                has360Tour = uiListing.has360Tour,
                tourRoomUploads = tourRoomUploads
            )
                .onSuccess {
                    Log.d("HomeViewModel", "Ilan guncellendi: $listingId")
                    loadListings()
                    onSuccess()
                }
                .onFailure { error ->
                    Log.e("HomeViewModel", "Ilan guncellenemedi", error)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "İlan güncellenemedi."
                        )
                    }
                }
        }
    }

    fun updateListingStatus(
        listingId: String,
        statusLabel: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val dbStatus = when (statusLabel) {
                "Satıldı" -> DbListingStatus.SOLD
                "Kiralandı" -> DbListingStatus.RENTED
                else -> DbListingStatus.ACTIVE
            }
            listingRepository.updateListingStatus(listingId, dbStatus)
                .onSuccess {
                    loadListings()
                    loadArchivedListings()
                    onSuccess()
                }
                .onFailure { error ->
                    Log.e("HomeViewModel", "Durum guncellenemedi", error)
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun deleteListing(listingId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            listingRepository.deleteListing(listingId)
                .onSuccess {
                    loadListings()
                    loadArchivedListings()
                    onSuccess()
                }
                .onFailure { error ->
                    Log.e("HomeViewModel", "Ilan silinemedi", error)
                }
        }
    }

    // DB modelini (data.model.Listing) UI modeline (model.Listing) çeviren yardımcı fonksiyon
    private fun DbListing.toUiListing(
        index: Int,
        photoUrls: List<String> = emptyList(),
        sellerProfile: Profile? = null
    ): UiListing {
        val tints = listOf(0xFFE6E2DA, 0xFFDDE3E6, 0xFFE2E6DD, 0xFFE8E1DC, 0xFFE0E2E8)
        val priceLong = price.toLong()
        return UiListing(
            id = id.orEmpty(),
            title = title,
            priceText = formatPrice(priceLong, listingType),
            priceValue = priceLong,
            type = if (listingType == DbListingType.SALE) UiListingType.SALE else UiListingType.RENT,
            city = city,
            district = district,
            neighborhood = neighborhood.orEmpty(),
            rooms = roomCount ?: "-",
            areaSqm = areaSqm ?: 0,
            floor = floor ?: "-",
            has360Tour = parseTourRooms(tour360Url, fallbackToDemo = false).isNotEmpty(),
            tour360Url = tour360Url,
            coverTintHex = tints[index % tints.size],
            photoUris = photoUrls,
            statusLabel = when (status) {
                DbListingStatus.SOLD -> "Satıldı"
                DbListingStatus.RENTED -> "Kiralandı"
                DbListingStatus.ACTIVE -> "Aktif"
            },
            sellerId = sellerId,
            sellerName = sellerProfile?.fullName.orEmpty(),
            sellerPhone = sellerProfile?.phone.orEmpty(),
            description = description.orEmpty(),
            propertyTypeLabel = mapDbPropertyTypeToLabel(propertyType),
            buildingAge = buildingAge,
            balconyCount = balconyCount,
            heatingType = heatingType.orEmpty(),
            address = address.orEmpty()
        )
    }

    private fun mapPropertyTypeLabelToDb(label: String): DbPropertyType = when (label) {
        "Villa" -> DbPropertyType.VILLA
        "Arsa" -> DbPropertyType.LAND
        "Ofis" -> DbPropertyType.OFFICE
        else -> DbPropertyType.APARTMENT
    }

    private fun mapDbPropertyTypeToLabel(type: DbPropertyType): String = when (type) {
        DbPropertyType.VILLA -> "Villa"
        DbPropertyType.LAND -> "Arsa"
        DbPropertyType.OFFICE -> "Ofis"
        DbPropertyType.APARTMENT -> "Daire"
    }

    private fun formatPrice(price: Long, type: DbListingType): String {
        val formatted = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")).format(price)
        return if (type == DbListingType.RENT) "$formatted TL / ay" else "$formatted TL"
    }
}