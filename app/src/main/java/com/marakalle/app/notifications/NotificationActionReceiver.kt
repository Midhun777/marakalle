package com.marakalle.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.marakalle.app.data.local.MarakalleDatabase
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.domain.OccurrenceStatus
import com.marakalle.app.domain.RepeatType
import com.marakalle.app.widget.MarakalleWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handleAction(appContext, intent)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleAction(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIF_ID, -1)
        val reminderId = intent.getLongExtra(NotificationHelper.EXTRA_REMINDER_ID, 0L)
        val scheduleId = intent.getLongExtra(NotificationHelper.EXTRA_SCHEDULE_ID, 0L)
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, 0L)
        val occurrenceKey = intent.getStringExtra(NotificationHelper.EXTRA_OCCURRENCE_KEY)
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "Reminder"
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY) ?: ""
        val soundUri = intent.getStringExtra(NotificationHelper.EXTRA_SOUND_URI)
        val soundLabel = intent.getStringExtra(NotificationHelper.EXTRA_SOUND_LABEL)

        if (notifId > 0) {
            NotificationHelper.cancel(context, notifId)
        }

        val db = MarakalleDatabase.getInstance(context)
        val now = System.currentTimeMillis()

        when (intent.action) {
            NotificationHelper.ACTION_DONE -> {
                if (taskId > 0L) {
                    db.taskDao().setCompleted(taskId, completed = true, completedAt = now, updatedAt = now)
                    AlarmScheduler.cancelTaskReminder(context, taskId)
                } else if (reminderId > 0L) {
                    if (!occurrenceKey.isNullOrBlank()) {
                        db.reminderLogDao().updateStatusByKey(occurrenceKey, OccurrenceStatus.TAKEN.name, now)
                    }
                    val full = db.reminderDao().getByIdWithSchedules(reminderId) ?: return
                    val hasRemainingRecurring = full.schedules.any {
                        it.enabled && it.repeatType != RepeatType.ONCE.name && it.nextTriggerAt != null
                    }
                    if (!hasRemainingRecurring && full.schedules.all { it.repeatType == RepeatType.ONCE.name }) {
                        db.reminderDao().setReminderCompleted(
                            id = reminderId,
                            completed = true,
                            enabled = false,
                            updatedAt = now,
                        )
                        full.schedules.forEach { AlarmScheduler.cancelReminderSchedule(context, it.id) }
                    }
                }
                MarakalleWidgetUpdater.refreshAll(context)
            }

            NotificationHelper.ACTION_SKIP -> {
                if (reminderId > 0L && !occurrenceKey.isNullOrBlank()) {
                    db.reminderLogDao().updateStatusByKey(occurrenceKey, OccurrenceStatus.SKIPPED.name, now)
                }
            }

            NotificationHelper.ACTION_SNOOZE -> {
                if (reminderId > 0L && !occurrenceKey.isNullOrBlank()) {
                    db.reminderLogDao().updateStatusByKey(occurrenceKey, OccurrenceStatus.SNOOZED.name, now)
                }
                val settings = SettingsRepository(context).getCurrent()
                val sourceKey = when {
                    scheduleId > 0L -> "rem_$scheduleId"
                    taskId > 0L -> "task_$taskId"
                    else -> "notif_$notifId"
                }
                AlarmScheduler.scheduleSnooze(
                    context = context,
                    sourceKey = sourceKey,
                    reminderId = reminderId,
                    scheduleId = scheduleId,
                    taskId = taskId,
                    title = title,
                    body = body,
                    soundUri = soundUri,
                    soundLabel = soundLabel,
                    snoozeMinutes = settings.defaultSnoozeMinutes,
                    occurrenceKey = occurrenceKey,
                )
            }
        }
    }
}
