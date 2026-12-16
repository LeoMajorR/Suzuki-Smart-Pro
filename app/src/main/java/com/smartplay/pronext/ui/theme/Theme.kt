package com.smartplay.pronext.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val CockpitBg = Color(0xFF0A0E17)
val CockpitSurface = Color(0xFF131B2B)
val CockpitSurfaceAlt = Color(0xFF1A2438)
val CockpitBorder = Color(0xFF26334D)
val CyanAccent = Color(0xFF00D2FF)
val SportAmber = Color(0xFFFF6B35)
val EmeraldOk = Color(0xFF22C55E)
val RoseAlert = Color(0xFFFB7185)
val TextPrimary = Color(0xFFF1F5F9)
val TextMuted = Color(0xFF94A3B8)

private val CockpitColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = Color(0xFF04131D),
    secondary = SportAmber,
    onSecondary = Color.White,
    tertiary = EmeraldOk,
    background = CockpitBg,
    onBackground = TextPrimary,
    surface = CockpitSurface,
    onSurface = TextPrimary,
    surfaceVariant = CockpitSurfaceAlt,
    onSurfaceVariant = TextMuted,
    outline = CockpitBorder,
    error = RoseAlert
)

private val CockpitTypography = Typography(
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun SmartPlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CockpitColorScheme,
        typography = CockpitTypography,
        content = content
    )
}
