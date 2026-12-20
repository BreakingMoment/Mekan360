package com.mekan360.app.model

enum class ListingType(val label: String) {
    SALE("Satılık"),
    RENT("Kiralık")
}

data class Listing(
    val id: String,
    val title: String,
    val priceText: String,
    val priceValue: Long,
    val type: ListingType,
    val city: String,
    val district: String,
    val neighborhood: String = "",
    val rooms: String,
    val areaSqm: Int,
    val floor: String,
    val has360Tour: Boolean,
    val tour360Url: String? = null,
    val coverTintHex: Long,
    val photoUris: List<String> = emptyList(),
    val statusLabel: String = "Aktif",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerPhone: String = "",
    val description: String = "",
    val propertyTypeLabel: String = "Daire",
    val buildingAge: Int? = null,
    val balconyCount: Int? = null,
    val heatingType: String = "",
    val address: String = ""
)

val sampleListings = listOf(
    Listing(
        id = "1",
        title = "Mevlana Mah. Geniş Balkonlu 3+1 Daire",
        priceText = "4.650.000 TL",
        priceValue = 4_650_000L,
        type = ListingType.SALE,
        city = "Kayseri",
        district = "Talas",
        rooms = "3+1",
        areaSqm = 155,
        floor = "5.Kat",
        has360Tour = true,
        coverTintHex = 0xFFE6E2DA
    ),
    Listing(
        id = "2",
        title = "Merkezi Konumda Eşyalı 2+1 Residence",
        priceText = "24.000 TL / ay",
        priceValue = 24_000L,
        type = ListingType.RENT,
        city = "Kayseri",
        district = "Melikgazi",
        rooms = "2+1",
        areaSqm = 105,
        floor = "8. Kat",
        has360Tour = true,
        coverTintHex = 0xFFDDE3E6
    ),
    Listing(
        id = "3",
        title = "Bahçeli Müstakil 4+1 Dublex Villa",
        priceText = "11.200.000 TL",
        priceValue = 11_200_000L,
        type = ListingType.SALE,
        city = "Kayseri",
        district = "Kocasinan",
        rooms = "4+1",
        areaSqm = 240,
        floor = "2 Katlı",
        has360Tour = true,
        coverTintHex = 0xFFE2E6DD
    ),
    Listing(
        id = "4",
        title = "Üniversiteye Yakın 1+1 Öğrenci Dairesi",
        priceText = "14.500 TL / ay",
        priceValue = 14_500L,
        type = ListingType.RENT,
        city = "Kayseri",
        district = "Talas",
        rooms = "1+1",
        areaSqm = 65,
        floor = "2. Kat",
        has360Tour = false,
        coverTintHex = 0xFFE8E1DC
    ),
    Listing(
        id = "5",
        title = "Site İçi Otoparklı Sıfır 3+1 Daire",
        priceText = "5.400.000 TL",
        priceValue = 5_400_000L,
        type = ListingType.SALE,
        city = "Ankara",
        district = "Çankaya",
        rooms = "3+1",
        areaSqm = 140,
        floor = "3. Kat",
        has360Tour = true,
        coverTintHex = 0xFFE0E2E8
    )
)
enum class AppCurrency(val label: String, val symbol: String, val tlPerUnit: Double) {
    TRY("TL (₺)", "TL", 1.0),
    USD("USD ($)", "$", 35.0),
    EUR("EUR (€)", "€", 38.0)
}

fun formatListingPrice(
    priceTl: Long,
    type: ListingType,
    currency: AppCurrency
): String {
    val converted = (priceTl / currency.tlPerUnit).toLong().coerceAtLeast(1L)
    val digits = converted.toString()
    val formatted = buildString {
        for (i in digits.indices) {
            append(digits[i])
            val remaining = digits.length - 1 - i
            if (remaining > 0 && remaining % 3 == 0) {
                append('.')
            }
        }
    }
    val base = "$formatted ${currency.symbol}"
    return if (type == ListingType.RENT) "$base / ay" else base
}