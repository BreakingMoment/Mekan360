package com.mekan360.app.ui.appointment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mekan360.app.data.model.MeetingType
import com.mekan360.app.model.AppCurrency
import com.mekan360.app.model.Listing
import com.mekan360.app.model.formatListingPrice
import com.mekan360.app.model.sampleListings
import com.mekan360.app.ui.components.LocalUriImage
import com.mekan360.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class DayOption(
    val year: Int,
    val monthZeroBased: Int,
    val dayOfMonth: Int,
    val dayNameShort: String,
    val dayNumberText: String,
    val monthShort: String,
    val fullDateLabel: String,
    val isToday: Boolean
)

@Composable
fun CreateAppointmentScreen(
    listing: Listing,
    currency: AppCurrency = AppCurrency.TRY,
    bookedSlotKeys: Set<String> = emptySet(),
    isSubmitting: Boolean = false,
    serverError: String? = null,
    onBackClick: () -> Unit = {},
    onClearError: () -> Unit = {},
    onSubmitAppointment: (appointmentAtIso: String, meetingType: MeetingType, note: String) -> Unit = { _, _, _ -> }
) {
    val timeSlots = remember { listOf(9, 10, 11, 12, 13, 14, 15, 16, 17, 18) }

    val dayOptions = remember {
        val trLocale = Locale.forLanguageTag("tr-TR")
        val shortDayFmt = SimpleDateFormat("EEE", trLocale)
        val shortMonthFmt = SimpleDateFormat("MMM", trLocale)
        val fullFmt = SimpleDateFormat("d MMMM yyyy, EEEE", trLocale)

        List(14) { offset ->
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            DayOption(
                year = cal.get(Calendar.YEAR),
                monthZeroBased = cal.get(Calendar.MONTH),
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                dayNameShort = if (offset == 0) "Bugün" else shortDayFmt.format(cal.time)
                    .replaceFirstChar { it.uppercase(trLocale) },
                dayNumberText = cal.get(Calendar.DAY_OF_MONTH).toString(),
                monthShort = shortMonthFmt.format(cal.time)
                    .replaceFirstChar { it.uppercase(trLocale) },
                fullDateLabel = fullFmt.format(cal.time),
                isToday = offset == 0
            )
        }
    }

    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val hasAvailableSlotToday = remember(currentHour) { timeSlots.any { it > currentHour } }

    var selectedDayIndex by remember { mutableStateOf(if (hasAvailableSlotToday) 0 else 1) }
    var selectedHour by remember { mutableStateOf<Int?>(null) }
    var selectedMeetingType by remember { mutableStateOf(MeetingType.IN_PERSON) }
    var note by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val selectedDay = dayOptions[selectedDayIndex]
    val displayedError = validationError ?: serverError

    LaunchedEffect(selectedDayIndex, bookedSlotKeys) {
        val currentSelection = selectedHour
        if (currentSelection != null) {
            val isPast = selectedDay.isToday && currentSelection <= currentHour
            val slotKey = String.format(
                Locale.US,
                "%04d-%02d-%02d_%02d",
                selectedDay.year,
                selectedDay.monthZeroBased + 1,
                selectedDay.dayOfMonth,
                currentSelection
            )
            if (isPast || slotKey in bookedSlotKeys) {
                selectedHour = null
            }
        }
    }

    val inputColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = BackGroundWhite,
        unfocusedContainerColor = SurfaceMuted,
        focusedBorderColor = BrandInk,
        unfocusedBorderColor = BorderSubtle,
        cursorColor = BrandInk
    )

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
                            .clickable(enabled = !isSubmitting) { onBackClick() }
                            .padding(vertical = 4.dp)
                    )

                    Text(
                        text = "Randevu Al",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain
                    )

                    Spacer(modifier = Modifier.width(44.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BorderSubtle)
                )
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackGroundWhite)
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BorderSubtle)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    val chosenSummaryHour = selectedHour
                    val summaryText = if (chosenSummaryHour != null) {
                        "${selectedDay.fullDateLabel} · ${String.format(Locale.US, "%02d:00", chosenSummaryHour)} · ${selectedMeetingType.label}"
                    } else {
                        "Devam etmek için bir saat seçin"
                    }
                    Text(
                        text = summaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val chosenHour = selectedHour
                            if (chosenHour == null) {
                                validationError = "Lütfen uygun bir randevu saati seçin."
                            } else if (listing.sellerId.isBlank()) {
                                validationError = "Bu ilanın Satıcı bilgisi eksik olduğu için randevu oluşturulamıyor."
                            } else {
                                validationError = null
                                val iso = buildAppointmentIsoString(
                                    year = selectedDay.year,
                                    monthZeroBased = selectedDay.monthZeroBased,
                                    dayOfMonth = selectedDay.dayOfMonth,
                                    hour24 = chosenHour,
                                    minute = 0
                                )
                                onSubmitAppointment(iso, selectedMeetingType, note.trim())
                            }
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandInk,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Randevu Talebi Gönder",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. İlan Özet Kartı
            Surface(
                color = BackGroundWhite,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(listing.coverTintHex))
                    ) {
                        if (listing.photoUris.isNotEmpty()) {
                            LocalUriImage(
                                uriString = listing.photoUris.first(),
                                contentDescription = listing.title,
                                modifier = Modifier.fillMaxSize(),
                                placeholderColor = Color(listing.coverTintHex)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatListingPrice(listing.priceValue, listing.type, currency),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMain
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = listing.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMain,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val locationText = listOf(listing.neighborhood, listing.district, listing.city)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                        Text(
                            text = locationText,
                            fontSize = 12.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 2. Görüşme Türü
            Surface(
                color = BackGroundWhite,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Görüşme Türü",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Mülkü yerinde gezebilir veya görüntülü ön görüşme talep edebilirsiniz.",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MeetingType.entries.forEach { type ->
                            val selected = selectedMeetingType == type
                            Surface(
                                onClick = {
                                    if (!isSubmitting) {
                                        selectedMeetingType = type
                                        validationError = null
                                        onClearError()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) BrandInk else SurfaceMuted,
                                border = if (selected) null else BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = type.label,
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) Color.White else TextMain
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Tarih Seçimi
            Surface(
                color = BackGroundWhite,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 16.dp)) {
                    Text(
                        text = "Tarih Seçin",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dayOptions.forEachIndexed { index, option ->
                            val isSelected = selectedDayIndex == index
                            val isDayDisabled = option.isToday && !hasAvailableSlotToday

                            Surface(
                                onClick = {
                                    if (!isSubmitting && !isDayDisabled) {
                                        selectedDayIndex = index
                                        validationError = null
                                        onClearError()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isSelected -> BrandInk
                                    isDayDisabled -> SurfaceMuted.copy(alpha = 0.5f)
                                    else -> SurfaceMuted
                                },
                                border = if (isSelected) null else BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.width(68.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = option.dayNameShort,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = when {
                                            isSelected -> Color.White.copy(alpha = 0.8f)
                                            isDayDisabled -> TextMuted.copy(alpha = 0.45f)
                                            else -> TextMuted
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = option.dayNumberText,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isSelected -> Color.White
                                            isDayDisabled -> TextMuted.copy(alpha = 0.45f)
                                            else -> TextMain
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = option.monthShort,
                                        fontSize = 11.sp,
                                        color = when {
                                            isSelected -> Color.White.copy(alpha = 0.8f)
                                            isDayDisabled -> TextMuted.copy(alpha = 0.45f)
                                            else -> TextMuted
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Saat Seçimi
            Surface(
                color = BackGroundWhite,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Saat Seçin",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    timeSlots.chunked(3).forEachIndexed { rowIndex, rowHours ->
                        if (rowIndex > 0) Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowHours.forEach { hour ->
                                val slotKey = String.format(
                                    Locale.US,
                                    "%04d-%02d-%02d_%02d",
                                    selectedDay.year,
                                    selectedDay.monthZeroBased + 1,
                                    selectedDay.dayOfMonth,
                                    hour
                                )
                                val isBooked = slotKey in bookedSlotKeys
                                val isPast = selectedDay.isToday && hour <= currentHour
                                val isDisabled = isPast || isBooked
                                val isSelected = selectedHour == hour && !isDisabled
                                Surface(
                                    onClick = {
                                        if (!isSubmitting && !isDisabled) {
                                            selectedHour = hour
                                            validationError = null
                                            onClearError()
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isSelected -> BrandTerracotta
                                        isDisabled -> SurfaceMuted.copy(alpha = 0.45f)
                                        else -> SurfaceMuted
                                    },
                                    border = if (isSelected) null else BorderStroke(1.dp, BorderSubtle),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (isBooked) {
                                                "${String.format(Locale.US, "%02d:00", hour)} · Dolu"
                                            } else {
                                                String.format(Locale.US, "%02d:00", hour)
                                            },
                                            fontSize = if (isBooked) 11.sp else 13.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = when {
                                                isSelected -> Color.White
                                                isBooked -> DangerRed.copy(alpha = 0.75f)
                                                isPast -> TextMuted.copy(alpha = 0.4f)
                                                else -> TextMain
                                            }
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowHours.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // 5. Opsiyonel Not
            Surface(
                color = BackGroundWhite,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Not (İsteğe bağlı)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain
                        )
                        Text(
                            text = "${note.length}/250",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = {
                            if (it.length <= 250) {
                                note = it
                                onClearError()
                            }
                        },
                        enabled = !isSubmitting,
                        placeholder = {
                            Text(
                                text = "İlan sahibine iletmek istediğiniz kısa bir not yazabilirsiniz...",
                                fontSize = 13.sp,
                                color = TextMuted
                            )
                        },
                        minLines = 3,
                        maxLines = 4,
                        shape = RoundedCornerShape(10.dp),
                        colors = inputColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Gizlilik Bilgilendirmesi
            Surface(
                color = BackGroundWhite,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Randevu talebiniz ilan sahibi tarafından onaylandığında, telefon ve iletişim bilgileri \"Randevularım\" ekranında otomatik olarak açılır.",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(14.dp)
                )
            }

            if (displayedError != null) {
                Text(
                    text = displayedError,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = DangerRed,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Preview(name = "Randevu Al", showBackground = true, showSystemUi = true)
@Composable
fun CreateAppointmentPreview() {
    Mekan360Theme {
        CreateAppointmentScreen(listing = sampleListings.first())
    }
}