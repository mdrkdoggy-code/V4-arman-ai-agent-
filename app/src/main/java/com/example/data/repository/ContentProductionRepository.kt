package com.example.data.repository

import com.example.core.util.JalaliDateUtil
import com.example.data.local.dao.CalendarOccasionDao
import com.example.data.local.dao.CampaignDao
import com.example.data.local.dao.ContentProductionDao
import com.example.data.local.dao.FutureModuleDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.dao.TeamMemberDao
import com.example.data.local.entity.ContentItemEntity
import com.example.data.local.entity.CustomContentTypeEntity
import com.example.data.local.entity.EmployeeActivityLogEntity
import com.example.data.local.entity.ProductionStageRecordEntity
import com.example.data.local.entity.StageTemplateEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ContentItemWithDetails
import com.example.data.model.ContentStatus
import com.example.data.model.ProductionStageStatus
import com.example.data.model.StageWithAssignee
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

class ContentProductionRepository(
    private val contentDao: ContentProductionDao,
    private val projectDao: ProjectDao,
    private val teamMemberDao: TeamMemberDao,
    private val occasionDao: CalendarOccasionDao,
    private val campaignDao: CampaignDao,
    private val futureModuleDao: FutureModuleDao,
    private val taskRepository: TaskRepository? = null
) {
    fun observeAllContentTypes(): Flow<List<CustomContentTypeEntity>> = contentDao.observeAllContentTypes()

    fun observeStageTemplates(): Flow<List<StageTemplateEntity>> = contentDao.observeStageTemplates()

    fun observeContentWithDetails(): Flow<List<ContentItemWithDetails>> {
        return combine(
            contentDao.observeAllContentItems(),
            contentDao.observeAllStages(),
            projectDao.observeAllProjects(),
            teamMemberDao.observeAllMembers(),
            combine(
                occasionDao.observeAllOccasions(),
                campaignDao.observeAllCampaigns()
            ) { occasions, campaigns -> occasions to campaigns }
        ) { items, stages, projects, members, (occasions, campaigns) ->
            val projectMap = projects.associateBy { it.id }
            val memberMap = members.associateBy { it.id }
            val occasionMap = occasions.associateBy { it.id }
            val campaignMap = campaigns.associateBy { it.id }
            val stagesByContent = stages.groupBy { it.contentItemId }

            items.mapNotNull { item ->
                val project = projectMap[item.projectId] ?: return@mapNotNull null
                val mappedStages = stagesByContent[item.id].orEmpty()
                    .sortedBy { it.sequenceOrder }
                    .map { StageWithAssignee(it, it.assignedMemberId?.let(memberMap::get)) }
                ContentItemWithDetails(
                    item = item,
                    project = project,
                    stages = mappedStages,
                    occasion = item.occasionId?.let(occasionMap::get),
                    campaign = item.campaignId?.let(campaignMap::get)
                )
            }
        }
    }

    fun observeContentDetail(contentId: String): Flow<ContentItemWithDetails?> {
        return combine(
            contentDao.observeContentById(contentId),
            contentDao.observeStagesForContent(contentId),
            projectDao.observeAllProjects(),
            teamMemberDao.observeAllMembers(),
            combine(
                occasionDao.observeAllOccasions(),
                campaignDao.observeAllCampaigns()
            ) { occasions, campaigns -> occasions to campaigns }
        ) { item, stages, projects, members, (occasions, campaigns) ->
            if (item == null) return@combine null
            val project = projects.firstOrNull { it.id == item.projectId } ?: return@combine null
            val memberMap = members.associateBy { it.id }
            val mappedStages = stages.sortedBy { it.sequenceOrder }.map {
                StageWithAssignee(it, it.assignedMemberId?.let(memberMap::get))
            }
            ContentItemWithDetails(
                item = item,
                project = project,
                stages = mappedStages,
                occasion = item.occasionId?.let { id -> occasions.firstOrNull { it.id == id } },
                campaign = item.campaignId?.let { id -> campaigns.firstOrNull { it.id == id } }
            )
        }
    }

    suspend fun createContentItem(
        projectId: String,
        title: String,
        contentType: String,
        contentTypeId: String?,
        description: String,
        occasionId: String?,
        campaignId: String?,
        plannedProductionEpochMillis: Long?,
        plannedDeliveryEpochMillis: Long?,
        plannedPublicationEpochMillis: Long?,
        internalNotes: String,
        language: AppLanguage,
        populateDefaultStages: Boolean = true
    ): ContentItemEntity {
        val now = System.currentTimeMillis()
        val prodJalali = plannedProductionEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }
        val delivJalali = plannedDeliveryEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }
        val pubJalali = plannedPublicationEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }

        val templates = if (populateDefaultStages) {
            contentDao.getStageTemplatesOnce().filter { it.isEnabledForFutureContent }
        } else {
            emptyList()
        }
        val firstStageName = templates.firstOrNull()?.let {
            if (language == AppLanguage.FA) it.nameFa else it.nameEn
        }.orEmpty()

        val entity = ContentItemEntity(
            id = UUID.randomUUID().toString(),
            projectId = projectId,
            title = title.trim(),
            contentType = contentType.trim(),
            contentTypeId = contentTypeId,
            description = description.trim(),
            occasionId = occasionId,
            campaignId = campaignId,
            currentStage = firstStageName,
            status = ContentStatus.PLANNED,
            plannedDateEpochMillis = plannedProductionEpochMillis,
            plannedDateJalali = prodJalali,
            actualCompletionEpochMillis = null,
            actualCompletionJalali = null,
            plannedProductionEpochMillis = plannedProductionEpochMillis,
            plannedProductionJalali = prodJalali,
            plannedDeliveryEpochMillis = plannedDeliveryEpochMillis,
            plannedDeliveryJalali = delivJalali,
            plannedPublicationEpochMillis = plannedPublicationEpochMillis,
            plannedPublicationJalali = pubJalali,
            internalNotes = internalNotes.trim(),
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        contentDao.insertContentItem(entity)

        if (templates.isNotEmpty()) {
            val stages = templates.mapIndexed { idx, tpl ->
                ProductionStageRecordEntity(
                    id = UUID.randomUUID().toString(),
                    contentItemId = entity.id,
                    stageTemplateId = tpl.id,
                    stageName = if (language == AppLanguage.FA) tpl.nameFa else tpl.nameEn,
                    assignedMemberId = null,
                    sequenceOrder = idx + 1,
                    status = ProductionStageStatus.NOT_STARTED,
                    plannedStartDateEpochMillis = plannedProductionEpochMillis,
                    plannedStartDateJalali = prodJalali,
                    plannedDateEpochMillis = plannedDeliveryEpochMillis ?: plannedProductionEpochMillis,
                    plannedDateJalali = delivJalali ?: prodJalali,
                    plannedFeeIrr = tpl.defaultPlannedFeeIrr,
                    activityQuantity = 1.0,
                    isExtraActivity = false,
                    preparedForApproval = false,
                    updatedAtEpochMillis = now
                )
            }
            contentDao.upsertAllStages(stages)
        }
        return entity
    }

    /**
     * Updates content item metadata, planned dates, actual dates, and manual overall status.
     * Recording or changing actual dates NEVER overwrites planned dates.
     */
    suspend fun updateContentItem(
        contentId: String,
        projectId: String,
        title: String,
        contentType: String,
        contentTypeId: String?,
        description: String,
        occasionId: String?,
        campaignId: String?,
        status: ContentStatus,
        plannedProductionEpochMillis: Long?,
        plannedDeliveryEpochMillis: Long?,
        plannedPublicationEpochMillis: Long?,
        actualProductionEpochMillis: Long?,
        actualDeliveryEpochMillis: Long?,
        actualPublicationEpochMillis: Long?,
        internalNotes: String
    ) {
        val existing = contentDao.getContentById(contentId) ?: return
        val now = System.currentTimeMillis()
        val pProdJ = plannedProductionEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }
        val pDelivJ = plannedDeliveryEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }
        val pPubJ = plannedPublicationEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }
        val aProdJ = actualProductionEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }
        val aDelivJ = actualDeliveryEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }
        val aPubJ = actualPublicationEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }

        val updated = existing.copy(
            projectId = projectId,
            title = title.trim(),
            contentType = contentType.trim(),
            contentTypeId = contentTypeId,
            description = description.trim(),
            occasionId = occasionId,
            campaignId = campaignId,
            status = status,
            plannedDateEpochMillis = plannedProductionEpochMillis,
            plannedDateJalali = pProdJ,
            actualCompletionEpochMillis = actualProductionEpochMillis,
            actualCompletionJalali = aProdJ,
            plannedProductionEpochMillis = plannedProductionEpochMillis,
            plannedProductionJalali = pProdJ,
            plannedDeliveryEpochMillis = plannedDeliveryEpochMillis,
            plannedDeliveryJalali = pDelivJ,
            plannedPublicationEpochMillis = plannedPublicationEpochMillis,
            plannedPublicationJalali = pPubJ,
            actualProductionEpochMillis = actualProductionEpochMillis,
            actualProductionJalali = aProdJ,
            actualDeliveryEpochMillis = actualDeliveryEpochMillis,
            actualDeliveryJalali = aDelivJ,
            actualPublicationEpochMillis = actualPublicationEpochMillis,
            actualPublicationJalali = aPubJ,
            internalNotes = internalNotes.trim(),
            updatedAtEpochMillis = now
        )
        contentDao.updateContentItem(updated)
    }

    suspend fun rescheduleContentDates(
        contentId: String,
        plannedProductionEpochMillis: Long?,
        plannedDeliveryEpochMillis: Long?,
        plannedPublicationEpochMillis: Long?
    ) {
        val existing = contentDao.getContentById(contentId) ?: return
        val now = System.currentTimeMillis()
        val pProdJ = plannedProductionEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }
        val pDelivJ = plannedDeliveryEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }
        val pPubJ = plannedPublicationEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) }

        contentDao.updateContentItem(
            existing.copy(
                plannedDateEpochMillis = plannedProductionEpochMillis,
                plannedDateJalali = pProdJ,
                plannedProductionEpochMillis = plannedProductionEpochMillis,
                plannedProductionJalali = pProdJ,
                plannedDeliveryEpochMillis = plannedDeliveryEpochMillis,
                plannedDeliveryJalali = pDelivJ,
                plannedPublicationEpochMillis = plannedPublicationEpochMillis,
                plannedPublicationJalali = pPubJ,
                updatedAtEpochMillis = now
            )
        )
    }

    suspend fun updateContentStatus(contentId: String, status: ContentStatus) {
        contentDao.updateContentStatus(contentId, status, System.currentTimeMillis())
    }

    suspend fun deleteContentItem(contentId: String) {
        contentDao.deleteContentItem(contentId)
    }

    // Stage Management for Individual Content Items
    suspend fun addStageToContent(
        contentId: String,
        stageName: String,
        assignedMemberId: String?,
        plannedStartEpochMillis: Long?,
        plannedDeadlineEpochMillis: Long?,
        plannedFeeIrr: Long?,
        activityQuantity: Double,
        notes: String,
        isExtraActivity: Boolean
    ): ProductionStageRecordEntity {
        val existingStages = contentDao.getStagesForContentOnce(contentId)
        val nextOrder = (existingStages.maxOfOrNull { it.sequenceOrder } ?: 0) + 1
        val now = System.currentTimeMillis()
        val stage = ProductionStageRecordEntity(
            id = UUID.randomUUID().toString(),
            contentItemId = contentId,
            stageTemplateId = null,
            stageName = stageName.trim(),
            assignedMemberId = assignedMemberId,
            sequenceOrder = nextOrder,
            status = if (plannedDeadlineEpochMillis != null || assignedMemberId != null) {
                ProductionStageStatus.PLANNED
            } else {
                ProductionStageStatus.NOT_STARTED
            },
            plannedStartDateEpochMillis = plannedStartEpochMillis,
            plannedStartDateJalali = plannedStartEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) },
            plannedDateEpochMillis = plannedDeadlineEpochMillis,
            plannedDateJalali = plannedDeadlineEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) },
            notes = notes.trim(),
            plannedFeeIrr = plannedFeeIrr,
            activityQuantity = activityQuantity.coerceAtLeast(0.0),
            isExtraActivity = isExtraActivity,
            preparedForApproval = false,
            updatedAtEpochMillis = now
        )
        contentDao.upsertStage(stage)
        refreshCurrentStageLabel(contentId)
        logStageAssignmentIfMemberPresent(contentId, stage, "STAGE_ADDED")
        return stage
    }

    /**
     * Updates stage assignment, dates, status, notes, and snapshot fee.
     * Completing a stage does NOT automatically complete the content item
     * and does NOT create automatic financial or salary transactions.
     */
    suspend fun updateStage(
        stageId: String,
        stageName: String,
        assignedMemberId: String?,
        status: ProductionStageStatus,
        plannedStartEpochMillis: Long?,
        plannedDeadlineEpochMillis: Long?,
        actualCompletionEpochMillis: Long?,
        plannedFeeIrr: Long?,
        activityQuantity: Double,
        notes: String
    ) {
        val existing = contentDao.getStageById(stageId) ?: return
        val now = System.currentTimeMillis()
        val prepared = status == ProductionStageStatus.APPROVED || status == ProductionStageStatus.COMPLETED
        val updated = existing.copy(
            stageName = stageName.trim(),
            assignedMemberId = assignedMemberId,
            status = status,
            plannedStartDateEpochMillis = plannedStartEpochMillis,
            plannedStartDateJalali = plannedStartEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) },
            plannedDateEpochMillis = plannedDeadlineEpochMillis,
            plannedDateJalali = plannedDeadlineEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) },
            actualCompletionEpochMillis = actualCompletionEpochMillis,
            actualCompletionJalali = actualCompletionEpochMillis?.let { JalaliDateUtil.formatJalali(it, false) },
            plannedFeeIrr = plannedFeeIrr,
            activityQuantity = activityQuantity.coerceAtLeast(0.0),
            notes = notes.trim(),
            preparedForApproval = prepared,
            updatedAtEpochMillis = now
        )
        contentDao.upsertStage(updated)
        refreshCurrentStageLabel(existing.contentItemId)
        taskRepository?.createOrSyncTaskFromStage(updated)
        logStageAssignmentIfMemberPresent(existing.contentItemId, updated, "STAGE_UPDATED_${status.name}")
    }

    suspend fun moveStageOrder(contentId: String, stageId: String, moveUp: Boolean) {
        val stages = contentDao.getStagesForContentOnce(contentId).sortedBy { it.sequenceOrder }.toMutableList()
        val index = stages.indexOfFirst { it.id == stageId }
        if (index == -1) return
        val swapIndex = if (moveUp) index - 1 else index + 1
        if (swapIndex !in stages.indices) return

        val temp = stages[index]
        stages[index] = stages[swapIndex]
        stages[swapIndex] = temp

        val now = System.currentTimeMillis()
        val reordered = stages.mapIndexed { idx, s ->
            s.copy(sequenceOrder = idx + 1, updatedAtEpochMillis = now)
        }
        contentDao.upsertAllStages(reordered)
        refreshCurrentStageLabel(contentId)
    }

    suspend fun deleteStage(contentId: String, stageId: String) {
        contentDao.deleteStage(stageId)
        refreshCurrentStageLabel(contentId)
    }

    private suspend fun refreshCurrentStageLabel(contentId: String) {
        val content = contentDao.getContentById(contentId) ?: return
        val stages = contentDao.getStagesForContentOnce(contentId).sortedBy { it.sequenceOrder }
        val activeStage = stages.firstOrNull {
            it.status in setOf(
                ProductionStageStatus.IN_PROGRESS,
                ProductionStageStatus.WAITING_FOR_REVIEW,
                ProductionStageStatus.PLANNED,
                ProductionStageStatus.NOT_STARTED,
                ProductionStageStatus.REJECTED
            )
        } ?: stages.lastOrNull()
        contentDao.updateCurrentStageLabel(
            contentId = contentId,
            currentStage = activeStage?.stageName.orEmpty(),
            updatedAt = System.currentTimeMillis()
        )
    }

    private suspend fun logStageAssignmentIfMemberPresent(
        contentId: String,
        stage: ProductionStageRecordEntity,
        actionType: String
    ) {
        val memberId = stage.assignedMemberId ?: return
        val content = contentDao.getContentById(contentId)
        val now = System.currentTimeMillis()
        futureModuleDao.insertActivityLog(
            EmployeeActivityLogEntity(
                id = UUID.randomUUID().toString(),
                memberId = memberId,
                projectId = content?.projectId,
                actionType = actionType,
                summary = "${content?.title.orEmpty()} — ${stage.stageName}",
                occurredAtEpochMillis = now,
                occurredAtJalali = JalaliDateUtil.formatJalali(now, false)
            )
        )
    }

    // Custom Content Types
    suspend fun addCustomContentType(nameFa: String, nameEn: String): CustomContentTypeEntity {
        val entity = CustomContentTypeEntity(
            id = UUID.randomUUID().toString(),
            nameFa = nameFa.trim(),
            nameEn = nameEn.trim().ifEmpty { nameFa.trim() },
            isBuiltIn = false,
            isActive = true,
            createdAtEpochMillis = System.currentTimeMillis()
        )
        contentDao.upsertContentType(entity)
        return entity
    }

    // Stage Templates Management
    suspend fun addStageTemplate(
        nameFa: String,
        nameEn: String,
        defaultPlannedFeeIrr: Long?
    ): StageTemplateEntity {
        val existing = contentDao.getStageTemplatesOnce()
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1
        val tpl = StageTemplateEntity(
            id = UUID.randomUUID().toString(),
            nameFa = nameFa.trim(),
            nameEn = nameEn.trim().ifEmpty { nameFa.trim() },
            sortOrder = nextOrder,
            isBuiltIn = false,
            isEnabledForFutureContent = true,
            defaultPlannedFeeIrr = defaultPlannedFeeIrr,
            updatedAtEpochMillis = System.currentTimeMillis()
        )
        contentDao.upsertStageTemplate(tpl)
        return tpl
    }

    suspend fun updateStageTemplate(
        templateId: String,
        nameFa: String,
        nameEn: String,
        isEnabledForFutureContent: Boolean,
        defaultPlannedFeeIrr: Long?
    ) {
        val existing = contentDao.getStageTemplatesOnce().firstOrNull { it.id == templateId } ?: return
        contentDao.upsertStageTemplate(
            existing.copy(
                nameFa = nameFa.trim(),
                nameEn = nameEn.trim().ifEmpty { nameFa.trim() },
                isEnabledForFutureContent = isEnabledForFutureContent,
                defaultPlannedFeeIrr = defaultPlannedFeeIrr,
                updatedAtEpochMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun moveStageTemplateOrder(templateId: String, moveUp: Boolean) {
        val list = contentDao.getStageTemplatesOnce().sortedBy { it.sortOrder }.toMutableList()
        val idx = list.indexOfFirst { it.id == templateId }
        if (idx == -1) return
        val swap = if (moveUp) idx - 1 else idx + 1
        if (swap !in list.indices) return
        val tmp = list[idx]
        list[idx] = list[swap]
        list[swap] = tmp
        val now = System.currentTimeMillis()
        contentDao.upsertAllStageTemplates(
            list.mapIndexed { i, item -> item.copy(sortOrder = i + 1, updatedAtEpochMillis = now) }
        )
    }
}
