package com.matheus.patrimonio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ReserveHistoryTest {

    private fun cofrinho(balance: Double, rate: Double = 0.01, historyOnly: Boolean = false) = SourceView(
        Source("c", "i", "Nubank", "Cofrinho", SourceKind.INVESTMENT, balance, historyOnly = historyOnly),
        inReserve = true, monthlyRate = rate, monthYield = balance * rate,
    )

    @Test fun noFlows_discountsOnlyYield() {
        val today = LocalDate.of(2026, 12, 17)
        val h = ReserveHistory.rebuild(listOf(cofrinho(10_000.0)), emptyList(), today, LocalDate.of(2026, 6, 1))
        val nov = h.balanceAt(LocalDate.of(2026, 11, 30))
        assertTrue(nov < 10_000.0 && nov > 9_900.0)
        // Novembro inteiro rende ~1% do saldo
        assertEquals(nov * 0.01, h.yieldIn(YearMonth.of(2026, 11)), 5.0)
    }

    @Test fun depositsAfterDate_areRemovedFromPastBalance() {
        val today = LocalDate.of(2026, 12, 17)
        val flows = listOf(Flow("c", "2026-12-05", 5_000.0), Flow("c", "2026-11-10", 2_000.0))
        val h = ReserveHistory.rebuild(listOf(cofrinho(34_000.0, rate = 0.0)), flows, today, LocalDate.of(2026, 6, 1))
        assertEquals(29_000.0, h.balanceAt(LocalDate.of(2026, 11, 30)), 1e-6)
        assertEquals(27_000.0, h.balanceAt(LocalDate.of(2026, 10, 31)), 1e-6)
    }

    @Test fun withdrawalMidMonth_yieldFollowsBalance() {
        // Resgate grande em novembro: outubro rende mais que novembro
        val today = LocalDate.of(2026, 12, 17)
        val flows = listOf(Flow("c", "2026-11-02", -10_000.0))
        val h = ReserveHistory.rebuild(listOf(cofrinho(20_000.0)), flows, today, LocalDate.of(2026, 6, 1))
        assertTrue(h.yieldIn(YearMonth.of(2026, 10)) > h.yieldIn(YearMonth.of(2026, 11)))
    }

    @Test fun emptiedCaixinha_stillCountsInPastMonths() {
        // Caixinha zerada em dezembro: o dinheiro dela continua aparecendo em novembro
        val today = LocalDate.of(2026, 12, 17)
        val flows = listOf(Flow("c", "2026-12-03", -8_000.0))
        val h = ReserveHistory.rebuild(listOf(cofrinho(0.0, rate = 0.0, historyOnly = true)), flows, today, LocalDate.of(2026, 6, 1))
        assertEquals(8_000.0, h.balanceAt(LocalDate.of(2026, 11, 30)), 1e-6)
        assertEquals(0.0, h.balanceAt(today), 1e-6)
    }

    @Test fun compute_hidesHistoryOnlySourcesButKeepsHistory() {
        val sync = SyncData(
            fetchedAt = "x", windowStart = "2026-06-01",
            sources = listOf(
                Source("a", "i", "Nubank", "Caixinha", SourceKind.INVESTMENT, 10_000.0),
                Source("z", "i", "Nubank", "Antiga", SourceKind.INVESTMENT, 0.0, historyOnly = true),
            ),
            flows = listOf(Flow("z", "2026-12-02", -3_000.0), Flow("a", "2026-12-02", 3_000.0)),
            cdiAnnual = 0.0,
        )
        val d = FinanceCalculator.compute(sync, LocalState(cdiFallback = 0.0), LocalDate.of(2026, 12, 17))
        assertEquals(1, d.sources.size)
        assertEquals(10_000.0, d.reserve, 1e-6)
        // Em novembro: 7.000 na caixinha + 3.000 na antiga
        assertEquals(10_000.0, d.reserveHistory.first { it.month == YearMonth.of(2026, 11) }.value, 1e-6)
    }

    private fun withFlows(windowStart: String) = FinanceCalculator.compute(
        SyncData(
            fetchedAt = "x", windowStart = windowStart,
            sources = listOf(Source("a", "i", "Nubank", "Caixinha", SourceKind.INVESTMENT, 10_000.0)),
            flows = listOf(Flow("a", "2026-10-10", 2_000.0), Flow("a", "2026-11-05", 500.0), Flow("a", "2026-11-20", -1_500.0)),
            cdiAnnual = 12.0,
        ),
        LocalState(), LocalDate.of(2026, 12, 17),
    )

    @Test fun credited_isDepositsMinusWithdrawalsWithoutYield() {
        val d = withFlows("2026-06-01")
        val credited = d.reserveHistory.map { it.month }.zip(d.reserveHistoryCredited).toMap()
        assertEquals(d.reserveHistory.size, d.reserveHistoryCredited.size)
        assertEquals(0.0, credited[YearMonth.of(2026, 6)]!!, 1e-6)
        assertEquals(2_000.0, credited[YearMonth.of(2026, 10)]!!, 1e-6)
        assertEquals(-1_000.0, credited[YearMonth.of(2026, 11)]!!, 1e-6)
        // Saldo final = saldo anterior + rendimento + creditado, também no mês atual
        for (i in 1..d.reserveHistory.lastIndex) {
            assertEquals(
                d.reserveHistory[i].value,
                d.reserveHistory[i - 1].value + d.reserveHistoryYield[i] + d.reserveHistoryCredited[i]!!, 1e-6,
            )
        }
    }

    @Test fun credited_unknownWhenFirstMonthIsPartial() {
        val d = withFlows("2026-10-05")
        assertEquals(null, d.reserveHistoryCredited.first())
        assertEquals(-1_000.0, d.reserveHistoryCredited[1]!!, 1e-6)
    }
}
