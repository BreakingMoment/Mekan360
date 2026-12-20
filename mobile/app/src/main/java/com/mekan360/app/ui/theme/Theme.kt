package com.mekan360.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LightMekan360Colors = lightColorScheme(
    primary = Color(0xFF18181B),
    onPrimary = Color.White,
    secondary = Color(0xFFC8553D),
    onSecondary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF18181B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18181B),
    surfaceVariant = Color(0xFFF6F5F2),
    onSurfaceVariant = Color(0xFF71717A),
    outline = Color(0xFFE4E4E7),
    error = Color(0xFFB91C1C),
    onError = Color.White
)

private val DarkMekan360Colors = darkColorScheme(
    primary = Color(0xFF626D7D),
    onPrimary = Color.White,
    secondary = Color(0xFFDF6B52),
    onSecondary = Color.White,
    background = Color(0xFF121214),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF121214),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF1C1C20),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF2C2C32),
    error = Color(0xFFF87171),
    onError = Color.White
)

@Composable
fun Mekan360Theme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkMekan360Colors else LightMekan360Colors

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}