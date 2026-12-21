package com.mekan360.app.ui.appointment

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mekan360.app.data.model.Appointment
import com.mekan360.app.data.model.AppointmentStatus
import com.mekan360.app.data.model.MeetingType
import com.mekan360.app.data.model.Profile
import com.mekan360.app.model.AppCurrency
import com.mekan360.app.model.Listing
import com.mekan360.app.model.UserRole
import com.mekan360.app.model.formatListingPrice
import com.mekan360.app.model.sampleListings
import com.mekan360.app.ui.theme.*

private val StatusApprovedBg: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF143524) else Color(0xFFDCFCE7)
private val StatusApprovedText: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF86EFAC) else Color(0xFF166534)
private val StatusPendingBg: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF3B2A12) else Color(0xFFFEF3C7)
private val StatusPendingText: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFFCD34D) else Color(0xFF92400E)
private val StatusRejectedBg: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF3D191B) else Color(0xFFFEE2E2)
private val StatusRejectedText: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFFCA5A5) else Color(0xFF991B1B)

private enum class AppointmentFilter(val label: String) {
    ALL("Tümü"),
    PENDING("Onay Bekleyen"),
    APPROVED("Onaylandı"),
    CLOSED("Reddedildi / İptal")
}

private data class PendingStatusAction(
    val appointmentId: String,
    val targetStatus: AppointmentStatus,
    val title: String,
    val message: String,
    val confirmLabel: String,
    val isDestructive: Boolean
)

@Composable
fun AppointmentsScreen(
    userRole: UserRole = UserRole.USER,
    appointments: List<Appointment> = emptyList(),
    profilesById: Map<String, Profile> = emptyMap(),
    listingsById: Map<String, Listing> = emptyMap(),
    currency: AppCurrency = AppCurrency.TRY,
    isLoading: Boolean = false,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    successMessage: String? = null,
    onBackClick: () -> Unit = {},
    onRefreshClick: () -> Unit = {},
    onListingClick: (Listing) -> Unit = {},
    onUpdateStatus: (appointmentId: String, status: AppointmentStatus) -> Unit = { _, _ -> },
    onClearMessages: () -> Unit = {}
) {
    val isAdmin = userRole == UserRole.ADMIN
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf(AppointmentFilter.ALL) }
    var pendingAction by remember { mutableStateOf<PendingStatusAction?>(null) }

    val filteredAppointments = remember(appointments, selectedFilter) {
        when (selectedFilter) {
            AppointmentFilter.ALL -> appointments
            AppointmentFilter.PENDING -> appointments.filter { it.status == AppointmentStatus.PENDING }
            AppointmentFilter.APPROVED -> appointments.filter { it.status == AppointmentStatus.APPROVED }
            AppointmentFilter.CLOSED -> appointments.filter {
                it.status == AppointmentStatus.REJECTED || it.status == AppointmentStatus.CANCELLED
            }
        }
    }

    Scaffold(
        containerColor = SurfaceMuted,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackGroundWhite)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "← Geri",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMuted,
                        modifier = Modifier
                            .clickable { onBackClick() }
                            .padding(vertical = 4.dp)
                    )

                    Text(
                        text = if (isAdmin) "Randevu Talepleri" else "Randevularım",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain
                    )

                    Text(
                        text = "Yenile",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandTerracotta,
                        modifier = Modifier
                            .clickable(enabled = !isLoading) {
                                onClearMessages()
                                onRefreshClick()
                            }
                            .padding(vertical = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppointmentFilter.entries.forEach { filter ->
                        val isSelected = selectedFilter == filter
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) BrandInk else BackGroundWhite,
                            border = if (isSelected) null else BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text(
                                text = filter.label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) Color.White else TextMain,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BorderSubtle)
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (successMessage != null) {
                item {
                    Surface(
                        color = StatusApprovedBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = successMessage,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = StatusApprovedText,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "✕",
                                fontSize = 14.sp,
                                color = StatusApprovedText,
                                modifier = Modifier
                                    .clickable { onClearMessages() }
                                    .padding(start = 10.dp)
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                item {
                    Surface(
                        color = StatusRejectedBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = errorMessage,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = StatusRejectedText,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "✕",
                                fontSize = 14.sp,
                                color = StatusRejectedText,
                                modifier = Modifier
                                    .clickable { onClearMessages() }
                                    .padding(start = 10.dp)
                            )
                        }
                    }
                }
            }

            if (isLoading && appointments.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BrandInk)
                    }
                }
            } else if (filteredAppointments.isEmpty()) {
                item {
                    Surface(
                        color = BackGroundWhite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 40.dp, horizontal = 24.dp)
                        ) {
                            Text(
                                text = if (isAdmin) {
                                    "Bu kategoride randevu talebi yok."
                                } else {
                                    "Bu kategoride randevunuz bulunmuyor."
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextMain
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isAdmin) {
                                    "İlanlarınıza gelen randevu talepleri burada listelenir."
                                } else {
                                    "İlan detay sayfasından tarih ve saat seçerek kolayca randevu alabilirsiniz."
                                },
                                fontSize = 13.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredAppointments,
                    key = { it.id ?: "${it.listingId}_${it.appointmentAt}" }
                ) { appointment ->
                    val listing = listingsById[appointment.listingId]
                    val counterpartyProfile = if (isAdmin) {
                        profilesById[appointment.buyerId]
                    } else {
                        profilesById[appointment.sellerId]
                    }

                    AppointmentCard(
                        appointment = appointment,
                        listing = listing,
                        currency = currency,
                        counterpartyProfile = counterpartyProfile,
                        isAdmin = isAdmin,
                        isSubmitting = isSubmitting,
                        onListingClick = { listing?.let(onListingClick) },
                        onCallClick = { phone ->
                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                            runCatching { context.startActivity(dialIntent) }
                        },
                        onApproveClick = {
                            val id = appointment.id ?: return@AppointmentCard
                            pendingAction = PendingStatusAction(
                                appointmentId = id,
                                targetStatus = AppointmentStatus.APPROVED,
                                title = "Randevuyu Onayla",
                                message = "Randevuyu onayladığınızda iletişim bilgileriniz alıcı ile paylaşılacaktır. Onaylamak istiyor musunuz?",
                                confirmLabel = "Evet, Onayla",
                                isDestructive = false
                            )
                        },
                        onRejectClick = {
                            val id = appointment.id ?: return@AppointmentCard
                            pendingAction = PendingStatusAction(
                                appointmentId = id,
                                targetStatus = AppointmentStatus.REJECTED,
                                title = "Randevuyu Reddet",
                                message = "Bu randevu talebini reddetmek istediğinize emin misiniz?",
                                confirmLabel = "Reddet",
                                isDestructive = true
                            )
                        },
                        onCancelClick = {
                            val id = appointment.id ?: return@AppointmentCard
                            pendingAction = PendingStatusAction(
                                appointmentId = id,
                                targetStatus = AppointmentStatus.CANCELLED,
                                title = "Randevuyu İptal Et",
                                message = "Bu randevuyu iptal etmek istediğinize emin misiniz?",
                                confirmLabel = "Evet, İptal Et",
                                isDestructive = true
                            )
                        }
                    )
                }
            }
        }
    }

    val action = pendingAction
    if (action != null) {
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            containerColor = BackGroundWhite,
            title = {
                Text(
                    text = action.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
            },
            text = {
                Text(
                    text = action.message,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = TextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingAction = null
                        onUpdateStatus(action.appointmentId, action.targetStatus)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (action.isDestructive) DangerRed else BrandInk,
                        contentColor = Color.White
                    )
                ) {
                    Text(action.confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAction = null }) {
                    Text("Vazgeç", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun AppointmentCard(
    appointment: Appointment,
    listing: Listing?,
    currency: AppCurrency,
    counterpartyProfile: Profile?,
    isAdmin: Boolean,
    isSubmitting: Boolean,
    onListingClick: () -> Unit,
    onCallClick: (String) -> Unit,
    onApproveClick: () -> Unit,
    onRejectClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val (dateText, timeText) = remember(appointment.appointmentAt) {
        formatAppointmentDateTime(appointment.appointmentAt)
    }

    val (badgeBg, badgeText) = when (appointment.status) {
        AppointmentStatus.APPROVED -> StatusApprovedBg to StatusApprovedText
        AppointmentStatus.PENDING -> StatusPendingBg to StatusPendingText
        AppointmentStatus.REJECTED -> StatusRejectedBg to StatusRejectedText
        AppointmentStatus.CANCELLED -> SurfaceMuted to TextMuted
    }

    val contactPhone = counterpartyProfile?.phone?.takeIf { it.isNotBlank() }
    val canShowContactPhone = contactPhone != null &&
            (isAdmin || appointment.status == AppointmentStatus.APPROVED)

    Surface(
        color = BackGroundWhite,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Üst Satır: Randevu Kodu + Durum Rozeti
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = appointment.appointmentCode?.takeIf { it.isNotBlank() } ?: "Randevu",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMuted
                )

                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = appointment.status.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // İlan Bilgisi (Tıklanabilir)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = listing != null) { onListingClick() }
            ) {
                Text(
                    text = listing?.title ?: "İlan kaydı bulunamadı",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (listing != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    val location = listOf(listing.district, listing.city)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                    val formattedPrice = formatListingPrice(listing.priceValue, listing.type, currency)
                    Text(
                        text = "$formattedPrice  ·  $location",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = BrandTerracotta
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BorderSubtle)
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Tarih / Saat / Görüşme Türü
            AppointmentMetaRow(
                label = "Tarih & Saat",
                value = if (timeText.isNotBlank()) "$dateText · $timeText" else dateText
            )
            Spacer(modifier = Modifier.height(6.dp))
            AppointmentMetaRow(
                label = "Görüşme Türü",
                value = appointment.meetingType.label
            )
            Spacer(modifier = Modifier.height(6.dp))
            AppointmentMetaRow(
                label = if (isAdmin) "Talep Eden" else "İlan Sahibi",
                value = counterpartyProfile?.fullName?.takeIf { it.isNotBlank() }
                    ?: if (isAdmin) "Kullanıcı" else "Yetkili Danışman"
            )

            // Onaylanan randevularda (veya Satıcıde) telefon bilgisi ve arama kısayolu
            if (canShowContactPhone && contactPhone != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = SurfaceMuted,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "İletişim Numarası",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                            Text(
                                text = contactPhone,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMain
                            )
                        }
                        Surface(
                            onClick = { onCallClick(contactPhone) },
                            color = BrandInk,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Ara",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            } else if (!isAdmin && appointment.status == AppointmentStatus.PENDING) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "İletişim bilgileri randevunuz onaylandığında burada görünecektir.",
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }

            // Not
            if (!appointment.note.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = SurfaceMuted,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Not",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = appointment.note,
                            fontSize = 13.sp,
                            color = TextMain,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Rol Bazlı Aksiyon Butonları
            val showAdminPendingActions = isAdmin && appointment.status == AppointmentStatus.PENDING
            val showCancelAction = (!isAdmin && (appointment.status == AppointmentStatus.PENDING || appointment.status == AppointmentStatus.APPROVED)) ||
                    (isAdmin && appointment.status == AppointmentStatus.APPROVED)

            if (showAdminPendingActions || showCancelAction) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showAdminPendingActions) {
                        OutlinedButton(
                            onClick = onRejectClick,
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Text(
                                text = "Reddet",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = onApproveClick,
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandInk,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Text(
                                text = "Onayla",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (showCancelAction) {
                        OutlinedButton(
                            onClick = onCancelClick,
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Text(
                                text = "Randevuyu İptal Et",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppointmentMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = TextMuted
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = TextMain
        )
    }
}

@Preview(name = "Randevularım - Kullanıcı", showBackground = true, showSystemUi = true)
@Composable
fun AppointmentsUserPreview() {
    val sample = sampleListings.first()
    Mekan360Theme {
        AppointmentsScreen(
            userRole = UserRole.USER,
            appointments = listOf(
                Appointment(
                    id = "1",
                    listingId = sample.id,
                    buyerId = "b1",
                    sellerId = "s1",
                    appointmentAt = "2026-12-20T14:00:00+03:00",
                    meetingType = MeetingType.IN_PERSON,
                    appointmentCode = "MK-10248",
                    note = "Öğleden sonra evi yerinde görmek istiyorum.",
                    status = AppointmentStatus.PENDING
                )
            ),
            listingsById = mapOf(sample.id to sample)
        )
    }
}