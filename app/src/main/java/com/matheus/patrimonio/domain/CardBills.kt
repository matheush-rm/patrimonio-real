package com.matheus.patrimonio.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Gasto de uma categoria numa fatura (ou num recorte do cartão).
 * @param txs compras e estornos que formam o valor; parcelas futuras apontam para a compra parcelada.
 */
data class BillPart(val category: Category, val amount: Double, val txs: List<Tx> = emptyList())

/**
 * Uma fatura (de um cartão ou somando todos), montada com as compras do cartão.
 * O "saldo" que o banco manda para o cartão não serve aqui: em alguns bancos é o limite usado inteiro (com parcelas futuras).
 * @param parts gasto por categoria, maior primeiro (só categorias com saldo positivo).
 * @param adjustments estornos e créditos que não abatem uma categoria (negativo).
 */
data class Bill(
    val dueMonth: YearMonth,
    val total: Double,
    val parts: List<BillPart>,
    val adjustments: Double = 0.0,
)

data class CardBill(
    val card: CardInfo,
    val closeDate: LocalDate?,
    val dueDate: LocalDate?,
    val bill: Bill,
    /** Última fatura fechada (null se não houve). */
    val closed: ClosedBill? = null,
    /** Já pago adiantado: abate a fatura aberta e, se sobrar, as parcelas futuras. */
    val prepaid: Double = 0.0,
    /** Parcelas que caem depois da fatura aberta. */
    val future: Double = 0.0,
    /** Pago nos últimos dias: o saldo do banco pode ainda não ter descontado. */
    val recentPayments: Double = 0.0,
) {
    /** Fatura aberta já paga antes de fechar (sobra só o que foi comprado depois, até 5%). */
    val paidAhead: Boolean get() = prepaid > 0 && bill.total - prepaid <= bill.total * 0.05

    private val estimatedDue: Double get() = (closed?.remaining ?: 0.0) + max(bill.total - prepaid, 0.0)
    private val estimatedDebt: Double get() = (closed?.remaining ?: 0.0) + max(bill.total + future - prepaid, 0.0)

    /**
     * Dívida total do cartão. Vale o saldo do banco (limite usado: faturas não pagas + parcelas). A soma das
     * compras entra quando ele ainda está com a fatura que acabou de ser paga (bate com a dívida estimada +
     * o pagamento; na dúvida, vale o banco). Saldo zerado: o menor entre limite usado e a soma das compras.
     */
    val debt: Double
        get() {
            val balance = abs(card.billBalance)
            val stale = recentPayments > 0.01 &&
                abs(balance - (estimatedDebt + recentPayments)) <= recentPayments * 0.1
            if (stale) return estimatedDebt
            if (balance >= 0.01) return balance
            // Banco sem saldo (ex.: Inter): o limite usado é a dívida real; a estimativa pelas compras
            // pode sobrar uma parcela já paga quando falta o dia de fechamento. Fica com o menor.
            val used = limitUsed ?: return estimatedDebt
            return if (estimatedDebt < 0.01) used else min(used, estimatedDebt)
        }

    /** Limite total − disponível, quando o banco manda os dois. */
    private val limitUsed: Double?
        get() {
            val limit = card.creditLimit ?: return null
            val available = card.available ?: return null
            return (limit - available).takeIf { it > 0.01 }
        }

    /** Falta pagar agora, sem as parcelas futuras. */
    val due: Double get() = min(estimatedDue, debt)
}

/** Situação das faturas que vencem num mês, somando os cartões. */
enum class BillStatus { PAID, TO_PAY, OPEN, CLOSED, FUTURE }

data class CardBills(
    /** Primeiro mês de vencimento com fatura ainda aberta, somando o que vence nele em todos os cartões. */
    val current: Bill,
    val byCard: List<CardBill>,
    /** Próximas faturas, só com parcelas já contratadas (compras novas ainda vão entrar). */
    val upcoming: List<Bill>,
    /** Faturas já fechadas, da mais antiga para a mais recente (só meses com histórico completo). */
    val past: List<Bill> = emptyList(),
) {
    /** Fatura aberta + próximas, na ordem. */
    val months: List<Bill> get() = listOf(current) + upcoming

    /** Passadas + aberta + próximas, para navegar mês a mês. A aberta fica em [currentIndex]. */
    val timeline: List<Bill> get() = past + months
    val currentIndex: Int get() = past.size

    /** Falta pagar agora, sem as parcelas futuras. */
    val due: Double get() = byCard.sumOf { it.due }

    /** Dívida total: faturas não pagas + parcelas futuras. */
    val debt: Double get() = byCard.sumOf { it.debt }

    /** Paga só quando as faturas de todos os cartões daquele mês estão pagas. */
    fun status(month: YearMonth): BillStatus {
        val open = byCard.filter { it.bill.dueMonth == month && it.bill.total > 0.5 }
        val closed = byCard.mapNotNull { it.closed }.filter { it.dueMonth == month }
        return when {
            closed.any { it.remaining > 0.01 } -> BillStatus.TO_PAY
            open.size + closed.size > 0 && closed.all { it.settled } && open.all { it.paidAhead } -> BillStatus.PAID
            open.isNotEmpty() || month == current.dueMonth -> BillStatus.OPEN
            month.isBefore(current.dueMonth) -> BillStatus.CLOSED
            else -> BillStatus.FUTURE
        }
    }

    /** Tudo o que ainda vai cair nas faturas: a aberta mais as parcelas futuras, por categoria. */
    val all: Bill
        get() {
            val m = mutableMapOf<Category, Acc>()
            months.forEach { b -> b.parts.forEach { p -> m.getOrPut(p.category) { Acc() }.add(p.amount, p.txs) } }
            val parts = m.map { BillPart(it.key, it.value.amount, it.value.txs.toList()) }.sortedByDescending { it.amount }
            return Bill(upcoming.lastOrNull()?.dueMonth ?: current.dueMonth, months.sumOf { it.total }, parts, months.sumOf { it.adjustments })
        }
}

/** Soma de uma categoria e as transações que a formam (sem repetir). */
internal class Acc {
    var amount = 0.0
    val txs = LinkedHashSet<Tx>()
    fun add(v: Double, t: Collection<Tx>) { amount += v; txs += t }
}

object CardBillsCalc {

    private const val HORIZON = 12
    private const val PAST = 12

    /** Mês em que fecha a fatura que recebe uma compra feita em [d]. Compra no dia do fechamento vai para a próxima. */
    fun closeMonthOf(d: LocalDate, closeDay: Int?): YearMonth {
        val ym = YearMonth.from(d)
        if (closeDay == null) return ym
        val close = ym.atDay(min(closeDay, ym.lengthOfMonth()))
        return if (d.isBefore(close)) ym else ym.plusMonths(1)
    }

    private data class Inst(val number: Int, val total: Int)

    private fun installmentOf(t: Tx): Inst? {
        if (t.installmentNumber != null && t.totalInstallments != null) return Inst(t.installmentNumber, t.totalInstallments)
        val s = Ledger.installment(t.description) ?: return null
        val (a, b) = s.split("/").map { it.toInt() }
        return Inst(a, b)
    }

    /** @param closingDays dia de fechamento informado pelo usuário (id do cartão → dia), usado se o banco não mandar. */
    fun compute(sync: SyncData, today: LocalDate, closingDays: Map<String, Int> = emptyMap()): CardBills? {
        if (sync.cards.isEmpty()) return null
        val byCard = mutableListOf<CardBill>()
        // Por mês de vencimento: cartões que fecham em dias diferentes se juntam no mês em que são pagos
        val byDue = mutableMapOf<YearMonth, MutableMap<Category, Acc>>()
        // Fatura passada só entra se todos os cartões têm compras desde antes dela começar (senão viria pela metade)
        var coveredAfter: YearMonth? = null
        var allCovered = true
        var firstDue: YearMonth? = null
        val windowStart = runCatching { LocalDate.parse(sync.windowStart) }.getOrNull()
        // Por cartão: faturas fechadas, parcelas futuras e como ligar pagamentos a elas
        val closedByCard = mutableMapOf<String, List<Pair<YearMonth, Double>>>()
        val futureByCard = mutableMapOf<String, Double>()
        val settlers = mutableMapOf<String, (List<CardPaymentsCalc.Payment>) -> CardPaymentsCalc.Settlement>()

        for (card in sync.cards) {
            val close = card.closeDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val due = card.dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val closeDay = close?.dayOfMonth ?: closingDays[card.sourceId]?.takeIf { it in 1..31 }
            // Quantos meses depois do fechamento a fatura vence (fecha dia 3 e vence dia 10 = 0; fecha 25 e vence 5 = 1)
            val dueOffset: Long = when {
                close != null && due != null -> ChronoUnit.MONTHS.between(YearMonth.from(close), YearMonth.from(due)).coerceIn(0, 2)
                closeDay != null -> if (due != null && due.dayOfMonth > closeDay) 0 else 1
                else -> 1
            }
            val current = closeMonthOf(today, closeDay)
            val dueMonth = current.plusMonths(dueOffset)
            if (firstDue == null || dueMonth.isBefore(firstDue)) firstDue = dueMonth

            val bills = mutableMapOf<YearMonth, MutableMap<Category, Acc>>()
            fun add(ym: YearMonth, c: Category, v: Double, t: Tx) {
                bills.getOrPut(ym) { mutableMapOf() }.getOrPut(c) { Acc() }.add(v, listOf(t))
            }

            val txs = sync.cardTxs.filter { it.sourceId == card.sourceId }
                .mapNotNull { t -> runCatching { LocalDate.parse(t.date) }.getOrNull()?.let { it to t } }

            // Parcelas: cada compra parcelada vira um grupo; a parcela n cai n−n0 faturas depois da primeira vista.
            // Assim funciona tanto para banco que lança cada parcela no mês dela quanto para quem repete a data da compra.
            val (inst, single) = txs.partition { (_, t) -> t.amount > 0 && installmentOf(t) != null }
            single.forEach { (d, t) -> add(closeMonthOf(d, closeDay), Ledger.cardCategory(t), t.amount, t) }

            inst.groupBy { (_, t) ->
                val i = installmentOf(t)!!
                Triple(InsightsCalc.merchant(t.description).lowercase(), i.total, t.amount.roundToLong())
            }.forEach { (key, list) ->
                val total = key.second
                val seen = list.map { (d, t) -> Triple(installmentOf(t)!!.number, d, t) }.distinctBy { it.first }.sortedBy { it.first }
                val (n0, d0, _) = seen.first()
                val anchor = closeMonthOf(d0, closeDay)
                val cat = Ledger.cardCategory(seen.last().third)
                val last = seen.last().third
                seen.forEach { (n, _, t) -> add(anchor.plusMonths((n - n0).toLong()), cat, t.amount, t) }
                for (n in seen.last().first + 1..total) {
                    val ym = anchor.plusMonths((n - n0).toLong())
                    // Parcela que ainda não foi lançada: no extrato, aponta para a última parcela vista
                    // (a da última fatura fechada também conta: já venceu, o banco é que não lançou)
                    if (!ym.isBefore(current.minusMonths(1))) add(ym, cat, last.amount, last)
                }
            }

            val now = parts(bills[current].orEmpty())
            val total = max(bills[current].orEmpty().values.sumOf { it.amount }, 0.0)
            byCard += CardBill(
                card = card,
                closeDate = closeDay?.let { current.atDay(min(it, current.lengthOfMonth())) },
                dueDate = due?.let { dueMonth.atDay(min(it.dayOfMonth, dueMonth.lengthOfMonth())) },
                // Estornos/créditos soltos (categoria só com saldo negativo)
                bill = Bill(dueMonth, total, now, total - now.sumOf { it.amount }),
            )
            fun totalOf(ym: YearMonth) = max(bills[ym].orEmpty().values.sumOf { it.amount }, 0.0)
            // A primeira fatura da janela vem pela metade, então começa na seguinte
            val firstFull = windowStart?.let { closeMonthOf(it, closeDay).plusMonths(1) } ?: current
            val closed = (PAST downTo 1).map { current.minusMonths(it.toLong()) }
                .filter { !it.isBefore(firstFull) }.map { it to totalOf(it) }
            closedByCard[card.sourceId] = closed
            futureByCard[card.sourceId] = (1..HORIZON).sumOf { totalOf(current.plusMonths(it.toLong())) }
            settlers[card.sourceId] = { payments ->
                val lastDueMonth = dueMonth.minusMonths(1)
                CardPaymentsCalc.settle(
                    closed, payments,
                    // Sem dia de fechamento, a fatura é o mês civil: fecha na virada
                    closeDateOf = { ym -> if (closeDay == null) ym.plusMonths(1).atDay(1) else ym.atDay(min(closeDay, ym.lengthOfMonth())) },
                    lastDue = due?.let { lastDueMonth.atDay(min(it.dayOfMonth, lastDueMonth.lengthOfMonth())) },
                    lastDueMonth = lastDueMonth,
                    today = today,
                )
            }
            bills.forEach { (ym, m) ->
                val target = byDue.getOrPut(ym.plusMonths(dueOffset)) { mutableMapOf() }
                m.forEach { (c, v) -> target.getOrPut(c) { Acc() }.add(v.amount, v.txs) }
            }
            val firstClose = txs.minOfOrNull { it.first }?.let { closeMonthOf(it, closeDay).plusMonths(dueOffset) }
            if (firstClose == null) allCovered = false
            else if (coveredAfter == null || firstClose.isAfter(coveredAfter)) coveredAfter = firstClose
        }

        val payments = CardPaymentsCalc.byCard(sync, closedByCard.mapValues { it.value.lastOrNull()?.second ?: 0.0 }, today)
        for (i in byCard.indices) {
            val cb = byCard[i]
            val id = cb.card.sourceId
            val mine = payments[id].orEmpty()
            val s = settlers.getValue(id)(mine)
            byCard[i] = cb.copy(
                closed = s.closed,
                prepaid = min(s.credit, cb.bill.total + futureByCard.getValue(id)),
                future = futureByCard.getValue(id),
                recentPayments = mine.filter { !it.date.isBefore(today.minusDays(10)) }.sumOf { it.amount },
            )
        }

        val due0 = firstDue!!
        fun billOf(due: YearMonth): Bill {
            val m = byDue[due].orEmpty()
            val p = parts(m)
            val total = max(m.values.sumOf { it.amount }, 0.0)
            // Estornos/créditos soltos ficam nos ajustes
            return Bill(due, total, p, total - p.sumOf { it.amount })
        }
        val current = billOf(due0)
        val upcoming = (1..HORIZON).map { billOf(due0.plusMonths(it.toLong())) }
            .let { l -> l.take(l.indexOfLast { it.total > 0.5 } + 1) }
        val covered = coveredAfter
        val past = (PAST downTo 1).map { due0.minusMonths(it.toLong()) }
            .filter { allCovered && covered != null && it.isAfter(covered) }.map { billOf(it) }

        return CardBills(current = current, byCard = byCard, upcoming = upcoming, past = past)
    }

    /**
     * Gastos no cartão feitos no mês civil [month] (pela data da compra), por categoria.
     * Estornos abatem a própria categoria; o que sobra negativo vai para os ajustes.
     */
    fun spendByCategory(txs: List<Tx>, month: YearMonth): Bill {
        val m = mutableMapOf<Category, Acc>()
        txs.filter { it.date.startsWith(month.toString()) }.forEach { t ->
            m.getOrPut(Ledger.cardCategory(t)) { Acc() }.add(t.amount, listOf(t))
        }
        val p = parts(m)
        val total = max(m.values.sumOf { it.amount }, 0.0)
        return Bill(month, total, p, total - p.sumOf { it.amount })
    }

    private fun parts(m: Map<Category, Acc>): List<BillPart> =
        m.filter { it.value.amount > 0.5 }.map { BillPart(it.key, it.value.amount, it.value.txs.toList()) }
            .sortedWith(compareByDescending<BillPart> { it.amount }.thenBy { it.category.ordinal })
}
