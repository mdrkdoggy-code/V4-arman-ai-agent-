package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.ContentStatus
import com.example.data.model.ProductionStageStatus

@Entity(
    tableName = "content_items",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CalendarOccasionEntity::class,
            parentColumns = ["id"],
            childColumns = ["occasionId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = CampaignEntity::class,
            parentColumns = ["id"],
            childColumns = ["campaignId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("projectId"),
        Index("status"),
        Index("occasionId"),
        Index("campaignId")
    ]
)
data class ContentItemEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val title: String,
    val contentType: String,
    val contentTypeId: String? = null,
    val description: String = "",
    val occasionId: String? = null,
    val campaignId: String? = null,
    val currentStage: String = "",
    val status: ContentStatus = ContentStatus.PLANNED,
    val plannedDateEpochMillis: Long? = null,
    val plannedDateJalali: String? = null,
    val actualCompletionEpochMillis: Long? = null,
    val actualCompletionJalali: String? = null,
    val plannedProductionEpochMillis: Long? = null,
    val plannedProductionJalali: String? = null,
    val plannedDeliveryEpochMillis: Long? = null,
    val plannedDeliveryJalali: String? = null,
    val plannedPublicationEpochMillis: Long? = null,
    val plannedPublicationJalali: String? = null,
    val actualProductionEpochMillis: Long? = null,
    val actualProductionJalali: String? = null,
    val actualDeliveryEpochMillis: Long? = null,
    val actualDeliveryJalali: String? = null,
    val actualPublicationEpochMillis: Long? = null,
    val actualPublicationJalali: String? = null,
    val internalNotes: String = "",
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val updatedAtEpochMillis: Long = createdAtEpochMillis
)

@Entity(
    tableName = "production_stages",
    foreignKeys = [
        ForeignKey(
            entity = ContentItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["contentItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["assignedMemberId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("contentItemId"),
        Index("assignedMemberId"),
        Index("status")
    ]
)
data class ProductionStageRecordEntity(
    @PrimaryKey val id: String,
    val contentItemId: String,
    val stageTemplateId: String? = null,
    val stageName: String,
    val assignedMemberId: String? = null,
    val sequenceOrder: Int,
    val status: ProductionStageStatus = ProductionStageStatus.NOT_STARTED,
    val plannedStartDateEpochMillis: Long? = null,
    val plannedStartDateJalali: String? = null,
    val plannedDateEpochMillis: Long? = null,
    val plannedDateJalali: String? = null,
    val actualCompletionEpochMillis: Long? = null,
    val actualCompletionJalali: String? = null,
    val notes: String = "",
    val plannedFeeIrr: Long? = null,
    val activityQuantity: Double = 1.0,
    val isExtraActivity: Boolean = false,
    val preparedForApproval: Boolean = false,
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)
