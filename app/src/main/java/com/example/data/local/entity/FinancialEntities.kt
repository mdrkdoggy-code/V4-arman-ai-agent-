package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.FinancialAuditAction

@Entity(
    tableName = "custom_activity_categories",
    indices = [
        Index(value = ["key"], unique = true),
        Index("isActive")
    ]
)
data class CustomActivityCategoryEntity(
    @PrimaryKey val id: String,
    val key: String,
    val nameFa: String,
    val nameEn: String,
    val isBuiltIn: Boolean = false,
    val isActive: Boolean = true,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "activity_rates",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("categoryKey"),
        Index("projectId"),
        Index("isActive")
    ]
)
data class ActivityRateEntity(
    @PrimaryKey val id: String,
    val activityName: String,
    val categoryKey: String,
    val categoryLabel: String,
    val description: String = "",
    val defaultUnit: String,
    val unitRateIrr: Long,
    val projectId: String? = null,
    val effectiveFromJalali: String? = null,
    val effectiveFromEpochMillis: Long? = null,
    val effectiveUntilJalali: String? = null,
    val effectiveUntilEpochMillis: Long? = null,
    val isActive: Boolean = true,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "activity_rate_history",
    foreignKeys = [
        ForeignKey(
            entity = ActivityRateEntity::class,
            parentColumns = ["id"],
            childColumns = ["rateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("rateId"),
        Index("changedAtEpochMillis")
    ]
)
data class ActivityRateHistoryEntity(
    @PrimaryKey val id: String,
    val rateId: String,
    val previousUnitRateIrr: Long? = null,
    val newUnitRateIrr: Long,
    val changedAtEpochMillis: Long,
    val changedAtJalali: String,
    val note: String = ""
)

@Entity(
    tableName = "payment_allocations",
    foreignKeys = [
        ForeignKey(
            entity = FinancialRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["financialRecordId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ApprovedWorkRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["approvedWorkRecordId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("financialRecordId"),
        Index("approvedWorkRecordId"),
        Index(value = ["financialRecordId", "approvedWorkRecordId"], unique = true)
    ]
)
data class PaymentAllocationEntity(
    @PrimaryKey val id: String,
    val financialRecordId: String,
    val approvedWorkRecordId: String,
    val allocatedAmountIrr: Long,
    val isReversed: Boolean = false,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "financial_audit_logs",
    indices = [
        Index("targetType"),
        Index("targetId"),
        Index("memberId"),
        Index("projectId"),
        Index("occurredAtEpochMillis")
    ]
)
data class FinancialAuditLogEntity(
    @PrimaryKey val id: String,
    val action: FinancialAuditAction,
    val targetType: String,
    val targetId: String,
    val memberId: String? = null,
    val projectId: String? = null,
    val amountIrr: Long? = null,
    val summary: String,
    val occurredAtEpochMillis: Long,
    val occurredAtJalali: String
)
