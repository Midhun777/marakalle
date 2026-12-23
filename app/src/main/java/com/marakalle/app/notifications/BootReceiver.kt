package com.marakalle.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.widget.MarakalleWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Recovers every active reminder and pending task alarm after device restart,
 * app update, system clock adjustment, or timezone change.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val allowed = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.intent.action.QUICKBOOT_POWERON",
        )
        if (action !in allowed) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(appContext).getCurrent()
                NotificationChannels.ensureDefaultChannel(appContext, settings)
                AlarmScheduler.rescheduleAllActive(appContext)
                MarakalleWidgetUpdater.refreshAll(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
