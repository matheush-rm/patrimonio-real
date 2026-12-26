package com.matheus.patrimonio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.matheus.patrimonio.data.LocalStore
import com.matheus.patrimonio.data.SyncService
import com.matheus.patrimonio.domain.Credentials
import com.matheus.patrimonio.domain.Dashboard
import com.matheus.patrimonio.domain.FinanceCalculator
import com.matheus.patrimonio.domain.Goal
import com.matheus.patrimonio.domain.ItemRef
import com.matheus.patrimonio.domain.Recurring
import com.matheus.patrimonio.domain.LocalState
import com.matheus.patrimonio.domain.Snapshot
import com.matheus.patrimonio.domain.SourcePref
import com.matheus.patrimonio.domain.SyncData
import com.matheus.patrimonio.domain.ZONE
import com.matheus.patrimonio.ui.components.ItemDraft
import com.matheus.patrimonio.ui.components.draftsToItems
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** HOME e FINANCE são as abas do menu flutuante; as outras abrem por cima e voltam para a aba de onde vieram. */
enum class Screen(val isTab: Boolean = false) { HOME(true), FINANCE(true), GOALS, SOURCES, SETTINGS }

data class UiState(
    val loading: Boolean = true,
    val hasCredentials: Boolean = false,
    val local: LocalState = LocalState(),
    val dashboard: Dashboard? = null,
    val syncing: Boolean = false,
    val syncStep: String? = null,
    val error: String? = null,
    /** Tela que resolve o erro, quando houver: o aviso ganha um botão que leva até ela. */
    val errorAction: Screen? = null,
    val screen: Screen = Screen.HOME,
    /** Última aba aberta, para onde as telas de detalhe voltam. */
    val tab: Screen = Screen.HOME,
    /** Filtro que Finanças deve aplicar no extrato ao abrir (vindo de um toque no Patrimônio). */
    val statementPreset: StatementPreset? = null,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = LocalStore(app)
    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val (creds, state) = withContext(Dispatchers.IO) { store.loadCredentials() to store.loadState() }
            _ui.update { it.copy(loading = false, hasCredentials = creds != null, local = state, dashboard = compute(state)) }
        }
    }

    private fun compute(s: LocalState): Dashboard? =
        s.lastSync?.let { runCatching { FinanceCalculator.compute(it, s, LocalDate.now(ZONE)) }.getOrNull() }

    private fun mutate(block: (LocalState) -> LocalState) {
        val next = block(_ui.value.local)
        _ui.update { it.copy(local = next, dashboard = compute(next)) }
        viewModelScope.launch(Dispatchers.IO) { store.saveState(next) }
    }

    fun go(screen: Screen) = _ui.update { it.copy(screen = screen, tab = if (screen.isTab) screen else it.tab) }

    /** Voltar: detalhe → aba de origem; Finanças → Patrimônio. */
    fun back() = _ui.update {
        when {
            !it.screen.isTab -> it.copy(screen = it.tab)
            it.screen != Screen.HOME -> it.copy(screen = Screen.HOME, tab = Screen.HOME)
            else -> it
        }
    }
    fun dismissError() = _ui.update { it.copy(error = null, errorAction = null) }

    /** Abre Finanças no mês atual com o extrato já filtrado. */
    fun openStatement(preset: StatementPreset) =
        _ui.update { it.copy(screen = Screen.FINANCE, tab = Screen.FINANCE, statementPreset = preset) }

    fun statementPresetHandled() = _ui.update { it.copy(statementPreset = null) }

    fun saveSetup(clientId: String, clientSecret: String, drafts: List<ItemDraft>) {
        val typed = draftsToItems(drafts).getOrElse { e ->
            _ui.update { it.copy(error = e.message) }; return
        }
        if (clientId.isBlank() || clientSecret.isBlank()) {
            _ui.update { it.copy(error = "Preencha Client ID e Client Secret.") }; return
        }
        viewModelScope.launch {
            _ui.update { it.copy(syncing = true, syncStep = "Validando credenciais…", error = null) }
            val creds = Credentials(clientId.trim(), clientSecret.trim())
            val ok = runCatching { SyncService.testCredentials(creds) }
            if (ok.isFailure) {
                _ui.update { it.copy(syncing = false, syncStep = null, error = ok.exceptionOrNull()?.message ?: "Falha ao validar.") }
                return@launch
            }
            _ui.update { it.copy(syncStep = "Buscando suas conexões…") }
            val found = SyncService.discoverItems(creds).orEmpty()
            val items = mergeItems(typed, found)
            if (items.isEmpty()) {
                _ui.update {
                    it.copy(
                        syncing = false, syncStep = null,
                        error = "Credenciais OK, mas falta o banco. Copie o itemId em Acesso à API, no Passport, e cole em Seus bancos.",
                    )
                }
                return@launch
            }
            withContext(Dispatchers.IO) { store.saveCredentials(creds) }
            _ui.update { it.copy(hasCredentials = true, syncing = false) }
            mutate { it.copy(items = items) }
            refresh(force = true)
        }
    }

    /** Mantém apelidos digitados e acrescenta conexões novas encontradas na Pluggy. */
    private fun mergeItems(current: List<ItemRef>, found: List<ItemRef>): List<ItemRef> {
        val byId = current.associateBy { it.id }.toMutableMap()
        found.forEach { f -> if (f.id !in byId) byId[f.id] = f }
        return byId.values.toList()
    }

    fun updateItems(drafts: List<ItemDraft>) {
        val items = draftsToItems(drafts).getOrElse { e ->
            _ui.update { it.copy(error = e.message) }; return
        }
        if (items.isEmpty()) {
            _ui.update { it.copy(error = "Adicione ao menos um banco com Item ID.") }; return
        }
        mutate { it.copy(items = items) }
        refresh(force = true)
    }

    fun updateCredentials(clientId: String, clientSecret: String) {
        viewModelScope.launch {
            val creds = Credentials(clientId.trim(), clientSecret.trim())
            val ok = runCatching { SyncService.testCredentials(creds) }
            if (ok.isFailure) {
                _ui.update { it.copy(error = ok.exceptionOrNull()?.message) }
                return@launch
            }
            withContext(Dispatchers.IO) { store.saveCredentials(creds) }
            refresh(force = true)
        }
    }

    /** Ao abrir o app: pede atualização ao banco se o dado tiver mais de 2h e só baixa tudo se houver novidade. */
    fun autoRefresh() {
        val s = _ui.value
        if (!s.hasCredentials || s.syncing) return
        val last = s.local.lastSync?.fetchedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
        if (last != null && Duration.between(last, Instant.now()) < Duration.ofMinutes(5)) return
        refresh(force = false)
    }

    /** Troca os dados baixados só na tela (sem gravar). */
    private fun showLastSync(data: SyncData?) = _ui.update {
        val local = it.local.copy(lastSync = data)
        it.copy(local = local, dashboard = compute(local))
    }

    /** A atualização em andamento; só uma por vez. */
    private var refreshJob: Job? = null

    /**
     * force = puxar para atualizar: sempre pede dados novos ao banco.
     * fromScratch = Forçar atualização (Ajustes): descarta os dados baixados e busca tudo de novo.
     * Credenciais, bancos, metas e histórico ficam. Se a busca falhar, os dados anteriores voltam.
     */
    fun refresh(force: Boolean, fromScratch: Boolean = false) {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            val previous = _ui.value.local.lastSync
            // O indicador aparece na hora, antes de qualquer chamada de rede.
            _ui.update { it.copy(syncing = true, syncStep = "Atualizando…", error = null, errorAction = null) }
            // Busca do zero: some só da tela, sem gravar. Se o app fechar no meio, o salvo continua lá.
            if (fromScratch && previous != null) showLastSync(null)
            // Falhou: avisa e, numa busca do zero, devolve os dados que estavam na tela.
            fun fail(message: String, action: Screen? = null) {
                if (fromScratch && previous != null && _ui.value.local.lastSync == null) mutate { it.copy(lastSync = previous) }
                val saved = if (_ui.value.local.lastSync != null) " · mostrando os últimos dados salvos." else ""
                _ui.update { it.copy(error = message + saved, errorAction = action) }
            }
            try {
                val creds = withContext(Dispatchers.IO) { store.loadCredentials() }
                if (creds == null) {
                    fail("Não consegui ler suas credenciais da Pluggy. Feche e abra o app de novo")
                    return@launch
                }
                val found = SyncService.discoverItems(creds)
                if (found != null) {
                    val merged = mergeItems(_ui.value.local.items, found)
                    if (merged.size != _ui.value.local.items.size) mutate { it.copy(items = merged) }
                }
                val items = _ui.value.local.items
                if (items.isEmpty()) {
                    fail("Nenhum banco conectado", action = Screen.SOURCES)
                    return@launch
                }
                // Se a Pluggy ou um banco travar, o indicador não fica girando para sempre.
                val result = withTimeoutOrNull(SYNC_LIMIT_MS) {
                    runCatching {
                        SyncService.sync(
                            creds, items,
                            refreshOlderThan = if (force) Duration.ZERO else Duration.ofHours(2),
                            previous = if (force) null else previous,
                        ) { step ->
                            _ui.update { it.copy(syncStep = step) }
                        }
                    }
                }
                when {
                    result == null -> fail("A atualização demorou demais e foi interrompida")
                    result.isFailure -> fail(result.exceptionOrNull()?.message ?: "Falha ao atualizar")
                    else -> {
                        val data = result.getOrThrow()
                        mutate { st ->
                            val withData = st.copy(lastSync = data)
                            val d = compute(withData)
                            if (d == null) withData else {
                                val today = LocalDate.now(ZONE).toString()
                                val snaps = (st.snapshots.filterNot { it.date == today } +
                                    Snapshot(today, d.reserve, d.cardCommitted)).sortedBy { it.date }.takeLast(1200)
                                withData.copy(snapshots = snaps)
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e.message ?: "Falha ao atualizar")
            } finally {
                // Sai sempre, mesmo se algo der errado no meio.
                _ui.update { it.copy(syncing = false, syncStep = null) }
            }
        }
    }

    fun toggleHide() = mutate { it.copy(hideValues = !it.hideValues) }

    fun setSourcePref(id: String, include: Boolean? = null, cdiPercent: Double? = null, clearCdi: Boolean = false) = mutate { st ->
        val cur = st.sourcePrefs[id] ?: SourcePref()
        val next = cur.copy(
            includeInReserve = include ?: cur.includeInReserve,
            cdiPercent = if (clearCdi) null else (cdiPercent ?: cur.cdiPercent),
        )
        st.copy(sourcePrefs = st.sourcePrefs + (id to next))
    }

    /** Dia do fechamento da fatura de um cartão; null = não informado. */
    fun setClosingDay(id: String, day: Int?) = mutate { st ->
        st.copy(sourcePrefs = st.sourcePrefs + (id to (st.sourcePrefs[id] ?: SourcePref()).copy(closingDay = day)))
    }

    fun addGoal(name: String, target: Double) = mutate {
        it.copy(goals = it.goals + Goal(UUID.randomUUID().toString(), name.trim().ifBlank { "Meta" }, target))
    }

    fun removeGoal(id: String) = mutate { st -> st.copy(goals = st.goals.filterNot { it.id == id }) }

    fun setCdiFallback(v: Double) = mutate { it.copy(cdiFallback = v) }

    fun setExternalCard(key: String, external: Boolean) = mutate {
        it.copy(externalCardKeys = if (external) it.externalCardKeys + key else it.externalCardKeys - key)
    }

    /** Marca a assinatura como cancelada (ou desfaz). Uma cobrança depois da última conhecida a traz de volta. */
    fun setSubscriptionCancelled(r: Recurring, cancelled: Boolean) = mutate {
        it.copy(cancelledSubs = if (cancelled) it.cancelledSubs + (r.key to r.lastCharge.toString()) else it.cancelledSubs - r.key)
    }

    fun setSalary(value: Double?, day: Int?) = mutate {
        it.copy(salary = value?.takeIf { v -> v > 0 }, salaryDay = day?.coerceIn(1, 31))
    }

    fun wipeAll() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { store.wipe() }
            _ui.value = UiState(loading = false)
        }
    }
}

/** Tempo máximo de uma atualização inteira; depois disso ela para e o app mostra os dados salvos. */
private const val SYNC_LIMIT_MS = 3 * 60 * 1000L
