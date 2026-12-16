package com.matheus.patrimonio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class LedgerTest {
    private val today = LocalDate.of(2026, 12, 15)
    private val sync = SyncData(
        fetchedAt = "2026-12-15T12:00:00Z",
        windowStart = "2026-10-01",
        sources = listOf(
            Source("acc", "it", "Nubank", "Conta", SourceKind.CHECKING, 1_000.0),
            Source("inter", "it2", "Inter", "Conta", SourceKind.CHECKING, 500.0),
            Source("cx", "it", "Nubank", "Caixinha", SourceKind.INVESTMENT, 5_000.0),
            Source("card", "it", "Nubank", "Ultravioleta", SourceKind.CREDIT_CARD, 0.0),
        ),
        cardTxs = listOf(
            Tx("2026-12-03", 39.90, "Netflix.com", "card", "Video streaming"),
            Tx("2026-12-05", 80.0, "IFD*Restaurante Bom", "card", "Food delivery"),
            Tx("2026-12-06", 300.0, "Loja X Parcela 2/5", "card", "Electronics"),
            Tx("2026-12-07", -80.0, "Estorno IFD*Restaurante Bom", "card", "Food delivery"),
            Tx("2026-12-20", 999.0, "Futuro", "card", "Shopping"),
            Tx("2026-11-04", 200.0, "Supermercado Dia", "card", ""),
            Tx("2026-10-04", 100.0, "Supermercado Dia", "card", "Groceries"),
        ),
        flows = listOf(
            Flow("acc", "2026-12-05", 5_000.0, "Pagamento de salário · Salary", "Salary"),
            Flow("acc", "2026-12-10", -150.0, "Pix enviado Fulano · Transfer - PIX", "Transfer - PIX"),
            Flow("acc", "2026-12-11", -1_000.0, "Pagamento de fatura · Credit card payment", "Credit card payment"),
            // Mesma pessoa: sai de uma conta e entra na outra → entre suas contas
            Flow("acc", "2026-12-12", -400.0, "Transferência enviada", ""),
            Flow("inter", "2026-12-12", 400.0, "Transferência recebida", ""),
            // Lado da caixinha nunca entra no extrato
            Flow("cx", "2026-12-12", 700.0, "Aplicação"),
            Flow("acc", "2026-11-05", 5_000.0, "Pagamento de salário · Salary", "Salary"),
        ),
    )
    private val state = LocalState(salary = 5_000.0, salaryDay = 5)
    private val view = Ledger.build(sync, state, today)

    @Test fun mergesCardAndAccountAndSkipsFutureAndInvestments() {
        assertTrue(view.entries.none { it.title == "Futuro" })
        assertTrue(view.entries.none { it.sourceName == "Caixinha" })
        assertTrue(view.entries.any { it.origin == EntryOrigin.CARD && it.category == Category.SUBSCRIPTIONS })
        assertEquals(LocalDate.of(2026, 12, 12), view.entries.first().date)
        assertEquals(listOf(YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12)), view.months)
    }

    @Test fun neutralMovementsDoNotCount() {
        val s = Ledger.summary(view, YearMonth.of(2026, 12))
        assertTrue(view.entries.any { it.category == Category.CARD_BILL })
        assertEquals(2, view.entries.count { it.category == Category.INTERNAL })
        assertEquals(5_000.0, s.income, 0.001)
        // 39,90 + 80 + 300 − 80 (estorno) + 150 (Pix)
        assertEquals(489.90, s.expense, 0.001)
        assertEquals(339.90, s.cardExpense, 0.001)
        assertEquals(150.0, s.accountExpense, 0.001)
    }

    @Test fun categoriesSalaryAndInstallments() {
        val s = Ledger.summary(view, YearMonth.of(2026, 12))
        assertEquals(Category.SALARY, s.incomeByCategory.first().category)
        assertEquals(Category.ELECTRONICS, s.expenseByCategory.first().category)
        assertEquals(0.0, s.expenseByCategory.firstOrNull { it.category == Category.DELIVERY }?.total ?: 0.0, 0.001)
        assertTrue(view.entries.any { it.installment == "2/5" && it.title == "Loja X" })
        assertTrue(view.entries.any { it.category == Category.PIX_OUT && it.amount == -150.0 })
        // Sem categoria da Pluggy, cai na palavra-chave
        assertTrue(view.entries.any { it.date == LocalDate.of(2026, 11, 4) && it.category == Category.GROCERIES })
    }

    @Test fun averagesAndCumulative() {
        val s = Ledger.summary(view, YearMonth.of(2026, 12))
        assertEquals(2, s.pastMonths)
        assertEquals(150.0, s.avgExpense!!, 0.001)
        assertEquals(15, s.cumulative.size)
        assertEquals(s.expense, s.cumulative.last(), 0.001)
        assertNotNull(s.avgCumulative)
        assertEquals(31, s.avgCumulative!!.size)
        assertEquals(150.0, s.avgCumulative!!.last(), 0.001)
        val nov = Ledger.summary(view, YearMonth.of(2026, 11))
        assertEquals(30, nov.daysElapsed)
        assertEquals(4_800.0, nov.net, 0.001)
    }

    @Test fun history() {
        val dec = view.history.last()
        assertTrue(dec.partial)
        assertEquals(5_000.0 - 489.90, dec.net, 0.001)
    }

    @Test fun cleansAccountTitles() {
        assertEquals("Mtc Locacoes e Pe", Ledger.accountTitle("Transferência enviada pelo Pix|MTC LOCACOES E PE · Transfer - PIX", Category.PIX_OUT))
        assertEquals("Avancee Comercio e Servicos A", Ledger.accountTitle("Pagamento efetuado|AVANCEE COMERCIO E SERVICOS A", Category.SERVICES))
        assertEquals("Maria Souza", Ledger.accountTitle("Pix recebido - MARIA SOUZA", Category.TRANSFER_IN))
        assertEquals("Pagamento de Fatura", Ledger.accountTitle("Pagamento de fatura", Category.CARD_BILL))
        assertEquals(Category.SERVICES, Ledger.categorize("Services", "x", expense = true))
    }
}
