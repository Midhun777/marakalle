package com.marakalle.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.marakalle.app.data.local.MarakalleDatabase
import com.marakalle.app.notifications.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MarakalleWidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    MarakalleWidgetUpdater.ACTION_COMPLETE_TASK -> {
                        val taskId = intent.getLongExtra(MarakalleWidgetUpdater.EXTRA_TASK_ID, -1L)
                        if (taskId > 0L) {
                            val now = System.currentTimeMillis()
                            MarakalleDatabase.getInstance(appContext).taskDao()
                                .setCompleted(taskId, completed = true, completedAt = now, updatedAt = now)
                            AlarmScheduler.cancelTaskReminder(appContext, taskId)
                        }
                    }
                    MarakalleWidgetUpdater.ACTION_REFRESH -> Unit
                }
                val manager = android.appwidget.AppWidgetManager.getInstance(appContext)
                val ids = manager.getAppWidgetIds(
                    android.content.ComponentName(appContext, MarakalleWidgetProvider::class.java),
                )
                MarakalleWidgetUpdater.updateWidgetIds(appContext, manager, ids)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
