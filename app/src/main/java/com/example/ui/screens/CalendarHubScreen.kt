package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.ContentItemEntity
import com.example.data.model.AppLanguage
import com.example.data.model.CalendarEventItem
import com.example.data.model.CalendarViewMode
import com.example.data.model.CampaignStatus
import com.example.data.model.ContentStatus
import com.example.data.model.OccasionCategory
import com.example.data.model.OccasionImportance
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioCard
import com.example.ui.viewmodel.CalendarHubTab
import com.example.ui.viewmodel.CalendarSystemUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarHubScreen(
    uiState: CalendarSystemUiState,
    onSelectTab: (CalendarHubTab) -> Unit,
    onViewModeChange: (CalendarViewMode) -> Unit,
    onSelectDate: (com.example.core.util.JalaliDate) -> Unit,
    onNavigatePeriod: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onSelectActiveProject: (String?) -> Unit,
    onSelectActiveEmployee: (String?) -> Unit,
    onMasterProjectFilterChange: (String?) -> Unit,
    onMasterMemberFilterChange: (String?) -> Unit,
    onContentTypeFilterChange: (String?) -> Unit,
    onStageFilterChange: (String?) -> Unit,
    onContentStatusFilterChange: (ContentStatus?) -> Unit,
    onOccasionCategoryFilterChange: (OccasionCategory?) -> Unit,
    onRescheduleContent: (contentId: String, prod: Long?, deliv: Long?, pub: Long?) -> Unit,
    onOpenContentDetail: (String) -> Unit,
    onSyncOccasions: (Int) -> Unit,
    onSaveFeedUrls: (String, String, String) -> Unit,
    onOccasionSearchChange: (String) -> Unit,
    onOccasionYearFilterChange: (Int?) -> Unit,
    onSaveOccasion: (
        editingId: String?,
        titleFa: String,
        titleEn: String,
        jalaliYear: Int,
        jalaliMonth: Int,
        jalaliDay: Int,
        category: OccasionCategory,
        importance: OccasionImportance,
        description: String,
        isHoliday: Boolean,
        isLunar: Boolean,
        isVisible: Boolean,
        notes: String
    ) -> Unit,
    onToggleOccasionVisibility: (String, Boolean) -> Unit,
    onDeleteCustomOccasion: (String) -> Unit,
    onSetProjectOccasionSettings: (String, String, Boolean, Boolean) -> Unit,
    onSaveCampaign: (
        editingId: String?,
        occasionId: String?,
        title: String,
        description: String,
        targetDateEpochMillis: Long,
        status: CampaignStatus,
        projectIds: List<String>,
        notes: String
    ) -> Unit,
    onDeleteCampaign: (String) -> Unit,
    onOpenNewContentForCampaign: (String) -> Unit,
    onOpenTaskDetail: (String) -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onToggleCancelledTasks: () -> Unit = {},
    onTogglePersonalReminders: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var rescheduleTarget by remember { mutableStateOf<ContentItemEntity?>(null) }

    val tabs = listOf(
        CalendarHubTab.MASTER to strings.calendarTabMaster,
        CalendarHubTab.PROJECT to strings.calendarTabProject,
        CalendarHubTab.EMPLOYEE to strings.calendarTabEmployee,
        CalendarHubTab.OCCASIONS to strings.calendarTabOccasions,
        CalendarHubTab.CAMPAIGNS to strings.calendarTabCampaigns
    )

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = tabs.indexOfFirst { it.first == uiState.selectedTab }.coerceAtLeast(0),
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp
        ) {
            tabs.forEach { (tab, title) ->
                Tab(
                    selected = uiState.selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("calendar_tab_${tab.name}")
                )
            }
        }

        when (uiState.selectedTab) {
            CalendarHubTab.MASTER,
            CalendarHubTab.PROJECT,
            CalendarHubTab.EMPLOYEE -> {
                val activeEvents = when (uiState.selectedTab) {
                    CalendarHubTab.MASTER -> uiState.masterEvents
                    CalendarHubTab.PROJECT -> uiState.projectEvents
                    CalendarHubTab.EMPLOYEE -> uiState.employeeEvents
                    else -> emptyList()
                }

                CalendarScheduleBody(
                    uiState = uiState,
                    events = activeEvents,
                    onViewModeChange = onViewModeChange,
                    onSelectDate = onSelectDate,
                    onNavigatePeriod = onNavigatePeriod,
                    onJumpToToday = onJumpToToday,
                    onSelectActiveProject = onSelectActiveProject,
                    onSelectActiveEmployee = onSelectActiveEmployee,
                    onMasterProjectFilterChange = onMasterProjectFilterChange,
                    onMasterMemberFilterChange = onMasterMemberFilterChange,
                    onContentTypeFilterChange = onContentTypeFilterChange,
                    onStageFilterChange = onStageFilterChange,
                    onContentStatusFilterChange = onContentStatusFilterChange,
                    onOccasionCategoryFilterChange = onOccasionCategoryFilterChange,
                    onToggleCancelledTasks = onToggleCancelledTasks,
                    onTogglePersonalReminders = onTogglePersonalReminders,
                    onEventClick = { ev ->
                        when {
                            ev.taskId != null -> onOpenTaskDetail(ev.taskId)
                            ev.reminderId != null -> onOpenReminders()
                            ev.contentId != null -> onOpenContentDetail(ev.contentId)
                            ev.occasionId != null -> onSelectTab(CalendarHubTab.OCCASIONS)
                            ev.campaignId != null -> onSelectTab(CalendarHubTab.CAMPAIGNS)
                        }
                    },
                    onRescheduleClick = { ev ->
                        val item = uiState.contentItems.firstOrNull { it.item.id == ev.contentId }?.item
                        if (item != null) rescheduleTarget = item
                    }
                )
            }
            CalendarHubTab.OCCASIONS -> {
                OccasionsManagementTab(
                    uiState = uiState,
                    onSearchChange = onOccasionSearchChange,
                    onYearFilterChange = onOccasionYearFilterChange,
                    onCategoryFilterChange = onOccasionCategoryFilterChange,
                    onSyncOccasions = onSyncOccasions,
                    onSaveFeedUrls = onSaveFeedUrls,
                    onSaveOccasion = onSaveOccasion,
                    onToggleVisibility = onToggleOccasionVisibility,
                    onDeleteCustomOccasion = onDeleteCustomOccasion,
                    onSetProjectOccasionSettings = onSetProjectOccasionSettings,
                    onCreateCampaignFromOccasion = { occ ->
                        val ts = JalaliDateUtil.toEpochMillis(occ.jalaliYear, occ.jalaliMonth, occ.jalaliDay)
                        val title = if (strings.language == AppLanguage.FA) occ.titleFa else occ.titleEn
                        onSaveCampaign(
                            null,
                            occ.id,
                            title,
                            occ.description,
                            ts,
                            CampaignStatus.PLANNED,
                            emptyList(),
                            ""
                        )
                        onSelectTab(CalendarHubTab.CAMPAIGNS)
                    }
                )
            }
            CalendarHubTab.CAMPAIGNS -> {
                CampaignPlanningTab(
                    uiState = uiState,
                    onSaveCampaign = onSaveCampaign,
                    onDeleteCampaign = onDeleteCampaign,
                    onAddContentToCampaign = onOpenNewContentForCampaign,
                    onOpenContentDetail = onOpenContentDetail
                )
            }
        }
    }

    rescheduleTarget?.let { target ->
        RescheduleContentDialog(
            item = target,
            onDismiss = { rescheduleTarget = null },
            onConfirm = { prod, deliv, pub ->
                onRescheduleContent(target.id, prod, deliv, pub)
                rescheduleTarget = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarScheduleBody(
    uiState: CalendarSystemUiState,
    events: List<CalendarEventItem>,
    onViewModeChange: (CalendarViewMode) -> Unit,
    onSelectDate: (com.example.core.util.JalaliDate) -> Unit,
    onNavigatePeriod: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onSelectActiveProject: (String?) -> Unit,
    onSelectActiveEmployee: (String?) -> Unit,
    onMasterProjectFilterChange: (String?) -> Unit,
    onMasterMemberFilterChange: (String?) -> Unit,
    onContentTypeFilterChange: (String?) -> Unit,
    onStageFilterChange: (String?) -> Unit,
    onContentStatusFilterChange: (ContentStatus?) -> Unit,
    onOccasionCategoryFilterChange: (OccasionCategory?) -> Unit,
    onToggleCancelledTasks: () -> Unit,
    onTogglePersonalReminders: () -> Unit,
    onEventClick: (CalendarEventItem) -> Unit,
    onRescheduleClick: (CalendarEventItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val dayKey = uiState.focusedDate.formatted(false)
    val selectedDayEvents = remember(events, dayKey, uiState.viewMode) {
        if (uiState.viewMode == CalendarViewMode.WEEKLY) {
            val weekKeys = JalaliDateUtil.weekDaysAround(
                uiState.focusedDate.year,
                uiState.focusedDate.month,
                uiState.focusedDate.day
            ).map { it.formatted(false) }.toSet()
            events.filter { it.jalaliDate in weekKeys }
        } else {
            events.filter { it.jalaliDate == dayKey }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calendar_events_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Scope Picker for Project or Employee Calendar
        when (uiState.selectedTab) {
            CalendarHubTab.PROJECT -> {
                item {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        var expanded by remember { mutableStateOf(false) }
                        val selectedName = uiState.projects.firstOrNull {
                            it.project.id == uiState.activeProjectId
                        }?.project?.name ?: strings.noneOption
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded }
                        ) {
                            OutlinedTextField(
                                value = selectedName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.calendarSelectProject) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("project_calendar_picker")
                            )
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                uiState.projects.forEach { pw ->
                                    DropdownMenuItem(
                                        text = { Text("${pw.project.name} (${pw.project.clientName})") },
                                        onClick = {
                                            onSelectActiveProject(pw.project.id)
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            CalendarHubTab.EMPLOYEE -> {
                item {
                    Column(
                        modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        var expanded by remember { mutableStateOf(false) }
                        val selectedMember = uiState.members.firstOrNull {
                            it.id == uiState.activeEmployeeId
                        }?.fullName ?: strings.noneOption
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded }
                        ) {
                            OutlinedTextField(
                                value = selectedMember,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.calendarSelectEmployee) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("employee_calendar_picker")
                            )
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                uiState.members.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m.fullName) },
                                        onClick = {
                                            onSelectActiveEmployee(m.id)
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                        StudioCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Text(
                                text = strings.calendarEmployeeNotePhase03,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            else -> Unit
        }

        // Jalali Calendar Grid / Week / Day Navigator
        item {
            Box(modifier = Modifier.widthIn(max = 920.dp)) {
                JalaliCalendarNavigator(
                    focusedDate = uiState.focusedDate,
                    viewMode = uiState.viewMode,
                    events = events,
                    onSelectDate = onSelectDate,
                    onViewModeChange = onViewModeChange,
                    onNavigatePeriod = onNavigatePeriod,
                    onJumpToToday = onJumpToToday
                )
            }
        }

        // Legend Bar
        item {
            Box(modifier = Modifier.widthIn(max = 920.dp)) {
                CalendarLegendBar()
            }
        }

        // Compact Filters for Master & Project Calendars
        if (uiState.selectedTab == CalendarHubTab.MASTER || uiState.selectedTab == CalendarHubTab.PROJECT) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (uiState.selectedTab == CalendarHubTab.MASTER) {
                            item {
                                FilterChip(
                                    selected = uiState.masterFilterProjectId == null,
                                    onClick = { onMasterProjectFilterChange(null) },
                                    label = { Text("${strings.contentProjectLabel}: ${strings.filterAll}") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                            items(uiState.projects, key = { "mf_p_${it.project.id}" }) { pw ->
                                FilterChip(
                                    selected = uiState.masterFilterProjectId == pw.project.id,
                                    onClick = {
                                        onMasterProjectFilterChange(
                                            if (uiState.masterFilterProjectId == pw.project.id) null else pw.project.id
                                        )
                                    },
                                    label = { Text(pw.project.name) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        item {
                            FilterChip(
                                selected = uiState.masterFilterMemberId == null,
                                onClick = { onMasterMemberFilterChange(null) },
                                label = { Text("${strings.navMembers}: ${strings.filterAll}") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        items(uiState.members, key = { "mf_m_${it.id}" }) { m ->
                            FilterChip(
                                selected = uiState.masterFilterMemberId == m.id,
                                onClick = {
                                    onMasterMemberFilterChange(
                                        if (uiState.masterFilterMemberId == m.id) null else m.id
                                    )
                                },
                                label = { Text(m.fullName) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.contentTypes, key = { "mf_ct_${it.id}" }) { ct ->
                            val typeLabel = if (strings.language == AppLanguage.FA) ct.nameFa else ct.nameEn
                            FilterChip(
                                selected = uiState.filterContentType == typeLabel,
                                onClick = {
                                    onContentTypeFilterChange(
                                        if (uiState.filterContentType == typeLabel) null else typeLabel
                                    )
                                },
                                label = { Text(typeLabel) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        items(
                            listOf(
                                ContentStatus.PLANNED,
                                ContentStatus.IN_PRODUCTION,
                                ContentStatus.AWAITING_PUBLICATION,
                                ContentStatus.PUBLISHED
                            ),
                            key = { "mf_cs_${it.name}" }
                        ) { st ->
                            FilterChip(
                                selected = uiState.filterContentStatus == st,
                                onClick = {
                                    onContentStatusFilterChange(
                                        if (uiState.filterContentStatus == st) null else st
                                    )
                                },
                                label = { Text(strings.contentStatusLabel(st)) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        if (uiState.selectedTab == CalendarHubTab.MASTER) {
                            item {
                                FilterChip(
                                    selected = uiState.showPersonalReminders,
                                    onClick = onTogglePersonalReminders,
                                    label = { Text(strings.navReminders) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                            items(
                                listOf(
                                    OccasionCategory.IRANIAN_OFFICIAL_HOLIDAY,
                                    OccasionCategory.INTERNATIONAL,
                                    OccasionCategory.COMMERCIAL_MARKETING,
                                    OccasionCategory.CUSTOM_ADMIN
                                ),
                                key = { "mf_oc_${it.name}" }
                            ) { cat ->
                                FilterChip(
                                    selected = uiState.filterOccasionCategory == cat,
                                    onClick = {
                                        onOccasionCategoryFilterChange(
                                            if (uiState.filterOccasionCategory == cat) null else cat
                                        )
                                    },
                                    label = { Text(strings.occasionCategoryLabel(cat)) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        item {
                            FilterChip(
                                selected = uiState.showCancelledTasks,
                                onClick = onToggleCancelledTasks,
                                label = { Text(strings.calendarShowCancelledTasksLabel) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            }
        }

        // Day / Week Agenda Header
        item {
            SectionHeader(
                title = strings.formatDigits(dayKey),
                trailingText = strings.formatInt(selectedDayEvents.size),
                modifier = Modifier.widthIn(max = 920.dp)
            )
        }

        if (selectedDayEvents.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    EmptyStateCard(
                        icon = Icons.Outlined.EventBusy,
                        title = strings.calendarNoEventsForDay,
                        subtitle = strings.formatDigits(dayKey)
                    )
                }
            }
        } else {
            items(selectedDayEvents, key = { it.id }) { event ->
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    CalendarEventCard(
                        event = event,
                        onClick = { onEventClick(event) },
                        onRescheduleClick = if (event.contentId != null && uiState.selectedTab == CalendarHubTab.PROJECT) {
                            { onRescheduleClick(event) }
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RescheduleContentDialog(
    item: ContentItemEntity,
    onDismiss: () -> Unit,
    onConfirm: (prod: Long?, deliv: Long?, pub: Long?) -> Unit
) {
    val strings = LocalAppStrings.current
    var prodStr by remember(item) { mutableStateOf(item.plannedProductionJalali.orEmpty()) }
    var delivStr by remember(item) { mutableStateOf(item.plannedDeliveryJalali.orEmpty()) }
    var pubStr by remember(item) { mutableStateOf(item.plannedPublicationJalali.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.calendarRescheduleTitle}: ${item.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = prodStr,
                    onValueChange = { prodStr = it; error = null },
                    label = { Text(strings.plannedProductionDateLabel) },
                    placeholder = { Text(strings.projectDateHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = delivStr,
                    onValueChange = { delivStr = it; error = null },
                    label = { Text(strings.plannedDeliveryDateLabel) },
                    placeholder = { Text(strings.projectDateHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pubStr,
                    onValueChange = { pubStr = it; error = null },
                    label = { Text(strings.plannedPublicationDateLabel) },
                    placeholder = { Text(strings.projectDateHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = if (prodStr.isBlank()) null else JalaliDateUtil.parseJalaliToEpochMillis(prodStr)
                val d = if (delivStr.isBlank()) null else JalaliDateUtil.parseJalaliToEpochMillis(delivStr)
                val pub = if (pubStr.isBlank()) null else JalaliDateUtil.parseJalaliToEpochMillis(pubStr)
                if ((prodStr.isNotBlank() && p == null) ||
                    (delivStr.isNotBlank() && d == null) ||
                    (pubStr.isNotBlank() && pub == null)
                ) {
                    error = strings.invalidJalaliDateError
                } else {
                    onConfirm(p, d, pub)
                }
            }) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
