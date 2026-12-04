package com.example.data.repository

import com.example.core.util.JalaliDateUtil
import com.example.data.local.dao.ChecklistDao
import com.example.data.local.entity.AdminChecklistCompletionHistoryEntity
import com.example.data.local.entity.AdminChecklistItemEntity
import com.example.data.local.entity.AdminChecklistTemplateEntity
import com.example.data.model.AppLanguage
import com.example.data.model.RecurrenceType
import com.example.data.model.TaskPriority
import com.example.service.notification.LocalNotificationScheduler
import com.example.service.notification.ReminderScheduleMath
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ChecklistRepository(
    private val checklistDao: ChecklistDao,
    private val notificationScheduler: LocalNotificationScheduler? = null
) {
    fun observeAllItems(): Flow<List<AdminChecklistItemEntity>> = checklistDao.observeAllItems()

    fun observeHistory(limit: Int = 100): Flow<List<AdminChecklistCompletionHistoryEntity>> =
        checklistDao.observeHistory(limit)

    fun observeTemplates(): Flow<List<AdminChecklistTemplateEntity>> = checklistDao.observeTemplates()

    suspend fun saveItem(
        editingId: String?,
        templateId: String?,
        title: String,
        scheduledDateEpochMillis: Long,
        optionalTimeMinutes: Int?,
        priority: TaskPriority,
        recurrenceType: RecurrenceType,
        recurrenceWeekdaysMask: Int,
        recurrenceIntervalDays: Int,
        notes: String,
        reminderEnabled: Boolean,
        soundUri: String?,
        preferExactAlarms: Boolean = true
    ): AdminChecklistItemEntity {
        val now = System.currentTimeMillis()
        val existing = editingId?.let { checklistDao.getItemById(it) }
        val resolvedId = existing?.id ?: UUID.randomUUID().toString()
        val reqCode = existing?.notificationRequestCode?.takeIf { it != 0 }
            ?: ReminderScheduleMath.stableRequestCode(ReminderScheduleMath.TARGET_CHECKLIST, resolvedId)

        val scheduledJalali = JalaliDateUtil.formatJalali(scheduledDateEpochMillis, false)
        val currentCount = checklistDao.getAllItemsOnce().size

        val entity = AdminChecklistItemEntity(
            id = resolvedId,
            templateId = templateId,
            title = title.trim(),
            scheduledDateEpochMillis = scheduledDateEpochMillis,
            scheduledDateJalali = scheduledJalali,
            optionalTimeMinutes = optionalTimeMinutes,
            priority = priority,
            recurrenceType = recurrenceType,
            recurrenceWeekdaysMask = recurrenceWeekdaysMask,
            recurrenceIntervalDays = recurrenceIntervalDays.coerceAtLeast(1),
            isCompleted = existing?.isCompleted ?: false,
            completedAtEpochMillis = existing?.completedAtEpochMillis,
            completedAtJalali = existing?.completedAtJalali,
            notes = notes.trim(),
            sortOrder = existing?.sortOrder ?: (currentCount + 1),
            reminderEnabled = reminderEnabled && !(existing?.isCompleted ?: false),
            soundUri = soundUri,
            notificationRequestCode = reqCode,
            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
            updatedAtEpochMillis = now
        )
        checklistDao.upsertItem(entity)
        notificationScheduler?.syncChecklistNotification(entity, preferExactAlarms)
        return entity
    }

    /**
     * Toggles completion cleanly:
     * - Marks completion and writes an immutable entry to admin_checklist_history.
     * - For recurring items, generates the NEXT pending occurrence (isCompleted = false) without
     *   auto-completing it or modifying historical completion records.
     * - Never generates duplicate next occurrences if reopened & completed again for the same target date.
     */
    suspend fun toggleComplete(
        itemId: String,
        preferExactAlarms: Boolean = true
    ) {
        val existing = checklistDao.getItemById(itemId) ?: return
        val now = System.currentTimeMillis()
        val todayJalali = JalaliDateUtil.formatJalali(now, false)

        if (!existing.isCompleted) {
            val completedEntity = existing.copy(
                isCompleted = true,
                completedAtEpochMillis = now,
                completedAtJalali = todayJalali,
                updatedAtEpochMillis = now
            )
            checklistDao.upsertItem(completedEntity)
            checklistDao.insertHistory(
                AdminChecklistCompletionHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    checklistItemId = existing.id,
                    titleSnapshot = existing.title,
                    occurrenceDateJalali = existing.scheduledDateJalali,
                    completedAtEpochMillis = now,
                    completedAtJalali = todayJalali,
                    notes = existing.notes
                )
            )
            notificationScheduler?.syncChecklistNotification(completedEntity, preferExactAlarms)

            // Spawn next pending occurrence if recurring
            val currentJDate = JalaliDateUtil.parseJalali(existing.scheduledDateJalali)
            if (currentJDate != null && existing.recurrenceType != RecurrenceType.NONE) {
                val nextDate = ReminderScheduleMath.computeNextRecurrenceDate(
                    currentDate = currentJDate,
                    type = existing.recurrenceType,
                    weekdaysMask = existing.recurrenceWeekdaysMask,
                    intervalDays = existing.recurrenceIntervalDays
                )
                if (nextDate != null) {
                    val nextDateStr = nextDate.formatted(false)
                    val allItems = checklistDao.getAllItemsOnce()
                    val alreadyExists = allItems.any {
                        it.title == existing.title &&
                            it.scheduledDateJalali == nextDateStr &&
                            !it.isCompleted
                    }
                    if (!alreadyExists) {
                        val nextEpoch = if (existing.optionalTimeMinutes != null) {
                            JalaliDateUtil.toEpochMillisWithTime(nextDate, existing.optionalTimeMinutes)
                        } else {
                            JalaliDateUtil.toEpochMillis(nextDate.year, nextDate.month, nextDate.day)
                        }
                        val nextId = UUID.randomUUID().toString()
                        val nextItem = AdminChecklistItemEntity(
                            id = nextId,
                            templateId = existing.templateId,
                            title = existing.title,
                            scheduledDateEpochMillis = nextEpoch,
                            scheduledDateJalali = nextDateStr,
                            optionalTimeMinutes = existing.optionalTimeMinutes,
                            priority = existing.priority,
                            recurrenceType = existing.recurrenceType,
                            recurrenceWeekdaysMask = existing.recurrenceWeekdaysMask,
                            recurrenceIntervalDays = existing.recurrenceIntervalDays,
                            isCompleted = false,
                            completedAtEpochMillis = null,
                            completedAtJalali = null,
                            notes = existing.notes,
                            sortOrder = existing.sortOrder,
                            reminderEnabled = existing.reminderEnabled,
                            soundUri = existing.soundUri,
                            notificationRequestCode = ReminderScheduleMath.stableRequestCode(
                                ReminderScheduleMath.TARGET_CHECKLIST,
                                nextId
                            ),
                            createdAtEpochMillis = now,
                            updatedAtEpochMillis = now
                        )
                        checklistDao.upsertItem(nextItem)
                        notificationScheduler?.syncChecklistNotification(nextItem, preferExactAlarms)
                    }
                }
            }
        } else {
            val reopened = existing.copy(
                isCompleted = false,
                completedAtEpochMillis = null,
                completedAtJalali = null,
                updatedAtEpochMillis = now
            )
            checklistDao.upsertItem(reopened)
            notificationScheduler?.syncChecklistNotification(reopened, preferExactAlarms)
        }
    }

    suspend fun deleteItem(itemId: String) {
        val existing = checklistDao.getItemById(itemId)
        checklistDao.deleteItem(itemId)
        if (existing != null) {
            notificationScheduler?.cancelScheduled(
                ReminderScheduleMath.TARGET_CHECKLIST,
                existing.id,
                existing.notificationRequestCode
            )
        }
    }

    suspend fun saveTemplate(title: String, description: String): AdminChecklistTemplateEntity {
        val tpl = AdminChecklistTemplateEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            description = description.trim(),
            isBuiltIn = false,
            createdAtEpochMillis = System.currentTimeMillis()
        )
        checklistDao.upsertTemplate(tpl)
        return tpl
    }

    suspend fun deleteTemplate(templateId: String) {
        checklistDao.deleteCustomTemplate(templateId)
    }

    suspend fun applyDailyRoutineTemplate(
        language: AppLanguage,
        targetDateEpochMillis: Long = System.currentTimeMillis()
    ) {
        val jDate = JalaliDateUtil.toJalali(targetDateEpochMillis)
        val jStr = jDate.formatted(false)
        val existingToday = checklistDao.getAllItemsOnce().filter { it.scheduledDateJalali == jStr }
        val presets = if (language == AppLanguage.FA) {
            listOf(
                540 to "بررسی برنامه امروز و کارهای فوری",
                720 to "پیگیری وضعیت کارهای اعضای تیم",
                900 to "بررسی پیشرفت مراحل تولید محتوا",
                1080 to "کنترل کارهای ناتمام و معوق",
                1320 to "جمع‌بندی و مرور پایان روز"
            )
        } else {
            listOf(
                540 to "Review today's schedule",
                720 to "Follow up with team members",
                900 to "Review production progress",
                1080 to "Check unfinished tasks",
                1320 to "End-of-day review"
            )
        }

        presets.forEachIndexed { idx, (timeMinutes, label) ->
            if (existingToday.none { it.title == label }) {
                val id = UUID.randomUUID().toString()
                val now = System.currentTimeMillis()
                val epoch = JalaliDateUtil.toEpochMillisWithTime(jDate, timeMinutes)
                val item = AdminChecklistItemEntity(
                    id = id,
                    templateId = "tpl_daily_manager",
                    title = label,
                    scheduledDateEpochMillis = epoch,
                    scheduledDateJalali = jStr,
                    optionalTimeMinutes = timeMinutes,
                    priority = TaskPriority.NORMAL,
                    recurrenceType = RecurrenceType.DAILY,
                    isCompleted = false,
                    sortOrder = idx + 1,
                    reminderEnabled = false,
                    notificationRequestCode = ReminderScheduleMath.stableRequestCode(
                        ReminderScheduleMath.TARGET_CHECKLIST,
                        id
                    ),
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now
                )
                checklistDao.upsertItem(item)
            }
        }
    }
}
