package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.EmployeeActivityLogEntity
import com.example.data.model.ApprovalStatus
import com.example.data.model.TaskStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface FutureModuleDao {
    @Query("SELECT * FROM employee_activity_history WHERE memberId = :memberId ORDER BY occurredAtEpochMillis DESC LIMIT :limit")
    fun observeActivityForMember(memberId: String, limit: Int = 25): Flow<List<EmployeeActivityLogEntity>>

    @Query("SELECT * FROM employee_activity_history ORDER BY occurredAtEpochMillis DESC")
    suspend fun getAllActivityLogsOnce(): List<EmployeeActivityLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: EmployeeActivityLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllActivityLogs(logs: List<EmployeeActivityLogEntity>)

    @Query("SELECT COUNT(*) FROM planned_tasks WHERE plannedDateJalali = :jalaliDate AND status != :completedStatus")
    fun observeTaskCountForJalaliDate(
        jalaliDate: String,
        completedStatus: TaskStatus = TaskStatus.COMPLETED
    ): Flow<Int>

    @Query("SELECT COUNT(*) FROM planned_tasks WHERE plannedDateEpochMillis < :startOfTodayEpochMillis AND status != :completedStatus")
    fun observeOverdueTaskCount(
        startOfTodayEpochMillis: Long,
        completedStatus: TaskStatus = TaskStatus.COMPLETED
    ): Flow<Int>

    @Query("SELECT COUNT(*) FROM planned_tasks WHERE approvalStatus = :pendingStatus")
    fun observePendingApprovalCount(
        pendingStatus: ApprovalStatus = ApprovalStatus.PENDING
    ): Flow<Int>

    @Query("SELECT COUNT(*) FROM financial_records")
    fun observeFinancialRecordCount(): Flow<Int>

    @Query("DELETE FROM employee_activity_history")
    suspend fun deleteAllActivityLogs()
}
