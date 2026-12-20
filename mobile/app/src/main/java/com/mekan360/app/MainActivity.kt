package com.mekan360.app

import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.mekan360.app.data.model.AppointmentStatus
import com.mekan360.app.data.model.UserRole as DbUserRole
import com.mekan360.app.model.Listing
import com.mekan360.app.model.UserRole as UiUserRole
import com.mekan360.app.model.sampleListings
import com.mekan360.app.ui.addlisting.AddListingScreen
import com.mekan360.app.ui.appointment.AppointmentViewModel
import com.mekan360.app.ui.appointment.AppointmentsScreen
import com.mekan360.app.ui.appointment.CreateAppointmentScreen
import com.mekan360.app.ui.auth.AuthViewModel
import com.mekan360.app.ui.auth.LoginScreen
import com.mekan360.app.ui.auth.RegisterScreen
import com.mekan360.app.ui.detail.ListingDetailScreen
import com.mekan360.app.ui.home.HomeScreen
import com.mekan360.app.ui.home.HomeViewModel
import com.mekan360.app.ui.profile.ArchivedListingsScreen
import com.mekan360.app.ui.profile.MyActiveListingsScreen
import com.mekan360.app.ui.profile.ProfileScreen
import com.mekan360.app.ui.theme.BackGroundWhite
import com.mekan360.app.ui.theme.BrandInk
import com.mekan360.app.ui.theme.Mekan360Theme
import com.mekan360.app.ui.theme.TextMain
import com.mekan360.app.ui.theme.TextMuted
import com.mekan360.app.model.AppCurrency
import com.mekan360.app.ui.tour.VirtualTourScreen

private const val UI_DEMO_MODE = false // Gerçek Supabase akışına dönmek için false yap

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (UI_DEMO_MODE) {
            setContent {
                Mekan360Theme {
                    Mekan360DemoApp()
                }
            }
            return
        }
        val authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]
        val homeViewModel = ViewModelProvider(this)[HomeViewModel::class.java]
        val appointmentViewModel = ViewModelProvider(this)[AppointmentViewModel::class.java]

        setContent {
            val settingsPrefs = remember {
                getSharedPreferences("app_settings", Context.MODE_PRIVATE)
            }
            var isDarkTheme by remember {
                mutableStateOf(settingsPrefs.getBoolean("is_dark_theme", false))
            }
            var notificationsEnabled by remember {
                mutableStateOf(settingsPrefs.getBoolean("notifications_enabled", true))
            }
            var selectedCurrency by remember {
                val savedName = settingsPrefs.getString("currency", AppCurrency.TRY.name)
                mutableStateOf(
                    AppCurrency.entries.firstOrNull { it.name == savedName } ?: AppCurrency.TRY
                )
            }

            SideEffect {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            Mekan360Theme(darkTheme = isDarkTheme) {
                val uiState by authViewModel.uiState.collectAsState()
                val homeUiState by homeViewModel.uiState.collectAsState()
                val appointmentUiState by appointmentViewModel.uiState.collectAsState()

                LaunchedEffect(uiState.currentProfile?.id) {
                    homeViewModel.loadListings()
                    homeViewModel.loadFavorites()
                    homeViewModel.loadArchivedListings()
                    if (uiState.currentProfile?.id != null) {
                        appointmentViewModel.loadAppointments()
                    } else {
                        appointmentViewModel.clearAppointments()
                    }
                }
                var showRegisterScreen by remember { mutableStateOf(false) }
                var showForgotPasswordDialog by remember { mutableStateOf(false) }
                var activeMainScreen by remember { mutableStateOf("home") }
                var selectedListing by remember { mutableStateOf<Listing?>(null) }
                var editingListing by remember { mutableStateOf<Listing?>(null) }
                var appointmentTargetListing by remember { mutableStateOf<Listing?>(null) }
                var tourListing by remember { mutableStateOf<Listing?>(null) }

                when {
                    uiState.isCheckingSession -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    uiState.currentProfile != null || uiState.isGuest -> {
                        val uiRole = if (uiState.currentProfile?.role == DbUserRole.SELLER) {
                            UiUserRole.ADMIN
                        } else {
                            UiUserRole.USER
                        }
                        val currentUserId = uiState.currentProfile?.id
                        val myActiveListings = remember(homeUiState.listings, currentUserId) {
                            if (currentUserId.isNullOrBlank()) {
                                emptyList()
                            } else {
                                homeUiState.listings.filter { it.sellerId == currentUserId }
                            }
                        }
                        val allListingsById = remember(homeUiState.listings, homeUiState.archivedListings) {
                            (homeUiState.listings + homeUiState.archivedListings).associateBy { it.id }
                        }

                        val notifPrefs = remember {
                            getSharedPreferences("appointment_notifications", Context.MODE_PRIVATE)
                        }
                        var seenNotifKeys by remember(currentUserId) {
                            val saved = if (currentUserId != null) {
                                notifPrefs.getStringSet("seen_$currentUserId", emptySet()) ?: emptySet()
                            } else {
                                emptySet()
                            }
                            mutableStateOf(saved.toSet())
                        }

                        val unseenAppointment = remember(
                            appointmentUiState.appointments,
                            seenNotifKeys,
                            uiRole,
                            uiState.isGuest
                        ) {
                            if (uiState.isGuest || uiRole != UiUserRole.USER) {
                                null
                            } else {
                                appointmentUiState.appointments.firstOrNull { appt ->
                                    val isResultStatus = appt.status == AppointmentStatus.APPROVED ||
                                            appt.status == AppointmentStatus.REJECTED
                                    val key = "${appt.id}_${appt.status.name}"
                                    isResultStatus && key !in seenNotifKeys
                                }
                            }
                        }

                        when {
                            tourListing != null -> {
                                val currentTour = tourListing!!
                                BackHandler { tourListing = null }
                                VirtualTourScreen(
                                    listing = currentTour,
                                    onBackClick = { tourListing = null }
                                )
                            }

                            editingListing != null -> {
                                val target = editingListing!!
                                BackHandler(enabled = !homeUiState.isLoading) {
                                    homeViewModel.clearError()
                                    editingListing = null
                                }
                                AddListingScreen(
                                    initialListing = target,
                                    isSubmitting = homeUiState.isLoading,
                                    serverError = homeUiState.errorMessage,
                                    onClearError = { homeViewModel.clearError() },
                                    onBackClick = {
                                        homeViewModel.clearError()
                                        editingListing = null
                                    },
                                    onPublishListing = { updated ->
                                        homeViewModel.updateListing(
                                            context = this@MainActivity,
                                            listingId = target.id,
                                            uiListing = updated,
                                            onSuccess = { editingListing = null }
                                        )
                                    }
                                )
                            }

                            appointmentTargetListing != null -> {
                                val target = appointmentTargetListing!!
                                LaunchedEffect(target.id) {
                                    appointmentViewModel.loadBookedSlotsForListing(target.id)
                                }
                                BackHandler(enabled = !appointmentUiState.isSubmitting) {
                                    appointmentViewModel.clearMessages()
                                    appointmentTargetListing = null
                                }
                                CreateAppointmentScreen(
                                    listing = target,
                                    currency = selectedCurrency,
                                    bookedSlotKeys = appointmentUiState.bookedSlotKeys,
                                    isSubmitting = appointmentUiState.isSubmitting,
                                    serverError = appointmentUiState.errorMessage,
                                    onBackClick = {
                                        appointmentViewModel.clearMessages()
                                        appointmentTargetListing = null
                                    },
                                    onClearError = { appointmentViewModel.clearMessages() },
                                    onSubmitAppointment = { isoDateTime, meetingType, note ->
                                        appointmentViewModel.createAppointment(
                                            listingId = target.id,
                                            sellerId = target.sellerId,
                                            appointmentAtIso = isoDateTime,
                                            meetingType = meetingType,
                                            note = note,
                                            onSuccess = {
                                                appointmentTargetListing = null
                                                selectedListing = null
                                                activeMainScreen = "appointments"
                                            }
                                        )
                                    }
                                )
                            }

                            selectedListing != null -> {
                                val current = selectedListing!!
                                BackHandler { selectedListing = null }
                                ListingDetailScreen(
                                    listing = current,
                                    userRole = uiRole,
                                    currentUserId = currentUserId,
                                    isGuest = uiState.isGuest,
                                    isFavorite = current.id in homeUiState.favoriteIds,
                                    currency = selectedCurrency,
                                    onBackClick = { selectedListing = null },
                                    onFavoriteToggle = { homeViewModel.toggleFavorite(current.id) },
                                    onStart360TourClick = { tourListing = current },
                                    onRequestAppointmentOrOfferClick = {
                                        appointmentViewModel.clearMessages()
                                        appointmentTargetListing = current
                                    },
                                    onRequireLoginClick = {
                                        selectedListing = null
                                        activeMainScreen = "home"
                                        showRegisterScreen = false
                                        authViewModel.signOut()
                                    },
                                    onEditListingClick = {
                                        editingListing = current
                                        selectedListing = null
                                    },
                                    onChangeStatusClick = { newStatus ->
                                        homeViewModel.updateListingStatus(
                                            listingId = current.id,
                                            statusLabel = newStatus,
                                            onSuccess = {
                                                if (newStatus == "Satıldı" || newStatus == "Kiralandı") {
                                                    selectedListing = null
                                                }
                                            }
                                        )
                                    },
                                    onDeleteListingClick = {
                                        homeViewModel.deleteListing(
                                            listingId = current.id,
                                            onSuccess = { selectedListing = null }
                                        )
                                    }
                                )
                            }

                            activeMainScreen == "appointments" -> {
                                BackHandler {
                                    appointmentViewModel.clearMessages()
                                    activeMainScreen = "profile"
                                }
                                AppointmentsScreen(
                                    userRole = uiRole,
                                    appointments = appointmentUiState.appointments,
                                    profilesById = appointmentUiState.profilesById,
                                    listingsById = allListingsById,
                                    currency = selectedCurrency,
                                    isLoading = appointmentUiState.isLoading,
                                    isSubmitting = appointmentUiState.isSubmitting,
                                    errorMessage = appointmentUiState.errorMessage,
                                    successMessage = appointmentUiState.successMessage,
                                    onBackClick = {
                                        appointmentViewModel.clearMessages()
                                        activeMainScreen = "profile"
                                    },
                                    onRefreshClick = { appointmentViewModel.loadAppointments() },
                                    onListingClick = { clicked -> selectedListing = clicked },
                                    onUpdateStatus = { appointmentId, newStatus ->
                                        appointmentViewModel.updateAppointmentStatus(
                                            appointmentId = appointmentId,
                                            newStatus = newStatus
                                        )
                                    },
                                    onClearMessages = { appointmentViewModel.clearMessages() }
                                )
                            }

                            activeMainScreen == "add_listing" -> {
                                BackHandler(enabled = !homeUiState.isLoading) {
                                    homeViewModel.clearError()
                                    activeMainScreen = "home"
                                }
                                AddListingScreen(
                                    isSubmitting = homeUiState.isLoading,
                                    serverError = homeUiState.errorMessage,
                                    onClearError = { homeViewModel.clearError() },
                                    onBackClick = {
                                        homeViewModel.clearError()
                                        activeMainScreen = "home"
                                    },
                                    onPublishListing = { newListing ->
                                        homeViewModel.publishListing(
                                            context = this@MainActivity,
                                            uiListing = newListing,
                                            onSuccess = { activeMainScreen = "home" }
                                        )
                                    }
                                )
                            }

                            activeMainScreen == "my_active_listings" -> {
                                BackHandler { activeMainScreen = "profile" }
                                MyActiveListingsScreen(
                                    listings = myActiveListings,
                                    currency = selectedCurrency,
                                    onBackClick = { activeMainScreen = "profile" },
                                    onAddListingClick = { activeMainScreen = "add_listing" },
                                    onListingClick = { clicked -> selectedListing = clicked }
                                )
                            }

                            activeMainScreen == "archived_listings" -> {
                                BackHandler { activeMainScreen = "profile" }
                                ArchivedListingsScreen(
                                    archivedListings = homeUiState.archivedListings,
                                    currency = selectedCurrency,
                                    onBackClick = { activeMainScreen = "profile" },
                                    onListingClick = { clicked -> selectedListing = clicked }
                                )
                            }

                            activeMainScreen == "profile" -> {
                                BackHandler { activeMainScreen = "home" }
                                ProfileScreen(
                                    userRole = uiRole,
                                    fullName = uiState.currentProfile?.fullName.orEmpty(),
                                    email = if (uiState.isGuest) "" else uiState.currentEmail,
                                    phone = uiState.currentProfile?.phone.orEmpty(),
                                    totalListingCount = myActiveListings.size,
                                    archivedListingCount = homeUiState.archivedListings.size,
                                    pendingAppointmentCount = appointmentUiState.appointments.count { it.status == AppointmentStatus.PENDING },
                                    isDarkTheme = isDarkTheme,
                                    onDarkThemeChange = { enabled ->
                                        isDarkTheme = enabled
                                        settingsPrefs.edit().putBoolean("is_dark_theme", enabled).apply()
                                    },
                                    notificationsEnabled = notificationsEnabled,
                                    onNotificationsChange = { enabled ->
                                        notificationsEnabled = enabled
                                        settingsPrefs.edit().putBoolean("notifications_enabled", enabled).apply()
                                    },
                                    selectedCurrency = selectedCurrency,
                                    onCurrencyChange = { currency ->
                                        selectedCurrency = currency
                                        settingsPrefs.edit().putString("currency", currency.name).apply()
                                    },
                                    isUpdatingProfile = uiState.isLoading,
                                    profileError = uiState.errorMessage,
                                    onUpdateProfile = { newName, newPhone, onDone ->
                                        authViewModel.updateProfile(
                                            fullName = newName,
                                            phone = newPhone,
                                            onSuccess = {
                                                homeViewModel.loadListings()
                                                onDone()
                                            }
                                        )
                                    },
                                    onClearProfileError = { authViewModel.clearMessages() },
                                    onHomeClick = { activeMainScreen = "home" },
                                    onAddListingClick = { activeMainScreen = "add_listing" },
                                    onMyActiveListingsClick = { activeMainScreen = "my_active_listings" },
                                    onArchivedListingsClick = { activeMainScreen = "archived_listings" },
                                    onAppointmentsClick = {
                                        appointmentViewModel.clearMessages()
                                        appointmentViewModel.loadAppointments()
                                        activeMainScreen = "appointments"
                                    },
                                    onLoginClick = {
                                        activeMainScreen = "home"
                                        showRegisterScreen = false
                                        authViewModel.signOut()
                                    },
                                    onRegisterClick = {
                                        activeMainScreen = "home"
                                        showRegisterScreen = true
                                        authViewModel.signOut()
                                    },
                                    onLogoutClick = {
                                        activeMainScreen = "home"
                                        appointmentViewModel.clearAppointments()
                                        authViewModel.signOut()
                                    }
                                )
                            }

                            else -> {
                                HomeScreen(
                                    userRole = uiRole,
                                    listings = homeUiState.listings,
                                    favoriteIds = homeUiState.favoriteIds,
                                    isGuest = uiState.isGuest,
                                    pendingAppointmentCount = appointmentUiState.appointments.count { it.status == AppointmentStatus.PENDING },
                                    isLoading = homeUiState.isLoading,
                                    errorMessage = homeUiState.errorMessage,
                                    currency = selectedCurrency,
                                    onRefresh = {
                                        homeViewModel.loadListings()
                                        homeViewModel.loadFavorites()
                                        if (currentUserId != null) {
                                            appointmentViewModel.loadAppointments()
                                        }
                                    },
                                    onFavoriteToggle = { listingId ->
                                        homeViewModel.toggleFavorite(listingId)
                                    },
                                    onRequireLoginClick = {
                                        activeMainScreen = "home"
                                        showRegisterScreen = false
                                        authViewModel.signOut()
                                    },
                                    onListingClick = { clicked -> selectedListing = clicked },
                                    onAddListingClick = { activeMainScreen = "add_listing" },
                                    onProfileClick = { activeMainScreen = "profile" }
                                )
                            }
                        }

                        if (notificationsEnabled && unseenAppointment != null) {
                            val isApproved = unseenAppointment.status == AppointmentStatus.APPROVED
                            val listingTitle = allListingsById[unseenAppointment.listingId]?.title
                                ?: "Seçtiğiniz ilan"
                            val markAsSeen = {
                                val key = "${unseenAppointment.id}_${unseenAppointment.status.name}"
                                val updated = seenNotifKeys + key
                                seenNotifKeys = updated
                                if (currentUserId != null) {
                                    notifPrefs.edit()
                                        .putStringSet("seen_$currentUserId", updated)
                                        .apply()
                                }
                            }

                            AlertDialog(
                                onDismissRequest = { markAsSeen() },
                                containerColor = BackGroundWhite,
                                title = {
                                    Text(
                                        text = if (isApproved) {
                                            "Randevunuz Onaylandı"
                                        } else {
                                            "Randevu Talebiniz Reddedildi"
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextMain
                                    )
                                },
                                text = {
                                    Text(
                                        text = if (isApproved) {
                                            "\"$listingTitle\" için yaptığınız randevu talebi onaylandı. Detaylara Randevularım ekranından ulaşabilirsiniz."
                                        } else {
                                            "\"$listingTitle\" için yaptığınız randevu talebi Satıcı tarafından reddedildi. Dilerseniz yeni bir tarih için talep oluşturabilirsiniz."
                                        },
                                        fontSize = 14.sp,
                                        color = TextMuted
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            markAsSeen()
                                            tourListing = null
                                            selectedListing = null
                                            editingListing = null
                                            appointmentTargetListing = null
                                            appointmentViewModel.clearMessages()
                                            appointmentViewModel.loadAppointments()
                                            activeMainScreen = "appointments"
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BrandInk,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Text("Randevulara Git")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { markAsSeen() }) {
                                        Text("Tamam", color = TextMuted)
                                    }
                                }
                            )
                        }
                    }

                    showRegisterScreen -> {
                        BackHandler(enabled = !uiState.isLoading) {
                            authViewModel.clearMessages()
                            showRegisterScreen = false
                        }

                        RegisterScreen(
                            isLoading = uiState.isLoading,
                            serverError = uiState.errorMessage,
                            onClearMessages = { authViewModel.clearMessages() },
                            onBackToLogin = {
                                authViewModel.clearMessages()
                                showRegisterScreen = false
                            },
                            onRegisterClick = { fullName, email, phone, password ->
                                authViewModel.signUp(
                                    email = email,
                                    password = password,
                                    fullName = fullName,
                                    phone = phone,
                                    onSuccess = { showRegisterScreen = false }
                                )
                            }
                        )
                    }

                    else -> {
                        LoginScreen(
                            initialRole = uiState.savedRole,
                            initialEmail = uiState.savedEmail,
                            initialRememberMe = uiState.rememberMe,
                            isLoading = uiState.isLoading,
                            serverError = if (showForgotPasswordDialog) null else uiState.errorMessage,
                            infoMessage = uiState.infoMessage,
                            onLoginClick = { email, password, role, rememberMe ->
                                activeMainScreen = "home"
                                authViewModel.signIn(email, password, role, rememberMe)
                            },
                            onClearMessages = { authViewModel.clearMessages() },
                            onGuestContinue = {
                                activeMainScreen = "home"
                                authViewModel.continueAsGuest()
                            },
                            onNavigateToRegister = {
                                authViewModel.clearMessages()
                                showRegisterScreen = true
                            },
                            onForgotPasswordClick = {
                                authViewModel.clearMessages()
                                showForgotPasswordDialog = true
                            }
                        )

                        if (showForgotPasswordDialog) {
                            ForgotPasswordDialog(
                                isLoading = uiState.isLoading,
                                serverError = uiState.errorMessage,
                                onClearMessages = { authViewModel.clearMessages() },
                                onDismiss = {
                                    showForgotPasswordDialog = false
                                    authViewModel.clearMessages()
                                },
                                onSendResetLink = { email ->
                                    authViewModel.resetPassword(
                                        email = email.trim(),
                                        onSuccess = { showForgotPasswordDialog = false }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    isLoading: Boolean,
    serverError: String?,
    onClearMessages: () -> Unit,
    onDismiss: () -> Unit,
    onSendResetLink: (String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val displayedError = localError ?: serverError

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        containerColor = BackGroundWhite,
        title = {
            Text(
                text = "Şifre Sıfırlama",
                fontWeight = FontWeight.SemiBold,
                color = TextMain
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kayıtlı e-posta adresinizi girin, şifre sıfırlama bağlantısı gönderelim.",
                    fontSize = 13.sp,
                    color = TextMuted
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        localError = null
                        onClearMessages()
                    },
                    enabled = !isLoading,
                    label = { Text("E-posta") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                if (displayedError != null) {
                    Text(
                        text = displayedError,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading,
                onClick = {
                    if (email.isBlank() || !email.contains("@")) {
                        localError = "Geçerli bir e-posta adresi girin."
                    } else {
                        localError = null
                        onSendResetLink(email.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandInk,
                    contentColor = Color.White
                )
            ) {
                Text(if (isLoading) "Gönderiliyor..." else "Gönder")
            }
        },
        dismissButton = {
            TextButton(enabled = !isLoading, onClick = onDismiss) {
                Text("İptal", color = TextMuted)
            }
        }
    )
}

@Composable
private fun Mekan360DemoApp() {
    var loggedInRole by remember { mutableStateOf<UiUserRole?>(null) }
    var loggedInEmail by remember { mutableStateOf("") }
    var isGuest by remember { mutableStateOf(false) }

    var showRegisterScreen by remember { mutableStateOf(false) }
    var showAddListingScreen by remember { mutableStateOf(false) }
    var selectedListing by remember { mutableStateOf<Listing?>(null) }
    var tourListing by remember { mutableStateOf<Listing?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    var listings by remember { mutableStateOf(sampleListings) }
    var favoriteIds by remember { mutableStateOf(setOf<String>()) }

    when {
        tourListing != null -> {
            val currentTour = tourListing!!
            BackHandler { tourListing = null }
            VirtualTourScreen(
                listing = currentTour,
                onBackClick = { tourListing = null }
            )
        }

        // 1. İlan Ekleme Ekranı
        showAddListingScreen -> {
            BackHandler { showAddListingScreen = false }
            AddListingScreen(
                onBackClick = { showAddListingScreen = false },
                onPublishListing = { newListing ->
                    listings = listOf(newListing) + listings
                    showAddListingScreen = false
                }
            )
        }

        // 2. İlan Detay Ekranı
        selectedListing != null -> {
            val current = selectedListing!!
            BackHandler { selectedListing = null }
            ListingDetailScreen(
                listing = current,
                userRole = loggedInRole ?: UiUserRole.USER,
                isFavorite = current.id in favoriteIds,
                onBackClick = { selectedListing = null },
                onFavoriteToggle = {
                    favoriteIds = if (current.id in favoriteIds) {
                        favoriteIds - current.id
                    } else {
                        favoriteIds + current.id
                    }
                },
                onStart360TourClick = { tourListing = current },
                onDeleteListingClick = {
                    listings = listings.filterNot { it.id == current.id }
                    selectedListing = null
                }
            )
        }

        // 3. Ana Sayfa (Giriş yapıldıysa veya misafirse)
        loggedInRole != null || isGuest -> {
            HomeScreen(
                userRole = loggedInRole ?: UiUserRole.USER,
                listings = listings,
                onListingClick = { clicked -> selectedListing = clicked },
                onAddListingClick = { showAddListingScreen = true },
                onProfileClick = { showProfileDialog = true }
            )

            if (showProfileDialog) {
                AlertDialog(
                    onDismissRequest = { showProfileDialog = false },
                    title = { Text(if (isGuest) "Misafir Modu (Demo)" else "Demo Hesap") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (isGuest) {
                                Text("Üye olmadan ilanlara göz atıyorsunuz.")
                            } else {
                                Text("E-posta: $loggedInEmail")
                                Text("Rol: ${if (loggedInRole == UiUserRole.ADMIN) "Satıcı" else "Kullanıcı"}")
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showProfileDialog = false
                                loggedInRole = null
                                isGuest = false
                            }
                        ) {
                            Text("Çıkış Yap")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showProfileDialog = false }) {
                            Text("Kapat")
                        }
                    }
                )
            }
        }

        // 4. Kayıt Ekranı
        showRegisterScreen -> {
            BackHandler { showRegisterScreen = false }
            RegisterScreen(
                onBackToLogin = { showRegisterScreen = false },
                onRegisterClick = { _, email, _, _ ->
                    infoMessage = "Demo kayıt tamamlandı ($email). Şimdi giriş yapabilirsin."
                    showRegisterScreen = false
                }
            )
        }

        // 5. Giriş Ekranı
        else -> {
            LoginScreen(
                infoMessage = infoMessage,
                onClearMessages = { infoMessage = null },
                onLoginClick = { email, _, role, _ ->
                    loggedInEmail = email
                    loggedInRole = role
                    isGuest = false
                },
                onGuestContinue = {
                    isGuest = true
                    loggedInRole = null
                },
                onNavigateToRegister = { showRegisterScreen = true }
            )
        }
    }
}