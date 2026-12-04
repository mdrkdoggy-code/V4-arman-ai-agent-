package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.di.AppContainer
import com.example.core.localization.AppStrings
import com.example.core.localization.LocalAppStrings
import com.example.data.local.entity.ContentItemEntity
import com.example.data.local.entity.LocalReminderEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AppLanguage
import com.example.data.model.TaskWithDetails
import com.example.ui.components.OfflineBadge
import com.example.ui.navigation.ArmanRoutes
import com.example.ui.navigation.MainSection
import com.example.ui.screens.ContentEditorSheet
import com.example.ui.screens.MemberEditorSheet
import com.example.ui.screens.MessageGeneratorSheet
import com.example.ui.screens.ProjectEditorSheet
import com.example.ui.screens.ReminderEditorSheet
import com.example.ui.screens.StageTemplatesSheet
import com.example.ui.screens.TaskEditorSheet
import com.example.ui.theme.ArmanAgentTheme
import com.example.ui.viewmodel.CalendarSystemBanner
import com.example.ui.viewmodel.CalendarSystemViewModel
import com.example.ui.viewmodel.ChecklistUiMessage
import com.example.ui.viewmodel.ChecklistViewModel
import com.example.ui.viewmodel.ContentProductionViewModel
import com.example.ui.viewmodel.ContentUiMessage
import com.example.ui.viewmodel.FinancialsViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MemberMessage
import com.example.ui.viewmodel.MembersViewModel
import com.example.ui.viewmodel.NotificationSettingsMessage
import com.example.ui.viewmodel.NotificationSettingsViewModel
import com.example.ui.viewmodel.ProjectMessage
import com.example.ui.viewmodel.ProjectsViewModel
import com.example.ui.viewmodel.ReminderUiMessage
import com.example.ui.viewmodel.RemindersViewModel
import com.example.ui.viewmodel.TaskUiMessage
import com.example.ui.viewmodel.TasksViewModel
import com.example.ui.viewmodel.UiFeedback
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArmanApp(container: AppContainer) {
    val mainViewModel: MainViewModel = viewModel(
        factory = MainViewModel.Factory(
            settingsRepository = container.settingsRepository,
            dashboardRepository = container.dashboardRepository,
            teamRepository = container.teamRepository,
            projectRepository = container.projectRepository,
            localBackupService = container.localBackupService
        )
    )
    val membersViewModel: MembersViewModel = viewModel(
        factory = MembersViewModel.Factory(container.teamRepository)
    )
    val projectsViewModel: ProjectsViewModel = viewModel(
        factory = ProjectsViewModel.Factory(container.projectRepository, container.teamRepository)
    )
    val contentViewModel: ContentProductionViewModel = viewModel(
        factory = ContentProductionViewModel.Factory(
            contentRepository = container.contentProductionRepository,
            projectRepository = container.projectRepository,
            teamRepository = container.teamRepository,
            occasionRepository = container.calendarOccasionRepository,
            campaignRepository = container.campaignRepository
        )
    )
    val calendarViewModel: CalendarSystemViewModel = viewModel(
        factory = CalendarSystemViewModel.Factory(
            contentRepository = container.contentProductionRepository,
            projectRepository = container.projectRepository,
            teamRepository = container.teamRepository,
            occasionRepository = container.calendarOccasionRepository,
            campaignRepository = container.campaignRepository,
            syncService = container.calendarSyncService,
            settingsRepository = container.settingsRepository,
            taskRepository = container.taskRepository,
            reminderRepository = container.reminderRepository
        )
    )
    val tasksViewModel: TasksViewModel = viewModel(
        factory = TasksViewModel.Factory(
            taskRepository = container.taskRepository,
            projectRepository = container.projectRepository,
            teamRepository = container.teamRepository,
            contentRepository = container.contentProductionRepository,
            messageTemplateRepository = container.messageTemplateRepository,
            settingsRepository = container.settingsRepository
        )
    )
    val checklistViewModel: ChecklistViewModel = viewModel(
        factory = ChecklistViewModel.Factory(
            checklistRepository = container.checklistRepository,
            settingsRepository = container.settingsRepository
        )
    )
    val remindersViewModel: RemindersViewModel = viewModel(
        factory = RemindersViewModel.Factory(
            reminderRepository = container.reminderRepository,
            projectRepository = container.projectRepository,
            occasionRepository = container.calendarOccasionRepository,
            settingsRepository = container.settingsRepository
        )
    )
    val notificationSettingsViewModel: NotificationSettingsViewModel = viewModel(
        factory = NotificationSettingsViewModel.Factory(
            settingsRepository = container.settingsRepository,
            notificationScheduler = container.localNotificationScheduler
        )
    )
    val financialsViewModel: FinancialsViewModel = viewModel(
        factory = FinancialsViewModel.Factory(
            workRepository = container.financialRateAndWorkRepository,
            ledgerRepository = container.financialLedgerRepository,
            teamRepository = container.teamRepository,
            projectRepository = container.projectRepository,
            settingsRepository = container.settingsRepository
        )
    )

    val settingsState by mainViewModel.settingsState.collectAsStateWithLifecycle()

    ArmanAgentTheme(language = settingsState.language) {
        val strings = LocalAppStrings.current
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val drawerState = rememberDrawerState(DrawerValue.Closed)

        val dashboardState by mainViewModel.dashboardState.collectAsStateWithLifecycle()
        val restoreDialogState by mainViewModel.restoreDialogState.collectAsStateWithLifecycle()
        val mainFeedback by mainViewModel.feedbackEvent.collectAsStateWithLifecycle()
        val membersUiState by membersViewModel.uiState.collectAsStateWithLifecycle()
        val memberMessage by membersViewModel.messageEvent.collectAsStateWithLifecycle()
        val projectsUiState by projectsViewModel.uiState.collectAsStateWithLifecycle()
        val availableMembers by projectsViewModel.availableMembers.collectAsStateWithLifecycle()
        val projectMessage by projectsViewModel.messageEvent.collectAsStateWithLifecycle()
        val contentUiState by contentViewModel.uiState.collectAsStateWithLifecycle()
        val contentMessage by contentViewModel.messageEvent.collectAsStateWithLifecycle()
        val calendarUiState by calendarViewModel.uiState.collectAsStateWithLifecycle()
        val calendarBanner by calendarViewModel.bannerEvent.collectAsStateWithLifecycle()

        val tasksUiState by tasksViewModel.uiState.collectAsStateWithLifecycle()
        val taskMessage by tasksViewModel.messageEvent.collectAsStateWithLifecycle()
        val checklistUiState by checklistViewModel.uiState.collectAsStateWithLifecycle()
        val checklistMessage by checklistViewModel.messageEvent.collectAsStateWithLifecycle()
        val remindersUiState by remindersViewModel.uiState.collectAsStateWithLifecycle()
        val reminderMessage by remindersViewModel.messageEvent.collectAsStateWithLifecycle()
        val notifFeedback by notificationSettingsViewModel.feedback.collectAsStateWithLifecycle()
        val financialsUiState by financialsViewModel.uiState.collectAsStateWithLifecycle()
        val financialFeedback by financialsViewModel.feedback.collectAsStateWithLifecycle()

        var editingMember by remember { mutableStateOf<TeamMemberEntity?>(null) }
        var showMemberEditor by remember { mutableStateOf(false) }
        var editingProject by remember { mutableStateOf<ProjectEntity?>(null) }
        var showProjectEditor by remember { mutableStateOf(false) }
        var editingContent by remember { mutableStateOf<ContentItemEntity?>(null) }
        var preselectedCampaignId by remember { mutableStateOf<String?>(null) }
        var showContentEditor by remember { mutableStateOf(false) }
        var showStageTemplatesSheet by remember { mutableStateOf(false) }
        var editingTask by remember { mutableStateOf<TaskWithDetails?>(null) }
        var showTaskEditor by remember { mutableStateOf(false) }
        var editingReminder by remember { mutableStateOf<LocalReminderEntity?>(null) }
        var showReminderEditor by remember { mutableStateOf(false) }
        var messageGeneratorTask by remember { mutableStateOf<TaskWithDetails?>(null) }

        // Snackbar consumers
        LaunchedEffect(mainFeedback) {
            when (mainFeedback) {
                UiFeedback.BackupExportSuccess -> snackbarHostState.showSnackbar(strings.backupExportSuccess)
                UiFeedback.BackupExportError -> snackbarHostState.showSnackbar(strings.backupExportError)
                UiFeedback.BackupRestoreSuccess -> snackbarHostState.showSnackbar(strings.backupRestoreSuccess)
                null -> Unit
            }
            if (mainFeedback != null) mainViewModel.consumeFeedback()
        }
        LaunchedEffect(memberMessage) {
            when (memberMessage) {
                MemberMessage.SAVED -> snackbarHostState.showSnackbar(strings.memberSavedMessage)
                MemberMessage.STATUS_UPDATED -> snackbarHostState.showSnackbar(strings.memberStatusUpdatedMessage)
                null -> Unit
            }
            if (memberMessage != null) membersViewModel.consumeMessage()
        }
        LaunchedEffect(projectMessage) {
            when (projectMessage) {
                ProjectMessage.SAVED -> snackbarHostState.showSnackbar(strings.projectSavedMessage)
                ProjectMessage.STATUS_UPDATED -> snackbarHostState.showSnackbar(strings.projectStatusUpdatedMessage)
                ProjectMessage.ASSIGNMENT_SAVED -> snackbarHostState.showSnackbar(strings.assignmentSavedMessage)
                null -> Unit
            }
            if (projectMessage != null) projectsViewModel.consumeMessage()
        }
        LaunchedEffect(contentMessage) {
            when (contentMessage) {
                ContentUiMessage.CONTENT_SAVED -> snackbarHostState.showSnackbar(strings.contentSavedMessage)
                ContentUiMessage.CONTENT_DELETED -> snackbarHostState.showSnackbar(strings.contentDeletedMessage)
                ContentUiMessage.STAGE_SAVED -> snackbarHostState.showSnackbar(strings.stageSavedMessage)
                ContentUiMessage.TEMPLATE_SAVED -> snackbarHostState.showSnackbar(strings.stageTemplateSavedMessage)
                null -> Unit
            }
            if (contentMessage != null) contentViewModel.consumeMessage()
        }
        LaunchedEffect(calendarBanner) {
            when (calendarBanner) {
                CalendarSystemBanner.OCCASION_SAVED -> snackbarHostState.showSnackbar(strings.calendarOccasionSaved)
                CalendarSystemBanner.OCCASION_DELETED -> snackbarHostState.showSnackbar(strings.calendarOccasionDeleted)
                CalendarSystemBanner.CAMPAIGN_SAVED -> snackbarHostState.showSnackbar(strings.campaignSavedMessage)
                CalendarSystemBanner.RESCHEDULED -> snackbarHostState.showSnackbar(strings.contentSavedMessage)
                CalendarSystemBanner.SYNC_PENDING_CONFIG -> snackbarHostState.showSnackbar(strings.calendarSyncPendingInfo)
                CalendarSystemBanner.SYNC_OFFLINE_PRESERVED -> snackbarHostState.showSnackbar(strings.calendarSyncOfflineWarning)
                CalendarSystemBanner.SYNC_SUCCESS, CalendarSystemBanner.SYNC_PARTIAL, null -> Unit
            }
            if (calendarBanner != null) calendarViewModel.consumeBanner()
        }
        LaunchedEffect(taskMessage) {
            when (taskMessage) {
                TaskUiMessage.TASK_SAVED -> snackbarHostState.showSnackbar(strings.taskSavedMessage)
                TaskUiMessage.STATUS_UPDATED -> snackbarHostState.showSnackbar(strings.taskStatusUpdatedMessage)
                TaskUiMessage.TASK_DELETED -> snackbarHostState.showSnackbar(strings.taskDeletedMessage)
                TaskUiMessage.TEMPLATE_SAVED -> snackbarHostState.showSnackbar(strings.stageTemplateSavedMessage)
                null -> Unit
            }
            if (taskMessage != null) tasksViewModel.consumeMessage()
        }
        LaunchedEffect(checklistMessage) {
            when (checklistMessage) {
                ChecklistUiMessage.ITEM_SAVED -> snackbarHostState.showSnackbar(strings.checklistSavedMessage)
                ChecklistUiMessage.ROUTINE_APPLIED -> snackbarHostState.showSnackbar(strings.checklistRoutineAppliedMessage)
                ChecklistUiMessage.TEMPLATE_SAVED -> snackbarHostState.showSnackbar(strings.stageTemplateSavedMessage)
                null -> Unit
            }
            if (checklistMessage != null) checklistViewModel.consumeMessage()
        }
        LaunchedEffect(reminderMessage) {
            when (reminderMessage) {
                ReminderUiMessage.SAVED -> snackbarHostState.showSnackbar(strings.reminderSavedMessage)
                ReminderUiMessage.SNOOZED -> snackbarHostState.showSnackbar(strings.reminderSnoozedMessage)
                null -> Unit
            }
            if (reminderMessage != null) remindersViewModel.consumeMessage()
        }
        LaunchedEffect(notifFeedback) {
            when (notifFeedback) {
                NotificationSettingsMessage.TEST_SENT -> snackbarHostState.showSnackbar(strings.testNotificationSentMessage)
                NotificationSettingsMessage.PERMISSION_NEEDED -> snackbarHostState.showSnackbar(strings.testNotificationNeedsPermissionMessage)
                NotificationSettingsMessage.RESCHEDULED -> snackbarHostState.showSnackbar(strings.notificationsRescheduledMessage)
                null -> Unit
            }
            if (notifFeedback != null) notificationSettingsViewModel.consumeFeedback()
        }
        LaunchedEffect(financialFeedback) {
            val msg = financialFeedback ?: return@LaunchedEffect
            val text = if (settingsState.language == AppLanguage.FA) msg.messageFa else msg.messageEn
            snackbarHostState.showSnackbar(text)
            financialsViewModel.consumeFeedback()
        }

        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: ArmanRoutes.DASHBOARD
        val isTopLevelRoute = MainSection.entries.any { it.route == currentRoute }

        fun navigateTopLevel(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = isTopLevelRoute,
            drawerContent = {
                ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surface) {
                    Column(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(strings.appName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text(strings.appSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        OfflineBadge()
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    MainSection.entries.forEach { section ->
                        val selected = currentRoute == section.route
                        NavigationDrawerItem(
                            selected = selected,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateTopLevel(section.route)
                            },
                            icon = { Icon(sectionIcon(section, selected), contentDescription = sectionTitle(section, strings)) },
                            label = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(sectionTitle(section, strings))
                                    if (!section.isActive) {
                                        Text(strings.futureModuleBadge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp).testTag("drawer_nav_${section.route}")
                        )
                    }
                }
            }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 720.dp
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavigationRail && isTopLevelRoute) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxHeight()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            MainSection.entries.forEach { section ->
                                val selected = currentRoute == section.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(section.route) },
                                    icon = { Icon(sectionIcon(section, selected), contentDescription = sectionTitle(section, strings)) },
                                    label = { Text(sectionTitle(section, strings), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("rail_nav_${section.route}")
                                )
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        topBar = {
                            if (isTopLevelRoute) {
                                TopAppBar(
                                    title = {
                                        Column {
                                            Text(currentSectionTitle(currentRoute, strings), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(strings.appName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    },
                                    navigationIcon = {
                                        if (!useNavigationRail) {
                                            IconButton(
                                                onClick = { scope.launch { drawerState.open() } },
                                                modifier = Modifier.minimumInteractiveComponentSize().testTag("open_drawer_button")
                                            ) {
                                                Icon(Icons.Outlined.Menu, contentDescription = strings.navMoreModules)
                                            }
                                        }
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = { navigateTopLevel(ArmanRoutes.TASKS) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("top_tasks_button")
                                        ) {
                                            Icon(
                                                imageVector = if (currentRoute == ArmanRoutes.TASKS) Icons.Filled.TaskAlt else Icons.Outlined.TaskAlt,
                                                contentDescription = strings.navTasks
                                            )
                                        }
                                        IconButton(
                                            onClick = { navigateTopLevel(ArmanRoutes.REMINDERS) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("top_reminders_button")
                                        ) {
                                            Icon(
                                                imageVector = if (currentRoute == ArmanRoutes.REMINDERS) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsActive,
                                                contentDescription = strings.navReminders
                                            )
                                        }
                                        IconButton(
                                            onClick = { navigateTopLevel(ArmanRoutes.SETTINGS) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("top_settings_button")
                                        ) {
                                            Icon(
                                                imageVector = if (currentRoute == ArmanRoutes.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                                                contentDescription = strings.navSettings
                                            )
                                        }
                                        Surface(
                                            onClick = {
                                                val next = if (settingsState.language == AppLanguage.FA) AppLanguage.EN else AppLanguage.FA
                                                mainViewModel.setLanguage(next)
                                            },
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.padding(end = 12.dp).minimumInteractiveComponentSize().testTag("top_language_toggle")
                                        ) {
                                            Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = if (settingsState.language == AppLanguage.FA) "EN" else "فا",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                                )
                            }
                        },
                        bottomBar = {
                            if (!useNavigationRail && isTopLevelRoute) {
                                CompactBottomBar(
                                    currentRoute = currentRoute,
                                    strings = strings,
                                    onNavigate = { route -> navigateTopLevel(route) }
                                )
                            }
                        }
                    ) { innerPadding ->
                        ArmanNavHost(
                            navController = navController,
                            modifier = Modifier.padding(innerPadding),
                            mainViewModel = mainViewModel,
                            membersViewModel = membersViewModel,
                            projectsViewModel = projectsViewModel,
                            contentViewModel = contentViewModel,
                            calendarViewModel = calendarViewModel,
                            tasksViewModel = tasksViewModel,
                            checklistViewModel = checklistViewModel,
                            remindersViewModel = remindersViewModel,
                            notificationSettingsViewModel = notificationSettingsViewModel,
                            financialsViewModel = financialsViewModel,
                            dashboardState = dashboardState,
                            membersUiState = membersUiState,
                            projectsUiState = projectsUiState,
                            contentUiState = contentUiState,
                            calendarUiState = calendarUiState,
                            tasksUiState = tasksUiState,
                            checklistUiState = checklistUiState,
                            remindersUiState = remindersUiState,
                            financialsUiState = financialsUiState,
                            availableMembers = availableMembers,
                            settingsState = settingsState,
                            restoreDialogState = restoreDialogState,
                            onQuickCreateProject = {
                                navigateTopLevel(ArmanRoutes.PROJECTS)
                                editingProject = null
                                showProjectEditor = true
                            },
                            onQuickCreateMember = {
                                navigateTopLevel(ArmanRoutes.MEMBERS)
                                editingMember = null
                                showMemberEditor = true
                            },
                            onQuickCreateContent = {
                                navigateTopLevel(ArmanRoutes.CONTENT_PRODUCTION)
                                if (contentUiState.projects.isNotEmpty()) {
                                    editingContent = null
                                    preselectedCampaignId = null
                                    showContentEditor = true
                                }
                            },
                            onQuickOpenCalendar = { navigateTopLevel(ArmanRoutes.CALENDAR) },
                            onQuickBackup = { navigateTopLevel(ArmanRoutes.SETTINGS) },
                            onOpenMemberEditor = { member -> editingMember = member; showMemberEditor = true },
                            onOpenProjectEditor = { project -> editingProject = project; showProjectEditor = true },
                            onOpenContentEditor = { item, campaignId ->
                                editingContent = item
                                preselectedCampaignId = campaignId
                                showContentEditor = true
                            },
                            onOpenTaskEditor = { task -> editingTask = task; showTaskEditor = true },
                            onOpenReminderEditor = { rem -> editingReminder = rem; showReminderEditor = true },
                            onOpenMessageGenerator = { task -> messageGeneratorTask = task },
                            onOpenStageTemplates = { showStageTemplatesSheet = true },
                            onOpenProjectCalendar = { projectId ->
                                calendarViewModel.openProjectCalendar(projectId)
                                navigateTopLevel(ArmanRoutes.CALENDAR)
                            },
                            onOpenEmployeeCalendar = { memberId ->
                                calendarViewModel.openEmployeeCalendar(memberId)
                                navigateTopLevel(ArmanRoutes.CALENDAR)
                            },
                            onNavigateTopLevel = ::navigateTopLevel
                        )
                    }
                }
            }
        }

        if (showMemberEditor) {
            MemberEditorSheet(
                editingMember = editingMember,
                onDismiss = { showMemberEditor = false },
                onSave = { id, fullName, avatarUri, email, phone, contactInfo, notes ->
                    membersViewModel.saveMember(id, fullName, avatarUri, email, phone, contactInfo, notes)
                    showMemberEditor = false
                }
            )
        }
        if (showProjectEditor) {
            ProjectEditorSheet(
                editingProject = editingProject,
                onDismiss = { showProjectEditor = false },
                onSave = { id, status, name, clientName, desc, startMillis, endMillis, notes, targets ->
                    projectsViewModel.saveProject(id, status, name, clientName, desc, startMillis, endMillis, notes, targets)
                    showProjectEditor = false
                }
            )
        }
        if (showContentEditor && contentUiState.projects.isNotEmpty()) {
            ContentEditorSheet(
                editingItem = editingContent,
                projects = contentUiState.projects,
                contentTypes = contentUiState.contentTypes,
                occasions = contentUiState.occasions,
                campaigns = contentUiState.campaigns,
                initialCampaignId = preselectedCampaignId,
                onAddCustomContentType = contentViewModel::addCustomContentType,
                onDismiss = { showContentEditor = false },
                onSave = { id, projectId, title, typeName, typeId, desc, occId, campId, status, pProd, pDeliv, pPub, aProd, aDeliv, aPub, notes ->
                    contentViewModel.saveContentItem(id, projectId, title, typeName, typeId, desc, occId, campId, status, pProd, pDeliv, pPub, aProd, aDeliv, aPub, notes, settingsState.language)
                    showContentEditor = false
                }
            )
        }
        if (showStageTemplatesSheet) {
            StageTemplatesSheet(
                templates = contentUiState.stageTemplates,
                onAddTemplate = contentViewModel::addStageTemplate,
                onUpdateTemplate = contentViewModel::updateStageTemplate,
                onMoveTemplateOrder = contentViewModel::moveStageTemplateOrder,
                onDismiss = { showStageTemplatesSheet = false }
            )
        }
        if (showTaskEditor) {
            TaskEditorSheet(
                editingTask = editingTask,
                defaultReminderOffsetMinutes = settingsState.defaultReminderOffsetMinutes,
                projects = tasksUiState.projects,
                members = tasksUiState.members,
                contentItems = tasksUiState.contentItems,
                onDismiss = { showTaskEditor = false },
                onSave = { id, title, desc, projId, memId, contId, stgId, origin, cat, pDate, pTime, dDate, dTime, prio, st, notes, remOn, remOff, sUri, sName ->
                    tasksViewModel.saveTask(id, title, desc, projId, memId, contId, stgId, origin, cat, pDate, pTime, dDate, dTime, prio, st, notes, remOn, remOff, sUri, sName)
                    showTaskEditor = false
                }
            )
        }
        if (showReminderEditor) {
            ReminderEditorSheet(
                editingReminder = editingReminder,
                projects = remindersUiState.projects,
                occasions = remindersUiState.occasions,
                onDismiss = { showReminderEditor = false },
                onSave = { id, title, desc, dateMillis, timeMins, enabled, repType, mask, interval, prio, sUri, sName, projId, occId, notes ->
                    remindersViewModel.savePersonalReminder(id, title, desc, dateMillis, timeMins, enabled, repType, mask, interval, prio, sUri, sName, projId, occId, notes)
                    showReminderEditor = false
                }
            )
        }
        messageGeneratorTask?.let { targetTask ->
            MessageGeneratorSheet(
                taskDetail = targetTask,
                templates = tasksUiState.messageTemplates,
                onSaveCustomTemplate = tasksViewModel::saveCustomMessageTemplate,
                onDeleteCustomTemplate = tasksViewModel::deleteCustomMessageTemplate,
                onCopiedMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                onDismiss = { messageGeneratorTask = null }
            )
        }
    }
}

@Composable
private fun CompactBottomBar(currentRoute: String, strings: AppStrings, onNavigate: (String) -> Unit) {
    val activeBottomSections = listOf(
        MainSection.DASHBOARD,
        MainSection.PROJECTS,
        MainSection.CONTENT_PRODUCTION,
        MainSection.CALENDAR,
        MainSection.MEMBERS
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        activeBottomSections.forEach { section ->
            val selected = currentRoute == section.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(section.route) },
                icon = { Icon(sectionIcon(section, selected), contentDescription = sectionTitle(section, strings)) },
                label = { Text(sectionTitle(section, strings), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag("bottom_nav_${section.route}")
            )
        }
    }
}

private fun sectionTitle(section: MainSection, strings: AppStrings): String = when (section) {
    MainSection.DASHBOARD -> strings.navDashboard
    MainSection.TASKS -> strings.navTasks
    MainSection.PROJECTS -> strings.navProjects
    MainSection.CONTENT_PRODUCTION -> strings.navContentProduction
    MainSection.CALENDAR -> strings.navCalendar
    MainSection.CHECKLIST -> strings.navChecklist
    MainSection.REMINDERS -> strings.navReminders
    MainSection.MEMBERS -> strings.navMembers
    MainSection.FINANCIALS -> strings.navFinancials
    MainSection.SETTINGS -> strings.navSettings
}

private fun currentSectionTitle(route: String, strings: AppStrings): String {
    val section = MainSection.entries.firstOrNull { it.route == route } ?: MainSection.DASHBOARD
    return sectionTitle(section, strings)
}

private fun sectionIcon(section: MainSection, selected: Boolean): ImageVector = when (section) {
    MainSection.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    MainSection.TASKS -> if (selected) Icons.Filled.TaskAlt else Icons.Outlined.TaskAlt
    MainSection.PROJECTS -> if (selected) Icons.Filled.Folder else Icons.Outlined.FolderOpen
    MainSection.CONTENT_PRODUCTION -> if (selected) Icons.Filled.MovieCreation else Icons.Outlined.MovieCreation
    MainSection.CALENDAR -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    MainSection.CHECKLIST -> if (selected) Icons.Filled.Checklist else Icons.Outlined.Checklist
    MainSection.REMINDERS -> if (selected) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsActive
    MainSection.MEMBERS -> if (selected) Icons.Filled.Group else Icons.Outlined.Group
    MainSection.FINANCIALS -> Icons.Outlined.Payments
    MainSection.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
