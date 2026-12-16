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
import com.matheus.patrimonio.domain.LocalState
import com.matheus.patrimonio.domain.Snapshot
import com.matheus.patrimonio.domain.SourcePref
import com.matheus.patrimonio.domain.ZONE
import com.matheus.patrimonio.ui.components.ItemDraft
import com.matheus.patrimonio.ui.components.draftsToItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val screen: Screen = Screen.HOME,
    /** Última aba aberta, para onde as telas de detalhe voltam. */
    val tab: Screen = Screen.HOME,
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
    fun dismissError() = _ui.update { it.copy(error = null) }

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
                        error = "Credenciais OK, mas não consegui buscar suas conexões automaticamente " +
                            "(a Pluggy deixa essa busca desligada até o suporte liberar). Adicione os Item IDs por enquanto.",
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

    fun discoverItems() {
        viewModelScope.launch {
            val creds = withContext(Dispatchers.IO) { store.loadCredentials() } ?: return@launch
            val found = SyncService.discoverItems(creds)
            if (found == null) {
                _ui.update { it.copy(error = "A busca automática ainda não está liberada na sua conta Pluggy.") }
                return@launch
            }
            val merged = mergeItems(_ui.value.local.items, found)
            if (merged.size == _ui.value.local.items.size) {
                _ui.update { it.copy(error = "Nenhuma conexão nova encontrada.") }
                return@launch
            }
            mutate { it.copy(items = merged) }
            refresh(force = true)
        }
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

    /** Ao abrir o app: busca dados e pede atualização ao banco se o dado tiver mais de 2h. */
    fun autoRefresh() {
        val s = _ui.value
        if (!s.hasCredentials || s.syncing) return
        val last = s.local.lastSync?.fetchedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
        if (last != null && Duration.between(last, Instant.now()) < Duration.ofMinutes(5)) return
        refresh(force = false)
    }

    /** force = puxar para atualizar: sempre pede dados novos ao banco. */
    fun refresh(force: Boolean) {
        if (_ui.value.syncing) return
        viewModelScope.launch {
            val creds = withContext(Dispatchers.IO) { store.loadCredentials() } ?: return@launch
            val found = SyncService.discoverItems(creds)
            if (found != null) {
                val merged = mergeItems(_ui.value.local.items, found)
                if (merged.size != _ui.value.local.items.size) mutate { it.copy(items = merged) }
            }
            val items = _ui.value.local.items
            if (items.isEmpty()) return@launch
            _ui.update { it.copy(syncing = true, syncStep = "Atualizando…", error = null) }
            val result = runCatching {
                SyncService.sync(creds, items, if (force) Duration.ZERO else Duration.ofHours(2)) { step ->
                    _ui.update { it.copy(syncStep = step) }
                }
            }
            result.onSuccess { data ->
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
                _ui.update { it.copy(syncing = false, syncStep = null) }
            }.onFailure { e ->
                _ui.update {
                    it.copy(
                        syncing = false, syncStep = null,
                        error = (e.message ?: "Falha ao atualizar") + if (it.local.lastSync != null) " · mostrando os últimos dados salvos." else "",
                    )
                }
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

    fun addGoal(name: String, target: Double) = mutate {
        it.copy(goals = it.goals + Goal(UUID.randomUUID().toString(), name.trim().ifBlank { "Meta" }, target))
    }

    fun removeGoal(id: String) = mutate { st -> st.copy(goals = st.goals.filterNot { it.id == id }) }

    fun setCdiFallback(v: Double) = mutate { it.copy(cdiFallback = v) }

    fun setExternalCard(key: String, external: Boolean) = mutate {
        it.copy(externalCardKeys = if (external) it.externalCardKeys + key else it.externalCardKeys - key)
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
