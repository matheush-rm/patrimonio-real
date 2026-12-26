package com.matheus.patrimonio.domain

import com.matheus.patrimonio.ui.components.Fmt
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Monta um texto com os números do painel para colar em qualquer IA (ChatGPT, Gemini, Claude…).
 * Só vão valores agregados: nada de credenciais, IDs de conta ou extratos.
 */
/** Cada aba tem sua IA: muda a especialidade, os dados enviados e as sugestões. */
enum class AiTopic(val title: String, val subtitle: String, val placeholder: String, val suggestions: List<String>) {
    PATRIMONIO(
        "IA do patrimônio",
        "Especialista em reserva, rendimentos, metas e projeções.",
        "Ex.: dá para trocar de carro em 2027?",
        listOf(
            "Minha reserva está rendendo bem?",
            "Consigo bater minhas metas mais rápido?",
            "Quanto deixar de reserva de emergência?",
            "Vale mudar onde deixo meu dinheiro?",
            "Como fecho o mês?",
        ),
    ),
    FINANCAS(
        "IA das finanças",
        "Especialista em orçamento, gastos por categoria e hábitos de consumo.",
        "Ex.: quanto posso gastar com delivery por mês?",
        listOf(
            "Para onde está indo meu dinheiro?",
            "Quais gastos dá para cortar?",
            "Monte um orçamento por categoria",
            "Tenho assinaturas demais?",
            "Estou gastando mais que o normal?",
        ),
    ),
}

object AiPrompt {

    private fun money(round: Boolean): (Double) -> String = { v ->
        if (!round) Fmt.money(v)
        else Fmt.money(((v / 100.0).roundToLong() * 100).toDouble()).removeSuffix(",00")
    }

    // O formato de moeda pt-BR põe um espaço não separável (U+00A0) depois de "R$"
    private val moneyRegex = Regex("R\\$[\\s\u00A0\u202F]?[\\d.,]+")

    /**
     * Esconde os valores (olho fechado) na prévia. Usa lambda na troca: num texto de
     * substituição comum o "$" de "R$" seria lido como referência de grupo e lançaria exceção.
     */
    fun maskValues(text: String): String = text.replace(moneyRegex) { "R$ ••••" }

    private const val RULES = "Responda em português do Brasil, de forma direta e prática, usando esses números. Se faltar alguma informação para responder bem, diga qual."

    /** IA da aba Patrimônio: planejadora de reserva, investimentos de renda fixa, metas e projeções. */
    fun build(d: Dashboard, question: String, round: Boolean = false): String {
        val m = money(round)
        fun sm(v: Double) = (if (v >= 0) "+" else "−") + m(abs(v))
        val month = YearMonth.from(d.today)
        val s = d.savings
        val p = d.projection

        return buildString {
            appendLine("Você é um planejador financeiro especialista em patrimônio pessoal: reserva de emergência, renda fixa (CDI, caixinhas, CDBs), juros compostos, metas e projeções. Abaixo estão meus dados de hoje, calculados por um app que lê minhas contas via Open Finance. Foque em quanto eu tenho, quanto rende, como cresce e quando chego nas metas. $RULES")
            if (round) appendLine("(Valores arredondados para a centena mais próxima.)")
            appendLine()
            appendLine("## Resumo em ${d.today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}")
            appendLine("- Patrimônio real: ${m(d.realNetWorth)} (reserva + outras contas − tudo que está comprometido no cartão)")
            appendLine("- Reserva: ${m(d.reserve)}" + if (d.otherCash > 0.5) "; outras contas fora da reserva: ${m(d.otherCash)}" else "")
            appendLine("- A reserva rende ~${Fmt.pct(d.monthlyYieldRate)} ao mês (${Fmt.pct(d.annualYieldRate, 1)} ao ano, bruto); CDI atual ${Fmt.pct(d.cdiAnnual / 100)} ao ano")
            appendLine("- Rendimento de ${Fmt.monthYear(month).lowercase()}: ${m(d.monthYieldToDate)} até hoje, ${m(d.monthYieldEstimate)} previstos no mês")
            d.avgMonthlyGrowthRate?.let { appendLine("- Crescimento médio mensal da reserva: ${Fmt.signedPct(it)}" + (d.avgMonthlyIncrease?.let { v -> " (${sm(v)} por mês)" } ?: "")) }
            if (d.reserveHistory.size >= 2) appendLine("- Reserva no fim de cada mês: " + d.reserveHistory.joinToString(", ") { "${Fmt.month(it.month)} ${m(it.value)}" })
            val parts = d.sources.filter { it.inReserve && it.source.kind != SourceKind.CREDIT_CARD && it.source.balance > 0.5 }
                .sortedByDescending { it.source.balance }
            if (parts.size > 1) {
                appendLine("- Onde está a reserva:")
                parts.take(10).forEach { v ->
                    appendLine("  - ${v.source.institution} · ${v.source.name}: ${m(v.source.balance)}" + if (v.monthlyRate > 0) " (${Fmt.pct(v.monthlyRate)} a.m.)" else " (não rende)")
                }
            }
            appendLine()

            appendLine("## Cartão (o que pesa no patrimônio)")
            appendLine("- Compras na fatura aberta: ${m(d.cardBill)}; falta pagar agora: ${m(d.cardDue)}; comprometido no total (com parcelas futuras): ${m(d.cardCommitted)}")
            appendLine("- Gasto em ${Fmt.monthYear(month).lowercase()}: ${m(d.spentThisMonth)} até hoje, ${m(d.projectedMonthSpend)} previstos" + (d.avgMonthlySpend?.let { "; média ${m(it)}" } ?: ""))
            appendLine()

            appendLine("## Este mês")
            if (s.salaryConfigured) {
                val st = when {
                    s.salaryReceived > 0 -> "já recebido"
                    s.salaryLate -> "ainda não apareceu no extrato"
                    else -> "cai dia ${s.salaryDay}"
                }
                appendLine("- Salário líquido: ${m(s.salaryExpected ?: s.salaryReceived)} ($st); extras recebidos: ${m(s.extrasReceived)}")
            } else {
                appendLine("- Entradas do mês até agora: ${m(s.income)} (salário não informado)")
            }
            appendLine("- Saídas da conta (Pix, boletos, débitos): ${m(s.accountSpentThisMonth)} até hoje, ${m(s.projectedAccountSpend)} previstas")
            appendLine("- Quanto devo guardar no mês: ${sm(s.projectedSavings)} (até hoje: ${sm(s.savedSoFar)})")
            if (s.savingsHistory.size >= 2) appendLine("- Guardado nos meses anteriores: " + s.savingsHistory.joinToString(", ") { "${Fmt.month(it.month)} ${sm(it.value)}" })
            appendLine()

            appendLine("## Fim do mês (previsão)")
            appendLine("- Pagando só a fatura: ${m(d.netWorthBillOnly)} hoje → ${m(d.projectedBillOnlyEom)} no fim do mês")
            appendLine("- Quitando o cartão inteiro: ${m(d.realNetWorth)} hoje → ${m(d.projectedRealNetWorthEom)} no fim do mês")
            appendLine()

            val end = p.points.last()
            appendLine("## Projeção")
            appendLine("- Reserva em ${Fmt.monthYear(end.month).lowercase()}: ${m(end.value)}, com aporte de ${sm(p.monthlyContribution)} por mês (só com rendimento seria ${m(p.yieldOnly.last().value)})")
            appendLine()

            if (d.goals.isNotEmpty()) {
                appendLine("## Metas")
                d.goals.forEach { g ->
                    val mo = g.months
                    val eta = when {
                        mo == null -> "não alcança no ritmo atual"
                        mo <= 0.0 -> "já alcançada"
                        else -> "previsão ~${Fmt.months(mo)}" + (g.eta?.let { " (${Fmt.monthYear(it).lowercase()})" } ?: "")
                    }
                    appendLine("- ${g.goal.name}: alvo ${m(g.goal.target)}, faltam ${m(g.missing)}, $eta")
                }
                appendLine()
            }

            appendLine("## Minha pergunta")
            append(question.trim().ifBlank { "Faça uma análise geral da minha situação financeira e diga o que posso melhorar." })
        }
    }

    /**
     * IA da aba Finanças: especialista em orçamento e gastos. Vai o mês escolhido por categoria,
     * de onde vem a renda, ritmo e histórico. Nomes de estabelecimento só do cartão; na conta
     * (Pix, boletos) vão só categorias, para não mandar nomes de pessoas.
     */
    fun buildFinance(
        view: FinanceView,
        s: MonthSummary,
        question: String,
        round: Boolean = false,
        d: Dashboard? = null,
        ins: Insights? = null,
        salary: Double? = null,
    ): String {
        val m = money(round)
        fun sm(v: Double) = (if (v >= 0) "+" else "−") + m(abs(v))
        fun pct(v: Double) = Fmt.pct(v, 0)
        val monthName = Fmt.monthYear(s.month).lowercase()
        val dim = s.month.lengthOfMonth()

        return buildString {
            appendLine("Você é um especialista em finanças pessoais e orçamento doméstico: controle de gastos, categorias, assinaturas, hábitos de consumo e metas de orçamento (como a regra 50/30/20). Abaixo está o meu extrato resumido, calculado por um app que lê minhas contas e cartões via Open Finance. Foque em para onde o dinheiro está indo, o que está fora do normal e o que dá para ajustar, com valores concretos. $RULES")
            if (round) appendLine("(Valores arredondados para a centena mais próxima.)")
            appendLine("(Transferências entre minhas próprias contas e pagamentos de fatura não entram: as compras do cartão já são contadas uma a uma.)")
            appendLine()

            appendLine("## Resumo de $monthName" + if (s.isCurrent) " (até o dia ${s.daysElapsed} de $dim)" else "")
            appendLine("- Entradas: ${m(s.income)}" + (s.avgIncome?.let { "; média dos ${s.pastMonths} meses anteriores: ${m(it)}" } ?: ""))
            appendLine("- Saídas: ${m(s.expense)} (cartão ${m(s.cardExpense)}, conta ${m(s.accountExpense)})" + (s.avgExpense?.let { "; média: ${m(it)}" } ?: ""))
            appendLine("- Saldo do mês: ${sm(s.net)}" + (s.savingsRate?.let { " (${pct(it)} da renda)" } ?: ""))
            appendLine("- Gasto médio por dia: ${m(s.dailyAvg)}" + if (s.isCurrent) "; nesse ritmo o mês fecha em ~${m(s.dailyAvg * dim)} de saídas" else "")
            salary?.let { appendLine("- Salário líquido informado: ${m(it)}") }
            appendLine()

            if (s.expenseByCategory.isNotEmpty()) {
                appendLine("## Para onde vai (saídas por categoria" + (if (s.pastMonths > 0) " vs média mensal" else "") + ")")
                s.expenseByCategory.take(18).forEach { c ->
                    val share = if (s.expense > 0.5) " · ${pct(c.total / s.expense)} das saídas" else ""
                    val vs = if (s.pastMonths > 0) {
                        if (c.avgMonthly > 0.5) " · média ${m(c.avgMonthly)}" else " · novo"
                    } else ""
                    appendLine("- ${c.category.label}: ${m(c.total)}$share$vs")
                }
                appendLine()
            }

            if (s.incomeByCategory.isNotEmpty()) {
                appendLine("## De onde vem (entradas por tipo)")
                s.incomeByCategory.forEach { c -> appendLine("- ${c.category.label}: ${m(c.total)}" + if (s.pastMonths > 0) " · média ${m(c.avgMonthly)}" else "") }
                appendLine()
            }

            if (s.biggestExpenses.isNotEmpty()) {
                appendLine("## Maiores gastos do mês")
                s.biggestExpenses.forEach { e ->
                    val name = if (e.origin == EntryOrigin.CARD) e.title else e.category.label
                    appendLine("- ${Fmt.shortDate(e.date.toString())} $name (${e.category.label}${e.installment?.let { ", parcela $it" } ?: ""}): ${m(-e.amount)}")
                }
                appendLine()
            }

            if (s.topMerchants.isNotEmpty()) {
                appendLine("## Onde mais gastei no cartão")
                s.topMerchants.forEach { (n, v) -> appendLine("- $n: ${m(v)}") }
                appendLine()
            }

            ins?.recurring?.takeIf { it.isNotEmpty() }?.let { rec ->
                appendLine("## Gastos recorrentes no cartão (assinaturas, mensalidades)")
                rec.forEach { r -> appendLine("- ${r.name}: ~${m(r.monthly)}/mês (apareceu em ${r.months} ${if (r.months == 1) "mês" else "meses"}${if (r.active) "" else "; sem cobrança recente, última em ${r.lastCharge}"})") }
                appendLine("- Total recorrente: ~${m(rec.filter { it.active }.sumOf { it.monthly })}/mês")
                appendLine()
            }
            ins?.cancelled?.takeIf { it.isNotEmpty() }?.let { c ->
                appendLine("Assinaturas que já cancelei (não contar): ${c.joinToString { it.name }}")
                appendLine()
            }
            ins?.weekendShare?.let {
                appendLine("## Hábitos")
                appendLine("- Fim de semana responde por ${pct(it)} do gasto no cartão (sáb+dom são ~29% dos dias)")
                if (d != null && d.futureInstallments > 0.5) appendLine("- Parcelas futuras já compradas: ${m(d.futureInstallments)}")
                appendLine()
            }

            val hist = view.history.filter { it.income > 0.5 || it.expense > 0.5 }
            if (hist.size >= 2) {
                appendLine("## Mês a mês (entradas / saídas / saldo)")
                hist.forEach { h ->
                    appendLine("- ${Fmt.monthYear(h.month)}" + (if (h.partial) " (até hoje)" else "") + ": ${m(h.income)} / ${m(h.expense)} / ${sm(h.net)}")
                }
                appendLine()
            }

            d?.let {
                appendLine("## Contexto")
                appendLine("- Reserva guardada hoje: ${m(it.reserve)}; patrimônio real: ${m(it.realNetWorth)}")
                appendLine()
            }

            appendLine("## Minha pergunta")
            append(question.trim().ifBlank { "Analise meus gastos deste mês e diga onde posso melhorar, com sugestões de limite por categoria." })
        }
    }
}
