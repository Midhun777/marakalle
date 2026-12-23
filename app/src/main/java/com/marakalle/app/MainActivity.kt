package com.marakalle.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.notifications.NotificationHelper
import com.marakalle.app.ui.navigation.MarakalleAppRoot

class MainActivity : ComponentActivity() {
    private var pendingDeepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLink = intent?.getStringExtra(NotificationHelper.EXTRA_DEEP_LINK)

        val container = (application as MarakalleApp).container

        setContent {
            val settings by container.settingsRepository.settingsFlow
                .collectAsStateWithLifecycle(initialValue = AppSettings())

            MarakalleTheme(themeMode = settings.themeMode) {
                MarakalleAppRoot(
                    container = container,
                    deepLink = pendingDeepLink,
                    onDeepLinkConsumed = { pendingDeepLink = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val link = intent.getStringExtra(NotificationHelper.EXTRA_DEEP_LINK)
        if (!link.isNullOrBlank()) {
            pendingDeepLink = link
        }
    }
}
