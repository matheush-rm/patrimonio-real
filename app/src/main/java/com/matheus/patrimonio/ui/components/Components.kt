package com.matheus.patrimonio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.lerp
import kotlin.math.roundToInt
import kotlin.math.abs
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.matheus.patrimonio.ui.theme.Brand

// ---------------------------------------------------------------- Estrutura

@Composable
fun SectionCard(
    title: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    info: String? = null,
    index: Int = 0,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.enterAnim(index).fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    BubbleIcon(icon, seed = title.hashCode())
                    Spacer(Modifier.width(12.dp))
                }
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (info != null) InfoDot(title, info)
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

/** Ícone dentro de uma bolha com contorno rabiscado tremendo. */
@Composable
fun BubbleIcon(
    icon: ImageVector,
    seed: Int = 0,
    size: Dp = 40.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
    bg: Color = MaterialTheme.colorScheme.primaryContainer,
) {
    val boil = LocalBoil.current
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val f = boil.value
            drawCircle(bg, radius = this.size.minDimension / 2 - 3.dp.toPx())
            scribbleStroke(roughCircle(center, this.size.minDimension / 2 - 2.dp.toPx(), f, 1.3f, seed), tint.copy(alpha = 0.55f), 1.6.dp.toPx())
        }
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Entrada escalonada: sobe e aparece. */
@Composable
fun Modifier.enterAnim(index: Int): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 70L)
        a.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow))
    }
    return this.graphicsLayer {
        alpha = a.value.coerceIn(0f, 1f)
        translationY = (1f - a.value) * 70f
    }
}

// ---------------------------------------------------------------- Info

/** Botão "i": a explicação fica escondida numa folha que sobe de baixo. */
@Composable
fun InfoDot(title: String, text: String, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    var open by remember { mutableStateOf(false) }
    Box(
        Modifier.size(32.dp).clip(CircleShape).clickable { open = true },
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Outlined.Info, "Como funciona", tint = tint.copy(alpha = 0.8f), modifier = Modifier.size(18.dp)) }
    if (open) InfoSheet(title, onDismiss = { open = false }) {
        text.split("\n").filter { it.isNotBlank() }.forEach { p ->
            if (p.startsWith("• ")) {
                Row(Modifier.padding(vertical = 3.dp)) {
                    Text("•", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(8.dp))
                    Text(p.removePrefix("• "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Text(p, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            ScribbleUnderline(MaterialTheme.colorScheme.primary, Modifier.padding(top = 2.dp, bottom = 12.dp), width = 80.dp)
            content()
        }
    }
}

// ---------------------------------------------------------------- Texto e chips

/** Valor que "conta" até o número final. */
@Composable
fun AnimatedAmount(
    value: Double,
    format: (Double) -> String,
    style: TextStyle,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(value) { anim.animateTo(value.toFloat(), tween(950, easing = FastOutSlowInEasing)) }
    val shown = if (anim.isRunning) anim.value.toDouble() else value
    Text(format(shown), style = style, color = color, modifier = modifier, maxLines = 1)
}

@Composable
fun Pill(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    bg: Color = MaterialTheme.colorScheme.surfaceVariant,
    modifier: Modifier = Modifier,
    leading: String? = null,
) {
    Surface(color = bg, shape = RoundedCornerShape(50), modifier = modifier) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (leading != null) {
                Text(leading, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, softWrap = false)
        }
    }
}

/** Quadradinho com rótulo e valor; usado em grade de 2 colunas. */
@Composable
fun RowScope.StatTile(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    info: String? = null,
    accent: Color? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.weight(1f),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (accent != null) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    label, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(vertical = if (info == null) 7.dp else 0.dp),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                if (info != null) InfoDot(label, info)
            }
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor, maxLines = 1)
        }
    }
}

@Composable
fun TileRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

/** Linha de legenda: bolinha colorida, rótulo e valor. */
@Composable
fun LegendRow(
    color: Color,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick) else Modifier)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.4f))
        // Pesos dividem a linha: um valor longo quebra linha em vez de espremer o rótulo até sumir
        Text(
            value, style = MaterialTheme.typography.bodyMedium, color = valueColor, textAlign = TextAlign.End,
            modifier = Modifier.weight(1f).padding(start = 12.dp),
        )
        if (onClick != null) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Ver no extrato",
                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Abas em pílula com contorno rabiscado (como o menu de baixo) e destaque líquido que desliza até a opção tocada. */
@Composable
fun <T> SegmentedTabs(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val idx = options.indexOf(selected).coerceAtLeast(0)
    val n = options.size.coerceAtLeast(1)
    val haptic = LocalHapticFeedback.current
    val boil = LocalBoil.current
    val primary = MaterialTheme.colorScheme.primary
    val outline = primary.copy(alpha = 0.35f)
    val on = MaterialTheme.colorScheme.onPrimary
    val off = MaterialTheme.colorScheme.onSurfaceVariant
    var widthPx by remember { mutableFloatStateOf(0f) }
    val w = widthPx / n
    val edges = rememberLiquidEdges(idx, idx * w, (idx + 1) * w, widthPx > 0f)
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .drawWithContent {
                drawContent()
                roughPill(boil.value, outline, 517)
            }
            .padding(5.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .drawBehind { drawLiquid(edges, w, primary) }
    ) {
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, o ->
                // A cor do texto acompanha o centro da gota
                val center = if (edges.ready) (edges.left.value + edges.right.value) / 2 else (idx + 0.5f) * w
                val t = if (w > 0f) (1f - abs(center - (i + 0.5f) * w) / w).coerceIn(0f, 1f) else if (i == idx) 1f else 0f
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(50)).clickable {
                        if (o != selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(o)
                    }.padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(label(o), style = MaterialTheme.typography.labelLarge, color = lerp(off, on, t), maxLines = 1) }
            }
        }
    }
}

@Composable
fun QuickAction(icon: ImageVector, label: String, seed: Int = 0, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(80.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
    ) {
        BubbleIcon(
            icon, seed = seed, size = 62.dp,
            tint = MaterialTheme.colorScheme.onSurface,
            bg = MaterialTheme.colorScheme.surface,
        )
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

// ---------------------------------------------------------------- Gráficos rabiscados

/** Barra de progresso hachurada. */
@Composable
fun ScribbleProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 16.dp,
    seed: Int = 0,
) {
    val boil = LocalBoil.current
    val target = fraction.coerceIn(0f, 1f)
    val p by animateFloatAsState(target, tween(1100, easing = FastOutSlowInEasing), label = "prog")
    val start = remember { Animatable(0f) }
    LaunchedEffect(Unit) { start.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val track = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    Canvas(modifier.fillMaxWidth().height(height)) {
        val f = boil.value
        val r = Rect(2f, 2f, size.width - 2f, size.height - 2f)
        drawRoundRect(track, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2))
        val w = r.width * p * start.value
        if (w > 1f) {
            val fill = Rect(r.left, r.top, r.left + w, r.bottom)
            drawPath(roughRect(fill, f, 1.4f, seed), color.copy(alpha = 0.3f))
            hatch(fill, color, f, seed, gap = 7.dp.toPx(), width = 2.dp.toPx())
            scribbleStroke(roughRect(fill, f, 1.4f, seed + 3), color, 2.dp.toPx())
        }
        scribbleStroke(roughRect(r, f, 1.2f, seed + 9), outline, 1.5.dp.toPx())
    }
}

// ---------------------------------------------------------------- Seleção por toque

/** Guarda o ponto tocado; some sozinho 2,5 s depois que o dedo sai. */
internal class ChartSelection {
    var index by mutableStateOf<Int?>(null)
    var last by mutableIntStateOf(0)
    var touching by mutableStateOf(false)
}

@Composable
internal fun rememberSelection(): ChartSelection {
    val sel = remember { ChartSelection() }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(sel.index) {
        sel.index?.let { sel.last = it; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }
    LaunchedEffect(sel.touching, sel.index) {
        if (!sel.touching && sel.index != null) {
            delay(2500)
            sel.index = null
        }
    }
    return sel
}

/** Posição do mouse enquanto passa por cima sem apertar; null quando sai. O toque do dedo não chega aqui. */
internal fun Modifier.mouseHover(key: Any?, onHover: PointerInputScope.(Offset?) -> Unit): Modifier =
    pointerInput(key) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                val p = event.changes.firstOrNull() ?: continue
                if (p.type != PointerType.Mouse) continue
                when (event.type) {
                    PointerEventType.Enter, PointerEventType.Move -> if (!p.pressed) onHover(this@pointerInput, p.position)
                    PointerEventType.Exit -> onHover(this@pointerInput, null)
                }
            }
        }
    }

/** Toque e arraste horizontal escolhem o ponto; arraste vertical continua rolando a tela. Com mouse, basta passar por cima. */
internal fun Modifier.chartTouch(sel: ChartSelection, count: Int, indexAt: (x: Float, width: Float) -> Int): Modifier =
    this
        .mouseHover(count) { o ->
            sel.touching = o != null
            sel.index = o?.let { indexAt(it.x, size.width.toFloat()).coerceIn(0, count - 1) }
        }
        .pointerInput(count) {
            detectTapGestures(onPress = { o ->
                sel.touching = true
                sel.index = indexAt(o.x, size.width.toFloat()).coerceIn(0, count - 1)
                tryAwaitRelease()
                sel.touching = false
            })
        }
        .pointerInput(count) {
            detectHorizontalDragGestures(
                onDragStart = { o -> sel.touching = true; sel.index = indexAt(o.x, size.width.toFloat()).coerceIn(0, count - 1) },
                onDragEnd = { sel.touching = false },
                onDragCancel = { sel.touching = false },
                onHorizontalDrag = { change, _ ->
                    change.consume()
                    sel.index = indexAt(change.position.x, size.width.toFloat()).coerceIn(0, count - 1)
                },
            )
        }

/** Balão rabiscado com título e linhas de valor, preso ao x do ponto escolhido. */
internal fun DrawScope.drawTooltip(
    measurer: TextMeasurer,
    x: Float,
    title: String,
    lines: List<Pair<String, Color>>,
    bg: Color,
    fg: Color,
    appear: Float,
    frame: Int,
) {
    if (appear <= 0.01f) return
    val titleStyle = TextStyle(fontSize = 11.sp, color = fg.copy(alpha = 0.8f))
    val valueStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold)
    val t = measurer.measure(title, titleStyle)
    val ls = lines.map { (s, c) -> measurer.measure(s, valueStyle.copy(color = c)) }
    val padH = 12.dp.toPx()
    val padV = 7.dp.toPx()
    val w = maxOf(t.size.width, ls.maxOfOrNull { it.size.width } ?: 0) + padH * 2
    val h = t.size.height + ls.sumOf { it.size.height } + padV * 2
    val left = (x - w / 2).coerceIn(0f, size.width - w)
    val top = 0f
    scale(0.85f + 0.15f * appear, Offset(x, h)) {
        val r = Rect(left, top, left + w, top + h)
        drawRoundRect(bg.copy(alpha = appear), r.topLeft, r.size, CornerRadius(12.dp.toPx()))
        scribbleStroke(roughRect(r, frame, 1.2f, 900), fg.copy(alpha = 0.35f * appear), 1.4.dp.toPx())
        // biquinho
        val tip = Path().apply {
            moveTo(x - 6.dp.toPx(), top + h - 1f)
            lineTo(x, top + h + 6.dp.toPx())
            lineTo(x + 6.dp.toPx(), top + h - 1f)
            close()
        }
        drawPath(tip, bg.copy(alpha = appear))
        var y = top + padV
        drawText(t, topLeft = Offset(left + padH, y), alpha = appear)
        y += t.size.height
        ls.forEach { l -> drawText(l, topLeft = Offset(left + padH, y), alpha = appear); y += l.size.height }
    }
}

/** Linha vertical tracejada à mão até o ponto escolhido. */
private fun DrawScope.drawGuide(x: Float, fromY: Float, toY: Float, color: Color, frame: Int) {
    var y = fromY
    var k = 0
    while (y < toY) {
        scribbleStroke(roughPath(listOf(Offset(x, y), Offset(x, minOf(y + 6.dp.toPx(), toY))), frame, 0.9f, 700 + k, 5f), color, 1.6.dp.toPx())
        y += 10.dp.toPx(); k++
    }
}

internal val TIP_SPACE = 52.dp

/**
 * Linha suave e tremida que se desenha da esquerda para a direita. Opcional: série tracejada de comparação.
 * Toque ou arraste o dedo para ver o valor de cada mês.
 */
@Composable
fun LineChart(
    values: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    secondary: List<Double>? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 130.dp,
    format: (Double) -> String = { Fmt.money(it) },
    tipTitles: List<String> = labels,
    secondaryLabel: String = "sem aportes",
    /** Linhas extras opcionais no balão de cada ponto (ex.: quanto rendeu no mês). */
    tipExtra: ((Int) -> List<String>)? = null,
    /** Espaço reservado para o balão acima do gráfico; aumente se ele tiver mais linhas. */
    tipSpace: Dp = TIP_SPACE,
) {
    if (values.size < 2) return
    val boil = LocalBoil.current
    val grid = MaterialTheme.colorScheme.outline
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val surface = MaterialTheme.colorScheme.surface
    val ink = MaterialTheme.colorScheme.onSurface
    val tipBg = MaterialTheme.colorScheme.inverseSurface
    val tipFg = MaterialTheme.colorScheme.inverseOnSurface
    val draw = remember { Animatable(0f) }
    LaunchedEffect(Unit) { draw.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)) }
    val sel = rememberSelection()
    val appear by animateFloatAsState(if (sel.index != null) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "tip")
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val padPx = with(density) { 10.dp.toPx() }
    val sec = secondary?.takeIf { it.size == values.size }
    Column(modifier) {
        Canvas(
            Modifier.fillMaxWidth().height(height + tipSpace).chartTouch(sel, values.size) { x, w ->
                kotlin.math.round((x - padPx) / ((w - padPx * 2) / (values.size - 1))).toInt()
            }
        ) {
            val f = boil.value
            val all = values + (sec ?: emptyList())
            val min = all.min()
            val max = all.max()
            val span = (max - min).takeIf { it > 1e-6 } ?: 1.0
            val pad = padPx
            val stepX = (size.width - pad * 2) / (values.size - 1)
            val top = tipSpace.toPx() + 6.dp.toPx()
            val h = size.height - top - 10.dp.toPx()
            fun pt(list: List<Double>, i: Int) = Offset(pad + i * stepX, top + h - ((list[i] - min) / span * h).toFloat())
            for (g in 0..2) {
                val y = top + h * g / 2f
                var x = 0f
                var k = 0
                while (x < size.width) {
                    scribbleStroke(roughPath(listOf(Offset(x, y), Offset(minOf(x + 8.dp.toPx(), size.width), y)), f, 0.8f, g * 100 + k, 6f), grid, 1.dp.toPx())
                    x += 14.dp.toPx(); k++
                }
            }
            val main = values.indices.map { pt(values, it) }
            val line = roughPath(main, f, 1.6f, 17, step = 10f)
            val shown = sel.last.coerceIn(0, values.lastIndex)
            if (appear > 0.01f) drawGuide(main[shown].x, top - 4.dp.toPx(), size.height, ink.copy(alpha = 0.45f * appear), f)
            clipRect(right = size.width * draw.value) {
                val area = Path().apply {
                    addPath(line)
                    lineTo(main.last().x, size.height)
                    lineTo(main.first().x, size.height)
                    close()
                }
                drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent), startY = top))
                sec?.let { s ->
                    val sp = s.indices.map { pt(s, it) }
                    for (i in 0 until sp.lastIndex) {
                        val a = sp[i]; val b = sp[i + 1]
                        for (j in 0 until 4 step 2) {
                            val s0 = a + (b - a) * (j / 4f)
                            val s1 = a + (b - a) * ((j + 1) / 4f)
                            scribbleStroke(roughPath(listOf(s0, s1), f, 1f, i * 10 + j, 8f), muted.copy(alpha = 0.7f), 2.dp.toPx())
                        }
                    }
                }
                scribbleStroke(line, color, 3.2.dp.toPx())
                main.forEachIndexed { i, p ->
                    if (i == main.lastIndex) return@forEachIndexed
                    drawCircle(color, 2.5.dp.toPx(), p)
                }
            }
            if (draw.value > 0.98f && appear < 0.99f) {
                val last = main.last()
                drawCircle(surface, 7.dp.toPx(), last)
                scribbleStroke(roughCircle(last, 6.dp.toPx(), f, 1f, 5), color, 2.5.dp.toPx())
                drawCircle(color, 3.dp.toPx(), last)
            }
            if (appear > 0.01f) {
                val p = main[shown]
                val r = (6.dp.toPx() + 3.dp.toPx() * appear)
                drawCircle(surface, r + 2.dp.toPx(), p)
                scribbleStroke(roughCircle(p, r, f, 1.2f, 6), color, 2.8.dp.toPx())
                drawCircle(color, 3.5.dp.toPx(), p)
                sec?.let { s ->
                    val q = pt(s, shown)
                    drawCircle(surface, 5.dp.toPx(), q)
                    scribbleStroke(roughCircle(q, 4.dp.toPx(), f, 1f, 8), muted, 2.dp.toPx())
                }
                val lines = buildList {
                    add(format(values[shown]) to tipFg)
                    sec?.let { s -> add("${format(s[shown])} $secondaryLabel" to tipFg.copy(alpha = 0.7f)) }
                    tipExtra?.invoke(shown)?.forEach { add(it to tipFg.copy(alpha = 0.7f)) }
                }
                drawTooltip(measurer, p.x, tipTitles.getOrElse(shown) { "" }, lines, tipBg, tipFg, appear, f)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEachIndexed { i, l ->
                Text(
                    l, style = MaterialTheme.typography.labelSmall,
                    color = if (sel.index == i) color else muted,
                    fontWeight = if (sel.index == i) FontWeight.Bold else null,
                )
            }
        }
    }
}

/**
 * Barras mensais rabiscadas que crescem ao aparecer. O último mês pode mostrar, hachurado,
 * a projeção até o fim do mês. A média aparece como linha tracejada.
 * Toque ou arraste o dedo para ver o valor de cada mês.
 */
@Composable
fun SpendBars(
    values: List<Double>,
    labels: List<String>,
    projectedLast: Double?,
    average: Double?,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    format: (Double) -> String = { Fmt.money(it) },
    tipTitles: List<String> = labels,
    tipValues: List<Double> = values,
) {
    if (values.isEmpty()) return
    val boil = LocalBoil.current
    val avgColor = MaterialTheme.colorScheme.onSurfaceVariant
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val tipBg = MaterialTheme.colorScheme.inverseSurface
    val tipFg = MaterialTheme.colorScheme.inverseOnSurface
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessVeryLow)) }
    val sel = rememberSelection()
    val appear by animateFloatAsState(if (sel.index != null) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "tip")
    val measurer = rememberTextMeasurer()
    val n = values.size
    Column(modifier) {
        Canvas(
            Modifier.fillMaxWidth().height(120.dp + TIP_SPACE).chartTouch(sel, n) { x, w -> (x / (w / n)).toInt() }
        ) {
            val f = boil.value
            val g = grow.value
            val top = TIP_SPACE.toPx() + 4.dp.toPx()
            val chartH = size.height - top
            val max = (values + listOfNotNull(projectedLast, average)).maxOrNull()?.takeIf { it > 0 } ?: 1.0
            val slot = size.width / n
            val barW = slot * 0.52f
            val shown = sel.last.coerceIn(0, n - 1)
            if (appear > 0.01f) {
                val sx = shown * slot + slot * 0.08f
                drawRoundRect(color.copy(alpha = 0.10f * appear), Offset(sx, top - 4.dp.toPx()), androidx.compose.ui.geometry.Size(slot * 0.84f, chartH + 4.dp.toPx()), CornerRadius(10.dp.toPx()))
            }
            values.forEachIndexed { i, v ->
                val x = i * slot + (slot - barW) / 2
                val isLast = i == n - 1
                val focus = appear > 0.01f && i == shown
                val dim = appear > 0.01f && i != shown
                if (isLast && projectedLast != null && projectedLast > v) {
                    val ph = (projectedLast / max * chartH).toFloat() * g
                    val r = Rect(x, size.height - ph, x + barW, size.height)
                    hatch(r, color.copy(alpha = 0.45f), f, i * 7 + 1, gap = 6.dp.toPx(), width = 1.6.dp.toPx())
                    scribbleStroke(roughRect(r, f, 1.3f, i * 7 + 2), color.copy(alpha = 0.6f), 1.6.dp.toPx())
                }
                val bh = (v / max * chartH).toFloat() * g
                if (bh > 0.5f) {
                    val r = Rect(x, size.height - bh, x + barW, size.height)
                    val c = when {
                        focus -> color
                        dim -> color.copy(alpha = 0.35f)
                        isLast -> color
                        else -> color.copy(alpha = 0.55f)
                    }
                    drawPath(roughRect(r, f, 1.5f, i * 7 + 3), c)
                }
            }
            if (average != null && average > 0) {
                val y = size.height - (average / max * chartH).toFloat() * g
                var x = 0f
                var k = 0
                while (x < size.width) {
                    scribbleStroke(roughPath(listOf(Offset(x, y), Offset(minOf(x + 10.dp.toPx(), size.width), y)), f, 1f, 500 + k, 6f), avgColor, 1.8.dp.toPx())
                    x += 16.dp.toPx(); k++
                }
            }
            if (appear > 0.01f) {
                val cx = shown * slot + slot / 2
                val lines = buildList {
                    add(format(tipValues.getOrElse(shown) { values[shown] }) to tipFg)
                    if (shown == n - 1 && projectedLast != null && projectedLast > values[shown]) add("previsto ${format(projectedLast)}" to tipFg.copy(alpha = 0.7f))
                    if (average != null && average > 0) add("média ${format(average)}" to tipFg.copy(alpha = 0.55f))
                }
                drawTooltip(measurer, cx, tipTitles.getOrElse(shown) { "" }, lines, tipBg, tipFg, appear, f)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, l ->
                Text(
                    l, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                    color = if (sel.index == i) color else muted, textAlign = TextAlign.Center,
                    fontWeight = if (sel.index == i) FontWeight.Bold else null,
                )
            }
        }
    }
}

/** Barra horizontal empilhada (ex.: salário + extras + rendimento). [scale] = valor que ocupa a largura toda. */
@Composable
fun StackBar(segments: List<Pair<Double, Color>>, scale: Double, modifier: Modifier = Modifier, seed: Int = 0, height: Dp = 26.dp) {
    val boil = LocalBoil.current
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)) }
    val track = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier.fillMaxWidth().height(height)) {
        val f = boil.value
        drawRoundRect(track, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
        val total = scale.takeIf { it > 0 } ?: return@Canvas
        var x = 0f
        segments.forEachIndexed { i, (v, c) ->
            if (v <= 0) return@forEachIndexed
            val w = (v / total * size.width).toFloat() * grow.value
            val r = Rect(x + 1f, 2f, x + w - 1f, size.height - 2f)
            if (r.width > 1f) drawPath(roughRect(r, f, 1.4f, seed + i * 13), c)
            x += w
        }
    }
}

/** Termômetro do mês: gasto (cheio), previsto (hachurado) e média (marcador). */
@Composable
fun SpendGauge(spent: Double, projected: Double, average: Double?, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val boil = LocalBoil.current
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) }
    val track = MaterialTheme.colorScheme.surfaceVariant
    val mark = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.fillMaxWidth().height(40.dp)) {
        val f = boil.value
        val barTop = 8.dp.toPx()
        val barH = 22.dp.toPx()
        val max = maxOf(spent, projected, average ?: 0.0).takeIf { it > 0 }?.times(1.08) ?: 1.0
        drawRoundRect(track, Offset(0f, barTop), androidx.compose.ui.geometry.Size(size.width, barH), androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()))
        val pw = (projected / max * size.width).toFloat() * grow.value
        val pr = Rect(0f, barTop + 1f, pw, barTop + barH - 1f)
        hatch(pr, color.copy(alpha = 0.5f), f, 71, gap = 7.dp.toPx(), width = 1.8.dp.toPx())
        scribbleStroke(roughRect(pr, f, 1.3f, 72), color.copy(alpha = 0.6f), 1.6.dp.toPx())
        val sw = (spent / max * size.width).toFloat() * grow.value
        if (sw > 1f) drawPath(roughRect(Rect(0f, barTop + 1f, sw, barTop + barH - 1f), f, 1.5f, 73), color)
        average?.takeIf { it > 0 }?.let { avg ->
            val x = (avg / max * size.width).toFloat()
            scribbleStroke(roughPath(listOf(Offset(x, 0f), Offset(x, size.height)), f, 1.2f, 74, 6f), mark, 2.5.dp.toPx())
        }
    }
}

/** Seta rabiscada "hoje → fim do mês". */
@Composable
fun ScribbleArrow(color: Color, modifier: Modifier = Modifier, up: Boolean = true) {
    val boil = LocalBoil.current
    Canvas(modifier.width(44.dp).height(28.dp)) {
        val f = boil.value
        val y0 = if (up) size.height * 0.75f else size.height * 0.25f
        val y1 = if (up) size.height * 0.3f else size.height * 0.7f
        val a = Offset(2f, y0)
        val b = Offset(size.width - 4f, y1)
        val mid = Offset(size.width * 0.5f, (y0 + y1) / 2 + (if (up) 6f else -6f))
        scribbleStroke(roughPath(listOf(a, mid, b), f, 1.4f, 31, 8f), color, 2.5.dp.toPx())
        val dir = (b - mid) / (b - mid).getDistance()
        val n = Offset(-dir.y, dir.x)
        val s = 7.dp.toPx()
        scribbleStroke(roughPath(listOf(b - dir * s + n * s * 0.7f, b, b - dir * s - n * s * 0.7f), f, 1f, 32, 5f), color, 2.5.dp.toPx())
    }
}

/** Embaixo da barra de uma meta: quanto já tem e quanto falta, lado a lado. */
@Composable
fun GoalAmounts(saved: Double, missing: Double, hide: Boolean) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.weight(1f)) {
            Text("guardado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(Fmt.money(saved, hide), style = MaterialTheme.typography.titleSmall)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("faltam", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                if (missing > 0.5) Fmt.money(missing, hide) else "nada 🎉",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Valor com rótulo em cima, num bloco translúcido (topo colorido). */
@Composable
fun RowScope.HeaderStat(emoji: String, label: String, value: String) {
    Surface(color = Brand.on.copy(alpha = 0.14f), shape = RoundedCornerShape(20.dp), modifier = Modifier.weight(1f)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text("$emoji  $label", style = MaterialTheme.typography.labelMedium, color = Brand.on.copy(alpha = 0.8f), maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = Brand.on, maxLines = 1, softWrap = false)
        }
    }
}
