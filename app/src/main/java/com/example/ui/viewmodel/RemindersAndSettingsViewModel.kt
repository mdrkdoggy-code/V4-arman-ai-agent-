package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.model.RecurrenceType
import com.example.data.model.ReminderKind
import com.example.data.model.ReminderWithDetails
import com.example.data.model.TaskPriority
import com.example.data.repository.AppSettingsState
import com.example.data.repository.CalendarOccasionRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.ReminderRepository
import com.example.data.repository.SettingsRepository
import com.example.service.notification.LocalNotificationScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RemindersTab {
    UPCOMING,
    COMPLETED
}

enum class ReminderUiMessage {
    SAVED,
    SNOOZED
}

data class RemindersUiState(
    val selectedTab: RemindersTab = RemindersTab.UPCOMING,
    val upcomingReminders: List<ReminderWithDetails> = emptyList(),
    val completedReminders: List<ReminderWithDetails> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val occasions: List<CalendarOccasionEntity> = emptyList()
)

class RemindersViewModel(
    private val reminderRepository: ReminderRepository,
    private val projectRepository: ProjectRepository,
    private val occasionRepository: CalendarOccasionRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(RemindersTab.UPCOMING)

    private val _messageEvent = MutableStateFlow<ReminderUiMessage?>(null)
    val messageEvent: StateFlow<ReminderUiMessage?> = _messageEvent.asStateFlow()

    val uiState: StateFlow<RemindersUiState> = combine(
        selectedTab,
        reminderRepository.observeAllRemindersWithDetails(),
        projectRepository.observeProjectsWithAssignments(),
        occasionRepository.observeAllOccasions()
    ) { tab, reminders, projects, occasions ->
        val personal = reminders.filter { it.reminder.kind == ReminderKind.PERSONAL_MANAGER }
        val upcoming = personal
            .filter { !it.reminder.isCompleted }
            .sortedBy { it.effectiveTriggerAtEpochMillis }
        val completed = personal
            .filter { it.reminder.isCompleted }
            .sortedByDescending { it.reminder.completedAtEpochMillis ?: it.reminder.updatedAtEpochMillis }

        RemindersUiState(
            selectedTab = tab,
            upcomingReminders = upcoming,
            completedReminders = completed,
            projects = projects.map { it.project },
            occasions = occasions.filter { it.isVisible }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RemindersUiState()
    )

    fun selectTab(tab: RemindersTab) {
        selectedTab.value = tab
    }

    fun savePersonalReminder(
        editingId: String?,
        title: String,
        description: String,
        dateEpochMillis: Long,
        timeMinutes: Int?,
        isEnabled: Boolean,
        repeatType: RecurrenceType,
        repeatWeekdaysMask: Int,
        repeatIntervalDays: Int,
        priority: TaskPriority,
        soundUri: String?,
        soundDisplayName: String,
        projectId: String?,
        occasionId: String?,
        notes: String
    ) {
        viewModelScope.launch {
            val preferExact = settingsRepository.settingsFlow.first().preferExactAlarms
            reminderRepository.savePersonalReminder(
                editingId = editingId,
                title = title,
                description = description,
                dateEpochMillis = dateEpochMillis,
                timeMinutes = timeMinutes,
                isEnabled = isEnabled,
                repeatType = repeatType,
                repeatWeekdaysMask = repeatWeekdaysMask,
                repeatIntervalDays = repeatIntervalDays,
                priority = priority,
                soundUri = soundUri,
                soundDisplayName = soundDisplayName,
                projectId = projectId,
                occasionId = occasionId,
                notes = notes,
                preferExactAlarms = preferExact
            )
            _messageEvent.value = ReminderUiMessage.SAVED
        }
    }

    fun toggleEnabled(reminderId: String, enabled: Boolean) {
        viewModelScope.launch {
            val preferExact = settingsRepository.settingsFlow.first().preferExactAlarms
            reminderRepository.toggleEnabled(reminderId, enabled, preferExact)
        }
    }

    fun snoozeReminder(reminderId: String, snoozeMinutes: Int) {
        viewModelScope.launch {
            val preferExact = settingsRepository.settingsFlow.first().preferExactAlarms
            reminderRepository.snoozeReminder(reminderId, snoozeMinutes, preferExact)
            _messageEvent.value = ReminderUiMessage.SNOOZED
        }
    }

    fun toggleCompleted(reminderId: String) {
        viewModelScope.launch {
            val preferExact = settingsRepository.settingsFlow.first().preferExactAlarms
            reminderRepository.toggleCompleted(reminderId, preferExact)
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            reminderRepository.deleteReminder(reminderId)
        }
    }

    fun consumeMessage() {
        _messageEvent.value = null
    }

    class Factory(
        private val reminderRepository: ReminderRepository,
        private val projectRepository: ProjectRepository,
        private val occasionRepository: CalendarOccasionRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RemindersViewModel(
                reminderRepository = reminderRepository,
                projectRepository = projectRepository,
                occasionRepository = occasionRepository,
                settingsRepository = settingsRepository
            ) as T
        }
    }
}

enum class NotificationSettingsMessage {
    TEST_SENT,
    PERMISSION_NEEDED,
    RESCHEDULED
}

class NotificationSettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val notificationScheduler: LocalNotificationScheduler
) : ViewModel() {

    val settingsState: StateFlow<AppSettingsState> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettingsState()
        )

    private val _feedback = MutableStateFlow<NotificationSettingsMessage?>(null)
    val feedback: StateFlow<NotificationSettingsMessage?> = _feedback.asStateFlow()

    fun hasNotificationPermission(): Boolean = notificationScheduler.hasPostNotificationPermission()

    fun canScheduleExactAlarms(): Boolean = notificationScheduler.canScheduleExactAlarms()

    fun updateNotificationSettings(defaultOffsetMinutes: Int, preferExactAlarms: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateNotificationSettings(defaultOffsetMinutes, preferExactAlarms)
            notificationScheduler.rescheduleAllActiveNotifications(preferExactAlarms)
        }
    }

    fun rescheduleAllNotifications() {
        viewModelScope.launch {
            val preferExact = settingsState.value.preferExactAlarms
            notificationScheduler.rescheduleAllActiveNotifications(preferExact)
            _feedback.value = NotificationSettingsMessage.RESCHEDULED
        }
    }

    fun sendTestNotification(title: String, body: String, soundUri: String? = null) {
        val ok = notificationScheduler.sendTestNotification(title, body, soundUri)
        _feedback.value = if (ok) {
            NotificationSettingsMessage.TEST_SENT
        } else {
            NotificationSettingsMessage.PERMISSION_NEEDED
        }
    }

    fun consumeFeedback() {
        _feedback.value = null
    }

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val notificationScheduler: LocalNotificationScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NotificationSettingsViewModel(settingsRepository, notificationScheduler) as T
        }
    }
}
