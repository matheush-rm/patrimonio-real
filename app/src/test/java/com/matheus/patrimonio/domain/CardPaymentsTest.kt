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

    @Test fun bankStillShowingThePaidBill_isIgnored() {
        assertEquals(7_700.0, dash(8_000.0, listOf(oldPayment, paidOnCard), bank = 2_000.0).realNetWorth, 1e-6)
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
