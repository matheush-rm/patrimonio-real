package com.matheus.patrimonio.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SourceGroupsTest {
    private val cdi = 13.65

    private fun inv(id: String, bal: Double, pctCdi: Double) = SourceView(
        source = Source(id, "n", "Nubank", "CDB - NU FINANCEIRA", SourceKind.INVESTMENT, bal),
        inReserve = true,
        monthlyRate = FinanceCalculator.monthlyFromAnnual(cdi * pctCdi / 100),
        monthYield = 0.0,
    )

    @Test fun cdiPercent_roundsToFive() {
        assertEquals(100, SourceGroups.cdiPercentOf(FinanceCalculator.monthlyFromAnnual(cdi), cdi))
        assertEquals(115, SourceGroups.cdiPercentOf(FinanceCalculator.monthlyFromAnnual(cdi * 1.15), cdi))
        // 1,22% a.m. com CDI 13,65% ≈ 115%
        assertEquals(115, SourceGroups.cdiPercentOf(0.0122, cdi))
    }

    @Test fun groups_caixinhasAndTurbo() {
        val acc = SourceView(Source("a", "n", "Nubank", "Conta", SourceKind.CHECKING, 34.0), true, 0.0, 0.0)
        val list = listOf(acc, inv("1", 500.0, 100.0), inv("2", 1500.0, 100.0), inv("3", 300.0, 115.0), inv("4", 50.0, 115.0))
        val g = SourceGroups.group(list, cdi)
        assertEquals(3, g.size)
        val caixinhas = g.first { it.cdiPercent == 100 }
        val turbo = g.first { it.cdiPercent == 115 }
        assertEquals("Caixinhas · 100% do CDI", caixinhas.title)
        assertEquals(2000.0, caixinhas.total, 1e-9)
        assertEquals("Caixinha Turbo · 115% do CDI", turbo.title)
        assertEquals(350.0, turbo.total, 1e-9)
    }
}
