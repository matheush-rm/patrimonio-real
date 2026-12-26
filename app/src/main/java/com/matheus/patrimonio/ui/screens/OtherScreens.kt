package com.matheus.patrimonio.ui.screens

import com.matheus.patrimonio.ui.APP_NAME
import com.matheus.patrimonio.domain.PersonName
import androidx.compose.animation.AnimatedVisibility
import com.matheus.patrimonio.ui.components.scribbleStroke
import com.matheus.patrimonio.ui.components.roughRoundRect
import com.matheus.patrimonio.ui.components.roughPill
import com.matheus.patrimonio.ui.components.roughCircle
import com.matheus.patrimonio.ui.components.LocalBoil
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import com.matheus.patrimonio.ui.theme.AppAccent
import com.matheus.patrimonio.ui.theme.AppearancePrefs
import com.matheus.patrimonio.ui.theme.ThemeMode
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.domain.SourceGroup
import com.matheus.patrimonio.domain.SourceGroups
import com.matheus.patrimonio.domain.SourceKind
import com.matheus.patrimonio.ui.AppViewModel
import com.matheus.patrimonio.ui.UiState
import com.matheus.patrimonio.ui.components.BubbleIcon
import com.matheus.patrimonio.ui.components.Fmt
import com.matheus.patrimonio.ui.components.GoalAmounts
import com.matheus.patrimonio.ui.components.HeaderStat
import com.matheus.patrimonio.ui.components.InfoDot
import com.matheus.patrimonio.ui.components.InfoSheet
import com.matheus.patrimonio.ui.components.ItemsEditor
import com.matheus.patrimonio.ui.components.Pill
import com.matheus.patrimonio.ui.components.ScribbleLoader
import com.matheus.patrimonio.ui.components.ScribbleProgress
import com.matheus.patrimonio.ui.components.SectionCard
import com.matheus.patrimonio.ui.components.TextEntryField
import com.matheus.patrimonio.ui.components.draftsFrom
import com.matheus.patrimonio.ui.components.draftsToItems
import com.matheus.patrimonio.ui.theme.Brand
import com.matheus.patrimonio.ui.theme.Negative
import com.matheus.patrimonio.ui.theme.Positive
import com.matheus.patrimonio.ui.theme.Warning
import kotlin.math.abs

private fun parseMoney(s: String): Double? =
    s.replace("R$", "").replace(" ", "").let { t ->
        if (t.contains(",")) t.replace(".", "").replace(",", ".") else t
    }.toDoubleOrNull()

private val FieldShape = RoundedCornerShape(20.dp)

/** Página do Pluggy Passport (antigo Meu Pluggy) onde ficam as credenciais e os Item IDs. */
private const val PASSPORT_API_URL = "https://passport.pluggy.ai/acesso-api"

/** Abre o Passport no navegador. */
@Composable
private fun PassportButton(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    OutlinedButton(
        // Sem navegador no aparelho o openUri lança exceção; não vale derrubar o app por isso.
        onClick = { runCatching { uriHandler.openUri(PASSPORT_API_URL) } },
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) { Text("Abrir Passport") }
}

@Composable
private fun ErrorBanner(ui: UiState, vm: AppViewModel, withAction: Boolean = true) {
    ui.error?.let { Banner(it, Negative, { vm.dismissError() }, if (withAction) errorAction(ui) { s -> vm.dismissError(); vm.go(s) } else null) }
}

/** Dica curta em cartão claro, no lugar das pílulas soltas das telas antigas. */
@Composable
private fun Hint(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

/** Botão principal flutuante em pílula na cor escolhida, no mesmo espírito do menu de baixo. */
@Composable
private fun FloatingAction(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.navigationBarsPadding().padding(bottom = 16.dp)
            .shadow(14.dp, shape).clip(shape)
            .background(Brush.linearGradient(Brand.gradient))
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Add, null, tint = Brand.on)
        Spacer(Modifier.width(8.dp))
        Text(label, color = Brand.on, style = MaterialTheme.typography.labelLarge)
    }
}

// ---------------------------------------------------------------- Configurar (primeiro uso)

@Composable
fun SetupScreen(ui: UiState, vm: AppViewModel) {
    // Três passos curtos: credenciais do Passport, bancos e salário (opcional)
    var step by rememberSaveable { mutableIntStateOf(0) }
    var clientId by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var drafts by remember { mutableStateOf(draftsFrom(ui.local.items, listOf("Nubank", "Inter"))) }
    var salary by remember { mutableStateOf(ui.local.salary?.let { String.format(Fmt.BR, "%.2f", it) } ?: "") }
    var salaryDay by remember { mutableStateOf(ui.local.salaryDay?.toString() ?: "") }
    val titles = listOf("Conecte a Pluggy", "Seus bancos", "Seu salário")

    fun finish(withSalary: Boolean) {
        if (withSalary) vm.setSalary(parseMoney(salary), salaryDay.toIntOrNull()) else vm.setSalary(null, null)
        vm.saveSetup(clientId, secret, drafts)
    }

    DetailScaffold(
        "Bem-vindo",
        "Passo ${step + 1} de 3",
        onBack = if (step > 0 && !ui.syncing) ({ step-- }) else null,
    ) {
        StepDots(step, titles)
        ErrorBanner(ui, vm, withAction = false)
        when (step) {
            0 -> SectionCard(titles[0], Icons.Filled.Lock) {
                Steps(
                    "Entre em passport.pluggy.ai e conecte seus bancos.",
                    "Em Acesso à API, escolha os bancos e crie o acesso.",
                    "Cole aqui o Client ID e o Client Secret. O Secret só aparece uma vez.",
                )
                Spacer(Modifier.height(12.dp))
                PassportButton(Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                TextEntryField(clientId, { clientId = it }, label = "Client ID", shape = FieldShape, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                TextEntryField(
                    secret, { secret = it }, label = "Client Secret", password = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = FieldShape, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Pill("Fica só neste aparelho", Positive, Positive.copy(alpha = 0.12f), leading = "🔒")
                Spacer(Modifier.height(16.dp))
                StepButton("Continuar", enabled = clientId.isNotBlank() && secret.isNotBlank()) { step = 1 }
            }
            1 -> SectionCard(
                titles[1], Icons.Filled.AccountBalance,
                info = "Cada banco tem um Item ID próprio. Se um banco não aparecer no Acesso à API, conecte-o no Passport e marque-o para compartilhar.",
            ) {
                Steps(
                    "No Passport, volte em Acesso à API → Conexões na API.",
                    "Copie o itemId de cada banco e cole aqui.",
                )
                Spacer(Modifier.height(12.dp))
                PassportButton(Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                ItemsEditor(drafts, { drafts = it })
                Spacer(Modifier.height(12.dp))
                // O acesso pessoal do Passport não lista as conexões pela API: precisa de ao menos um ID.
                val banksOk = draftsToItems(drafts).getOrNull().orEmpty().isNotEmpty()
                StepButton("Continuar", enabled = banksOk) { step = 2 }
            }
            else -> SectionCard(titles[2], Icons.Filled.Work) {
                Text(
                    "O valor líquido que cai na conta. Uso para prever quanto sobra no mês.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        salary, { salary = it },
                        label = { Text("Líquido (R$)") }, singleLine = true, shape = FieldShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.6f),
                    )
                    OutlinedTextField(
                        salaryDay, { t -> salaryDay = t.filter { it.isDigit() }.take(2) },
                        label = { Text("Dia") }, singleLine = true, shape = FieldShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                val salaryOk = (parseMoney(salary) ?: 0.0) > 0 && (salaryDay.toIntOrNull() ?: 0) in 1..31
                Spacer(Modifier.height(16.dp))
                StepButton(if (ui.syncing) null else "Conectar e começar", enabled = salaryOk && !ui.syncing) { finish(withSalary = true) }
                TextButton(
                    onClick = { finish(withSalary = false) },
                    enabled = !ui.syncing,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Pular por enquanto") }
                ui.syncStep?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

/** Bolinhas com o nome de cada passo; a do passo atual fica destacada. */
@Composable
private fun StepDots(step: Int, titles: List<String>) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        titles.forEachIndexed { i, t ->
            val on = i <= step
            Pill(
                "${i + 1}. $t",
                if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}

/** Instruções numeradas, uma linha cada. */
@Composable
private fun Steps(vararg lines: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEachIndexed { i, l ->
            Row(verticalAlignment = Alignment.Top) {
                Text("${i + 1}.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(20.dp))
                Text(l, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Botão principal do passo; sem texto mostra o carregando. */
@Composable
private fun StepButton(label: String?, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(50),
    ) {
        if (label == null) CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
        else Text(label)
    }
}

// ---------------------------------------------------------------- Metas

@Composable
fun GoalsScreen(ui: UiState, vm: AppViewModel, onBack: () -> Unit) {
    var showAdd by remember { mutableStateOf(false) }
    val d = ui.dashboard
    val hide = ui.local.hideValues
    DetailScaffold(
        "Metas",
        subtitle = d?.let { "Aporte de ${Fmt.signed(it.projection.monthlyContribution, hide)} por mês, rendendo ~${Fmt.pct(it.monthlyYieldRate)} a.m." },
        onBack = onBack,
        top = if (d != null) {
            {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeaderStat("🐷", "Reserva", Fmt.money(d.reserve, hide))
                    HeaderStat("🎯", "Metas", "${ui.local.goals.size}")
                }
            }
        } else null,
        overlay = { FloatingAction("Nova meta", Modifier.align(Alignment.BottomCenter)) { showAdd = true } },
    ) {
        if (ui.local.goals.isEmpty()) {
            Hint("Crie uma meta e eu calculo, com juros compostos e seu aporte médio, quando você chega lá.")
        }
        ui.local.goals.forEachIndexed { i, goal ->
            val proj = d?.goals?.firstOrNull { it.goal.id == goal.id }
            SectionCard(goal.name, Icons.Filled.Flag, index = i) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Fmt.money(goal.target, hide), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.removeGoal(goal.id) }) { Icon(Icons.Filled.DeleteOutline, "Apagar meta", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                Spacer(Modifier.height(8.dp))
                val m = proj?.months
                ScribbleProgress((proj?.progress ?: 0.0).toFloat(), seed = 500 + i, color = if (m != null && m <= 0.0) Positive else MaterialTheme.colorScheme.primary)
                proj?.let { p -> GoalAmounts(goal.target - p.missing, p.missing, hide) }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    proj?.let { Pill(Fmt.pct(it.progress, 0), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer) }
                    when {
                        proj == null -> Pill("Atualize para calcular", MaterialTheme.colorScheme.onSurfaceVariant)
                        m == null -> Pill("não alcança no ritmo atual", Negative, Negative.copy(alpha = 0.12f))
                        m <= 0.0 -> Pill("alcançada!", Positive, Positive.copy(alpha = 0.12f), leading = "🎉")
                        else -> Pill("~${Fmt.months(m)}" + (proj.eta?.let { " · ${Fmt.monthYear(it).lowercase()}" } ?: ""), MaterialTheme.colorScheme.onSurfaceVariant, leading = "⏱")
                    }
                }
            }
        }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var value by remember { mutableStateOf("") }
        InfoSheet("Nova meta", onDismiss = { showAdd = false }) {
            OutlinedTextField(name, { name = it }, label = { Text("Nome") }, placeholder = { Text("Ex.: viagem, carro, reserva de emergência") }, singleLine = true, shape = FieldShape, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value, { value = it }, label = { Text("Valor (R$)") }, singleLine = true, shape = FieldShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            val amount = parseMoney(value)?.takeIf { it > 0 }
            Button(
                onClick = { amount?.let { vm.addGoal(name, it); showAdd = false } },
                enabled = amount != null,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Criar meta") }
        }
    }
}

// ---------------------------------------------------------------- Perfil (bancos e contas)

@Composable
fun SourcesScreen(ui: UiState, vm: AppViewModel, onBack: () -> Unit) {
    val d = ui.dashboard
    val hide = ui.local.hideValues
    val sync = ui.local.lastSync
    val banks = sync?.items.orEmpty()
    val owner = sync?.ownerName
    DetailScaffold(
        PersonName.short(owner) ?: "Seu perfil",
        subtitle = buildString {
            append("${banks.size.coerceAtLeast(ui.local.items.size)} ${if (banks.size == 1) "banco conectado" else "bancos conectados"}")
            sync?.let { append(" · atualizado ${Fmt.ago(it.fetchedAt)}") }
        },
        onBack = onBack,
        avatar = PersonName.initials(owner).orEmpty(),
        top = if (d != null) {
            {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeaderStat("🐷", "Reserva", Fmt.money(d.reserve, hide))
                    HeaderStat("💎", "Patrimônio", Fmt.money(d.realNetWorth, hide))
                }
            }
        } else null,
    ) {
        ErrorBanner(ui, vm, withAction = false)
        ConnectionsCard(ui, vm, 0)
        if (d == null) {
            Hint("Atualize para ver suas contas.")
            return@DetailScaffold
        }
        Spacer(Modifier.height(4.dp))
        Hint("O interruptor põe ou tira o grupo da reserva. Toque num grupo para ajustar o rendimento (% do CDI).")
        val groups = SourceGroups.group(d.sources, d.cdiAnnual)
        groups.groupBy { it.institution }.entries.forEachIndexed { idx, (inst, list) ->
            val money = list.flatMap { it.members }.filter { it.source.kind != SourceKind.CREDIT_CARD }
            val inReserve = money.filter { it.inReserve }.sumOf { it.source.balance }
            val yieldMonth = money.sumOf { it.monthYield }
            SectionCard(inst, Icons.Filled.AccountBalance, index = idx + 1) {
                Text("Na reserva", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Fmt.money(inReserve, hide), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(6.dp))
                Pill("rende ~${Fmt.signed(yieldMonth, hide)} no mês", Positive, Positive.copy(alpha = 0.12f), leading = "📈")
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.forEachIndexed { i, g -> GroupTile(g, ui, vm, hide, i) }
                }
            }
        }
    }
}

/** Bancos conectados e status; a edição das conexões fica recolhida. */
@Composable
private fun ConnectionsCard(ui: UiState, vm: AppViewModel, index: Int) {
    var editing by remember { mutableStateOf(false) }
    var drafts by remember(ui.local.items) { mutableStateOf(draftsFrom(ui.local.items)) }
    val infos = ui.local.lastSync?.items.orEmpty()
    SectionCard(
        "Bancos conectados", Icons.Filled.Link, index = index,
        info = "Conexões do Pluggy Passport. Para adicionar um banco, copie o itemId dele em Acesso à API. Puxe a tela das abas para baixo para pedir dados novos aos bancos.",
    ) {
        if (infos.isEmpty()) {
            Text("Nenhum dado ainda.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        infos.forEachIndexed { i, info ->
            val ok = info.status == null || info.status == "UPDATED"
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    BubbleIcon(Icons.Filled.AccountBalance, seed = 40 + i, size = 40.dp)
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(12.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface).padding(2.dp).clip(CircleShape)
                            .background(if (ok) Positive else Warning)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(info.name, style = MaterialTheme.typography.bodyLarge)
                    Text("atualizado ${Fmt.ago(info.lastUpdatedAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!ok) Pill(info.status.orEmpty(), Warning, Warning.copy(alpha = 0.14f))
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { editing = !editing }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Editar conexões", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            Icon(if (editing) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = MaterialTheme.colorScheme.primary)
        }
        AnimatedVisibility(editing) {
            Column {
                ItemsEditor(drafts, { drafts = it })
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.updateItems(drafts) }, shape = RoundedCornerShape(50)) { Text("Salvar") }
                    PassportButton()
                }
            }
        }
    }
}

/** Um grupo de contas/caixinhas em bloco arredondado, com interruptor da reserva e ajuste de CDI. */
@Composable
private fun GroupTile(g: SourceGroup, ui: UiState, vm: AppViewModel, hide: Boolean, i: Int) {
    var open by remember(g.key) { mutableStateOf(false) }
    val isCard = g.members.all { it.source.kind == SourceKind.CREDIT_CARD }
    val icon = when {
        isCard -> Icons.Filled.CreditCard
        g.cdiPercent != null -> Icons.Filled.Savings
        else -> Icons.Filled.AccountBalanceWallet
    }
    val multi = g.members.size > 1
    // Cartão sem data de fechamento vinda do banco: o usuário informa o dia
    val cardId = g.members.firstOrNull()?.source?.id?.takeIf { id ->
        isCard && ui.local.lastSync?.cards?.any { it.sourceId == id && it.closeDate == null } == true
    }
    val closingDay = cardId?.let { ui.local.sourcePrefs[it]?.closingDay }
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.animateContentSize()) {
            Row(
                Modifier.fillMaxWidth()
                    .clickable(enabled = !isCard || cardId != null) { open = !open }
                    .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BubbleIcon(
                    icon, seed = g.key.hashCode() + i, size = 38.dp,
                    tint = if (isCard) Negative else MaterialTheme.colorScheme.primary,
                    bg = if (isCard) Negative.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primaryContainer,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(g.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val sub = buildList {
                        if (multi) add("${g.members.size} aplicações")
                        if (cardId != null) add(closingDay?.let { "fecha dia $it" } ?: "toque e informe o dia de fechamento")
                        g.cdiPercent?.let { add("$it% do CDI") }
                        if (!isCard && g.cdiPercent == null) g.members.firstOrNull()?.let { if (it.monthlyRate > 0) add("${Fmt.pct(it.monthlyRate)} a.m.") }
                        if (!isCard && g.inReserveCount in 1 until g.members.size) add("${g.inReserveCount} na reserva")
                    }.joinToString(" · ")
                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (isCard) Fmt.signed(-g.members.sumOf { abs(it.source.balance) }, hide) else Fmt.money(g.total, hide),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCard) Negative else MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (!isCard) {
                    Switch(
                        checked = g.inReserveCount > 0,
                        onCheckedChange = { on -> g.members.forEach { vm.setSourcePref(it.source.id, include = on) } },
                    )
                }
            }
            if (open && cardId != null) {
                var day by remember(cardId) { mutableStateOf(closingDay?.toString().orEmpty()) }
                OutlinedTextField(
                    day,
                    { t ->
                        day = t.filter { it.isDigit() }.take(2)
                        vm.setClosingDay(cardId, day.toIntOrNull()?.takeIf { it in 1..31 })
                    },
                    label = { Text("Dia do fechamento da fatura") }, singleLine = true, shape = FieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                )
            }
            if (open && !isCard) {
                Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    CdiField(
                        key = g.key,
                        initial = g.members.mapNotNull { ui.local.sourcePrefs[it.source.id]?.cdiPercent }.distinct().singleOrNull(),
                        label = if (multi) "% do CDI do grupo (opcional)" else "% do CDI (opcional)",
                    ) { v -> g.members.forEach { m -> if (v == null) vm.setSourcePref(m.source.id, clearCdi = true) else vm.setSourcePref(m.source.id, cdiPercent = v) } }
                    if (multi) {
                        Spacer(Modifier.height(6.dp))
                        g.members.forEach { m ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${Fmt.money(m.source.balance, hide)}  ·  ${Fmt.pct(m.monthlyRate)} a.m.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(checked = m.inReserve, onCheckedChange = { vm.setSourcePref(m.source.id, include = it) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CdiField(key: String, initial: Double?, label: String, onChange: (Double?) -> Unit) {
    var text by remember(key) { mutableStateOf(initial?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    OutlinedTextField(
        text,
        { t ->
            text = t
            val parsed = t.replace(",", ".").toDoubleOrNull()
            if (t.isBlank()) onChange(null) else if (parsed != null) onChange(parsed)
        },
        label = { Text(label) },
        singleLine = true,
        shape = FieldShape,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

// ---------------------------------------------------------------- Ajustes

@Composable
fun SettingsScreen(ui: UiState, vm: AppViewModel, onBack: () -> Unit) {
    var cdi by remember { mutableStateOf(ui.local.cdiFallback.toString()) }
    var clientId by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var confirmWipe by remember { mutableStateOf(false) }
    // Forçar atualização: o resultado aparece no próprio cartão, perto do botão, e não no topo da tela.
    var forced by remember { mutableStateOf(false) }
    var salary by remember { mutableStateOf(ui.local.salary?.let { String.format(Fmt.BR, "%.2f", it) } ?: "") }
    var salaryDay by remember { mutableStateOf(ui.local.salaryDay?.toString() ?: "") }
    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() }

    DetailScaffold("Ajustes", "Salário, rendimento, credenciais, dados, aparência e privacidade.", onBack = onBack) {
        if (!forced) ErrorBanner(ui, vm)
        SectionCard(
            "Salário", Icons.Filled.Work, index = 0,
            info = "Valor líquido que cai na conta e o dia em que costuma cair.\n" +
                "Uso para prever quanto você guarda no mês e para reconhecer o salário no extrato. Extras eu identifico sozinho.",
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    salary, { t -> salary = t; vm.setSalary(parseMoney(t), salaryDay.toIntOrNull()) },
                    label = { Text("Líquido (R$)") }, singleLine = true, shape = FieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.6f),
                )
                OutlinedTextField(
                    salaryDay, { t -> salaryDay = t.filter { it.isDigit() }.take(2); vm.setSalary(parseMoney(salary), salaryDay.toIntOrNull()) },
                    label = { Text("Dia") }, singleLine = true, shape = FieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            if (ui.local.salary != null && ui.local.salaryDay != null) {
                Spacer(Modifier.height(10.dp))
                Pill("cai todo dia ${ui.local.salaryDay}", Positive, Positive.copy(alpha = 0.12f), leading = "🗓️")
            }
        }
        SectionCard(
            "CDI de reserva", Icons.Filled.Percent, index = 1,
            info = "Uso o CDI do dia direto do Banco Central. Se ele não responder, uso este valor (% ao ano).",
        ) {
            OutlinedTextField(
                cdi, { t -> cdi = t; t.replace(",", ".").toDoubleOrNull()?.let { vm.setCdiFallback(it) } },
                singleLine = true, label = { Text("CDI anual %") }, shape = FieldShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            ui.dashboard?.let { d ->
                Spacer(Modifier.height(10.dp))
                Pill(
                    "Hoje: ${Fmt.pct(d.cdiAnnual / 100, 2)} a.a. · " + if (d.cdiFromBcb) "Banco Central" else "valor manual",
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SectionCard(
            "Credenciais da Pluggy", Icons.Filled.Lock, index = 2,
            info = "Só preencha para trocar. Os Item IDs mudam junto com as credenciais: atualize-os em Bancos conectados. As atuais continuam cifradas no aparelho e nunca aparecem aqui.",
        ) {
            TextEntryField(clientId, { clientId = it }, label = "Novo Client ID", shape = FieldShape, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            TextEntryField(
                secret, { secret = it }, label = "Novo Client Secret", password = true, shape = FieldShape,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { vm.updateCredentials(clientId, secret); clientId = ""; secret = "" },
                enabled = clientId.isNotBlank() && secret.isNotBlank(),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("Validar e salvar") }
        }
        SectionCard(
            "Aparência", Icons.Filled.Palette, index = 3,
        ) {
            Text("Tema", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            ThemeModePicker(AppearancePrefs.themeMode) { AppearancePrefs.chooseTheme(context, it) }
            Spacer(Modifier.height(16.dp))
            Text("Cor", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            AccentPicker(AppearancePrefs.accent) { AppearancePrefs.chooseAccent(context, it) }
        }
        SectionCard(
            "Dados", Icons.Filled.Refresh, index = 4,
            info = "Use quando os números parecerem desatualizados ou errados mesmo depois de atualizar.",
        ) {
            Text(
                "Busca tudo de novo na Pluggy. Credenciais, metas e histórico continuam.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { forced = true; vm.dismissError(); vm.refresh(force = true, fromScratch = true) },
                enabled = !ui.syncing,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Filled.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text(if (ui.syncing) ui.syncStep ?: "Atualizando…" else "Forçar atualização")
            }
            if (forced && !ui.syncing) {
                Spacer(Modifier.height(10.dp))
                val error = ui.error
                if (error != null) {
                    Text(error, style = MaterialTheme.typography.bodyMedium, color = Negative)
                    errorAction(ui) { screen -> vm.dismissError(); vm.go(screen) }?.let { (label, onClick) ->
                        TextButton(onClick = onClick) { Text(label) }
                    }
                } else {
                    Pill("Atualizado agora", Positive, Positive.copy(alpha = 0.12f), leading = "✓")
                }
            }
        }
        SectionCard(
            "Privacidade", Icons.Filled.Shield, index = 5,
            info = "Credenciais e dados ficam em arquivos cifrados (AES-256-GCM) fora do backup do Android.",
        ) {
            Text(
                "Tudo fica só neste aparelho. Apagar remove credenciais, metas e o histórico salvo.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { confirmWipe = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Negative),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Filled.DeleteOutline, null)
                Spacer(Modifier.width(8.dp))
                Text("Apagar tudo deste aparelho")
            }
        }
        version?.let {
            Text(
                "$APP_NAME v$it",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Apagar tudo?") },
            text = { Text("Remove credenciais, metas e histórico salvo. Não dá para desfazer.") },
            confirmButton = { TextButton(onClick = { confirmWipe = false; vm.wipeAll() }) { Text("Apagar", color = Negative) } },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("Cancelar") } },
        )
    }
}

private fun ThemeMode.icon(): ImageVector = when (this) {
    ThemeMode.SYSTEM -> Icons.Filled.PhoneAndroid
    ThemeMode.LIGHT -> Icons.Filled.LightMode
    ThemeMode.DARK -> Icons.Filled.DarkMode
}

/** Três pílulas com ícone: seguir o celular, claro ou escuro. A escolhida ganha contorno rabiscado. */
@Composable
private fun ThemeModePicker(selected: ThemeMode, onPick: (ThemeMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val boil = LocalBoil.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeMode.entries.forEach { mode ->
            val on = mode == selected
            val ink = scheme.primary
            Box(
                Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(50))
                    .background(if (on) scheme.primaryContainer else scheme.surfaceVariant)
                    .drawBehind { if (on) roughPill(boil.value, ink, seed = 300 + mode.ordinal, insetDp = 1.5f) }
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onPick(mode) }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    mode.icon(), contentDescription = mode.label,
                    tint = if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** Grade com as cores do app, duas por linha; a escolhida ganha contorno rabiscado e um visto. */
@Composable
private fun AccentPicker(selected: AppAccent, onPick: (AppAccent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppAccent.entries.chunked(2).forEach { pair ->
            // Mesma altura nos dois cartões da linha, mesmo quando um nome quebra em mais linhas.
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { a -> AccentOption(a, a == selected, Modifier.weight(1f).fillMaxHeight()) { onPick(a) } }
                if (pair.size < 2) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private val CARD_CORNER = 18.dp

@Composable
private fun AccentOption(accent: AppAccent, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val boil = LocalBoil.current
    val ink = scheme.primary
    val brand = Color(accent.brand)
    val deep = Color(accent.brandDeep)
    Row(
        modifier.clip(RoundedCornerShape(CARD_CORNER))
            .background(if (on) scheme.primaryContainer else scheme.surfaceVariant)
            .drawBehind {
                if (on) {
                    // Contorno em cima da borda do cartão, seguindo os cantos arredondados.
                    val inset = 1.5.dp.toPx()
                    scribbleStroke(
                        roughRoundRect(
                            Rect(inset, inset, size.width - inset, size.height - inset),
                            CARD_CORNER.toPx() - inset, boil.value, 1.4f, 500 + accent.ordinal,
                        ),
                        ink, 2.dp.toPx(),
                    )
                }
            }
            .selectable(selected = on, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).drawBehind {
                // A própria bolinha é rabiscada: preenchida com o degradê da cor e contornada com o tom fechado.
                val blob = roughCircle(center, size.minDimension / 2 - 2.dp.toPx(), boil.value, 1.6f, 700 + accent.ordinal)
                drawPath(blob, Brush.linearGradient(listOf(brand, deep), start = Offset.Zero, end = Offset(size.width, size.height)))
                scribbleStroke(blob, deep, (if (on) 2.dp else 1.5.dp).toPx())
            },
            contentAlignment = Alignment.Center,
        ) {
            if (on) Icon(Icons.Filled.Check, null, tint = Color(accent.onBrand), modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(
            accent.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (on) scheme.onPrimaryContainer else scheme.onSurface,
        )
    }
}

@Composable
fun LoadingScreen() {
    Surface(Modifier.fillMaxSize(), color = Brand.start) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            ScribbleLoader(Brand.on, size = 56.dp)
        }
    }
}
