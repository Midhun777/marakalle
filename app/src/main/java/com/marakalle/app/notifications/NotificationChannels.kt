package com.marakalle.app.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import com.marakalle.app.domain.AppSettings
import java.security.MessageDigest

/**
 * Handles Android O+ notification channel immutability properly.
 *
 * Because Android locks a channel's sound and vibration once created, changing the app's
 * default sound or vibration increments [AppSettings.soundChannelVersion], creates a fresh
 * versioned channel ID (`marakalle_reminders_v{N}`), and removes obsolete versioned channels.
 * Per-reminder custom sound overrides get deterministic sound-hashed channels (`marakalle_custom_{hash}_v{vib}`).
 */
object NotificationChannels {
    const val DEFAULT_PREFIX = "marakalle_reminders_v"
    const val CUSTOM_PREFIX = "marakalle_custom_"
    const val FALLBACK_CHANNEL_ID = "marakalle_fallback_default"
    const val SYSTEM_INFO_CHANNEL = "marakalle_info"

    fun defaultChannelId(version: Int): String = "$DEFAULT_PREFIX$version"

    fun customChannelId(soundUri: String, vibrationEnabled: Boolean): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(soundUri.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(12)
        val vibTag = if (vibrationEnabled) "v1" else "v0"
        return "${CUSTOM_PREFIX}${digest}_$vibTag"
    }

    fun ensureDefaultChannel(context: Context, settings: AppSettings): String {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channelId = defaultChannelId(settings.soundChannelVersion)

        val (soundUri, isCustomUsable) = SoundHelper.resolveUsableSoundUri(context, settings.notificationSoundUri)
        if (!settings.notificationSoundUri.isNullOrBlank() && !isCustomUsable) {
            // Custom audio was deleted or revoked — route to an always-audible fallback channel
            // instead of the stale channel whose URI is immutably locked by Android O+.
            return ensureFallbackChannel(manager, settings.vibrationEnabled)
        }
        val channel = buildReminderChannel(
            id = channelId,
            name = "Marakalle Reminders",
            description = "Scheduled reminders and task alerts (${settings.notificationSoundLabel}).",
            soundUri = soundUri,
            vibrationEnabled = settings.vibrationEnabled,
        )
        manager.createNotificationChannel(channel)

        // Clean up superseded default channels so Android Settings stays tidy
        cleanupOldDefaultChannels(manager, keepChannelId = channelId)
        ensureInfoChannel(manager)
        return channelId
    }

    private fun ensureFallbackChannel(
        manager: NotificationManager,
        vibrationEnabled: Boolean,
    ): String {
        val id = if (vibrationEnabled) "${FALLBACK_CHANNEL_ID}_v1" else "${FALLBACK_CHANNEL_ID}_v0"
        if (manager.getNotificationChannel(id) == null) {
            manager.createNotificationChannel(
                buildReminderChannel(
                    id = id,
                    name = "Marakalle Reminders (Fallback)",
                    description = "Used automatically if a selected custom audio file becomes unavailable.",
                    soundUri = SoundHelper.defaultNotificationUri(),
                    vibrationEnabled = vibrationEnabled,
                ),
            )
        }
        return id
    }

    fun resolveChannelForNotification(
        context: Context,
        settings: AppSettings,
        overrideSoundUri: String?,
        overrideSoundLabel: String?,
    ): String {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!overrideSoundUri.isNullOrBlank()) {
            val (usableUri, isCustomUsable) = SoundHelper.resolveUsableSoundUri(context, overrideSoundUri)
            if (isCustomUsable) {
                val id = customChannelId(overrideSoundUri, settings.vibrationEnabled)
                if (manager.getNotificationChannel(id) == null) {
                    val label = overrideSoundLabel?.takeIf { it.isNotBlank() } ?: "Custom Sound"
                    manager.createNotificationChannel(
                        buildReminderChannel(
                            id = id,
                            name = "Reminder · $label",
                            description = "Custom sound channel for specific Marakalle reminders.",
                            soundUri = usableUri,
                            vibrationEnabled = settings.vibrationEnabled,
                        ),
                    )
                }
                return id
            }
        }
        return ensureDefaultChannel(context, settings)
    }

    private fun buildReminderChannel(
        id: String,
        name: String,
        description: String,
        soundUri: Uri,
        vibrationEnabled: Boolean,
    ): NotificationChannel = NotificationChannel(
        id,
        name,
        NotificationManager.IMPORTANCE_HIGH,
    ).apply {
        this.description = description
        enableLights(true)
        lightColor = 0xFFEE5626.toInt()
        enableVibration(vibrationEnabled)
        if (vibrationEnabled) {
            vibrationPattern = longArrayOf(0, 180, 90, 180)
        }
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        setSound(soundUri, audioAttrs)
        setShowBadge(true)
    }

    private fun ensureInfoChannel(manager: NotificationManager) {
        if (manager.getNotificationChannel(SYSTEM_INFO_CHANNEL) == null) {
            val ch = NotificationChannel(
                SYSTEM_INFO_CHANNEL,
                "Marakalle Status",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "App status updates and notification diagnostics."
            }
            manager.createNotificationChannel(ch)
        }
    }

    private fun cleanupOldDefaultChannels(manager: NotificationManager, keepChannelId: String) {
        runCatching {
            manager.notificationChannels
                .filter { it.id.startsWith(DEFAULT_PREFIX) && it.id != keepChannelId }
                .forEach { manager.deleteNotificationChannel(it.id) }
        }
    }
}
