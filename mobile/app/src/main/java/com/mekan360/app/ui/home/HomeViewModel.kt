package com.mekan360.app.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mekan360.app.data.model.Listing as DbListing
import com.mekan360.app.data.model.ListingStatus as DbListingStatus
import com.mekan360.app.data.model.ListingType as DbListingType
import com.mekan360.app.data.model.PropertyType as DbPropertyType
import com.mekan360.app.data.repository.ListingRepository
import com.mekan360.app.model.Listing as UiListing
import com.mekan360.app.model.ListingType as UiListingType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

data class HomeUiState(
    val isLoading: Boolean = false,
    val listings: List<UiListing> = emptyList(),
    val errorMessage: String? = null
)

class HomeViewModel(
    private val listingRepository: ListingRepository = ListingRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadListings()
    }

    fun loadListings() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            listingRepository.getListings()
                .onSuccess { dbListings ->
                    Log.d("HomeViewModel", "Supabase ilan sayisi: ${dbListings.size}")
                    val uiListings = dbListings.mapIndexed { index, item ->
                        item.toUiListing(index)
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

    fun publishListing(uiListing: UiListing, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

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

            listingRepository.createListing(dbListing)
                .onSuccess {
                    Log.d("HomeViewModel", "Yeni ilan Supabase'e eklendi: ${it.id}")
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
    private fun DbListing.toUiListing(index: Int): UiListing {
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
            coverTintHex = tints[index % tints.size]
        )
    }

    private fun formatPrice(price: Long, type: DbListingType): String {
        val formatted = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")).format(price)
        return if (type == DbListingType.RENT) "$formatted TL / ay" else "$formatted TL"
    }
}