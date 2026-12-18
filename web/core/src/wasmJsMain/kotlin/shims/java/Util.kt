@file:Suppress("unused")

package java.util

import kotlin.random.Random

class Locale private constructor(val tag: String) {
    override fun toString() = tag.replace('-', '_')
    companion object {
        fun forLanguageTag(tag: String): Locale = Locale(tag)
        fun getDefault(): Locale = Locale("pt-BR")
        val ROOT = Locale("")
        val US = Locale("en-US")
    }
}

class UUID private constructor(private val s: String) {
    override fun toString() = s
    companion object {
        fun randomUUID(): UUID {
            val b = Random.nextBytes(16)
            b[6] = ((b[6].toInt() and 0x0f) or 0x40).toByte()
            b[8] = ((b[8].toInt() and 0x3f) or 0x80).toByte()
            val h = b.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
            return UUID("${h.substring(0, 8)}-${h.substring(8, 12)}-${h.substring(12, 16)}-${h.substring(16, 20)}-${h.substring(20)}")
        }
    }
}
