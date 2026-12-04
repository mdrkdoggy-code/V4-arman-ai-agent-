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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PriceChange
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.fin
import com.example.core.localization.formatIrr
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.ActivityRateEntity
import com.example.data.local.entity.ActivityRateHistoryEntity
import com.example.data.local.entity.CustomActivityCategoryEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.model.ActivityRateWithProject
import com.example.data.model.AppLanguage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.CalendarPlannedBlue
import com.example.ui.theme.StatusActiveColor
import com.example.ui.theme.StatusArchivedColor
import com.example.ui.viewmodel.FinancialsUiState
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityRatesTabContent(
    uiState: FinancialsUiState,
    onSearchQueryChange: (String) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    onOpenRateEditor: (ActivityRateEntity?) -> Unit,
    onOpenRateHistory: (ActivityRateEntity) -> Unit,
    onOpenCustomCategory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    val isFa = strings.language == AppLanguage.FA
    var activeOnly by remember { mutableStateOf(false) }

    val q = uiState.searchQuery.trim().lowercase()
    val filteredRates = remember(uiState.rates, q, uiState.categoryFilterKey, uiState.projectFilterId, activeOnly) {
        uiState.rates.filter { item ->
            val r = item.rate
            val matchQ = q.isEmpty() ||
                r.activityName.lowercase().contains(q) ||
                r.categoryLabel.lowercase().contains(q) ||
                r.description.lowercase().contains(q) ||
                (item.project?.name?.lowercase()?.contains(q) == true)
            val matchCat = uiState.categoryFilterKey == null || r.categoryKey == uiState.categoryFilterKey
            val matchProj = uiState.projectFilterId == null || r.projectId == uiState.projectFilterId
            val matchActive = !activeOnly || r.isActive
            matchQ && matchCat && matchProj && matchActive
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("financial_rates_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onOpenRateEditor(null) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("add_rate_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(fin.quickNewRate, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = onOpenCustomCategory,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("add_custom_category_button")
                        ) {
                            Icon(Icons.Outlined.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(fin.addCustomCategoryAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(strings.searchPlaceholder) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = strings.close)
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rates_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = activeOnly,
                                onClick = { activeOnly = !activeOnly },
                                label = { Text(fin.rateActiveLabel) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        item {
                            FilterChip(
                                selected = uiState.categoryFilterKey == null,
                                onClick = { onCategoryFilterChange(null) },
                                label = { Text(fin.allCategoriesOption) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        items(uiState.categories.filter { it.isActive }, key = { it.id }) { cat ->
                            FilterChip(
                                selected = uiState.categoryFilterKey == cat.key,
                                onClick = {
                                    onCategoryFilterChange(if (uiState.categoryFilterKey == cat.key) null else cat.key)
                                },
                                label = { Text(if (isFa) cat.nameFa else cat.nameEn) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            }
        }

        if (filteredRates.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.PriceChange,
                        title = fin.noRatesEmpty,
                        subtitle = fin.offlineNotice,
                        actionLabel = fin.quickNewRate,
                        onActionClick = { onOpenRateEditor(null) },
                        actionTag = "empty_add_rate_button"
                    )
                }
            }
        } else {
            items(filteredRates, key = { it.rate.id }) { item ->
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    RateCard(
                        item = item,
                        onToggleActive = { onToggleActive(item.rate.id, it) },
                        onEdit = { onOpenRateEditor(item.rate) },
                        onHistory = { onOpenRateHistory(item.rate) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RateCard(
    item: ActivityRateWithProject,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onHistory: () -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    val r = item.rate
    StudioCard(modifier = Modifier.testTag("rate_card_${r.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(r.activityName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${r.categoryLabel} • ${r.defaultUnit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = r.isActive,
                onCheckedChange = onToggleActive,
                modifier = Modifier.testTag("rate_active_switch_${r.id}")
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${strings.formatIrr(r.unitRateIrr)} / ${r.defaultUnit}",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(
                label = if (item.project != null) "${fin.rateScopeProject}: ${item.project.name}" else fin.rateScopeGlobal,
                accentColor = if (item.project != null) CalendarPlannedBlue else StatusActiveColor
            )
            if (!r.isActive) {
                StatusPill(label = strings.memberStatusInactive, accentColor = StatusArchivedColor)
            }
            if (!r.effectiveFromJalali.isNullOrBlank() || !r.effectiveUntilJalali.isNullOrBlank()) {
                val rangeText = "${strings.formatDigits(r.effectiveFromJalali ?: "...")} → ${strings.formatDigits(r.effectiveUntilJalali ?: "...")}"
                StatusPill(label = rangeText, accentColor = MaterialTheme.colorScheme.secondary)
            }
        }
        if (r.description.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(r.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onEdit,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("edit_rate_${r.id}")
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(strings.edit)
            }
            FilledTonalButton(
                onClick = onHistory,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("history_rate_${r.id}")
            ) {
                Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(fin.rateHistoryAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RateEditorSheet(
    editingRate: ActivityRateEntity?,
    categories: List<CustomActivityCategoryEntity>,
    projects: List<ProjectEntity>,
    onDismiss: () -> Unit,
    onSave: (
        existingRateId: String?,
        activityName: String,
        categoryKey: String,
        categoryLabel: String,
        description: String,
        defaultUnit: String,
        unitRateIrr: Long,
        projectId: String?,
        effectiveFromJalali: String?,
        effectiveUntilJalali: String?,
        isActive: Boolean,
        changeNote: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    val isFa = strings.language == AppLanguage.FA
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var activityName by remember(editingRate) { mutableStateOf(editingRate?.activityName.orEmpty()) }
    val initialCat = remember(editingRate, categories) {
        categories.firstOrNull { it.key == editingRate?.categoryKey } ?: categories.firstOrNull()
    }
    var selectedCategory by remember(editingRate, categories) { mutableStateOf(initialCat) }
    var catExpanded by remember { mutableStateOf(false) }

    var selectedProjectId by remember(editingRate) { mutableStateOf(editingRate?.projectId) }
    var projExpanded by remember { mutableStateOf(false) }

    var defaultUnit by remember(editingRate) { mutableStateOf(editingRate?.defaultUnit ?: if (isFa) "عدد" else "unit") }
    var unitRateText by remember(editingRate) { mutableStateOf(editingRate?.unitRateIrr?.toString().orEmpty()) }
    var effectiveFrom by remember(editingRate) { mutableStateOf(editingRate?.effectiveFromJalali.orEmpty()) }
    var effectiveUntil by remember(editingRate) { mutableStateOf(editingRate?.effectiveUntilJalali.orEmpty()) }
    var description by remember(editingRate) { mutableStateOf(editingRate?.description.orEmpty()) }
    var isActive by remember(editingRate) { mutableStateOf(editingRate?.isActive ?: true) }
    var changeNote by remember(editingRate) { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
                text = if (editingRate == null) fin.quickNewRate else "${strings.edit}: ${editingRate.activityName}",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = activityName,
                onValueChange = { activityName = it; errorMessage = null },
                label = { Text(fin.workActivityName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("rate_name_input")
            )

            ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                val catLabel = selectedCategory?.let { if (isFa) it.nameFa else it.nameEn } ?: ""
                OutlinedTextField(
                    value = catLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(fin.workCategory) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    categories.filter { it.isActive }.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(if (isFa) cat.nameFa else cat.nameEn) },
                            onClick = { selectedCategory = cat; catExpanded = false }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = projExpanded, onExpandedChange = { projExpanded = it }) {
                val projLabel = projects.firstOrNull { it.id == selectedProjectId }?.name ?: fin.rateScopeGlobal
                OutlinedTextField(
                    value = projLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(fin.rateScopeProject) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = projExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = projExpanded, onDismissRequest = { projExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(fin.rateScopeGlobal) },
                        onClick = { selectedProjectId = null; projExpanded = false }
                    )
                    projects.forEach { proj ->
                        DropdownMenuItem(
                            text = { Text(proj.name) },
                            onClick = { selectedProjectId = proj.id; projExpanded = false }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = defaultUnit,
                    onValueChange = { defaultUnit = it; errorMessage = null },
                    label = { Text(fin.workUnitName) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("rate_unit_input")
                )
                OutlinedTextField(
                    value = unitRateText,
                    onValueChange = {
                        unitRateText = JalaliDateUtil.toLatinDigits(it).filter(Char::isDigit)
                        errorMessage = null
                    },
                    label = { Text(fin.workUnitRateIrr) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("rate_amount_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = effectiveFrom,
                    onValueChange = { effectiveFrom = it; errorMessage = null },
                    label = { Text(fin.rateEffectiveFrom) },
                    placeholder = { Text("1404/01/01") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = effectiveUntil,
                    onValueChange = { effectiveUntil = it; errorMessage = null },
                    label = { Text(fin.rateEffectiveUntil) },
                    placeholder = { Text("1404/12/29") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(fin.workDescription) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (editingRate != null) {
                OutlinedTextField(
                    value = changeNote,
                    onValueChange = { changeNote = it },
                    label = { Text(fin.approvalNoteOptional) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(fin.rateActiveLabel, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isActive, onCheckedChange = { isActive = it })
            }

            errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) { Text(strings.cancel) }
                Button(
                    onClick = {
                        val rateIrr = unitRateText.toLongOrNull()
                        val validFrom = effectiveFrom.isBlank() || JalaliDateUtil.parseJalali(effectiveFrom) != null
                        val validUntil = effectiveUntil.isBlank() || JalaliDateUtil.parseJalali(effectiveUntil) != null
                        when {
                            activityName.isBlank() || defaultUnit.isBlank() || rateIrr == null ->
                                errorMessage = strings.requiredFieldError
                            !validFrom || !validUntil ->
                                errorMessage = strings.invalidJalaliDateError
                            else -> {
                                val cat = selectedCategory
                                onSave(
                                    editingRate?.id,
                                    activityName,
                                    cat?.key ?: "OTHER_CUSTOM",
                                    cat?.let { if (isFa) it.nameFa else it.nameEn } ?: "Other",
                                    description,
                                    defaultUnit,
                                    rateIrr,
                                    selectedProjectId,
                                    effectiveFrom.ifBlank { null },
                                    effectiveUntil.ifBlank { null },
                                    isActive,
                                    changeNote
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("save_rate_button")
                ) { Text(strings.save) }
            }
        }
    }
}

@Composable
fun CustomCategoryDialog(
    onDismiss: () -> Unit,
    onSave: (nameFa: String, nameEn: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    var nameFa by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var hasError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(fin.addCustomCategoryAction) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameFa,
                    onValueChange = { nameFa = it; hasError = false },
                    label = { Text(fin.customCategoryFa) },
                    isError = hasError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_category_fa_input")
                )
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text(fin.customCategoryEn) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_category_en_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameFa.isBlank()) {
                        hasError = true
                    } else {
                        onSave(nameFa, nameEn)
                    }
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("save_custom_category_button")
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun RateHistoryDialog(
    rate: ActivityRateEntity,
    historyFlow: Flow<List<ActivityRateHistoryEntity>>,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    val history by historyFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("${fin.rateHistoryAction}: ${rate.activityName}") },
        text = {
            if (history.isEmpty()) {
                Text(fin.noAuditLogsEmpty, style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    history.forEach { entry ->
                        StudioCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            val prev = entry.previousUnitRateIrr?.let { strings.formatIrr(it) } ?: "—"
                            Text(
                                text = "$prev → ${strings.formatIrr(entry.newUnitRateIrr)}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = strings.formatDigits(entry.changedAtJalali),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (entry.note.isNotBlank()) {
                                Text(entry.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.close) }
        }
    )
}
