package com.matheus.patrimonio.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Última fatura fechada de um cartão e quanto dela já foi pago. */
data class ClosedBill(
    val dueMonth: YearMonth,
    val dueDate: LocalDate?,
    val total: Double,
    val paid: Double,
    /** O que ainda pesa no patrimônio. 0 quando paga (ou quando já venceu e não dá para saber). */
    val remaining: Double,
    /** Data do último pagamento desta fatura. */
    val paidOn: LocalDate?,
) {
    val settled: Boolean get() = paidOn != null && remaining < 0.01
}

/**
 * Liga os pagamentos de fatura às faturas. Pagar tira dinheiro da conta e dívida do cartão na mesma
 * medida: sem isso, o patrimônio cairia no dia do pagamento.
 */
internal object CardPaymentsCalc {
    /** Diferença aceita entre a fatura do banco e a soma das compras (tarifas, juros, centavos). */
    private const val TOLERANCE = 0.05
    /** Dias para o pagamento feito perto do vencimento aparecer no extrato. */
    private const val GRACE_DAYS = 5L

    data class Payment(val date: LocalDate, val amount: Double)

    /** @param credit pago além da fatura fechada: abate a fatura aberta e as parcelas futuras. */
    data class Settlement(val closed: ClosedBill?, val credit: Double)

    private fun near(a: Double, b: Double) = abs(a - b) <= b * TOLERANCE

    /**
     * Pagamentos de cada cartão: os que o cartão informa mais os que só apareceram na conta
     * (o banco costuma atualizar a conta antes do cartão). O mesmo pagamento nos dois lados conta uma vez.
     * @param closedTotals total da última fatura fechada de cada cartão, para descobrir de qual cartão é o pagamento.
     */
    fun byCard(sync: SyncData, closedTotals: Map<String, Double>, today: LocalDate): Map<String, List<Payment>> {
        val out = mutableMapOf<String, MutableList<Payment>>()
        val onCard = sync.cardPayments.orEmpty().mapNotNull { t ->
            val d = runCatching { LocalDate.parse(t.date) }.getOrNull()?.takeIf { !it.isAfter(today) } ?: return@mapNotNull null
            out.getOrPut(t.sourceId) { mutableListOf() } += Payment(d, t.amount)
            d to t.amount
        }.toMutableList()

        for (cf in CashFlow.classify(sync.flows, sync.sources)) {
            if (cf.cls != FlowClass.CARD_PAYMENT || cf.date.isAfter(today)) continue
            val amount = -cf.flow.amount
            val same = onCard.indexOfFirst { (d, v) -> abs(v - amount) < 0.01 && abs(ChronoUnit.DAYS.between(d, cf.date)) <= GRACE_DAYS }
            if (same >= 0) {
                onCard.removeAt(same)
                continue
            }
            val bank = sync.sources.firstOrNull { it.id == cf.flow.sourceId }?.institution
            fun distance(c: CardInfo) = abs((closedTotals[c.sourceId] ?: 0.0) - amount)
            val card = sync.cards.filter { it.institution == bank }.minByOrNull(::distance)
                ?: sync.cards.filter { near(amount, closedTotals[it.sourceId] ?: 0.0) }.minByOrNull(::distance)
                ?: continue
            out.getOrPut(card.sourceId) { mutableListOf() } += Payment(cf.date, amount)
        }
        return out
    }

    /**
     * Percorre as faturas fechadas em ordem. O que foi pago desde o fechamento de uma quita ela primeiro;
     * o que sobra é adiantamento da seguinte.
     * @param closed mês de fechamento → total, em ordem, até a última fechada.
     */
    fun settle(
        closed: List<Pair<YearMonth, Double>>,
        payments: List<Payment>,
        closeDateOf: (YearMonth) -> LocalDate,
        lastDue: LocalDate?,
        lastDueMonth: YearMonth,
        today: LocalDate,
    ): Settlement {
        var credit = 0.0
        var last: ClosedBill? = null
        closed.forEachIndexed { i, (ym, total) ->
            val from = closeDateOf(ym)
            val to = closeDateOf(ym.plusMonths(1))
            val window = payments.filter { !it.date.isBefore(from) && it.date.isBefore(to) }
            val paid = window.sumOf { it.amount }
            val withCredit = max(total - credit, 0.0)
            // Sobra pequena e fatura paga cheia: era só diferença de cálculo, não acumula. Sobra grande é adiantamento
            // de verdade, mesmo com pagamentos iguais todo mês (parcela fixa paga sempre antes de fechar).
            val leftover = credit < total * 0.25 && abs(paid - total) <= abs(paid - withCredit)
            val need = if (leftover) total else withCredit
            val exact = abs(paid - need) <= total * TOLERANCE
            if (i == closed.lastIndex && total > 0.5) {
                val limit = when {
                    lastDue == null -> from.plusDays(10)
                    payments.isEmpty() -> lastDue // banco que não informa pagamentos: supõe paga no vencimento
                    else -> lastDue.plusDays(GRACE_DAYS)
                }
                val left = if (exact || today.isAfter(limit)) 0.0 else max(need - paid, 0.0)
                // Sem pagamento depois do fechamento, mas coberta pelo adiantamento: vale a data dele
                val paidOn = window.maxOfOrNull { it.date }
                    ?: payments.filter { exact && need < total && it.date.isBefore(from) }.maxOfOrNull { it.date }
                last = ClosedBill(lastDueMonth, lastDue, total, min(paid + total - need, total), left, paidOn)
            }
            credit = (if (exact) 0.0 else max(paid - need, 0.0)) + (if (leftover) 0.0 else max(credit - total, 0.0))
        }
        return Settlement(last, credit)
    }
}
