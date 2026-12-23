package com.marakalle.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.data.repository.MarakalleRepository
import com.marakalle.app.domain.AdherenceCalculator
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.domain.Category
import com.marakalle.app.domain.ExpenseAccount
import com.marakalle.app.domain.ExpenseCategory
import com.marakalle.app.domain.ExpenseTransaction
import com.marakalle.app.domain.OccurrenceStatus
import com.marakalle.app.domain.ReminderSchedule
import com.marakalle.app.domain.ReminderWithSchedules
import com.marakalle.app.domain.ScheduleCalculator
import com.marakalle.app.domain.Task
import com.marakalle.app.domain.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class AgendaReminderEntry(
    val item: ReminderWithSchedules,
    val schedule: ReminderSchedule,
    val status: OccurrenceStatus?,
)

data class DayIndicators(
    val hasReminders: Boolean = false,
    val hasTasks: Boolean = false,
    val hasExpenses: Boolean = false,
)

data class CalendarUiState(
    val settings: AppSettings = AppSettings(),
    val selectedDate: LocalDate = LocalDate.now(),
    val displayedMonth: YearMonth = YearMonth.now(),
    val weekMode: Boolean = false,
    val categories: List<Category> = emptyList(),
    val expenseAccounts: List<ExpenseAccount> = emptyList(),
    val expenseCategories: List<ExpenseCategory> = emptyList(),
    val indicators: Map<LocalDate, DayIndicators> = emptyMap(),
    val agendaReminders: List<AgendaReminderEntry> = emptyList(),
    val agendaTasks: List<Task> = emptyList(),
    val agendaTransactions: List<ExpenseTransaction> = emptyList(),
    val selectedDaySpentPaise: Long = 0L,
)

class CalendarViewModel(
    private val repository: MarakalleRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val displayedMonthFlow = MutableStateFlow(YearMonth.now())
    private val weekModeFlow = MutableStateFlow(false)

    val uiState: StateFlow<CalendarUiState> = combine(
        combine(repository.remindersFlow, repository.reminderLogsFlow, repository.tasksFlow) { r, l, t ->
            Triple(r, l, t)
        },
        combine(repository.categoriesFlow, repository.expenseAccountsFlow, repository.expenseCategoriesFlow, repository.expenseTransactionsFlow) { c, a, ec, tx ->
            listOf(c, a, ec, tx)
        },
        settingsRepository.settingsFlow,
        combine(selectedDateFlow, displayedMonthFlow, weekModeFlow) { d, m, w -> Triple(d, m, w) },
    ) { (reminders, logs, tasks), lists, settings, (selectedDate, displayedMonth, weekMode) ->
        @Suppress("UNCHECKED_CAST")
        val categories = lists[0] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val accounts = lists[1] as List<ExpenseAccount>
        @Suppress("UNCHECKED_CAST")
        val expCategories = lists[2] as List<ExpenseCategory>
        @Suppress("UNCHECKED_CAST")
        val transactions = lists[3] as List<ExpenseTransaction>

        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val activeReminders = reminders.filter { it.reminder.enabled && !it.reminder.completed }

        val indicators = mutableMapOf<LocalDate, DayIndicators>()
        val startDay = displayedMonth.atDay(1)
        val endDay = displayedMonth.atEndOfMonth()
        var cursor = startDay
        while (!cursor.isAfter(endDay)) {
            val hasRem = activeReminders.any { item ->
                item.schedules.any { ScheduleCalculator.isDueOnDate(it, cursor) }
            }
            val hasTask = tasks.any { it.dueDate == cursor }
            val hasExp = transactions.any { it.date == cursor }
            if (hasRem || hasTask || hasExp) {
                indicators[cursor] = DayIndicators(hasRem, hasTask, hasExp)
            }
            cursor = cursor.plusDays(1)
        }

        val logByKey = logs.associateBy { it.occurrenceKey }
        val agendaReminders = mutableListOf<AgendaReminderEntry>()
        for (item in activeReminders) {
            for (sched in item.schedules) {
                if (ScheduleCalculator.isDueOnDate(sched, selectedDate)) {
                    val scheduledAt = selectedDate.atTime(sched.time).atZone(zone).toInstant().toEpochMilli()
                    val key = ScheduleCalculator.occurrenceKey("rem", sched.id, scheduledAt)
                    agendaReminders.add(
                        AgendaReminderEntry(
                            item = item,
                            schedule = sched,
                            status = logByKey[key]?.let { AdherenceCalculator.effectiveStatus(it, now) },
                        ),
                    )
                }
            }
        }
        agendaReminders.sortWith(compareBy({ it.schedule.hour }, { it.schedule.minute }))

        val agendaTasks = tasks.filter { it.dueDate == selectedDate }
            .sortedWith(compareBy<Task> { it.completed }.thenByDescending { it.priority.sortRank })

        val agendaTransactions = transactions.filter { it.date == selectedDate }
            .sortedWith(compareByDescending<ExpenseTransaction> { it.timeHour }.thenByDescending { it.timeMinute })

        val spentPaise = agendaTransactions.sumOf {
            if (it.type == TransactionType.EXPENSE) it.amountPaise else 0L
        }

        CalendarUiState(
            settings = settings,
            selectedDate = selectedDate,
            displayedMonth = displayedMonth,
            weekMode = weekMode,
            categories = categories,
            expenseAccounts = accounts,
            expenseCategories = expCategories,
            indicators = indicators,
            agendaReminders = agendaReminders,
            agendaTasks = agendaTasks,
            agendaTransactions = agendaTransactions,
            selectedDaySpentPaise = spentPaise,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState(),
    )

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
        displayedMonthFlow.value = YearMonth.from(date)
    }

    fun previousPeriod() {
        if (weekModeFlow.value) {
            val next = selectedDateFlow.value.minusDays(7)
            selectedDateFlow.value = next
            displayedMonthFlow.value = YearMonth.from(next)
        } else {
            displayedMonthFlow.value = displayedMonthFlow.value.minusMonths(1)
        }
    }

    fun nextPeriod() {
        if (weekModeFlow.value) {
            val next = selectedDateFlow.value.plusDays(7)
            selectedDateFlow.value = next
            displayedMonthFlow.value = YearMonth.from(next)
        } else {
            displayedMonthFlow.value = displayedMonthFlow.value.plusMonths(1)
        }
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        selectedDateFlow.value = today
        displayedMonthFlow.value = YearMonth.from(today)
    }

    fun setWeekMode(enabled: Boolean) {
        weekModeFlow.value = enabled
    }

    fun toggleTask(task: Task, completed: Boolean) {
        viewModelScope.launch { repository.setTaskCompleted(task, completed) }
    }

    fun markReminderStatus(entry: AgendaReminderEntry, status: OccurrenceStatus) {
        viewModelScope.launch {
            repository.logManualOccurrence(entry.item, entry.schedule, selectedDateFlow.value, status)
        }
    }
}
