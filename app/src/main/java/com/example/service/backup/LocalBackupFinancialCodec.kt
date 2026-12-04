package com.example.service.backup

import com.example.data.local.entity.ActivityRateEntity
import com.example.data.local.entity.ActivityRateHistoryEntity
import com.example.data.local.entity.ApprovedWorkRecordEntity
import com.example.data.local.entity.CustomActivityCategoryEntity
import com.example.data.local.entity.FinancialAuditLogEntity
import com.example.data.local.entity.FinancialRecordEntity
import com.example.data.local.entity.PaymentAllocationEntity
import com.example.data.model.FinancialAuditAction
import com.example.data.model.FinancialRecordType
import com.example.data.model.PaymentMethod
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkSourceType
import com.example.data.repository.FinancialMath
import org.json.JSONArray
import org.json.JSONObject

object LocalBackupFinancialCodec {

    fun categoryToJson(c: CustomActivityCategoryEntity) = JSONObject().apply {
        put("id", c.id)
        put("key", c.key)
        put("nameFa", c.nameFa)
        put("nameEn", c.nameEn)
        put("isBuiltIn", c.isBuiltIn)
        put("isActive", c.isActive)
        put("createdAtEpochMillis", c.createdAtEpochMillis)
    }

    fun rateToJson(r: ActivityRateEntity) = JSONObject().apply {
        put("id", r.id)
        put("activityName", r.activityName)
        put("categoryKey", r.categoryKey)
        put("categoryLabel", r.categoryLabel)
        put("description", r.description)
        put("defaultUnit", r.defaultUnit)
        put("unitRateIrr", r.unitRateIrr)
        put("projectId", r.projectId ?: JSONObject.NULL)
        put("effectiveFromJalali", r.effectiveFromJalali ?: JSONObject.NULL)
        put("effectiveFromEpochMillis", r.effectiveFromEpochMillis ?: JSONObject.NULL)
        put("effectiveUntilJalali", r.effectiveUntilJalali ?: JSONObject.NULL)
        put("effectiveUntilEpochMillis", r.effectiveUntilEpochMillis ?: JSONObject.NULL)
        put("isActive", r.isActive)
        put("createdAtEpochMillis", r.createdAtEpochMillis)
        put("updatedAtEpochMillis", r.updatedAtEpochMillis)
    }

    fun rateHistoryToJson(h: ActivityRateHistoryEntity) = JSONObject().apply {
        put("id", h.id)
        put("rateId", h.rateId)
        put("previousUnitRateIrr", h.previousUnitRateIrr ?: JSONObject.NULL)
        put("newUnitRateIrr", h.newUnitRateIrr)
        put("changedAtEpochMillis", h.changedAtEpochMillis)
        put("changedAtJalali", h.changedAtJalali)
        put("note", h.note)
    }

    fun workRecordToJson(w: ApprovedWorkRecordEntity) = JSONObject().apply {
        put("id", w.id)
        put("sourceType", w.sourceType.name)
        put("taskId", w.taskId ?: JSONObject.NULL)
        put("stageId", w.stageId ?: JSONObject.NULL)
        put("contentItemId", w.contentItemId ?: JSONObject.NULL)
        put("projectId", w.projectId ?: JSONObject.NULL)
        put("memberId", w.memberId)
        put("activityName", w.activityName)
        put("categoryKey", w.categoryKey)
        put("categoryLabel", w.categoryLabel)
        put("workDescription", w.workDescription)
        put("workDateEpochMillis", w.workDateEpochMillis)
        put("workDateJalali", w.workDateJalali)
        put("quantity", w.quantity)
        put("unitName", w.unitName)
        put("unitRateIrr", w.unitRateIrr)
        put("totalAmountIrr", w.totalAmountIrr)
        put("appliedRateId", w.appliedRateId ?: JSONObject.NULL)
        put("rateOverriddenManually", w.rateOverriddenManually)
        put("approvalStatus", w.approvalStatus.name)
        put("createdAtEpochMillis", w.createdAtEpochMillis)
        put("updatedAtEpochMillis", w.updatedAtEpochMillis)
        put("approvedAtEpochMillis", w.approvedAtEpochMillis ?: JSONObject.NULL)
        put("approvedAtJalali", w.approvedAtJalali ?: JSONObject.NULL)
        put("rejectionReason", w.rejectionReason)
        put("reversedByRecordId", w.reversedByRecordId ?: JSONObject.NULL)
        put("notes", w.notes)
    }

    fun financialRecordToJson(f: FinancialRecordEntity) = JSONObject().apply {
        put("id", f.id)
        put("projectId", f.projectId ?: JSONObject.NULL)
        put("memberId", f.memberId ?: JSONObject.NULL)
        put("approvedWorkRecordId", f.approvedWorkRecordId ?: JSONObject.NULL)
        put("recordType", f.recordType.name)
        put("paymentMethod", f.paymentMethod.name)
        put("amountIrr", f.amountIrr)
        put("recordDateEpochMillis", f.recordDateEpochMillis)
        put("recordDateJalali", f.recordDateJalali)
        put("description", f.description)
        put("referenceNumber", f.referenceNumber)
        put("relatedFinancialRecordId", f.relatedFinancialRecordId ?: JSONObject.NULL)
        put("isReversed", f.isReversed)
        put("reversedAtEpochMillis", f.reversedAtEpochMillis ?: JSONObject.NULL)
        put("createdAtEpochMillis", f.createdAtEpochMillis)
        put("updatedAtEpochMillis", f.updatedAtEpochMillis)
        put("notes", f.notes)
    }

    fun allocationToJson(a: PaymentAllocationEntity) = JSONObject().apply {
        put("id", a.id)
        put("financialRecordId", a.financialRecordId)
        put("approvedWorkRecordId", a.approvedWorkRecordId)
        put("allocatedAmountIrr", a.allocatedAmountIrr)
        put("isReversed", a.isReversed)
        put("createdAtEpochMillis", a.createdAtEpochMillis)
    }

    fun auditLogToJson(l: FinancialAuditLogEntity) = JSONObject().apply {
        put("id", l.id)
        put("action", l.action.name)
        put("targetType", l.targetType)
        put("targetId", l.targetId)
        put("memberId", l.memberId ?: JSONObject.NULL)
        put("projectId", l.projectId ?: JSONObject.NULL)
        put("amountIrr", l.amountIrr ?: JSONObject.NULL)
        put("summary", l.summary)
        put("occurredAtEpochMillis", l.occurredAtEpochMillis)
        put("occurredAtJalali", l.occurredAtJalali)
    }

    fun parseCategories(arr: JSONArray): List<CustomActivityCategoryEntity> {
        val list = ArrayList<CustomActivityCategoryEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                CustomActivityCategoryEntity(
                    id = o.getString("id"),
                    key = o.getString("key"),
                    nameFa = o.getString("nameFa"),
                    nameEn = o.getString("nameEn"),
                    isBuiltIn = o.optBoolean("isBuiltIn", false),
                    isActive = o.optBoolean("isActive", true),
                    createdAtEpochMillis = o.optLong("createdAtEpochMillis", 0L)
                )
            )
        }
        return list
    }

    fun parseRates(arr: JSONArray): List<ActivityRateEntity> {
        val list = ArrayList<ActivityRateEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                ActivityRateEntity(
                    id = o.getString("id"),
                    activityName = o.getString("activityName"),
                    categoryKey = o.getString("categoryKey"),
                    categoryLabel = o.optString("categoryLabel", o.getString("categoryKey")),
                    description = o.optString("description", ""),
                    defaultUnit = o.getString("defaultUnit"),
                    unitRateIrr = o.getLong("unitRateIrr"),
                    projectId = o.optNullableString("projectId"),
                    effectiveFromJalali = o.optNullableString("effectiveFromJalali"),
                    effectiveFromEpochMillis = o.optNullableLong("effectiveFromEpochMillis"),
                    effectiveUntilJalali = o.optNullableString("effectiveUntilJalali"),
                    effectiveUntilEpochMillis = o.optNullableLong("effectiveUntilEpochMillis"),
                    isActive = o.optBoolean("isActive", true),
                    createdAtEpochMillis = o.getLong("createdAtEpochMillis"),
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", o.getLong("createdAtEpochMillis"))
                )
            )
        }
        return list
    }

    fun parseRateHistory(arr: JSONArray): List<ActivityRateHistoryEntity> {
        val list = ArrayList<ActivityRateHistoryEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                ActivityRateHistoryEntity(
                    id = o.getString("id"),
                    rateId = o.getString("rateId"),
                    previousUnitRateIrr = o.optNullableLong("previousUnitRateIrr"),
                    newUnitRateIrr = o.getLong("newUnitRateIrr"),
                    changedAtEpochMillis = o.getLong("changedAtEpochMillis"),
                    changedAtJalali = o.getString("changedAtJalali"),
                    note = o.optString("note", "")
                )
            )
        }
        return list
    }

    fun parseWorkRecords(arr: JSONArray): List<ApprovedWorkRecordEntity> {
        val list = ArrayList<ApprovedWorkRecordEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val created = o.getLong("createdAtEpochMillis")
            list.add(
                ApprovedWorkRecordEntity(
                    id = o.getString("id"),
                    sourceType = WorkSourceType.valueOf(o.getString("sourceType")),
                    taskId = o.optNullableString("taskId"),
                    stageId = o.optNullableString("stageId"),
                    contentItemId = o.optNullableString("contentItemId"),
                    projectId = o.optNullableString("projectId"),
                    memberId = o.getString("memberId"),
                    activityName = o.getString("activityName"),
                    categoryKey = o.getString("categoryKey"),
                    categoryLabel = o.optString("categoryLabel", o.getString("categoryKey")),
                    workDescription = o.optString("workDescription", ""),
                    workDateEpochMillis = o.getLong("workDateEpochMillis"),
                    workDateJalali = o.getString("workDateJalali"),
                    quantity = o.getLong("quantity"),
                    unitName = o.getString("unitName"),
                    unitRateIrr = o.getLong("unitRateIrr"),
                    totalAmountIrr = o.getLong("totalAmountIrr"),
                    appliedRateId = o.optNullableString("appliedRateId"),
                    rateOverriddenManually = o.optBoolean("rateOverriddenManually", false),
                    approvalStatus = WorkApprovalStatus.valueOf(o.getString("approvalStatus")),
                    createdAtEpochMillis = created,
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", created),
                    approvedAtEpochMillis = o.optNullableLong("approvedAtEpochMillis"),
                    approvedAtJalali = o.optNullableString("approvedAtJalali"),
                    rejectionReason = o.optString("rejectionReason", ""),
                    reversedByRecordId = o.optNullableString("reversedByRecordId"),
                    notes = o.optString("notes", "")
                )
            )
        }
        return list
    }

    fun parseFinancialRecords(arr: JSONArray): List<FinancialRecordEntity> {
        val list = ArrayList<FinancialRecordEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val recDate = o.getLong("recordDateEpochMillis")
            list.add(
                FinancialRecordEntity(
                    id = o.getString("id"),
                    projectId = o.optNullableString("projectId"),
                    memberId = o.optNullableString("memberId"),
                    approvedWorkRecordId = o.optNullableString("approvedWorkRecordId"),
                    recordType = FinancialRecordType.valueOf(o.getString("recordType")),
                    paymentMethod = o.optString("paymentMethod", PaymentMethod.BANK_TRANSFER.name)
                        .let { PaymentMethod.valueOf(it) },
                    amountIrr = o.getLong("amountIrr"),
                    recordDateEpochMillis = recDate,
                    recordDateJalali = o.getString("recordDateJalali"),
                    description = o.optString("description", ""),
                    referenceNumber = o.optString("referenceNumber", ""),
                    relatedFinancialRecordId = o.optNullableString("relatedFinancialRecordId"),
                    isReversed = o.optBoolean("isReversed", false),
                    reversedAtEpochMillis = o.optNullableLong("reversedAtEpochMillis"),
                    createdAtEpochMillis = o.optLong("createdAtEpochMillis", recDate),
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", recDate),
                    notes = o.optString("notes", "")
                )
            )
        }
        return list
    }

    fun parseAllocations(arr: JSONArray): List<PaymentAllocationEntity> {
        val list = ArrayList<PaymentAllocationEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                PaymentAllocationEntity(
                    id = o.getString("id"),
                    financialRecordId = o.getString("financialRecordId"),
                    approvedWorkRecordId = o.getString("approvedWorkRecordId"),
                    allocatedAmountIrr = o.getLong("allocatedAmountIrr"),
                    isReversed = o.optBoolean("isReversed", false),
                    createdAtEpochMillis = o.getLong("createdAtEpochMillis")
                )
            )
        }
        return list
    }

    fun parseAuditLogs(arr: JSONArray): List<FinancialAuditLogEntity> {
        val list = ArrayList<FinancialAuditLogEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                FinancialAuditLogEntity(
                    id = o.getString("id"),
                    action = FinancialAuditAction.valueOf(o.getString("action")),
                    targetType = o.getString("targetType"),
                    targetId = o.getString("targetId"),
                    memberId = o.optNullableString("memberId"),
                    projectId = o.optNullableString("projectId"),
                    amountIrr = o.optNullableLong("amountIrr"),
                    summary = o.optString("summary", ""),
                    occurredAtEpochMillis = o.getLong("occurredAtEpochMillis"),
                    occurredAtJalali = o.getString("occurredAtJalali")
                )
            )
        }
        return list
    }

    fun validateFinancialIntegrity(
        memberIds: Set<String>,
        projectIds: Set<String>,
        taskIds: Set<String>,
        stageIds: Set<String>,
        contentIds: Set<String>,
        categories: List<CustomActivityCategoryEntity>,
        rates: List<ActivityRateEntity>,
        rateHistory: List<ActivityRateHistoryEntity>,
        workRecords: List<ApprovedWorkRecordEntity>,
        financialRecords: List<FinancialRecordEntity>,
        allocations: List<PaymentAllocationEntity>,
        auditLogs: List<FinancialAuditLogEntity>
    ): BackupErrorCode? {
        if (!hasUniqueIds(categories.map { it.id }) ||
            !hasUniqueIds(categories.map { it.key }) ||
            !hasUniqueIds(rates.map { it.id }) ||
            !hasUniqueIds(rateHistory.map { it.id }) ||
            !hasUniqueIds(workRecords.map { it.id }) ||
            !hasUniqueIds(financialRecords.map { it.id }) ||
            !hasUniqueIds(allocations.map { it.id }) ||
            !hasUniqueIds(auditLogs.map { it.id })
        ) {
            return BackupErrorCode.INVALID_RECORD_DATA
        }

        val linkedTaskIds = workRecords.mapNotNull { it.taskId }
        val linkedStageIds = workRecords.mapNotNull { it.stageId }
        if (!hasUniqueIds(linkedTaskIds) || !hasUniqueIds(linkedStageIds)) {
            return BackupErrorCode.INVALID_RECORD_DATA
        }

        val allocPairs = allocations.map { "${it.financialRecordId}::${it.approvedWorkRecordId}" }
        if (!hasUniqueIds(allocPairs)) {
            return BackupErrorCode.INVALID_RECORD_DATA
        }

        val invalidRateMoney = rates.any { it.unitRateIrr < 0L || it.activityName.isBlank() || it.defaultUnit.isBlank() }
        val invalidWorkMoney = workRecords.any { w ->
            w.quantity <= 0L ||
                w.unitRateIrr < 0L ||
                w.totalAmountIrr < 0L ||
                runCatching { FinancialMath.safeMultiply(w.quantity, w.unitRateIrr) != w.totalAmountIrr }.getOrDefault(true)
        }
        val invalidFinancialMoney = financialRecords.any { it.amountIrr <= 0L }
        val invalidAllocationMoney = allocations.any { it.allocatedAmountIrr <= 0L }
        if (invalidRateMoney || invalidWorkMoney || invalidFinancialMoney || invalidAllocationMoney) {
            return BackupErrorCode.INVALID_RECORD_DATA
        }

        val rateIds = rates.map { it.id }.toSet()
        val workMap = workRecords.associateBy { it.id }
        val paymentMap = financialRecords.associateBy { it.id }

        val brokenRates = rates.any { it.projectId != null && it.projectId !in projectIds }
        val brokenRateHistory = rateHistory.any { it.rateId !in rateIds }
        val brokenWorkRefs = workRecords.any { w ->
            w.memberId !in memberIds ||
                (w.projectId != null && w.projectId !in projectIds) ||
                (w.taskId != null && w.taskId !in taskIds) ||
                (w.stageId != null && w.stageId !in stageIds) ||
                (w.contentItemId != null && w.contentItemId !in contentIds)
        }
        val brokenFinancialRefs = financialRecords.any { f ->
            (f.memberId != null && f.memberId !in memberIds) ||
                (f.projectId != null && f.projectId !in projectIds) ||
                (f.approvedWorkRecordId != null && f.approvedWorkRecordId !in workMap) ||
                (f.relatedFinancialRecordId != null && f.relatedFinancialRecordId !in paymentMap)
        }
        val brokenAllocRefs = allocations.any { a ->
            a.financialRecordId !in paymentMap || a.approvedWorkRecordId !in workMap
        }
        if (brokenRates || brokenRateHistory || brokenWorkRefs || brokenFinancialRefs || brokenAllocRefs) {
            return BackupErrorCode.BROKEN_REFERENTIAL_INTEGRITY
        }

        // Validate allocation caps (active allocations per payment <= payment.amountIrr, per work <= work.totalAmountIrr)
        for (payment in financialRecords) {
            if (FinancialMath.isCountablePayment(payment)) {
                val activeAllocSum = FinancialMath.activeAllocatedForPayment(payment.id, allocations, paymentMap)
                if (activeAllocSum > payment.amountIrr) {
                    return BackupErrorCode.INVALID_RECORD_DATA
                }
            }
        }
        for (work in workRecords) {
            val activeAllocSum = FinancialMath.activeAllocatedForWork(work.id, allocations, paymentMap)
            if (activeAllocSum > work.totalAmountIrr) {
                return BackupErrorCode.INVALID_RECORD_DATA
            }
        }
        return null
    }

    private fun hasUniqueIds(ids: List<String>): Boolean = ids.size == ids.toSet().size

    private fun JSONObject.optNullableString(key: String): String? {
        return if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
    }

    private fun JSONObject.optNullableLong(key: String): Long? {
        return if (!has(key) || isNull(key)) null else optLong(key)
    }
}
