package com.mekan360.app.data.repository

import com.mekan360.app.data.model.Appointment
import com.mekan360.app.data.model.AppointmentStatus
import com.mekan360.app.data.model.MeetingType
import com.mekan360.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class AppointmentInsert(
    @SerialName("listing_id")
    val listingId: String,
    @SerialName("buyer_id")
    val buyerId: String,
    @SerialName("seller_id")
    val sellerId: String,
    @SerialName("appointment_at")
    val appointmentAt: String,
    @SerialName("meeting_type")
    val meetingType: MeetingType,
    val note: String? = null
)

class AppointmentRepository {

    private val client = SupabaseClientProvider.client

    // 1. Yeni randevu talebi oluştur (DB otomatik "MK-xxxxx" kodu ve "pending" durumu üretir)
    suspend fun createAppointment(
        listingId: String,
        sellerId: String,
        appointmentAt: String,
        meetingType: MeetingType = MeetingType.IN_PERSON,
        note: String? = null
    ): Result<Appointment> = runCatching {
        val buyerId = client.auth.currentUserOrNull()?.id
            ?: error("Randevu oluşturmak için giriş yapmalısınız")

        val payload = AppointmentInsert(
            listingId = listingId,
            buyerId = buyerId,
            sellerId = sellerId,
            appointmentAt = appointmentAt,
            meetingType = meetingType,
            note = note?.trim()?.takeIf { it.isNotEmpty() }
        )

        client.from("appointments")
            .insert(payload) {
                select()
            }
            .decodeSingle<Appointment>()
    }

    // 2. Kullanıcının randevularını getir (Alıcı kendi taleplerini, Satıcı gelen talepleri görür)
    suspend fun getMyAppointments(): Result<List<Appointment>> = runCatching {
        val userId = client.auth.currentUserOrNull()?.id
            ?: error("Oturum açık değil")

        client.from("appointments")
            .select {
                filter {
                    or {
                        eq("buyer_id", userId)
                        eq("seller_id", userId)
                    }
                }
                order("appointment_at", Order.ASCENDING)
            }
            .decodeList<Appointment>()
    }

    // 3. Randevu durumunu güncelle (Alıcı: CANCELLED, Satıcı: APPROVED / REJECTED / CANCELLED)
    suspend fun updateAppointmentStatus(
        appointmentId: String,
        status: AppointmentStatus
    ): Result<Unit> = runCatching {
        client.from("appointments")
            .update({
                set("status", status.name.lowercase())
            }) {
                filter {
                    eq("id", appointmentId)
                }
            }
    }
}