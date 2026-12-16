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

    @Test fun roundsToHundreds() {
        val t = AiPrompt.build(d, "x", round = true)
        assertTrue(t.contains("1.200") && !t.contains("1.234,56"))
    }
}
