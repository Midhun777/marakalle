package com.marakalle.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.marakalle.app.data.local.FiredOccurrenceEntity
import com.marakalle.app.data.local.MarakalleDatabase
import com.marakalle.app.data.local.toDomain
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.domain.DateTimeFormatters
import com.marakalle.app.domain.ScheduleCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handleAlarm(appContext, intent)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleAlarm(context: Context, intent: Intent) {
        val db = MarakalleDatabase.getInstance(context)
        val settings = SettingsRepository(context).getCurrent()
        val now = System.currentTimeMillis()
        val scheduledAt = intent.getLongExtra(AlarmScheduler.EXTRA_SCHEDULED_AT, now)

        when (intent.action) {
            AlarmScheduler.ACTION_FIRE_REMINDER -> {
                val reminderId = intent.getLongExtra(AlarmScheduler.EXTRA_REMINDER_ID, -1L)
                val scheduleId = intent.getLongExtra(AlarmScheduler.EXTRA_SCHEDULE_ID, -1L)
                if (reminderId <= 0L || scheduleId <= 0L) return

                val full = db.reminderDao().getByIdWithSchedules(reminderId) ?: return
                if (!full.reminder.enabled || full.reminder.completed) return
                val scheduleEntity = full.schedules.firstOrNull { it.id == scheduleId } ?: return
                val schedule = scheduleEntity.toDomain()
                if (!schedule.enabled) return

                // Deduplicate identical occurrence triggers
                val dedupeKey = ScheduleCalculator.occurrenceKey("rem", scheduleId, scheduledAt)
                val inserted = db.firedOccurrenceDao().tryRecord(FiredOccurrenceEntity(dedupeKey, now))
                if (inserted == -1L) return

                // Immediately compute and schedule the next occurrence (for recurring schedules)
                val nextTrigger = ScheduleCalculator.computeNextTriggerMillis(
                    schedule = schedule,
                    afterMillis = maxOf(now, scheduledAt) + 1_000L,
                )
                db.reminderDao().updateScheduleTriggers(
                    scheduleId = scheduleId,
                    lastTriggeredAt = now,
                    nextTriggerAt = nextTrigger,
                )
                if (nextTrigger != null) {
                    AlarmScheduler.scheduleReminderOccurrence(
                        context = context,
                        reminderId = reminderId,
                        scheduleId = scheduleId,
                        triggerAtMillis = nextTrigger,
                    )
                }

                val timeStr = DateTimeFormatters.formatTime(schedule.time, settings.use24HourClock)
                val timeContext = if (schedule.label.isNotBlank()) "${schedule.label} · $timeStr" else timeStr

                NotificationHelper.showReminderNotification(
                    context = context,
                    settings = settings,
                    notificationId = NotificationHelper.reminderNotificationId(scheduleId),
                    kind = NotificationHelper.KIND_REMINDER,
                    reminderId = reminderId,
                    scheduleId = scheduleId,
                    title = full.reminder.title,
                    body = full.reminder.description,
                    timeContext = timeContext,
                    overrideSoundUri = full.reminder.soundUri,
                    overrideSoundLabel = full.reminder.soundLabel,
                )
            }

            AlarmScheduler.ACTION_FIRE_TASK -> {
                val taskId = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, -1L)
                if (taskId <= 0L) return
                val taskEntity = db.taskDao().getById(taskId) ?: return
                val task = taskEntity.toDomain()
                if (task.completed || task.reminderTime == null) return

                val dedupeKey = ScheduleCalculator.occurrenceKey("task", taskId, scheduledAt)
                val inserted = db.firedOccurrenceDao().tryRecord(FiredOccurrenceEntity(dedupeKey, now))
                if (inserted == -1L) return

                val timeStr = DateTimeFormatters.formatTime(task.reminderTime!!, settings.use24HourClock)
                NotificationHelper.showReminderNotification(
                    context = context,
                    settings = settings,
                    notificationId = NotificationHelper.taskNotificationId(taskId),
                    kind = NotificationHelper.KIND_TASK,
                    taskId = taskId,
                    title = task.title,
                    body = task.notes,
                    timeContext = "Task · $timeStr",
                )
            }

            AlarmScheduler.ACTION_FIRE_SNOOZE -> {
                val reminderId = intent.getLongExtra(AlarmScheduler.EXTRA_REMINDER_ID, 0L)
                val scheduleId = intent.getLongExtra(AlarmScheduler.EXTRA_SCHEDULE_ID, 0L)
                val taskId = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, 0L)
                val title = intent.getStringExtra(AlarmScheduler.EXTRA_SNOOZE_TITLE) ?: "Reminder"
                val body = intent.getStringExtra(AlarmScheduler.EXTRA_SNOOZE_BODY) ?: ""
                val soundUri = intent.getStringExtra(AlarmScheduler.EXTRA_SNOOZE_SOUND_URI)
                val soundLabel = intent.getStringExtra(AlarmScheduler.EXTRA_SNOOZE_SOUND_LABEL)

                // If task was already completed or reminder paused/deleted, skip snooze
                if (taskId > 0L) {
                    val t = db.taskDao().getById(taskId) ?: return
                    if (t.completed) return
                } else if (reminderId > 0L) {
                    val r = db.reminderDao().getByIdWithSchedules(reminderId) ?: return
                    if (!r.reminder.enabled || r.reminder.completed) return
                }

                val notifId = when {
                    scheduleId > 0L -> NotificationHelper.reminderNotificationId(scheduleId)
                    taskId > 0L -> NotificationHelper.taskNotificationId(taskId)
                    else -> (scheduledAt % 1_000_000L).toInt()
                }

                NotificationHelper.showReminderNotification(
                    context = context,
                    settings = settings,
                    notificationId = notifId,
                    kind = NotificationHelper.KIND_SNOOZE,
                    reminderId = reminderId,
                    scheduleId = scheduleId,
                    taskId = taskId,
                    title = title,
                    body = body,
                    timeContext = "Snoozed",
                    overrideSoundUri = soundUri,
                    overrideSoundLabel = soundLabel,
                )
            }
        }
    }
}
