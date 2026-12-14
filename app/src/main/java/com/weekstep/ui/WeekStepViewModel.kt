package com.weekstep.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.weekstep.AppContainer
import com.weekstep.data.*
import com.weekstep.domain.*
import com.weekstep.R
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AppState(
    val goals: List<WeeklyGoal> = emptyList(),
    val chart: StatisticsData = StatisticsData.calculate(emptyList(), emptyList(), LocalDate.now()),
    val loading: Boolean = true,
    val entries: List<ActivityEntry> = emptyList(),
    val summary: WeeklySummary = WeeklyCalculator.calculate(emptyList(), GoalRepository.DEFAULT_METERS, LocalDate.now()),
    val loadError: Int? = null,
    val preferences: AppPreferences = AppPreferences(),
    val insights: WeeklyInsights = WeeklyInsights(0, null, 0, 0, null),
    val nextWeekGoal: Long? = null,
    val today: LocalDate = LocalDate.now(),
    val stats: WeeklyActivityStats = WeeklyActivityStats.calculate(emptyList(), LocalDate.now()),
)

class WeekStepViewModel(private val container: AppContainer, private val refreshWidget: suspend () -> Unit) : ViewModel() {
    private val today = flow { while (true) { emit(LocalDate.now()); delay(30_000) } }.distinctUntilChanged()
    val state = combine(container.activities.entries, container.goals.goals, container.preferences.settings, today) { entries, goals, preferences, date ->
        val distances = entries.map { DistanceEntry(LocalDate.ofEpochDay(it.epochDay), it.distanceMeters) }
        AppState(loading = false, entries = entries, goals = goals, summary = WeeklyCalculator.calculate(distances,
            GoalRepository.effectiveGoal(goals, date), date), preferences = preferences,
            insights = WeeklyInsights.calculate(distances, goals.map { GoalChange(LocalDate.ofEpochDay(it.weekStartEpochDay), it.targetMeters) }, date),
            chart = StatisticsData.calculate(distances, goals.map { GoalChange(LocalDate.ofEpochDay(it.weekStartEpochDay), it.targetMeters) }, date),
            today = date, stats = WeeklyActivityStats.calculate(entries.map { ActivityMetrics(LocalDate.ofEpochDay(it.epochDay), it.distanceMeters, it.durationMillis, it.caloriesKcal) }, date),
            nextWeekGoal = goals.firstOrNull { it.weekStartEpochDay == GoalRepository.weekStart(date).plusWeeks(1).toEpochDay() }?.targetMeters)
    }.catch { emit(AppState(loading = false, loadError = R.string.load_error)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppState())
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _error = MutableStateFlow<Int?>(null)
    val error = _error.asStateFlow()
    fun clearError() { _error.value = null }
    private fun mutate(onSuccess: () -> Unit = {}, action: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                action()
                onSuccess()
                try { refreshWidget() } catch (e: CancellationException) { throw e } catch (_: Exception) {
                    _error.value = R.string.refresh_error
                }
            } catch (e: CancellationException) { throw e } catch (_: Exception) {
                _error.value = R.string.save_error
            } finally { _busy.value = false }
        }
    }
    val backupState = MutableStateFlow(BackupUiState())
    private fun backupWork(action: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { action() } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { backupState.value = backupState.value.copy(message = R.string.backup_failed) }
            finally { _busy.value = false }
        }
    }
    fun exportBackup(resolver: android.content.ContentResolver, uri: android.net.Uri) = backupWork {
        val text = com.weekstep.backup.BackupCodec.encode(container.backups.export())
        checkNotNull(resolver.openOutputStream(uri, "wt")).use { it.write(text.toByteArray(Charsets.UTF_8)) }
        backupState.value = BackupUiState(message = R.string.backup_exported)
    }
    fun previewBackup(resolver: android.content.ContentResolver, uri: android.net.Uri) = backupWork {
        backupState.value = BackupUiState()
        val doc = checkNotNull(resolver.openInputStream(uri)).use(com.weekstep.backup.BackupCodec::read)
        backupState.value = BackupUiState(document = doc, preview = container.backups.preview(doc))
    }
    fun cancelBackup() { if (!_busy.value) backupState.value = BackupUiState() }
    fun importBackup(mode: com.weekstep.backup.ImportMode) = backupWork {
        val current = backupState.value
        container.backups.apply(checkNotNull(current.document), mode, checkNotNull(current.preview).revision)
        backupState.value = BackupUiState(message = R.string.backup_imported)
        try { refreshWidget() } catch (e: CancellationException) { throw e } catch (_: Exception) { _error.value = R.string.refresh_error }
    }
    fun save(entry: ActivityEntry, onSuccess: () -> Unit) = mutate(onSuccess) { container.activities.save(entry) }
    fun delete(entry: ActivityEntry, onSuccess: () -> Unit) = mutate(onSuccess) { container.activities.delete(entry.id) }
    fun setGoal(meters: Long, onSuccess: () -> Unit) = mutate(onSuccess) { container.goals.setGoal(meters) }
    fun setLanguage(language: AppLanguage) = mutate { container.preferences.setLanguage(language) }
    fun setWidgetFields(fields: Set<WidgetField>) = mutate { container.preferences.setWidgetFields(fields) }
    fun acceptGoalSuggestion(week: LocalDate, meters: Long) = mutate {
        val current = state.value
        val now = LocalDate.now()
        check(week == GoalRepository.weekStart(now).plusWeeks(1) && current.nextWeekGoal == null &&
            current.insights.suggestedTargetMeters == meters && current.preferences.dismissedGoalWeek != week.toEpochDay())
        container.goals.setNextWeekGoal(meters, now)
    }
    fun dismissGoalSuggestion(week: LocalDate) = mutate { container.preferences.dismissGoalWeek(week.toEpochDay()) }
    fun setSuggestions(enabled: Boolean) = mutate { container.preferences.setSuggestions(enabled) }
    fun setNextWeekGoal(meters: Long) = mutate { container.goals.setNextWeekGoal(meters) }
}

data class BackupUiState(val document: com.weekstep.backup.BackupDocument? = null, val preview: com.weekstep.backup.ImportPreview? = null, val message: Int? = null)
