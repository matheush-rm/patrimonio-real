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
        assertTrue(i.recurring.any { it.name == "Netflix" && it.months == 4 })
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

class RecurringTest {
    private val today = LocalDate.of(2026, 12, 19)
    private val list = InsightsCalc.compute(
        SyncData(
            fetchedAt = "2026-12-19T12:00:00Z",
            windowStart = "2026-06-01",
            cardTxs = listOf(
                Tx("2026-06-13", 21.52, "Anthropic* Claude Sub", category = "Digital services"),
                Tx("2026-11-11", 15.22, "Anthropic* Claude Sub", category = "Digital services"),
                Tx("2026-12-11", 19.25, "Anthropic* Claude Sub", category = "Digital services"),
                Tx("2026-08-06", 19.50, "Openai *chatgpt Subscr", category = "Digital services"),
                Tx("2026-09-06", 19.51, "Openai *chatgpt Subscr", category = "Digital services"),
                Tx("2026-09-14", 88.52, "Openai *chatgpt Subscr", category = "Digital services"),
                Tx("2026-10-17", 19.66, "Openai *chatgpt Subscr", category = "Digital services"),
                Tx("2026-09-10", 12.90, "Ebn*spotify", category = "Music streaming"),
                Tx("2026-10-10", 12.90, "Spotify P47d9", category = "Music streaming"),
                Tx("2026-11-10", 12.90, "Spotify P490c", category = "Music streaming"),
                Tx("2026-12-12", 12.90, "Spotify P4a7a", category = "Music streaming"),
                Tx("2026-10-17", 40.0, "Encontros Gastronomico Contagem Bra", category = "Gaming"),
            ) + (9..12).flatMap { m ->
                val mm = m.toString().padStart(2, '0')
                listOf(
                    Tx("2026-$mm-02", 35.90, "Claro Pgto Fatu Mensal", category = "Telecommunications"),
                    Tx("2026-$mm-03", 56.91, "Amazon Br", category = "Bookstore", installmentNumber = m - 2, totalInstallments = 10),
                    Tx("2026-$mm-04", 120.0, "Aalin Parcela ${m - 8}/6", category = "Wellness"),
                    Tx("2026-$mm-05", 3.66, "IOF de compra internacional"),
                    Tx("2026-$mm-06", 80.0, "Escola de Ingles", category = "Education"),
                )
            },
        ),
        today,
    ).recurring
    private fun find(name: String) = list.first { it.name == name }

    @Test fun keepsOnlySubscriptionsAndMonthlyBills() {
        assertTrue(list.map { it.name }.toSet() == setOf("Claude", "ChatGPT / Codex", "Spotify", "Claro", "Escola De Ingles"))
    }

    @Test fun toleratesPriceChangesAndVaryingDescriptions() {
        assertTrue(find("Claude").let { it.months == 3 && it.monthly == 19.25 && it.active })
        assertTrue(find("Spotify").months == 4)
    }

    @Test fun flagsSubscriptionWithoutRecentCharge() {
        assertTrue(find("ChatGPT / Codex").let { !it.active && it.monthly == 19.66 && it.lastCharge == LocalDate.of(2026, 10, 17) })
        assertTrue(list.last().name == "ChatGPT / Codex")
    }
}

class CancelledSubscriptionTest {
    private val today = LocalDate.of(2026, 12, 19)
    private val old = (9..11).flatMap { m ->
        val mm = m.toString().padStart(2, '0')
        listOf(
            Tx("2026-$mm-20", 12.90, "Spotify P$mm", category = "Music streaming"),
            Tx("2026-$mm-21", 80.0, "Escola de Ingles", category = "Education"),
        )
    }
    private fun compute(txs: List<Tx>, cancelled: Map<String, String> = emptyMap()) =
        InsightsCalc.compute(SyncData(fetchedAt = "2026-12-19T12:00:00Z", windowStart = "2026-06-01", cardTxs = txs), today, cancelled)

    /** Marca tudo como cancelado, como o app faz: chave + última cobrança conhecida. */
    private val marks = compute(old).recurring.associate { it.key to it.lastCharge.toString() }

    @Test fun cancelledLeavesTheListAndTotal() {
        assertTrue(marks.size == 2)
        val i = compute(old, marks)
        assertTrue(i.recurring.isEmpty())
        assertTrue(i.cancelled.map { it.name }.toSet() == setOf("Spotify", "Escola De Ingles"))
    }

    @Test fun newChargeBringsItBack() {
        val i = compute(old + Tx("2026-12-18", 14.90, "Dm *spotify", category = "Music streaming"), marks)
        assertTrue(i.recurring.map { it.name } == listOf("Spotify"))
        assertTrue(i.cancelled.map { it.name } == listOf("Escola De Ingles"))
    }

    @Test fun comesBackWithSingleChargeAndNewPrice() {
        val raised = compute(old + Tx("2026-12-18", 200.0, "Escola de Ingles", category = "Education"), marks)
        assertTrue(raised.recurring.any { it.name == "Escola De Ingles" })
        val alone = compute(listOf(Tx("2026-12-18", 200.0, "Escola de Ingles", category = "Education")), marks)
        assertTrue(alone.recurring.any { it.name == "Escola De Ingles" })
    }
}
