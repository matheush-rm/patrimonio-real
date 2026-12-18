package com.matheus.patrimonio.shim

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * printf mínimo para os formatos que o app usa: %d, %02d, %.2f, %s, %%.
 * [comma] = true usa vírgula decimal (Locale pt-BR), como o Java faz.
 */
fun jvmFormat(comma: Boolean, fmt: String, args: Array<out Any?>): String {
    val re = Regex("""%([-0+ ,]*)(\d+)?(?:\.(\d+))?([dfs%])""")
    var argIndex = 0
    return re.replace(fmt) { m ->
        val flags = m.groupValues[1]
        val width = m.groupValues[2].toIntOrNull() ?: 0
        val precision = m.groupValues[3].toIntOrNull()
        val body = when (m.groupValues[4]) {
            "%" -> return@replace "%"
            "d" -> (args[argIndex++] as Number).toLong().toString()
            "f" -> fixed((args[argIndex++] as Number).toDouble(), precision ?: 6, comma)
            else -> args[argIndex++].toString()
        }
        val pad = if ('0' in flags && m.groupValues[4] != "s") '0' else ' '
        when {
            body.length >= width -> body
            '-' in flags -> body.padEnd(width, ' ')
            pad == '0' && body.startsWith("-") -> "-" + body.drop(1).padStart(width - 1, '0')
            else -> body.padStart(width, pad)
        }
    }
}

fun fixed(v: Double, decimals: Int, comma: Boolean): String {
    if (v.isNaN()) return "NaN"
    if (v.isInfinite()) return if (v > 0) "Infinity" else "-Infinity"
    val factor = 10.0.pow(decimals)
    val scaled = (abs(v) * factor).roundToLong()
    val intPart = (scaled / factor.toLong()).toString()
    val frac = (scaled % factor.toLong()).toString().padStart(decimals, '0')
    val sign = if (v < 0 && scaled != 0L) "-" else ""
    return sign + intPart + if (decimals > 0) (if (comma) "," else ".") + frac else ""
}

object JMath {
    fun toDegrees(r: Double) = r * 180.0 / kotlin.math.PI
    fun toRadians(d: Double) = d / 180.0 * kotlin.math.PI
    fun pow(a: Double, b: Double) = a.pow(b)
}
