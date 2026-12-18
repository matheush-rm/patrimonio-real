@file:Suppress("unused", "NOTHING_TO_INLINE", "EXTENSION_SHADOWED_BY_MEMBER")

// Pontes para o que, no Android, vem do Java (String.format, Math, javaClass, Dispatchers.IO).
// Ficam no mesmo pacote dos arquivos compartilhados para valerem sem import.
package com.matheus.patrimonio.ui.components

import com.matheus.patrimonio.shim.JMath
import com.matheus.patrimonio.shim.jvmFormat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

inline fun String.Companion.format(locale: java.util.Locale, fmt: String, vararg args: Any?): String =
    jvmFormat(locale.tag.startsWith("pt"), fmt, args)
inline fun String.Companion.format(fmt: String, vararg args: Any?): String = jvmFormat(true, fmt, args)
inline fun String.format(vararg args: Any?): String = jvmFormat(true, this, args)
inline fun String.format(locale: java.util.Locale, vararg args: Any?): String =
    jvmFormat(locale.tag.startsWith("pt"), this, args)
val Math = JMath
val <T : Any> T.javaClass: kotlin.reflect.KClass<out T> get() = this::class
val Dispatchers.IO: CoroutineDispatcher get() = Dispatchers.Default
inline fun <K, V> MutableMap<K, V>.merge(key: K, value: V, remapping: (V, V) -> V?): V? {
    val old = this[key]
    val next = if (old == null) value else remapping(old, value)
    if (next == null) remove(key) else this[key] = next
    return next
}
