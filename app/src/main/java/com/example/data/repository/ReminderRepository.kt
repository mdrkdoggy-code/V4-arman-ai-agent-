package com.example.data.repository

import com.example.core.util.JalaliDateUtil
import com.example.data.local.dao.CalendarOccasionDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.dao.ReminderDao
import com.example.data.local.dao.TaskDao
import com.example.data.local.dao.TeamMemberDao
import com.example.data.local.entity.LocalReminderEntity
import com.example.data.model.RecurrenceType
import com.example.data.model.ReminderKind
import com.example.data.model.ReminderWithDetails
import com.example.data.model.TaskPriority
import com.example.service.notification.LocalNotificationScheduler
import com.example.service.notification.ReminderScheduleMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

class ReminderRepository(
    private val reminderDao: ReminderDao,
    private val projectDao: ProjectDao,
    private val occasionDao: CalendarOccasionDao,
    private val teamMemberDao: TeamMemberDao,
    private val taskDao: TaskDao,
    private val notificationScheduler: LocalNotificationScheduler? = null
) {
    fun observeAllRemindersWithDetails(): Flow<List<ReminderWithDetails>> {
        return combine(
            reminderDao.observeAllReminders(),
            projectDao.observeAllProjects(),
            occasionDao.observeAllOccasions(),
            teamMemberDao.observeAllMembers(),
            taskDao.observeAllTasks()
        ) { reminders, projects, occasions, members, tasks ->
            val projectMap = projects.associateBy { it.id }
            val occasionMap = occasions.associateBy { it.id }
            val memberMap = members.associateBy { it.id }
            val taskMap = tasks.associateBy { it.id }

            reminders.map { rem ->
                ReminderWithDetails(
                    reminder = rem,
                    project = rem.projectId?.let(projectMap::get),
                    occasion = rem.occasionId?.let(occasionMap::get),
                    member = rem.memberId?.let(memberMap::get),
                    task = rem.taskId?.let(taskMap::get)
                )
            }
        }
    }

    suspend fun savePersonalReminder(
        editingId: String?,
        title: String,
        description: String,
        dateEpochMillis: Long,
        timeMinutes: Int?,
        isEnabled: Boolean,
        repeatType: RecurrenceType,
        repeatWeekdaysMask: Int,
        repeatIntervalDays: Int,
        priority: TaskPriority,
        soundUri: String?,
        soundDisplayName: String,
        projectId: String?,
        occasionId: String?,
        notes: String,
        preferExactAlarms: Boolean = true
    ): LocalReminderEntity {
        val now = System.currentTimeMillis()
        val existing = editingId?.let { reminderDao.getReminderById(it) }
        val resolvedId = existing?.id ?: UUID.randomUUID().toString()
        val reqCode = existing?.notificationRequestCode?.takeIf { it != 0 }
            ?: ReminderScheduleMath.stableRequestCode(ReminderScheduleMath.TARGET_REMINDER, resolvedId)

        val jDate = JalaliDateUtil.toJalali(dateEpochMillis)
        val triggerEpoch = if (timeMinutes != null) {
            JalaliDateUtil.toEpochMillisWithTime(jDate, timeMinutes)
        } else {
            JalaliDateUtil.toEpochMillisWithTime(jDate, 540) // 09:00 default
        }

        val entity = LocalReminderEntity(
            id = resolvedId,
            kind = ReminderKind.PERSONAL_MANAGER,
            projectId = projectId,
            memberId = null,
            taskId = null,
            occasionId = occasionId,
            title = title.trim(),
            description = description.trim(),
            triggerAtEpochMillis = triggerEpoch,
            triggerDateJalali = jDate.formatted(false),
            triggerTimeMinutes = timeMinutes,
            isEnabled = isEnabled,
            repeatType = repeatType,
            repeatWeekdaysMask = repeatWeekdaysMask,
            repeatIntervalDays = repeatIntervalDays.coerceAtLeast(1),
            priority = priority,
            soundUri = soundUri,
            soundDisplayName = soundDisplayName,
            notes = notes.trim(),
            snoozedUntilEpochMillis = null,
            isCompleted = existing?.isCompleted ?: false,
            completedAtEpochMillis = existing?.completedAtEpochMillis,
            notificationRequestCode = reqCode,
            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
            updatedAtEpochMillis = now
        )
        reminderDao.upsertReminder(entity)
        notificationScheduler?.syncReminderNotification(entity, preferExactAlarms)
        return entity
    }

    suspend fun toggleEnabled(
        reminderId: String,
        enabled: Boolean,
        preferExactAlarms: Boolean = true
    ) {
        val existing = reminderDao.getReminderById(reminderId) ?: return
        val updated = existing.copy(
            isEnabled = enabled,
            updatedAtEpochMillis = System.currentTimeMillis()
        )
        reminderDao.upsertReminder(updated)
        notificationScheduler?.syncReminderNotification(updated, preferExactAlarms)
    }

    suspend fun snoozeReminder(
        reminderId: String,
        snoozeMinutes: Int,
        preferExactAlarms: Boolean = true
    ) {
        val existing = reminderDao.getReminderById(reminderId) ?: return
        val now = System.currentTimeMillis()
        val snoozedAt = now + (snoozeMinutes.coerceAtLeast(1) * 60_000L)
        val updated = existing.copy(
            isEnabled = true,
            isCompleted = false,
            completedAtEpochMillis = null,
            snoozedUntilEpochMillis = snoozedAt,
            updatedAtEpochMillis = now
        )
        reminderDao.upsertReminder(updated)
        notificationScheduler?.syncReminderNotification(updated, preferExactAlarms)
    }

    suspend fun toggleCompleted(
        reminderId: String,
        preferExactAlarms: Boolean = true
    ) {
        val existing = reminderDao.getReminderById(reminderId) ?: return
        val now = System.currentTimeMillis()
        if (!existing.isCompleted) {
            val completed = existing.copy(
                isCompleted = true,
                completedAtEpochMillis = now,
                snoozedUntilEpochMillis = null,
                updatedAtEpochMillis = now
            )
            reminderDao.upsertReminder(completed)
            notificationScheduler?.syncReminderNotification(completed, preferExactAlarms)

            // Spawn next recurring occurrence without modifying completed record
            val currentDate = JalaliDateUtil.parseJalali(existing.triggerDateJalali)
            if (currentDate != null && existing.repeatType != RecurrenceType.NONE) {
                val nextDate = ReminderScheduleMath.computeNextRecurrenceDate(
                    currentDate = currentDate,
                    type = existing.repeatType,
                    weekdaysMask = existing.repeatWeekdaysMask,
                    intervalDays = existing.repeatIntervalDays
                )
                if (nextDate != null) {
                    val nextDateStr = nextDate.formatted(false)
                    val alreadyExists = reminderDao.getAllRemindersOnce().any {
                        it.title == existing.title &&
                            it.triggerDateJalali == nextDateStr &&
                            !it.isCompleted
                    }
                    if (!alreadyExists) {
                        val nextId = UUID.randomUUID().toString()
                        val mins = existing.triggerTimeMinutes ?: 540
                        val nextTrigger = JalaliDateUtil.toEpochMillisWithTime(nextDate, mins)
                        val nextReminder = existing.copy(
                            id = nextId,
                            triggerAtEpochMillis = nextTrigger,
                            triggerDateJalali = nextDateStr,
                            snoozedUntilEpochMillis = null,
                            isCompleted = false,
                            completedAtEpochMillis = null,
                            notificationRequestCode = ReminderScheduleMath.stableRequestCode(
                                ReminderScheduleMath.TARGET_REMINDER,
                                nextId
                            ),
                            createdAtEpochMillis = now,
                            updatedAtEpochMillis = now
                        )
                        reminderDao.upsertReminder(nextReminder)
                        notificationScheduler?.syncReminderNotification(nextReminder, preferExactAlarms)
                    }
                }
            }
        } else {
            val reopened = existing.copy(
                isCompleted = false,
                completedAtEpochMillis = null,
                updatedAtEpochMillis = now
            )
            reminderDao.upsertReminder(reopened)
            notificationScheduler?.syncReminderNotification(reopened, preferExactAlarms)
        }
    }

    suspend fun deleteReminder(reminderId: String) {
        val existing = reminderDao.getReminderById(reminderId)
        reminderDao.deleteReminder(reminderId)
        if (existing != null) {
            notificationScheduler?.cancelScheduled(
                ReminderScheduleMath.TARGET_REMINDER,
                existing.id,
                existing.notificationRequestCode
            )
        }
    }
}
