package com.matheus.patrimonio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InvestmentFlowTest {
    private fun f(t: PInvTx) = SyncService.investmentFlow(t, "c")

    @Test fun buyAndSell() {
        assertEquals(500.0, f(PInvTx(type = "BUY", amount = 500.0, date = "2026-11-10"))!!.amount, 1e-9)
        assertEquals(-200.0, f(PInvTx(type = "SELL", amount = 200.0, date = "2026-11-10"))!!.amount, 1e-9)
    }

    @Test fun zeroNetAmount_fallsBackToAmount() {
        assertEquals(300.0, f(PInvTx(type = "TRANSFER", movementType = "CREDIT", netAmount = 0.0, amount = 300.0, date = "2026-11-10"))!!.amount, 1e-9)
    }

    @Test fun transferWithoutMovementType_usesSignOrDescription() {
        assertEquals(-150.0, f(PInvTx(type = "TRANSFER", amount = -150.0, date = "2026-11-10"))!!.amount, 1e-9)
        assertEquals(-150.0, f(PInvTx(type = "TRANSFER", amount = 150.0, description = "Resgate", date = "2026-11-10"))!!.amount, 1e-9)
        assertEquals(150.0, f(PInvTx(type = "TRANSFER", amount = 150.0, description = "Dinheiro guardado", date = "2026-11-10"))!!.amount, 1e-9)
        assertNull(f(PInvTx(type = "TRANSFER", amount = 150.0, date = "2026-11-10")))
    }

    @Test fun tradeDateWhenDateMissing() {
        assertEquals("2026-10-05", f(PInvTx(type = "BUY", amount = 10.0, tradeDate = "2026-10-05"))!!.date)
    }
}
