package com.marakalle.app.data.repository

import android.content.Context
import com.marakalle.app.data.local.MarakalleDatabase
import com.marakalle.app.data.local.ReminderLogEntity
import com.marakalle.app.data.local.toDomain
import com.marakalle.app.data.local.toEntity
import com.marakalle.app.domain.AdherenceCalculator
import com.marakalle.app.domain.Category
import com.marakalle.app.domain.ExpenseAccount
import com.marakalle.app.domain.ExpenseCategory
import com.marakalle.app.domain.ExpenseTransaction
import com.marakalle.app.domain.OccurrenceStatus
import com.marakalle.app.domain.Reminder
import com.marakalle.app.domain.ReminderLog
import com.marakalle.app.domain.ReminderSchedule
import com.marakalle.app.domain.ReminderWithSchedules
import com.marakalle.app.domain.ScheduleCalculator
import com.marakalle.app.domain.Task
import com.marakalle.app.notifications.AlarmScheduler
import com.marakalle.app.widget.MarakalleWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

class MarakalleRepository(
    context: Context,
    private val database: MarakalleDatabase,
) {
    private val appContext = context.applicationContext
    private val categoryDao = database.categoryDao()
    private val reminderDao = database.reminderDao()
    private val reminderLogDao = database.reminderLogDao()
    private val taskDao = database.taskDao()
    private val expenseDao = database.expenseDao()

    val categoriesFlow: Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    val remindersFlow: Flow<List<ReminderWithSchedules>> =
        reminderDao.observeAllWithSchedules().map { list -> list.map { it.toDomain() } }

    val reminderLogsFlow: Flow<List<ReminderLog>> =
        reminderLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    val tasksFlow: Flow<List<Task>> =
        taskDao.observeAll().map { list -> list.map { it.toDomain() } }

    val expenseAccountsFlow: Flow<List<ExpenseAccount>> =
        expenseDao.observeAccounts().map { list -> list.map { it.toDomain() } }

    val expenseCategoriesFlow: Flow<List<ExpenseCategory>> =
        expenseDao.observeCategories().map { list -> list.map { it.toDomain() } }

    val expenseTransactionsFlow: Flow<List<ExpenseTransaction>> =
        expenseDao.observeTransactions().map { list -> list.map { it.toDomain() } }

    suspend fun getReminderById(id: Long): ReminderWithSchedules? = withContext(Dispatchers.IO) {
        reminderDao.getByIdWithSchedules(id)?.toDomain()
    }

    suspend fun saveReminder(reminder: Reminder, schedules: List<ReminderSchedule>): Long =
        withContext(Dispatchers.IO) {
            database.ensureSeeded()
            val now = System.currentTimeMillis()
            val isNew = reminder.id == 0L

            if (!isNew) {
                reminderDao.getSchedulesForReminder(reminder.id).forEach {
                    AlarmScheduler.cancelReminderSchedule(appContext, it.id)
                }
            }

            val savedReminderId = if (isNew) {
                reminderDao.insertReminder(
                    reminder.copy(createdAt = now, updatedAt = now).toEntity(),
                )
            } else {
                reminderDao.updateReminder(
                    reminder.copy(updatedAt = now).toEntity(),
                )
                reminderDao.deleteSchedulesForReminder(reminder.id)
                reminder.id
            }

            val scheduleEntities = schedules.map { sched ->
                val nextTrigger = if (reminder.enabled && !reminder.completed && sched.enabled) {
                    ScheduleCalculator.computeNextTriggerMillis(sched, afterMillis = now)
                } else null
                sched.copy(id = 0L, reminderId = savedReminderId, nextTriggerAt = nextTrigger)
                    .toEntity(savedReminderId)
            }

            val insertedIds = reminderDao.insertSchedules(scheduleEntities)

            if (reminder.enabled && !reminder.completed) {
                insertedIds.forEachIndexed { idx, schedId ->
                    val nextTrigger = scheduleEntities[idx].nextTriggerAt
                    if (nextTrigger != null) {
                        AlarmScheduler.scheduleReminderOccurrence(
                            context = appContext,
                            reminderId = savedReminderId,
                            scheduleId = schedId,
                            triggerAtMillis = nextTrigger,
                        )
                    }
                }
            }
            MarakalleWidgetUpdater.refreshAll(appContext)
            savedReminderId
        }

    suspend fun setReminderEnabled(id: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val full = reminderDao.getByIdWithSchedules(id) ?: return@withContext
        reminderDao.setReminderEnabled(id, enabled, now)
        if (enabled && !full.reminder.completed) {
            for (entity in full.schedules) {
                val sched = entity.toDomain()
                if (sched.enabled) {
                    val next = ScheduleCalculator.computeNextTriggerMillis(sched, afterMillis = now)
                    reminderDao.updateScheduleNextTrigger(sched.id, next)
                    if (next != null) {
                        AlarmScheduler.scheduleReminderOccurrence(appContext, id, sched.id, next)
                    }
                }
            }
        } else {
            for (entity in full.schedules) {
                AlarmScheduler.cancelReminderSchedule(appContext, entity.id)
                reminderDao.updateScheduleNextTrigger(entity.id, null)
            }
        }
        MarakalleWidgetUpdater.refreshAll(appContext)
    }

    suspend fun setReminderCompleted(id: Long, completed: Boolean) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val full = reminderDao.getByIdWithSchedules(id) ?: return@withContext
        val shouldEnable = !completed
        reminderDao.setReminderCompleted(id, completed, shouldEnable, now)
        if (completed) {
            for (entity in full.schedules) {
                AlarmScheduler.cancelReminderSchedule(appContext, entity.id)
                reminderDao.updateScheduleNextTrigger(entity.id, null)
            }
        } else {
            for (entity in full.schedules) {
                val sched = entity.toDomain()
                if (sched.enabled) {
                    val next = ScheduleCalculator.computeNextTriggerMillis(sched, afterMillis = now)
                    reminderDao.updateScheduleNextTrigger(sched.id, next)
                    if (next != null) {
                        AlarmScheduler.scheduleReminderOccurrence(appContext, id, sched.id, next)
                    }
                }
            }
        }
        MarakalleWidgetUpdater.refreshAll(appContext)
    }

    suspend fun deleteReminder(id: Long) = withContext(Dispatchers.IO) {
        reminderDao.getSchedulesForReminder(id).forEach {
            AlarmScheduler.cancelReminderSchedule(appContext, it.id)
        }
        reminderDao.deleteReminderById(id)
        MarakalleWidgetUpdater.refreshAll(appContext)
    }

    suspend fun restoreReminder(snapshot: ReminderWithSchedules) = withContext(Dispatchers.IO) {
        saveReminder(
            reminder = snapshot.reminder.copy(id = 0L),
            schedules = snapshot.schedules.map { it.copy(id = 0L, reminderId = 0L) },
        )
    }

    // --- Reminder History & Adherence ---

    suspend fun markStaleLogsMissed() = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - AdherenceCalculator.STALE_FIRED_MS
        reminderLogDao.markStaleFiredAsMissed(cutoff)
    }

    suspend fun updateLogStatus(logId: Long, status: OccurrenceStatus) = withContext(Dispatchers.IO) {
        reminderLogDao.updateStatusById(logId, status.name, System.currentTimeMillis())
    }

    suspend fun logManualOccurrence(
        item: ReminderWithSchedules,
        schedule: ReminderSchedule,
        date: LocalDate,
        status: OccurrenceStatus,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val scheduledAt = date.atTime(schedule.time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val key = ScheduleCalculator.occurrenceKey("rem", schedule.id, scheduledAt)
        val existing = reminderLogDao.getByKey(key)
        if (existing != null) {
            reminderLogDao.updateStatusById(existing.id, status.name, now)
        } else {
            reminderLogDao.upsert(
                ReminderLogEntity(
                    reminderId = item.reminder.id,
                    scheduleId = schedule.id,
                    reminderTitle = item.reminder.title,
                    scheduleLabel = schedule.label,
                    categoryId = item.reminder.categoryId,
                    scheduledAt = scheduledAt,
                    status = status.name,
                    actedAt = now,
                    occurrenceKey = key,
                    note = "",
                ),
            )
        }
    }

    suspend fun clearAllLogs() = withContext(Dispatchers.IO) {
        reminderLogDao.deleteAll()
    }

    // --- Tasks ---

    suspend fun saveTask(task: Task): Long = withContext(Dispatchers.IO) {
        database.ensureSeeded()
        val now = System.currentTimeMillis()
        val savedId = if (task.id == 0L) {
            taskDao.insert(task.copy(createdAt = now, updatedAt = now).toEntity())
        } else {
            taskDao.update(task.copy(updatedAt = now).toEntity())
            task.id
        }
        val persisted = task.copy(id = savedId, updatedAt = now)
        AlarmScheduler.scheduleTaskReminder(appContext, persisted)
        MarakalleWidgetUpdater.refreshAll(appContext)
        savedId
    }

    suspend fun setTaskCompleted(task: Task, completed: Boolean) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val completedAt = if (completed) now else null
        taskDao.setCompleted(task.id, completed, completedAt, now)
        if (completed) {
            AlarmScheduler.cancelTaskReminder(appContext, task.id)
        } else {
            AlarmScheduler.scheduleTaskReminder(
                appContext,
                task.copy(completed = false, completedAt = null, updatedAt = now),
            )
        }
        MarakalleWidgetUpdater.refreshAll(appContext)
    }

    suspend fun deleteTask(id: Long) = withContext(Dispatchers.IO) {
        AlarmScheduler.cancelTaskReminder(appContext, id)
        taskDao.deleteById(id)
        MarakalleWidgetUpdater.refreshAll(appContext)
    }

    suspend fun clearBrokenReminderSound(uriString: String) = withContext(Dispatchers.IO) {
        reminderDao.clearBrokenSoundUri(uriString)
    }

    // --- Expense Tracker ---

    suspend fun saveExpenseTransaction(tx: ExpenseTransaction): Long = withContext(Dispatchers.IO) {
        database.ensureSeeded()
        val now = System.currentTimeMillis()
        val savedId = if (tx.id == 0L) {
            expenseDao.insertTransaction(tx.copy(createdAt = now, updatedAt = now).toEntity())
        } else {
            expenseDao.updateTransaction(tx.copy(updatedAt = now).toEntity())
            tx.id
        }
        MarakalleWidgetUpdater.refreshAll(appContext)
        savedId
    }

    suspend fun deleteExpenseTransaction(id: Long) = withContext(Dispatchers.IO) {
        expenseDao.deleteTransactionById(id)
        MarakalleWidgetUpdater.refreshAll(appContext)
    }

    suspend fun saveExpenseAccount(account: ExpenseAccount) = withContext(Dispatchers.IO) {
        database.ensureSeeded()
        expenseDao.upsertAccount(account.toEntity())
        MarakalleWidgetUpdater.refreshAll(appContext)
    }

    suspend fun deleteExpenseAccount(id: String): Boolean = withContext(Dispatchers.IO) {
        val used = expenseDao.countTransactionsForAccount(id)
        if (used > 0) return@withContext false
        expenseDao.deleteAccountById(id)
        MarakalleWidgetUpdater.refreshAll(appContext)
        true
    }

    suspend fun saveExpenseCategory(category: ExpenseCategory) = withContext(Dispatchers.IO) {
        database.ensureSeeded()
        expenseDao.upsertCategory(category.toEntity())
    }

    suspend fun setExpenseCategoryBudget(categoryId: String, budgetPaise: Long?) = withContext(Dispatchers.IO) {
        expenseDao.setCategoryBudget(categoryId, budgetPaise?.takeIf { it > 0L })
    }

    suspend fun deleteExpenseCategory(categoryId: String) = withContext(Dispatchers.IO) {
        expenseDao.deleteCategoryById(categoryId)
    }
}
