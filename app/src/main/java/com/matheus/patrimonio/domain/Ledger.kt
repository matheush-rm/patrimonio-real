package com.matheus.patrimonio.domain

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.max

/** Para que lado a categoria conta: entrada, saída ou movimento neutro (entre suas contas, fatura). */
enum class CategoryType { INCOME, EXPENSE, NEUTRAL }

/**
 * Categorias do app. O ícone e a cor ficam na camada de UI (CategoryStyle); aqui só nome e tipo.
 * A ordem define o desempate quando dois totais são iguais.
 */
enum class Category(val label: String, val type: CategoryType) {
    // Saídas
    RESTAURANTS("Restaurantes e bares", CategoryType.EXPENSE),
    DELIVERY("Delivery", CategoryType.EXPENSE),
    GROCERIES("Mercado", CategoryType.EXPENSE),
    TRANSPORT("Transporte", CategoryType.EXPENSE),
    CAR("Carro", CategoryType.EXPENSE),
    HOUSING("Moradia", CategoryType.EXPENSE),
    BILLS("Contas da casa", CategoryType.EXPENSE),
    HEALTH("Saúde", CategoryType.EXPENSE),
    WELLNESS("Bem-estar e academia", CategoryType.EXPENSE),
    SHOPPING("Compras", CategoryType.EXPENSE),
    CLOTHING("Roupas", CategoryType.EXPENSE),
    ELECTRONICS("Eletrônicos", CategoryType.EXPENSE),
    HOME("Casa e decoração", CategoryType.EXPENSE),
    PET("Pet", CategoryType.EXPENSE),
    SUBSCRIPTIONS("Assinaturas e streaming", CategoryType.EXPENSE),
    EDUCATION("Educação", CategoryType.EXPENSE),
    LEISURE("Lazer", CategoryType.EXPENSE),
    TRAVEL("Viagem", CategoryType.EXPENSE),
    INSURANCE("Seguros", CategoryType.EXPENSE),
    TAXES("Impostos", CategoryType.EXPENSE),
    FEES("Tarifas e juros", CategoryType.EXPENSE),
    LOANS("Empréstimos", CategoryType.EXPENSE),
    DONATIONS("Doações", CategoryType.EXPENSE),
    BETS("Apostas", CategoryType.EXPENSE),
    PIX_OUT("Pix e transferências", CategoryType.EXPENSE),
    BOLETOS("Boletos", CategoryType.EXPENSE),
    WITHDRAWAL("Saques", CategoryType.EXPENSE),
    SERVICES("Serviços", CategoryType.EXPENSE),
    OTHER_EXPENSE("Outros gastos", CategoryType.EXPENSE),

    // Entradas
    SALARY("Salário", CategoryType.INCOME),
    TRANSFER_IN("Pix e transferências recebidos", CategoryType.INCOME),
    YIELD("Rendimentos", CategoryType.INCOME),
    REFUND("Estornos e cashback", CategoryType.INCOME),
    BENEFITS("Benefícios e auxílios", CategoryType.INCOME),
    OTHER_INCOME("Outras entradas", CategoryType.INCOME),

    // Neutras
    INTERNAL("Entre suas contas", CategoryType.NEUTRAL),
    CARD_BILL("Pagamento de fatura", CategoryType.NEUTRAL),
}

enum class EntryOrigin { CARD, ACCOUNT }

/**
 * Uma linha do extrato geral.
 * @param amount do ponto de vista do seu bolso: positivo = entrou, negativo = saiu.
 */
data class Entry(
    val date: LocalDate,
    val amount: Double,
    val title: String,
    val rawDescription: String,
    val category: Category,
    val origin: EntryOrigin,
    val institution: String,
    val sourceName: String,
    /** "2/5" quando é parcela. */
    val installment: String? = null,
    /** Compra do cartão que gerou a linha (para filtrar o extrato por fatura). */
    val tx: Tx? = null,
) {
    val counts: Boolean get() = category.type != CategoryType.NEUTRAL
}

data class CategoryTotal(val category: Category, val total: Double, val avgMonthly: Double, val count: Int)

data class MonthTotals(val month: YearMonth, val income: Double, val expense: Double, val partial: Boolean = false) {
    val net: Double get() = income - expense
}

data class MonthSummary(
    val month: YearMonth,
    val isCurrent: Boolean,
    /** Dias já vividos do mês (o mês inteiro se já passou). */
    val daysElapsed: Int,
    val income: Double,
    val expense: Double,
    val cardExpense: Double,
    val accountExpense: Double,
    val expenseByCategory: List<CategoryTotal>,
    val incomeByCategory: List<CategoryTotal>,
    /** Gasto acumulado dia a dia (índice 0 = dia 1) até [daysElapsed]. */
    val cumulative: List<Double>,
    /** Média dos meses anteriores do gasto acumulado em cada dia do mês. */
    val avgCumulative: List<Double>?,
    val avgIncome: Double?,
    val avgExpense: Double?,
    val pastMonths: Int,
    val biggestExpenses: List<Entry>,
    val topMerchants: List<Pair<String, Double>>,
    val entryCount: Int,
) {
    val net: Double get() = income - expense
    val savingsRate: Double? get() = if (income > 0.5) net / income else null
    val dailyAvg: Double get() = expense / daysElapsed.coerceAtLeast(1)
}

data class FinanceView(
    val today: LocalDate,
    /** Mais recente primeiro. */
    val entries: List<Entry>,
    /** Meses com dados, do mais antigo para o atual. */
    val months: List<YearMonth>,
    val history: List<MonthTotals>,
)

object Ledger {

    /** Junta cartão e conta num extrato só, já categorizado. Movimentos de caixinhas/investimentos ficam de fora (são o outro lado das transferências). */
    fun build(sync: SyncData, state: LocalState, today: LocalDate): FinanceView {
        val byId = sync.sources.associateBy { it.id }
        val entries = mutableListOf<Entry>()

        for (t in sync.cardTxs) {
            val date = runCatching { LocalDate.parse(t.date) }.getOrNull() ?: continue
            if (date.isAfter(today)) continue
            val src = byId[t.sourceId]
            val cat = cardCategory(t)
            entries += Entry(
                date = date,
                amount = -t.amount,
                title = InsightsCalc.merchant(t.description).ifBlank { "Compra no cartão" },
                rawDescription = t.description,
                category = cat,
                origin = EntryOrigin.CARD,
                institution = src?.institution.orEmpty(),
                sourceName = src?.name ?: "Cartão",
                installment = t.installmentNumber?.let { "$it/${t.totalInstallments}" } ?: installment(t.description),
                tx = t,
            )
        }

        val classified = CashFlow.classify(sync.flows, sync.sources)
        val salary = state.salary?.takeIf { it > 0 }
        val salaryDay = state.salaryDay
        val incomes = classified.filter { it.cls == FlowClass.INCOME }
        val salaryTxs: Set<ClassifiedFlow> = if (salary != null && salaryDay != null) {
            incomes.map { YearMonth.from(it.date) }.distinct()
                .mapNotNull { CashFlow.findSalary(incomes, it, salary, salaryDay) }.toSet()
        } else emptySet()

        for (cf in classified) {
            val src = byId[cf.flow.sourceId] ?: continue
            if (src.kind == SourceKind.INVESTMENT || src.kind == SourceKind.CREDIT_CARD) continue
            if (cf.date.isAfter(today)) continue
            val desc = cf.flow.description
            val cat = when (cf.cls) {
                FlowClass.INTERNAL -> Category.INTERNAL
                FlowClass.CARD_PAYMENT -> Category.CARD_BILL
                FlowClass.YIELD -> Category.YIELD
                FlowClass.INCOME -> if (cf in salaryTxs) Category.SALARY else categorize(cf.flow.category, desc, expense = false)
                FlowClass.EXPENSE -> categorize(cf.flow.category, desc, expense = true)
            }
            entries += Entry(
                date = cf.date,
                amount = cf.flow.amount,
                title = accountTitle(desc, cat),
                rawDescription = desc.substringBefore(" · "),
                category = cat,
                origin = EntryOrigin.ACCOUNT,
                institution = src.institution,
                sourceName = src.name,
            )
        }

        val sorted = entries.sortedWith(compareByDescending<Entry> { it.date }.thenBy { it.amount })
        val current = YearMonth.from(today)
        val first = sorted.minOfOrNull { YearMonth.from(it.date) } ?: current
        val months = generateSequence(first) { it.plusMonths(1) }.takeWhile { !it.isAfter(current) }.toList()
        val history = months.map { ym ->
            val l = sorted.filter { YearMonth.from(it.date) == ym }
            MonthTotals(ym, incomeOf(l), expenseOf(l), partial = ym == current)
        }
        return FinanceView(today, sorted, months, history)
    }

    /** Categoria de uma compra do cartão. Estorno abate o gasto da própria categoria; cashback é entrada. */
    fun cardCategory(t: Tx): Category {
        val cat = categorize(t.category, t.description, expense = true)
        return if (t.amount < 0 && (cat == Category.OTHER_EXPENSE || cat == Category.REFUND || "cashback" in t.category.lowercase())) Category.REFUND else cat
    }

    fun incomeOf(l: List<Entry>): Double = l.filter { it.category.type == CategoryType.INCOME }.sumOf { it.amount }

    /** Saídas líquidas: estornos de uma categoria de gasto abatem o gasto. */
    fun expenseOf(l: List<Entry>): Double = l.filter { it.category.type == CategoryType.EXPENSE }.sumOf { -it.amount }

    fun summary(view: FinanceView, month: YearMonth): MonthSummary {
        val today = view.today
        val isCurrent = month == YearMonth.from(today)
        val days = if (isCurrent) today.dayOfMonth else month.lengthOfMonth()
        val inMonth = view.entries.filter { YearMonth.from(it.date) == month }
        val past = view.months.filter { it.isBefore(month) }.takeLast(6)
            .filter { ym -> view.entries.any { YearMonth.from(it.date) == ym } }
        val n = past.size
        val pastEntries = view.entries.filter { YearMonth.from(it.date) in past }

        fun totals(type: CategoryType, sign: Double): List<CategoryTotal> {
            val now = inMonth.filter { it.category.type == type }.groupBy { it.category }
            val before = pastEntries.filter { it.category.type == type }.groupBy { it.category }
            return (now.keys + before.keys).map { c ->
                CategoryTotal(
                    c,
                    now[c].orEmpty().sumOf { it.amount * sign },
                    if (n > 0) before[c].orEmpty().sumOf { it.amount * sign } / n else 0.0,
                    now[c].orEmpty().size,
                )
            }.filter { it.total > 0.5 || it.avgMonthly > 0.5 }
                .sortedWith(compareByDescending<CategoryTotal> { it.total }.thenByDescending { it.avgMonthly })
        }

        fun cumulativeOf(l: List<Entry>, ym: YearMonth, upTo: Int): List<Double> {
            val byDay = DoubleArray(ym.lengthOfMonth() + 1)
            l.filter { it.category.type == CategoryType.EXPENSE }.forEach { byDay[it.date.dayOfMonth] += -it.amount }
            var acc = 0.0
            return (1..upTo).map { d -> acc += byDay[d]; acc }
        }

        val dim = month.lengthOfMonth()
        val avgCum = if (n == 0) null else {
            val curves = past.map { ym ->
                val c = cumulativeOf(pastEntries.filter { YearMonth.from(it.date) == ym }, ym, ym.lengthOfMonth())
                // Normaliza meses de tamanhos diferentes para o tamanho deste mês
                (1..dim).map { d -> c[((d.toDouble() / dim) * c.size).toInt().coerceIn(1, c.size) - 1] }
            }
            (0 until dim).map { i -> curves.sumOf { it[i] } / n }
        }

        val expenses = inMonth.filter { it.category.type == CategoryType.EXPENSE }
        val merchants = expenses.filter { it.origin == EntryOrigin.CARD }
            .groupBy { it.title }.mapValues { (_, l) -> l.sumOf { -it.amount } }
            .filter { it.value > 0.5 }.toList().sortedByDescending { it.second }.take(8)

        return MonthSummary(
            month = month,
            isCurrent = isCurrent,
            daysElapsed = days,
            income = incomeOf(inMonth),
            expense = expenseOf(inMonth),
            cardExpense = expenseOf(inMonth.filter { it.origin == EntryOrigin.CARD }),
            accountExpense = expenseOf(inMonth.filter { it.origin == EntryOrigin.ACCOUNT }),
            expenseByCategory = totals(CategoryType.EXPENSE, -1.0),
            incomeByCategory = totals(CategoryType.INCOME, 1.0),
            cumulative = cumulativeOf(inMonth, month, days),
            avgCumulative = avgCum,
            avgIncome = if (n > 0) past.sumOf { ym -> incomeOf(pastEntries.filter { YearMonth.from(it.date) == ym }) } / n else null,
            avgExpense = if (n > 0) past.sumOf { ym -> expenseOf(pastEntries.filter { YearMonth.from(it.date) == ym }) } / n else null,
            pastMonths = n,
            biggestExpenses = expenses.filter { it.amount < 0 }.sortedBy { it.amount }.take(5),
            topMerchants = merchants,
            entryCount = inMonth.size,
        )
    }

    // ------------------------------------------------------------ Categorização

    private fun has(s: String, vararg words: String) = words.any { it in s }

    /**
     * Categoria a partir da categoria da Pluggy (em inglês) e, se faltar, de palavras da descrição.
     * @param expense true para saídas; decide como tratar transferências e categorias ambíguas.
     */
    fun categorize(rawCategory: String, description: String, expense: Boolean): Category {
        val c = rawCategory.trim().lowercase()
        val d = description.lowercase()
        fromPluggy(c, expense)?.let { return it }
        fromDescription(d, expense)?.let { return it }
        return if (expense) Category.OTHER_EXPENSE else Category.OTHER_INCOME
    }

    private fun fromPluggy(c: String, expense: Boolean): Category? {
        if (c.isBlank()) return null
        if (!expense) return when {
            has(c, "salary", "retirement", "pension") -> Category.SALARY
            has(c, "cashback", "refund", "reversal") -> Category.REFUND
            has(c, "proceeds", "interest", "dividend") -> Category.YIELD
            has(c, "government aid", "benefit") -> Category.BENEFITS
            has(c, "transfer", "pix", "ted", "doc") -> Category.TRANSFER_IN
            else -> Category.OTHER_INCOME
        }
        return when {
            has(c, "food delivery") -> Category.DELIVERY
            has(c, "groceries") -> Category.GROCERIES
            has(c, "eating out", "food and drinks") -> Category.RESTAURANTS
            has(c, "taxi", "ride-hailing", "public transportation", "bicycle") -> Category.TRANSPORT
            has(c, "gas station", "parking", "toll", "vehicle", "automotive", "traffic ticket") -> Category.CAR
            has(c, "car rental", "airport", "airline", "accommodation", "accomodation", "lodging", "bus ticket", "mileage", "travel") -> Category.TRAVEL
            has(c, "transportation") -> Category.TRANSPORT
            has(c, "rent", "mortgage", "urban land", "housing") -> Category.HOUSING
            has(c, "water", "electricity", "utilities", "telecommunication", "internet", "mobile") || c == "gas" || c == "tv" -> Category.BILLS
            has(c, "insurance") -> Category.INSURANCE
            has(c, "pharmacy", "dentist", "optometry", "hospital", "health") -> Category.HEALTH
            has(c, "gym", "fitness", "wellness", "sports practice") -> Category.WELLNESS
            has(c, "pet") -> Category.PET
            has(c, "streaming", "digital services", "gaming") -> Category.SUBSCRIPTIONS
            has(c, "education", "course", "university", "school", "bookstore") -> Category.EDUCATION
            has(c, "tickets", "cinema", "theater", "concert", "leisure") -> Category.LEISURE
            has(c, "clothing") -> Category.CLOTHING
            has(c, "electronics") -> Category.ELECTRONICS
            has(c, "houseware") -> Category.HOME
            has(c, "shopping", "kids", "toys", "office supplies", "sports goods") -> Category.SHOPPING
            has(c, "income tax", "taxes", "tax on") -> Category.TAXES
            has(c, "fee", "interests charged", "late payment", "overdraft") -> Category.FEES
            has(c, "loan", "financing") -> Category.LOANS
            has(c, "donation") -> Category.DONATIONS
            has(c, "gambling", "bet", "lottery") -> Category.BETS
            has(c, "bank slip", "boleto") -> Category.BOLETOS
            has(c, "cash") && !has(c, "cashback") -> Category.WITHDRAWAL
            has(c, "transfer", "pix", "ted", "doc") -> Category.PIX_OUT
            has(c, "services") -> Category.SERVICES
            has(c, "cashback") -> Category.REFUND
            else -> null
        }
    }

    private fun fromDescription(d: String, expense: Boolean): Category? {
        if (!expense) return when {
            has(d, "salário", "salario", "folha", "pagto sal", "proventos") -> Category.SALARY
            has(d, "estorno", "cashback", "reembolso", "devolução", "devolucao") -> Category.REFUND
            has(d, "rendimento", "juros") -> Category.YIELD
            has(d, "pix", "ted", "doc", "transferência", "transferencia") -> Category.TRANSFER_IN
            else -> null
        }
        return when {
            has(d, "ifood", "ifd*", "rappi", "ze delivery", "zé delivery") -> Category.DELIVERY
            has(d, "uber", "99app", "99 pop", "cabify", "metrô", "metro ", "bilhete único") -> Category.TRANSPORT
            has(d, "posto", "shell", "ipiranga", "estapar", "sem parar", "conectcar") -> Category.CAR
            has(d, "supermerc", "mercado", "carrefour", "assai", "atacad", "pão de açúcar", "hortifruti") -> Category.GROCERIES
            has(d, "farmácia", "farmacia", "drogaria", "droga raia", "drogasil", "pague menos") -> Category.HEALTH
            has(d, "netflix", "spotify", "disney", "hbo", "max.com", "prime video", "amazon prime", "youtube", "apple.com", "google one", "deezer", "globoplay") -> Category.SUBSCRIPTIONS
            has(d, "smartfit", "smart fit", "academia", "gympass", "wellhub", "totalpass") -> Category.WELLNESS
            has(d, "restaurante", "lanchonete", "padaria", "burger", "pizza", "café", "cafe ") -> Category.RESTAURANTS
            has(d, "aluguel", "condomínio", "condominio") -> Category.HOUSING
            has(d, "enel", "sabesp", "cemig", "copel", "comgas", "claro", "vivo") -> Category.BILLS
            has(d, "iof", "tarifa", "anuidade", "juros") -> Category.FEES
            has(d, "darf", "imposto", "ipva", "iptu") -> Category.TAXES
            has(d, "boleto", "bank slip") -> Category.BOLETOS
            has(d, "saque") -> Category.WITHDRAWAL
            has(d, "pix", "ted", "doc", "transferência", "transferencia") -> Category.PIX_OUT
            has(d, "débito", "debito") -> Category.SHOPPING
            else -> null
        }
    }

    // ------------------------------------------------------------ Textos

    /** "Parcela 2/5" ou "… 02/05" no fim da descrição. */
    fun installment(description: String): String? {
        val d = description.substringBefore(" · ")
        val m = Regex("(?i)parcela\\s*(\\d{1,2})\\s*(?:/|de)\\s*(\\d{1,2})").find(d)
            ?: Regex("\\b(\\d{1,2})\\s*/\\s*(\\d{1,2})\\s*$").find(d)
            ?: return null
        val a = m.groupValues[1].toInt()
        val b = m.groupValues[2].toInt()
        return if (a in 1..b && b in 2..48) "$a/$b" else null
    }

    private val genericPrefix = Regex(
        "(?i)^(transfer[eê]ncia\\s+(enviada|recebida)(\\s+pelo\\s+pix)?|pix\\s+(enviado|recebido)|" +
            "pagamento\\s+(efetuado|de\\s+boleto(\\s+efetuado)?|recebido)|compra\\s+no\\s+d[eé]bito|" +
            "d[eé]bito\\s+em\\s+conta|ted\\s+(enviada|recebida)|doc\\s+(enviado|recebido))\\s*[-:]?\\s*"
    )
    private val lowerWords = setOf("de", "da", "do", "das", "dos", "e", "em", "a", "o")

    /**
     * Título legível para linhas da conta. O banco manda coisas como
     * "Transferência enviada pelo Pix|MTC LOCACOES E PE": fica só a contraparte ("Mtc Locacoes e Pe");
     * o tipo do movimento aparece pela categoria.
     */
    fun accountTitle(description: String, cat: Category): String {
        val base = description.substringBefore(" · ").trim().replace(Regex("\\s+"), " ")
        if (base.isBlank()) return cat.label
        val parts = base.split("|").map { it.trim() }.filter { it.isNotBlank() }
        var name = if (parts.size >= 2) parts.drop(1).joinToString(" ") else base
        name = name.replace(genericPrefix, "").trim().trimStart('-', ':', '|').trim()
        if (name.isBlank()) name = parts.firstOrNull()?.takeIf { it.isNotBlank() } ?: cat.label
        return titleCase(name).take(48)
    }

    fun titleCase(s: String): String =
        s.lowercase().split(" ").filter { it.isNotBlank() }.let { ws ->
            // Conectivos ficam minúsculos, menos no começo e no fim (o "A" de "S.A" cortado, por ex.)
            ws.mapIndexed { i, w -> if (i in 1 until ws.lastIndex && w in lowerWords) w else w.replaceFirstChar { it.uppercase() } }
        }.joinToString(" ")

    /** Maior gasto entre as linhas (positivo). */
    fun maxExpense(l: List<Entry>): Double = l.filter { it.category.type == CategoryType.EXPENSE }.maxOfOrNull { max(-it.amount, 0.0) } ?: 0.0
}
