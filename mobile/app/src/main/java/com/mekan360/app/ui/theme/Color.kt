package com.mekan360.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalIsDarkTheme = compositionLocalOf { false }

val BrandInk: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF626D7D) else Color(0xFF18181B)

val BrandTerracotta: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFDF6B52) else Color(0xFFC8553D)

val BackGroundWhite: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF121214) else Color(0xFFFFFFFF)

val BackgroundWhite: Color
    @Composable get() = BackGroundWhite

val SurfaceMuted: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF1C1C20) else Color(0xFFF6F5F2)

val TextMain: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFF4F4F5) else Color(0xFF18181B)

val TextMuted: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFA1A1AA) else Color(0xFF71717A)

val BorderSubtle: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF2C2C32) else Color(0xFFE4E4E7)

val DangerRed: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFF87171) else Color(0xFFB91C1C)