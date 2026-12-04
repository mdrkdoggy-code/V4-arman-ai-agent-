package com.example.core.localization

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.core.util.JalaliDateUtil
import com.example.data.model.AppLanguage
import com.example.data.model.AssignmentStatus
import com.example.data.model.CalendarEventKind
import com.example.data.model.CalendarViewMode
import com.example.data.model.CampaignStatus
import com.example.data.model.ContentStatus
import com.example.data.model.DataSourceType
import com.example.data.model.MemberStatus
import com.example.data.model.OccasionCategory
import com.example.data.model.OccasionImportance
import com.example.data.model.ProductionStageStatus
import com.example.data.model.ProjectStatus
import com.example.data.model.RecurrenceType
import com.example.data.model.ReminderKind
import com.example.data.model.TaskCategory
import com.example.data.model.TaskOrigin
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.service.backup.BackupErrorCode
import com.example.service.calendar.ProviderSyncStatus

interface AppStrings {
    val language: AppLanguage
    val appName: String
    val appSubtitle: String
    val offlineBadge: String
    val phaseBadge: String

    // Main Navigation
    val navDashboard: String
    val navProjects: String
    val navMembers: String
    val navContentProduction: String
    val navCalendar: String
    val navTasks: String
    val navChecklist: String
    val navReminders: String
    val navNotificationSettings: String
    val navFinancials: String
    val navSettings: String
    val navMoreModules: String

    // Common Actions & Validation
    val save: String
    val cancel: String
    val edit: String
    val delete: String
    val create: String
    val confirm: String
    val close: String
    val back: String
    val retry: String
    val searchPlaceholder: String
    val filterAll: String
    val requiredFieldError: String
    val invalidEmailError: String
    val invalidJalaliDateError: String
    val noResultsTitle: String
    val noResultsSubtitle: String
    val loadingText: String
    val noneOption: String

    // Dashboard
    val dashboardHeaderTitle: String
    val dashboardHeaderSubtitle: String
    val metricActiveProjects: String
    val metricActiveMembers: String
    val metricPausedProjects: String
    val metricArchivedOrCompleted: String
    val metricContentItems: String
    val metricActiveCampaigns: String
    val quickActionsTitle: String
    val quickActionNewProject: String
    val quickActionNewMember: String
    val quickActionNewContent: String
    val quickActionCalendar: String
    val quickActionBackup: String
    val sectionProjectOverview: String
    val sectionTeamDistribution: String
    val sectionRecentProjects: String
    val sectionRecentMembers: String
    val sectionPreparedFuturePipeline: String
    val futureSlotTodayTasks: String
    val futureSlotTomorrowTasks: String
    val futureSlotOverdueTasks: String
    val futureSlotUpcomingOccasions: String
    val futureSlotPendingApprovals: String
    val futureSlotFinancialOverview: String
    val futureSlotNotEnabledYet: String
    val emptyProjectsDashboard: String
    val emptyMembersDashboard: String
    val assignedCountFormat: String

    // Team Members
    val membersTitle: String
    val addMember: String
    val editMember: String
    val memberFullName: String
    val memberEmail: String
    val memberPhone: String
    val memberContactInfo: String
    val memberInternalNotes: String
    val memberPickAvatar: String
    val memberClearAvatar: String
    val memberStatusActive: String
    val memberStatusInactive: String
    val memberStatusArchived: String
    val memberDeactivate: String
    val memberActivate: String
    val memberArchive: String
    val memberConfirmStatusTitle: String
    val memberConfirmDeactivateMessage: String
    val memberConfirmArchiveMessage: String
    val memberConfirmActivateMessage: String
    val memberDateAdded: String
    val memberAssignedProjects: String
    val memberNoAssignments: String
    val memberActivityHistory: String
    val memberProfileTitle: String
    val openEmployeeCalendarAction: String
    val emptyMembersTitle: String
    val emptyMembersSubtitle: String
    val memberSavedMessage: String
    val memberStatusUpdatedMessage: String

    // Projects
    val projectsTitle: String
    val addProject: String
    val editProject: String
    val projectName: String
    val projectClientName: String
    val projectDescription: String
    val projectStartDateJalali: String
    val projectEndDateJalali: String
    val projectDateHint: String
    val projectInternalNotes: String
    val projectMonthlyTargetsTitle: String
    val targetReels: String
    val targetPosts: String
    val targetStories: String
    val targetMotion: String
    val targetNotes: String
    val projectStatusActive: String
    val projectStatusPaused: String
    val projectStatusCompleted: String
    val projectStatusArchived: String
    val projectPauseAction: String
    val projectReopenAction: String
    val projectCompleteAction: String
    val projectArchiveAction: String
    val projectConfirmStatusTitle: String
    val projectConfirmArchiveMessage: String
    val projectConfirmPauseMessage: String
    val projectConfirmReopenMessage: String
    val projectDetailTitle: String
    val openProjectCalendarAction: String
    val projectTeamMembers: String
    val assignMemberToProject: String
    val editAssignment: String
    val assignmentRoleLabel: String
    val assignmentRoleHint: String
    val assignmentResponsibilitiesLabel: String
    val assignmentNotesLabel: String
    val assignmentStatusLabel: String
    val assignmentStatusActive: String
    val assignmentStatusPaused: String
    val assignmentStatusCompleted: String
    val assignmentStatusRemoved: String
    val assignmentDateLabel: String
    val noMembersAvailableToAssign: String
    val projectNoTeamAssigned: String
    val emptyProjectsTitle: String
    val emptyProjectsSubtitle: String
    val projectSavedMessage: String
    val projectStatusUpdatedMessage: String
    val assignmentSavedMessage: String

    // Content Production & Stages (Phase 02)
    val contentTitle: String
    val addContentItem: String
    val editContentItem: String
    val contentDetailTitle: String
    val contentTitleLabel: String
    val contentProjectLabel: String
    val contentTypeLabel: String
    val addCustomContentType: String
    val customContentTypeNameFa: String
    val customContentTypeNameEn: String
    val contentDescriptionLabel: String
    val contentOccasionOptional: String
    val contentCampaignOptional: String
    val contentPlannedDatesTitle: String
    val contentActualDatesTitle: String
    val contentDatesPreservedHint: String
    val plannedProductionDateLabel: String
    val plannedDeliveryDateLabel: String
    val plannedPublicationDateLabel: String
    val actualProductionDateLabel: String
    val actualDeliveryDateLabel: String
    val actualPublicationDateLabel: String
    val contentOverallStatusLabel: String
    val contentInternalNotesLabel: String
    val createProjectFirstMessage: String
    val emptyContentTitle: String
    val emptyContentSubtitle: String
    val contentSavedMessage: String
    val contentDeletedMessage: String
    val confirmDeleteContentTitle: String
    val confirmDeleteContentMessage: String
    val rescheduleDatesAction: String

    // Production Stages & Templates
    val productionStagesTitle: String
    val addExtraStageAction: String
    val editStageTitle: String
    val manageStageTemplatesAction: String
    val stageTemplatesTitle: String
    val stageTemplatesSubtitle: String
    val addStageTemplateAction: String
    val stageNameLabel: String
    val stageNameFaLabel: String
    val stageNameEnLabel: String
    val stageAssigneeLabel: String
    val unassignedLabel: String
    val stageStatusLabel: String
    val stagePlannedStartLabel: String
    val stagePlannedDeadlineLabel: String
    val stageActualCompletionLabel: String
    val stageNotesLabel: String
    val stagePlannedFeeLabel: String
    val stageActivityQtyLabel: String
    val stageEnabledForFutureLabel: String
    val stageIsExtraBadge: String
    val stagePreparedApprovalBadge: String
    val stageCostPrepHint: String
    val stageSavedMessage: String
    val stageTemplateSavedMessage: String

    // Three Calendars, Occasions & Campaigns (Phase 02)
    val calendarTabMaster: String
    val calendarTabProject: String
    val calendarTabEmployee: String
    val calendarTabOccasions: String
    val calendarTabCampaigns: String
    val viewMonthly: String
    val viewWeekly: String
    val viewDaily: String
    val calendarTodayButton: String
    val calendarSelectProject: String
    val calendarSelectEmployee: String
    val calendarFilterTypeLabel: String
    val calendarFilterStageLabel: String
    val calendarFilterStatusLabel: String
    val calendarFilterOccasionCatLabel: String
    val calendarNoEventsForDay: String
    val calendarEmployeeNotePhase03: String
    val calendarLegendPlanned: String
    val calendarLegendCompleted: String
    val calendarLegendAttention: String
    val calendarLegendImportantOccasion: String
    val calendarLegendCampaign: String
    val calendarRescheduleTitle: String

    // Occasions & Modular Sync
    val calendarSyncCardTitle: String
    val calendarLastSyncLabel: String
    val calendarNeverSynced: String
    val calendarManualSyncButton: String
    val calendarConfigureFeedsButton: String
    val calendarSyncUrlsTitle: String
    val calendarIranianFeedUrlLabel: String
    val calendarInternationalFeedUrlLabel: String
    val calendarCommercialFeedUrlLabel: String
    val calendarFeedUrlHint: String
    val calendarSyncOfflineWarning: String
    val calendarSyncPendingInfo: String
    val calendarSyncSuccessFormat: String
    val calendarSyncPartialFormat: String
    val calendarAddCustomOccasion: String
    val calendarEditCustomOccasion: String
    val calendarOccasionTitleFa: String
    val calendarOccasionTitleEn: String
    val calendarOccasionDateJalali: String
    val calendarOccasionCategoryLabel: String
    val calendarOccasionImportanceLabel: String
    val calendarOccasionDescriptionLabel: String
    val calendarOccasionIsHoliday: String
    val calendarOccasionIsLunar: String
    val calendarOccasionVisibleGlobal: String
    val calendarOccasionSaved: String
    val calendarOccasionDeleted: String
    val calendarConfirmDeleteOccasion: String
    val calendarSourceLocal: String
    val calendarSourceOnline: String
    val calendarStoredOccasionsCount: String
    val occasionProjectVisibilityTitle: String
    val occasionProjectAssociatedLabel: String
    val occasionProjectVisibleLabel: String
    val occasionCreateCampaignAction: String

    // Campaigns
    val campaignsTitle: String
    val addCampaignAction: String
    val editCampaignTitle: String
    val campaignTitleLabel: String
    val campaignDescriptionLabel: String
    val campaignTargetDateLabel: String
    val campaignStatusLabel: String
    val campaignProjectsLabel: String
    val campaignLinkedOccasionLabel: String
    val campaignIndependentHint: String
    val campaignAddContentAction: String
    val campaignSavedMessage: String
    val emptyCampaignsTitle: String
    val emptyCampaignsSubtitle: String

    // Settings, Backup & Future Phase 04
    val settingsTitle: String
    val settingsLanguageSection: String
    val settingsLanguagePersian: String
    val settingsLanguageEnglish: String
    val settingsOfflineSection: String
    val settingsOfflineTitle: String
    val settingsOfflineDescription: String
    val settingsBackupSection: String
    val settingsExportBackup: String
    val settingsRestoreBackup: String
    val settingsLastBackupLabel: String
    val settingsNeverBackedUp: String
    val backupExportSuccess: String
    val backupExportError: String
    val backupValidationFailedTitle: String
    val backupConfirmRestoreTitle: String
    val backupConfirmRestoreMessageFormat: String
    val backupRestoreSuccess: String
    val futureModuleBadge: String
    val futureFinancialsTitle: String
    val futureFinancialsDescription: String

    // Phase 03 — Calendar integration toggles
    val calendarShowCancelledTasksLabel: String

    // Phase 03 — Tasks & Scheduling
    val tasksTitle: String
    val taskTabToday: String
    val taskTabTomorrow: String
    val taskTabWeek: String
    val taskTabAll: String
    val addTaskAction: String
    val editTaskTitle: String
    val taskDetailTitle: String
    val taskTitleLabel: String
    val taskDescriptionLabel: String
    val taskProjectLabel: String
    val taskNoProjectLabel: String
    val taskAssigneeLabel: String
    val taskRelatedContentLabel: String
    val taskRelatedStageLabel: String
    val taskCategoryLabel: String
    val taskOriginLabel: String
    val taskPriorityLabel: String
    val taskStatusLabel: String
    val taskPlannedDateLabel: String
    val taskPlannedTimeLabel: String
    val taskDeadlineDateLabel: String
    val taskDeadlineTimeLabel: String
    val taskTimeHint: String
    val taskActualCompletionDateLabel: String
    val taskActualCompletionTimeLabel: String
    val taskNotesLabel: String
    val taskDatesPreservedHint: String
    val taskOverdueBadge: String
    val taskOverdueDaysFormat: String
    val taskOverdueTodayLabel: String
    val taskActionComplete: String
    val taskActionCancel: String
    val taskActionReopen: String
    val taskActionReschedule: String
    val taskActionGenerateMessage: String
    val taskActionStartWork: String
    val taskActionSendForReview: String
    val taskHistoryTitle: String
    val taskFilterOverdueOnly: String
    val taskFilterDateRangeFrom: String
    val taskFilterDateRangeTo: String
    val taskWeekPrev: String
    val taskWeekNext: String
    val taskEmptyToday: String
    val taskEmptyTomorrow: String
    val taskEmptyAll: String
    val taskSavedMessage: String
    val taskStatusUpdatedMessage: String
    val taskDeletedMessage: String
    val confirmDeleteTaskTitle: String
    val confirmDeleteTaskMessage: String

    // Phase 03 — Task Reminders (Manager Device Local Only)
    val taskReminderEnableLabel: String
    val taskReminderManagerDeviceHint: String
    val taskReminderOffsetLabel: String
    val reminderOffset15m: String
    val reminderOffset30m: String
    val reminderOffset1h: String
    val reminderOffset90m: String
    val reminderOffset2h: String
    val reminderOffsetCustomHint: String

    // Phase 03 — Admin Daily Checklist
    val checklistTitle: String
    val checklistSubtitle: String
    val checklistTabToday: String
    val checklistTabAll: String
    val checklistTabTemplates: String
    val checklistTabHistory: String
    val addChecklistItemAction: String
    val editChecklistItemTitle: String
    val applyDailyRoutineButton: String
    val checklistTimeOptionalLabel: String
    val checklistRecurrenceLabel: String
    val checklistIntervalDaysLabel: String
    val checklistWeekdaysLabel: String
    val checklistRecurringHint: String
    val checklistSaveTemplateAction: String
    val checklistTemplateTitleLabel: String
    val checklistTemplateDescLabel: String
    val checklistSavedMessage: String
    val checklistRoutineAppliedMessage: String
    val emptyChecklistTitle: String
    val emptyChecklistSubtitle: String
    val checklistHistoryEmpty: String

    // Phase 03 — Personal Manager Reminders
    val remindersTitle: String
    val remindersTabUpcoming: String
    val remindersTabCompleted: String
    val addReminderAction: String
    val editReminderTitle: String
    val reminderEnabledLabel: String
    val reminderDateLabel: String
    val reminderTimeOptionalLabel: String
    val reminderOccasionOptionalLabel: String
    val reminderSnoozeLabel: String
    val snooze10m: String
    val snooze30m: String
    val snooze1h: String
    val reminderSavedMessage: String
    val reminderSnoozedMessage: String
    val emptyRemindersTitle: String
    val emptyRemindersSubtitle: String

    // Phase 03 — Sound Selection & Notification Settings Engine
    val soundSectionLabel: String
    val soundDefaultSystem: String
    val soundPickFromDevice: String
    val soundPreviewPlay: String
    val soundPreviewStop: String
    val soundResetDefault: String
    val soundMissingFallbackWarning: String
    val soundPreviewFailedWarning: String
    val notificationSettingsTitle: String
    val notificationPermissionTitle: String
    val notificationPermissionGranted: String
    val notificationPermissionMissing: String
    val notificationPermissionGrantAction: String
    val exactAlarmTitle: String
    val exactAlarmGranted: String
    val exactAlarmRestricted: String
    val exactAlarmOpenSettings: String
    val batteryOptimizationTitle: String
    val batteryOptimizationDesc: String
    val defaultOffsetSettingTitle: String
    val preferExactAlarmsLabel: String
    val sendTestNotificationButton: String
    val rescheduleAllNotificationsButton: String
    val testNotificationSentMessage: String
    val testNotificationNeedsPermissionMessage: String
    val notificationsRescheduledMessage: String

    // Phase 03 — Message Generator
    val messageGeneratorTitle: String
    val messageTemplateSelectLabel: String
    val messageBodyPreviewLabel: String
    val messageCopyAction: String
    val messageCopiedToast: String
    val messageSaveCustomTemplateAction: String
    val messageCustomTemplateTitleLabel: String
    val messagePlaceholdersHint: String

    // Phase 03 — Operational Manager Dashboard
    val dashboardTodayTasksTitle: String
    val dashboardTomorrowTasksTitle: String
    val dashboardOverdueTasksTitle: String
    val dashboardWaitingReviewTitle: String
    val dashboardChecklistRemindersTitle: String
    val dashboardUpcomingOccasionsCampaignsTitle: String
    val dashboardProjectProgressTitle: String
    val quickActionNewTask: String
    val quickActionNewReminder: String
    val dashboardViewAllTasks: String
    val dashboardOpenChecklist: String
    val dashboardOpenReminders: String
    val dashboardProgressContentFormat: String
    val dashboardProgressTaskFormat: String
    val dashboardChecklistProgressFormat: String
    val dashboardNoOverdueGood: String
    val dashboardNoWaitingReview: String

    // Phase 04 — Integration Labels
    val openFinancialProfileAction: String
    val openProjectFinancialsAction: String
    val prepareFinancialDraftAction: String
    val taskReopenedFinanceWarning: String
    val dashboardOpenFinancials: String

    fun memberStatusLabel(status: MemberStatus): String = when (status) {
        MemberStatus.ACTIVE -> memberStatusActive
        MemberStatus.INACTIVE -> memberStatusInactive
        MemberStatus.ARCHIVED -> memberStatusArchived
    }

    fun projectStatusLabel(status: ProjectStatus): String = when (status) {
        ProjectStatus.ACTIVE -> projectStatusActive
        ProjectStatus.PAUSED -> projectStatusPaused
        ProjectStatus.COMPLETED -> projectStatusCompleted
        ProjectStatus.ARCHIVED -> projectStatusArchived
    }

    fun assignmentStatusLabel(status: AssignmentStatus): String = when (status) {
        AssignmentStatus.ACTIVE -> assignmentStatusActive
        AssignmentStatus.PAUSED -> assignmentStatusPaused
        AssignmentStatus.COMPLETED -> assignmentStatusCompleted
        AssignmentStatus.REMOVED -> assignmentStatusRemoved
    }

    fun contentStatusLabel(status: ContentStatus): String = when (status) {
        ContentStatus.PLANNED -> if (language == AppLanguage.FA) "برنامه‌ریزی‌شده" else "Planned"
        ContentStatus.IN_PRODUCTION -> if (language == AppLanguage.FA) "در حال تولید" else "In Production"
        ContentStatus.AWAITING_PUBLICATION, ContentStatus.REVIEW, ContentStatus.APPROVED ->
            if (language == AppLanguage.FA) "در انتظار انتشار" else "Awaiting Publication"
        ContentStatus.PUBLISHED -> if (language == AppLanguage.FA) "منتشرشده" else "Published"
        ContentStatus.CANCELLED -> if (language == AppLanguage.FA) "لغوشده" else "Cancelled"
    }

    fun stageStatusLabel(status: ProductionStageStatus): String = when (status) {
        ProductionStageStatus.NOT_STARTED -> if (language == AppLanguage.FA) "شروع‌نشده" else "Not Started"
        ProductionStageStatus.PLANNED -> if (language == AppLanguage.FA) "برنامه‌ریزی‌شده" else "Planned"
        ProductionStageStatus.IN_PROGRESS -> if (language == AppLanguage.FA) "در حال انجام" else "In Progress"
        ProductionStageStatus.WAITING_FOR_REVIEW -> if (language == AppLanguage.FA) "در انتظار بررسی" else "Waiting for Review"
        ProductionStageStatus.APPROVED -> if (language == AppLanguage.FA) "تأییدشده" else "Approved"
        ProductionStageStatus.COMPLETED -> if (language == AppLanguage.FA) "تکمیل‌شده" else "Completed"
        ProductionStageStatus.REJECTED -> if (language == AppLanguage.FA) "نیازمند اصلاح" else "Rejected"
        ProductionStageStatus.CANCELLED -> if (language == AppLanguage.FA) "لغوشده" else "Cancelled"
    }

    fun campaignStatusLabel(status: CampaignStatus): String = when (status) {
        CampaignStatus.PLANNED -> if (language == AppLanguage.FA) "برنامه‌ریزی‌شده" else "Planned"
        CampaignStatus.ACTIVE -> if (language == AppLanguage.FA) "فعال" else "Active"
        CampaignStatus.COMPLETED -> if (language == AppLanguage.FA) "تکمیل‌شده" else "Completed"
        CampaignStatus.CANCELLED -> if (language == AppLanguage.FA) "لغوشده" else "Cancelled"
    }

    fun occasionSourceLabel(sourceType: DataSourceType): String = when (sourceType) {
        DataSourceType.LOCAL_ADMIN -> calendarSourceLocal
        DataSourceType.ONLINE_SYNCED -> calendarSourceOnline
    }

    fun occasionCategoryLabel(category: OccasionCategory): String = when (category) {
        OccasionCategory.IRANIAN_NATIONAL -> if (language == AppLanguage.FA) "ملی ایران" else "Iranian National"
        OccasionCategory.IRANIAN_RELIGIOUS -> if (language == AppLanguage.FA) "مذهبی ایران" else "Iranian Religious"
        OccasionCategory.IRANIAN_OFFICIAL_HOLIDAY, OccasionCategory.IRANIAN_OFFICIAL ->
            if (language == AppLanguage.FA) "تعطیل رسمی ایران" else "Official Iranian Holiday"
        OccasionCategory.INTERNATIONAL -> if (language == AppLanguage.FA) "بین‌المللی" else "International"
        OccasionCategory.COMMERCIAL_MARKETING -> if (language == AppLanguage.FA) "تجاری و بازاریابی" else "Commercial & Marketing"
        OccasionCategory.CUSTOM_ADMIN -> if (language == AppLanguage.FA) "سفارشی مدیر" else "Custom Admin"
    }

    fun occasionImportanceLabel(importance: OccasionImportance): String = when (importance) {
        OccasionImportance.LOW -> if (language == AppLanguage.FA) "کم" else "Low"
        OccasionImportance.NORMAL -> if (language == AppLanguage.FA) "عادی" else "Normal"
        OccasionImportance.HIGH -> if (language == AppLanguage.FA) "بالا" else "High"
        OccasionImportance.CRITICAL -> if (language == AppLanguage.FA) "حیاتی" else "Critical"
    }

    fun calendarViewModeLabel(mode: CalendarViewMode): String = when (mode) {
        CalendarViewMode.MONTHLY -> viewMonthly
        CalendarViewMode.WEEKLY -> viewWeekly
        CalendarViewMode.DAILY -> viewDaily
    }

    fun eventKindLabel(kind: CalendarEventKind): String = when (kind) {
        CalendarEventKind.PRODUCTION -> if (language == AppLanguage.FA) "تولید" else "Production"
        CalendarEventKind.DELIVERY -> if (language == AppLanguage.FA) "تحویل" else "Delivery"
        CalendarEventKind.PUBLICATION -> if (language == AppLanguage.FA) "انتشار" else "Publication"
        CalendarEventKind.STAGE_DEADLINE -> if (language == AppLanguage.FA) "ددلاین مرحله" else "Stage Deadline"
        CalendarEventKind.TASK -> if (language == AppLanguage.FA) "وظیفه" else "Task"
        CalendarEventKind.PERSONAL_REMINDER -> if (language == AppLanguage.FA) "یادآور شخصی" else "Personal Reminder"
        CalendarEventKind.OCCASION -> if (language == AppLanguage.FA) "مناسبت" else "Occasion"
        CalendarEventKind.CAMPAIGN -> if (language == AppLanguage.FA) "کمپین" else "Campaign"
    }

    fun taskStatusLabel(status: TaskStatus): String = when (status) {
        TaskStatus.NOT_STARTED, TaskStatus.TODO -> if (language == AppLanguage.FA) "شروع‌نشده" else "Not Started"
        TaskStatus.PLANNED, TaskStatus.BLOCKED -> if (language == AppLanguage.FA) "برنامه‌ریزی‌شده" else "Planned"
        TaskStatus.IN_PROGRESS -> if (language == AppLanguage.FA) "در حال انجام" else "In Progress"
        TaskStatus.WAITING_FOR_REVIEW -> if (language == AppLanguage.FA) "در انتظار بررسی" else "Waiting for Review"
        TaskStatus.COMPLETED -> if (language == AppLanguage.FA) "تکمیل‌شده" else "Completed"
        TaskStatus.CANCELLED -> if (language == AppLanguage.FA) "لغوشده" else "Cancelled"
    }

    fun taskPriorityLabel(priority: TaskPriority): String = when (priority) {
        TaskPriority.LOW -> if (language == AppLanguage.FA) "کم" else "Low"
        TaskPriority.NORMAL -> if (language == AppLanguage.FA) "عادی" else "Normal"
        TaskPriority.HIGH -> if (language == AppLanguage.FA) "بالا" else "High"
        TaskPriority.URGENT -> if (language == AppLanguage.FA) "فوری" else "Urgent"
    }

    fun taskCategoryLabel(category: TaskCategory): String = when (category) {
        TaskCategory.PRODUCTION -> if (language == AppLanguage.FA) "تولید" else "Production"
        TaskCategory.REVIEW -> if (language == AppLanguage.FA) "بررسی و بازبینی" else "Review"
        TaskCategory.COORDINATION -> if (language == AppLanguage.FA) "هماهنگی تیم" else "Coordination"
        TaskCategory.ADMIN -> if (language == AppLanguage.FA) "مدیریتی" else "Admin"
        TaskCategory.CREATIVE -> if (language == AppLanguage.FA) "خلاقیت و ایده" else "Creative"
        TaskCategory.PERSONAL -> if (language == AppLanguage.FA) "شخصی مدیر" else "Personal"
        TaskCategory.OTHER -> if (language == AppLanguage.FA) "سایر" else "Other"
    }

    fun taskOriginLabel(origin: TaskOrigin): String = when (origin) {
        TaskOrigin.PRODUCTION_STAGE -> if (language == AppLanguage.FA) "مرحله تولید" else "Production Stage"
        TaskOrigin.EXTRA_STAGE_ACTIVITY -> if (language == AppLanguage.FA) "فعالیت اضافه" else "Extra Activity"
        TaskOrigin.ADMIN_ASSIGNED -> if (language == AppLanguage.FA) "تعریف‌شده توسط مدیر" else "Admin Assigned"
        TaskOrigin.ADMIN_INDEPENDENT -> if (language == AppLanguage.FA) "کار مستقل مدیریتی" else "Independent Admin"
        TaskOrigin.PERSONAL_REMINDER -> if (language == AppLanguage.FA) "یادآور شخصی" else "Personal Reminder"
    }

    fun recurrenceLabel(type: RecurrenceType): String = when (type) {
        RecurrenceType.NONE -> if (language == AppLanguage.FA) "بدون تکرار" else "No Repeat"
        RecurrenceType.DAILY -> if (language == AppLanguage.FA) "هر روز" else "Every Day"
        RecurrenceType.SELECTED_WEEKDAYS -> if (language == AppLanguage.FA) "روزهای منتخب هفته" else "Selected Weekdays"
        RecurrenceType.WEEKLY -> if (language == AppLanguage.FA) "هفتگی" else "Weekly"
        RecurrenceType.MONTHLY -> if (language == AppLanguage.FA) "ماهانه (شمسی)" else "Monthly (Jalali)"
        RecurrenceType.CUSTOM_DAYS -> if (language == AppLanguage.FA) "بازه دلخواه (روزانه)" else "Custom Interval (Days)"
    }

    fun reminderKindLabel(kind: ReminderKind): String = when (kind) {
        ReminderKind.PERSONAL_MANAGER -> if (language == AppLanguage.FA) "یادآور شخصی مدیر" else "Personal Manager Reminder"
        ReminderKind.EMPLOYEE_TASK_DEADLINE -> if (language == AppLanguage.FA) "هشدار کار عضو (گوشی مدیر)" else "Task Alert (Manager Device)"
    }

    fun providerSyncStatusLabel(status: ProviderSyncStatus): String = when (status) {
        ProviderSyncStatus.SYNCED -> if (language == AppLanguage.FA) "همگام‌سازی موفق" else "Synced"
        ProviderSyncStatus.PENDING_CONFIGURATION -> if (language == AppLanguage.FA) "نیازمند تنظیم منبع" else "Pending Feed URL"
        ProviderSyncStatus.OFFLINE -> if (language == AppLanguage.FA) "آفلاین" else "Offline"
        ProviderSyncStatus.ERROR -> if (language == AppLanguage.FA) "خطای دریافت" else "Fetch Error"
    }

    fun backupErrorMessage(code: BackupErrorCode): String = when (code) {
        BackupErrorCode.EMPTY_FILE -> if (language == AppLanguage.FA) "فایل پشتیبان خالی است." else "The selected backup file is empty."
        BackupErrorCode.MALFORMED_JSON -> if (language == AppLanguage.FA) "ساختار JSON فایل پشتیبان معتبر نیست." else "Malformed JSON structure in backup file."
        BackupErrorCode.UNSUPPORTED_APP_SIGNATURE -> if (language == AppLanguage.FA) "این فایل متعلق به آرمان ایجنت نیست." else "File signature does not belong to ARMAN AGENT."
        BackupErrorCode.UNSUPPORTED_SCHEMA_VERSION -> if (language == AppLanguage.FA) "نسخه ساختار فایل پشتیبان پشتیبانی نمی‌شود." else "Unsupported backup schema version."
        BackupErrorCode.CHECKSUM_MISMATCH -> if (language == AppLanguage.FA) "بررسی یکپارچگی فایل (Checksum) ناموفق بود؛ ممکن است فایل دستکاری یا خراب شده باشد." else "Integrity checksum mismatch; the backup file may be corrupted or modified."
        BackupErrorCode.BROKEN_REFERENTIAL_INTEGRITY -> if (language == AppLanguage.FA) "روابط داخلی بین داده‌های فایل پشتیبان ناسازگار است." else "Referential integrity check failed inside backup payload."
        BackupErrorCode.INVALID_RECORD_DATA -> if (language == AppLanguage.FA) "داده‌های برخی رکوردها در فایل پشتیبان نامعتبر است." else "One or more records in the backup file contain invalid fields."
    }

    fun formatDigits(text: String): String {
        return if (language == AppLanguage.FA) JalaliDateUtil.toPersianDigits(text) else text
    }

    fun formatInt(value: Int): String = formatDigits(value.toString())
}

private object PersianStrings : AppStrings {
    override val language = AppLanguage.FA
    override val appName = "ARMAN AGENT"
    override val appSubtitle = "مدیریت آفلاین آژانس تولید محتوا"
    override val offlineBadge = "آفلاین محلی"
    override val phaseBadge = "فاز ۰۴"

    override val navDashboard = "داشبورد"
    override val navProjects = "پروژه‌ها"
    override val navMembers = "تیم"
    override val navContentProduction = "تولید محتوا"
    override val navCalendar = "تقویم"
    override val navTasks = "وظایف"
    override val navChecklist = "چک‌لیست مدیر"
    override val navReminders = "یادآورها"
    override val navNotificationSettings = "تنظیمات اعلان‌ها"
    override val navFinancials = "امور مالی"
    override val navSettings = "تنظیمات"
    override val navMoreModules = "ماژول‌ها"

    override val save = "ذخیره"
    override val cancel = "انصراف"
    override val edit = "ویرایش"
    override val delete = "حذف"
    override val create = "ایجاد"
    override val confirm = "تأیید"
    override val close = "بستن"
    override val back = "بازگشت"
    override val retry = "تلاش مجدد"
    override val searchPlaceholder = "جستجو..."
    override val filterAll = "همه"
    override val requiredFieldError = "این فیلد الزامی است"
    override val invalidEmailError = "فرمت ایمیل معتبر نیست"
    override val invalidJalaliDateError = "تاریخ شمسی معتبر نیست (مثال: 1405/09/15)"
    override val noResultsTitle = "نتیجه‌ای یافت نشد"
    override val noResultsSubtitle = "عبارت جستجو یا فیلترها را تغییر دهید."
    override val loadingText = "در حال بارگذاری اطلاعات محلی..."
    override val noneOption = "بدون انتخاب"

    override val dashboardHeaderTitle = "نمای کلی آژانس"
    override val dashboardHeaderSubtitle = "تمام اطلاعات پروژه، تولید محتوا و تقویم‌ها روی حافظه محلی دستگاه ذخیره می‌شوند."
    override val metricActiveProjects = "پروژه‌های فعال"
    override val metricActiveMembers = "اعضای فعال"
    override val metricPausedProjects = "پروژه‌های متوقف"
    override val metricArchivedOrCompleted = "تکمیل / بایگانی"
    override val metricContentItems = "آیتم‌های محتوا"
    override val metricActiveCampaigns = "کمپین‌های فعال"
    override val quickActionsTitle = "اقدامات سریع"
    override val quickActionNewProject = "پروژه جدید"
    override val quickActionNewMember = "عضو جدید"
    override val quickActionNewContent = "محتوای جدید"
    override val quickActionCalendar = "تقویم جامع"
    override val quickActionBackup = "پشتیبان‌گیری"
    override val sectionProjectOverview = "خلاصه وضعیت پروژه‌ها"
    override val sectionTeamDistribution = "توزیع تیم در پروژه‌ها"
    override val sectionRecentProjects = "پروژه‌های اخیر"
    override val sectionRecentMembers = "اعضای اخیر تیم"
    override val sectionPreparedFuturePipeline = "شاخص‌های عملیاتی و فازهای بعدی"
    override val futureSlotTodayTasks = "محتواهای امروز"
    override val futureSlotTomorrowTasks = "محتواهای فردا"
    override val futureSlotOverdueTasks = "مراحل معوق"
    override val futureSlotUpcomingOccasions = "مناسبت‌های تقویم"
    override val futureSlotPendingApprovals = "در انتظار تأیید"
    override val futureSlotFinancialOverview = "نمای کلی مالی"
    override val futureSlotNotEnabledYet = "در فاز ۰۴ فعال می‌شود"
    override val emptyProjectsDashboard = "هنوز پروژه‌ای ثبت نشده است."
    override val emptyMembersDashboard = "هنوز عضوی به تیم اضافه نشده است."
    override val assignedCountFormat = "%s عضو فعال"

    override val membersTitle = "مدیریت اعضای تیم"
    override val addMember = "افزودن عضو جدید"
    override val editMember = "ویرایش اطلاعات عضو"
    override val memberFullName = "نام و نام خانوادگی"
    override val memberEmail = "ایمیل"
    override val memberPhone = "شماره تماس"
    override val memberContactInfo = "سایر راه‌های ارتباطی (تلگرام / آدرس)"
    override val memberInternalNotes = "یادداشت‌های داخلی مدیر"
    override val memberPickAvatar = "انتخاب تصویر پروفایل"
    override val memberClearAvatar = "حذف تصویر"
    override val memberStatusActive = "فعال"
    override val memberStatusInactive = "غیرفعال"
    override val memberStatusArchived = "بایگانی‌شده"
    override val memberDeactivate = "غیرفعال‌سازی"
    override val memberActivate = "فعال‌سازی مجدد"
    override val memberArchive = "بایگانی عضو"
    override val memberConfirmStatusTitle = "تغییر وضعیت عضو تیم"
    override val memberConfirmDeactivateMessage = "این عضو غیرفعال می‌شود اما سابقه پروژه‌ها و یادداشت‌های او محفوظ می‌ماند."
    override val memberConfirmArchiveMessage = "عضو به بایگانی منتقل می‌شود. سوابق تاریخی حذف نخواهند شد."
    override val memberConfirmActivateMessage = "آیا می‌خواهید وضعیت این عضو را دوباره فعال کنید؟"
    override val memberDateAdded = "تاریخ عضویت"
    override val memberAssignedProjects = "پروژه‌ها و نقش‌های اختصاصی"
    override val memberNoAssignments = "هنوز در هیچ پروژه‌ای تخصیص داده نشده است."
    override val memberActivityHistory = "تاریخچه فعالیت‌ها"
    override val memberProfileTitle = "پروفایل عضو تیم"
    override val openEmployeeCalendarAction = "تقویم کاری عضو"
    override val emptyMembersTitle = "هنوز عضو تیمی ثبت نشده است"
    override val emptyMembersSubtitle = "برای شروع، اعضای تولید محتوا، تدوین‌گرها و طراحان را به پایگاه داده محلی اضافه کنید."
    override val memberSavedMessage = "اطلاعات عضو در پایگاه داده محلی ذخیره شد."
    override val memberStatusUpdatedMessage = "وضعیت عضو تیم به‌روزرسانی شد."

    override val projectsTitle = "مدیریت پروژه‌ها"
    override val addProject = "ایجاد پروژه جدید"
    override val editProject = "ویرایش پروژه"
    override val projectName = "نام پروژه"
    override val projectClientName = "نام مشتری یا برند"
    override val projectDescription = "توضیحات پروژه"
    override val projectStartDateJalali = "تاریخ شروع (شمسی)"
    override val projectEndDateJalali = "تاریخ پایان اختیاری (شمسی)"
    override val projectDateHint = "1405/09/15"
    override val projectInternalNotes = "یادداشت‌های داخلی پروژه"
    override val projectMonthlyTargetsTitle = "اهداف ماهانه تولید محتوا"
    override val targetReels = "ریلز / ویدیو کوتاه"
    override val targetPosts = "پست / اسلاید"
    override val targetStories = "استوری"
    override val targetMotion = "موشن / تیزر"
    override val targetNotes = "توضیحات هدف محتوایی"
    override val projectStatusActive = "فعال"
    override val projectStatusPaused = "متوقف"
    override val projectStatusCompleted = "تکمیل‌شده"
    override val projectStatusArchived = "بایگانی‌شده"
    override val projectPauseAction = "توقف پروژه"
    override val projectReopenAction = "بازگشایی پروژه"
    override val projectCompleteAction = "تکمیل پروژه"
    override val projectArchiveAction = "بایگانی پروژه"
    override val projectConfirmStatusTitle = "تغییر وضعیت پروژه"
    override val projectConfirmArchiveMessage = "پروژه بایگانی می‌شود و تمام سوابق اعضا و یادداشت‌ها بدون حذف محفوظ می‌مانند."
    override val projectConfirmPauseMessage = "پروژه به‌صورت موقت متوقف می‌شود."
    override val projectConfirmReopenMessage = "پروژه دوباره به وضعیت فعال بازگردانده شود؟"
    override val projectDetailTitle = "جزئیات پروژه"
    override val openProjectCalendarAction = "تقویم تولید پروژه"
    override val projectTeamMembers = "تیم پروژه و نقش‌های اختصاصی"
    override val assignMemberToProject = "تخصیص عضو به پروژه"
    override val editAssignment = "ویرایش نقش در پروژه"
    override val assignmentRoleLabel = "نقش در این پروژه"
    override val assignmentRoleHint = "مثال: تدوین‌گر ویدیو، مدیر محتوا، طراح"
    override val assignmentResponsibilitiesLabel = "مسئولیت‌ها و شرح وظایف"
    override val assignmentNotesLabel = "یادداشت اختصاصی تخصیص"
    override val assignmentStatusLabel = "وضعیت تخصیص"
    override val assignmentStatusActive = "فعال"
    override val assignmentStatusPaused = "متوقف"
    override val assignmentStatusCompleted = "تکمیل‌شده"
    override val assignmentStatusRemoved = "خارج‌شده از پروژه"
    override val assignmentDateLabel = "تاریخ تخصیص"
    override val noMembersAvailableToAssign = "ابتدا از بخش اعضای تیم، یک عضو ایجاد کنید."
    override val projectNoTeamAssigned = "هنوز عضوی به این پروژه تخصیص داده نشده است."
    override val emptyProjectsTitle = "هنوز پروژه‌ای ثبت نشده است"
    override val emptyProjectsSubtitle = "پروژه‌های برندها و مشتریان را ایجاد کرده و اعضای تیم را به هر پروژه متصل کنید."
    override val projectSavedMessage = "اطلاعات پروژه در پایگاه داده محلی ذخیره شد."
    override val projectStatusUpdatedMessage = "وضعیت پروژه به‌روزرسانی شد."
    override val assignmentSavedMessage = "نقش و مسئولیت عضو در پروژه ثبت شد."

    override val contentTitle = "مدیریت تولید محتوا"
    override val addContentItem = "آیتم محتوای جدید"
    override val editContentItem = "ویرایش آیتم محتوا"
    override val contentDetailTitle = "جزئیات محتوا و مراحل تولید"
    override val contentTitleLabel = "عنوان محتوا"
    override val contentProjectLabel = "پروژه مرتبط"
    override val contentTypeLabel = "نوع محتوا"
    override val addCustomContentType = "نوع محتوای جدید"
    override val customContentTypeNameFa = "نام نوع محتوا (فارسی)"
    override val customContentTypeNameEn = "نام نوع محتوا (انگلیسی - اختیاری)"
    override val contentDescriptionLabel = "توضیحات و سناریو کلی"
    override val contentOccasionOptional = "مناسبت مرتبط (اختیاری)"
    override val contentCampaignOptional = "کمپین مرتبط (اختیاری)"
    override val contentPlannedDatesTitle = "تاریخ‌های برنامه‌ریزی‌شده (شمسی)"
    override val contentActualDatesTitle = "تاریخ‌های واقعی انجام‌شده (شمسی)"
    override val contentDatesPreservedHint = "ثبت تاریخ واقعی هرگز تاریخ برنامه‌ریزی‌شده را بازنویسی نمی‌کند."
    override val plannedProductionDateLabel = "تولید برنامه‌ریزی‌شده"
    override val plannedDeliveryDateLabel = "تحویل برنامه‌ریزی‌شده"
    override val plannedPublicationDateLabel = "انتشار برنامه‌ریزی‌شده"
    override val actualProductionDateLabel = "تکمیل واقعی تولید"
    override val actualDeliveryDateLabel = "تحویل واقعی"
    override val actualPublicationDateLabel = "انتشار واقعی"
    override val contentOverallStatusLabel = "وضعیت کلی محتوا"
    override val contentInternalNotesLabel = "یادداشت‌های داخلی"
    override val createProjectFirstMessage = "ابتدا یک پروژه فعال ایجاد کنید تا بتوانید آیتم محتوا ثبت کنید."
    override val emptyContentTitle = "هنوز محتوایی ثبت نشده است"
    override val emptyContentSubtitle = "ریلز، پست، استوری و کاروسل پروژه‌ها را با مراحل تولید، مسئولان و تاریخ‌های دقیق ثبت کنید."
    override val contentSavedMessage = "آیتم محتوا در پایگاه داده محلی ذخیره شد."
    override val contentDeletedMessage = "آیتم محتوا حذف شد."
    override val confirmDeleteContentTitle = "حذف آیتم محتوا"
    override val confirmDeleteContentMessage = "آیا از حذف این آیتم محتوا و مراحل آن مطمئن هستید؟"
    override val rescheduleDatesAction = "تغییر زمان‌بندی"

    override val productionStagesTitle = "مراحل تولید و فعالیت‌ها"
    override val addExtraStageAction = "افزودن مرحله / فعالیت جدید"
    override val editStageTitle = "ویرایش مرحله تولید"
    override val manageStageTemplatesAction = "الگوهای پیش‌فرض مراحل"
    override val stageTemplatesTitle = "مدیریت مراحل پیش‌فرض تولید"
    override val stageTemplatesSubtitle = "تغییر نام، ترتیب و فعال/غیرفعال‌سازی فقط برای محتواهای جدید اعمال می‌شود."
    override val addStageTemplateAction = "افزودن مرحله پیش‌فرض"
    override val stageNameLabel = "نام مرحله"
    override val stageNameFaLabel = "نام فارسی مرحله"
    override val stageNameEnLabel = "نام انگلیسی مرحله"
    override val stageAssigneeLabel = "مسئول انجام مرحله"
    override val unassignedLabel = "تخصیص‌نیافته"
    override val stageStatusLabel = "وضعیت مرحله"
    override val stagePlannedStartLabel = "شروع برنامه‌ریزی‌شده (شمسی)"
    override val stagePlannedDeadlineLabel = "ددلاین برنامه‌ریزی‌شده (شمسی)"
    override val stageActualCompletionLabel = "تکمیل واقعی (شمسی)"
    override val stageNotesLabel = "یادداشت مرحله"
    override val stagePlannedFeeLabel = "دستمزد توافقی پیشنهادی (تومان/ریال - اختیاری)"
    override val stageActivityQtyLabel = "تعداد / ضریب فعالیت"
    override val stageEnabledForFutureLabel = "فعال برای محتواهای جدید"
    override val stageIsExtraBadge = "فعالیت اضافه"
    override val stagePreparedApprovalBadge = "آماده تأیید فاز ۰۴"
    override val stageCostPrepHint = "فقط برای ثبت ساختار تعرفه ذخیره می‌شود؛ در فاز ۰۲ تراکنش مالی یا حقوق محاسبه نمی‌شود."
    override val stageSavedMessage = "مرحله تولید به‌روزرسانی شد."
    override val stageTemplateSavedMessage = "الگوی مرحله ذخیره شد."

    override val calendarTabMaster = "تقویم جامع مدیر"
    override val calendarTabProject = "تقویم پروژه"
    override val calendarTabEmployee = "تقویم کاری عضو"
    override val calendarTabOccasions = "مناسبت‌ها"
    override val calendarTabCampaigns = "کمپین‌ها"
    override val viewMonthly = "ماهانه"
    override val viewWeekly = "هفتگی"
    override val viewDaily = "روزانه"
    override val calendarTodayButton = "امروز"
    override val calendarSelectProject = "انتخاب پروژه"
    override val calendarSelectEmployee = "انتخاب عضو تیم"
    override val calendarFilterTypeLabel = "نوع محتوا"
    override val calendarFilterStageLabel = "مرحله"
    override val calendarFilterStatusLabel = "وضعیت"
    override val calendarFilterOccasionCatLabel = "دسته مناسبت"
    override val calendarNoEventsForDay = "در این تاریخ رویداد یا برنامه‌ای ثبت نشده است."
    override val calendarEmployeeNotePhase03 = "نمای تجمیعی مراحل تولید و وظایف عضو در تمام پروژه‌ها بدون تکرار، همراه با یادآور محلی روی گوشی مدیر."
    override val calendarLegendPlanned = "برنامه تولید"
    override val calendarLegendCompleted = "تکمیل / انتشار"
    override val calendarLegendAttention = "نیازمند توجه / تاخیر"
    override val calendarLegendImportantOccasion = "مناسبت مهم / تعطیل"
    override val calendarLegendCampaign = "کمپین"
    override val calendarRescheduleTitle = "ویرایش زمان‌بندی محتوا"

    override val calendarSyncCardTitle = "سرویس همگام‌سازی آنلاین مناسبت‌ها"
    override val calendarLastSyncLabel = "آخرین همگام‌سازی موفق"
    override val calendarNeverSynced = "هنوز همگام‌سازی آنلاین انجام نشده است"
    override val calendarManualSyncButton = "همگام‌سازی مناسبت‌ها"
    override val calendarConfigureFeedsButton = "تنظیم آدرس منابع"
    override val calendarSyncUrlsTitle = "منابع فید JSON مناسبت‌ها (اختیاری)"
    override val calendarIranianFeedUrlLabel = "آدرس فید رسمی ایران ({jalaliYear})"
    override val calendarInternationalFeedUrlLabel = "آدرس فید مناسبت‌های بین‌المللی"
    override val calendarCommercialFeedUrlLabel = "آدرس فید تجاری و بازاریابی"
    override val calendarFeedUrlHint = "https://example.com/occasions/{jalaliYear}.json"
    override val calendarSyncOfflineWarning = "دسترسی به اینترنت یا سرویس برقرار نیست. تمام مناسبت‌های ذخیره‌شده قبلی و سفارشی به‌صورت آفلاین در دسترس هستند."
    override val calendarSyncPendingInfo = "درخواست همگام‌سازی اجرا شد؛ برای دریافت خودکار، آدرس فید معتبر را در تنظیمات منبع وارد کنید. داده‌های آفلاین شما دست‌نخورده باقی ماندند."
    override val calendarSyncSuccessFormat = "همگام‌سازی سال %s با موفقیت انجام شد (%s رکورد بدون تکرار به‌روزرسانی شد)."
    override val calendarSyncPartialFormat = "همگام‌سازی جزئی سال %s انجام شد (%s رکورد ذخیره شد؛ برخی منابع نیازمند تنظیم آدرس هستند)."
    override val calendarAddCustomOccasion = "افزودن مناسبت سفارشی"
    override val calendarEditCustomOccasion = "ویرایش مناسبت"
    override val calendarOccasionTitleFa = "عنوان فارسی مناسبت"
    override val calendarOccasionTitleEn = "عنوان انگلیسی (اختیاری)"
    override val calendarOccasionDateJalali = "تاریخ شمسی (مثال: 1405/01/01)"
    override val calendarOccasionCategoryLabel = "دسته‌بندی مناسبت"
    override val calendarOccasionImportanceLabel = "درجه اهمیت"
    override val calendarOccasionDescriptionLabel = "توضیحات مناسبت"
    override val calendarOccasionIsHoliday = "تعطیل رسمی"
    override val calendarOccasionIsLunar = "مناسبت قمری (تطبیق‌پذیر پس از آپدیت)"
    override val calendarOccasionVisibleGlobal = "نمایش سراسری در تقویم"
    override val calendarOccasionSaved = "مناسبت در پایگاه داده محلی ذخیره شد."
    override val calendarOccasionDeleted = "مناسبت سفارشی حذف شد."
    override val calendarConfirmDeleteOccasion = "آیا از حذف این مناسبت سفارشی مطمئن هستید؟"
    override val calendarSourceLocal = "سفارشی مدیر"
    override val calendarSourceOnline = "همگام‌سازی آنلاین"
    override val calendarStoredOccasionsCount = "مناسبت‌های ذخیره‌شده"
    override val occasionProjectVisibilityTitle = "تنظیم نمایش و اتصال در پروژه‌ها"
    override val occasionProjectAssociatedLabel = "مرتبط با پروژه"
    override val occasionProjectVisibleLabel = "نمایش در تقویم پروژه"
    override val occasionCreateCampaignAction = "ساخت کمپین از این مناسبت"

    override val campaignsTitle = "برنامه‌ریزی کمپین‌ها"
    override val addCampaignAction = "کمپین جدید"
    override val editCampaignTitle = "ویرایش کمپین"
    override val campaignTitleLabel = "عنوان کمپین"
    override val campaignDescriptionLabel = "شرح و اهداف کمپین"
    override val campaignTargetDateLabel = "تاریخ هدف کمپین (شمسی)"
    override val campaignStatusLabel = "وضعیت کمپین"
    override val campaignProjectsLabel = "پروژه‌های درگیر در کمپین"
    override val campaignLinkedOccasionLabel = "مناسبت مرجع"
    override val campaignIndependentHint = "ویرایش یا حذف کمپین، مناسبت اصلی تقویم را تغییر نمی‌دهد."
    override val campaignAddContentAction = "افزودن محتوای جدید به کمپین"
    override val campaignSavedMessage = "کمپین در پایگاه داده محلی ذخیره شد."
    override val emptyCampaignsTitle = "هنوز کمپینی ایجاد نشده است"
    override val emptyCampaignsSubtitle = "از تب مناسبت‌ها یا از اینجا کمپین‌های بازاریابی بسازید و چند پروژه و محتوا را متصل کنید."

    override val settingsTitle = "تنظیمات و پشتیبان‌گیری"
    override val settingsLanguageSection = "زبان و جهت نمایش"
    override val settingsLanguagePersian = "فارسی (راست‌به‌چپ)"
    override val settingsLanguageEnglish = "English (LTR)"
    override val settingsOfflineSection = "وضعیت معماری آفلاین‌محور"
    override val settingsOfflineTitle = "پایگاه داده محلی SQLite / Room فعال است"
    override val settingsOfflineDescription = "تمام ماژول‌های پروژه، تولید محتوا، مراحل، تقویم‌ها و کمپین‌ها به‌صورت کاملاً آفلاین کار می‌کنند. تنها اتصال مجاز شبکه در برنامه، سرویس همگام‌سازی مناسبت‌های تقویم است."
    override val settingsBackupSection = "پشتیبان‌گیری محلی و بازیابی داده"
    override val settingsExportBackup = "خروجی فایل پشتیبان (JSON)"
    override val settingsRestoreBackup = "بازیابی از فایل پشتیبان"
    override val settingsLastBackupLabel = "آخرین پشتیبان‌گیری"
    override val settingsNeverBackedUp = "هنوز پشتیبانی تهیه نشده است"
    override val backupExportSuccess = "فایل پشتیبان محلی با موفقیت ذخیره شد."
    override val backupExportError = "خطا در ذخیره‌سازی فایل پشتیبان."
    override val backupValidationFailedTitle = "فایل پشتیبان نامعتبر است"
    override val backupConfirmRestoreTitle = "تأیید بازیابی اطلاعات محلی"
    override val backupConfirmRestoreMessageFormat = "فایل پشتیبان معتبر است (تاریخ: %s | %s عضو، %s پروژه، %s تخصیص، %s محتوا، %s کمپین). بازیابی این فایل جایگزین داده‌های فعلی (%s عضو، %s پروژه) می‌شود. ادامه می‌دهید؟"
    override val backupRestoreSuccess = "پایگاه داده با موفقیت از فایل پشتیبان بازیابی شد."
    override val futureModuleBadge = "فعال"
    override val futureFinancialsTitle = "مدیریت مالی و حسابداری"
    override val futureFinancialsDescription = "نرخ فعالیت‌ها، تأیید کارکرد، محاسبه حقوق همکاران، ثبت پرداخت‌ها، هزینه پروژه‌ها و خروجی گزارش CSV به‌صورت کاملاً آفلاین فعال است."

    override val calendarShowCancelledTasksLabel = "نمایش وظایف لغوشده"

    override val tasksTitle = "مدیریت و زمان‌بندی وظایف"
    override val taskTabToday = "امروز"
    override val taskTabTomorrow = "فردا"
    override val taskTabWeek = "هفته"
    override val taskTabAll = "همه و فیلتر"
    override val addTaskAction = "وظیفه جدید"
    override val editTaskTitle = "ویرایش وظیفه"
    override val taskDetailTitle = "جزئیات وظیفه"
    override val taskTitleLabel = "عنوان وظیفه"
    override val taskDescriptionLabel = "توضیحات وظیفه"
    override val taskProjectLabel = "پروژه مرتبط"
    override val taskNoProjectLabel = "بدون پروژه (مستقل)"
    override val taskAssigneeLabel = "عضو مسئول"
    override val taskRelatedContentLabel = "آیتم محتوای مرتبط (اختیاری)"
    override val taskRelatedStageLabel = "مرحله تولید مرتبط (اختیاری)"
    override val taskCategoryLabel = "دسته‌بندی وظیفه"
    override val taskOriginLabel = "منبع وظیفه"
    override val taskPriorityLabel = "اولویت"
    override val taskStatusLabel = "وضعیت وظیفه"
    override val taskPlannedDateLabel = "تاریخ برنامه‌ریزی (شمسی)"
    override val taskPlannedTimeLabel = "ساعت شروع (HH:mm اختیاری)"
    override val taskDeadlineDateLabel = "تاریخ ددلاین (شمسی)"
    override val taskDeadlineTimeLabel = "ساعت ددلاین (HH:mm اختیاری)"
    override val taskTimeHint = "14:30"
    override val taskActualCompletionDateLabel = "تاریخ تکمیل واقعی"
    override val taskActualCompletionTimeLabel = "ساعت تکمیل واقعی"
    override val taskNotesLabel = "یادداشت‌های داخلی مدیر"
    override val taskDatesPreservedHint = "ثبت تکمیل واقعی هرگز تاریخ برنامه‌ریزی یا ددلاین اولیه را تغییر نمی‌دهد."
    override val taskOverdueBadge = "عقب‌افتاده"
    override val taskOverdueDaysFormat = "%s روز تاخیر"
    override val taskOverdueTodayLabel = "ددلاین امروز گذشته است"
    override val taskActionComplete = "تکمیل وظیفه"
    override val taskActionCancel = "لغو وظیفه"
    override val taskActionReopen = "بازگشایی"
    override val taskActionReschedule = "تغییر زمان"
    override val taskActionGenerateMessage = "تولید پیام پیگیری"
    override val taskActionStartWork = "شروع انجام"
    override val taskActionSendForReview = "ارسال به بررسی"
    override val taskHistoryTitle = "تاریخچه وضعیت و تکمیل"
    override val taskFilterOverdueOnly = "فقط عقب‌افتاده"
    override val taskFilterDateRangeFrom = "از تاریخ (شمسی)"
    override val taskFilterDateRangeTo = "تا تاریخ (شمسی)"
    override val taskWeekPrev = "هفته قبل"
    override val taskWeekNext = "هفته بعد"
    override val taskEmptyToday = "برای امروز وظیفه برنامه‌ریزی‌شده یا عقب‌افتاده‌ای وجود ندارد."
    override val taskEmptyTomorrow = "برای فردا وظیفه‌ای برنامه‌ریزی نشده است."
    override val taskEmptyAll = "هنوز وظیفه‌ای ثبت نشده است."
    override val taskSavedMessage = "وظیفه در پایگاه داده محلی ذخیره شد."
    override val taskStatusUpdatedMessage = "وضعیت وظیفه به‌روزرسانی شد."
    override val taskDeletedMessage = "وظیفه حذف شد."
    override val confirmDeleteTaskTitle = "حذف وظیفه"
    override val confirmDeleteTaskMessage = "آیا از حذف این وظیفه و تاریخچه آن مطمئن هستید؟"

    override val taskReminderEnableLabel = "یادآور محلی روی گوشی مدیر"
    override val taskReminderManagerDeviceHint = "فقط روی گوشی مدیر به‌صورت آفلاین اعلان می‌دهد (پیامی برای کارمند ارسال نمی‌شود)."
    override val taskReminderOffsetLabel = "زمان اعلان پیش از ددلاین"
    override val reminderOffset15m = "۱۵ دقیقه قبل"
    override val reminderOffset30m = "۳۰ دقیقه قبل"
    override val reminderOffset1h = "۱ ساعت قبل"
    override val reminderOffset90m = "۱.۵ ساعت قبل"
    override val reminderOffset2h = "۲ ساعت قبل"
    override val reminderOffsetCustomHint = "دقیقه سفارشی"

    override val checklistTitle = "چک‌لیست روزانه مدیر"
    override val checklistSubtitle = "فهرست شخصی مدیر، مستقل از وظایف اعضای تیم و مراحل تولید."
    override val checklistTabToday = "امروز"
    override val checklistTabAll = "همه"
    override val checklistTabTemplates = "الگوها"
    override val checklistTabHistory = "تاریخچه انجام"
    override val addChecklistItemAction = "آیتم چک‌لیست جدید"
    override val editChecklistItemTitle = "ویرایش آیتم چک‌لیست"
    override val applyDailyRoutineButton = "افزودن روتین روزانه پیشنهادی"
    override val checklistTimeOptionalLabel = "ساعت اختیاری (HH:mm)"
    override val checklistRecurrenceLabel = "تنظیم تکرار"
    override val checklistIntervalDaysLabel = "هر چند روز یک‌بار؟"
    override val checklistWeekdaysLabel = "روزهای هفته (شنبه تا جمعه)"
    override val checklistRecurringHint = "با تیک زدن آیتم تکراری، نوبت بعدی به‌صورت خودکار و بدون تغییر تاریخچه قبلی ساخته می‌شود."
    override val checklistSaveTemplateAction = "ذخیره الگوی جدید"
    override val checklistTemplateTitleLabel = "عنوان الگو"
    override val checklistTemplateDescLabel = "توضیحات الگو"
    override val checklistSavedMessage = "آیتم چک‌لیست ذخیره شد."
    override val checklistRoutineAppliedMessage = "آیتم‌های روتین روزانه به چک‌لیست امروز اضافه شدند."
    override val emptyChecklistTitle = "چک‌لیست خالی است"
    override val emptyChecklistSubtitle = "آیتم‌های پیگیری شخصی خود را اضافه کنید یا از دکمه روتین روزانه استفاده کنید."
    override val checklistHistoryEmpty = "هنوز مورد تکمیل‌شده‌ای در تاریخچه ثبت نشده است."

    override val remindersTitle = "یادآورهای شخصی مدیر"
    override val remindersTabUpcoming = "پیش‌رو و فعال"
    override val remindersTabCompleted = "انجام‌شده"
    override val addReminderAction = "یادآور جدید"
    override val editReminderTitle = "ویرایش یادآور"
    override val reminderEnabledLabel = "اعلان فعال باشد"
    override val reminderDateLabel = "تاریخ یادآور (شمسی)"
    override val reminderTimeOptionalLabel = "ساعت یادآور (HH:mm)"
    override val reminderOccasionOptionalLabel = "مناسبت مرتبط (اختیاری)"
    override val reminderSnoozeLabel = "تعویق یادآور (Snooze)"
    override val snooze10m = "۱۰ دقیقه"
    override val snooze30m = "۳۰ دقیقه"
    override val snooze1h = "۱ ساعت"
    override val reminderSavedMessage = "یادآور محلی ذخیره و زمان‌بندی شد."
    override val reminderSnoozedMessage = "یادآور به تعویق افتاد."
    override val emptyRemindersTitle = "یادآوری ثبت نشده است"
    override val emptyRemindersSubtitle = "یادآورهای شخصی و مستقل مدیریتی خود را با صدای دلخواه زمان‌بندی کنید."

    override val soundSectionLabel = "صدای زنگ اعلان"
    override val soundDefaultSystem = "صدای پیش‌فرض سیستم"
    override val soundPickFromDevice = "انتخاب فایل صوتی از دستگاه"
    override val soundPreviewPlay = "پخش پیش‌نمایش"
    override val soundPreviewStop = "توقف پخش"
    override val soundResetDefault = "بازگشت به پیش‌فرض"
    override val soundMissingFallbackWarning = "فایل صوتی قبلی در دسترس نیست؛ از صدای پیش‌فرض سیستم استفاده می‌شود."
    override val soundPreviewFailedWarning = "پخش این فایل صوتی ممکن نشد."
    override val notificationSettingsTitle = "تنظیمات اعلان‌ها و یادآور آفلاین"
    override val notificationPermissionTitle = "مجوز نمایش اعلان (Android 13+)"
    override val notificationPermissionGranted = "مجوز اعلان صادر شده است"
    override val notificationPermissionMissing = "مجوز اعلان هنوز صادر نشده است"
    override val notificationPermissionGrantAction = "درخواست مجوز اعلان"
    override val exactAlarmTitle = "آلارم دقیق (Exact Alarms)"
    override val exactAlarmGranted = "زمان‌بندی دقیق آلارم فعال است"
    override val exactAlarmRestricted = "مجوز آلارم دقیق محدود است (از حالت سازگار استفاده می‌شود)"
    override val exactAlarmOpenSettings = "تنظیم مجوز در سیستم"
    override val batteryOptimizationTitle = "بهینه‌سازی باتری دستگاه"
    override val batteryOptimizationDesc = "در برخی گوشی‌ها (شیائومی/سامسونگ/هواوی) برای تاخیر نداشتن آلارم‌های آفلاین، محدودیت باتری برنامه را روی نامحدود بگذارید."
    override val defaultOffsetSettingTitle = "پیش‌فرض یادآوری وظایف پیش از ددلاین"
    override val preferExactAlarmsLabel = "اولویت با آلارم دقیق در حالت آماده"
    override val sendTestNotificationButton = "ارسال اعلان آزمایشی"
    override val rescheduleAllNotificationsButton = "باززمان‌بندی همه یادآورهای فعال"
    override val testNotificationSentMessage = "اعلان آزمایشی محلی ارسال شد."
    override val testNotificationNeedsPermissionMessage = "ابتدا مجوز اعلان را تأیید کنید."
    override val notificationsRescheduledMessage = "تمام اعلان‌های فعال با تنظیمات فعلی باززمان‌بندی شدند."

    override val messageGeneratorTitle = "تولید پیام پیگیری وظیفه"
    override val messageTemplateSelectLabel = "انتخاب الگوی پیام"
    override val messageBodyPreviewLabel = "متن پیام آماده کپی"
    override val messageCopyAction = "کپی متن پیام"
    override val messageCopiedToast = "متن پیام در کلیپ‌بورد کپی شد."
    override val messageSaveCustomTemplateAction = "ذخیره به‌عنوان الگوی شخصی"
    override val messageCustomTemplateTitleLabel = "عنوان الگو"
    override val messagePlaceholdersHint = "متغیرها: {employee}، {project}، {task}، {stage}، {deadlineDate}، {deadlineTime}"

    override val dashboardTodayTasksTitle = "وظایف امروز"
    override val dashboardTomorrowTasksTitle = "وظایف فردا"
    override val dashboardOverdueTasksTitle = "وظایف عقب‌افتاده"
    override val dashboardWaitingReviewTitle = "در انتظار بررسی مدیر"
    override val dashboardChecklistRemindersTitle = "چک‌لیست و یادآورهای من"
    override val dashboardUpcomingOccasionsCampaignsTitle = "مناسبت‌ها و کمپین‌های پیش‌رو"
    override val dashboardProjectProgressTitle = "پیشرفت پروژه‌ها"
    override val quickActionNewTask = "وظیفه جدید"
    override val quickActionNewReminder = "یادآور شخصی"
    override val dashboardViewAllTasks = "مشاهده همه"
    override val dashboardOpenChecklist = "چک‌لیست روزانه"
    override val dashboardOpenReminders = "یادآورها"
    override val dashboardProgressContentFormat = "%s از %s محتوا"
    override val dashboardProgressTaskFormat = "%s از %s وظیفه"
    override val dashboardChecklistProgressFormat = "%s از %s انجام‌شده"
    override val dashboardNoOverdueGood = "هیچ وظیفه عقب‌افتاده‌ای وجود ندارد."
    override val dashboardNoWaitingReview = "موردی در انتظار تأیید یا بررسی نیست."

    override val openFinancialProfileAction = "امور مالی و حقوق"
    override val openProjectFinancialsAction = "حسابداری هزینه پروژه"
    override val prepareFinancialDraftAction = "ارسال برای ثبت مالی"
    override val taskReopenedFinanceWarning = "این وظیفه پس از تأیید مالی بازگشایی یا ویرایش شده است؛ رکورد مالی را بررسی کنید."
    override val dashboardOpenFinancials = "داشبورد مالی"
}

private object EnglishStrings : AppStrings {
    override val language = AppLanguage.EN
    override val appName = "ARMAN AGENT"
    override val appSubtitle = "Offline Content Production Agency OS"
    override val offlineBadge = "Local Offline"
    override val phaseBadge = "Phase 04"

    override val navDashboard = "Dashboard"
    override val navProjects = "Projects"
    override val navMembers = "Team"
    override val navContentProduction = "Content"
    override val navCalendar = "Calendar"
    override val navTasks = "Tasks"
    override val navChecklist = "Admin Checklist"
    override val navReminders = "Reminders"
    override val navNotificationSettings = "Notification Settings"
    override val navFinancials = "Financials"
    override val navSettings = "Settings"
    override val navMoreModules = "Modules"

    override val save = "Save"
    override val cancel = "Cancel"
    override val edit = "Edit"
    override val delete = "Delete"
    override val create = "Create"
    override val confirm = "Confirm"
    override val close = "Close"
    override val back = "Back"
    override val retry = "Retry"
    override val searchPlaceholder = "Search..."
    override val filterAll = "All"
    override val requiredFieldError = "This field is required"
    override val invalidEmailError = "Invalid email format"
    override val invalidJalaliDateError = "Invalid Jalali date (e.g. 1405/09/15)"
    override val noResultsTitle = "No Matching Results"
    override val noResultsSubtitle = "Try adjusting your search query or filters."
    override val loadingText = "Loading local database..."
    override val noneOption = "None"

    override val dashboardHeaderTitle = "Agency Command Overview"
    override val dashboardHeaderSubtitle = "Projects, content production pipelines, and calendars live strictly in local SQLite storage."
    override val metricActiveProjects = "Active Projects"
    override val metricActiveMembers = "Active Members"
    override val metricPausedProjects = "Paused Projects"
    override val metricArchivedOrCompleted = "Completed / Archived"
    override val metricContentItems = "Content Items"
    override val metricActiveCampaigns = "Active Campaigns"
    override val quickActionsTitle = "Quick Actions"
    override val quickActionNewProject = "New Project"
    override val quickActionNewMember = "New Member"
    override val quickActionNewContent = "New Content"
    override val quickActionCalendar = "Master Calendar"
    override val quickActionBackup = "Local Backup"
    override val sectionProjectOverview = "Project Portfolio Status"
    override val sectionTeamDistribution = "Team Distribution Across Projects"
    override val sectionRecentProjects = "Recent Projects"
    override val sectionRecentMembers = "Recent Team Members"
    override val sectionPreparedFuturePipeline = "Live Metrics & Future Modules"
    override val futureSlotTodayTasks = "Today's Content"
    override val futureSlotTomorrowTasks = "Tomorrow's Content"
    override val futureSlotOverdueTasks = "Overdue Stages"
    override val futureSlotUpcomingOccasions = "Calendar Occasions"
    override val futureSlotPendingApprovals = "Pending Approvals"
    override val futureSlotFinancialOverview = "Financial Overview"
    override val futureSlotNotEnabledYet = "Enabled in Phase 04"
    override val emptyProjectsDashboard = "No projects created yet."
    override val emptyMembersDashboard = "No team members added yet."
    override val assignedCountFormat = "%s active members"

    override val membersTitle = "Team Member Management"
    override val addMember = "Add Team Member"
    override val editMember = "Edit Member"
    override val memberFullName = "Full Name"
    override val memberEmail = "Email Address"
    override val memberPhone = "Phone Number"
    override val memberContactInfo = "Contact Info (Telegram / Address)"
    override val memberInternalNotes = "Internal Admin Notes"
    override val memberPickAvatar = "Select Profile Photo"
    override val memberClearAvatar = "Remove Photo"
    override val memberStatusActive = "Active"
    override val memberStatusInactive = "Inactive"
    override val memberStatusArchived = "Archived"
    override val memberDeactivate = "Deactivate"
    override val memberActivate = "Reactivate"
    override val memberArchive = "Archive Member"
    override val memberConfirmStatusTitle = "Change Member Status"
    override val memberConfirmDeactivateMessage = "This member will be deactivated while preserving all historical project assignments and notes."
    override val memberConfirmArchiveMessage = "This member will be archived. Historical project records are never deleted."
    override val memberConfirmActivateMessage = "Reactivate this team member?"
    override val memberDateAdded = "Date Added"
    override val memberAssignedProjects = "Assigned Projects & Roles"
    override val memberNoAssignments = "Not assigned to any projects yet."
    override val memberActivityHistory = "Activity History"
    override val memberProfileTitle = "Member Profile"
    override val openEmployeeCalendarAction = "Employee Work Calendar"
    override val emptyMembersTitle = "No Team Members Yet"
    override val emptyMembersSubtitle = "Add editors, content managers, and designers to your local agency directory."
    override val memberSavedMessage = "Member saved to local database."
    override val memberStatusUpdatedMessage = "Member status updated."

    override val projectsTitle = "Project Management"
    override val addProject = "Create Project"
    override val editProject = "Edit Project"
    override val projectName = "Project Name"
    override val projectClientName = "Client / Brand Name"
    override val projectDescription = "Description"
    override val projectStartDateJalali = "Start Date (Jalali)"
    override val projectEndDateJalali = "Optional End Date (Jalali)"
    override val projectDateHint = "1405/09/15"
    override val projectInternalNotes = "Internal Notes"
    override val projectMonthlyTargetsTitle = "Monthly Content Targets"
    override val targetReels = "Reels / Short Video"
    override val targetPosts = "Posts / Carousels"
    override val targetStories = "Stories"
    override val targetMotion = "Motion / Teasers"
    override val targetNotes = "Content Target Notes"
    override val projectStatusActive = "Active"
    override val projectStatusPaused = "Paused"
    override val projectStatusCompleted = "Completed"
    override val projectStatusArchived = "Archived"
    override val projectPauseAction = "Pause Project"
    override val projectReopenAction = "Reopen Project"
    override val projectCompleteAction = "Complete Project"
    override val projectArchiveAction = "Archive Project"
    override val projectConfirmStatusTitle = "Change Project Status"
    override val projectConfirmArchiveMessage = "Archive this project? All member assignments and historical records remain intact."
    override val projectConfirmPauseMessage = "Pause this project temporarily?"
    override val projectConfirmReopenMessage = "Reopen this project as Active?"
    override val projectDetailTitle = "Project Details"
    override val openProjectCalendarAction = "Project Content Calendar"
    override val projectTeamMembers = "Project Team & Specific Roles"
    override val assignMemberToProject = "Assign Member to Project"
    override val editAssignment = "Edit Project Role"
    override val assignmentRoleLabel = "Project Role"
    override val assignmentRoleHint = "e.g., Video Editor, Content Manager, Designer"
    override val assignmentResponsibilitiesLabel = "Responsibilities"
    override val assignmentNotesLabel = "Assignment Notes"
    override val assignmentStatusLabel = "Assignment Status"
    override val assignmentStatusActive = "Active"
    override val assignmentStatusPaused = "Paused"
    override val assignmentStatusCompleted = "Completed"
    override val assignmentStatusRemoved = "Removed"
    override val assignmentDateLabel = "Assigned Date"
    override val noMembersAvailableToAssign = "Create at least one team member first."
    override val projectNoTeamAssigned = "No team members assigned to this project yet."
    override val emptyProjectsTitle = "No Projects Yet"
    override val emptyProjectsSubtitle = "Create brand projects and assign team members with project-specific roles and responsibilities."
    override val projectSavedMessage = "Project saved to local database."
    override val projectStatusUpdatedMessage = "Project status updated."
    override val assignmentSavedMessage = "Project role & responsibilities saved."

    override val contentTitle = "Content Production"
    override val addContentItem = "New Content Item"
    override val editContentItem = "Edit Content Item"
    override val contentDetailTitle = "Content & Production Stages"
    override val contentTitleLabel = "Content Title"
    override val contentProjectLabel = "Project"
    override val contentTypeLabel = "Content Type"
    override val addCustomContentType = "New Custom Type"
    override val customContentTypeNameFa = "Type Name (Persian)"
    override val customContentTypeNameEn = "Type Name (English)"
    override val contentDescriptionLabel = "Description"
    override val contentOccasionOptional = "Occasion (Optional)"
    override val contentCampaignOptional = "Campaign (Optional)"
    override val contentPlannedDatesTitle = "Planned Schedule (Jalali)"
    override val contentActualDatesTitle = "Actual Completion Dates (Jalali)"
    override val contentDatesPreservedHint = "Recording actual completion dates never overwrites planned dates."
    override val plannedProductionDateLabel = "Planned Production"
    override val plannedDeliveryDateLabel = "Planned Delivery"
    override val plannedPublicationDateLabel = "Planned Publication"
    override val actualProductionDateLabel = "Actual Production"
    override val actualDeliveryDateLabel = "Actual Delivery"
    override val actualPublicationDateLabel = "Actual Publication"
    override val contentOverallStatusLabel = "Overall Content Status"
    override val contentInternalNotesLabel = "Internal Notes"
    override val createProjectFirstMessage = "Create an active project first before adding content items."
    override val emptyContentTitle = "No Content Items Yet"
    override val emptyContentSubtitle = "Plan reels, videos, posts, stories, and carousels with modular stages and assignees."
    override val contentSavedMessage = "Content item saved locally."
    override val contentDeletedMessage = "Content item deleted."
    override val confirmDeleteContentTitle = "Delete Content Item"
    override val confirmDeleteContentMessage = "Delete this content item and its production stages?"
    override val rescheduleDatesAction = "Reschedule"

    override val productionStagesTitle = "Production Stages & Activities"
    override val addExtraStageAction = "Add Stage / Extra Activity"
    override val editStageTitle = "Edit Production Stage"
    override val manageStageTemplatesAction = "Stage Templates"
    override val stageTemplatesTitle = "Default Production Stage Templates"
    override val stageTemplatesSubtitle = "Changes to templates apply only to future content items; existing stage records stay untouched."
    override val addStageTemplateAction = "Add Default Stage"
    override val stageNameLabel = "Stage Name"
    override val stageNameFaLabel = "Stage Name (Persian)"
    override val stageNameEnLabel = "Stage Name (English)"
    override val stageAssigneeLabel = "Assigned Team Member"
    override val unassignedLabel = "Unassigned"
    override val stageStatusLabel = "Stage Status"
    override val stagePlannedStartLabel = "Planned Start (Jalali)"
    override val stagePlannedDeadlineLabel = "Planned Deadline (Jalali)"
    override val stageActualCompletionLabel = "Actual Completion (Jalali)"
    override val stageNotesLabel = "Stage Notes"
    override val stagePlannedFeeLabel = "Snapshot Planned Fee (IRR - Optional)"
    override val stageActivityQtyLabel = "Activity Quantity"
    override val stageEnabledForFutureLabel = "Enabled for future content"
    override val stageIsExtraBadge = "Extra Activity"
    override val stagePreparedApprovalBadge = "Ready for Phase 04 Approval"
    override val stageCostPrepHint = "Saved as an immutable rate snapshot for Phase 04. No salary or financial transaction is triggered in Phase 02."
    override val stageSavedMessage = "Production stage updated."
    override val stageTemplateSavedMessage = "Stage template saved."

    override val calendarTabMaster = "Master Calendar"
    override val calendarTabProject = "Project Calendar"
    override val calendarTabEmployee = "Employee Calendar"
    override val calendarTabOccasions = "Occasions"
    override val calendarTabCampaigns = "Campaigns"
    override val viewMonthly = "Monthly"
    override val viewWeekly = "Weekly"
    override val viewDaily = "Daily"
    override val calendarTodayButton = "Today"
    override val calendarSelectProject = "Select Project"
    override val calendarSelectEmployee = "Select Employee"
    override val calendarFilterTypeLabel = "Content Type"
    override val calendarFilterStageLabel = "Stage"
    override val calendarFilterStatusLabel = "Status"
    override val calendarFilterOccasionCatLabel = "Occasion Category"
    override val calendarNoEventsForDay = "No events scheduled on this Jalali date."
    override val calendarEmployeeNotePhase03 = "Consolidated view across all projects without duplicates, paired with local manager-device deadline alerts."
    override val calendarLegendPlanned = "Planned"
    override val calendarLegendCompleted = "Done / Published"
    override val calendarLegendAttention = "Delayed / Review"
    override val calendarLegendImportantOccasion = "Holiday / Important"
    override val calendarLegendCampaign = "Campaign"
    override val calendarRescheduleTitle = "Reschedule Content Dates"

    override val calendarSyncCardTitle = "Online Calendar Occasions Sync"
    override val calendarLastSyncLabel = "Last Successful Sync"
    override val calendarNeverSynced = "Not synced online yet"
    override val calendarManualSyncButton = "Sync Occasions"
    override val calendarConfigureFeedsButton = "Configure Feed URLs"
    override val calendarSyncUrlsTitle = "Occasion JSON Feed URLs (Optional)"
    override val calendarIranianFeedUrlLabel = "Iranian Official Feed URL ({jalaliYear})"
    override val calendarInternationalFeedUrlLabel = "International Feed URL"
    override val calendarCommercialFeedUrlLabel = "Commercial & Marketing Feed URL"
    override val calendarFeedUrlHint = "https://example.com/occasions/{jalaliYear}.json"
    override val calendarSyncOfflineWarning = "Network or provider unavailable. Previously downloaded and custom occasions remain fully accessible offline."
    override val calendarSyncPendingInfo = "Sync checked; configure verified feed URLs to fetch remote updates automatically. Offline data remains intact."
    override val calendarSyncSuccessFormat = "Synced year %s successfully (%s records merged without duplicates)."
    override val calendarSyncPartialFormat = "Partially synced year %s (%s records merged; remaining providers pending feed URL)."
    override val calendarAddCustomOccasion = "Add Custom Occasion"
    override val calendarEditCustomOccasion = "Edit Occasion"
    override val calendarOccasionTitleFa = "Title (Persian)"
    override val calendarOccasionTitleEn = "Title (English)"
    override val calendarOccasionDateJalali = "Jalali Date (e.g. 1405/01/01)"
    override val calendarOccasionCategoryLabel = "Category"
    override val calendarOccasionImportanceLabel = "Importance"
    override val calendarOccasionDescriptionLabel = "Description"
    override val calendarOccasionIsHoliday = "Official Holiday"
    override val calendarOccasionIsLunar = "Lunar Occasion (adjustable after updates)"
    override val calendarOccasionVisibleGlobal = "Visible Globally on Calendar"
    override val calendarOccasionSaved = "Occasion saved locally."
    override val calendarOccasionDeleted = "Custom occasion deleted."
    override val calendarConfirmDeleteOccasion = "Delete this custom occasion?"
    override val calendarSourceLocal = "Local Admin"
    override val calendarSourceOnline = "Online Synced"
    override val calendarStoredOccasionsCount = "Stored Occasions"
    override val occasionProjectVisibilityTitle = "Per-Project Visibility & Association"
    override val occasionProjectAssociatedLabel = "Associated with Project"
    override val occasionProjectVisibleLabel = "Visible in Project Calendar"
    override val occasionCreateCampaignAction = "Create Campaign from Occasion"

    override val campaignsTitle = "Occasion Campaigns"
    override val addCampaignAction = "New Campaign"
    override val editCampaignTitle = "Edit Campaign"
    override val campaignTitleLabel = "Campaign Title"
    override val campaignDescriptionLabel = "Campaign Goals & Description"
    override val campaignTargetDateLabel = "Target Date (Jalali)"
    override val campaignStatusLabel = "Campaign Status"
    override val campaignProjectsLabel = "Linked Projects"
    override val campaignLinkedOccasionLabel = "Reference Occasion"
    override val campaignIndependentHint = "Editing or deleting a campaign never modifies the underlying calendar occasion."
    override val campaignAddContentAction = "Add Content to Campaign"
    override val campaignSavedMessage = "Campaign saved locally."
    override val emptyCampaignsTitle = "No Campaigns Created Yet"
    override val emptyCampaignsSubtitle = "Create occasion-based or standalone campaigns and link multiple projects and content items."

    override val settingsTitle = "Settings & Local Backup"
    override val settingsLanguageSection = "Language & Direction"
    override val settingsLanguagePersian = "فارسی (RTL)"
    override val settingsLanguageEnglish = "English (LTR)"
    override val settingsOfflineSection = "Offline-First Architecture"
    override val settingsOfflineTitle = "Local Room / SQLite Engine Active"
    override val settingsOfflineDescription = "All projects, content production pipelines, stages, calendars, and campaigns run 100% offline. Only the Calendar Occasions Sync service accesses the network."
    override val settingsBackupSection = "Local Backup & Restore"
    override val settingsExportBackup = "Export Local Backup (JSON)"
    override val settingsRestoreBackup = "Restore from Backup File"
    override val settingsLastBackupLabel = "Last Backup Export"
    override val settingsNeverBackedUp = "No backup exported yet"
    override val backupExportSuccess = "Local backup file exported successfully."
    override val backupExportError = "Failed to export backup file."
    override val backupValidationFailedTitle = "Backup Validation Failed"
    override val backupConfirmRestoreTitle = "Confirm Local Restore"
    override val backupConfirmRestoreMessageFormat = "Valid backup verified (Date: %s | %s members, %s projects, %s assignments, %s content items, %s campaigns). Restoring replaces current %s members and %s projects. Continue?"
    override val backupRestoreSuccess = "Database restored successfully from local backup."
    override val futureModuleBadge = "Active"
    override val futureFinancialsTitle = "Financial Management"
    override val futureFinancialsDescription = "Activity rates, work approvals, employee payroll, payment tracking, project cost accounting, and CSV reporting are active 100% offline."

    override val calendarShowCancelledTasksLabel = "Show Cancelled Tasks"

    override val tasksTitle = "Tasks & Scheduling"
    override val taskTabToday = "Today"
    override val taskTabTomorrow = "Tomorrow"
    override val taskTabWeek = "Week"
    override val taskTabAll = "All & Filter"
    override val addTaskAction = "New Task"
    override val editTaskTitle = "Edit Task"
    override val taskDetailTitle = "Task Details"
    override val taskTitleLabel = "Task Title"
    override val taskDescriptionLabel = "Description"
    override val taskProjectLabel = "Project"
    override val taskNoProjectLabel = "No Project (Independent)"
    override val taskAssigneeLabel = "Assigned Employee"
    override val taskRelatedContentLabel = "Related Content Item (Optional)"
    override val taskRelatedStageLabel = "Related Production Stage (Optional)"
    override val taskCategoryLabel = "Task Category"
    override val taskOriginLabel = "Task Origin"
    override val taskPriorityLabel = "Priority"
    override val taskStatusLabel = "Status"
    override val taskPlannedDateLabel = "Planned Date (Jalali)"
    override val taskPlannedTimeLabel = "Start Time (HH:mm Optional)"
    override val taskDeadlineDateLabel = "Deadline Date (Jalali)"
    override val taskDeadlineTimeLabel = "Deadline Time (HH:mm Optional)"
    override val taskTimeHint = "14:30"
    override val taskActualCompletionDateLabel = "Actual Completion Date"
    override val taskActualCompletionTimeLabel = "Actual Completion Time"
    override val taskNotesLabel = "Internal Admin Notes"
    override val taskDatesPreservedHint = "Recording actual completion never overwrites the planned date or deadline."
    override val taskOverdueBadge = "Overdue"
    override val taskOverdueDaysFormat = "%s days overdue"
    override val taskOverdueTodayLabel = "Due earlier today"
    override val taskActionComplete = "Complete Task"
    override val taskActionCancel = "Cancel Task"
    override val taskActionReopen = "Reopen"
    override val taskActionReschedule = "Reschedule"
    override val taskActionGenerateMessage = "Follow-up Message"
    override val taskActionStartWork = "Start Work"
    override val taskActionSendForReview = "Send to Review"
    override val taskHistoryTitle = "Status & Completion History"
    override val taskFilterOverdueOnly = "Overdue Only"
    override val taskFilterDateRangeFrom = "From Date (Jalali)"
    override val taskFilterDateRangeTo = "To Date (Jalali)"
    override val taskWeekPrev = "Prev Week"
    override val taskWeekNext = "Next Week"
    override val taskEmptyToday = "No scheduled or overdue tasks for today."
    override val taskEmptyTomorrow = "No tasks scheduled for tomorrow."
    override val taskEmptyAll = "No tasks created yet."
    override val taskSavedMessage = "Task saved to local database."
    override val taskStatusUpdatedMessage = "Task status updated."
    override val taskDeletedMessage = "Task deleted."
    override val confirmDeleteTaskTitle = "Delete Task"
    override val confirmDeleteTaskMessage = "Delete this task and its audit history?"

    override val taskReminderEnableLabel = "Local Reminder on Manager Device"
    override val taskReminderManagerDeviceHint = "Alerts ONLY on the manager's Android device offline (no automatic messages sent to employees)."
    override val taskReminderOffsetLabel = "Alert Offset Before Deadline"
    override val reminderOffset15m = "15 min before"
    override val reminderOffset30m = "30 min before"
    override val reminderOffset1h = "1 hour before"
    override val reminderOffset90m = "1.5 hours before"
    override val reminderOffset2h = "2 hours before"
    override val reminderOffsetCustomHint = "Custom minutes"

    override val checklistTitle = "Admin Daily Checklist"
    override val checklistSubtitle = "Personal manager checklist, independent of team assignments and production stages."
    override val checklistTabToday = "Today"
    override val checklistTabAll = "All"
    override val checklistTabTemplates = "Templates"
    override val checklistTabHistory = "History"
    override val addChecklistItemAction = "New Checklist Item"
    override val editChecklistItemTitle = "Edit Checklist Item"
    override val applyDailyRoutineButton = "Load Suggested Daily Routine"
    override val checklistTimeOptionalLabel = "Optional Time (HH:mm)"
    override val checklistRecurrenceLabel = "Recurrence"
    override val checklistIntervalDaysLabel = "Every N Days"
    override val checklistWeekdaysLabel = "Weekdays (Sat to Fri)"
    override val checklistRecurringHint = "Completing a recurring item spawns the next occurrence automatically without modifying past history."
    override val checklistSaveTemplateAction = "Save New Template"
    override val checklistTemplateTitleLabel = "Template Title"
    override val checklistTemplateDescLabel = "Template Description"
    override val checklistSavedMessage = "Checklist item saved."
    override val checklistRoutineAppliedMessage = "Daily routine items added to today's checklist."
    override val emptyChecklistTitle = "Checklist is Empty"
    override val emptyChecklistSubtitle = "Add unlimited personal checklist items or load the suggested daily manager routine."
    override val checklistHistoryEmpty = "No completed checklist occurrences recorded yet."

    override val remindersTitle = "Personal Manager Reminders"
    override val remindersTabUpcoming = "Upcoming & Active"
    override val remindersTabCompleted = "Completed"
    override val addReminderAction = "New Reminder"
    override val editReminderTitle = "Edit Reminder"
    override val reminderEnabledLabel = "Reminder Enabled"
    override val reminderDateLabel = "Reminder Date (Jalali)"
    override val reminderTimeOptionalLabel = "Time (HH:mm Optional)"
    override val reminderOccasionOptionalLabel = "Related Occasion (Optional)"
    override val reminderSnoozeLabel = "Snooze"
    override val snooze10m = "10 min"
    override val snooze30m = "30 min"
    override val snooze1h = "1 hour"
    override val reminderSavedMessage = "Personal reminder saved and scheduled locally."
    override val reminderSnoozedMessage = "Reminder snoozed."
    override val emptyRemindersTitle = "No Personal Reminders"
    override val emptyRemindersSubtitle = "Create independent manager reminders with custom alarm sounds and repeat rules."

    override val soundSectionLabel = "Alarm Sound"
    override val soundDefaultSystem = "System Default Sound"
    override val soundPickFromDevice = "Pick Audio from Device"
    override val soundPreviewPlay = "Preview Sound"
    override val soundPreviewStop = "Stop Preview"
    override val soundResetDefault = "Reset Default"
    override val soundMissingFallbackWarning = "Selected audio file is unavailable; falling back to system default sound."
    override val soundPreviewFailedWarning = "Could not play selected audio preview."
    override val notificationSettingsTitle = "Offline Notifications & Alarm Engine"
    override val notificationPermissionTitle = "Notification Permission (Android 13+)"
    override val notificationPermissionGranted = "Notification permission granted"
    override val notificationPermissionMissing = "Notification permission is not granted yet"
    override val notificationPermissionGrantAction = "Grant Notification Permission"
    override val exactAlarmTitle = "Exact Alarms"
    override val exactAlarmGranted = "Exact alarm scheduling permitted"
    override val exactAlarmRestricted = "Exact alarm permission restricted (using inexact fallback)"
    override val exactAlarmOpenSettings = "Open System Exact Alarm Settings"
    override val batteryOptimizationTitle = "Device Battery Optimization"
    override val batteryOptimizationDesc = "To prevent OEM background limits from delaying offline alarms, set ARMAN AGENT battery mode to Unrestricted in device settings."
    override val defaultOffsetSettingTitle = "Default Task Reminder Lead Time"
    override val preferExactAlarmsLabel = "Use Exact Alarms When Available"
    override val sendTestNotificationButton = "Send Test Notification"
    override val rescheduleAllNotificationsButton = "Reschedule All Active Reminders"
    override val testNotificationSentMessage = "Local test notification triggered."
    override val testNotificationNeedsPermissionMessage = "Please grant notification permission first."
    override val notificationsRescheduledMessage = "All active reminders rescheduled cleanly."

    override val messageGeneratorTitle = "Task Follow-up Message Generator"
    override val messageTemplateSelectLabel = "Select Message Template"
    override val messageBodyPreviewLabel = "Message Preview (Editable)"
    override val messageCopyAction = "Copy Message"
    override val messageCopiedToast = "Message copied to clipboard."
    override val messageSaveCustomTemplateAction = "Save as Custom Template"
    override val messageCustomTemplateTitleLabel = "Template Title"
    override val messagePlaceholdersHint = "Placeholders: {employee}, {project}, {task}, {stage}, {deadlineDate}, {deadlineTime}"

    override val dashboardTodayTasksTitle = "Today's Tasks"
    override val dashboardTomorrowTasksTitle = "Tomorrow's Tasks"
    override val dashboardOverdueTasksTitle = "Overdue Tasks"
    override val dashboardWaitingReviewTitle = "Waiting for Review"
    override val dashboardChecklistRemindersTitle = "My Checklist & Reminders"
    override val dashboardUpcomingOccasionsCampaignsTitle = "Upcoming Occasions & Campaigns"
    override val dashboardProjectProgressTitle = "Project Progress"
    override val quickActionNewTask = "New Task"
    override val quickActionNewReminder = "Personal Alert"
    override val dashboardViewAllTasks = "View All"
    override val dashboardOpenChecklist = "Daily Checklist"
    override val dashboardOpenReminders = "Reminders"
    override val dashboardProgressContentFormat = "%s / %s content"
    override val dashboardProgressTaskFormat = "%s / %s tasks"
    override val dashboardChecklistProgressFormat = "%s / %s completed"
    override val dashboardNoOverdueGood = "No overdue tasks."
    override val dashboardNoWaitingReview = "Nothing awaiting manager review."

    override val openFinancialProfileAction = "Financials & Payroll"
    override val openProjectFinancialsAction = "Project Cost Accounting"
    override val prepareFinancialDraftAction = "Prepare Financial Draft"
    override val taskReopenedFinanceWarning = "This task changed after financial approval; review the linked financial work record."
    override val dashboardOpenFinancials = "Financial Hub"
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.FA -> PersianStrings
    AppLanguage.EN -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { PersianStrings }
