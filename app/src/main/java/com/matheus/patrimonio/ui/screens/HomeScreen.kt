package com.matheus.patrimonio.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.FilterChip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.max
import com.matheus.patrimonio.domain.ContributionSource
import com.matheus.patrimonio.domain.Dashboard
import com.matheus.patrimonio.ui.Screen
import com.matheus.patrimonio.ui.UiState
import com.matheus.patrimonio.ui.components.Fmt
import com.matheus.patrimonio.ui.components.LineChart
import com.matheus.patrimonio.ui.components.ProgressBar
import com.matheus.patrimonio.ui.components.QuickAction
import com.matheus.patrimonio.ui.components.SectionCard
import com.matheus.patrimonio.ui.components.SpendBars
import com.matheus.patrimonio.ui.components.StatRow
import com.matheus.patrimonio.ui.theme.MoneyBig
import com.matheus.patrimonio.ui.theme.Negative
import com.matheus.patrimonio.ui.theme.NuPurple
import com.matheus.patrimonio.ui.theme.NuPurpleDeep
import com.matheus.patrimonio.ui.theme.Positive
import com.matheus.patrimonio.ui.theme.Warning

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
    PullToRefreshBox(
        isRefreshing = ui.syncing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(Modifier.fillMaxSize()) {
            item { Header(ui, d, hide, onToggleHide, onRefresh) }
            item {
                LazyRow(
                    Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 6.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item { QuickAction(Icons.Filled.Flag, "Metas") { onNavigate(Screen.GOALS) } }
                    item { QuickAction(Icons.Filled.AccountBalance, "Contas") { onNavigate(Screen.SOURCES) } }
                    item { QuickAction(Icons.Filled.Refresh, "Atualizar") { onRefresh() } }
                    item { QuickAction(Icons.Filled.Settings, "Ajustes") { onNavigate(Screen.SETTINGS) } }
                }
            }
            ui.error?.let { err -> item { Banner(err, Negative, onDismissError) } }
            d?.let { dash ->
                ui.local.lastSync?.warnings?.forEach { w -> item { Banner(w, Warning, null) } }
                item { ReserveCard(dash, hide) }
                item { ProjectionCard(dash, hide) { onNavigate(Screen.SETTINGS) } }
                item { SavingsCard(dash, hide) { onNavigate(Screen.SETTINGS) } }
                item { CardSpendCard(dash, hide) }
                item { EndOfMonthCard(dash, hide) }
                item { GoalsCard(dash, hide) { onNavigate(Screen.GOALS) } }
                item { Footnote(dash) }
            } ?: item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    if (ui.syncing) CircularProgressIndicator()
                    else Text("Puxe para baixo para buscar seus dados.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(24.dp)) }
        }
    }
}

@Composable
private fun Header(ui: UiState, d: Dashboard?, hide: Boolean, onToggleHide: () -> Unit, onRefresh: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(NuPurple, NuPurpleDeep)))
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Olá 👋", color = Color.White, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = onToggleHide) {
                Icon(if (hide) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Ocultar valores", tint = Color.White)
            }
            IconButton(onClick = onRefresh, enabled = !ui.syncing) {
                if (ui.syncing) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                else Icon(Icons.Filled.Refresh, "Atualizar", tint = Color.White)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Patrimônio real", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
        Text(d?.let { Fmt.money(it.realNetWorth, hide) } ?: "—", color = Color.White, style = MoneyBig)
        if (d != null) {
            Text(
                "Reserva ${Fmt.money(d.reserve, hide)} − cartão ${Fmt.money(d.cardCommitted, hide)}",
                color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(14.dp))
        val status = when {
            ui.syncing -> ui.syncStep ?: "Atualizando…"
            ui.local.lastSync != null -> {
                val s = ui.local.lastSync!!
                val banks = s.items.joinToString(" · ") { "${it.name} ${Fmt.ago(it.lastUpdatedAt)}" }
                "Sincronizado ${Fmt.ago(s.fetchedAt)}" + if (banks.isNotBlank()) " — bancos: $banks" else ""
            }
            else -> "Ainda sem dados"
        }
        Surface(color = Color.White.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
            Text(status, color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Banner(text: String, color: Color, onDismiss: (() -> Unit)?) {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.12f),
    ) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.WarningAmber, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
            if (onDismiss != null) TextButton(onClick = onDismiss) { Text("OK") }
        }
    }
}

@Composable
private fun ReserveCard(d: Dashboard, hide: Boolean) {
    SectionCard("Reserva", Icons.Filled.Savings) {
        Text(Fmt.money(d.reserve, hide), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(2.dp))
        if (d.reserve - d.reserveNet > 0.5) {
            Text(
                "Líquido de IR se resgatar hoje: ${Fmt.money(d.reserveNet, hide)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            "Rende ~${Fmt.pct(d.monthlyYieldRate)} a.m. · ${Fmt.pct(d.annualYieldRate, 1)} a.a. (bruto)",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        StatRow("Rendimento previsto no mês", Fmt.signed(d.monthYieldEstimate, hide), Positive)
        StatRow("Rendido até hoje", Fmt.signed(d.monthYieldToDate, hide), Positive, hint = "dia ${d.today.dayOfMonth} de ${d.today.lengthOfMonth()}")
        d.currentMonthChange?.let { StatRow("Variação da reserva no mês", Fmt.signed(it, hide), if (it >= 0) Positive else Negative, hint = "inclui aportes e resgates") }
        StatRow(
            "Crescimento médio mensal",
            d.avgMonthlyGrowthRate?.let { Fmt.signedPct(it) } ?: "coletando…",
            d.avgMonthlyGrowthRate?.let { if (it >= 0) Positive else Negative } ?: Color.Unspecified,
            hint = d.avgMonthlyIncrease?.let { "${Fmt.signed(it, hide)} por mês, em média" },
        )
        if (d.reserveHistory.size >= 2) {
            Spacer(Modifier.height(14.dp))
            LineChart(
                values = d.reserveHistory.map { it.value },
                labels = d.reserveHistory.map { Fmt.month(it.month) },
            )
        }
    }
}

private enum class SavingsMode(val label: String) { SO_FAR("Até agora"), PACE("Ritmo do mês"), AVERAGE("Média dos meses") }

@Composable
private fun SavingsCard(d: Dashboard, hide: Boolean, onSetSalary: () -> Unit) {
    val s = d.savings
    var mode by remember { mutableStateOf(SavingsMode.PACE) }
    val modes = SavingsMode.entries.filter { it != SavingsMode.AVERAGE || s.projectedSavingsAvg != null }
    val headline = when (mode) {
        SavingsMode.SO_FAR -> s.savedSoFar
        SavingsMode.PACE -> s.projectedSavings
        SavingsMode.AVERAGE -> s.projectedSavingsAvg ?: s.projectedSavings
    }
    SectionCard("Quanto vou guardar no mês", Icons.Filled.AccountBalanceWallet) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            modes.forEach { m ->
                FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label, style = MaterialTheme.typography.labelMedium) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            when (mode) {
                SavingsMode.SO_FAR -> "Guardado até hoje, só com o que já entrou e já foi gasto"
                SavingsMode.PACE -> "Previsto para o mês: ritmo de gastos deste mês + seu histórico"
                SavingsMode.AVERAGE -> "Previsto para o mês: gastos iguais à média dos últimos meses"
            },
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(Fmt.signed(headline, hide), style = MaterialTheme.typography.headlineMedium, color = if (headline >= 0) Positive else Negative)
        if (mode != SavingsMode.SO_FAR) {
            s.savingsRate?.let {
                Text(
                    "${Fmt.pct(headline / s.income.coerceAtLeast(0.01), 0)} da renda do mês" +
                        (s.avgPastSavings?.let { a -> " · média ${Fmt.signed(a, hide)}/mês" } ?: ""),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // Entradas
        if (mode == SavingsMode.SO_FAR) {
            StatRow("Entradas recebidas", Fmt.signed(s.incomeSoFar, hide), Positive, hint = if (s.salaryPending > 0) "salário ainda não caiu" else null)
            StatRow("Rendimento até hoje", Fmt.signed(s.yieldToDate, hide), Positive)
        } else {
            if (s.salaryConfigured) {
                val salaryLabel = when {
                    s.salaryReceived > 0 -> "Salário (recebido ✓)"
                    s.salaryLate -> "Salário (atrasado? não achei no extrato)"
                    else -> "Salário (cai dia ${s.salaryDay})"
                }
                StatRow(salaryLabel, Fmt.signed(if (s.salaryReceived > 0) s.salaryReceived else s.salaryPending, hide), Positive)
                StatRow("Extras recebidos", Fmt.signed(s.extrasReceived, hide), Positive, hint = "só o que já entrou; extras futuros não são previstos")
            } else {
                StatRow("Entradas do mês até agora", Fmt.signed(s.income, hide), Positive, hint = "informe o salário para incluir o que ainda vai cair")
                TextButton(onClick = onSetSalary) { Text("Informar salário") }
            }
            StatRow("Rendimento da reserva", Fmt.signed(s.yieldThisMonth, hide), Positive)
        }

        // Saídas
        val ext = if (s.externalCardPaid > 0 || s.externalCardPending > 0) "inclui cartões de outros bancos" else "só cartões conectados"
        when (mode) {
            SavingsMode.SO_FAR -> {
                StatRow("Cartões até agora", Fmt.signed(-s.cardSpentSoFar, hide), Negative, hint = ext)
                StatRow("Saídas da conta até agora", Fmt.signed(-s.accountSpentThisMonth, hide), Negative, hint = "Pix, boletos e débitos")
            }
            SavingsMode.PACE -> {
                StatRow("Cartões (previsto no mês)", Fmt.signed(-s.projectedCardSpend, hide), Negative, hint = ext)
                StatRow("Saídas da conta (previsto)", Fmt.signed(-s.projectedAccountSpend, hide), Negative, hint = "Pix, boletos e débitos; sem fatura e sem transferências entre suas contas")
            }
            SavingsMode.AVERAGE -> {
                StatRow("Cartões (média mensal)", Fmt.signed(-(s.avgCardSpend ?: s.projectedCardSpend), hide), Negative, hint = ext)
                StatRow("Saídas da conta (média mensal)", Fmt.signed(-(s.avgAccountSpend ?: s.projectedAccountSpend), hide), Negative)
            }
        }
        if (s.cardPaymentCandidates.any { !it.external } && s.externalCardPaid == 0.0 && s.externalCardPending == 0.0) {
            TextButton(onClick = onSetSalary) { Text("Tem cartão de outro banco? Marque em Ajustes") }
        }
        if (s.savingsHistory.size >= 2) {
            Spacer(Modifier.height(14.dp))
            SpendBars(
                values = s.savingsHistory.map { max(it.value, 0.0) },
                labels = s.savingsHistory.map { Fmt.month(it.month) },
                projectedLast = null,
                average = s.avgPastSavings?.takeIf { it > 0 },
            )
        }
    }
}

@Composable
private fun ProjectionCard(d: Dashboard, hide: Boolean, onSetSalary: () -> Unit) {
    val p = d.projection
    val end = p.points.last()
    SectionCard("Reserva nos próximos 6 meses", Icons.Filled.Timeline) {
        Text("Em ${Fmt.monthYear(end.month).lowercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(Fmt.money(end.value, hide), style = MaterialTheme.typography.headlineMedium)
        Text(
            "${Fmt.signed(end.value - d.reserve, hide)} em relação a hoje",
            style = MaterialTheme.typography.bodySmall,
            color = if (end.value >= d.reserve) Positive else Negative,
        )
        Spacer(Modifier.height(14.dp))
        LineChart(values = p.points.map { it.value }, labels = p.points.map { Fmt.month(it.month) })
        Spacer(Modifier.height(10.dp))
        StatRow(
            "Aporte por mês considerado", Fmt.signed(p.monthlyContribution, hide),
            if (p.monthlyContribution >= 0) Positive else Negative,
            hint = when (p.source) {
                ContributionSource.SALARY -> "salário − média do cartão − média de saídas da conta (extras não entram)"
                ContributionSource.HISTORY -> "média do que sobrou nos últimos meses"
                ContributionSource.RESERVE_GROWTH -> "crescimento médio da reserva menos o rendimento"
                ContributionSource.NONE -> "sem histórico ainda, só rendimento"
            },
        )
        StatRow("Rendimento acumulado", Fmt.signed(p.totalYield, hide), Positive)
        StatRow("Aportes acumulados", Fmt.signed(p.totalContributions, hide))
        StatRow("Só com rendimento, sem aportes", Fmt.money(p.yieldOnly.last().value, hide))
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
        p.points.drop(1).forEach { pt ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text(Fmt.monthYear(pt.month), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(Fmt.money(pt.value, hide), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (p.source != ContributionSource.SALARY) {
            TextButton(onClick = onSetSalary) { Text("Informar salário para projetar melhor") }
        }
    }
}

@Composable
private fun CardSpendCard(d: Dashboard, hide: Boolean) {
    SectionCard("Cartão de crédito", Icons.Filled.CreditCard) {
        Text("Gasto em ${Fmt.monthYear(java.time.YearMonth.from(d.today)).lowercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(Fmt.money(d.spentThisMonth, hide), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        StatRow("Esperado até o fim do mês", Fmt.money(d.projectedMonthSpend, hide), hint = "no ritmo atual + seu histórico")
        StatRow("Média mensal (6 meses)", d.avgMonthlySpend?.let { Fmt.money(it, hide) } ?: "—")
        d.avgMonthlySpend?.takeIf { it > 0 }?.let { avg ->
            val diff = d.projectedMonthSpend / avg - 1
            StatRow("Projeção vs. média", Fmt.signedPct(diff), if (diff <= 0) Positive else Negative)
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
        if (d.savings.externalCardPaid > 0 || d.savings.externalCardPending > 0) {
            StatRow(
                "Cartões de outros bancos", Fmt.money(d.savings.externalCardPaid + d.savings.externalCardPending, hide),
                hint = if (d.savings.externalCardPending > 0) "fatura deste mês ainda não paga, estimada pela média" else "fatura paga este mês",
            )
            StatRow("Total no mês (todos os cartões)", Fmt.money(d.savings.projectedCardSpend, hide), hint = "previsto")
        }
        StatRow("Fatura atual", Fmt.money(d.cardBill, hide))
        StatRow("Comprometido total", Fmt.money(d.cardCommitted, hide), hint = "limite usado, inclui parcelas futuras")
        d.cards.forEach { c ->
            Text(
                "${c.institution} · fecha ${Fmt.shortDate(c.closeDate)} · vence ${Fmt.shortDate(c.dueDate)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (d.spendHistory.size >= 2) {
            Spacer(Modifier.height(14.dp))
            SpendBars(
                values = d.spendHistory.map { it.value },
                labels = d.spendHistory.map { Fmt.month(it.month) },
                projectedLast = d.projectedMonthSpend,
                average = d.avgMonthlySpend,
            )
        }
    }
}

@Composable
private fun EndOfMonthCard(d: Dashboard, hide: Boolean) {
    SectionCard("Até o fim do mês", Icons.Filled.CalendarMonth) {
        Text(
            "Saldo de hoje + rendimento restante + salário a receber − o que ainda deve gastar no cartão e na conta.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        ScenarioBlock(
            title = "Pagando só a fatura",
            hint = "desconta a fatura atual e os gastos do mês; parcelas futuras ficam para depois",
            today = d.netWorthBillOnly, eom = d.projectedBillOnlyEom, hide = hide,
        )
        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline)
        ScenarioBlock(
            title = "Quitando o cartão inteiro",
            hint = "desconta também ${Fmt.money(d.futureInstallments, hide)} de parcelas futuras",
            today = d.realNetWorth, eom = d.projectedRealNetWorthEom, hide = hide,
        )
        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline)
        StatRow("Reserva só com rendimento", Fmt.money(d.projectedReserveEom, hide), hint = "sem gastos nem entradas")
    }
}

@Composable
private fun ScenarioBlock(title: String, hint: String, today: Double, eom: Double, hide: Boolean) {
    Text(title, style = MaterialTheme.typography.titleSmall)
    Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(4.dp))
    StatRow("Hoje", Fmt.money(today, hide))
    StatRow("No fim do mês", Fmt.money(eom, hide))
    val delta = eom - today
    StatRow(
        "Variação até o fim do mês", Fmt.signed(delta, hide),
        if (delta >= 0) Positive else Negative,
        hint = if (delta >= 0) "você termina o mês com mais do que tem hoje" else "você termina o mês com menos do que tem hoje",
    )
}

@Composable
private fun GoalsCard(d: Dashboard, hide: Boolean, onOpen: () -> Unit) {
    SectionCard("Metas", Icons.AutoMirrored.Filled.TrendingUp) {
        if (d.goals.isEmpty()) {
            Text("Crie uma meta para ver em quanto tempo você chega lá.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        d.goals.forEach { g ->
            val m = g.months
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(g.goal.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(Fmt.money(g.goal.target, hide), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(6.dp))
            ProgressBar(g.progress.toFloat())
            Text(
                when {
                    m == null -> "No ritmo atual, não alcança. Faltam ${Fmt.money(g.missing, hide)}."
                    m <= 0.0 -> "Meta alcançada 🎉"
                    else -> "${Fmt.pct(g.progress, 0)} · em ~${Fmt.months(m)} (${g.eta?.let { Fmt.month(it) + "/" + it.year } ?: ""})"
                },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
        }
        TextButton(onClick = onOpen) { Text("Gerenciar metas") }
    }
}

@Composable
private fun Footnote(d: Dashboard) {
    Text(
        "CDI ${Fmt.pct(d.cdiAnnual / 100, 2)} a.a. " + (if (d.cdiFromBcb) "(Banco Central, hoje)" else "(valor manual)") +
            ". Rendimentos são estimativas brutas a partir das taxas de cada aplicação. " +
            "Crescimento usa fotos diárias da reserva salvas no aparelho e reconstrói meses anteriores pelo extrato.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
    )
}
