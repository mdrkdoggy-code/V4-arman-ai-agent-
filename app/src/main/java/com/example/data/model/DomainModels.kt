package com.example.data.model

import com.example.data.local.entity.ActivityRateEntity
import com.example.data.local.entity.ApprovedWorkRecordEntity
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.ContentItemEntity
import com.example.data.local.entity.EmployeeActivityLogEntity
import com.example.data.local.entity.FinancialRecordEntity
import com.example.data.local.entity.LocalReminderEntity
import com.example.data.local.entity.PaymentAllocationEntity
import com.example.data.local.entity.PlannedTaskEntity
import com.example.data.local.entity.ProductionStageRecordEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.ProjectMemberAssignmentEntity
import com.example.data.local.entity.TeamMemberEntity

data class ProjectAssignmentWithMember(
    val assignment: ProjectMemberAssignmentEntity,
    val member: TeamMemberEntity
)

data class MemberAssignmentWithProject(
    val assignment: ProjectMemberAssignmentEntity,
    val project: ProjectEntity
)

data class ProjectWithAssignments(
    val project: ProjectEntity,
    val assignments: List<ProjectAssignmentWithMember>
) {
    val activeMemberCount: Int
        get() = assignments.count { it.assignment.status == AssignmentStatus.ACTIVE }
}

data class MemberWithAssignments(
    val member: TeamMemberEntity,
    val assignments: List<MemberAssignmentWithProject>,
    val activityLogs: List<EmployeeActivityLogEntity> = emptyList()
) {
    val activeProjectCount: Int
        get() = assignments.count { it.assignment.status == AssignmentStatus.ACTIVE }
}

data class ProjectTeamDistributionItem(
    val projectId: String,
    val projectName: String,
    val clientName: String,
    val status: ProjectStatus,
    val activeMemberCount: Int,
    val totalAssignedCount: Int,
    val rolesSummary: List<String>
)

data class StageWithAssignee(
    val stage: ProductionStageRecordEntity,
    val assignee: TeamMemberEntity?
)

data class ContentItemWithDetails(
    val item: ContentItemEntity,
    val project: ProjectEntity,
    val stages: List<StageWithAssignee>,
    val occasion: CalendarOccasionEntity? = null,
    val campaign: CampaignEntity? = null
) {
    val activeResponsibleMembers: List<TeamMemberEntity>
        get() = stages.mapNotNull { it.assignee }.distinctBy { it.id }

    val completedStageCount: Int
        get() = stages.count {
            it.stage.status == ProductionStageStatus.COMPLETED ||
                it.stage.status == ProductionStageStatus.APPROVED
        }
}

data class CampaignWithDetails(
    val campaign: CampaignEntity,
    val occasion: CalendarOccasionEntity?,
    val projects: List<ProjectEntity>,
    val contentItems: List<ContentItemWithDetails>
)

data class TaskWithDetails(
    val task: PlannedTaskEntity,
    val project: ProjectEntity? = null,
    val assignedMember: TeamMemberEntity? = null,
    val contentItem: ContentItemEntity? = null,
    val stage: ProductionStageRecordEntity? = null,
    val isOverdue: Boolean = false,
    val overdueDays: Int = 0
) {
    val effectiveDueDateJalali: String
        get() = task.deadlineDateJalali ?: task.plannedDateJalali

    val isTerminal: Boolean
        get() = task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED
}

data class StageWaitingReviewItem(
    val stage: ProductionStageRecordEntity,
    val contentItem: ContentItemEntity,
    val project: ProjectEntity,
    val assignee: TeamMemberEntity?
)

data class ReminderWithDetails(
    val reminder: LocalReminderEntity,
    val project: ProjectEntity? = null,
    val occasion: CalendarOccasionEntity? = null,
    val member: TeamMemberEntity? = null,
    val task: PlannedTaskEntity? = null
) {
    val effectiveTriggerAtEpochMillis: Long
        get() = reminder.snoozedUntilEpochMillis ?: reminder.triggerAtEpochMillis
}

data class ProjectProgressSummary(
    val project: ProjectEntity,
    val activeMembersCount: Int,
    val totalContentCount: Int,
    val completedContentCount: Int,
    val totalTaskCount: Int,
    val completedTaskCount: Int
) {
    val overallProgressFraction: Float
        get() {
            val totalUnits = totalContentCount + totalTaskCount
            if (totalUnits <= 0) return 0f
            return (completedContentCount + completedTaskCount).toFloat() / totalUnits.toFloat()
        }
}

data class CalendarEventItem(
    val id: String,
    val kind: CalendarEventKind,
    val title: String,
    val subtitle: String,
    val jalaliDate: String,
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val jalaliDay: Int,
    val projectId: String? = null,
    val projectName: String? = null,
    val memberId: String? = null,
    val memberName: String? = null,
    val contentId: String? = null,
    val stageId: String? = null,
    val taskId: String? = null,
    val reminderId: String? = null,
    val occasionId: String? = null,
    val campaignId: String? = null,
    val contentType: String? = null,
    val stageName: String? = null,
    val contentStatus: ContentStatus? = null,
    val stageStatus: ProductionStageStatus? = null,
    val taskStatus: TaskStatus? = null,
    val taskPriority: TaskPriority? = null,
    val occasionCategory: OccasionCategory? = null,
    val occasionImportance: OccasionImportance? = null,
    val plannedDateJalali: String? = null,
    val deadlineJalali: String? = null,
    val actualDateJalali: String? = null,
    val isHoliday: Boolean = false,
    val isDelayed: Boolean = false
)

// Phase 04 Financial Domain Models
data class ActivityRateWithProject(
    val rate: ActivityRateEntity,
    val project: ProjectEntity? = null
)

data class WorkRecordWithDetails(
    val record: ApprovedWorkRecordEntity,
    val member: TeamMemberEntity? = null,
    val project: ProjectEntity? = null,
    val task: PlannedTaskEntity? = null,
    val stage: ProductionStageRecordEntity? = null,
    val contentItem: ContentItemEntity? = null,
    val allocatedPaidIrr: Long = 0L,
    val remainingPayableIrr: Long = 0L,
    val sourceReopenedAfterApproval: Boolean = false
)

data class AllocationDetailItem(
    val allocation: PaymentAllocationEntity,
    val workRecord: ApprovedWorkRecordEntity? = null
)

data class PaymentRecordWithDetails(
    val record: FinancialRecordEntity,
    val member: TeamMemberEntity? = null,
    val project: ProjectEntity? = null,
    val allocations: List<AllocationDetailItem> = emptyList(),
    val allocatedTotalIrr: Long = 0L,
    val unallocatedIrr: Long = 0L
)

data class EligibleWorkSourceItem(
    val sourceType: WorkSourceType,
    val sourceId: String,
    val title: String,
    val member: TeamMemberEntity?,
    val project: ProjectEntity?,
    val contentItem: ContentItemEntity?,
    val completedDateEpochMillis: Long,
    val completedDateJalali: String,
    val suggestedCategoryKey: String,
    val suggestedQuantity: Long,
    val plannedFeeHintIrr: Long? = null
)

data class BreakdownAmountItem(
    val key: String,
    val label: String,
    val approvedAmountIrr: Long,
    val paidAmountIrr: Long = 0L,
    val count: Int
)

data class MonthlyFinancialTrendItem(
    val yearMonthKey: String,
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val approvedWorkIrr: Long,
    val paidIrr: Long
)

data class EmployeePayrollSummary(
    val member: TeamMemberEntity,
    val periodApprovedEarningsIrr: Long,
    val periodPaidIrr: Long,
    val currentMonthEarningsIrr: Long,
    val allTimeApprovedEarningsIrr: Long,
    val allTimeAllocatedPaidIrr: Long,
    val allTimeUnallocatedPaidIrr: Long,
    val allTimeTotalPaidIrr: Long,
    val outstandingBalanceIrr: Long,
    val approvedCount: Int,
    val pendingCount: Int,
    val pendingAmountIrr: Long,
    val rejectedCount: Int,
    val rejectedAmountIrr: Long,
    val earningsByProject: List<BreakdownAmountItem>,
    val earningsByCategory: List<BreakdownAmountItem>,
    val workRecords: List<WorkRecordWithDetails>,
    val payments: List<PaymentRecordWithDetails>
)

data class ProjectFinancialSummary(
    val project: ProjectEntity,
    val totalRecordedCostIrr: Long,
    val totalPaidIrr: Long,
    val outstandingLiabilitiesIrr: Long,
    val pendingApprovalCostIrr: Long,
    val approvedWorkCount: Int,
    val costByEmployee: List<BreakdownAmountItem>,
    val costByCategory: List<BreakdownAmountItem>,
    val costByMonth: List<MonthlyFinancialTrendItem>,
    val workRecords: List<WorkRecordWithDetails>,
    val payments: List<PaymentRecordWithDetails>
)

data class FinancialDashboardOverview(
    val currentMonthApprovedIrr: Long = 0L,
    val currentMonthPaidIrr: Long = 0L,
    val allTimeApprovedIrr: Long = 0L,
    val allTimePaidIrr: Long = 0L,
    val totalOutstandingIrr: Long = 0L,
    val pendingApprovalCount: Int = 0,
    val pendingApprovalAmountIrr: Long = 0L,
    val approvedWorkCount: Int = 0,
    val paymentCount: Int = 0,
    val monthlyTrends: List<MonthlyFinancialTrendItem> = emptyList(),
    val employeePayrolls: List<EmployeePayrollSummary> = emptyList(),
    val projectFinancials: List<ProjectFinancialSummary> = emptyList()
)

data class DashboardSummary(
    val activeProjectCount: Int = 0,
    val pausedProjectCount: Int = 0,
    val completedProjectCount: Int = 0,
    val archivedProjectCount: Int = 0,
    val activeMemberCount: Int = 0,
    val inactiveMemberCount: Int = 0,
    val recentProjects: List<ProjectWithAssignments> = emptyList(),
    val recentMembers: List<TeamMemberEntity> = emptyList(),
    val teamDistribution: List<ProjectTeamDistributionItem> = emptyList(),
    val totalContentItemsCount: Int = 0,
    val activeCampaignsCount: Int = 0,
    val todayTasksCount: Int? = 0,
    val tomorrowTasksCount: Int? = 0,
    val overdueTasksCount: Int? = 0,
    val upcomingOccasionsCount: Int = 0,
    val pendingApprovalsCount: Int? = 0,
    val financialRecordsCount: Int = 0,
    val recentOccasions: List<CalendarOccasionEntity> = emptyList(),
    // Phase 03 Operational Manager Dashboard data
    val todayTasks: List<TaskWithDetails> = emptyList(),
    val tomorrowTasks: List<TaskWithDetails> = emptyList(),
    val overdueTasks: List<TaskWithDetails> = emptyList(),
    val waitingReviewTasks: List<TaskWithDetails> = emptyList(),
    val waitingReviewStages: List<StageWaitingReviewItem> = emptyList(),
    val todayChecklistCompleted: Int = 0,
    val todayChecklistTotal: Int = 0,
    val upcomingPersonalReminders: List<ReminderWithDetails> = emptyList(),
    val upcomingCampaigns: List<CampaignWithDetails> = emptyList(),
    val projectProgressList: List<ProjectProgressSummary> = emptyList(),
    // Phase 04 Financial Summary
    val pendingFinancialWorkCount: Int = 0,
    val totalOutstandingBalanceIrr: Long = 0L,
    val currentMonthApprovedCostIrr: Long = 0L,
    val currentMonthPaidIrr: Long = 0L
)
