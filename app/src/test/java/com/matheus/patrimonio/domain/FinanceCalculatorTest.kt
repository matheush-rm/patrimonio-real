package com.matheus.patrimonio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.pow

class FinanceCalculatorTest {

    @Test fun monthlyFromAnnual_isGeometric() {
        val m = FinanceCalculator.monthlyFromAnnual(12.0)
        assertEquals(1.12, (1 + m).pow(12), 1e-9)
    }

    @Test fun monthsToGoal_onlyYield() {
        // 10k a 1% a.m. dobra em ~69,66 meses
        val n = FinanceCalculator.monthsToGoal(10_000.0, 20_000.0, 0.01, 0.0)!!
        assertEquals(69.66, n, 0.01)
    }

    @Test fun monthsToGoal_withContributionNoYield() {
        assertEquals(10.0, FinanceCalculator.monthsToGoal(0.0, 10_000.0, 0.0, 1_000.0)!!, 1e-9)
    }

    @Test fun monthsToGoal_unreachable() {
        assertNull(FinanceCalculator.monthsToGoal(1_000.0, 10_000.0, 0.0, -100.0))
        assertNull(FinanceCalculator.monthsToGoal(1_000.0, 10_000.0, 0.01, -500.0))
    }

    @Test fun monthsToGoal_reached() {
        assertEquals(0.0, FinanceCalculator.monthsToGoal(5.0, 1.0, 0.01, 0.0)!!, 0.0)
    }

    @Test fun projection_blendsCurrentPaceAndHistory() {
        // dia 10 de 30, gastou 1000 (100/dia); média histórica 6000 (200/dia); peso atual = 1/3
        val p = FinanceCalculator.projectMonthSpend(1_000.0, 10, 30, 6_000.0)
        val pace = (1.0 / 3) * 100 + (2.0 / 3) * 200
        assertEquals(1_000 + 20 * pace, p, 1e-6)
    }

    @Test fun projection_lastDayEqualsSpent() {
        assertEquals(500.0, FinanceCalculator.projectMonthSpend(500.0, 31, 31, 9_999.0), 0.0)
    }

    @Test fun compute_realNetWorthAndSpend() {
        val today = LocalDate.of(2026, 12, 15)
        val sync = SyncData(
            fetchedAt = "2026-12-15T12:00:00Z",
            windowStart = "2026-06-01",
            sources = listOf(
                Source("nu-acc", "nu", "Nubank", "Conta", SourceKind.CHECKING, 1_000.0),
                Source("nu-cx", "nu", "Nubank", "Caixinha", SourceKind.INVESTMENT, 50_000.0, rate = RateInfo(cdiPercent = 100.0)),
                Source("nu-cc", "nu", "Nubank", "Cartão", SourceKind.CREDIT_CARD, 3_000.0),
            ),
            cards = listOf(CardInfo("nu-cc", "Nubank", "Cartão", creditLimit = 20_000.0, available = 15_000.0, billBalance = 3_000.0)),
            cardTxs = listOf(
                Tx("2026-12-02", 1_200.0),
                Tx("2026-12-10", 300.0),
                Tx("2026-12-11", -100.0),
                Tx("2026-11-05", 4_000.0),
                Tx("2026-10-05", 5_000.0),
            ),
            cdiAnnual = 12.0,
        )
        val d = FinanceCalculator.compute(sync, LocalState(), today)
        assertEquals(51_000.0, d.reserve, 1e-6)
        // limite − disponível (5 mil) não conta; vale o saldo do cartão no banco
        assertEquals(3_000.0, d.cardCommitted, 1e-6)
        assertEquals(48_000.0, d.realNetWorth, 1e-6)
        assertEquals(1_400.0, d.spentThisMonth, 1e-6)
        assertNotNull(d.avgMonthlySpend)
        assertEquals(4_500.0, d.avgMonthlySpend!!, 1e-6)
        assertTrue(d.projectedMonthSpend > d.spentThisMonth)
        // caixinha 100% CDI rende; conta corrente não (sem override)
        assertEquals(50_000.0 * FinanceCalculator.monthlyFromAnnual(12.0), d.monthYieldEstimate, 1e-6)
    }

    @Test fun compute_respectsExclusionFromReserve() {
        val sync = SyncData(
            fetchedAt = "x", windowStart = "2026-06-01",
            sources = listOf(
                Source("a", "i", "Inter", "Conta", SourceKind.CHECKING, 2_000.0),
                Source("b", "i", "Inter", "Porquinho", SourceKind.INVESTMENT, 8_000.0),
            ),
            cdiAnnual = 10.0,
        )
        val st = LocalState(sourcePrefs = mapOf("a" to SourcePref(includeInReserve = false)))
        val d = FinanceCalculator.compute(sync, st, LocalDate.of(2026, 12, 1))
        assertEquals(8_000.0, d.reserve, 1e-6)
        assertEquals(2_000.0, d.otherCash, 1e-6)
        assertEquals(10_000.0, d.realNetWorth, 1e-6)
    }

    @Test fun compute_committedIgnoresReducedLimit() {
        // Limite do banco 20 mil, reduzido no app para 5 mil: disponível 3 mil, mas só 2 mil estão de fato usados
        val sync = SyncData(
            fetchedAt = "x", windowStart = "2026-06-01",
            sources = listOf(Source("cx", "nu", "Nubank", "Caixinha", SourceKind.INVESTMENT, 10_000.0)),
            cards = listOf(CardInfo("cc", "Nubank", "Cartão", creditLimit = 20_000.0, available = 3_000.0, billBalance = 1_400.0)),
            cardTxs = listOf(
                Tx("2026-12-02", 800.0, "Mercado", "cc"),
                Tx("2026-12-05", 600.0, "Loja", "cc", installmentNumber = 1, totalInstallments = 2),
            ),
            cdiAnnual = 10.0,
        )
        val d = FinanceCalculator.compute(sync, LocalState(), LocalDate.of(2026, 12, 15))
        assertEquals(1_400.0, d.cardBill, 1e-6)
        assertEquals(2_000.0, d.cardCommitted, 1e-6) // fatura + 1 parcela futura, não 17 mil
        assertEquals(600.0, d.futureInstallments, 1e-6)
        assertEquals(8_000.0, d.realNetWorth, 1e-6)
    }

    @Test fun goals_useSameContributionAsSixMonthProjection() {
        // Sem meses fechados da reserva, a projeção usa salário − gastos; a meta tem que usar o mesmo aporte
        val sync = SyncData(
            fetchedAt = "x", windowStart = "2026-12-01",
            sources = listOf(Source("cx", "nu", "Nubank", "Caixinha", SourceKind.INVESTMENT, 10_000.0, rate = RateInfo(cdiPercent = 100.0))),
            cdiAnnual = 12.0,
        )
        val base = LocalState(salary = 5_000.0, salaryDay = 5)
        val first = FinanceCalculator.compute(sync, base, LocalDate.of(2026, 12, 15))
        val p = first.projection
        assertEquals(ContributionSource.SALARY, p.source)
        assertEquals(p.monthlyContribution, first.netMonthlyContribution, 1e-9)

        // Meta igual ao valor da projeção daqui a 3 meses: a meta tem que dar 3 meses
        val target = p.points[3].value
        val d = FinanceCalculator.compute(sync, base.copy(goals = listOf(Goal("g", "Viagem", target))), LocalDate.of(2026, 12, 15))
        val g = d.goals.single()
        assertEquals(3.0, g.months!!, 1e-6)
        assertEquals(p.points[3].month, g.eta)
    }

    @Test fun reserveContribution_prefersAverageOfRealContributions() {
        val growth = FinanceCalculator.reserveContribution(5_000.0, null, 2_000.0, null, 800.0, 300.0)
        assertEquals(ContributionSource.RESERVE_GROWTH, growth.source)
        assertEquals(300.0, growth.monthly, 1e-9)
        assertEquals(ContributionSource.SALARY, FinanceCalculator.reserveContribution(5_000.0, null, 2_000.0, null, 800.0, null).source)
        assertEquals(ContributionSource.HISTORY, FinanceCalculator.reserveContribution(null, null, null, null, 800.0, null).source)
        assertEquals(ContributionSource.NONE, FinanceCalculator.reserveContribution(null, null, null, null, null, null).source)
    }

    @Test fun compute_contributionIsAverageGrowthMinusYield_evenWithSalary() {
        // Reserva fechou set 7 mil, out 8 mil, nov 9,5 mil (fotos do aparelho); conta não rende
        val sync = SyncData(
            fetchedAt = "x", windowStart = "2026-09-01",
            sources = listOf(Source("a", "i", "Inter", "Conta", SourceKind.CHECKING, 10_000.0)),
            cdiAnnual = 12.0,
        )
        val st = LocalState(
            salary = 5_000.0, salaryDay = 5,
            snapshots = listOf(
                Snapshot("2026-09-30", 7_000.0, 0.0),
                Snapshot("2026-10-31", 8_000.0, 0.0),
                Snapshot("2026-11-30", 9_500.0, 0.0),
            ),
        )
        val d = FinanceCalculator.compute(sync, st, LocalDate.of(2026, 12, 15))
        assertEquals(ContributionSource.RESERVE_GROWTH, d.projection.source)
        assertEquals(1_250.0, d.projection.monthlyContribution, 1e-6)
        assertEquals(1_250.0, d.netMonthlyContribution, 1e-6)
    }
}
