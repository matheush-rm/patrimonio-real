package com.matheus.patrimonio.ui

import com.matheus.patrimonio.domain.Category
import com.matheus.patrimonio.domain.CategoryType
import com.matheus.patrimonio.domain.Entry
import com.matheus.patrimonio.domain.EntryOrigin

/**
 * Filtros prontos do extrato, usados quando o Patrimônio abre Finanças a partir de uma linha
 * do "Quanto vou guardar" (salário, extras, cartões, conta). Sempre no mês atual.
 */
enum class StatementPreset(val label: String, val income: Boolean) {
    INCOME("Entradas", true),
    SALARY("Salário", true),
    EXTRAS("Entradas extras", true),
    CARD("Cartões", false),
    ACCOUNT("Conta (Pix, boletos)", false);

    fun matches(e: Entry): Boolean = when (this) {
        INCOME -> e.category.type == CategoryType.INCOME && e.category != Category.YIELD
        SALARY -> e.category == Category.SALARY
        EXTRAS -> e.category.type == CategoryType.INCOME && e.category != Category.SALARY && e.category != Category.YIELD
        CARD -> e.origin == EntryOrigin.CARD && e.category.type == CategoryType.EXPENSE
        ACCOUNT -> e.origin == EntryOrigin.ACCOUNT && e.category.type == CategoryType.EXPENSE
    }
}
