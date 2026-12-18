package com.matheus.patrimonio.data

import android.content.Context
import com.matheus.patrimonio.domain.AppJson
import com.matheus.patrimonio.domain.Credentials
import com.matheus.patrimonio.domain.LocalState
import kotlinx.browser.localStorage

/**
 * Versão web do armazenamento: fica só neste navegador (localStorage do site).
 * Não existe Keystore no navegador, então o conteúdo não é cifrado por hardware como no Android.
 * Nada disso vai para o repositório nem para o site publicado; "Apagar tudo" limpa as duas chaves.
 */
class LocalStore(@Suppress("UNUSED_PARAMETER") context: Context) {
    private val credsKey = "patrimonio.credenciais"
    private val stateKey = "patrimonio.estado"

    fun loadCredentials(): Credentials? =
        localStorage.getItem(credsKey)?.let { runCatching { AppJson.decodeFromString(Credentials.serializer(), it) }.getOrNull() }

    fun saveCredentials(c: Credentials) = localStorage.setItem(credsKey, AppJson.encodeToString(Credentials.serializer(), c))

    fun loadState(): LocalState =
        localStorage.getItem(stateKey)?.let { runCatching { AppJson.decodeFromString(LocalState.serializer(), it) }.getOrNull() }
            ?: LocalState()

    fun saveState(s: LocalState) = localStorage.setItem(stateKey, AppJson.encodeToString(LocalState.serializer(), s))

    fun wipe() {
        localStorage.removeItem(credsKey)
        localStorage.removeItem(stateKey)
    }
}
