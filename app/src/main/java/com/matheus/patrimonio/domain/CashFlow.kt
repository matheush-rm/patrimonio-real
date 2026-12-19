package com.matheus.patrimonio.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.max

enum class FlowClass { INTERNAL, CARD_PAYMENT, YIELD, INCOME, EXPENSE }

data class ClassifiedFlow(val flow: Flow, val date: LocalDate, val cls: FlowClass)

/** Pagamento de fatura detectado no extrato, agrupado pela descrição. */
data class CardPaymentCandidate(
    val key: String,
    val description: String,
    val avgMonthly: Double,
    val months: Int,
    val external: Boolean,
)

data class SavingsView(
    val salaryConfigured: Boolean,
    val salaryExpected: Double?,
    val salaryDay: Int?,
    /** Valor do crédito identificado como salário neste mês (0 se ainda não caiu). */
    val salaryReceived: Double,
    /** Salário que ainda deve cair até o fim do mês. */
    val salaryPending: Double,
    /** Passou alguns dias do dia do pagamento e não achei o crédito no extrato. */
    val salaryLate: Boolean,
    /** Entradas externas do mês que não são o salário. */
    val extrasReceived: Double,
    /** Média das entradas além do salário nos meses anteriores (null sem salário ou sem histórico). */
    val avgExtras: Double?,
    /** Renda considerada no mês: salário (recebido ou a receber) + extras já recebidos. */
    val income: Double,
    /** Só o que já entrou de fato. */
    val incomeSoFar: Double,
    val accountSpentThisMonth: Double,
    val avgAccountSpend: Double?,
    val projectedAccountSpend: Double,
    val yieldThisMonth: Double,
    val yieldToDate: Double,
    // Cartões: conectados + de outros bancos (pagos pela conta)
    val cardSpentSoFar: Double,
    val projectedCardSpend: Double,
    val avgCardSpend: Double?,
    val externalCardPaid: Double,
    val externalCardPending: Double,
    val cardPaymentCandidates: List<CardPaymentCandidate>,
    /** Até agora: só o que já entrou e já foi gasto. */
    val savedSoFar: Double,
    /** Previsto pelo ritmo deste mês misturado com o histórico. */
    val projectedSavings: Double,
    /** Previsto pela média de gastos dos meses anteriores. */
    val projectedSavingsAvg: Double?,
    val savingsRate: Double?,
    val avgPastSavings: Double?,
    val savingsHistory: List<MonthPoint>,
)

object CashFlow {
    private val internalWords = listOf(
        "resgate", "aplicação", "aplicacao", "caixinha", "porquinho", "cofrinho",
        "dinheiro guardado", "guardar dinheiro", "investimento", "cdb", "transferência entre contas",
        "transferencia entre contas", "entre contas", "portabilidade",
        "investment", "same person", "same ownership", "proceeds interests",
    )
    private val yieldWords = listOf("rendimento", "juros sobre", "remuneração", "remuneracao", "interest")

    /**
     * Classifica as movimentações das contas:
     * - INTERNAL: dinheiro andando entre suas próprias contas/caixinhas (casadas por valor e data, ou por palavra-chave)
     * - CARD_PAYMENT: pagamento de fatura (o gasto já é contado no cartão)
     * - YIELD: rendimento creditado
     * - INCOME / EXPENSE: o resto, entradas e saídas de verdade
     */
    fun classify(flows: List<Flow>, sources: List<Source>): List<ClassifiedFlow> {
        val kinds = sources.associate { it.id to it.kind }
        val parsed = flows.mapNotNull { f -> runCatching { f to LocalDate.parse(f.date) }.getOrNull() }
            .sortedBy { it.second }
        val n = parsed.size
        val internal = BooleanArray(n)

        // Casa entrada numa conta com saída do mesmo valor em outra conta sua em até 2 dias.
        for (i in 0 until n) {
            if (internal[i]) continue
            val (fi, di) = parsed[i]
            var j = i + 1
            while (j < n && ChronoUnit.DAYS.between(di, parsed[j].second) <= 2) {
                val fj = parsed[j].first
                if (!internal[j] && fj.sourceId != fi.sourceId && abs(fi.amount + fj.amount) < 0.01 && abs(fi.amount) > 0.009) {
                    internal[i] = true
                    internal[j] = true
                    break
                }
                j++
            }
        }

        return parsed.mapIndexed { i, (f, d) ->
            val kind = kinds[f.sourceId]
            val desc = f.description.lowercase()
            val cls = when {
                kind == SourceKind.INVESTMENT || kind == SourceKind.CREDIT_CARD || kind == null -> FlowClass.INTERNAL
                internal[i] -> FlowClass.INTERNAL
                internalWords.any { it in desc } -> FlowClass.INTERNAL
                f.amount > 0 && yieldWords.any { it in desc } -> FlowClass.YIELD
                f.amount < 0 && ("fatura" in desc || "pagamento de cartão" in desc || "pagamento cartao" in desc || "credit card payment" in desc || "pagamento_fatura" in desc) -> FlowClass.CARD_PAYMENT
                f.amount > 0 -> FlowClass.INCOME
                else -> FlowClass.EXPENSE
            }
            ClassifiedFlow(f, d, cls)
        }
    }

    /** Procura o crédito do salário: valor parecido (±15%) perto do dia de pagamento (±6 dias). */
    fun findSalary(incomes: List<ClassifiedFlow>, month: YearMonth, salary: Double, day: Int): ClassifiedFlow? {
        val payDate = month.atDay(day.coerceIn(1, month.lengthOfMonth()))
        val tol = max(salary * 0.15, 50.0)
        return incomes
            .filter { YearMonth.from(it.date) == month }
            .filter { abs(it.flow.amount - salary) <= tol }
            .filter { abs(ChronoUnit.DAYS.between(payDate, it.date)) <= 6 }
            .minByOrNull { abs(it.flow.amount - salary) }
    }

    /** Chave estável para agrupar pagamentos de fatura pela descrição (sem números e pontuação). */
    fun paymentKey(description: String): String =
        description.lowercase()
            .substringBefore(" · ")
            .replace(Regex("[0-9]"), " ")
            .replace(Regex("[^\\p{L} ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(48)

    fun compute(
        sync: SyncData,
        state: LocalState,
        today: LocalDate,
        windowStart: LocalDate,
        yieldThisMonth: Double,
        yieldToDate: Double,
        connectedCardSpent: Double,
        connectedCardProjected: Double,
        connectedCardAvg: Double?,
        cardSpendByMonth: Map<YearMonth, Double>,
        /** Fatura aberta de todos os cartões: vai sair de qualquer jeito, então é o piso do gasto no cartão. */
        openBill: Double = 0.0,
        /** Extrato já montado por quem chama; sem ele, monto aqui. */
        ledger: FinanceView? = null,
    ): SavingsView {
        val month = YearMonth.from(today)
        val dim = today.lengthOfMonth()
        val dom = today.dayOfMonth
        val classified = classify(sync.flows, sync.sources)
        val incomes = classified.filter { it.cls == FlowClass.INCOME }
        val expenses = classified.filter { it.cls == FlowClass.EXPENSE }

        fun sumBy(list: List<ClassifiedFlow>) =
            list.groupBy { YearMonth.from(it.date) }.mapValues { (_, l) -> l.sumOf { abs(it.flow.amount) } }
        val incomeByMonth = sumBy(incomes)
        // Saídas da conta pela mesma conta de Finanças (extrato categorizado), para os dois lugares baterem.
        val expenseByMonth = runCatching { accountOutflowsByMonth(ledger ?: Ledger.build(sync, state, today)) }
            .getOrElse { sumBy(expenses) }

        val incomeThisMonth = incomeByMonth[month] ?: 0.0
        val salary = state.salary?.takeIf { it > 0 }
        val salaryDay = state.salaryDay
        val salaryTx = if (salary != null && salaryDay != null) findSalary(incomes, month, salary, salaryDay) else null
        val salaryReceived = salaryTx?.flow?.amount ?: 0.0
        val salaryPending = if (salary != null && salaryTx == null) salary else 0.0
        val salaryLate = salary != null && salaryDay != null && salaryTx == null &&
            dom > salaryDay.coerceAtMost(dim) + 5
        val extras = max(incomeThisMonth - salaryReceived, 0.0)
        val income = if (salary != null) salaryReceived + salaryPending + extras else incomeThisMonth

        // Saídas da conta (Pix, boletos, débito), fora pagamento de fatura e transferências suas
        val firstFlowMonth = sync.flows.mapNotNull { runCatching { YearMonth.from(LocalDate.parse(it.date)) }.getOrNull() }.minOrNull()
        val pastMonths = (6 downTo 1).map { month.minusMonths(it.toLong()) }
            .filter { !it.atDay(1).isBefore(windowStart.withDayOfMonth(1)) }
            .filter { firstFlowMonth != null && !it.isBefore(firstFlowMonth) }
        val accountSpent = expenseByMonth[month] ?: 0.0
        val avgAccount = pastMonths.takeIf { it.isNotEmpty() }?.map { expenseByMonth[it] ?: 0.0 }?.average()
        val projectedAccount = FinanceCalculator.projectMonthSpend(accountSpent, dom, dim, avgAccount)

        // Faturas de cartões de outros bancos (não conectados), pagas pela conta
        // Todos os cartões vêm conectados pela Pluggy; pagamentos de fatura nunca contam como gasto.
        val externalKeys = emptySet<String>()
        val payments = classified.filter { it.cls == FlowClass.CARD_PAYMENT }
        val candidates = payments.groupBy { paymentKey(it.flow.description) }.map { (k, l) ->
            val byM = l.groupBy { YearMonth.from(it.date) }
            CardPaymentCandidate(
                key = k,
                description = l.first().flow.description.substringBefore(" · ").ifBlank { "Pagamento de fatura" },
                avgMonthly = byM.values.map { m -> m.sumOf { abs(it.flow.amount) } }.average(),
                months = byM.size,
                external = k in externalKeys,
            )
        }.sortedByDescending { it.avgMonthly * it.months }
        val externalByMonth = sumBy(payments.filter { paymentKey(it.flow.description) in externalKeys })
        val externalPaid = externalByMonth[month] ?: 0.0
        val externalAvg = pastMonths.takeIf { it.isNotEmpty() && externalKeys.isNotEmpty() }
            ?.map { externalByMonth[it] ?: 0.0 }?.average()
        // Fatura costuma ser paga uma vez por mês: se ainda não pagou, espero a média
        val externalProjected = if (externalPaid > 0) externalPaid else (externalAvg ?: 0.0)
        val externalPending = max(externalProjected - externalPaid, 0.0)

        val bill = max(openBill, 0.0)
        val cardSpentSoFar = max(connectedCardSpent, bill) + externalPaid
        val projectedCard = max(connectedCardProjected, bill) + externalProjected
        val avgCard = if (connectedCardAvg == null && externalAvg == null) null
            else max(connectedCardAvg ?: 0.0, bill) + (externalAvg ?: 0.0)

        val incomeSoFar = salaryReceived + extras
        val savedSoFar = (if (salary != null) incomeSoFar else incomeThisMonth) + yieldToDate - cardSpentSoFar - accountSpent
        val projectedSavings = income + yieldThisMonth - projectedCard - projectedAccount
        val projectedSavingsAvg = if (avgCard == null && avgAccount == null) null
            else income + yieldThisMonth - (avgCard ?: projectedCard) - (avgAccount ?: projectedAccount)

        // Extras dos meses anteriores: tudo que entrou menos o salário daquele mês.
        // Se não achei o crédito do salário no mês, desconto o valor configurado (melhor errar para menos).
        val avgExtras = if (salary == null || salaryDay == null) null else pastMonths.takeIf { it.isNotEmpty() }?.map { ym ->
            val sal = findSalary(incomes, ym, salary, salaryDay)?.flow?.amount ?: salary
            max((incomeByMonth[ym] ?: 0.0) - sal, 0.0)
        }?.average()

        val history = pastMonths.map { ym ->
            MonthPoint(
                ym,
                (incomeByMonth[ym] ?: 0.0) - (cardSpendByMonth[ym] ?: 0.0) -
                    (externalByMonth[ym] ?: 0.0) - (expenseByMonth[ym] ?: 0.0),
            )
        }

        return SavingsView(
            salaryConfigured = salary != null && salaryDay != null,
            salaryExpected = salary,
            salaryDay = salaryDay,
            salaryReceived = salaryReceived,
            salaryPending = salaryPending,
            salaryLate = salaryLate,
            extrasReceived = extras,
            avgExtras = avgExtras,
            income = income,
            incomeSoFar = if (salary != null) incomeSoFar else incomeThisMonth,
            accountSpentThisMonth = accountSpent,
            avgAccountSpend = avgAccount,
            projectedAccountSpend = projectedAccount,
            yieldThisMonth = yieldThisMonth,
            yieldToDate = yieldToDate,
            cardSpentSoFar = cardSpentSoFar,
            projectedCardSpend = projectedCard,
            avgCardSpend = avgCard,
            externalCardPaid = externalPaid,
            externalCardPending = externalPending,
            cardPaymentCandidates = candidates,
            savedSoFar = savedSoFar,
            projectedSavings = projectedSavings,
            projectedSavingsAvg = projectedSavingsAvg,
            savingsRate = if (income > 0) projectedSavings / income else null,
            avgPastSavings = history.takeIf { it.isNotEmpty() }?.map { it.value }?.average(),
            savingsHistory = history + MonthPoint(month, projectedSavings, partial = true),
        )
    }

    /** Saídas da conta por mês como em Finanças: só movimentos de conta com categoria de gasto, estornos abatendo. */
    fun accountOutflowsByMonth(view: FinanceView): Map<YearMonth, Double> =
        view.entries.filter { it.origin == EntryOrigin.ACCOUNT }
            .groupBy { YearMonth.from(it.date) }
            .mapValues { (_, l) -> Ledger.expenseOf(l) }

    /**
     * Gasto no cartão por mês a partir do mesmo extrato de Finanças, líquido de estornos e cashback
     * do cartão (eles abatem a fatura). Compras com data futura ficam de fora, como no extrato.
     */
    fun cardOutflowsByMonth(view: FinanceView): Map<YearMonth, Double> =
        view.entries.filter { it.origin == EntryOrigin.CARD }
            .groupBy { YearMonth.from(it.date) }
            .mapValues { (_, l) -> -l.sumOf { it.amount } }
}
