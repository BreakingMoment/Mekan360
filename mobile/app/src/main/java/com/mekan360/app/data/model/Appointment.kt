package com.mekan360.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class MeetingType(val label: String) {
    @SerialName("in_person")
    IN_PERSON("Yüz Yüze"),

    @SerialName("video")
    VIDEO("Görüntülü")
}

@Serializable
enum class AppointmentStatus(val label: String) {
    @SerialName("pending")
    PENDING("Onay Bekleniyor"),

    @SerialName("approved")
    APPROVED("Onaylandı"),

    @SerialName("rejected")
    REJECTED("Reddedildi"),

    @SerialName("cancelled")
    CANCELLED("İptal Edildi")
}

@Serializable
data class Appointment(
    val id: String? = null,
    @SerialName("listing_id")
    val listingId: String,
    @SerialName("buyer_id")
    val buyerId: String,
    @SerialName("seller_id")
    val sellerId: String,
    @SerialName("appointment_at")
    val appointmentAt: String,
    @SerialName("meeting_type")
    val meetingType: MeetingType = MeetingType.IN_PERSON,
    @SerialName("appointment_code")
    val appointmentCode: String? = null,
    val note: String? = null,
    val status: AppointmentStatus = AppointmentStatus.PENDING,
    @SerialName("created_at")
    val createdAt: String? = null
)