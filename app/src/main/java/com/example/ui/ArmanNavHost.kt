package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.data.local.entity.ContentItemEntity
import com.example.data.local.entity.LocalReminderEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.TaskWithDetails
import com.example.data.repository.AppSettingsState
import com.example.ui.navigation.ArmanRoutes
import com.example.ui.screens.CalendarHubScreen
import com.example.ui.screens.ChecklistScreen
import com.example.ui.screens.ContentDetailScreen
import com.example.ui.screens.ContentProductionScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EmployeePayrollScreen
import com.example.ui.screens.FinancialsHubScreen
import com.example.ui.screens.MemberProfileScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.ProjectDetailScreen
import com.example.ui.screens.ProjectFinancialScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TaskDetailScreen
import com.example.ui.screens.TasksHubScreen
import com.example.ui.screens.TeamMembersScreen
import com.example.ui.viewmodel.CalendarSystemUiState
import com.example.ui.viewmodel.CalendarSystemViewModel
import com.example.ui.viewmodel.ChecklistUiState
import com.example.ui.viewmodel.ChecklistViewModel
import com.example.ui.viewmodel.ContentProductionUiState
import com.example.ui.viewmodel.ContentProductionViewModel
import com.example.ui.viewmodel.DashboardUiState
import com.example.ui.viewmodel.FinancialsUiState
import com.example.ui.viewmodel.FinancialsViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MembersUiState
import com.example.ui.viewmodel.MembersViewModel
import com.example.ui.viewmodel.NotificationSettingsViewModel
import com.example.ui.viewmodel.ProjectsUiState
import com.example.ui.viewmodel.ProjectsViewModel
import com.example.ui.viewmodel.RemindersUiState
import com.example.ui.viewmodel.RemindersViewModel
import com.example.ui.viewmodel.RestoreDialogState
import com.example.ui.viewmodel.TaskHubTab
import com.example.ui.viewmodel.TasksUiState
import com.example.ui.viewmodel.TasksViewModel

@Composable
fun ArmanNavHost(
    navController: NavHostController,
    modifier: Modifier,
    mainViewModel: MainViewModel,
    membersViewModel: MembersViewModel,
    projectsViewModel: ProjectsViewModel,
    contentViewModel: ContentProductionViewModel,
    calendarViewModel: CalendarSystemViewModel,
    tasksViewModel: TasksViewModel,
    checklistViewModel: ChecklistViewModel,
    remindersViewModel: RemindersViewModel,
    notificationSettingsViewModel: NotificationSettingsViewModel,
    financialsViewModel: FinancialsViewModel,
    dashboardState: DashboardUiState,
    membersUiState: MembersUiState,
    projectsUiState: ProjectsUiState,
    contentUiState: ContentProductionUiState,
    calendarUiState: CalendarSystemUiState,
    tasksUiState: TasksUiState,
    checklistUiState: ChecklistUiState,
    remindersUiState: RemindersUiState,
    financialsUiState: FinancialsUiState,
    availableMembers: List<TeamMemberEntity>,
    settingsState: AppSettingsState,
    restoreDialogState: RestoreDialogState,
    onQuickCreateProject: () -> Unit,
    onQuickCreateMember: () -> Unit,
    onQuickCreateContent: () -> Unit,
    onQuickOpenCalendar: () -> Unit,
    onQuickBackup: () -> Unit,
    onOpenMemberEditor: (TeamMemberEntity?) -> Unit,
    onOpenProjectEditor: (ProjectEntity?) -> Unit,
    onOpenContentEditor: (ContentItemEntity?, String?) -> Unit,
    onOpenTaskEditor: (TaskWithDetails?) -> Unit,
    onOpenReminderEditor: (LocalReminderEntity?) -> Unit,
    onOpenMessageGenerator: (TaskWithDetails) -> Unit,
    onOpenStageTemplates: () -> Unit,
    onOpenProjectCalendar: (String) -> Unit,
    onOpenEmployeeCalendar: (String) -> Unit,
    onNavigateTopLevel: (String) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = ArmanRoutes.DASHBOARD,
        modifier = modifier
    ) {
        composable(ArmanRoutes.DASHBOARD) {
            DashboardScreen(
                state = dashboardState,
                onCreateProjectClick = onQuickCreateProject,
                onCreateMemberClick = onQuickCreateMember,
                onCreateContentClick = onQuickCreateContent,
                onOpenCalendarClick = onQuickOpenCalendar,
                onBackupClick = onQuickBackup,
                onOpenProjectDetail = { projectId ->
                    navController.navigate(ArmanRoutes.projectDetail(projectId))
                },
                onOpenMemberDetail = { memberId ->
                    navController.navigate(ArmanRoutes.memberDetail(memberId))
                },
                onCreateTaskClick = {
                    onNavigateTopLevel(ArmanRoutes.TASKS)
                    onOpenTaskEditor(null)
                },
                onCreateReminderClick = {
                    onNavigateTopLevel(ArmanRoutes.REMINDERS)
                    onOpenReminderEditor(null)
                },
                onOpenTasksTab = { tab ->
                    tasksViewModel.selectTab(tab)
                    onNavigateTopLevel(ArmanRoutes.TASKS)
                },
                onOpenTaskDetail = { taskId ->
                    navController.navigate(ArmanRoutes.taskDetail(taskId))
                },
                onOpenChecklist = { onNavigateTopLevel(ArmanRoutes.CHECKLIST) },
                onOpenReminders = { onNavigateTopLevel(ArmanRoutes.REMINDERS) },
                onOpenContentDetail = { contentId ->
                    navController.navigate(ArmanRoutes.contentDetail(contentId))
                },
                onOpenFinancials = { onNavigateTopLevel(ArmanRoutes.FINANCIALS) }
            )
        }

        composable(ArmanRoutes.TASKS) {
            TasksHubScreen(
                uiState = tasksUiState,
                onSelectTab = tasksViewModel::selectTab,
                onSearchQueryChange = tasksViewModel::setSearchQuery,
                onProjectFilterChange = tasksViewModel::setProjectFilter,
                onMemberFilterChange = tasksViewModel::setMemberFilter,
                onStatusFilterChange = tasksViewModel::setStatusFilter,
                onOverdueOnlyChange = tasksViewModel::setOverdueOnly,
                onPriorityFilterChange = tasksViewModel::setPriorityFilter,
                onCategoryFilterChange = tasksViewModel::setCategoryFilter,
                onStageFilterChange = tasksViewModel::setStageFilter,
                onDateRangeChange = tasksViewModel::setDateRange,
                onClearFilters = tasksViewModel::clearAllFilters,
                onNavigateWeek = tasksViewModel::navigateWeek,
                onOpenTaskEditor = onOpenTaskEditor,
                onOpenTaskDetail = { taskId ->
                    navController.navigate(ArmanRoutes.taskDetail(taskId))
                },
                onChangeTaskStatus = { detail, status ->
                    tasksViewModel.changeTaskStatus(detail, status)
                },
                onOpenMessageGenerator = onOpenMessageGenerator
            )
        }

        composable(ArmanRoutes.CHECKLIST) {
            ChecklistScreen(
                uiState = checklistUiState,
                onSelectTab = checklistViewModel::selectTab,
                onToggleComplete = checklistViewModel::toggleComplete,
                onSaveItem = checklistViewModel::saveItem,
                onDeleteItem = checklistViewModel::deleteItem,
                onApplyDailyRoutine = checklistViewModel::applyDailyRoutine,
                onSaveTemplate = checklistViewModel::saveTemplate,
                onDeleteTemplate = checklistViewModel::deleteTemplate
            )
        }

        composable(ArmanRoutes.REMINDERS) {
            RemindersScreen(
                uiState = remindersUiState,
                onSelectTab = remindersViewModel::selectTab,
                onOpenEditor = onOpenReminderEditor,
                onToggleEnabled = remindersViewModel::toggleEnabled,
                onSnooze = remindersViewModel::snoozeReminder,
                onToggleCompleted = remindersViewModel::toggleCompleted,
                onDeleteReminder = remindersViewModel::deleteReminder
            )
        }

        composable(ArmanRoutes.NOTIFICATION_SETTINGS) {
            NotificationSettingsScreen(
                settingsState = settingsState,
                hasNotificationPermission = notificationSettingsViewModel::hasNotificationPermission,
                canScheduleExactAlarms = notificationSettingsViewModel::canScheduleExactAlarms,
                onUpdateSettings = notificationSettingsViewModel::updateNotificationSettings,
                onSendTestNotification = { title, body ->
                    notificationSettingsViewModel.sendTestNotification(title, body)
                },
                onRescheduleAll = notificationSettingsViewModel::rescheduleAllNotifications,
                onBack = { navController.popBackStack() }
            )
        }

        composable(ArmanRoutes.PROJECTS) {
            ProjectsScreen(
                uiState = projectsUiState,
                onOpenEditor = onOpenProjectEditor,
                onSearchQueryChange = projectsViewModel::onSearchQueryChanged,
                onStatusFilterChange = projectsViewModel::onStatusFilterChanged,
                onProjectClick = { projectId ->
                    navController.navigate(ArmanRoutes.projectDetail(projectId))
                }
            )
        }

        composable(ArmanRoutes.CONTENT_PRODUCTION) {
            ContentProductionScreen(
                uiState = contentUiState,
                onSearchQueryChange = contentViewModel::onSearchQueryChanged,
                onProjectFilterChange = contentViewModel::onProjectFilterChanged,
                onStatusFilterChange = contentViewModel::onStatusFilterChanged,
                onTypeFilterChange = contentViewModel::onTypeFilterChanged,
                onStageFilterChange = contentViewModel::onStageFilterChanged,
                onOpenContentEditor = { item -> onOpenContentEditor(item, null) },
                onOpenContentDetail = { contentId ->
                    navController.navigate(ArmanRoutes.contentDetail(contentId))
                },
                onOpenStageTemplates = onOpenStageTemplates
            )
        }

        composable(ArmanRoutes.CALENDAR) {
            CalendarHubScreen(
                uiState = calendarUiState,
                onSelectTab = calendarViewModel::selectTab,
                onViewModeChange = calendarViewModel::setViewMode,
                onSelectDate = calendarViewModel::selectFocusedDate,
                onNavigatePeriod = calendarViewModel::navigatePeriod,
                onJumpToToday = calendarViewModel::jumpToToday,
                onSelectActiveProject = calendarViewModel::setActiveProject,
                onSelectActiveEmployee = calendarViewModel::setActiveEmployee,
                onMasterProjectFilterChange = calendarViewModel::setMasterProjectFilter,
                onMasterMemberFilterChange = calendarViewModel::setMasterMemberFilter,
                onContentTypeFilterChange = calendarViewModel::setContentTypeFilter,
                onStageFilterChange = calendarViewModel::setStageFilter,
                onContentStatusFilterChange = calendarViewModel::setContentStatusFilter,
                onOccasionCategoryFilterChange = calendarViewModel::setOccasionCategoryFilter,
                onRescheduleContent = calendarViewModel::rescheduleContentDates,
                onOpenContentDetail = { contentId ->
                    navController.navigate(ArmanRoutes.contentDetail(contentId))
                },
                onSyncOccasions = calendarViewModel::syncOccasions,
                onSaveFeedUrls = calendarViewModel::saveFeedUrls,
                onOccasionSearchChange = calendarViewModel::setOccasionSearch,
                onOccasionYearFilterChange = calendarViewModel::setOccasionYearFilter,
                onSaveOccasion = calendarViewModel::addOrUpdateOccasion,
                onToggleOccasionVisibility = calendarViewModel::toggleOccasionVisibility,
                onDeleteCustomOccasion = calendarViewModel::deleteCustomOccasion,
                onSetProjectOccasionSettings = calendarViewModel::setProjectOccasionSettings,
                onSaveCampaign = calendarViewModel::saveCampaign,
                onDeleteCampaign = calendarViewModel::deleteCampaign,
                onOpenNewContentForCampaign = { campaignId ->
                    onOpenContentEditor(null, campaignId)
                },
                onOpenTaskDetail = { taskId ->
                    navController.navigate(ArmanRoutes.taskDetail(taskId))
                },
                onOpenReminders = { onNavigateTopLevel(ArmanRoutes.REMINDERS) },
                onToggleCancelledTasks = calendarViewModel::toggleCancelledTasksVisibility,
                onTogglePersonalReminders = calendarViewModel::togglePersonalRemindersVisibility
            )
        }

        composable(ArmanRoutes.MEMBERS) {
            TeamMembersScreen(
                uiState = membersUiState,
                showEditorDialog = false,
                onOpenEditor = onOpenMemberEditor,
                onDismissEditor = {},
                onSearchQueryChange = membersViewModel::onSearchQueryChanged,
                onStatusFilterChange = membersViewModel::onStatusFilterChanged,
                onSaveMember = { id, name, avatar, email, phone, contact, notes ->
                    membersViewModel.saveMember(id, name, avatar, email, phone, contact, notes)
                },
                onMemberClick = { memberId ->
                    navController.navigate(ArmanRoutes.memberDetail(memberId))
                }
            )
        }

        composable(ArmanRoutes.FINANCIALS) {
            FinancialsHubScreen(
                uiState = financialsUiState,
                viewModel = financialsViewModel,
                onOpenEmployeePayroll = { memberId ->
                    navController.navigate(ArmanRoutes.employeePayroll(memberId))
                },
                onOpenProjectFinancials = { projectId ->
                    navController.navigate(ArmanRoutes.projectFinancials(projectId))
                }
            )
        }

        composable(
            route = ArmanRoutes.EMPLOYEE_PAYROLL,
            arguments = listOf(navArgument("memberId") { type = NavType.StringType })
        ) { backStackEntry ->
            val memberId = backStackEntry.arguments?.getString("memberId") ?: return@composable
            EmployeePayrollScreen(
                memberId = memberId,
                viewModel = financialsViewModel,
                uiState = financialsUiState,
                onBack = { navController.popBackStack() },
                onOpenProjectFinancials = { projectId ->
                    navController.navigate(ArmanRoutes.projectFinancials(projectId))
                }
            )
        }

        composable(
            route = ArmanRoutes.PROJECT_FINANCIALS,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: return@composable
            ProjectFinancialScreen(
                projectId = projectId,
                viewModel = financialsViewModel,
                onBack = { navController.popBackStack() },
                onOpenEmployeePayroll = { memberId ->
                    navController.navigate(ArmanRoutes.employeePayroll(memberId))
                }
            )
        }

        composable(ArmanRoutes.SETTINGS) {
            SettingsScreen(
                settingsState = settingsState,
                restoreDialogState = restoreDialogState,
                onSelectLanguage = mainViewModel::setLanguage,
                onOpenStageTemplates = onOpenStageTemplates,
                onOpenNotificationSettings = {
                    navController.navigate(ArmanRoutes.NOTIFICATION_SETTINGS)
                },
                onGenerateBackupJson = mainViewModel::generateBackupJson,
                onBackupExportCompleted = mainViewModel::onBackupExportCompleted,
                onInspectBackupJson = mainViewModel::inspectBackupForRestore,
                onConfirmRestore = mainViewModel::confirmRestore,
                onDismissRestoreDialog = mainViewModel::dismissRestoreDialog
            )
        }

        composable(
            route = ArmanRoutes.TASK_DETAIL,
            arguments = listOf(navArgument("taskId") { type = NavType.StringType })
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getString("taskId") ?: return@composable
            val detail by tasksViewModel.observeTask(taskId).collectAsStateWithLifecycle(initialValue = null)
            val history by tasksViewModel.observeTaskHistory(taskId).collectAsStateWithLifecycle(initialValue = emptyList())

            TaskDetailScreen(
                taskDetail = detail,
                history = history,
                onBack = { navController.popBackStack() },
                onEditTask = { onOpenTaskEditor(it) },
                onChangeStatus = { d, status -> tasksViewModel.changeTaskStatus(d, status) },
                onReschedule = tasksViewModel::rescheduleTask,
                onGenerateMessage = onOpenMessageGenerator,
                onDeleteTask = tasksViewModel::deleteTask,
                onPrepareFinancialDraft = { targetTaskId ->
                    financialsViewModel.createDraftFromTask(
                        taskId = targetTaskId,
                        submitForApproval = true,
                        openFinancialsTab = true
                    )
                    onNavigateTopLevel(ArmanRoutes.FINANCIALS)
                }
            )
        }

        composable(
            route = ArmanRoutes.PROJECT_DETAIL,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: return@composable
            val detail by projectsViewModel.observeProjectDetail(projectId)
                .collectAsStateWithLifecycle(initialValue = null)

            ProjectDetailScreen(
                projectDetail = detail,
                availableMembers = availableMembers,
                onBack = { navController.popBackStack() },
                onEditProject = { project -> onOpenProjectEditor(project) },
                onChangeProjectStatus = projectsViewModel::changeProjectStatus,
                onAssignOrUpdateMember = projectsViewModel::assignOrUpdateMember,
                onOpenMemberDetail = { memberId ->
                    navController.navigate(ArmanRoutes.memberDetail(memberId))
                },
                onOpenProjectCalendar = { onOpenProjectCalendar(projectId) },
                onOpenProjectFinancials = {
                    navController.navigate(ArmanRoutes.projectFinancials(projectId))
                }
            )
        }

        composable(
            route = ArmanRoutes.MEMBER_DETAIL,
            arguments = listOf(navArgument("memberId") { type = NavType.StringType })
        ) { backStackEntry ->
            val memberId = backStackEntry.arguments?.getString("memberId") ?: return@composable
            val detail by membersViewModel.observeMemberDetail(memberId)
                .collectAsStateWithLifecycle(initialValue = null)

            MemberProfileScreen(
                memberDetail = detail,
                onBack = { navController.popBackStack() },
                onEditMember = { member -> onOpenMemberEditor(member) },
                onChangeStatus = membersViewModel::changeMemberStatus,
                onOpenProject = { projectId ->
                    navController.navigate(ArmanRoutes.projectDetail(projectId))
                },
                onOpenEmployeeCalendar = { onOpenEmployeeCalendar(memberId) },
                onOpenEmployeeFinancials = {
                    navController.navigate(ArmanRoutes.employeePayroll(memberId))
                }
            )
        }

        composable(
            route = ArmanRoutes.CONTENT_DETAIL,
            arguments = listOf(navArgument("contentId") { type = NavType.StringType })
        ) { backStackEntry ->
            val contentId = backStackEntry.arguments?.getString("contentId") ?: return@composable
            val detail by contentViewModel.observeContentDetail(contentId)
                .collectAsStateWithLifecycle(initialValue = null)

            ContentDetailScreen(
                contentDetail = detail,
                availableMembers = availableMembers,
                onBack = { navController.popBackStack() },
                onEditContent = { item -> onOpenContentEditor(item, null) },
                onDeleteContent = contentViewModel::deleteContentItem,
                onChangeContentStatus = contentViewModel::updateContentStatus,
                onAddStage = contentViewModel::addStageToContent,
                onUpdateStage = contentViewModel::updateStage,
                onMoveStageOrder = contentViewModel::moveStageOrder,
                onDeleteStage = contentViewModel::deleteStage
            )
        }
    }
}
