package com.example.ui.screens

import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.util.AvatarStorageHelper
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.MemberStatus
import com.example.data.model.MemberWithAssignments
import com.example.ui.components.ArmanConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SearchAndFilterHeader
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.assignmentStatusColor
import com.example.ui.components.memberStatusColor
import com.example.ui.components.projectStatusColor
import com.example.ui.viewmodel.MembersUiState
import kotlinx.coroutines.launch

@Composable
fun TeamMembersScreen(
    uiState: MembersUiState,
    showEditorDialog: Boolean,
    onOpenEditor: (TeamMemberEntity?) -> Unit,
    onDismissEditor: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onStatusFilterChange: (MemberStatus?) -> Unit,
    onSaveMember: (
        editingId: String?,
        fullName: String,
        avatarUri: String?,
        email: String,
        phone: String,
        contactInfo: String,
        internalNotes: String
    ) -> Unit,
    onMemberClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val filterOptions = listOf(
        null to strings.filterAll,
        MemberStatus.ACTIVE to strings.memberStatusActive,
        MemberStatus.INACTIVE to strings.memberStatusInactive,
        MemberStatus.ARCHIVED to strings.memberStatusArchived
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
                searchTag = "members_search_input",
                filterTagPrefix = "members_filter",
                modifier = Modifier.widthIn(max = 920.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.allMembersCount == 0 -> {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Group,
                            title = strings.emptyMembersTitle,
                            subtitle = strings.emptyMembersSubtitle,
                            actionLabel = strings.addMember,
                            onActionClick = { onOpenEditor(null) },
                            actionTag = "empty_add_member_button"
                        )
                    }
                }
                uiState.filteredMembers.isEmpty() -> {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Group,
                            title = strings.noResultsTitle,
                            subtitle = strings.noResultsSubtitle
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("members_list"),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        items(uiState.filteredMembers, key = { it.member.id }) { item ->
                            Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                MemberListCard(
                                    item = item,
                                    onClick = { onMemberClick(item.member.id) }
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
                .testTag("add_member_fab")
        ) {
            Icon(imageVector = Icons.Outlined.PersonAdd, contentDescription = strings.addMember)
        }
    }
}

@Composable
private fun MemberListCard(
    item: MemberWithAssignments,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val member = item.member
    StudioCard(
        onClick = onClick,
        modifier = Modifier.testTag("member_card_${member.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MemberAvatar(
                fullName = member.fullName,
                avatarUri = member.avatarUri,
                size = 50.dp,
                isActive = member.status == MemberStatus.ACTIVE
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = member.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val contactSummary = listOf(member.phone, member.email)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (contactSummary.isNotBlank()) {
                    Text(
                        text = contactSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.assignments.isNotEmpty()) {
                    Text(
                        text = item.assignments.joinToString(" • ") {
                            "${it.project.name}: ${it.assignment.role}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            StatusPill(
                label = strings.memberStatusLabel(member.status),
                accentColor = memberStatusColor(member.status)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberProfileScreen(
    memberDetail: MemberWithAssignments?,
    onBack: () -> Unit,
    onEditMember: (TeamMemberEntity) -> Unit,
    onChangeStatus: (String, MemberStatus) -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenEmployeeCalendar: () -> Unit = {},
    onOpenEmployeeFinancials: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    BackHandler(onBack = onBack)

    var pendingStatusChange by remember { mutableStateOf<MemberStatus?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.memberProfileTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("member_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                },
                actions = {
                    if (memberDetail != null) {
                        IconButton(
                            onClick = { onEditMember(memberDetail.member) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("member_detail_edit")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = strings.editMember
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        if (memberDetail == null) {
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

        val member = memberDetail.member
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            MemberAvatar(
                                fullName = member.fullName,
                                avatarUri = member.avatarUri,
                                size = 68.dp,
                                isActive = member.status == MemberStatus.ACTIVE
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = member.fullName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                StatusPill(
                                    label = strings.memberStatusLabel(member.status),
                                    accentColor = memberStatusColor(member.status)
                                )
                                Text(
                                    text = "${strings.memberDateAdded}: ${strings.formatDigits(member.createdAtJalali)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        if (member.email.isNotBlank()) {
                            InfoLine(Icons.Outlined.Email, member.email)
                        }
                        if (member.phone.isNotBlank()) {
                            InfoLine(Icons.Outlined.Phone, strings.formatDigits(member.phone))
                        }
                        if (member.contactInfo.isNotBlank()) {
                            InfoLine(Icons.Outlined.Info, member.contactInfo)
                        }
                        if (member.internalNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = strings.memberInternalNotes,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = member.internalNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (member.status == MemberStatus.ACTIVE) {
                                OutlinedButton(
                                    onClick = { pendingStatusChange = MemberStatus.INACTIVE },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("member_deactivate_button")
                                ) {
                                    Icon(Icons.Outlined.PauseCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.memberDeactivate)
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = { pendingStatusChange = MemberStatus.ACTIVE },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("member_reactivate_button")
                                ) {
                                    Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.memberActivate)
                                }
                            }
                            if (member.status != MemberStatus.ARCHIVED) {
                                OutlinedButton(
                                    onClick = { pendingStatusChange = MemberStatus.ARCHIVED },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("member_archive_button")
                                ) {
                                    Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.memberArchive)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = onOpenEmployeeCalendar,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("member_open_calendar_button")
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.openEmployeeCalendarAction)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenEmployeeFinancials,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("member_open_financials_button")
                        ) {
                            Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.openFinancialProfileAction)
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = strings.memberAssignedProjects,
                    trailingText = strings.formatInt(memberDetail.assignments.size),
                    modifier = Modifier.widthIn(max = 920.dp)
                )
            }

            if (memberDetail.assignments.isEmpty()) {
                item {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Text(
                                text = strings.memberNoAssignments,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(memberDetail.assignments, key = { it.assignment.id }) { item ->
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        StudioCard(onClick = { onOpenProject(item.project.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.project.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.project.clientName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = strings.projectStatusLabel(item.project.status),
                                    accentColor = projectStatusColor(item.project.status)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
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
                        }
                    }
                }
            }

            if (memberDetail.activityLogs.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = strings.memberActivityHistory,
                        modifier = Modifier.widthIn(max = 920.dp)
                    )
                }
                items(memberDetail.activityLogs, key = { it.id }) { log ->
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        StudioCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${log.actionType}: ${log.summary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = strings.formatDigits(log.occurredAtJalali),
                                    style = MaterialTheme.typography.labelSmall,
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
        val message = when (targetStatus) {
            MemberStatus.INACTIVE -> strings.memberConfirmDeactivateMessage
            MemberStatus.ARCHIVED -> strings.memberConfirmArchiveMessage
            MemberStatus.ACTIVE -> strings.memberConfirmActivateMessage
        }
        ArmanConfirmDialog(
            title = strings.memberConfirmStatusTitle,
            message = message,
            confirmLabel = strings.confirm,
            dismissLabel = strings.cancel,
            isDestructive = targetStatus != MemberStatus.ACTIVE,
            confirmTag = "member_status_confirm_button",
            onConfirm = {
                memberDetail?.let { onChangeStatus(it.member.id, targetStatus) }
                pendingStatusChange = null
            },
            onDismiss = { pendingStatusChange = null }
        )
    }
}

@Composable
private fun InfoLine(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberEditorSheet(
    editingMember: TeamMemberEntity?,
    onDismiss: () -> Unit,
    onSave: (
        editingId: String?,
        fullName: String,
        avatarUri: String?,
        email: String,
        phone: String,
        contactInfo: String,
        internalNotes: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var fullName by remember(editingMember) { mutableStateOf(editingMember?.fullName.orEmpty()) }
    var avatarUri by remember(editingMember) { mutableStateOf(editingMember?.avatarUri) }
    var email by remember(editingMember) { mutableStateOf(editingMember?.email.orEmpty()) }
    var phone by remember(editingMember) { mutableStateOf(editingMember?.phone.orEmpty()) }
    var contactInfo by remember(editingMember) { mutableStateOf(editingMember?.contactInfo.orEmpty()) }
    var internalNotes by remember(editingMember) { mutableStateOf(editingMember?.internalNotes.orEmpty()) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val localPath = AvatarStorageHelper.copyUriToInternalAvatar(context, uri)
                avatarUri = localPath ?: uri.toString()
            }
        }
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
                text = if (editingMember == null) strings.addMember else strings.editMember,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MemberAvatar(
                    fullName = fullName.ifBlank { "A" },
                    avatarUri = avatarUri,
                    size = 56.dp
                )
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("member_pick_avatar_button")
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(strings.memberPickAvatar)
                }
                if (avatarUri != null) {
                    TextButton(
                        onClick = { avatarUri = null },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(strings.memberClearAvatar)
                    }
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    nameError = null
                },
                label = { Text(strings.memberFullName) },
                isError = nameError != null,
                supportingText = nameError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_name_input")
            )

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    emailError = null
                },
                label = { Text(strings.memberEmail) },
                isError = emailError != null,
                supportingText = emailError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_email_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(strings.memberPhone) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_phone_input")
            )

            OutlinedTextField(
                value = contactInfo,
                onValueChange = { contactInfo = it },
                label = { Text(strings.memberContactInfo) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_contact_input")
            )

            OutlinedTextField(
                value = internalNotes,
                onValueChange = { internalNotes = it },
                label = { Text(strings.memberInternalNotes) },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_notes_input")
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
                        val validName = fullName.trim().isNotEmpty()
                        val trimmedEmail = email.trim()
                        val validEmail = trimmedEmail.isEmpty() ||
                            Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()
                        if (!validName) nameError = strings.requiredFieldError
                        if (!validEmail) emailError = strings.invalidEmailError
                        if (validName && validEmail) {
                            onSave(
                                editingMember?.id,
                                fullName,
                                avatarUri,
                                email,
                                phone,
                                contactInfo,
                                internalNotes
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("member_save_button")
                ) {
                    Text(strings.save)
                }
            }
        }
    }
}
