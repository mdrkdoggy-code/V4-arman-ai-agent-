package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.fin
import com.example.core.localization.financialReportTitle
import com.example.core.localization.jalaliDateRangeLabel
import com.example.data.model.AppLanguage
import com.example.data.model.JalaliDateRangePreset
import com.example.data.repository.FinancialReportType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioCard
import com.example.ui.viewmodel.FinancialsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FinancialReportsTabContent(
    uiState: FinancialsUiState,
    onSelectReportType: (FinancialReportType) -> Unit,
    onDatePresetChange: (JalaliDateRangePreset) -> Unit,
    onCustomDateRange: (String, String) -> Unit,
    onMemberFilterChange: (String?) -> Unit,
    onProjectFilterChange: (String?) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onNotifyCsvResult: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val report = uiState.generatedReport

    var memberDropdown by remember { mutableStateOf(false) }
    var projectDropdown by remember { mutableStateOf(false) }
    var customFromInput by remember(uiState.customFromJalali) { mutableStateOf(uiState.customFromJalali) }
    var customToInput by remember(uiState.customToJalali) { mutableStateOf(uiState.customToJalali) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null || report == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(report.csvWithBom.toByteArray(Charsets.UTF_8))
                    }
                    true
                } catch (_: Exception) {
                    false
                }
            }
            onNotifyCsvResult(ok)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("financial_reports_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                StudioCard {
                    SectionHeader(title = fin.tabReports)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FinancialReportType.entries) { type ->
                            FilterChip(
                                selected = uiState.selectedReportType == type,
                                onClick = { onSelectReportType(type) },
                                label = { Text(strings.financialReportTitle(type), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("report_type_${type.name}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(JalaliDateRangePreset.entries) { preset ->
                            FilterChip(
                                selected = uiState.datePreset == preset,
                                onClick = { onDatePresetChange(preset) },
                                label = { Text(strings.jalaliDateRangeLabel(preset)) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    if (uiState.datePreset == JalaliDateRangePreset.CUSTOM) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = customFromInput,
                                onValueChange = { customFromInput = it },
                                label = { Text(fin.rateEffectiveFrom) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customToInput,
                                onValueChange = { customToInput = it },
                                label = { Text(fin.rateEffectiveUntil) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { onCustomDateRange(customFromInput, customToInput) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) { Text(strings.confirm) }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = memberDropdown,
                            onExpandedChange = { memberDropdown = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            val label = uiState.members.firstOrNull { it.id == uiState.memberFilterId }?.fullName ?: fin.allMembersOption
                            OutlinedTextField(
                                value = label,
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberDropdown) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(expanded = memberDropdown, onDismissRequest = { memberDropdown = false }) {
                                DropdownMenuItem(
                                    text = { Text(fin.allMembersOption) },
                                    onClick = { onMemberFilterChange(null); memberDropdown = false }
                                )
                                uiState.members.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m.fullName) },
                                        onClick = { onMemberFilterChange(m.id); memberDropdown = false }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = projectDropdown,
                            onExpandedChange = { projectDropdown = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            val label = uiState.projects.firstOrNull { it.id == uiState.projectFilterId }?.name ?: fin.allProjectsOption
                            OutlinedTextField(
                                value = label,
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = projectDropdown) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(expanded = projectDropdown, onDismissRequest = { projectDropdown = false }) {
                                DropdownMenuItem(
                                    text = { Text(fin.allProjectsOption) },
                                    onClick = { onProjectFilterChange(null); projectDropdown = false }
                                )
                                uiState.projects.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text(p.name) },
                                        onClick = { onProjectFilterChange(p.id); projectDropdown = false }
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.memberFilterId != null || uiState.projectFilterId != null || uiState.categoryFilterKey != null || uiState.datePreset != JalaliDateRangePreset.ALL_TIME) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = {
                                onCategoryFilterChange(null)
                                onClearFilters()
                            }
                        ) {
                            Text(if (strings.language == AppLanguage.FA) "پاک کردن فیلترها" else "Clear Filters")
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (report != null) {
                                csvLauncher.launch(report.suggestedFileName)
                            }
                        },
                        enabled = report != null,
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("export_csv_button")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(fin.exportCsvButton)
                    }
                }
            }
        }

        if (report == null || report.rows.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.Assessment,
                        title = strings.noResultsTitle,
                        subtitle = fin.noWorkRecordsEmpty
                    )
                }
            }
        } else {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Text(
                            text = strings.financialReportTitle(uiState.selectedReportType),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${strings.formatInt(report.rows.size)} ${if (strings.language == AppLanguage.FA) "ردیف" else "rows"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            items(report.rows.indices.toList(), key = { "report_row_$it" }) { idx ->
                val rowValues = report.rows[idx]
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    StudioCard(contentPadding = PaddingValues(12.dp)) {
                        report.headers.forEachIndexed { colIdx, header ->
                            val value = rowValues.getOrElse(colIdx) { "" }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = header,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = strings.formatDigits(value),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (colIdx == 0 || colIdx == report.headers.lastIndex) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (colIdx < report.headers.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }
    }
}
