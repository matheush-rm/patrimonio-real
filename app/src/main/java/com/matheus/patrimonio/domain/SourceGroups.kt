package com.matheus.patrimonio.domain

import kotlin.math.pow
import kotlin.math.roundToInt

data class SourceGroup(
    val key: String,
    val institution: String,
    val title: String,
    val members: List<SourceView>,
    /** % do CDI aproximado do grupo (null para contas/cartões). */
    val cdiPercent: Int?,
) {
    val total: Double get() = members.sumOf { it.source.balance }
    val inReserveCount: Int get() = members.count { it.inReserve }
    val yieldMonth: Double get() = members.sumOf { it.monthYield }
}

object SourceGroups {

    /** Converte taxa mensal (fração) em % do CDI, arredondada de 5 em 5. */
    fun cdiPercentOf(monthlyRate: Double, cdiAnnual: Double): Int? {
        if (monthlyRate <= 0 || cdiAnnual <= 0) return null
        val annual = ((1 + monthlyRate).pow(12) - 1) * 100
        val pct = annual / cdiAnnual * 100
        return ((pct / 5).roundToInt() * 5)
    }

    private fun investmentTitle(institution: String, pct: Int?, count: Int): String {
        val isNu = institution.contains("nu", ignoreCase = true)
        val isInter = institution.contains("inter", ignoreCase = true)
        val base = when {
            isNu && pct != null && pct > 100 -> "Caixinha Turbo"
            isNu -> if (count > 1) "Caixinhas" else "Caixinha"
            isInter -> if (count > 1) "Porquinhos" else "Porquinho"
            else -> "Investimentos"
        }
        return if (pct != null) "$base · $pct% do CDI" else base
    }

    /**
     * Agrupa por instituição: contas e cartões ficam separados; investimentos
     * com a mesma taxa (≈ % do CDI) viram um grupo só, ordenados por total.
     */
    fun group(sources: List<SourceView>, cdiAnnual: Double): List<SourceGroup> {
        val out = mutableListOf<SourceGroup>()
        sources.groupBy { it.source.institution }.forEach { (inst, list) ->
            list.filter { it.source.kind != SourceKind.INVESTMENT }.forEach { v ->
                out += SourceGroup("acc:${v.source.id}", inst, v.source.name, listOf(v), null)
            }
            list.filter { it.source.kind == SourceKind.INVESTMENT }
                .groupBy { cdiPercentOf(it.monthlyRate, cdiAnnual) }
                .map { (pct, members) ->
                    SourceGroup(
                        key = "inv:$inst:$pct",
                        institution = inst,
                        title = investmentTitle(inst, pct, members.size),
                        members = members.sortedByDescending { it.source.balance },
                        cdiPercent = pct,
                    )
                }
                .sortedByDescending { it.total }
                .forEach { out += it }
        }
        return out
    }
}
