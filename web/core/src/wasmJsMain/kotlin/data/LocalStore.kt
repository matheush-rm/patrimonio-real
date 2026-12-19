package com.matheus.patrimonio.data

import android.content.Context
import com.matheus.patrimonio.domain.AppJson
import com.matheus.patrimonio.domain.Credentials
import com.matheus.patrimonio.domain.LocalState
import kotlinx.coroutines.await
import kotlin.js.Promise

@JsFun("(name) => WaddlesVault.get(name)")
private external fun vaultGet(name: String): Promise<JsString?>

@JsFun("(name, text) => WaddlesVault.set(name, text)")
private external fun vaultSet(name: String, text: String): Promise<JsAny?>

@JsFun("() => WaddlesVault.wipe()")
private external fun vaultWipe()

/**
 * Versão web do armazenamento: fica só neste navegador, cifrado com AES-256-GCM pelo cofre
 * (web/src/wasmJsMain/resources/vault.js). Só funciona com o cofre aberto por Face ID ou PIN.
 */
class LocalStore(@Suppress("UNUSED_PARAMETER") context: Context) {
    private val credsKey = "credenciais"
    private val stateKey = "estado"

    private suspend fun read(name: String): String? = vaultGet(name).await<JsString?>()?.toString()

    private suspend fun write(name: String, text: String) {
        vaultSet(name, text).await<JsAny?>()
    }

    suspend fun loadCredentials(): Credentials? =
        runCatching { read(credsKey)?.let { AppJson.decodeFromString(Credentials.serializer(), it) } }.getOrNull()

    suspend fun saveCredentials(c: Credentials) = write(credsKey, AppJson.encodeToString(Credentials.serializer(), c))

    suspend fun loadState(): LocalState =
        runCatching { read(stateKey)?.let { AppJson.decodeFromString(LocalState.serializer(), it) } }.getOrNull()
            ?: LocalState()

    suspend fun saveState(s: LocalState) = write(stateKey, AppJson.encodeToString(LocalState.serializer(), s))

    /** Apaga também o cofre (PIN e Face ID). */
    fun wipe() {
        vaultWipe()
        onWipe()
    }

    companion object {
        /** Avisa a tela de bloqueio que o cofre não existe mais. */
        var onWipe: () -> Unit = {}
    }
}
