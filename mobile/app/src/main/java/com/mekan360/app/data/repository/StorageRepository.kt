package com.mekan360.app.data.repository

import com.mekan360.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.storage.storage
import java.util.UUID

class StorageRepository {

    private val client = SupabaseClientProvider.client

    // 1. Fotoğrafı Storage'a yükle ve herkese açık URL'sini döndür
    suspend fun uploadListingImage(
        listingId: String,
        imageBytes: ByteArray,
        fileExtension: String = "jpg"
    ): Result<String> = runCatching {
        val userId = client.auth.currentUserOrNull()?.id
            ?: error("Fotoğraf yüklemek için giriş yapmalısınız")

        // RLS kuralımız gereği dosya yolu userId ile başlamalı
        val filePath = "$userId/$listingId/${UUID.randomUUID()}.$fileExtension"
        val bucket = client.storage.from(BUCKET_NAME)

        bucket.upload(path = filePath, data = imageBytes) {
            upsert = false
        }

        bucket.publicUrl(filePath)
    }

    // 2. Fotoğrafı URL'sinden Storage'dan sil
    suspend fun deleteListingImage(imageUrl: String): Result<Unit> = runCatching {
        val marker = "/object/public/$BUCKET_NAME/"
        val path = imageUrl.substringAfter(marker, missingDelimiterValue = "")
        require(path.isNotBlank()) { "Geçersiz fotoğraf adresi" }

        client.storage.from(BUCKET_NAME).delete(path)
    }

    companion object {
        private const val BUCKET_NAME = "listing-images"
    }
}