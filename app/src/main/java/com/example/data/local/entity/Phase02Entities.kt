package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.CampaignStatus

@Entity(
    tableName = "custom_content_types",
    indices = [Index("isActive")]
)
data class CustomContentTypeEntity(
    @PrimaryKey val id: String,
    val nameFa: String,
    val nameEn: String,
    val isBuiltIn: Boolean = false,
    val isActive: Boolean = true,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "stage_templates",
    indices = [Index("sortOrder"), Index("isEnabledForFutureContent")]
)
data class StageTemplateEntity(
    @PrimaryKey val id: String,
    val nameFa: String,
    val nameEn: String,
    val sortOrder: Int,
    val isBuiltIn: Boolean = false,
    val isEnabledForFutureContent: Boolean = true,
    val defaultPlannedFeeIrr: Long? = null,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "project_occasion_visibility",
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
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("projectId"),
        Index("occasionId"),
        Index(value = ["projectId", "occasionId"], unique = true)
    ]
)
data class ProjectOccasionVisibilityEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val occasionId: String,
    val isAssociated: Boolean = true,
    val isVisibleInProject: Boolean = true,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "campaigns",
    foreignKeys = [
        ForeignKey(
            entity = CalendarOccasionEntity::class,
            parentColumns = ["id"],
            childColumns = ["occasionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("occasionId"), Index("status"), Index("targetDateEpochMillis")]
)
data class CampaignEntity(
    @PrimaryKey val id: String,
    val occasionId: String? = null,
    val title: String,
    val description: String = "",
    val targetDateEpochMillis: Long,
    val targetDateJalali: String,
    val status: CampaignStatus = CampaignStatus.PLANNED,
    val notes: String = "",
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "campaign_projects",
    primaryKeys = ["campaignId", "projectId"],
    foreignKeys = [
        ForeignKey(
            entity = CampaignEntity::class,
            parentColumns = ["id"],
            childColumns = ["campaignId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("campaignId"), Index("projectId")]
)
data class CampaignProjectCrossRefEntity(
    val campaignId: String,
    val projectId: String
)
