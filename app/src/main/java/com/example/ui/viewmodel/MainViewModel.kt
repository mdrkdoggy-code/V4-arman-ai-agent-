package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppLanguage
import com.example.data.model.DashboardSummary
import com.example.data.repository.AppSettingsState
import com.example.data.repository.DashboardRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TeamRepository
import com.example.service.backup.BackupErrorCode
import com.example.service.backup.BackupValidationResult
import com.example.service.backup.LocalBackupService
import com.example.service.backup.ParsedBackupPayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data class Ready(val summary: DashboardSummary) : DashboardUiState
}

sealed interface RestoreDialogState {
    data object Hidden : RestoreDialogState
    data class ValidationError(val code: BackupErrorCode, val details: String) : RestoreDialogState
    data class ConfirmOverwrite(
        val payload: ParsedBackupPayload,
        val currentMemberCount: Int,
        val currentProjectCount: Int
    ) : RestoreDialogState
}

class MainViewModel(
    private val settingsRepository: SettingsRepository,
    private val dashboardRepository: DashboardRepository,
    private val teamRepository: TeamRepository,
    private val projectRepository: ProjectRepository,
    private val localBackupService: LocalBackupService
) : ViewModel() {

    val settingsState: StateFlow<AppSettingsState> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettingsState()
        )

    val dashboardState: StateFlow<DashboardUiState> = dashboardRepository.observeDashboardSummary()
        .map { DashboardUiState.Ready(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DashboardUiState.Loading
        )

    private val _restoreDialogState = MutableStateFlow<RestoreDialogState>(RestoreDialogState.Hidden)
    val restoreDialogState: StateFlow<RestoreDialogState> = _restoreDialogState.asStateFlow()

    private val _feedbackEvent = MutableStateFlow<UiFeedback?>(null)
    val feedbackEvent: StateFlow<UiFeedback?> = _feedbackEvent.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
        }
    }

    suspend fun generateBackupJson(): String = localBackupService.exportToJson()

    fun onBackupExportCompleted(fileName: String, success: Boolean) {
        viewModelScope.launch {
            if (success) {
                settingsRepository.recordBackupExport(fileName)
                _feedbackEvent.value = UiFeedback.BackupExportSuccess
            } else {
                _feedbackEvent.value = UiFeedback.BackupExportError
            }
        }
    }

    fun inspectBackupForRestore(rawJson: String) {
        viewModelScope.launch {
            when (val result = localBackupService.validateBackupJson(rawJson)) {
                is BackupValidationResult.Invalid -> {
                    _restoreDialogState.value = RestoreDialogState.ValidationError(
                        code = result.errorCode,
                        details = result.details
                    )
                }
                is BackupValidationResult.Valid -> {
                    val currentMembers = teamRepository.observeAllMembers().first().size
                    val currentProjects = projectRepository.observeProjectsWithAssignments().first().size
                    _restoreDialogState.value = RestoreDialogState.ConfirmOverwrite(
                        payload = result.payload,
                        currentMemberCount = currentMembers,
                        currentProjectCount = currentProjects
                    )
                }
            }
        }
    }

    fun confirmRestore(payload: ParsedBackupPayload) {
        viewModelScope.launch {
            localBackupService.restoreFromValidatedPayload(payload)
            _restoreDialogState.value = RestoreDialogState.Hidden
            _feedbackEvent.value = UiFeedback.BackupRestoreSuccess
        }
    }

    fun dismissRestoreDialog() {
        _restoreDialogState.value = RestoreDialogState.Hidden
    }

    fun consumeFeedback() {
        _feedbackEvent.value = null
    }

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val dashboardRepository: DashboardRepository,
        private val teamRepository: TeamRepository,
        private val projectRepository: ProjectRepository,
        private val localBackupService: LocalBackupService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                settingsRepository,
                dashboardRepository,
                teamRepository,
                projectRepository,
                localBackupService
            ) as T
        }
    }
}

enum class UiFeedback {
    BackupExportSuccess,
    BackupExportError,
    BackupRestoreSuccess
}
