@file:Suppress("unused", "UNUSED_PARAMETER")

// Versão web do pouco de Android que as telas compartilhadas usam (Context, preferências, Intent).
package android.content

import kotlinx.browser.localStorage
import kotlinx.browser.window

/** Um "Context" único para o site: preferências no localStorage e compartilhamento pelo navegador. */
open class Context {
    open val applicationContext: Context get() = this
    open val packageName: String get() = "com.matheus.patrimonio"
    val packageManager: PackageManager get() = PackageManager

    fun getSharedPreferences(name: String, mode: Int): SharedPreferences = SharedPreferences(name)

    /** ACTION_SEND vira a folha de compartilhar do iPhone; sem ela, copia o texto. */
    fun startActivity(intent: Intent) {
        val inner = intent.extras[Intent.EXTRA_INTENT] as? Intent ?: intent
        val text = inner.extras[Intent.EXTRA_TEXT] as? String ?: return
        shareText(text)
    }

    companion object {
        const val MODE_PRIVATE = 0
    }
}

@JsFun(
    """(text) => {
        if (navigator.share) { navigator.share({ text: text }).catch(() => {}); return; }
        if (navigator.clipboard) { navigator.clipboard.writeText(text).then(() => alert("Texto copiado. Cole na IA que preferir.")); }
    }"""
)
private external fun shareText(text: String)

object PackageManager {
    class PackageInfo(val versionName: String?)
    fun getPackageInfo(packageName: String, flags: Int): PackageInfo = PackageInfo(webVersion())
}

@JsFun("() => (document.querySelector('meta[name=app-version]') || {}).content || 'web'")
private external fun webVersion(): String

class SharedPreferences internal constructor(private val file: String) {
    private fun k(key: String) = "patrimonio.pref.$file.$key"
    fun getString(key: String, def: String?): String? = localStorage.getItem(k(key)) ?: def
    fun edit(): Editor = Editor()

    inner class Editor {
        private val puts = mutableMapOf<String, String?>()
        fun putString(key: String, value: String?): Editor { puts[key] = value; return this }
        fun remove(key: String): Editor { puts[key] = null; return this }
        fun apply() {
            puts.forEach { (key, v) -> if (v == null) localStorage.removeItem(k(key)) else localStorage.setItem(k(key), v) }
        }
        fun commit(): Boolean { apply(); return true }
    }
}

class Intent(val action: String? = null) {
    var type: String? = null
    internal val extras = mutableMapOf<String, Any?>()
    fun putExtra(key: String, value: String?): Intent { extras[key] = value; return this }

    companion object {
        const val ACTION_SEND = "android.intent.action.SEND"
        const val ACTION_CHOOSER = "android.intent.action.CHOOSER"
        const val EXTRA_TEXT = "android.intent.extra.TEXT"
        internal const val EXTRA_INTENT = "android.intent.extra.INTENT"

        fun createChooser(target: Intent, title: CharSequence?): Intent =
            Intent(ACTION_CHOOSER).also { it.extras[EXTRA_INTENT] = target }
    }
}

/** O site inteiro como "contexto": usado por LocalContext e pelo AppViewModel. */
object WebContext : Context()

internal fun unused() = window
