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
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.fin
import com.example.core.localization.formatIrr
import com.example.core.localization.workApprovalStatusLabel
import com.example.core.localization.workSourceTypeLabel
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.ActivityRateEntity
import com.example.data.local.entity.ApprovedWorkRecordEntity
import com.example.data.local.entity.CustomActivityCategoryEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AppLanguage
import com.example.data.model.EligibleWorkSourceItem
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkRecordWithDetails
import com.example.data.model.WorkSourceType
import com.example.data.repository.FinancialMath
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.CalendarAttentionOrange
import com.example.ui.theme.CalendarCompletedGreen
import com.example.ui.theme.CalendarImportantRed
import com.example.ui.theme.CalendarPlannedBlue
import com.example.ui.theme.StatusArchivedColor
import com.example.ui.viewmodel.FinancialsUiState

fun workApprovalStatusColor(status: WorkApprovalStatus): Color = when (status) {
    WorkApprovalStatus.DRAFT -> CalendarPlannedBlue
    WorkApprovalStatus.PENDING_APPROVAL -> CalendarAttentionOrange
    WorkApprovalStatus.APPROVED -> CalendarCompletedGreen
    WorkApprovalStatus.REJECTED -> CalendarImportantRed
    WorkApprovalStatus.REVERSED -> StatusArchivedColor
}

@Composable
fun WorkAndApprovalsTabContent(
    uiState: FinancialsUiState,
    onWorkStatusFilterChange: (WorkApprovalStatus?) -> Unit,
    onCreateDraftFromTask: (String) -> Unit,
    onCreateDraftFromStage: (String) -> Unit,
    onOpenManualWorkEditor: () -> Unit,
    onOpenEditWork: (ApprovedWorkRecordEntity) -> Unit,
    onSubmitForApproval: (String) -> Unit,
    onApproveWork: (WorkRecordWithDetails) -> Unit,
    onRejectWork: (WorkRecordWithDetails) -> Unit,
    onReverseWork: (WorkRecordWithDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("financial_work_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenManualWorkEditor,
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("manual_work_entry_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(fin.manualWorkButton)
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.workStatusFilter == null,
                                onClick = { onWorkStatusFilterChange(null) },
                                label = { Text(strings.filterAll) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        items(WorkApprovalStatus.entries) { status ->
                            FilterChip(
                                selected = uiState.workStatusFilter == status,
                                onClick = {
                                    onWorkStatusFilterChange(if (uiState.workStatusFilter == status) null else status)
                                },
                                label = { Text(strings.workApprovalStatusLabel(status)) },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("work_status_filter_${status.name}")
                            )
                        }
                    }
                }
            }
        }

        if (uiState.eligibleSources.isNotEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        SectionHeader(
                            title = fin.completedSourcesTitle,
                            trailingText = strings.formatInt(uiState.eligibleSources.size)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = fin.completedSourcesSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        uiState.eligibleSources.take(10).forEach { src ->
                            EligibleSourceRow(
                                source = src,
                                onCreateDraft = {
                                    when (src.sourceType) {
                                        WorkSourceType.TASK -> onCreateDraftFromTask(src.sourceId)
                                        WorkSourceType.PRODUCTION_STAGE -> onCreateDraftFromStage(src.sourceId)
                                        WorkSourceType.MANUAL -> Unit
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (uiState.filteredWorkRecords.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.AssignmentTurnedIn,
                        title = fin.noWorkRecordsEmpty,
                        subtitle = fin.completedSourcesSubtitle,
                        actionLabel = fin.manualWorkButton,
                        onActionClick = onOpenManualWorkEditor,
                        actionTag = "empty_manual_work_button"
                    )
                }
            }
        } else {
            items(uiState.filteredWorkRecords, key = { it.record.id }) { item ->
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    WorkRecordCard(
                        item = item,
                        onEdit = { onOpenEditWork(item.record) },
                        onSubmit = { onSubmitForApproval(item.record.id) },
                        onApprove = { onApproveWork(item) },
                        onReject = { onRejectWork(item) },
                        onReverse = { onReverseWork(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EligibleSourceRow(
    source: EligibleWorkSourceItem,
    onCreateDraft: () -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    StudioCard(
        containerColor = MaterialTheme.colorScheme.surface,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.padding(vertical = 4.dp).testTag("eligible_source_${source.sourceId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(source.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = listOfNotNull(
                    source.member?.fullName,
                    source.project?.name,
                    strings.formatDigits(source.completedDateJalali)
                ).joinToString(" • ")
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(
                onClick = onCreateDraft,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("create_draft_${source.sourceId}")
            ) {
                Text(fin.createDraftButton, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkRecordCard(
    item: WorkRecordWithDetails,
    onEdit: () -> Unit,
    onSubmit: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onReverse: () -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    val rec = item.record

    StudioCard(modifier = Modifier.testTag("work_card_${rec.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(rec.activityName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val ownerLine = listOfNotNull(
                    item.member?.fullName,
                    item.project?.name,
                    strings.formatDigits(rec.workDateJalali)
                ).joinToString(" • ")
                Text(ownerLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusPill(
                label = strings.workApprovalStatusLabel(rec.approvalStatus),
                accentColor = workApprovalStatusColor(rec.approvalStatus)
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${strings.formatInt(rec.quantity.toInt())} ${rec.unitName} × ${strings.formatIrr(rec.unitRateIrr)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = strings.formatIrr(rec.totalAmountIrr),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(label = rec.categoryLabel, accentColor = MaterialTheme.colorScheme.secondary)
            StatusPill(label = strings.workSourceTypeLabel(rec.sourceType), accentColor = CalendarPlannedBlue)
            if (rec.approvalStatus == WorkApprovalStatus.APPROVED) {
                StatusPill(label = fin.snapshotLockedBadge, accentColor = CalendarCompletedGreen)
            }
            if (rec.rateOverriddenManually) {
                StatusPill(label = fin.manualOverrideBadge, accentColor = CalendarAttentionOrange)
            }
            if (item.sourceReopenedAfterApproval) {
                StatusPill(label = fin.reopenedWarningBadge, accentColor = CalendarImportantRed)
            }
        }

        if (rec.approvalStatus == WorkApprovalStatus.APPROVED) {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${fin.allocatedPaid}: ${strings.formatIrr(item.allocatedPaidIrr)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CalendarCompletedGreen
                )
                Text(
                    "${fin.outstandingBalance}: ${strings.formatIrr(item.remainingPayableIrr)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (item.remainingPayableIrr > 0L) CalendarAttentionOrange else StatusArchivedColor
                )
            }
        }

        if (rec.rejectionReason.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = CalendarImportantRed, modifier = Modifier.size(16.dp))
                Text(rec.rejectionReason, style = MaterialTheme.typography.bodySmall, color = CalendarImportantRed)
            }
        }

        if (rec.approvalStatus != WorkApprovalStatus.REVERSED) {
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (rec.approvalStatus == WorkApprovalStatus.DRAFT ||
                    rec.approvalStatus == WorkApprovalStatus.PENDING_APPROVAL ||
                    rec.approvalStatus == WorkApprovalStatus.REJECTED
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_work_${rec.id}")
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(strings.edit)
                    }
                }
                if (rec.approvalStatus == WorkApprovalStatus.DRAFT || rec.approvalStatus == WorkApprovalStatus.REJECTED) {
                    FilledTonalButton(
                        onClick = onSubmit,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("submit_work_${rec.id}")
                    ) {
                        Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(fin.submitApprovalButton)
                    }
                }
                if (rec.approvalStatus == WorkApprovalStatus.DRAFT || rec.approvalStatus == WorkApprovalStatus.PENDING_APPROVAL) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("approve_work_${rec.id}")
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(fin.approveButton)
                    }
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("reject_work_${rec.id}")
                    ) {
                        Icon(Icons.Outlined.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(fin.rejectButton)
                    }
                }
                if (rec.approvalStatus == WorkApprovalStatus.APPROVED) {
                    OutlinedButton(
                        onClick = onReverse,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("reverse_work_${rec.id}")
                    ) {
                        Icon(Icons.Outlined.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(fin.reverseCorrectButton)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkRecordEditorSheet(
    editingWork: ApprovedWorkRecordEntity?,
    members: List<TeamMemberEntity>,
    projects: List<ProjectEntity>,
    categories: List<CustomActivityCategoryEntity>,
    findApplicableRate: suspend (categoryKey: String, projectId: String?, dateJalali: String) -> ActivityRateEntity?,
    onDismiss: () -> Unit,
    onSave: (
        editingWorkId: String?,
        memberId: String,
        projectId: String?,
        activityName: String,
        categoryKey: String,
        categoryLabel: String,
        workDescription: String,
        workDateEpochMillis: Long,
        quantity: Long,
        unitName: String,
        unitRateIrr: Long,
        appliedRateId: String?,
        rateOverriddenManually: Boolean,
        submitImmediately: Boolean,
        notes: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    val isFa = strings.language == AppLanguage.FA
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedMemberId by remember(editingWork, members) {
        mutableStateOf(editingWork?.memberId ?: members.firstOrNull()?.id.orEmpty())
    }
    var memberExpanded by remember { mutableStateOf(false) }

    var selectedProjectId by remember(editingWork) { mutableStateOf(editingWork?.projectId) }
    var projExpanded by remember { mutableStateOf(false) }

    val initialCat = remember(editingWork, categories) {
        categories.firstOrNull { it.key == editingWork?.categoryKey } ?: categories.firstOrNull()
    }
    var selectedCategory by remember(editingWork, categories) { mutableStateOf(initialCat) }
    var catExpanded by remember { mutableStateOf(false) }

    var activityName by remember(editingWork) { mutableStateOf(editingWork?.activityName.orEmpty()) }
    var workDescription by remember(editingWork) { mutableStateOf(editingWork?.workDescription.orEmpty()) }
    var workDateJalali by remember(editingWork) {
        mutableStateOf(editingWork?.workDateJalali ?: JalaliDateUtil.currentJalaliString(false))
    }
    var quantityText by remember(editingWork) { mutableStateOf((editingWork?.quantity ?: 1L).toString()) }
    var unitName by remember(editingWork) { mutableStateOf(editingWork?.unitName ?: if (isFa) "عدد" else "unit") }
    var unitRateText by remember(editingWork) { mutableStateOf(editingWork?.unitRateIrr?.toString().orEmpty()) }
    var appliedRateId by remember(editingWork) { mutableStateOf(editingWork?.appliedRateId) }
    var rateOverriddenManually by remember(editingWork) { mutableStateOf(editingWork?.rateOverriddenManually ?: false) }
    var submitImmediately by remember(editingWork) { mutableStateOf(true) }
    var notes by remember(editingWork) { mutableStateOf(editingWork?.notes.orEmpty()) }
    var autoRateHint by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(editingWork?.id, selectedCategory?.key, selectedProjectId, workDateJalali) {
        val catKey = selectedCategory?.key ?: return@LaunchedEffect
        val validDate = JalaliDateUtil.parseJalali(workDateJalali)?.formatted(false) ?: return@LaunchedEffect
        if (editingWork == null || !rateOverriddenManually) {
            val matched = findApplicableRate(catKey, selectedProjectId, validDate)
            if (matched != null) {
                appliedRateId = matched.id
                if (editingWork == null) {
                    unitRateText = matched.unitRateIrr.toString()
                    unitName = matched.defaultUnit
                    if (activityName.isBlank()) activityName = matched.activityName
                    autoRateHint = true
                }
            } else {
                appliedRateId = null
                autoRateHint = false
            }
        }
    }

    val liveQty = quantityText.toLongOrNull() ?: 0L
    val liveRate = unitRateText.toLongOrNull() ?: 0L
    val liveTotal = runCatching { FinancialMath.safeMultiply(liveQty, liveRate) }.getOrDefault(0L)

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
                text = if (editingWork == null) fin.manualWorkButton else "${strings.edit}: ${editingWork.activityName}",
                style = MaterialTheme.typography.titleLarge
            )

            ExposedDropdownMenuBox(expanded = memberExpanded, onExpandedChange = { memberExpanded = it }) {
                val memberLabel = members.firstOrNull { it.id == selectedMemberId }?.fullName ?: ""
                OutlinedTextField(
                    value = memberLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.taskAssigneeLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = memberExpanded, onDismissRequest = { memberExpanded = false }) {
                    members.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m.fullName) },
                            onClick = { selectedMemberId = m.id; memberExpanded = false }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = projExpanded, onExpandedChange = { projExpanded = it }) {
                val projLabel = projects.firstOrNull { it.id == selectedProjectId }?.name ?: strings.taskNoProjectLabel
                OutlinedTextField(
                    value = projLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.taskProjectLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = projExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = projExpanded, onDismissRequest = { projExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(strings.taskNoProjectLabel) },
                        onClick = { selectedProjectId = null; projExpanded = false }
                    )
                    projects.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.name) },
                            onClick = { selectedProjectId = p.id; projExpanded = false }
                        )
                    }
                }
            }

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
                            onClick = {
                                selectedCategory = cat
                                rateOverriddenManually = false
                                catExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = activityName,
                onValueChange = { activityName = it; errorMessage = null },
                label = { Text(fin.workActivityName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("work_activity_input")
            )

            OutlinedTextField(
                value = workDateJalali,
                onValueChange = { workDateJalali = it; errorMessage = null },
                label = { Text(fin.workDateJalali) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("work_date_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = JalaliDateUtil.toLatinDigits(it).filter(Char::isDigit); errorMessage = null },
                    label = { Text(fin.workQuantity) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("work_qty_input")
                )
                OutlinedTextField(
                    value = unitName,
                    onValueChange = { unitName = it },
                    label = { Text(fin.workUnitName) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = unitRateText,
                onValueChange = {
                    unitRateText = JalaliDateUtil.toLatinDigits(it).filter(Char::isDigit)
                    rateOverriddenManually = true
                    errorMessage = null
                },
                label = { Text(fin.workUnitRateIrr) },
                supportingText = if (autoRateHint && !rateOverriddenManually) {
                    { Text(fin.autoRateAppliedHint) }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("work_rate_input")
            )

            StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, contentPadding = PaddingValues(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(fin.workTotalIrr, style = MaterialTheme.typography.titleSmall)
                    Text(strings.formatIrr(liveTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }

            OutlinedTextField(
                value = workDescription,
                onValueChange = { workDescription = it },
                label = { Text(fin.workDescription) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.taskNotesLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (editingWork == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(fin.submitForApprovalSwitch, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = submitImmediately, onCheckedChange = { submitImmediately = it })
                }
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
                        val parsedEpoch = JalaliDateUtil.parseJalaliToEpochMillis(workDateJalali)
                        val qty = quantityText.toLongOrNull()
                        val rate = unitRateText.toLongOrNull()
                        when {
                            selectedMemberId.isBlank() || activityName.isBlank() || qty == null || qty <= 0L || rate == null ->
                                errorMessage = strings.requiredFieldError
                            parsedEpoch == null ->
                                errorMessage = strings.invalidJalaliDateError
                            else -> {
                                val cat = selectedCategory
                                onSave(
                                    editingWork?.id,
                                    selectedMemberId,
                                    selectedProjectId,
                                    activityName,
                                    cat?.key ?: "OTHER_CUSTOM",
                                    cat?.let { if (isFa) it.nameFa else it.nameEn } ?: "Other",
                                    workDescription,
                                    parsedEpoch,
                                    qty,
                                    unitName,
                                    rate,
                                    appliedRateId,
                                    rateOverriddenManually,
                                    submitImmediately,
                                    notes
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("save_work_button")
                ) { Text(strings.save) }
            }
        }
    }
}

@Composable
fun ApproveWorkDialog(
    work: WorkRecordWithDetails,
    onDismiss: () -> Unit,
    onConfirm: (adminNote: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(fin.approveButton) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${work.record.activityName} • ${strings.formatIrr(work.record.totalAmountIrr)}")
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(fin.approvalNoteOptional) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_approve_work_button")
            ) { Text(strings.confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun RejectWorkDialog(
    work: WorkRecordWithDetails,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    var reason by remember { mutableStateOf("") }
    var hasError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(fin.rejectButton) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(work.record.activityName)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; hasError = false },
                    label = { Text(fin.rejectionReasonLabel) },
                    isError = hasError,
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("reject_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (reason.isBlank()) hasError = true else onConfirm(reason)
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_reject_work_button")
            ) { Text(strings.confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun ReverseWorkDialog(
    work: WorkRecordWithDetails,
    onDismiss: () -> Unit,
    onConfirm: (reason: String, createDraft: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    var reason by remember { mutableStateOf("") }
    var createDraft by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(fin.reverseCorrectButton) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${work.record.activityName} • ${strings.formatIrr(work.record.totalAmountIrr)}")
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; hasError = false },
                    label = { Text(fin.reversalReasonLabel) },
                    isError = hasError,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("reverse_work_reason_input")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Checkbox(checked = createDraft, onCheckedChange = { createDraft = it })
                    Text(fin.createCorrectionDraftCheck, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (reason.isBlank()) hasError = true else onConfirm(reason, createDraft)
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_reverse_work_button")
            ) { Text(strings.confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
