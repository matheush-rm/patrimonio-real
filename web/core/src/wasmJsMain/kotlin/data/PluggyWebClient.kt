package com.matheus.patrimonio.data

import com.matheus.patrimonio.domain.AppJson
import com.matheus.patrimonio.domain.Credentials
import kotlinx.coroutines.await
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import kotlin.js.Promise

// Versão web do cliente da Pluggy: mesmas funções do app Android (app/.../data/PluggyClient.kt),
// mas falando pelo fetch do navegador. As credenciais vão só para api.pluggy.ai.

@Serializable private class FetchResult(val status: Int, val text: String)

@JsFun(
    """(method, url, headersJson, body) => {
        // Igual ao Android (60 s de leitura): uma chamada travada não segura a atualização para sempre.
        const ctrl = new AbortController();
        const timer = setTimeout(() => ctrl.abort(), 60000);
        return fetch(url, {
            method: method,
            headers: JSON.parse(headersJson),
            body: body === null ? undefined : body,
            cache: "no-store",
            credentials: "omit",
            referrerPolicy: "no-referrer",
            signal: ctrl.signal,
        }).then(r => r.text().then(t => JSON.stringify({ status: r.status, text: t })))
          .finally(() => clearTimeout(timer));
    }"""
)
private external fun jsFetch(method: String, url: String, headersJson: String, body: String?): Promise<JsString>

/** Faz a chamada pelo navegador. Se o navegador bloquear (CORS, sem internet), vira PluggyException(0). */
internal suspend fun webFetch(method: String, url: String, headers: Map<String, String>, body: String? = null): Pair<Int, String> {
    val headersJson = AppJson.encodeToString(MapSerializer(String.serializer(), String.serializer()), headers)
    val raw = try {
        jsFetch(method, url, headersJson, body).await<JsString>().toString()
    } catch (e: Throwable) {
        throw PluggyException(
            0,
            "O navegador não conseguiu falar com ${url.substringAfter("//").substringBefore('/')}. " +
                "Confira a internet; se continuar, o site pode estar bloqueando chamadas feitas direto do navegador (CORS).",
        )
    }
    val r = AppJson.decodeFromString(FetchResult.serializer(), raw)
    return r.status to r.text
}

class PluggyClient(private val creds: Credentials) {
    private val base = "https://api.pluggy.ai"
    private var apiKey: String? = null

    suspend fun auth() {
        val body = AppJson.encodeToString(PAuthRequest.serializer(), PAuthRequest(creds.clientId.trim(), creds.clientSecret.trim()))
        val (code, text) = webFetch("POST", "$base/auth", mapOf("Content-Type" to "application/json"), body)
        if (code !in 200..299) throw PluggyException(code, errorMessage(code, text))
        apiKey = AppJson.decodeFromString(PAuth.serializer(), text).apiKey
    }

    private suspend fun call(method: String, path: String, body: String? = null, retry: Boolean = true): String {
        if (apiKey == null) auth()
        val headers = buildMap {
            put("X-API-KEY", apiKey!!)
            if (body != null) put("Content-Type", "application/json")
        }
        val (code, text) = webFetch(method, base + path, headers, body)
        if ((code == 401 || code == 403) && retry) {
            apiKey = null
            return call(method, path, body, retry = false)
        }
        if (code !in 200..299) throw PluggyException(code, errorMessage(code, text))
        return text
    }

    private fun errorMessage(code: Int, text: String): String {
        val msg = runCatching { AppJson.decodeFromString(PError.serializer(), text).message }.getOrNull()
        return when (code) {
            401, 403 -> "Pluggy recusou o acesso ($code). Confira Client ID e Client Secret."
            404 -> "Não encontrado na Pluggy ($code). Confira os Item IDs."
            429 -> "Limite de requisições da Pluggy atingido. Tente de novo em alguns minutos."
            else -> "Erro da Pluggy ($code)" + (msg?.let { ": $it" } ?: "")
        }
    }

    private fun <T> page(text: String, ser: KSerializer<T>): PPage<T> =
        AppJson.decodeFromString(PPage.serializer(ser), text)

    suspend fun listItems(): List<PItem> {
        val out = mutableListOf<PItem>()
        var path = "/v2/items"
        repeat(20) {
            val res = AppJson.decodeFromString(PItemsV2.serializer(), call("GET", path))
            out += res.results
            val next = res.next ?: return out
            path = "/v2/items$next"
        }
        return out
    }

    suspend fun item(id: String): PItem = AppJson.decodeFromString(PItem.serializer(), call("GET", "/items/$id"))

    suspend fun requestUpdate(id: String) {
        call("PATCH", "/items/$id", "{}")
    }

    /** Dados do titular da conexão. Falha (404/403) quando o banco ou o plano não têm identidade. */
    suspend fun identity(itemId: String): PIdentity =
        AppJson.decodeFromString(PIdentity.serializer(), call("GET", "/identity?itemId=$itemId"))

    suspend fun accounts(itemId: String): List<PAccount> =
        allPages(PAccount.serializer()) { p -> "/accounts?itemId=$itemId&page=$p" }.distinctBy { it.id }

    suspend fun transactions(accountId: String, from: LocalDate, to: LocalDate): List<PTransaction> {
        val out = mutableListOf<PTransaction>()
        var path = "/v2/transactions?accountId=$accountId&dateFrom=$from&dateTo=$to"
        repeat(60) {
            val res = AppJson.decodeFromString(PTxPageV2.serializer(), call("GET", path))
            out += res.results
            val next = res.next?.takeIf { it.isNotBlank() } ?: return out
            path = "/v2/transactions" + (if (next.startsWith("?")) next else "?$next")
        }
        return out
    }

    suspend fun investments(itemId: String): List<PInvestment> {
        val out = mutableListOf<PInvestment>()
        var p = 1
        while (true) {
            val res = page(call("GET", "/investments?itemId=$itemId&pageSize=500&page=$p"), PInvestment.serializer())
            out += res.results
            if (res.results.isEmpty() || p >= (res.totalPages ?: 1) || p >= 20) break
            p++
        }
        return out.distinctBy { it.id }
    }

    /** Faturas do cartão, com data de fechamento e vencimento. */
    suspend fun bills(accountId: String): List<PBill> =
        allPages(PBill.serializer()) { p -> "/bills?accountId=$accountId&page=$p" }

    suspend fun investmentTransactions(investmentId: String): List<PInvTx> =
        allPages(PInvTx.serializer()) { p -> "/investments/$investmentId/transactions?pageSize=500&page=$p" }

    private suspend fun <T> allPages(ser: KSerializer<T>, path: (Int) -> String): List<T> {
        val out = mutableListOf<T>()
        var p = 1
        while (true) {
            val res = page(call("GET", path(p)), ser)
            out += res.results
            if (res.results.isEmpty() || p >= (res.totalPages ?: 1) || p >= 50) break
            p++
        }
        return out
    }
}

/** CDI anualizado (série 4389 do SGS/Banco Central). */
object BcbClient {
    suspend fun cdiAnnual(): Double? {
        val (code, text) = webFetch("GET", "https://api.bcb.gov.br/dados/serie/bcdata.sgs.4389/dados/ultimos/1?formato=json", emptyMap())
        if (code !in 200..299) return null
        val arr = AppJson.parseToJsonElement(text) as? JsonArray
        return arr?.lastOrNull()?.jsonObject?.get("valor")?.jsonPrimitive?.content
            ?.replace(",", ".")?.toDoubleOrNull()
    }
}
