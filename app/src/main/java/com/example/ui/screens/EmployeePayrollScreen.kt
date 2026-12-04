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
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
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
import com.example.data.model.WorkApprovalStatus
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.CalendarAttentionOrange
import com.example.ui.theme.CalendarCompletedGreen
import com.example.ui.theme.CalendarImportantRed
import com.example.ui.viewmodel.FinancialsUiState
import com.example.ui.viewmodel.FinancialsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeePayrollScreen(
    memberId: String,
    viewModel: FinancialsViewModel,
    uiState: FinancialsUiState,
    onBack: () -> Unit,
    onOpenProjectFinancials: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    BackHandler(onBack = onBack)

    var preset by remember { mutableStateOf(JalaliDateRangePreset.ALL_TIME) }
    var customFrom by remember { mutableStateOf("") }
    var customTo by remember { mutableStateOf("") }
    var appliedFrom by remember { mutableStateOf("") }
    var appliedTo by remember { mutableStateOf("") }

    var showPaymentSheet by remember { mutableStateOf(false) }
    var reversingPayment by remember { mutableStateOf<com.example.data.model.PaymentRecordWithDetails?>(null) }
    val overpaymentPrompt by viewModel.overpaymentPrompt.collectAsStateWithLifecycle()

    val payrollFlow = remember(memberId) {
        viewModel.observeEmployeePayroll(
            memberId = memberId,
            presetFlow = snapshotFlow { preset },
            customFromFlow = snapshotFlow { appliedFrom },
            customToFlow = snapshotFlow { appliedTo }
        )
    }
    val summary by payrollFlow.collectAsStateWithLifecycle(initialValue = null)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(summary?.member?.fullName ?: fin.employeePayrollTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("employee_payroll_back")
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
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("employee_payroll_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
                        Text(fin.employeePayrollTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PayrollMetricBox(
                                label = fin.outstandingBalance,
                                value = strings.formatIrr(data.outstandingBalanceIrr),
                                accent = if (data.outstandingBalanceIrr > 0L) CalendarAttentionOrange else CalendarCompletedGreen,
                                modifier = Modifier.weight(1f)
                            )
                            PayrollMetricBox(
                                label = fin.kpiCurrentMonthApproved,
                                value = strings.formatIrr(data.currentMonthEarningsIrr),
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PayrollMetricBox(
                                label = fin.totalApprovedWork,
                                value = strings.formatIrr(data.allTimeApprovedEarningsIrr),
                                accent = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            PayrollMetricBox(
                                label = fin.totalPaid,
                                value = strings.formatIrr(data.allTimeTotalPaidIrr),
                                accent = CalendarCompletedGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${fin.allocatedPaid}: ${strings.formatIrr(data.allTimeAllocatedPaidIrr)}", style = MaterialTheme.typography.bodySmall)
                            Text("${fin.unallocatedPaid}: ${strings.formatIrr(data.allTimeUnallocatedPaidIrr)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${fin.pendingNotPayable}: ${strings.formatInt(data.pendingCount)} (${strings.formatIrr(data.pendingAmountIrr)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CalendarAttentionOrange
                            )
                            Text(
                                "${fin.rejectedNotPayable}: ${strings.formatInt(data.rejectedCount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CalendarImportantRed
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { showPaymentSheet = true },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("employee_pay_button")
                        ) {
                            Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(fin.recordPaymentCta)
                        }
                    }
                }
            }

            if (data.earningsByProject.isNotEmpty()) {
                item {
                    SectionHeader(title = fin.breakdownByProject, modifier = Modifier.widthIn(max = 920.dp))
                }
                items(data.earningsByProject, key = { "emp_proj_${it.key}" }) { row ->
                    Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                        StudioCard(
                            onClick = if (row.key != "_NONE_") ({ onOpenProjectFinancials(row.key) }) else null,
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

            if (data.earningsByCategory.isNotEmpty()) {
                item {
                    SectionHeader(title = fin.breakdownByCategory, modifier = Modifier.widthIn(max = 920.dp))
                }
                items(data.earningsByCategory, key = { "emp_cat_${it.key}" }) { row ->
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

            item {
                SectionHeader(title = fin.tabWorkApprovals, trailingText = strings.formatInt(data.workRecords.size), modifier = Modifier.widthIn(max = 920.dp))
            }
            items(data.workRecords, key = { "emp_work_${it.record.id}" }) { work ->
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    StudioCard(contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(work.record.activityName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${work.project?.name ?: "-"} • ${strings.formatDigits(work.record.workDateJalali)}",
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

            item {
                SectionHeader(title = fin.tabPayments, trailingText = strings.formatInt(data.payments.size), modifier = Modifier.widthIn(max = 920.dp))
            }
            items(data.payments, key = { "emp_pay_${it.record.id}" }) { pay ->
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    PaymentCard(item = pay, onReverse = { reversingPayment = pay })
                }
            }
        }
    }

    if (showPaymentSheet) {
        PaymentEditorSheet(
            initialMemberId = memberId,
            initialProjectId = null,
            members = uiState.members,
            projects = uiState.projects,
            approvedWorks = uiState.workRecords.filter { it.record.approvalStatus == WorkApprovalStatus.APPROVED },
            onDismiss = { showPaymentSheet = false },
            onSave = { mId, pId, amt, method, epoch, desc, ref, notes, allocs ->
                viewModel.recordPayment(mId, pId, amt, method, epoch, desc, ref, notes, allocs)
                showPaymentSheet = false
            }
        )
    }

    reversingPayment?.let { target ->
        ReversePaymentDialog(
            payment = target,
            onDismiss = { reversingPayment = null },
            onConfirm = { reason ->
                viewModel.reversePayment(target.record.id, reason)
                reversingPayment = null
            }
        )
    }

    overpaymentPrompt?.let { prompt ->
        OverpaymentConfirmDialog(
            prompt = prompt,
            onConfirm = viewModel::confirmOverpayment,
            onDismiss = viewModel::dismissOverpaymentPrompt
        )
    }
}

@Composable
fun PayrollMetricBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    StudioCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = PaddingValues(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
    }
}
