package java.time.temporal

import java.time.LocalDate
import java.time.YearMonth

enum class ChronoUnit {
    DAYS, WEEKS, MONTHS, YEARS;

    fun between(a: LocalDate, b: LocalDate): Long = when (this) {
        DAYS -> java.time.daysBetween(a, b)
        WEEKS -> java.time.daysBetween(a, b) / 7
        MONTHS -> monthsBetween(a, b)
        YEARS -> monthsBetween(a, b) / 12
    }

    fun between(a: YearMonth, b: YearMonth): Long = when (this) {
        MONTHS -> (b.monthIndex - a.monthIndex).toLong()
        YEARS -> ((b.monthIndex - a.monthIndex) / 12).toLong()
        else -> throw UnsupportedOperationException("$this entre meses")
    }

    /** Meses completos entre duas datas, como no Java. */
    private fun monthsBetween(a: LocalDate, b: LocalDate): Long {
        var m = (b.year * 12 + b.monthValue) - (a.year * 12 + a.monthValue)
        if (m > 0 && b.dayOfMonth < a.dayOfMonth) m--
        if (m < 0 && b.dayOfMonth > a.dayOfMonth) m++
        return m.toLong()
    }
}
