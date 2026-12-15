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
import com.mekan360.app.ui.theme.Mekan360Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Mekan360Theme {
                var currentScreen by remember { mutableStateOf("login") }
                var currentRole by remember { mutableStateOf(UserRole.USER) }
                var listings by remember { mutableStateOf(sampleListings) }

                when (currentScreen) {
                    "login" -> LoginScreen(
                        onLoginSuccess = { _, role ->
                            currentRole = role
                            currentScreen = "home"
                        },
                        onGuestContinue = {
                            currentRole = UserRole.USER
                            currentScreen = "home"
                        },
                        onNavigateToRegister = { currentScreen = "register" }
                    )
                    "register" -> RegisterScreen(
                        onBackToLogin = { currentScreen = "login" },
                        onRegisterSuccess = { _, _, _ -> currentScreen = "login" }
                    )
                    "home" -> HomeScreen(
                        userRole = currentRole,
                        listings = listings,
                        onAddListingClick = { currentScreen = "add_listing" },
                        onProfileClick = { currentScreen = "login" }
                    )
                    "add_listing" -> AddListingScreen(
                        onBackClick = { currentScreen = "home" },
                        onPublishListing = { newListing ->
                            listings = listOf(newListing) + listings
                            currentScreen = "home"
                        }
                    )
                }
            }
        }
    }
}