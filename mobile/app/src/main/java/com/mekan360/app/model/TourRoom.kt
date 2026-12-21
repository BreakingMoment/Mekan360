package com.mekan360.app.model

import org.json.JSONArray
import org.json.JSONObject

data class TourRoom(
    val name: String,
    val imageUrl: String
)

val demoTourRooms = listOf(
    TourRoom("Salon", "https://pannellum.org/images/bma-0.jpg"),
    TourRoom("Mutfak", "https://pannellum.org/images/alma.jpg"),
    TourRoom("Yatak Odası", "https://pannellum.org/images/jfk.jpg"),
    TourRoom("Balkon", "https://pannellum.org/images/cerro-toco-0.jpg")
)

fun parseTourRooms(raw: String?, fallbackToDemo: Boolean = true): List<TourRoom> {
    if (raw.isNullOrBlank() || raw == "pending-360-tour") {
        return if (fallbackToDemo) demoTourRooms else emptyList()
    }
    val trimmed = raw.trim()
    if (trimmed.startsWith("[")) {
        val parsed = runCatching {
            val arr = JSONArray(trimmed)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").ifBlank { "Oda ${i + 1}" }
                    val url = obj.optString("url")
                    if (url.isNotBlank()) add(TourRoom(name, url))
                }
            }
        }.getOrDefault(emptyList())
        return if (parsed.isNotEmpty()) parsed else if (fallbackToDemo) demoTourRooms else emptyList()
    }
    return listOf(TourRoom("Genel Görünüm", trimmed))
}

fun encodeTourRooms(rooms: List<TourRoom>): String? {
    val valid = rooms.filter { it.imageUrl.isNotBlank() }
    if (valid.isEmpty()) return null
    val arr = JSONArray()
    valid.forEach { room ->
        arr.put(
            JSONObject()
                .put("name", room.name)
                .put("url", room.imageUrl)
        )
    }
    return arr.toString()
}