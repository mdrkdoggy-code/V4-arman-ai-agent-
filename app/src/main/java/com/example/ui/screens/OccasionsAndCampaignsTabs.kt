package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.CampaignStatus
import com.example.data.model.CampaignWithDetails
import com.example.data.model.DataSourceType
import com.example.data.model.OccasionCategory
import com.example.data.model.OccasionImportance
import com.example.ui.components.ArmanConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.campaignStatusColor
import com.example.ui.components.occasionImportanceColor
import com.example.ui.viewmodel.CalendarSyncFeedback
import com.example.ui.viewmodel.CalendarSystemUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OccasionsManagementTab(
    uiState: CalendarSystemUiState,
    onSearchChange: (String) -> Unit,
    onYearFilterChange: (Int?) -> Unit,
    onCategoryFilterChange: (OccasionCategory?) -> Unit,
    onSyncOccasions: (Int) -> Unit,
    onSaveFeedUrls: (String, String, String) -> Unit,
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
    onToggleVisibility: (String, Boolean) -> Unit,
    onDeleteCustomOccasion: (String) -> Unit,
    onSetProjectOccasionSettings: (String, String, Boolean, Boolean) -> Unit,
    onCreateCampaignFromOccasion: (CalendarOccasionEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    var showOccasionEditor by remember { mutableStateOf(false) }
    var editingOccasion by remember { mutableStateOf<CalendarOccasionEntity?>(null) }
    var inspectingOccasion by remember { mutableStateOf<CalendarOccasionEntity?>(null) }
    var deletingOccasion by remember { mutableStateOf<CalendarOccasionEntity?>(null) }
    var showFeedUrlsDialog by remember { mutableStateOf(false) }

    val availableYears = remember(uiState.occasions, uiState.focusedDate) {
        (uiState.occasions.map { it.jalaliYear } + uiState.focusedDate.year).distinct().sorted()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("occasions_tab_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Online Sync Card (The ONLY network-enabled module)
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        SectionHeader(title = strings.calendarSyncCardTitle)
                        Spacer(modifier = Modifier.height(6.dp))
                        val lastSyncText = uiState.settings.lastOccasionSyncEpochMillis?.let { ts ->
                            strings.formatDigits(
                                JalaliDateUtil.formatJalaliVerbose(
                                    ts,
                                    isPersian = strings.language == AppLanguage.FA
                                )
                            )
                        } ?: strings.calendarNeverSynced
                        Text(
                            text = "${strings.calendarLastSyncLabel}: $lastSyncText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        uiState.lastSyncFeedback?.let { feedback ->
                            Spacer(modifier = Modifier.height(6.dp))
                            val feedbackText = when (feedback) {
                                is CalendarSyncFeedback.Success -> strings.calendarSyncSuccessFormat.format(
                                    strings.formatInt(feedback.year),
                                    strings.formatInt(feedback.mergedCount)
                                )
                                is CalendarSyncFeedback.Partial -> strings.calendarSyncPartialFormat.format(
                                    strings.formatInt(feedback.year),
                                    strings.formatInt(feedback.mergedCount)
                                )
                                is CalendarSyncFeedback.PendingConfiguration -> strings.calendarSyncPendingInfo
                                is CalendarSyncFeedback.OfflineOrError -> strings.calendarSyncOfflineWarning
                            }
                            Text(
                                text = feedbackText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val reports = when (feedback) {
                                is CalendarSyncFeedback.Success -> feedback.reports
                                is CalendarSyncFeedback.Partial -> feedback.reports
                                is CalendarSyncFeedback.PendingConfiguration -> feedback.reports
                                is CalendarSyncFeedback.OfflineOrError -> feedback.reports
                            }
                            reports.forEach { r ->
                                val providerName = if (strings.language == AppLanguage.FA) r.displayNameFa else r.displayNameEn
                                Text(
                                    text = "• $providerName: ${strings.providerSyncStatusLabel(r.status)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSyncOccasions(uiState.focusedDate.year) },
                                enabled = !uiState.isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("occasions_sync_now_button")
                            ) {
                                if (uiState.isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.size(6.dp))
                                Text(strings.calendarManualSyncButton)
                            }
                            OutlinedButton(
                                onClick = { showFeedUrlsDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("occasions_feed_urls_button")
                            ) {
                                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(strings.calendarConfigureFeedsButton)
                            }
                        }
                    }
                }
            }

            // Search & Filters
            item {
                Column(
                    modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.occasionSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(strings.searchPlaceholder) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.occasionSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = strings.close)
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("occasions_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.occasionYearFilter == null,
                                onClick = { onYearFilterChange(null) },
                                label = { Text(strings.filterAll) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        items(availableYears) { yr ->
                            FilterChip(
                                selected = uiState.occasionYearFilter == yr,
                                onClick = { onYearFilterChange(if (uiState.occasionYearFilter == yr) null else yr) },
                                label = { Text(strings.formatInt(yr)) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.filterOccasionCategory == null,
                                onClick = { onCategoryFilterChange(null) },
                                label = { Text("${strings.calendarOccasionCategoryLabel}: ${strings.filterAll}") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        val cats = listOf(
                            OccasionCategory.IRANIAN_NATIONAL,
                            OccasionCategory.IRANIAN_RELIGIOUS,
                            OccasionCategory.IRANIAN_OFFICIAL_HOLIDAY,
                            OccasionCategory.INTERNATIONAL,
                            OccasionCategory.COMMERCIAL_MARKETING,
                            OccasionCategory.CUSTOM_ADMIN
                        )
                        items(cats) { cat ->
                            FilterChip(
                                selected = uiState.filterOccasionCategory == cat,
                                onClick = {
                                    onCategoryFilterChange(if (uiState.filterOccasionCategory == cat) null else cat)
                                },
                                label = { Text(strings.occasionCategoryLabel(cat)) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = strings.calendarStoredOccasionsCount,
                    trailingText = strings.formatInt(uiState.filteredOccasions.size),
                    modifier = Modifier.widthIn(max = 920.dp)
                )
            }

            items(uiState.filteredOccasions, key = { it.id }) { occasion ->
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    val accent = occasionImportanceColor(occasion.importance, occasion.isHoliday)
                    StudioCard(
                        onClick = { inspectingOccasion = occasion },
                        modifier = Modifier.testTag("occasion_card_${occasion.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (strings.language == AppLanguage.FA) occasion.titleFa else occasion.titleEn,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                val jalali = "%04d/%02d/%02d".format(occasion.jalaliYear, occasion.jalaliMonth, occasion.jalaliDay)
                                Text(
                                    text = "${strings.formatDigits(jalali)} • ${strings.occasionCategoryLabel(occasion.category)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = occasion.isVisible,
                                onCheckedChange = { onToggleVisibility(occasion.id, it) }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(
                                label = strings.occasionSourceLabel(occasion.sourceType),
                                accentColor = if (occasion.sourceType == DataSourceType.LOCAL_ADMIN) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                }
                            )
                            StatusPill(
                                label = strings.occasionImportanceLabel(occasion.importance),
                                accentColor = accent
                            )
                            if (occasion.isHoliday) {
                                StatusPill(label = strings.calendarOccasionIsHoliday, accentColor = accent)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { onCreateCampaignFromOccasion(occasion) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(strings.occasionCreateCampaignAction)
                            }
                            IconButton(
                                onClick = {
                                    editingOccasion = occasion
                                    showOccasionEditor = true
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.edit)
                            }
                            if (occasion.sourceType == DataSourceType.LOCAL_ADMIN) {
                                IconButton(
                                    onClick = { deletingOccasion = occasion },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete)
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingOccasion = null
                showOccasionEditor = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .minimumInteractiveComponentSize()
                .testTag("add_custom_occasion_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = strings.calendarAddCustomOccasion)
        }
    }

    if (showOccasionEditor) {
        OccasionEditorDialog(
            editing = editingOccasion,
            onDismiss = { showOccasionEditor = false },
            onSave = { titleFa, titleEn, jy, jm, jd, cat, imp, desc, isHoliday, isLunar, isVisible, notes ->
                onSaveOccasion(
                    editingOccasion?.id,
                    titleFa,
                    titleEn,
                    jy,
                    jm,
                    jd,
                    cat,
                    imp,
                    desc,
                    isHoliday,
                    isLunar,
                    isVisible,
                    notes
                )
                showOccasionEditor = false
            }
        )
    }

    inspectingOccasion?.let { occ ->
        OccasionDetailAndProjectVisibilitySheet(
            occasion = occ,
            uiState = uiState,
            onDismiss = { inspectingOccasion = null },
            onSetProjectOccasionSettings = onSetProjectOccasionSettings,
            onCreateCampaign = {
                inspectingOccasion = null
                onCreateCampaignFromOccasion(occ)
            }
        )
    }

    deletingOccasion?.let { occ ->
        ArmanConfirmDialog(
            title = strings.delete,
            message = strings.calendarConfirmDeleteOccasion,
            confirmLabel = strings.delete,
            dismissLabel = strings.cancel,
            isDestructive = true,
            onConfirm = {
                onDeleteCustomOccasion(occ.id)
                deletingOccasion = null
            },
            onDismiss = { deletingOccasion = null }
        )
    }

    if (showFeedUrlsDialog) {
        FeedUrlsConfigDialog(
            iranianInitial = uiState.settings.iranianFeedUrl,
            internationalInitial = uiState.settings.internationalFeedUrl,
            commercialInitial = uiState.settings.commercialFeedUrl,
            onDismiss = { showFeedUrlsDialog = false },
            onSave = { ir, intl, comm ->
                onSaveFeedUrls(ir, intl, comm)
                showFeedUrlsDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun OccasionEditorDialog(
    editing: CalendarOccasionEntity?,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val isOnlineSynced = editing?.sourceType == DataSourceType.ONLINE_SYNCED

    var titleFa by remember(editing) { mutableStateOf(editing?.titleFa.orEmpty()) }
    var titleEn by remember(editing) { mutableStateOf(editing?.titleEn.orEmpty()) }
    var dateJalali by remember(editing) {
        mutableStateOf(
            editing?.let { "%04d/%02d/%02d".format(it.jalaliYear, it.jalaliMonth, it.jalaliDay) }
                ?: JalaliDateUtil.currentJalaliString(false)
        )
    }
    var category by remember(editing) { mutableStateOf(editing?.category ?: OccasionCategory.CUSTOM_ADMIN) }
    var importance by remember(editing) { mutableStateOf(editing?.importance ?: OccasionImportance.NORMAL) }
    var description by remember(editing) { mutableStateOf(editing?.description.orEmpty()) }
    var isHoliday by remember(editing) { mutableStateOf(editing?.isHoliday ?: false) }
    var isLunar by remember(editing) { mutableStateOf(editing?.isLunar ?: false) }
    var isVisible by remember(editing) { mutableStateOf(editing?.isVisible ?: true) }
    var notes by remember(editing) { mutableStateOf(editing?.notes.orEmpty()) }

    var titleError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) strings.calendarAddCustomOccasion else strings.calendarEditCustomOccasion) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = titleFa,
                    onValueChange = { titleFa = it; titleError = null },
                    enabled = !isOnlineSynced,
                    label = { Text(strings.calendarOccasionTitleFa) },
                    isError = titleError != null,
                    supportingText = titleError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("occasion_title_fa_input")
                )
                OutlinedTextField(
                    value = titleEn,
                    onValueChange = { titleEn = it },
                    enabled = !isOnlineSynced,
                    label = { Text(strings.calendarOccasionTitleEn) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateJalali,
                    onValueChange = { dateJalali = it; dateError = null },
                    enabled = !isOnlineSynced,
                    label = { Text(strings.calendarOccasionDateJalali) },
                    isError = dateError != null,
                    supportingText = dateError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("occasion_date_input")
                )
                Text(strings.calendarOccasionCategoryLabel, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        OccasionCategory.CUSTOM_ADMIN,
                        OccasionCategory.COMMERCIAL_MARKETING,
                        OccasionCategory.IRANIAN_NATIONAL,
                        OccasionCategory.IRANIAN_RELIGIOUS,
                        OccasionCategory.IRANIAN_OFFICIAL_HOLIDAY,
                        OccasionCategory.INTERNATIONAL
                    ).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(strings.occasionCategoryLabel(cat)) }
                        )
                    }
                }
                Text(strings.calendarOccasionImportanceLabel, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OccasionImportance.entries.forEach { imp ->
                        FilterChip(
                            selected = importance == imp,
                            onClick = { importance = imp },
                            label = { Text(strings.occasionImportanceLabel(imp)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    enabled = !isOnlineSynced,
                    label = { Text(strings.calendarOccasionDescriptionLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.projectInternalNotes) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!isOnlineSynced) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isHoliday, onCheckedChange = { isHoliday = it })
                        Text(strings.calendarOccasionIsHoliday)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isLunar, onCheckedChange = { isLunar = it })
                        Text(strings.calendarOccasionIsLunar)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isVisible, onCheckedChange = { isVisible = it })
                    Text(strings.calendarOccasionVisibleGlobal)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = JalaliDateUtil.parseJalali(dateJalali)
                    if (titleFa.trim().isEmpty()) titleError = strings.requiredFieldError
                    if (parsed == null) dateError = strings.invalidJalaliDateError
                    if (titleFa.trim().isNotEmpty() && parsed != null) {
                        onSave(
                            titleFa,
                            titleEn,
                            parsed.year,
                            parsed.month,
                            parsed.day,
                            category,
                            importance,
                            description,
                            isHoliday,
                            isLunar,
                            isVisible,
                            notes
                        )
                    }
                },
                modifier = Modifier.testTag("occasion_save_button")
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OccasionDetailAndProjectVisibilitySheet(
    occasion: CalendarOccasionEntity,
    uiState: CalendarSystemUiState,
    onDismiss: () -> Unit,
    onSetProjectOccasionSettings: (String, String, Boolean, Boolean) -> Unit,
    onCreateCampaign: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (strings.language == AppLanguage.FA) occasion.titleFa else occasion.titleEn,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = strings.occasionCategoryLabel(occasion.category),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (occasion.description.isNotBlank()) {
                Text(occasion.description, style = MaterialTheme.typography.bodyMedium)
            }
            FilledTonalButton(
                onClick = onCreateCampaign,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(strings.occasionCreateCampaignAction)
            }

            SectionHeader(title = strings.occasionProjectVisibilityTitle)
            uiState.projects.forEach { pw ->
                val link = uiState.projectOccasionLinks.firstOrNull {
                    it.projectId == pw.project.id && it.occasionId == occasion.id
                }
                val isAssociated = link?.isAssociated ?: false
                val isVisibleInProject = link?.isVisibleInProject ?: occasion.isVisible
                StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text(pw.project.name, style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = isAssociated,
                                onCheckedChange = { checked ->
                                    onSetProjectOccasionSettings(pw.project.id, occasion.id, checked, isVisibleInProject)
                                }
                            )
                            Text(strings.occasionProjectAssociatedLabel, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = isVisibleInProject,
                                onCheckedChange = { checked ->
                                    onSetProjectOccasionSettings(pw.project.id, occasion.id, isAssociated, checked)
                                }
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(strings.occasionProjectVisibleLabel, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun FeedUrlsConfigDialog(
    iranianInitial: String,
    internationalInitial: String,
    commercialInitial: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var iranian by remember { mutableStateOf(iranianInitial) }
    var international by remember { mutableStateOf(internationalInitial) }
    var commercial by remember { mutableStateOf(commercialInitial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.calendarSyncUrlsTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = iranian,
                    onValueChange = { iranian = it },
                    label = { Text(strings.calendarIranianFeedUrlLabel) },
                    placeholder = { Text(strings.calendarFeedUrlHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = international,
                    onValueChange = { international = it },
                    label = { Text(strings.calendarInternationalFeedUrlLabel) },
                    placeholder = { Text(strings.calendarFeedUrlHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = commercial,
                    onValueChange = { commercial = it },
                    label = { Text(strings.calendarCommercialFeedUrlLabel) },
                    placeholder = { Text(strings.calendarFeedUrlHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(iranian, international, commercial) }) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CampaignPlanningTab(
    uiState: CalendarSystemUiState,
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
    onAddContentToCampaign: (String) -> Unit,
    onOpenContentDetail: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var showEditor by remember { mutableStateOf(false) }
    var editingCampaign by remember { mutableStateOf<CampaignWithDetails?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (uiState.campaigns.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    EmptyStateCard(
                        icon = Icons.Outlined.Campaign,
                        title = strings.emptyCampaignsTitle,
                        subtitle = strings.emptyCampaignsSubtitle,
                        actionLabel = strings.addCampaignAction,
                        onActionClick = {
                            editingCampaign = null
                            showEditor = true
                        },
                        actionTag = "empty_add_campaign_button"
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("campaigns_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(uiState.campaigns, key = { it.campaign.id }) { item ->
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        val camp = item.campaign
                        StudioCard(modifier = Modifier.testTag("campaign_card_${camp.id}")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(camp.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = strings.formatDigits(camp.targetDateJalali),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                StatusPill(
                                    label = strings.campaignStatusLabel(camp.status),
                                    accentColor = campaignStatusColor(camp.status)
                                )
                            }
                            if (camp.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(camp.description, style = MaterialTheme.typography.bodyMedium)
                            }
                            item.occasion?.let { occ ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "${strings.campaignLinkedOccasionLabel}: ${if (strings.language == AppLanguage.FA) occ.titleFa else occ.titleEn}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            if (item.projects.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    item.projects.forEach { p ->
                                        StatusPill(label = p.name, accentColor = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            if (item.contentItems.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                item.contentItems.forEach { content ->
                                    TextButton(
                                        onClick = { onOpenContentDetail(content.item.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("${content.item.title} (${content.project.name})")
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { onAddContentToCampaign(camp.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(strings.campaignAddContentAction)
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingCampaign = item
                                            showEditor = true
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = strings.edit)
                                    }
                                    IconButton(
                                        onClick = { onDeleteCampaign(camp.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingCampaign = null
                showEditor = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .minimumInteractiveComponentSize()
                .testTag("add_campaign_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = strings.addCampaignAction)
        }
    }

    if (showEditor) {
        CampaignEditorDialog(
            editing = editingCampaign,
            uiState = uiState,
            onDismiss = { showEditor = false },
            onSave = { occId, title, desc, targetMillis, status, projectIds, notes ->
                onSaveCampaign(
                    editingCampaign?.campaign?.id,
                    occId,
                    title,
                    desc,
                    targetMillis,
                    status,
                    projectIds,
                    notes
                )
                showEditor = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CampaignEditorDialog(
    editing: CampaignWithDetails?,
    uiState: CalendarSystemUiState,
    onDismiss: () -> Unit,
    onSave: (
        occasionId: String?,
        title: String,
        description: String,
        targetDateEpochMillis: Long,
        status: CampaignStatus,
        projectIds: List<String>,
        notes: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    var title by remember(editing) { mutableStateOf(editing?.campaign?.title.orEmpty()) }
    var description by remember(editing) { mutableStateOf(editing?.campaign?.description.orEmpty()) }
    var targetDateStr by remember(editing) {
        mutableStateOf(editing?.campaign?.targetDateJalali ?: JalaliDateUtil.currentJalaliString(false))
    }
    var status by remember(editing) { mutableStateOf(editing?.campaign?.status ?: CampaignStatus.PLANNED) }
    var selectedOccasionId by remember(editing) { mutableStateOf(editing?.campaign?.occasionId) }
    var occasionExpanded by remember { mutableStateOf(false) }
    val selectedProjects = remember(editing) {
        mutableStateListOf<String>().apply {
            editing?.projects?.forEach { add(it.id) }
        }
    }
    var notes by remember(editing) { mutableStateOf(editing?.campaign?.notes.orEmpty()) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) strings.addCampaignAction else strings.editCampaignTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.campaignIndependentHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; titleError = null },
                    label = { Text(strings.campaignTitleLabel) },
                    isError = titleError != null,
                    supportingText = titleError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_title_input")
                )
                OutlinedTextField(
                    value = targetDateStr,
                    onValueChange = { targetDateStr = it; dateError = null },
                    label = { Text(strings.campaignTargetDateLabel) },
                    isError = dateError != null,
                    supportingText = dateError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val occName = uiState.occasions.firstOrNull { it.id == selectedOccasionId }?.let {
                    if (strings.language == AppLanguage.FA) it.titleFa else it.titleEn
                } ?: strings.noneOption
                ExposedDropdownMenuBox(
                    expanded = occasionExpanded,
                    onExpandedChange = { occasionExpanded = !occasionExpanded }
                ) {
                    OutlinedTextField(
                        value = occName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.campaignLinkedOccasionLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = occasionExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = occasionExpanded, onDismissRequest = { occasionExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(strings.noneOption) },
                            onClick = { selectedOccasionId = null; occasionExpanded = false }
                        )
                        uiState.occasions.forEach { occ ->
                            DropdownMenuItem(
                                text = { Text(if (strings.language == AppLanguage.FA) occ.titleFa else occ.titleEn) },
                                onClick = { selectedOccasionId = occ.id; occasionExpanded = false }
                            )
                        }
                    }
                }
                Text(strings.campaignStatusLabel, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CampaignStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(strings.campaignStatusLabel(st)) }
                        )
                    }
                }
                Text(strings.campaignProjectsLabel, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    uiState.projects.forEach { pw ->
                        val checked = pw.project.id in selectedProjects
                        FilterChip(
                            selected = checked,
                            onClick = {
                                if (checked) selectedProjects.remove(pw.project.id) else selectedProjects.add(pw.project.id)
                            },
                            label = { Text(pw.project.name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.campaignDescriptionLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.projectInternalNotes) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val millis = JalaliDateUtil.parseJalaliToEpochMillis(targetDateStr)
                    if (title.trim().isEmpty()) titleError = strings.requiredFieldError
                    if (millis == null) dateError = strings.invalidJalaliDateError
                    if (title.trim().isNotEmpty() && millis != null) {
                        onSave(selectedOccasionId, title, description, millis, status, selectedProjects.toList(), notes)
                    }
                },
                modifier = Modifier.testTag("campaign_save_button")
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
