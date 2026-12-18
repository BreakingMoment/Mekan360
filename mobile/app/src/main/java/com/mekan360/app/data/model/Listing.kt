package com.mekan360.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ListingType {
    @SerialName("sale")
    SALE,

    @SerialName("rent")
    RENT
}

@Serializable
enum class PropertyType {
    @SerialName("apartment")
    APARTMENT,

    @SerialName("villa")
    VILLA,

    @SerialName("land")
    LAND,

    @SerialName("office")
    OFFICE
}

@Serializable
enum class ListingStatus {
    @SerialName("active")
    ACTIVE,

    @SerialName("sold")
    SOLD,

    @SerialName("rented")
    RENTED
}

@Serializable
data class Listing(
    val id: String? = null,
    @SerialName("seller_id")
    val sellerId: String,
    val title: String,
    val description: String? = null,
    val price: Double,
    @SerialName("listing_type")
    val listingType: ListingType,
    @SerialName("property_type")
    val propertyType: PropertyType,
    @SerialName("room_count")
    val roomCount: String? = null,
    @SerialName("area_sqm")
    val areaSqm: Int? = null,
    val floor: String? = null,
    @SerialName("building_age")
    val buildingAge: Int? = null,
    @SerialName("balcony_count")
    val balconyCount: Int? = null,
    @SerialName("heating_type")
    val heatingType: String? = null,
    val city: String,
    val district: String,
    val neighborhood: String? = null,
    val address: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("tour_360_url")
    val tour360Url: String? = null,
    val status: ListingStatus = ListingStatus.ACTIVE,
    @SerialName("created_at")
    val createdAt: String? = null
)

@Serializable
data class ListingImage(
    val id: String? = null,
    @SerialName("listing_id")
    val listingId: String,
    @SerialName("image_url")
    val imageUrl: String,
    @SerialName("display_order")
    val displayOrder: Int = 0,
    @SerialName("is_cover")
    val isCover: Boolean = false
)

// İlan listelerken kullanılacak filtre paketi (DB tablosu değil)
data class ListingFilter(
    val city: String? = null,
    val district: String? = null,
    val listingType: ListingType? = null,
    val propertyType: PropertyType? = null,
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val minAreaSqm: Int? = null,
    val maxAreaSqm: Int? = null,
    val roomCount: String? = null,
    val heatingType: String? = null,
    val maxBuildingAge: Int? = null,
    val onlyWith360Tour: Boolean = false,
    val searchQuery: String? = null
)