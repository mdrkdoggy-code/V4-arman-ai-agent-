package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AssignmentStatus
import com.example.data.model.MemberStatus
import com.example.data.model.MonthlyContentTarget
import com.example.data.model.ProjectAssignmentWithMember
import com.example.data.model.ProjectStatus
import com.example.data.model.ProjectWithAssignments
import com.example.ui.components.ArmanConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SearchAndFilterHeader
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.assignmentStatusColor
import com.example.ui.components.projectStatusColor
import com.example.ui.viewmodel.ProjectsUiState

@Composable
fun ProjectsScreen(
    uiState: ProjectsUiState,
    onOpenEditor: (ProjectEntity?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onStatusFilterChange: (ProjectStatus?) -> Unit,
    onProjectClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val filterOptions = listOf(
        null to strings.filterAll,
        ProjectStatus.ACTIVE to strings.projectStatusActive,
        ProjectStatus.PAUSED to strings.projectStatusPaused,
        ProjectStatus.COMPLETED to strings.projectStatusCompleted,
        ProjectStatus.ARCHIVED to strings.projectStatusArchived
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            SearchAndFilterHeader(
                searchQuery = uiState.searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                selectedFilter = uiState.statusFilter,
                filterOptions = filterOptions,
                onFilterSelected = onStatusFilterChange,
                searchTag = "projects_search_input",
                filterTagPrefix = "projects_filter",
                modifier = Modifier.widthIn(max = 920.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.allProjectsCount == 0 -> {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        EmptyStateCard(
                            icon = Icons.Outlined.FolderOpen,
                            title = strings.emptyProjectsTitle,
                            subtitle = strings.emptyProjectsSubtitle,
                            actionLabel = strings.addProject,
                            onActionClick = { onOpenEditor(null) },
                            actionTag = "empty_add_project_button"
                        )
                    }
                }
                uiState.filteredProjects.isEmpty() -> {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        EmptyStateCard(
                            icon = Icons.Outlined.FolderOpen,
                            title = strings.noResultsTitle,
                            subtitle = strings.noResultsSubtitle
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("projects_list"),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        items(uiState.filteredProjects, key = { it.project.id }) { item ->
                            Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                ProjectListCard(
                                    item = item,
                                    onClick = { onProjectClick(item.project.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { onOpenEditor(null) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .minimumInteractiveComponentSize()
                .testTag("add_project_fab")
        ) {
            Icon(imageVector = Icons.Outlined.Add, contentDescription = strings.addProject)
        }
    }
}

@Composable
private fun ProjectListCard(
    item: ProjectWithAssignments,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val project = item.project

    StudioCard(
        onClick = onClick,
        modifier = Modifier.testTag("project_card_${project.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = project.clientName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                label = strings.projectStatusLabel(project.status),
                accentColor = projectStatusColor(project.status)
            )
        }
        if (project.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = project.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.formatDigits(project.startDateJalali),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = strings.assignedCountFormat.format(strings.formatInt(item.activeMemberCount)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProjectDetailScreen(
    projectDetail: ProjectWithAssignments?,
    availableMembers: List<TeamMemberEntity>,
    onBack: () -> Unit,
    onEditProject: (ProjectEntity) -> Unit,
    onChangeProjectStatus: (String, ProjectStatus) -> Unit,
    onAssignOrUpdateMember: (
        projectId: String,
        memberId: String,
        role: String,
        responsibilities: String,
        status: AssignmentStatus,
        internalNotes: String
    ) -> Unit,
    onOpenMemberDetail: (String) -> Unit,
    onOpenProjectCalendar: () -> Unit = {},
    onOpenProjectFinancials: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    BackHandler(onBack = onBack)

    var pendingStatusChange by remember { mutableStateOf<ProjectStatus?>(null) }
    var showAssignmentSheet by remember { mutableStateOf(false) }
    var editingAssignment by remember { mutableStateOf<ProjectAssignmentWithMember?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.projectDetailTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("project_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                },
                actions = {
                    if (projectDetail != null) {
                        IconButton(
                            onClick = { onEditProject(projectDetail.project) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("project_detail_edit")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = strings.editProject)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        if (projectDetail == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val project = projectDetail.project
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = project.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = project.clientName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            StatusPill(
                                label = strings.projectStatusLabel(project.status),
                                accentColor = projectStatusColor(project.status)
                            )
                        }

                        if (project.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = project.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val dateRange = buildString {
                            append(strings.formatDigits(project.startDateJalali))
                            if (!project.endDateJalali.isNullOrBlank()) {
                                append("  →  ")
                                append(strings.formatDigits(project.endDateJalali))
                            }
                        }
                        Text(
                            text = dateRange,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (project.internalNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = strings.projectInternalNotes,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = project.internalNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (project.status == ProjectStatus.ACTIVE) {
                                OutlinedButton(
                                    onClick = { pendingStatusChange = ProjectStatus.PAUSED },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("project_pause_button")
                                ) {
                                    Icon(Icons.Outlined.PauseCircle, null, Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.projectPauseAction)
                                }
                                FilledTonalButton(
                                    onClick = { pendingStatusChange = ProjectStatus.COMPLETED },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("project_complete_button")
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, null, Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.projectCompleteAction)
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = { pendingStatusChange = ProjectStatus.ACTIVE },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("project_reopen_button")
                                ) {
                                    Icon(Icons.Outlined.PlayCircle, null, Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.projectReopenAction)
                                }
                            }
                            if (project.status != ProjectStatus.ARCHIVED) {
                                OutlinedButton(
                                    onClick = { pendingStatusChange = ProjectStatus.ARCHIVED },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("project_archive_button")
                                ) {
                                    Icon(Icons.Outlined.Archive, null, Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.projectArchiveAction)
                                }
                            }
                            FilledTonalButton(
                                onClick = onOpenProjectCalendar,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("project_open_calendar_button")
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(strings.openProjectCalendarAction)
                            }
                            OutlinedButton(
                                onClick = onOpenProjectFinancials,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("project_open_financials_button")
                            ) {
                                Icon(Icons.Outlined.Payments, null, Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(strings.openProjectFinancialsAction)
                            }
                        }
                    }
                }
            }

            // Monthly Content Targets Card
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        SectionHeader(title = strings.projectMonthlyTargetsTitle)
                        Spacer(modifier = Modifier.height(12.dp))
                        val targets = project.monthlyTargets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TargetBadge(strings.targetReels, strings.formatInt(targets.reelsTarget), Modifier.weight(1f))
                            TargetBadge(strings.targetPosts, strings.formatInt(targets.postsTarget), Modifier.weight(1f))
                            TargetBadge(strings.targetStories, strings.formatInt(targets.storiesTarget), Modifier.weight(1f))
                            TargetBadge(strings.targetMotion, strings.formatInt(targets.motionTarget), Modifier.weight(1f))
                        }
                        if (targets.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = targets.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Team Assignments Header + Assign Action
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = strings.projectTeamMembers,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            editingAssignment = null
                            showAssignmentSheet = true
                        },
                        enabled = availableMembers.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("assign_member_button")
                    ) {
                        Icon(Icons.Outlined.PersonAdd, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(strings.assignMemberToProject)
                    }
                }
            }

            if (availableMembers.isEmpty()) {
                item {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Text(
                                text = strings.noMembersAvailableToAssign,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (projectDetail.assignments.isEmpty()) {
                item {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Text(
                                text = strings.projectNoTeamAssigned,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(projectDetail.assignments, key = { it.assignment.id }) { item ->
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        StudioCard(
                            onClick = { onOpenMemberDetail(item.member.id) },
                            modifier = Modifier.testTag("project_assignment_${item.member.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MemberAvatar(
                                    fullName = item.member.fullName,
                                    avatarUri = item.member.avatarUri,
                                    isActive = item.member.status == MemberStatus.ACTIVE
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.member.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${strings.assignmentDateLabel}: ${strings.formatDigits(item.assignment.assignmentDateJalali)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingAssignment = item
                                        showAssignmentSheet = true
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("edit_assignment_${item.member.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = strings.editAssignment
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(
                                    label = item.assignment.role,
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                                StatusPill(
                                    label = strings.assignmentStatusLabel(item.assignment.status),
                                    accentColor = assignmentStatusColor(item.assignment.status)
                                )
                            }
                            if (item.assignment.responsibilities.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = item.assignment.responsibilities,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.assignment.internalNotes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.assignment.internalNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingStatusChange?.let { targetStatus ->
        val msg = when (targetStatus) {
            ProjectStatus.ARCHIVED -> strings.projectConfirmArchiveMessage
            ProjectStatus.PAUSED -> strings.projectConfirmPauseMessage
            ProjectStatus.ACTIVE -> strings.projectConfirmReopenMessage
            ProjectStatus.COMPLETED -> strings.projectCompleteAction
        }
        ArmanConfirmDialog(
            title = strings.projectConfirmStatusTitle,
            message = msg,
            confirmLabel = strings.confirm,
            dismissLabel = strings.cancel,
            isDestructive = targetStatus == ProjectStatus.ARCHIVED,
            confirmTag = "project_status_confirm_button",
            onConfirm = {
                projectDetail?.let { onChangeProjectStatus(it.project.id, targetStatus) }
                pendingStatusChange = null
            },
            onDismiss = { pendingStatusChange = null }
        )
    }

    if (showAssignmentSheet && projectDetail != null) {
        AssignmentEditorSheet(
            projectId = projectDetail.project.id,
            availableMembers = availableMembers,
            existingAssignment = editingAssignment,
            onDismiss = { showAssignmentSheet = false },
            onSave = { memberId, role, responsibilities, status, notes ->
                onAssignOrUpdateMember(
                    projectDetail.project.id,
                    memberId,
                    role,
                    responsibilities,
                    status,
                    notes
                )
                showAssignmentSheet = false
            }
        )
    }
}

@Composable
private fun TargetBadge(label: String, count: String, modifier: Modifier = Modifier) {
    StudioCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentPadding = PaddingValues(10.dp)
    ) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectEditorSheet(
    editingProject: ProjectEntity?,
    onDismiss: () -> Unit,
    onSave: (
        editingId: String?,
        status: ProjectStatus,
        name: String,
        clientName: String,
        description: String,
        startDateEpochMillis: Long,
        endDateEpochMillis: Long?,
        internalNotes: String,
        monthlyTargets: MonthlyContentTarget
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultStartJalali = remember(editingProject) {
        editingProject?.startDateJalali ?: JalaliDateUtil.currentJalaliString(false)
    }

    var name by remember(editingProject) { mutableStateOf(editingProject?.name.orEmpty()) }
    var clientName by remember(editingProject) { mutableStateOf(editingProject?.clientName.orEmpty()) }
    var description by remember(editingProject) { mutableStateOf(editingProject?.description.orEmpty()) }
    var startJalali by remember(editingProject) { mutableStateOf(defaultStartJalali) }
    var endJalali by remember(editingProject) { mutableStateOf(editingProject?.endDateJalali.orEmpty()) }
    var internalNotes by remember(editingProject) { mutableStateOf(editingProject?.internalNotes.orEmpty()) }

    var reelsTarget by remember(editingProject) {
        mutableStateOf((editingProject?.monthlyTargets?.reelsTarget ?: 0).takeIf { it > 0 }?.toString().orEmpty())
    }
    var postsTarget by remember(editingProject) {
        mutableStateOf((editingProject?.monthlyTargets?.postsTarget ?: 0).takeIf { it > 0 }?.toString().orEmpty())
    }
    var storiesTarget by remember(editingProject) {
        mutableStateOf((editingProject?.monthlyTargets?.storiesTarget ?: 0).takeIf { it > 0 }?.toString().orEmpty())
    }
    var motionTarget by remember(editingProject) {
        mutableStateOf((editingProject?.monthlyTargets?.motionTarget ?: 0).takeIf { it > 0 }?.toString().orEmpty())
    }
    var targetNotes by remember(editingProject) {
        mutableStateOf(editingProject?.monthlyTargets?.notes.orEmpty())
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var clientError by remember { mutableStateOf<String?>(null) }
    var startDateError by remember { mutableStateOf<String?>(null) }
    var endDateError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingProject == null) strings.addProject else strings.editProject,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text(strings.projectName) },
                isError = nameError != null,
                supportingText = nameError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("project_name_input")
            )

            OutlinedTextField(
                value = clientName,
                onValueChange = {
                    clientName = it
                    clientError = null
                },
                label = { Text(strings.projectClientName) },
                isError = clientError != null,
                supportingText = clientError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("project_client_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.projectDescription) },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("project_description_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = startJalali,
                    onValueChange = {
                        startJalali = it
                        startDateError = null
                    },
                    label = { Text(strings.projectStartDateJalali) },
                    placeholder = { Text(strings.projectDateHint) },
                    isError = startDateError != null,
                    supportingText = startDateError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("project_start_date_input")
                )
                OutlinedTextField(
                    value = endJalali,
                    onValueChange = {
                        endJalali = it
                        endDateError = null
                    },
                    label = { Text(strings.projectEndDateJalali) },
                    placeholder = { Text(strings.projectDateHint) },
                    isError = endDateError != null,
                    supportingText = endDateError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("project_end_date_input")
                )
            }

            Text(
                text = strings.projectMonthlyTargetsTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = reelsTarget,
                    onValueChange = { reelsTarget = it.filter(Char::isDigit) },
                    label = { Text(strings.targetReels) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = postsTarget,
                    onValueChange = { postsTarget = it.filter(Char::isDigit) },
                    label = { Text(strings.targetPosts) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = storiesTarget,
                    onValueChange = { storiesTarget = it.filter(Char::isDigit) },
                    label = { Text(strings.targetStories) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = motionTarget,
                    onValueChange = { motionTarget = it.filter(Char::isDigit) },
                    label = { Text(strings.targetMotion) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = targetNotes,
                onValueChange = { targetNotes = it },
                label = { Text(strings.targetNotes) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = internalNotes,
                onValueChange = { internalNotes = it },
                label = { Text(strings.projectInternalNotes) },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("project_notes_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text(strings.cancel)
                }
                Button(
                    onClick = {
                        val validName = name.trim().isNotEmpty()
                        val validClient = clientName.trim().isNotEmpty()
                        val parsedStart = JalaliDateUtil.parseJalaliToEpochMillis(startJalali)
                        val parsedEnd = if (endJalali.isBlank()) {
                            null
                        } else {
                            JalaliDateUtil.parseJalaliToEpochMillis(endJalali)
                        }

                        if (!validName) nameError = strings.requiredFieldError
                        if (!validClient) clientError = strings.requiredFieldError
                        if (parsedStart == null) startDateError = strings.invalidJalaliDateError
                        if (endJalali.isNotBlank() && parsedEnd == null) {
                            endDateError = strings.invalidJalaliDateError
                        }

                        if (validName && validClient && parsedStart != null && (endJalali.isBlank() || parsedEnd != null)) {
                            onSave(
                                editingProject?.id,
                                editingProject?.status ?: ProjectStatus.ACTIVE,
                                name,
                                clientName,
                                description,
                                parsedStart,
                                parsedEnd,
                                internalNotes,
                                MonthlyContentTarget(
                                    reelsTarget = reelsTarget.toIntOrNull() ?: 0,
                                    postsTarget = postsTarget.toIntOrNull() ?: 0,
                                    storiesTarget = storiesTarget.toIntOrNull() ?: 0,
                                    motionTarget = motionTarget.toIntOrNull() ?: 0,
                                    notes = targetNotes
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("project_save_button")
                ) {
                    Text(strings.save)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AssignmentEditorSheet(
    @Suppress("unused") projectId: String,
    availableMembers: List<TeamMemberEntity>,
    existingAssignment: ProjectAssignmentWithMember?,
    onDismiss: () -> Unit,
    onSave: (
        memberId: String,
        role: String,
        responsibilities: String,
        status: AssignmentStatus,
        internalNotes: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedMember by remember(existingAssignment, availableMembers) {
        mutableStateOf(
            existingAssignment?.member
                ?: availableMembers.firstOrNull { it.status == MemberStatus.ACTIVE }
                ?: availableMembers.first()
        )
    }
    var memberDropdownExpanded by remember { mutableStateOf(false) }
    var role by remember(existingAssignment) { mutableStateOf(existingAssignment?.assignment?.role.orEmpty()) }
    var responsibilities by remember(existingAssignment) {
        mutableStateOf(existingAssignment?.assignment?.responsibilities.orEmpty())
    }
    var status by remember(existingAssignment) {
        mutableStateOf(existingAssignment?.assignment?.status ?: AssignmentStatus.ACTIVE)
    }
    var internalNotes by remember(existingAssignment) {
        mutableStateOf(existingAssignment?.assignment?.internalNotes.orEmpty())
    }
    var roleError by remember { mutableStateOf<String?>(null) }

    val roleSuggestions = if (strings.language == AppLanguage.FA) {
        listOf("مدیر محتوا", "تدوین‌گر ویدیو", "طراح گرافیک", "فیلم‌بردار", "سناریونویس", "ادمین پیج")
    } else {
        listOf("Content Manager", "Video Editor", "Designer", "Videographer", "Copywriter", "Social Admin")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingAssignment == null) strings.assignMemberToProject else strings.editAssignment,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            ExposedDropdownMenuBox(
                expanded = memberDropdownExpanded && existingAssignment == null,
                onExpandedChange = {
                    if (existingAssignment == null) {
                        memberDropdownExpanded = !memberDropdownExpanded
                    }
                }
            ) {
                OutlinedTextField(
                    value = selectedMember.fullName,
                    onValueChange = {},
                    readOnly = true,
                    enabled = existingAssignment == null,
                    label = { Text(strings.memberFullName) },
                    trailingIcon = {
                        if (existingAssignment == null) {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberDropdownExpanded)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("assignment_member_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = memberDropdownExpanded && existingAssignment == null,
                    onDismissRequest = { memberDropdownExpanded = false }
                ) {
                    availableMembers.forEach { member ->
                        DropdownMenuItem(
                            text = { Text("${member.fullName} (${strings.memberStatusLabel(member.status)})") },
                            onClick = {
                                selectedMember = member
                                memberDropdownExpanded = false
                            },
                            modifier = Modifier.testTag("assignment_member_option_${member.id}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = role,
                onValueChange = {
                    role = it
                    roleError = null
                },
                label = { Text(strings.assignmentRoleLabel) },
                placeholder = { Text(strings.assignmentRoleHint) },
                isError = roleError != null,
                supportingText = roleError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assignment_role_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                roleSuggestions.forEach { suggestion ->
                    AssistChip(
                        onClick = {
                            role = suggestion
                            roleError = null
                        },
                        label = { Text(suggestion) }
                    )
                }
            }

            OutlinedTextField(
                value = responsibilities,
                onValueChange = { responsibilities = it },
                label = { Text(strings.assignmentResponsibilitiesLabel) },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assignment_responsibilities_input")
            )

            Text(
                text = strings.assignmentStatusLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssignmentStatus.entries.forEach { option ->
                    FilterChip(
                        selected = status == option,
                        onClick = { status = option },
                        label = { Text(strings.assignmentStatusLabel(option)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            OutlinedTextField(
                value = internalNotes,
                onValueChange = { internalNotes = it },
                label = { Text(strings.assignmentNotesLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text(strings.cancel)
                }
                Button(
                    onClick = {
                        if (role.trim().isEmpty()) {
                            roleError = strings.requiredFieldError
                        } else {
                            onSave(
                                selectedMember.id,
                                role,
                                responsibilities,
                                status,
                                internalNotes
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("assignment_save_button")
                ) {
                    Text(strings.save)
                }
            }
        }
    }
}
