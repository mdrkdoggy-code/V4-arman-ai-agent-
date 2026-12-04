package com.example.data.repository

import com.example.core.util.JalaliDate
import com.example.core.util.JalaliDateUtil
import com.example.data.local.dao.ContentProductionDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.dao.TaskDao
import com.example.data.local.dao.TeamMemberDao
import com.example.data.local.entity.PlannedTaskEntity
import com.example.data.local.entity.ProductionStageRecordEntity
import com.example.data.local.entity.TaskCompletionHistoryEntity
import com.example.data.model.ProductionStageStatus
import com.example.data.model.TaskCategory
import com.example.data.model.TaskOrigin
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.TaskWithDetails
import com.example.service.notification.LocalNotificationScheduler
import com.example.service.notification.ReminderScheduleMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

object TaskStatusMath {
    fun normalize(status: TaskStatus): TaskStatus = when (status) {
        TaskStatus.TODO -> TaskStatus.NOT_STARTED
        TaskStatus.BLOCKED -> TaskStatus.PLANNED
        else -> status
    }

    fun isTerminal(status: TaskStatus): Boolean =
        status == TaskStatus.COMPLETED || status == TaskStatus.CANCELLED

    fun mapStageStatusToTaskStatus(stageStatus: ProductionStageStatus): TaskStatus = when (stageStatus) {
        ProductionStageStatus.NOT_STARTED -> TaskStatus.NOT_STARTED
        ProductionStageStatus.PLANNED -> TaskStatus.PLANNED
        ProductionStageStatus.IN_PROGRESS -> TaskStatus.IN_PROGRESS
        ProductionStageStatus.WAITING_FOR_REVIEW, ProductionStageStatus.REJECTED -> TaskStatus.WAITING_FOR_REVIEW
        ProductionStageStatus.COMPLETED, ProductionStageStatus.APPROVED -> TaskStatus.COMPLETED
        ProductionStageStatus.CANCELLED -> TaskStatus.CANCELLED
    }

    fun mapTaskStatusToStageStatus(taskStatus: TaskStatus): ProductionStageStatus = when (normalize(taskStatus)) {
        TaskStatus.NOT_STARTED -> ProductionStageStatus.NOT_STARTED
        TaskStatus.PLANNED -> ProductionStageStatus.PLANNED
        TaskStatus.IN_PROGRESS -> ProductionStageStatus.IN_PROGRESS
        TaskStatus.WAITING_FOR_REVIEW -> ProductionStageStatus.WAITING_FOR_REVIEW
        TaskStatus.COMPLETED -> ProductionStageStatus.COMPLETED
        TaskStatus.CANCELLED -> ProductionStageStatus.CANCELLED
        else -> ProductionStageStatus.PLANNED
    }

    fun computeOverdue(
        plannedDateJalali: String,
        deadlineDateJalali: String?,
        deadlineTimeMinutes: Int?,
        status: TaskStatus,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Pair<Boolean, Int> {
        if (isTerminal(status)) return false to 0
        val today = JalaliDateUtil.toJalali(nowEpochMillis)
        val dueDate = JalaliDateUtil.parseJalali(deadlineDateJalali ?: plannedDateJalali)
            ?: return false to 0
        return when {
            dueDate < today -> true to JalaliDateUtil.daysBetween(dueDate, today).coerceAtLeast(1)
            dueDate == today && deadlineTimeMinutes != null -> {
                val dueMillis = JalaliDateUtil.toEpochMillisWithTime(dueDate, deadlineTimeMinutes)
                (nowEpochMillis > dueMillis) to 0
            }
            else -> false to 0
        }
    }
}

class TaskRepository(
    private val taskDao: TaskDao,
    private val contentDao: ContentProductionDao,
    private val projectDao: ProjectDao,
    private val teamMemberDao: TeamMemberDao,
    private val notificationScheduler: LocalNotificationScheduler? = null
) {
    /**
     * Observes explicit PlannedTaskEntity records merged cleanly with any unlinked
     * ProductionStageRecordEntity items (no duplicate row created for an existing stage).
     */
    fun observeAllTasksWithDetails(): Flow<List<TaskWithDetails>> {
        val baseFlow = combine(
            taskDao.observeAllTasks(),
            contentDao.observeAllStages(),
            contentDao.observeAllContentItems(),
            projectDao.observeAllProjects(),
            teamMemberDao.observeAllMembers()
        ) { tasks, stages, contents, projects, members ->
            val now = System.currentTimeMillis()
            val projectMap = projects.associateBy { it.id }
            val memberMap = members.associateBy { it.id }
            val contentMap = contents.associateBy { it.id }
            val stageMap = stages.associateBy { it.id }

            val linkedStageIds = tasks.mapNotNull { it.stageId }.toSet()

            val explicitTaskDetails = tasks.map { task ->
                val stage = task.stageId?.let(stageMap::get)
                val content = (task.contentItemId ?: stage?.contentItemId)?.let(contentMap::get)
                val project = (task.projectId ?: content?.projectId)?.let(projectMap::get)
                val assignee = (task.assignedMemberId ?: stage?.assignedMemberId)?.let(memberMap::get)
                val (overdue, overdueDays) = TaskStatusMath.computeOverdue(
                    plannedDateJalali = task.plannedDateJalali,
                    deadlineDateJalali = task.deadlineDateJalali,
                    deadlineTimeMinutes = task.deadlineTimeMinutes,
                    status = task.status,
                    nowEpochMillis = now
                )
                TaskWithDetails(
                    task = task.copy(status = TaskStatusMath.normalize(task.status)),
                    project = project,
                    assignedMember = assignee,
                    contentItem = content,
                    stage = stage,
                    isOverdue = overdue,
                    overdueDays = overdueDays
                )
            }

            // Include production stages that have a schedule or assignee and aren't yet wrapped in planned_tasks
            val virtualStageTasks = stages
                .filter { it.id !in linkedStageIds }
                .filter { it.assignedMemberId != null || it.plannedDateJalali != null || it.plannedStartDateJalali != null }
                .mapNotNull { stage ->
                    val content = contentMap[stage.contentItemId] ?: return@mapNotNull null
                    val project = projectMap[content.projectId]
                    val assignee = stage.assignedMemberId?.let(memberMap::get)
                    val plannedJalali = stage.plannedStartDateJalali
                        ?: stage.plannedDateJalali
                        ?: content.plannedProductionJalali
                        ?: JalaliDateUtil.toJalali(now).formatted(false)
                    val plannedEpoch = stage.plannedStartDateEpochMillis
                        ?: stage.plannedDateEpochMillis
                        ?: content.plannedProductionEpochMillis
                        ?: now
                    val deadlineJalali = stage.plannedDateJalali ?: plannedJalali
                    val deadlineEpoch = stage.plannedDateEpochMillis ?: plannedEpoch
                    val mappedStatus = TaskStatusMath.mapStageStatusToTaskStatus(stage.status)
                    val (overdue, overdueDays) = TaskStatusMath.computeOverdue(
                        plannedDateJalali = plannedJalali,
                        deadlineDateJalali = deadlineJalali,
                        deadlineTimeMinutes = null,
                        status = mappedStatus,
                        nowEpochMillis = now
                    )
                    val synthetic = PlannedTaskEntity(
                        id = "stage_virtual_${stage.id}",
                        projectId = project?.id,
                        contentItemId = content.id,
                        stageId = stage.id,
                        assignedMemberId = stage.assignedMemberId,
                        title = "${content.title} — ${stage.stageName}",
                        description = stage.notes,
                        origin = if (stage.isExtraActivity) TaskOrigin.EXTRA_STAGE_ACTIVITY else TaskOrigin.PRODUCTION_STAGE,
                        category = TaskCategory.PRODUCTION,
                        plannedDateEpochMillis = plannedEpoch,
                        plannedDateJalali = plannedJalali,
                        deadlineDateEpochMillis = deadlineEpoch,
                        deadlineDateJalali = deadlineJalali,
                        actualCompletionEpochMillis = stage.actualCompletionEpochMillis,
                        actualCompletionJalali = stage.actualCompletionJalali,
                        priority = TaskPriority.NORMAL,
                        status = mappedStatus,
                        internalNotes = stage.notes,
                        createdAtEpochMillis = stage.updatedAtEpochMillis,
                        updatedAtEpochMillis = stage.updatedAtEpochMillis
                    )
                    TaskWithDetails(
                        task = synthetic,
                        project = project,
                        assignedMember = assignee,
                        contentItem = content,
                        stage = stage,
                        isOverdue = overdue,
                        overdueDays = overdueDays
                    )
                }

            (explicitTaskDetails + virtualStageTasks)
                .sortedWith(
                    compareBy<TaskWithDetails>(
                        { it.isTerminal },
                        { !it.isOverdue },
                        { -(it.task.priority.ordinal) },
                        { it.effectiveDueDateJalali }
                    )
                )
        }
        return baseFlow
    }

    fun observeTaskHistory(taskId: String): Flow<List<TaskCompletionHistoryEntity>> {
        return taskDao.observeHistoryForTask(taskId)
    }

    suspend fun saveTask(
        editingTaskId: String?,
        title: String,
        description: String,
        projectId: String?,
        assignedMemberId: String?,
        contentItemId: String?,
        stageId: String?,
        origin: TaskOrigin,
        category: TaskCategory,
        plannedDateEpochMillis: Long,
        plannedStartTimeMinutes: Int?,
        deadlineDateEpochMillis: Long?,
        deadlineTimeMinutes: Int?,
        priority: TaskPriority,
        status: TaskStatus,
        internalNotes: String,
        reminderEnabled: Boolean,
        reminderOffsetMinutes: Int,
        soundUri: String?,
        soundDisplayName: String,
        preferExactAlarms: Boolean = true
    ): PlannedTaskEntity {
        val now = System.currentTimeMillis()
        val normalizedStatus = TaskStatusMath.normalize(status)

        // Strict duplicate guard: reuse existing PlannedTaskEntity if one already references stageId
        val existingByStage = stageId?.let { taskDao.getTaskByStageId(it) }
        val existing = when {
            editingTaskId != null && !editingTaskId.startsWith("stage_virtual_") ->
                taskDao.getTaskById(editingTaskId)
            existingByStage != null -> existingByStage
            else -> null
        }

        val resolvedId = existing?.id ?: UUID.randomUUID().toString()
        val reqCode = existing?.notificationRequestCode?.takeIf { it != 0 }
            ?: ReminderScheduleMath.stableRequestCode(ReminderScheduleMath.TARGET_TASK, resolvedId)

        val plannedJalali = JalaliDateUtil.formatJalali(plannedDateEpochMillis, false)
        val effectiveDeadlineEpoch = deadlineDateEpochMillis ?: plannedDateEpochMillis
        val effectiveDeadlineJalali = JalaliDateUtil.formatJalali(effectiveDeadlineEpoch, false)

        val actualCompletionEpoch = when {
            normalizedStatus == TaskStatus.COMPLETED -> existing?.actualCompletionEpochMillis ?: now
            existing?.status == TaskStatus.COMPLETED && normalizedStatus != TaskStatus.COMPLETED -> null
            else -> existing?.actualCompletionEpochMillis
        }
        val actualCompletionJalali = actualCompletionEpoch?.let { JalaliDateUtil.formatJalali(it, false) }
        val actualCompletionMins = actualCompletionEpoch?.let {
            existing?.actualCompletionTimeMinutes ?: JalaliDateUtil.minutesOfDayFromEpoch(it)
        }

        val entity = PlannedTaskEntity(
            id = resolvedId,
            projectId = projectId,
            contentItemId = contentItemId,
            stageId = stageId,
            assignedMemberId = assignedMemberId,
            title = title.trim(),
            description = description.trim(),
            origin = origin,
            category = category,
            plannedDateEpochMillis = plannedDateEpochMillis,
            plannedDateJalali = plannedJalali,
            plannedStartTimeMinutes = plannedStartTimeMinutes,
            deadlineDateEpochMillis = effectiveDeadlineEpoch,
            deadlineDateJalali = effectiveDeadlineJalali,
            deadlineTimeMinutes = deadlineTimeMinutes,
            actualCompletionEpochMillis = actualCompletionEpoch,
            actualCompletionJalali = actualCompletionJalali,
            actualCompletionTimeMinutes = actualCompletionMins,
            priority = priority,
            status = normalizedStatus,
            internalNotes = internalNotes.trim(),
            reminderEnabled = reminderEnabled && !TaskStatusMath.isTerminal(normalizedStatus),
            reminderOffsetMinutes = reminderOffsetMinutes.coerceAtLeast(0),
            soundUri = soundUri,
            soundDisplayName = soundDisplayName,
            notificationRequestCode = reqCode,
            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
            updatedAtEpochMillis = now,
            approvalStatus = existing?.approvalStatus ?: com.example.data.model.ApprovalStatus.PENDING,
            approvedAtEpochMillis = existing?.approvedAtEpochMillis
        )
        taskDao.upsertTask(entity)

        // Record history if status changed or newly created
        if (existing == null || existing.status != normalizedStatus) {
            taskDao.insertTaskHistory(
                TaskCompletionHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    taskId = entity.id,
                    previousStatus = existing?.status ?: TaskStatus.NOT_STARTED,
                    newStatus = normalizedStatus,
                    changedAtEpochMillis = now,
                    changedAtJalali = JalaliDateUtil.formatJalali(now, false),
                    changedTimeMinutes = JalaliDateUtil.minutesOfDayFromEpoch(now),
                    note = ""
                )
            )
        }

        // Keep linked ProductionStageRecordEntity synchronized without duplicating records
        if (stageId != null) {
            syncTaskBackToStage(stageId, entity)
        }

        notificationScheduler?.syncTaskNotification(entity, preferExactAlarms)
        return entity
    }

    /**
     * Ensures a stage-backed virtual task or real task gets converted/updated cleanly without duplicates.
     */
    suspend fun changeTaskStatus(
        taskOrVirtual: TaskWithDetails,
        newStatus: TaskStatus,
        note: String = "",
        preferExactAlarms: Boolean = true
    ) {
        val raw = taskOrVirtual.task
        val normalizedNew = TaskStatusMath.normalize(newStatus)
        val now = System.currentTimeMillis()
        val nowJalali = JalaliDateUtil.formatJalali(now, false)
        val nowMins = JalaliDateUtil.minutesOfDayFromEpoch(now)

        // Materialize or find existing row without duplicating stageId
        val target = if (raw.id.startsWith("stage_virtual_") && raw.stageId != null) {
            taskDao.getTaskByStageId(raw.stageId) ?: saveTask(
                editingTaskId = null,
                title = raw.title,
                description = raw.description,
                projectId = raw.projectId,
                assignedMemberId = raw.assignedMemberId,
                contentItemId = raw.contentItemId,
                stageId = raw.stageId,
                origin = raw.origin,
                category = raw.category,
                plannedDateEpochMillis = raw.plannedDateEpochMillis,
                plannedStartTimeMinutes = raw.plannedStartTimeMinutes,
                deadlineDateEpochMillis = raw.deadlineDateEpochMillis,
                deadlineTimeMinutes = raw.deadlineTimeMinutes,
                priority = raw.priority,
                status = raw.status,
                internalNotes = raw.internalNotes,
                reminderEnabled = false,
                reminderOffsetMinutes = 60,
                soundUri = null,
                soundDisplayName = ""
            )
        } else {
            taskDao.getTaskById(raw.id) ?: raw
        }

        val previousStatus = target.status
        val updatedActualEpoch = if (normalizedNew == TaskStatus.COMPLETED) now else null
        val updatedActualJalali = if (normalizedNew == TaskStatus.COMPLETED) nowJalali else null
        val updatedActualMins = if (normalizedNew == TaskStatus.COMPLETED) nowMins else null

        // Planned date and deadline date are NEVER overwritten on completion
        val updated = target.copy(
            status = normalizedNew,
            actualCompletionEpochMillis = updatedActualEpoch,
            actualCompletionJalali = updatedActualJalali,
            actualCompletionTimeMinutes = updatedActualMins,
            updatedAtEpochMillis = now
        )
        taskDao.upsertTask(updated)
        taskDao.insertTaskHistory(
            TaskCompletionHistoryEntity(
                id = UUID.randomUUID().toString(),
                taskId = updated.id,
                previousStatus = previousStatus,
                newStatus = normalizedNew,
                changedAtEpochMillis = now,
                changedAtJalali = nowJalali,
                changedTimeMinutes = nowMins,
                note = note.trim()
            )
        )

        updated.stageId?.let { syncTaskBackToStage(it, updated) }
        notificationScheduler?.syncTaskNotification(updated, preferExactAlarms)
    }

    suspend fun rescheduleTask(
        taskId: String,
        newPlannedEpochMillis: Long,
        newPlannedTimeMinutes: Int?,
        newDeadlineEpochMillis: Long?,
        newDeadlineTimeMinutes: Int?,
        preferExactAlarms: Boolean = true
    ) {
        val existing = taskDao.getTaskById(taskId) ?: return
        val now = System.currentTimeMillis()
        val pJalali = JalaliDateUtil.formatJalali(newPlannedEpochMillis, false)
        val dEpoch = newDeadlineEpochMillis ?: newPlannedEpochMillis
        val dJalali = JalaliDateUtil.formatJalali(dEpoch, false)

        val updated = existing.copy(
            plannedDateEpochMillis = newPlannedEpochMillis,
            plannedDateJalali = pJalali,
            plannedStartTimeMinutes = newPlannedTimeMinutes,
            deadlineDateEpochMillis = dEpoch,
            deadlineDateJalali = dJalali,
            deadlineTimeMinutes = newDeadlineTimeMinutes,
            updatedAtEpochMillis = now
        )
        taskDao.upsertTask(updated)
        updated.stageId?.let { syncTaskBackToStage(it, updated) }
        notificationScheduler?.syncTaskNotification(updated, preferExactAlarms)
    }

    suspend fun createOrSyncTaskFromStage(
        stage: ProductionStageRecordEntity,
        preferExactAlarms: Boolean = true
    ) {
        val existing = taskDao.getTaskByStageId(stage.id) ?: return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            assignedMemberId = stage.assignedMemberId,
            plannedDateEpochMillis = stage.plannedStartDateEpochMillis ?: existing.plannedDateEpochMillis,
            plannedDateJalali = stage.plannedStartDateJalali ?: existing.plannedDateJalali,
            deadlineDateEpochMillis = stage.plannedDateEpochMillis ?: existing.deadlineDateEpochMillis,
            deadlineDateJalali = stage.plannedDateJalali ?: existing.deadlineDateJalali,
            actualCompletionEpochMillis = stage.actualCompletionEpochMillis,
            actualCompletionJalali = stage.actualCompletionJalali,
            status = TaskStatusMath.mapStageStatusToTaskStatus(stage.status),
            internalNotes = stage.notes.ifBlank { existing.internalNotes },
            updatedAtEpochMillis = now
        )
        taskDao.upsertTask(updated)
        notificationScheduler?.syncTaskNotification(updated, preferExactAlarms)
    }

    suspend fun deleteTask(taskId: String) {
        val existing = taskDao.getTaskById(taskId)
        taskDao.deleteTask(taskId)
        if (existing != null) {
            notificationScheduler?.cancelScheduled(
                ReminderScheduleMath.TARGET_TASK,
                existing.id,
                existing.notificationRequestCode
            )
        }
    }

    private suspend fun syncTaskBackToStage(stageId: String, task: PlannedTaskEntity) {
        val stage = contentDao.getStageById(stageId) ?: return
        val newStageStatus = TaskStatusMath.mapTaskStatusToStageStatus(task.status)
        val prepared = newStageStatus == ProductionStageStatus.COMPLETED ||
            newStageStatus == ProductionStageStatus.APPROVED
        contentDao.upsertStage(
            stage.copy(
                assignedMemberId = task.assignedMemberId,
                status = newStageStatus,
                plannedStartDateEpochMillis = task.plannedDateEpochMillis,
                plannedStartDateJalali = task.plannedDateJalali,
                plannedDateEpochMillis = task.deadlineDateEpochMillis ?: task.plannedDateEpochMillis,
                plannedDateJalali = task.deadlineDateJalali ?: task.plannedDateJalali,
                actualCompletionEpochMillis = task.actualCompletionEpochMillis,
                actualCompletionJalali = task.actualCompletionJalali,
                preparedForApproval = prepared,
                updatedAtEpochMillis = System.currentTimeMillis()
            )
        )
    }
}
