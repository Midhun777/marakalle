package com.marakalle.app.notifications

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import com.marakalle.app.domain.Validators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Safe helper for picking, persisting, validating, and previewing custom notification audio.
 * Never loads entire audio files into RAM; streams directly through [MediaPlayer].
 */
object SoundHelper {

    data class PickedSound(
        val uriString: String,
        val displayName: String,
    )

    fun takePersistentReadPermission(context: Context, uri: Uri) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }
    }

    fun releasePersistentReadPermission(context: Context, uriString: String?) {
        if (uriString.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        val resolver = context.contentResolver
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Custom Sound"
    }

    fun validateAndDescribe(context: Context, uri: Uri): Result<PickedSound> {
        val resolver = context.contentResolver
        val mime = runCatching { resolver.getType(uri) }.getOrNull()
        val displayName = resolveDisplayName(context, uri)
        if (!Validators.isSupportedAudioFile(mime, displayName)) {
            return Result.failure(
                IllegalArgumentException("Unsupported audio format. Choose an MP3, WAV, OGG, M4A, AAC, or FLAC file."),
            )
        }
        if (!isUriReadable(resolver, uri)) {
            return Result.failure(
                IOException("This audio file could not be opened. Check storage permissions or pick another file."),
            )
        }
        return Result.success(PickedSound(uriString = uri.toString(), displayName = displayName))
    }

    fun isUriReadable(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        return runCatching {
            isUriReadable(context.contentResolver, Uri.parse(uriString))
        }.getOrDefault(false)
    }

    private fun isUriReadable(resolver: ContentResolver, uri: Uri): Boolean {
        return runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.length != 0L
            } ?: false
        }.getOrDefault(false)
    }

    fun defaultNotificationUri(): Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    fun resolveUsableSoundUri(context: Context, uriString: String?): Pair<Uri, Boolean> {
        if (uriString.isNullOrBlank()) return defaultNotificationUri() to false
        return if (isUriReadable(context, uriString)) {
            Uri.parse(uriString) to true
        } else {
            defaultNotificationUri() to false
        }
    }

    suspend fun checkFileAccessibleAsync(context: Context, uriString: String?): Boolean =
        withContext(Dispatchers.IO) {
            isUriReadable(context, uriString)
        }
}

/**
 * Lifecycle-aware audio preview player. Caller MUST invoke [stop] / [release] when leaving the screen.
 */
class SoundPreviewPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null

    fun play(
        uriString: String?,
        onCompleted: () -> Unit,
        onError: (String) -> Unit,
    ) {
        stop()
        val targetUri = if (uriString.isNullOrBlank()) {
            SoundHelper.defaultNotificationUri()
        } else {
            if (!SoundHelper.isUriReadable(appContext, uriString)) {
                onError("Selected audio file is no longer accessible.")
                return
            }
            Uri.parse(uriString)
        }

        val player = MediaPlayer()
        mediaPlayer = player
        runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            player.setDataSource(appContext, targetUri)
            player.setOnCompletionListener {
                stop()
                onCompleted()
            }
            player.setOnErrorListener { _, _, _ ->
                stop()
                onError("Could not play this audio file.")
                true
            }
            player.setOnPreparedListener { mp ->
                runCatching { mp.start() }.onFailure {
                    stop()
                    onError("Unable to start audio playback.")
                }
            }
            player.prepareAsync()
        }.onFailure {
            stop()
            onError("Could not preview this audio file.")
        }
    }

    fun stop() {
        val player = mediaPlayer ?: return
        mediaPlayer = null
        runCatching {
            if (player.isPlaying) player.stop()
        }
        runCatching { player.release() }
    }

    fun release() = stop()
}
