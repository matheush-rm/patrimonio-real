package com.matheus.patrimonio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class CardSpendByCategoryTest {

    @Test fun onlyThisMonth_partsAddUpToTotal() {
        val txs = listOf(
            Tx("2026-12-03", 120.0, "Mercado", "c", "Groceries"),
            Tx("2026-12-05", 80.0, "Uber", "c", "Taxi and ride-hailing"),
            Tx("2026-12-09", 40.0, "Mercado", "c", "Groceries"),
            Tx("2026-11-28", 999.0, "Mês passado", "c", "Groceries"),
        )
        val b = CardBillsCalc.spendByCategory(txs, YearMonth.of(2026, 12))
        assertEquals(240.0, b.total, 1e-9)
        assertEquals(b.total, b.parts.sumOf { it.amount } + b.adjustments, 1e-9)
        assertTrue(b.parts.zipWithNext().all { (a, c) -> a.amount >= c.amount })
    }

    @Test fun refundBelowZero_goesToAdjustments() {
        val txs = listOf(
            Tx("2026-12-03", 100.0, "Loja", "c", "Shopping"),
            Tx("2026-12-04", -30.0, "Estorno", "c", ""),
        )
        val b = CardBillsCalc.spendByCategory(txs, YearMonth.of(2026, 12))
        assertEquals(70.0, b.total, 1e-9)
        assertEquals(b.total, b.parts.sumOf { it.amount } + b.adjustments, 1e-9)
    }
}
