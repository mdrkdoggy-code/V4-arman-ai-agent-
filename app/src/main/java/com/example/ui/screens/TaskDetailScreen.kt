package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.data.local.entity.TaskCompletionHistoryEntity
import com.example.data.model.AppLanguage
import com.example.data.model.TaskStatus
import com.example.data.model.TaskWithDetails
import com.example.ui.components.ArmanConfirmDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.taskPriorityColor
import com.example.ui.components.taskStatusColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    taskDetail: TaskWithDetails?,
    history: List<TaskCompletionHistoryEntity>,
    onBack: () -> Unit,
    onEditTask: (TaskWithDetails) -> Unit,
    onChangeStatus: (TaskWithDetails, TaskStatus) -> Unit,
    onReschedule: (
        TaskWithDetails,
        plannedEpoch: Long,
        plannedTimeMins: Int?,
        deadlineEpoch: Long?,
        deadlineTimeMins: Int?
    ) -> Unit,
    onGenerateMessage: (TaskWithDetails) -> Unit,
    onDeleteTask: (String) -> Unit,
    onPrepareFinancialDraft: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val isFa = strings.language == AppLanguage.FA
    var showRescheduleDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.taskDetailTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    if (taskDetail != null) {
                        IconButton(
                            onClick = { onEditTask(taskDetail) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_task_btn")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = strings.edit)
                        }
                        if (!taskDetail.task.id.startsWith("stage_virtual_")) {
                            IconButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_task_btn")
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        if (taskDetail == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(strings.loadingText, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }

        val task = taskDetail.task

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("task_detail_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Summary & metadata
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard {
                        Text(task.title, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                label = strings.taskStatusLabel(task.status),
                                accentColor = taskStatusColor(task.status, taskDetail.isOverdue)
                            )
                            StatusPill(
                                label = strings.taskPriorityLabel(task.priority),
                                accentColor = taskPriorityColor(task.priority)
                            )
                            if (taskDetail.isOverdue) {
                                StatusPill(
                                    label = strings.taskOverdueBadge,
                                    accentColor = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        if (task.description.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = task.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        InfoLine(strings.taskOriginLabel, strings.taskOriginLabel(task.origin))
                        InfoLine(strings.taskCategoryLabel, strings.taskCategoryLabel(task.category))
                        InfoLine(strings.taskProjectLabel, taskDetail.project?.name ?: strings.taskNoProjectLabel)
                        InfoLine(strings.taskAssigneeLabel, taskDetail.assignedMember?.fullName ?: strings.unassignedLabel)
                        taskDetail.contentItem?.let { InfoLine(strings.taskRelatedContentLabel, it.title) }
                        taskDetail.stage?.let { InfoLine(strings.taskRelatedStageLabel, it.stageName) }
                        if (task.internalNotes.isNotBlank()) {
                            InfoLine(strings.taskNotesLabel, task.internalNotes)
                        }
                        if (task.status != TaskStatus.COMPLETED && task.approvedAtEpochMillis != null) {
                            Spacer(Modifier.height(10.dp))
                            StudioCard(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                contentPadding = PaddingValues(10.dp),
                                modifier = Modifier.testTag("task_reopened_finance_warning")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    Text(strings.taskReopenedFinanceWarning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            // Schedule vs Actual dates (never overwritten!)
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard {
                        Text(strings.taskDatesPreservedHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        val pTime = JalaliDateUtil.formatTimeMinutes(task.plannedStartTimeMinutes, isFa)
                        val dTime = JalaliDateUtil.formatTimeMinutes(task.deadlineTimeMinutes, isFa)
                        val aTime = JalaliDateUtil.formatTimeMinutes(task.actualCompletionTimeMinutes, isFa)
                        InfoLine(
                            strings.taskPlannedDateLabel,
                            strings.formatDigits(task.plannedDateJalali) + if (pTime.isNotBlank()) " $pTime" else ""
                        )
                        InfoLine(
                            strings.taskDeadlineDateLabel,
                            strings.formatDigits(taskDetail.effectiveDueDateJalali) + if (dTime.isNotBlank()) " $dTime" else ""
                        )
                        InfoLine(
                            strings.taskActualCompletionDateLabel,
                            task.actualCompletionJalali?.let {
                                strings.formatDigits(it) + if (aTime.isNotBlank()) " $aTime" else ""
                            } ?: "—"
                        )
                        InfoLine(
                            strings.taskReminderEnableLabel,
                            if (task.reminderEnabled) {
                                "${strings.confirm} (${strings.formatInt(task.reminderOffsetMinutes)}m)"
                            } else {
                                strings.noneOption
                            }
                        )
                    }
                }
            }

            // Lifecycle action controls
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (task.status != TaskStatus.COMPLETED) {
                                Button(
                                    onClick = { onChangeStatus(taskDetail, TaskStatus.COMPLETED) },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("complete_task_btn")
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, null, Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.taskActionComplete)
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = { onChangeStatus(taskDetail, TaskStatus.PLANNED) },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("reopen_task_btn")
                                ) {
                                    Icon(Icons.Outlined.Replay, null, Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.taskActionReopen)
                                }
                                if (onPrepareFinancialDraft != null &&
                                    task.assignedMemberId != null &&
                                    !task.id.startsWith("stage_virtual_")
                                ) {
                                    OutlinedButton(
                                        onClick = { onPrepareFinancialDraft(task.id) },
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("task_prepare_financial_draft_button")
                                    ) {
                                        Icon(Icons.Outlined.Payments, null, Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(strings.prepareFinancialDraftAction)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (task.status == TaskStatus.NOT_STARTED || task.status == TaskStatus.PLANNED) {
                                    OutlinedButton(
                                        onClick = { onChangeStatus(taskDetail, TaskStatus.IN_PROGRESS) },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.PlayArrow, null, Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(strings.taskActionStartWork, maxLines = 1)
                                    }
                                }
                                if (task.status == TaskStatus.IN_PROGRESS || task.status == TaskStatus.PLANNED) {
                                    OutlinedButton(
                                        onClick = { onChangeStatus(taskDetail, TaskStatus.WAITING_FOR_REVIEW) },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.RateReview, null, Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(strings.taskActionSendForReview, maxLines = 1)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { showRescheduleDialog = true },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("reschedule_task_btn")
                                ) {
                                    Icon(Icons.Outlined.Schedule, null, Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(strings.taskActionReschedule)
                                }
                                OutlinedButton(
                                    onClick = { onGenerateMessage(taskDetail) },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("detail_generate_msg_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.Message, null, Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(strings.taskActionGenerateMessage, maxLines = 1)
                                }
                            }

                            if (task.status != TaskStatus.CANCELLED) {
                                TextButton(
                                    onClick = { onChangeStatus(taskDetail, TaskStatus.CANCELLED) },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cancel_task_btn")
                                ) {
                                    Text(strings.taskActionCancel, color = MaterialTheme.colorScheme.error)
                                }
                            } else {
                                TextButton(
                                    onClick = { onChangeStatus(taskDetail, TaskStatus.PLANNED) },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                                ) {
                                    Text(strings.taskActionReopen)
                                }
                            }
                        }
                    }
                }
            }

            // Audit history
            item {
                SectionHeader(title = strings.taskHistoryTitle, modifier = Modifier.widthIn(max = 920.dp))
            }
            items(history, key = { it.id }) { entry ->
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        val timeText = JalaliDateUtil.formatTimeMinutes(entry.changedTimeMinutes, isFa)
                        Text(
                            text = "${strings.taskStatusLabel(entry.previousStatus)} → ${strings.taskStatusLabel(entry.newStatus)}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = strings.formatDigits(entry.changedAtJalali) + if (timeText.isNotBlank()) " • $timeText" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showRescheduleDialog && taskDetail != null) {
        RescheduleTaskDialog(
            taskDetail = taskDetail,
            onDismiss = { showRescheduleDialog = false },
            onConfirm = { pEpoch, pMins, dEpoch, dMins ->
                onReschedule(taskDetail, pEpoch, pMins, dEpoch, dMins)
                showRescheduleDialog = false
            }
        )
    }

    if (showDeleteConfirm && taskDetail != null) {
        ArmanConfirmDialog(
            title = strings.confirmDeleteTaskTitle,
            message = strings.confirmDeleteTaskMessage,
            confirmLabel = strings.delete,
            dismissLabel = strings.cancel,
            isDestructive = true,
            confirmTag = "confirm_delete_task_btn",
            onConfirm = {
                onDeleteTask(taskDetail.task.id)
                showDeleteConfirm = false
                onBack()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun RescheduleTaskDialog(
    taskDetail: TaskWithDetails,
    onDismiss: () -> Unit,
    onConfirm: (plannedEpoch: Long, plannedMins: Int?, deadlineEpoch: Long?, deadlineMins: Int?) -> Unit
) {
    val strings = LocalAppStrings.current
    val task = taskDetail.task
    var plannedDate by remember { mutableStateOf(task.plannedDateJalali) }
    var plannedTime by remember { mutableStateOf(JalaliDateUtil.formatTimeMinutes(task.plannedStartTimeMinutes, false)) }
    var deadlineDate by remember { mutableStateOf(taskDetail.effectiveDueDateJalali) }
    var deadlineTime by remember { mutableStateOf(JalaliDateUtil.formatTimeMinutes(task.deadlineTimeMinutes, false)) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(strings.taskActionReschedule) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = plannedDate,
                        onValueChange = { plannedDate = it },
                        label = { Text(strings.taskPlannedDateLabel) },
                        isError = showError && JalaliDateUtil.parseJalali(plannedDate) == null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = plannedTime,
                        onValueChange = { plannedTime = it },
                        label = { Text(strings.taskPlannedTimeLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = deadlineDate,
                        onValueChange = { deadlineDate = it },
                        label = { Text(strings.taskDeadlineDateLabel) },
                        isError = showError && JalaliDateUtil.parseJalali(deadlineDate) == null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = deadlineTime,
                        onValueChange = { deadlineTime = it },
                        label = { Text(strings.taskDeadlineTimeLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pEpoch = JalaliDateUtil.parseJalaliToEpochMillis(plannedDate)
                    val dEpoch = JalaliDateUtil.parseJalaliToEpochMillis(deadlineDate)
                    if (pEpoch == null || dEpoch == null) {
                        showError = true
                        return@Button
                    }
                    onConfirm(
                        pEpoch,
                        JalaliDateUtil.parseTimeMinutes(plannedTime),
                        dEpoch,
                        JalaliDateUtil.parseTimeMinutes(deadlineTime)
                    )
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
