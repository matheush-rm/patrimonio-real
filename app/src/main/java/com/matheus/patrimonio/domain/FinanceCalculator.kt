package com.matheus.patrimonio.domain

import java.time.LocalDate
import java.time.YearMonth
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

enum class ContributionSource(val description: String) {
    RESERVE_GROWTH("média de aportes: quanto a reserva cresceu por mês sem contar o rendimento"),
    SALARY("salário + média dos extras − média do cartão − média de saídas da conta"),
    HISTORY("média do que sobrou nos últimos meses"),
    NONE("sem histórico ainda, só rendimento"),
}

/** Aporte mensal da reserva: o mesmo na "Reserva em 6 meses" e no tempo até cada meta. */
data class ReserveContribution(val monthly: Double, val source: ContributionSource)

data class ReserveProjection(
    /** Mês atual (valor de hoje) + 6 meses à frente. */
    val points: List<MonthPoint>,
    /** Mesmo horizonte, sem aportes (só rendimento). */
    val yieldOnly: List<MonthPoint>,
    val monthlyContribution: Double,
    val source: ContributionSource,
    val totalYield: Double,
    val totalContributions: Double,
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
    /** Compras das faturas do mês de vencimento atual. */
    val cardBill: Double,
    /** Falta pagar agora: fatura fechada ainda não paga + aberta, menos o que já foi pago. */
    val cardDue: Double,
    val cardCommitted: Double,
    // Rendimento
    val cdiAnnual: Double,
    val cdiFromBcb: Boolean,
    val monthYieldEstimate: Double,
    val monthYieldToDate: Double,
    /** Rendimento estimado por dia neste mês. */
    val dailyYield: Double,
    val monthlyYieldRate: Double,
    val annualYieldRate: Double,
    // Crescimento da reserva
    val reserveHistory: List<MonthPoint>,
    /** Rendimento estimado em cada mês de [reserveHistory] (mesma ordem; o mês atual é até hoje). */
    val reserveHistoryYield: List<Double>,
    /**
     * Creditado em cada mês de [reserveHistory]: aportes − resgates, ou seja, quanto o saldo mudou sem contar o rendimento.
     * Nulo se o saldo do fim do mês anterior não é conhecido.
     */
    val reserveHistoryCredited: List<Double?>,
    val avgMonthlyGrowthRate: Double?,
    val avgMonthlyIncrease: Double?,
    val currentMonthChange: Double?,
    /** Aporte mensal da reserva, o mesmo da projeção de 6 meses e das metas ([projection]). */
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
    /** Patrimônio hoje descontando só o que falta das faturas (sem parcelas futuras). */
    val netWorthBillOnly: Double,
    /** Fim do mês descontando só o que falta das faturas + gastos que ainda virão no mês. */
    val projectedBillOnlyEom: Double,
    /** Parcelas futuras = comprometido − o que falta das faturas. */
    val futureInstallments: Double,
    // Outros
    val goals: List<GoalProjection>,
    /** Gasto do mês por cartão conectado. */
    val cardSpendBySource: List<Pair<CardInfo, Double>>,
    /** Gasto do mês no cartão (data da compra) por categoria. */
    val cardSpendByCategory: Bill = Bill(YearMonth.now(), 0.0, emptyList()),
    val projection: ReserveProjection,
    val sources: List<SourceView>,
    val cards: List<CardInfo>,
    /** Extrato categorizado (o mesmo de Finanças), calculado uma vez aqui e reaproveitado nas telas. */
    val finance: FinanceView? = null,
    /** Faturas dos cartões, também calculadas uma vez só. */
    val bills: CardBills? = null,
)

object FinanceCalculator {

    fun monthlyFromAnnual(annualPct: Double): Double = (1 + annualPct / 100.0).pow(1.0 / 12.0) - 1

    /** Dias de fechamento informados pelo usuário (id do cartão → dia). */
    fun closingDays(prefs: Map<String, SourcePref>): Map<String, Int> =
        prefs.mapNotNull { (id, p) -> p.closingDay?.let { id to it } }.toMap()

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

    /**
     * Aporte mensal C da reserva, usado tanto na projeção de 6 meses quanto nas metas. Na ordem:
     * a média de aportes (crescimento da reserva em cada mês fechado menos o rendimento daquele mês);
     * sem histórico da reserva, salário + média dos extras − média do cartão − média de saídas da conta;
     * senão, a média do que sobrou nos meses passados.
     */
    fun reserveContribution(
        salary: Double?,
        avgExtras: Double?,
        avgCardSpend: Double?,
        avgAccountSpend: Double?,
        avgPastSavings: Double?,
        reserveGrowthContribution: Double?,
    ): ReserveContribution = when {
        reserveGrowthContribution != null -> ReserveContribution(reserveGrowthContribution, ContributionSource.RESERVE_GROWTH)
        salary != null -> ReserveContribution(salary + (avgExtras ?: 0.0) - (avgCardSpend ?: 0.0) - (avgAccountSpend ?: 0.0), ContributionSource.SALARY)
        avgPastSavings != null -> ReserveContribution(avgPastSavings, ContributionSource.HISTORY)
        else -> ReserveContribution(0.0, ContributionSource.NONE)
    }

    /** Projeta a reserva mês a mês com o aporte de [reserveContribution]. */
    fun projectReserve(
        reserve: Double,
        rate: Double,
        salary: Double?,
        avgExtras: Double?,
        avgCardSpend: Double?,
        avgAccountSpend: Double?,
        avgPastSavings: Double?,
        reserveGrowthContribution: Double?,
        from: YearMonth,
        months: Int = 6,
    ): ReserveProjection = projectReserve(
        reserve, rate,
        reserveContribution(salary, avgExtras, avgCardSpend, avgAccountSpend, avgPastSavings, reserveGrowthContribution),
        from, months,
    )

    /**
     * Projeta a reserva mês a mês: R(k+1) = R(k)·(1+r) + C.
     * É a mesma conta de [monthsToGoal], que resolve essa recorrência para achar n.
     */
    fun projectReserve(
        reserve: Double,
        rate: Double,
        contribution: ReserveContribution,
        from: YearMonth,
        months: Int = 6,
    ): ReserveProjection {
        val c = contribution.monthly
        val src = contribution.source
        val pts = mutableListOf(MonthPoint(from, reserve, partial = true))
        val only = mutableListOf(MonthPoint(from, reserve, partial = true))
        var r = reserve
        var y = reserve
        var yieldSum = 0.0
        for (k in 1..months) {
            val gain = max(r, 0.0) * rate
            yieldSum += gain
            r = max(r + gain + c, 0.0)
            y += y * rate
            pts += MonthPoint(from.plusMonths(k.toLong()), r)
            only += MonthPoint(from.plusMonths(k.toLong()), y)
        }
        return ReserveProjection(pts, only, c, src, yieldSum, c * months)
    }

    fun compute(sync: SyncData, state: LocalState, today: LocalDate): Dashboard {
        val cdi = sync.cdiAnnual ?: state.cdiFallback
        val prefs = state.sourcePrefs
        val currentMonth = YearMonth.from(today)
        val dim = today.lengthOfMonth()
        val dom = today.dayOfMonth
        val windowStart = runCatching { LocalDate.parse(sync.windowStart) }.getOrElse { today.minusMonths(6) }

        // ---------- Fontes ----------
        val allViews = sync.sources.map { s ->
            val inRes = isInReserve(s, prefs[s.id])
            val r = if (s.kind == SourceKind.CREDIT_CARD) 0.0 else monthlyRate(s, prefs[s.id], cdi)
            SourceView(s, inRes, r, if (inRes) max(s.balance, 0.0) * r else 0.0)
        }
        // Caixinhas zeradas só servem para o histórico
        val views = allViews.filterNot { it.source.historyOnly }
        val reserveViews = allViews.filter { it.inReserve && it.source.kind != SourceKind.CREDIT_CARD }
        val cash = views.filter { it.source.kind != SourceKind.CREDIT_CARD }
        val reserve = reserveViews.sumOf { it.source.balance }
        val reserveNet = reserveViews.sumOf { it.source.netBalance ?: it.source.balance }
        val otherCash = cash.filterNot { it.inReserve }.sumOf { it.source.balance }

        // ---------- Cartão ----------
        // Fatura aberta somando as compras dela; o saldo do cartão no banco pode ser o limite usado inteiro
        val bills = CardBillsCalc.compute(sync, today, closingDays(prefs))
        // Extrato categorizado: base única para os gastos do mês no cartão e na conta (igual a Finanças)
        val ledger = runCatching { Ledger.build(sync, state, today) }.getOrNull()
        val bankBalance = sync.cards.sumOf { abs(it.billBalance) }
        val cardBill = bills?.current?.total ?: bankBalance
        val cardDue = bills?.due ?: cardBill
        // Comprometido, cartão por cartão: o saldo do banco ou, se ele não serve, a soma das compras (ver CardBill.debt).
        // Não usa limite − disponível: se o limite foi reduzido no app do banco, a parte cortada apareceria como "usada".
        val cardCommitted = bills?.debt ?: bankBalance
        val realNetWorth = reserve + otherCash - cardCommitted

        // ---------- Rendimento ----------
        val monthYield = reserveViews.sumOf { it.monthYield }
        val yieldToDate = monthYield * dom / dim
        val monthlyRate = if (reserve > 0) monthYield / reserve else 0.0
        val annualRate = (1 + monthlyRate).pow(12) - 1

        // ---------- Histórico da reserva ----------
        val snapshots = state.snapshots.mapNotNull { s -> runCatching { LocalDate.parse(s.date) to s }.getOrNull() }
        val pastMonths = (6 downTo 1).map { currentMonth.minusMonths(it.toLong()) }
        val past = ReserveHistory.rebuild(reserveViews, sync.flows, today, windowStart)

        fun closingBalance(ym: YearMonth): Double {
            val end = ym.atEndOfMonth()
            val snap = snapshots.filter { (d, _) -> !d.isAfter(end) && !d.isBefore(end.minusDays(3)) }
                .maxByOrNull { it.first }?.second?.reserve
            return snap ?: past.balanceAt(end)
        }

        val history = pastMonths.filterNot { it.atEndOfMonth().isBefore(windowStart) }
            .map { MonthPoint(it, closingBalance(it)) } + MonthPoint(currentMonth, reserve, partial = true)

        // Rendimento de cada mês: somado dia a dia sobre o saldo reconstruído (aportes e
        // resgates no meio do mês contam). Ainda é estimativa: usa a taxa de hoje.
        val historyYield = history.map { pt -> if (pt.partial) yieldToDate else past.yieldIn(pt.month) }

        // Creditado = saldo final − saldo final do mês anterior − rendimento. No primeiro mês só dá para saber
        // se a janela de dados cobre o mês inteiro.
        val historyCredited = history.mapIndexed { i, pt ->
            val before = when {
                i > 0 -> history[i - 1].value
                !pt.month.atDay(1).isBefore(windowStart) -> closingBalance(pt.month.minusMonths(1))
                else -> null
            }
            before?.let { pt.value - it - historyYield[i] }
        }

        val completed = history.filterNot { it.partial }
        val diffs = completed.zipWithNext { a, b -> b.value - a.value }
        val rates = completed.zipWithNext { a, b -> if (a.value > 0) (b.value - a.value) / a.value else null }.filterNotNull()
        val avgIncrease = diffs.takeIf { it.isNotEmpty() }?.average()
        val avgGrowth = rates.takeIf { it.isNotEmpty() }?.average()
        val currentMonthChange = completed.lastOrNull()?.let { reserve - it.value }
        // Aporte de cada mês fechado = quanto a reserva cresceu − quanto ela rendeu naquele mês
        val yieldOf = history.zip(historyYield).associate { (pt, y) -> pt.month to y }
        val contributions = completed.zipWithNext { a, b -> (b.value - a.value) - (yieldOf[b.month] ?: 0.0) }
        val avgContribution = contributions.takeIf { it.isNotEmpty() }?.average()

        // ---------- Gastos no cartão ----------
        // Mesma conta do "Cartão" de Finanças: compras com categoria de gasto, estornos da mesma categoria abatendo
        val spendByMonth = ledger?.let { CashFlow.cardOutflowsByMonth(it) } ?: sync.cardTxs.groupBy { tx ->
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
        val savings = CashFlow.compute(
            sync, state, today, windowStart,
            yieldThisMonth = monthYield, yieldToDate = yieldToDate,
            connectedCardSpent = spent, connectedCardProjected = projectedSpend, connectedCardAvg = avgSpend,
            cardSpendByMonth = spendByMonth,
            openBill = cardBill,
            ledger = ledger,
        )

        // ---------- Fim do mês ----------
        val reserveEom = reserve + (monthYield - yieldToDate)
        val restOfMonth = savings.salaryPending -
            max(projectedSpend - spent, 0.0) -
            savings.externalCardPending -
            max(savings.projectedAccountSpend - savings.accountSpentThisMonth, 0.0)
        val cashEom = reserveEom + otherCash + restOfMonth
        // Cenário 1: quitando tudo do cartão (fatura + parcelas futuras)
        val realEom = cashEom - cardCommitted
        // Cenário 2: pagando só o que falta das faturas e o que ainda vai gastar no mês
        val billOnlyEom = cashEom - cardDue
        val billOnlyToday = reserve + otherCash - cardDue

        // ---------- Aporte da reserva (compartilhado: 6 meses e metas) ----------
        val contribution = reserveContribution(
            salary = state.salary?.takeIf { it > 0 && state.salaryDay != null },
            avgExtras = savings.avgExtras,
            avgCardSpend = savings.avgCardSpend,
            avgAccountSpend = savings.avgAccountSpend,
            avgPastSavings = savings.avgPastSavings,
            reserveGrowthContribution = avgContribution,
        )

        // ---------- Próximos 6 meses ----------
        val projection = projectReserve(reserve, monthlyRate, contribution, currentMonth)

        // ---------- Metas ----------
        // Mesma taxa e mesmo aporte da projeção: uma meta que a projeção alcança em k meses dá k meses aqui
        val goals = state.goals.map { g ->
            val n = monthsToGoal(reserve, g.target, monthlyRate, contribution.monthly)
            GoalProjection(
                goal = g,
                progress = if (g.target > 0) (reserve / g.target).coerceIn(0.0, 1.0) else 0.0,
                missing = max(g.target - reserve, 0.0),
                months = n,
                // Folga para erro de arredondamento: 3,0000000001 meses é 3, não 4
                eta = n?.let { currentMonth.plusMonths(ceil(it - 1e-6).toLong()) },
            )
        }

        return Dashboard(
            today = today,
            realNetWorth = realNetWorth,
            reserve = reserve,
            reserveNet = reserveNet,
            otherCash = otherCash,
            cardBill = cardBill,
            cardDue = cardDue,
            cardCommitted = cardCommitted,
            cdiAnnual = cdi,
            cdiFromBcb = sync.cdiAnnual != null,
            monthYieldEstimate = monthYield,
            monthYieldToDate = yieldToDate,
            dailyYield = monthYield / dim,
            monthlyYieldRate = monthlyRate,
            annualYieldRate = annualRate,
            reserveHistory = history,
            reserveHistoryYield = historyYield,
            reserveHistoryCredited = historyCredited,
            avgMonthlyGrowthRate = avgGrowth,
            avgMonthlyIncrease = avgIncrease,
            currentMonthChange = currentMonthChange,
            netMonthlyContribution = contribution.monthly,
            spentThisMonth = spent,
            avgMonthlySpend = avgSpend,
            projectedMonthSpend = projectedSpend,
            spendHistory = spendHistory,
            savings = savings,
            projectedReserveEom = reserveEom,
            projectedRealNetWorthEom = realEom,
            netWorthBillOnly = billOnlyToday,
            projectedBillOnlyEom = billOnlyEom,
            futureInstallments = max(cardCommitted - cardDue, 0.0),
            goals = goals,
            cardSpendByCategory = CardBillsCalc.spendByCategory(sync.cardTxs, currentMonth),
            cardSpendBySource = sync.cards.map { c ->
                c to max(sync.cardTxs.filter { it.sourceId == c.sourceId && it.date.startsWith(currentMonth.toString()) }.sumOf { it.amount }, 0.0)
            },
            projection = projection,
            sources = views,
            cards = sync.cards,
            finance = ledger,
            bills = bills,
        )
    }
}
