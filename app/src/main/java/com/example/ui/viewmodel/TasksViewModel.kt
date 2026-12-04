package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.JalaliDate
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.ContentItemEntity
import com.example.data.local.entity.MessageTemplateEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TaskCompletionHistoryEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ContentItemWithDetails
import com.example.data.model.TaskCategory
import com.example.data.model.TaskOrigin
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.TaskWithDetails
import com.example.data.repository.AppSettingsState
import com.example.data.repository.ContentProductionRepository
import com.example.data.repository.MessageTemplateRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TaskRepository
import com.example.data.repository.TeamRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskHubTab {
    TODAY,
    TOMORROW,
    WEEK,
    ALL
}

enum class TaskUiMessage {
    TASK_SAVED,
    STATUS_UPDATED,
    TASK_DELETED,
    TEMPLATE_SAVED
}

data class WeekDayTasks(
    val date: JalaliDate,
    val isToday: Boolean,
    val tasks: List<TaskWithDetails>
)

data class TasksUiState(
    val selectedTab: TaskHubTab = TaskHubTab.TODAY,
    val searchQuery: String = "",
    val projectFilterId: String? = null,
    val memberFilterId: String? = null,
    val statusFilter: TaskStatus? = null,
    val overdueOnly: Boolean = false,
    val priorityFilter: TaskPriority? = null,
    val categoryFilter: TaskCategory? = null,
    val stageFilterName: String? = null,
    val dateRangeFromJalali: String = "",
    val dateRangeToJalali: String = "",
    val weekOffset: Int = 0,
    val todayJalali: JalaliDate = JalaliDateUtil.toJalali(System.currentTimeMillis()),
    val tomorrowJalali: JalaliDate = JalaliDateUtil.addDays(JalaliDateUtil.toJalali(System.currentTimeMillis()), 1),
    val todayTasks: List<TaskWithDetails> = emptyList(),
    val tomorrowTasks: List<TaskWithDetails> = emptyList(),
    val weekDays: List<WeekDayTasks> = emptyList(),
    val filteredAllTasks: List<TaskWithDetails> = emptyList(),
    val allTasks: List<TaskWithDetails> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val members: List<TeamMemberEntity> = emptyList(),
    val contentItems: List<ContentItemWithDetails> = emptyList(),
    val messageTemplates: List<MessageTemplateEntity> = emptyList(),
    val availableStageNames: List<String> = emptyList(),
    val settings: AppSettingsState = AppSettingsState()
)

class TasksViewModel(
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val teamRepository: TeamRepository,
    private val contentRepository: ContentProductionRepository,
    private val messageTemplateRepository: MessageTemplateRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(TaskHubTab.TODAY)
    private val searchQuery = MutableStateFlow("")
    private val projectFilterId = MutableStateFlow<String?>(null)
    private val memberFilterId = MutableStateFlow<String?>(null)
    private val statusFilter = MutableStateFlow<TaskStatus?>(null)
    private val overdueOnly = MutableStateFlow(false)
    private val priorityFilter = MutableStateFlow<TaskPriority?>(null)
    private val categoryFilter = MutableStateFlow<TaskCategory?>(null)
    private val stageFilterName = MutableStateFlow<String?>(null)
    private val dateRangeFromJalali = MutableStateFlow("")
    private val dateRangeToJalali = MutableStateFlow("")
    private val weekOffset = MutableStateFlow(0)

    private val _messageEvent = MutableStateFlow<TaskUiMessage?>(null)
    val messageEvent: StateFlow<TaskUiMessage?> = _messageEvent.asStateFlow()

    private val filterBundleFlow = combine(
        combine(selectedTab, searchQuery, projectFilterId, memberFilterId) { tab, q, p, m ->
            QuadFilterA(tab, q, p, m)
        },
        combine(statusFilter, overdueOnly, priorityFilter, categoryFilter) { st, od, pr, cat ->
            QuadFilterB(st, od, pr, cat)
        },
        combine(stageFilterName, dateRangeFromJalali, dateRangeToJalali, weekOffset) { stg, fromD, toD, wk ->
            QuadFilterC(stg, fromD, toD, wk)
        }
    ) { a, b, c -> TaskFilters(a, b, c) }

    private val dataBundleFlow = combine(
        taskRepository.observeAllTasksWithDetails(),
        projectRepository.observeProjectsWithAssignments(),
        teamRepository.observeAllMembers(),
        contentRepository.observeContentWithDetails(),
        combine(
            messageTemplateRepository.observeAllTemplates(),
            settingsRepository.settingsFlow
        ) { tpls, settings -> tpls to settings }
    ) { tasks, projects, members, contents, (templates, settings) ->
        TaskDataBundle(
            tasks = tasks,
            projects = projects.map { it.project },
            members = members,
            contents = contents,
            templates = templates,
            settings = settings
        )
    }

    val uiState: StateFlow<TasksUiState> = combine(
        filterBundleFlow,
        dataBundleFlow
    ) { filters, data ->
        val today = JalaliDateUtil.toJalali(System.currentTimeMillis())
        val tomorrow = JalaliDateUtil.addDays(today, 1)
        val todayStr = today.formatted(false)
        val tomorrowStr = tomorrow.formatted(false)

        val todayTasks = data.tasks.filter { detail ->
            detail.task.status != TaskStatus.CANCELLED && (
                detail.task.plannedDateJalali == todayStr ||
                    detail.task.deadlineDateJalali == todayStr ||
                    detail.isOverdue
                )
        }

        val tomorrowTasks = data.tasks.filter { detail ->
            detail.task.status != TaskStatus.CANCELLED &&
                (detail.task.plannedDateJalali == tomorrowStr || detail.task.deadlineDateJalali == tomorrowStr)
        }

        val weekAnchor = JalaliDateUtil.addDays(today, filters.c.weekOffset * 7)
        val weekDates = JalaliDateUtil.weekDaysAround(weekAnchor.year, weekAnchor.month, weekAnchor.day)
        val weekDays = weekDates.map { date ->
            val dateStr = date.formatted(false)
            val dayTasks = data.tasks.filter { detail ->
                detail.task.status != TaskStatus.CANCELLED &&
                    (detail.effectiveDueDateJalali == dateStr || detail.task.plannedDateJalali == dateStr)
            }
            WeekDayTasks(
                date = date,
                isToday = date == today,
                tasks = dayTasks
            )
        }

        val q = filters.a.query.trim().lowercase()
        val fromDate = JalaliDateUtil.parseJalali(filters.c.dateFrom)?.formatted(false)
        val toDate = JalaliDateUtil.parseJalali(filters.c.dateTo)?.formatted(false)

        val filteredAll = data.tasks.filter { detail ->
            val matchesSearch = q.isEmpty() ||
                detail.task.title.lowercase().contains(q) ||
                detail.task.description.lowercase().contains(q) ||
                detail.project?.name?.lowercase()?.contains(q) == true ||
                detail.assignedMember?.fullName?.lowercase()?.contains(q) == true ||
                detail.stage?.stageName?.lowercase()?.contains(q) == true
            val matchesProj = filters.a.projectId == null || detail.task.projectId == filters.a.projectId
            val matchesMember = filters.a.memberId == null || detail.task.assignedMemberId == filters.a.memberId
            val matchesStatus = filters.b.status == null || detail.task.status == filters.b.status
            val matchesOverdue = !filters.b.overdueOnly || detail.isOverdue
            val matchesPriority = filters.b.priority == null || detail.task.priority == filters.b.priority
            val matchesCat = filters.b.category == null || detail.task.category == filters.b.category
            val matchesStage = filters.c.stageName == null || detail.stage?.stageName == filters.c.stageName
            val dueStr = detail.effectiveDueDateJalali
            val matchesFrom = fromDate == null || dueStr >= fromDate
            val matchesTo = toDate == null || dueStr <= toDate

            matchesSearch && matchesProj && matchesMember && matchesStatus &&
                matchesOverdue && matchesPriority && matchesCat && matchesStage &&
                matchesFrom && matchesTo
        }

        val stageNames = data.tasks.mapNotNull { it.stage?.stageName }.distinct().sorted()

        TasksUiState(
            selectedTab = filters.a.tab,
            searchQuery = filters.a.query,
            projectFilterId = filters.a.projectId,
            memberFilterId = filters.a.memberId,
            statusFilter = filters.b.status,
            overdueOnly = filters.b.overdueOnly,
            priorityFilter = filters.b.priority,
            categoryFilter = filters.b.category,
            stageFilterName = filters.c.stageName,
            dateRangeFromJalali = filters.c.dateFrom,
            dateRangeToJalali = filters.c.dateTo,
            weekOffset = filters.c.weekOffset,
            todayJalali = today,
            tomorrowJalali = tomorrow,
            todayTasks = todayTasks,
            tomorrowTasks = tomorrowTasks,
            weekDays = weekDays,
            filteredAllTasks = filteredAll,
            allTasks = data.tasks,
            projects = data.projects,
            members = data.members,
            contentItems = data.contents,
            messageTemplates = data.templates,
            availableStageNames = stageNames,
            settings = data.settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TasksUiState()
    )

    fun selectTab(tab: TaskHubTab) {
        selectedTab.value = tab
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setProjectFilter(projectId: String?) {
        projectFilterId.value = projectId
    }

    fun setMemberFilter(memberId: String?) {
        memberFilterId.value = memberId
    }

    fun setStatusFilter(status: TaskStatus?) {
        statusFilter.value = status
    }

    fun setOverdueOnly(enabled: Boolean) {
        overdueOnly.value = enabled
    }

    fun setPriorityFilter(priority: TaskPriority?) {
        priorityFilter.value = priority
    }

    fun setCategoryFilter(category: TaskCategory?) {
        categoryFilter.value = category
    }

    fun setStageFilter(stageName: String?) {
        stageFilterName.value = stageName
    }

    fun setDateRange(fromJalali: String, toJalali: String) {
        dateRangeFromJalali.value = fromJalali
        dateRangeToJalali.value = toJalali
    }

    fun clearAllFilters() {
        searchQuery.value = ""
        projectFilterId.value = null
        memberFilterId.value = null
        statusFilter.value = null
        overdueOnly.value = false
        priorityFilter.value = null
        categoryFilter.value = null
        stageFilterName.value = null
        dateRangeFromJalali.value = ""
        dateRangeToJalali.value = ""
    }

    fun navigateWeek(delta: Int) {
        if (delta == 0) weekOffset.value = 0 else weekOffset.value += delta
    }

    fun observeTask(taskId: String): Flow<TaskWithDetails?> {
        return taskRepository.observeAllTasksWithDetails().map { list ->
            list.firstOrNull { it.task.id == taskId }
        }
    }

    fun observeTaskHistory(taskId: String): Flow<List<TaskCompletionHistoryEntity>> {
        if (taskId.startsWith("stage_virtual_")) return flowOf(emptyList())
        return taskRepository.observeTaskHistory(taskId)
    }

    fun saveTask(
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
        soundDisplayName: String
    ) {
        viewModelScope.launch {
            val preferExact = settingsRepository.settingsFlow.first().preferExactAlarms
            taskRepository.saveTask(
                editingTaskId = editingTaskId,
                title = title,
                description = description,
                projectId = projectId,
                assignedMemberId = assignedMemberId,
                contentItemId = contentItemId,
                stageId = stageId,
                origin = origin,
                category = category,
                plannedDateEpochMillis = plannedDateEpochMillis,
                plannedStartTimeMinutes = plannedStartTimeMinutes,
                deadlineDateEpochMillis = deadlineDateEpochMillis,
                deadlineTimeMinutes = deadlineTimeMinutes,
                priority = priority,
                status = status,
                internalNotes = internalNotes,
                reminderEnabled = reminderEnabled,
                reminderOffsetMinutes = reminderOffsetMinutes,
                soundUri = soundUri,
                soundDisplayName = soundDisplayName,
                preferExactAlarms = preferExact
            )
            _messageEvent.value = TaskUiMessage.TASK_SAVED
        }
    }

    fun changeTaskStatus(detail: TaskWithDetails, newStatus: TaskStatus, note: String = "") {
        viewModelScope.launch {
            val preferExact = settingsRepository.settingsFlow.first().preferExactAlarms
            taskRepository.changeTaskStatus(
                taskOrVirtual = detail,
                newStatus = newStatus,
                note = note,
                preferExactAlarms = preferExact
            )
            _messageEvent.value = TaskUiMessage.STATUS_UPDATED
        }
    }

    fun rescheduleTask(
        detail: TaskWithDetails,
        newPlannedEpochMillis: Long,
        newPlannedTimeMinutes: Int?,
        newDeadlineEpochMillis: Long?,
        newDeadlineTimeMinutes: Int?
    ) {
        viewModelScope.launch {
            val preferExact = settingsRepository.settingsFlow.first().preferExactAlarms
            val raw = detail.task
            if (raw.id.startsWith("stage_virtual_") && raw.stageId != null) {
                taskRepository.saveTask(
                    editingTaskId = null,
                    title = raw.title,
                    description = raw.description,
                    projectId = raw.projectId,
                    assignedMemberId = raw.assignedMemberId,
                    contentItemId = raw.contentItemId,
                    stageId = raw.stageId,
                    origin = raw.origin,
                    category = raw.category,
                    plannedDateEpochMillis = newPlannedEpochMillis,
                    plannedStartTimeMinutes = newPlannedTimeMinutes,
                    deadlineDateEpochMillis = newDeadlineEpochMillis,
                    deadlineTimeMinutes = newDeadlineTimeMinutes,
                    priority = raw.priority,
                    status = raw.status,
                    internalNotes = raw.internalNotes,
                    reminderEnabled = raw.reminderEnabled,
                    reminderOffsetMinutes = raw.reminderOffsetMinutes,
                    soundUri = raw.soundUri,
                    soundDisplayName = raw.soundDisplayName,
                    preferExactAlarms = preferExact
                )
            } else {
                taskRepository.rescheduleTask(
                    taskId = raw.id,
                    newPlannedEpochMillis = newPlannedEpochMillis,
                    newPlannedTimeMinutes = newPlannedTimeMinutes,
                    newDeadlineEpochMillis = newDeadlineEpochMillis,
                    newDeadlineTimeMinutes = newDeadlineTimeMinutes,
                    preferExactAlarms = preferExact
                )
            }
            _messageEvent.value = TaskUiMessage.TASK_SAVED
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            if (!taskId.startsWith("stage_virtual_")) {
                taskRepository.deleteTask(taskId)
                _messageEvent.value = TaskUiMessage.TASK_DELETED
            }
        }
    }

    fun saveCustomMessageTemplate(
        editingId: String?,
        title: String,
        language: AppLanguage,
        bodyTemplate: String
    ) {
        viewModelScope.launch {
            messageTemplateRepository.saveCustomTemplate(
                editingId = editingId,
                title = title,
                language = language,
                bodyTemplate = bodyTemplate
            )
            _messageEvent.value = TaskUiMessage.TEMPLATE_SAVED
        }
    }

    fun deleteCustomMessageTemplate(templateId: String) {
        viewModelScope.launch {
            messageTemplateRepository.deleteCustomTemplate(templateId)
        }
    }

    fun consumeMessage() {
        _messageEvent.value = null
    }

    private data class QuadFilterA(
        val tab: TaskHubTab,
        val query: String,
        val projectId: String?,
        val memberId: String?
    )

    private data class QuadFilterB(
        val status: TaskStatus?,
        val overdueOnly: Boolean,
        val priority: TaskPriority?,
        val category: TaskCategory?
    )

    private data class QuadFilterC(
        val stageName: String?,
        val dateFrom: String,
        val dateTo: String,
        val weekOffset: Int
    )

    private data class TaskFilters(
        val a: QuadFilterA,
        val b: QuadFilterB,
        val c: QuadFilterC
    )

    private data class TaskDataBundle(
        val tasks: List<TaskWithDetails>,
        val projects: List<ProjectEntity>,
        val members: List<TeamMemberEntity>,
        val contents: List<ContentItemWithDetails>,
        val templates: List<MessageTemplateEntity>,
        val settings: AppSettingsState
    )

    class Factory(
        private val taskRepository: TaskRepository,
        private val projectRepository: ProjectRepository,
        private val teamRepository: TeamRepository,
        private val contentRepository: ContentProductionRepository,
        private val messageTemplateRepository: MessageTemplateRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TasksViewModel(
                taskRepository = taskRepository,
                projectRepository = projectRepository,
                teamRepository = teamRepository,
                contentRepository = contentRepository,
                messageTemplateRepository = messageTemplateRepository,
                settingsRepository = settingsRepository
            ) as T
        }
    }
}
