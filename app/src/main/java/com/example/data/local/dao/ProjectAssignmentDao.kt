package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ProjectMemberAssignmentEntity
import com.example.data.model.AssignmentStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectAssignmentDao {
    @Query("SELECT * FROM project_member_assignments ORDER BY assignmentDateEpochMillis DESC")
    fun observeAllAssignments(): Flow<List<ProjectMemberAssignmentEntity>>

    @Query("SELECT * FROM project_member_assignments ORDER BY assignmentDateEpochMillis DESC")
    suspend fun getAllAssignmentsOnce(): List<ProjectMemberAssignmentEntity>

    @Query("SELECT * FROM project_member_assignments WHERE projectId = :projectId ORDER BY assignmentDateEpochMillis DESC")
    fun observeAssignmentsForProject(projectId: String): Flow<List<ProjectMemberAssignmentEntity>>

    @Query("SELECT * FROM project_member_assignments WHERE memberId = :memberId ORDER BY assignmentDateEpochMillis DESC")
    fun observeAssignmentsForMember(memberId: String): Flow<List<ProjectMemberAssignmentEntity>>

    @Query("SELECT * FROM project_member_assignments WHERE projectId = :projectId AND memberId = :memberId LIMIT 1")
    suspend fun getAssignment(projectId: String, memberId: String): ProjectMemberAssignmentEntity?

    @Query("SELECT * FROM project_member_assignments WHERE id = :assignmentId LIMIT 1")
    suspend fun getAssignmentById(assignmentId: String): ProjectMemberAssignmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssignment(assignment: ProjectMemberAssignmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(assignments: List<ProjectMemberAssignmentEntity>)

    @Update
    suspend fun updateAssignment(assignment: ProjectMemberAssignmentEntity)

    @Query("UPDATE project_member_assignments SET status = :status, updatedAtEpochMillis = :updatedAt WHERE id = :assignmentId")
    suspend fun updateAssignmentStatus(assignmentId: String, status: AssignmentStatus, updatedAt: Long)

    @Query("DELETE FROM project_member_assignments")
    suspend fun deleteAll()
}
