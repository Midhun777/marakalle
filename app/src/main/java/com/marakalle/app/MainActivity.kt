package com.marakalle.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.ui.navigation.MarakalleAppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as MarakalleApp).container

        setContent {
            val settings by container.settingsRepository.settingsFlow
                .collectAsStateWithLifecycle(initialValue = AppSettings())

            MarakalleTheme(themeMode = settings.themeMode) {
                MarakalleAppRoot(container = container)
            }
        }
    }
}
