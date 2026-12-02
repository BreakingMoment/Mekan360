package com.mekan360.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Mekan360ColorScheme = lightColorScheme(
    primary = BrandInk,
    onPrimary = Color.White,
    secondary = BrandTerracotta,
    onSecondary = Color.White,
    background = BackGroundWhite,
    onBackground = TextMain,
    surface = BackGroundWhite,
    onSurface = TextMain,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextMuted,
    outline = BorderSubtle,
    error = DangerRed,
    onError = Color.White
)
@Composable
fun Mekan360Theme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = Mekan360ColorScheme,
        typography = Typography,
        content = content
    )
}