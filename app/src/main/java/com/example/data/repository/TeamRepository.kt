package com.example.data.repository

import com.example.core.util.JalaliDateUtil
import com.example.data.local.dao.FutureModuleDao
import com.example.data.local.dao.ProjectAssignmentDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.dao.TeamMemberDao
import com.example.data.local.entity.EmployeeActivityLogEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.MemberAssignmentWithProject
import com.example.data.model.MemberStatus
import com.example.data.model.MemberWithAssignments
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

class TeamRepository(
    private val teamMemberDao: TeamMemberDao,
    private val assignmentDao: ProjectAssignmentDao,
    private val projectDao: ProjectDao,
    private val futureModuleDao: FutureModuleDao
) {
    fun observeAllMembers(): Flow<List<TeamMemberEntity>> = teamMemberDao.observeAllMembers()

    fun observeMembersWithAssignments(): Flow<List<MemberWithAssignments>> {
        return combine(
            teamMemberDao.observeAllMembers(),
            assignmentDao.observeAllAssignments(),
            projectDao.observeAllProjects()
        ) { members, assignments, projects ->
            val projectMap = projects.associateBy { it.id }
            val assignmentsByMember = assignments.groupBy { it.memberId }
            members.map { member ->
                val memberAssignments = assignmentsByMember[member.id].orEmpty().mapNotNull { assignment ->
                    val project = projectMap[assignment.projectId] ?: return@mapNotNull null
                    MemberAssignmentWithProject(assignment = assignment, project = project)
                }
                MemberWithAssignments(member = member, assignments = memberAssignments)
            }
        }
    }

    fun observeMemberDetail(memberId: String): Flow<MemberWithAssignments?> {
        return combine(
            teamMemberDao.observeMemberById(memberId),
            assignmentDao.observeAssignmentsForMember(memberId),
            projectDao.observeAllProjects(),
            futureModuleDao.observeActivityForMember(memberId)
        ) { member, assignments, projects, logs ->
            if (member == null) return@combine null
            val projectMap = projects.associateBy { it.id }
            val mapped = assignments.mapNotNull { assignment ->
                val project = projectMap[assignment.projectId] ?: return@mapNotNull null
                MemberAssignmentWithProject(assignment = assignment, project = project)
            }
            MemberWithAssignments(
                member = member,
                assignments = mapped,
                activityLogs = logs
            )
        }
    }

    suspend fun createMember(
        fullName: String,
        avatarUri: String?,
        email: String,
        phone: String,
        contactInfo: String,
        internalNotes: String
    ): TeamMemberEntity {
        val now = System.currentTimeMillis()
        val jalali = JalaliDateUtil.formatJalali(now, usePersianDigits = false)
        val entity = TeamMemberEntity(
            id = UUID.randomUUID().toString(),
            fullName = fullName.trim(),
            avatarUri = avatarUri,
            email = email.trim(),
            phone = phone.trim(),
            contactInfo = contactInfo.trim(),
            internalNotes = internalNotes.trim(),
            status = MemberStatus.ACTIVE,
            createdAtEpochMillis = now,
            createdAtJalali = jalali,
            updatedAtEpochMillis = now
        )
        teamMemberDao.insertMember(entity)
        futureModuleDao.insertActivityLog(
            EmployeeActivityLogEntity(
                id = UUID.randomUUID().toString(),
                memberId = entity.id,
                projectId = null,
                actionType = "MEMBER_CREATED",
                summary = entity.fullName,
                occurredAtEpochMillis = now,
                occurredAtJalali = jalali
            )
        )
        return entity
    }

    suspend fun updateMember(
        memberId: String,
        fullName: String,
        avatarUri: String?,
        email: String,
        phone: String,
        contactInfo: String,
        internalNotes: String
    ) {
        val existing = teamMemberDao.getMemberById(memberId) ?: return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            fullName = fullName.trim(),
            avatarUri = avatarUri,
            email = email.trim(),
            phone = phone.trim(),
            contactInfo = contactInfo.trim(),
            internalNotes = internalNotes.trim(),
            updatedAtEpochMillis = now
        )
        teamMemberDao.updateMember(updated)
        futureModuleDao.insertActivityLog(
            EmployeeActivityLogEntity(
                id = UUID.randomUUID().toString(),
                memberId = memberId,
                projectId = null,
                actionType = "MEMBER_UPDATED",
                summary = updated.fullName,
                occurredAtEpochMillis = now,
                occurredAtJalali = JalaliDateUtil.formatJalali(now, usePersianDigits = false)
            )
        )
    }

    suspend fun setMemberStatus(memberId: String, status: MemberStatus) {
        val now = System.currentTimeMillis()
        teamMemberDao.updateMemberStatus(memberId = memberId, status = status, updatedAt = now)
        futureModuleDao.insertActivityLog(
            EmployeeActivityLogEntity(
                id = UUID.randomUUID().toString(),
                memberId = memberId,
                projectId = null,
                actionType = "MEMBER_STATUS_${status.name}",
                summary = status.name,
                occurredAtEpochMillis = now,
                occurredAtJalali = JalaliDateUtil.formatJalali(now, usePersianDigits = false)
            )
        )
    }
}
