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
object AiPrompt {

    val suggestions = listOf(
        "Estou gastando muito este mês?",
        "Consigo bater minhas metas mais rápido?",
        "Onde dá para economizar?",
        "Minha reserva está rendendo bem?",
        "Como fecho o mês?",
    )

    fun build(d: Dashboard, question: String, round: Boolean = false, ins: Insights? = null): String {
        fun m(v: Double): String =
            if (!round) Fmt.money(v)
            else Fmt.money(((v / 100.0).roundToLong() * 100).toDouble()).removeSuffix(",00")
        fun sm(v: Double) = (if (v >= 0) "+" else "−") + m(abs(v))
        val month = YearMonth.from(d.today)
        val s = d.savings
        val p = d.projection

        return buildString {
            appendLine("Você é um consultor financeiro pessoal. Abaixo estão meus dados de hoje, calculados por um app que lê minhas contas via Open Finance. Responda em português do Brasil, de forma direta e prática, usando esses números. Se faltar alguma informação para responder bem, diga qual.")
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

            appendLine("## Cartão de crédito")
            appendLine("- Gasto em ${Fmt.monthYear(month).lowercase()} até hoje (dia ${d.today.dayOfMonth} de ${d.today.lengthOfMonth()}): ${m(d.spentThisMonth)}")
            appendLine("- Previsto até o fim do mês: ${m(d.projectedMonthSpend)}" + (d.avgMonthlySpend?.let { "; média dos últimos 6 meses: ${m(it)}" } ?: ""))
            appendLine("- Fatura atual: ${m(d.cardBill)}; comprometido no total (com parcelas futuras): ${m(d.cardCommitted)}")
            if (d.spendHistory.size >= 2) appendLine("- Gasto por mês: " + d.spendHistory.joinToString(", ") { "${Fmt.month(it.month)} ${m(it.value)}" })
            appendLine()
            ins?.let { i -> appendInsights(i, d, ::m) }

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

    private fun StringBuilder.appendInsights(i: Insights, d: Dashboard, m: (Double) -> String) {
        val avgLabel = if (i.pastMonths > 0) "média de ${i.pastMonths} ${if (i.pastMonths == 1) "mês" else "meses"}" else null
        fun cats(title: String, list: List<CategorySpend>) {
            if (list.isEmpty()) return
            appendLine("## $title (este mês até hoje" + (avgLabel?.let { " vs $it" } ?: "") + ")")
            list.take(15).forEach { c ->
                val vs = if (avgLabel != null) {
                    val diff = if (c.avgMonthly > 0.5) " (${Fmt.signedPct(c.thisMonth / c.avgMonthly - 1).substringBefore(",")}%)" else " (novo)"
                    " vs ${m(c.avgMonthly)}" + if (c.thisMonth > 0.5) diff else ""
                } else ""
                appendLine("- ${c.name}: ${m(c.thisMonth)}$vs")
            }
            appendLine()
        }
        cats("Cartão por categoria", i.cardByCategory)
        cats("Saídas da conta por tipo", i.accountByCategory)
        if (i.topMerchants.isNotEmpty()) {
            appendLine("## Onde mais gastei no cartão este mês")
            i.topMerchants.forEach { (n, v) -> appendLine("- $n: ${m(v)}") }
            appendLine()
        }
        if (i.biggestPurchases.isNotEmpty()) {
            appendLine("## Maiores compras do mês")
            i.biggestPurchases.forEach { b -> appendLine("- ${Fmt.shortDate(b.date.toString())} ${b.name} (${b.category}): ${m(b.amount)}") }
            appendLine()
        }
        if (i.recurring.isNotEmpty()) {
            appendLine("## Gastos recorrentes no cartão (assinaturas, mensalidades)")
            i.recurring.forEach { r -> appendLine("- ${r.name}: ~${m(r.avgAmount)}/mês (apareceu em ${r.months} meses)") }
            appendLine("- Total recorrente: ~${m(i.recurring.sumOf { it.avgAmount })}/mês")
            appendLine()
        }
        appendLine("## Ritmo de gastos (cartão + conta)")
        appendLine("- Este mês: ${m(i.dailyPaceNow)} por dia" + (i.dailyPaceAvg?.let { "; nos meses anteriores: ${m(it)} por dia" } ?: ""))
        i.weekendShare?.let { appendLine("- Fim de semana responde por ${Fmt.pct(it, 0)} do gasto no cartão (sáb+dom são ~29% dos dias)") }
        if (d.futureInstallments > 0.5) appendLine("- Parcelas futuras já compradas: ${m(d.futureInstallments)}")
        appendLine()
        if (i.monthFlows.size >= 2) {
            appendLine("## Mês a mês (entradas na conta / saídas da conta / cartão)")
            i.monthFlows.forEach { f ->
                appendLine("- ${Fmt.monthYear(f.month)}" + (if (f.month == YearMonth.from(d.today)) " (até hoje)" else "") +
                    ": ${m(f.income)} / ${m(f.accountOut)} / ${m(f.card)}")
            }
            appendLine()
        }
    }
}
