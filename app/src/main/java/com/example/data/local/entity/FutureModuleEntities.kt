package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.ApprovalStatus
import com.example.data.model.ContentStatus
import com.example.data.model.FinancialRecordType
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductionStageStatus
import com.example.data.model.RecurrenceType
import com.example.data.model.ReminderKind
import com.example.data.model.TaskCategory
import com.example.data.model.TaskOrigin
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkSourceType

@Entity(
    tableName = "planned_tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ContentItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["contentItemId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ProductionStageRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["stageId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["assignedMemberId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("projectId"),
        Index("contentItemId"),
        Index(value = ["stageId"], unique = true),
        Index("assignedMemberId"),
        Index("status"),
        Index("approvalStatus"),
        Index("plannedDateJalali"),
        Index("deadlineDateJalali"),
        Index("priority")
    ]
)
data class PlannedTaskEntity(
    @PrimaryKey val id: String,
    val projectId: String? = null,
    val contentItemId: String? = null,
    val stageId: String? = null,
    val assignedMemberId: String? = null,
    val title: String,
    val description: String = "",
    val origin: TaskOrigin = TaskOrigin.ADMIN_ASSIGNED,
    val category: TaskCategory = TaskCategory.PRODUCTION,
    val plannedDateEpochMillis: Long,
    val plannedDateJalali: String,
    val plannedStartTimeMinutes: Int? = null,
    val deadlineDateEpochMillis: Long? = null,
    val deadlineDateJalali: String? = null,
    val deadlineTimeMinutes: Int? = null,
    val actualCompletionEpochMillis: Long? = null,
    val actualCompletionJalali: String? = null,
    val actualCompletionTimeMinutes: Int? = null,
    val priority: TaskPriority = TaskPriority.NORMAL,
    val status: TaskStatus = TaskStatus.PLANNED,
    val internalNotes: String = "",
    val reminderEnabled: Boolean = false,
    val reminderOffsetMinutes: Int = 60,
    val soundUri: String? = null,
    val soundDisplayName: String = "",
    val notificationRequestCode: Int = 0,
    val createdAtEpochMillis: Long = plannedDateEpochMillis,
    val updatedAtEpochMillis: Long = plannedDateEpochMillis,
    val approvalStatus: ApprovalStatus = ApprovalStatus.PENDING,
    val approvedAtEpochMillis: Long? = null
)

@Entity(
    tableName = "approved_work_records",
    foreignKeys = [
        ForeignKey(
            entity = PlannedTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ProductionStageRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["stageId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ContentItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["contentItemId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["taskId"], unique = true),
        Index(value = ["stageId"], unique = true),
        Index("contentItemId"),
        Index("projectId"),
        Index("memberId"),
        Index("approvalStatus"),
        Index("workDateEpochMillis"),
        Index("categoryKey")
    ]
)
data class ApprovedWorkRecordEntity(
    @PrimaryKey val id: String,
    val sourceType: WorkSourceType = WorkSourceType.MANUAL,
    val taskId: String? = null,
    val stageId: String? = null,
    val contentItemId: String? = null,
    val projectId: String? = null,
    val memberId: String,
    val activityName: String,
    val categoryKey: String,
    val categoryLabel: String,
    val workDescription: String = "",
    val workDateEpochMillis: Long,
    val workDateJalali: String,
    val quantity: Long = 1L,
    val unitName: String = "",
    val unitRateIrr: Long = 0L,
    val totalAmountIrr: Long = 0L,
    val appliedRateId: String? = null,
    val rateOverriddenManually: Boolean = false,
    val approvalStatus: WorkApprovalStatus = WorkApprovalStatus.DRAFT,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long = createdAtEpochMillis,
    val approvedAtEpochMillis: Long? = null,
    val approvedAtJalali: String? = null,
    val rejectionReason: String = "",
    val reversedByRecordId: String? = null,
    val notes: String = ""
)

@Entity(
    tableName = "financial_records",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ApprovedWorkRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["approvedWorkRecordId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("projectId"),
        Index("memberId"),
        Index("approvedWorkRecordId"),
        Index("recordDateEpochMillis"),
        Index("recordType"),
        Index("isReversed")
    ]
)
data class FinancialRecordEntity(
    @PrimaryKey val id: String,
    val projectId: String? = null,
    val memberId: String? = null,
    val approvedWorkRecordId: String? = null,
    val recordType: FinancialRecordType,
    val paymentMethod: PaymentMethod = PaymentMethod.BANK_TRANSFER,
    val amountIrr: Long,
    val recordDateEpochMillis: Long,
    val recordDateJalali: String,
    val description: String = "",
    val referenceNumber: String = "",
    val relatedFinancialRecordId: String? = null,
    val isReversed: Boolean = false,
    val reversedAtEpochMillis: Long? = null,
    val createdAtEpochMillis: Long = recordDateEpochMillis,
    val updatedAtEpochMillis: Long = recordDateEpochMillis,
    val notes: String = ""
)

@Entity(
    tableName = "local_reminders",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PlannedTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CalendarOccasionEntity::class,
            parentColumns = ["id"],
            childColumns = ["occasionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("projectId"),
        Index("memberId"),
        Index("taskId"),
        Index("occasionId"),
        Index("kind"),
        Index("isCompleted"),
        Index("triggerAtEpochMillis")
    ]
)
data class LocalReminderEntity(
    @PrimaryKey val id: String,
    val kind: ReminderKind = ReminderKind.PERSONAL_MANAGER,
    val projectId: String? = null,
    val memberId: String? = null,
    val taskId: String? = null,
    val occasionId: String? = null,
    val title: String,
    val description: String = "",
    val triggerAtEpochMillis: Long,
    val triggerDateJalali: String,
    val triggerTimeMinutes: Int? = null,
    val isEnabled: Boolean = true,
    val repeatType: RecurrenceType = RecurrenceType.NONE,
    val repeatWeekdaysMask: Int = 0,
    val repeatIntervalDays: Int = 1,
    val priority: TaskPriority = TaskPriority.NORMAL,
    val soundUri: String? = null,
    val soundDisplayName: String = "",
    val notes: String = "",
    val snoozedUntilEpochMillis: Long? = null,
    val isCompleted: Boolean = false,
    val completedAtEpochMillis: Long? = null,
    val notificationRequestCode: Int = 0,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long = createdAtEpochMillis
)

@Entity(
    tableName = "employee_activity_history",
    foreignKeys = [
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("memberId"), Index("projectId"), Index("occurredAtEpochMillis")]
)
data class EmployeeActivityLogEntity(
    @PrimaryKey val id: String,
    val memberId: String,
    val projectId: String? = null,
    val actionType: String,
    val summary: String,
    val occurredAtEpochMillis: Long,
    val occurredAtJalali: String
)
