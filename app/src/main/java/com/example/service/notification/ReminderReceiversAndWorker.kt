package com.example.service.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.ArmanDatabase
import com.example.data.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val targetType = intent.getStringExtra(ReminderRescheduleWorker.KEY_TARGET_TYPE) ?: return
        val targetId = intent.getStringExtra(ReminderRescheduleWorker.KEY_TARGET_ID) ?: return
        val requestCode = intent.getIntExtra(ReminderRescheduleWorker.KEY_REQUEST_CODE, 0)
        val channelId = intent.getStringExtra(ReminderRescheduleWorker.KEY_CHANNEL_ID)
            ?: ArmanNotificationChannels.CHANNEL_PERSONAL_DEFAULT
        val title = intent.getStringExtra(ReminderRescheduleWorker.KEY_TITLE).orEmpty()
        val body = intent.getStringExtra(ReminderRescheduleWorker.KEY_BODY).orEmpty()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = ArmanDatabase.getInstance(context.applicationContext)
                val scheduler = LocalNotificationScheduler(context.applicationContext, db)
                deliverIfStillValid(
                    context = context.applicationContext,
                    db = db,
                    scheduler = scheduler,
                    targetType = targetType,
                    targetId = targetId,
                    requestCode = requestCode,
                    channelId = channelId,
                    title = title,
                    body = body
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        internal suspend fun deliverIfStillValid(
            context: Context,
            db: ArmanDatabase,
            scheduler: LocalNotificationScheduler,
            targetType: String,
            targetId: String,
            requestCode: Int,
            channelId: String,
            title: String,
            body: String
        ) {
            val meta = db.notificationMetaDao().getByTarget(targetType, targetId)
            if (meta != null && !meta.isActive) return

            val stillValid = when (targetType) {
                ReminderScheduleMath.TARGET_TASK -> {
                    val task = db.taskDao().getTaskById(targetId)
                    task != null && task.reminderEnabled &&
                        task.status != TaskStatus.COMPLETED &&
                        task.status != TaskStatus.CANCELLED
                }
                ReminderScheduleMath.TARGET_REMINDER -> {
                    val reminder = db.reminderDao().getReminderById(targetId)
                    reminder != null && reminder.isEnabled && !reminder.isCompleted
                }
                ReminderScheduleMath.TARGET_CHECKLIST -> {
                    val item = db.checklistDao().getItemById(targetId)
                    item != null && item.reminderEnabled && !item.isCompleted
                }
                else -> false
            }

            if (stillValid && title.isNotBlank()) {
                scheduler.postImmediateNotification(
                    requestCode = requestCode,
                    channelId = channelId,
                    title = title,
                    body = body,
                    targetType = targetType,
                    targetId = targetId
                )
            }

            // Cancel fallback WorkManager & mark meta inactive so duplicate firing never occurs
            try {
                WorkManager.getInstance(context).cancelUniqueWork("arman_notif_${targetType}_$targetId")
            } catch (_: Throwable) {
            }
            if (meta != null) {
                db.notificationMetaDao().upsertMeta(meta.copy(isActive = false))
            }
        }
    }
}

class ReminderBootAndTimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val allowed = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED
        )
        if (action !in allowed) return

        val input = Data.Builder()
            .putString(ReminderRescheduleWorker.KEY_MODE, ReminderRescheduleWorker.MODE_RESCHEDULE_ALL)
            .build()
        val request = OneTimeWorkRequestBuilder<ReminderRescheduleWorker>()
            .setInputData(input)
            .build()
        try {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                "arman_reschedule_all_notifications",
                ExistingWorkPolicy.REPLACE,
                request
            )
        } catch (_: Throwable) {
        }
    }
}

class ReminderRescheduleWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val db = ArmanDatabase.getInstance(applicationContext)
        val scheduler = LocalNotificationScheduler(applicationContext, db)
        return when (inputData.getString(KEY_MODE)) {
            MODE_FIRE -> {
                val targetType = inputData.getString(KEY_TARGET_TYPE) ?: return Result.success()
                val targetId = inputData.getString(KEY_TARGET_ID) ?: return Result.success()
                val requestCode = inputData.getInt(KEY_REQUEST_CODE, 0)
                val channelId = inputData.getString(KEY_CHANNEL_ID)
                    ?: ArmanNotificationChannels.CHANNEL_PERSONAL_DEFAULT
                val title = inputData.getString(KEY_TITLE).orEmpty()
                val body = inputData.getString(KEY_BODY).orEmpty()
                ReminderAlarmReceiver.deliverIfStillValid(
                    context = applicationContext,
                    db = db,
                    scheduler = scheduler,
                    targetType = targetType,
                    targetId = targetId,
                    requestCode = requestCode,
                    channelId = channelId,
                    title = title,
                    body = body
                )
                Result.success()
            }
            else -> {
                scheduler.rescheduleAllActiveNotifications()
                Result.success()
            }
        }
    }

    companion object {
        const val KEY_MODE = "mode"
        const val MODE_RESCHEDULE_ALL = "reschedule_all"
        const val MODE_FIRE = "fire"
        const val KEY_TARGET_TYPE = "target_type"
        const val KEY_TARGET_ID = "target_id"
        const val KEY_REQUEST_CODE = "request_code"
        const val KEY_CHANNEL_ID = "channel_id"
        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
    }
}
