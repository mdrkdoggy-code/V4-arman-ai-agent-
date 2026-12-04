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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PriceChange
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.fin
import com.example.core.localization.financialAuditActionLabel
import com.example.core.localization.formatIrr
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.ActivityRateEntity
import com.example.data.local.entity.ApprovedWorkRecordEntity
import com.example.data.model.AppLanguage
import com.example.data.model.PaymentRecordWithDetails
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkRecordWithDetails
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioCard
import com.example.ui.theme.CalendarAttentionOrange
import com.example.ui.theme.CalendarCompletedGreen
import com.example.ui.viewmodel.FinancialHubTab
import com.example.ui.viewmodel.FinancialsUiState
import com.example.ui.viewmodel.FinancialsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialsHubScreen(
    uiState: FinancialsUiState,
    viewModel: FinancialsViewModel,
    onOpenEmployeePayroll: (String) -> Unit,
    onOpenProjectFinancials: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    val overpaymentPrompt by viewModel.overpaymentPrompt.collectAsStateWithLifecycle()

    var showRateEditor by remember { mutableStateOf(false) }
    var editingRate by remember { mutableStateOf<ActivityRateEntity?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var historyRate by remember { mutableStateOf<ActivityRateEntity?>(null) }

    var showWorkEditor by remember { mutableStateOf(false) }
    var editingWork by remember { mutableStateOf<ApprovedWorkRecordEntity?>(null) }
    var approvingWork by remember { mutableStateOf<WorkRecordWithDetails?>(null) }
    var rejectingWork by remember { mutableStateOf<WorkRecordWithDetails?>(null) }
    var reversingWork by remember { mutableStateOf<WorkRecordWithDetails?>(null) }

    var showPaymentEditor by remember { mutableStateOf(false) }
    var preselectedPaymentMemberId by remember { mutableStateOf<String?>(null) }
    var reversingPayment by remember { mutableStateOf<PaymentRecordWithDetails?>(null) }

    val tabs = FinancialHubTab.entries
    val selectedIndex = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0)

    Column(modifier = modifier.fillMaxSize().testTag("financials_hub_screen")) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedIndex,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp
        ) {
            tabs.forEach { tab ->
                val title = when (tab) {
                    FinancialHubTab.OVERVIEW -> fin.tabOverview
                    FinancialHubTab.WORK_APPROVALS -> fin.tabWorkApprovals
                    FinancialHubTab.PAYMENTS -> fin.tabPayments
                    FinancialHubTab.RATES -> fin.tabRates
                    FinancialHubTab.REPORTS -> fin.tabReports
                    FinancialHubTab.AUDIT -> fin.tabAudit
                }
                Tab(
                    selected = uiState.selectedTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("financial_tab_${tab.name}")
                )
            }
        }

        when (uiState.selectedTab) {
            FinancialHubTab.OVERVIEW -> FinancialOverviewTabContent(
                uiState = uiState,
                onNewWork = { editingWork = null; showWorkEditor = true },
                onNewPayment = { preselectedPaymentMemberId = null; showPaymentEditor = true },
                onNewRate = { editingRate = null; showRateEditor = true },
                onOpenWorkQueue = { viewModel.selectTab(FinancialHubTab.WORK_APPROVALS) },
                onOpenEmployeePayroll = onOpenEmployeePayroll,
                onOpenProjectFinancials = onOpenProjectFinancials
            )
            FinancialHubTab.WORK_APPROVALS -> WorkAndApprovalsTabContent(
                uiState = uiState,
                onWorkStatusFilterChange = viewModel::setWorkStatusFilter,
                onCreateDraftFromTask = { id -> viewModel.createDraftFromTask(id, submitForApproval = true) },
                onCreateDraftFromStage = { id -> viewModel.createDraftFromStage(id, submitForApproval = true) },
                onOpenManualWorkEditor = { editingWork = null; showWorkEditor = true },
                onOpenEditWork = { work -> editingWork = work; showWorkEditor = true },
                onSubmitForApproval = viewModel::submitForApproval,
                onApproveWork = { approvingWork = it },
                onRejectWork = { rejectingWork = it },
                onReverseWork = { reversingWork = it }
            )
            FinancialHubTab.PAYMENTS -> PaymentsTabContent(
                uiState = uiState,
                onOpenPaymentEditor = { preselectedPaymentMemberId = null; showPaymentEditor = true },
                onReversePayment = { reversingPayment = it }
            )
            FinancialHubTab.RATES -> ActivityRatesTabContent(
                uiState = uiState,
                onSearchQueryChange = viewModel::setSearchQuery,
                onCategoryFilterChange = viewModel::setCategoryFilter,
                onToggleActive = viewModel::toggleRateActive,
                onOpenRateEditor = { rate -> editingRate = rate; showRateEditor = true },
                onOpenRateHistory = { rate -> historyRate = rate },
                onOpenCustomCategory = { showCategoryDialog = true }
            )
            FinancialHubTab.REPORTS -> FinancialReportsTabContent(
                uiState = uiState,
                onSelectReportType = viewModel::selectReportType,
                onDatePresetChange = viewModel::setDatePreset,
                onCustomDateRange = viewModel::setCustomDateRange,
                onMemberFilterChange = viewModel::setMemberFilter,
                onProjectFilterChange = viewModel::setProjectFilter,
                onCategoryFilterChange = viewModel::setCategoryFilter,
                onClearFilters = viewModel::clearFilters,
                onNotifyCsvResult = viewModel::notifyCsvExportResult
            )
            FinancialHubTab.AUDIT -> AuditLogTabContent(uiState = uiState)
        }
    }

    if (showRateEditor) {
        RateEditorSheet(
            editingRate = editingRate,
            categories = uiState.categories,
            projects = uiState.projects,
            onDismiss = { showRateEditor = false },
            onSave = { id, name, catKey, catLabel, desc, unit, rateIrr, projId, fromJ, untilJ, active, note ->
                viewModel.saveRate(id, name, catKey, catLabel, desc, unit, rateIrr, projId, fromJ, untilJ, active, note)
                showRateEditor = false
            }
        )
    }
    if (showCategoryDialog) {
        CustomCategoryDialog(
            onDismiss = { showCategoryDialog = false },
            onSave = { fa, en ->
                viewModel.saveCustomCategory(fa, en)
                showCategoryDialog = false
            }
        )
    }
    historyRate?.let { rate ->
        RateHistoryDialog(
            rate = rate,
            historyFlow = viewModel.observeRateHistory(rate.id),
            onDismiss = { historyRate = null }
        )
    }

    if (showWorkEditor) {
        WorkRecordEditorSheet(
            editingWork = editingWork,
            members = uiState.members,
            projects = uiState.projects,
            categories = uiState.categories,
            findApplicableRate = viewModel::findApplicableRate,
            onDismiss = { showWorkEditor = false },
            onSave = { id, mId, pId, name, catKey, catLabel, desc, dateEpoch, qty, unit, rateIrr, rateId, overridden, submit, notes ->
                viewModel.saveWorkRecord(id, mId, pId, name, catKey, catLabel, desc, dateEpoch, qty, unit, rateIrr, rateId, overridden, submit, notes)
                showWorkEditor = false
            }
        )
    }
    approvingWork?.let { target ->
        ApproveWorkDialog(
            work = target,
            onDismiss = { approvingWork = null },
            onConfirm = { note ->
                viewModel.approveWorkRecord(target.record.id, note)
                approvingWork = null
            }
        )
    }
    rejectingWork?.let { target ->
        RejectWorkDialog(
            work = target,
            onDismiss = { rejectingWork = null },
            onConfirm = { reason ->
                viewModel.rejectWorkRecord(target.record.id, reason)
                rejectingWork = null
            }
        )
    }
    reversingWork?.let { target ->
        ReverseWorkDialog(
            work = target,
            onDismiss = { reversingWork = null },
            onConfirm = { reason, createDraft ->
                viewModel.reverseOrCorrectWorkRecord(target.record.id, reason, createDraft)
                reversingWork = null
            }
        )
    }

    if (showPaymentEditor) {
        PaymentEditorSheet(
            initialMemberId = preselectedPaymentMemberId,
            initialProjectId = null,
            members = uiState.members,
            projects = uiState.projects,
            approvedWorks = uiState.workRecords.filter { it.record.approvalStatus == WorkApprovalStatus.APPROVED },
            onDismiss = { showPaymentEditor = false },
            onSave = { mId, pId, amt, method, epoch, desc, ref, notes, allocs ->
                viewModel.recordPayment(mId, pId, amt, method, epoch, desc, ref, notes, allocs)
                showPaymentEditor = false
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
private fun FinancialOverviewTabContent(
    uiState: FinancialsUiState,
    onNewWork: () -> Unit,
    onNewPayment: () -> Unit,
    onNewRate: () -> Unit,
    onOpenWorkQueue: () -> Unit,
    onOpenEmployeePayroll: (String) -> Unit,
    onOpenProjectFinancials: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    val isFa = strings.language == AppLanguage.FA
    val overview = uiState.overview

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("financial_overview_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                StudioCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f), contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text(fin.offlineNotice, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PayrollMetricBox(
                            label = fin.kpiCurrentMonthApproved,
                            value = strings.formatIrr(overview.currentMonthApprovedIrr),
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f).testTag("kpi_month_approved")
                        )
                        PayrollMetricBox(
                            label = fin.kpiCurrentMonthPaid,
                            value = strings.formatIrr(overview.currentMonthPaidIrr),
                            accent = CalendarCompletedGreen,
                            modifier = Modifier.weight(1f).testTag("kpi_month_paid")
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PayrollMetricBox(
                            label = fin.kpiTotalOutstanding,
                            value = strings.formatIrr(overview.totalOutstandingIrr),
                            accent = if (overview.totalOutstandingIrr > 0L) CalendarAttentionOrange else CalendarCompletedGreen,
                            modifier = Modifier.weight(1f).testTag("kpi_total_outstanding")
                        )
                        StudioCard(
                            onClick = onOpenWorkQueue,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier.weight(1f).testTag("kpi_pending_work")
                        ) {
                            Text(fin.kpiPendingWork, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${strings.formatInt(overview.pendingApprovalCount)} • ${strings.formatIrr(overview.pendingApprovalAmountIrr)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CalendarAttentionOrange
                            )
                        }
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onNewWork,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("overview_new_work_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(fin.quickNewWork, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onNewPayment,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("overview_new_payment_button")
                    ) {
                        Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(fin.quickNewPayment, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onNewRate,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("overview_new_rate_button")
                    ) {
                        Icon(Icons.Outlined.PriceChange, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(fin.quickNewRate, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (overview.monthlyTrends.isNotEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    StudioCard {
                        SectionHeader(title = fin.monthlyTrendsTitle)
                        Spacer(Modifier.height(10.dp))
                        val recentMonths = overview.monthlyTrends.takeLast(6)
                        val maxAmount = recentMonths.maxOf { maxOf(it.approvedWorkIrr, it.paidIrr) }.coerceAtLeast(1L)
                        recentMonths.forEach { trend ->
                            val monthName = JalaliDateUtil.monthName(trend.jalaliMonth, isFa)
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("$monthName ${strings.formatInt(trend.jalaliYear)}", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "${strings.formatIrr(trend.approvedWorkIrr)} / ${strings.formatIrr(trend.paidIrr)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { (trend.approvedWorkIrr.toFloat() / maxAmount.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(2.dp))
                                LinearProgressIndicator(
                                    progress = { (trend.paidIrr.toFloat() / maxAmount.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(4.dp),
                                    color = CalendarCompletedGreen
                                )
                            }
                        }
                    }
                }
            }
        }

        if (overview.employeePayrolls.isNotEmpty()) {
            item {
                SectionHeader(title = fin.employeeBalancesTitle, modifier = Modifier.widthIn(max = 920.dp))
            }
            items(overview.employeePayrolls, key = { "ov_emp_${it.member.id}" }) { emp ->
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    StudioCard(
                        onClick = { onOpenEmployeePayroll(emp.member.id) },
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.testTag("overview_emp_${emp.member.id}")
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(emp.member.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${fin.totalApprovedWork}: ${strings.formatIrr(emp.allTimeApprovedEarningsIrr)} • ${fin.totalPaid}: ${strings.formatIrr(emp.allTimeTotalPaidIrr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = strings.formatIrr(emp.outstandingBalanceIrr),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (emp.outstandingBalanceIrr > 0L) CalendarAttentionOrange else CalendarCompletedGreen
                            )
                        }
                    }
                }
            }
        }

        if (overview.projectFinancials.isNotEmpty()) {
            item {
                SectionHeader(title = fin.projectCostsTitle, modifier = Modifier.widthIn(max = 920.dp))
            }
            items(overview.projectFinancials, key = { "ov_proj_${it.project.id}" }) { proj ->
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    StudioCard(
                        onClick = { onOpenProjectFinancials(proj.project.id) },
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.testTag("overview_proj_${proj.project.id}")
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.project.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${fin.totalPaid}: ${strings.formatIrr(proj.totalPaidIrr)} • ${fin.outstandingLiabilities}: ${strings.formatIrr(proj.outstandingLiabilitiesIrr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = strings.formatIrr(proj.totalRecordedCostIrr),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogTabContent(uiState: FinancialsUiState) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("financial_audit_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (uiState.auditLogs.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = fin.noAuditLogsEmpty,
                        subtitle = fin.offlineNotice
                    )
                }
            }
        } else {
            items(uiState.auditLogs, key = { it.id }) { log ->
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    StudioCard(contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.financialAuditActionLabel(log.action), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text(strings.formatDigits(log.occurredAtJalali), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(log.summary, style = MaterialTheme.typography.bodySmall)
                        log.amountIrr?.let { amt ->
                            Spacer(Modifier.height(2.dp))
                            Text(strings.formatIrr(amt), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
