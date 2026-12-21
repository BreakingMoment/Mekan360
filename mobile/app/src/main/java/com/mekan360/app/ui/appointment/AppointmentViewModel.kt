package com.mekan360.app.ui.appointment

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mekan360.app.data.model.Appointment
import com.mekan360.app.data.model.AppointmentStatus
import com.mekan360.app.data.model.MeetingType
import com.mekan360.app.data.model.Profile
import com.mekan360.app.data.repository.AppointmentRepository
import com.mekan360.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class AppointmentUiState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val appointments: List<Appointment> = emptyList(),
    val bookedSlotKeys: Set<String> = emptySet(),
    val profilesById: Map<String, Profile> = emptyMap(),
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class AppointmentViewModel(
    private val appointmentRepository: AppointmentRepository = AppointmentRepository(),
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppointmentUiState())
    val uiState: StateFlow<AppointmentUiState> = _uiState.asStateFlow()

    fun loadAppointments() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            appointmentRepository.getMyAppointments()
                .onSuccess { list ->
                    val userIds = list.flatMap { listOf(it.buyerId, it.sellerId) }
                        .filter { it.isNotBlank() }
                        .distinct()

                    val profiles = if (userIds.isEmpty()) {
                        emptyMap()
                    } else {
                        authRepository.getProfilesByIds(userIds).getOrDefault(emptyMap())
                    }

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            appointments = list,
                            profilesById = profiles
                        )
                    }
                }
                .onFailure { error ->
                    Log.e("AppointmentViewModel", "Randevular yuklenemedi", error)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = mapError(error)
                        )
                    }
                }
        }
    }

    fun createAppointment(
        listingId: String,
        sellerId: String,
        appointmentAtIso: String,
        meetingType: MeetingType,
        note: String?,
        onSuccess: (Appointment) -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSubmitting = true, errorMessage = null, successMessage = null)
            }

            appointmentRepository.createAppointment(
                listingId = listingId,
                sellerId = sellerId,
                appointmentAt = appointmentAtIso,
                meetingType = meetingType,
                note = note
            )
                .onSuccess { created ->
                    val codePart = created.appointmentCode?.let { " ($it)" }.orEmpty()
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Randevu talebiniz oluşturuldu$codePart."
                        )
                    }
                    loadAppointments()
                    onSuccess(created)
                }
                .onFailure { error ->
                    Log.e("AppointmentViewModel", "Randevu olusturulamadi", error)
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = mapError(error)
                        )
                    }
                }
        }
    }

    fun updateAppointmentStatus(
        appointmentId: String,
        newStatus: AppointmentStatus
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }

            appointmentRepository.updateAppointmentStatus(appointmentId, newStatus)
                .onSuccess {
                    val info = when (newStatus) {
                        AppointmentStatus.APPROVED -> "Randevu talebi onaylandı."
                        AppointmentStatus.REJECTED -> "Randevu talebi reddedildi."
                        AppointmentStatus.CANCELLED -> "Randevu iptal edildi."
                        AppointmentStatus.PENDING -> "Randevu durumu güncellendi."
                    }
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = info
                        )
                    }
                    loadAppointments()
                }
                .onFailure { error ->
                    Log.e("AppointmentViewModel", "Randevu durumu guncellenemedi", error)
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = mapError(error)
                        )
                    }
                }
        }
    }

    fun loadBookedSlotsForListing(listingId: String) {
        viewModelScope.launch {
            val localActive = _uiState.value.appointments.filter {
                it.listingId == listingId &&
                        (it.status == AppointmentStatus.PENDING || it.status == AppointmentStatus.APPROVED)
            }
            val remoteActive = appointmentRepository.getActiveAppointmentsForListing(listingId)
                .getOrDefault(emptyList())
            val slotKeys = (localActive + remoteActive)
                .mapNotNull { extractLocalSlotKey(it.appointmentAt) }
                .toSet()
            _uiState.update { it.copy(bookedSlotKeys = slotKeys) }
        }
    }

    fun clearAppointments() {
        _uiState.value = AppointmentUiState()
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    private fun mapError(error: Throwable): String {
        val raw = error.message.orEmpty()
        return when {
            raw.contains("zaten aktif bir randevu", ignoreCase = true) ->
                raw

            raw.contains("duplicate key", ignoreCase = true) ||
                    raw.contains("23505", ignoreCase = true) ->
                "Bu tarih ve saat dolu. Lütfen farklı bir saat seçin."

            raw.contains("giriş yapmalısınız", ignoreCase = true) ||
                    raw.contains("Oturum açık değil", ignoreCase = true) ->
                "Bu işlem için hesabınıza giriş yapmalısınız."

            raw.contains("permission denied", ignoreCase = true) ||
                    raw.contains("row-level security", ignoreCase = true) ->
                "Bu randevu işlemi için yetkiniz bulunmuyor."

            raw.contains("Unable to resolve host", ignoreCase = true) ||
                    raw.contains("timeout", ignoreCase = true) ->
                "Sunucuya ulaşılamadı. İnternet bağlantınızı kontrol edin."

            else -> "Randevu işlemi sırasında bir hata oluştu. Lütfen tekrar deneyin."
        }
    }
}

/**
 * Seçilen tarih ve saati Supabase timestamptz (ISO-8601) formatına çevirir.
 * Örn: "2026-12-20T14:00:00+03:00"
 */
fun buildAppointmentIsoString(
    year: Int,
    monthZeroBased: Int,
    dayOfMonth: Int,
    hour24: Int,
    minute: Int = 0
): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, dayOfMonth)
        set(Calendar.HOUR_OF_DAY, hour24)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    val baseFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    baseFormat.timeZone = calendar.timeZone

    val offsetMillis = calendar.get(Calendar.ZONE_OFFSET) + calendar.get(Calendar.DST_OFFSET)
    val sign = if (offsetMillis >= 0) "+" else "-"
    val absMinutes = kotlin.math.abs(offsetMillis) / (60 * 1000)
    val offsetHours = absMinutes / 60
    val offsetMins = absMinutes % 60
    val offsetStr = String.format(Locale.US, "%s%02d:%02d", sign, offsetHours, offsetMins)

    return baseFormat.format(calendar.time) + offsetStr
}

/**
 * Supabase'den dönen ISO-8601 timestamptz metnini yerel saatte (Tarih, Saat) ikilisine çevirir.
 */
fun formatAppointmentDateTime(isoString: String): Pair<String, String> {
    val parsedDate = parseIsoTimestamp(isoString) ?: return isoString.take(10) to ""
    val trLocale = Locale.forLanguageTag("tr-TR")
    val dateFormat = SimpleDateFormat("d MMM yyyy, EEEE", trLocale).apply {
        timeZone = TimeZone.getDefault()
    }
    val timeFormat = SimpleDateFormat("HH:mm", trLocale).apply {
        timeZone = TimeZone.getDefault()
    }
    return dateFormat.format(parsedDate) to timeFormat.format(parsedDate)
}

/**
 * ISO-8601 timestamptz metnini yerel saatte "yyyy-MM-dd_HH" slot anahtarına çevirir.
 */
fun extractLocalSlotKey(isoString: String): String? {
    val parsedDate = parseIsoTimestamp(isoString) ?: return null
    val slotFormat = SimpleDateFormat("yyyy-MM-dd_HH", Locale.US).apply {
        timeZone = TimeZone.getDefault()
    }
    return slotFormat.format(parsedDate)
}

private fun parseIsoTimestamp(raw: String): Date? {
    val cleaned = raw.trim()
        .replace(Regex("\\.\\d+"), "")
        .let { value ->
            when {
                value.endsWith("Z", ignoreCase = true) -> value.dropLast(1) + "+0000"
                Regex("[+-]\\d{2}:\\d{2}$").containsMatchIn(value) ->
                    value.replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
                else -> value
            }
        }

    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ssZ",
        "yyyy-MM-dd HH:mm:ssZ",
        "yyyy-MM-dd'T'HH:mm:ss"
    )

    for (pattern in patterns) {
        val result = runCatching {
            SimpleDateFormat(pattern, Locale.US).parse(cleaned)
        }.getOrNull()
        if (result != null) return result
    }
    return null
}