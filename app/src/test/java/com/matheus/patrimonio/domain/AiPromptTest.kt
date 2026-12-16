package com.matheus.patrimonio.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AiPromptTest {
    private val today = LocalDate.of(2026, 12, 15)
    private val sync = SyncData(
        fetchedAt = "2026-12-15T12:00:00Z",
        windowStart = "2026-06-01",
        sources = listOf(
            Source("nu-acc-secret-id", "item-secret", "Nubank", "Conta", SourceKind.CHECKING, 1_000.0),
            Source("nu-cx", "item-secret", "Nubank", "Caixinha", SourceKind.INVESTMENT, 50_000.0, rate = RateInfo(cdiPercent = 100.0)),
        ),
        cardTxs = listOf(Tx("2026-12-02", 1_234.56), Tx("2026-11-05", 4_000.0)),
        cdiAnnual = 12.0,
    )
    private val state = LocalState(goals = listOf(Goal("g1", "Viagem", 80_000.0)))
    private val d = FinanceCalculator.compute(sync, state, today)

    @Test fun includesNumbersGoalsAndQuestion() {
        val t = AiPrompt.build(d, "Estou gastando muito?")
        assertTrue(t.contains("Patrimônio real"))
        assertTrue(t.contains("51.000,00"))
        assertTrue(t.contains("Viagem"))
        assertTrue(t.trimEnd().endsWith("Estou gastando muito?"))
    }

    @Test fun neverLeaksIds() {
        val t = AiPrompt.build(d, "")
        assertFalse(t.contains("secret"))
        assertTrue(t.contains("análise geral"))
    }

    @Test fun masksValuesWithoutCrashing() {
        val t = AiPrompt.maskValues(AiPrompt.build(d, "x"))
        assertFalse(t.contains("51.000,00"))
        assertTrue(t.contains("R$ ••••"))
    }

    @Test fun roundsToHundreds() {
        val t = AiPrompt.build(d, "x", round = true)
        assertTrue(t.contains("1.200") && !t.contains("1.234,56"))
    }
}

class InsightsTest {
    private val today = LocalDate.of(2026, 12, 15)
    private val sync = SyncData(
        fetchedAt = "2026-12-15T12:00:00Z",
        windowStart = "2026-09-01",
        sources = listOf(Source("acc", "it", "Nubank", "Conta", SourceKind.CHECKING, 1_000.0)),
        cardTxs = listOf(
            Tx("2026-09-03", 39.90, "Netflix.com", category = "Video streaming"),
            Tx("2026-10-03", 39.90, "Netflix.com", category = "Video streaming"),
            Tx("2026-11-03", 39.90, "Netflix.com", category = "Video streaming"),
            Tx("2026-12-03", 39.90, "Netflix.com", category = "Video streaming"),
            Tx("2026-12-05", 300.0, "IFD*Restaurante Bom", category = "Food delivery"),
            Tx("2026-11-05", 100.0, "IFD*Restaurante Bom", category = "Food delivery"),
            Tx("2026-12-06", 1_000.0, "Loja X Parcela 1/3", category = "Electronics"),
        ),
        flows = listOf(Flow("acc", "2026-12-10", -200.0, "Pix enviado · Transfer - PIX", "Transfer - PIX")),
    )
    private val i = InsightsCalc.compute(sync, today)

    @Test fun groupsByCategoryInPortuguese() {
        val delivery = i.cardByCategory.first { it.name == "Delivery" }
        assertTrue(delivery.thisMonth == 300.0)
        assertTrue(i.accountByCategory.any { it.name == "Pix enviados" && it.thisMonth == 200.0 })
    }

    @Test fun findsRecurringAndCleansNames() {
        assertTrue(i.recurring.any { it.name == "Netflix.com" && it.months == 4 })
        assertTrue(i.biggestPurchases.first().name == "Loja X")
        assertTrue(i.topMerchants.any { it.first == "Restaurante Bom" })
    }

    @Test fun financePromptHasBreakdownWithoutNames() {
        val d = FinanceCalculator.compute(sync, LocalState(), today)
        val view = Ledger.build(sync, LocalState(), today)
        val s = Ledger.summary(view, java.time.YearMonth.from(today))
        val t = AiPrompt.buildFinance(view, s, "x", d = d, ins = i)
        assertTrue(t.contains("orçamento doméstico"))
        assertTrue(t.contains("Para onde vai"))
        assertTrue(t.contains("Assinaturas e streaming"))
        assertTrue(t.contains("Delivery"))
        assertTrue(t.contains("recorrentes"))
        assertTrue(t.contains("Pix e transferências"))
        // Pix vai só como categoria, nunca o texto do extrato da conta
        assertFalse(t.contains("Pix enviado"))
        assertTrue(t.trimEnd().endsWith("x"))
    }

    @Test fun patrimonioPromptIsSpecialist() {
        val d = FinanceCalculator.compute(sync, LocalState(), today)
        val t = AiPrompt.build(d, "x")
        assertTrue(t.contains("planejador financeiro"))
        assertFalse(t.contains("Para onde vai"))
    }
}
