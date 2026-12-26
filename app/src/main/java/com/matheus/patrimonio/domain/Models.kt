package com.matheus.patrimonio.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.ZoneId

val ZONE: ZoneId = ZoneId.of("America/Sao_Paulo")

val AppJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
    encodeDefaults = true
}

/** Credenciais da Pluggy. Ficam só no aparelho, criptografadas com uma chave do Android Keystore. */
@Serializable
data class Credentials(val clientId: String, val clientSecret: String)

@Serializable
data class ItemRef(val id: String, val label: String = "")

/** Preferência do usuário por conta/investimento. */
@Serializable
data class SourcePref(
    val includeInReserve: Boolean? = null,
    /** Sobrescreve o rendimento: % do CDI (ex.: 100.0). */
    val cdiPercent: Double? = null,
    /** Cartão: dia do fechamento da fatura, para quando o banco não informa. */
    val closingDay: Int? = null,
)

@Serializable
data class Goal(val id: String, val name: String, val target: Double)

@Serializable
data class Snapshot(val date: String, val reserve: Double, val cardDebt: Double)

@Serializable
data class LocalState(
    val items: List<ItemRef> = emptyList(),
    val sourcePrefs: Map<String, SourcePref> = emptyMap(),
    val goals: List<Goal> = emptyList(),
    val snapshots: List<Snapshot> = emptyList(),
    /** CDI anual (%) usado se o Banco Central não responder. */
    val cdiFallback: Double = 14.9,
    val hideValues: Boolean = false,
    /** Salário líquido mensal informado pelo usuário. */
    val salary: Double? = null,
    /** Dia do mês em que o salário costuma cair. */
    val salaryDay: Int? = null,
    /** Pagamentos de fatura (chave da descrição) que são de cartões de outros bancos, não conectados. */
    val externalCardKeys: Set<String> = emptySet(),
    /** Assinaturas marcadas como canceladas: chave ([Recurring.key]) → data da última cobrança conhecida ao marcar. */
    val cancelledSubs: Map<String, String> = emptyMap(),
    val lastSync: SyncData? = null,
)

@Serializable
enum class SourceKind { CHECKING, SAVINGS, INVESTMENT, CREDIT_CARD }

@Serializable
data class RateInfo(
    val cdiPercent: Double? = null,
    val annualRate: Double? = null,
    val lastMonthRate: Double? = null,
)

@Serializable
data class Source(
    val id: String,
    val itemId: String,
    val institution: String,
    val name: String,
    val kind: SourceKind,
    /** Saldo bruto, como o banco mostra. */
    val balance: Double,
    /** Saldo líquido de IR/IOF (só investimentos). */
    val netBalance: Double? = null,
    val rate: RateInfo = RateInfo(),
    /**
     * Caixinha resgatada/zerada: não aparece nas telas, mas entra na reconstrução do
     * histórico da reserva (senão o dinheiro que ela tinha some dos meses passados).
     */
    val historyOnly: Boolean = false,
)

@Serializable
data class CardInfo(
    val sourceId: String,
    val institution: String,
    val name: String,
    val creditLimit: Double? = null,
    val available: Double? = null,
    /** Valor da fatura atual (aberta). */
    val billBalance: Double = 0.0,
    val closeDate: String? = null,
    val dueDate: String? = null,
)

/** Gasto líquido no cartão: positivo = compra, negativo = estorno. Pagamentos de fatura ficam de fora. */
@Serializable
data class Tx(
    val date: String,
    val amount: Double,
    val description: String = "",
    val sourceId: String = "",
    val category: String = "",
    /** Parcela informada pelo banco (ex.: 2 de 5). Sem isso, o app tenta ler da descrição. */
    val installmentNumber: Int? = null,
    val totalInstallments: Int? = null,
)

/** Movimentação de uma conta/investimento: positivo = entrou dinheiro nela. */
@Serializable
data class Flow(val sourceId: String, val date: String, val amount: Double, val description: String = "", val category: String = "")

@Serializable
data class ItemInfo(
    val id: String,
    val name: String,
    val status: String? = null,
    val lastUpdatedAt: String? = null,
)

@Serializable
data class SyncData(
    val fetchedAt: String,
    val windowStart: String,
    val items: List<ItemInfo> = emptyList(),
    val sources: List<Source> = emptyList(),
    val cards: List<CardInfo> = emptyList(),
    val cardTxs: List<Tx> = emptyList(),
    /** Pagamentos de fatura vistos no cartão (valor positivo). null = busca salva por versão antiga, que não guardava. */
    val cardPayments: List<Tx>? = null,
    val flows: List<Flow> = emptyList(),
    /** CDI anual (%) mais recente do Banco Central, se disponível. */
    val cdiAnnual: Double? = null,
    val warnings: List<String> = emptyList(),
    /** Nome do titular como veio do banco (identidade da Pluggy ou dono da conta), se veio. */
    val ownerName: String? = null,
    /** Tudo foi lido sem falhas. Só uma busca completa pode ser reaproveitada quando os bancos não têm novidade. */
    val complete: Boolean = false,
)
