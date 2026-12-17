package com.matheus.patrimonio.domain

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.max
import kotlin.math.pow

/**
 * Reconstrói a reserva para trás, dia a dia, a partir do saldo de hoje:
 *
 *   saldo(d) = saldo(d−1)·(1 + r_dia) + movimento(d)
 *   ⇒ saldo(d−1) = (saldo(d) − movimento(d)) / (1 + r_dia)
 *
 * O rendimento do dia d é saldo(d−1)·r_dia e é somado no mês de d. Assim um mês em que
 * a caixinha estava mais cheia (antes de um resgate, por exemplo) rende mais, como no banco.
 */
class ReserveHistory private constructor(
    private val endOfDay: Map<LocalDate, Double>,
    private val yieldByMonth: Map<YearMonth, Double>,
    private val first: LocalDate,
    private val firstBalance: Double,
) {
    /** Saldo da reserva no fim do dia [d] (antes da janela, o saldo mais antigo conhecido). */
    fun balanceAt(d: LocalDate): Double = max(endOfDay[d] ?: if (d.isBefore(first)) firstBalance else 0.0, 0.0)

    fun yieldIn(month: YearMonth): Double = yieldByMonth[month] ?: 0.0

    companion object {
        private const val DAYS_PER_MONTH = 30.4375

        fun rebuild(sources: List<SourceView>, flows: List<Flow>, today: LocalDate, from: LocalDate): ReserveHistory {
            val ids = sources.map { it.source.id }.toSet()
            val flowsByDay = flows.asSequence()
                .filter { it.sourceId in ids }
                .mapNotNull { f -> runCatching { LocalDate.parse(f.date) }.getOrNull()?.let { f.sourceId to (minOf(it, today) to f.amount) } }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, l) -> l.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() } }

            val endOfDay = HashMap<LocalDate, Double>()
            val yieldByMonth = HashMap<YearMonth, Double>()
            val start = minOf(from, today).minusDays(1)
            var firstBalance = 0.0

            for (v in sources) {
                val s = v.source
                val daily = if (s.kind == SourceKind.CHECKING || v.monthlyRate <= 0) 0.0
                else (1 + v.monthlyRate).pow(1.0 / DAYS_PER_MONTH) - 1
                val byDay = flowsByDay[s.id].orEmpty()
                var b = s.balance // fim do dia d
                var d = today
                while (true) {
                    endOfDay.merge(d, b, { x, y -> x + y })
                    if (!d.isAfter(start)) break
                    val beforeFlow = b - (byDay[d] ?: 0.0)
                    // Conta corrente pode ficar negativa; caixinha não.
                    val prev = if (daily == 0.0) beforeFlow else max(beforeFlow / (1 + daily), 0.0)
                    if (daily > 0) yieldByMonth.merge(YearMonth.from(d), prev * daily, { x, y -> x + y })
                    b = prev
                    d = d.minusDays(1)
                }
                firstBalance += max(b, 0.0)
            }
            return ReserveHistory(endOfDay, yieldByMonth, start, firstBalance)
        }
    }
}
