package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ActivityRateEntity
import com.example.data.local.entity.ActivityRateHistoryEntity
import com.example.data.local.entity.ApprovedWorkRecordEntity
import com.example.data.local.entity.CustomActivityCategoryEntity
import com.example.data.local.entity.FinancialAuditLogEntity
import com.example.data.local.entity.FinancialRecordEntity
import com.example.data.local.entity.PaymentAllocationEntity
import com.example.data.model.WorkApprovalStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface FinancialDao {
    // Custom Activity Categories
    @Query("SELECT * FROM custom_activity_categories ORDER BY isBuiltIn DESC, createdAtEpochMillis ASC")
    fun observeAllCategories(): Flow<List<CustomActivityCategoryEntity>>

    @Query("SELECT * FROM custom_activity_categories ORDER BY isBuiltIn DESC, createdAtEpochMillis ASC")
    suspend fun getAllCategoriesOnce(): List<CustomActivityCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CustomActivityCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllCategories(categories: List<CustomActivityCategoryEntity>)

    @Query("DELETE FROM custom_activity_categories")
    suspend fun deleteAllCategories()

    // Activity Rates & Rate History
    @Query("SELECT * FROM activity_rates ORDER BY isActive DESC, categoryKey ASC, activityName ASC")
    fun observeAllRates(): Flow<List<ActivityRateEntity>>

    @Query("SELECT * FROM activity_rates ORDER BY isActive DESC, categoryKey ASC, activityName ASC")
    suspend fun getAllRatesOnce(): List<ActivityRateEntity>

    @Query("SELECT * FROM activity_rates WHERE id = :rateId")
    suspend fun getRateById(rateId: String): ActivityRateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRate(rate: ActivityRateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllRates(rates: List<ActivityRateEntity>)

    @Query("DELETE FROM activity_rates")
    suspend fun deleteAllRates()

    @Query("SELECT * FROM activity_rate_history WHERE rateId = :rateId ORDER BY changedAtEpochMillis DESC")
    fun observeRateHistory(rateId: String): Flow<List<ActivityRateHistoryEntity>>

    @Query("SELECT * FROM activity_rate_history ORDER BY changedAtEpochMillis DESC")
    suspend fun getAllRateHistoryOnce(): List<ActivityRateHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRateHistory(entry: ActivityRateHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllRateHistory(entries: List<ActivityRateHistoryEntity>)

    @Query("DELETE FROM activity_rate_history")
    suspend fun deleteAllRateHistory()

    // Approved / Draft / Pending Work Records
    @Query("SELECT * FROM approved_work_records ORDER BY workDateEpochMillis DESC, createdAtEpochMillis DESC")
    fun observeAllWorkRecords(): Flow<List<ApprovedWorkRecordEntity>>

    @Query("SELECT * FROM approved_work_records ORDER BY workDateEpochMillis DESC, createdAtEpochMillis DESC")
    suspend fun getAllWorkRecordsOnce(): List<ApprovedWorkRecordEntity>

    @Query("SELECT * FROM approved_work_records WHERE id = :workId")
    suspend fun getWorkRecordById(workId: String): ApprovedWorkRecordEntity?

    @Query("SELECT * FROM approved_work_records WHERE taskId = :taskId LIMIT 1")
    suspend fun getWorkRecordByTaskId(taskId: String): ApprovedWorkRecordEntity?

    @Query("SELECT * FROM approved_work_records WHERE stageId = :stageId LIMIT 1")
    suspend fun getWorkRecordByStageId(stageId: String): ApprovedWorkRecordEntity?

    @Query("SELECT * FROM approved_work_records WHERE memberId = :memberId ORDER BY workDateEpochMillis DESC")
    fun observeWorkRecordsForMember(memberId: String): Flow<List<ApprovedWorkRecordEntity>>

    @Query("SELECT * FROM approved_work_records WHERE projectId = :projectId ORDER BY workDateEpochMillis DESC")
    fun observeWorkRecordsForProject(projectId: String): Flow<List<ApprovedWorkRecordEntity>>

    @Query("SELECT COUNT(*) FROM approved_work_records WHERE approvalStatus = :status")
    fun observeWorkRecordCountByStatus(status: WorkApprovalStatus = WorkApprovalStatus.PENDING_APPROVAL): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkRecord(record: ApprovedWorkRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllWorkRecords(records: List<ApprovedWorkRecordEntity>)

    @Query("DELETE FROM approved_work_records")
    suspend fun deleteAllWorkRecords()

    // Financial Ledger Records (Payments, Reversals, Corrections)
    @Query("SELECT * FROM financial_records ORDER BY recordDateEpochMillis DESC, createdAtEpochMillis DESC")
    fun observeAllFinancialRecords(): Flow<List<FinancialRecordEntity>>

    @Query("SELECT * FROM financial_records ORDER BY recordDateEpochMillis DESC, createdAtEpochMillis DESC")
    suspend fun getAllFinancialRecordsOnce(): List<FinancialRecordEntity>

    @Query("SELECT * FROM financial_records WHERE id = :recordId")
    suspend fun getFinancialRecordById(recordId: String): FinancialRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFinancialRecord(record: FinancialRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllFinancialRecords(records: List<FinancialRecordEntity>)

    @Query("DELETE FROM financial_records")
    suspend fun deleteAllFinancialRecords()

    // Payment Allocations
    @Query("SELECT * FROM payment_allocations ORDER BY createdAtEpochMillis DESC")
    fun observeAllAllocations(): Flow<List<PaymentAllocationEntity>>

    @Query("SELECT * FROM payment_allocations ORDER BY createdAtEpochMillis DESC")
    suspend fun getAllAllocationsOnce(): List<PaymentAllocationEntity>

    @Query("SELECT * FROM payment_allocations WHERE financialRecordId = :financialRecordId")
    suspend fun getAllocationsForPaymentOnce(financialRecordId: String): List<PaymentAllocationEntity>

    @Query("SELECT * FROM payment_allocations WHERE approvedWorkRecordId = :workRecordId AND isReversed = 0")
    suspend fun getActiveAllocationsForWorkOnce(workRecordId: String): List<PaymentAllocationEntity>

    @Query("UPDATE payment_allocations SET isReversed = 1 WHERE financialRecordId = :financialRecordId")
    suspend fun markAllocationsReversedForPayment(financialRecordId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllAllocations(allocations: List<PaymentAllocationEntity>)

    @Query("DELETE FROM payment_allocations")
    suspend fun deleteAllAllocations()

    // Financial Audit Log
    @Query("SELECT * FROM financial_audit_logs ORDER BY occurredAtEpochMillis DESC")
    fun observeAllAuditLogs(): Flow<List<FinancialAuditLogEntity>>

    @Query("SELECT * FROM financial_audit_logs ORDER BY occurredAtEpochMillis DESC")
    suspend fun getAllAuditLogsOnce(): List<FinancialAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entry: FinancialAuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllAuditLogs(entries: List<FinancialAuditLogEntity>)

    @Query("DELETE FROM financial_audit_logs")
    suspend fun deleteAllAuditLogs()
}
