package com.example.data.repository

import com.example.core.util.JalaliDateUtil
import com.example.data.local.dao.FutureModuleDao
import com.example.data.local.dao.ProjectAssignmentDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.dao.TeamMemberDao
import com.example.data.local.entity.EmployeeActivityLogEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.ProjectMemberAssignmentEntity
import com.example.data.model.AssignmentStatus
import com.example.data.model.MonthlyContentTarget
import com.example.data.model.ProjectAssignmentWithMember
import com.example.data.model.ProjectStatus
import com.example.data.model.ProjectWithAssignments
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val assignmentDao: ProjectAssignmentDao,
    private val teamMemberDao: TeamMemberDao,
    private val futureModuleDao: FutureModuleDao
) {
    fun observeProjectsWithAssignments(): Flow<List<ProjectWithAssignments>> {
        return combine(
            projectDao.observeAllProjects(),
            assignmentDao.observeAllAssignments(),
            teamMemberDao.observeAllMembers()
        ) { projects, assignments, members ->
            val memberMap = members.associateBy { it.id }
            val assignmentsByProject = assignments.groupBy { it.projectId }
            projects.map { project ->
                val projectAssignments = assignmentsByProject[project.id].orEmpty().mapNotNull { assignment ->
                    val member = memberMap[assignment.memberId] ?: return@mapNotNull null
                    ProjectAssignmentWithMember(assignment = assignment, member = member)
                }
                ProjectWithAssignments(project = project, assignments = projectAssignments)
            }
        }
    }

    fun observeProjectDetail(projectId: String): Flow<ProjectWithAssignments?> {
        return combine(
            projectDao.observeProjectById(projectId),
            assignmentDao.observeAssignmentsForProject(projectId),
            teamMemberDao.observeAllMembers()
        ) { project, assignments, members ->
            if (project == null) return@combine null
            val memberMap = members.associateBy { it.id }
            val mapped = assignments.mapNotNull { assignment ->
                val member = memberMap[assignment.memberId] ?: return@mapNotNull null
                ProjectAssignmentWithMember(assignment = assignment, member = member)
            }
            ProjectWithAssignments(project = project, assignments = mapped)
        }
    }

    suspend fun createProject(
        name: String,
        clientName: String,
        description: String,
        startDateEpochMillis: Long,
        endDateEpochMillis: Long?,
        internalNotes: String,
        monthlyTargets: MonthlyContentTarget
    ): ProjectEntity {
        val now = System.currentTimeMillis()
        val entity = ProjectEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            clientName = clientName.trim(),
            description = description.trim(),
            status = ProjectStatus.ACTIVE,
            startDateEpochMillis = startDateEpochMillis,
            startDateJalali = JalaliDateUtil.formatJalali(startDateEpochMillis, false),
            endDateEpochMillis = endDateEpochMillis,
            endDateJalali = endDateEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) },
            internalNotes = internalNotes.trim(),
            monthlyTargets = monthlyTargets,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        projectDao.insertProject(entity)
        return entity
    }

    suspend fun updateProject(
        projectId: String,
        name: String,
        clientName: String,
        description: String,
        status: ProjectStatus,
        startDateEpochMillis: Long,
        endDateEpochMillis: Long?,
        internalNotes: String,
        monthlyTargets: MonthlyContentTarget
    ) {
        val existing = projectDao.getProjectById(projectId) ?: return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            name = name.trim(),
            clientName = clientName.trim(),
            description = description.trim(),
            status = status,
            startDateEpochMillis = startDateEpochMillis,
            startDateJalali = JalaliDateUtil.formatJalali(startDateEpochMillis, false),
            endDateEpochMillis = endDateEpochMillis,
            endDateJalali = endDateEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) },
            internalNotes = internalNotes.trim(),
            monthlyTargets = monthlyTargets,
            updatedAtEpochMillis = now
        )
        projectDao.updateProject(updated)
    }

    suspend fun setProjectStatus(projectId: String, status: ProjectStatus) {
        projectDao.updateProjectStatus(
            projectId = projectId,
            status = status,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun assignOrUpdateMember(
        projectId: String,
        memberId: String,
        role: String,
        responsibilities: String,
        status: AssignmentStatus = AssignmentStatus.ACTIVE,
        internalNotes: String = ""
    ): ProjectMemberAssignmentEntity {
        val now = System.currentTimeMillis()
        val existing = assignmentDao.getAssignment(projectId, memberId)
        val jalali = JalaliDateUtil.formatJalali(now, false)
        val entity = if (existing != null) {
            existing.copy(
                role = role.trim(),
                responsibilities = responsibilities.trim(),
                status = status,
                internalNotes = internalNotes.trim(),
                updatedAtEpochMillis = now
            )
        } else {
            ProjectMemberAssignmentEntity(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                memberId = memberId,
                role = role.trim(),
                responsibilities = responsibilities.trim(),
                assignmentDateEpochMillis = now,
                assignmentDateJalali = jalali,
                status = status,
                internalNotes = internalNotes.trim(),
                updatedAtEpochMillis = now
            )
        }
        assignmentDao.upsertAssignment(entity)
        futureModuleDao.insertActivityLog(
            EmployeeActivityLogEntity(
                id = UUID.randomUUID().toString(),
                memberId = memberId,
                projectId = projectId,
                actionType = if (existing == null) "PROJECT_ASSIGNED" else "PROJECT_ROLE_UPDATED",
                summary = role.trim(),
                occurredAtEpochMillis = now,
                occurredAtJalali = jalali
            )
        )
        return entity
    }

    suspend fun updateAssignmentStatus(assignmentId: String, status: AssignmentStatus) {
        val existing = assignmentDao.getAssignmentById(assignmentId) ?: return
        val now = System.currentTimeMillis()
        assignmentDao.updateAssignmentStatus(assignmentId, status, now)
        futureModuleDao.insertActivityLog(
            EmployeeActivityLogEntity(
                id = UUID.randomUUID().toString(),
                memberId = existing.memberId,
                projectId = existing.projectId,
                actionType = "ASSIGNMENT_STATUS_${status.name}",
                summary = "${existing.role} (${status.name})",
                occurredAtEpochMillis = now,
                occurredAtJalali = JalaliDateUtil.formatJalali(now, false)
            )
        )
    }
}
