package com.matheus.patrimonio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CardBillsTest {
    private val today = LocalDate.of(2026, 12, 17)

    // Fecha dia 3, vence dia 10: a fatura aberta em 17/12 fecha 03/01 e vence 10/01
    private val card = CardInfo("c", "Nubank", "Nubank", creditLimit = 10_000.0, available = 7_000.0, billBalance = 1_000.0, closeDate = "2026-12-03", dueDate = "2026-12-10")

    private fun sync(vararg txs: Tx, cards: List<CardInfo> = listOf(card)) =
        SyncData(fetchedAt = "", windowStart = "2026-06-01", cards = cards, cardTxs = txs.toList())

    @Test fun closeMonth_purchaseOnCloseDayGoesToNextBill() {
        assertEquals(YearMonth.of(2026, 12), CardBillsCalc.closeMonthOf(LocalDate.of(2026, 12, 2), 3))
        assertEquals(YearMonth.of(2027, 1), CardBillsCalc.closeMonthOf(LocalDate.of(2026, 12, 3), 3))
        assertEquals(YearMonth.of(2026, 12), CardBillsCalc.closeMonthOf(LocalDate.of(2026, 12, 31), null))
    }

    @Test fun noCards_noBills() {
        assertNull(CardBillsCalc.compute(sync(cards = emptyList()), today))
    }

    @Test fun currentBill_sumsItsPurchases_andSplitsByCategory() {
        val b = CardBillsCalc.compute(
            sync(
                Tx("2026-12-01", 500.0, "Compra antiga", "c", "Groceries"), // fatura anterior
                Tx("2026-12-05", 400.0, "Supermercado", "c", "Groceries"),
                Tx("2026-12-10", 300.0, "Uber", "c", "Taxi and ride-hailing"),
                Tx("2026-12-12", -50.0, "Estorno Uber", "c", "Taxi and ride-hailing"),
            ),
            today,
        )!!
        assertEquals(YearMonth.of(2027, 1), b.current.dueMonth)
        // O saldo do cartão (1.000) é ignorado: a fatura é a soma das compras dela
        assertEquals(650.0, b.current.total, 1e-9)
        assertEquals(listOf(Category.GROCERIES to 400.0, Category.TRANSPORT to 250.0), b.current.parts.map { it.category to it.amount })
        assertEquals(0.0, b.current.adjustments, 1e-9)
        assertEquals(LocalDate.of(2027, 1, 10), b.byCard.single().dueDate)
    }

    @Test fun installments_projectIntoNextBills_withoutDoubleCounting() {
        // Parcela 2/4 lançada nesta fatura; 3 e 4 vão para fev e mar
        val b = CardBillsCalc.compute(
            sync(
                Tx("2026-11-10", 100.0, "Loja X Parcela 1/4", "c", "Electronics"),
                Tx("2026-12-10", 100.0, "Loja X Parcela 2/4", "c", "Electronics"),
            ),
            today,
        )!!
        assertEquals(100.0, b.current.parts.single().amount, 1e-9)
        assertEquals(listOf(YearMonth.of(2027, 2), YearMonth.of(2027, 3)), b.upcoming.map { it.dueMonth })
        assertEquals(listOf(100.0, 100.0), b.upcoming.map { it.total })
        assertEquals(Category.ELECTRONICS, b.upcoming.first().parts.single().category)
        // Total = aberta + próximas
        assertEquals(300.0, b.all.total, 1e-9)
        assertEquals(3, b.months.size)
    }

    @Test fun installments_bankRepeatingPurchaseDate_stillSpreadAcrossBills() {
        // Banco que repete a data da compra em todas as parcelas (via metadados)
        val b = CardBillsCalc.compute(
            sync(
                Tx("2026-11-20", 50.0, "Curso", "c", "Education", installmentNumber = 1, totalInstallments = 3),
                Tx("2026-11-20", 50.0, "Curso", "c", "Education", installmentNumber = 2, totalInstallments = 3),
            ),
            today,
        )!!
        // 1/3 na fatura que fechou em 03/12, 2/3 na atual, 3/3 na seguinte
        assertEquals(50.0, b.current.parts.single().amount, 1e-9)
        assertEquals(listOf(50.0), b.upcoming.map { it.total })
    }

    @Test fun installmentNotYetPosted_entersCurrentBill() {
        // Só a 1/3 aparece (fatura anterior): a 2/3 é da fatura atual e a 3/3 da próxima
        val b = CardBillsCalc.compute(sync(Tx("2026-11-20", 80.0, "Tenis Parcela 1/3", "c", "Clothing")), today)!!
        assertEquals(80.0, b.current.parts.single().amount, 1e-9)
        assertEquals(listOf(80.0), b.upcoming.map { it.total })
    }

    @Test fun billParts_keepTheirTransactions() {
        val old = Tx("2026-12-01", 500.0, "Compra antiga", "c", "Groceries")
        val market = Tx("2026-12-05", 400.0, "Supermercado", "c", "Groceries")
        val uber = Tx("2026-12-10", 300.0, "Uber", "c", "Taxi and ride-hailing")
        val refund = Tx("2026-12-12", -50.0, "Estorno Uber", "c", "Taxi and ride-hailing")
        val b = CardBillsCalc.compute(sync(old, market, uber, refund), today)!!
        // Só as compras desta fatura, com o estorno junto da categoria que ele abate
        assertEquals(listOf(market), b.current.parts.first { it.category == Category.GROCERIES }.txs)
        assertEquals(listOf(uber, refund), b.current.parts.first { it.category == Category.TRANSPORT }.txs)
        // O mesmo vale para o gasto do mês (data da compra)
        val spend = CardBillsCalc.spendByCategory(listOf(old, market, uber, refund), YearMonth.of(2026, 12))
        assertEquals(listOf(old, market), spend.parts.first { it.category == Category.GROCERIES }.txs)
    }

    @Test fun futureInstallments_pointToTheLastPostedInstallment() {
        val p1 = Tx("2026-11-10", 100.0, "Loja X Parcela 1/4", "c", "Electronics")
        val p2 = Tx("2026-12-10", 100.0, "Loja X Parcela 2/4", "c", "Electronics")
        val b = CardBillsCalc.compute(sync(p1, p2), today)!!
        assertEquals(listOf(p2), b.upcoming.first().parts.single().txs)
        assertEquals(listOf(p2), b.all.parts.single().txs)
    }

    @Test fun zeroBankBalance_usesLimitUsed_whenEstimateCountsAPaidInstallment() {
        // Inter: saldo 0, sem dia de fechamento; 10x de 349,90, 2 pagas; limite usado = 8 parcelas
        val inter = CardInfo("i", "Inter", "GOLD", creditLimit = 3_190.83, available = 391.63, billBalance = 0.0, dueDate = "2027-01-01")
        val b = CardBillsCalc.compute(
            SyncData(
                fetchedAt = "", windowStart = "2026-06-01", cards = listOf(inter),
                cardTxs = listOf(
                    Tx("2026-11-06", 349.9, "cp parc shopping", "i", "Shopping", installmentNumber = 1, totalInstallments = 10),
                    Tx("2026-12-02", 349.9, "cp parc shopping", "i", "Shopping", installmentNumber = 2, totalInstallments = 10),
                ),
            ),
            LocalDate.of(2026, 12, 27),
        )!!
        assertEquals(2_799.2, b.debt, 0.01)
    }
}
