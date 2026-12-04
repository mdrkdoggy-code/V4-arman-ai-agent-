package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.MessageTemplateEntity
import com.example.data.local.entity.PlannedTaskEntity
import com.example.data.local.entity.TaskCompletionHistoryEntity
import com.example.data.model.TaskStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM planned_tasks ORDER BY COALESCE(deadlineDateEpochMillis, plannedDateEpochMillis) ASC, createdAtEpochMillis DESC")
    fun observeAllTasks(): Flow<List<PlannedTaskEntity>>

    @Query("SELECT * FROM planned_tasks ORDER BY COALESCE(deadlineDateEpochMillis, plannedDateEpochMillis) ASC, createdAtEpochMillis DESC")
    suspend fun getAllTasksOnce(): List<PlannedTaskEntity>

    @Query("SELECT * FROM planned_tasks WHERE id = :taskId")
    fun observeTaskById(taskId: String): Flow<PlannedTaskEntity?>

    @Query("SELECT * FROM planned_tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: String): PlannedTaskEntity?

    @Query("SELECT * FROM planned_tasks WHERE stageId = :stageId LIMIT 1")
    suspend fun getTaskByStageId(stageId: String): PlannedTaskEntity?

    @Query("SELECT * FROM planned_tasks WHERE assignedMemberId = :memberId ORDER BY plannedDateEpochMillis ASC")
    fun observeTasksForMember(memberId: String): Flow<List<PlannedTaskEntity>>

    @Query("SELECT * FROM planned_tasks WHERE projectId = :projectId ORDER BY plannedDateEpochMillis ASC")
    fun observeTasksForProject(projectId: String): Flow<List<PlannedTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: PlannedTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllTasks(tasks: List<PlannedTaskEntity>)

    @Update
    suspend fun updateTask(task: PlannedTaskEntity)

    @Query("UPDATE planned_tasks SET status = :status, updatedAtEpochMillis = :updatedAt WHERE id = :taskId")
    suspend fun updateTaskStatus(taskId: String, status: TaskStatus, updatedAt: Long)

    @Query("DELETE FROM planned_tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: String)

    @Query("DELETE FROM planned_tasks")
    suspend fun deleteAllTasks()

    // Task completion & status transition audit history
    @Query("SELECT * FROM task_completion_history WHERE taskId = :taskId ORDER BY changedAtEpochMillis DESC")
    fun observeHistoryForTask(taskId: String): Flow<List<TaskCompletionHistoryEntity>>

    @Query("SELECT * FROM task_completion_history ORDER BY changedAtEpochMillis DESC")
    suspend fun getAllTaskHistoryOnce(): List<TaskCompletionHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskHistory(entry: TaskCompletionHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllTaskHistory(entries: List<TaskCompletionHistoryEntity>)

    @Query("DELETE FROM task_completion_history")
    suspend fun deleteAllTaskHistory()
}

@Dao
interface MessageTemplateDao {
    @Query("SELECT * FROM message_templates ORDER BY isBuiltIn DESC, updatedAtEpochMillis DESC")
    fun observeAllTemplates(): Flow<List<MessageTemplateEntity>>

    @Query("SELECT * FROM message_templates ORDER BY isBuiltIn DESC, updatedAtEpochMillis DESC")
    suspend fun getAllTemplatesOnce(): List<MessageTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: MessageTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllTemplates(templates: List<MessageTemplateEntity>)

    @Query("DELETE FROM message_templates WHERE id = :templateId AND isBuiltIn = 0")
    suspend fun deleteCustomTemplate(templateId: String)

    @Query("DELETE FROM message_templates")
    suspend fun deleteAllTemplates()
}
