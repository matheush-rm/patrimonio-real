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

    fun build(d: Dashboard, question: String, round: Boolean = false): String {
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
            appendLine()

            appendLine("## Cartão de crédito")
            appendLine("- Gasto em ${Fmt.monthYear(month).lowercase()} até hoje (dia ${d.today.dayOfMonth} de ${d.today.lengthOfMonth()}): ${m(d.spentThisMonth)}")
            appendLine("- Previsto até o fim do mês: ${m(d.projectedMonthSpend)}" + (d.avgMonthlySpend?.let { "; média dos últimos 6 meses: ${m(it)}" } ?: ""))
            appendLine("- Fatura atual: ${m(d.cardBill)}; comprometido no total (com parcelas futuras): ${m(d.cardCommitted)}")
            if (d.spendHistory.size >= 2) appendLine("- Gasto por mês: " + d.spendHistory.joinToString(", ") { "${Fmt.month(it.month)} ${m(it.value)}" })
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
}
