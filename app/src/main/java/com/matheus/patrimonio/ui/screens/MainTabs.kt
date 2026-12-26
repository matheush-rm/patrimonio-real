package com.matheus.patrimonio.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.domain.AiPrompt
import com.matheus.patrimonio.domain.AiTopic
import com.matheus.patrimonio.domain.CardBillsCalc
import com.matheus.patrimonio.domain.FinanceCalculator
import com.matheus.patrimonio.domain.InsightsCalc
import com.matheus.patrimonio.domain.Ledger
import com.matheus.patrimonio.domain.ZONE
import com.matheus.patrimonio.ui.AppViewModel
import com.matheus.patrimonio.ui.Screen
import com.matheus.patrimonio.ui.UiState
import com.matheus.patrimonio.ui.components.DockItem
import com.matheus.patrimonio.ui.components.FloatingDock
import java.time.LocalDate
import java.time.YearMonth

private val tabs = listOf(
    DockItem(Screen.HOME, Icons.Filled.Savings, "Patrimônio"),
    DockItem(Screen.FINANCE, Icons.AutoMirrored.Filled.ReceiptLong, "Finanças"),
)

/**
 * As duas abas do app com o menu flutuante por cima. A IA do menu é a especialista da aba aberta:
 * no Patrimônio fala de reserva e metas; em Finanças, de orçamento e gastos do mês escolhido.
 */
@Composable
fun MainTabs(ui: UiState, vm: AppViewModel) {
    val tab = if (ui.screen.isTab) ui.screen else ui.tab
    val sync = ui.local.lastSync
    val today = ui.dashboard?.today ?: LocalDate.now(ZONE)
    // O extrato e as faturas já vêm prontos no Dashboard; só monta aqui se ele não tiver
    val view = ui.dashboard?.finance ?: remember(sync, ui.local.salary, ui.local.salaryDay, today) {
        sync?.let { runCatching { Ledger.build(it, ui.local, today) }.getOrNull() }
    }
    val cancelledSubs = ui.local.cancelledSubs
    val insights = remember(sync, today, cancelledSubs) {
        sync?.let { runCatching { InsightsCalc.compute(it, today, cancelledSubs) }.getOrNull() }
    }
    val bills = ui.dashboard?.bills ?: remember(sync, today, ui.local.sourcePrefs) { sync?.let { runCatching { CardBillsCalc.compute(it, today, FinanceCalculator.closingDays(ui.local.sourcePrefs)) }.getOrNull() } }
    // Mês escolhido em Finanças; vale também para o que a IA de finanças recebe
    var monthIso by rememberSaveable { mutableStateOf<String?>(null) }
    val month = monthIso?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
    val summary = remember(view, month) { view?.let { runCatching { summaryFor(it, month) }.getOrNull() } }
    var askOpen by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (slideInHorizontally(tween(320)) { w -> if (forward) w / 4 else -w / 4 } + fadeIn(tween(320)))
                    .togetherWith(fadeOut(tween(140)))
            },
            label = "tabs",
        ) { t ->
            when (t) {
                Screen.FINANCE -> FinanceScreen(
                    ui = ui,
                    view = view,
                    summary = summary,
                    insights = insights,
                    bills = bills,
                    onMonth = { monthIso = it.toString() },
                    onRefresh = { vm.refresh(force = true) },
                    onToggleHide = vm::toggleHide,
                    onDismissError = vm::dismissError,
                    onNavigate = vm::go,
                    onCancelSubscription = vm::setSubscriptionCancelled,
                    preset = ui.statementPreset,
                    onPresetHandled = vm::statementPresetHandled,
                )
                else -> HomeScreen(
                    ui = ui,
                    onRefresh = { vm.refresh(force = true) },
                    onToggleHide = vm::toggleHide,
                    onNavigate = vm::go,
                    onDismissError = vm::dismissError,
                    onOpenStatement = vm::openStatement,
                )
            }
        }
        FloatingDock(
            items = tabs,
            selected = tab,
            onSelect = vm::go,
            onAi = if (ui.dashboard != null) ({ askOpen = true }) else null,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp),
        )
    }

    val d = ui.dashboard
    if (askOpen && d != null) {
        val hide = ui.local.hideValues
        if (tab == Screen.FINANCE && view != null && summary != null) {
            AskAiSheet(AiTopic.FINANCAS, hide, onDismiss = { askOpen = false }) { q, round ->
                AiPrompt.buildFinance(view, summary, q, round, d = d, ins = insights, salary = ui.local.salary)
            }
        } else {
            AskAiSheet(AiTopic.PATRIMONIO, hide, onDismiss = { askOpen = false }) { q, round ->
                AiPrompt.build(d, q, round)
            }
        }
    }
}
