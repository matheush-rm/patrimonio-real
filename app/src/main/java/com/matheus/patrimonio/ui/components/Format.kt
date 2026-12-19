package com.matheus.patrimonio.ui.components

import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import com.matheus.patrimonio.domain.ZONE
import kotlin.math.abs

object Fmt {
    val BR: Locale = Locale.forLanguageTag("pt-BR")
    private val currency = NumberFormat.getCurrencyInstance(BR)
    private const val MASK = "R$ ••••"

    fun money(v: Double, hide: Boolean = false): String = if (hide) MASK else currency.format(v)

    fun signed(v: Double, hide: Boolean = false): String =
        if (hide) MASK else (if (v >= 0) "+" else "−") + currency.format(abs(v))

    fun pct(fraction: Double, decimals: Int = 2): String =
        String.format(BR, "%.${decimals}f%%", fraction * 100)

    fun signedPct(fraction: Double): String = (if (fraction >= 0) "+" else "−") + pct(abs(fraction))

    fun month(ym: YearMonth): String =
        ym.month.getDisplayName(TextStyle.SHORT, BR).replace(".", "").replaceFirstChar { it.uppercase() }

    fun monthYear(ym: YearMonth): String =
        ym.month.getDisplayName(TextStyle.FULL, BR).replaceFirstChar { it.uppercase() } + " de " + ym.year

    fun shortDate(iso: String?): String =
        iso?.let { runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("dd/MM")) }.getOrNull() } ?: "—"

    /** "18/12 às 14:30" no horário de Brasília; null se não der para ler. */
    fun dateTime(iso: String?): String? {
        val z = iso?.let { runCatching { Instant.parse(it).atZone(ZONE) }.getOrNull() } ?: return null
        val d = z.toLocalDate()
        return String.format(BR, "%02d/%02d às %02d:%02d", d.dayOfMonth, d.monthValue, z.hour, z.minute)
    }

    fun ago(iso: String?): String {
        val t = iso?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return "nunca"
        val d = Duration.between(t, Instant.now())
        return when {
            d.toMinutes() < 1 -> "agora"
            d.toMinutes() < 60 -> "há ${d.toMinutes()} min"
            d.toHours() < 24 -> "há ${d.toHours()} h"
            else -> "há ${d.toDays()} d"
        }
    }

    fun months(n: Double): String {
        val m = kotlin.math.ceil(n).toInt()
        return when {
            m <= 0 -> "já alcançada"
            m == 1 -> "1 mês"
            m < 12 -> "$m meses"
            else -> {
                val y = m / 12
                val r = m % 12
                (if (y == 1) "1 ano" else "$y anos") + if (r > 0) " e $r ${if (r == 1) "mês" else "meses"}" else ""
            }
        }
    }
}
