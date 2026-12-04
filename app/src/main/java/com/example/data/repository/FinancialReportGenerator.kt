package com.example.data.repository

import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AppLanguage
import com.example.data.model.JalaliDateRangePreset
import com.example.data.model.PaymentRecordWithDetails
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkRecordWithDetails

enum class FinancialReportType {
    MONTHLY_EMPLOYEE_COMPENSATION,
    EMPLOYEE_PAYMENT_HISTORY,
    OUTSTANDING_BALANCES,
    PROJECT_COST,
    ACTIVITY_CATEGORY_COST,
    PENDING_AND_REJECTED_WORK
}

data class FinancialReportFilter(
    val preset: JalaliDateRangePreset = JalaliDateRangePreset.ALL_TIME,
    val customFromJalali: String? = null,
    val customToJalali: String? = null,
    val memberId: String? = null,
    val projectId: String? = null,
    val categoryKey: String? = null,
    val statusFilter: WorkApprovalStatus? = null
)

object FinancialReportGenerator {

    fun generate(
        reportType: FinancialReportType,
        language: AppLanguage,
        filter: FinancialReportFilter,
        workDetails: List<WorkRecordWithDetails>,
        paymentDetails: List<PaymentRecordWithDetails>,
        members: List<TeamMemberEntity>,
        projects: List<ProjectEntity>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): GeneratedFinancialReport {
        val isFa = language == AppLanguage.FA
        val (fromDate, toDate) = FinancialMath.resolveJalaliDateRange(
            filter.preset, filter.customFromJalali, filter.customToJalali, nowEpochMillis
        )

        val filteredWorks = workDetails.filter { item ->
            val rec = item.record
            val matchesMember = filter.memberId == null || rec.memberId == filter.memberId
            val matchesProject = filter.projectId == null || rec.projectId == filter.projectId
            val matchesCategory = filter.categoryKey == null || rec.categoryKey == filter.categoryKey
            val matchesStatus = filter.statusFilter == null || rec.approvalStatus == filter.statusFilter
            val matchesDate = FinancialMath.isJalaliDateInRange(rec.workDateJalali, fromDate, toDate)
            matchesMember && matchesProject && matchesCategory && matchesStatus && matchesDate
        }

        val filteredPayments = paymentDetails.filter { item ->
            val rec = item.record
            val matchesMember = filter.memberId == null || rec.memberId == filter.memberId
            val matchesProject = filter.projectId == null || rec.projectId == filter.projectId ||
                item.allocations.any { it.workRecord?.projectId == filter.projectId }
            val matchesDate = FinancialMath.isJalaliDateInRange(rec.recordDateJalali, fromDate, toDate)
            matchesMember && matchesProject && matchesDate
        }

        val stamp = JalaliDateUtil.formatJalali(nowEpochMillis, false).replace("/", "-")

        return when (reportType) {
            FinancialReportType.MONTHLY_EMPLOYEE_COMPENSATION -> {
                val headers = if (isFa) {
                    listOf("ماه جلالی", "همکار", "تعداد کار تاییدشده", "کارکرد تاییدشده (ریال)", "پرداختی دوره (ریال)", "تراز دوره (ریال)")
                } else {
                    listOf("Jalali Month", "Employee", "Approved Items", "Approved Work (IRR)", "Paid In Month (IRR)", "Net Period Delta (IRR)")
                }
                val approvedWorks = filteredWorks.filter { it.record.approvalStatus == WorkApprovalStatus.APPROVED }
                val countablePays = filteredPayments.filter { FinancialMath.isCountablePayment(it.record) }
                val memberMap = members.associateBy { it.id }

                val keys = (
                    approvedWorks.map { FinancialMath.extractYearMonthKey(it.record.workDateJalali) to it.record.memberId } +
                        countablePays.mapNotNull { pay ->
                            pay.record.memberId?.let { FinancialMath.extractYearMonthKey(pay.record.recordDateJalali) to it }
                        }
                    ).distinct()
                    .filter { it.first != "0000/00" }
                    .sortedWith(compareByDescending<Pair<String, String>> { it.first }.thenBy { memberMap[it.second]?.fullName ?: it.second })

                val rows = keys.map { (ym, memberId) ->
                    val worksInBucket = approvedWorks.filter {
                        FinancialMath.extractYearMonthKey(it.record.workDateJalali) == ym && it.record.memberId == memberId
                    }
                    val paysInBucket = countablePays.filter {
                        FinancialMath.extractYearMonthKey(it.record.recordDateJalali) == ym && it.record.memberId == memberId
                    }
                    val approvedAmt = FinancialMath.safeSum(worksInBucket.map { it.record.totalAmountIrr })
                    val paidAmt = FinancialMath.safeSum(paysInBucket.map { it.record.amountIrr })
                    val delta = FinancialMath.safeSubtract(approvedAmt, paidAmt)
                    listOf(
                        ym,
                        memberMap[memberId]?.fullName ?: memberId,
                        worksInBucket.size.toString(),
                        approvedAmt.toString(),
                        paidAmt.toString(),
                        delta.toString()
                    )
                }
                GeneratedFinancialReport(
                    suggestedFileName = "arman_monthly_compensation_$stamp.csv",
                    headers = headers,
                    rows = rows,
                    csvWithBom = FinancialMath.buildCsvWithBom(headers, rows)
                )
            }

            FinancialReportType.EMPLOYEE_PAYMENT_HISTORY -> {
                val headers = if (isFa) {
                    listOf("تاریخ", "همکار", "پروژه", "نوع", "روش پرداخت", "مبلغ (ریال)", "تخصیص‌یافته (ریال)", "تخصیص‌نیافته (ریال)", "وضعیت", "شماره مرجع", "توضیحات")
                } else {
                    listOf("Date", "Employee", "Project", "Type", "Method", "Amount (IRR)", "Allocated (IRR)", "Unallocated (IRR)", "Status", "Reference", "Description")
                }
                val rows = filteredPayments.map { item ->
                    val statusLabel = when {
                        item.record.recordType == com.example.data.model.FinancialRecordType.PAYMENT_REVERSAL ->
                            if (isFa) "برگشت پرداخت" else "Reversal Entry"
                        item.record.isReversed ->
                            if (isFa) "برگشت‌خورده" else "Reversed"
                        else ->
                            if (isFa) "فعال" else "Active"
                    }
                    listOf(
                        item.record.recordDateJalali,
                        item.member?.fullName ?: "-",
                        item.project?.name ?: "-",
                        item.record.recordType.name,
                        item.record.paymentMethod.name,
                        item.record.amountIrr.toString(),
                        item.allocatedTotalIrr.toString(),
                        item.unallocatedIrr.toString(),
                        statusLabel,
                        item.record.referenceNumber,
                        item.record.description.ifBlank { item.record.notes }
                    )
                }
                GeneratedFinancialReport(
                    suggestedFileName = "arman_payment_history_$stamp.csv",
                    headers = headers,
                    rows = rows,
                    csvWithBom = FinancialMath.buildCsvWithBom(headers, rows)
                )
            }

            FinancialReportType.OUTSTANDING_BALANCES -> {
                val headers = if (isFa) {
                    listOf("همکار", "وضعیت", "کل کار تاییدشده (ریال)", "پرداختی تخصیص‌یافته (ریال)", "پرداختی تخصیص‌نیافته (ریال)", "جمع پرداختی (ریال)", "مانده تسویه‌نشده (ریال)")
                } else {
                    listOf("Employee", "Status", "Total Approved (IRR)", "Allocated Paid (IRR)", "Unallocated Paid (IRR)", "Total Paid (IRR)", "Outstanding Balance (IRR)")
                }
                val targetMembers = members.filter { filter.memberId == null || it.id == filter.memberId }
                val summaries = targetMembers.map { member ->
                    FinancialLedgerRepository.computeEmployeePayroll(
                        member = member,
                        allWorkDetails = workDetails,
                        allPaymentDetails = paymentDetails,
                        preset = filter.preset,
                        customFromJalali = filter.customFromJalali,
                        customToJalali = filter.customToJalali,
                        nowEpochMillis = nowEpochMillis
                    )
                }.sortedByDescending { it.outstandingBalanceIrr }

                val rows = summaries.map { s ->
                    listOf(
                        s.member.fullName,
                        s.member.status.name,
                        s.allTimeApprovedEarningsIrr.toString(),
                        s.allTimeAllocatedPaidIrr.toString(),
                        s.allTimeUnallocatedPaidIrr.toString(),
                        s.allTimeTotalPaidIrr.toString(),
                        s.outstandingBalanceIrr.toString()
                    )
                }
                GeneratedFinancialReport(
                    suggestedFileName = "arman_outstanding_balances_$stamp.csv",
                    headers = headers,
                    rows = rows,
                    csvWithBom = FinancialMath.buildCsvWithBom(headers, rows)
                )
            }

            FinancialReportType.PROJECT_COST -> {
                val headers = if (isFa) {
                    listOf("پروژه", "کارفرما", "وضعیت", "تعداد کار تاییدشده", "هزینه ثبت‌شده محلی (ریال)", "پرداخت‌شده (ریال)", "بدهی باقیمانده (ریال)", "در انتظار تایید (ریال)")
                } else {
                    listOf("Project", "Client", "Status", "Approved Items", "Local Recorded Cost (IRR)", "Total Paid (IRR)", "Outstanding Liability (IRR)", "Pending Cost (IRR)")
                }
                val targetProjects = projects.filter { filter.projectId == null || it.id == filter.projectId }
                val summaries = targetProjects.map { project ->
                    FinancialLedgerRepository.computeProjectFinancials(
                        project = project,
                        allWorkDetails = workDetails,
                        allPaymentDetails = paymentDetails,
                        preset = filter.preset,
                        customFromJalali = filter.customFromJalali,
                        customToJalali = filter.customToJalali,
                        nowEpochMillis = nowEpochMillis
                    )
                }.sortedByDescending { it.totalRecordedCostIrr }

                val rows = summaries.map { p ->
                    listOf(
                        p.project.name,
                        p.project.clientName,
                        p.project.status.name,
                        p.approvedWorkCount.toString(),
                        p.totalRecordedCostIrr.toString(),
                        p.totalPaidIrr.toString(),
                        p.outstandingLiabilitiesIrr.toString(),
                        p.pendingApprovalCostIrr.toString()
                    )
                }
                GeneratedFinancialReport(
                    suggestedFileName = "arman_project_costs_$stamp.csv",
                    headers = headers,
                    rows = rows,
                    csvWithBom = FinancialMath.buildCsvWithBom(headers, rows)
                )
            }

            FinancialReportType.ACTIVITY_CATEGORY_COST -> {
                val headers = if (isFa) {
                    listOf("کلید دسته‌بندی", "عنوان دسته", "تعداد ردیف", "مجموع تعداد واحد", "مبلغ تاییدشده (ریال)", "تخصیص پرداخت‌شده (ریال)", "مانده تخصیص‌نیافته (ریال)")
                } else {
                    listOf("Category Key", "Category Label", "Work Items", "Total Quantity", "Approved Amount (IRR)", "Allocated Paid (IRR)", "Remaining Payable (IRR)")
                }
                val approved = filteredWorks.filter { it.record.approvalStatus == WorkApprovalStatus.APPROVED }
                val grouped = approved.groupBy { it.record.categoryKey }
                    .entries
                    .sortedByDescending { entry -> FinancialMath.safeSum(entry.value.map { it.record.totalAmountIrr }) }

                val rows = grouped.map { (catKey, list) ->
                    val label = list.firstOrNull()?.record?.categoryLabel ?: catKey
                    val qtySum = FinancialMath.safeSum(list.map { it.record.quantity })
                    val approvedAmt = FinancialMath.safeSum(list.map { it.record.totalAmountIrr })
                    val paidAmt = FinancialMath.safeSum(list.map { it.allocatedPaidIrr })
                    val remainingAmt = FinancialMath.safeSum(list.map { it.remainingPayableIrr })
                    listOf(
                        catKey,
                        label,
                        list.size.toString(),
                        qtySum.toString(),
                        approvedAmt.toString(),
                        paidAmt.toString(),
                        remainingAmt.toString()
                    )
                }
                GeneratedFinancialReport(
                    suggestedFileName = "arman_category_costs_$stamp.csv",
                    headers = headers,
                    rows = rows,
                    csvWithBom = FinancialMath.buildCsvWithBom(headers, rows)
                )
            }

            FinancialReportType.PENDING_AND_REJECTED_WORK -> {
                val headers = if (isFa) {
                    listOf("تاریخ", "فعالیت", "همکار", "پروژه", "وضعیت", "تعداد", "نرخ واحد (ریال)", "مبلغ کل (ریال)", "دلیل رد / یادداشت")
                } else {
                    listOf("Date", "Activity", "Employee", "Project", "Status", "Quantity", "Unit Rate (IRR)", "Total (IRR)", "Rejection Reason / Notes")
                }
                val matching = filteredWorks.filter {
                    it.record.approvalStatus == WorkApprovalStatus.DRAFT ||
                        it.record.approvalStatus == WorkApprovalStatus.PENDING_APPROVAL ||
                        it.record.approvalStatus == WorkApprovalStatus.REJECTED
                }
                val rows = matching.map { item ->
                    val r = item.record
                    listOf(
                        r.workDateJalali,
                        r.activityName,
                        item.member?.fullName ?: "-",
                        item.project?.name ?: "-",
                        r.approvalStatus.name,
                        "${r.quantity} ${r.unitName}",
                        r.unitRateIrr.toString(),
                        r.totalAmountIrr.toString(),
                        r.rejectionReason.ifBlank { r.notes }
                    )
                }
                GeneratedFinancialReport(
                    suggestedFileName = "arman_pending_rejected_work_$stamp.csv",
                    headers = headers,
                    rows = rows,
                    csvWithBom = FinancialMath.buildCsvWithBom(headers, rows)
                )
            }
        }
    }
}
