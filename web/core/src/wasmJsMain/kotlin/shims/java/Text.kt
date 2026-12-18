package java.text

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** Só o formato de moeda em reais que o app usa: "R$ 1.234,56" e "-R$ 1.234,56", como no Java. */
class NumberFormat private constructor() {
    fun format(v: Double): String {
        val cents = (abs(v) * 100).roundToLong()
        val body = "R$\u00A0" + groupThousands((cents / 100).toString()) + "," + (cents % 100).toString().padStart(2, '0')
        return if (v < 0 && cents != 0L) "-$body" else body
    }

    companion object {
        fun getCurrencyInstance(locale: Locale): NumberFormat = NumberFormat()
        internal fun groupThousands(digits: String): String =
            digits.reversed().chunked(3).joinToString(".").reversed()
    }
}
