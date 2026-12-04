package com.example.service.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import com.example.core.util.JalaliDate
import com.example.core.util.JalaliDateUtil
import com.example.data.local.ArmanDatabase
import com.example.data.local.entity.AdminChecklistItemEntity
import com.example.data.local.entity.LocalReminderEntity
import com.example.data.local.entity.PlannedTaskEntity
import com.example.data.local.entity.ScheduledNotificationMetaEntity
import com.example.data.model.RecurrenceType
import com.example.data.model.ReminderKind
import com.example.data.model.TaskStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object ReminderScheduleMath {
    const val TARGET_TASK = "TASK_DEADLINE"
    const val TARGET_REMINDER = "PERSONAL_REMINDER"
    const val TARGET_CHECKLIST = "CHECKLIST_ITEM"

    fun stableRequestCode(targetType: String, targetId: String): Int {
        val raw = ("$targetType:$targetId").hashCode()
        val positive = abs(raw) and 0x3FFFFFFF
        return if (positive == 0) 1001 else positive
    }

    /**
     * Computes trigger epochMillis for an employee task local reminder (manager device only).
     * Uses deadlineDateJalali (or plannedDateJalali fallback) + deadlineTimeMinutes (or 09:00 default),
     * minus reminderOffsetMinutes.
     */
    fun computeTaskReminderTriggerEpoch(task: PlannedTaskEntity): Long? {
        if (!task.reminderEnabled) return null
        if (task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED) return null
        val dueJalaliStr = task.deadlineDateJalali ?: task.plannedDateJalali
        val dueJalali = JalaliDateUtil.parseJalali(dueJalaliStr) ?: return null
        val dueMinutes = task.deadlineTimeMinutes ?: 540 // 09:00 default
        val dueEpoch = JalaliDateUtil.toEpochMillisWithTime(dueJalali, dueMinutes)
        return dueEpoch - (task.reminderOffsetMinutes.coerceAtLeast(0) * 60_000L)
    }

    fun computeEffectiveReminderTriggerEpoch(reminder: LocalReminderEntity): Long? {
        if (!reminder.isEnabled || reminder.isCompleted) return null
        return reminder.snoozedUntilEpochMillis ?: reminder.triggerAtEpochMillis
    }

    fun computeChecklistReminderTriggerEpoch(item: AdminChecklistItemEntity): Long? {
        if (!item.reminderEnabled || item.isCompleted) return null
        val jDate = JalaliDateUtil.parseJalali(item.scheduledDateJalali) ?: return null
        val mins = item.optionalTimeMinutes ?: 540
        return JalaliDateUtil.toEpochMillisWithTime(jDate, mins)
    }

    fun computeNextRecurrenceDate(
        currentDate: JalaliDate,
        type: RecurrenceType,
        weekdaysMask: Int,
        intervalDays: Int
    ): JalaliDate? {
        return when (type) {
            RecurrenceType.NONE -> null
            RecurrenceType.DAILY -> JalaliDateUtil.addDays(currentDate, 1)
            RecurrenceType.SELECTED_WEEKDAYS -> JalaliDateUtil.nextSelectedWeekdayOccurrence(currentDate, weekdaysMask)
            RecurrenceType.WEEKLY -> JalaliDateUtil.addDays(currentDate, 7)
            RecurrenceType.MONTHLY -> JalaliDateUtil.addOneJalaliMonth(currentDate)
            RecurrenceType.CUSTOM_DAYS -> JalaliDateUtil.addDays(currentDate, intervalDays.coerceAtLeast(1))
        }
    }
}

class LocalNotificationScheduler(
    private val context: Context,
    private val database: ArmanDatabase
) {
    fun hasPostNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun syncTaskNotification(
        task: PlannedTaskEntity,
        preferExact: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val triggerAt = ReminderScheduleMath.computeTaskReminderTriggerEpoch(task)
        val reqCode = if (task.notificationRequestCode != 0) {
            task.notificationRequestCode
        } else {
            ReminderScheduleMath.stableRequestCode(ReminderScheduleMath.TARGET_TASK, task.id)
        }

        if (triggerAt == null || triggerAt <= System.currentTimeMillis() - 60_000L) {
            cancelScheduled(ReminderScheduleMath.TARGET_TASK, task.id, reqCode)
            return@withContext
        }

        val memberName = task.assignedMemberId?.let { database.teamMemberDao().getMemberById(it)?.fullName }
        val projectName = task.projectId?.let { database.projectDao().getProjectById(it)?.name }
        val stageName = task.stageId?.let { database.contentProductionDao().getStageById(it)?.stageName }

        val title = task.title
        val bodyParts = buildList {
            if (!memberName.isNullOrBlank()) add(memberName)
            if (!projectName.isNullOrBlank()) add(projectName)
            if (!stageName.isNullOrBlank()) add(stageName)
            val due = task.deadlineDateJalali ?: task.plannedDateJalali
            val timeStr = JalaliDateUtil.formatTimeMinutes(task.deadlineTimeMinutes, false)
            add(if (timeStr.isNotBlank()) "$due $timeStr" else due)
        }

        val channelId = ArmanNotificationChannels.resolveChannelForSound(
            context = context,
            kind = ReminderKind.EMPLOYEE_TASK_DEADLINE,
            soundUriString = task.soundUri
        )

        scheduleInternal(
            targetType = ReminderScheduleMath.TARGET_TASK,
            targetId = task.id,
            requestCode = reqCode,
            triggerAtEpochMillis = triggerAt,
            channelId = channelId,
            soundUri = task.soundUri,
            title = title,
            body = bodyParts.joinToString(" • "),
            preferExact = preferExact
        )
    }

    suspend fun syncReminderNotification(
        reminder: LocalReminderEntity,
        preferExact: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val triggerAt = ReminderScheduleMath.computeEffectiveReminderTriggerEpoch(reminder)
        val reqCode = if (reminder.notificationRequestCode != 0) {
            reminder.notificationRequestCode
        } else {
            ReminderScheduleMath.stableRequestCode(ReminderScheduleMath.TARGET_REMINDER, reminder.id)
        }

        if (triggerAt == null || triggerAt <= System.currentTimeMillis() - 60_000L) {
            cancelScheduled(ReminderScheduleMath.TARGET_REMINDER, reminder.id, reqCode)
            return@withContext
        }

        val channelId = ArmanNotificationChannels.resolveChannelForSound(
            context = context,
            kind = reminder.kind,
            soundUriString = reminder.soundUri
        )

        val bodyParts = buildList {
            if (reminder.description.isNotBlank()) add(reminder.description)
            val timeStr = JalaliDateUtil.formatTimeMinutes(reminder.triggerTimeMinutes, false)
            add(if (timeStr.isNotBlank()) "${reminder.triggerDateJalali} $timeStr" else reminder.triggerDateJalali)
        }

        scheduleInternal(
            targetType = ReminderScheduleMath.TARGET_REMINDER,
            targetId = reminder.id,
            requestCode = reqCode,
            triggerAtEpochMillis = triggerAt,
            channelId = channelId,
            soundUri = reminder.soundUri,
            title = reminder.title,
            body = bodyParts.joinToString(" • "),
            preferExact = preferExact
        )
    }

    suspend fun syncChecklistNotification(
        item: AdminChecklistItemEntity,
        preferExact: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val triggerAt = ReminderScheduleMath.computeChecklistReminderTriggerEpoch(item)
        val reqCode = if (item.notificationRequestCode != 0) {
            item.notificationRequestCode
        } else {
            ReminderScheduleMath.stableRequestCode(ReminderScheduleMath.TARGET_CHECKLIST, item.id)
        }

        if (triggerAt == null || triggerAt <= System.currentTimeMillis() - 60_000L) {
            cancelScheduled(ReminderScheduleMath.TARGET_CHECKLIST, item.id, reqCode)
            return@withContext
        }

        val channelId = ArmanNotificationChannels.resolveChannelForSound(
            context = context,
            kind = ReminderKind.PERSONAL_MANAGER,
            soundUriString = item.soundUri
        )

        val timeStr = JalaliDateUtil.formatTimeMinutes(item.optionalTimeMinutes, false)
        val body = if (timeStr.isNotBlank()) "${item.scheduledDateJalali} $timeStr" else item.scheduledDateJalali

        scheduleInternal(
            targetType = ReminderScheduleMath.TARGET_CHECKLIST,
            targetId = item.id,
            requestCode = reqCode,
            triggerAtEpochMillis = triggerAt,
            channelId = channelId,
            soundUri = item.soundUri,
            title = item.title,
            body = body,
            preferExact = preferExact
        )
    }

    suspend fun cancelScheduled(
        targetType: String,
        targetId: String,
        requestCode: Int = ReminderScheduleMath.stableRequestCode(targetType, targetId)
    ) = withContext(Dispatchers.IO) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            val pendingIntent = buildAlarmPendingIntent(
                targetType = targetType,
                targetId = targetId,
                requestCode = requestCode,
                channelId = ArmanNotificationChannels.CHANNEL_PERSONAL_DEFAULT,
                title = "",
                body = ""
            )
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
        } catch (_: Throwable) {
        }

        try {
            WorkManager.getInstance(context).cancelUniqueWork("arman_notif_${targetType}_$targetId")
        } catch (_: Throwable) {
        }

        database.notificationMetaDao().deleteByTarget(targetType, targetId)
    }

    suspend fun rescheduleAllActiveNotifications(preferExact: Boolean = true) = withContext(Dispatchers.IO) {
        ArmanNotificationChannels.ensureBaseChannels(context)
        database.taskDao().getAllTasksOnce().forEach { task ->
            syncTaskNotification(task, preferExact)
        }
        database.reminderDao().getAllRemindersOnce().forEach { reminder ->
            syncReminderNotification(reminder, preferExact)
        }
        database.checklistDao().getAllItemsOnce().forEach { item ->
            syncChecklistNotification(item, preferExact)
        }
    }

    @SuppressLint("MissingPermission")
    fun postImmediateNotification(
        requestCode: Int,
        channelId: String,
        title: String,
        body: String,
        targetType: String = ReminderScheduleMath.TARGET_REMINDER,
        targetId: String = ""
    ): Boolean {
        ArmanNotificationChannels.ensureBaseChannels(context)
        if (!hasPostNotificationPermission()) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("arman_target_type", targetType)
            putExtra("arman_target_id", targetId)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        manager.notify(requestCode, notification)
        return true
    }

    fun sendTestNotification(title: String, body: String, soundUriString: String?): Boolean {
        val channelId = ArmanNotificationChannels.resolveChannelForSound(
            context = context,
            kind = ReminderKind.PERSONAL_MANAGER,
            soundUriString = soundUriString
        )
        return postImmediateNotification(
            requestCode = 999_001,
            channelId = channelId,
            title = title,
            body = body
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun scheduleInternal(
        targetType: String,
        targetId: String,
        requestCode: Int,
        triggerAtEpochMillis: Long,
        channelId: String,
        soundUri: String?,
        title: String,
        body: String,
        preferExact: Boolean
    ) {
        val safeTrigger = triggerAtEpochMillis.coerceAtLeast(System.currentTimeMillis() + 1_500L)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val pendingIntent = buildAlarmPendingIntent(
            targetType = targetType,
            targetId = targetId,
            requestCode = requestCode,
            channelId = channelId,
            title = title,
            body = body
        )

        try {
            if (alarmManager != null) {
                alarmManager.cancel(pendingIntent)
                if (preferExact && canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
                }
            }
        } catch (_: SecurityException) {
            try {
                alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
            } catch (_: Throwable) {
            }
        } catch (_: Throwable) {
        }

        // Schedule reliable WorkManager fallback slightly after alarm trigger
        try {
            val delayMillis = (safeTrigger - System.currentTimeMillis()).coerceAtLeast(1_500L) + 15_000L
            val input = Data.Builder()
                .putString(ReminderRescheduleWorker.KEY_MODE, ReminderRescheduleWorker.MODE_FIRE)
                .putString(ReminderRescheduleWorker.KEY_TARGET_TYPE, targetType)
                .putString(ReminderRescheduleWorker.KEY_TARGET_ID, targetId)
                .putInt(ReminderRescheduleWorker.KEY_REQUEST_CODE, requestCode)
                .putString(ReminderRescheduleWorker.KEY_CHANNEL_ID, channelId)
                .putString(ReminderRescheduleWorker.KEY_TITLE, title)
                .putString(ReminderRescheduleWorker.KEY_BODY, body)
                .build()

            val request = OneTimeWorkRequestBuilder<ReminderRescheduleWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(input)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "arman_notif_${targetType}_$targetId",
                ExistingWorkPolicy.REPLACE,
                request
            )
        } catch (_: Throwable) {
        }

        database.notificationMetaDao().upsertMeta(
            ScheduledNotificationMetaEntity(
                id = "${targetType}_$targetId",
                targetType = targetType,
                targetId = targetId,
                requestCode = requestCode,
                channelId = channelId,
                scheduledAtEpochMillis = safeTrigger,
                soundUri = soundUri,
                isActive = true,
                lastScheduledAtEpochMillis = System.currentTimeMillis()
            )
        )
    }

    private fun buildAlarmPendingIntent(
        targetType: String,
        targetId: String,
        requestCode: Int,
        channelId: String,
        title: String,
        body: String
    ): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = "com.example.arman.ACTION_REMINDER_ALARM"
            putExtra(ReminderRescheduleWorker.KEY_TARGET_TYPE, targetType)
            putExtra(ReminderRescheduleWorker.KEY_TARGET_ID, targetId)
            putExtra(ReminderRescheduleWorker.KEY_REQUEST_CODE, requestCode)
            putExtra(ReminderRescheduleWorker.KEY_CHANNEL_ID, channelId)
            putExtra(ReminderRescheduleWorker.KEY_TITLE, title)
            putExtra(ReminderRescheduleWorker.KEY_BODY, body)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
