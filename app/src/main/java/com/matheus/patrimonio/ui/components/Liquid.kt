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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Bordas de um destaque "líquido": a borda da frente corre rápido e a de trás vem atrasada,
 * então a gota estica no caminho e se recolhe ao chegar.
 */
internal class LiquidEdges(val left: Animatable<Float, AnimationVector1D>, val right: Animatable<Float, AnimationVector1D>) {
    val ready: Boolean get() = !left.value.isNaN() && !right.value.isNaN()
}

// A da frente leva a gota; a de trás atrasa só o bastante para esticar no meio do caminho
internal fun <T> liquidLead() = spring<T>(dampingRatio = 0.8f, stiffness = 1100f)
private val lead = liquidLead<Float>()
private val trail = spring<Float>(dampingRatio = 0.85f, stiffness = 520f)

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

/**
 * Desenha a gota. Parada: pílula sólida. Em movimento vira "vidro": fica translúcida (o que está
 * embaixo aparece), ganha borda clara e reflexo mais forte, e achata um pouco ao esticar.
 */
internal fun DrawScope.drawLiquid(edges: LiquidEdges, natural: Float, color: Color) {
    if (!edges.ready) return
    val l = edges.left.value
    val r = edges.right.value
    if (r - l < 1f || natural <= 0f) return
    val stretch = ((r - l) / natural - 1f).coerceIn(0f, 1.2f)
    val speed = (abs(edges.left.velocity) + abs(edges.right.velocity)) / 2f
    val motion = (speed / (natural * 6f)).coerceIn(0f, 1f).coerceAtLeast(stretch.coerceAtMost(1f))
    val squash = size.height * 0.08f * stretch
    val h = size.height - squash * 2
    val corner = CornerRadius(h / 2, h / 2)
    val top = Offset(l, squash)
    val sz = Size(r - l, h)
    drawRoundRect(color.copy(alpha = color.alpha * (1f - 0.45f * motion)), top, sz, corner)
    val inset = 1.5.dp.toPx()
    drawRoundRect(
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.18f + 0.22f * motion), Color.Transparent),
            startY = squash, endY = squash + h * 0.6f,
        ),
        Offset(l + inset, squash + inset), Size((r - l - inset * 2).coerceAtLeast(0f), h * 0.5f),
        CornerRadius((h / 2 - inset).coerceAtLeast(0f)),
    )
    if (motion > 0.02f) {
        drawRoundRect(Color.White.copy(alpha = 0.45f * motion), top, sz, corner, style = Stroke(1.2.dp.toPx()))
    }
}
