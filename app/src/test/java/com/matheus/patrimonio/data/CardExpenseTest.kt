package com.matheus.patrimonio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardExpenseTest {
    private fun tx(amount: Double, desc: String, type: String? = null, op: String? = null) =
        PTransaction("x", description = desc, amount = amount, date = "2026-12-10", type = type, operationType = op)

    @Test fun purchaseIsPositive_regardlessOfType() {
        assertEquals(120.0, SyncService.cardExpense(tx(120.0, "Mercado", type = "CREDIT"), "c")!!.amount, 1e-9)
        assertEquals(120.0, SyncService.cardExpense(tx(120.0, "Mercado", type = "DEBIT"), "c")!!.amount, 1e-9)
    }

    @Test fun billPaymentIsNeverSpend() {
        assertNull(SyncService.cardExpense(tx(-2_200.0, "Pagamento recebido"), "c"))
        assertNull(SyncService.cardExpense(tx(2_200.0, "Pagamento de fatura", type = "DEBIT"), "c"))
        assertNull(SyncService.cardExpense(tx(-2_200.0, "Qualquer", op = "PAGAMENTO_FATURA"), "c"))
    }

    @Test fun billPaymentIsKeptApart() {
        assertEquals(2_200.0, SyncService.cardPayment(tx(-2_200.0, "Pagamento recebido"), "c")!!.amount, 1e-9)
        assertEquals(2_200.0, SyncService.cardPayment(tx(2_200.0, "Pagamento de fatura"), "c")!!.amount, 1e-9)
        assertNull(SyncService.cardPayment(tx(120.0, "Mercado"), "c"))
        assertNull(SyncService.cardPayment(tx(-50.0, "Estorno loja"), "c"))
    }

    @Test fun foreignPurchaseUsesAccountCurrency() {
        val usd = tx(19.25, "Anthropic* Claude Sub").copy(amountInAccountCurrency = 104.5)
        assertEquals(104.5, SyncService.cardExpense(usd, "c")!!.amount, 1e-9)
    }

    @Test fun refundIsNegative() {
        assertEquals(-50.0, SyncService.cardExpense(tx(-50.0, "Estorno loja", op = "ESTORNO"), "c")!!.amount, 1e-9)
    }

    @Test fun latestBillClose_takesNewestBill_keepingTheUtcDay() {
        val bills = listOf(
            PBill("a", dueDate = "2026-12-01T00:00:00.000Z", billClosingDate = "2026-11-23T00:00:00.000Z"),
            PBill("b", dueDate = "2027-01-01T00:00:00.000Z", billClosingDate = "2026-12-23T00:00:00.000Z"),
            PBill("c", dueDate = "2027-02-01T00:00:00.000Z"),
        )
        assertEquals(java.time.LocalDate.of(2026, 12, 23), SyncService.latestBillClose(bills))
        assertNull(SyncService.latestBillClose(emptyList()))
    }
}
