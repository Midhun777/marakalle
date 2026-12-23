package com.marakalle.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.domain.CategoryDefaults
import com.marakalle.app.domain.Priority
import com.marakalle.app.domain.RepeatType
import com.marakalle.app.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "marakalle_settings",
)

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SOUND_URI = stringPreferencesKey("notification_sound_uri")
        val SOUND_LABEL = stringPreferencesKey("notification_sound_label")
        val SOUND_CHANNEL_VERSION = intPreferencesKey("sound_channel_version")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SNOOZE_MINUTES = intPreferencesKey("default_snooze_minutes")
        val DEFAULT_PRIORITY = stringPreferencesKey("default_priority")
        val DEFAULT_CATEGORY_ID = stringPreferencesKey("default_category_id")
        val DEFAULT_REPEAT_TYPE = stringPreferencesKey("default_repeat_type")
        val USE_24_HOUR_CLOCK = booleanPreferencesKey("use_24_hour_clock")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val SHOW_DECIMALS = booleanPreferencesKey("show_decimals")
        val MONTHLY_BUDGET_PAISE = longPreferencesKey("monthly_budget_paise")
    }

    val settingsFlow: Flow<AppSettings> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> prefs.toAppSettings() }

    suspend fun getCurrent(): AppSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateNotificationSound(uriString: String?, label: String): Int {
        var newVersion = 1
        dataStore.edit { prefs ->
            val current = prefs[Keys.SOUND_CHANNEL_VERSION] ?: 1
            newVersion = current + 1
            if (uriString == null) {
                prefs.remove(Keys.SOUND_URI)
                prefs[Keys.SOUND_LABEL] = AppSettings.DEFAULT_SOUND_LABEL
            } else {
                prefs[Keys.SOUND_URI] = uriString
                prefs[Keys.SOUND_LABEL] = label
            }
            prefs[Keys.SOUND_CHANNEL_VERSION] = newVersion
        }
        return newVersion
    }

    suspend fun setVibrationEnabled(enabled: Boolean): Int {
        var newVersion = 1
        dataStore.edit { prefs ->
            val current = prefs[Keys.SOUND_CHANNEL_VERSION] ?: 1
            newVersion = current + 1
            prefs[Keys.VIBRATION_ENABLED] = enabled
            prefs[Keys.SOUND_CHANNEL_VERSION] = newVersion
        }
        return newVersion
    }

    suspend fun setSnoozeMinutes(minutes: Int) {
        dataStore.edit { it[Keys.SNOOZE_MINUTES] = minutes.coerceIn(1, 120) }
    }

    suspend fun setDefaultPriority(priority: Priority) {
        dataStore.edit { it[Keys.DEFAULT_PRIORITY] = priority.name }
    }

    suspend fun setDefaultCategoryId(categoryId: String) {
        dataStore.edit { it[Keys.DEFAULT_CATEGORY_ID] = categoryId }
    }

    suspend fun setDefaultRepeatType(repeatType: RepeatType) {
        dataStore.edit { it[Keys.DEFAULT_REPEAT_TYPE] = repeatType.name }
    }

    suspend fun setUse24HourClock(use24Hour: Boolean) {
        dataStore.edit { it[Keys.USE_24_HOUR_CLOCK] = use24Hour }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        dataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol.ifBlank { AppSettings.DEFAULT_CURRENCY_SYMBOL } }
    }

    suspend fun setShowDecimals(showDecimals: Boolean) {
        dataStore.edit { it[Keys.SHOW_DECIMALS] = showDecimals }
    }

    suspend fun setMonthlyBudgetPaise(budgetPaise: Long) {
        dataStore.edit { it[Keys.MONTHLY_BUDGET_PAISE] = budgetPaise.coerceAtLeast(0L) }
    }

    suspend fun restoreFromBackup(restored: AppSettings) {
        dataStore.edit { prefs ->
            val currentVersion = prefs[Keys.SOUND_CHANNEL_VERSION] ?: 1
            prefs[Keys.THEME_MODE] = restored.themeMode.name
            prefs[Keys.VIBRATION_ENABLED] = restored.vibrationEnabled
            prefs[Keys.SNOOZE_MINUTES] = restored.defaultSnoozeMinutes.coerceIn(1, 120)
            prefs[Keys.DEFAULT_PRIORITY] = restored.defaultPriority.name
            prefs[Keys.DEFAULT_CATEGORY_ID] = restored.defaultCategoryId
            prefs[Keys.DEFAULT_REPEAT_TYPE] = restored.defaultRepeatType.name
            prefs[Keys.USE_24_HOUR_CLOCK] = restored.use24HourClock
            prefs[Keys.CURRENCY_SYMBOL] = restored.currencySymbol.ifBlank { AppSettings.DEFAULT_CURRENCY_SYMBOL }
            prefs[Keys.SHOW_DECIMALS] = restored.showDecimals
            prefs[Keys.MONTHLY_BUDGET_PAISE] = restored.monthlyBudgetPaise.coerceAtLeast(0L)
            prefs[Keys.SOUND_CHANNEL_VERSION] = currentVersion + 1
        }
    }

    private fun Preferences.toAppSettings(): AppSettings = AppSettings(
        themeMode = runCatching { ThemeMode.valueOf(this[Keys.THEME_MODE] ?: "") }
            .getOrDefault(ThemeMode.LIGHT),
        notificationSoundUri = this[Keys.SOUND_URI],
        notificationSoundLabel = this[Keys.SOUND_LABEL] ?: AppSettings.DEFAULT_SOUND_LABEL,
        soundChannelVersion = this[Keys.SOUND_CHANNEL_VERSION] ?: 1,
        vibrationEnabled = this[Keys.VIBRATION_ENABLED] ?: true,
        defaultSnoozeMinutes = this[Keys.SNOOZE_MINUTES] ?: 10,
        defaultPriority = runCatching { Priority.valueOf(this[Keys.DEFAULT_PRIORITY] ?: "") }
            .getOrDefault(Priority.MEDIUM),
        defaultCategoryId = this[Keys.DEFAULT_CATEGORY_ID] ?: CategoryDefaults.PERSONAL_ID,
        defaultRepeatType = runCatching { RepeatType.valueOf(this[Keys.DEFAULT_REPEAT_TYPE] ?: "") }
            .getOrDefault(RepeatType.DAILY),
        use24HourClock = this[Keys.USE_24_HOUR_CLOCK] ?: false,
        currencySymbol = this[Keys.CURRENCY_SYMBOL] ?: AppSettings.DEFAULT_CURRENCY_SYMBOL,
        showDecimals = this[Keys.SHOW_DECIMALS] ?: true,
        monthlyBudgetPaise = this[Keys.MONTHLY_BUDGET_PAISE] ?: 0L,
    )
}
