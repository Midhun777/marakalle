package com.marakalle.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.marakalle.app.data.local.MarakalleDatabase
import com.marakalle.app.data.local.toDomain
import com.marakalle.app.domain.AdherenceCalculator
import com.marakalle.app.domain.ScheduleCalculator
import com.marakalle.app.domain.Task

/**
 * Reliable AlarmManager scheduler with deterministic [PendingIntent] URIs
 * so schedules never collide, duplicate, or overwrite each other.
 */
object AlarmScheduler {
    const val ACTION_FIRE_REMINDER = "com.marakalle.app.ACTION_FIRE_REMINDER"
    const val ACTION_FIRE_TASK = "com.marakalle.app.ACTION_FIRE_TASK"
    const val ACTION_FIRE_SNOOZE = "com.marakalle.app.ACTION_FIRE_SNOOZE"

    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_SCHEDULED_AT = "extra_scheduled_at"
    const val EXTRA_OCCURRENCE_KEY = "extra_occurrence_key"
    const val EXTRA_SNOOZE_TITLE = "extra_snooze_title"
    const val EXTRA_SNOOZE_BODY = "extra_snooze_body"
    const val EXTRA_SNOOZE_SOUND_URI = "extra_snooze_sound_uri"
    const val EXTRA_SNOOZE_SOUND_LABEL = "extra_snooze_sound_label"

    fun canScheduleExact(context: Context): Boolean {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleReminderOccurrence(
        context: Context,
        reminderId: Long,
        scheduleId: Long,
        triggerAtMillis: Long,
    ): Boolean {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = reminderPendingIntent(context, reminderId, scheduleId, triggerAtMillis)
        return setSmartAlarm(alarmManager, context, triggerAtMillis, pendingIntent)
    }

    fun cancelReminderSchedule(context: Context, scheduleId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
            data = Uri.parse("marakalle://alarm/schedule/$scheduleId")
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminderRequestCode(scheduleId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun scheduleTaskReminder(context: Context, task: Task): Long? {
        val triggerAt = ScheduleCalculator.computeTaskTriggerMillis(task)
        if (triggerAt == null) {
            cancelTaskReminder(context, task.id)
            return null
        }
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = taskPendingIntent(context, task.id, triggerAt)
        setSmartAlarm(alarmManager, context, triggerAt, pendingIntent)
        return triggerAt
    }

    fun cancelTaskReminder(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_FIRE_TASK
            data = Uri.parse("marakalle://alarm/task/$taskId")
        }
        val pi = PendingIntent.getBroadcast(
            context,
            taskRequestCode(taskId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun scheduleSnooze(
        context: Context,
        sourceKey: String,
        reminderId: Long,
        scheduleId: Long,
        taskId: Long,
        title: String,
        body: String,
        soundUri: String?,
        soundLabel: String?,
        snoozeMinutes: Int,
        occurrenceKey: String? = null,
    ): Long {
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_FIRE_SNOOZE
            data = Uri.parse("marakalle://alarm/snooze/$sourceKey")
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_SCHEDULED_AT, triggerAt)
            putExtra(EXTRA_OCCURRENCE_KEY, occurrenceKey)
            putExtra(EXTRA_SNOOZE_TITLE, title)
            putExtra(EXTRA_SNOOZE_BODY, body)
            putExtra(EXTRA_SNOOZE_SOUND_URI, soundUri)
            putExtra(EXTRA_SNOOZE_SOUND_LABEL, soundLabel)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            sourceKey.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        setSmartAlarm(alarmManager, context, triggerAt, pi)
        return triggerAt
    }

    suspend fun rescheduleAllActive(context: Context) {
        val db = MarakalleDatabase.getInstance(context)
        val reminderDao = db.reminderDao()
        val taskDao = db.taskDao()
        val now = System.currentTimeMillis()

        val activeReminders = reminderDao.getActiveWithSchedules()
        for (item in activeReminders) {
            for (scheduleEntity in item.schedules) {
                val schedule = scheduleEntity.toDomain()
                if (!schedule.enabled) {
                    cancelReminderSchedule(context, schedule.id)
                    reminderDao.updateScheduleNextTrigger(schedule.id, null)
                    continue
                }
                val next = ScheduleCalculator.computeNextTriggerMillis(schedule, afterMillis = now)
                if (next != null) {
                    reminderDao.updateScheduleNextTrigger(schedule.id, next)
                    scheduleReminderOccurrence(context, item.reminder.id, schedule.id, next)
                } else {
                    cancelReminderSchedule(context, schedule.id)
                    reminderDao.updateScheduleNextTrigger(schedule.id, null)
                }
            }
        }

        val activeTasks = taskDao.getActiveTasksWithReminders()
        for (taskEntity in activeTasks) {
            scheduleTaskReminder(context, taskEntity.toDomain())
        }

        // Keep fired deduplication ledger compact (14 days) and adherence logs for 1 year
        db.firedOccurrenceDao().pruneOlderThan(now - 14L * 86_400_000L)
        db.reminderLogDao().markStaleFiredAsMissed(now - AdherenceCalculator.STALE_FIRED_MS)
        db.reminderLogDao().pruneOlderThan(now - 365L * 86_400_000L)
    }

    private fun setSmartAlarm(
        alarmManager: AlarmManager,
        context: Context,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
    ): Boolean {
        return runCatching {
            if (canScheduleExact(context)) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
            true
        }.getOrDefault(false)
    }

    private fun reminderPendingIntent(
        context: Context,
        reminderId: Long,
        scheduleId: Long,
        triggerAtMillis: Long,
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
            data = Uri.parse("marakalle://alarm/schedule/$scheduleId")
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(EXTRA_SCHEDULED_AT, triggerAtMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            reminderRequestCode(scheduleId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun taskPendingIntent(
        context: Context,
        taskId: Long,
        triggerAtMillis: Long,
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_FIRE_TASK
            data = Uri.parse("marakalle://alarm/task/$taskId")
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_SCHEDULED_AT, triggerAtMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            taskRequestCode(taskId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun reminderRequestCode(scheduleId: Long): Int =
        (100_000L + (scheduleId % 900_000L)).toInt()

    private fun taskRequestCode(taskId: Long): Int =
        (1_100_000L + (taskId % 900_000L)).toInt()
}
