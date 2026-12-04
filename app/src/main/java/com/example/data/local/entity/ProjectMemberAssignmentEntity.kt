package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AssignmentStatus

@Entity(
    tableName = "project_member_assignments",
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
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["projectId"]),
        Index(value = ["memberId"]),
        Index(value = ["projectId", "memberId"], unique = true)
    ]
)
data class ProjectMemberAssignmentEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val memberId: String,
    val role: String,
    val responsibilities: String = "",
    val assignmentDateEpochMillis: Long,
    val assignmentDateJalali: String,
    val status: AssignmentStatus = AssignmentStatus.ACTIVE,
    val internalNotes: String = "",
    val updatedAtEpochMillis: Long
)
