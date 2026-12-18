package com.matheus.patrimonio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.ui.theme.InterOrange
import com.matheus.patrimonio.ui.theme.InterOrangeDeep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Altura reservada no fim das telas com o menu flutuante, para ele não cobrir o conteúdo. */
val DOCK_SPACE = 112.dp

private val TAB_PAD = 16.dp
private val ICON = 22.dp
private val LABEL_GAP = 8.dp
private val TAB_GAP = 4.dp

data class DockItem<T>(val key: T, val icon: ImageVector, val label: String)

/** Contorno de pílula rabiscado (semicírculos nas pontas), tremendo junto com o resto do app. */
internal fun DrawScope.roughPill(frame: Int, color: Color, seed: Int, insetDp: Float = 3f) {
    val inset = insetDp.dp.toPx()
    val r = Rect(inset, inset, size.width - inset, size.height - inset)
    val rad = r.height / 2
    val pts = buildList {
        val steps = 8
        for (k in 0..steps) { val a = -PI / 2 + PI * k / steps; add(Offset(r.right - rad + cos(a).toFloat() * rad, r.center.y + sin(a).toFloat() * rad)) }
        for (k in 0..steps) { val a = PI / 2 + PI * k / steps; add(Offset(r.left + rad + cos(a).toFloat() * rad, r.center.y + sin(a).toFloat() * rad)) }
    }
    scribbleStroke(roughPath(pts, frame, 1.3f, seed, step = 12f, closed = true), color, 1.6.dp.toPx())
}

/**
 * Menu flutuante de baixo: abas em pílula + botão redondo da IA ao lado.
 * A aba ativa ganha fundo laranja e mostra o nome; as outras ficam só no ícone.
 */
@Composable
fun <T> FloatingDock(
    items: List<DockItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onAi: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val boil = LocalBoil.current
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
    val primary = MaterialTheme.colorScheme.primary
    val outline = primary.copy(alpha = 0.35f)
    val haptic = LocalHapticFeedback.current
    // Posição FINAL de cada aba calculada na hora (ativa = ícone + nome; as outras só ícone).
    // Assim a gota vai direto para onde a aba vai terminar, sem perseguir a aba enquanto ela abre e fecha.
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge
    val labelW = remember(items, labelStyle, density) { items.map { measurer.measure(it.label, labelStyle).size.width.toFloat() } }
    val idx = items.indexOfFirst { it.key == selected }.coerceAtLeast(0)
    val (targetL, targetR) = with(density) {
        val collapsed = (TAB_PAD * 2 + ICON).toPx()
        val gap = TAB_GAP.toPx()
        val left = idx * (collapsed + gap)
        left to left + collapsed + LABEL_GAP.toPx() + labelW[idx]
    }
    val edges = rememberLiquidEdges(idx, targetL, targetR, true)

    Row(
        modifier.graphicsLayer {
            translationY = (1f - enter.value) * 120f
            alpha = enter.value.coerceIn(0f, 1f)
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val shape = RoundedCornerShape(50)
        Row(
            Modifier
                .shadow(14.dp, shape)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .drawWithContent {
                    drawContent()
                    roughPill(boil.value, outline, 503)
                }
                .padding(6.dp)
                .drawBehind { drawLiquid(edges, targetR - targetL, primary) },
            horizontalArrangement = Arrangement.spacedBy(TAB_GAP),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                DockTab(item, item.key == selected) {
                    if (item.key != selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(item.key)
                }
            }
        }
        if (onAi != null) AiDockButton(onAi)
    }
}

@Composable
private fun <T> DockTab(item: DockItem<T>, on: Boolean, onClick: () -> Unit) {
    val fg by animateColorAsState(if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, tween(260), label = "dockfg")
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .height(48.dp)
            .padding(horizontal = TAB_PAD),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(item.icon, item.label, tint = fg, modifier = Modifier.size(ICON))
        AnimatedVisibility(
            on,
            // Rápido: a gota segue a largura da aba, então uma aba lenta deixava a gota esticada no fim
            // Mesma mola da gota: a aba abre no mesmo ritmo em que a gota chega
            enter = expandHorizontally(liquidLead()) + fadeIn(tween(160)),
            exit = shrinkHorizontally(liquidLead()) + fadeOut(tween(100)),
        ) {
            Row {
                Spacer(Modifier.width(LABEL_GAP))
                Text(item.label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
            }
        }
    }
}

/** Botão redondo da IA: gradiente laranja, contorno rabiscado e um leve flutuar. */
@Composable
private fun AiDockButton(onClick: () -> Unit) {
    val boil = LocalBoil.current
    val t = rememberInfiniteTransition(label = "ai")
    val bob by t.animateFloat(-2.5f, 2.5f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    Box(
        Modifier
            .graphicsLayer { translationY = bob * density }
            .shadow(14.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(InterOrange, InterOrangeDeep)))
            .clickable(onClick = onClick)
            .drawWithContent {
                drawContent()
                val inset = 3.dp.toPx()
                scribbleStroke(
                    roughCircle(center, size.minDimension / 2 - inset, boil.value, 1.3f, 61),
                    Color.White.copy(alpha = 0.5f), 1.6.dp.toPx(),
                )
            }
            .size(60.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.AutoAwesome, "Perguntar à IA", tint = Color.White, modifier = Modifier.size(26.dp))
    }
}
