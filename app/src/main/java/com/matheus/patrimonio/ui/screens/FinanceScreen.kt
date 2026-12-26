package com.matheus.patrimonio.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.roundToInt
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.domain.Bill
import com.matheus.patrimonio.domain.BillStatus
import com.matheus.patrimonio.domain.BillPart
import com.matheus.patrimonio.domain.CardBills
import com.matheus.patrimonio.domain.Category
import com.matheus.patrimonio.domain.Dashboard
import com.matheus.patrimonio.domain.CategoryTotal
import com.matheus.patrimonio.domain.CategoryType
import com.matheus.patrimonio.domain.Entry
import com.matheus.patrimonio.domain.EntryOrigin
import com.matheus.patrimonio.domain.FinanceView
import com.matheus.patrimonio.domain.Insights
import com.matheus.patrimonio.domain.Ledger
import com.matheus.patrimonio.domain.MonthSummary
import com.matheus.patrimonio.domain.Recurring
import com.matheus.patrimonio.domain.Tx
import com.matheus.patrimonio.ui.Screen
import com.matheus.patrimonio.ui.StatementPreset
import com.matheus.patrimonio.ui.UiState
import com.matheus.patrimonio.ui.components.AnimatedAmount
import com.matheus.patrimonio.ui.components.CardColumns
import com.matheus.patrimonio.ui.components.CategoryIcon
import com.matheus.patrimonio.ui.components.DOCK_SPACE
import com.matheus.patrimonio.ui.components.DualBars
import com.matheus.patrimonio.ui.components.Fmt
import com.matheus.patrimonio.ui.components.HeaderDoodles
import com.matheus.patrimonio.ui.components.HeaderStat
import com.matheus.patrimonio.ui.components.InfoSheet
import com.matheus.patrimonio.ui.components.LegendRow
import com.matheus.patrimonio.ui.components.LineChart
import com.matheus.patrimonio.ui.components.Pill
import com.matheus.patrimonio.ui.components.ScribbleDonut
import com.matheus.patrimonio.ui.components.ScribbleLoader
import com.matheus.patrimonio.ui.components.ScribbleProgress
import com.matheus.patrimonio.ui.components.ScribbleUnderline
import com.matheus.patrimonio.ui.components.SectionCard
import com.matheus.patrimonio.ui.components.SegmentedTabs
import com.matheus.patrimonio.ui.components.SpendBars
import com.matheus.patrimonio.ui.components.SpendGauge
import com.matheus.patrimonio.ui.components.StackBar
import com.matheus.patrimonio.ui.components.StatTile
import com.matheus.patrimonio.ui.components.TileRow
import com.matheus.patrimonio.ui.components.contentWidth
import com.matheus.patrimonio.ui.components.styleOf
import com.matheus.patrimonio.ui.theme.Brand
import com.matheus.patrimonio.ui.theme.Coral
import com.matheus.patrimonio.ui.theme.MoneyBig
import com.matheus.patrimonio.ui.theme.MoneyMid
import com.matheus.patrimonio.ui.theme.Negative
import com.matheus.patrimonio.ui.theme.Positive
import com.matheus.patrimonio.ui.theme.Warning
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/** Filtros do extrato. A categoria vem de um toque em "Para onde vai", "De onde vem" ou no cartão de crédito. */
private enum class Kind(val label: String) { ALL("Tudo"), IN("Entradas"), OUT("Saídas") }

/**
 * Filtro de categoria do extrato.
 * @param txs quando vem do cartão: só as compras que formam o valor tocado (de qualquer mês).
 * @param scope de onde veio, para o chip do filtro (ex.: "Fatura de jan").
 */
private data class StatementFilter(
    val category: Category? = null,
    val txs: Set<Tx>? = null,
    val scope: String? = null,
    /** Filtro pronto vindo do Patrimônio (salário, extras, cartões, conta). */
    val preset: StatementPreset? = null,
) {
    val label: String get() = (scope?.let { "$it · " } ?: "") + (preset?.label ?: category?.label.orEmpty())
    val income: Boolean get() = preset?.income ?: (category?.type == CategoryType.INCOME)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    ui: UiState,
    view: FinanceView?,
    summary: MonthSummary?,
    insights: Insights?,
    bills: CardBills?,
    onMonth: (YearMonth) -> Unit,
    onRefresh: () -> Unit,
    onToggleHide: () -> Unit,
    onDismissError: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onCancelSubscription: (Recurring, Boolean) -> Unit,
    preset: StatementPreset? = null,
    onPresetHandled: () -> Unit = {},
) {
    val hide = ui.local.hideValues
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var statementY by remember { mutableIntStateOf(0) }
    // Onde ficam os cartões do mês e, dentro deles, a fatura (para o atalho de Cartões do Patrimônio)
    var cardsY by remember { mutableIntStateOf(0) }
    var billY by remember { mutableIntStateOf(-1) }
    var pending by remember { mutableStateOf<StatementPreset?>(null) }
    var catFilter by remember { mutableStateOf<StatementFilter?>(null) }
    var detail by remember { mutableStateOf<Entry?>(null) }
    var subscription by remember { mutableStateOf<Recurring?>(null) }

    fun pick(f: StatementFilter) {
        catFilter = f
        scope.launch { scroll.animateScrollTo(statementY) }
    }

    // Veio de um toque no Patrimônio. Guarda o pedido aqui antes de limpar no ViewModel: limpar muda
    // a chave do efeito de baixo e cancelaria a rolagem no meio (era o que acontecia).
    LaunchedEffect(preset) {
        if (preset != null) {
            pending = preset
            onPresetHandled()
        }
    }
    LaunchedEffect(pending, view) {
        val p = pending ?: return@LaunchedEffect
        val v = view ?: return@LaunchedEffect
        onMonth(YearMonth.from(v.today))
        val billTxs = bills?.current?.parts?.flatMap { it.txs }?.toSet()?.takeIf { it.isNotEmpty() }
        catFilter = if (p == StatementPreset.CARD && billTxs != null) StatementFilter(txs = billTxs, scope = "Fatura aberta", preset = p)
            else StatementFilter(preset = p)
        delay(450) // espera a troca de aba e os cartões do mês aparecerem
        // Cartões vai para a fatura; o resto, para o extrato já filtrado
        val target = if (p == StatementPreset.CARD && billY >= 0) cardsY + billY else statementY
        scroll.animateScrollTo(target)
        pending = null
    }

    PullToRefreshBox(
        isRefreshing = ui.syncing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            FinanceHeader(ui, view, summary, hide, onMonth, onToggleHide, onRefresh, { onNavigate(Screen.SOURCES) }, { onNavigate(Screen.SETTINGS) })
            ui.error?.let { err -> Banner(err, Negative, onDismissError, errorAction(ui, onNavigate)) }
            if (view != null && summary != null) {
                Spacer(Modifier.height(10.dp))
                // Ao trocar de mês os cartões entram de novo (e os gráficos se redesenham), como na primeira abertura
                key(summary.month) {
                    CardColumns(Modifier.onGloballyPositioned { cardsY = it.positionInParent().y.toInt() }) {
                        WhereItGoesCard(summary, hide, 0) { pick(StatementFilter(it)) }
                        // Cartão (gasto do mês + faturas) é sempre o de agora: aparece só no mês atual
                        val d = ui.dashboard
                        if (summary.isCurrent && (bills != null || d?.cards?.isNotEmpty() == true)) {
                            Box(Modifier.onGloballyPositioned { billY = it.positionInParent().y.toInt() }) {
                                CreditCardCard(bills, d, hide, 1) { pick(it) }
                            }
                        } else {
                            SideEffect { billY = -1 }
                        }
                        PaceCard(summary, hide, 2)
                        WhereItComesCard(summary, hide, 3) { pick(StatementFilter(it)) }
                        InOutCard(view, summary, hide, 4)
                        if (summary.biggestExpenses.isNotEmpty()) BiggestCard(summary, hide, 5) { detail = it }
                        insights?.takeIf { it.recurring.isNotEmpty() || it.cancelled.isNotEmpty() }?.let {
                            RecurringCard(it.recurring, it.cancelled, hide, 6) { r -> subscription = r }
                        }
                    }
                }
                Box(Modifier.onGloballyPositioned { statementY = it.positionInParent().y.toInt() }.contentWidth()) {
                    StatementCard(view, summary.month, hide, catFilter, { catFilter = it }, 7) { detail = it }
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (ui.syncing) {
                        ScribbleLoader(MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text(ui.syncStep ?: "Buscando seus dados…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("Puxe para baixo ou toque em atualizar para buscar seus dados.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(DOCK_SPACE))
        }
    }
    detail?.let { e -> EntrySheet(e, hide) { detail = null } }
    subscription?.let { r ->
        SubscriptionSheet(r, hide, onCancelled = { onCancelSubscription(r, it); subscription = null }) { subscription = null }
    }
}

private fun signColor(v: Double) = if (v >= 0) Positive else Negative

// ---------------------------------------------------------------- Topo colorido

@Composable
private fun FinanceHeader(
    ui: UiState,
    view: FinanceView?,
    s: MonthSummary?,
    hide: Boolean,
    onMonth: (YearMonth) -> Unit,
    onToggleHide: () -> Unit,
    onRefresh: () -> Unit,
    onProfile: () -> Unit,
    onSettings: () -> Unit,
) {
    BrandHeader {
            TopBar(ui, "Suas finanças", onProfile, onToggleHide, onRefresh, onSettings)
            Spacer(Modifier.height(14.dp))

            // Seletor de mês: ‹ Dezembro de 2026 ›
            val months = view?.months.orEmpty()
            val idx = s?.let { months.indexOf(it.month) } ?: -1
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Brand.on.copy(alpha = 0.12f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { if (idx > 0) onMonth(months[idx - 1]) }, enabled = idx > 0, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Mês anterior", tint = Brand.on.copy(alpha = if (idx > 0) 1f else 0.3f))
                }
                Text(
                    s?.let { Fmt.monthYear(it.month) } ?: "—",
                    color = Brand.on, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                IconButton(onClick = { if (idx in 0 until months.lastIndex) onMonth(months[idx + 1]) }, enabled = idx in 0 until months.lastIndex, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Próximo mês", tint = Brand.on.copy(alpha = if (idx in 0 until months.lastIndex) 1f else 0.3f))
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Sobrou no mês", color = Brand.on.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyLarge)
            if (s != null) {
                AnimatedAmount(s.net, { Fmt.signed(it, hide) }, MoneyBig, Brand.on)
            } else {
                Text("—", color = Brand.on, style = MoneyBig)
            }
            ScribbleUnderline(Brand.on.copy(alpha = 0.55f), width = 120.dp, seed = 8)
            if (s != null) {
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeaderStat("💰", "Entrou", Fmt.money(s.income, hide))
                    HeaderStat("💸", "Saiu", Fmt.money(s.expense, hide))
                }
                Spacer(Modifier.height(12.dp))
                val status = buildString {
                    append("${s.entryCount} movimentações")
                    if (s.isCurrent) append(" · dia ${s.daysElapsed} de ${s.month.lengthOfMonth()}")
                    s.savingsRate?.let { append(" · guardou ${Fmt.pct(it, 0)} da renda") }
                }
                // Mesma largura da linha Entrou/Saiu: o texto costuma quebrar em duas linhas
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brand.on.copy(alpha = 0.10f)).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (s.net >= 0) Positive else Warning))
                    Spacer(Modifier.width(8.dp))
                    Text(status, color = Brand.on.copy(alpha = 0.9f), style = MaterialTheme.typography.labelSmall)
                }
            }
    }
}

// ---------------------------------------------------------------- Para onde vai

@Composable
private fun WhereItGoesCard(s: MonthSummary, hide: Boolean, index: Int, onPick: (Category) -> Unit) {
    val cats = s.expenseByCategory.filter { it.total > 0.5 }
    SectionCard(
        "Para onde vai", Icons.Filled.DonutLarge, index = index,
        info = "Saídas do mês por categoria, somando cartão e conta.\n" +
            "• Estornos abatem o gasto da própria categoria.\n" +
            "• Pagamento de fatura e transferências entre suas contas não entram (as compras já foram contadas uma a uma).\n" +
            "• Toque numa fatia para ver o valor; toque numa linha para abrir o extrato dela.",
    ) {
        if (cats.isEmpty()) {
            Text("Nenhuma saída neste mês ainda 🎉", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@SectionCard
        }
        // Rosca: 6 maiores + "Outras"
        val top = cats.take(6)
        val rest = cats.drop(6).sumOf { it.total }
        val values = top.map { it.total } + listOfNotNull(rest.takeIf { it > 0.5 })
        val colors = top.map { styleOf(it.category).color } + listOfNotNull(MaterialTheme.colorScheme.outline.takeIf { rest > 0.5 })
        var sel by remember { mutableStateOf<Int?>(null) }
        val selLabel = sel?.let { i -> top.getOrNull(i)?.category?.label ?: "Outras" }
        val selValue = sel?.let { i -> values.getOrNull(i) }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ScribbleDonut(
                values = values,
                colors = colors,
                centerTitle = if (selLabel != null && selValue != null) {
                    selLabel + " · " + Fmt.pct(selValue / s.expense.coerceAtLeast(0.01), 0)
                } else "Total de saídas",
                centerValue = Fmt.money(selValue ?: s.expense, hide),
                selected = sel,
                onSelect = { sel = it },
            )
        }
        Spacer(Modifier.height(12.dp))

        var all by remember { mutableStateOf(false) }
        val shown = if (all) cats else cats.take(6)
        val max = cats.maxOf { it.total }.coerceAtLeast(0.01)
        Column(Modifier.animateContentSize()) {
            shown.forEachIndexed { i, c -> CategoryRow(c, s, max, hide, i) { onPick(c.category) } }
        }
        if (cats.size > 6) {
            TextButton(onClick = { all = !all }) { Text(if (all) "Ver menos" else "Ver todas as ${cats.size} categorias") }
        }
    }
}

@Composable
private fun CategoryRow(c: CategoryTotal, s: MonthSummary, max: Double, hide: Boolean, i: Int, onClick: () -> Unit) {
    val st = styleOf(c.category)
    val base = if (c.category.type == CategoryType.INCOME) s.income else s.expense
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIcon(c.category, 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.category.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(Fmt.money(c.total, hide), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(5.dp))
            ScribbleProgress((c.total / max).toFloat(), color = st.color, height = 10.dp, seed = 600 + i)
            Spacer(Modifier.height(3.dp))
            val share = if (base > 0.5) Fmt.pct(c.total / base, 0) else "—"
            val vs = when {
                s.pastMonths == 0 -> ""
                c.avgMonthly <= 0.5 -> " · novo este mês"
                else -> {
                    // Mês em andamento: compara com a média proporcional aos dias já vividos
                    val ref = if (s.isCurrent) c.avgMonthly * s.daysElapsed / s.month.lengthOfMonth() else c.avgMonthly
                    val diff = c.total / ref.coerceAtLeast(0.01) - 1
                    " · média ${Fmt.money(c.avgMonthly, hide)}" + if (abs(diff) >= 0.15 && ref > 20) (if (diff > 0) " 🔺" else " 🔻") else ""
                }
            }
            Text("$share$vs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

// ---------------------------------------------------------------- Fatura do cartão

private enum class BillMode(val label: String) { BILLS("Faturas"), SPEND("Gastos"), ALL("Total") }

private fun monthName(ym: YearMonth) = Fmt.monthYear(ym).substringBefore(" ").lowercase()

/** Segmentos da barra: até 6 categorias e "outras". */
@Composable
private fun billSegments(b: Bill): List<Pair<Double, Color>> {
    val top = b.parts.take(6)
    val rest = b.parts.drop(6).sumOf { it.amount }
    return top.map { it.amount to styleOf(it.category).color } +
        listOfNotNull((rest to MaterialTheme.colorScheme.outline).takeIf { rest > 0.5 })
}

/**
 * Cartão de crédito: fatura atual e comprometido no topo, e três vistas —
 * as faturas mês a mês, o ritmo de gasto do mês e o total de todas as faturas.
 */
@Composable
private fun CreditCardCard(bills: CardBills?, d: Dashboard?, hide: Boolean, index: Int, onPick: (StatementFilter) -> Unit) {
    val modes = listOfNotNull(
        BillMode.BILLS.takeIf { bills != null && bills.timeline.isNotEmpty() },
        BillMode.SPEND.takeIf { d != null },
        BillMode.ALL.takeIf { bills != null && bills.upcoming.isNotEmpty() },
    )
    if (modes.isEmpty()) return
    var mode by remember { mutableStateOf(modes.first()) }
    if (mode !in modes) mode = modes.first()
    // Abre na fatura atual; as anteriores ficam à esquerda
    val pager = rememberPagerState(initialPage = bills?.currentIndex ?: 0) { bills?.timeline?.size ?: 0 }
    val scope = rememberCoroutineScope()

    SectionCard(
        "Cartão de crédito", Icons.Filled.CreditCard, index = index,
        info = "Tudo do cartão num lugar só, somando os cartões conectados.\n" +
            "• Faturas: abre na atual; deslize para a esquerda para ver as anteriores e para a direita para as próximas (parcelas já contratadas).\n" +
            "• Gastos: quanto já gastou no mês, o previsto até o fim (seu ritmo misturado com o histórico), a divisão por categoria e a média dos últimos 6 meses.\n" +
            "• Total: todas as faturas somadas.\n" +
            "Toque numa categoria para ver no extrato as compras que formam aquele valor.",
    ) {
        if (d != null) {
            if (d.cards.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    d.cards.forEach { c ->
                        val cb = bills?.byCard?.firstOrNull { it.card.sourceId == c.sourceId }
                        Pill("${c.institution} · fecha ${Fmt.shortDate(cb?.closeDate?.toString() ?: c.closeDate)} · vence ${Fmt.shortDate(cb?.dueDate?.toString() ?: c.dueDate)}", MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        if (modes.size > 1) {
            SegmentedTabs(modes, mode, { it.label }) { mode = it }
            Spacer(Modifier.height(14.dp))
        }
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                val fwd = targetState.ordinal > initialState.ordinal
                (slideInHorizontally(tween(280)) { w -> if (fwd) w / 5 else -w / 5 } + fadeIn(tween(280)))
                    .togetherWith(fadeOut(tween(120)))
                    .using(SizeTransform(clip = false))
            },
            label = "cardMode",
        ) { m ->
            when (m) {
                BillMode.BILLS -> if (bills != null) Column {
                    if (bills.timeline.size > 1) {
                        MonthStrip(bills.timeline, pager.currentPage + pager.currentPageOffsetFraction) { i ->
                            scope.launch { pager.animateScrollToPage(i) }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    HorizontalPager(
                        state = pager,
                        pageSpacing = 16.dp,
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth().animateContentSize(),
                    ) { page ->
                        val b = bills.timeline[page]
                        BillPage(
                            b, hide, seed = 900 + page * 37,
                            title = "Fatura de ${monthName(b.dueMonth)}",
                            onPick = { p -> onPick(p.toFilter("Fatura de ${Fmt.month(b.dueMonth)}")) },
                            badge = when (bills.status(b.dueMonth)) {
                                BillStatus.PAID -> "✅" to "paga"
                                BillStatus.TO_PAY -> "🗓️" to "a pagar"
                                BillStatus.OPEN -> "🟢" to "aberta"
                                BillStatus.CLOSED -> "🔒" to "fechada"
                                BillStatus.FUTURE -> "🔁" to "parcelas"
                            },
                        )
                    }
                }
                BillMode.SPEND -> if (d != null) CardSpendSection(d, hide) { p -> onPick(p.toFilter("Cartão em ${Fmt.month(YearMonth.from(d.today))}")) }
                BillMode.ALL -> if (bills != null) Column {
                    val all = bills.all
                    BillHeadline("Todas as faturas", all.total, hide, "📅" to "${bills.months.size} meses")
                    Spacer(Modifier.height(12.dp))
                    // Cada mês como uma barra por categoria; tocar abre o mês
                    val max = bills.months.maxOf { it.total }.coerceAtLeast(0.01)
                    bills.months.forEachIndexed { i, b ->
                        MonthBillRow(b, max, hide, 960 + i * 31) {
                            mode = BillMode.BILLS
                            scope.launch { pager.scrollToPage(bills.currentIndex + i) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    BillCategories(all, hide, seedBase = 990) { p -> onPick(p.toFilter("Todas as faturas")) }
                }
            }
        }
    }
}

/** Gasto do mês no cartão: termômetro contra a média, divisão por cartão e histórico. */
@Composable
private fun CardSpendSection(d: Dashboard, hide: Boolean, onPick: (BillPart) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text("Gasto em ${monthName(YearMonth.from(d.today))}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedAmount(d.spentThisMonth, { Fmt.money(it, hide) }, MoneyMid, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(10.dp))
            d.avgMonthlySpend?.takeIf { it > 0 }?.let { avg ->
                val diff = d.projectedMonthSpend / avg - 1
                Pill(
                    "${Fmt.signedPct(diff).substringBefore(",")}% vs média",
                    if (diff <= 0) Positive else Negative,
                    (if (diff <= 0) Positive else Negative).copy(alpha = 0.12f),
                    leading = if (diff <= 0) "👍" else "🔥",
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        SpendGauge(d.spentThisMonth, d.projectedMonthSpend, d.avgMonthlySpend)
        Spacer(Modifier.height(8.dp))
        LegendRow(MaterialTheme.colorScheme.primary, "Gasto até agora", Fmt.money(d.spentThisMonth, hide))
        LegendRow(Brand.projected, "Previsto até o fim do mês", Fmt.money(d.projectedMonthSpend, hide))
        d.avgMonthlySpend?.let { LegendRow(MaterialTheme.colorScheme.onSurface, "Média mensal", Fmt.money(it, hide)) }

        if (d.cards.size > 1 && d.cardSpendBySource.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            val maxCard = d.cardSpendBySource.maxOf { it.second }.coerceAtLeast(0.01)
            d.cardSpendBySource.forEachIndexed { i, (card, value) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(card.institution, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(90.dp))
                    ScribbleProgress((value / maxCard).toFloat(), Modifier.weight(1f), height = 12.dp, seed = 300 + i)
                    Spacer(Modifier.width(10.dp))
                    Text(Fmt.money(value, hide), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        // Para onde foi o gasto do mês
        if (d.cardSpendByCategory.parts.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("Por categoria", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            BillCategories(d.cardSpendByCategory, hide, seedBase = 1200, onPick = onPick)
        }
        if (d.spendHistory.size >= 2) {
            Spacer(Modifier.height(16.dp))
            SpendBars(
                values = d.spendHistory.map { it.value },
                labels = d.spendHistory.map { Fmt.month(it.month) },
                projectedLast = d.projectedMonthSpend,
                average = d.avgMonthlySpend,
                format = { Fmt.money(it, hide) },
                tipTitles = d.spendHistory.map { Fmt.monthYear(it.month) },
            )
        }
    }
}

/** Faixa de meses com mini barras; o destaque acompanha o arrasto do pager. */
@Composable
private fun MonthStrip(months: List<Bill>, position: Float, onPick: (Int) -> Unit) {
    val itemW = 56.dp
    val scroll = rememberScrollState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val sel = position.roundToInt()
    LaunchedEffect(sel) {
        val px = with(density) { itemW.toPx() }
        scroll.animateScrollTo(((sel - 2) * px).toInt().coerceAtLeast(0))
    }
    val max = months.maxOf { it.total }.coerceAtLeast(0.01)
    val primary = MaterialTheme.colorScheme.primary
    Box(Modifier.horizontalScroll(scroll)) {
        // Destaque que desliza
        Box(
            Modifier.offset(x = itemW * position).width(itemW).height(78.dp)
                .clip(RoundedCornerShape(18.dp)).background(primary.copy(alpha = 0.14f))
        )
        Row {
            months.forEachIndexed { i, b ->
                val t = (1f - abs(position - i)).coerceIn(0f, 1f)
                Column(
                    Modifier.width(itemW).height(78.dp).clip(RoundedCornerShape(18.dp)).clickable { onPick(i) }
                        .padding(top = 8.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    val h = (40 * (b.total / max)).toFloat().coerceAtLeast(3f)
                    Box(
                        Modifier.width(18.dp).height(h.dp).clip(RoundedCornerShape(6.dp))
                            .background(lerp(MaterialTheme.colorScheme.outline, primary, t))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        Fmt.month(b.dueMonth), style = MaterialTheme.typography.labelMedium,
                        color = lerp(MaterialTheme.colorScheme.onSurfaceVariant, primary, t),
                        fontWeight = if (t > 0.5f) FontWeight.Bold else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun BillHeadline(title: String, total: Double, hide: Boolean, badge: Pair<String, String>?) {
    Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(verticalAlignment = Alignment.CenterVertically) {
        AnimatedAmount(total, { Fmt.money(it, hide) }, MoneyMid, modifier = Modifier.weight(1f, fill = false))
        badge?.let { (emoji, text) ->
            Spacer(Modifier.width(10.dp))
            Pill(text, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, leading = emoji)
        }
    }
}

@Composable
private fun BillPage(b: Bill, hide: Boolean, seed: Int, title: String, badge: Pair<String, String>?, onPick: (BillPart) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        BillHeadline(title, b.total, hide, badge)
        Spacer(Modifier.height(12.dp))
        BillCategories(b, hide, seed, onPick)
    }
}

@Composable
private fun BillCategories(b: Bill, hide: Boolean, seedBase: Int, onPick: (BillPart) -> Unit) {
    if (b.parts.isEmpty()) {
        Text("Nenhuma compra ainda 🎉", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val sum = b.parts.sumOf { it.amount }
    StackBar(billSegments(b), sum, seed = seedBase)
    Spacer(Modifier.height(8.dp))
    var all by remember { mutableStateOf(false) }
    val shown = if (all) b.parts else b.parts.take(5)
    val max = b.parts.maxOf { it.amount }.coerceAtLeast(0.01)
    Column(Modifier.animateContentSize()) {
        shown.forEachIndexed { i, p -> BillPartRow(p, sum, max, hide, seedBase + i) { onPick(p) } }
    }
    if (b.parts.size > 5) {
        TextButton(onClick = { all = !all }) { Text(if (all) "Ver menos" else "Ver todas as ${b.parts.size} categorias") }
    }
    if (b.adjustments < -1) {
        LegendRow(Positive, "Estornos e créditos", Fmt.signed(b.adjustments, hide), Positive)
    }
}

@Composable
private fun BillPartRow(p: BillPart, total: Double, max: Double, hide: Boolean, seed: Int, onClick: () -> Unit) {
    val st = styleOf(p.category)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIcon(p.category, 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.category.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(Fmt.money(p.amount, hide), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScribbleProgress((p.amount / max).toFloat(), Modifier.weight(1f), color = st.color, height = 10.dp, seed = seed)
                Spacer(Modifier.width(10.dp))
                Text(
                    Fmt.pct(p.amount / total.coerceAtLeast(0.01), 0), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(34.dp), textAlign = TextAlign.End,
                )
            }
        }
    }
}

/** Do cartão para o extrato: a categoria tocada e as compras que formam o valor dela. */
private fun BillPart.toFilter(scope: String) = StatementFilter(category, txs.toSet().takeIf { it.isNotEmpty() }, scope)

/** Mês, barra empilhada por categoria (na escala do maior mês) e valor. */
@Composable
private fun MonthBillRow(b: Bill, max: Double, hide: Boolean, seed: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(Fmt.month(b.dueMonth), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(42.dp))
        Row(Modifier.weight(1f)) {
            val frac = (b.total / max).toFloat().coerceIn(0.02f, 1f)
            StackBar(billSegments(b), b.parts.sumOf { it.amount }, Modifier.weight(frac), seed = seed, height = 20.dp)
            if (frac < 1f) Spacer(Modifier.weight(1f - frac))
        }
        Spacer(Modifier.width(10.dp))
        Text(Fmt.money(b.total, hide), style = MaterialTheme.typography.labelLarge)
    }
}

// ---------------------------------------------------------------- Ritmo

@Composable
private fun PaceCard(s: MonthSummary, hide: Boolean, index: Int) {
    SectionCard(
        "Ritmo de gastos", Icons.Filled.Speed, index = index,
        info = "Quanto já saiu, somando dia a dia.\n" +
            "A linha tracejada é como os meses anteriores costumam acumular até o mesmo dia — dá para ver se você está acima ou abaixo do seu normal.",
    ) {
        val cum = s.cumulative
        val avg = s.avgCumulative
        if (avg != null && cum.isNotEmpty()) {
            val ref = avg[(cum.size - 1).coerceAtMost(avg.lastIndex)]
            val diff = cum.last() - ref
            val up = diff > 0
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    "${Fmt.money(abs(diff), hide)} ${if (up) "acima" else "abaixo"} do normal" + if (s.isCurrent) " para o dia ${s.daysElapsed}" else "",
                    if (up) Negative else Positive,
                    (if (up) Negative else Positive).copy(alpha = 0.12f),
                    leading = if (up) "🔥" else "👍",
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        if (cum.size >= 2) {
            val n = cum.size
            LineChart(
                values = cum,
                labels = List(n) { i -> if (i == 0 || (i + 1) % 5 == 0 || i == n - 1) "${i + 1}" else "" },
                secondary = avg?.take(n),
                color = Coral,
                format = { Fmt.money(it, hide) },
                tipTitles = List(n) { "dia ${it + 1}" },
                secondaryLabel = "na média",
            )
        } else {
            Text("O gráfico aparece a partir do 2º dia do mês.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        TileRow {
            StatTile("Por dia", Fmt.money(s.dailyAvg, hide), accent = Coral)
            if (s.isCurrent) {
                StatTile(
                    "Fecha o mês em", "~" + Fmt.money(s.dailyAvg * s.month.lengthOfMonth(), hide),
                    info = "Se o ritmo de gasto por dia continuar igual até o fim do mês.",
                )
            } else {
                StatTile("Média mensal", s.avgExpense?.let { Fmt.money(it, hide) } ?: "—")
            }
        }
        TileRow {
            StatTile("No cartão", Fmt.money(s.cardExpense, hide), accent = MaterialTheme.colorScheme.primary)
            StatTile("Na conta", Fmt.money(s.accountExpense, hide), accent = Warning, info = "Pix, boletos, débitos e saques. Sem pagamento de fatura nem transferências entre suas contas.")
        }
    }
}

// ---------------------------------------------------------------- De onde vem

@Composable
private fun WhereItComesCard(s: MonthSummary, hide: Boolean, index: Int, onPick: (Category) -> Unit) {
    val cats = s.incomeByCategory.filter { it.total > 0.5 }
    SectionCard(
        "De onde vem", Icons.Filled.AccountBalanceWallet, index = index,
        info = "Entradas do mês por tipo. O salário é reconhecido pelo valor e dia informados em Ajustes (ou pela categoria do banco).\n" +
            "Transferências entre suas contas e resgates de caixinhas não contam como entrada.",
    ) {
        if (cats.isEmpty()) {
            Text("Nenhuma entrada neste mês ainda.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@SectionCard
        }
        StackBar(cats.map { it.total to styleOf(it.category).color }, s.income, seed = 700)
        Spacer(Modifier.height(10.dp))
        val max = cats.maxOf { it.total }.coerceAtLeast(0.01)
        cats.forEachIndexed { i, c -> CategoryRow(c, s, max, hide, 20 + i) { onPick(c.category) } }
        s.avgIncome?.let { avg ->
            Spacer(Modifier.height(6.dp))
            LegendRow(MaterialTheme.colorScheme.onSurface, "Média de entradas", Fmt.money(avg, hide))
        }
    }
}

// ---------------------------------------------------------------- Entradas x saídas por mês

@Composable
private fun InOutCard(view: FinanceView, s: MonthSummary, hide: Boolean, index: Int) {
    val hist = view.history.filter { it.income > 0.5 || it.expense > 0.5 }.takeLast(7)
    if (hist.isEmpty()) return
    SectionCard(
        "Entradas x saídas", Icons.Filled.BarChart, index = index,
        info = "Verde é o que entrou, coral o que saiu, mês a mês. O mês atual fica hachurado porque ainda não acabou.\nToque numa barra para ver quanto sobrou.",
    ) {
        DualBars(
            incomes = hist.map { it.income },
            expenses = hist.map { it.expense },
            labels = hist.map { Fmt.month(it.month) },
            partialLast = hist.last().partial,
            format = { Fmt.money(it, hide) },
            signed = { Fmt.signed(it, hide) },
            tipTitles = hist.map { Fmt.monthYear(it.month) + if (it.partial) " (até hoje)" else "" },
        )
        Spacer(Modifier.height(10.dp))
        val past = hist.filter { !it.partial }
        TileRow {
            StatTile(
                "Sobra média", past.takeIf { it.isNotEmpty() }?.let { p -> Fmt.signed(p.map { it.net }.average(), hide) } ?: "—",
                past.takeIf { it.isNotEmpty() }?.let { p -> signColor(p.map { it.net }.average()) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                accent = Positive,
            )
            val best = past.maxByOrNull { it.net }
            StatTile("Melhor mês", best?.let { "${Fmt.month(it.month)} ${Fmt.signed(it.net, hide)}" } ?: "—", accent = Coral)
        }
        if (s.savingsRate != null) {
            Spacer(Modifier.height(4.dp))
            LegendRow(signColor(s.net), "Guardou em ${Fmt.month(s.month).lowercase()}", Fmt.pct(s.savingsRate!!, 0) + " da renda")
        }
    }
}

// ---------------------------------------------------------------- Maiores gastos

@Composable
private fun BiggestCard(s: MonthSummary, hide: Boolean, index: Int, onOpen: (Entry) -> Unit) {
    SectionCard("Maiores gastos", Icons.Filled.LocalFireDepartment, index = index) {
        s.biggestExpenses.forEach { e -> EntryRow(e, hide, showDate = true) { onOpen(e) } }
    }
}

// ---------------------------------------------------------------- Recorrentes

@Composable
private fun RecurringCard(list: List<Recurring>, cancelled: List<Recurring>, hide: Boolean, index: Int, onOpen: (Recurring) -> Unit) {
    var showCancelled by remember { mutableStateOf(false) }
    SectionCard(
        "Assinaturas e recorrentes", Icons.Filled.Repeat, index = index,
        info = "Assinaturas conhecidas (Claude, ChatGPT, Spotify…) e cobranças que se repetem no cartão com valor parecido.\n" +
            "• Compras parceladas e IOF não entram.\n" +
            "• Sem cobrança há mais de 45 dias, a assinatura fica cinza e não soma no total.\n" +
            "• Cancelou? Toque nela e marque como cancelada: sai da lista e do total, e volta sozinha se for cobrada de novo.",
    ) {
        val total = list.filter { it.active }.sumOf { it.monthly }
        Pill(
            if (total < 0.005) "Nenhuma cobrança recente" else "Você paga cerca de ${Fmt.money(total, hide)} por mês",
            MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer,
        )
        Spacer(Modifier.height(8.dp))
        list.forEach { r -> RecurringRow(r, hide) { onOpen(r) } }
        if (cancelled.isNotEmpty()) {
            TextButton(onClick = { showCancelled = !showCancelled }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showCancelled) "Esconder canceladas" else "Ver canceladas (${cancelled.size})")
            }
            if (showCancelled) cancelled.forEach { r -> RecurringRow(r, hide) { onOpen(r) } }
        }
    }
}

@Composable
private fun RecurringRow(r: Recurring, hide: Boolean, onClick: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    // Cinza = não soma no total
    val color = if (r.cancelled || !r.active) muted else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIcon(Category.SUBSCRIPTIONS, 34.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(r.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, color = color)
            val months = if (r.months == 1) "em 1 mês" else "em ${r.months} meses"
            val last = Fmt.shortDate(r.lastCharge.toString())
            val sub = if (r.cancelled) "Última em $last" else if (r.active) months else "Sem cobrança recente · última em $last"
            Text(sub, style = MaterialTheme.typography.labelSmall, color = muted)
        }
        Text(Fmt.money(r.monthly, hide), style = MaterialTheme.typography.labelLarge, color = color)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = muted, modifier = Modifier.size(18.dp))
    }
}

/** Detalhes da assinatura e o botão de marcar como cancelada (ou desfazer). */
@Composable
private fun SubscriptionSheet(r: Recurring, hide: Boolean, onCancelled: (Boolean) -> Unit, onDismiss: () -> Unit) {
    InfoSheet(r.name, onDismiss) {
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                DetailRow("Valor por mês", "~${Fmt.money(r.monthly, hide)}")
                DetailRow("Última cobrança", r.lastCharge.format(longDate).replaceFirstChar { it.uppercase() }, last = true)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (r.cancelled) "Marcada como cancelada: não soma no total. Se for cobrada de novo, volta sozinha para a lista."
            else "Já cancelou? Ela sai da lista e do total de assinaturas, e volta sozinha se for cobrada de novo. Isso só muda o app: não cancela o serviço.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Button(onClick = { onCancelled(!r.cancelled) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (r.cancelled) "Não está cancelada" else "Marcar como cancelada")
        }
    }
}

// ---------------------------------------------------------------- Extrato

private val dayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d 'de' MMM", Fmt.BR)

private fun dayLabel(d: LocalDate, today: LocalDate): String = when (d) {
    today -> "Hoje"
    today.minusDays(1) -> "Ontem"
    else -> d.format(dayFmt).replace(".", "").replaceFirstChar { it.uppercase() }
}

@Composable
private fun StatementCard(
    view: FinanceView,
    month: YearMonth,
    hide: Boolean,
    catFilter: StatementFilter?,
    onCatFilter: (StatementFilter?) -> Unit,
    index: Int,
    onOpen: (Entry) -> Unit,
) {
    var kind by remember { mutableStateOf(Kind.ALL) }
    var query by remember { mutableStateOf("") }
    var showNeutral by remember { mutableStateOf(false) }
    var limit by remember(month, kind, query, catFilter, showNeutral) { mutableIntStateOf(40) }
    LaunchedEffect(catFilter) {
        catFilter?.let { kind = if (it.income) Kind.IN else Kind.ALL }
    }

    val q = query.trim().lowercase()
    val cat = catFilter?.category
    val txs = catFilter?.txs
    val preset = catFilter?.preset
    // Com busca (ou vindo do cartão, cujas compras podem ser de outros meses), procura em todos os meses;
    // senão, só no mês escolhido
    val allMonths = q.isNotEmpty() || txs != null
    val filtered = view.entries.filter { e ->
        (allMonths || YearMonth.from(e.date) == month) &&
            (showNeutral || e.counts || e.category == Category.CARD_BILL || cat == e.category) &&
            (if (txs != null) e.tx in txs else (cat == null || e.category == cat) && (preset == null || preset.matches(e))) &&
            when (kind) { Kind.ALL -> true; Kind.IN -> e.amount > 0; Kind.OUT -> e.amount < 0 } &&
            (q.isEmpty() || q in e.title.lowercase() || q in e.rawDescription.lowercase() || q in e.category.label.lowercase())
    }

    SectionCard(
        "Extrato", Icons.Filled.Receipt, index = index,
        info = "Todas as entradas e saídas: compras do cartão e movimentações das contas, já com categoria.\n" +
            "• A busca procura em todos os meses.\n" +
            "• Pagamento de fatura aparece como saída, mas não soma nos gastos: as compras já foram contadas.\n" +
            "• Transferências entre suas contas ficam escondidas; ligue \"Entre contas\" para ver.",
    ) {
        SegmentedTabs(Kind.entries, kind, { it.label }) { kind = it }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            query, { query = it },
            placeholder = { Text("Buscar no extrato") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Limpar") } },
            singleLine = true,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            catFilter?.let { f ->
                val st = f.category?.let { styleOf(it) }
                val color = st?.color ?: if (f.income) Positive else MaterialTheme.colorScheme.primary
                Pill(
                    f.label + "  ✕", color, color.copy(alpha = 0.14f),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onCatFilter(null) },
                )
            }
            Pill(
                "Entre contas", if (showNeutral) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                if (showNeutral) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable { showNeutral = !showNeutral },
                leading = "🔄",
            )
            val inSum = filtered.filter { it.amount > 0 && it.counts }.sumOf { it.amount }
            val outSum = filtered.filter { it.amount < 0 && it.counts }.sumOf { -it.amount }
            Pill("${filtered.size} itens", MaterialTheme.colorScheme.onSurfaceVariant)
            if (inSum > 0.5) Pill("+" + Fmt.money(inSum, hide), Positive, Positive.copy(alpha = 0.12f))
            if (outSum > 0.5) Pill("−" + Fmt.money(outSum, hide), Negative, Negative.copy(alpha = 0.12f))
        }
        Spacer(Modifier.height(6.dp))

        if (filtered.isEmpty()) {
            Text(
                if (q.isNotEmpty()) "Nada encontrado para \"$query\"." else "Nenhuma movimentação com esses filtros.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp),
            )
            return@SectionCard
        }

        Column(Modifier.animateContentSize()) {
            filtered.take(limit).groupBy { it.date }.forEach { (day, list) ->
                Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        dayLabel(day, view.today) + if (allMonths && YearMonth.from(day) != YearMonth.from(view.today)) " ${day.year}" else "",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                    )
                    val net = list.filter { it.counts }.sumOf { it.amount }
                    if (abs(net) > 0.005) Text(Fmt.signed(net, hide), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                list.forEach { e -> EntryRow(e, hide) { onOpen(e) } }
            }
        }
        if (filtered.size > limit) {
            TextButton(onClick = { limit += 60 }, modifier = Modifier.fillMaxWidth()) {
                Text("Ver mais (${filtered.size - limit} restantes)")
            }
        }
    }
}

@Composable
private fun EntryRow(e: Entry, hide: Boolean, showDate: Boolean = false, onClick: () -> Unit) {
    // Pagamento de fatura é saída da conta, mesmo sem somar nos gastos
    val neutral = !e.counts && e.category != Category.CARD_BILL
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIcon(e.category, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                e.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (neutral) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            val sub = buildList {
                if (showDate) add(Fmt.shortDate(e.date.toString()))
                add(e.category.label)
                add(if (e.origin == EntryOrigin.CARD) "${e.institution} cartão" else e.institution)
                e.installment?.let { add("parcela $it") }
            }.filter { it.isNotBlank() }.joinToString(" · ")
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            Fmt.signed(e.amount, hide),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = when {
                neutral -> MaterialTheme.colorScheme.onSurfaceVariant
                e.amount > 0 -> Positive
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

private val longDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", Fmt.BR)

/** Onde a movimentação aconteceu, sem o nome jurídico comprido que alguns bancos mandam. */
private fun whereLabel(e: Entry): String {
    val short = e.sourceName.takeIf { it.length <= 24 && !it.contains("S.A", ignoreCase = true) }
    return if (e.origin == EntryOrigin.CARD) "Cartão ${e.institution}" + (short?.let { " · $it" } ?: "")
    else "Conta ${e.institution}"
}

@Composable
private fun EntrySheet(e: Entry, hide: Boolean, onDismiss: () -> Unit) {
    val st = styleOf(e.category)
    val kindLabel = when {
        e.category == Category.CARD_BILL -> "Saída"
        !e.counts -> "Entre contas"
        e.amount > 0 -> if (e.category.type == CategoryType.EXPENSE) "Estorno" else "Entrada"
        else -> "Saída"
    }
    InfoSheet(e.title, onDismiss) {
        // Destaque: ícone, valor e categoria
        Surface(color = st.color.copy(alpha = 0.10f), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                CategoryIcon(e.category, 56.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        Fmt.signed(e.amount, hide), style = MoneyMid, maxLines = 1,
                        color = if (!e.counts && e.category != Category.CARD_BILL) MaterialTheme.colorScheme.onSurfaceVariant else if (e.amount > 0) Positive else MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill(e.category.label, st.color, st.color.copy(alpha = 0.16f))
                        Pill(kindLabel, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surface)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                DetailRow("Data", e.date.format(longDate).replaceFirstChar { it.uppercase() })
                DetailRow("Onde", whereLabel(e))
                e.installment?.let { DetailRow("Parcela", it) }
                if (e.rawDescription.isNotBlank()) DetailRow("Como aparece no banco", e.rawDescription, last = true)
            }
        }
        if (!e.counts) {
            Spacer(Modifier.height(10.dp))
            Text(
                if (e.category == Category.CARD_BILL) "Pagamento de fatura não conta como gasto: as compras do cartão já aparecem uma a uma."
                else "Movimento entre suas próprias contas/caixinhas: não é entrada nem saída de verdade.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Rótulo pequeno em cima, valor embaixo: textos longos quebram linha sem espremer o rótulo. */
@Composable
private fun DetailRow(label: String, value: String, last: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
    if (!last) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
}

/** Mês padrão: o atual, se houver dados; senão o último com dados. */
fun defaultMonth(view: FinanceView): YearMonth = view.months.lastOrNull() ?: YearMonth.from(view.today)

/** Resumo do mês escolhido, protegido contra mês fora da janela. */
fun summaryFor(view: FinanceView, month: YearMonth?): MonthSummary =
    Ledger.summary(view, month?.takeIf { it in view.months } ?: defaultMonth(view))
