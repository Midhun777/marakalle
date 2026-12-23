package com.marakalle.app

import android.app.Application
import com.marakalle.app.data.backup.BackupManager
import com.marakalle.app.data.local.MarakalleDatabase
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.data.repository.MarakalleRepository
import com.marakalle.app.notifications.AlarmScheduler
import com.marakalle.app.notifications.NotificationChannels
import com.marakalle.app.widget.MarakalleWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: MarakalleDatabase = MarakalleDatabase.getInstance(application)
    val settingsRepository: SettingsRepository = SettingsRepository(application)
    val repository: MarakalleRepository = MarakalleRepository(application, database)
    val backupManager: BackupManager = BackupManager(application, database, settingsRepository)
}

class MarakalleApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.database.ensureSeeded()
            val settings = container.settingsRepository.getCurrent()
            NotificationChannels.ensureDefaultChannel(this@MarakalleApp, settings)
            AlarmScheduler.rescheduleAllActive(this@MarakalleApp)
            MarakalleWidgetUpdater.refreshAll(this@MarakalleApp)
        }
    }
}
