package com.matheus.patrimonio.data

import com.matheus.patrimonio.domain.CardInfo
import com.matheus.patrimonio.domain.Credentials
import com.matheus.patrimonio.domain.Flow
import com.matheus.patrimonio.domain.ItemInfo
import com.matheus.patrimonio.domain.ItemRef
import com.matheus.patrimonio.domain.RateInfo
import com.matheus.patrimonio.domain.Source
import com.matheus.patrimonio.domain.SourceKind
import com.matheus.patrimonio.domain.SyncData
import com.matheus.patrimonio.domain.Tx
import com.matheus.patrimonio.domain.ZONE
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

object SyncService {
    /** Quanto esperar os bancos depois de pedir dados novos. */
    private val BANK_WAIT: Duration = Duration.ofSeconds(45)


    fun toLocalDate(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) return null
        return runCatching { Instant.parse(raw).atZone(ZONE).toLocalDate() }.getOrNull()
            ?: runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()
    }

    /**
     * Converte transação de cartão em gasto. Regra da Pluggy para cartões: amount positivo = compra
     * (aumenta a fatura), negativo = pagamento/estorno. O campo `type` varia por banco, então não uso.
     * Pagamento de fatura nunca é gasto (as compras já foram contadas uma a uma).
     */
    fun cardExpense(t: PTransaction, sourceId: String): Tx? {
        val raw = t.accountAmount ?: return null
        val date = toLocalDate(t.date) ?: return null
        val desc = t.description.orEmpty()
        if (isBillPayment(t, raw)) return null
        val meta = t.creditCardMetadata
        val total = meta?.totalInstallments?.takeIf { it in 2..48 }
        val number = meta?.installmentNumber?.takeIf { total != null && it in 1..total }
        return Tx(
            date.toString(), raw, desc, sourceId, t.category.orEmpty(),
            installmentNumber = number,
            totalInstallments = number?.let { total },
        )
    }

    /** Pagamento de fatura visto no cartão: valor pago, sempre positivo. null se a transação não for pagamento. */
    fun cardPayment(t: PTransaction, sourceId: String): Tx? {
        val raw = t.accountAmount?.takeIf { abs(it) > 0.005 && isBillPayment(t, it) } ?: return null
        val date = toLocalDate(t.date) ?: return null
        return Tx(date.toString(), abs(raw), t.description.orEmpty(), sourceId, t.category.orEmpty())
    }

    private fun isBillPayment(t: PTransaction, raw: Double): Boolean {
        val d = t.description.orEmpty().lowercase()
        return t.operationType == "PAGAMENTO_FATURA" ||
            "pagamento recebido" in d || "pagamento de fatura" in d || "pagamento fatura" in d ||
            "pgto fatura" in d || "credit card payment" in t.category.orEmpty().lowercase() ||
            (raw < 0 && ("pagamento" in d || "pgto" in d))
    }

    private fun bankFlow(t: PTransaction, sourceId: String): Flow? {
        val raw = t.accountAmount ?: return null
        val amount = abs(raw)
        val date = toLocalDate(t.date) ?: return null
        val sign = when (t.type) {
            "CREDIT" -> 1.0
            "DEBIT" -> -1.0
            else -> if (raw >= 0) 1.0 else -1.0
        }
        // A categoria da Pluggy ajuda a reconhecer transferências próprias e aplicações
        return Flow(sourceId, date.toString(), sign * amount, listOfNotNull(t.description, t.category, t.operationType?.lowercase()).joinToString(" · "), t.category.orEmpty())
    }

    /**
     * Aporte (+) ou resgate (−) numa caixinha/investimento.
     * Na Nubank as movimentações costumam vir como TRANSFER, às vezes sem movementType
     * e com netAmount zerado; antes isso era descartado e os aportes/resgates antigos sumiam.
     */
    /** Fechamento da fatura mais recente, para o cartão que não manda o fechamento na conta. */
    internal fun latestBillClose(bills: List<PBill>): LocalDate? =
        bills.filter { it.billClosingDate != null }.maxByOrNull { it.dueDate.orEmpty() }
            // Vem como meia-noite UTC: converter para o fuso daria o dia anterior
            ?.let { runCatching { LocalDate.parse(it.billClosingDate!!.take(10)) }.getOrNull() }

    internal fun investmentFlow(t: PInvTx, sourceId: String): Flow? {
        val date = toLocalDate(t.date) ?: toLocalDate(t.tradeDate) ?: return null
        val raw = listOfNotNull(t.netAmount, t.amount).firstOrNull { abs(it) > 0.005 }
            ?: t.value?.let { v -> v * (t.quantity?.takeIf { it > 0 } ?: 1.0) }?.takeIf { abs(it) > 0.005 }
            ?: return null
        val type = t.type.orEmpty().uppercase()
        val movement = t.movementType.orEmpty().uppercase()
        val desc = t.description.orEmpty().lowercase()
        val sign = when {
            type == "BUY" -> 1.0
            type == "SELL" || type == "TAX" -> -1.0
            movement == "CREDIT" -> 1.0
            movement == "DEBIT" -> -1.0
            raw < 0 -> -1.0
            listOf("resgat", "retir", "saque", "saída", "saida").any { it in desc } -> -1.0
            listOf("aplica", "aporte", "depósit", "deposit", "guardad", "entrada").any { it in desc } -> 1.0
            else -> return null
        }
        return Flow(sourceId, date.toString(), sign * abs(raw), t.description.orEmpty())
    }

    suspend fun testCredentials(c: Credentials) = PluggyClient(c).auth()

    /** Busca automaticamente as conexões da aplicação. null = a Pluggy não liberou essa busca; vazio = acesso pessoal do Passport, que não lista conexões. */
    suspend fun discoverItems(c: Credentials): List<ItemRef>? =
        runCatching { PluggyClient(c).listItems() }.getOrNull()
            ?.map { ItemRef(it.id.lowercase(), it.connector?.name.orEmpty()) }
            ?.distinctBy { it.id }

    /**
     * @param refreshOlderThan pede atualização ao banco para itens cuja última atualização
     * seja mais antiga que isso. Duration.ZERO = sempre pedir.
     * @param previous última busca salva: se nenhum banco tiver novidade desde ela, é reaproveitada
     * sem baixar tudo de novo. null = sempre baixar.
     */
    suspend fun sync(
        creds: Credentials,
        items: List<ItemRef>,
        refreshOlderThan: Duration,
        previous: SyncData? = null,
        progress: (String) -> Unit,
    ): SyncData = coroutineScope {
        val client = PluggyClient(creds)
        val today = LocalDate.now(ZONE)
        val windowStart = YearMonth.from(today).minusMonths(6).atDay(1)
        val warnings = mutableListOf<String>()

        progress("Conectando à Pluggy…")
        client.auth()
        val cdi = async { runCatching { BcbClient.cdiAnnual() }.getOrNull() }

        // 1) Pede dados novos aos bancos quando estiverem velhos
        val now = Instant.now()
        val stale = items.filter { ref ->
            val item = runCatching { client.item(ref.id) }.getOrNull() ?: return@filter false
            val last = item.lastUpdatedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
            item.status != "UPDATING" && (last == null || Duration.between(last, now) >= refreshOlderThan)
        }
        // A Pluggy pode recusar o pedido (sem atualização sob demanda no plano): aí fica o último dado
        // dela, sem aviso, e a data dos dados aparece no topo.
        val asked = if (stale.isEmpty()) emptyList() else {
            progress("Pedindo dados novos aos bancos…")
            stale.filter { ref -> runCatching { client.requestUpdate(ref.id) }.isSuccess }
        }
        if (asked.isNotEmpty()) {
            // Espera os bancos por no máximo 45 s; quem não responder fica com o último dado da Pluggy.
            val waitStart = Instant.now()
            progress("Aguardando os bancos responderem…")
            while (Duration.between(waitStart, Instant.now()) < BANK_WAIT) {
                delay(3_000)
                val busy = items.any { ref ->
                    runCatching { client.item(ref.id) }.getOrNull()?.status == "UPDATING"
                }
                if (!busy) break
            }
        }

        // 2) Nenhum banco com novidade desde a última busca: usa o que já está salvo
        if (previous != null && canReuse(previous, items, windowStart, today)) {
            val current = items.map { ref -> runCatching { client.item(ref.id) }.getOrNull() }
            if (nothingNew(previous, current)) {
                return@coroutineScope previous.copy(
                    fetchedAt = Instant.now().toString(),
                    cdiAnnual = cdi.await() ?: previous.cdiAnnual,
                )
            }
        }

        // 3) Baixa tudo
        var complete = true
        val itemInfos = mutableListOf<ItemInfo>()
        val sources = mutableListOf<Source>()
        val cards = mutableListOf<CardInfo>()
        val cardTxs = mutableListOf<Tx>()
        val cardPayments = mutableListOf<Tx>()
        val flows = mutableListOf<Flow>()
        // Nome do titular para o "Olá" e o avatar: identidade da Pluggy ou, se não vier, o dono de uma conta.
        var ownerName: String? = null

        for (ref in items) {
            val item = client.item(ref.id)
            val institution = ref.label.ifBlank { item.connector?.name ?: "Banco" }
            progress("Lendo $institution…")
            itemInfos += ItemInfo(ref.id, institution, item.status, item.lastUpdatedAt)
            if (item.status == "LOGIN_ERROR" || item.status == "OUTDATED" || item.status == "WAITING_USER_INPUT") {
                warnings += "$institution: conexão precisa de atenção no Pluggy Passport (${item.status})."
            }

            if (ownerName == null) {
                ownerName = runCatching { client.identity(ref.id).fullName }.getOrNull()?.takeIf { it.isNotBlank() }
            }
            for (a in client.accounts(ref.id)) {
                if (ownerName == null) ownerName = a.owner?.takeIf { it.isNotBlank() }
                val to = today.plusDays(1)
                if (a.type == "CREDIT") {
                    val name = a.marketingName ?: a.name ?: "Cartão"
                    sources += Source(a.id, ref.id, institution, name, SourceKind.CREDIT_CARD, a.balance ?: 0.0)
                    cards += CardInfo(
                        sourceId = a.id,
                        institution = institution,
                        name = name,
                        creditLimit = a.creditData?.creditLimit,
                        available = a.creditData?.availableCreditLimit,
                        billBalance = abs(a.balance ?: 0.0),
                        closeDate = (toLocalDate(a.creditData?.balanceCloseDate)
                            ?: latestBillClose(runCatching { client.bills(a.id) }.getOrDefault(emptyList())))?.toString(),
                        dueDate = toLocalDate(a.creditData?.balanceDueDate)?.toString(),
                    )
                    val txs = client.transactions(a.id, windowStart, to)
                    cardTxs += txs.mapNotNull { cardExpense(it, a.id) }
                    cardPayments += txs.mapNotNull { cardPayment(it, a.id) }
                } else {
                    val kind = if (a.subtype == "SAVINGS_ACCOUNT") SourceKind.SAVINGS else SourceKind.CHECKING
                    val name = a.marketingName ?: a.name ?: "Conta"
                    sources += Source(a.id, ref.id, institution, name, kind, a.balance ?: 0.0)
                    flows += client.transactions(a.id, windowStart, to).mapNotNull { bankFlow(it, a.id) }
                }
            }

            val investments = runCatching { client.investments(ref.id) }
                .onFailure {
                    complete = false
                    warnings += "$institution: não consegui ler investimentos/caixinhas."
                }
                .getOrDefault(emptyList())
            for (inv in investments) {
                // Bruto (igual ao app do banco); líquido guardado à parte
                val gross = inv.amount ?: inv.balance ?: 0.0
                val net = inv.balance ?: inv.amountWithdrawal ?: gross
                val invFlows = runCatching { client.investmentTransactions(inv.id) }
                    .onFailure { complete = false }
                    .getOrNull()
                    ?.mapNotNull { investmentFlow(it, inv.id) }
                    ?.filter { !LocalDate.parse(it.date).isBefore(windowStart) }
                    .orEmpty()
                val emptied = inv.status == "TOTAL_WITHDRAWAL" || gross <= 0.005
                // Zerada e sem movimento na janela: não interessa nem para o histórico
                if (emptied && invFlows.isEmpty()) continue
                val cdiPct = inv.rate?.takeIf { inv.rateType.orEmpty().uppercase() in setOf("CDI", "SELIC") }
                sources += Source(
                    id = inv.id,
                    itemId = ref.id,
                    institution = institution,
                    name = inv.name ?: "Investimento",
                    kind = SourceKind.INVESTMENT,
                    balance = if (emptied) 0.0 else gross,
                    netBalance = if (emptied) 0.0 else net,
                    rate = RateInfo(cdiPercent = cdiPct, annualRate = inv.annualRate, lastMonthRate = inv.lastMonthRate),
                    historyOnly = emptied,
                )
                flows += invFlows
            }
        }

        SyncData(
            fetchedAt = Instant.now().toString(),
            windowStart = windowStart.toString(),
            items = itemInfos,
            sources = sources,
            cards = cards,
            cardTxs = cardTxs,
            cardPayments = cardPayments,
            flows = flows,
            cdiAnnual = cdi.await(),
            warnings = warnings,
            ownerName = ownerName,
            complete = complete,
        )
    }

    /**
     * A busca salva serve para hoje? Precisa ser completa, dos mesmos bancos, da mesma janela e do mesmo dia:
     * a primeira busca do dia sempre baixa, porque a janela avança e lançamentos com data futura passam a valer.
     */
    internal fun canReuse(previous: SyncData, items: List<ItemRef>, windowStart: LocalDate, today: LocalDate): Boolean =
        previous.complete && previous.cardPayments != null &&
            previous.windowStart == windowStart.toString() &&
            toLocalDate(previous.fetchedAt) == today &&
            previous.items.map { it.id } == items.map { it.id }

    /** Nenhum banco mudou de data ou de situação desde [previous]. Na dúvida (sem resposta ou sem data), é false. */
    internal fun nothingNew(previous: SyncData, current: List<PItem?>): Boolean =
        previous.items.size == current.size && previous.items.zip(current).all { (old, new) ->
            new?.lastUpdatedAt != null && new.lastUpdatedAt == old.lastUpdatedAt && new.status == old.status
        }
}
