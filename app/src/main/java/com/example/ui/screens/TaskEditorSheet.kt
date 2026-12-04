package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Switch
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
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.ContentItemWithDetails
import com.example.data.model.TaskCategory
import com.example.data.model.TaskOrigin
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.TaskWithDetails

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    editingTask: TaskWithDetails?,
    defaultReminderOffsetMinutes: Int,
    projects: List<ProjectEntity>,
    members: List<TeamMemberEntity>,
    contentItems: List<ContentItemWithDetails>,
    onDismiss: () -> Unit,
    onSave: (
        editingTaskId: String?,
        title: String,
        description: String,
        projectId: String?,
        assignedMemberId: String?,
        contentItemId: String?,
        stageId: String?,
        origin: TaskOrigin,
        category: TaskCategory,
        plannedDateEpochMillis: Long,
        plannedStartTimeMinutes: Int?,
        deadlineDateEpochMillis: Long?,
        deadlineTimeMinutes: Int?,
        priority: TaskPriority,
        status: TaskStatus,
        internalNotes: String,
        reminderEnabled: Boolean,
        reminderOffsetMinutes: Int,
        soundUri: String?,
        soundDisplayName: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val task = editingTask?.task

    var title by remember { mutableStateOf(task?.title.orEmpty()) }
    var description by remember { mutableStateOf(task?.description.orEmpty()) }
    var projectId by remember { mutableStateOf(task?.projectId) }
    var memberId by remember { mutableStateOf(task?.assignedMemberId) }
    var contentItemId by remember { mutableStateOf(task?.contentItemId) }
    var stageId by remember { mutableStateOf(task?.stageId) }
    var origin by remember { mutableStateOf(task?.origin ?: TaskOrigin.ADMIN_ASSIGNED) }
    var category by remember { mutableStateOf(task?.category ?: TaskCategory.PRODUCTION) }
    var priority by remember { mutableStateOf(task?.priority ?: TaskPriority.NORMAL) }
    var status by remember { mutableStateOf(task?.status ?: TaskStatus.PLANNED) }
    var plannedDate by remember { mutableStateOf(task?.plannedDateJalali ?: JalaliDateUtil.currentJalaliString(false)) }
    var plannedTime by remember { mutableStateOf(JalaliDateUtil.formatTimeMinutes(task?.plannedStartTimeMinutes, false)) }
    var deadlineDate by remember { mutableStateOf(task?.deadlineDateJalali ?: plannedDate) }
    var deadlineTime by remember { mutableStateOf(JalaliDateUtil.formatTimeMinutes(task?.deadlineTimeMinutes, false)) }
    var notes by remember { mutableStateOf(task?.internalNotes.orEmpty()) }
    var reminderEnabled by remember { mutableStateOf(task?.reminderEnabled ?: false) }
    var reminderOffset by remember { mutableStateOf(task?.reminderOffsetMinutes ?: defaultReminderOffsetMinutes) }
    var customOffsetStr by remember { mutableStateOf(reminderOffset.toString()) }
    var soundUri by remember { mutableStateOf(task?.soundUri) }
    var soundName by remember { mutableStateOf(task?.soundDisplayName.orEmpty()) }
    var showErrors by remember { mutableStateOf(false) }

    var projectDropdown by remember { mutableStateOf(false) }
    var memberDropdown by remember { mutableStateOf(false) }
    var contentDropdown by remember { mutableStateOf(false) }
    var stageDropdown by remember { mutableStateOf(false) }

    val availableStages = remember(contentItemId, contentItems) {
        contentItems.firstOrNull { it.item.id == contentItemId }?.stages.orEmpty()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(if (editingTask == null) strings.addTaskAction else strings.editTaskTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.taskTitleLabel) },
                    isError = showErrors && title.isBlank(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.taskDescriptionLabel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                // Project dropdown (optional)
                ExposedDropdownMenuBox(
                    expanded = projectDropdown,
                    onExpandedChange = { projectDropdown = !projectDropdown }
                ) {
                    val label = projects.firstOrNull { it.id == projectId }?.name ?: strings.taskNoProjectLabel
                    OutlinedTextField(
                        value = label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.taskProjectLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(projectDropdown) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = projectDropdown,
                        onDismissRequest = { projectDropdown = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.taskNoProjectLabel) },
                            onClick = { projectId = null; projectDropdown = false }
                        )
                        projects.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.name) },
                                onClick = { projectId = p.id; projectDropdown = false }
                            )
                        }
                    }
                }

                // Assignee dropdown (optional)
                ExposedDropdownMenuBox(
                    expanded = memberDropdown,
                    onExpandedChange = { memberDropdown = !memberDropdown }
                ) {
                    val label = members.firstOrNull { it.id == memberId }?.fullName ?: strings.unassignedLabel
                    OutlinedTextField(
                        value = label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.taskAssigneeLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(memberDropdown) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = memberDropdown,
                        onDismissRequest = { memberDropdown = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.unassignedLabel) },
                            onClick = { memberId = null; memberDropdown = false }
                        )
                        members.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m.fullName) },
                                onClick = { memberId = m.id; memberDropdown = false }
                            )
                        }
                    }
                }

                // Optional content item & stage linking
                if (contentItems.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = contentDropdown,
                        onExpandedChange = { contentDropdown = !contentDropdown }
                    ) {
                        val label = contentItems.firstOrNull { it.item.id == contentItemId }?.item?.title ?: strings.noneOption
                        OutlinedTextField(
                            value = label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.taskRelatedContentLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(contentDropdown) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = contentDropdown,
                            onDismissRequest = { contentDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.noneOption) },
                                onClick = {
                                    contentItemId = null
                                    stageId = null
                                    contentDropdown = false
                                }
                            )
                            contentItems.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.item.title} (${c.project.name})") },
                                    onClick = {
                                        contentItemId = c.item.id
                                        if (projectId == null) projectId = c.project.id
                                        stageId = null
                                        contentDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (availableStages.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = stageDropdown,
                        onExpandedChange = { stageDropdown = !stageDropdown }
                    ) {
                        val label = availableStages.firstOrNull { it.stage.id == stageId }?.stage?.stageName ?: strings.noneOption
                        OutlinedTextField(
                            value = label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.taskRelatedStageLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(stageDropdown) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = stageDropdown,
                            onDismissRequest = { stageDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.noneOption) },
                                onClick = { stageId = null; stageDropdown = false }
                            )
                            availableStages.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s.stage.stageName) },
                                    onClick = { stageId = s.stage.id; stageDropdown = false }
                                )
                            }
                        }
                    }
                }

                // Planned Date/Time & Deadline Date/Time
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = plannedDate,
                        onValueChange = { plannedDate = it },
                        label = { Text(strings.taskPlannedDateLabel) },
                        isError = showErrors && JalaliDateUtil.parseJalali(plannedDate) == null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = plannedTime,
                        onValueChange = { plannedTime = it },
                        label = { Text(strings.taskPlannedTimeLabel) },
                        placeholder = { Text(strings.taskTimeHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = deadlineDate,
                        onValueChange = { deadlineDate = it },
                        label = { Text(strings.taskDeadlineDateLabel) },
                        isError = showErrors && deadlineDate.isNotBlank() && JalaliDateUtil.parseJalali(deadlineDate) == null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = deadlineTime,
                        onValueChange = { deadlineTime = it },
                        label = { Text(strings.taskDeadlineTimeLabel) },
                        placeholder = { Text(strings.taskTimeHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(strings.taskCategoryLabel, style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(strings.taskCategoryLabel(cat)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                Text(strings.taskPriorityLabel, style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskPriority.entries) { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(strings.taskPriorityLabel(p)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                Text(strings.taskStatusLabel, style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(strings.taskStatusLabel(st)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                // Local manager-device reminder section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.taskReminderEnableLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        modifier = Modifier.testTag("task_reminder_switch")
                    )
                }
                Text(
                    text = strings.taskReminderManagerDeviceHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (reminderEnabled) {
                    Text(strings.taskReminderOffsetLabel, style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(
                            listOf(
                                15 to strings.reminderOffset15m,
                                30 to strings.reminderOffset30m,
                                60 to strings.reminderOffset1h,
                                90 to strings.reminderOffset90m,
                                120 to strings.reminderOffset2h
                            )
                        ) { (mins, label) ->
                            FilterChip(
                                selected = reminderOffset == mins,
                                onClick = {
                                    reminderOffset = mins
                                    customOffsetStr = mins.toString()
                                },
                                label = { Text(label) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customOffsetStr,
                        onValueChange = {
                            val clean = it.filter { ch -> ch.isDigit() }
                            customOffsetStr = clean
                            clean.toIntOrNull()?.let { v -> reminderOffset = v.coerceAtLeast(1) }
                        },
                        label = { Text(strings.reminderOffsetCustomHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SoundPickerSection(
                        selectedSoundUri = soundUri,
                        selectedSoundName = soundName,
                        onSoundSelected = { uri, name ->
                            soundUri = uri
                            soundName = name
                        }
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.taskNotesLabel) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pEpoch = JalaliDateUtil.parseJalaliToEpochMillis(plannedDate)
                    if (title.isBlank() || pEpoch == null) {
                        showErrors = true
                        return@Button
                    }
                    val dEpoch = if (deadlineDate.isBlank()) {
                        pEpoch
                    } else {
                        JalaliDateUtil.parseJalaliToEpochMillis(deadlineDate) ?: run {
                            showErrors = true
                            return@Button
                        }
                    }
                    val resolvedOrigin = when {
                        stageId != null -> TaskOrigin.PRODUCTION_STAGE
                        projectId == null && memberId == null -> TaskOrigin.ADMIN_INDEPENDENT
                        else -> origin
                    }
                    onSave(
                        task?.id,
                        title,
                        description,
                        projectId,
                        memberId,
                        contentItemId,
                        stageId,
                        resolvedOrigin,
                        category,
                        pEpoch,
                        JalaliDateUtil.parseTimeMinutes(plannedTime),
                        dEpoch,
                        JalaliDateUtil.parseTimeMinutes(deadlineTime),
                        priority,
                        status,
                        notes,
                        reminderEnabled,
                        reminderOffset,
                        soundUri,
                        soundName
                    )
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("save_task_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(strings.cancel)
            }
        }
    )
}
