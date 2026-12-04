package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.util.JalaliDateUtil
import com.example.data.local.ArmanDatabase
import com.example.data.local.dao.FinancialDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.dao.TeamMemberDao
import com.example.data.local.entity.ApprovedWorkRecordEntity
import com.example.data.local.entity.FinancialAuditLogEntity
import com.example.data.local.entity.FinancialRecordEntity
import com.example.data.local.entity.PaymentAllocationEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AllocationDetailItem
import com.example.data.model.BreakdownAmountItem
import com.example.data.model.EmployeePayrollSummary
import com.example.data.model.FinancialAuditAction
import com.example.data.model.FinancialDashboardOverview
import com.example.data.model.FinancialRecordType
import com.example.data.model.JalaliDateRangePreset
import com.example.data.model.MonthlyFinancialTrendItem
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecordWithDetails
import com.example.data.model.ProjectFinancialSummary
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkRecordWithDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

data class GeneratedFinancialReport(
    val suggestedFileName: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val csvWithBom: String
)

class FinancialLedgerRepository(
    private val database: ArmanDatabase,
    private val financialDao: FinancialDao,
    private val teamMemberDao: TeamMemberDao,
    private val projectDao: ProjectDao,
    private val workRepository: FinancialRateAndWorkRepository
) {
    fun observeAllAuditLogs(): Flow<List<FinancialAuditLogEntity>> =
        financialDao.observeAllAuditLogs()

    fun observeAllPaymentsWithDetails(): Flow<List<PaymentRecordWithDetails>> {
        return combine(
            financialDao.observeAllFinancialRecords(),
            financialDao.observeAllAllocations(),
            financialDao.observeAllWorkRecords(),
            teamMemberDao.observeAllMembers(),
            projectDao.observeAllProjects()
        ) { payments, allocations, works, members, projects ->
            mapPaymentsWithDetails(payments, allocations, works, members, projects)
        }
    }

    fun observeDashboardOverview(
        preset: JalaliDateRangePreset = JalaliDateRangePreset.ALL_TIME,
        customFromJalali: String? = null,
        customToJalali: String? = null
    ): Flow<FinancialDashboardOverview> {
        return combine(
            workRepository.observeAllWorkRecordsWithDetails(),
            observeAllPaymentsWithDetails(),
            teamMemberDao.observeAllMembers(),
            projectDao.observeAllProjects()
        ) { workDetails, paymentDetails, members, projects ->
            computeOverview(
                workDetails = workDetails,
                paymentDetails = paymentDetails,
                members = members,
                projects = projects,
                preset = preset,
                customFromJalali = customFromJalali,
                customToJalali = customToJalali
            )
        }
    }

    fun observeEmployeePayroll(
        memberId: String,
        preset: JalaliDateRangePreset = JalaliDateRangePreset.ALL_TIME,
        customFromJalali: String? = null,
        customToJalali: String? = null
    ): Flow<EmployeePayrollSummary?> {
        return combine(
            teamMemberDao.observeMemberById(memberId),
            workRepository.observeAllWorkRecordsWithDetails(),
            observeAllPaymentsWithDetails()
        ) { member, workDetails, paymentDetails ->
            member ?: return@combine null
            computeEmployeePayroll(
                member = member,
                allWorkDetails = workDetails,
                allPaymentDetails = paymentDetails,
                preset = preset,
                customFromJalali = customFromJalali,
                customToJalali = customToJalali
            )
        }
    }

    fun observeProjectFinancials(
        projectId: String,
        preset: JalaliDateRangePreset = JalaliDateRangePreset.ALL_TIME,
        customFromJalali: String? = null,
        customToJalali: String? = null
    ): Flow<ProjectFinancialSummary?> {
        return combine(
            projectDao.observeProjectById(projectId),
            workRepository.observeAllWorkRecordsWithDetails(),
            observeAllPaymentsWithDetails()
        ) { project, workDetails, paymentDetails ->
            project ?: return@combine null
            computeProjectFinancials(
                project = project,
                allWorkDetails = workDetails,
                allPaymentDetails = paymentDetails,
                preset = preset,
                customFromJalali = customFromJalali,
                customToJalali = customToJalali
            )
        }
    }

    suspend fun recordPayment(
        memberId: String,
        projectId: String?,
        amountIrr: Long,
        method: PaymentMethod,
        recordDateEpochMillis: Long,
        description: String,
        referenceNumber: String,
        notes: String,
        allocations: List<Pair<String, Long>> = emptyList(),
        allowOverpayment: Boolean = false
    ): FinancialRecordEntity {
        require(memberId.isNotBlank()) { "Team member is required" }
        require(amountIrr > 0L) { "Payment amount must be greater than zero" }

        val cleanAllocations = allocations.filter { it.second > 0L }
        val duplicateTargets = cleanAllocations.groupBy { it.first }.any { it.value.size > 1 }
        require(!duplicateTargets) { "Duplicate work record allocation targets are not allowed" }

        val allocatedSum = FinancialMath.safeSum(cleanAllocations.map { it.second })
        require(allocatedSum <= amountIrr) {
            "Total allocated amount ($allocatedSum) cannot exceed payment amount ($amountIrr)"
        }

        val now = System.currentTimeMillis()
        val recordJalali = JalaliDateUtil.formatJalali(recordDateEpochMillis, false)
        val todayJalali = JalaliDateUtil.formatJalali(now, false)

        return database.withTransaction {
            val member = teamMemberDao.getMemberById(memberId)
                ?: throw IllegalArgumentException("Team member not found")
            if (!projectId.isNullOrBlank()) {
                projectDao.getProjectById(projectId)
                    ?: throw IllegalArgumentException("Project not found")
            }

            val allWorks = financialDao.getAllWorkRecordsOnce()
            val workMap = allWorks.associateBy { it.id }
            val allPayments = financialDao.getAllFinancialRecordsOnce()
            val paymentMap = allPayments.associateBy { it.id }
            val allExistingAllocations = financialDao.getAllAllocationsOnce()

            // Validate every work-record allocation and enforce remaining-payable cap
            for ((workId, allocAmount) in cleanAllocations) {
                val targetWork = workMap[workId]
                    ?: throw IllegalArgumentException("Target work record not found: $workId")
                require(targetWork.memberId == member.id) {
                    "Work record ${targetWork.activityName} does not belong to selected employee"
                }
                require(targetWork.approvalStatus == WorkApprovalStatus.APPROVED) {
                    "Only approved work records can receive payment allocations"
                }
                val remaining = FinancialMath.remainingPayableForWork(targetWork, allExistingAllocations, paymentMap)
                require(allocAmount <= remaining) {
                    "Allocation ($allocAmount IRR) exceeds remaining payable ($remaining IRR) for ${targetWork.activityName}"
                }
            }

            val memberApprovedTotal = FinancialMath.safeSum(
                allWorks.filter { it.memberId == member.id && it.approvalStatus == WorkApprovalStatus.APPROVED }
                    .map { it.totalAmountIrr }
            )
            val memberPaidTotal = FinancialMath.safeSum(
                allPayments.filter { it.memberId == member.id && FinancialMath.isCountablePayment(it) }
                    .map { it.amountIrr }
            )
            val outstandingBefore = FinancialMath.safeSubtract(memberApprovedTotal, memberPaidTotal)
            if (amountIrr > outstandingBefore && !allowOverpayment) {
                throw IllegalStateException("OVERPAYMENT_CONFIRMATION_REQUIRED:$outstandingBefore")
            }

            val isPartial = amountIrr < outstandingBefore || (
                cleanAllocations.isNotEmpty() && cleanAllocations.any { (workId, allocAmount) ->
                    val target = workMap[workId]!!
                    allocAmount < FinancialMath.remainingPayableForWork(target, allExistingAllocations, paymentMap)
                }
                )

            val resolvedProjectId = projectId?.takeIf { it.isNotBlank() }
                ?: cleanAllocations.mapNotNull { workMap[it.first]?.projectId }.distinct().singleOrNull()

            val recordType = if (isPartial) {
                FinancialRecordType.PARTIAL_PAYMENT
            } else {
                FinancialRecordType.EMPLOYEE_PAYMENT
            }

            val paymentEntity = FinancialRecordEntity(
                id = UUID.randomUUID().toString(),
                projectId = resolvedProjectId,
                memberId = member.id,
                approvedWorkRecordId = cleanAllocations.singleOrNull()?.first,
                recordType = recordType,
                paymentMethod = method,
                amountIrr = amountIrr,
                recordDateEpochMillis = recordDateEpochMillis,
                recordDateJalali = recordJalali,
                description = description.trim(),
                referenceNumber = referenceNumber.trim(),
                relatedFinancialRecordId = null,
                isReversed = false,
                reversedAtEpochMillis = null,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now,
                notes = notes.trim()
            )
            financialDao.upsertFinancialRecord(paymentEntity)

            if (cleanAllocations.isNotEmpty()) {
                val allocationEntities = cleanAllocations.map { (workId, allocAmount) ->
                    PaymentAllocationEntity(
                        id = UUID.randomUUID().toString(),
                        financialRecordId = paymentEntity.id,
                        approvedWorkRecordId = workId,
                        allocatedAmountIrr = allocAmount,
                        isReversed = false,
                        createdAtEpochMillis = now
                    )
                }
                financialDao.upsertAllAllocations(allocationEntities)
            }

            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = FinancialAuditAction.PAYMENT_RECORDED,
                    targetType = "FINANCIAL_RECORD",
                    targetId = paymentEntity.id,
                    memberId = member.id,
                    projectId = resolvedProjectId,
                    amountIrr = amountIrr,
                    summary = "${member.fullName}: $amountIrr IRR (${method.name}, allocated=$allocatedSum IRR)",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = todayJalali
                )
            )
            paymentEntity
        }
    }

    suspend fun reversePayment(
        financialRecordId: String,
        reason: String
    ): FinancialRecordEntity {
        val cleanReason = reason.trim()
        require(cleanReason.isNotBlank()) { "Reversal reason is required" }
        val now = System.currentTimeMillis()
        val todayJalali = JalaliDateUtil.formatJalali(now, false)

        return database.withTransaction {
            val original = financialDao.getFinancialRecordById(financialRecordId)
                ?: throw IllegalArgumentException("Payment record not found")
            require(FinancialMath.isCountablePayment(original)) {
                "Only active non-reversed payment records can be reversed"
            }

            financialDao.upsertFinancialRecord(
                original.copy(
                    isReversed = true,
                    reversedAtEpochMillis = now,
                    updatedAtEpochMillis = now
                )
            )
            financialDao.markAllocationsReversedForPayment(original.id)

            val reversalRecord = FinancialRecordEntity(
                id = UUID.randomUUID().toString(),
                projectId = original.projectId,
                memberId = original.memberId,
                approvedWorkRecordId = original.approvedWorkRecordId,
                recordType = FinancialRecordType.PAYMENT_REVERSAL,
                paymentMethod = original.paymentMethod,
                amountIrr = original.amountIrr,
                recordDateEpochMillis = now,
                recordDateJalali = todayJalali,
                description = "Reversal of payment ${original.id.take(8)}: $cleanReason",
                referenceNumber = original.referenceNumber,
                relatedFinancialRecordId = original.id,
                isReversed = false,
                reversedAtEpochMillis = null,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now,
                notes = cleanReason
            )
            financialDao.upsertFinancialRecord(reversalRecord)

            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = FinancialAuditAction.PAYMENT_REVERSED,
                    targetType = "FINANCIAL_RECORD",
                    targetId = original.id,
                    memberId = original.memberId,
                    projectId = original.projectId,
                    amountIrr = original.amountIrr,
                    summary = "Reversed payment ${original.amountIrr} IRR: $cleanReason",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = todayJalali
                )
            )
            reversalRecord
        }
    }

    companion object {
        fun mapPaymentsWithDetails(
            payments: List<FinancialRecordEntity>,
            allocations: List<PaymentAllocationEntity>,
            works: List<ApprovedWorkRecordEntity>,
            members: List<TeamMemberEntity>,
            projects: List<ProjectEntity>
        ): List<PaymentRecordWithDetails> {
            val memberMap = members.associateBy { it.id }
            val projectMap = projects.associateBy { it.id }
            val workMap = works.associateBy { it.id }
            val allocsByPayment = allocations.groupBy { it.financialRecordId }

            return payments.map { record ->
                val rawAllocs = allocsByPayment[record.id].orEmpty()
                val detailItems = rawAllocs.map { alloc ->
                    AllocationDetailItem(
                        allocation = alloc,
                        workRecord = workMap[alloc.approvedWorkRecordId]
                    )
                }
                val allocated = if (FinancialMath.isCountablePayment(record)) {
                    FinancialMath.safeSum(rawAllocs.filter { !it.isReversed }.map { it.allocatedAmountIrr })
                } else {
                    0L
                }
                val unallocated = if (FinancialMath.isCountablePayment(record)) {
                    (record.amountIrr - allocated).coerceAtLeast(0L)
                } else {
                    0L
                }

                PaymentRecordWithDetails(
                    record = record,
                    member = record.memberId?.let(memberMap::get),
                    project = record.projectId?.let(projectMap::get),
                    allocations = detailItems,
                    allocatedTotalIrr = allocated,
                    unallocatedIrr = unallocated
                )
            }
        }

        fun computeEmployeePayroll(
            member: TeamMemberEntity,
            allWorkDetails: List<WorkRecordWithDetails>,
            allPaymentDetails: List<PaymentRecordWithDetails>,
            preset: JalaliDateRangePreset,
            customFromJalali: String? = null,
            customToJalali: String? = null,
            nowEpochMillis: Long = System.currentTimeMillis()
        ): EmployeePayrollSummary {
            val (fromDate, toDate) = FinancialMath.resolveJalaliDateRange(
                preset, customFromJalali, customToJalali, nowEpochMillis
            )
            val (monthStart, monthEnd) = FinancialMath.resolveJalaliDateRange(
                JalaliDateRangePreset.THIS_MONTH, null, null, nowEpochMillis
            )

            val memberWorks = allWorkDetails.filter { it.record.memberId == member.id }
            val memberPayments = allPaymentDetails.filter { it.record.memberId == member.id }

            val allApprovedWorks = memberWorks.filter { it.record.approvalStatus == WorkApprovalStatus.APPROVED }
            val periodApprovedWorks = allApprovedWorks.filter {
                FinancialMath.isJalaliDateInRange(it.record.workDateJalali, fromDate, toDate)
            }
            val currentMonthWorks = allApprovedWorks.filter {
                FinancialMath.isJalaliDateInRange(it.record.workDateJalali, monthStart, monthEnd)
            }

            val countablePayments = memberPayments.filter { FinancialMath.isCountablePayment(it.record) }
            val periodPayments = countablePayments.filter {
                FinancialMath.isJalaliDateInRange(it.record.recordDateJalali, fromDate, toDate)
            }

            val allTimeApproved = FinancialMath.safeSum(allApprovedWorks.map { it.record.totalAmountIrr })
            val allTimeAllocated = FinancialMath.safeSum(countablePayments.map { it.allocatedTotalIrr })
            val allTimeTotalPaid = FinancialMath.safeSum(countablePayments.map { it.record.amountIrr })
            val allTimeUnallocated = FinancialMath.safeSubtract(allTimeTotalPaid, allTimeAllocated).coerceAtLeast(0L)
            val outstanding = FinancialMath.safeSubtract(allTimeApproved, allTimeTotalPaid)

            val pendingWorks = memberWorks.filter {
                it.record.approvalStatus == WorkApprovalStatus.DRAFT ||
                    it.record.approvalStatus == WorkApprovalStatus.PENDING_APPROVAL
            }
            val rejectedWorks = memberWorks.filter { it.record.approvalStatus == WorkApprovalStatus.REJECTED }

            val byProject = periodApprovedWorks
                .groupBy { it.record.projectId ?: "_NONE_" }
                .map { (projId, list) ->
                    BreakdownAmountItem(
                        key = projId,
                        label = list.firstNotNullOfOrNull { it.project?.name } ?: "No Project",
                        approvedAmountIrr = FinancialMath.safeSum(list.map { it.record.totalAmountIrr }),
                        paidAmountIrr = FinancialMath.safeSum(list.map { it.allocatedPaidIrr }),
                        count = list.size
                    )
                }
                .sortedByDescending { it.approvedAmountIrr }

            val byCategory = periodApprovedWorks
                .groupBy { it.record.categoryKey }
                .map { (catKey, list) ->
                    BreakdownAmountItem(
                        key = catKey,
                        label = list.firstOrNull()?.record?.categoryLabel ?: catKey,
                        approvedAmountIrr = FinancialMath.safeSum(list.map { it.record.totalAmountIrr }),
                        paidAmountIrr = FinancialMath.safeSum(list.map { it.allocatedPaidIrr }),
                        count = list.size
                    )
                }
                .sortedByDescending { it.approvedAmountIrr }

            return EmployeePayrollSummary(
                member = member,
                periodApprovedEarningsIrr = FinancialMath.safeSum(periodApprovedWorks.map { it.record.totalAmountIrr }),
                periodPaidIrr = FinancialMath.safeSum(periodPayments.map { it.record.amountIrr }),
                currentMonthEarningsIrr = FinancialMath.safeSum(currentMonthWorks.map { it.record.totalAmountIrr }),
                allTimeApprovedEarningsIrr = allTimeApproved,
                allTimeAllocatedPaidIrr = allTimeAllocated,
                allTimeUnallocatedPaidIrr = allTimeUnallocated,
                allTimeTotalPaidIrr = allTimeTotalPaid,
                outstandingBalanceIrr = outstanding,
                approvedCount = allApprovedWorks.size,
                pendingCount = pendingWorks.size,
                pendingAmountIrr = FinancialMath.safeSum(pendingWorks.map { it.record.totalAmountIrr }),
                rejectedCount = rejectedWorks.size,
                rejectedAmountIrr = FinancialMath.safeSum(rejectedWorks.map { it.record.totalAmountIrr }),
                earningsByProject = byProject,
                earningsByCategory = byCategory,
                workRecords = memberWorks,
                payments = memberPayments
            )
        }

        fun computeProjectFinancials(
            project: ProjectEntity,
            allWorkDetails: List<WorkRecordWithDetails>,
            allPaymentDetails: List<PaymentRecordWithDetails>,
            preset: JalaliDateRangePreset = JalaliDateRangePreset.ALL_TIME,
            customFromJalali: String? = null,
            customToJalali: String? = null,
            nowEpochMillis: Long = System.currentTimeMillis()
        ): ProjectFinancialSummary {
            val (fromDate, toDate) = FinancialMath.resolveJalaliDateRange(
                preset, customFromJalali, customToJalali, nowEpochMillis
            )

            val projectWorks = allWorkDetails.filter { it.record.projectId == project.id }
            val filteredApprovedWorks = projectWorks.filter {
                it.record.approvalStatus == WorkApprovalStatus.APPROVED &&
                    FinancialMath.isJalaliDateInRange(it.record.workDateJalali, fromDate, toDate)
            }
            val pendingWorks = projectWorks.filter {
                it.record.approvalStatus == WorkApprovalStatus.DRAFT ||
                    it.record.approvalStatus == WorkApprovalStatus.PENDING_APPROVAL
            }

            // Payments touching this project (either tagged to project OR allocated to a work record of this project)
            val relevantPayments = allPaymentDetails.filter { pay ->
                val matchesProjectTag = pay.record.projectId == project.id
                val matchesAllocation = pay.allocations.any { it.workRecord?.projectId == project.id }
                (matchesProjectTag || matchesAllocation) &&
                    FinancialMath.isJalaliDateInRange(pay.record.recordDateJalali, fromDate, toDate)
            }

            val allocatedPaidForProject = FinancialMath.safeSum(
                relevantPayments
                    .filter { FinancialMath.isCountablePayment(it.record) }
                    .flatMap { pay ->
                        pay.allocations.filter { !it.allocation.isReversed && it.workRecord?.projectId == project.id }
                            .map { it.allocation.allocatedAmountIrr }
                    }
            )
            val unallocatedPaidTaggedToProject = FinancialMath.safeSum(
                relevantPayments
                    .filter { FinancialMath.isCountablePayment(it.record) && it.record.projectId == project.id }
                    .map { it.unallocatedIrr }
            )
            val totalRecordedCost = FinancialMath.safeSum(filteredApprovedWorks.map { it.record.totalAmountIrr })
            val totalPaid = FinancialMath.safeAdd(allocatedPaidForProject, unallocatedPaidTaggedToProject)
            val outstandingLiabilities = FinancialMath.safeSubtract(totalRecordedCost, totalPaid)

            val byEmployee = filteredApprovedWorks
                .groupBy { it.record.memberId }
                .map { (memberId, list) ->
                    BreakdownAmountItem(
                        key = memberId,
                        label = list.firstNotNullOfOrNull { it.member?.fullName } ?: memberId,
                        approvedAmountIrr = FinancialMath.safeSum(list.map { it.record.totalAmountIrr }),
                        paidAmountIrr = FinancialMath.safeSum(list.map { it.allocatedPaidIrr }),
                        count = list.size
                    )
                }
                .sortedByDescending { it.approvedAmountIrr }

            val byCategory = filteredApprovedWorks
                .groupBy { it.record.categoryKey }
                .map { (catKey, list) ->
                    BreakdownAmountItem(
                        key = catKey,
                        label = list.firstOrNull()?.record?.categoryLabel ?: catKey,
                        approvedAmountIrr = FinancialMath.safeSum(list.map { it.record.totalAmountIrr }),
                        paidAmountIrr = FinancialMath.safeSum(list.map { it.allocatedPaidIrr }),
                        count = list.size
                    )
                }
                .sortedByDescending { it.approvedAmountIrr }

            val byMonth = computeMonthlyTrends(filteredApprovedWorks, relevantPayments)

            return ProjectFinancialSummary(
                project = project,
                totalRecordedCostIrr = totalRecordedCost,
                totalPaidIrr = totalPaid,
                outstandingLiabilitiesIrr = outstandingLiabilities,
                pendingApprovalCostIrr = FinancialMath.safeSum(pendingWorks.map { it.record.totalAmountIrr }),
                approvedWorkCount = filteredApprovedWorks.size,
                costByEmployee = byEmployee,
                costByCategory = byCategory,
                costByMonth = byMonth,
                workRecords = projectWorks,
                payments = relevantPayments
            )
        }

        fun computeMonthlyTrends(
            approvedWorks: List<WorkRecordWithDetails>,
            payments: List<PaymentRecordWithDetails>
        ): List<MonthlyFinancialTrendItem> {
            val workByMonth = approvedWorks
                .filter { it.record.approvalStatus == WorkApprovalStatus.APPROVED }
                .groupBy { FinancialMath.extractYearMonthKey(it.record.workDateJalali) }
            val payByMonth = payments
                .filter { FinancialMath.isCountablePayment(it.record) }
                .groupBy { FinancialMath.extractYearMonthKey(it.record.recordDateJalali) }

            val allKeys = (workByMonth.keys + payByMonth.keys)
                .filter { it != "0000/00" }
                .sorted()

            return allKeys.map { ym ->
                val parts = ym.split("/")
                val jy = parts.getOrNull(0)?.toIntOrNull() ?: 1400
                val jm = parts.getOrNull(1)?.toIntOrNull() ?: 1
                MonthlyFinancialTrendItem(
                    yearMonthKey = ym,
                    jalaliYear = jy,
                    jalaliMonth = jm,
                    approvedWorkIrr = FinancialMath.safeSum(workByMonth[ym].orEmpty().map { it.record.totalAmountIrr }),
                    paidIrr = FinancialMath.safeSum(payByMonth[ym].orEmpty().map { it.record.amountIrr })
                )
            }
        }

        fun computeOverview(
            workDetails: List<WorkRecordWithDetails>,
            paymentDetails: List<PaymentRecordWithDetails>,
            members: List<TeamMemberEntity>,
            projects: List<ProjectEntity>,
            preset: JalaliDateRangePreset = JalaliDateRangePreset.ALL_TIME,
            customFromJalali: String? = null,
            customToJalali: String? = null,
            nowEpochMillis: Long = System.currentTimeMillis()
        ): FinancialDashboardOverview {
            val (monthStart, monthEnd) = FinancialMath.resolveJalaliDateRange(
                JalaliDateRangePreset.THIS_MONTH, null, null, nowEpochMillis
            )

            val allApproved = workDetails.filter { it.record.approvalStatus == WorkApprovalStatus.APPROVED }
            val pendingWorks = workDetails.filter {
                it.record.approvalStatus == WorkApprovalStatus.DRAFT ||
                    it.record.approvalStatus == WorkApprovalStatus.PENDING_APPROVAL
            }
            val countablePayments = paymentDetails.filter { FinancialMath.isCountablePayment(it.record) }

            val currentMonthApproved = FinancialMath.safeSum(
                allApproved.filter { FinancialMath.isJalaliDateInRange(it.record.workDateJalali, monthStart, monthEnd) }
                    .map { it.record.totalAmountIrr }
            )
            val currentMonthPaid = FinancialMath.safeSum(
                countablePayments.filter { FinancialMath.isJalaliDateInRange(it.record.recordDateJalali, monthStart, monthEnd) }
                    .map { it.record.amountIrr }
            )
            val allTimeApproved = FinancialMath.safeSum(allApproved.map { it.record.totalAmountIrr })
            val allTimePaid = FinancialMath.safeSum(countablePayments.map { it.record.amountIrr })
            val totalOutstanding = FinancialMath.safeSubtract(allTimeApproved, allTimePaid)

            val employeePayrolls = members.map { member ->
                computeEmployeePayroll(
                    member = member,
                    allWorkDetails = workDetails,
                    allPaymentDetails = paymentDetails,
                    preset = preset,
                    customFromJalali = customFromJalali,
                    customToJalali = customToJalali,
                    nowEpochMillis = nowEpochMillis
                )
            }.sortedByDescending { it.outstandingBalanceIrr }

            val projectFinancials = projects.map { project ->
                computeProjectFinancials(
                    project = project,
                    allWorkDetails = workDetails,
                    allPaymentDetails = paymentDetails,
                    preset = preset,
                    customFromJalali = customFromJalali,
                    customToJalali = customToJalali,
                    nowEpochMillis = nowEpochMillis
                )
            }.sortedByDescending { it.totalRecordedCostIrr }

            return FinancialDashboardOverview(
                currentMonthApprovedIrr = currentMonthApproved,
                currentMonthPaidIrr = currentMonthPaid,
                allTimeApprovedIrr = allTimeApproved,
                allTimePaidIrr = allTimePaid,
                totalOutstandingIrr = totalOutstanding,
                pendingApprovalCount = pendingWorks.size,
                pendingApprovalAmountIrr = FinancialMath.safeSum(pendingWorks.map { it.record.totalAmountIrr }),
                approvedWorkCount = allApproved.size,
                paymentCount = countablePayments.size,
                monthlyTrends = computeMonthlyTrends(allApproved, countablePayments),
                employeePayrolls = employeePayrolls,
                projectFinancials = projectFinancials
            )
        }
    }
}
