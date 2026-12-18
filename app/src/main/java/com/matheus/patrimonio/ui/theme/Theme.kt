package com.matheus.patrimonio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Positive = Color(0xFF0E9F5A)
val Negative = Color(0xFFE5484D)
val Warning = Color(0xFFE8A317)
val Mint = Color(0xFF5FD39A)
val Teal = Color(0xFF2BB3A3)
val Coral = Color(0xFFFF8A65)

/** Cor escolhida em Ajustes, disponível para quem pinta o topo, o menu e os botões flutuantes. */
val LocalAccent = staticCompositionLocalOf { AppAccent.DEFAULT }

/** Cores de marca da cor escolhida (iguais no tema claro e no escuro). */
object Brand {
    /** Começo do degradê do topo. */
    val start: Color @Composable @ReadOnlyComposable get() = Color(LocalAccent.current.brand)
    /** Fim do degradê, mais fechado. */
    val end: Color @Composable @ReadOnlyComposable get() = Color(LocalAccent.current.brandDeep)
    /** Texto e ícones em cima do degradê. */
    val on: Color @Composable @ReadOnlyComposable get() = Color(LocalAccent.current.onBrand)
    /** "Previsto" ao lado do primary nos gráficos. */
    val projected: Color @Composable @ReadOnlyComposable get() = Color(LocalAccent.current.projected)
    val gradient: List<Color> @Composable @ReadOnlyComposable get() = listOf(start, end)
}

private fun lightColors(a: AppAccent) = a.lightNeutrals.light.let { n ->
    lightColorScheme(
        primary = Color(a.light.primary),
        onPrimary = Color(a.light.onPrimary),
        secondary = Color(a.light.secondary),
        primaryContainer = Color(a.light.container),
        onPrimaryContainer = Color(a.light.onContainer),
        background = Color(n.background),
        onBackground = Color(n.onSurface),
        surface = Color(n.surface),
        onSurface = Color(n.onSurface),
        surfaceVariant = Color(n.surfaceVariant),
        onSurfaceVariant = Color(n.onSurfaceVariant),
        outline = Color(n.outline),
        // Diálogos e a folha da IA usam estes tons: seguem o fundo da cor escolhida.
        surfaceContainerLowest = Color(n.surface),
        surfaceContainerLow = Color(n.surface),
        surfaceContainer = Color(n.surface),
        surfaceContainerHigh = Color(n.surface),
        surfaceContainerHighest = Color(n.surfaceVariant),
    )
}

private fun darkColors(a: AppAccent) = a.darkBase.tones.let { n ->
    darkColorScheme(
        primary = Color(a.dark.primary),
        onPrimary = Color(a.dark.onPrimary),
        secondary = Color(a.dark.secondary),
        primaryContainer = Color(a.dark.container),
        onPrimaryContainer = Color(a.dark.onContainer),
        background = Color(n.background),
        onBackground = Color(n.onSurface),
        surface = Color(n.surface),
        onSurface = Color(n.onSurface),
        surfaceVariant = Color(n.surfaceVariant),
        onSurfaceVariant = Color(n.onSurfaceVariant),
        outline = Color(n.outline),
        // Diálogos e a folha da IA usam estes tons: seguem o fundo da cor escolhida.
        surfaceContainerLowest = Color(n.surface),
        surfaceContainerLow = Color(n.surface),
        surfaceContainer = Color(n.surface),
        surfaceContainerHigh = Color(n.surface),
        surfaceContainerHighest = Color(n.surfaceVariant),
    )
}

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
fun AppTheme(
    accent: AppAccent = AppearancePrefs.accent,
    dark: Boolean = AppearancePrefs.themeMode.isDark(isSystemInDarkTheme()),
    content: @Composable () -> Unit,
) {
    val colors = remember(accent, dark) { if (dark) darkColors(accent) else lightColors(accent) }
    CompositionLocalProvider(LocalAccent provides accent) {
        MaterialTheme(colorScheme = colors, typography = AppTypography, content = content)
    }
}
