package com.example.data.repository

import com.example.core.util.JalaliDateUtil
import com.example.data.local.dao.CalendarOccasionDao
import com.example.data.local.dao.CampaignDao
import com.example.data.local.dao.ChecklistDao
import com.example.data.local.dao.ContentProductionDao
import com.example.data.local.dao.FinancialDao
import com.example.data.local.dao.FutureModuleDao
import com.example.data.local.dao.ProjectAssignmentDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.dao.ReminderDao
import com.example.data.local.dao.TaskDao
import com.example.data.local.dao.TeamMemberDao
import com.example.data.model.AssignmentStatus
import com.example.data.model.CampaignStatus
import com.example.data.model.CampaignWithDetails
import com.example.data.model.ContentStatus
import com.example.data.model.DashboardSummary
import com.example.data.model.MemberStatus
import com.example.data.model.ProductionStageStatus
import com.example.data.model.ProjectAssignmentWithMember
import com.example.data.model.ProjectProgressSummary
import com.example.data.model.ProjectStatus
import com.example.data.model.ProjectTeamDistributionItem
import com.example.data.model.ProjectWithAssignments
import com.example.data.model.ReminderKind
import com.example.data.model.ReminderWithDetails
import com.example.data.model.StageWaitingReviewItem
import com.example.data.model.TaskStatus
import com.example.data.model.JalaliDateRangePreset
import com.example.data.model.WorkApprovalStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class DashboardRepository(
    private val projectDao: ProjectDao,
    private val teamMemberDao: TeamMemberDao,
    private val assignmentDao: ProjectAssignmentDao,
    private val calendarOccasionDao: CalendarOccasionDao,
    private val futureModuleDao: FutureModuleDao,
    private val contentProductionDao: ContentProductionDao? = null,
    private val campaignDao: CampaignDao? = null,
    private val taskRepository: TaskRepository? = null,
    private val checklistDao: ChecklistDao? = null,
    private val reminderDao: ReminderDao? = null,
    private val financialDao: FinancialDao? = null
) {
    fun observeDashboardSummary(): Flow<DashboardSummary> {
        val coreFlow = combine(
            projectDao.observeAllProjects(),
            teamMemberDao.observeAllMembers(),
            assignmentDao.observeAllAssignments(),
            calendarOccasionDao.observeAllOccasions(),
            futureModuleDao.observeFinancialRecordCount()
        ) { projects, members, assignments, occasions, financialCount ->
            val now = System.currentTimeMillis()
            val today = JalaliDateUtil.toJalali(now)
            val memberMap = members.associateBy { it.id }
            val assignmentsByProject = assignments.groupBy { it.projectId }

            val recentProjects = projects.take(5).map { project ->
                val projectAssignments = assignmentsByProject[project.id].orEmpty().mapNotNull { assignment ->
                    val member = memberMap[assignment.memberId] ?: return@mapNotNull null
                    ProjectAssignmentWithMember(assignment = assignment, member = member)
                }
                ProjectWithAssignments(project = project, assignments = projectAssignments)
            }

            val distribution = projects
                .filter { it.status != ProjectStatus.ARCHIVED }
                .map { project ->
                    val projAssignments = assignmentsByProject[project.id].orEmpty()
                    val activeAssignments = projAssignments.filter { it.status == AssignmentStatus.ACTIVE }
                    ProjectTeamDistributionItem(
                        projectId = project.id,
                        projectName = project.name,
                        clientName = project.clientName,
                        status = project.status,
                        activeMemberCount = activeAssignments.size,
                        totalAssignedCount = projAssignments.size,
                        rolesSummary = activeAssignments.map { it.role }.distinct()
                    )
                }

            val upcomingOccasions = occasions
                .filter { occ ->
                    if (!occ.isVisible) return@filter false
                    val oDate = com.example.core.util.JalaliDate(occ.jalaliYear, occ.jalaliMonth, occ.jalaliDay)
                    oDate >= today
                }
                .sortedWith(compareBy({ it.jalaliYear }, { it.jalaliMonth }, { it.jalaliDay }))
                .ifEmpty { occasions.filter { it.isVisible } }

            DashboardSummary(
                activeProjectCount = projects.count { it.status == ProjectStatus.ACTIVE },
                pausedProjectCount = projects.count { it.status == ProjectStatus.PAUSED },
                completedProjectCount = projects.count { it.status == ProjectStatus.COMPLETED },
                archivedProjectCount = projects.count { it.status == ProjectStatus.ARCHIVED },
                activeMemberCount = members.count { it.status == MemberStatus.ACTIVE },
                inactiveMemberCount = members.count { it.status == MemberStatus.INACTIVE },
                recentProjects = recentProjects,
                recentMembers = members.take(5),
                teamDistribution = distribution,
                todayTasksCount = 0,
                tomorrowTasksCount = 0,
                overdueTasksCount = 0,
                upcomingOccasionsCount = upcomingOccasions.size,
                pendingApprovalsCount = 0,
                financialRecordsCount = financialCount,
                recentOccasions = upcomingOccasions.take(5)
            )
        }

        val cDao = contentProductionDao ?: return coreFlow
        val campDao = campaignDao ?: return coreFlow

        val withContentFlow = combine(
            coreFlow,
            cDao.observeAllContentItems(),
            cDao.observeAllStages(),
            combine(
                campDao.observeAllCampaigns(),
                projectDao.observeAllProjects(),
                teamMemberDao.observeAllMembers(),
                assignmentDao.observeAllAssignments()
            ) { campaigns, projects, members, assignments ->
                Quad(campaigns, projects, members, assignments)
            }
        ) { summary, contentItems, stages, (campaigns, projects, members, assignments) ->
            val projectMap = projects.associateBy { it.id }
            val memberMap = members.associateBy { it.id }
            val contentMap = contentItems.associateBy { it.id }

            val waitingStages = stages
                .filter { it.status == ProductionStageStatus.WAITING_FOR_REVIEW }
                .mapNotNull { stage ->
                    val content = contentMap[stage.contentItemId] ?: return@mapNotNull null
                    val project = projectMap[content.projectId] ?: return@mapNotNull null
                    StageWaitingReviewItem(
                        stage = stage,
                        contentItem = content,
                        project = project,
                        assignee = stage.assignedMemberId?.let(memberMap::get)
                    )
                }

            val upcomingCampaignDetails = campaigns
                .filter { it.status == CampaignStatus.PLANNED || it.status == CampaignStatus.ACTIVE }
                .sortedBy { it.targetDateEpochMillis }
                .take(4)
                .map { camp ->
                    CampaignWithDetails(
                        campaign = camp,
                        occasion = null,
                        projects = emptyList(),
                        contentItems = emptyList()
                    )
                }

            val projectProgress = projects
                .filter { it.status == ProjectStatus.ACTIVE || it.status == ProjectStatus.PAUSED }
                .map { proj ->
                    val projContents = contentItems.filter { it.projectId == proj.id }
                    val completedContents = projContents.count { it.status == ContentStatus.PUBLISHED }
                    val activeMemberCount = assignments.count {
                        it.projectId == proj.id && it.status == AssignmentStatus.ACTIVE
                    }
                    ProjectProgressSummary(
                        project = proj,
                        activeMembersCount = activeMemberCount,
                        totalContentCount = projContents.size,
                        completedContentCount = completedContents,
                        totalTaskCount = 0,
                        completedTaskCount = 0
                    )
                }

            summary.copy(
                totalContentItemsCount = contentItems.size,
                activeCampaignsCount = campaigns.count {
                    it.status == CampaignStatus.ACTIVE || it.status == CampaignStatus.PLANNED
                },
                waitingReviewStages = waitingStages,
                pendingApprovalsCount = waitingStages.size,
                upcomingCampaigns = upcomingCampaignDetails,
                projectProgressList = projectProgress
            )
        }

        val tRepo = taskRepository ?: return withContentFlow
        val chkDao = checklistDao ?: return withContentFlow
        val remDao = reminderDao ?: return withContentFlow

        val withOperationalFlow = combine(
            withContentFlow,
            tRepo.observeAllTasksWithDetails(),
            chkDao.observeAllItems(),
            remDao.observeRemindersByKind(ReminderKind.PERSONAL_MANAGER),
            projectDao.observeAllProjects()
        ) { summary, allTasks, checklistItems, personalReminders, projects ->
            val now = System.currentTimeMillis()
            val today = JalaliDateUtil.toJalali(now)
            val todayStr = today.formatted(false)
            val tomorrowStr = JalaliDateUtil.addDays(today, 1).formatted(false)

            val todayTasks = allTasks.filter { detail ->
                !detail.isTerminal &&
                    (detail.task.plannedDateJalali == todayStr || detail.task.deadlineDateJalali == todayStr)
            }
            val tomorrowTasks = allTasks.filter { detail ->
                !detail.isTerminal &&
                    (detail.task.plannedDateJalali == tomorrowStr || detail.task.deadlineDateJalali == tomorrowStr)
            }
            val overdueTasks = allTasks.filter { it.isOverdue }
            val waitingReviewTasks = allTasks.filter { it.task.status == TaskStatus.WAITING_FOR_REVIEW }

            val todayChecklist = checklistItems.filter { it.scheduledDateJalali == todayStr }
            val checklistTotal = todayChecklist.size
            val checklistCompleted = todayChecklist.count { it.isCompleted }

            val projectMap = projects.associateBy { it.id }
            val upcomingReminders = personalReminders
                .filter { !it.isCompleted && it.isEnabled }
                .sortedBy { it.snoozedUntilEpochMillis ?: it.triggerAtEpochMillis }
                .take(5)
                .map { rem ->
                    ReminderWithDetails(
                        reminder = rem,
                        project = rem.projectId?.let(projectMap::get)
                    )
                }

            val updatedProgress = summary.projectProgressList.map { prog ->
                val projTasks = allTasks.filter { it.project?.id == prog.project.id }
                val completedProjTasks = projTasks.count { it.task.status == TaskStatus.COMPLETED }
                prog.copy(
                    totalTaskCount = projTasks.size,
                    completedTaskCount = completedProjTasks
                )
            }

            summary.copy(
                todayTasksCount = todayTasks.size,
                tomorrowTasksCount = tomorrowTasks.size,
                overdueTasksCount = overdueTasks.size,
                pendingApprovalsCount = waitingReviewTasks.size + summary.waitingReviewStages.size,
                todayTasks = todayTasks,
                tomorrowTasks = tomorrowTasks,
                overdueTasks = overdueTasks,
                waitingReviewTasks = waitingReviewTasks,
                todayChecklistCompleted = checklistTotal.let { checklistCompleted },
                todayChecklistTotal = checklistTotal,
                upcomingPersonalReminders = upcomingReminders,
                projectProgressList = updatedProgress
            )
        }

        val finDao = financialDao ?: return withOperationalFlow
        return combine(
            withOperationalFlow,
            finDao.observeAllWorkRecords(),
            finDao.observeAllFinancialRecords()
        ) { summary, works, payments ->
            val now = System.currentTimeMillis()
            val (monthStart, monthEnd) = FinancialMath.resolveJalaliDateRange(
                JalaliDateRangePreset.THIS_MONTH, null, null, now
            )
            val approvedWorks = works.filter { it.approvalStatus == WorkApprovalStatus.APPROVED }
            val pendingWorksCount = works.count {
                it.approvalStatus == WorkApprovalStatus.DRAFT ||
                    it.approvalStatus == WorkApprovalStatus.PENDING_APPROVAL
            }
            val countablePayments = payments.filter { FinancialMath.isCountablePayment(it) }
            val approvedTotal = FinancialMath.safeSum(approvedWorks.map { it.totalAmountIrr })
            val paidTotal = FinancialMath.safeSum(countablePayments.map { it.amountIrr })
            val monthApproved = FinancialMath.safeSum(
                approvedWorks
                    .filter { FinancialMath.isJalaliDateInRange(it.workDateJalali, monthStart, monthEnd) }
                    .map { it.totalAmountIrr }
            )
            val monthPaid = FinancialMath.safeSum(
                countablePayments
                    .filter { FinancialMath.isJalaliDateInRange(it.recordDateJalali, monthStart, monthEnd) }
                    .map { it.amountIrr }
            )
            summary.copy(
                financialRecordsCount = countablePayments.size,
                pendingFinancialWorkCount = pendingWorksCount,
                totalOutstandingBalanceIrr = FinancialMath.safeSubtract(approvedTotal, paidTotal),
                currentMonthApprovedCostIrr = monthApproved,
                currentMonthPaidIrr = monthPaid
            )
        }
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
