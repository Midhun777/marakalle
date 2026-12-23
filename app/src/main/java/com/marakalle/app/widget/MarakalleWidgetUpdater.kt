package com.marakalle.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.marakalle.app.MainActivity
import com.marakalle.app.R
import com.marakalle.app.data.local.MarakalleDatabase
import com.marakalle.app.data.local.toDomain
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.domain.DateTimeFormatters
import com.marakalle.app.domain.MoneyFormatter
import com.marakalle.app.domain.TransactionType
import com.marakalle.app.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

object MarakalleWidgetUpdater {
    const val ACTION_COMPLETE_TASK = "com.marakalle.app.WIDGET_COMPLETE_TASK"
    const val ACTION_REFRESH = "com.marakalle.app.WIDGET_REFRESH"
    const val EXTRA_TASK_ID = "extra_widget_task_id"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val ids = manager.getAppWidgetIds(ComponentName(appContext, MarakalleWidgetProvider::class.java))
        if (ids.isEmpty()) return
        scope.launch {
            updateWidgetIds(appContext, manager, ids)
        }
    }

    suspend fun updateWidgetIds(
        context: Context,
        manager: AppWidgetManager,
        widgetIds: IntArray,
    ) {
        if (widgetIds.isEmpty()) return
        val db = MarakalleDatabase.getInstance(context)
        val settings = SettingsRepository(context).getCurrent()
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()

        val activeReminders = db.reminderDao().getActiveWithSchedules()
            .map { it.toDomain() }
            .filter { it.nextTriggerAt != null }
            .sortedBy { it.nextTriggerAt }
            .take(2)

        val pendingTasks = db.taskDao().getAll()
            .map { it.toDomain() }
            .filter { !it.completed && (it.dueDate == null || !it.dueDate!!.isAfter(today)) }
            .sortedWith(compareByDescending { it.priority.sortRank })
            .take(2)

        val todaySpentPaise = db.expenseDao().getAllTransactions().sumOf { tx ->
            if (tx.type == TransactionType.EXPENSE.name && tx.dateEpochDay == todayEpoch) tx.amountPaise else 0L
        }

        val views = RemoteViews(context.packageName, R.layout.widget_marakalle_focus)
        views.setTextViewText(R.id.widget_date, DateTimeFormatters.formatMediumDate(today))
        views.setTextViewText(
            R.id.widget_money_pill,
            "Today ${MoneyFormatter.formatCompact(todaySpentPaise, settings.currencySymbol, false)}",
        )

        views.setOnClickPendingIntent(R.id.widget_root, launchAppIntent(context, 100, null))
        views.setOnClickPendingIntent(R.id.widget_money_pill, launchAppIntent(context, 101, NotificationHelper.DEEP_LINK_MONEY))
        views.setOnClickPendingIntent(R.id.widget_btn_reminder, launchAppIntent(context, 102, NotificationHelper.DEEP_LINK_NEW_REMINDER))
        views.setOnClickPendingIntent(R.id.widget_btn_task, launchAppIntent(context, 103, NotificationHelper.DEEP_LINK_NEW_TASK))
        views.setOnClickPendingIntent(R.id.widget_btn_expense, launchAppIntent(context, 104, NotificationHelper.DEEP_LINK_NEW_EXPENSE))
        views.setOnClickPendingIntent(R.id.widget_refresh, refreshIntent(context))

        // Reminders
        if (activeReminders.isEmpty()) {
            views.setViewVisibility(R.id.widget_rem_empty, View.VISIBLE)
            views.setViewVisibility(R.id.widget_rem_row_1, View.GONE)
            views.setViewVisibility(R.id.widget_rem_row_2, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_rem_empty, View.GONE)
            val r1 = activeReminders[0]
            val t1 = r1.nextSchedule?.time?.let { DateTimeFormatters.formatTime(it, settings.use24HourClock) } ?: "--:--"
            views.setViewVisibility(R.id.widget_rem_row_1, View.VISIBLE)
            views.setTextViewText(R.id.widget_rem_time_1, t1)
            views.setTextViewText(R.id.widget_rem_title_1, r1.reminder.title)
            views.setOnClickPendingIntent(
                R.id.widget_rem_row_1,
                launchAppIntent(context, 201, "${NotificationHelper.DEEP_LINK_EDIT_REMINDER_PREFIX}${r1.reminder.id}"),
            )

            if (activeReminders.size > 1) {
                val r2 = activeReminders[1]
                val t2 = r2.nextSchedule?.time?.let { DateTimeFormatters.formatTime(it, settings.use24HourClock) } ?: "--:--"
                views.setViewVisibility(R.id.widget_rem_row_2, View.VISIBLE)
                views.setTextViewText(R.id.widget_rem_time_2, t2)
                views.setTextViewText(R.id.widget_rem_title_2, r2.reminder.title)
                views.setOnClickPendingIntent(
                    R.id.widget_rem_row_2,
                    launchAppIntent(context, 202, "${NotificationHelper.DEEP_LINK_EDIT_REMINDER_PREFIX}${r2.reminder.id}"),
                )
            } else {
                views.setViewVisibility(R.id.widget_rem_row_2, View.GONE)
            }
        }

        // Tasks
        if (pendingTasks.isEmpty()) {
            views.setViewVisibility(R.id.widget_task_empty, View.VISIBLE)
            views.setViewVisibility(R.id.widget_task_row_1, View.GONE)
            views.setViewVisibility(R.id.widget_task_row_2, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_task_empty, View.GONE)
            val task1 = pendingTasks[0]
            views.setViewVisibility(R.id.widget_task_row_1, View.VISIBLE)
            views.setTextViewText(R.id.widget_task_title_1, task1.title)
            views.setOnClickPendingIntent(R.id.widget_task_row_1, completeTaskIntent(context, task1.id))

            if (pendingTasks.size > 1) {
                val task2 = pendingTasks[1]
                views.setViewVisibility(R.id.widget_task_row_2, View.VISIBLE)
                views.setTextViewText(R.id.widget_task_title_2, task2.title)
                views.setOnClickPendingIntent(R.id.widget_task_row_2, completeTaskIntent(context, task2.id))
            } else {
                views.setViewVisibility(R.id.widget_task_row_2, View.GONE)
            }
        }

        widgetIds.forEach { manager.updateAppWidget(it, views) }
    }

    private fun launchAppIntent(context: Context, requestCode: Int, deepLink: String?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (deepLink != null) {
                data = Uri.parse("marakalle://widget/$deepLink")
                putExtra(NotificationHelper.EXTRA_DEEP_LINK, deepLink)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun completeTaskIntent(context: Context, taskId: Long): PendingIntent {
        val intent = Intent(context, MarakalleWidgetActionReceiver::class.java).apply {
            action = ACTION_COMPLETE_TASK
            data = Uri.parse("marakalle://widget/complete_task/$taskId")
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            (3_000L + (taskId % 100_000L)).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun refreshIntent(context: Context): PendingIntent {
        val intent = Intent(context, MarakalleWidgetActionReceiver::class.java).apply {
            action = ACTION_REFRESH
        }
        return PendingIntent.getBroadcast(
            context,
            3_999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
