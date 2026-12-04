package com.example.service.notification

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns

object SoundManager {

    fun takePersistableReadPermission(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Best-effort: transient URIs or test contexts may throw SecurityException
        } catch (_: Throwable) {
        }
    }

    fun isSoundUriReadable(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        return try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        } catch (_: Throwable) {
            false
        }
    }

    fun resolveEffectiveSoundUri(context: Context, soundUriString: String?): Uri {
        if (!soundUriString.isNullOrBlank() && isSoundUriReadable(context, soundUriString)) {
            return Uri.parse(soundUriString)
        }
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
    }

    fun resolveSoundDisplayName(context: Context, uriString: String?): String {
        if (uriString.isNullOrBlank()) return ""
        return try {
            val uri = Uri.parse(uriString)
            var name: String? = null
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) name = cursor.getString(idx)
                    }
                }
            name?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment.orEmpty()
        } catch (_: Throwable) {
            Uri.parse(uriString).lastPathSegment.orEmpty()
        }
    }
}

class SoundPreviewPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null

    fun play(soundUriString: String?, onFinished: () -> Unit = {}, onError: () -> Unit = {}) {
        stop()
        val targetUri = SoundManager.resolveEffectiveSoundUri(context, soundUriString)
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, targetUri)
                setOnCompletionListener {
                    stop()
                    onFinished()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onError()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
        } catch (_: Throwable) {
            stop()
            onError()
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.reset()
                player.release()
            }
        } catch (_: Throwable) {
        } finally {
            mediaPlayer = null
        }
    }
}
