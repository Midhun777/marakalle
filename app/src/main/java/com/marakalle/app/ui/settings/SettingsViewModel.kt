package com.marakalle.app.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.data.repository.MarakalleRepository
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.domain.Category
import com.marakalle.app.domain.Priority
import com.marakalle.app.domain.RepeatType
import com.marakalle.app.domain.ThemeMode
import com.marakalle.app.notifications.NotificationChannels
import com.marakalle.app.notifications.SoundHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val categories: List<Category> = emptyList(),
    val customSoundAccessible: Boolean = true,
)

class SettingsViewModel(
    private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    repository: MarakalleRepository,
) : ViewModel() {

    private val customSoundAccessible = MutableStateFlow(true)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settingsFlow,
        repository.categoriesFlow,
        customSoundAccessible,
    ) { settings, categories, accessible ->
        SettingsUiState(
            settings = settings,
            categories = categories,
            customSoundAccessible = accessible,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun refreshSoundAccessibility() {
        viewModelScope.launch {
            val current = settingsRepository.getCurrent()
            customSoundAccessible.value = if (current.notificationSoundUri.isNullOrBlank()) {
                true
            } else {
                SoundHelper.checkFileAccessibleAsync(appContext, current.notificationSoundUri)
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setUse24HourClock(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setUse24HourClock(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setVibrationEnabled(enabled)
            val updated = settingsRepository.getCurrent()
            NotificationChannels.ensureDefaultChannel(appContext, updated)
        }
    }

    fun setSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { settingsRepository.setSnoozeMinutes(minutes) }
    }

    fun setDefaultPriority(priority: Priority) {
        viewModelScope.launch { settingsRepository.setDefaultPriority(priority) }
    }

    fun setDefaultCategory(categoryId: String) {
        viewModelScope.launch { settingsRepository.setDefaultCategoryId(categoryId) }
    }

    fun setDefaultRepeat(repeatType: RepeatType) {
        viewModelScope.launch { settingsRepository.setDefaultRepeatType(repeatType) }
    }

    fun applyCustomSound(uriString: String, displayName: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val previous = settingsRepository.getCurrent().notificationSoundUri
            if (previous != null && previous != uriString) {
                SoundHelper.releasePersistentReadPermission(appContext, previous)
            }
            settingsRepository.updateNotificationSound(uriString, displayName)
            val updated = settingsRepository.getCurrent()
            // Rotate notification channel so Android O+ immediately uses the new audio!
            NotificationChannels.ensureDefaultChannel(appContext, updated)
            customSoundAccessible.value = true
            onDone()
        }
    }

    fun restoreDefaultSound(onDone: () -> Unit) {
        viewModelScope.launch {
            val previous = settingsRepository.getCurrent().notificationSoundUri
            SoundHelper.releasePersistentReadPermission(appContext, previous)
            settingsRepository.updateNotificationSound(null, AppSettings.DEFAULT_SOUND_LABEL)
            val updated = settingsRepository.getCurrent()
            NotificationChannels.ensureDefaultChannel(appContext, updated)
            customSoundAccessible.value = true
            onDone()
        }
    }
}
