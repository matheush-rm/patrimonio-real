package com.matheus.patrimonio.ui.screens

import com.matheus.patrimonio.domain.PersonName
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.domain.ContributionSource
import com.matheus.patrimonio.domain.Dashboard
import com.matheus.patrimonio.ui.Screen
import com.matheus.patrimonio.ui.StatementPreset
import com.matheus.patrimonio.ui.UiState
import com.matheus.patrimonio.ui.components.AnimatedAmount
import com.matheus.patrimonio.ui.components.CardColumns
import com.matheus.patrimonio.ui.components.DOCK_SPACE
import com.matheus.patrimonio.ui.components.GoalAmounts
import com.matheus.patrimonio.ui.components.HeaderStat
import com.matheus.patrimonio.ui.components.Fmt
import com.matheus.patrimonio.ui.components.HeaderDoodles
import com.matheus.patrimonio.ui.components.InfoDot
import com.matheus.patrimonio.ui.components.InfoSheet
import com.matheus.patrimonio.ui.components.LegendRow
import com.matheus.patrimonio.ui.components.LineChart
import com.matheus.patrimonio.ui.components.Pill
import com.matheus.patrimonio.ui.components.ScribbleArrow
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
import com.matheus.patrimonio.ui.components.enterAnim
import com.matheus.patrimonio.ui.theme.Brand
import com.matheus.patrimonio.ui.theme.Coral
import com.matheus.patrimonio.ui.theme.Mint
import com.matheus.patrimonio.ui.theme.MoneyBig
import com.matheus.patrimonio.ui.theme.MoneyMid
import com.matheus.patrimonio.ui.theme.Negative
import com.matheus.patrimonio.ui.theme.Positive
import com.matheus.patrimonio.ui.theme.Teal
import com.matheus.patrimonio.ui.theme.Warning
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    ui: UiState,
    onRefresh: () -> Unit,
    onToggleHide: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onDismissError: () -> Unit,
    onOpenStatement: (StatementPreset) -> Unit = {},
) {
    val d = ui.dashboard
    val hide = ui.local.hideValues
    PullToRefreshBox(
        isRefreshing = ui.syncing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Header(ui, d, hide, onToggleHide, onRefresh, onNavigate)
            // Atalhos: metas, extrato e contas (atualizar fica no topo e no puxar para baixo)
            Row(
                Modifier.contentWidth().padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val goals = ui.local.goals.size
                ShortcutTile(Icons.Filled.Flag, "Metas", if (goals == 0) "criar uma" else "$goals ${if (goals == 1) "meta" else "metas"}", seed = 1, index = 0) { onNavigate(Screen.GOALS) }
                ShortcutTile(Icons.AutoMirrored.Filled.ReceiptLong, "Extrato", "para onde vai", seed = 2, index = 1) { onNavigate(Screen.FINANCE) }
                val accounts = d?.sources?.count { it.source.kind != com.matheus.patrimonio.domain.SourceKind.CREDIT_CARD } ?: 0
                ShortcutTile(Icons.Filled.AccountBalance, "Contas", if (accounts > 0) "$accounts contas" else "seus bancos", seed = 3, index = 2) { onNavigate(Screen.SOURCES) }
            }
            ui.error?.let { err -> Banner(err, Negative, onDismissError, errorAction(ui, onNavigate)) }
            if (d != null) {
                // Avisos de "atualização sob demanda indisponível" de versões antigas não aparecem mais
                ui.local.lastSync?.warnings?.filterNot { "sob demanda" in it }?.forEach { w -> Banner(w, Warning, null) }
                CardColumns {
                    ReserveCard(d, hide, 0)
                    SavingsCard(d, hide, 1, onOpenStatement) { onNavigate(Screen.SETTINGS) }
                    EndOfMonthCard(d, hide, 2)
                    ProjectionCard(d, hide, 3) { onNavigate(Screen.SETTINGS) }
                    GoalsCard(d, hide, 4) { onNavigate(Screen.GOALS) }
                }
                Footnote(d)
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
            // Espaço para o menu flutuante não cobrir o último cartão
            Spacer(Modifier.navigationBarsPadding().height(DOCK_SPACE))
        }
    }
}

// ---------------------------------------------------------------- Topo colorido

@Composable
private fun Header(ui: UiState, d: Dashboard?, hide: Boolean, onToggleHide: () -> Unit, onRefresh: () -> Unit, onNavigate: (Screen) -> Unit) {
    var showBanks by remember { mutableStateOf(false) }
    BrandHeader {
            TopBar(
                ui, PersonName.short(ui.local.lastSync?.ownerName)?.let { "Olá, $it" }.orEmpty(),
                onProfile = { onNavigate(Screen.SOURCES) },
                onToggleHide = onToggleHide,
                onRefresh = onRefresh,
                onSettings = { onNavigate(Screen.SETTINGS) },
            )
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Patrimônio real", color = Brand.on.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyLarge)
                InfoDot(
                    "Patrimônio real",
                    "O dinheiro que é seu de verdade: tudo que está guardado menos o que o cartão já comprometeu.\n" +
                        "• Reserva + outras contas\n" +
                        "• Menos o que está comprometido nos cartões (faturas a pagar + parcelas futuras)\n" +
                        "Pagar a fatura não muda este número: sai dinheiro da conta e some a dívida do cartão.",
                    tint = Brand.on,
                )
            }
            if (d != null) {
                AnimatedAmount(d.realNetWorth, { Fmt.money(it, hide) }, MoneyBig, Brand.on)
            } else {
                Text("—", color = Brand.on, style = MoneyBig)
            }
            ScribbleUnderline(Brand.on.copy(alpha = 0.55f), width = 120.dp, seed = 7)
            if (d != null) {
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeaderStat("🐷", "Reserva", Fmt.money(d.reserve, hide))
                    HeaderStat("💳", "Cartão", "−" + Fmt.money(d.cardCommitted, hide))
                }
            }
            Spacer(Modifier.height(12.dp))
            val s = ui.local.lastSync
            val status = when {
                ui.syncing -> ui.syncStep ?: "Atualizando…"
                // A data dos dados é a da última leitura dos bancos pela Pluggy (a mais antiga, se forem vários)
                s != null -> "Dados de " + (Fmt.dateTime(s.items.mapNotNull { it.lastUpdatedAt }.minOrNull() ?: s.fetchedAt) ?: Fmt.ago(s.fetchedAt))
                else -> "Ainda sem dados"
            }
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Brand.on.copy(alpha = 0.10f))
                    .clickable(enabled = s != null) { showBanks = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(if (ui.syncing) Warning else Mint))
                Spacer(Modifier.width(8.dp))
                Text(status, color = Brand.on.copy(alpha = 0.9f), style = MaterialTheme.typography.labelSmall)
            }
    }
    val s = ui.local.lastSync
    if (showBanks && s != null) {
        InfoSheet("Seus bancos", onDismiss = { showBanks = false }) {
            s.items.forEach { info ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(if (info.status == null || info.status == "UPDATED") Positive else Warning))
                    Spacer(Modifier.width(12.dp))
                    Text(info.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(Fmt.ago(info.lastUpdatedAt), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                "Puxe a tela para baixo ou toque em atualizar para pedir dados novos aos bancos.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
internal fun Banner(text: String, color: Color, onDismiss: (() -> Unit)?, action: Pair<String, () -> Unit>? = null) {
    Surface(
        Modifier.contentWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.12f),
    ) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.WarningAmber, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
            action?.let { (label, onClick) -> TextButton(onClick = onClick) { Text(label, color = color) } }
            if (onDismiss != null) IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Fechar", modifier = Modifier.size(18.dp)) }
        }
    }
}

/** Botão do aviso de erro que leva à tela que resolve o problema, quando o erro indica uma. */
internal fun errorAction(ui: UiState, go: (Screen) -> Unit): Pair<String, () -> Unit>? = when (ui.errorAction) {
    Screen.SOURCES -> "Conectar banco" to { go(Screen.SOURCES) }
    else -> null
}

private fun signColor(v: Double) = if (v >= 0) Positive else Negative

// ---------------------------------------------------------------- Reserva

@Composable
private fun ReserveCard(d: Dashboard, hide: Boolean, index: Int) {
    SectionCard(
        "Reserva", Icons.Filled.Savings, index = index,
        info = "Tudo que você marcou como reserva em Contas (contas, caixinhas, porquinho).\n" +
            "O rendimento é bruto e usa a taxa de cada aplicação e o CDI do dia.\n" +
            "No gráfico, o rendimento de cada mês é estimado com a taxa de hoje sobre o saldo do mês anterior.\n" +
            "Creditado é o que entrou menos o que saiu da reserva no mês, sem contar o rendimento." +
            (if (d.reserve - d.reserveNet > 0.5) "\nSe resgatar hoje, líquido de IR: ${Fmt.money(d.reserveNet, hide)}." else ""),
    ) {
        AnimatedAmount(d.reserve, { Fmt.money(it, hide) }, MoneyMid)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill("${Fmt.pct(d.monthlyYieldRate)} ao mês", Positive, Positive.copy(alpha = 0.12f), leading = "📈")
            Pill("${Fmt.pct(d.annualYieldRate, 1)} ao ano", MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))

        // Quanto já rendeu no mês, como barra que enche até o previsto
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("Rendeu este mês", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Fmt.signed(d.monthYieldToDate, hide), style = MaterialTheme.typography.titleLarge, color = Positive)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("previsto", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Fmt.signed(d.monthYieldEstimate, hide), style = MaterialTheme.typography.titleSmall)
            }
        }
        Spacer(Modifier.height(8.dp))
        ScribbleProgress(
            (d.monthYieldToDate / d.monthYieldEstimate.coerceAtLeast(0.01)).toFloat(),
            color = Positive, seed = 21,
        )
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "dia ${d.today.dayOfMonth} de ${d.today.lengthOfMonth()}",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text("${Fmt.signed(d.dailyYield, hide)} por dia", style = MaterialTheme.typography.labelMedium, color = Positive)
        }
        Spacer(Modifier.height(12.dp))
        TileRow {
            d.currentMonthChange?.let {
                StatTile("Variação no mês", Fmt.signed(it, hide), signColor(it), info = "Quanto a reserva mudou desde o início do mês, contando aportes e resgates.")
            }
            StatTile(
                "Cresce por mês",
                d.avgMonthlyGrowthRate?.let { Fmt.signedPct(it) } ?: "coletando…",
                d.avgMonthlyGrowthRate?.let { signColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                info = "Média de quanto a reserva cresceu nos últimos meses (fechamento de cada mês)." +
                    (d.avgMonthlyIncrease?.let { "\nEm reais: ${Fmt.signed(it, hide)} por mês." } ?: ""),
            )
        }
        if (d.reserveHistory.size >= 2) {
            Spacer(Modifier.height(16.dp))
            LineChart(
                values = d.reserveHistory.map { it.value },
                labels = d.reserveHistory.map { Fmt.month(it.month) },
                format = { Fmt.money(it, hide) },
                tipTitles = d.reserveHistory.map { Fmt.monthYear(it.month) + if (it.partial) " (até hoje)" else "" },
                tipExtra = { i ->
                    listOfNotNull(
                        d.reserveHistoryYield.getOrNull(i)?.let { "${Fmt.signed(it, hide)} de rendimento" },
                        // Menos de meio centavo é sobra de arredondamento: mostra +R$ 0,00, não −R$ 0,00
                        d.reserveHistoryCredited.getOrNull(i)?.let { "${Fmt.signed(if (abs(it) < 0.005) 0.0 else it, hide)} creditado" },
                    )
                },
                tipSpace = 84.dp,
            )
            Spacer(Modifier.height(8.dp))
            Text("Rendimento por mês", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Mais recente primeiro
                d.reserveHistory.zip(d.reserveHistoryYield).sortedByDescending { it.first.month }.forEach { (pt, y) ->
                    Pill("${Fmt.month(pt.month)} ${Fmt.signed(y, hide)}", Positive, Positive.copy(alpha = 0.12f))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Quanto vou guardar

/** Uma linha de entrada ou saída; [preset] é o filtro do extrato que ela abre. */
private data class Flow4(val label: String, val value: Double, val color: Color, val preset: StatementPreset? = null)

private enum class SavingsMode(val label: String) { SO_FAR("Até hoje"), PACE("Previsto"), AVERAGE("Pela média") }

@Composable
private fun SavingsCard(d: Dashboard, hide: Boolean, index: Int, onOpen: (StatementPreset) -> Unit, onSetSalary: () -> Unit) {
    val s = d.savings
    var mode by remember { mutableStateOf(SavingsMode.PACE) }
    val modes = SavingsMode.entries.filter { it != SavingsMode.AVERAGE || s.projectedSavingsAvg != null }
    val headline = when (mode) {
        SavingsMode.SO_FAR -> s.savedSoFar
        SavingsMode.PACE -> s.projectedSavings
        SavingsMode.AVERAGE -> s.projectedSavingsAvg ?: s.projectedSavings
    }
    SectionCard(
        "Quanto vou guardar", Icons.Filled.AccountBalanceWallet, index = index,
        info = "• Até hoje: só o que já entrou menos o que já saiu.\n" +
            "• Previsto: ritmo de gastos deste mês misturado com seu histórico.\n" +
            "• Pela média: gastos iguais à média dos últimos meses.\n" +
            "Entradas = salário + extras já recebidos + rendimento. Extras futuros não são previstos.\n" +
            "Cartões = fatura aberta de todos os cartões, que vai sair de qualquer jeito (ou o gasto do mês, se for maior).\n" +
            "Conta = as mesmas saídas da conta de Finanças: Pix, boletos e débitos, sem fatura e sem transferências entre suas contas.\n" +
            "Toque numa linha para ver no extrato.",
    ) {
        SegmentedTabs(modes, mode, { it.label }) { mode = it }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedAmount(headline, { Fmt.signed(it, hide) }, MoneyMid, signColor(headline), Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(10.dp))
            if (mode != SavingsMode.SO_FAR && s.savingsRate != null && s.income > 0) {
                Pill("${Fmt.pct(headline / s.income, 0)} da renda", signColor(headline), signColor(headline).copy(alpha = 0.12f))
            }
        }
        Spacer(Modifier.height(16.dp))

        // Entradas e saídas como duas barras na mesma escala
        val ins: List<Flow4>
        val outs: List<Flow4>
        when (mode) {
            SavingsMode.SO_FAR -> {
                ins = listOf(
                    Flow4("Entradas", s.incomeSoFar, Positive, StatementPreset.INCOME),
                    Flow4("Rendimento", s.yieldToDate, Mint),
                )
                outs = listOf(
                    Flow4("Cartões", s.cardSpentSoFar, Negative, StatementPreset.CARD),
                    Flow4("Conta (Pix, boletos)", s.accountSpentThisMonth, Coral, StatementPreset.ACCOUNT),
                )
            }
            else -> {
                val avg = mode == SavingsMode.AVERAGE
                ins = buildList {
                    if (s.salaryConfigured) {
                        add(Flow4("Salário", if (s.salaryReceived > 0) s.salaryReceived else s.salaryPending, Positive, StatementPreset.SALARY))
                        add(Flow4("Extras", s.extrasReceived, Teal, StatementPreset.EXTRAS))
                    } else {
                        add(Flow4("Entradas", s.income, Positive, StatementPreset.INCOME))
                    }
                    add(Flow4("Rendimento", s.yieldThisMonth, Mint))
                }
                outs = listOf(
                    Flow4("Cartões", if (avg) s.avgCardSpend ?: s.projectedCardSpend else s.projectedCardSpend, Negative, StatementPreset.CARD),
                    Flow4("Conta (Pix, boletos)", if (avg) s.avgAccountSpend ?: s.projectedAccountSpend else s.projectedAccountSpend, Coral, StatementPreset.ACCOUNT),
                )
            }
        }
        val totalIn = ins.sumOf { max(it.value, 0.0) }
        val totalOut = outs.sumOf { max(it.value, 0.0) }
        val scale = max(totalIn, totalOut)
        FlowRow("Entra", totalIn, Positive, hide)
        StackBar(ins.map { it.value to it.color }, scale, seed = 100)
        Spacer(Modifier.height(10.dp))
        FlowRow("Sai", totalOut, Negative, hide)
        StackBar(outs.map { it.value to it.color }, scale, seed = 200)
        Spacer(Modifier.height(12.dp))
        // Tocar numa linha abre o extrato de Finanças já filtrado
        ins.forEach { f -> LegendRow(f.color, f.label, Fmt.signed(f.value, hide), onClick = f.preset?.let { p -> { onOpen(p) } }) }
        outs.forEach { f -> LegendRow(f.color, f.label, Fmt.signed(-f.value, hide), onClick = f.preset?.let { p -> { onOpen(p) } }) }

        if (mode != SavingsMode.SO_FAR) {
            Spacer(Modifier.height(10.dp))
            when {
                !s.salaryConfigured -> TextButton(onClick = onSetSalary) { Text("+ Informar salário") }
                s.salaryReceived > 0 -> Pill("Salário recebido", Positive, Positive.copy(alpha = 0.12f), leading = "✅")
                s.salaryLate -> Pill("Salário ainda não apareceu no extrato", Warning, Warning.copy(alpha = 0.14f), leading = "⏳")
                else -> Pill("Salário cai dia ${s.salaryDay}", MaterialTheme.colorScheme.onSurfaceVariant, leading = "🗓️")
            }
        }
        if (s.savingsHistory.size >= 2) {
            Spacer(Modifier.height(16.dp))
            Text("Guardado por mês", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            SpendBars(
                values = s.savingsHistory.map { max(it.value, 0.0) },
                labels = s.savingsHistory.map { Fmt.month(it.month) },
                projectedLast = null,
                average = s.avgPastSavings?.takeIf { it > 0 },
                color = Positive,
                format = { Fmt.signed(it, hide) },
                tipTitles = s.savingsHistory.map { Fmt.monthYear(it.month) },
                tipValues = s.savingsHistory.map { it.value },
            )
        }
    }
}

@Composable
private fun FlowRow(label: String, total: Double, color: Color, hide: Boolean) {
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = color, modifier = Modifier.weight(1f))
        Text(Fmt.money(total, hide), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------------------------------------------------------- Fim do mês

@Composable
private fun EndOfMonthCard(d: Dashboard, hide: Boolean, index: Int) {
    SectionCard(
        "Até o fim do mês", Icons.Filled.CalendarMonth, index = index,
        info = "Saldo de hoje + rendimento que falta + salário a receber − o que ainda deve sair no cartão e na conta.\n" +
            "• Pagando só a fatura: desconta a fatura fechada (se ainda não foi paga) e a aberta; parcelas futuras ficam para depois.\n" +
            "• Quitando tudo: desconta também as parcelas futuras.",
    ) {
        Scenario("Pagando só a fatura", d.netWorthBillOnly, d.projectedBillOnlyEom, hide)
        Spacer(Modifier.height(10.dp))
        Scenario(
            "Quitando o cartão inteiro", d.realNetWorth, d.projectedRealNetWorthEom, hide,
            note = if (d.futureInstallments > 0.5) "inclui ${Fmt.money(d.futureInstallments, hide)} de parcelas futuras" else null,
        )
        Spacer(Modifier.height(10.dp))
        TileRow {
            StatTile(
                "Reserva só rendendo", Fmt.money(d.projectedReserveEom, hide), accent = Mint,
                info = "Quanto a reserva teria no fim do mês se nada entrasse nem saísse, só com o rendimento.",
            )
        }
    }
}

@Composable
private fun Scenario(title: String, today: Double, eom: Double, hide: Boolean, note: String? = null) {
    val delta = eom - today
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            note?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("hoje", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Fmt.money(today, hide), style = MaterialTheme.typography.titleSmall)
                }
                ScribbleArrow(signColor(delta), up = delta >= 0)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("fim do mês", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Fmt.money(eom, hide), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
            Spacer(Modifier.height(8.dp))
            Pill(Fmt.signed(delta, hide), signColor(delta), signColor(delta).copy(alpha = 0.12f), leading = if (delta >= 0) "⬆" else "⬇")
        }
    }
}

// ---------------------------------------------------------------- Projeção 6 meses

@Composable
private fun ProjectionCard(d: Dashboard, hide: Boolean, index: Int, onSetSalary: () -> Unit) {
    val p = d.projection
    val end = p.points.last()
    val sourceText = p.source.description
    SectionCard(
        "Reserva em 6 meses", Icons.Filled.Timeline, index = index,
        info = "Juros compostos sobre a reserva + um aporte fixo por mês.\n" +
            "Aporte considerado: ${Fmt.signed(p.monthlyContribution, hide)}/mês ($sourceText).\n" +
            "A linha tracejada mostra a reserva só com rendimento, sem aportes.",
    ) {
        Text("Em ${Fmt.monthYear(end.month).lowercase()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedAmount(end.value, { Fmt.money(it, hide) }, MoneyMid, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(10.dp))
            val delta = end.value - d.reserve
            Pill(Fmt.signed(delta, hide), signColor(delta), signColor(delta).copy(alpha = 0.12f))
        }
        Spacer(Modifier.height(14.dp))
        LineChart(
            values = p.points.map { it.value },
            labels = p.points.map { Fmt.month(it.month) },
            secondary = p.yieldOnly.map { it.value },
            color = Teal,
            format = { Fmt.money(it, hide) },
            tipTitles = p.points.map { Fmt.monthYear(it.month) },
        )
        Spacer(Modifier.height(12.dp))
        TileRow {
            StatTile("Aporte por mês", Fmt.signed(p.monthlyContribution, hide), signColor(p.monthlyContribution), accent = Teal)
            StatTile("Rendimento", Fmt.signed(p.totalYield, hide), Positive, accent = Mint)
        }
        TileRow {
            StatTile("Aportes no total", Fmt.signed(p.totalContributions, hide))
            StatTile("Sem aportes", Fmt.money(p.yieldOnly.last().value, hide), accent = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            p.points.drop(1).forEach { pt -> Pill("${Fmt.month(pt.month)} ${Fmt.money(pt.value, hide)}", MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        // Sem histórico da reserva, o salário é a melhor forma de estimar o aporte
        if (p.source == ContributionSource.HISTORY || p.source == ContributionSource.NONE) {
            TextButton(onClick = onSetSalary) { Text("+ Informar salário para projetar melhor") }
        }
    }
}

// ---------------------------------------------------------------- Metas

@Composable
private fun GoalsCard(d: Dashboard, hide: Boolean, index: Int, onOpen: () -> Unit) {
    SectionCard(
        "Metas", Icons.AutoMirrored.Filled.TrendingUp, index = index,
        info = "Tempo até cada meta com juros compostos da reserva + o mesmo aporte da \"Reserva em 6 meses\": " +
            "${Fmt.signed(d.projection.monthlyContribution, hide)}/mês (${d.projection.source.description}).",
    ) {
        if (d.goals.isEmpty()) {
            Text("Crie uma meta e eu digo quando você chega lá 🎯", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        d.goals.forEachIndexed { i, g ->
            val m = g.months
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(g.goal.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(Fmt.money(g.goal.target, hide), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            ScribbleProgress(g.progress.toFloat(), seed = 400 + i, color = if (m != null && m <= 0.0) Positive else MaterialTheme.colorScheme.primary)
            GoalAmounts(g.goal.target - g.missing, g.missing, hide)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(Fmt.pct(g.progress, 0), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                when {
                    m == null -> Pill("não alcança no ritmo atual", Negative, Negative.copy(alpha = 0.12f))
                    m <= 0.0 -> Pill("alcançada!", Positive, Positive.copy(alpha = 0.12f), leading = "🎉")
                    else -> Pill("~${Fmt.months(m)}" + (g.eta?.let { " · ${Fmt.month(it)}/${it.year % 100}" } ?: ""), MaterialTheme.colorScheme.onSurfaceVariant, leading = "⏱")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        TextButton(onClick = onOpen) { Text("Gerenciar metas") }
    }
}

// ---------------------------------------------------------------- Rodapé

@Composable
private fun Footnote(d: Dashboard) {
    Row(
        Modifier.fillMaxWidth().enterAnim(7).padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pill(
            "CDI ${Fmt.pct(d.cdiAnnual / 100, 2)} a.a. · " + if (d.cdiFromBcb) "Banco Central" else "manual",
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        InfoDot(
            "Sobre os cálculos",
            "Rendimentos são estimativas brutas a partir das taxas de cada aplicação.\n" +
                "O crescimento usa fotos diárias da reserva salvas no aparelho e reconstrói meses anteriores pelo extrato.\n" +
                if (d.cdiFromBcb) "O CDI vem do Banco Central, atualizado hoje." else "O Banco Central não respondeu; usei o CDI informado em Ajustes.",
        )
    }
}
