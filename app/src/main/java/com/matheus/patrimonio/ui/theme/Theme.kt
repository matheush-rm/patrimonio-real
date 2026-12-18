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

/** Laranja de marca do Inter e variações (mais escura para gradientes, clara para fundos). */
val InterOrange = Color(0xFFFF7A00)
val InterOrangeDeep = Color(0xFFD95F00)
val InterOrangeSoft = Color(0xFFFFEEDD)
val Positive = Color(0xFF0E9F5A)
val Negative = Color(0xFFE5484D)
val Warning = Color(0xFFE8A317)
val Mint = Color(0xFF5FD39A)
val Teal = Color(0xFF2BB3A3)
val Coral = Color(0xFFFF8A65)
/** Laranja claro: o "previsto" ao lado do laranja principal. */
val Apricot = Color(0xFFFFB877)

private val LightColors = lightColorScheme(
    primary = InterOrange,
    onPrimary = Color.White,
    secondary = InterOrangeDeep,
    primaryContainer = InterOrangeSoft,
    onPrimaryContainer = Color(0xFF8A3A00),
    background = Color(0xFFF8F6F4),
    onBackground = Color(0xFF1E1B19),
    surface = Color.White,
    onSurface = Color(0xFF1E1B19),
    surfaceVariant = Color(0xFFF4EFEA),
    onSurfaceVariant = Color(0xFF766D66),
    outline = Color(0xFFE8E0D8),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF9A3D),
    onPrimary = Color(0xFF3D1A00),
    secondary = Color(0xFFFFC48F),
    primaryContainer = Color(0xFF5C2800),
    onPrimaryContainer = Color(0xFFFFE1C7),
    background = Color(0xFF131110),
    onBackground = Color(0xFFF0ECE9),
    surface = Color(0xFF1F1C1A),
    onSurface = Color(0xFFF0ECE9),
    surfaceVariant = Color(0xFF2D2926),
    onSurfaceVariant = Color(0xFFBCB2AA),
    outline = Color(0xFF403A36),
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
