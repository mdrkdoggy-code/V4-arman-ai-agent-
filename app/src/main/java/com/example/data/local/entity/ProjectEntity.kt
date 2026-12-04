package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.MonthlyContentTarget
import com.example.data.model.ProjectStatus

@Entity(
    tableName = "projects",
    indices = [
        Index(value = ["status"]),
        Index(value = ["name"]),
        Index(value = ["clientName"])
    ]
)
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val clientName: String,
    val description: String = "",
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val startDateEpochMillis: Long,
    val startDateJalali: String,
    val endDateEpochMillis: Long? = null,
    val endDateJalali: String? = null,
    val internalNotes: String = "",
    @Embedded(prefix = "target_")
    val monthlyTargets: MonthlyContentTarget = MonthlyContentTarget(),
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
