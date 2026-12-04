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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.util.JalaliDateUtil
import com.example.data.model.AppLanguage
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.TaskWithDetails
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.taskPriorityColor
import com.example.ui.components.taskStatusColor
import com.example.ui.viewmodel.TaskHubTab
import com.example.ui.viewmodel.TasksUiState

@Composable
fun TasksHubScreen(
    uiState: TasksUiState,
    onSelectTab: (TaskHubTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onProjectFilterChange: (String?) -> Unit,
    onMemberFilterChange: (String?) -> Unit,
    onStatusFilterChange: (TaskStatus?) -> Unit,
    onOverdueOnlyChange: (Boolean) -> Unit,
    onPriorityFilterChange: (TaskPriority?) -> Unit,
    onCategoryFilterChange: (TaskCategory?) -> Unit,
    onStageFilterChange: (String?) -> Unit,
    onDateRangeChange: (String, String) -> Unit,
    onClearFilters: () -> Unit,
    onNavigateWeek: (Int) -> Unit,
    onOpenTaskEditor: (TaskWithDetails?) -> Unit,
    onOpenTaskDetail: (String) -> Unit,
    onChangeTaskStatus: (TaskWithDetails, TaskStatus) -> Unit,
    onOpenMessageGenerator: (TaskWithDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isFa = strings.language == AppLanguage.FA

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onOpenTaskEditor(null) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = strings.addTaskAction)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = uiState.selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface,
                edgePadding = 12.dp
            ) {
                listOf(
                    TaskHubTab.TODAY to "${strings.taskTabToday} (${strings.formatInt(uiState.todayTasks.size)})",
                    TaskHubTab.TOMORROW to "${strings.taskTabTomorrow} (${strings.formatInt(uiState.tomorrowTasks.size)})",
                    TaskHubTab.WEEK to strings.taskTabWeek,
                    TaskHubTab.ALL to "${strings.taskTabAll} (${strings.formatInt(uiState.filteredAllTasks.size)})"
                ).forEach { (tab, label) ->
                    Tab(
                        selected = uiState.selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        text = { Text(label) },
                        modifier = Modifier.testTag("tasks_tab_${tab.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("tasks_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (uiState.selectedTab) {
                    TaskHubTab.TODAY -> {
                        item {
                            SectionHeader(
                                title = "${strings.taskTabToday} • ${strings.formatDigits(uiState.todayJalali.formatted(false))}",
                                modifier = Modifier.widthIn(max = 920.dp)
                            )
                        }
                        if (uiState.todayTasks.isEmpty()) {
                            item {
                                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.TaskAlt,
                                        title = strings.taskEmptyToday,
                                        subtitle = strings.taskDatesPreservedHint,
                                        actionLabel = strings.addTaskAction,
                                        onActionClick = { onOpenTaskEditor(null) },
                                        actionTag = "empty_today_add_task"
                                    )
                                }
                            }
                        } else {
                            items(uiState.todayTasks, key = { "today_${it.task.id}" }) { detail ->
                                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                    TaskSummaryCard(
                                        detail = detail,
                                        onClick = { onOpenTaskDetail(detail.task.id) },
                                        onToggleComplete = {
                                            val next = if (detail.task.status == TaskStatus.COMPLETED) {
                                                TaskStatus.PLANNED
                                            } else {
                                                TaskStatus.COMPLETED
                                            }
                                            onChangeTaskStatus(detail, next)
                                        },
                                        onGenerateMessage = { onOpenMessageGenerator(detail) }
                                    )
                                }
                            }
                        }
                    }

                    TaskHubTab.TOMORROW -> {
                        item {
                            SectionHeader(
                                title = "${strings.taskTabTomorrow} • ${strings.formatDigits(uiState.tomorrowJalali.formatted(false))}",
                                modifier = Modifier.widthIn(max = 920.dp)
                            )
                        }
                        if (uiState.tomorrowTasks.isEmpty()) {
                            item {
                                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.Schedule,
                                        title = strings.taskEmptyTomorrow,
                                        subtitle = strings.taskDatesPreservedHint,
                                        actionLabel = strings.addTaskAction,
                                        onActionClick = { onOpenTaskEditor(null) },
                                        actionTag = "empty_tomorrow_add_task"
                                    )
                                }
                            }
                        } else {
                            items(uiState.tomorrowTasks, key = { "tmrw_${it.task.id}" }) { detail ->
                                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                    TaskSummaryCard(
                                        detail = detail,
                                        onClick = { onOpenTaskDetail(detail.task.id) },
                                        onToggleComplete = {
                                            val next = if (detail.task.status == TaskStatus.COMPLETED) {
                                                TaskStatus.PLANNED
                                            } else {
                                                TaskStatus.COMPLETED
                                            }
                                            onChangeTaskStatus(detail, next)
                                        },
                                        onGenerateMessage = { onOpenMessageGenerator(detail) }
                                    )
                                }
                            }
                        }
                    }

                    TaskHubTab.WEEK -> {
                        item {
                            Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                StudioCard(contentPadding = PaddingValues(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = { onNavigateWeek(-1) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("task_week_prev_btn")
                                        ) {
                                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, null)
                                            Text(strings.taskWeekPrev)
                                        }
                                        TextButton(
                                            onClick = { onNavigateWeek(0) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text(strings.calendarTodayButton)
                                        }
                                        TextButton(
                                            onClick = { onNavigateWeek(1) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("task_week_next_btn")
                                        ) {
                                            Text(strings.taskWeekNext)
                                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null)
                                        }
                                    }
                                }
                            }
                        }
                        items(uiState.weekDays, key = { "wk_${it.date.formatted(false)}" }) { dayBucket ->
                            val satIdx = JalaliDateUtil.dayOfWeekSaturdayFirst(
                                dayBucket.date.year,
                                dayBucket.date.month,
                                dayBucket.date.day
                            )
                            val weekdayLabel = JalaliDateUtil.weekdayName(satIdx, isFa, short = false)
                            Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                StudioCard(
                                    containerColor = if (dayBucket.isToday) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$weekdayLabel • ${strings.formatDigits(dayBucket.date.formatted(false))}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (dayBucket.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        StatusPill(
                                            label = strings.formatInt(dayBucket.tasks.size),
                                            accentColor = if (dayBucket.tasks.isEmpty()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (dayBucket.tasks.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            dayBucket.tasks.forEach { taskDetail ->
                                                TaskSummaryCard(
                                                    detail = taskDetail,
                                                    onClick = { onOpenTaskDetail(taskDetail.task.id) },
                                                    onToggleComplete = {
                                                        val next = if (taskDetail.task.status == TaskStatus.COMPLETED) {
                                                            TaskStatus.PLANNED
                                                        } else {
                                                            TaskStatus.COMPLETED
                                                        }
                                                        onChangeTaskStatus(taskDetail, next)
                                                    },
                                                    onGenerateMessage = { onOpenMessageGenerator(taskDetail) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    TaskHubTab.ALL -> {
                        item {
                            Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                TaskAllFiltersPanel(
                                    uiState = uiState,
                                    onSearchQueryChange = onSearchQueryChange,
                                    onProjectFilterChange = onProjectFilterChange,
                                    onMemberFilterChange = onMemberFilterChange,
                                    onStatusFilterChange = onStatusFilterChange,
                                    onOverdueOnlyChange = onOverdueOnlyChange,
                                    onPriorityFilterChange = onPriorityFilterChange,
                                    onCategoryFilterChange = onCategoryFilterChange,
                                    onStageFilterChange = onStageFilterChange,
                                    onDateRangeChange = onDateRangeChange,
                                    onClearFilters = onClearFilters
                                )
                            }
                        }
                        if (uiState.filteredAllTasks.isEmpty()) {
                            item {
                                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.TaskAlt,
                                        title = strings.taskEmptyAll,
                                        subtitle = strings.noResultsSubtitle,
                                        actionLabel = strings.addTaskAction,
                                        onActionClick = { onOpenTaskEditor(null) },
                                        actionTag = "empty_all_add_task"
                                    )
                                }
                            }
                        } else {
                            items(uiState.filteredAllTasks, key = { "all_${it.task.id}" }) { detail ->
                                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                    TaskSummaryCard(
                                        detail = detail,
                                        onClick = { onOpenTaskDetail(detail.task.id) },
                                        onToggleComplete = {
                                            val next = if (detail.task.status == TaskStatus.COMPLETED) {
                                                TaskStatus.PLANNED
                                            } else {
                                                TaskStatus.COMPLETED
                                            }
                                            onChangeTaskStatus(detail, next)
                                        },
                                        onGenerateMessage = { onOpenMessageGenerator(detail) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TaskSummaryCard(
    detail: TaskWithDetails,
    onClick: () -> Unit,
    onToggleComplete: () -> Unit,
    onGenerateMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val task = detail.task
    val isFa = strings.language == AppLanguage.FA
    val plannedTime = JalaliDateUtil.formatTimeMinutes(task.plannedStartTimeMinutes, isFa)
    val deadlineTime = JalaliDateUtil.formatTimeMinutes(task.deadlineTimeMinutes, isFa)

    StudioCard(
        modifier = modifier.testTag("task_card_${task.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (task.status == TaskStatus.COMPLETED) TextDecoration.LineThrough else TextDecoration.None
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.Person, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = detail.assignedMember?.fullName ?: strings.unassignedLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.FolderOpen, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = detail.project?.name ?: strings.taskNoProjectLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                detail.stage?.let { st ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.MovieCreation, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = st.stageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                val scheduleText = buildString {
                    if (plannedTime.isNotBlank()) append("$plannedTime → ")
                    append(strings.formatDigits(detail.effectiveDueDateJalali))
                    if (deadlineTime.isNotBlank()) append(" $deadlineTime")
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.Schedule, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = scheduleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (task.reminderEnabled) {
                        Icon(Icons.Outlined.NotificationsActive, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Row {
                IconButton(
                    onClick = onGenerateMessage,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("task_msg_btn_${task.id}")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Message, contentDescription = strings.taskActionGenerateMessage)
                }
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("task_toggle_btn_${task.id}")
                ) {
                    Icon(
                        imageVector = if (task.status == TaskStatus.COMPLETED) Icons.Outlined.Replay else Icons.Outlined.CheckCircle,
                        contentDescription = if (task.status == TaskStatus.COMPLETED) strings.taskActionReopen else strings.taskActionComplete,
                        tint = if (task.status == TaskStatus.COMPLETED) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                StatusPill(
                    label = strings.taskStatusLabel(task.status),
                    accentColor = taskStatusColor(task.status, detail.isOverdue)
                )
            }
            item {
                StatusPill(
                    label = strings.taskPriorityLabel(task.priority),
                    accentColor = taskPriorityColor(task.priority)
                )
            }
            if (detail.isOverdue) {
                item {
                    val overdueText = if (detail.overdueDays > 0) {
                        strings.taskOverdueDaysFormat.format(strings.formatInt(detail.overdueDays))
                    } else {
                        strings.taskOverdueTodayLabel
                    }
                    StatusPill(
                        label = "${strings.taskOverdueBadge}: $overdueText",
                        accentColor = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskAllFiltersPanel(
    uiState: TasksUiState,
    onSearchQueryChange: (String) -> Unit,
    onProjectFilterChange: (String?) -> Unit,
    onMemberFilterChange: (String?) -> Unit,
    onStatusFilterChange: (TaskStatus?) -> Unit,
    onOverdueOnlyChange: (Boolean) -> Unit,
    onPriorityFilterChange: (TaskPriority?) -> Unit,
    onCategoryFilterChange: (TaskCategory?) -> Unit,
    onStageFilterChange: (String?) -> Unit,
    onDateRangeChange: (String, String) -> Unit,
    onClearFilters: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = strings.close)
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("tasks_search_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = uiState.overdueOnly,
                    onClick = { onOverdueOnlyChange(!uiState.overdueOnly) },
                    label = { Text(strings.taskFilterOverdueOnly) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("filter_overdue_chip")
                )
            }
            item {
                FilterChip(
                    selected = uiState.statusFilter == null && !uiState.overdueOnly &&
                        uiState.projectFilterId == null && uiState.memberFilterId == null &&
                        uiState.priorityFilter == null && uiState.categoryFilter == null &&
                        uiState.stageFilterName == null,
                    onClick = onClearFilters,
                    label = { Text(strings.filterAll) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
            items(
                listOf(
                    TaskStatus.NOT_STARTED,
                    TaskStatus.PLANNED,
                    TaskStatus.IN_PROGRESS,
                    TaskStatus.WAITING_FOR_REVIEW,
                    TaskStatus.COMPLETED,
                    TaskStatus.CANCELLED
                )
            ) { st ->
                FilterChip(
                    selected = uiState.statusFilter == st,
                    onClick = { onStatusFilterChange(if (uiState.statusFilter == st) null else st) },
                    label = { Text(strings.taskStatusLabel(st)) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TaskPriority.entries) { pr ->
                FilterChip(
                    selected = uiState.priorityFilter == pr,
                    onClick = { onPriorityFilterChange(if (uiState.priorityFilter == pr) null else pr) },
                    label = { Text("${strings.taskPriorityLabel}: ${strings.taskPriorityLabel(pr)}") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
            items(TaskCategory.entries) { cat ->
                FilterChip(
                    selected = uiState.categoryFilter == cat,
                    onClick = { onCategoryFilterChange(if (uiState.categoryFilter == cat) null else cat) },
                    label = { Text(strings.taskCategoryLabel(cat)) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }

        if (uiState.projects.isNotEmpty() || uiState.members.isNotEmpty() || uiState.availableStageNames.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(uiState.projects) { proj ->
                    FilterChip(
                        selected = uiState.projectFilterId == proj.id,
                        onClick = { onProjectFilterChange(if (uiState.projectFilterId == proj.id) null else proj.id) },
                        label = { Text(proj.name) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
                items(uiState.members) { mem ->
                    FilterChip(
                        selected = uiState.memberFilterId == mem.id,
                        onClick = { onMemberFilterChange(if (uiState.memberFilterId == mem.id) null else mem.id) },
                        label = { Text(mem.fullName) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
                items(uiState.availableStageNames) { stg ->
                    FilterChip(
                        selected = uiState.stageFilterName == stg,
                        onClick = { onStageFilterChange(if (uiState.stageFilterName == stg) null else stg) },
                        label = { Text(stg) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = uiState.dateRangeFromJalali,
                onValueChange = { onDateRangeChange(it, uiState.dateRangeToJalali) },
                label = { Text(strings.taskFilterDateRangeFrom) },
                placeholder = { Text(strings.projectDateHint) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = uiState.dateRangeToJalali,
                onValueChange = { onDateRangeChange(uiState.dateRangeFromJalali, it) },
                label = { Text(strings.taskFilterDateRangeTo) },
                placeholder = { Text(strings.projectDateHint) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
