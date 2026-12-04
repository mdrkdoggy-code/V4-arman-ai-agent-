package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.JalaliDate
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.CustomContentTypeEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.ProjectOccasionVisibilityEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AppLanguage
import com.example.data.model.CalendarEventItem
import com.example.data.model.CalendarEventKind
import com.example.data.model.CalendarViewMode
import com.example.data.model.CampaignStatus
import com.example.data.model.CampaignWithDetails
import com.example.data.model.ContentItemWithDetails
import com.example.data.model.ContentStatus
import com.example.data.model.OccasionCategory
import com.example.data.model.OccasionImportance
import com.example.data.model.ProductionStageStatus
import com.example.data.model.ProjectWithAssignments
import com.example.data.model.ReminderKind
import com.example.data.model.ReminderWithDetails
import com.example.data.model.TaskStatus
import com.example.data.model.TaskWithDetails
import com.example.data.repository.AppSettingsState
import com.example.data.repository.CalendarOccasionRepository
import com.example.data.repository.CampaignRepository
import com.example.data.repository.ContentProductionRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.ReminderRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TaskRepository
import com.example.data.repository.TeamRepository
import com.example.service.calendar.CalendarOccasionSyncService
import com.example.service.calendar.CalendarSyncResult
import com.example.service.calendar.ProviderSyncReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CalendarHubTab {
    MASTER,
    PROJECT,
    EMPLOYEE,
    OCCASIONS,
    CAMPAIGNS
}

sealed interface CalendarSyncFeedback {
    data class Success(val year: Int, val mergedCount: Int, val reports: List<ProviderSyncReport>) : CalendarSyncFeedback
    data class Partial(val year: Int, val mergedCount: Int, val reports: List<ProviderSyncReport>) : CalendarSyncFeedback
    data class PendingConfiguration(val year: Int, val reports: List<ProviderSyncReport>) : CalendarSyncFeedback
    data class OfflineOrError(val reason: String, val reports: List<ProviderSyncReport>) : CalendarSyncFeedback
}

enum class CalendarSystemBanner {
    OCCASION_SAVED,
    OCCASION_DELETED,
    CAMPAIGN_SAVED,
    RESCHEDULED,
    SYNC_SUCCESS,
    SYNC_PARTIAL,
    SYNC_PENDING_CONFIG,
    SYNC_OFFLINE_PRESERVED
}

data class CalendarSystemUiState(
    val selectedTab: CalendarHubTab = CalendarHubTab.MASTER,
    val viewMode: CalendarViewMode = CalendarViewMode.MONTHLY,
    val focusedDate: JalaliDate = JalaliDateUtil.toJalali(System.currentTimeMillis()),
    val isSyncing: Boolean = false,
    val lastSyncFeedback: CalendarSyncFeedback? = null,
    val projects: List<ProjectWithAssignments> = emptyList(),
    val members: List<TeamMemberEntity> = emptyList(),
    val contentTypes: List<CustomContentTypeEntity> = emptyList(),
    val contentItems: List<ContentItemWithDetails> = emptyList(),
    val occasions: List<CalendarOccasionEntity> = emptyList(),
    val campaigns: List<CampaignWithDetails> = emptyList(),
    val projectOccasionLinks: List<ProjectOccasionVisibilityEntity> = emptyList(),
    val settings: AppSettingsState = AppSettingsState(),
    // Active selections & filters
    val activeProjectId: String? = null,
    val activeEmployeeId: String? = null,
    val masterFilterProjectId: String? = null,
    val masterFilterMemberId: String? = null,
    val filterContentType: String? = null,
    val filterStageName: String? = null,
    val filterContentStatus: ContentStatus? = null,
    val filterOccasionCategory: OccasionCategory? = null,
    val occasionSearchQuery: String = "",
    val occasionYearFilter: Int? = null,
    val showCancelledTasks: Boolean = false,
    val showPersonalReminders: Boolean = true,
    // Derived calendar event streams
    val masterEvents: List<CalendarEventItem> = emptyList(),
    val projectEvents: List<CalendarEventItem> = emptyList(),
    val employeeEvents: List<CalendarEventItem> = emptyList(),
    val filteredOccasions: List<CalendarOccasionEntity> = emptyList()
)

class CalendarSystemViewModel(
    private val contentRepository: ContentProductionRepository,
    private val projectRepository: ProjectRepository,
    private val teamRepository: TeamRepository,
    private val occasionRepository: CalendarOccasionRepository,
    private val campaignRepository: CampaignRepository,
    private val syncService: CalendarOccasionSyncService,
    private val settingsRepository: SettingsRepository,
    private val taskRepository: TaskRepository? = null,
    private val reminderRepository: ReminderRepository? = null
) : ViewModel() {

    private val selectedTab = MutableStateFlow(CalendarHubTab.MASTER)
    private val viewMode = MutableStateFlow(CalendarViewMode.MONTHLY)
    private val focusedDate = MutableStateFlow(JalaliDateUtil.toJalali(System.currentTimeMillis()))
    private val isSyncing = MutableStateFlow(false)
    private val lastSyncFeedback = MutableStateFlow<CalendarSyncFeedback?>(null)

    private val activeProjectId = MutableStateFlow<String?>(null)
    private val activeEmployeeId = MutableStateFlow<String?>(null)
    private val masterFilterProjectId = MutableStateFlow<String?>(null)
    private val masterFilterMemberId = MutableStateFlow<String?>(null)
    private val filterContentType = MutableStateFlow<String?>(null)
    private val filterStageName = MutableStateFlow<String?>(null)
    private val filterContentStatus = MutableStateFlow<ContentStatus?>(null)
    private val filterOccasionCategory = MutableStateFlow<OccasionCategory?>(null)
    private val occasionSearchQuery = MutableStateFlow("")
    private val occasionYearFilter = MutableStateFlow<Int?>(null)
    private val showCancelledTasks = MutableStateFlow(false)
    private val showPersonalReminders = MutableStateFlow(true)

    private val _bannerEvent = MutableStateFlow<CalendarSystemBanner?>(null)
    val bannerEvent: StateFlow<CalendarSystemBanner?> = _bannerEvent.asStateFlow()

    private val navStateFlow = combine(
        selectedTab,
        viewMode,
        focusedDate,
        isSyncing,
        lastSyncFeedback
    ) { tab, mode, date, syncing, syncRes ->
        NavParams(tab, mode, date, syncing, syncRes)
    }

    private val filterStateFlow = combine(
        combine(activeProjectId, activeEmployeeId, masterFilterProjectId, masterFilterMemberId) { p, e, mp, me ->
            ScopeSelection(p, e, mp, me)
        },
        combine(filterContentType, filterStageName, filterContentStatus, filterOccasionCategory) { ct, st, cs, oc ->
            AttributeFilters(ct, st, cs, oc)
        },
        occasionSearchQuery,
        occasionYearFilter,
        combine(showCancelledTasks, showPersonalReminders) { cancelled, reminders -> cancelled to reminders }
    ) { scopeSel, attr, occQuery, occYear, taskToggles ->
        CalendarFilterParams(
            scope = scopeSel,
            attr = attr,
            occasionSearchQuery = occQuery,
            occasionYearFilter = occYear,
            showCancelledTasks = taskToggles.first,
            showPersonalReminders = taskToggles.second
        )
    }

    private val tasksFlow = taskRepository?.observeAllTasksWithDetails() ?: flowOf(emptyList())
    private val remindersFlow = reminderRepository?.observeAllRemindersWithDetails() ?: flowOf(emptyList())

    private val dataBundleFlow = combine(
        combine(
            projectRepository.observeProjectsWithAssignments(),
            teamRepository.observeAllMembers(),
            contentRepository.observeAllContentTypes()
        ) { p, m, ct -> Triple(p, m, ct) },
        combine(
            contentRepository.observeContentWithDetails(),
            occasionRepository.observeAllOccasions(),
            campaignRepository.observeCampaignsWithDetails()
        ) { c, o, camp -> Triple(c, o, camp) },
        combine(
            campaignRepository.observeAllProjectOccasionLinks(),
            settingsRepository.settingsFlow,
            tasksFlow,
            remindersFlow
        ) { links, settings, tasks, reminders -> QuadData(links, settings, tasks, reminders) }
    ) { (projects, members, types), (contents, occasions, campaigns), extra ->
        DataBundle(
            projects = projects,
            members = members,
            contentTypes = types,
            contents = contents,
            occasions = occasions,
            campaigns = campaigns,
            projectOccasionLinks = extra.links,
            settings = extra.settings,
            tasks = extra.tasks,
            reminders = extra.reminders
        )
    }

    val uiState: StateFlow<CalendarSystemUiState> = combine(
        navStateFlow,
        filterStateFlow,
        dataBundleFlow
    ) { nav, filters, data ->
        val language = data.settings.language
        val today = JalaliDateUtil.toJalali(System.currentTimeMillis())

        val resolvedProjectId = filters.scope.activeProjectId
            ?: data.projects.firstOrNull()?.project?.id
        val resolvedEmployeeId = filters.scope.activeEmployeeId
            ?: data.members.firstOrNull()?.id

        val masterEvents = buildMasterEvents(
            contents = data.contents,
            occasions = data.occasions,
            campaigns = data.campaigns,
            tasks = data.tasks,
            reminders = data.reminders,
            filterProjectId = filters.scope.masterFilterProjectId,
            filterMemberId = filters.scope.masterFilterMemberId,
            filterContentType = filters.attr.contentType,
            filterStageName = filters.attr.stageName,
            filterContentStatus = filters.attr.contentStatus,
            filterOccasionCategory = filters.attr.occasionCategory,
            showCancelledTasks = filters.showCancelledTasks,
            showPersonalReminders = filters.showPersonalReminders,
            language = language,
            today = today
        )

        val projectEvents = if (resolvedProjectId != null) {
            buildProjectEvents(
                projectId = resolvedProjectId,
                contents = data.contents,
                occasions = data.occasions,
                projectLinks = data.projectOccasionLinks,
                campaigns = data.campaigns,
                tasks = data.tasks,
                filterMemberId = filters.scope.masterFilterMemberId,
                filterContentType = filters.attr.contentType,
                filterStageName = filters.attr.stageName,
                filterContentStatus = filters.attr.contentStatus,
                showCancelledTasks = filters.showCancelledTasks,
                language = language,
                today = today
            )
        } else {
            emptyList()
        }

        val employeeEvents = if (resolvedEmployeeId != null) {
            buildEmployeeEvents(
                memberId = resolvedEmployeeId,
                projects = data.projects,
                contents = data.contents,
                tasks = data.tasks,
                showCancelledTasks = filters.showCancelledTasks,
                today = today
            )
        } else {
            emptyList()
        }

        val q = filters.occasionSearchQuery.trim().lowercase()
        val filteredOccasions = data.occasions.filter { occ ->
            val matchesQuery = q.isEmpty() ||
                occ.titleFa.lowercase().contains(q) ||
                occ.titleEn.lowercase().contains(q) ||
                occ.description.lowercase().contains(q) ||
                occ.notes.lowercase().contains(q)
            val matchesYear = filters.occasionYearFilter == null || occ.jalaliYear == filters.occasionYearFilter
            val matchesCat = filters.attr.occasionCategory == null || occ.category == filters.attr.occasionCategory
            matchesQuery && matchesYear && matchesCat
        }

        CalendarSystemUiState(
            selectedTab = nav.tab,
            viewMode = nav.mode,
            focusedDate = nav.date,
            isSyncing = nav.isSyncing,
            lastSyncFeedback = nav.syncFeedback,
            projects = data.projects,
            members = data.members,
            contentTypes = data.contentTypes,
            contentItems = data.contents,
            occasions = data.occasions,
            campaigns = data.campaigns,
            projectOccasionLinks = data.projectOccasionLinks,
            settings = data.settings,
            activeProjectId = resolvedProjectId,
            activeEmployeeId = resolvedEmployeeId,
            masterFilterProjectId = filters.scope.masterFilterProjectId,
            masterFilterMemberId = filters.scope.masterFilterMemberId,
            filterContentType = filters.attr.contentType,
            filterStageName = filters.attr.stageName,
            filterContentStatus = filters.attr.contentStatus,
            filterOccasionCategory = filters.attr.occasionCategory,
            occasionSearchQuery = filters.occasionSearchQuery,
            occasionYearFilter = filters.occasionYearFilter,
            showCancelledTasks = filters.showCancelledTasks,
            showPersonalReminders = filters.showPersonalReminders,
            masterEvents = masterEvents,
            projectEvents = projectEvents,
            employeeEvents = employeeEvents,
            filteredOccasions = filteredOccasions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarSystemUiState()
    )

    fun selectTab(tab: CalendarHubTab) {
        selectedTab.value = tab
    }

    fun openProjectCalendar(projectId: String) {
        activeProjectId.value = projectId
        selectedTab.value = CalendarHubTab.PROJECT
    }

    fun openEmployeeCalendar(memberId: String) {
        activeEmployeeId.value = memberId
        selectedTab.value = CalendarHubTab.EMPLOYEE
    }

    fun setViewMode(mode: CalendarViewMode) {
        viewMode.value = mode
    }

    fun selectFocusedDate(date: JalaliDate) {
        focusedDate.value = date
    }

    fun navigatePeriod(delta: Int) {
        val current = focusedDate.value
        focusedDate.value = when (viewMode.value) {
            CalendarViewMode.MONTHLY -> {
                val (ny, nm) = JalaliDateUtil.addMonths(current.year, current.month, delta)
                val maxDay = JalaliDateUtil.daysInJalaliMonth(ny, nm)
                JalaliDate(ny, nm, current.day.coerceAtMost(maxDay))
            }
            CalendarViewMode.WEEKLY -> JalaliDateUtil.addDays(current, delta * 7)
            CalendarViewMode.DAILY -> JalaliDateUtil.addDays(current, delta)
        }
    }

    fun jumpToToday() {
        focusedDate.value = JalaliDateUtil.toJalali(System.currentTimeMillis())
    }

    fun setActiveProject(projectId: String?) {
        activeProjectId.value = projectId
    }

    fun setActiveEmployee(memberId: String?) {
        activeEmployeeId.value = memberId
    }

    fun setMasterProjectFilter(projectId: String?) {
        masterFilterProjectId.value = projectId
    }

    fun setMasterMemberFilter(memberId: String?) {
        masterFilterMemberId.value = memberId
    }

    fun setContentTypeFilter(type: String?) {
        filterContentType.value = type
    }

    fun setStageFilter(stageName: String?) {
        filterStageName.value = stageName
    }

    fun setContentStatusFilter(status: ContentStatus?) {
        filterContentStatus.value = status
    }

    fun setOccasionCategoryFilter(category: OccasionCategory?) {
        filterOccasionCategory.value = category
    }

    fun setOccasionSearch(query: String) {
        occasionSearchQuery.value = query
    }

    fun setOccasionYearFilter(year: Int?) {
        occasionYearFilter.value = year
    }

    fun toggleCancelledTasksVisibility() {
        showCancelledTasks.value = !showCancelledTasks.value
    }

    fun togglePersonalRemindersVisibility() {
        showPersonalReminders.value = !showPersonalReminders.value
    }

    fun rescheduleContentDates(
        contentId: String,
        plannedProductionEpochMillis: Long?,
        plannedDeliveryEpochMillis: Long?,
        plannedPublicationEpochMillis: Long?
    ) {
        viewModelScope.launch {
            contentRepository.rescheduleContentDates(
                contentId = contentId,
                plannedProductionEpochMillis = plannedProductionEpochMillis,
                plannedDeliveryEpochMillis = plannedDeliveryEpochMillis,
                plannedPublicationEpochMillis = plannedPublicationEpochMillis
            )
            _bannerEvent.value = CalendarSystemBanner.RESCHEDULED
        }
    }

    fun addOrUpdateOccasion(
        editingId: String?,
        titleFa: String,
        titleEn: String,
        jalaliYear: Int,
        jalaliMonth: Int,
        jalaliDay: Int,
        category: OccasionCategory,
        importance: OccasionImportance,
        description: String,
        isHoliday: Boolean,
        isLunar: Boolean,
        isVisible: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            if (editingId == null) {
                occasionRepository.addCustomOccasion(
                    titleFa = titleFa,
                    titleEn = titleEn,
                    jalaliYear = jalaliYear,
                    jalaliMonth = jalaliMonth,
                    jalaliDay = jalaliDay,
                    category = category,
                    importance = importance,
                    description = description,
                    isHoliday = isHoliday,
                    isLunar = isLunar,
                    notes = notes
                )
            } else {
                occasionRepository.updateCustomOccasion(
                    occasionId = editingId,
                    titleFa = titleFa,
                    titleEn = titleEn,
                    jalaliYear = jalaliYear,
                    jalaliMonth = jalaliMonth,
                    jalaliDay = jalaliDay,
                    category = category,
                    importance = importance,
                    description = description,
                    isHoliday = isHoliday,
                    isLunar = isLunar,
                    isVisible = isVisible,
                    notes = notes
                )
            }
            _bannerEvent.value = CalendarSystemBanner.OCCASION_SAVED
        }
    }

    fun toggleOccasionVisibility(occasionId: String, visible: Boolean) {
        viewModelScope.launch {
            occasionRepository.setVisibility(occasionId, visible)
        }
    }

    fun deleteCustomOccasion(occasionId: String) {
        viewModelScope.launch {
            occasionRepository.deleteCustomOccasion(occasionId)
            _bannerEvent.value = CalendarSystemBanner.OCCASION_DELETED
        }
    }

    fun setProjectOccasionSettings(
        projectId: String,
        occasionId: String,
        isAssociated: Boolean,
        isVisibleInProject: Boolean
    ) {
        viewModelScope.launch {
            campaignRepository.setProjectOccasionSettings(
                projectId = projectId,
                occasionId = occasionId,
                isAssociated = isAssociated,
                isVisibleInProject = isVisibleInProject
            )
        }
    }

    fun saveFeedUrls(iranianUrl: String, internationalUrl: String, commercialUrl: String) {
        viewModelScope.launch {
            settingsRepository.saveProviderFeedUrls(iranianUrl, internationalUrl, commercialUrl)
        }
    }

    fun syncOccasions(jalaliYear: Int = focusedDate.value.year) {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            try {
                when (val result = syncService.syncOccasionsForYear(jalaliYear)) {
                    is CalendarSyncResult.Success -> {
                        lastSyncFeedback.value = CalendarSyncFeedback.Success(
                            result.syncedYear,
                            result.mergedCount,
                            result.providerReports
                        )
                        _bannerEvent.value = CalendarSystemBanner.SYNC_SUCCESS
                    }
                    is CalendarSyncResult.PartialSuccess -> {
                        lastSyncFeedback.value = CalendarSyncFeedback.Partial(
                            result.syncedYear,
                            result.mergedCount,
                            result.providerReports
                        )
                        _bannerEvent.value = CalendarSystemBanner.SYNC_PARTIAL
                    }
                    is CalendarSyncResult.PendingProviderIntegration -> {
                        lastSyncFeedback.value = CalendarSyncFeedback.PendingConfiguration(
                            result.targetYear,
                            result.providerReports
                        )
                        _bannerEvent.value = CalendarSystemBanner.SYNC_PENDING_CONFIG
                    }
                    is CalendarSyncResult.OfflineOrUnavailable -> {
                        lastSyncFeedback.value = CalendarSyncFeedback.OfflineOrError(
                            result.reason,
                            result.providerReports
                        )
                        _bannerEvent.value = CalendarSystemBanner.SYNC_OFFLINE_PRESERVED
                    }
                    is CalendarSyncResult.Phase01ServiceReady -> {
                        lastSyncFeedback.value = CalendarSyncFeedback.PendingConfiguration(
                            result.targetYear,
                            emptyList()
                        )
                        _bannerEvent.value = CalendarSystemBanner.SYNC_PENDING_CONFIG
                    }
                }
            } finally {
                isSyncing.value = false
            }
        }
    }

    fun saveCampaign(
        editingId: String?,
        occasionId: String?,
        title: String,
        description: String,
        targetDateEpochMillis: Long,
        status: CampaignStatus,
        projectIds: List<String>,
        notes: String
    ) {
        viewModelScope.launch {
            campaignRepository.createOrUpdateCampaign(
                editingId = editingId,
                occasionId = occasionId,
                title = title,
                description = description,
                targetDateEpochMillis = targetDateEpochMillis,
                status = status,
                projectIds = projectIds,
                notes = notes
            )
            _bannerEvent.value = CalendarSystemBanner.CAMPAIGN_SAVED
        }
    }

    fun deleteCampaign(campaignId: String) {
        viewModelScope.launch {
            campaignRepository.deleteCampaign(campaignId)
        }
    }

    fun consumeBanner() {
        _bannerEvent.value = null
    }

    private fun buildMasterEvents(
        contents: List<ContentItemWithDetails>,
        occasions: List<CalendarOccasionEntity>,
        campaigns: List<CampaignWithDetails>,
        tasks: List<TaskWithDetails>,
        reminders: List<ReminderWithDetails>,
        filterProjectId: String?,
        filterMemberId: String?,
        filterContentType: String?,
        filterStageName: String?,
        filterContentStatus: ContentStatus?,
        filterOccasionCategory: OccasionCategory?,
        showCancelledTasks: Boolean,
        showPersonalReminders: Boolean,
        language: AppLanguage,
        today: JalaliDate
    ): List<CalendarEventItem> {
        val events = mutableListOf<CalendarEventItem>()
        val emittedStageIds = HashSet<String>()

        contents.forEach { detail ->
            val item = detail.item
            if (filterProjectId != null && item.projectId != filterProjectId) return@forEach
            if (filterContentType != null && item.contentType != filterContentType) return@forEach
            if (filterContentStatus != null && item.status != filterContentStatus) return@forEach
            if (filterMemberId != null && detail.stages.none { it.stage.assignedMemberId == filterMemberId }) {
                return@forEach
            }
            if (filterStageName != null && detail.stages.none { it.stage.stageName == filterStageName }) {
                return@forEach
            }

            addContentMilestoneEvents(events, detail, today)

            detail.stages.forEach { stageWithAssignee ->
                val stage = stageWithAssignee.stage
                if (filterMemberId != null && stage.assignedMemberId != filterMemberId) return@forEach
                if (filterStageName != null && stage.stageName != filterStageName) return@forEach
                val jDate = stage.plannedDateJalali?.let(JalaliDateUtil::parseJalali) ?: return@forEach
                emittedStageIds.add(stage.id)
                val isDelayed = jDate < today &&
                    stage.status != ProductionStageStatus.COMPLETED &&
                    stage.status != ProductionStageStatus.APPROVED &&
                    stage.status != ProductionStageStatus.CANCELLED
                events.add(
                    CalendarEventItem(
                        id = "stage_${stage.id}",
                        kind = CalendarEventKind.STAGE_DEADLINE,
                        title = "${item.title} — ${stage.stageName}",
                        subtitle = listOfNotNull(detail.project.name, stageWithAssignee.assignee?.fullName).joinToString(" • "),
                        jalaliDate = jDate.formatted(false),
                        jalaliYear = jDate.year,
                        jalaliMonth = jDate.month,
                        jalaliDay = jDate.day,
                        projectId = detail.project.id,
                        projectName = detail.project.name,
                        memberId = stage.assignedMemberId,
                        memberName = stageWithAssignee.assignee?.fullName,
                        contentId = item.id,
                        stageId = stage.id,
                        contentType = item.contentType,
                        stageName = stage.stageName,
                        contentStatus = item.status,
                        stageStatus = stage.status,
                        plannedDateJalali = stage.plannedStartDateJalali,
                        deadlineJalali = stage.plannedDateJalali,
                        actualDateJalali = stage.actualCompletionJalali,
                        isDelayed = isDelayed
                    )
                )
            }
        }

        // Phase 03 Tasks (skip duplicate if stage deadline already emitted for stageId)
        if (filterContentType == null && filterContentStatus == null && filterStageName == null) {
            tasks.forEach { td ->
                val t = td.task
                if (t.stageId != null && t.stageId in emittedStageIds) return@forEach
                if (!showCancelledTasks && t.status == TaskStatus.CANCELLED) return@forEach
                if (filterProjectId != null && t.projectId != filterProjectId) return@forEach
                if (filterMemberId != null && t.assignedMemberId != filterMemberId) return@forEach
                val dueDate = JalaliDateUtil.parseJalali(td.effectiveDueDateJalali) ?: return@forEach
                val subtitle = listOfNotNull(
                    td.project?.name,
                    td.assignedMember?.fullName,
                    t.deadlineTimeMinutes?.let { JalaliDateUtil.formatTimeMinutes(it, language == AppLanguage.FA).ifBlank { null } }
                ).joinToString(" • ")
                events.add(
                    CalendarEventItem(
                        id = "task_${t.id}",
                        kind = CalendarEventKind.TASK,
                        title = t.title,
                        subtitle = subtitle,
                        jalaliDate = dueDate.formatted(false),
                        jalaliYear = dueDate.year,
                        jalaliMonth = dueDate.month,
                        jalaliDay = dueDate.day,
                        projectId = t.projectId,
                        projectName = td.project?.name,
                        memberId = t.assignedMemberId,
                        memberName = td.assignedMember?.fullName,
                        contentId = t.contentItemId,
                        stageId = t.stageId,
                        taskId = t.id,
                        taskStatus = t.status,
                        taskPriority = t.priority,
                        plannedDateJalali = t.plannedDateJalali,
                        deadlineJalali = t.deadlineDateJalali,
                        actualDateJalali = t.actualCompletionJalali,
                        isDelayed = td.isOverdue
                    )
                )
            }
        }

        // Personal Manager Reminders (Master calendar only)
        if (showPersonalReminders && filterMemberId == null && filterStageName == null && filterContentType == null && filterContentStatus == null) {
            reminders.filter {
                it.reminder.kind == ReminderKind.PERSONAL_MANAGER &&
                    !it.reminder.isCompleted &&
                    (filterProjectId == null || it.reminder.projectId == filterProjectId)
            }.forEach { rd ->
                val r = rd.reminder
                val jDate = JalaliDateUtil.parseJalali(r.triggerDateJalali) ?: return@forEach
                val timeStr = JalaliDateUtil.formatTimeMinutes(r.triggerTimeMinutes, language == AppLanguage.FA)
                events.add(
                    CalendarEventItem(
                        id = "rem_${r.id}",
                        kind = CalendarEventKind.PERSONAL_REMINDER,
                        title = r.title,
                        subtitle = listOfNotNull(timeStr.ifBlank { null }, rd.project?.name, r.description.ifBlank { null }).joinToString(" • "),
                        jalaliDate = jDate.formatted(false),
                        jalaliYear = jDate.year,
                        jalaliMonth = jDate.month,
                        jalaliDay = jDate.day,
                        projectId = r.projectId,
                        projectName = rd.project?.name,
                        reminderId = r.id,
                        taskPriority = r.priority
                    )
                )
            }
        }

        // Shared Occasions (if not filtered strictly by member/stage/type/contentStatus)
        if (filterMemberId == null && filterStageName == null && filterContentType == null && filterContentStatus == null) {
            occasions.filter { occ ->
                occ.isVisible && (filterOccasionCategory == null || occ.category == filterOccasionCategory)
            }.forEach { occ ->
                events.add(
                    CalendarEventItem(
                        id = "occ_${occ.id}",
                        kind = CalendarEventKind.OCCASION,
                        title = if (language == AppLanguage.FA) occ.titleFa else occ.titleEn,
                        subtitle = occ.description,
                        jalaliDate = "%04d/%02d/%02d".format(occ.jalaliYear, occ.jalaliMonth, occ.jalaliDay),
                        jalaliYear = occ.jalaliYear,
                        jalaliMonth = occ.jalaliMonth,
                        jalaliDay = occ.jalaliDay,
                        occasionId = occ.id,
                        occasionCategory = occ.category,
                        occasionImportance = occ.importance,
                        isHoliday = occ.isHoliday
                    )
                )
            }
        }

        // Campaigns
        if (filterMemberId == null && filterStageName == null && filterContentType == null && filterContentStatus == null) {
            campaigns.filter { camp ->
                filterProjectId == null || camp.projects.any { it.id == filterProjectId }
            }.forEach { camp ->
                val j = JalaliDateUtil.toJalali(camp.campaign.targetDateEpochMillis)
                events.add(
                    CalendarEventItem(
                        id = "camp_${camp.campaign.id}",
                        kind = CalendarEventKind.CAMPAIGN,
                        title = camp.campaign.title,
                        subtitle = camp.projects.joinToString(" • ") { it.name },
                        jalaliDate = camp.campaign.targetDateJalali,
                        jalaliYear = j.year,
                        jalaliMonth = j.month,
                        jalaliDay = j.day,
                        campaignId = camp.campaign.id,
                        occasionId = camp.campaign.occasionId
                    )
                )
            }
        }

        return events
    }

    private fun buildProjectEvents(
        projectId: String,
        contents: List<ContentItemWithDetails>,
        occasions: List<CalendarOccasionEntity>,
        projectLinks: List<ProjectOccasionVisibilityEntity>,
        campaigns: List<CampaignWithDetails>,
        tasks: List<TaskWithDetails>,
        filterMemberId: String?,
        filterContentType: String?,
        filterStageName: String?,
        filterContentStatus: ContentStatus?,
        showCancelledTasks: Boolean,
        language: AppLanguage,
        today: JalaliDate
    ): List<CalendarEventItem> {
        val events = mutableListOf<CalendarEventItem>()

        contents.filter { it.item.projectId == projectId }.forEach { detail ->
            val item = detail.item
            if (filterContentType != null && item.contentType != filterContentType) return@forEach
            if (filterContentStatus != null && item.status != filterContentStatus) return@forEach
            if (filterMemberId != null && detail.stages.none { it.stage.assignedMemberId == filterMemberId }) {
                return@forEach
            }
            if (filterStageName != null && detail.stages.none { it.stage.stageName == filterStageName }) {
                return@forEach
            }
            addContentMilestoneEvents(events, detail, today)
        }

        if (filterContentType == null && filterContentStatus == null && filterStageName == null) {
            tasks.filter { td ->
                td.task.projectId == projectId &&
                    td.task.stageId == null &&
                    (showCancelledTasks || td.task.status != TaskStatus.CANCELLED) &&
                    (filterMemberId == null || td.task.assignedMemberId == filterMemberId)
            }.forEach { td ->
                val t = td.task
                val jDate = JalaliDateUtil.parseJalali(td.effectiveDueDateJalali) ?: return@forEach
                events.add(
                    CalendarEventItem(
                        id = "proj_task_${t.id}",
                        kind = CalendarEventKind.TASK,
                        title = t.title,
                        subtitle = td.assignedMember?.fullName.orEmpty(),
                        jalaliDate = jDate.formatted(false),
                        jalaliYear = jDate.year,
                        jalaliMonth = jDate.month,
                        jalaliDay = jDate.day,
                        projectId = projectId,
                        projectName = td.project?.name,
                        memberId = t.assignedMemberId,
                        memberName = td.assignedMember?.fullName,
                        taskId = t.id,
                        taskStatus = t.status,
                        taskPriority = t.priority,
                        plannedDateJalali = t.plannedDateJalali,
                        deadlineJalali = t.deadlineDateJalali,
                        actualDateJalali = t.actualCompletionJalali,
                        isDelayed = td.isOverdue
                    )
                )
            }
        }

        val linksMap = projectLinks.filter { it.projectId == projectId }.associateBy { it.occasionId }
        if (filterMemberId == null && filterStageName == null && filterContentType == null && filterContentStatus == null) {
            occasions.forEach { occ ->
                val link = linksMap[occ.id]
                val visibleInProject = link?.isVisibleInProject ?: occ.isVisible
                if (visibleInProject) {
                    events.add(
                        CalendarEventItem(
                            id = "proj_occ_${projectId}_${occ.id}",
                            kind = CalendarEventKind.OCCASION,
                            title = if (language == AppLanguage.FA) occ.titleFa else occ.titleEn,
                            subtitle = occ.description,
                            jalaliDate = "%04d/%02d/%02d".format(occ.jalaliYear, occ.jalaliMonth, occ.jalaliDay),
                            jalaliYear = occ.jalaliYear,
                            jalaliMonth = occ.jalaliMonth,
                            jalaliDay = occ.jalaliDay,
                            projectId = projectId,
                            occasionId = occ.id,
                            occasionCategory = occ.category,
                            occasionImportance = occ.importance,
                            isHoliday = occ.isHoliday
                        )
                    )
                }
            }

            campaigns.filter { c -> c.projects.any { it.id == projectId } }.forEach { camp ->
                val j = JalaliDateUtil.toJalali(camp.campaign.targetDateEpochMillis)
                events.add(
                    CalendarEventItem(
                        id = "proj_camp_${projectId}_${camp.campaign.id}",
                        kind = CalendarEventKind.CAMPAIGN,
                        title = camp.campaign.title,
                        subtitle = camp.occasion?.let { if (language == AppLanguage.FA) it.titleFa else it.titleEn }.orEmpty(),
                        jalaliDate = camp.campaign.targetDateJalali,
                        jalaliYear = j.year,
                        jalaliMonth = j.month,
                        jalaliDay = j.day,
                        projectId = projectId,
                        campaignId = camp.campaign.id,
                        occasionId = camp.campaign.occasionId
                    )
                )
            }
        }

        return events
    }

    /**
     * Builds consolidated work calendar for an employee across all projects without duplicates.
     */
    private fun buildEmployeeEvents(
        memberId: String,
        projects: List<ProjectWithAssignments>,
        contents: List<ContentItemWithDetails>,
        tasks: List<TaskWithDetails>,
        showCancelledTasks: Boolean,
        today: JalaliDate
    ): List<CalendarEventItem> {
        val seenStageIds = HashSet<String>()
        val roleByProject = projects.associate { p ->
            p.project.id to p.assignments.firstOrNull { it.member.id == memberId }?.assignment?.role
        }
        val events = mutableListOf<CalendarEventItem>()

        contents.forEach { detail ->
            detail.stages.forEach { stageWithAssignee ->
                val stage = stageWithAssignee.stage
                if (stage.assignedMemberId == memberId && seenStageIds.add(stage.id)) {
                    val anchorStr = stage.plannedDateJalali ?: stage.plannedStartDateJalali
                        ?: detail.item.plannedProductionJalali ?: return@forEach
                    val jDate = JalaliDateUtil.parseJalali(anchorStr) ?: return@forEach
                    val isDelayed = stage.plannedDateJalali?.let(JalaliDateUtil::parseJalali)?.let { deadline ->
                        deadline < today &&
                            stage.status != ProductionStageStatus.COMPLETED &&
                            stage.status != ProductionStageStatus.APPROVED &&
                            stage.status != ProductionStageStatus.CANCELLED
                    } ?: false
                    val role = roleByProject[detail.project.id]
                    val subtitle = listOfNotNull(detail.project.name, role, detail.item.contentType).joinToString(" • ")

                    events.add(
                        CalendarEventItem(
                            id = "emp_stage_${stage.id}",
                            kind = CalendarEventKind.STAGE_DEADLINE,
                            title = "${detail.item.title} — ${stage.stageName}",
                            subtitle = subtitle,
                            jalaliDate = jDate.formatted(false),
                            jalaliYear = jDate.year,
                            jalaliMonth = jDate.month,
                            jalaliDay = jDate.day,
                            projectId = detail.project.id,
                            projectName = detail.project.name,
                            memberId = memberId,
                            memberName = stageWithAssignee.assignee?.fullName,
                            contentId = detail.item.id,
                            stageId = stage.id,
                            contentType = detail.item.contentType,
                            stageName = stage.stageName,
                            contentStatus = detail.item.status,
                            stageStatus = stage.status,
                            plannedDateJalali = stage.plannedStartDateJalali,
                            deadlineJalali = stage.plannedDateJalali,
                            actualDateJalali = stage.actualCompletionJalali,
                            isDelayed = isDelayed
                        )
                    )
                }
            }
        }

        // Independent/extra assigned tasks not backed by a stage already emitted
        tasks.filter { td ->
            td.task.assignedMemberId == memberId &&
                (td.task.stageId == null || td.task.stageId !in seenStageIds) &&
                (showCancelledTasks || td.task.status != TaskStatus.CANCELLED)
        }.forEach { td ->
            val t = td.task
            val jDate = JalaliDateUtil.parseJalali(td.effectiveDueDateJalali) ?: return@forEach
            val role = t.projectId?.let(roleByProject::get)
            events.add(
                CalendarEventItem(
                    id = "emp_task_${t.id}",
                    kind = CalendarEventKind.TASK,
                    title = t.title,
                    subtitle = listOfNotNull(td.project?.name, role).joinToString(" • "),
                    jalaliDate = jDate.formatted(false),
                    jalaliYear = jDate.year,
                    jalaliMonth = jDate.month,
                    jalaliDay = jDate.day,
                    projectId = t.projectId,
                    projectName = td.project?.name,
                    memberId = memberId,
                    memberName = td.assignedMember?.fullName,
                    taskId = t.id,
                    taskStatus = t.status,
                    taskPriority = t.priority,
                    plannedDateJalali = t.plannedDateJalali,
                    deadlineJalali = t.deadlineDateJalali,
                    actualDateJalali = t.actualCompletionJalali,
                    isDelayed = td.isOverdue
                )
            )
        }
        return events
    }

    private fun addContentMilestoneEvents(
        events: MutableList<CalendarEventItem>,
        detail: ContentItemWithDetails,
        today: JalaliDate
    ) {
        val item = detail.item
        val assignees = detail.activeResponsibleMembers.joinToString(", ") { it.fullName }

        item.plannedProductionJalali?.let(JalaliDateUtil::parseJalali)?.let { jDate ->
            val delayed = jDate < today && item.actualProductionJalali == null &&
                item.status != ContentStatus.PUBLISHED && item.status != ContentStatus.CANCELLED
            events.add(
                CalendarEventItem(
                    id = "prod_${item.id}",
                    kind = CalendarEventKind.PRODUCTION,
                    title = item.title,
                    subtitle = "${detail.project.name} • ${item.contentType}",
                    jalaliDate = jDate.formatted(false),
                    jalaliYear = jDate.year,
                    jalaliMonth = jDate.month,
                    jalaliDay = jDate.day,
                    projectId = detail.project.id,
                    projectName = detail.project.name,
                    memberName = assignees.ifBlank { null },
                    contentId = item.id,
                    contentType = item.contentType,
                    contentStatus = item.status,
                    plannedDateJalali = item.plannedProductionJalali,
                    actualDateJalali = item.actualProductionJalali,
                    isDelayed = delayed
                )
            )
        }

        item.plannedDeliveryJalali?.let(JalaliDateUtil::parseJalali)?.let { jDate ->
            val delayed = jDate < today && item.actualDeliveryJalali == null &&
                item.status != ContentStatus.PUBLISHED && item.status != ContentStatus.CANCELLED
            events.add(
                CalendarEventItem(
                    id = "deliv_${item.id}",
                    kind = CalendarEventKind.DELIVERY,
                    title = item.title,
                    subtitle = "${detail.project.name} • ${item.contentType}",
                    jalaliDate = jDate.formatted(false),
                    jalaliYear = jDate.year,
                    jalaliMonth = jDate.month,
                    jalaliDay = jDate.day,
                    projectId = detail.project.id,
                    projectName = detail.project.name,
                    memberName = assignees.ifBlank { null },
                    contentId = item.id,
                    contentType = item.contentType,
                    contentStatus = item.status,
                    plannedDateJalali = item.plannedDeliveryJalali,
                    actualDateJalali = item.actualDeliveryJalali,
                    isDelayed = delayed
                )
            )
        }

        item.plannedPublicationJalali?.let(JalaliDateUtil::parseJalali)?.let { jDate ->
            val delayed = jDate < today && item.actualPublicationJalali == null &&
                item.status != ContentStatus.PUBLISHED && item.status != ContentStatus.CANCELLED
            events.add(
                CalendarEventItem(
                    id = "pub_${item.id}",
                    kind = CalendarEventKind.PUBLICATION,
                    title = item.title,
                    subtitle = "${detail.project.name} • ${item.contentType}",
                    jalaliDate = jDate.formatted(false),
                    jalaliYear = jDate.year,
                    jalaliMonth = jDate.month,
                    jalaliDay = jDate.day,
                    projectId = detail.project.id,
                    projectName = detail.project.name,
                    memberName = assignees.ifBlank { null },
                    contentId = item.id,
                    contentType = item.contentType,
                    contentStatus = item.status,
                    plannedDateJalali = item.plannedPublicationJalali,
                    actualDateJalali = item.actualPublicationJalali,
                    isDelayed = delayed
                )
            )
        }
    }

    private data class NavParams(
        val tab: CalendarHubTab,
        val mode: CalendarViewMode,
        val date: JalaliDate,
        val isSyncing: Boolean,
        val syncFeedback: CalendarSyncFeedback?
    )

    private data class ScopeSelection(
        val activeProjectId: String?,
        val activeEmployeeId: String?,
        val masterFilterProjectId: String?,
        val masterFilterMemberId: String?
    )

    private data class AttributeFilters(
        val contentType: String?,
        val stageName: String?,
        val contentStatus: ContentStatus?,
        val occasionCategory: OccasionCategory?
    )

    private data class CalendarFilterParams(
        val scope: ScopeSelection,
        val attr: AttributeFilters,
        val occasionSearchQuery: String,
        val occasionYearFilter: Int?,
        val showCancelledTasks: Boolean,
        val showPersonalReminders: Boolean
    )

    private data class QuadData(
        val links: List<ProjectOccasionVisibilityEntity>,
        val settings: AppSettingsState,
        val tasks: List<TaskWithDetails>,
        val reminders: List<ReminderWithDetails>
    )

    private data class DataBundle(
        val projects: List<ProjectWithAssignments>,
        val members: List<TeamMemberEntity>,
        val contentTypes: List<CustomContentTypeEntity>,
        val contents: List<ContentItemWithDetails>,
        val occasions: List<CalendarOccasionEntity>,
        val campaigns: List<CampaignWithDetails>,
        val projectOccasionLinks: List<ProjectOccasionVisibilityEntity>,
        val settings: AppSettingsState,
        val tasks: List<TaskWithDetails>,
        val reminders: List<ReminderWithDetails>
    )

    class Factory(
        private val contentRepository: ContentProductionRepository,
        private val projectRepository: ProjectRepository,
        private val teamRepository: TeamRepository,
        private val occasionRepository: CalendarOccasionRepository,
        private val campaignRepository: CampaignRepository,
        private val syncService: CalendarOccasionSyncService,
        private val settingsRepository: SettingsRepository,
        private val taskRepository: TaskRepository? = null,
        private val reminderRepository: ReminderRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalendarSystemViewModel(
                contentRepository = contentRepository,
                projectRepository = projectRepository,
                teamRepository = teamRepository,
                occasionRepository = occasionRepository,
                campaignRepository = campaignRepository,
                syncService = syncService,
                settingsRepository = settingsRepository,
                taskRepository = taskRepository,
                reminderRepository = reminderRepository
            ) as T
        }
    }
}
