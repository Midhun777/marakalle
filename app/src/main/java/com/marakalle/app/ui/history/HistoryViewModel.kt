package com.marakalle.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.data.repository.MarakalleRepository
import com.marakalle.app.domain.AdherenceCalculator
import com.marakalle.app.domain.AdherenceSummary
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.domain.Category
import com.marakalle.app.domain.OccurrenceStatus
import com.marakalle.app.domain.ReminderAdherence
import com.marakalle.app.domain.ReminderLog
import com.marakalle.app.domain.ReminderSchedule
import com.marakalle.app.domain.ReminderWithSchedules
import com.marakalle.app.domain.ScheduleCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

enum class HistoryRange(val label: String, val days: Long?) {
    WEEK("7 Days", 7),
    MONTH("30 Days", 30),
    ALL("All Time", null),
}

data class TodayDueItem(
    val item: ReminderWithSchedules,
    val schedule: ReminderSchedule,
    val status: OccurrenceStatus?,
)

data class HistoryUiState(
    val settings: AppSettings = AppSettings(),
    val categories: List<Category> = emptyList(),
    val range: HistoryRange = HistoryRange.MONTH,
    val statusFilter: OccurrenceStatus? = null,
    val summary: AdherenceSummary = AdherenceSummary(),
    val perReminder: List<ReminderAdherence> = emptyList(),
    val todayDue: List<TodayDueItem> = emptyList(),
    val filteredLogs: List<ReminderLog> = emptyList(),
)

class HistoryViewModel(
    private val repository: MarakalleRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val rangeFlow = MutableStateFlow(HistoryRange.MONTH)
    private val statusFilterFlow = MutableStateFlow<OccurrenceStatus?>(null)

    init {
        viewModelScope.launch { repository.markStaleLogsMissed() }
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.reminderLogsFlow,
        repository.remindersFlow,
        repository.categoriesFlow,
        settingsRepository.settingsFlow,
        combine(rangeFlow, statusFilterFlow) { r, s -> r to s },
    ) { logs, reminders, categories, settings, (range, statusFilter) ->
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val sinceMillis = range.days?.let { days ->
            today.minusDays(days - 1).atStartOfDay(zone).toInstant().toEpochMilli()
        }

        val summary = AdherenceCalculator.summarize(logs, nowMillis = now, sinceMillis = sinceMillis, zoneId = zone)
        val windowLogs = if (sinceMillis != null) logs.filter { it.scheduledAt >= sinceMillis } else logs
        val perReminder = AdherenceCalculator.breakdownByReminder(windowLogs, nowMillis = now)

        val logByKey = logs.associateBy { it.occurrenceKey }
        val todayDue = mutableListOf<TodayDueItem>()
        for (item in reminders) {
            if (!item.reminder.enabled || item.reminder.completed) continue
            for (sched in item.schedules) {
                if (ScheduleCalculator.isDueOnDate(sched, today)) {
                    val scheduledAt = today.atTime(sched.time).atZone(zone).toInstant().toEpochMilli()
                    val key = ScheduleCalculator.occurrenceKey("rem", sched.id, scheduledAt)
                    val matchedLog = logByKey[key]
                    todayDue.add(
                        TodayDueItem(
                            item = item,
                            schedule = sched,
                            status = matchedLog?.let { AdherenceCalculator.effectiveStatus(it, now) },
                        ),
                    )
                }
            }
        }
        todayDue.sortWith(compareBy({ it.schedule.hour }, { it.schedule.minute }))

        val filteredLogs = windowLogs.filter { log ->
            if (statusFilter == null) true
            else AdherenceCalculator.effectiveStatus(log, now) == statusFilter
        }

        HistoryUiState(
            settings = settings,
            categories = categories,
            range = range,
            statusFilter = statusFilter,
            summary = summary,
            perReminder = perReminder,
            todayDue = todayDue,
            filteredLogs = filteredLogs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    fun setRange(range: HistoryRange) {
        rangeFlow.value = range
    }

    fun toggleStatusFilter(status: OccurrenceStatus) {
        statusFilterFlow.value = if (statusFilterFlow.value == status) null else status
    }

    fun markTodayItem(due: TodayDueItem, status: OccurrenceStatus) {
        viewModelScope.launch {
            repository.logManualOccurrence(due.item, due.schedule, LocalDate.now(), status)
        }
    }

    fun updateLogStatus(logId: Long, status: OccurrenceStatus) {
        viewModelScope.launch {
            repository.updateLogStatus(logId, status)
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
        }
    }
}
