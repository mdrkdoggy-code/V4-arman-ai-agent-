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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.AdminChecklistItemEntity
import com.example.data.model.AppLanguage
import com.example.data.model.RecurrenceType
import com.example.data.model.TaskPriority
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.taskPriorityColor
import com.example.ui.viewmodel.ChecklistTab
import com.example.ui.viewmodel.ChecklistUiState

@Composable
fun ChecklistScreen(
    uiState: ChecklistUiState,
    onSelectTab: (ChecklistTab) -> Unit,
    onToggleComplete: (String) -> Unit,
    onSaveItem: (
        editingId: String?,
        templateId: String?,
        title: String,
        scheduledDateEpochMillis: Long,
        optionalTimeMinutes: Int?,
        priority: TaskPriority,
        recurrenceType: RecurrenceType,
        weekdaysMask: Int,
        intervalDays: Int,
        notes: String,
        reminderEnabled: Boolean,
        soundUri: String?
    ) -> Unit,
    onDeleteItem: (String) -> Unit,
    onApplyDailyRoutine: (AppLanguage) -> Unit,
    onSaveTemplate: (String, String) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isFa = strings.language == AppLanguage.FA
    var showItemEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<AdminChecklistItemEntity?>(null) }
    var showTemplateDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingItem = null
                    showItemEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_checklist_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = strings.addChecklistItemAction)
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            ScrollableTabRow(
                selectedTabIndex = uiState.selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface,
                edgePadding = 12.dp
            ) {
                listOf(
                    ChecklistTab.TODAY to strings.checklistTabToday,
                    ChecklistTab.ALL to "${strings.checklistTabAll} (${strings.formatInt(uiState.allItems.size)})",
                    ChecklistTab.TEMPLATES to strings.checklistTabTemplates,
                    ChecklistTab.HISTORY to strings.checklistTabHistory
                ).forEach { (tab, label) ->
                    Tab(
                        selected = uiState.selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        text = { Text(label) },
                        modifier = Modifier.testTag("checklist_tab_${tab.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("checklist_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        StudioCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.checklistTitle, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        strings.checklistSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = strings.dashboardChecklistProgressFormat.format(
                                        strings.formatInt(uiState.completedTodayCount),
                                        strings.formatInt(uiState.totalTodayCount)
                                    ),
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (uiState.totalTodayCount > 0) {
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { uiState.completedTodayCount.toFloat() / uiState.totalTodayCount.toFloat() },
                                    modifier = Modifier.fillMaxWidth().height(6.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { onApplyDailyRoutine(strings.language) },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("apply_daily_routine_btn")
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(strings.applyDailyRoutineButton)
                            }
                        }
                    }
                }

                when (uiState.selectedTab) {
                    ChecklistTab.TODAY, ChecklistTab.ALL -> {
                        val itemsList = if (uiState.selectedTab == ChecklistTab.TODAY) uiState.todayItems else uiState.allItems
                        if (itemsList.isEmpty()) {
                            item {
                                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.Checklist,
                                        title = strings.emptyChecklistTitle,
                                        subtitle = strings.emptyChecklistSubtitle,
                                        actionLabel = strings.addChecklistItemAction,
                                        onActionClick = { editingItem = null; showItemEditor = true },
                                        actionTag = "empty_add_checklist_btn"
                                    )
                                }
                            }
                        } else {
                            items(itemsList, key = { it.id }) { item ->
                                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                    ChecklistItemCard(
                                        item = item,
                                        onToggle = { onToggleComplete(item.id) },
                                        onEdit = { editingItem = item; showItemEditor = true },
                                        onDelete = { onDeleteItem(item.id) }
                                    )
                                }
                            }
                        }
                    }

                    ChecklistTab.TEMPLATES -> {
                        item {
                            Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                OutlinedButton(
                                    onClick = { showTemplateDialog = true },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.checklistSaveTemplateAction)
                                }
                            }
                        }
                        items(uiState.templates, key = { it.id }) { tpl ->
                            Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                StudioCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tpl.title, style = MaterialTheme.typography.titleSmall)
                                            if (tpl.description.isNotBlank()) {
                                                Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        if (tpl.id == "tpl_daily_manager") {
                                            TextButton(onClick = { onApplyDailyRoutine(strings.language) }) {
                                                Text(strings.create)
                                            }
                                        } else if (!tpl.isBuiltIn) {
                                            IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                                                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ChecklistTab.HISTORY -> {
                        if (uiState.history.isEmpty()) {
                            item {
                                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.History,
                                        title = strings.checklistTabHistory,
                                        subtitle = strings.checklistHistoryEmpty
                                    )
                                }
                            }
                        } else {
                            items(uiState.history, key = { it.id }) { hist ->
                                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                    StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                        Text(hist.titleSnapshot, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${strings.formatDigits(hist.occurrenceDateJalali)} → ${strings.formatDigits(hist.completedAtJalali)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        if (hist.notes.isNotBlank()) {
                                            Text(hist.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showItemEditor) {
        ChecklistItemEditorDialog(
            editing = editingItem,
            isFa = isFa,
            onDismiss = { showItemEditor = false },
            onSave = { id, tplId, title, dateMillis, timeMins, priority, recType, mask, interval, notes, remEnabled, sound ->
                onSaveItem(id, tplId, title, dateMillis, timeMins, priority, recType, mask, interval, notes, remEnabled, sound)
                showItemEditor = false
            }
        )
    }

    if (showTemplateDialog) {
        var tplTitle by remember { mutableStateOf("") }
        var tplDesc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTemplateDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(strings.checklistSaveTemplateAction) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = tplTitle, onValueChange = { tplTitle = it }, label = { Text(strings.checklistTemplateTitleLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tplDesc, onValueChange = { tplDesc = it }, label = { Text(strings.checklistTemplateDescLabel) }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (tplTitle.isNotBlank()) {
                        onSaveTemplate(tplTitle, tplDesc)
                        showTemplateDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showTemplateDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun ChecklistItemCard(
    item: AdminChecklistItemEntity,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isFa = strings.language == AppLanguage.FA
    val timeLabel = JalaliDateUtil.formatTimeMinutes(item.optionalTimeMinutes, isFa)

    StudioCard(
        containerColor = if (item.isCompleted) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_checklist_${item.id}")
            ) {
                Icon(
                    imageVector = if (item.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = strings.taskActionComplete,
                    tint = if (item.isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                val sub = buildString {
                    if (timeLabel.isNotBlank()) append("$timeLabel • ")
                    append(strings.formatDigits(item.scheduledDateJalali))
                }
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Outlined.Edit, contentDescription = strings.edit)
            }
            IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(strings.taskPriorityLabel(item.priority), taskPriorityColor(item.priority))
            if (item.recurrenceType != RecurrenceType.NONE) {
                StatusPill(strings.recurrenceLabel(item.recurrenceType), MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
private fun ChecklistItemEditorDialog(
    editing: AdminChecklistItemEntity?,
    isFa: Boolean,
    onDismiss: () -> Unit,
    onSave: (String?, String?, String, Long, Int?, TaskPriority, RecurrenceType, Int, Int, String, Boolean, String?) -> Unit
) {
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf(editing?.title.orEmpty()) }
    var dateJalali by remember { mutableStateOf(editing?.scheduledDateJalali ?: JalaliDateUtil.currentJalaliString(false)) }
    var timeStr by remember { mutableStateOf(JalaliDateUtil.formatTimeMinutes(editing?.optionalTimeMinutes, false)) }
    var priority by remember { mutableStateOf(editing?.priority ?: TaskPriority.NORMAL) }
    var recurrenceType by remember { mutableStateOf(editing?.recurrenceType ?: RecurrenceType.NONE) }
    var weekdaysMask by remember { mutableStateOf(editing?.recurrenceWeekdaysMask ?: 0) }
    var intervalDays by remember { mutableStateOf((editing?.recurrenceIntervalDays ?: 1).toString()) }
    var notes by remember { mutableStateOf(editing?.notes.orEmpty()) }
    var reminderEnabled by remember { mutableStateOf(editing?.reminderEnabled ?: false) }
    var soundUri by remember { mutableStateOf(editing?.soundUri) }
    var soundName by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(if (editing == null) strings.addChecklistItemAction else strings.editChecklistItemTitle) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.taskTitleLabel) },
                    isError = showError && title.isBlank(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("checklist_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateJalali,
                        onValueChange = { dateJalali = it },
                        label = { Text(strings.taskPlannedDateLabel) },
                        isError = showError && JalaliDateUtil.parseJalali(dateJalali) == null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = timeStr,
                        onValueChange = { timeStr = it },
                        label = { Text(strings.checklistTimeOptionalLabel) },
                        placeholder = { Text(strings.taskTimeHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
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
                            selected = recurrenceType == rec,
                            onClick = { recurrenceType = rec },
                            label = { Text(strings.recurrenceLabel(rec)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                if (recurrenceType == RecurrenceType.SELECTED_WEEKDAYS) {
                    WeekdaysMaskSelector(weekdaysMask) { weekdaysMask = it }
                } else if (recurrenceType == RecurrenceType.CUSTOM_DAYS) {
                    OutlinedTextField(
                        value = intervalDays,
                        onValueChange = { intervalDays = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.checklistIntervalDaysLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(strings.checklistRecurringHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.reminderEnabledLabel, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }
                if (reminderEnabled) {
                    SoundPickerSection(soundUri, soundName) { uri, name ->
                        soundUri = uri
                        soundName = name
                    }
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
                    val epoch = JalaliDateUtil.parseJalaliToEpochMillis(dateJalali)
                    if (title.isBlank() || epoch == null) {
                        showError = true
                        return@Button
                    }
                    onSave(
                        editing?.id,
                        editing?.templateId,
                        title,
                        epoch,
                        JalaliDateUtil.parseTimeMinutes(timeStr),
                        priority,
                        recurrenceType,
                        weekdaysMask,
                        intervalDays.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                        notes,
                        reminderEnabled,
                        soundUri
                    )
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("save_checklist_button")
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
