package com.matheus.patrimonio.shim

import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** Confere que as versões web de java.time e companhia dão o mesmo texto que o Java no Android. */
class ShimsTest {
    private val br = Locale.forLanguageTag("pt-BR")

    @Test fun moedaIgualAoJava() {
        val f = NumberFormat.getCurrencyInstance(br)
        assertEquals("R$\u00A01.234,56", f.format(1234.555))
        assertEquals("-R$\u00A00,50", f.format(-0.5))
        assertEquals("R$\u00A00,00", f.format(-0.001))
        assertEquals("R$\u00A01.000.000,00", f.format(1_000_000.0))
    }

    @Test fun printf() {
        assertEquals("12,35%", jvmFormat(true, "%.2f%%", arrayOf(12.345)))
        assertEquals("07", jvmFormat(true, "%02d", arrayOf(7)))
        assertEquals("1500,00", jvmFormat(true, "%.2f", arrayOf(1500.0)))
        assertEquals("-3", jvmFormat(true, "%.0f", arrayOf(-2.6)))
    }

    @Test fun datas() {
        val d = LocalDate.of(2026, 12, 18)
        assertEquals("2026-12-18", d.toString())
        assertEquals(LocalDate.of(2027, 2, 28), LocalDate.of(2027, 1, 31).plusMonths(1))
        assertEquals(29, YearMonth.of(2028, 2).lengthOfMonth())
        assertEquals(YearMonth.of(2026, 6), YearMonth.from(d).minusMonths(6))
        assertEquals("2025-12", YearMonth.of(2026, 1).minusMonths(1).toString())
        assertEquals(YearMonth.of(2026, 3), YearMonth.parse("2026-03"))
        assertEquals(5, d.dayOfWeek.value) // sexta
        assertEquals(13L, ChronoUnit.DAYS.between(LocalDate.of(2026, 12, 5), d))
        assertEquals(-2L, ChronoUnit.DAYS.between(d, LocalDate.of(2026, 12, 16)))
        assertEquals(2L, ChronoUnit.MONTHS.between(YearMonth.of(2026, 11), YearMonth.of(2027, 1)))
    }

    @Test fun textosEmPortugues() {
        assertEquals("18/12/2026", LocalDate.of(2026, 12, 18).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
        assertEquals("sex., 18 de dez.", LocalDate.of(2026, 12, 18).format(DateTimeFormatter.ofPattern("EEE, d 'de' MMM", br)))
        assertEquals("sexta-feira, 18 de dezembro de 2026", LocalDate.of(2026, 12, 18).format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", br)))
        assertEquals("mar.", YearMonth.of(2026, 3).month.getDisplayName(TextStyle.SHORT, br))
        assertEquals("março", YearMonth.of(2026, 3).month.getDisplayName(TextStyle.FULL, br))
    }

    @Test fun instantesEFuso() {
        val sp = ZoneId.of("America/Sao_Paulo")
        // 02:00 UTC ainda é o dia anterior em São Paulo
        assertEquals(LocalDate.of(2026, 5, 1), Instant.parse("2026-05-02T02:00:00.000Z").atZone(sp).toLocalDate())
        assertEquals(LocalDate.of(2026, 5, 2), Instant.parse("2026-05-02T03:00:00Z").atZone(sp).toLocalDate())
        val a = Instant.parse("2026-05-02T03:00:00Z")
        val b = Instant.parse("2026-05-02T05:30:00Z")
        assertEquals(150L, Duration.between(a, b).toMinutes())
        assertEquals(true, Duration.between(a, b) >= Duration.ofHours(2))
    }
}
