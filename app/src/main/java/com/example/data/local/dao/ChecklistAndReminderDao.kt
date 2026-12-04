package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.AdminChecklistCompletionHistoryEntity
import com.example.data.local.entity.AdminChecklistItemEntity
import com.example.data.local.entity.AdminChecklistTemplateEntity
import com.example.data.local.entity.LocalReminderEntity
import com.example.data.local.entity.ScheduledNotificationMetaEntity
import com.example.data.model.ReminderKind
import kotlinx.coroutines.flow.Flow

@Dao
interface ChecklistDao {
    @Query("SELECT * FROM admin_checklist_items ORDER BY isCompleted ASC, scheduledDateEpochMillis ASC, COALESCE(optionalTimeMinutes, 1440) ASC, sortOrder ASC")
    fun observeAllItems(): Flow<List<AdminChecklistItemEntity>>

    @Query("SELECT * FROM admin_checklist_items ORDER BY sortOrder ASC, createdAtEpochMillis ASC")
    suspend fun getAllItemsOnce(): List<AdminChecklistItemEntity>

    @Query("SELECT * FROM admin_checklist_items WHERE id = :itemId")
    suspend fun getItemById(itemId: String): AdminChecklistItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: AdminChecklistItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllItems(items: List<AdminChecklistItemEntity>)

    @Query("DELETE FROM admin_checklist_items WHERE id = :itemId")
    suspend fun deleteItem(itemId: String)

    @Query("DELETE FROM admin_checklist_items")
    suspend fun deleteAllItems()

    // Checklist completion history
    @Query("SELECT * FROM admin_checklist_history ORDER BY completedAtEpochMillis DESC LIMIT :limit")
    fun observeHistory(limit: Int = 100): Flow<List<AdminChecklistCompletionHistoryEntity>>

    @Query("SELECT * FROM admin_checklist_history WHERE checklistItemId = :itemId ORDER BY completedAtEpochMillis DESC")
    suspend fun getHistoryForItemOnce(itemId: String): List<AdminChecklistCompletionHistoryEntity>

    @Query("SELECT * FROM admin_checklist_history ORDER BY completedAtEpochMillis DESC")
    suspend fun getAllHistoryOnce(): List<AdminChecklistCompletionHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: AdminChecklistCompletionHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllHistory(entries: List<AdminChecklistCompletionHistoryEntity>)

    @Query("DELETE FROM admin_checklist_history")
    suspend fun deleteAllHistory()

    // Checklist templates
    @Query("SELECT * FROM checklist_templates ORDER BY isBuiltIn DESC, createdAtEpochMillis ASC")
    fun observeTemplates(): Flow<List<AdminChecklistTemplateEntity>>

    @Query("SELECT * FROM checklist_templates ORDER BY isBuiltIn DESC, createdAtEpochMillis ASC")
    suspend fun getAllTemplatesOnce(): List<AdminChecklistTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: AdminChecklistTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllTemplates(templates: List<AdminChecklistTemplateEntity>)

    @Query("DELETE FROM checklist_templates WHERE id = :templateId AND isBuiltIn = 0")
    suspend fun deleteCustomTemplate(templateId: String)

    @Query("DELETE FROM checklist_templates")
    suspend fun deleteAllTemplates()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM local_reminders ORDER BY isCompleted ASC, triggerAtEpochMillis ASC")
    fun observeAllReminders(): Flow<List<LocalReminderEntity>>

    @Query("SELECT * FROM local_reminders WHERE kind = :kind ORDER BY isCompleted ASC, triggerAtEpochMillis ASC")
    fun observeRemindersByKind(kind: ReminderKind): Flow<List<LocalReminderEntity>>

    @Query("SELECT * FROM local_reminders ORDER BY triggerAtEpochMillis ASC")
    suspend fun getAllRemindersOnce(): List<LocalReminderEntity>

    @Query("SELECT * FROM local_reminders WHERE id = :reminderId")
    suspend fun getReminderById(reminderId: String): LocalReminderEntity?

    @Query("SELECT * FROM local_reminders WHERE taskId = :taskId")
    suspend fun getRemindersForTaskOnce(taskId: String): List<LocalReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: LocalReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllReminders(reminders: List<LocalReminderEntity>)

    @Query("DELETE FROM local_reminders WHERE id = :reminderId")
    suspend fun deleteReminder(reminderId: String)

    @Query("DELETE FROM local_reminders WHERE taskId = :taskId")
    suspend fun deleteRemindersForTask(taskId: String)

    @Query("DELETE FROM local_reminders")
    suspend fun deleteAllReminders()
}

@Dao
interface NotificationMetaDao {
    @Query("SELECT * FROM scheduled_notification_meta WHERE isActive = 1")
    fun observeActiveMeta(): Flow<List<ScheduledNotificationMetaEntity>>

    @Query("SELECT * FROM scheduled_notification_meta")
    suspend fun getAllMetaOnce(): List<ScheduledNotificationMetaEntity>

    @Query("SELECT * FROM scheduled_notification_meta WHERE targetType = :targetType AND targetId = :targetId LIMIT 1")
    suspend fun getByTarget(targetType: String, targetId: String): ScheduledNotificationMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeta(meta: ScheduledNotificationMetaEntity)

    @Query("DELETE FROM scheduled_notification_meta WHERE targetType = :targetType AND targetId = :targetId")
    suspend fun deleteByTarget(targetType: String, targetId: String)

    @Query("DELETE FROM scheduled_notification_meta")
    suspend fun deleteAllMeta()
}
