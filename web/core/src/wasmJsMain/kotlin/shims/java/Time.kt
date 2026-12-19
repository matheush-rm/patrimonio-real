@file:Suppress("unused", "MemberVisibilityCanBePrivate")

// Versão web, mínima, das partes de java.time que as contas e as telas do Android usam.
// Por baixo usa kotlinx-datetime. Assim os mesmos arquivos compilam no Android e no navegador.
package java.time

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.Clock as KClock
import kotlinx.datetime.Instant as KInstant
import kotlinx.datetime.LocalDate as KDate
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class DateTimeException(message: String) : RuntimeException(message)

class ZoneId private constructor(val id: String, internal val tz: TimeZone) {
    override fun toString() = id
    companion object {
        /** São Paulo não tem horário de verão desde 2019: UTC−3 fixo, sem precisar da base de fusos no navegador. */
        fun of(id: String): ZoneId = when (id) {
            "America/Sao_Paulo" -> ZoneId(id, UtcOffset(hours = -3).asTimeZone())
            "UTC", "Z" -> ZoneId(id, TimeZone.UTC)
            else -> ZoneId(id, runCatching { TimeZone.of(id) }.getOrElse { TimeZone.currentSystemDefault() })
        }
        fun systemDefault(): ZoneId = ZoneId("system", TimeZone.currentSystemDefault())
    }
}

private fun zoneOrDefault(z: ZoneId?) = z?.tz ?: TimeZone.currentSystemDefault()

enum class Month {
    JANUARY, FEBRUARY, MARCH, APRIL, MAY, JUNE, JULY, AUGUST, SEPTEMBER, OCTOBER, NOVEMBER, DECEMBER;

    fun getValue(): Int = ordinal + 1
    val value: Int get() = ordinal + 1

    fun getDisplayName(style: java.time.format.TextStyle, locale: java.util.Locale): String =
        java.time.format.PtBr.month(value, style == java.time.format.TextStyle.FULL || style == java.time.format.TextStyle.FULL_STANDALONE)

    companion object {
        fun of(m: Int): Month = entries[m - 1]
    }
}

enum class DayOfWeek {
    MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY;

    val value: Int get() = ordinal + 1
    fun getDisplayName(style: java.time.format.TextStyle, locale: java.util.Locale): String =
        java.time.format.PtBr.weekday(value, style == java.time.format.TextStyle.FULL || style == java.time.format.TextStyle.FULL_STANDALONE)

    companion object {
        fun of(d: Int): DayOfWeek = entries[d - 1]
    }
}

class LocalDate private constructor(internal val d: KDate) : Comparable<LocalDate> {
    val year: Int get() = d.year
    val monthValue: Int get() = d.monthNumber
    val month: Month get() = Month.of(d.monthNumber)
    val dayOfMonth: Int get() = d.dayOfMonth
    val dayOfWeek: DayOfWeek get() = DayOfWeek.of(d.dayOfWeek.isoDayNumber)
    val dayOfYear: Int get() = d.dayOfYear

    fun lengthOfMonth(): Int = YearMonth.of(year, monthValue).lengthOfMonth()
    fun lengthOfYear(): Int = if (YearMonth.isLeap(year)) 366 else 365
    fun isLeapYear(): Boolean = YearMonth.isLeap(year)

    fun plusDays(n: Long): LocalDate = LocalDate(d.plus(n, kotlinx.datetime.DateTimeUnit.DAY))
    fun plusDays(n: Int): LocalDate = plusDays(n.toLong())
    fun minusDays(n: Long): LocalDate = plusDays(-n)
    fun minusDays(n: Int): LocalDate = plusDays(-n.toLong())
    fun plusWeeks(n: Long): LocalDate = plusDays(n * 7)
    fun plusWeeks(n: Int): LocalDate = plusDays(n.toLong() * 7)
    fun minusWeeks(n: Long): LocalDate = plusDays(-n * 7)
    fun minusWeeks(n: Int): LocalDate = plusDays(-n.toLong() * 7)
    fun plusMonths(n: Long): LocalDate = LocalDate(d.plus(DatePeriod(months = n.toInt())))
    fun plusMonths(n: Int): LocalDate = plusMonths(n.toLong())
    fun minusMonths(n: Long): LocalDate = LocalDate(d.minus(DatePeriod(months = n.toInt())))
    fun minusMonths(n: Int): LocalDate = minusMonths(n.toLong())
    fun plusYears(n: Long): LocalDate = plusMonths(n * 12)
    fun plusYears(n: Int): LocalDate = plusMonths(n.toLong() * 12)
    fun minusYears(n: Long): LocalDate = minusMonths(n * 12)
    fun minusYears(n: Int): LocalDate = minusMonths(n.toLong() * 12)

    fun withDayOfMonth(day: Int): LocalDate = of(year, monthValue, day)
    fun withMonth(m: Int): LocalDate = of(year, m, minOf(dayOfMonth, YearMonth.of(year, m).lengthOfMonth()))
    fun withYear(y: Int): LocalDate = of(y, monthValue, minOf(dayOfMonth, YearMonth.of(y, monthValue).lengthOfMonth()))

    fun isBefore(o: LocalDate): Boolean = d < o.d
    fun isAfter(o: LocalDate): Boolean = d > o.d
    fun isEqual(o: LocalDate): Boolean = d == o.d
    fun toEpochDay(): Long = d.toEpochDays().toLong()

    fun format(f: java.time.format.DateTimeFormatter): String = f.format(this)
    fun atStartOfDay(zone: ZoneId): ZonedDateTime = ZonedDateTime(this, zone)

    override fun compareTo(other: LocalDate): Int = d.compareTo(other.d)
    override fun equals(other: Any?): Boolean = other is LocalDate && other.d == d
    override fun hashCode(): Int = d.hashCode()
    override fun toString(): String = d.toString()

    companion object {
        val MIN: LocalDate = LocalDate(KDate(-9999, 1, 1))
        val MAX: LocalDate = LocalDate(KDate(9999, 12, 31))
        val EPOCH: LocalDate = LocalDate(KDate(1970, 1, 1))

        fun of(year: Int, month: Int, day: Int): LocalDate =
            runCatching { LocalDate(KDate(year, month, day)) }.getOrElse { throw DateTimeException("Data inválida: $year-$month-$day") }
        fun of(year: Int, month: Month, day: Int): LocalDate = of(year, month.value, day)
        fun ofEpochDay(day: Long): LocalDate = LocalDate(KDate.fromEpochDays(day.toInt()))
        fun now(): LocalDate = now(null)
        fun now(zone: ZoneId?): LocalDate = LocalDate(KClock.System.now().toLocalDateTime(zoneOrDefault(zone)).date)
        fun parse(s: CharSequence): LocalDate =
            runCatching { LocalDate(KDate.parse(s.toString())) }.getOrElse { throw DateTimeException("Data inválida: $s") }
        internal fun wrap(d: KDate) = LocalDate(d)
    }
}

class YearMonth private constructor(val year: Int, val monthValue: Int) : Comparable<YearMonth> {
    val month: Month get() = Month.of(monthValue)

    private val index: Int get() = year * 12 + (monthValue - 1)

    fun lengthOfMonth(): Int = when (monthValue) {
        2 -> if (isLeap(year)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }
    fun isLeapYear(): Boolean = isLeap(year)

    fun plusMonths(n: Long): YearMonth = fromIndex(index + n.toInt())
    fun plusMonths(n: Int): YearMonth = fromIndex(index + n)
    fun minusMonths(n: Long): YearMonth = fromIndex(index - n.toInt())
    fun minusMonths(n: Int): YearMonth = fromIndex(index - n)
    fun plusYears(n: Long): YearMonth = plusMonths(n * 12)
    fun plusYears(n: Int): YearMonth = plusMonths(n * 12)
    fun minusYears(n: Long): YearMonth = minusMonths(n * 12)
    fun minusYears(n: Int): YearMonth = minusMonths(n * 12)

    fun atDay(day: Int): LocalDate = LocalDate.of(year, monthValue, day)
    fun atEndOfMonth(): LocalDate = LocalDate.of(year, monthValue, lengthOfMonth())
    fun isValidDay(day: Int): Boolean = day in 1..lengthOfMonth()

    fun isBefore(o: YearMonth): Boolean = index < o.index
    fun isAfter(o: YearMonth): Boolean = index > o.index

    fun format(f: java.time.format.DateTimeFormatter): String = f.format(atDay(1))

    override fun compareTo(other: YearMonth): Int = index.compareTo(other.index)
    override fun equals(other: Any?): Boolean = other is YearMonth && other.index == index
    override fun hashCode(): Int = index
    override fun toString(): String = year.toString().padStart(4, '0') + "-" + monthValue.toString().padStart(2, '0')

    internal val monthIndex: Int get() = index

    companion object {
        internal fun isLeap(y: Int) = (y % 4 == 0 && y % 100 != 0) || y % 400 == 0
        private fun fromIndex(i: Int) = YearMonth(i.floorDiv(12), i.mod(12) + 1)

        fun of(year: Int, month: Int): YearMonth {
            if (month !in 1..12) throw DateTimeException("Mês inválido: $month")
            return YearMonth(year, month)
        }
        fun of(year: Int, month: Month): YearMonth = of(year, month.value)
        fun from(date: LocalDate): YearMonth = YearMonth(date.year, date.monthValue)
        fun now(): YearMonth = from(LocalDate.now())
        fun now(zone: ZoneId?): YearMonth = from(LocalDate.now(zone))
        fun parse(s: CharSequence): YearMonth {
            val m = Regex("""(-?\d{4,})-(\d{2})""").matchEntire(s.toString().trim()) ?: throw DateTimeException("Mês inválido: $s")
            return of(m.groupValues[1].toInt(), m.groupValues[2].toInt())
        }
    }
}

class ZonedDateTime internal constructor(
    private val date: LocalDate,
    val zone: ZoneId,
    val hour: Int = 0,
    val minute: Int = 0,
) {
    fun toLocalDate(): LocalDate = date
}

class Instant private constructor(internal val i: KInstant) : Comparable<Instant> {
    fun atZone(zone: ZoneId): ZonedDateTime {
        val t = i.toLocalDateTime(zone.tz)
        return ZonedDateTime(LocalDate.wrap(t.date), zone, t.hour, t.minute)
    }
    fun toEpochMilli(): Long = i.toEpochMilliseconds()
    val epochSecond: Long get() = i.epochSeconds
    fun plusSeconds(s: Long): Instant = Instant(i + s.seconds)
    fun minusSeconds(s: Long): Instant = Instant(i - s.seconds)
    fun plus(d: Duration): Instant = Instant(i + d.d)
    fun minus(d: Duration): Instant = Instant(i - d.d)
    fun isBefore(o: Instant) = i < o.i
    fun isAfter(o: Instant) = i > o.i

    override fun compareTo(other: Instant): Int = i.compareTo(other.i)
    override fun equals(other: Any?): Boolean = other is Instant && other.i == i
    override fun hashCode(): Int = i.hashCode()
    override fun toString(): String = i.toString()

    companion object {
        val EPOCH: Instant = Instant(KInstant.fromEpochMilliseconds(0))
        fun now(): Instant = Instant(KClock.System.now())
        fun parse(s: CharSequence): Instant =
            runCatching { Instant(KInstant.parse(s.toString())) }.getOrElse { throw DateTimeException("Instante inválido: $s") }
        fun ofEpochMilli(ms: Long): Instant = Instant(KInstant.fromEpochMilliseconds(ms))
        fun ofEpochSecond(s: Long): Instant = Instant(KInstant.fromEpochSeconds(s))
    }
}

class Duration private constructor(internal val d: kotlin.time.Duration) : Comparable<Duration> {
    fun toMillis(): Long = d.inWholeMilliseconds
    val seconds: Long get() = d.inWholeSeconds
    fun toSeconds(): Long = d.inWholeSeconds
    fun toMinutes(): Long = d.inWholeMinutes
    fun toHours(): Long = d.inWholeHours
    fun toDays(): Long = d.inWholeDays
    fun isNegative(): Boolean = d.isNegative()
    fun isZero(): Boolean = d == kotlin.time.Duration.ZERO
    fun plus(o: Duration) = Duration(d + o.d)
    fun minus(o: Duration) = Duration(d - o.d)

    override fun compareTo(other: Duration): Int = d.compareTo(other.d)
    override fun equals(other: Any?): Boolean = other is Duration && other.d == d
    override fun hashCode(): Int = d.hashCode()
    override fun toString(): String = d.toIsoString()

    companion object {
        val ZERO: Duration = Duration(kotlin.time.Duration.ZERO)
        fun between(a: Instant, b: Instant): Duration = Duration(b.i - a.i)
        fun ofMillis(n: Long) = Duration(n.milliseconds)
        fun ofSeconds(n: Long) = Duration(n.seconds)
        fun ofMinutes(n: Long) = Duration(n.minutes)
        fun ofHours(n: Long) = Duration(n.hours)
        fun ofDays(n: Long) = Duration(n.days)
    }
}

internal fun daysBetween(a: LocalDate, b: LocalDate): Long = a.d.daysUntil(b.d).toLong()
