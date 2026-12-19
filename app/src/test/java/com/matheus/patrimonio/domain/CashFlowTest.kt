package com.matheus.patrimonio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CashFlowTest {
    private val sources = listOf(
        Source("nu", "n", "Nubank", "Conta", SourceKind.CHECKING, 2_000.0),
        Source("inter", "i", "Inter", "Conta", SourceKind.CHECKING, 500.0),
        Source("cx", "n", "Nubank", "Caixinha", SourceKind.INVESTMENT, 40_000.0),
    )

    @Test fun classify_matchesTransfersBetweenOwnAccounts() {
        val flows = listOf(
            Flow("inter", "2026-12-03", -700.0, "Pix enviado"),
            Flow("nu", "2026-12-04", 700.0, "Pix recebido"),
            Flow("nu", "2026-12-05", -1_500.0, "Pagamento de fatura"),
            Flow("nu", "2026-12-06", -200.0, "Pix para Fulano"),
            Flow("nu", "2026-12-07", -3_000.0, "Dinheiro guardado"),
            Flow("nu", "2026-12-08", 300.0, "Pix recebido de Cliente"),
        )
        val c = CashFlow.classify(flows, sources).associate { it.flow.description + it.flow.amount to it.cls }
        assertEquals(FlowClass.INTERNAL, c["Pix enviado-700.0"])
        assertEquals(FlowClass.INTERNAL, c["Pix recebido700.0"])
        assertEquals(FlowClass.CARD_PAYMENT, c["Pagamento de fatura-1500.0"])
        assertEquals(FlowClass.EXPENSE, c["Pix para Fulano-200.0"])
        assertEquals(FlowClass.INTERNAL, c["Dinheiro guardado-3000.0"])
        assertEquals(FlowClass.INCOME, c["Pix recebido de Cliente300.0"])
    }

    private fun sync(flows: List<Flow>) = SyncData(fetchedAt = "x", windowStart = "2026-06-01", sources = sources, flows = flows)

    @Test fun salaryReceived_plusExtras() {
        val flows = listOf(
            Flow("nu", "2026-12-05", 8_000.0, "Salário Empresa"),
            Flow("nu", "2026-12-09", 1_200.0, "Pix recebido freela"),
            Flow("nu", "2026-12-10", -400.0, "Boleto"),
        )
        val st = LocalState(salary = 8_000.0, salaryDay = 5)
        val v = CashFlow.compute(sync(flows), st, LocalDate.of(2026, 12, 15), LocalDate.of(2026, 6, 1), yieldThisMonth = 300.0, yieldToDate = 0.0, connectedCardSpent = 0.0, connectedCardProjected = 4_000.0, connectedCardAvg = null, cardSpendByMonth = emptyMap())
        assertEquals(8_000.0, v.salaryReceived, 1e-6)
        assertEquals(0.0, v.salaryPending, 1e-6)
        assertEquals(1_200.0, v.extrasReceived, 1e-6)
        assertEquals(9_200.0, v.income, 1e-6)
        assertEquals(9_200.0 + 300.0 - 4_000.0 - v.projectedAccountSpend, v.projectedSavings, 1e-6)
    }

    @Test fun salaryPending_beforePayday() {
        val flows = listOf(Flow("nu", "2026-12-02", 500.0, "Pix recebido"))
        val st = LocalState(salary = 8_000.0, salaryDay = 20)
        val v = CashFlow.compute(sync(flows), st, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 6, 1), yieldThisMonth = 0.0, yieldToDate = 0.0, connectedCardSpent = 0.0, connectedCardProjected = 0.0, connectedCardAvg = null, cardSpendByMonth = emptyMap())
        assertEquals(8_000.0, v.salaryPending, 1e-6)
        assertEquals(500.0, v.extrasReceived, 1e-6)
        assertEquals(8_500.0, v.income, 1e-6)
        assertFalse(v.salaryLate)
    }

    @Test fun salaryLate_whenWellPastPayday() {
        val st = LocalState(salary = 8_000.0, salaryDay = 5)
        val v = CashFlow.compute(sync(emptyList()), st, LocalDate.of(2026, 12, 20), LocalDate.of(2026, 6, 1), yieldThisMonth = 0.0, yieldToDate = 0.0, connectedCardSpent = 0.0, connectedCardProjected = 0.0, connectedCardAvg = null, cardSpendByMonth = emptyMap())
        assertTrue(v.salaryLate)
        assertEquals(8_000.0, v.salaryPending, 1e-6)
    }

    @Test fun openBill_isTheFloorOfCardSpend() {
        val st = LocalState()
        val v = CashFlow.compute(sync(emptyList()), st, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 6, 1), yieldThisMonth = 0.0, yieldToDate = 0.0, connectedCardSpent = 300.0, connectedCardProjected = 900.0, connectedCardAvg = 800.0, cardSpendByMonth = emptyMap(), openBill = 2_500.0)
        assertEquals(2_500.0, v.cardSpentSoFar, 1e-6)
        assertEquals(2_500.0, v.projectedCardSpend, 1e-6)
        assertEquals(2_500.0, v.avgCardSpend!!, 1e-6)
        val bigger = CashFlow.compute(sync(emptyList()), st, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 6, 1), yieldThisMonth = 0.0, yieldToDate = 0.0, connectedCardSpent = 3_000.0, connectedCardProjected = 4_000.0, connectedCardAvg = null, cardSpendByMonth = emptyMap(), openBill = 2_500.0)
        assertEquals(3_000.0, bigger.cardSpentSoFar, 1e-6)
        assertEquals(4_000.0, bigger.projectedCardSpend, 1e-6)
    }

    @Test fun accountOutflows_matchFinanceStatement() {
        val flows = listOf(
            Flow("nu", "2026-12-03", -400.0, "Boleto luz"),
            Flow("nu", "2026-12-04", -150.0, "Pix para Fulano"),
            Flow("nu", "2026-12-05", -1_500.0, "Pagamento de fatura"),
            Flow("nu", "2026-12-06", -3_000.0, "Dinheiro guardado"),
        )
        val today = LocalDate.of(2026, 12, 10)
        val st = LocalState()
        val v = CashFlow.compute(sync(flows), st, today, LocalDate.of(2026, 6, 1), yieldThisMonth = 0.0, yieldToDate = 0.0, connectedCardSpent = 0.0, connectedCardProjected = 0.0, connectedCardAvg = null, cardSpendByMonth = emptyMap())
        val finance = Ledger.summary(Ledger.build(sync(flows), st, today), java.time.YearMonth.of(2026, 12))
        assertEquals(550.0, v.accountSpentThisMonth, 1e-6)
        assertEquals(finance.accountExpense, v.accountSpentThisMonth, 1e-6)
    }
}
