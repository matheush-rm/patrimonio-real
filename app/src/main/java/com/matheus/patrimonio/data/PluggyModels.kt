package com.matheus.patrimonio.data

import kotlinx.serialization.Serializable

// Modelos das respostas da Pluggy. Ficam num arquivo próprio para serem usados também pela
// versão web (pasta web/), que compila este arquivo para o navegador.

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
/** Fatura de cartão (GET /bills). Alguns bancos (ex.: Inter) só informam o fechamento por aqui. */
@Serializable data class PBill(
    val id: String,
    val dueDate: String? = null,
    val billClosingDate: String? = null,
    val totalAmount: Double? = null,
)
@Serializable data class PAccount(
    val id: String,
    val type: String? = null,
    val subtype: String? = null,
    val name: String? = null,
    val marketingName: String? = null,
    val balance: Double? = null,
    val creditData: PCreditData? = null,
    /** Nome do titular da conta, quando o banco manda. */
    val owner: String? = null,
)
/** Dados cadastrais do titular (GET /identity). Só o nome interessa ao app. */
@Serializable data class PIdentity(
    val fullName: String? = null,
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
    /** Na moeda da compra: numa assinatura em dólar vem em dólar. Use [accountAmount]. */
    val amount: Double? = null,
    /** Valor em reais; só vem quando a compra foi em outra moeda. */
    val amountInAccountCurrency: Double? = null,
    val date: String? = null,
    val type: String? = null,
    val category: String? = null,
    /** Ex.: PAGAMENTO_FATURA, ESTORNO, CASHBACK. */
    val operationType: String? = null,
    val status: String? = null,
    val creditCardMetadata: PCreditCardMetadata? = null,
) {
    /** Valor na moeda da conta. */
    val accountAmount: Double? get() = amountInAccountCurrency?.takeIf { it != 0.0 } ?: amount
}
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
