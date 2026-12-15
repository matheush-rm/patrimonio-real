package com.matheus.patrimonio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Savings
import com.matheus.patrimonio.domain.SourceGroup
import com.matheus.patrimonio.domain.SourceGroups
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.domain.SourceKind
import com.matheus.patrimonio.ui.AppViewModel
import com.matheus.patrimonio.ui.UiState
import com.matheus.patrimonio.ui.components.Fmt
import com.matheus.patrimonio.ui.components.ItemsEditor
import com.matheus.patrimonio.ui.components.draftsFrom
import com.matheus.patrimonio.ui.components.SectionCard
import com.matheus.patrimonio.ui.components.HeaderDoodles
import com.matheus.patrimonio.ui.components.InfoDot
import com.matheus.patrimonio.ui.components.Pill
import com.matheus.patrimonio.ui.components.ScribbleLoader
import com.matheus.patrimonio.ui.components.ScribbleProgress
import com.matheus.patrimonio.ui.components.ScribbleUnderline
import com.matheus.patrimonio.ui.theme.NuPurpleDeep
import com.matheus.patrimonio.ui.theme.Positive
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import com.matheus.patrimonio.ui.theme.Negative
import com.matheus.patrimonio.ui.theme.NuPurple

private fun parseMoney(s: String): Double? =
    s.replace("R$", "").replace(" ", "").let { t ->
        if (t.contains(",")) t.replace(".", "").replace(",", ".") else t
    }.toDoubleOrNull()

@Composable
private fun PurpleTop(title: String, onBack: (() -> Unit)?) {
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.verticalGradient(listOf(NuPurple, NuPurpleDeep)))
    ) {
        HeaderDoodles(Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 18.dp)) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White) }
            else Spacer(Modifier.height(16.dp))
            Column(Modifier.padding(horizontal = 12.dp)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.headlineMedium)
                ScribbleUnderline(Color.White.copy(alpha = 0.55f), width = 90.dp)
            }
        }
    }
}

@Composable
private fun ScreenScaffold(title: String, onBack: (() -> Unit)?, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PurpleTop(title, onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(vertical = 10.dp)
        ) { content() }
    }
}

@Composable
private fun ErrorText(ui: UiState) {
    ui.error?.let {
        Text(it, color = Negative, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
    }
}

// ---------------------------------------------------------------- Setup

@Composable
fun SetupScreen(ui: UiState, vm: AppViewModel) {
    var clientId by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var drafts by remember { mutableStateOf(draftsFrom(ui.local.items, listOf("Nubank", "Inter"))) }
    ScreenScaffold("Configurar", null) {
        SectionCard(
            "Conecte sua Pluggy", Icons.Filled.Lock,
            info = "Tudo fica só neste aparelho, criptografado com uma chave do Android Keystore.\nNada vai para nuvem, backup ou repositório.",
        ) {
            Pill("Fica só no seu celular", Positive, Positive.copy(alpha = 0.12f), leading = "🔒")
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(clientId, { clientId = it }, label = { Text("Client ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                secret, { secret = it }, label = { Text("Client Secret") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bancos", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                InfoDot(
                    "Item IDs dos bancos",
                    "Opcionais: se ficarem vazios eu tento achar suas conexões sozinho.\n" +
                        "Onde achar: dashboard da Pluggy → sua aplicação → Demo → ⋮ → Copiar Item ID.",
                )
            }
            Spacer(Modifier.height(6.dp))
            ItemsEditor(drafts, { drafts = it })
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { vm.saveSetup(clientId, secret, drafts) },
                enabled = !ui.syncing,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(50),
            ) {
                if (ui.syncing) CircularProgressIndicator(Modifier.height(22.dp).width(22.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("Validar e salvar")
            }
            ui.syncStep?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)) }
        }
        ErrorText(ui)
    }
}

// ---------------------------------------------------------------- Metas

@Composable
fun GoalsScreen(ui: UiState, vm: AppViewModel, onBack: () -> Unit) {
    var showAdd by remember { mutableStateOf(false) }
    val d = ui.dashboard
    val hide = ui.local.hideValues
    ScreenScaffold("Metas", onBack) {
        d?.let {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Pill("Aporte médio ${Fmt.signed(it.netMonthlyContribution, hide)}/mês", MaterialTheme.colorScheme.onSurfaceVariant, leading = "💸")
                InfoDot(
                    "Como calculo",
                    "Reserva atual ${Fmt.money(it.reserve, hide)}, rendendo ~${Fmt.pct(it.monthlyYieldRate)} ao mês.\n" +
                        "Aporte líquido médio de ${Fmt.signed(it.netMonthlyContribution, hide)}/mês (crescimento médio menos rendimento).\n" +
                        "Com isso calculo, por juros compostos, quantos meses faltam para cada meta.",
                )
            }
        }
        ui.local.goals.forEachIndexed { i, goal ->
            val proj = d?.goals?.firstOrNull { it.goal.id == goal.id }
            SectionCard(goal.name, index = i) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Fmt.money(goal.target, hide), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.removeGoal(goal.id) }) { Icon(Icons.Filled.DeleteOutline, "Apagar meta", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                Spacer(Modifier.height(8.dp))
                val m = proj?.months
                ScribbleProgress((proj?.progress ?: 0.0).toFloat(), seed = 500 + i, color = if (m != null && m <= 0.0) Positive else MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    when {
                        proj == null -> Pill("Atualize para calcular", MaterialTheme.colorScheme.onSurfaceVariant)
                        m == null -> Pill("não alcança no ritmo atual", Negative, Negative.copy(alpha = 0.12f))
                        m <= 0.0 -> Pill("alcançada!", Positive, Positive.copy(alpha = 0.12f), leading = "🎉")
                        else -> Pill("~${Fmt.months(m)}" + (proj.eta?.let { " · ${Fmt.monthYear(it).lowercase()}" } ?: ""), MaterialTheme.colorScheme.onSurfaceVariant, leading = "⏱")
                    }
                    proj?.takeIf { it.missing > 0.5 }?.let { p -> Pill("faltam ${Fmt.money(p.missing, hide)}", MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        Button(
            onClick = { showAdd = true },
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp),
            shape = RoundedCornerShape(50),
        ) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("Nova meta") }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var value by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Nova meta") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true)
                    OutlinedTextField(
                        value, { value = it }, label = { Text("Valor (R$)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    parseMoney(value)?.takeIf { it > 0 }?.let { vm.addGoal(name, it); showAdd = false }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancelar") } },
        )
    }
}

// ---------------------------------------------------------------- Contas

@Composable
fun SourcesScreen(ui: UiState, vm: AppViewModel, onBack: () -> Unit) {
    val d = ui.dashboard
    val hide = ui.local.hideValues
    ScreenScaffold("Contas", onBack) {
        if (d == null) {
            Text(
                "Atualize para ver suas contas.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
            )
            return@ScreenScaffold
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Pill("Escolha o que entra na reserva", MaterialTheme.colorScheme.onSurfaceVariant, leading = "🐷")
            InfoDot(
                "Como usar",
                "• O interruptor põe ou tira o grupo inteiro da reserva.\n" +
                    "• Toque num grupo para ver cada aplicação e ajustar o % do CDI.\n" +
                    "Conexões com os bancos ficam em Ajustes.",
            )
        }
        val groups = SourceGroups.group(d.sources, d.cdiAnnual)
        groups.groupBy { it.institution }.entries.forEachIndexed { idx, (inst, list) ->
            val money = list.flatMap { it.members }.filter { it.source.kind != SourceKind.CREDIT_CARD }
            val inReserve = money.filter { it.inReserve }.sumOf { it.source.balance }
            val yieldMonth = money.sumOf { it.monthYield }
            val card = list.flatMap { it.members }.filter { it.source.kind == SourceKind.CREDIT_CARD }
            SectionCard(inst, Icons.Filled.AccountBalance, index = idx) {
                Text("Na reserva", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Fmt.money(inReserve, hide), style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Rende ~${Fmt.signed(yieldMonth, hide)} no mês" +
                        if (card.isNotEmpty()) " · cartão ${Fmt.money(card.sumOf { kotlin.math.abs(it.source.balance) }, hide)}" else "",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                list.forEach { g -> GroupRow(g, ui, vm, hide) }
            }
        }
        ErrorText(ui)
    }
}

@Composable
private fun GroupRow(g: SourceGroup, ui: UiState, vm: AppViewModel, hide: Boolean) {
    var open by remember(g.key) { mutableStateOf(false) }
    val isCard = g.members.all { it.source.kind == SourceKind.CREDIT_CARD }
    val icon = when {
        isCard -> Icons.Filled.CreditCard
        g.cdiPercent != null -> Icons.Filled.Savings
        else -> Icons.Filled.AccountBalanceWallet
    }
    val multi = g.members.size > 1
    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    Row(
        Modifier.fillMaxWidth()
            .clickable(enabled = multi || !isCard) { open = !open }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(g.title, style = MaterialTheme.typography.bodyLarge)
            val sub = buildList {
                if (multi) add("${g.members.size} aplicações")
                if (!isCard && g.cdiPercent == null) g.members.firstOrNull()?.let { if (it.monthlyRate > 0) add("${Fmt.pct(it.monthlyRate)} a.m.") }
                if (!isCard && g.inReserveCount in 1 until g.members.size) add("${g.inReserveCount} na reserva")
            }.joinToString(" · ")
            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            if (isCard) Fmt.signed(-g.members.sumOf { kotlin.math.abs(it.source.balance) }, hide) else Fmt.money(g.total, hide),
            style = MaterialTheme.typography.titleMedium,
            color = if (isCard) Negative else Color.Unspecified,
        )
        if (!isCard) {
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = g.inReserveCount > 0,
                onCheckedChange = { on -> g.members.forEach { vm.setSourcePref(it.source.id, include = on) } },
            )
        }
    }
    if (open && !isCard) {
        Column(Modifier.padding(start = 34.dp, bottom = 12.dp)) {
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
    var salary by remember { mutableStateOf(ui.local.salary?.let { String.format(Fmt.BR, "%.2f", it) } ?: "") }
    var salaryDay by remember { mutableStateOf(ui.local.salaryDay?.toString() ?: "") }
    var drafts by remember(ui.local.items) { mutableStateOf(draftsFrom(ui.local.items)) }
    ScreenScaffold("Ajustes", onBack) {
        SectionCard("Conexões com bancos", Icons.Filled.Link, index = 0) {
            ui.local.lastSync?.items?.takeIf { it.isNotEmpty() }?.let { infos ->
                infos.forEach { info ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(info.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(
                            "atualizado ${Fmt.ago(info.lastUpdatedAt)}" + (info.status?.takeIf { it != "UPDATED" }?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            ItemsEditor(drafts, { drafts = it })
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.updateItems(drafts) }, shape = RoundedCornerShape(50)) { Text("Salvar") }
                OutlinedButton(onClick = { vm.discoverItems() }, shape = RoundedCornerShape(50)) { Text("Buscar automaticamente") }
            }
        }
        SectionCard(
            "Salário", Icons.Filled.AccountBalanceWallet, index = 1,
            info = "Valor líquido que cai na conta e o dia em que costuma cair.\n" +
                "Extras eu identifico sozinho no extrato: entradas que não são o salário nem transferências entre suas contas.",
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    salary, { t -> salary = t; vm.setSalary(parseMoney(t), salaryDay.toIntOrNull()) },
                    label = { Text("Salário líquido (R$)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.6f),
                )
                OutlinedTextField(
                    salaryDay, { t -> salaryDay = t.filter { it.isDigit() }.take(2); vm.setSalary(parseMoney(salary), salaryDay.toIntOrNull()) },
                    label = { Text("Dia") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        SectionCard(
            "CDI de reserva", Icons.Filled.Savings, index = 2,
            info = "Uso o CDI do dia direto do Banco Central. Se ele não responder, uso este valor (% ao ano).",
        ) {
            OutlinedTextField(
                cdi, { t -> cdi = t; t.replace(",", ".").toDoubleOrNull()?.let { vm.setCdiFallback(it) } },
                singleLine = true, label = { Text("CDI anual %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        }
        SectionCard("Trocar credenciais da Pluggy", Icons.Filled.Lock, index = 3) {
            OutlinedTextField(clientId, { clientId = it }, label = { Text("Novo Client ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                secret, { secret = it }, label = { Text("Novo Client Secret") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { vm.updateCredentials(clientId, secret); clientId = ""; secret = "" },
                enabled = clientId.isNotBlank() && secret.isNotBlank(),
                shape = RoundedCornerShape(50),
            ) { Text("Validar e salvar") }
        }
        SectionCard(
            "Privacidade", index = 4,
            info = "Credenciais e dados ficam em arquivos cifrados (AES-256-GCM) fora do backup do Android.",
        ) {
            Button(
                onClick = { confirmWipe = true },
                colors = ButtonDefaults.buttonColors(containerColor = Negative),
                shape = RoundedCornerShape(50),
            ) { Text("Apagar tudo deste aparelho") }
        }
        ErrorText(ui)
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

@Composable
fun LoadingScreen() {
    Surface(Modifier.fillMaxSize(), color = NuPurple) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            ScribbleLoader(Color.White, size = 56.dp)
        }
    }
}
