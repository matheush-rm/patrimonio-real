package com.matheus.patrimonio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Pagar a fatura não pode mudar o patrimônio: sai da conta e da dívida. */
class CardPaymentsTest {
    // Fecha dia 20, vence dia 27. Fatura fechada em 20/12: 2.000; aberta: 300.
    private val txs = listOf(
        Tx("2026-10-25", 1_500.0, "Mercado", "c"),
        Tx("2026-12-01", 2_000.0, "Mercado", "c"),
        Tx("2026-12-22", 300.0, "Loja", "c"),
    )
    private val oldPayment = Tx("2026-11-26", 1_500.0, "Pagamento recebido", "c")
    private val today = LocalDate.of(2026, 12, 26)

    private fun dash(
        cash: Double,
        payments: List<Tx> = listOf(oldPayment),
        flows: List<Flow> = emptyList(),
        bank: Double = 0.0,
        day: LocalDate = today,
    ) = FinanceCalculator.compute(
        SyncData(
            fetchedAt = "", windowStart = "2026-06-01",
            sources = listOf(
                Source("a", "i", "Nubank", "Conta", SourceKind.CHECKING, cash),
                Source("c", "i", "Nubank", "Cartão", SourceKind.CREDIT_CARD, bank),
            ),
            cards = listOf(CardInfo("c", "Nubank", "Cartão", billBalance = bank, closeDate = "2026-12-20", dueDate = "2026-12-27")),
            cardTxs = txs, cardPayments = payments, flows = flows, cdiAnnual = 10.0,
        ),
        LocalState(), day,
    )

    private fun Dashboard.closed() = bills!!.byCard.single().closed!!
    private val paidOnCard = Tx("2026-12-26", 2_000.0, "Pagamento recebido", "c")
    private val paidFromAccount = Flow("a", "2026-12-26", -2_000.0, "Pagamento de fatura")

    @Test fun payingClosedBill_keepsNetWorth() {
        val before = dash(10_000.0)
        assertEquals(7_700.0, before.realNetWorth, 1e-6)
        assertEquals(7_700.0, before.netWorthBillOnly, 1e-6)
        assertFalse(before.closed().settled)

        val after = dash(8_000.0, listOf(oldPayment, paidOnCard), listOf(paidFromAccount))
        assertEquals(7_700.0, after.realNetWorth, 1e-6)
        assertEquals(7_700.0, after.netWorthBillOnly, 1e-6)
        assertTrue(after.closed().settled)
        assertEquals(today, after.closed().paidOn)
        assertEquals(0.0, after.bills!!.byCard.single().prepaid, 1e-6) // os dois lados são o mesmo pagamento
    }

    @Test fun cardNotUpdatedYet_usesTheAccountSide() {
        // O cartão ainda mostra 2.300 devidos, mas o dinheiro já saiu da conta
        val d = dash(8_000.0, flows = listOf(paidFromAccount), bank = 2_300.0)
        assertTrue(d.closed().settled)
        assertEquals(7_700.0, d.realNetWorth, 1e-6)
    }

    @Test fun paymentAlreadyOnCard_butBalanceStillOld() {
        // O pagamento já aparece no cartão, mas o saldo do banco ainda é o de antes (2.300)
        assertEquals(7_700.0, dash(8_000.0, listOf(oldPayment, paidOnCard), bank = 2_300.0).realNetWorth, 1e-6)
    }

    /** Caso real: a Pluggy não manda os fechamentos (28 e 24), o saldo do Inter vem zerado e as duas faturas foram pagas antes de fechar. */
    private fun real(prefs: Map<String, SourcePref>) = FinanceCalculator.compute(
        SyncData(
            fetchedAt = "", windowStart = "2026-06-01",
            sources = listOf(
                Source("a", "i", "Nubank", "Conta", SourceKind.CHECKING, 10_000.0),
                Source("nu", "i", "Nubank", "platinum", SourceKind.CREDIT_CARD, 1_003.53),
                Source("in", "j", "Inter", "GOLD", SourceKind.CREDIT_CARD, 0.0),
            ),
            cards = listOf(
                CardInfo("nu", "Nubank", "platinum", billBalance = 1_003.53, dueDate = "2026-12-07"),
                CardInfo("in", "Inter", "GOLD", billBalance = 0.0, dueDate = "2027-01-01"),
            ),
            cardTxs = listOf(
                Tx("2026-11-10", 1_028.08, "Mercado", "nu"),
                Tx("2026-12-10", 1_724.0, "Mercado", "nu"),
                Tx("2026-11-10", 349.90, "Loja", "in", installmentNumber = 1, totalInstallments = 10),
                Tx("2026-12-10", 349.90, "Loja", "in", installmentNumber = 2, totalInstallments = 10),
            ),
            cardPayments = listOf(
                Tx("2026-12-07", 1_028.08, "Pagamento recebido", "nu"),
                Tx("2026-12-24", 1_700.0, "Pagamento recebido", "nu"),
                Tx("2026-11-22", 349.90, "Pagamento fatura", "in"),
                Tx("2026-12-22", 349.90, "Pagamento fatura", "in"),
            ),
            cdiAnnual = 10.0,
        ),
        LocalState(sourcePrefs = prefs), today,
    )

    @Test fun realCase_matchesTheBanks() {
        val d = real(mapOf("nu" to SourcePref(closingDay = 28), "in" to SourcePref(closingDay = 24)))
        assertEquals(3_802.73, d.cardCommitted, 0.01) // 1.003,53 + 8 × 349,90
        assertEquals(10_000 - 3_802.73, d.realNetWorth, 0.01)
        val bills = d.bills!!
        // As duas vencem em janeiro e estão pagas; em fevereiro só resta a parcela
        assertEquals(java.time.YearMonth.of(2027, 1), bills.current.dueMonth)
        assertEquals(1_724.0 + 349.90, bills.current.total, 0.01)
        assertEquals(BillStatus.PAID, bills.status(bills.current.dueMonth))
        assertEquals(349.90, bills.upcoming.first().total, 0.01)
        assertEquals(8, bills.upcoming.size)
        assertEquals(24.0, bills.byCard.first().due, 0.01)
    }

    @Test fun bankBalanceWins_evenWithoutClosingDay() {
        val d = real(emptyMap())
        assertEquals(1_003.53, d.bills!!.byCard.first { it.card.sourceId == "nu" }.debt, 0.01)
    }

    @Test fun installmentNotPostedYet_stillBelongsToTheClosedBill() {
        val inter = CardInfo("in", "Inter", "GOLD", dueDate = "2027-01-01")
        val b = CardBillsCalc.compute(
            SyncData(
                fetchedAt = "", windowStart = "2026-06-01", cards = listOf(inter),
                cardTxs = listOf(Tx("2026-11-10", 349.90, "Loja", "in", installmentNumber = 1, totalInstallments = 10)),
                cardPayments = listOf(Tx("2026-11-22", 349.90, "Pagamento", "in"), Tx("2026-12-22", 349.90, "Pagamento", "in")),
            ),
            today, mapOf("in" to 24),
        )!!
        assertEquals(2_799.20, b.debt, 0.01)
    }

    @Test fun payingMoreThanOneBillAhead_carriesTheRest() {
        // 2.300 pagos antes de fechar: quita a de dezembro (2.000) e a aberta (300)
        val d = dash(7_700.0, listOf(oldPayment, Tx("2026-12-10", 2_300.0, "Pagamento recebido", "c")))
        assertEquals(0.0, d.cardCommitted, 1e-6)
        assertEquals(7_700.0, d.realNetWorth, 1e-6)
    }

    @Test fun status_toPayThenPaid() {
        val dec = java.time.YearMonth.of(2026, 12)
        assertEquals(BillStatus.TO_PAY, dash(10_000.0).bills!!.status(dec))
        assertEquals(BillStatus.PAID, dash(8_000.0, listOf(oldPayment, paidOnCard)).bills!!.status(dec))
        assertEquals(BillStatus.CLOSED, dash(8_000.0, emptyList(), day = LocalDate.of(2026, 12, 28)).bills!!.status(dec))
    }

    @Test fun partialPayment_leavesTheRest() {
        val d = dash(9_500.0, listOf(oldPayment, paidOnCard.copy(amount = 500.0)))
        assertEquals(1_500.0, d.closed().remaining, 1e-6)
        assertEquals(7_700.0, d.realNetWorth, 1e-6)
    }

    @Test fun payingAhead_reducesTheOpenBill() {
        val d = dash(7_800.0, listOf(oldPayment, paidOnCard, paidOnCard.copy(amount = 200.0)))
        assertEquals(200.0, d.bills!!.byCard.single().prepaid, 1e-6)
        assertEquals(100.0, d.cardDue, 1e-6)
        assertEquals(7_700.0, d.realNetWorth, 1e-6)
    }

    @Test fun payingBeforeClosing_countsForTheBillThatCloses() {
        val early = Tx("2026-12-10", 2_000.0, "Pagamento recebido", "c")
        val d = dash(8_000.0, listOf(oldPayment, early))
        assertTrue(d.closed().settled)
        assertEquals(LocalDate.of(2026, 12, 10), d.closed().paidOn)
        assertEquals(0.0, d.closed().remaining, 1e-6)
        assertEquals(7_700.0, d.realNetWorth, 1e-6)
    }

    @Test fun withoutPaymentInfo_assumesPaidAfterDueDate() {
        assertEquals(2_300.0, dash(10_000.0, emptyList()).cardCommitted, 1e-6)
        val later = dash(8_000.0, emptyList(), day = LocalDate.of(2026, 12, 28))
        assertEquals(300.0, later.cardCommitted, 1e-6)
        assertFalse(later.closed().settled) // não afirma que foi paga
    }
}
