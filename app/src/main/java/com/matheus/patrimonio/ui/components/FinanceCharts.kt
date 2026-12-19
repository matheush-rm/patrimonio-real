package com.matheus.patrimonio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.domain.Category
import com.matheus.patrimonio.ui.theme.Coral
import com.matheus.patrimonio.ui.theme.Positive
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// ---------------------------------------------------------------- Categorias

data class CategoryStyle(val icon: ImageVector, val color: Color)

private fun c(hex: Long) = Color(hex)

/** Ícone e cor de cada categoria. Cores escolhidas para conviver com as cores do app. */
fun styleOf(cat: Category): CategoryStyle = when (cat) {
    Category.RESTAURANTS -> CategoryStyle(Icons.Filled.Restaurant, c(0xFFFF8A65))
    Category.DELIVERY -> CategoryStyle(Icons.Filled.DeliveryDining, c(0xFFE5484D))
    Category.GROCERIES -> CategoryStyle(Icons.Filled.ShoppingCart, c(0xFF2BB3A3))
    Category.TRANSPORT -> CategoryStyle(Icons.Filled.LocalTaxi, c(0xFFE8A317))
    Category.CAR -> CategoryStyle(Icons.Filled.DirectionsCar, c(0xFF7C8796))
    Category.HOUSING -> CategoryStyle(Icons.Filled.Home, c(0xFF5E0A9A))
    Category.BILLS -> CategoryStyle(Icons.Filled.Bolt, c(0xFFF2B33D))
    Category.HEALTH -> CategoryStyle(Icons.Filled.MedicalServices, c(0xFF3FA7E0))
    Category.WELLNESS -> CategoryStyle(Icons.Filled.FitnessCenter, c(0xFF5FD39A))
    Category.SHOPPING -> CategoryStyle(Icons.Filled.ShoppingBag, c(0xFFC2459C))
    Category.CLOTHING -> CategoryStyle(Icons.Filled.Checkroom, c(0xFFE87BB5))
    Category.ELECTRONICS -> CategoryStyle(Icons.Filled.Devices, c(0xFF4A6CF7))
    Category.HOME -> CategoryStyle(Icons.Filled.Chair, c(0xFFA47551))
    Category.PET -> CategoryStyle(Icons.Filled.Pets, c(0xFFB98A3E))
    Category.SUBSCRIPTIONS -> CategoryStyle(Icons.Filled.Subscriptions, c(0xFF820AD1))
    Category.EDUCATION -> CategoryStyle(Icons.Filled.School, c(0xFF2F80ED))
    Category.LEISURE -> CategoryStyle(Icons.Filled.Celebration, c(0xFFFF6FB0))
    Category.TRAVEL -> CategoryStyle(Icons.Filled.Flight, c(0xFF19A7CE))
    Category.INSURANCE -> CategoryStyle(Icons.Filled.Shield, c(0xFF4C7A9E))
    Category.TAXES -> CategoryStyle(Icons.Filled.AccountBalance, c(0xFF8E6B5A))
    Category.FEES -> CategoryStyle(Icons.Filled.Percent, c(0xFFB04A4A))
    Category.LOANS -> CategoryStyle(Icons.Filled.RequestQuote, c(0xFF9C5BD6))
    Category.DONATIONS -> CategoryStyle(Icons.Filled.VolunteerActivism, c(0xFFEF7D57))
    Category.BETS -> CategoryStyle(Icons.Filled.Casino, c(0xFFD6455D))
    Category.PIX_OUT -> CategoryStyle(Icons.Filled.NorthEast, c(0xFFC89BF2))
    Category.BOLETOS -> CategoryStyle(Icons.Filled.Receipt, c(0xFF8C7BA6))
    Category.WITHDRAWAL -> CategoryStyle(Icons.Filled.LocalAtm, c(0xFF6E8B3D))
    Category.SERVICES -> CategoryStyle(Icons.Filled.Handyman, c(0xFF6C8EBF))
    Category.OTHER_EXPENSE -> CategoryStyle(Icons.Filled.MoreHoriz, c(0xFF9A93A3))
    Category.SALARY -> CategoryStyle(Icons.Filled.Work, c(0xFF0E9F5A))
    Category.TRANSFER_IN -> CategoryStyle(Icons.Filled.SouthWest, c(0xFF2BB3A3))
    Category.YIELD -> CategoryStyle(Icons.AutoMirrored.Filled.TrendingUp, c(0xFF5FD39A))
    Category.REFUND -> CategoryStyle(Icons.Filled.Redeem, c(0xFF3FA7E0))
    Category.BENEFITS -> CategoryStyle(Icons.Filled.CardGiftcard, c(0xFFE8A317))
    Category.OTHER_INCOME -> CategoryStyle(Icons.Filled.AttachMoney, c(0xFF7BC67E))
    Category.INTERNAL -> CategoryStyle(Icons.Filled.SyncAlt, c(0xFF9A93A3))
    Category.CARD_BILL -> CategoryStyle(Icons.Filled.CreditCard, c(0xFF9A93A3))
}

/** Bolha rabiscada com o ícone da categoria na cor dela. */
@Composable
fun CategoryIcon(cat: Category, size: Dp = 40.dp) {
    val st = styleOf(cat)
    BubbleIcon(st.icon, seed = cat.ordinal * 17 + 3, size = size, tint = st.color, bg = st.color.copy(alpha = 0.14f))
}

// ---------------------------------------------------------------- Rosca

/**
 * Rosca rabiscada: cada fatia é um traço grosso tremido que cresce ao aparecer.
 * Tocar numa fatia (ou passar o mouse) a destaca; o centro mostra o rótulo e o valor dela (ou o total).
 */
@Composable
fun ScribbleDonut(
    values: List<Double>,
    colors: List<Color>,
    centerTitle: String,
    centerValue: String,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 184.dp,
) {
    val boil = LocalBoil.current
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) }
    val focus by animateFloatAsState(if (selected != null) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "donut")
    val track = MaterialTheme.colorScheme.surfaceVariant
    val total = values.sum().takeIf { it > 0 } ?: 1.0
    val gapDeg = if (values.size > 1) 5f else 0f
    // O toque é tratado num pointerInput que vive enquanto os valores não mudam: lê sempre o estado atual
    val current by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelect)

    // Fatia embaixo do ponto; null no miolo
    fun sliceAt(o: Offset, side: Int): Int? {
        val c = side / 2f
        if (hypot(o.x - c, o.y - c) < side * 0.22f) return null
        // Ângulo a partir do topo, no sentido horário
        var a = Math.toDegrees(atan2((o.y - c).toDouble(), (o.x - c).toDouble())) + 90
        if (a < 0) a += 360
        var acc = 0.0
        return values.indexOfFirst { v -> acc += v / total * 360; a <= acc }.takeIf { it >= 0 }
    }
    // Com o mouse em cima a fatia já está destacada: o clique não pode apagar
    var hovering by remember { mutableStateOf(false) }

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.size(size)
                .mouseHover(values) { o ->
                    hovering = o != null
                    val hit = o?.takeIf { hypot(it.x - this.size.width / 2f, it.y - this.size.height / 2f) <= this.size.width / 2f }
                        ?.let { sliceAt(it, this.size.width) }
                    if (hit != current) select(hit)
                }
                .pointerInput(values) {
                    detectTapGestures { o ->
                        if (hovering) return@detectTapGestures
                        val hit = sliceAt(o, this.size.width)
                        select(if (hit == current) null else hit)
                    }
                }
        ) {
            val f = boil.value
            val stroke = this.size.minDimension * 0.13f
            val r = this.size.minDimension / 2 - stroke / 2 - 6.dp.toPx()
            val c = center
            scribbleStroke(roughCircle(c, r, f, 1.2f, 211, points = 40), track, stroke * 0.9f)
            var start = -90f
            values.forEachIndexed { i, v ->
                val sweep = (v / total * 360).toFloat() * grow.value
                val drawSweep = (sweep - gapDeg).coerceAtLeast(0.5f)
                val on = selected == i
                val dim = selected != null && !on
                val rr = r + if (on) 5.dp.toPx() * focus else 0f
                val steps = (drawSweep / 6f).toInt().coerceAtLeast(2)
                val pts = (0..steps).map { k ->
                    val ang = Math.toRadians((start + gapDeg / 2 + drawSweep * k / steps).toDouble())
                    Offset(c.x + (cos(ang) * rr).toFloat(), c.y + (sin(ang) * rr).toFloat())
                }
                val color = colors.getOrElse(i) { track }.let { if (dim) it.copy(alpha = 0.35f) else it }
                if (sweep > 0.5f) scribbleStroke(roughPath(pts, f, 1.4f, 220 + i * 7, step = 10f), color, if (on) stroke * 1.12f else stroke)
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(0.62f)) {
            Text(
                centerTitle, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2,
            )
            Text(centerValue, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

// ---------------------------------------------------------------- Entradas x saídas

/**
 * Por mês, duas barras rabiscadas lado a lado: entrou (verde) e saiu (coral).
 * O mês em andamento fica hachurado. Toque ou arraste para ver os valores.
 */
@Composable
fun DualBars(
    incomes: List<Double>,
    expenses: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    partialLast: Boolean = false,
    inColor: Color = Positive,
    outColor: Color = Coral,
    format: (Double) -> String = { Fmt.money(it) },
    signed: (Double) -> String = { Fmt.signed(it) },
    tipTitles: List<String> = labels,
) {
    val n = incomes.size
    if (n == 0 || expenses.size != n) return
    val boil = LocalBoil.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val tipBg = MaterialTheme.colorScheme.inverseSurface
    val tipFg = MaterialTheme.colorScheme.inverseOnSurface
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessVeryLow)) }
    val sel = rememberSelection()
    val appear by animateFloatAsState(if (sel.index != null) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "tip")
    val measurer = rememberTextMeasurer()
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(130.dp + TIP_SPACE).chartTouch(sel, n) { x, w -> (x / (w / n)).toInt() }) {
            val f = boil.value
            val g = grow.value
            val top = TIP_SPACE.toPx() + 4.dp.toPx()
            val chartH = size.height - top
            val max = (incomes + expenses).maxOrNull()?.takeIf { it > 0 } ?: 1.0
            val slot = size.width / n
            val barW = slot * 0.3f
            val gap = slot * 0.04f
            val shown = sel.last.coerceIn(0, n - 1)
            if (appear > 0.01f) {
                drawRoundRect(
                    inColor.copy(alpha = 0.08f * appear),
                    Offset(shown * slot + slot * 0.06f, top - 4.dp.toPx()),
                    androidx.compose.ui.geometry.Size(slot * 0.88f, chartH + 4.dp.toPx()),
                    CornerRadius(10.dp.toPx()),
                )
            }
            for (i in 0 until n) {
                val x0 = i * slot + slot / 2 - barW - gap / 2
                val dim = appear > 0.01f && i != shown
                val partial = partialLast && i == n - 1
                listOf(incomes[i] to inColor, expenses[i] to outColor).forEachIndexed { k, (v, col) ->
                    val h = (v.coerceAtLeast(0.0) / max * chartH).toFloat() * g
                    if (h < 0.5f) return@forEachIndexed
                    val x = x0 + k * (barW + gap)
                    val r = Rect(x, size.height - h, x + barW, size.height)
                    val cc = if (dim) col.copy(alpha = 0.3f) else col
                    if (partial) {
                        hatch(r, cc, f, i * 11 + k, gap = 6.dp.toPx(), width = 1.8.dp.toPx())
                        scribbleStroke(roughRect(r, f, 1.3f, i * 11 + k + 5), cc, 1.8.dp.toPx())
                    } else {
                        drawPath(roughRect(r, f, 1.5f, i * 11 + k + 5), cc)
                    }
                }
            }
            if (appear > 0.01f) {
                val lines = listOf(
                    "entrou ${format(incomes[shown])}" to tipFg,
                    "saiu ${format(expenses[shown])}" to tipFg.copy(alpha = 0.8f),
                    "sobrou ${signed(incomes[shown] - expenses[shown])}" to tipFg.copy(alpha = 0.65f),
                )
                drawTooltip(measurer, shown * slot + slot / 2, tipTitles.getOrElse(shown) { "" }, lines, tipBg, tipFg, appear, f)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, l ->
                Text(
                    l, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                    color = if (sel.index == i) inColor else muted, textAlign = TextAlign.Center,
                    fontWeight = if (sel.index == i) FontWeight.Bold else null,
                )
            }
        }
    }
}
