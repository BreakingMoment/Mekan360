package com.mekan360.app.data.repository

import com.mekan360.app.data.model.Listing
import com.mekan360.app.data.model.ListingFilter
import com.mekan360.app.data.model.ListingImage
import com.mekan360.app.data.model.ListingStatus
import com.mekan360.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class ListingImageInsert(
    @SerialName("listing_id")
    val listingId: String,
    @SerialName("image_url")
    val imageUrl: String,
    @SerialName("display_order")
    val displayOrder: Int,
    @SerialName("is_cover")
    val isCover: Boolean
)

class ListingRepository(
    private val storageRepository: StorageRepository = StorageRepository()
) {

    private val client = SupabaseClientProvider.client

    // 1. Aktif ilanları filtreleyerek ve en yeniden eskiye sıralayarak getir
    suspend fun getListings(
        filter: ListingFilter = ListingFilter()
    ): Result<List<Listing>> = runCatching {
        client.from("listings")
            .select {
                filter {
                    eq("status", "active")

                    filter.city?.takeIf { it.isNotBlank() }?.let {
                        ilike("city", "%${it.trim()}%")
                    }
                    filter.district?.takeIf { it.isNotBlank() }?.let {
                        ilike("district", "%${it.trim()}%")
                    }
                    filter.listingType?.let {
                        eq("listing_type", it.name.lowercase())
                    }
                    filter.propertyType?.let {
                        eq("property_type", it.name.lowercase())
                    }
                    filter.minPrice?.let {
                        gte("price", it)
                    }
                    filter.maxPrice?.let {
                        lte("price", it)
                    }
                    filter.minAreaSqm?.let {
                        gte("area_sqm", it)
                    }
                    filter.maxAreaSqm?.let {
                        lte("area_sqm", it)
                    }
                    filter.roomCount?.takeIf { it.isNotBlank() }?.let {
                        eq("room_count", it.trim())
                    }
                    filter.heatingType?.takeIf { it.isNotBlank() }?.let {
                        ilike("heating_type", "%${it.trim()}%")
                    }
                    filter.maxBuildingAge?.let {
                        lte("building_age", it)
                    }
                    if (filter.onlyWith360Tour) {
                        filterNot("tour_360_url", FilterOperator.IS, null)
                    }
                    filter.searchQuery?.takeIf { it.isNotBlank() }?.let { query ->
                        val pattern = "%${query.trim()}%"
                        or {
                            ilike("title", pattern)
                            ilike("district", pattern)
                            ilike("city", pattern)
                        }
                    }
                }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Listing>()
    }

    // 2. Tek bir ilanın detayını ID ile getir
    suspend fun getListingById(listingId: String): Result<Listing?> = runCatching {
        client.from("listings")
            .select {
                filter {
                    eq("id", listingId)
                }
            }
            .decodeSingleOrNull<Listing>()
    }

    // 3. Bir ilanın tüm fotoğraflarını sırasıyla getir
    suspend fun getListingImages(listingId: String): Result<List<ListingImage>> = runCatching {
        client.from("listing_images")
            .select {
                filter {
                    eq("listing_id", listingId)
                }
                order("display_order", Order.ASCENDING)
            }
            .decodeList<ListingImage>()
    }

    // 3b. Tüm ilan fotoğraflarını ana sayfa için tek sorguda getir
    suspend fun getAllListingImages(): Result<List<ListingImage>> = runCatching {
        client.from("listing_images")
            .select {
                order("display_order", Order.ASCENDING)
            }
            .decodeList<ListingImage>()
    }

    // 4. Giriş yapmış satıcının kendi tüm ilanlarını getir
    suspend fun getMyListings(): Result<List<Listing>> = runCatching {
        val userId = client.auth.currentUserOrNull()?.id
            ?: error("Oturum açık değil")

        client.from("listings")
            .select {
                filter {
                    eq("seller_id", userId)
                }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Listing>()
    }

    // 4b. Satıcının geçmiş (satılmış / kiralanmış) ilanlarını getir
    suspend fun getArchivedListings(): Result<List<Listing>> = runCatching {
        val userId = client.auth.currentUserOrNull()?.id
            ?: error("Oturum açık değil")

        client.from("listings")
            .select {
                filter {
                    eq("seller_id", userId)
                    or {
                        eq("status", "sold")
                        eq("status", "rented")
                    }
                }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Listing>()
    }
    // 5. Yeni ilan oluştur (+ varsa fotoğraflarını Storage ve DB'ye kaydet)
    suspend fun createListing(
        listing: Listing,
        imageBytesList: List<ByteArray> = emptyList()
    ): Result<Listing> = runCatching {
        val userId = client.auth.currentUserOrNull()?.id
            ?: error("İlan eklemek için giriş yapmalısınız")

        val listingToInsert = listing.copy(id = null, sellerId = userId)

        val createdListing = client.from("listings")
            .insert(listingToInsert) {
                select()
            }
            .decodeSingle<Listing>()

        val createdId = createdListing.id ?: error("İlan ID alınamadı")

        if (imageBytesList.isNotEmpty()) {
            val imageRecords = imageBytesList.mapIndexed { index, bytes ->
                val url = storageRepository.uploadListingImage(createdId, bytes).getOrThrow()
                ListingImageInsert(
                    listingId = createdId,
                    imageUrl = url,
                    displayOrder = index,
                    isCover = index == 0
                )
            }
            client.from("listing_images").insert(imageRecords)
        }

        createdListing
    }

    // 6. İlan durumunu değiştir (ACTIVE / SOLD / RENTED)
    suspend fun updateListingStatus(
        listingId: String,
        status: ListingStatus
    ): Result<Unit> = runCatching {
        client.from("listings")
            .update({
                set("status", status.name.lowercase())
            }) {
                filter {
                    eq("id", listingId)
                }
            }
    }

    // 6b. Aktif bir ilanı güncelle (bilgiler + fotoğraf ekleme/silme)
    suspend fun updateListing(
        listingId: String,
        updatedListing: Listing,
        keptImageUrls: List<String>,
        newImageBytesList: List<ByteArray> = emptyList()
    ): Result<Listing> = runCatching {
        val updated = client.from("listings")
            .update({
                set("title", updatedListing.title)
                set("description", updatedListing.description)
                set("price", updatedListing.price)
                set("listing_type", updatedListing.listingType.name.lowercase())
                set("property_type", updatedListing.propertyType.name.lowercase())
                set("room_count", updatedListing.roomCount)
                set("area_sqm", updatedListing.areaSqm)
                set("floor", updatedListing.floor)
                set("building_age", updatedListing.buildingAge)
                set("balcony_count", updatedListing.balconyCount)
                set("heating_type", updatedListing.heatingType)
                set("city", updatedListing.city)
                set("district", updatedListing.district)
                set("neighborhood", updatedListing.neighborhood)
                set("tour_360_url", updatedListing.tour360Url)
            }) {
                filter { eq("id", listingId) }
                select()
            }
            .decodeSingle<Listing>()

        // Kullanıcının sildiği eski fotoğrafları hem DB'den hem Storage'dan temizle
        val existingImages = getListingImages(listingId).getOrDefault(emptyList())
        val removedImages = existingImages.filter { it.imageUrl !in keptImageUrls }
        removedImages.forEach { img ->
            img.id?.let { imgId ->
                client.from("listing_images").delete { filter { eq("id", imgId) } }
            }
            storageRepository.deleteListingImage(img.imageUrl)
        }

        // Yeni seçilen fotoğrafları yükle ve DB'ye kaydet
        if (newImageBytesList.isNotEmpty()) {
            val startOrder = keptImageUrls.size
            val newRecords = newImageBytesList.mapIndexed { index, bytes ->
                val url = storageRepository.uploadListingImage(listingId, bytes).getOrThrow()
                ListingImageInsert(
                    listingId = listingId,
                    imageUrl = url,
                    displayOrder = startOrder + index,
                    isCover = (startOrder == 0 && index == 0)
                )
            }
            client.from("listing_images").insert(newRecords)
        }

        updated
    }

    // 7. İlanı sil (CASCADE sayesinde fotoğraflar/favoriler/randevular da temizlenir)
    suspend fun deleteListing(listingId: String): Result<Unit> = runCatching {
        client.from("listings")
            .delete {
                filter {
                    eq("id", listingId)
                }
            }
    }
}