package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.local.entity.LocalReminderEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.model.AppLanguage
import com.example.data.model.RecurrenceType
import com.example.data.model.ReminderWithDetails
import com.example.data.model.TaskPriority
import com.example.service.notification.SoundManager
import com.example.service.notification.SoundPreviewPlayer
import com.example.ui.components.ArmanConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.taskPriorityColor
import com.example.ui.viewmodel.RemindersTab
import com.example.ui.viewmodel.RemindersUiState

@Composable
fun RemindersScreen(
    uiState: RemindersUiState,
    onSelectTab: (RemindersTab) -> Unit,
    onOpenEditor: (LocalReminderEntity?) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onSnooze: (String, Int) -> Unit,
    onToggleCompleted: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var deletingId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onOpenEditor(null) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_reminder_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = strings.addReminderAction)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = uiState.selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = uiState.selectedTab == RemindersTab.UPCOMING,
                    onClick = { onSelectTab(RemindersTab.UPCOMING) },
                    text = {
                        Text("${strings.remindersTabUpcoming} (${strings.formatInt(uiState.upcomingReminders.size)})")
                    },
                    modifier = Modifier.testTag("reminders_tab_upcoming")
                )
                Tab(
                    selected = uiState.selectedTab == RemindersTab.COMPLETED,
                    onClick = { onSelectTab(RemindersTab.COMPLETED) },
                    text = {
                        Text("${strings.remindersTabCompleted} (${strings.formatInt(uiState.completedReminders.size)})")
                    },
                    modifier = Modifier.testTag("reminders_tab_completed")
                )
            }

            val list = if (uiState.selectedTab == RemindersTab.UPCOMING) {
                uiState.upcomingReminders
            } else {
                uiState.completedReminders
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("reminders_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (list.isEmpty()) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 920.dp)) {
                            EmptyStateCard(
                                icon = Icons.Outlined.NotificationsActive,
                                title = strings.emptyRemindersTitle,
                                subtitle = strings.emptyRemindersSubtitle,
                                actionLabel = strings.addReminderAction,
                                onActionClick = { onOpenEditor(null) },
                                actionTag = "empty_add_reminder_button"
                            )
                        }
                    }
                } else {
                    items(list, key = { it.reminder.id }) { detail ->
                        Box(modifier = Modifier.widthIn(max = 920.dp)) {
                            ReminderItemCard(
                                detail = detail,
                                onToggleEnabled = { onToggleEnabled(detail.reminder.id, it) },
                                onSnooze = { mins -> onSnooze(detail.reminder.id, mins) },
                                onToggleCompleted = { onToggleCompleted(detail.reminder.id) },
                                onEdit = { onOpenEditor(detail.reminder) },
                                onDelete = { deletingId = detail.reminder.id }
                            )
                        }
                    }
                }
            }
        }
    }

    deletingId?.let { id ->
        ArmanConfirmDialog(
            title = strings.delete,
            message = strings.confirmDeleteTaskMessage,
            confirmLabel = strings.delete,
            dismissLabel = strings.cancel,
            isDestructive = true,
            confirmTag = "confirm_delete_reminder",
            onConfirm = {
                onDeleteReminder(id)
                deletingId = null
            },
            onDismiss = { deletingId = null }
        )
    }
}

@Composable
private fun ReminderItemCard(
    detail: ReminderWithDetails,
    onToggleEnabled: (Boolean) -> Unit,
    onSnooze: (Int) -> Unit,
    onToggleCompleted: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val rem = detail.reminder
    val isFa = strings.language == AppLanguage.FA
    val timeText = JalaliDateUtil.formatTimeMinutes(rem.triggerTimeMinutes, isFa)

    StudioCard(
        containerColor = if (rem.isCompleted) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surface
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onToggleCompleted,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_reminder_done_${rem.id}")
            ) {
                Icon(
                    imageVector = if (rem.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = strings.taskActionComplete,
                    tint = if (rem.isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rem.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (rem.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                val dateLabel = buildString {
                    append(strings.formatDigits(rem.triggerDateJalali))
                    if (timeText.isNotBlank()) append(" • $timeText")
                }
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (!rem.isCompleted) {
                Switch(
                    checked = rem.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("reminder_switch_${rem.id}")
                )
            }
        }

        if (rem.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = rem.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                StatusPill(
                    label = strings.taskPriorityLabel(rem.priority),
                    accentColor = taskPriorityColor(rem.priority)
                )
            }
            if (rem.repeatType != RecurrenceType.NONE) {
                item {
                    StatusPill(
                        label = strings.recurrenceLabel(rem.repeatType),
                        accentColor = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            detail.project?.let { proj ->
                item {
                    StatusPill(label = proj.name, accentColor = MaterialTheme.colorScheme.primary)
                }
            }
            detail.occasion?.let { occ ->
                item {
                    StatusPill(
                        label = if (isFa) occ.titleFa else occ.titleEn.ifBlank { occ.titleFa },
                        accentColor = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        if (rem.soundDisplayName.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.AudioFile, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = rem.soundDisplayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!rem.isCompleted) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Snooze, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    FilterChip(
                        selected = false,
                        onClick = { onSnooze(10) },
                        label = { Text(strings.snooze10m) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onSnooze(30) },
                        label = { Text(strings.snooze30m) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onSnooze(60) },
                        label = { Text(strings.snooze1h) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.Edit, contentDescription = strings.edit)
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderEditorSheet(
    editingReminder: LocalReminderEntity?,
    projects: List<ProjectEntity>,
    occasions: List<CalendarOccasionEntity>,
    onDismiss: () -> Unit,
    onSave: (
        editingId: String?,
        title: String,
        description: String,
        dateEpochMillis: Long,
        timeMinutes: Int?,
        isEnabled: Boolean,
        repeatType: RecurrenceType,
        weekdaysMask: Int,
        intervalDays: Int,
        priority: TaskPriority,
        soundUri: String?,
        soundDisplayName: String,
        projectId: String?,
        occasionId: String?,
        notes: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val isFa = strings.language == AppLanguage.FA

    var title by remember { mutableStateOf(editingReminder?.title.orEmpty()) }
    var description by remember { mutableStateOf(editingReminder?.description.orEmpty()) }
    var dateJalali by remember {
        mutableStateOf(editingReminder?.triggerDateJalali ?: JalaliDateUtil.currentJalaliString(false))
    }
    var timeStr by remember {
        mutableStateOf(JalaliDateUtil.formatTimeMinutes(editingReminder?.triggerTimeMinutes ?: 540, false))
    }
    var isEnabled by remember { mutableStateOf(editingReminder?.isEnabled ?: true) }
    var repeatType by remember { mutableStateOf(editingReminder?.repeatType ?: RecurrenceType.NONE) }
    var weekdaysMask by remember { mutableStateOf(editingReminder?.repeatWeekdaysMask ?: 0) }
    var intervalDays by remember { mutableStateOf((editingReminder?.repeatIntervalDays ?: 1).toString()) }
    var priority by remember { mutableStateOf(editingReminder?.priority ?: TaskPriority.NORMAL) }
    var soundUri by remember { mutableStateOf(editingReminder?.soundUri) }
    var soundName by remember { mutableStateOf(editingReminder?.soundDisplayName.orEmpty()) }
    var projectId by remember { mutableStateOf(editingReminder?.projectId) }
    var occasionId by remember { mutableStateOf(editingReminder?.occasionId) }
    var notes by remember { mutableStateOf(editingReminder?.notes.orEmpty()) }
    var showErrors by remember { mutableStateOf(false) }

    var projectMenuExpanded by remember { mutableStateOf(false) }
    var occasionMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(if (editingReminder == null) strings.addReminderAction else strings.editReminderTitle)
        },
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
                    modifier = Modifier.fillMaxWidth().testTag("reminder_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.taskDescriptionLabel) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateJalali,
                        onValueChange = { dateJalali = it },
                        label = { Text(strings.reminderDateLabel) },
                        placeholder = { Text(strings.projectDateHint) },
                        isError = showErrors && JalaliDateUtil.parseJalali(dateJalali) == null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = timeStr,
                        onValueChange = { timeStr = it },
                        label = { Text(strings.reminderTimeOptionalLabel) },
                        placeholder = { Text(strings.taskTimeHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.reminderEnabledLabel, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isEnabled, onCheckedChange = { isEnabled = it })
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

                Text(strings.checklistRecurrenceLabel, style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RecurrenceType.entries) { rec ->
                        FilterChip(
                            selected = repeatType == rec,
                            onClick = { repeatType = rec },
                            label = { Text(strings.recurrenceLabel(rec)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                if (repeatType == RecurrenceType.SELECTED_WEEKDAYS) {
                    WeekdaysMaskSelector(
                        mask = weekdaysMask,
                        onMaskChange = { weekdaysMask = it }
                    )
                } else if (repeatType == RecurrenceType.CUSTOM_DAYS) {
                    OutlinedTextField(
                        value = intervalDays,
                        onValueChange = { intervalDays = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.checklistIntervalDaysLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = projectMenuExpanded,
                    onExpandedChange = { projectMenuExpanded = !projectMenuExpanded }
                ) {
                    val selectedProj = projects.firstOrNull { it.id == projectId }?.name ?: strings.noneOption
                    OutlinedTextField(
                        value = selectedProj,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.taskProjectLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(projectMenuExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = projectMenuExpanded,
                        onDismissRequest = { projectMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.noneOption) },
                            onClick = { projectId = null; projectMenuExpanded = false }
                        )
                        projects.forEach { proj ->
                            DropdownMenuItem(
                                text = { Text(proj.name) },
                                onClick = { projectId = proj.id; projectMenuExpanded = false }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = occasionMenuExpanded,
                    onExpandedChange = { occasionMenuExpanded = !occasionMenuExpanded }
                ) {
                    val selectedOcc = occasions.firstOrNull { it.id == occasionId }?.let {
                        if (isFa) it.titleFa else it.titleEn.ifBlank { it.titleFa }
                    } ?: strings.noneOption
                    OutlinedTextField(
                        value = selectedOcc,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.reminderOccasionOptionalLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(occasionMenuExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = occasionMenuExpanded,
                        onDismissRequest = { occasionMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.noneOption) },
                            onClick = { occasionId = null; occasionMenuExpanded = false }
                        )
                        occasions.take(40).forEach { occ ->
                            val label = if (isFa) occ.titleFa else occ.titleEn.ifBlank { occ.titleFa }
                            val occDate = "%04d/%02d/%02d".format(occ.jalaliYear, occ.jalaliMonth, occ.jalaliDay)
                            DropdownMenuItem(
                                text = { Text("$label (${strings.formatDigits(occDate)})") },
                                onClick = { occasionId = occ.id; occasionMenuExpanded = false }
                            )
                        }
                    }
                }

                SoundPickerSection(
                    selectedSoundUri = soundUri,
                    selectedSoundName = soundName,
                    onSoundSelected = { uri, name ->
                        soundUri = uri
                        soundName = name
                    }
                )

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
                    val parsedDate = JalaliDateUtil.parseJalaliToEpochMillis(dateJalali)
                    if (title.isBlank() || parsedDate == null) {
                        showErrors = true
                        return@Button
                    }
                    val mins = JalaliDateUtil.parseTimeMinutes(timeStr)
                    onSave(
                        editingReminder?.id,
                        title,
                        description,
                        parsedDate,
                        mins,
                        isEnabled,
                        repeatType,
                        weekdaysMask,
                        intervalDays.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                        priority,
                        soundUri,
                        soundName,
                        projectId,
                        occasionId,
                        notes
                    )
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("save_reminder_button")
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

@Composable
fun WeekdaysMaskSelector(
    mask: Int,
    onMaskChange: (Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val isFa = strings.language == AppLanguage.FA
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(strings.checklistWeekdaysLabel, style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(7) { satIndex ->
                val bit = 1 shl satIndex
                val selected = (mask and bit) != 0
                FilterChip(
                    selected = selected,
                    onClick = {
                        onMaskChange(if (selected) mask and bit.inv() else mask or bit)
                    },
                    label = { Text(JalaliDateUtil.weekdayName(satIndex, isFa, short = true)) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }
    }
}

@Composable
fun SoundPickerSection(
    selectedSoundUri: String?,
    selectedSoundName: String,
    onSoundSelected: (uri: String?, displayName: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val previewPlayer = remember(context) { SoundPreviewPlayer(context) }
    var isPlaying by remember { mutableStateOf(false) }
    var previewError by remember { mutableStateOf(false) }

    val isMissingUri = remember(selectedSoundUri) {
        !selectedSoundUri.isNullOrBlank() && !SoundManager.isSoundUriReadable(context, selectedSoundUri)
    }

    DisposableEffect(Unit) {
        onDispose { previewPlayer.stop() }
    }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            SoundManager.takePersistableReadPermission(context, uri)
            val resolvedName = SoundManager.resolveSoundDisplayName(context, uri.toString())
            onSoundSelected(uri.toString(), resolvedName)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(strings.soundSectionLabel, style = MaterialTheme.typography.labelLarge)
            Text(
                text = selectedSoundName.ifBlank { strings.soundDefaultSystem },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (isMissingUri) {
                Text(
                    text = strings.soundMissingFallbackWarning,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (previewError) {
                Text(
                    text = strings.soundPreviewFailedWarning,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { audioLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pick_sound_button")
                ) {
                    Icon(Icons.Outlined.AudioFile, null, Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.soundPickFromDevice, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        if (isPlaying) {
                            previewPlayer.stop()
                            isPlaying = false
                        } else {
                            previewError = false
                            isPlaying = true
                            previewPlayer.play(
                                soundUriString = selectedSoundUri,
                                onFinished = { isPlaying = false },
                                onError = {
                                    isPlaying = false
                                    previewError = true
                                }
                            )
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("preview_sound_button")
                ) {
                    Icon(if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow, null, Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (isPlaying) strings.soundPreviewStop else strings.soundPreviewPlay)
                }
            }
            if (!selectedSoundUri.isNullOrBlank()) {
                TextButton(
                    onClick = {
                        previewPlayer.stop()
                        isPlaying = false
                        onSoundSelected(null, "")
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(strings.soundResetDefault)
                }
            }
        }
    }
}
