@file:Suppress("unused")

package java.time.format

import java.time.LocalDate

enum class TextStyle { FULL, FULL_STANDALONE, SHORT, SHORT_STANDALONE, NARROW, NARROW_STANDALONE }

/** Nomes em português do Brasil, iguais aos do Java (meses e dias abreviados terminam em ponto). */
internal object PtBr {
    private val monthsFull = listOf("janeiro", "fevereiro", "março", "abril", "maio", "junho", "julho", "agosto", "setembro", "outubro", "novembro", "dezembro")
    private val monthsShort = listOf("jan.", "fev.", "mar.", "abr.", "mai.", "jun.", "jul.", "ago.", "set.", "out.", "nov.", "dez.")
    private val daysFull = listOf("segunda-feira", "terça-feira", "quarta-feira", "quinta-feira", "sexta-feira", "sábado", "domingo")
    private val daysShort = listOf("seg.", "ter.", "qua.", "qui.", "sex.", "sáb.", "dom.")
    fun month(m: Int, full: Boolean) = (if (full) monthsFull else monthsShort)[m - 1]
    fun weekday(d: Int, full: Boolean) = (if (full) daysFull else daysShort)[d - 1]
}

/** Só os padrões que o app usa: d, dd, M, MM, MMM, MMMM, yy, yyyy, EEE, EEEE e texto entre aspas. */
class DateTimeFormatter private constructor(private val pattern: String) {
    fun format(date: LocalDate): String {
        val out = StringBuilder()
        var i = 0
        while (i < pattern.length) {
            val c = pattern[i]
            if (c == '\'') {
                val end = pattern.indexOf('\'', i + 1).let { if (it < 0) pattern.length else it }
                if (end == i + 1) out.append('\'') else out.append(pattern, i + 1, end)
                i = end + 1
                continue
            }
            if (!c.isLetter()) { out.append(c); i++; continue }
            var n = 1
            while (i + n < pattern.length && pattern[i + n] == c) n++
            out.append(
                when (c) {
                    'd' -> date.dayOfMonth.toString().padStart(n, '0')
                    'M', 'L' -> when {
                        n >= 4 -> PtBr.month(date.monthValue, true)
                        n == 3 -> PtBr.month(date.monthValue, false)
                        else -> date.monthValue.toString().padStart(n, '0')
                    }
                    'y', 'u' -> if (n == 2) (date.year % 100).toString().padStart(2, '0') else date.year.toString().padStart(n, '0')
                    'E' -> PtBr.weekday(date.dayOfWeek.value, n >= 4)
                    else -> throw IllegalArgumentException("Padrão de data não suportado na web: $c")
                },
            )
            i += n
        }
        return out.toString()
    }

    companion object {
        fun ofPattern(pattern: String): DateTimeFormatter = DateTimeFormatter(pattern)
        fun ofPattern(pattern: String, locale: java.util.Locale): DateTimeFormatter = DateTimeFormatter(pattern)
        val ISO_LOCAL_DATE: DateTimeFormatter = DateTimeFormatter("yyyy-MM-dd")
    }
}
