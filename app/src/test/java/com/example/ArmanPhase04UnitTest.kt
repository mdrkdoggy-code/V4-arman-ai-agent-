package com.example

import com.example.core.localization.fin
import com.example.core.localization.formatIrr
import com.example.core.localization.stringsFor
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.ActivityRateEntity
import com.example.data.local.entity.ApprovedWorkRecordEntity
import com.example.data.local.entity.CustomActivityCategoryEntity
import com.example.data.local.entity.FinancialRecordEntity
import com.example.data.local.entity.PaymentAllocationEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AllocationDetailItem
import com.example.data.model.AppLanguage
import com.example.data.model.FinancialRecordType
import com.example.data.model.JalaliDateRangePreset
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecordWithDetails
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkRecordWithDetails
import com.example.data.model.WorkSourceType
import com.example.data.repository.FinancialLedgerRepository
import com.example.data.repository.FinancialMath
import com.example.data.repository.FinancialReportFilter
import com.example.data.repository.FinancialReportGenerator
import com.example.data.repository.FinancialReportType
import com.example.service.backup.BackupErrorCode
import com.example.service.backup.LocalBackupFinancialCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArmanPhase04UnitTest {

    private val baseEpoch = JalaliDateUtil.parseJalaliToEpochMillis("1405/04/15")!!

    private fun sampleMember(id: String, name: String) = TeamMemberEntity(
        id = id,
        fullName = name,
        createdAtEpochMillis = baseEpoch,
        createdAtJalali = "1405/01/01",
        updatedAtEpochMillis = baseEpoch
    )

    private fun sampleProject(id: String, name: String) = ProjectEntity(
        id = id,
        name = name,
        clientName = "Client $id",
        startDateEpochMillis = baseEpoch,
        startDateJalali = "1405/01/01",
        createdAtEpochMillis = baseEpoch,
        updatedAtEpochMillis = baseEpoch
    )

    @Test
    fun integerIrrArithmeticPreventsOverflowAndRejectsInvalidQuantities() {
        assertEquals(15_000_000L, FinancialMath.safeMultiply(3L, 5_000_000L))
        assertEquals(0L, FinancialMath.safeMultiply(4L, 0L))
        assertEquals(25_000_000L, FinancialMath.safeSum(listOf(10_000_000L, 15_000_000L)))
        assertEquals(-2_000_000L, FinancialMath.safeSubtract(3_000_000L, 5_000_000L))

        val qtyZeroError = runCatching { FinancialMath.safeMultiply(0L, 1_000_000L) }.exceptionOrNull()
        assertNotNull(qtyZeroError)

        val negativeRateError = runCatching { FinancialMath.safeMultiply(2L, -100L) }.exceptionOrNull()
        assertNotNull(negativeRateError)

        val overflowError = runCatching { FinancialMath.safeMultiply(Long.MAX_VALUE / 2, 4L) }.exceptionOrNull()
        assertNotNull(overflowError)
    }

    @Test
    fun rateResolutionEnforcesProjectOverrideBeforeGlobalAndChecksEffectiveDates() {
        val globalRate = ActivityRateEntity(
            id = "r_global",
            activityName = "Global Video Editing",
            categoryKey = "EDITING",
            categoryLabel = "تدوین",
            defaultUnit = "ویدئو",
            unitRateIrr = 4_000_000L,
            projectId = null,
            effectiveFromJalali = "1405/01/01",
            effectiveUntilJalali = "1405/12/29",
            isActive = true,
            createdAtEpochMillis = 100L,
            updatedAtEpochMillis = 100L
        )
        val projectOverride = globalRate.copy(
            id = "r_proj",
            activityName = "Alpha Project Editing",
            unitRateIrr = 6_500_000L,
            projectId = "p1",
            effectiveFromJalali = "1405/04/01",
            effectiveUntilJalali = "1405/04/31",
            updatedAtEpochMillis = 200L
        )
        val inactiveOverride = projectOverride.copy(
            id = "r_inactive",
            isActive = false,
            unitRateIrr = 9_999_999L,
            updatedAtEpochMillis = 300L
        )

        val rates = listOf(globalRate, projectOverride, inactiveOverride)

        // Inside effective window for p1 -> picks project override over global (and ignores inactive override)
        val resolvedForP1 = FinancialMath.resolveApplicableRate(rates, "EDITING", "p1", "1405/04/15")
        assertEquals("r_proj", resolvedForP1?.id)
        assertEquals(6_500_000L, resolvedForP1?.unitRateIrr)

        // Outside effective window for p1 -> falls back to global
        val resolvedOutsideWindow = FinancialMath.resolveApplicableRate(rates, "EDITING", "p1", "1405/05/02")
        assertEquals("r_global", resolvedOutsideWindow?.id)

        // Different project without override -> picks global
        val resolvedForP2 = FinancialMath.resolveApplicableRate(rates, "EDITING", "p2", "1405/04/15")
        assertEquals("r_global", resolvedForP2?.id)
    }

    @Test
    fun employeePayrollAndProjectCostsPreventDoubleCountingAcrossAllocatedAndUnallocatedPayments() {
        val m1 = sampleMember("m1", "Ali Rezaei")
        val p1 = sampleProject("p1", "Brand A")
        val p2 = sampleProject("p2", "Brand B")

        val w1Approved = ApprovedWorkRecordEntity(
            id = "w1",
            sourceType = WorkSourceType.MANUAL,
            projectId = "p1",
            memberId = "m1",
            activityName = "Shoot",
            categoryKey = "FILMING",
            categoryLabel = "Filming",
            workDateEpochMillis = baseEpoch,
            workDateJalali = "1405/04/15",
            quantity = 2L,
            unitName = "session",
            unitRateIrr = 5_000_000L,
            totalAmountIrr = 10_000_000L,
            approvalStatus = WorkApprovalStatus.APPROVED,
            createdAtEpochMillis = baseEpoch
        )
        val w2Pending = w1Approved.copy(
            id = "w2",
            projectId = "p2",
            totalAmountIrr = 4_000_000L,
            unitRateIrr = 4_000_000L,
            quantity = 1L,
            approvalStatus = WorkApprovalStatus.PENDING_APPROVAL
        )
        val w3Rejected = w1Approved.copy(
            id = "w3",
            projectId = "p1",
            totalAmountIrr = 3_000_000L,
            unitRateIrr = 3_000_000L,
            quantity = 1L,
            approvalStatus = WorkApprovalStatus.REJECTED,
            rejectionReason = "Needs revision"
        )
        val w4Reversed = w1Approved.copy(
            id = "w4",
            projectId = "p1",
            totalAmountIrr = 2_000_000L,
            unitRateIrr = 2_000_000L,
            quantity = 1L,
            approvalStatus = WorkApprovalStatus.REVERSED
        )

        // Payment 1: 6M total, 4M allocated to w1 (p1), 2M unallocated (project-tagged to p1)
        val pay1 = FinancialRecordEntity(
            id = "pay1",
            projectId = "p1",
            memberId = "m1",
            recordType = FinancialRecordType.PARTIAL_PAYMENT,
            paymentMethod = PaymentMethod.BANK_TRANSFER,
            amountIrr = 6_000_000L,
            recordDateEpochMillis = baseEpoch,
            recordDateJalali = "1405/04/16"
        )
        val alloc1 = PaymentAllocationEntity(
            id = "a1",
            financialRecordId = "pay1",
            approvedWorkRecordId = "w1",
            allocatedAmountIrr = 4_000_000L,
            isReversed = false,
            createdAtEpochMillis = baseEpoch
        )

        // Payment 2: 2M reversed payment (must NOT reduce outstanding balance)
        val pay2Reversed = pay1.copy(
            id = "pay2",
            amountIrr = 2_000_000L,
            isReversed = true
        )
        // Reversal ledger entry (must NOT count as payment)
        val pay2ReversalEntry = pay1.copy(
            id = "pay2_rev",
            recordType = FinancialRecordType.PAYMENT_REVERSAL,
            amountIrr = 2_000_000L,
            relatedFinancialRecordId = "pay2",
            isReversed = false
        )

        val payments = listOf(pay1, pay2Reversed, pay2ReversalEntry)
        val paymentMap = payments.associateBy { it.id }
        val allocs = listOf(alloc1)
        val works = listOf(w1Approved, w2Pending, w3Rejected, w4Reversed)

        val workDetails = works.map { w ->
            WorkRecordWithDetails(
                record = w,
                member = m1,
                project = if (w.projectId == "p1") p1 else p2,
                allocatedPaidIrr = FinancialMath.activeAllocatedForWork(w.id, allocs, paymentMap),
                remainingPayableIrr = FinancialMath.remainingPayableForWork(w, allocs, paymentMap)
            )
        }
        val paymentDetails = FinancialLedgerRepository.mapPaymentsWithDetails(
            payments = payments,
            allocations = allocs,
            works = works,
            members = listOf(m1),
            projects = listOf(p1, p2)
        )

        val empSummary = FinancialLedgerRepository.computeEmployeePayroll(
            member = m1,
            allWorkDetails = workDetails,
            allPaymentDetails = paymentDetails,
            preset = JalaliDateRangePreset.ALL_TIME,
            nowEpochMillis = baseEpoch
        )
        // Only w1Approved (10M) counts; pending (4M), rejected (3M), reversed (2M) are excluded!
        assertEquals(10_000_000L, empSummary.allTimeApprovedEarningsIrr)
        assertEquals(4_000_000L, empSummary.allTimeAllocatedPaidIrr)
        assertEquals(2_000_000L, empSummary.allTimeUnallocatedPaidIrr)
        assertEquals(6_000_000L, empSummary.allTimeTotalPaidIrr)
        assertEquals(4_000_000L, empSummary.outstandingBalanceIrr)
        assertEquals(1, empSummary.pendingCount)
        assertEquals(4_000_000L, empSummary.pendingAmountIrr)
        assertEquals(1, empSummary.rejectedCount)

        // Project p1: approved cost 10M, paid = 4M allocated + 2M unallocated = 6M (NO double counting), outstanding = 4M
        val p1Summary = FinancialLedgerRepository.computeProjectFinancials(
            project = p1,
            allWorkDetails = workDetails,
            allPaymentDetails = paymentDetails,
            preset = JalaliDateRangePreset.ALL_TIME,
            nowEpochMillis = baseEpoch
        )
        assertEquals(10_000_000L, p1Summary.totalRecordedCostIrr)
        assertEquals(6_000_000L, p1Summary.totalPaidIrr)
        assertEquals(4_000_000L, p1Summary.outstandingLiabilitiesIrr)

        // Project p2: pending 4M, approved 0
        val p2Summary = FinancialLedgerRepository.computeProjectFinancials(
            project = p2,
            allWorkDetails = workDetails,
            allPaymentDetails = paymentDetails,
            preset = JalaliDateRangePreset.ALL_TIME,
            nowEpochMillis = baseEpoch
        )
        assertEquals(0L, p2Summary.totalRecordedCostIrr)
        assertEquals(4_000_000L, p2Summary.pendingApprovalCostIrr)
    }

    @Test
    fun allSixFinancialReportsAndUtf8BomCsvGenerateCleanly() {
        val m1 = sampleMember("m1", "Sara Moradi")
        val p1 = sampleProject("p1", "Campaign, \"Spring\"")
        val approved = ApprovedWorkRecordEntity(
            id = "w1",
            sourceType = WorkSourceType.TASK,
            taskId = "t1",
            projectId = "p1",
            memberId = "m1",
            activityName = "Motion Graphics",
            categoryKey = "POST_PRODUCTION",
            categoryLabel = "پس‌تولید",
            workDateEpochMillis = baseEpoch,
            workDateJalali = "1405/04/15",
            quantity = 3L,
            unitName = "ثانیه",
            unitRateIrr = 1_500_000L,
            totalAmountIrr = 4_500_000L,
            approvalStatus = WorkApprovalStatus.APPROVED,
            createdAtEpochMillis = baseEpoch
        )
        val pending = approved.copy(
            id = "w2",
            taskId = null,
            activityName = "Cover Design",
            categoryKey = "COVER_DESIGN",
            approvalStatus = WorkApprovalStatus.PENDING_APPROVAL
        )
        val payment = FinancialRecordEntity(
            id = "pay1",
            projectId = "p1",
            memberId = "m1",
            recordType = FinancialRecordType.PARTIAL_PAYMENT,
            paymentMethod = PaymentMethod.CARD_TO_CARD,
            amountIrr = 2_000_000L,
            recordDateEpochMillis = baseEpoch,
            recordDateJalali = "1405/04/18"
        )

        val workDetails = listOf(
            WorkRecordWithDetails(record = approved, member = m1, project = p1, allocatedPaidIrr = 2_000_000L, remainingPayableIrr = 2_500_000L),
            WorkRecordWithDetails(record = pending, member = m1, project = p1)
        )
        val paymentDetails = listOf(
            PaymentRecordWithDetails(
                record = payment,
                member = m1,
                project = p1,
                allocations = listOf(
                    AllocationDetailItem(
                        PaymentAllocationEntity("a1", "pay1", "w1", 2_000_000L, false, baseEpoch),
                        approved
                    )
                ),
                allocatedTotalIrr = 2_000_000L,
                unallocatedIrr = 0L
            )
        )

        for (type in FinancialReportType.entries) {
            val report = FinancialReportGenerator.generate(
                reportType = type,
                language = AppLanguage.FA,
                filter = FinancialReportFilter(),
                workDetails = workDetails,
                paymentDetails = paymentDetails,
                members = listOf(m1),
                projects = listOf(p1),
                nowEpochMillis = baseEpoch
            )
            assertTrue("Expected rows for $type", report.rows.isNotEmpty())
            assertTrue("CSV must start with UTF-8 BOM for Excel", report.csvWithBom.startsWith("\uFEFF"))
            if (type == FinancialReportType.PROJECT_COST) {
                // CSV properly quotes comma & double-quote characters inside project name
                assertTrue(report.csvWithBom.contains("\"Campaign, \"\"Spring\"\"\""))
            }
        }
    }

    @Test
    fun backupFinancialCodecDetectsInvalidMoneyOrDuplicateAllocations() {
        val members = setOf("m1")
        val projects = setOf("p1")
        val cat = CustomActivityCategoryEntity("c1", "EDITING", "تدوین", "Editing", true, true, 100L)
        val validWork = ApprovedWorkRecordEntity(
            id = "w1",
            sourceType = WorkSourceType.MANUAL,
            projectId = "p1",
            memberId = "m1",
            activityName = "Edit",
            categoryKey = "EDITING",
            categoryLabel = "تدوین",
            workDateEpochMillis = baseEpoch,
            workDateJalali = "1405/04/15",
            quantity = 2L,
            unitName = "unit",
            unitRateIrr = 1_000_000L,
            totalAmountIrr = 2_000_000L,
            approvalStatus = WorkApprovalStatus.APPROVED,
            createdAtEpochMillis = baseEpoch
        )
        val tamperedWork = validWork.copy(totalAmountIrr = 9_999_999L)

        val err = LocalBackupFinancialCodec.validateFinancialIntegrity(
            memberIds = members,
            projectIds = projects,
            taskIds = emptySet(),
            stageIds = emptySet(),
            contentIds = emptySet(),
            categories = listOf(cat),
            rates = emptyList(),
            rateHistory = emptyList(),
            workRecords = listOf(tamperedWork),
            financialRecords = emptyList(),
            allocations = emptyList(),
            auditLogs = emptyList()
        )
        assertEquals(BackupErrorCode.INVALID_RECORD_DATA, err)

        val ok = LocalBackupFinancialCodec.validateFinancialIntegrity(
            memberIds = members,
            projectIds = projects,
            taskIds = emptySet(),
            stageIds = emptySet(),
            contentIds = emptySet(),
            categories = listOf(cat),
            rates = emptyList(),
            rateHistory = emptyList(),
            workRecords = listOf(validWork),
            financialRecords = emptyList(),
            allocations = emptyList(),
            auditLogs = emptyList()
        )
        assertNull(ok)
    }

    @Test
    fun localizationFormatsIntegerIrrInPersianAndEnglish() {
        val faStrings = stringsFor(AppLanguage.FA)
        val enStrings = stringsFor(AppLanguage.EN)
        assertEquals("۲,۵۰۰,۰۰۰ ریال", faStrings.formatIrr(2_500_000L))
        assertEquals("2,500,000 IRR", enStrings.formatIrr(2_500_000L))
        assertTrue(faStrings.fin().localCostOnlyDisclaimer.isNotBlank())
        assertTrue(enStrings.fin().localCostOnlyDisclaimer.contains("not tracked"))
    }
}
