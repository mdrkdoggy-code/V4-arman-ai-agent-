package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AppLanguage
import com.example.data.model.RecurrenceType
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus

@Entity(
    tableName = "checklist_templates",
    indices = [Index("createdAtEpochMillis")]
)
data class AdminChecklistTemplateEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val isBuiltIn: Boolean = false,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "admin_checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = AdminChecklistTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("templateId"),
        Index("scheduledDateJalali"),
        Index("isCompleted"),
        Index("sortOrder")
    ]
)
data class AdminChecklistItemEntity(
    @PrimaryKey val id: String,
    val templateId: String? = null,
    val title: String,
    val scheduledDateEpochMillis: Long,
    val scheduledDateJalali: String,
    val optionalTimeMinutes: Int? = null,
    val priority: TaskPriority = TaskPriority.NORMAL,
    val recurrenceType: RecurrenceType = RecurrenceType.NONE,
    val recurrenceWeekdaysMask: Int = 0,
    val recurrenceIntervalDays: Int = 1,
    val isCompleted: Boolean = false,
    val completedAtEpochMillis: Long? = null,
    val completedAtJalali: String? = null,
    val notes: String = "",
    val sortOrder: Int = 0,
    val reminderEnabled: Boolean = false,
    val soundUri: String? = null,
    val notificationRequestCode: Int = 0,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long = createdAtEpochMillis
)

@Entity(
    tableName = "admin_checklist_history",
    foreignKeys = [
        ForeignKey(
            entity = AdminChecklistItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["checklistItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("checklistItemId"), Index("occurrenceDateJalali"), Index("completedAtEpochMillis")]
)
data class AdminChecklistCompletionHistoryEntity(
    @PrimaryKey val id: String,
    val checklistItemId: String,
    val titleSnapshot: String,
    val occurrenceDateJalali: String,
    val completedAtEpochMillis: Long,
    val completedAtJalali: String,
    val notes: String = ""
)

@Entity(
    tableName = "task_completion_history",
    foreignKeys = [
        ForeignKey(
            entity = PlannedTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId"), Index("changedAtEpochMillis")]
)
data class TaskCompletionHistoryEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val previousStatus: TaskStatus,
    val newStatus: TaskStatus,
    val changedAtEpochMillis: Long,
    val changedAtJalali: String,
    val changedTimeMinutes: Int? = null,
    val note: String = ""
)

@Entity(
    tableName = "message_templates",
    indices = [Index("language"), Index("isBuiltIn")]
)
data class MessageTemplateEntity(
    @PrimaryKey val id: String,
    val title: String,
    val language: AppLanguage,
    val bodyTemplate: String,
    val isBuiltIn: Boolean = false,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "scheduled_notification_meta",
    indices = [Index("targetType", "targetId"), Index("requestCode"), Index("isActive")]
)
data class ScheduledNotificationMetaEntity(
    @PrimaryKey val id: String,
    val targetType: String,
    val targetId: String,
    val requestCode: Int,
    val channelId: String,
    val scheduledAtEpochMillis: Long,
    val soundUri: String? = null,
    val isActive: Boolean = true,
    val lastScheduledAtEpochMillis: Long
)
