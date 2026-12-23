package com.marakalle.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.data.repository.MarakalleRepository
import com.marakalle.app.domain.AdherenceCalculator
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.domain.Category
import com.marakalle.app.domain.ExpenseCalculator
import com.marakalle.app.domain.ReminderWithSchedules
import com.marakalle.app.domain.ScheduleCalculator
import com.marakalle.app.domain.Task
import com.marakalle.app.domain.TransactionType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class HomeUiState(
    val settings: AppSettings = AppSettings(),
    val categories: List<Category> = emptyList(),
    val upcomingReminders: List<ReminderWithSchedules> = emptyList(),
    val todayTasks: List<Task> = emptyList(),
    val todayReminderCount: Int = 0,
    val pendingTaskCount: Int = 0,
    val completedTaskCount: Int = 0,
    val todayCompletedTaskCount: Int = 0,
    val totalTodayTaskCount: Int = 0,
    val currentStreakDays: Int = 0,
    val adherencePercent: Int = 0,
    val todaySpentPaise: Long = 0L,
    val monthSpentPaise: Long = 0L,
    val monthIncomePaise: Long = 0L,
)

class HomeViewModel(
    private val repository: MarakalleRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        combine(repository.remindersFlow, repository.reminderLogsFlow) { r, l -> r to l },
        repository.tasksFlow,
        repository.categoriesFlow,
        repository.expenseTransactionsFlow,
        settingsRepository.settingsFlow,
    ) { (reminders, logs), tasks, categories, transactions, settings ->
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val month = YearMonth.from(today)

        val activeUpcoming = reminders
            .filter { it.reminder.enabled && !it.reminder.completed && it.nextTriggerAt != null }
            .sortedBy { it.nextTriggerAt }
            .take(4)

        val dueTodayCount = reminders.count { item ->
            item.reminder.enabled && !item.reminder.completed &&
                item.schedules.any { ScheduleCalculator.isDueOnDate(it, today) }
        }

        val pendingCount = tasks.count { !it.completed }
        val completedCount = tasks.count { it.completed }

        val todayTasksAll = tasks.filter { task ->
            task.dueDate == today || (!task.completed && task.dueDate != null && task.dueDate!!.isBefore(today)) ||
                (task.dueDate == null && !task.completed)
        }.sortedWith(
            compareBy<Task> { it.completed }
                .thenByDescending { it.priority.sortRank }
                .thenBy { it.dueDateEpochDay ?: Long.MAX_VALUE },
        )

        val todayCompleted = todayTasksAll.count { it.completed }
        val adherence = AdherenceCalculator.summarize(logs)

        val todaySpent = transactions.sumOf {
            if (it.type == TransactionType.EXPENSE && it.dateEpochDay == todayEpoch) it.amountPaise else 0L
        }
        val monthSpent = ExpenseCalculator.totalSpentForMonth(
            transactions,
            month.atDay(1).toEpochDay(),
            month.atEndOfMonth().toEpochDay(),
        )
        val monthIncome = ExpenseCalculator.totalIncomeForMonth(
            transactions,
            month.atDay(1).toEpochDay(),
            month.atEndOfMonth().toEpochDay(),
        )

        HomeUiState(
            settings = settings,
            categories = categories,
            upcomingReminders = activeUpcoming,
            todayTasks = todayTasksAll.take(5),
            todayReminderCount = dueTodayCount,
            pendingTaskCount = pendingCount,
            completedTaskCount = completedCount,
            todayCompletedTaskCount = todayCompleted,
            totalTodayTaskCount = todayTasksAll.size,
            currentStreakDays = adherence.currentStreakDays,
            adherencePercent = adherence.adherencePercent,
            todaySpentPaise = todaySpent,
            monthSpentPaise = monthSpent,
            monthIncomePaise = monthIncome,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun toggleReminder(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.setReminderEnabled(id, enabled) }
    }

    fun toggleTask(task: Task, completed: Boolean) {
        viewModelScope.launch { repository.setTaskCompleted(task, completed) }
    }
}
