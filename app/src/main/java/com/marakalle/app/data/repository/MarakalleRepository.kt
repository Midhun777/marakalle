package com.marakalle.app.data.repository

import android.content.Context
import com.marakalle.app.data.local.MarakalleDatabase
import com.marakalle.app.data.local.toDomain
import com.marakalle.app.data.local.toEntity
import com.marakalle.app.domain.Category
import com.marakalle.app.domain.Reminder
import com.marakalle.app.domain.ReminderSchedule
import com.marakalle.app.domain.ReminderWithSchedules
import com.marakalle.app.domain.ScheduleCalculator
import com.marakalle.app.domain.Task
import com.marakalle.app.notifications.AlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MarakalleRepository(
    context: Context,
    private val database: MarakalleDatabase,
) {
    private val appContext = context.applicationContext
    private val categoryDao = database.categoryDao()
    private val reminderDao = database.reminderDao()
    private val taskDao = database.taskDao()

    val categoriesFlow: Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    val remindersFlow: Flow<List<ReminderWithSchedules>> =
        reminderDao.observeAllWithSchedules().map { list -> list.map { it.toDomain() } }

    val tasksFlow: Flow<List<Task>> =
        taskDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getReminderById(id: Long): ReminderWithSchedules? = withContext(Dispatchers.IO) {
        reminderDao.getByIdWithSchedules(id)?.toDomain()
    }

    suspend fun saveReminder(reminder: Reminder, schedules: List<ReminderSchedule>): Long =
        withContext(Dispatchers.IO) {
            database.ensureSeeded()
            val now = System.currentTimeMillis()
            val isNew = reminder.id == 0L

            // Cancel previous alarms if editing an existing reminder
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
    }

    suspend fun deleteReminder(id: Long) = withContext(Dispatchers.IO) {
        reminderDao.getSchedulesForReminder(id).forEach {
            AlarmScheduler.cancelReminderSchedule(appContext, it.id)
        }
        reminderDao.deleteReminderById(id)
    }

    suspend fun restoreReminder(snapshot: ReminderWithSchedules) = withContext(Dispatchers.IO) {
        saveReminder(
            reminder = snapshot.reminder.copy(id = 0L),
            schedules = snapshot.schedules.map { it.copy(id = 0L, reminderId = 0L) },
        )
    }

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
    }

    suspend fun deleteTask(id: Long) = withContext(Dispatchers.IO) {
        AlarmScheduler.cancelTaskReminder(appContext, id)
        taskDao.deleteById(id)
    }

    suspend fun clearBrokenReminderSound(uriString: String) = withContext(Dispatchers.IO) {
        reminderDao.clearBrokenSoundUri(uriString)
    }
}
