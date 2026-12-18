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
import com.mekan360.app.data.model.PropertyType as DbPropertyType
import com.mekan360.app.data.repository.FavoriteRepository
import com.mekan360.app.data.repository.ListingRepository
import com.mekan360.app.model.Listing as UiListing
import com.mekan360.app.model.ListingType as UiListingType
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
    val favoriteIds: Set<String> = emptySet(),
    val errorMessage: String? = null
)

class HomeViewModel(
    private val listingRepository: ListingRepository = ListingRepository(),
    private val favoriteRepository: FavoriteRepository = FavoriteRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadListings()
        loadFavorites()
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

                    val uiListings = dbListings.mapIndexed { index, item ->
                        val urls = imagesByListing[item.id].orEmpty().map { it.imageUrl }
                        item.toUiListing(index, urls)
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

            val dbListing = DbListing(
                sellerId = "",
                title = uiListing.title,
                price = uiListing.priceValue.toDouble(),
                listingType = if (uiListing.type == UiListingType.SALE) {
                    DbListingType.SALE
                } else {
                    DbListingType.RENT
                },
                propertyType = DbPropertyType.APARTMENT,
                roomCount = uiListing.rooms,
                areaSqm = uiListing.areaSqm,
                floor = uiListing.floor,
                city = uiListing.city,
                district = uiListing.district,
                tour360Url = if (uiListing.has360Tour) "pending-360-tour" else null
            )

            listingRepository.createListing(dbListing, imageBytesList)
                .onSuccess {
                    Log.d("HomeViewModel", "Yeni ilan Supabase'e eklendi: ${it.id} (${imageBytesList.size} fotograf)")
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

    private fun readCompressedJpegBytes(context: Context, uriString: String): ByteArray? = runCatching {
        val uri = Uri.parse(uriString)
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > 1280) {
                    val scale = 1280f / maxSide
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
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            out.toByteArray()
        }
    }.getOrNull()

    fun updateListingStatus(listingId: String, statusLabel: String) {
        viewModelScope.launch {
            val dbStatus = when (statusLabel) {
                "Satıldı" -> DbListingStatus.SOLD
                "Kiralandı" -> DbListingStatus.RENTED
                else -> DbListingStatus.ACTIVE
            }
            listingRepository.updateListingStatus(listingId, dbStatus)
                .onSuccess { loadListings() }
                .onFailure { error ->
                    Log.e("HomeViewModel", "Durum guncellenemedi", error)
                }
        }
    }

    fun deleteListing(listingId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            listingRepository.deleteListing(listingId)
                .onSuccess {
                    loadListings()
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
        photoUrls: List<String> = emptyList()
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
            rooms = roomCount ?: "-",
            areaSqm = areaSqm ?: 0,
            floor = floor ?: "-",
            has360Tour = !tour360Url.isNullOrBlank(),
            coverTintHex = tints[index % tints.size],
            photoUris = photoUrls
        )
    }

    private fun formatPrice(price: Long, type: DbListingType): String {
        val formatted = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")).format(price)
        return if (type == DbListingType.RENT) "$formatted TL / ay" else "$formatted TL"
    }
}