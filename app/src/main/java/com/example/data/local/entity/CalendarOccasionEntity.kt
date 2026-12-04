package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.DataSourceType
import com.example.data.model.OccasionCategory
import com.example.data.model.OccasionImportance

@Entity(
    tableName = "calendar_occasions",
    indices = [
        Index(value = ["externalKey"], unique = true),
        Index(value = ["jalaliYear", "jalaliMonth", "jalaliDay"]),
        Index(value = ["category"]),
        Index(value = ["sourceType"]),
        Index(value = ["isVisible"])
    ]
)
data class CalendarOccasionEntity(
    @PrimaryKey val id: String,
    val externalKey: String? = null,
    val titleFa: String,
    val titleEn: String,
    val category: OccasionCategory,
    val importance: OccasionImportance = OccasionImportance.NORMAL,
    val description: String = "",
    val isHoliday: Boolean = false,
    val isLunar: Boolean = false,
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val jalaliDay: Int,
    val gregorianDateIso: String,
    val sourceType: DataSourceType,
    val sourceName: String = "",
    val externalSourceId: String? = null,
    val syncYear: Int? = null,
    val lastSyncedAtEpochMillis: Long? = null,
    val sourceUpdatedAtEpochMillis: Long? = null,
    val createdAtEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
    val isVisible: Boolean = true,
    val notes: String = ""
)
