package com.matheus.patrimonio.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow

data class MonthPoint(val month: YearMonth, val value: Double, val partial: Boolean = false)

data class SourceView(
    val source: Source,
    val inReserve: Boolean,
    val monthlyRate: Double,
    val monthYield: Double,
)

data class GoalProjection(
    val goal: Goal,
    val progress: Double,
    val missing: Double,
    /** null = não alcança no ritmo atual. 0 = já alcançou. */
    val months: Double?,
    val eta: YearMonth?,
)

data class Dashboard(
    val today: LocalDate,
    // Patrimônio
    val realNetWorth: Double,
    val reserve: Double,
    /** Reserva se resgatasse tudo hoje (descontando IR/IOF). */
    val reserveNet: Double,
    val otherCash: Double,
    val cardBill: Double,
    val cardCommitted: Double,
    // Rendimento
    val cdiAnnual: Double,
    val cdiFromBcb: Boolean,
    val monthYieldEstimate: Double,
    val monthYieldToDate: Double,
    val monthlyYieldRate: Double,
    val annualYieldRate: Double,
    // Crescimento da reserva
    val reserveHistory: List<MonthPoint>,
    val avgMonthlyGrowthRate: Double?,
    val avgMonthlyIncrease: Double?,
    val currentMonthChange: Double?,
    val netMonthlyContribution: Double,
    // Cartão
    val spentThisMonth: Double,
    val avgMonthlySpend: Double?,
    val projectedMonthSpend: Double,
    val spendHistory: List<MonthPoint>,
    // Quanto vou guardar
    val savings: SavingsView,
    // Fim do mês
    val projectedReserveEom: Double,
    val projectedRealNetWorthEom: Double,
    /** Patrimônio hoje descontando só a fatura atual (sem parcelas futuras). */
    val netWorthBillOnly: Double,
    /** Fim do mês descontando só a fatura atual + gastos que ainda virão no mês. */
    val projectedBillOnlyEom: Double,
    /** Parcelas futuras = comprometido − fatura atual. */
    val futureInstallments: Double,
    // Outros
    val goals: List<GoalProjection>,
    val sources: List<SourceView>,
    val cards: List<CardInfo>,
)

object FinanceCalculator {

    fun monthlyFromAnnual(annualPct: Double): Double = (1 + annualPct / 100.0).pow(1.0 / 12.0) - 1

    fun isInReserve(s: Source, pref: SourcePref?): Boolean =
        s.kind != SourceKind.CREDIT_CARD && (pref?.includeInReserve ?: true)

    /** Taxa mensal (fração) de uma fonte, na ordem: ajuste do usuário > % do CDI > último mês > taxa anual > padrão. */
    fun monthlyRate(s: Source, pref: SourcePref?, cdi: Double): Double {
        pref?.cdiPercent?.let { return monthlyFromAnnual(cdi * it / 100.0) }
        s.rate.cdiPercent?.takeIf { it > 0 }?.let { return monthlyFromAnnual(cdi * it / 100.0) }
        s.rate.lastMonthRate?.takeIf { it > 0 && it < 10 }?.let { return it / 100.0 }
        s.rate.annualRate?.takeIf { it > 0 && it < 100 }?.let { return monthlyFromAnnual(it) }
        return when (s.kind) {
            SourceKind.INVESTMENT, SourceKind.SAVINGS -> monthlyFromAnnual(cdi)
            else -> 0.0
        }
    }

    /**
     * Meses até a meta com aporte líquido mensal [contribution] e taxa mensal [rate].
     * R(1+r)^n + C((1+r)^n − 1)/r = G  →  n = ln((G·r + C)/(R·r + C)) / ln(1 + r)
     */
    fun monthsToGoal(current: Double, target: Double, rate: Double, contribution: Double): Double? {
        if (current >= target) return 0.0
        if (rate <= 1e-9) return if (contribution > 0) (target - current) / contribution else null
        val num = target * rate + contribution
        val den = current * rate + contribution
        if (den <= 0 || num <= 0) return null
        val n = ln(num / den) / ln(1 + rate)
        return if (n.isFinite() && n >= 0) n else null
    }

    /**
     * Projeção de gasto até o fim do mês: o que já foi gasto + dias restantes × ritmo diário.
     * O ritmo mistura o ritmo deste mês com a média histórica; quanto mais o mês avança,
     * mais peso tem o ritmo atual.
     */
    fun projectMonthSpend(spent: Double, dayOfMonth: Int, daysInMonth: Int, historicalMonthlyAvg: Double?): Double {
        val remaining = daysInMonth - dayOfMonth
        if (remaining <= 0) return spent
        val currentPace = spent / dayOfMonth
        val pace = if (historicalMonthlyAvg == null) currentPace else {
            val w = dayOfMonth.toDouble() / daysInMonth
            w * currentPace + (1 - w) * (historicalMonthlyAvg / daysInMonth)
        }
        return spent + remaining * pace
    }

    fun compute(sync: SyncData, state: LocalState, today: LocalDate): Dashboard {
        val cdi = sync.cdiAnnual ?: state.cdiFallback
        val prefs = state.sourcePrefs
        val currentMonth = YearMonth.from(today)
        val dim = today.lengthOfMonth()
        val dom = today.dayOfMonth
        val windowStart = runCatching { LocalDate.parse(sync.windowStart) }.getOrElse { today.minusMonths(6) }

        // ---------- Fontes ----------
        val views = sync.sources.map { s ->
            val inRes = isInReserve(s, prefs[s.id])
            val r = if (s.kind == SourceKind.CREDIT_CARD) 0.0 else monthlyRate(s, prefs[s.id], cdi)
            SourceView(s, inRes, r, if (inRes) max(s.balance, 0.0) * r else 0.0)
        }
        val cash = views.filter { it.source.kind != SourceKind.CREDIT_CARD }
        val reserveViews = cash.filter { it.inReserve }
        val reserve = reserveViews.sumOf { it.source.balance }
        val reserveNet = reserveViews.sumOf { it.source.netBalance ?: it.source.balance }
        val otherCash = cash.filterNot { it.inReserve }.sumOf { it.source.balance }

        // ---------- Cartão ----------
        val cardBill = sync.cards.sumOf { abs(it.billBalance) }
        val cardCommitted = sync.cards.sumOf { c ->
            val used = if (c.creditLimit != null && c.available != null) c.creditLimit - c.available else null
            max(used ?: 0.0, abs(c.billBalance))
        }
        val realNetWorth = reserve + otherCash - cardCommitted

        // ---------- Rendimento ----------
        val monthYield = reserveViews.sumOf { it.monthYield }
        val yieldToDate = monthYield * dom / dim
        val monthlyRate = if (reserve > 0) monthYield / reserve else 0.0
        val annualRate = (1 + monthlyRate).pow(12) - 1

        // ---------- Histórico da reserva ----------
        val flowsBySource = sync.flows.groupBy { it.sourceId }
        val snapshots = state.snapshots.mapNotNull { s -> runCatching { LocalDate.parse(s.date) to s }.getOrNull() }

        fun reserveAt(d: LocalDate): Double = reserveViews.sumOf { v ->
            val after = flowsBySource[v.source.id].orEmpty()
                .filter { runCatching { LocalDate.parse(it.date) }.getOrNull()?.isAfter(d) == true }
                .sumOf { it.amount }
            val base = v.source.balance - after
            val discounted = if (v.source.kind == SourceKind.CHECKING || v.monthlyRate <= 0) base else {
                val months = ChronoUnit.DAYS.between(d, today) / 30.4375
                base / (1 + v.monthlyRate).pow(months)
            }
            max(discounted, 0.0)
        }

        val pastMonths = (6 downTo 1).map { currentMonth.minusMonths(it.toLong()) }
        val history = pastMonths.mapNotNull { ym ->
            val end = ym.atEndOfMonth()
            if (end.isBefore(windowStart)) return@mapNotNull null
            val snap = snapshots.filter { (d, _) -> !d.isAfter(end) && !d.isBefore(end.minusDays(3)) }
                .maxByOrNull { it.first }?.second?.reserve
            MonthPoint(ym, snap ?: reserveAt(end))
        } + MonthPoint(currentMonth, reserve, partial = true)

        val completed = history.filterNot { it.partial }
        val diffs = completed.zipWithNext { a, b -> b.value - a.value }
        val rates = completed.zipWithNext { a, b -> if (a.value > 0) (b.value - a.value) / a.value else null }.filterNotNull()
        val avgIncrease = diffs.takeIf { it.isNotEmpty() }?.average()
        val avgGrowth = rates.takeIf { it.isNotEmpty() }?.average()
        val currentMonthChange = completed.lastOrNull()?.let { reserve - it.value }
        val netContribution = avgIncrease?.let { it - reserve * monthlyRate } ?: 0.0

        // ---------- Gastos no cartão ----------
        val spendByMonth = sync.cardTxs.groupBy { tx ->
            runCatching { YearMonth.from(LocalDate.parse(tx.date)) }.getOrNull()
        }.filterKeys { it != null }.mapKeys { it.key!! }.mapValues { (_, l) -> l.sumOf { it.amount } }
        val spent = max(spendByMonth[currentMonth] ?: 0.0, 0.0)
        val firstDataMonth = spendByMonth.keys.minOrNull()
        val spendPast = pastMonths
            .filter { !it.atDay(1).isBefore(windowStart.withDayOfMonth(1)) }
            .filter { firstDataMonth != null && !it.isBefore(firstDataMonth) }
            .map { MonthPoint(it, max(spendByMonth[it] ?: 0.0, 0.0)) }
        val avgSpend = spendPast.takeIf { it.isNotEmpty() }?.map { it.value }?.average()
        val projectedSpend = projectMonthSpend(spent, dom, dim, avgSpend)
        val spendHistory = spendPast + MonthPoint(currentMonth, spent, partial = true)

        // ---------- Quanto vou guardar ----------
        val savings = CashFlow.compute(sync, state, today, windowStart, monthYield, projectedSpend, spendByMonth)

        // ---------- Fim do mês ----------
        val reserveEom = reserve + (monthYield - yieldToDate)
        val restOfMonth = savings.salaryPending -
            max(projectedSpend - spent, 0.0) -
            max(savings.projectedAccountSpend - savings.accountSpentThisMonth, 0.0)
        val cashEom = reserveEom + otherCash + restOfMonth
        // Cenário 1: quitando tudo do cartão (fatura + parcelas futuras)
        val realEom = cashEom - cardCommitted
        // Cenário 2: pagando só a fatura atual e o que ainda vai gastar no mês
        val billOnlyEom = cashEom - cardBill
        val billOnlyToday = reserve + otherCash - cardBill

        // ---------- Metas ----------
        val goals = state.goals.map { g ->
            val n = monthsToGoal(reserve, g.target, monthlyRate, netContribution)
            GoalProjection(
                goal = g,
                progress = if (g.target > 0) (reserve / g.target).coerceIn(0.0, 1.0) else 0.0,
                missing = max(g.target - reserve, 0.0),
                months = n,
                eta = n?.let { currentMonth.plusMonths(ceil(it).toLong()) },
            )
        }

        return Dashboard(
            today = today,
            realNetWorth = realNetWorth,
            reserve = reserve,
            reserveNet = reserveNet,
            otherCash = otherCash,
            cardBill = cardBill,
            cardCommitted = cardCommitted,
            cdiAnnual = cdi,
            cdiFromBcb = sync.cdiAnnual != null,
            monthYieldEstimate = monthYield,
            monthYieldToDate = yieldToDate,
            monthlyYieldRate = monthlyRate,
            annualYieldRate = annualRate,
            reserveHistory = history,
            avgMonthlyGrowthRate = avgGrowth,
            avgMonthlyIncrease = avgIncrease,
            currentMonthChange = currentMonthChange,
            netMonthlyContribution = netContribution,
            spentThisMonth = spent,
            avgMonthlySpend = avgSpend,
            projectedMonthSpend = projectedSpend,
            spendHistory = spendHistory,
            savings = savings,
            projectedReserveEom = reserveEom,
            projectedRealNetWorthEom = realEom,
            netWorthBillOnly = billOnlyToday,
            projectedBillOnlyEom = billOnlyEom,
            futureInstallments = max(cardCommitted - cardBill, 0.0),
            goals = goals,
            sources = views,
            cards = sync.cards,
        )
    }
}
