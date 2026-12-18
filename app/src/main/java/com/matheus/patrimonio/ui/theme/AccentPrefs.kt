package com.matheus.patrimonio.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Guarda a cor escolhida em SharedPreferences (não é dado sensível) para valer já na tela de bloqueio,
 * antes de abrir os arquivos cifrados. Fica fora do backup como o resto (data_extraction_rules).
 */
object AccentPrefs {
    private const val FILE = "aparencia"
    private const val KEY = "cor"

    var current by mutableStateOf(AppAccent.DEFAULT)
        private set

    fun load(context: Context) {
        current = AppAccent.fromKey(prefs(context).getString(KEY, null))
    }

    fun choose(context: Context, accent: AppAccent) {
        current = accent
        prefs(context).edit().putString(KEY, accent.key).apply()
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}
