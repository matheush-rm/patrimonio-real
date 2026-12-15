package com.matheus.patrimonio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val NuPurple = Color(0xFF820AD1)
val NuPurpleDeep = Color(0xFF5E0A9A)
val NuPurpleSoft = Color(0xFFF1E6FA)
val Positive = Color(0xFF0E9F5A)
val Negative = Color(0xFFE5484D)
val Warning = Color(0xFFE8A317)
val Mint = Color(0xFF5FD39A)
val Teal = Color(0xFF2BB3A3)
val Coral = Color(0xFFFF8A65)
val Lilac = Color(0xFFC89BF2)

private val LightColors = lightColorScheme(
    primary = NuPurple,
    onPrimary = Color.White,
    secondary = NuPurpleDeep,
    primaryContainer = NuPurpleSoft,
    onPrimaryContainer = NuPurpleDeep,
    background = Color(0xFFF6F4F8),
    onBackground = Color(0xFF1B1A1E),
    surface = Color.White,
    onSurface = Color(0xFF1B1A1E),
    surfaceVariant = Color(0xFFF0ECF4),
    onSurfaceVariant = Color(0xFF6E6876),
    outline = Color(0xFFE2DCE8),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFBA86F0),
    onPrimary = Color(0xFF2A0548),
    secondary = Color(0xFFD7B8F7),
    primaryContainer = Color(0xFF3A1460),
    onPrimaryContainer = Color(0xFFEBDCFA),
    background = Color(0xFF111013),
    onBackground = Color(0xFFEDEAF0),
    surface = Color(0xFF1C1A1F),
    onSurface = Color(0xFFEDEAF0),
    surfaceVariant = Color(0xFF29262D),
    onSurfaceVariant = Color(0xFFB4ADBC),
    outline = Color(0xFF3A3640),
)

private val AppTypography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

val MoneyBig = TextStyle(fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
val MoneyMid = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
