package com.matheus.patrimonio.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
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
import com.matheus.patrimonio.ui.UiState
import com.matheus.patrimonio.ui.components.AnimatedAmount
import com.matheus.patrimonio.ui.components.GoalAmounts
import com.matheus.patrimonio.ui.components.HeaderStat
import com.matheus.patrimonio.ui.components.Fmt
import com.matheus.patrimonio.ui.components.HeaderDoodles
import com.matheus.patrimonio.ui.components.InfoDot
import com.matheus.patrimonio.ui.components.InfoSheet
import com.matheus.patrimonio.ui.components.LegendRow
import com.matheus.patrimonio.ui.components.LineChart
import com.matheus.patrimonio.ui.components.Pill
import com.matheus.patrimonio.ui.components.QuickAction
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
import com.matheus.patrimonio.ui.components.enterAnim
import com.matheus.patrimonio.ui.theme.Coral
import com.matheus.patrimonio.ui.theme.Lilac
import com.matheus.patrimonio.ui.theme.Mint
import com.matheus.patrimonio.ui.theme.MoneyBig
import com.matheus.patrimonio.ui.theme.MoneyMid
import com.matheus.patrimonio.ui.theme.Negative
import com.matheus.patrimonio.ui.theme.NuPurple
import com.matheus.patrimonio.ui.theme.NuPurpleDeep
import com.matheus.patrimonio.ui.theme.Positive
import com.matheus.patrimonio.ui.theme.Teal
import com.matheus.patrimonio.ui.theme.Warning
import java.time.YearMonth
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    ui: UiState,
    onRefresh: () -> Unit,
    onToggleHide: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onDismissError: () -> Unit,
) {
    val d = ui.dashboard
    val hide = ui.local.hideValues
    var askOpen by remember { mutableStateOf(false) }
    PullToRefreshBox(
        isRefreshing = ui.syncing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Header(ui, d, hide, onToggleHide, onRefresh)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(top = 18.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (d != null) QuickAction(Icons.Filled.AutoAwesome, "Perguntar", seed = 5) { askOpen = true }
                QuickAction(Icons.Filled.Flag, "Metas", seed = 1) { onNavigate(Screen.GOALS) }
                QuickAction(Icons.Filled.AccountBalance, "Contas", seed = 2) { onNavigate(Screen.SOURCES) }
                QuickAction(Icons.Filled.Refresh, "Atualizar", seed = 3) { onRefresh() }
                QuickAction(Icons.Filled.Settings, "Ajustes", seed = 4) { onNavigate(Screen.SETTINGS) }
            }
            ui.error?.let { err -> Banner(err, Negative, onDismissError) }
            if (d != null) {
                ui.local.lastSync?.warnings?.forEach { w -> Banner(w, Warning, null) }
                ReserveCard(d, hide, 0)
                SavingsCard(d, hide, 1) { onNavigate(Screen.SETTINGS) }
                CardSpendCard(d, hide, 2)
                EndOfMonthCard(d, hide, 3)
                ProjectionCard(d, hide, 4) { onNavigate(Screen.SETTINGS) }
                GoalsCard(d, hide, 5) { onNavigate(Screen.GOALS) }
                AskAiCard(6) { askOpen = true }
                Footnote(d)
            } else {
                Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (ui.syncing) {
                        ScribbleLoader(MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text(ui.syncStep ?: "Buscando seus dados…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("Puxe para baixo para buscar seus dados.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(28.dp))
        }
    }
    if (askOpen && d != null) AskAiSheet(d, hide) { askOpen = false }
}

// ---------------------------------------------------------------- Topo roxo

@Composable
private fun Header(ui: UiState, d: Dashboard?, hide: Boolean, onToggleHide: () -> Unit, onRefresh: () -> Unit) {
    var showBanks by remember { mutableStateOf(false) }
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(listOf(NuPurple, NuPurpleDeep)))
    ) {
        HeaderDoodles(Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) { Text("M", color = Color.White, style = MaterialTheme.typography.titleMedium) }
                Spacer(Modifier.width(12.dp))
                Text("Olá, Matheus", color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = onToggleHide) {
                    Icon(if (hide) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Ocultar valores", tint = Color.White)
                }
                IconButton(onClick = onRefresh, enabled = !ui.syncing) {
                    val t = rememberInfiniteTransition(label = "spin")
                    val a by t.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "a")
                    Icon(Icons.Filled.Refresh, "Atualizar", tint = Color.White, modifier = Modifier.rotate(if (ui.syncing) a else 0f))
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Patrimônio real", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyLarge)
                InfoDot(
                    "Patrimônio real",
                    "O dinheiro que é seu de verdade: tudo que está guardado menos o que o cartão já comprometeu.\n" +
                        "• Reserva + outras contas\n" +
                        "• Menos o limite usado nos cartões (inclui parcelas futuras)",
                    tint = Color.White,
                )
            }
            if (d != null) {
                AnimatedAmount(d.realNetWorth, { Fmt.money(it, hide) }, MoneyBig, Color.White)
            } else {
                Text("—", color = Color.White, style = MoneyBig)
            }
            ScribbleUnderline(Color.White.copy(alpha = 0.55f), width = 120.dp, seed = 7)
            if (d != null) {
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth().padding(end = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeaderStat("🐷", "Reserva", Fmt.money(d.reserve, hide))
                    HeaderStat("💳", "Cartão", "−" + Fmt.money(d.cardCommitted, hide))
                }
            }
            Spacer(Modifier.height(12.dp))
            val s = ui.local.lastSync
            val status = when {
                ui.syncing -> ui.syncStep ?: "Atualizando…"
                s != null -> "Atualizado ${Fmt.ago(s.fetchedAt)}"
                else -> "Ainda sem dados"
            }
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.10f))
                    .clickable(enabled = s != null) { showBanks = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(if (ui.syncing) Warning else Mint))
                Spacer(Modifier.width(8.dp))
                Text(status, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelSmall)
            }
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
                "Puxe a tela para baixo para pedir dados novos aos bancos.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun Banner(text: String, color: Color, onDismiss: (() -> Unit)?) {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.12f),
    ) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.WarningAmber, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
            if (onDismiss != null) IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Fechar", modifier = Modifier.size(18.dp)) }
        }
    }
}

private fun signColor(v: Double) = if (v >= 0) Positive else Negative

// ---------------------------------------------------------------- Reserva

@Composable
private fun ReserveCard(d: Dashboard, hide: Boolean, index: Int) {
    SectionCard(
        "Reserva", Icons.Filled.Savings, index = index,
        info = "Tudo que você marcou como reserva em Contas (contas, caixinhas, porquinho).\n" +
            "O rendimento é bruto e usa a taxa de cada aplicação e o CDI do dia." +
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
        Text(
            "dia ${d.today.dayOfMonth} de ${d.today.lengthOfMonth()}",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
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
            )
        }
    }
}

// ---------------------------------------------------------------- Quanto vou guardar

private enum class SavingsMode(val label: String) { SO_FAR("Até hoje"), PACE("Previsto"), AVERAGE("Pela média") }

@Composable
private fun SavingsCard(d: Dashboard, hide: Boolean, index: Int, onSetSalary: () -> Unit) {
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
            "Saídas da conta = Pix, boletos e débitos, sem fatura e sem transferências entre suas contas.",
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
        val ins: List<Triple<String, Double, Color>>
        val outs: List<Triple<String, Double, Color>>
        when (mode) {
            SavingsMode.SO_FAR -> {
                ins = listOf(
                    Triple("Entradas", s.incomeSoFar, Positive),
                    Triple("Rendimento", s.yieldToDate, Mint),
                )
                outs = listOf(
                    Triple("Cartões", s.cardSpentSoFar, Negative),
                    Triple("Conta (Pix, boletos)", s.accountSpentThisMonth, Coral),
                )
            }
            else -> {
                val avg = mode == SavingsMode.AVERAGE
                ins = buildList {
                    if (s.salaryConfigured) {
                        add(Triple("Salário", if (s.salaryReceived > 0) s.salaryReceived else s.salaryPending, Positive))
                        add(Triple("Extras", s.extrasReceived, Teal))
                    } else {
                        add(Triple("Entradas", s.income, Positive))
                    }
                    add(Triple("Rendimento", s.yieldThisMonth, Mint))
                }
                outs = listOf(
                    Triple("Cartões", if (avg) s.avgCardSpend ?: s.projectedCardSpend else s.projectedCardSpend, Negative),
                    Triple("Conta (Pix, boletos)", if (avg) s.avgAccountSpend ?: s.projectedAccountSpend else s.projectedAccountSpend, Coral),
                )
            }
        }
        val totalIn = ins.sumOf { max(it.second, 0.0) }
        val totalOut = outs.sumOf { max(it.second, 0.0) }
        val scale = max(totalIn, totalOut)
        FlowRow("Entra", totalIn, Positive, hide)
        StackBar(ins.map { it.second to it.third }, scale, seed = 100)
        Spacer(Modifier.height(10.dp))
        FlowRow("Sai", totalOut, Negative, hide)
        StackBar(outs.map { it.second to it.third }, scale, seed = 200)
        Spacer(Modifier.height(12.dp))
        ins.forEach { (l, v, c) -> LegendRow(c, l, Fmt.signed(v, hide)) }
        outs.forEach { (l, v, c) -> LegendRow(c, l, Fmt.signed(-v, hide)) }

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

// ---------------------------------------------------------------- Cartão

@Composable
private fun CardSpendCard(d: Dashboard, hide: Boolean, index: Int) {
    val monthName = Fmt.monthYear(YearMonth.from(d.today)).substringBefore(" ").lowercase()
    SectionCard(
        "Cartão de crédito", Icons.Filled.CreditCard, index = index,
        info = "Gasto do mês somando todos os cartões conectados.\n" +
            "• Previsto: o gasto atual mais os dias que faltam no seu ritmo (mistura este mês com o histórico).\n" +
            "• A linha no termômetro é sua média dos últimos 6 meses.",
    ) {
        Text("Gasto em $monthName", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        LegendRow(Lilac, "Previsto até o fim do mês", Fmt.money(d.projectedMonthSpend, hide))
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
        Spacer(Modifier.height(12.dp))
        TileRow {
            StatTile("Fatura atual", Fmt.money(d.cardBill, hide))
            StatTile(
                "Comprometido", Fmt.money(d.cardCommitted, hide),
                info = "Limite usado no total: fatura atual + parcelas que ainda vão vir. É o que sai do seu patrimônio real.",
            )
        }
        if (d.cards.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                d.cards.forEach { c ->
                    Pill("${c.institution} · fecha ${Fmt.shortDate(c.closeDate)} · vence ${Fmt.shortDate(c.dueDate)}", MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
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

// ---------------------------------------------------------------- Fim do mês

@Composable
private fun EndOfMonthCard(d: Dashboard, hide: Boolean, index: Int) {
    SectionCard(
        "Até o fim do mês", Icons.Filled.CalendarMonth, index = index,
        info = "Saldo de hoje + rendimento que falta + salário a receber − o que ainda deve sair no cartão e na conta.\n" +
            "• Pagando só a fatura: parcelas futuras ficam para depois.\n" +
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
    val sourceText = when (p.source) {
        ContributionSource.SALARY -> "salário − média do cartão − média de saídas da conta (extras não entram)"
        ContributionSource.HISTORY -> "média do que sobrou nos últimos meses"
        ContributionSource.RESERVE_GROWTH -> "crescimento médio da reserva menos o rendimento"
        ContributionSource.NONE -> "sem histórico ainda, só rendimento"
    }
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
        if (p.source != ContributionSource.SALARY) {
            TextButton(onClick = onSetSalary) { Text("+ Informar salário para projetar melhor") }
        }
    }
}

// ---------------------------------------------------------------- Metas

@Composable
private fun GoalsCard(d: Dashboard, hide: Boolean, index: Int, onOpen: () -> Unit) {
    SectionCard(
        "Metas", Icons.AutoMirrored.Filled.TrendingUp, index = index,
        info = "Tempo até cada meta com juros compostos da reserva + seu aporte líquido médio (${Fmt.signed(d.netMonthlyContribution, hide)}/mês).",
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
