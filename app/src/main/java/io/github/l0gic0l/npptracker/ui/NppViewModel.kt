package io.github.l0gic0l.npptracker.ui

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.l0gic0l.npptracker.alerts.DailyCheck
import io.github.l0gic0l.npptracker.data.AlertPrefs
import io.github.l0gic0l.npptracker.data.AlertStore
import io.github.l0gic0l.npptracker.data.CatalogParser
import io.github.l0gic0l.npptracker.data.CuratedFile
import io.github.l0gic0l.npptracker.data.EventReports
import io.github.l0gic0l.npptracker.data.LookStore
import io.github.l0gic0l.npptracker.data.NewReactorData
import io.github.l0gic0l.npptracker.data.NrcRepository
import io.github.l0gic0l.npptracker.data.PowerReport
import io.github.l0gic0l.npptracker.data.PowerStatus
import io.github.l0gic0l.npptracker.data.Reactor
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.data.RestartData
import io.github.l0gic0l.npptracker.data.RestartProject
import io.github.l0gic0l.npptracker.data.UiPrefs
import io.github.l0gic0l.npptracker.widget.FleetWidget
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

enum class UnitFilter { ALL, FULL, REDUCED, OFFLINE, STARRED }

enum class UnitSort { NAME, POWER_HIGH, POWER_LOW, CHANGE, STATE }

data class NppUiState(
    val units: List<ReactorUnit> = emptyList(),
    val reportDate: LocalDate? = null,
    val fetchedAt: Instant? = null,
    /** True until the first data (cached or downloaded) is available. */
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    /** A refresh failure to show once. */
    val errorMessage: String? = null,
    val starred: Set<String> = emptySet(),
    val query: String = "",
    val filter: UnitFilter = UnitFilter.ALL,
    val sort: UnitSort = UnitSort.NAME,
    val restarts: RestartData? = null,
    val newReactors: NewReactorData? = null,
) {
    fun unit(name: String?): ReactorUnit? = units.firstOrNull { it.name == name }

    /** The restart project for a unit in the NRC report, if it is being restarted. */
    fun restartFor(unitName: String): RestartProject? =
        restarts?.projects?.firstOrNull { it.nrcUnit == unitName }

    fun count(filter: UnitFilter): Int = units.count { it.matches(filter, starred) }

    val visibleUnits: List<ReactorUnit>
        get() {
            val q = query.trim()
            return units
                .filter { it.matches(filter, starred) }
                .filter { q.isEmpty() || it.matches(q) }
                .sortedWith(
                    when (sort) {
                        UnitSort.NAME -> compareBy { it.name }
                        UnitSort.POWER_HIGH -> compareByDescending<ReactorUnit> { it.power }.thenBy { it.name }
                        UnitSort.POWER_LOW -> compareBy<ReactorUnit> { it.power }.thenBy { it.name }
                        UnitSort.CHANGE -> compareByDescending<ReactorUnit> { kotlin.math.abs(it.change) }.thenBy { it.name }
                        UnitSort.STATE -> compareBy<ReactorUnit> { it.reactor?.state ?: "~" }.thenBy { it.name }
                    }
                )
        }
}

private fun ReactorUnit.matches(filter: UnitFilter, starred: Set<String>) = when (filter) {
    UnitFilter.ALL -> true
    UnitFilter.FULL -> status == PowerStatus.FULL
    UnitFilter.REDUCED -> status == PowerStatus.REDUCED
    UnitFilter.OFFLINE -> status == PowerStatus.OFFLINE
    UnitFilter.STARRED -> name in starred
}

private fun ReactorUnit.matches(query: String): Boolean {
    val r = reactor
    return listOfNotNull(name, r?.fullName, r?.state, r?.location, r?.operator, r?.type, r?.vendor)
        .any { it.contains(query, ignoreCase = true) }
}

class NppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NrcRepository(application)
    private val restartFile = CuratedFile(application, "restarts.json", RestartData::updated, CatalogParser::restarts)
    private val newReactorFile = CuratedFile(application, "newreactors.json", NewReactorData::updated, CatalogParser::newReactors)
    private val prefs = application.getSharedPreferences(AlertStore.FILE, Context.MODE_PRIVATE)
    private var reactors: Map<String, Reactor> = emptyMap()
    private var curatedJob: Job? = null

    /** Says why a unit went offline. Tests put their own pages behind it. */
    var events = EventReports()

    private val _state = MutableStateFlow(
        NppUiState(starred = prefs.getStringSet(AlertStore.STARRED, emptySet()).orEmpty().toSet())
    )
    val state: StateFlow<NppUiState> = _state.asStateFlow()

    private val lookStore = LookStore(prefs)
    private val _look = MutableStateFlow(lookStore.load())

    /** The look and motion chosen in Settings. */
    val look: StateFlow<UiPrefs> = _look.asStateFlow()

    fun changeLook(change: UiPrefs.() -> UiPrefs) = lookStore.save(_look.updateAndGet { it.change() })

    private val alertStore = AlertStore(prefs)
    private val _alerts = MutableStateFlow(alertStore.prefs)

    /** What the phone tells about while the app is closed. */
    val alerts: StateFlow<AlertPrefs> = _alerts.asStateFlow()

    fun changeAlerts(change: AlertPrefs.() -> AlertPrefs) {
        val before = _alerts.value
        val now = _alerts.updateAndGet { it.change() }
        // What is already on screen is not news.
        if (now.on && !before.on) alertStore.told = _state.value.reportDate
        alertStore.prefs = now
        if (now.on != before.on) DailyCheck.sync(getApplication())
    }

    private val _asked = MutableStateFlow<String?>(null)

    /** A unit that a notification asked for, until it is on show. */
    val asked: StateFlow<String?> = _asked.asStateFlow()

    fun showUnit(name: String?) {
        _asked.value = name
    }

    init {
        viewModelScope.launch {
            val restarts = runCatching { restartFile.load() }.getOrNull()
            val newReactors = runCatching { newReactorFile.load() }.getOrNull()
            _state.update { it.copy(restarts = restarts, newReactors = newReactors) }
            refreshCurated()
            reactors = repository.loadReactors()
            val cached = runCatching { repository.loadCachedReport() }.getOrNull()
            if (cached != null) show(cached)
            val stale = cached == null || Duration.between(cached.fetchedAt, Instant.now()) > MAX_CACHE_AGE
            if (stale) refreshReport()
        }
    }

    fun refresh() {
        refreshCurated()
        refreshReport()
    }

    private fun refreshReport() {
        if (_state.value.isRefreshing) return
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            try {
                show(repository.downloadReport())
            } catch (e: Exception) {
                _state.update {
                    it.copy(errorMessage = e.message ?: e.javaClass.simpleName, isLoading = false)
                }
            } finally {
                _state.update { it.copy(isRefreshing = false) }
            }
        }
    }

    /** Fetches the latest lists of restarts and new reactors; after a failure the current data is kept. */
    private fun refreshCurated() {
        if (curatedJob?.isActive == true) return
        curatedJob = viewModelScope.launch {
            val restarts = restartFile.download()
            val newReactors = newReactorFile.download()
            _state.update { state ->
                state.copy(
                    restarts = state.restarts?.let { restartFile.newer(it, restarts) } ?: restarts,
                    newReactors = state.newReactors?.let { newReactorFile.newer(it, newReactors) } ?: newReactors,
                )
            }
        }
    }

    fun errorShown() = _state.update { it.copy(errorMessage = null) }

    fun setQuery(query: String) = _state.update { it.copy(query = query) }

    fun setFilter(filter: UnitFilter) = _state.update { it.copy(filter = filter) }

    fun setSort(sort: UnitSort) = _state.update { it.copy(sort = sort) }

    fun toggleStar(name: String) {
        _state.update {
            val starred = if (name in it.starred) it.starred - name else it.starred + name
            prefs.edit { putStringSet(AlertStore.STARRED, starred) }
            it.copy(starred = starred)
        }
        refreshWidget()
    }

    private fun show(report: PowerReport) {
        // Every unit in the report is shown, even one that is missing from the bundled details.
        val units = report.history
            .map { (name, history) -> ReactorUnit(name, reactors[name], history) }
            .sortedBy { it.name }
        _state.update {
            it.copy(
                units = units,
                reportDate = units.mapNotNull { unit -> unit.latest?.date }.maxOrNull(),
                fetchedAt = report.fetchedAt,
                isLoading = false,
                errorMessage = null,
            )
        }
        refreshWidget()
    }

    private fun refreshWidget() {
        viewModelScope.launch { FleetWidget.refresh(getApplication()) }
    }

    private companion object {
        val MAX_CACHE_AGE: Duration = Duration.ofHours(1)
    }
}
