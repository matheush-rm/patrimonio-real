package com.matheus.patrimonio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import com.matheus.patrimonio.ui.theme.Brand

/*
 * "Boiling line": cada traço é redesenhado com um tremido diferente algumas vezes por segundo,
 * como desenho animado feito à mão. O quadro atual vive num State lido só na fase de desenho,
 * então a animação não recompõe a tela — só redesenha os Canvas.
 */

val LocalBoil = staticCompositionLocalOf<State<Int>> { mutableIntStateOf(0) }

private const val BOIL_FRAMES = 3
private const val BOIL_MS = 150L

@Composable
fun BoilProvider(content: @Composable () -> Unit) {
    val frame = remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(BOIL_MS)
            frame.intValue = (frame.intValue + 1) % BOIL_FRAMES
        }
    }
    CompositionLocalProvider(LocalBoil provides frame, content = content)
}

/** Ruído determinístico em [-1, 1]. */
fun noise(seed: Int, frame: Int, i: Int): Float {
    var h = seed * 73856093 xor (frame * 19349663) xor (i * 83492791)
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 32767.5f - 1f
}

/** Caminho tremido passando pelos pontos (reamostrado a cada [step] px e suavizado). */
fun roughPath(
    pts: List<Offset>,
    frame: Int,
    amp: Float,
    seed: Int,
    step: Float = 14f,
    closed: Boolean = false,
): Path {
    val path = Path()
    if (pts.size < 2) return path
    val out = ArrayList<Offset>()
    val n = pts.size
    val segs = if (closed) n else n - 1
    var k = 0
    for (s in 0 until segs) {
        val a = pts[s]
        val b = pts[(s + 1) % n]
        val d = (b - a).getDistance()
        val count = max(1, (d / step).toInt())
        for (j in 0 until count) {
            val t = j / count.toFloat()
            out += Offset(
                a.x + (b.x - a.x) * t + noise(seed, frame, k * 2) * amp,
                a.y + (b.y - a.y) * t + noise(seed, frame, k * 2 + 1) * amp,
            )
            k++
        }
    }
    if (!closed) {
        val last = pts.last()
        out += Offset(last.x + noise(seed, frame, k * 2) * amp * 0.5f, last.y + noise(seed, frame, k * 2 + 1) * amp * 0.5f)
    }
    path.moveTo(out[0].x, out[0].y)
    if (out.size == 2) {
        path.lineTo(out[1].x, out[1].y)
        return path
    }
    for (i in 1 until out.size - 1) {
        val p = out[i]
        val q = out[i + 1]
        path.quadraticBezierTo(p.x, p.y, (p.x + q.x) / 2f, (p.y + q.y) / 2f)
    }
    if (closed) {
        val p = out.last()
        val q = out[0]
        path.quadraticBezierTo(p.x, p.y, (p.x + q.x) / 2f, (p.y + q.y) / 2f)
        path.close()
    } else {
        path.lineTo(out.last().x, out.last().y)
    }
    return path
}

fun roughRect(r: Rect, frame: Int, amp: Float, seed: Int): Path =
    roughPath(listOf(r.topLeft, r.topRight, r.bottomRight, r.bottomLeft), frame, amp, seed, step = 18f, closed = true)

/** Retângulo de cantos arredondados tremido, para contornar cartões sem cortar nos cantos. */
fun roughRoundRect(r: Rect, corner: Float, frame: Int, amp: Float, seed: Int): Path {
    val c = corner.coerceAtMost(minOf(r.width, r.height) / 2)
    val steps = 5
    fun arc(cx: Float, cy: Float, from: Double) = (0..steps).map { k ->
        val a = from + (PI / 2) * k / steps
        Offset(cx + cos(a).toFloat() * c, cy + sin(a).toFloat() * c)
    }
    val pts = arc(r.right - c, r.top + c, -PI / 2) +
        arc(r.right - c, r.bottom - c, 0.0) +
        arc(r.left + c, r.bottom - c, PI / 2) +
        arc(r.left + c, r.top + c, PI)
    return roughPath(pts, frame, amp, seed, step = 14f, closed = true)
}

fun roughCircle(c: Offset, radius: Float, frame: Int, amp: Float, seed: Int, points: Int = 18): Path {
    val pts = (0 until points).map { i ->
        val a = (i.toFloat() / points) * 2 * PI.toFloat()
        val rr = radius + noise(seed + 7, frame, i) * amp
        Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
    }
    return roughPath(pts, frame, amp * 0.4f, seed, step = 1000f, closed = true)
}

fun DrawScope.scribbleStroke(path: Path, color: Color, width: Float) {
    drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Preenchimento hachurado (traços diagonais tremidos) dentro de [r]. */
fun DrawScope.hatch(r: Rect, color: Color, frame: Int, seed: Int, gap: Float = 9f, width: Float = 2.2f) {
    if (r.width <= 0f || r.height <= 0f) return
    clipRect(r.left, r.top, r.right, r.bottom) {
        var x = r.left - r.height
        var i = 0
        while (x < r.right) {
            val p = roughPath(
                listOf(Offset(x, r.bottom + 2f), Offset(x + r.height, r.top - 2f)),
                frame, 1.2f, seed + i * 31, step = 12f,
            )
            scribbleStroke(p, color, width)
            x += gap
            i++
        }
    }
}

/** Sublinhado de marca-texto, tremendo. */
@Composable
fun ScribbleUnderline(color: Color, modifier: Modifier = Modifier, width: Dp = 64.dp, seed: Int = 11) {
    val boil = LocalBoil.current
    val draw = remember { Animatable(0f) }
    LaunchedEffect(Unit) { draw.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    Canvas(modifier.width(width).height(10.dp)) {
        val f = boil.value
        val h = size.height
        val pts = listOf(
            Offset(2f, h * 0.55f),
            Offset(size.width * 0.35f, h * 0.35f),
            Offset(size.width * 0.7f, h * 0.6f),
            Offset(size.width - 2f, h * 0.4f),
        )
        clipRect(right = size.width * draw.value) {
            scribbleStroke(roughPath(pts, f, 1.6f, seed, step = 10f), color, 3.dp.toPx())
        }
    }
}

/** Círculo rabiscado girando — indicador de carregamento. */
@Composable
fun ScribbleLoader(color: Color, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val boil = LocalBoil.current
    val t = rememberInfiniteTransition(label = "loader")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "a")
    val sweep by t.animateFloat(0.25f, 0.8f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "s")
    Canvas(modifier.size(size)) {
        val f = boil.value
        val r = this.size.minDimension / 2 - 4.dp.toPx()
        val c = center
        val n = 14
        val pts = (0..n).map { i ->
            val a = (i.toFloat() / n) * sweep * 2 * PI.toFloat()
            Offset(c.x + cos(a) * r, c.y + sin(a) * r)
        }
        rotate(angle) { scribbleStroke(roughPath(pts, f, 1.8f, 3, step = 8f), color, 4.dp.toPx()) }
    }
}

/** Rabiscos decorativos (estrelinhas, moedas, espirais) que ficam tremendo no fundo. */
@Composable
fun HeaderDoodles(modifier: Modifier = Modifier, color: Color = Brand.on.copy(alpha = 0.16f)) {
    val boil = LocalBoil.current
    val t = rememberInfiniteTransition(label = "doodles")
    val drift by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "d")
    Canvas(modifier.fillMaxSize()) {
        val f = boil.value
        val w = size.width
        val h = size.height
        val s = 2.dp.toPx()
        val dy = drift * 4.dp.toPx()
        // estrela de 4 pontas
        fun star(cx: Float, cy: Float, r: Float, seed: Int) {
            scribbleStroke(roughPath(listOf(Offset(cx - r, cy), Offset(cx + r, cy)), f, 1.2f, seed, 6f), color, s)
            scribbleStroke(roughPath(listOf(Offset(cx, cy - r), Offset(cx, cy + r)), f, 1.2f, seed + 1, 6f), color, s)
            scribbleStroke(roughPath(listOf(Offset(cx - r * .55f, cy - r * .55f), Offset(cx + r * .55f, cy + r * .55f)), f, 1f, seed + 2, 6f), color, s * .7f)
        }
        // moedinha com cifrão
        fun coin(cx: Float, cy: Float, r: Float, seed: Int) {
            scribbleStroke(roughCircle(Offset(cx, cy), r, f, 1.6f, seed), color, s)
            scribbleStroke(roughCircle(Offset(cx, cy), r * 0.68f, f, 1.2f, seed + 5), color, s * 0.7f)
        }
        // espiral
        fun swirl(cx: Float, cy: Float, r: Float, seed: Int) {
            val pts = (0..28).map { i ->
                val a = i * 0.42f
                val rr = r * i / 28f
                Offset(cx + cos(a) * rr, cy + sin(a) * rr)
            }
            scribbleStroke(roughPath(pts, f, 1.2f, seed, 20f), color, s)
        }
        star(w * 0.86f, h * 0.20f + dy, 11.dp.toPx(), 1)
        coin(w * 0.72f, h * 0.52f - dy, 18.dp.toPx(), 20)
        swirl(w * 0.93f, h * 0.72f + dy, 16.dp.toPx(), 40)
        star(w * 0.58f, h * 0.86f - dy, 6.dp.toPx(), 60)
        star(w * 0.62f, h * 0.18f - dy, 5.dp.toPx(), 80)
        // onda no rodapé
        val wave = (0..10).map { i -> Offset(w * i / 10f, h - 10.dp.toPx() + sin(i * 1.3f) * 4.dp.toPx()) }
        scribbleStroke(roughPath(wave, f, 1.5f, 99, 16f), color, s)
    }
}
