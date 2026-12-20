package com.mekan360.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mekan360.app.model.UserRole
import com.mekan360.app.model.sampleListings
import com.mekan360.app.ui.addlisting.AddListingScreen
import com.mekan360.app.ui.auth.LoginScreen
import com.mekan360.app.ui.auth.RegisterScreen
import com.mekan360.app.ui.home.HomeScreen
import com.mekan360.app.ui.profile.ProfileScreen
import com.mekan360.app.ui.theme.Mekan360Theme
import com.mekan360.app.model.AppCurrency

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var isDarkTheme by remember { mutableStateOf(false) }
            var selectedCurrency by remember { mutableStateOf(AppCurrency.TRY) }

            Mekan360Theme(darkTheme = isDarkTheme) {
                var currentScreen by remember { mutableStateOf("login") }
                var currentRole by remember { mutableStateOf(UserRole.USER) }
                var currentEmail by remember { mutableStateOf("") }
                var currentFullName by remember { mutableStateOf("") }
                var currentPhone by remember { mutableStateOf("") }
                var listings by remember { mutableStateOf(sampleListings) }

                when (currentScreen) {
                    "login" -> LoginScreen(
                        onLoginSuccess = { email, role ->
                            currentEmail = email
                            currentRole = role
                            currentScreen = "home"
                        },
                        onGuestContinue = {
                            currentEmail = ""
                            currentFullName = ""
                            currentPhone = ""
                            currentRole = UserRole.USER
                            currentScreen = "home"
                        },
                        onNavigateToRegister = { currentScreen = "register" }
                    )
                    "register" -> RegisterScreen(
                        onBackToLogin = { currentScreen = "login" },
                        onRegisterSuccess = { fullName, email, phone ->
                            currentFullName = fullName
                            currentEmail = email
                            currentPhone = phone
                            currentScreen = "login"
                        }
                    )
                    "home" -> HomeScreen(
                        currency = selectedCurrency,
                        userRole = currentRole,
                        listings = listings,
                        onAddListingClick = { currentScreen = "add_listing" },
                        onProfileClick = { currentScreen = "profile" }
                    )
                    "add_listing" -> AddListingScreen(
                        onBackClick = { currentScreen = "home" },
                        onPublishListing = { newListing ->
                            listings = listOf(newListing) + listings
                            currentScreen = "home"
                        }
                    )
                    "profile" -> ProfileScreen(
                        selectedCurrency = selectedCurrency,
                        onCurrencyChange = {
                            selectedCurrency = it },
                        userRole = currentRole,
                        fullName = currentFullName,
                        email = currentEmail,
                        phone = currentPhone,
                        totalListingCount = listings.size,
                        isDarkTheme = isDarkTheme,
                        onDarkThemeChange = { isDarkTheme = it },
                        onHomeClick = { currentScreen = "home" },
                        onAddListingClick = { currentScreen = "add_listing" },
                        onLoginClick = { currentScreen = "login" },
                        onRegisterClick = { currentScreen = "register" },
                    ) {
                        currentEmail = ""
                        currentFullName = ""
                        currentPhone = ""
                        currentRole = UserRole.USER
                        currentScreen = "login"
                    }
                }
            }
        }
    }
}