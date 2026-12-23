package com.matheus.patrimonio.domain

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

/** Gasto de uma categoria: mês atual e média dos meses completos anteriores. */
data class CategorySpend(val name: String, val thisMonth: Double, val avgMonthly: Double)

/**
 * Assinatura ou conta que se repete no cartão.
 * @param monthly mediana do total por mês (uma cobrança fora do padrão não distorce).
 * @param active false quando a última cobrança já passou de um ciclo mensal (provável cancelamento).
 * @param key identifica a assinatura entre uma atualização e outra (o texto do banco muda).
 * @param cancelled marcada por você como cancelada e sem cobrança nova desde então.
 */
data class Recurring(
    val name: String,
    val monthly: Double,
    val months: Int,
    val lastCharge: LocalDate,
    val active: Boolean,
    val key: String = name,
    val cancelled: Boolean = false,
)

data class BigPurchase(val date: LocalDate, val name: String, val amount: Double, val category: String)

data class MonthFlow(val month: YearMonth, val income: Double, val accountOut: Double, val card: Double)

data class Insights(
    val cardByCategory: List<CategorySpend>,
    val accountByCategory: List<CategorySpend>,
    val topMerchants: List<Pair<String, Double>>,
    val biggestPurchases: List<BigPurchase>,
    /** Sem as canceladas, que ficam em [cancelled]. */
    val recurring: List<Recurring>,
    val cancelled: List<Recurring>,
    val dailyPaceNow: Double,
    val dailyPaceAvg: Double?,
    val weekendShare: Double?,
    val monthFlows: List<MonthFlow>,
    val pastMonths: Int,
)

/**
 * Agregados dos extratos para dar contexto à IA. Só cartão leva nome de estabelecimento;
 * na conta (Pix, boletos) vão só categorias, para não mandar nomes de pessoas.
 */
object InsightsCalc {

    /** @param cancelledSubs ver [LocalState.cancelledSubs]. */
    fun compute(sync: SyncData, today: LocalDate, cancelledSubs: Map<String, String> = emptyMap()): Insights {
        val month = YearMonth.from(today)
        val windowStart = runCatching { LocalDate.parse(sync.windowStart) }.getOrElse { today.minusMonths(6) }
        val card = sync.cardTxs.mapNotNull { t -> runCatching { t to LocalDate.parse(t.date) }.getOrNull() }
            .filter { !it.second.isAfter(today) }
        val firstCard = card.minOfOrNull { YearMonth.from(it.second) }
        val classified = CashFlow.classify(sync.flows, sync.sources)
        val expenses = classified.filter { it.cls == FlowClass.EXPENSE }
        val incomes = classified.filter { it.cls == FlowClass.INCOME }
        val firstFlow = classified.minOfOrNull { YearMonth.from(it.date) }

        val past = (6 downTo 1).map { month.minusMonths(it.toLong()) }
            .filter { !it.atDay(1).isBefore(windowStart.withDayOfMonth(1)) }
            .filter { ym -> (firstCard != null && !ym.isBefore(firstCard)) || (firstFlow != null && !ym.isBefore(firstFlow)) }
        val n = past.size

        fun <T> byCategory(items: List<T>, ym: (T) -> YearMonth, cat: (T) -> String, value: (T) -> Double): List<CategorySpend> {
            val now = items.filter { ym(it) == month }.groupBy(cat).mapValues { (_, l) -> l.sumOf(value) }
            val before = items.filter { ym(it) in past }.groupBy(cat).mapValues { (_, l) -> l.sumOf(value) / n.coerceAtLeast(1) }
            return (now.keys + before.keys).map { k -> CategorySpend(k, now[k] ?: 0.0, if (n > 0) before[k] ?: 0.0 else 0.0) }
                .filter { it.thisMonth > 0.5 || it.avgMonthly > 0.5 }
                .sortedByDescending { maxOf(it.thisMonth, it.avgMonthly) }
        }

        val cardByCat = byCategory(card, { YearMonth.from(it.second) }, { categoryPt(it.first.category) }, { it.first.amount })
        val accByCat = byCategory(expenses, { YearMonth.from(it.date) }, { accountCategory(it.flow) }, { abs(it.flow.amount) })

        val thisMonthCard = card.filter { YearMonth.from(it.second) == month }
        val topMerchants = thisMonthCard.groupBy { merchant(it.first.description) }
            .mapValues { (_, l) -> l.sumOf { it.first.amount } }
            .filter { it.value > 0.5 && it.key.isNotBlank() }
            .toList().sortedByDescending { it.second }.take(10)
        val biggest = thisMonthCard.filter { it.first.amount > 0 }.sortedByDescending { it.first.amount }.take(5)
            .map { BigPurchase(it.second, merchant(it.first.description), it.first.amount, categoryPt(it.first.category)) }

        val (cancelled, recurring) = recurring(card, today, cancelledSubs).partition { it.cancelled }

        val dom = today.dayOfMonth
        val spentNow = thisMonthCard.sumOf { it.first.amount } + expenses.filter { YearMonth.from(it.date) == month }.sumOf { abs(it.flow.amount) }
        val pastTotal = card.filter { YearMonth.from(it.second) in past }.sumOf { it.first.amount } +
            expenses.filter { YearMonth.from(it.date) in past }.sumOf { abs(it.flow.amount) }
        val pastDays = past.sumOf { it.lengthOfMonth() }
        val recentCard = card.filter { YearMonth.from(it.second) in past || YearMonth.from(it.second) == month }.filter { it.first.amount > 0 }
        val total = recentCard.sumOf { it.first.amount }
        val weekend = recentCard.filter { it.second.dayOfWeek.value >= 6 }.sumOf { it.first.amount }

        val flows = (past + month).map { ym ->
            MonthFlow(
                ym,
                incomes.filter { YearMonth.from(it.date) == ym }.sumOf { it.flow.amount },
                expenses.filter { YearMonth.from(it.date) == ym }.sumOf { abs(it.flow.amount) },
                card.filter { YearMonth.from(it.second) == ym }.sumOf { it.first.amount },
            )
        }

        return Insights(
            cardByCategory = cardByCat,
            accountByCategory = accByCat,
            topMerchants = topMerchants,
            biggestPurchases = biggest,
            recurring = recurring.take(12),
            cancelled = cancelled,
            dailyPaceNow = spentNow / dom,
            dailyPaceAvg = if (pastDays > 0) pastTotal / pastDays else null,
            weekendShare = if (total > 0) weekend / total else null,
            monthFlows = flows,
            pastMonths = n,
        )
    }

    /** Serviços conhecidos: o banco muda o texto a cada cobrança ("Dm *spotify", "Spotify P4a7a"), então agrupo pelo nome. */
    private val knownServices = listOf(
        "anthropic|\\bclaude\\b" to "Claude",
        "openai|chatgpt" to "ChatGPT / Codex",
        "spotify" to "Spotify",
        "youtube" to "YouTube Premium",
        "google one" to "Google One",
        "netflix" to "Netflix",
        "disney ?(plus|\\+)" to "Disney+",
        "\\bhbo|max\\.com" to "HBO Max",
        "prime video|amazon ?prime" to "Amazon Prime",
        "apple\\.com|icloud" to "Apple",
        "globoplay" to "Globoplay",
        "deezer" to "Deezer",
        "github" to "GitHub",
        "claro pgto" to "Claro",
    ).map { (pattern, name) -> Regex(pattern) to name }

    private fun knownService(description: String): String? {
        val d = description.lowercase()
        return knownServices.firstOrNull { it.first.containsMatchIn(d) }?.second
    }

    /**
     * Assinaturas e contas mensais no cartão. Parcelas e IOF ficam de fora: repetem, mas não são assinatura.
     * - Serviço conhecido: basta uma cobrança, com qualquer variação de valor (dólar, troca de plano).
     * - Categoria de assinatura: 2+ meses. Outros lugares: 3+ meses com valor parecido.
     * - Marcada como cancelada: continua cancelada até aparecer cobrança depois da última conhecida.
     *   Aí volta com uma cobrança só, mesmo com outro valor ou com o histórico antigo já fora da janela.
     */
    private fun recurring(card: List<Pair<Tx, LocalDate>>, today: LocalDate, cancelledSubs: Map<String, String>): List<Recurring> =
        card.filter { (t, _) ->
            t.amount > 0 && t.installmentNumber == null && Ledger.installment(t.description) == null &&
                !Regex("\\biof\\b").containsMatchIn(t.description.lowercase())
        }.groupBy { (t, _) -> knownService(t.description) ?: CashFlow.paymentKey(t.description) }
            .mapNotNull { (key, l) ->
                if (key.isBlank()) return@mapNotNull null
                val latest = l.maxByOrNull { it.second } ?: return@mapNotNull null
                val known = knownService(latest.first.description)
                val active = !latest.second.isBefore(today.minusDays(45))
                val totals = l.groupBy { YearMonth.from(it.second) }.map { (_, m) -> m.sumOf { it.first.amount } }.sorted()
                val cancelledAt = cancelledSubs[key]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                val cancelled = cancelledAt != null && !latest.second.isAfter(cancelledAt)
                if (known == null && cancelledAt != null) {
                    if (!active) return@mapNotNull null
                } else if (known == null) {
                    val subscription = Ledger.cardCategory(latest.first) == Category.SUBSCRIPTIONS
                    val similar = totals.last() <= totals.first() * (if (subscription) 1.6 else 1.3)
                    if (!active || !similar || totals.size < (if (subscription) 2 else 3)) return@mapNotNull null
                }
                val mid = totals.size / 2
                val median = if (totals.size % 2 == 1) totals[mid] else (totals[mid - 1] + totals[mid]) / 2
                Recurring(known ?: merchant(latest.first.description), median, totals.size, latest.second, active, key, cancelled)
            }.sortedWith(compareByDescending<Recurring> { it.active }.thenByDescending { it.monthly })

    /** Nome do estabelecimento sem número de parcela, cidade e lixo de maquininha. */
    fun merchant(description: String): String =
        description.substringBefore(" · ")
            .replace(Regex("(?i)\\bparcela\\s*\\d+\\s*/\\s*\\d+"), "")
            .replace(Regex("\\s*\\d{1,2}\\s*/\\s*\\d{1,2}\\s*$"), "")
            .replace(Regex("^(?i)(pg \\*|pag\\*|mp \\*|ifd\\*|ec \\*|pp\\*|dl\\*)"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
            .split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
            .take(40)

    private fun accountCategory(f: Flow): String {
        if (f.category.isNotBlank() && !f.category.lowercase().startsWith("transfer")) return categoryPt(f.category)
        val d = f.description.lowercase()
        return when {
            "boleto" in d || "bank slip" in d -> "Boletos"
            "pix" in d -> "Pix enviados"
            "débito" in d || "debito" in d -> "Compras no débito"
            "saque" in d -> "Saques"
            "tarifa" in d -> "Tarifas bancárias"
            f.category.isNotBlank() -> categoryPt(f.category)
            else -> "Outras saídas"
        }
    }

    private val pt = mapOf(
        "food and drinks" to "Alimentação", "eating out" to "Restaurantes", "food delivery" to "Delivery",
        "groceries" to "Mercado", "shopping" to "Compras", "online shopping" to "Compras online",
        "electronics" to "Eletrônicos", "clothing" to "Roupas", "pet supplies and vet" to "Pet",
        "kids and toys" to "Crianças e brinquedos", "bookstore" to "Livraria", "sports goods" to "Artigos esportivos",
        "office supplies" to "Papelaria", "houseware" to "Casa e decoração",
        "digital services" to "Serviços digitais", "video streaming" to "Streaming de vídeo",
        "music streaming" to "Streaming de música", "gaming" to "Jogos", "services" to "Serviços",
        "telecommunications" to "Telefone e internet", "internet" to "Internet", "mobile" to "Celular", "tv" to "TV",
        "education" to "Educação", "online courses" to "Cursos online", "university" to "Faculdade", "school" to "Escola",
        "wellness and fitness" to "Bem-estar e academia", "gyms and fitness centers" to "Academia", "wellness" to "Bem-estar",
        "sports practice" to "Esportes", "tickets" to "Ingressos", "cinema, theater and concerts" to "Cinema, teatro e shows",
        "leisure" to "Lazer", "travel" to "Viagem", "airport and airlines" to "Passagens aéreas",
        "accommodation" to "Hospedagem", "bus tickets" to "Passagens de ônibus", "mileage programs" to "Milhas",
        "transportation" to "Transporte", "taxi and ride-hailing" to "Uber e táxi", "public transportation" to "Transporte público",
        "car rental" to "Aluguel de carro", "automotive" to "Carro", "gas stations" to "Combustível", "parking" to "Estacionamento",
        "tolls and in vehicle payment" to "Pedágio", "vehicle maintenance" to "Manutenção do carro",
        "vehicle ownership taxes and fees" to "IPVA e taxas do carro", "traffic tickets" to "Multas",
        "healthcare" to "Saúde", "pharmacy" to "Farmácia", "dentist" to "Dentista", "optometry" to "Ótica",
        "hospital clinics and labs" to "Clínicas e exames", "housing" to "Moradia", "rent" to "Aluguel",
        "utilities" to "Contas da casa", "water" to "Água", "electricity" to "Luz", "gas" to "Gás",
        "mortgage" to "Financiamento imobiliário", "urban land and building tax" to "IPTU",
        "insurance" to "Seguros", "life insurance" to "Seguro de vida", "health insurance" to "Plano de saúde",
        "vehicle insurance" to "Seguro do carro", "home insurance" to "Seguro residencial",
        "taxes" to "Impostos", "income taxes" to "Imposto de renda", "bank fees" to "Tarifas bancárias",
        "account fees" to "Tarifas da conta", "credit card fees" to "Tarifas do cartão",
        "donations" to "Doações", "gambling" to "Apostas", "online bet" to "Apostas online", "lottery" to "Loteria",
        "loans and financing" to "Empréstimos", "interests charged" to "Juros pagos",
        "late payment and overdraft costs" to "Atraso e cheque especial", "cashback" to "Cashback",
        "alimony" to "Pensão", "other" to "Outros",
    )

    fun categoryPt(raw: String): String {
        if (raw.isBlank()) return "Sem categoria"
        return pt[raw.trim().lowercase()] ?: raw.trim()
    }
}
