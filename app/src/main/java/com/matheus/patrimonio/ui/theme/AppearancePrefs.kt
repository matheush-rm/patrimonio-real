package com.matheus.patrimonio.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Guarda a cor e o tema escolhidos em SharedPreferences (não é dado sensível) para valerem já na tela
 * de bloqueio, antes de abrir os arquivos cifrados. Fica fora do backup como o resto (data_extraction_rules).
 */
object AppearancePrefs {
    private const val FILE = "aparencia"
    private const val KEY_ACCENT = "cor"
    private const val KEY_THEME = "tema"

    var accent by mutableStateOf(AppAccent.DEFAULT)
        private set
    var themeMode by mutableStateOf(ThemeMode.DEFAULT)
        private set

    fun load(context: Context) {
        val p = prefs(context)
        accent = AppAccent.fromKey(p.getString(KEY_ACCENT, null))
        themeMode = ThemeMode.fromKey(p.getString(KEY_THEME, null))
    }

    fun chooseAccent(context: Context, value: AppAccent) {
        accent = value
        prefs(context).edit().putString(KEY_ACCENT, value.key).apply()
    }

    fun chooseTheme(context: Context, value: ThemeMode) {
        themeMode = value
        prefs(context).edit().putString(KEY_THEME, value.key).apply()
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}
