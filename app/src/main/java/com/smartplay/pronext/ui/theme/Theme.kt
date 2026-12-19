package com.smartplay.pronext.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val CockpitBg = Color(0xFF05080F)
val CockpitBgBottom = Color(0xFF0B1324)
val CockpitSurface = Color(0xFF0E1628)
val CockpitSurfaceAlt = Color(0xFF152038)
val CockpitSurfaceGlass = Color(0xCC101A2E)
val CockpitBorder = Color(0xFF20304D)
val CockpitBorderGlow = Color(0xFF2B4B74)
val CyanAccent = Color(0xFF00D4FF)
val EmeraldOk = Color(0xFF10E69A)
val SportAmber = Color(0xFFFF9F43)
val RoseAlert = Color(0xFFFF5A79)
val VioletGlow = Color(0xFF7C5CFF)
val TextPrimary = Color(0xFFF3F6FC)
val TextMuted = Color(0xFF8B9BB5)

private val CockpitColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = Color(0xFF03131E),
    secondary = VioletGlow,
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
    headlineMedium = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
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
