package com.example.data.repository

import com.example.core.util.JalaliDate
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.ActivityRateEntity
import com.example.data.local.entity.ApprovedWorkRecordEntity
import com.example.data.local.entity.FinancialRecordEntity
import com.example.data.local.entity.PaymentAllocationEntity
import com.example.data.model.FinancialRecordType
import com.example.data.model.JalaliDateRangePreset
import com.example.data.model.WorkApprovalStatus

object FinancialMath {

    fun safeMultiply(quantity: Long, unitRateIrr: Long): Long {
        require(quantity > 0L) { "Quantity must be positive" }
        require(unitRateIrr >= 0L) { "Unit rate cannot be negative" }
        return try {
            Math.multiplyExact(quantity, unitRateIrr)
        } catch (_: ArithmeticException) {
            throw IllegalArgumentException("Monetary total overflows 64-bit integer range")
        }
    }

    fun safeAdd(a: Long, b: Long): Long {
        return try {
            Math.addExact(a, b)
        } catch (_: ArithmeticException) {
            throw IllegalArgumentException("Monetary sum overflows 64-bit integer range")
        }
    }

    fun safeSubtract(a: Long, b: Long): Long {
        return try {
            Math.subtractExact(a, b)
        } catch (_: ArithmeticException) {
            throw IllegalArgumentException("Monetary difference overflows 64-bit integer range")
        }
    }

    fun safeSum(values: Iterable<Long>): Long {
        var total = 0L
        for (v in values) {
            total = safeAdd(total, v)
        }
        return total
    }

    fun isRateEffectiveOn(rate: ActivityRateEntity, targetJalali: JalaliDate): Boolean {
        if (!rate.isActive) return false
        val from = rate.effectiveFromJalali?.takeIf { it.isNotBlank() }?.let { JalaliDateUtil.parseJalali(it) }
        val until = rate.effectiveUntilJalali?.takeIf { it.isNotBlank() }?.let { JalaliDateUtil.parseJalali(it) }
        if (from != null && targetJalali < from) return false
        if (until != null && targetJalali > until) return false
        return true
    }

    /**
     * Resolves applicable rate strictly in precedence order:
     * 1) Active effective project-specific override rate
     * 2) Active effective global default rate (projectId == null)
     */
    fun resolveApplicableRate(
        rates: List<ActivityRateEntity>,
        categoryKey: String,
        projectId: String?,
        targetDateJalali: String
    ): ActivityRateEntity? {
        val targetDate = JalaliDateUtil.parseJalali(targetDateJalali)
            ?: JalaliDateUtil.toJalali(System.currentTimeMillis())

        val matching = rates.filter { rate ->
            rate.categoryKey == categoryKey && isRateEffectiveOn(rate, targetDate)
        }
        if (projectId != null) {
            val projectSpecific = matching
                .filter { it.projectId == projectId }
                .maxByOrNull { it.updatedAtEpochMillis }
            if (projectSpecific != null) return projectSpecific
        }
        return matching
            .filter { it.projectId == null }
            .maxByOrNull { it.updatedAtEpochMillis }
    }

    fun isCountablePayment(record: FinancialRecordEntity): Boolean {
        if (record.isReversed) return false
        return when (record.recordType) {
            FinancialRecordType.EMPLOYEE_PAYMENT,
            FinancialRecordType.PARTIAL_PAYMENT,
            FinancialRecordType.PAYMENT_CORRECTION,
            FinancialRecordType.SALARY_ACCRUAL,
            FinancialRecordType.BONUS,
            FinancialRecordType.ADVANCE -> true
            FinancialRecordType.PAYMENT_REVERSAL,
            FinancialRecordType.EXPENSE,
            FinancialRecordType.CLIENT_INVOICE -> false
        }
    }

    fun activeAllocatedForWork(
        workId: String,
        allocations: List<PaymentAllocationEntity>,
        paymentMap: Map<String, FinancialRecordEntity>
    ): Long {
        return safeSum(
            allocations
                .filter { alloc ->
                    alloc.approvedWorkRecordId == workId &&
                        !alloc.isReversed &&
                        paymentMap[alloc.financialRecordId]?.let(::isCountablePayment) == true
                }
                .map { it.allocatedAmountIrr }
        )
    }

    fun remainingPayableForWork(
        work: ApprovedWorkRecordEntity,
        allocations: List<PaymentAllocationEntity>,
        paymentMap: Map<String, FinancialRecordEntity>
    ): Long {
        if (work.approvalStatus != WorkApprovalStatus.APPROVED) return 0L
        val allocated = activeAllocatedForWork(work.id, allocations, paymentMap)
        return (work.totalAmountIrr - allocated).coerceAtLeast(0L)
    }

    fun activeAllocatedForPayment(
        paymentId: String,
        allocations: List<PaymentAllocationEntity>,
        paymentMap: Map<String, FinancialRecordEntity>
    ): Long {
        val payment = paymentMap[paymentId] ?: return 0L
        if (!isCountablePayment(payment)) return 0L
        return safeSum(
            allocations
                .filter { it.financialRecordId == paymentId && !it.isReversed }
                .map { it.allocatedAmountIrr }
        )
    }

    fun resolveJalaliDateRange(
        preset: JalaliDateRangePreset,
        customFromJalali: String? = null,
        customToJalali: String? = null,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Pair<JalaliDate?, JalaliDate?> {
        val today = JalaliDateUtil.toJalali(nowEpochMillis)
        return when (preset) {
            JalaliDateRangePreset.THIS_MONTH -> {
                val start = JalaliDate(today.year, today.month, 1)
                val end = JalaliDate(today.year, today.month, JalaliDateUtil.daysInJalaliMonth(today.year, today.month))
                start to end
            }
            JalaliDateRangePreset.PREVIOUS_MONTH -> {
                val (py, pm) = JalaliDateUtil.addMonths(today.year, today.month, -1)
                JalaliDate(py, pm, 1) to JalaliDate(py, pm, JalaliDateUtil.daysInJalaliMonth(py, pm))
            }
            JalaliDateRangePreset.LAST_3_MONTHS -> {
                val (sy, sm) = JalaliDateUtil.addMonths(today.year, today.month, -2)
                val end = JalaliDate(today.year, today.month, JalaliDateUtil.daysInJalaliMonth(today.year, today.month))
                JalaliDate(sy, sm, 1) to end
            }
            JalaliDateRangePreset.LAST_6_MONTHS -> {
                val (sy, sm) = JalaliDateUtil.addMonths(today.year, today.month, -5)
                val end = JalaliDate(today.year, today.month, JalaliDateUtil.daysInJalaliMonth(today.year, today.month))
                JalaliDate(sy, sm, 1) to end
            }
            JalaliDateRangePreset.CUSTOM -> {
                val from = customFromJalali?.let { JalaliDateUtil.parseJalali(it) }
                val to = customToJalali?.let { JalaliDateUtil.parseJalali(it) }
                from to to
            }
            JalaliDateRangePreset.ALL_TIME -> null to null
        }
    }

    fun isJalaliDateInRange(
        jalaliDateStr: String,
        from: JalaliDate?,
        to: JalaliDate?
    ): Boolean {
        if (from == null && to == null) return true
        val parsed = JalaliDateUtil.parseJalali(jalaliDateStr) ?: return false
        if (from != null && parsed < from) return false
        if (to != null && parsed > to) return false
        return true
    }

    fun extractYearMonthKey(jalaliDateStr: String): String {
        val parsed = JalaliDateUtil.parseJalali(jalaliDateStr) ?: return "0000/00"
        return "%04d/%02d".format(parsed.year, parsed.month)
    }

    /**
     * Generates a UTF-8 BOM CSV string so Persian text opens cleanly in Excel & spreadsheets.
     */
    fun buildCsvWithBom(headers: List<String>, rows: List<List<String>>): String {
        fun escape(cell: String): String {
            val needsQuotes = cell.contains(',') || cell.contains('"') || cell.contains('\n') || cell.contains('\r')
            if (!needsQuotes) return cell
            return "\"${cell.replace("\"", "\"\"")}\""
        }
        return buildString {
            append('\uFEFF')
            append(headers.joinToString(",", transform = ::escape))
            append("\r\n")
            rows.forEach { row ->
                append(row.joinToString(",", transform = ::escape))
                append("\r\n")
            }
        }
    }
}
