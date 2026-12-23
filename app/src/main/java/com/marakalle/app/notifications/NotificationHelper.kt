package com.marakalle.app.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.marakalle.app.MainActivity
import com.marakalle.app.R
import com.marakalle.app.domain.AppSettings

object NotificationHelper {
    const val ACTION_DONE = "com.marakalle.app.NOTIF_DONE"
    const val ACTION_SNOOZE = "com.marakalle.app.NOTIF_SNOOZE"
    const val ACTION_SKIP = "com.marakalle.app.NOTIF_SKIP"

    const val EXTRA_NOTIF_ID = "extra_notif_id"
    const val EXTRA_KIND = "extra_kind"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_OCCURRENCE_KEY = "extra_occurrence_key"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_SOUND_URI = "extra_sound_uri"
    const val EXTRA_SOUND_LABEL = "extra_sound_label"

    const val EXTRA_DEEP_LINK = "extra_deep_link"
    const val DEEP_LINK_NEW_REMINDER = "new_reminder"
    const val DEEP_LINK_NEW_TASK = "new_task"
    const val DEEP_LINK_NEW_EXPENSE = "new_expense"
    const val DEEP_LINK_TASKS = "tasks"
    const val DEEP_LINK_MONEY = "money"
    const val DEEP_LINK_HISTORY = "history"
    const val DEEP_LINK_CALENDAR = "calendar"
    const val DEEP_LINK_EDIT_REMINDER_PREFIX = "edit_reminder:"

    const val KIND_REMINDER = "reminder"
    const val KIND_TASK = "task"
    const val KIND_SNOOZE = "snooze"

    private const val BRAND_ACCENT_ARGB = 0xFFEE5626.toInt()
    private const val TEST_NOTIF_ID = 9_999_001

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(PowerManager::class.java)
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun showReminderNotification(
        context: Context,
        settings: AppSettings,
        notificationId: Int,
        kind: String,
        reminderId: Long = 0L,
        scheduleId: Long = 0L,
        taskId: Long = 0L,
        title: String,
        body: String,
        timeContext: String,
        overrideSoundUri: String? = null,
        overrideSoundLabel: String? = null,
        occurrenceKey: String? = null,
    ) {
        if (!hasNotificationPermission(context)) return

        val channelId = NotificationChannels.resolveChannelForNotification(
            context = context,
            settings = settings,
            overrideSoundUri = overrideSoundUri,
            overrideSoundLabel = overrideSoundLabel,
        )

        val deepLink = when {
            reminderId > 0L -> "$DEEP_LINK_EDIT_REMINDER_PREFIX$reminderId"
            taskId > 0L -> DEEP_LINK_TASKS
            else -> null
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (deepLink != null) putExtra(EXTRA_DEEP_LINK, deepLink)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val donePendingIntent = actionPendingIntent(
            context, ACTION_DONE, notificationId, kind, reminderId, scheduleId, taskId,
            title, body, overrideSoundUri, overrideSoundLabel, occurrenceKey,
        )
        val snoozePendingIntent = actionPendingIntent(
            context, ACTION_SNOOZE, notificationId, kind, reminderId, scheduleId, taskId,
            title, body, overrideSoundUri, overrideSoundLabel, occurrenceKey,
        )

        val formattedBody = if (body.isNotBlank()) body else "Tap to open Marakalle"

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_marakalle)
            .setColor(BRAND_ACCENT_ARGB)
            .setContentTitle(title)
            .setContentText(formattedBody)
            .setSubText("മറക്കല്ലേ · $timeContext")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(formattedBody)
                    .setSummaryText("Marakalle · $timeContext"),
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_check,
                context.getString(R.string.notification_action_done),
                donePendingIntent,
            )
            .addAction(
                R.drawable.ic_snooze,
                "${context.getString(R.string.notification_action_snooze)} ${settings.defaultSnoozeMinutes}m",
                snoozePendingIntent,
            )

        if (reminderId > 0L) {
            val skipPendingIntent = actionPendingIntent(
                context, ACTION_SKIP, notificationId, kind, reminderId, scheduleId, taskId,
                title, body, overrideSoundUri, overrideSoundLabel, occurrenceKey,
            )
            builder.addAction(
                R.drawable.ic_skip,
                context.getString(R.string.notification_action_skip),
                skipPendingIntent,
            )
        }

        runCatching {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.notify(notificationId, builder.build())
        }
    }

    fun showTestNotification(context: Context, settings: AppSettings): Boolean {
        if (!hasNotificationPermission(context)) return false
        val channelId = NotificationChannels.ensureDefaultChannel(context, settings)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            TEST_NOTIF_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_marakalle)
            .setColor(BRAND_ACCENT_ARGB)
            .setContentTitle("Marakalle · Test Reminder")
            .setContentText("Sound: ${settings.notificationSoundLabel}. Never forget what matters.")
            .setSubText("മറക്കല്ലേ")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        return runCatching {
            context.getSystemService(NotificationManager::class.java).notify(TEST_NOTIF_ID, notif)
            true
        }.getOrDefault(false)
    }

    fun cancel(context: Context, notificationId: Int) {
        context.getSystemService(NotificationManager::class.java).cancel(notificationId)
    }

    fun reminderNotificationId(scheduleId: Long): Int =
        (20_000L + (scheduleId % 500_000L)).toInt()

    fun taskNotificationId(taskId: Long): Int =
        (600_000L + (taskId % 300_000L)).toInt()

    private fun actionPendingIntent(
        context: Context,
        action: String,
        notificationId: Int,
        kind: String,
        reminderId: Long,
        scheduleId: Long,
        taskId: Long,
        title: String,
        body: String,
        soundUri: String?,
        soundLabel: String?,
        occurrenceKey: String?,
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            data = Uri.parse("marakalle://action/$action/$notificationId")
            putExtra(EXTRA_NOTIF_ID, notificationId)
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_OCCURRENCE_KEY, occurrenceKey)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_SOUND_URI, soundUri)
            putExtra(EXTRA_SOUND_LABEL, soundLabel)
        }
        val offset = when (action) {
            ACTION_DONE -> 1
            ACTION_SNOOZE -> 2
            else -> 3
        }
        val requestCode = notificationId * 4 + offset
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
