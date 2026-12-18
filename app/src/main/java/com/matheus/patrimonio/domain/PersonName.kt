package com.matheus.patrimonio.domain

/**
 * Nome do titular como vem do banco (muitas vezes em maiúsculas e com nomes do meio),
 * reduzido ao primeiro e ao último nome para o topo do app, e as iniciais para o avatar.
 */
object PersonName {
    /** Partículas que não contam como sobrenome. */
    private val PARTICLES = setOf("da", "de", "do", "das", "dos", "e", "di", "du")

    private fun words(full: String?): List<String> =
        full.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotBlank() }

    /** "MATHEUS HENRIQUE R. DA SILVA" vira "Matheus Silva". Null quando não há nome. */
    fun short(full: String?): String? {
        val w = words(full)
        if (w.isEmpty()) return null
        val first = w.first()
        // Último nome de verdade: pula partículas e abreviações como "R." ou "R".
        val last = w.drop(1).lastOrNull { it.lowercase() !in PARTICLES && it.trimEnd('.').length > 1 }
        return listOfNotNull(first, last).joinToString(" ") { cap(it) }
    }

    /** Iniciais do primeiro e do último nome ("MS"), ou só a do primeiro. Null quando não há nome. */
    fun initials(full: String?): String? =
        short(full)?.split(" ")?.mapNotNull { it.firstOrNull()?.uppercaseChar() }?.joinToString("")

    private fun cap(word: String): String =
        word.lowercase().split("-").joinToString("-") { part -> part.replaceFirstChar { it.titlecase() } }
}
