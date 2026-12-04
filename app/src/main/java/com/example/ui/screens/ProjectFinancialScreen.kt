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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.fin
import com.example.core.localization.formatIrr
import com.example.core.localization.jalaliDateRangeLabel
import com.example.core.localization.workApprovalStatusLabel
import com.example.data.model.JalaliDateRangePreset
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.CalendarAttentionOrange
import com.example.ui.theme.CalendarCompletedGreen
import com.example.ui.viewmodel.FinancialsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectFinancialScreen(
    projectId: String,
    viewModel: FinancialsViewModel,
    onBack: () -> Unit,
    onOpenEmployeePayroll: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    BackHandler(onBack = onBack)

    var preset by remember { mutableStateOf(JalaliDateRangePreset.ALL_TIME) }
    var customFrom by remember { mutableStateOf("") }
    var customTo by remember { mutableStateOf("") }
    var appliedFrom by remember { mutableStateOf("") }
    var appliedTo by remember { mutableStateOf("") }

    val projFlow = remember(projectId) {
        viewModel.observeProjectFinancials(
            projectId = projectId,
            presetFlow = snapshotFlow { preset },
            customFromFlow = snapshotFlow { appliedFrom },
            customToFlow = snapshotFlow { appliedTo }
        )
    }
    val summary by projFlow.collectAsStateWithLifecycle(initialValue = null)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(summary?.project?.name ?: fin.projectFinancialTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("project_financials_back")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = strings.back)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        val data = summary
        if (data == null) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("project_financials_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    StudioCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text(fin.localCostOnlyDisclaimer, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(JalaliDateRangePreset.entries) { p ->
                                FilterChip(
                                    selected = preset == p,
                                    onClick = { preset = p },
                                    label = { Text(strings.jalaliDateRangeLabel(p)) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        if (preset == JalaliDateRangePreset.CUSTOM) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = customFrom,
                                    onValueChange = { customFrom = it },
                                    label = { Text(fin.rateEffectiveFrom) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = customTo,
                                    onValueChange = { customTo = it },
                                    label = { Text(fin.rateEffectiveUntil) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(onClick = { appliedFrom = customFrom; appliedTo = customTo }) {
                                    Text(strings.confirm)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    StudioCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PayrollMetricBox(
                                label = fin.localRecordedCost,
                                value = strings.formatIrr(data.totalRecordedCostIrr),
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            PayrollMetricBox(
                                label = fin.totalPaid,
                                value = strings.formatIrr(data.totalPaidIrr),
                                accent = CalendarCompletedGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PayrollMetricBox(
                                label = fin.outstandingLiabilities,
                                value = strings.formatIrr(data.outstandingLiabilitiesIrr),
                                accent = if (data.outstandingLiabilitiesIrr > 0L) CalendarAttentionOrange else CalendarCompletedGreen,
                                modifier = Modifier.weight(1f)
                            )
                            PayrollMetricBox(
                                label = fin.pendingApprovalCost,
                                value = strings.formatIrr(data.pendingApprovalCostIrr),
                                accent = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (data.costByEmployee.isNotEmpty()) {
                item { SectionHeader(title = fin.breakdownByEmployee, modifier = Modifier.widthIn(max = 920.dp)) }
                items(data.costByEmployee, key = { "proj_emp_${it.key}" }) { row ->
                    Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                        StudioCard(
                            onClick = { onOpenEmployeePayroll(row.key) },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${row.label} (${strings.formatInt(row.count)})", style = MaterialTheme.typography.titleSmall)
                                Text(strings.formatIrr(row.approvedAmountIrr), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (data.costByCategory.isNotEmpty()) {
                item { SectionHeader(title = fin.breakdownByCategory, modifier = Modifier.widthIn(max = 920.dp)) }
                items(data.costByCategory, key = { "proj_cat_${it.key}" }) { row ->
                    Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                        StudioCard(contentPadding = PaddingValues(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${row.label} (${strings.formatInt(row.count)})", style = MaterialTheme.typography.titleSmall)
                                Text(strings.formatIrr(row.approvedAmountIrr), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (data.costByMonth.isNotEmpty()) {
                item { SectionHeader(title = fin.breakdownByMonth, modifier = Modifier.widthIn(max = 920.dp)) }
                items(data.costByMonth, key = { "proj_mo_${it.yearMonthKey}" }) { monthRow ->
                    Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                        StudioCard(contentPadding = PaddingValues(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.formatDigits(monthRow.yearMonthKey), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${strings.formatIrr(monthRow.approvedWorkIrr)} / ${strings.formatIrr(monthRow.paidIrr)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = fin.tabWorkApprovals, trailingText = strings.formatInt(data.workRecords.size), modifier = Modifier.widthIn(max = 920.dp))
            }
            items(data.workRecords, key = { "proj_work_${it.record.id}" }) { work ->
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    StudioCard(contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(work.record.activityName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${work.member?.fullName ?: "-"} • ${strings.formatDigits(work.record.workDateJalali)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(strings.formatIrr(work.record.totalAmountIrr), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StatusPill(
                                    label = strings.workApprovalStatusLabel(work.record.approvalStatus),
                                    accentColor = workApprovalStatusColor(work.record.approvalStatus)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
