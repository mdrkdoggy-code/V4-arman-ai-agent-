package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.util.JalaliDateUtil
import com.example.data.local.ArmanDatabase
import com.example.data.local.dao.ContentProductionDao
import com.example.data.local.dao.FinancialDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.dao.TaskDao
import com.example.data.local.dao.TeamMemberDao
import com.example.data.local.entity.ActivityRateEntity
import com.example.data.local.entity.ActivityRateHistoryEntity
import com.example.data.local.entity.ApprovedWorkRecordEntity
import com.example.data.local.entity.CustomActivityCategoryEntity
import com.example.data.local.entity.FinancialAuditLogEntity
import com.example.data.model.ActivityCategory
import com.example.data.model.ActivityRateWithProject
import com.example.data.model.ApprovalStatus
import com.example.data.model.EligibleWorkSourceItem
import com.example.data.model.FinancialAuditAction
import com.example.data.model.ProductionStageStatus
import com.example.data.model.TaskCategory
import com.example.data.model.TaskStatus
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkRecordWithDetails
import com.example.data.model.WorkSourceType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID
import kotlin.math.roundToLong

class FinancialRateAndWorkRepository(
    private val database: ArmanDatabase,
    private val financialDao: FinancialDao,
    private val projectDao: ProjectDao,
    private val teamMemberDao: TeamMemberDao,
    private val taskDao: TaskDao,
    private val contentDao: ContentProductionDao
) {
    fun observeAllCategories(): Flow<List<CustomActivityCategoryEntity>> =
        financialDao.observeAllCategories()

    fun observeAllRatesWithProject(): Flow<List<ActivityRateWithProject>> {
        return combine(
            financialDao.observeAllRates(),
            projectDao.observeAllProjects()
        ) { rates, projects ->
            val projectMap = projects.associateBy { it.id }
            rates.map { rate ->
                ActivityRateWithProject(
                    rate = rate,
                    project = rate.projectId?.let(projectMap::get)
                )
            }
        }
    }

    fun observeRateHistory(rateId: String): Flow<List<ActivityRateHistoryEntity>> =
        financialDao.observeRateHistory(rateId)

    suspend fun findApplicableRate(
        categoryKey: String,
        projectId: String?,
        targetDateJalali: String
    ): ActivityRateEntity? {
        val rates = financialDao.getAllRatesOnce()
        return FinancialMath.resolveApplicableRate(
            rates = rates,
            categoryKey = categoryKey,
            projectId = projectId,
            targetDateJalali = targetDateJalali
        )
    }

    suspend fun createCustomCategory(
        nameFa: String,
        nameEn: String
    ): CustomActivityCategoryEntity {
        val cleanFa = nameFa.trim()
        val cleanEn = nameEn.trim().ifBlank { cleanFa }
        require(cleanFa.isNotBlank()) { "Category name cannot be blank" }
        val now = System.currentTimeMillis()
        val entity = CustomActivityCategoryEntity(
            id = "cat_custom_${UUID.randomUUID()}",
            key = "CUSTOM_${UUID.randomUUID().toString().take(8).uppercase()}",
            nameFa = cleanFa,
            nameEn = cleanEn,
            isBuiltIn = false,
            isActive = true,
            createdAtEpochMillis = now
        )
        financialDao.upsertCategory(entity)
        return entity
    }

    suspend fun toggleCategoryActive(categoryId: String, isActive: Boolean) {
        val existing = financialDao.getAllCategoriesOnce().firstOrNull { it.id == categoryId } ?: return
        financialDao.upsertCategory(existing.copy(isActive = isActive))
    }

    suspend fun createOrUpdateRate(
        existingRateId: String? = null,
        activityName: String,
        categoryKey: String,
        categoryLabel: String,
        description: String,
        defaultUnit: String,
        unitRateIrr: Long,
        projectId: String? = null,
        effectiveFromJalali: String? = null,
        effectiveUntilJalali: String? = null,
        isActive: Boolean = true,
        changeNote: String = ""
    ): ActivityRateEntity {
        val cleanName = activityName.trim()
        val cleanUnit = defaultUnit.trim()
        require(cleanName.isNotBlank()) { "Activity name cannot be blank" }
        require(cleanUnit.isNotBlank()) { "Default unit cannot be blank" }
        require(unitRateIrr >= 0L) { "Unit rate cannot be negative" }

        val normalizedFrom = effectiveFromJalali?.trim()?.takeIf { it.isNotBlank() }?.let {
            JalaliDateUtil.parseJalali(it)?.formatted(false)
                ?: throw IllegalArgumentException("Invalid effective-from Jalali date: $it")
        }
        val normalizedUntil = effectiveUntilJalali?.trim()?.takeIf { it.isNotBlank() }?.let {
            JalaliDateUtil.parseJalali(it)?.formatted(false)
                ?: throw IllegalArgumentException("Invalid effective-until Jalali date: $it")
        }
        if (normalizedFrom != null && normalizedUntil != null) {
            val f = JalaliDateUtil.parseJalali(normalizedFrom)!!
            val u = JalaliDateUtil.parseJalali(normalizedUntil)!!
            require(f <= u) { "Effective-from date cannot be after effective-until date" }
        }

        val now = System.currentTimeMillis()
        val todayJalali = JalaliDateUtil.formatJalali(now, false)

        return database.withTransaction {
            val previous = existingRateId?.let { financialDao.getRateById(it) }
            val entity = ActivityRateEntity(
                id = previous?.id ?: "rate_${UUID.randomUUID()}",
                activityName = cleanName,
                categoryKey = categoryKey.trim(),
                categoryLabel = categoryLabel.trim().ifBlank { categoryKey.trim() },
                description = description.trim(),
                defaultUnit = cleanUnit,
                unitRateIrr = unitRateIrr,
                projectId = projectId?.takeIf { it.isNotBlank() },
                effectiveFromJalali = normalizedFrom,
                effectiveFromEpochMillis = normalizedFrom?.let { JalaliDateUtil.parseJalaliToEpochMillis(it) },
                effectiveUntilJalali = normalizedUntil,
                effectiveUntilEpochMillis = normalizedUntil?.let { JalaliDateUtil.parseJalaliToEpochMillis(it) },
                isActive = isActive,
                createdAtEpochMillis = previous?.createdAtEpochMillis ?: now,
                updatedAtEpochMillis = now
            )
            financialDao.upsertRate(entity)
            if (previous == null || previous.unitRateIrr != unitRateIrr) {
                financialDao.insertRateHistory(
                    ActivityRateHistoryEntity(
                        id = UUID.randomUUID().toString(),
                        rateId = entity.id,
                        previousUnitRateIrr = previous?.unitRateIrr,
                        newUnitRateIrr = unitRateIrr,
                        changedAtEpochMillis = now,
                        changedAtJalali = todayJalali,
                        note = changeNote.trim()
                    )
                )
            }
            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = if (previous == null) FinancialAuditAction.RATE_CREATED else FinancialAuditAction.RATE_UPDATED,
                    targetType = "ACTIVITY_RATE",
                    targetId = entity.id,
                    memberId = null,
                    projectId = entity.projectId,
                    amountIrr = unitRateIrr,
                    summary = "${entity.activityName} ($unitRateIrr IRR / ${entity.defaultUnit})",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = todayJalali
                )
            )
            entity
        }
    }

    suspend fun toggleRateActive(rateId: String, isActive: Boolean) {
        val existing = financialDao.getRateById(rateId) ?: return
        val now = System.currentTimeMillis()
        val todayJalali = JalaliDateUtil.formatJalali(now, false)
        database.withTransaction {
            financialDao.upsertRate(existing.copy(isActive = isActive, updatedAtEpochMillis = now))
            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = FinancialAuditAction.RATE_UPDATED,
                    targetType = "ACTIVITY_RATE",
                    targetId = existing.id,
                    memberId = null,
                    projectId = existing.projectId,
                    amountIrr = existing.unitRateIrr,
                    summary = "${existing.activityName}: active=$isActive",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = todayJalali
                )
            )
        }
    }

    fun observeEligibleCompletedSources(): Flow<List<EligibleWorkSourceItem>> {
        val coreEntitiesFlow = combine(
            taskDao.observeAllTasks(),
            contentDao.observeAllStages(),
            contentDao.observeAllContentItems(),
            projectDao.observeAllProjects(),
            teamMemberDao.observeAllMembers()
        ) { tasks, stages, contents, projects, members ->
            SourceBundle(tasks, stages, contents, projects, members)
        }

        return combine(
            coreEntitiesFlow,
            financialDao.observeAllWorkRecords()
        ) { bundle, existingWork ->
            val linkedTaskIds = existingWork.mapNotNull { it.taskId }.toSet()
            val linkedStageIds = existingWork.mapNotNull { it.stageId }.toSet()
            val projectMap = bundle.projects.associateBy { it.id }
            val memberMap = bundle.members.associateBy { it.id }
            val contentMap = bundle.contents.associateBy { it.id }
            val stageMap = bundle.stages.associateBy { it.id }

            val taskItems = bundle.tasks
                .filter { task ->
                    task.status == TaskStatus.COMPLETED &&
                        task.assignedMemberId != null &&
                        task.id !in linkedTaskIds &&
                        (task.stageId == null || task.stageId !in linkedStageIds)
                }
                .map { task ->
                    val content = task.contentItemId?.let(contentMap::get)
                    val stage = task.stageId?.let(stageMap::get)
                    val completionMs = task.actualCompletionEpochMillis ?: task.updatedAtEpochMillis
                    val completionJalali = task.actualCompletionJalali
                        ?: JalaliDateUtil.formatJalali(completionMs, false)
                    EligibleWorkSourceItem(
                        sourceType = WorkSourceType.TASK,
                        sourceId = task.id,
                        title = task.title,
                        member = task.assignedMemberId?.let(memberMap::get),
                        project = (task.projectId ?: content?.projectId)?.let(projectMap::get),
                        contentItem = content,
                        completedDateEpochMillis = completionMs,
                        completedDateJalali = completionJalali,
                        suggestedCategoryKey = suggestCategoryKey(stage?.stageName ?: task.title, task.category),
                        suggestedQuantity = stage?.activityQuantity?.roundToLong()?.coerceAtLeast(1L) ?: 1L,
                        plannedFeeHintIrr = stage?.plannedFeeIrr
                    )
                }

            val taskStageIds = bundle.tasks.mapNotNull { it.stageId }.toSet()
            val stageItems = bundle.stages
                .filter { stage ->
                    (stage.status == ProductionStageStatus.COMPLETED || stage.status == ProductionStageStatus.APPROVED) &&
                        stage.assignedMemberId != null &&
                        stage.id !in linkedStageIds &&
                        stage.id !in taskStageIds
                }
                .map { stage ->
                    val content = contentMap[stage.contentItemId]
                    val completionMs = stage.actualCompletionEpochMillis ?: stage.updatedAtEpochMillis
                    val completionJalali = stage.actualCompletionJalali
                        ?: JalaliDateUtil.formatJalali(completionMs, false)
                    EligibleWorkSourceItem(
                        sourceType = WorkSourceType.PRODUCTION_STAGE,
                        sourceId = stage.id,
                        title = buildString {
                            append(stage.stageName)
                            if (content != null) append(" • ${content.title}")
                        },
                        member = stage.assignedMemberId?.let(memberMap::get),
                        project = content?.projectId?.let(projectMap::get),
                        contentItem = content,
                        completedDateEpochMillis = completionMs,
                        completedDateJalali = completionJalali,
                        suggestedCategoryKey = suggestCategoryKey(stage.stageName, null),
                        suggestedQuantity = stage.activityQuantity.roundToLong().coerceAtLeast(1L),
                        plannedFeeHintIrr = stage.plannedFeeIrr
                    )
                }

            (taskItems + stageItems).sortedByDescending { it.completedDateEpochMillis }
        }
    }

    fun observeAllWorkRecordsWithDetails(): Flow<List<WorkRecordWithDetails>> {
        val workAndFinanceFlow = combine(
            financialDao.observeAllWorkRecords(),
            financialDao.observeAllFinancialRecords(),
            financialDao.observeAllAllocations()
        ) { works, payments, allocations ->
            Triple(works, payments, allocations)
        }
        val refsFlow = combine(
            teamMemberDao.observeAllMembers(),
            projectDao.observeAllProjects(),
            taskDao.observeAllTasks(),
            contentDao.observeAllStages(),
            contentDao.observeAllContentItems()
        ) { members, projects, tasks, stages, contents ->
            RefBundle(members, projects, tasks, stages, contents)
        }

        return combine(workAndFinanceFlow, refsFlow) { (works, payments, allocations), refs ->
            val paymentMap = payments.associateBy { it.id }
            val memberMap = refs.members.associateBy { it.id }
            val projectMap = refs.projects.associateBy { it.id }
            val taskMap = refs.tasks.associateBy { it.id }
            val stageMap = refs.stages.associateBy { it.id }
            val contentMap = refs.contents.associateBy { it.id }

            works.map { work ->
                val task = work.taskId?.let(taskMap::get)
                val stage = work.stageId?.let(stageMap::get)
                val allocated = FinancialMath.activeAllocatedForWork(work.id, allocations, paymentMap)
                val remaining = FinancialMath.remainingPayableForWork(work, allocations, paymentMap)
                val reopenedTask = work.approvalStatus == WorkApprovalStatus.APPROVED && task != null && (
                    task.status != TaskStatus.COMPLETED ||
                        (work.approvedAtEpochMillis != null && task.updatedAtEpochMillis > work.approvedAtEpochMillis + 1_000L)
                    )
                val reopenedStage = work.approvalStatus == WorkApprovalStatus.APPROVED && stage != null && (
                    (stage.status != ProductionStageStatus.COMPLETED && stage.status != ProductionStageStatus.APPROVED) ||
                        (work.approvedAtEpochMillis != null && stage.updatedAtEpochMillis > work.approvedAtEpochMillis + 1_000L)
                    )

                WorkRecordWithDetails(
                    record = work,
                    member = memberMap[work.memberId],
                    project = work.projectId?.let(projectMap::get),
                    task = task,
                    stage = stage,
                    contentItem = work.contentItemId?.let(contentMap::get),
                    allocatedPaidIrr = allocated,
                    remainingPayableIrr = remaining,
                    sourceReopenedAfterApproval = reopenedTask || reopenedStage
                )
            }
        }
    }

    suspend fun createManualWorkRecord(
        memberId: String,
        projectId: String?,
        activityName: String,
        categoryKey: String,
        categoryLabel: String,
        workDescription: String,
        workDateEpochMillis: Long,
        quantity: Long,
        unitName: String,
        unitRateIrr: Long,
        appliedRateId: String? = null,
        rateOverriddenManually: Boolean = false,
        submitImmediately: Boolean = true,
        notes: String = ""
    ): ApprovedWorkRecordEntity {
        require(memberId.isNotBlank()) { "Team member is required" }
        val cleanActivity = activityName.trim()
        require(cleanActivity.isNotBlank()) { "Activity name cannot be blank" }
        val cleanUnit = unitName.trim().ifBlank { "unit" }
        val total = FinancialMath.safeMultiply(quantity, unitRateIrr)
        val now = System.currentTimeMillis()
        val workJalali = JalaliDateUtil.formatJalali(workDateEpochMillis, false)
        val todayJalali = JalaliDateUtil.formatJalali(now, false)
        val initialStatus = if (submitImmediately) {
            WorkApprovalStatus.PENDING_APPROVAL
        } else {
            WorkApprovalStatus.DRAFT
        }

        return database.withTransaction {
            val member = teamMemberDao.getMemberById(memberId)
                ?: throw IllegalArgumentException("Team member not found")
            if (!projectId.isNullOrBlank()) {
                projectDao.getProjectById(projectId)
                    ?: throw IllegalArgumentException("Project not found")
            }

            val entity = ApprovedWorkRecordEntity(
                id = UUID.randomUUID().toString(),
                sourceType = WorkSourceType.MANUAL,
                taskId = null,
                stageId = null,
                contentItemId = null,
                projectId = projectId?.takeIf { it.isNotBlank() },
                memberId = member.id,
                activityName = cleanActivity,
                categoryKey = categoryKey,
                categoryLabel = categoryLabel.trim().ifBlank { categoryKey },
                workDescription = workDescription.trim(),
                workDateEpochMillis = workDateEpochMillis,
                workDateJalali = workJalali,
                quantity = quantity,
                unitName = cleanUnit,
                unitRateIrr = unitRateIrr,
                totalAmountIrr = total,
                appliedRateId = appliedRateId,
                rateOverriddenManually = rateOverriddenManually,
                approvalStatus = initialStatus,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now,
                notes = notes.trim()
            )
            financialDao.upsertWorkRecord(entity)
            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = if (submitImmediately) {
                        FinancialAuditAction.WORK_SUBMITTED_FOR_APPROVAL
                    } else {
                        FinancialAuditAction.WORK_DRAFT_CREATED
                    },
                    targetType = "WORK_RECORD",
                    targetId = entity.id,
                    memberId = entity.memberId,
                    projectId = entity.projectId,
                    amountIrr = entity.totalAmountIrr,
                    summary = "${entity.activityName} • $quantity × $unitRateIrr = $total IRR",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = todayJalali
                )
            )
            entity
        }
    }

    suspend fun createDraftFromTask(
        taskId: String,
        submitForApproval: Boolean = true
    ): ApprovedWorkRecordEntity {
        val now = System.currentTimeMillis()
        val todayJalali = JalaliDateUtil.formatJalali(now, false)

        return database.withTransaction {
            val task = taskDao.getTaskById(taskId)
                ?: throw IllegalArgumentException("Task not found")
            require(task.status == TaskStatus.COMPLETED) {
                "Only completed tasks can generate financial work records"
            }
            val memberId = task.assignedMemberId
                ?: throw IllegalArgumentException("Task must have an assigned employee")

            if (financialDao.getWorkRecordByTaskId(task.id) != null) {
                throw IllegalStateException("A work record already exists for this task")
            }
            if (task.stageId != null && financialDao.getWorkRecordByStageId(task.stageId) != null) {
                throw IllegalStateException("A work record already exists for the linked production stage")
            }

            val stage = task.stageId?.let { contentDao.getStageById(it) }
            val content = task.contentItemId?.let { contentDao.getContentById(it) }
            val projectId = task.projectId ?: content?.projectId
            val workEpoch = task.actualCompletionEpochMillis ?: now
            val workJalali = task.actualCompletionJalali ?: JalaliDateUtil.formatJalali(workEpoch, false)

            val categoryKey = suggestCategoryKey(stage?.stageName ?: task.title, task.category)
            val categories = financialDao.getAllCategoriesOnce()
            val categoryLabel = categories.firstOrNull { it.key == categoryKey }?.nameFa ?: categoryKey

            val rates = financialDao.getAllRatesOnce()
            val matchedRate = FinancialMath.resolveApplicableRate(rates, categoryKey, projectId, workJalali)
            val quantity = stage?.activityQuantity?.roundToLong()?.coerceAtLeast(1L) ?: 1L
            val unitName = matchedRate?.defaultUnit ?: "unit"
            val unitRateIrr = matchedRate?.unitRateIrr ?: (stage?.plannedFeeIrr ?: 0L).coerceAtLeast(0L)
            val total = FinancialMath.safeMultiply(quantity, unitRateIrr)

            val entity = ApprovedWorkRecordEntity(
                id = UUID.randomUUID().toString(),
                sourceType = WorkSourceType.TASK,
                taskId = task.id,
                stageId = stage?.id,
                contentItemId = content?.id ?: task.contentItemId,
                projectId = projectId,
                memberId = memberId,
                activityName = task.title,
                categoryKey = categoryKey,
                categoryLabel = matchedRate?.categoryLabel ?: categoryLabel,
                workDescription = task.description,
                workDateEpochMillis = workEpoch,
                workDateJalali = workJalali,
                quantity = quantity,
                unitName = unitName,
                unitRateIrr = unitRateIrr,
                totalAmountIrr = total,
                appliedRateId = matchedRate?.id,
                rateOverriddenManually = matchedRate == null && stage?.plannedFeeIrr != null,
                approvalStatus = if (submitForApproval) WorkApprovalStatus.PENDING_APPROVAL else WorkApprovalStatus.DRAFT,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now,
                notes = task.internalNotes
            )
            financialDao.upsertWorkRecord(entity)
            if (stage != null) {
                contentDao.upsertStage(stage.copy(preparedForApproval = true))
            }
            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = if (submitForApproval) {
                        FinancialAuditAction.WORK_SUBMITTED_FOR_APPROVAL
                    } else {
                        FinancialAuditAction.WORK_DRAFT_CREATED
                    },
                    targetType = "WORK_RECORD",
                    targetId = entity.id,
                    memberId = entity.memberId,
                    projectId = entity.projectId,
                    amountIrr = entity.totalAmountIrr,
                    summary = "Task work draft: ${entity.activityName}",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = todayJalali
                )
            )
            entity
        }
    }

    suspend fun createDraftFromStage(
        stageId: String,
        submitForApproval: Boolean = true
    ): ApprovedWorkRecordEntity {
        val now = System.currentTimeMillis()
        val todayJalali = JalaliDateUtil.formatJalali(now, false)

        return database.withTransaction {
            val stage = contentDao.getStageById(stageId)
                ?: throw IllegalArgumentException("Production stage not found")
            require(
                stage.status == ProductionStageStatus.COMPLETED ||
                    stage.status == ProductionStageStatus.APPROVED
            ) {
                "Only completed production stages can generate financial work records"
            }
            val memberId = stage.assignedMemberId
                ?: throw IllegalArgumentException("Production stage must have an assigned employee")

            if (financialDao.getWorkRecordByStageId(stage.id) != null) {
                throw IllegalStateException("A work record already exists for this stage")
            }
            val linkedTask = taskDao.getTaskByStageId(stage.id)
            if (linkedTask != null && financialDao.getWorkRecordByTaskId(linkedTask.id) != null) {
                throw IllegalStateException("A work record already exists for the linked task")
            }

            val content = contentDao.getContentById(stage.contentItemId)
            val projectId = content?.projectId
            val workEpoch = stage.actualCompletionEpochMillis ?: now
            val workJalali = stage.actualCompletionJalali ?: JalaliDateUtil.formatJalali(workEpoch, false)

            val categoryKey = suggestCategoryKey(stage.stageName, null)
            val categories = financialDao.getAllCategoriesOnce()
            val categoryLabel = categories.firstOrNull { it.key == categoryKey }?.nameFa ?: categoryKey

            val rates = financialDao.getAllRatesOnce()
            val matchedRate = FinancialMath.resolveApplicableRate(rates, categoryKey, projectId, workJalali)
            val quantity = stage.activityQuantity.roundToLong().coerceAtLeast(1L)
            val unitName = matchedRate?.defaultUnit ?: "unit"
            val unitRateIrr = matchedRate?.unitRateIrr ?: (stage.plannedFeeIrr ?: 0L).coerceAtLeast(0L)
            val total = FinancialMath.safeMultiply(quantity, unitRateIrr)

            val entity = ApprovedWorkRecordEntity(
                id = UUID.randomUUID().toString(),
                sourceType = WorkSourceType.PRODUCTION_STAGE,
                taskId = linkedTask?.id,
                stageId = stage.id,
                contentItemId = content?.id,
                projectId = projectId,
                memberId = memberId,
                activityName = buildString {
                    append(stage.stageName)
                    if (content != null) append(" • ${content.title}")
                },
                categoryKey = categoryKey,
                categoryLabel = matchedRate?.categoryLabel ?: categoryLabel,
                workDescription = stage.notes,
                workDateEpochMillis = workEpoch,
                workDateJalali = workJalali,
                quantity = quantity,
                unitName = unitName,
                unitRateIrr = unitRateIrr,
                totalAmountIrr = total,
                appliedRateId = matchedRate?.id,
                rateOverriddenManually = matchedRate == null && stage.plannedFeeIrr != null,
                approvalStatus = if (submitForApproval) WorkApprovalStatus.PENDING_APPROVAL else WorkApprovalStatus.DRAFT,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now,
                notes = stage.notes
            )
            financialDao.upsertWorkRecord(entity)
            contentDao.upsertStage(stage.copy(preparedForApproval = true))
            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = if (submitForApproval) {
                        FinancialAuditAction.WORK_SUBMITTED_FOR_APPROVAL
                    } else {
                        FinancialAuditAction.WORK_DRAFT_CREATED
                    },
                    targetType = "WORK_RECORD",
                    targetId = entity.id,
                    memberId = entity.memberId,
                    projectId = entity.projectId,
                    amountIrr = entity.totalAmountIrr,
                    summary = "Stage work draft: ${entity.activityName}",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = todayJalali
                )
            )
            entity
        }
    }

    suspend fun updateEditableWorkRecord(
        workId: String,
        memberId: String,
        projectId: String?,
        activityName: String,
        categoryKey: String,
        categoryLabel: String,
        workDescription: String,
        workDateEpochMillis: Long,
        quantity: Long,
        unitName: String,
        unitRateIrr: Long,
        appliedRateId: String?,
        rateOverriddenManually: Boolean,
        notes: String
    ) {
        val now = System.currentTimeMillis()
        val total = FinancialMath.safeMultiply(quantity, unitRateIrr)
        val cleanName = activityName.trim()
        require(cleanName.isNotBlank()) { "Activity name cannot be blank" }

        database.withTransaction {
            val existing = financialDao.getWorkRecordById(workId)
                ?: throw IllegalArgumentException("Work record not found")
            require(
                existing.approvalStatus == WorkApprovalStatus.DRAFT ||
                    existing.approvalStatus == WorkApprovalStatus.PENDING_APPROVAL ||
                    existing.approvalStatus == WorkApprovalStatus.REJECTED
            ) {
                "Approved or reversed work records cannot be edited directly"
            }

            val updatedStatus = if (existing.approvalStatus == WorkApprovalStatus.REJECTED) {
                WorkApprovalStatus.PENDING_APPROVAL
            } else {
                existing.approvalStatus
            }

            val updated = existing.copy(
                memberId = memberId,
                projectId = projectId?.takeIf { it.isNotBlank() },
                activityName = cleanName,
                categoryKey = categoryKey,
                categoryLabel = categoryLabel.trim().ifBlank { categoryKey },
                workDescription = workDescription.trim(),
                workDateEpochMillis = workDateEpochMillis,
                workDateJalali = JalaliDateUtil.formatJalali(workDateEpochMillis, false),
                quantity = quantity,
                unitName = unitName.trim().ifBlank { "unit" },
                unitRateIrr = unitRateIrr,
                totalAmountIrr = total,
                appliedRateId = appliedRateId,
                rateOverriddenManually = rateOverriddenManually,
                approvalStatus = updatedStatus,
                rejectionReason = if (existing.approvalStatus == WorkApprovalStatus.REJECTED) "" else existing.rejectionReason,
                updatedAtEpochMillis = now,
                notes = notes.trim()
            )
            financialDao.upsertWorkRecord(updated)
            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = FinancialAuditAction.WORK_CORRECTED,
                    targetType = "WORK_RECORD",
                    targetId = updated.id,
                    memberId = updated.memberId,
                    projectId = updated.projectId,
                    amountIrr = updated.totalAmountIrr,
                    summary = "Updated work draft: ${updated.activityName} ($total IRR)",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = JalaliDateUtil.formatJalali(now, false)
                )
            )
        }
    }

    suspend fun submitForApproval(workId: String) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val existing = financialDao.getWorkRecordById(workId)
                ?: throw IllegalArgumentException("Work record not found")
            require(
                existing.approvalStatus == WorkApprovalStatus.DRAFT ||
                    existing.approvalStatus == WorkApprovalStatus.REJECTED
            ) {
                "Only draft or rejected records can be submitted for approval"
            }
            financialDao.upsertWorkRecord(
                existing.copy(
                    approvalStatus = WorkApprovalStatus.PENDING_APPROVAL,
                    rejectionReason = "",
                    updatedAtEpochMillis = now
                )
            )
            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = FinancialAuditAction.WORK_SUBMITTED_FOR_APPROVAL,
                    targetType = "WORK_RECORD",
                    targetId = existing.id,
                    memberId = existing.memberId,
                    projectId = existing.projectId,
                    amountIrr = existing.totalAmountIrr,
                    summary = "Submitted for approval: ${existing.activityName}",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = JalaliDateUtil.formatJalali(now, false)
                )
            )
        }
    }

    suspend fun approveWorkRecord(workId: String, adminNote: String = "") {
        val now = System.currentTimeMillis()
        val todayJalali = JalaliDateUtil.formatJalali(now, false)

        database.withTransaction {
            val existing = financialDao.getWorkRecordById(workId)
                ?: throw IllegalArgumentException("Work record not found")
            require(
                existing.approvalStatus == WorkApprovalStatus.DRAFT ||
                    existing.approvalStatus == WorkApprovalStatus.PENDING_APPROVAL
            ) {
                "Only draft or pending work records can be approved"
            }
            val verifiedTotal = FinancialMath.safeMultiply(existing.quantity, existing.unitRateIrr)
            val combinedNotes = listOf(existing.notes, adminNote.trim())
                .filter { it.isNotBlank() }
                .joinToString("\n")

            val approved = existing.copy(
                totalAmountIrr = verifiedTotal,
                approvalStatus = WorkApprovalStatus.APPROVED,
                approvedAtEpochMillis = now,
                approvedAtJalali = todayJalali,
                updatedAtEpochMillis = now,
                rejectionReason = "",
                notes = combinedNotes
            )
            financialDao.upsertWorkRecord(approved)

            // Sync PlannedTaskEntity approval flags without advancing updatedAtEpochMillis past approvedAtEpochMillis
            existing.taskId?.let { taskId ->
                taskDao.getTaskById(taskId)?.let { task ->
                    taskDao.upsertTask(
                        task.copy(
                            approvalStatus = ApprovalStatus.APPROVED,
                            approvedAtEpochMillis = now
                        )
                    )
                }
            }

            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = FinancialAuditAction.WORK_APPROVED,
                    targetType = "WORK_RECORD",
                    targetId = approved.id,
                    memberId = approved.memberId,
                    projectId = approved.projectId,
                    amountIrr = approved.totalAmountIrr,
                    summary = "Approved: ${approved.activityName} ($verifiedTotal IRR)",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = todayJalali
                )
            )
        }
    }

    suspend fun rejectWorkRecord(workId: String, reason: String) {
        val cleanReason = reason.trim()
        require(cleanReason.isNotBlank()) { "Rejection reason is required" }
        val now = System.currentTimeMillis()
        val todayJalali = JalaliDateUtil.formatJalali(now, false)

        database.withTransaction {
            val existing = financialDao.getWorkRecordById(workId)
                ?: throw IllegalArgumentException("Work record not found")
            require(
                existing.approvalStatus == WorkApprovalStatus.DRAFT ||
                    existing.approvalStatus == WorkApprovalStatus.PENDING_APPROVAL
            ) {
                "Only draft or pending work records can be rejected"
            }

            financialDao.upsertWorkRecord(
                existing.copy(
                    approvalStatus = WorkApprovalStatus.REJECTED,
                    rejectionReason = cleanReason,
                    updatedAtEpochMillis = now
                )
            )
            existing.taskId?.let { taskId ->
                taskDao.getTaskById(taskId)?.let { task ->
                    taskDao.upsertTask(
                        task.copy(
                            approvalStatus = ApprovalStatus.REVISION_REQUIRED,
                            approvedAtEpochMillis = null
                        )
                    )
                }
            }
            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = FinancialAuditAction.WORK_REJECTED,
                    targetType = "WORK_RECORD",
                    targetId = existing.id,
                    memberId = existing.memberId,
                    projectId = existing.projectId,
                    amountIrr = existing.totalAmountIrr,
                    summary = "Rejected: ${existing.activityName} ($cleanReason)",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = todayJalali
                )
            )
        }
    }

    suspend fun reverseOrCorrectWorkRecord(
        workId: String,
        reason: String,
        createReplacementDraft: Boolean
    ): ApprovedWorkRecordEntity? {
        val cleanReason = reason.trim()
        require(cleanReason.isNotBlank()) { "Reversal reason is required" }
        val now = System.currentTimeMillis()
        val todayJalali = JalaliDateUtil.formatJalali(now, false)

        return database.withTransaction {
            val existing = financialDao.getWorkRecordById(workId)
                ?: throw IllegalArgumentException("Work record not found")
            require(existing.approvalStatus == WorkApprovalStatus.APPROVED) {
                "Only approved work records can be reversed"
            }

            val allocations = financialDao.getActiveAllocationsForWorkOnce(workId)
            val payments = financialDao.getAllFinancialRecordsOnce().associateBy { it.id }
            val activeAllocated = FinancialMath.activeAllocatedForWork(workId, allocations, payments)
            if (activeAllocated > 0L) {
                throw IllegalStateException(
                    "Cannot reverse work record with active payment allocations ($activeAllocated IRR); reverse linked payments first"
                )
            }

            val replacementId = if (createReplacementDraft) UUID.randomUUID().toString() else null
            val reversedNotes = buildString {
                if (existing.notes.isNotBlank()) {
                    append(existing.notes)
                    append("\n")
                }
                append("REVERSED ($todayJalali): $cleanReason")
            }

            // If creating a replacement draft, transfer unique taskId/stageId linkage to the replacement
            financialDao.upsertWorkRecord(
                existing.copy(
                    taskId = if (createReplacementDraft) null else existing.taskId,
                    stageId = if (createReplacementDraft) null else existing.stageId,
                    approvalStatus = WorkApprovalStatus.REVERSED,
                    reversedByRecordId = replacementId,
                    rejectionReason = cleanReason,
                    updatedAtEpochMillis = now,
                    notes = reversedNotes
                )
            )

            existing.taskId?.let { taskId ->
                taskDao.getTaskById(taskId)?.let { task ->
                    taskDao.upsertTask(
                        task.copy(
                            approvalStatus = ApprovalStatus.REVISION_REQUIRED,
                            approvedAtEpochMillis = null
                        )
                    )
                }
            }

            financialDao.insertAuditLog(
                FinancialAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = FinancialAuditAction.WORK_REVERSED,
                    targetType = "WORK_RECORD",
                    targetId = existing.id,
                    memberId = existing.memberId,
                    projectId = existing.projectId,
                    amountIrr = existing.totalAmountIrr,
                    summary = "Reversed: ${existing.activityName} ($cleanReason)",
                    occurredAtEpochMillis = now,
                    occurredAtJalali = todayJalali
                )
            )

            if (createReplacementDraft && replacementId != null) {
                val replacement = existing.copy(
                    id = replacementId,
                    approvalStatus = WorkApprovalStatus.DRAFT,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now,
                    approvedAtEpochMillis = null,
                    approvedAtJalali = null,
                    rejectionReason = "",
                    reversedByRecordId = null,
                    notes = "Correction draft for ${existing.id}: $cleanReason"
                )
                financialDao.upsertWorkRecord(replacement)
                financialDao.insertAuditLog(
                    FinancialAuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        action = FinancialAuditAction.WORK_CORRECTED,
                        targetType = "WORK_RECORD",
                        targetId = replacement.id,
                        memberId = replacement.memberId,
                        projectId = replacement.projectId,
                        amountIrr = replacement.totalAmountIrr,
                        summary = "Created correction draft for ${existing.activityName}",
                        occurredAtEpochMillis = now,
                        occurredAtJalali = todayJalali
                    )
                )
                replacement
            } else {
                null
            }
        }
    }

    fun suggestCategoryKey(titleOrStage: String?, taskCategory: TaskCategory?): String {
        val text = (titleOrStage ?: "").lowercase()
        return when {
            text.contains("ایده") || text.contains("idea") -> ActivityCategory.IDEA_DEVELOPMENT.name
            text.contains("سناریو") || text.contains("اسکریپت") || text.contains("script") -> ActivityCategory.SCRIPTWRITING.name
            text.contains("فیلم") || text.contains("ضبط") || text.contains("film") || text.contains("shoot") -> ActivityCategory.FILMING.name
            text.contains("تدوین") || text.contains("ادیت") || text.contains("edit") -> ActivityCategory.EDITING.name
            text.contains("پس‌تولید") || text.contains("پس تولید") || text.contains("رنگ") || text.contains("صدا") || text.contains("post") -> ActivityCategory.POST_PRODUCTION.name
            text.contains("کاور") || text.contains("cover") || text.contains("thumbnail") -> ActivityCategory.COVER_DESIGN.name
            text.contains("عکاس") || text.contains("photo") -> ActivityCategory.PHOTOGRAPHY.name
            text.contains("گرافیک") || text.contains("پوستر") || text.contains("graphic") -> ActivityCategory.GRAPHIC_DESIGN.name
            text.contains("انتشار") || text.contains("publish") -> ActivityCategory.CONTENT_PUBLISHING.name
            taskCategory == TaskCategory.CREATIVE -> ActivityCategory.IDEA_DEVELOPMENT.name
            else -> ActivityCategory.OTHER_CUSTOM.name
        }
    }

    private data class SourceBundle(
        val tasks: List<com.example.data.local.entity.PlannedTaskEntity>,
        val stages: List<com.example.data.local.entity.ProductionStageRecordEntity>,
        val contents: List<com.example.data.local.entity.ContentItemEntity>,
        val projects: List<com.example.data.local.entity.ProjectEntity>,
        val members: List<com.example.data.local.entity.TeamMemberEntity>
    )

    private data class RefBundle(
        val members: List<com.example.data.local.entity.TeamMemberEntity>,
        val projects: List<com.example.data.local.entity.ProjectEntity>,
        val tasks: List<com.example.data.local.entity.PlannedTaskEntity>,
        val stages: List<com.example.data.local.entity.ProductionStageRecordEntity>,
        val contents: List<com.example.data.local.entity.ContentItemEntity>
    )
}
