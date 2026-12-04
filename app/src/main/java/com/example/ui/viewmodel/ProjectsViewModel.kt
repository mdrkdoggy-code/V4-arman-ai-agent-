package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AssignmentStatus
import com.example.data.model.MonthlyContentTarget
import com.example.data.model.ProjectStatus
import com.example.data.model.ProjectWithAssignments
import com.example.data.repository.ProjectRepository
import com.example.data.repository.TeamRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProjectsUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val statusFilter: ProjectStatus? = null,
    val allProjectsCount: Int = 0,
    val filteredProjects: List<ProjectWithAssignments> = emptyList()
)

class ProjectsViewModel(
    private val projectRepository: ProjectRepository,
    private val teamRepository: TeamRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val statusFilter = MutableStateFlow<ProjectStatus?>(null)

    private val _messageEvent = MutableStateFlow<ProjectMessage?>(null)
    val messageEvent: StateFlow<ProjectMessage?> = _messageEvent.asStateFlow()

    val availableMembers: StateFlow<List<TeamMemberEntity>> = teamRepository.observeAllMembers()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val uiState: StateFlow<ProjectsUiState> = combine(
        projectRepository.observeProjectsWithAssignments(),
        searchQuery,
        statusFilter
    ) { projects, query, filter ->
        val trimmed = query.trim().lowercase()
        val filtered = projects.filter { item ->
            val matchesStatus = filter == null || item.project.status == filter
            val matchesQuery = trimmed.isEmpty() ||
                item.project.name.lowercase().contains(trimmed) ||
                item.project.clientName.lowercase().contains(trimmed) ||
                item.project.description.lowercase().contains(trimmed) ||
                item.assignments.any {
                    it.member.fullName.lowercase().contains(trimmed) ||
                        it.assignment.role.lowercase().contains(trimmed)
                }
            matchesStatus && matchesQuery
        }
        ProjectsUiState(
            isLoading = false,
            searchQuery = query,
            statusFilter = filter,
            allProjectsCount = projects.size,
            filteredProjects = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProjectsUiState(isLoading = true)
    )

    fun observeProjectDetail(projectId: String): Flow<ProjectWithAssignments?> =
        projectRepository.observeProjectDetail(projectId)

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onStatusFilterChanged(filter: ProjectStatus?) {
        statusFilter.value = filter
    }

    fun saveProject(
        editingProjectId: String?,
        currentStatus: ProjectStatus,
        name: String,
        clientName: String,
        description: String,
        startDateEpochMillis: Long,
        endDateEpochMillis: Long?,
        internalNotes: String,
        monthlyTargets: MonthlyContentTarget
    ) {
        viewModelScope.launch {
            if (editingProjectId == null) {
                projectRepository.createProject(
                    name = name,
                    clientName = clientName,
                    description = description,
                    startDateEpochMillis = startDateEpochMillis,
                    endDateEpochMillis = endDateEpochMillis,
                    internalNotes = internalNotes,
                    monthlyTargets = monthlyTargets
                )
            } else {
                projectRepository.updateProject(
                    projectId = editingProjectId,
                    name = name,
                    clientName = clientName,
                    description = description,
                    status = currentStatus,
                    startDateEpochMillis = startDateEpochMillis,
                    endDateEpochMillis = endDateEpochMillis,
                    internalNotes = internalNotes,
                    monthlyTargets = monthlyTargets
                )
            }
            _messageEvent.value = ProjectMessage.SAVED
        }
    }

    fun changeProjectStatus(projectId: String, status: ProjectStatus) {
        viewModelScope.launch {
            projectRepository.setProjectStatus(projectId, status)
            _messageEvent.value = ProjectMessage.STATUS_UPDATED
        }
    }

    fun assignOrUpdateMember(
        projectId: String,
        memberId: String,
        role: String,
        responsibilities: String,
        status: AssignmentStatus,
        internalNotes: String
    ) {
        viewModelScope.launch {
            projectRepository.assignOrUpdateMember(
                projectId = projectId,
                memberId = memberId,
                role = role,
                responsibilities = responsibilities,
                status = status,
                internalNotes = internalNotes
            )
            _messageEvent.value = ProjectMessage.ASSIGNMENT_SAVED
        }
    }

    fun updateAssignmentStatus(assignmentId: String, status: AssignmentStatus) {
        viewModelScope.launch {
            projectRepository.updateAssignmentStatus(assignmentId, status)
            _messageEvent.value = ProjectMessage.ASSIGNMENT_SAVED
        }
    }

    fun consumeMessage() {
        _messageEvent.value = null
    }

    class Factory(
        private val projectRepository: ProjectRepository,
        private val teamRepository: TeamRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProjectsViewModel(projectRepository, teamRepository) as T
        }
    }
}

enum class ProjectMessage {
    SAVED,
    STATUS_UPDATED,
    ASSIGNMENT_SAVED
}
