package com.matheus.patrimonio.data

import com.matheus.patrimonio.domain.AppJson
import com.matheus.patrimonio.domain.Credentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class PluggyException(val code: Int, message: String) : Exception(message)

@Serializable data class PAuth(val apiKey: String)
@Serializable data class PAuthRequest(val clientId: String, val clientSecret: String)
@Serializable data class PPage<T>(val results: List<T> = emptyList(), val totalPages: Int? = null, val page: Int? = null)
@Serializable data class PConnector(val name: String? = null)
@Serializable data class PItem(
    val id: String,
    val status: String? = null,
    val executionStatus: String? = null,
    val lastUpdatedAt: String? = null,
    val connector: PConnector? = null,
)
@Serializable data class PCreditData(
    val creditLimit: Double? = null,
    val availableCreditLimit: Double? = null,
    val balanceCloseDate: String? = null,
    val balanceDueDate: String? = null,
)
@Serializable data class PAccount(
    val id: String,
    val type: String? = null,
    val subtype: String? = null,
    val name: String? = null,
    val marketingName: String? = null,
    val balance: Double? = null,
    val creditData: PCreditData? = null,
)
/** Dados extras de compras no cartão (parcelas). Nem todo banco manda. */
@Serializable data class PCreditCardMetadata(
    val installmentNumber: Int? = null,
    val totalInstallments: Int? = null,
    val totalAmount: Double? = null,
    val purchaseDate: String? = null,
    val billId: String? = null,
)
@Serializable data class PTransaction(
    val id: String,
    val description: String? = null,
    val amount: Double? = null,
    val date: String? = null,
    val type: String? = null,
    val category: String? = null,
    /** Ex.: PAGAMENTO_FATURA, ESTORNO, CASHBACK. */
    val operationType: String? = null,
    val status: String? = null,
    val creditCardMetadata: PCreditCardMetadata? = null,
)
@Serializable data class PInvestment(
    val id: String,
    val name: String? = null,
    val type: String? = null,
    val subtype: String? = null,
    /** Líquido (já descontado IR/IOF). */
    val balance: Double? = null,
    /** Bruto — é o valor que o app do banco mostra. */
    val amount: Double? = null,
    val amountWithdrawal: Double? = null,
    val rate: Double? = null,
    val rateType: String? = null,
    val annualRate: Double? = null,
    val lastMonthRate: Double? = null,
    val status: String? = null,
)
@Serializable data class PInvTx(
    val type: String? = null,
    val movementType: String? = null,
    val amount: Double? = null,
    val netAmount: Double? = null,
    val value: Double? = null,
    val quantity: Double? = null,
    val date: String? = null,
    val tradeDate: String? = null,
    val description: String? = null,
)
@Serializable data class PError(val message: String? = null)
@Serializable data class PTxPageV2(val results: List<PTransaction> = emptyList(), val next: String? = null)
@Serializable data class PItemsV2(val results: List<PItem> = emptyList(), val next: String? = null)

val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
}

/** Cliente mínimo da API da Pluggy. Nunca registra credenciais nem respostas em log. */
class PluggyClient(private val creds: Credentials, private val http: OkHttpClient = httpClient) {
    private val base = "https://api.pluggy.ai"
    private val jsonType = "application/json".toMediaType()
    private var apiKey: String? = null

    suspend fun auth() {
        val body = AppJson.encodeToString(PAuthRequest.serializer(), PAuthRequest(creds.clientId.trim(), creds.clientSecret.trim()))
        val (code, text) = exec(Request.Builder().url("$base/auth").post(body.toRequestBody(jsonType)).build())
        if (code !in 200..299) throw PluggyException(code, errorMessage(code, text))
        apiKey = AppJson.decodeFromString(PAuth.serializer(), text).apiKey
    }

    private suspend fun exec(req: Request): Pair<Int, String> = withContext(Dispatchers.IO) {
        http.newCall(req).execute().use { it.code to (it.body?.string().orEmpty()) }
    }

    private suspend fun call(method: String, path: String, body: String? = null, retry: Boolean = true): String {
        if (apiKey == null) auth()
        val req = Request.Builder()
            .url(base + path)
            .header("X-API-KEY", apiKey!!)
            .method(method, body?.toRequestBody(jsonType))
            .build()
        val (code, text) = exec(req)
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

    /**
     * Lista os items (conexões) da aplicação. Endpoint opcional da Pluggy (GET /v2/items):
     * vem desligado por padrão e precisa ser liberado pelo suporte para o seu time.
     */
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

    /** Pede à Pluggy para buscar dados novos no banco agora. */
    suspend fun requestUpdate(id: String) {
        call("PATCH", "/items/$id", "{}")
    }

    suspend fun accounts(itemId: String): List<PAccount> =
        allPages(PAccount.serializer()) { p -> "/accounts?itemId=$itemId&page=$p" }.distinctBy { it.id }

    /** Transações via GET /v2/transactions com paginação por cursor (`next` é anexado como veio). */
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

    /** Lista todos os investimentos do item, percorrendo todas as páginas. */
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

    suspend fun investmentTransactions(investmentId: String): List<PInvTx> =
        allPages(PInvTx.serializer()) { p -> "/investments/$investmentId/transactions?pageSize=500&page=$p" }

    /** Percorre todas as páginas de um endpoint paginado por número de página. */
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
    suspend fun cdiAnnual(http: OkHttpClient = httpClient): Double? = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://api.bcb.gov.br/dados/serie/bcdata.sgs.4389/dados/ultimos/1?formato=json")
            .build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) return@withContext null
            val arr = AppJson.parseToJsonElement(r.body?.string().orEmpty()) as? JsonArray
            arr?.lastOrNull()?.jsonObject?.get("valor")?.jsonPrimitive?.content
                ?.replace(",", ".")?.toDoubleOrNull()
        }
    }
}
