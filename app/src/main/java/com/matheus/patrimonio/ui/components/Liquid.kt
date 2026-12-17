package com.matheus.patrimonio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

/**
 * Bordas de um destaque "líquido": a borda da frente corre rápido e a de trás vem atrasada,
 * então a gota estica no caminho e se recolhe ao chegar.
 */
internal class LiquidEdges(val left: Animatable<Float, AnimationVector1D>, val right: Animatable<Float, AnimationVector1D>) {
    val ready: Boolean get() = !left.value.isNaN() && !right.value.isNaN()
}

// A de trás atrasa só o bastante para esticar no meio do caminho, sem ficar parada esticada no fim
private val lead = spring<Float>(dampingRatio = 0.78f, stiffness = 1100f)
private val trail = spring<Float>(dampingRatio = 0.8f, stiffness = 520f)

/** [index] decide a direção; [ready] = já existe medida (antes disso nada é desenhado). */
@Composable
internal fun rememberLiquidEdges(index: Int, targetLeft: Float, targetRight: Float, ready: Boolean): LiquidEdges {
    val edges = remember { LiquidEdges(Animatable(Float.NaN), Animatable(Float.NaN)) }
    var last by remember { mutableIntStateOf(index) }
    var forward by remember { mutableStateOf(true) }
    if (index != last) { forward = index > last; last = index }
    LaunchedEffect(targetLeft, ready) {
        if (!ready) return@LaunchedEffect
        if (edges.left.value.isNaN()) edges.left.snapTo(targetLeft) else edges.left.animateTo(targetLeft, if (forward) trail else lead)
    }
    LaunchedEffect(targetRight, ready) {
        if (!ready) return@LaunchedEffect
        if (edges.right.value.isNaN()) edges.right.snapTo(targetRight) else edges.right.animateTo(targetRight, if (forward) lead else trail)
    }
    return edges
}

/** Desenha a gota entre [l] e [r]: achata um pouco quando estica e tem um brilho de vidro em cima. */
internal fun DrawScope.drawLiquid(l: Float, r: Float, natural: Float, color: Color) {
    if (l.isNaN() || r.isNaN() || r - l < 1f || natural <= 0f) return
    val stretch = ((r - l) / natural - 1f).coerceIn(0f, 1.2f)
    val squash = size.height * 0.09f * stretch
    val h = size.height - squash * 2
    val top = Offset(l, squash)
    val corner = CornerRadius(h / 2, h / 2)
    drawRoundRect(color, top, Size(r - l, h), corner)
    // Brilho: reflexo suave na metade de cima, mais forte em movimento
    val inset = 2.dp.toPx()
    drawRoundRect(
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.20f + 0.12f * stretch), Color.Transparent),
            startY = squash + inset, endY = squash + h * 0.6f,
        ),
        Offset(l + inset, squash + inset), Size((r - l - inset * 2).coerceAtLeast(0f), h * 0.55f),
        CornerRadius((h / 2 - inset).coerceAtLeast(0f)),
    )
}
