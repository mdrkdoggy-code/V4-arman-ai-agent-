package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.CustomContentTypeEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.StageTemplateEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ContentItemWithDetails
import com.example.data.model.ContentStatus
import com.example.data.model.ProductionStageStatus
import com.example.data.repository.CalendarOccasionRepository
import com.example.data.repository.CampaignRepository
import com.example.data.repository.ContentProductionRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.TeamRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ContentProductionUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val selectedProjectId: String? = null,
    val selectedStatus: ContentStatus? = null,
    val selectedContentType: String? = null,
    val selectedStageName: String? = null,
    val allItemsCount: Int = 0,
    val filteredItems: List<ContentItemWithDetails> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val members: List<TeamMemberEntity> = emptyList(),
    val contentTypes: List<CustomContentTypeEntity> = emptyList(),
    val stageTemplates: List<StageTemplateEntity> = emptyList(),
    val occasions: List<CalendarOccasionEntity> = emptyList(),
    val campaigns: List<CampaignEntity> = emptyList()
)

enum class ContentUiMessage {
    CONTENT_SAVED,
    CONTENT_DELETED,
    STAGE_SAVED,
    TEMPLATE_SAVED
}

class ContentProductionViewModel(
    private val contentRepository: ContentProductionRepository,
    projectRepository: ProjectRepository,
    teamRepository: TeamRepository,
    occasionRepository: CalendarOccasionRepository,
    campaignRepository: CampaignRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val projectFilter = MutableStateFlow<String?>(null)
    private val statusFilter = MutableStateFlow<ContentStatus?>(null)
    private val typeFilter = MutableStateFlow<String?>(null)
    private val stageFilter = MutableStateFlow<String?>(null)

    private val _messageEvent = MutableStateFlow<ContentUiMessage?>(null)
    val messageEvent: StateFlow<ContentUiMessage?> = _messageEvent.asStateFlow()

    private val filterFlow = combine(
        searchQuery,
        projectFilter,
        statusFilter,
        typeFilter,
        stageFilter
    ) { q, pid, st, tp, sg ->
        FilterParams(q, pid, st, tp, sg)
    }

    private val referenceCatalogFlow = combine(
        projectRepository.observeProjectsWithAssignments().map { list -> list.map { it.project } },
        teamRepository.observeAllMembers(),
        contentRepository.observeAllContentTypes(),
        contentRepository.observeStageTemplates(),
        combine(
            occasionRepository.observeAllOccasions(),
            campaignRepository.observeCampaignsWithDetails().map { list -> list.map { it.campaign } }
        ) { occasions, campaigns -> occasions to campaigns }
    ) { projects, members, types, templates, (occasions, campaigns) ->
        ReferenceCatalog(
            projects = projects,
            members = members,
            contentTypes = types,
            stageTemplates = templates,
            occasions = occasions,
            campaigns = campaigns
        )
    }

    val uiState: StateFlow<ContentProductionUiState> = combine(
        contentRepository.observeContentWithDetails(),
        filterFlow,
        referenceCatalogFlow
    ) { items, filters, catalog ->
        val query = filters.query.trim().lowercase()
        val filtered = items.filter { detail ->
            val matchesQuery = query.isEmpty() ||
                detail.item.title.lowercase().contains(query) ||
                detail.item.description.lowercase().contains(query) ||
                detail.item.contentType.lowercase().contains(query) ||
                detail.project.name.lowercase().contains(query) ||
                detail.stages.any {
                    it.stage.stageName.lowercase().contains(query) ||
                        it.assignee?.fullName?.lowercase()?.contains(query) == true
                }
            val matchesProject = filters.projectId == null || detail.item.projectId == filters.projectId
            val matchesStatus = filters.status == null || detail.item.status == filters.status
            val matchesType = filters.contentType == null || detail.item.contentType == filters.contentType
            val matchesStage = filters.stageName == null ||
                detail.stages.any { it.stage.stageName == filters.stageName }
            matchesQuery && matchesProject && matchesStatus && matchesType && matchesStage
        }

        ContentProductionUiState(
            isLoading = false,
            searchQuery = filters.query,
            selectedProjectId = filters.projectId,
            selectedStatus = filters.status,
            selectedContentType = filters.contentType,
            selectedStageName = filters.stageName,
            allItemsCount = items.size,
            filteredItems = filtered,
            projects = catalog.projects,
            members = catalog.members,
            contentTypes = catalog.contentTypes,
            stageTemplates = catalog.stageTemplates,
            occasions = catalog.occasions,
            campaigns = catalog.campaigns
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ContentProductionUiState()
    )

    fun observeContentDetail(contentId: String): Flow<ContentItemWithDetails?> =
        contentRepository.observeContentDetail(contentId)

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onProjectFilterChanged(projectId: String?) {
        projectFilter.value = projectId
    }

    fun onStatusFilterChanged(status: ContentStatus?) {
        statusFilter.value = status
    }

    fun onTypeFilterChanged(typeName: String?) {
        typeFilter.value = typeName
    }

    fun onStageFilterChanged(stageName: String?) {
        stageFilter.value = stageName
    }

    fun saveContentItem(
        editingId: String?,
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
        internalNotes: String,
        language: AppLanguage
    ) {
        viewModelScope.launch {
            if (editingId == null) {
                contentRepository.createContentItem(
                    projectId = projectId,
                    title = title,
                    contentType = contentType,
                    contentTypeId = contentTypeId,
                    description = description,
                    occasionId = occasionId,
                    campaignId = campaignId,
                    plannedProductionEpochMillis = plannedProductionEpochMillis,
                    plannedDeliveryEpochMillis = plannedDeliveryEpochMillis,
                    plannedPublicationEpochMillis = plannedPublicationEpochMillis,
                    internalNotes = internalNotes,
                    language = language
                )
            } else {
                contentRepository.updateContentItem(
                    contentId = editingId,
                    projectId = projectId,
                    title = title,
                    contentType = contentType,
                    contentTypeId = contentTypeId,
                    description = description,
                    occasionId = occasionId,
                    campaignId = campaignId,
                    status = status,
                    plannedProductionEpochMillis = plannedProductionEpochMillis,
                    plannedDeliveryEpochMillis = plannedDeliveryEpochMillis,
                    plannedPublicationEpochMillis = plannedPublicationEpochMillis,
                    actualProductionEpochMillis = actualProductionEpochMillis,
                    actualDeliveryEpochMillis = actualDeliveryEpochMillis,
                    actualPublicationEpochMillis = actualPublicationEpochMillis,
                    internalNotes = internalNotes
                )
            }
            _messageEvent.value = ContentUiMessage.CONTENT_SAVED
        }
    }

    fun updateContentStatus(contentId: String, status: ContentStatus) {
        viewModelScope.launch {
            contentRepository.updateContentStatus(contentId, status)
            _messageEvent.value = ContentUiMessage.CONTENT_SAVED
        }
    }

    fun deleteContentItem(contentId: String) {
        viewModelScope.launch {
            contentRepository.deleteContentItem(contentId)
            _messageEvent.value = ContentUiMessage.CONTENT_DELETED
        }
    }

    fun addCustomContentType(nameFa: String, nameEn: String) {
        viewModelScope.launch {
            contentRepository.addCustomContentType(nameFa, nameEn)
        }
    }

    fun addStageToContent(
        contentId: String,
        stageName: String,
        assignedMemberId: String?,
        plannedStartEpochMillis: Long?,
        plannedDeadlineEpochMillis: Long?,
        plannedFeeIrr: Long?,
        activityQuantity: Double,
        notes: String,
        isExtraActivity: Boolean
    ) {
        viewModelScope.launch {
            contentRepository.addStageToContent(
                contentId = contentId,
                stageName = stageName,
                assignedMemberId = assignedMemberId,
                plannedStartEpochMillis = plannedStartEpochMillis,
                plannedDeadlineEpochMillis = plannedDeadlineEpochMillis,
                plannedFeeIrr = plannedFeeIrr,
                activityQuantity = activityQuantity,
                notes = notes,
                isExtraActivity = isExtraActivity
            )
            _messageEvent.value = ContentUiMessage.STAGE_SAVED
        }
    }

    fun updateStage(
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
        viewModelScope.launch {
            contentRepository.updateStage(
                stageId = stageId,
                stageName = stageName,
                assignedMemberId = assignedMemberId,
                status = status,
                plannedStartEpochMillis = plannedStartEpochMillis,
                plannedDeadlineEpochMillis = plannedDeadlineEpochMillis,
                actualCompletionEpochMillis = actualCompletionEpochMillis,
                plannedFeeIrr = plannedFeeIrr,
                activityQuantity = activityQuantity,
                notes = notes
            )
            _messageEvent.value = ContentUiMessage.STAGE_SAVED
        }
    }

    fun moveStageOrder(contentId: String, stageId: String, moveUp: Boolean) {
        viewModelScope.launch {
            contentRepository.moveStageOrder(contentId, stageId, moveUp)
        }
    }

    fun deleteStage(contentId: String, stageId: String) {
        viewModelScope.launch {
            contentRepository.deleteStage(contentId, stageId)
            _messageEvent.value = ContentUiMessage.STAGE_SAVED
        }
    }

    fun addStageTemplate(nameFa: String, nameEn: String, defaultPlannedFeeIrr: Long?) {
        viewModelScope.launch {
            contentRepository.addStageTemplate(nameFa, nameEn, defaultPlannedFeeIrr)
            _messageEvent.value = ContentUiMessage.TEMPLATE_SAVED
        }
    }

    fun updateStageTemplate(
        templateId: String,
        nameFa: String,
        nameEn: String,
        isEnabledForFutureContent: Boolean,
        defaultPlannedFeeIrr: Long?
    ) {
        viewModelScope.launch {
            contentRepository.updateStageTemplate(
                templateId = templateId,
                nameFa = nameFa,
                nameEn = nameEn,
                isEnabledForFutureContent = isEnabledForFutureContent,
                defaultPlannedFeeIrr = defaultPlannedFeeIrr
            )
            _messageEvent.value = ContentUiMessage.TEMPLATE_SAVED
        }
    }

    fun moveStageTemplateOrder(templateId: String, moveUp: Boolean) {
        viewModelScope.launch {
            contentRepository.moveStageTemplateOrder(templateId, moveUp)
        }
    }

    fun consumeMessage() {
        _messageEvent.value = null
    }

    private data class FilterParams(
        val query: String,
        val projectId: String?,
        val status: ContentStatus?,
        val contentType: String?,
        val stageName: String?
    )

    private data class ReferenceCatalog(
        val projects: List<ProjectEntity>,
        val members: List<TeamMemberEntity>,
        val contentTypes: List<CustomContentTypeEntity>,
        val stageTemplates: List<StageTemplateEntity>,
        val occasions: List<CalendarOccasionEntity>,
        val campaigns: List<CampaignEntity>
    )

    class Factory(
        private val contentRepository: ContentProductionRepository,
        private val projectRepository: ProjectRepository,
        private val teamRepository: TeamRepository,
        private val occasionRepository: CalendarOccasionRepository,
        private val campaignRepository: CampaignRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ContentProductionViewModel(
                contentRepository = contentRepository,
                projectRepository = projectRepository,
                teamRepository = teamRepository,
                occasionRepository = occasionRepository,
                campaignRepository = campaignRepository
            ) as T
        }
    }
}
