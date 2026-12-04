package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.AdminChecklistCompletionHistoryEntity
import com.example.data.local.entity.AdminChecklistItemEntity
import com.example.data.local.entity.AdminChecklistTemplateEntity
import com.example.data.model.AppLanguage
import com.example.data.model.RecurrenceType
import com.example.data.model.TaskPriority
import com.example.data.repository.ChecklistRepository
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ChecklistTab {
    TODAY,
    ALL,
    TEMPLATES,
    HISTORY
}

enum class ChecklistUiMessage {
    ITEM_SAVED,
    ROUTINE_APPLIED,
    TEMPLATE_SAVED
}

data class ChecklistUiState(
    val selectedTab: ChecklistTab = ChecklistTab.TODAY,
    val todayJalali: String = JalaliDateUtil.currentJalaliString(false),
    val todayItems: List<AdminChecklistItemEntity> = emptyList(),
    val allItems: List<AdminChecklistItemEntity> = emptyList(),
    val templates: List<AdminChecklistTemplateEntity> = emptyList(),
    val history: List<AdminChecklistCompletionHistoryEntity> = emptyList(),
    val completedTodayCount: Int = 0,
    val totalTodayCount: Int = 0
)

class ChecklistViewModel(
    private val checklistRepository: ChecklistRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(ChecklistTab.TODAY)

    private val _messageEvent = MutableStateFlow<ChecklistUiMessage?>(null)
    val messageEvent: StateFlow<ChecklistUiMessage?> = _messageEvent.asStateFlow()

    val uiState: StateFlow<ChecklistUiState> = combine(
        selectedTab,
        checklistRepository.observeAllItems(),
        checklistRepository.observeTemplates(),
        checklistRepository.observeHistory(150)
    ) { tab, allItems, templates, history ->
        val todayStr = JalaliDateUtil.currentJalaliString(false)
        val todayItems = allItems
            .filter { it.scheduledDateJalali <= todayStr || it.scheduledDateJalali == todayStr }
            .filter { it.scheduledDateJalali == todayStr || !it.isCompleted }
            .sortedWith(
                compareBy<AdminChecklistItemEntity>(
                    { it.isCompleted },
                    { it.scheduledDateJalali },
                    { it.optionalTimeMinutes ?: Int.MAX_VALUE },
                    { -it.priority.ordinal }
                )
            )
        val strictlyToday = allItems.filter { it.scheduledDateJalali == todayStr }

        ChecklistUiState(
            selectedTab = tab,
            todayJalali = todayStr,
            todayItems = todayItems,
            allItems = allItems,
            templates = templates,
            history = history,
            completedTodayCount = strictlyToday.count { it.isCompleted },
            totalTodayCount = strictlyToday.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ChecklistUiState()
    )

    fun selectTab(tab: ChecklistTab) {
        selectedTab.value = tab
    }

    fun saveItem(
        editingId: String?,
        templateId: String?,
        title: String,
        scheduledDateEpochMillis: Long,
        optionalTimeMinutes: Int?,
        priority: TaskPriority,
        recurrenceType: RecurrenceType,
        recurrenceWeekdaysMask: Int,
        recurrenceIntervalDays: Int,
        notes: String,
        reminderEnabled: Boolean,
        soundUri: String?
    ) {
        viewModelScope.launch {
            val preferExact = settingsRepository.settingsFlow.first().preferExactAlarms
            checklistRepository.saveItem(
                editingId = editingId,
                templateId = templateId,
                title = title,
                scheduledDateEpochMillis = scheduledDateEpochMillis,
                optionalTimeMinutes = optionalTimeMinutes,
                priority = priority,
                recurrenceType = recurrenceType,
                recurrenceWeekdaysMask = recurrenceWeekdaysMask,
                recurrenceIntervalDays = recurrenceIntervalDays,
                notes = notes,
                reminderEnabled = reminderEnabled,
                soundUri = soundUri,
                preferExactAlarms = preferExact
            )
            _messageEvent.value = ChecklistUiMessage.ITEM_SAVED
        }
    }

    fun toggleComplete(itemId: String) {
        viewModelScope.launch {
            val preferExact = settingsRepository.settingsFlow.first().preferExactAlarms
            checklistRepository.toggleComplete(itemId, preferExact)
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            checklistRepository.deleteItem(itemId)
        }
    }

    fun applyDailyRoutine(language: AppLanguage) {
        viewModelScope.launch {
            checklistRepository.applyDailyRoutineTemplate(language)
            _messageEvent.value = ChecklistUiMessage.ROUTINE_APPLIED
        }
    }

    fun saveTemplate(title: String, description: String) {
        viewModelScope.launch {
            checklistRepository.saveTemplate(title, description)
            _messageEvent.value = ChecklistUiMessage.TEMPLATE_SAVED
        }
    }

    fun deleteTemplate(templateId: String) {
        viewModelScope.launch {
            checklistRepository.deleteTemplate(templateId)
        }
    }

    fun consumeMessage() {
        _messageEvent.value = null
    }

    class Factory(
        private val checklistRepository: ChecklistRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ChecklistViewModel(checklistRepository, settingsRepository) as T
        }
    }
}
