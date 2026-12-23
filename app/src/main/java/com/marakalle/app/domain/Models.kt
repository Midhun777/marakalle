package com.marakalle.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class Priority(val label: String, val sortRank: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
}

enum class RepeatType(val label: String) {
    ONCE("Never"),
    DAILY("Every day"),
    WEEKLY("Every week"),
    MONTHLY("Every month"),
    CUSTOM_DAYS("Custom days"),
    CUSTOM_INTERVAL("Every N days"),
}

enum class ReminderFilter(val label: String) {
    ALL("All"),
    UPCOMING("Upcoming"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
}

enum class TaskFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    COMPLETED("Completed"),
}

enum class OccurrenceStatus(val label: String) {
    FIRED("Triggered"),
    TAKEN("Done"),
    SKIPPED("Skipped"),
    SNOOZED("Snoozed"),
    MISSED("Missed"),
}

enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer"),
}

enum class MoneyTab(val label: String) {
    RECORDS("Records"),
    ANALYSIS("Analysis"),
    BUDGETS("Budgets"),
    ACCOUNTS("Accounts"),
}

data class Category(
    val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val sortOrder: Int = 0,
    val isSystem: Boolean = true,
)

data class ReminderSchedule(
    val id: Long = 0L,
    val reminderId: Long = 0L,
    val label: String = "",
    val hour: Int = 8,
    val minute: Int = 0,
    val repeatType: RepeatType = RepeatType.DAILY,
    /** Bitmask: Mon=1, Tue=2, Wed=4, Thu=8, Fri=16, Sat=32, Sun=64 */
    val selectedDaysMask: Int = WEEKDAY_ALL_MASK,
    val intervalDays: Int = 1,
    val startDateEpochDay: Long = LocalDate.now().toEpochDay(),
    val endDateEpochDay: Long? = null,
    val enabled: Boolean = true,
    val lastTriggeredAt: Long? = null,
    val nextTriggerAt: Long? = null,
) {
    val time: LocalTime get() = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    val startDate: LocalDate get() = LocalDate.ofEpochDay(startDateEpochDay)
    val endDate: LocalDate? get() = endDateEpochDay?.let { LocalDate.ofEpochDay(it) }

    fun isDaySelected(dayOfWeek: DayOfWeek): Boolean {
        val bit = 1 shl (dayOfWeek.value - 1)
        return (selectedDaysMask and bit) != 0
    }

    fun toggleDay(dayOfWeek: DayOfWeek): Int {
        val bit = 1 shl (dayOfWeek.value - 1)
        return selectedDaysMask xor bit
    }

    companion object {
        const val WEEKDAY_MON = 1 shl 0
        const val WEEKDAY_TUE = 1 shl 1
        const val WEEKDAY_WED = 1 shl 2
        const val WEEKDAY_THU = 1 shl 3
        const val WEEKDAY_FRI = 1 shl 4
        const val WEEKDAY_SAT = 1 shl 5
        const val WEEKDAY_SUN = 1 shl 6
        const val WEEKDAY_WORKDAYS = WEEKDAY_MON or WEEKDAY_TUE or WEEKDAY_WED or WEEKDAY_THU or WEEKDAY_FRI
        const val WEEKDAY_ALL_MASK = WEEKDAY_WORKDAYS or WEEKDAY_SAT or WEEKDAY_SUN
    }
}

data class Reminder(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val categoryId: String = CategoryDefaults.PERSONAL_ID,
    val priority: Priority = Priority.MEDIUM,
    val enabled: Boolean = true,
    val completed: Boolean = false,
    val soundUri: String? = null,
    val soundLabel: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class ReminderWithSchedules(
    val reminder: Reminder,
    val schedules: List<ReminderSchedule>,
    val category: Category?,
) {
    val activeSchedules: List<ReminderSchedule>
        get() = schedules.filter { it.enabled }

    val nextTriggerAt: Long?
        get() = if (!reminder.enabled || reminder.completed) null
        else activeSchedules.mapNotNull { it.nextTriggerAt }.minOrNull()

    val nextSchedule: ReminderSchedule?
        get() = if (!reminder.enabled || reminder.completed) null
        else activeSchedules.filter { it.nextTriggerAt != null }.minByOrNull { it.nextTriggerAt!! }
            ?: schedules.minByOrNull { it.hour * 60 + it.minute }
}

data class ReminderLog(
    val id: Long = 0L,
    val reminderId: Long,
    val scheduleId: Long,
    val reminderTitle: String,
    val scheduleLabel: String = "",
    val categoryId: String = CategoryDefaults.PERSONAL_ID,
    val scheduledAt: Long,
    val status: OccurrenceStatus,
    val actedAt: Long? = null,
    val occurrenceKey: String,
    val note: String = "",
)

data class Task(
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val categoryId: String = CategoryDefaults.PERSONAL_ID,
    val priority: Priority = Priority.MEDIUM,
    val dueDateEpochDay: Long? = null,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val dueDate: LocalDate? get() = dueDateEpochDay?.let { LocalDate.ofEpochDay(it) }
    val reminderTime: LocalTime?
        get() = if (reminderHour != null && reminderMinute != null) {
            LocalTime.of(reminderHour.coerceIn(0, 23), reminderMinute.coerceIn(0, 59))
        } else null
}

data class ExpenseAccount(
    val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val initialBalancePaise: Long = 0L,
    val sortOrder: Int = 0,
    val isSystem: Boolean = false,
)

data class ExpenseCategory(
    val id: String,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: Long,
    val monthlyBudgetPaise: Long? = null,
    val sortOrder: Int = 0,
    val isSystem: Boolean = false,
)

data class ExpenseTransaction(
    val id: Long = 0L,
    val type: TransactionType,
    val amountPaise: Long,
    val accountId: String,
    val toAccountId: String? = null,
    val categoryId: String? = null,
    val dateEpochDay: Long = LocalDate.now().toEpochDay(),
    val timeHour: Int = LocalTime.now().hour,
    val timeMinute: Int = LocalTime.now().minute,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(dateEpochDay)
    val time: LocalTime get() = LocalTime.of(timeHour.coerceIn(0, 23), timeMinute.coerceIn(0, 59))
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val notificationSoundUri: String? = null,
    val notificationSoundLabel: String = DEFAULT_SOUND_LABEL,
    val soundChannelVersion: Int = 1,
    val vibrationEnabled: Boolean = true,
    val defaultSnoozeMinutes: Int = 10,
    val defaultPriority: Priority = Priority.MEDIUM,
    val defaultCategoryId: String = CategoryDefaults.PERSONAL_ID,
    val defaultRepeatType: RepeatType = RepeatType.DAILY,
    val use24HourClock: Boolean = false,
    val currencySymbol: String = DEFAULT_CURRENCY_SYMBOL,
    val showDecimals: Boolean = true,
    val monthlyBudgetPaise: Long = 0L,
) {
    companion object {
        const val DEFAULT_SOUND_LABEL = "Marakalle Default"
        const val DEFAULT_CURRENCY_SYMBOL = "₹"
    }
}
