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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.matheus.patrimonio.ui.theme.NuPurple
import com.matheus.patrimonio.ui.theme.NuPurpleDeep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Altura reservada no fim das telas com o menu flutuante, para ele não cobrir o conteúdo. */
val DOCK_SPACE = 112.dp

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
 * A aba ativa ganha fundo roxo e mostra o nome; as outras ficam só no ícone.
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
    // Onde cada aba está dentro do menu, para a gota saber para onde ir (as abas mudam de largura)
    val bounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    var originX by remember { mutableFloatStateOf(0f) }
    val idx = items.indexOfFirst { it.key == selected }.coerceAtLeast(0)
    val target = bounds[idx]
    val edges = rememberLiquidEdges(idx, target?.first ?: 0f, target?.second ?: 0f, target != null)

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
                .onGloballyPositioned { originX = it.positionInRoot().x }
                .drawBehind {
                    val t = target ?: return@drawBehind
                    drawLiquid(edges.left.value, edges.right.value, t.second - t.first, primary)
                },
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { i, item ->
                DockTab(
                    item, item.key == selected,
                    Modifier.onGloballyPositioned { c ->
                        val x = c.positionInRoot().x - originX
                        bounds[i] = x to x + c.size.width
                    },
                ) {
                    if (item.key != selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(item.key)
                }
            }
        }
        if (onAi != null) AiDockButton(onAi)
    }
}

@Composable
private fun <T> DockTab(item: DockItem<T>, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val fg by animateColorAsState(if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, tween(260), label = "dockfg")
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .height(48.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(item.icon, item.label, tint = fg, modifier = Modifier.size(22.dp))
        AnimatedVisibility(
            on,
            // Rápido: a gota segue a largura da aba, então uma aba lenta deixava a gota esticada no fim
            enter = expandHorizontally(spring(dampingRatio = 0.85f, stiffness = 900f)) + fadeIn(tween(160)),
            exit = shrinkHorizontally(spring(dampingRatio = 0.95f, stiffness = 1200f)) + fadeOut(tween(100)),
        ) {
            Row {
                Spacer(Modifier.width(8.dp))
                Text(item.label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
            }
        }
    }
}

/** Botão redondo da IA: gradiente roxo, contorno rabiscado e um leve flutuar. */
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
            .background(Brush.linearGradient(listOf(NuPurple, NuPurpleDeep)))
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
