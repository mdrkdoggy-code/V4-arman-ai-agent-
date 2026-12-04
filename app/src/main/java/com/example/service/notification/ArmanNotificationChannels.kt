package com.example.service.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import com.example.data.model.ReminderKind
import kotlin.math.abs

object ArmanNotificationChannels {
    const val CHANNEL_TASK_DEFAULT = "arman_task_reminders_default"
    const val CHANNEL_PERSONAL_DEFAULT = "arman_personal_reminders_default"
    private const val CUSTOM_CHANNEL_PREFIX = "arman_custom_sound_"
    private const val MAX_CUSTOM_SOUND_CHANNELS = 10

    fun ensureBaseChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        if (manager.getNotificationChannel(CHANNEL_TASK_DEFAULT) == null) {
            val taskChannel = NotificationChannel(
                CHANNEL_TASK_DEFAULT,
                "Employee Task Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Local reminders for employee task and stage deadlines"
                enableVibration(true)
                setSound(defaultSound, attrs)
            }
            manager.createNotificationChannel(taskChannel)
        }

        if (manager.getNotificationChannel(CHANNEL_PERSONAL_DEFAULT) == null) {
            val personalChannel = NotificationChannel(
                CHANNEL_PERSONAL_DEFAULT,
                "Personal Manager Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Personal manager checklist and administrative reminders"
                enableVibration(true)
                setSound(defaultSound, attrs)
            }
            manager.createNotificationChannel(personalChannel)
        }
    }

    /**
     * Resolves a notification channel honoring Android 8+ immutable channel sound constraints
     * while bounding the custom channel pool to avoid unlimited channel proliferation.
     */
    fun resolveChannelForSound(
        context: Context,
        kind: ReminderKind,
        soundUriString: String?,
        activeCustomSoundUris: Set<String> = emptySet()
    ): String {
        ensureBaseChannels(context)
        val defaultChannel = if (kind == ReminderKind.EMPLOYEE_TASK_DEADLINE) {
            CHANNEL_TASK_DEFAULT
        } else {
            CHANNEL_PERSONAL_DEFAULT
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return defaultChannel
        if (soundUriString.isNullOrBlank()) return defaultChannel
        if (!SoundManager.isSoundUriReadable(context, soundUriString)) return defaultChannel

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return defaultChannel

        val soundHash = abs(soundUriString.hashCode())
        val channelId = "${CUSTOM_CHANNEL_PREFIX}${soundHash}"
        if (manager.getNotificationChannel(channelId) != null) {
            return channelId
        }

        // Enforce bounded pool: prune obsolete custom channels if we reached MAX_CUSTOM_SOUND_CHANNELS
        val customChannels = manager.notificationChannels.filter {
            it.id.startsWith(CUSTOM_CHANNEL_PREFIX)
        }
        if (customChannels.size >= MAX_CUSTOM_SOUND_CHANNELS) {
            val activeChannelIds = activeCustomSoundUris
                .map { "${CUSTOM_CHANNEL_PREFIX}${abs(it.hashCode())}" }
                .toSet()
            val candidateToDelete = customChannels.firstOrNull { it.id !in activeChannelIds }
                ?: customChannels.firstOrNull()
            if (candidateToDelete != null) {
                manager.deleteNotificationChannel(candidateToDelete.id)
            }
        }

        val soundName = SoundManager.resolveSoundDisplayName(context, soundUriString)
            .ifBlank { "Custom Sound" }
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val channel = NotificationChannel(
            channelId,
            "Reminder Alarm: $soundName",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Custom reminder alarm sound ($soundName)"
            enableVibration(true)
            setSound(Uri.parse(soundUriString), attrs)
        }
        manager.createNotificationChannel(channel)
        return channelId
    }
}
