package com.mekan360.app.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class ProvinceItem(val id: Int, val name: String)

@Serializable
data class DistrictItem(val id: Int, val name: String)

@Serializable
data class NeighborhoodItem(val id: Int, val name: String)

@Serializable
private data class TurkiyeApiListResponse<T>(
    val data: List<T> = emptyList()
)

@Serializable
private data class TurkiyeApiV1ProvinceWrapper(
    val data: TurkiyeApiV1ProvinceData? = null
)

@Serializable
private data class TurkiyeApiV1ProvinceData(
    val districts: List<DistrictItem> = emptyList()
)

@Serializable
private data class TurkiyeApiV1DistrictWrapper(
    val data: TurkiyeApiV1DistrictData? = null
)

@Serializable
private data class TurkiyeApiV1DistrictData(
    val neighborhoods: List<NeighborhoodItem> = emptyList()
)

class LocationRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val trCollator = Collator.getInstance(Locale.forLanguageTag("tr-TR"))

    private val districtsCache = ConcurrentHashMap<Int, List<DistrictItem>>()
    private val neighborhoodsCache = ConcurrentHashMap<Int, List<NeighborhoodItem>>()

    fun getProvinces(): List<ProvinceItem> = ALL_PROVINCES

    fun findProvinceByName(name: String): ProvinceItem? =
        ALL_PROVINCES.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    suspend fun getDistricts(provinceId: Int): List<DistrictItem> {
        districtsCache[provinceId]?.let { return it }

        val fetched = withContext(Dispatchers.IO) {
            fetchV2Districts(provinceId)
                ?: fetchV1Districts(provinceId)
                ?: FALLBACK_DISTRICTS[provinceId].orEmpty()
        }

        val sorted = fetched.sortedWith(compareBy(trCollator) { it.name })
        if (sorted.isNotEmpty()) {
            districtsCache[provinceId] = sorted
        }
        return sorted
    }

    suspend fun getNeighborhoods(districtId: Int): List<NeighborhoodItem> {
        if (districtId <= 0) return emptyList()
        neighborhoodsCache[districtId]?.let { return it }

        val fetched = withContext(Dispatchers.IO) {
            fetchV2Neighborhoods(districtId)
                ?: fetchV1Neighborhoods(districtId)
                ?: emptyList()
        }

        val sorted = fetched.sortedWith(compareBy(trCollator) { it.name })
        if (sorted.isNotEmpty()) {
            neighborhoodsCache[districtId] = sorted
        }
        return sorted
    }

    private fun fetchV2Districts(provinceId: Int): List<DistrictItem>? = runCatching {
        val body = httpGet(
            "https://api.turkiyeapi.dev/v2/provinces/$provinceId/districts?fields=id,name&limit=200"
        ) ?: return null
        json.decodeFromString<TurkiyeApiListResponse<DistrictItem>>(body).data
            .takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun fetchV1Districts(provinceId: Int): List<DistrictItem>? = runCatching {
        val body = httpGet("https://turkiyeapi.dev/api/v1/provinces/$provinceId") ?: return null
        json.decodeFromString<TurkiyeApiV1ProvinceWrapper>(body).data?.districts
            ?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun fetchV2Neighborhoods(districtId: Int): List<NeighborhoodItem>? = runCatching {
        val body = httpGet(
            "https://api.turkiyeapi.dev/v2/districts/$districtId/neighborhoods?fields=id,name&limit=500"
        ) ?: return null
        json.decodeFromString<TurkiyeApiListResponse<NeighborhoodItem>>(body).data
            .takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun fetchV1Neighborhoods(districtId: Int): List<NeighborhoodItem>? = runCatching {
        val body = httpGet("https://turkiyeapi.dev/api/v1/districts/$districtId") ?: return null
        json.decodeFromString<TurkiyeApiV1DistrictWrapper>(body).data?.neighborhoods
            ?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun httpGet(urlString: String): String? {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5000
            readTimeout = 5000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (connection.responseCode in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        // Türkiye'nin tüm 81 ili (resmi plaka kodlarıyla, alfabetik sıralı)
        val ALL_PROVINCES: List<ProvinceItem> = listOf(
            ProvinceItem(1, "Adana"),
            ProvinceItem(2, "Adıyaman"),
            ProvinceItem(3, "Afyonkarahisar"),
            ProvinceItem(4, "Ağrı"),
            ProvinceItem(68, "Aksaray"),
            ProvinceItem(5, "Amasya"),
            ProvinceItem(6, "Ankara"),
            ProvinceItem(7, "Antalya"),
            ProvinceItem(75, "Ardahan"),
            ProvinceItem(8, "Artvin"),
            ProvinceItem(9, "Aydın"),
            ProvinceItem(10, "Balıkesir"),
            ProvinceItem(74, "Bartın"),
            ProvinceItem(72, "Batman"),
            ProvinceItem(69, "Bayburt"),
            ProvinceItem(11, "Bilecik"),
            ProvinceItem(12, "Bingöl"),
            ProvinceItem(13, "Bitlis"),
            ProvinceItem(14, "Bolu"),
            ProvinceItem(15, "Burdur"),
            ProvinceItem(16, "Bursa"),
            ProvinceItem(17, "Çanakkale"),
            ProvinceItem(18, "Çankırı"),
            ProvinceItem(19, "Çorum"),
            ProvinceItem(20, "Denizli"),
            ProvinceItem(21, "Diyarbakır"),
            ProvinceItem(81, "Düzce"),
            ProvinceItem(22, "Edirne"),
            ProvinceItem(23, "Elazığ"),
            ProvinceItem(24, "Erzincan"),
            ProvinceItem(25, "Erzurum"),
            ProvinceItem(26, "Eskişehir"),
            ProvinceItem(27, "Gaziantep"),
            ProvinceItem(28, "Giresun"),
            ProvinceItem(29, "Gümüşhane"),
            ProvinceItem(30, "Hakkari"),
            ProvinceItem(31, "Hatay"),
            ProvinceItem(76, "Iğdır"),
            ProvinceItem(32, "Isparta"),
            ProvinceItem(34, "İstanbul"),
            ProvinceItem(35, "İzmir"),
            ProvinceItem(46, "Kahramanmaraş"),
            ProvinceItem(78, "Karabük"),
            ProvinceItem(70, "Karaman"),
            ProvinceItem(36, "Kars"),
            ProvinceItem(37, "Kastamonu"),
            ProvinceItem(38, "Kayseri"),
            ProvinceItem(79, "Kilis"),
            ProvinceItem(71, "Kırıkkale"),
            ProvinceItem(39, "Kırklareli"),
            ProvinceItem(40, "Kırşehir"),
            ProvinceItem(41, "Kocaeli"),
            ProvinceItem(42, "Konya"),
            ProvinceItem(43, "Kütahya"),
            ProvinceItem(44, "Malatya"),
            ProvinceItem(45, "Manisa"),
            ProvinceItem(47, "Mardin"),
            ProvinceItem(33, "Mersin"),
            ProvinceItem(48, "Muğla"),
            ProvinceItem(49, "Muş"),
            ProvinceItem(50, "Nevşehir"),
            ProvinceItem(51, "Niğde"),
            ProvinceItem(52, "Ordu"),
            ProvinceItem(80, "Osmaniye"),
            ProvinceItem(53, "Rize"),
            ProvinceItem(54, "Sakarya"),
            ProvinceItem(55, "Samsun"),
            ProvinceItem(63, "Şanlıurfa"),
            ProvinceItem(56, "Siirt"),
            ProvinceItem(57, "Sinop"),
            ProvinceItem(73, "Şırnak"),
            ProvinceItem(58, "Sivas"),
            ProvinceItem(59, "Tekirdağ"),
            ProvinceItem(60, "Tokat"),
            ProvinceItem(61, "Trabzon"),
            ProvinceItem(62, "Tunceli"),
            ProvinceItem(64, "Uşak"),
            ProvinceItem(65, "Van"),
            ProvinceItem(77, "Yalova"),
            ProvinceItem(66, "Yozgat"),
            ProvinceItem(67, "Zonguldak")
        )

        // İnternet kesilirse bile başlıca şehirlerin ilçeleri çevrimdışı çalışsın
        private val FALLBACK_DISTRICTS: Map<Int, List<DistrictItem>> = mapOf(
            38 to listOf(
                "Akkışla", "Bünyan", "Develi", "Felahiye", "Hacılar", "İncesu",
                "Kocasinan", "Melikgazi", "Özvatan", "Pınarbaşı", "Sarıoğlan",
                "Sarız", "Talas", "Tomarza", "Yahyalı", "Yeşilhisar"
            ).mapIndexed { i, n -> DistrictItem(-(3800 + i), n) },
            6 to listOf(
                "Altındağ", "Çankaya", "Etimesgut", "Gölbaşı", "Keçiören",
                "Mamak", "Pursaklar", "Sincan", "Yenimahalle"
            ).mapIndexed { i, n -> DistrictItem(-(600 + i), n) },
            34 to listOf(
                "Ataşehir", "Avcılar", "Bağcılar", "Bahçelievler", "Bakırköy",
                "Başakşehir", "Beşiktaş", "Beykoz", "Beylikdüzü", "Beyoğlu",
                "Esenyurt", "Eyüpsultan", "Fatih", "Kadıköy", "Kartal",
                "Küçükçekmece", "Maltepe", "Pendik", "Sarıyer", "Şişli",
                "Tuzla", "Ümraniye", "Üsküdar", "Zeytinburnu"
            ).mapIndexed { i, n -> DistrictItem(-(3400 + i), n) },
            35 to listOf(
                "Balçova", "Bayraklı", "Bornova", "Buca", "Çiğli", "Gaziemir",
                "Güzelbahçe", "Karabağlar", "Karşıyaka", "Konak", "Narlıdere", "Urla"
            ).mapIndexed { i, n -> DistrictItem(-(3500 + i), n) }
        )
    }
}
