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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.fin
import com.example.core.localization.financialRecordTypeLabel
import com.example.core.localization.formatIrr
import com.example.core.localization.paymentMethodLabel
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.FinancialRecordType
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecordWithDetails
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkRecordWithDetails
import com.example.data.repository.FinancialMath
import com.example.ui.components.ArmanConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.CalendarCompletedGreen
import com.example.ui.theme.CalendarImportantRed
import com.example.ui.theme.CalendarPlannedBlue
import com.example.ui.theme.StatusArchivedColor
import com.example.ui.viewmodel.FinancialsUiState
import com.example.ui.viewmodel.OverpaymentPromptState

@Composable
fun PaymentsTabContent(
    uiState: FinancialsUiState,
    onOpenPaymentEditor: () -> Unit,
    onReversePayment: (PaymentRecordWithDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("financial_payments_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                Button(
                    onClick = onOpenPaymentEditor,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("record_payment_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(fin.quickNewPayment)
                }
            }
        }

        if (uiState.filteredPayments.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.Payments,
                        title = fin.noPaymentsEmpty,
                        subtitle = fin.unallocatedHint,
                        actionLabel = fin.quickNewPayment,
                        onActionClick = onOpenPaymentEditor,
                        actionTag = "empty_record_payment_button"
                    )
                }
            }
        } else {
            items(uiState.filteredPayments, key = { it.record.id }) { item ->
                Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                    PaymentCard(
                        item = item,
                        onReverse = { onReversePayment(item) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentCard(
    item: PaymentRecordWithDetails,
    onReverse: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    val rec = item.record
    val isReversalEntry = rec.recordType == FinancialRecordType.PAYMENT_REVERSAL
    val isCountable = FinancialMath.isCountablePayment(rec)

    StudioCard(modifier = Modifier.testTag("payment_card_${rec.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.member?.fullName ?: "-", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val meta = listOfNotNull(
                    item.project?.name,
                    strings.formatDigits(rec.recordDateJalali),
                    rec.referenceNumber.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = strings.formatIrr(rec.amountIrr),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = when {
                    rec.isReversed -> StatusArchivedColor
                    isReversalEntry -> CalendarImportantRed
                    else -> CalendarCompletedGreen
                }
            )
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(
                label = strings.financialRecordTypeLabel(rec.recordType),
                accentColor = if (isReversalEntry) CalendarImportantRed else CalendarPlannedBlue
            )
            StatusPill(
                label = strings.paymentMethodLabel(rec.paymentMethod),
                accentColor = MaterialTheme.colorScheme.secondary
            )
            if (rec.isReversed) {
                StatusPill(label = fin.reversedBadge, accentColor = CalendarImportantRed)
            }
        }

        if (isCountable) {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${fin.allocatedTotalLabel}: ${strings.formatIrr(item.allocatedTotalIrr)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "${fin.unallocatedRemainderLabel}: ${strings.formatIrr(item.unallocatedIrr)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (item.allocations.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            item.allocations.forEach { alloc ->
                Text(
                    text = "• ${alloc.workRecord?.activityName ?: alloc.allocation.approvedWorkRecordId}: ${strings.formatIrr(alloc.allocation.allocatedAmountIrr)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (rec.description.isNotBlank() || rec.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = rec.description.ifBlank { rec.notes },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (isCountable && onReverse != null) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onReverse,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("reverse_payment_${rec.id}")
            ) {
                Icon(Icons.Outlined.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(fin.reversePaymentAction)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentEditorSheet(
    initialMemberId: String?,
    initialProjectId: String?,
    members: List<TeamMemberEntity>,
    projects: List<ProjectEntity>,
    approvedWorks: List<WorkRecordWithDetails>,
    onDismiss: () -> Unit,
    onSave: (
        memberId: String,
        projectId: String?,
        amountIrr: Long,
        method: PaymentMethod,
        recordDateEpochMillis: Long,
        description: String,
        referenceNumber: String,
        notes: String,
        allocations: List<Pair<String, Long>>
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedMemberId by remember(initialMemberId, members) {
        mutableStateOf(initialMemberId ?: members.firstOrNull()?.id.orEmpty())
    }
    var memberExpanded by remember { mutableStateOf(false) }

    var selectedProjectId by remember(initialProjectId) { mutableStateOf(initialProjectId) }
    var projExpanded by remember { mutableStateOf(false) }

    var method by remember { mutableStateOf(PaymentMethod.BANK_TRANSFER) }
    var amountText by remember { mutableStateOf("") }
    var dateJalali by remember { mutableStateOf(JalaliDateUtil.currentJalaliString(false)) }
    var referenceNumber by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val allocationSelections = remember(selectedMemberId) { mutableStateMapOf<String, Long>() }
    val memberPayableWorks = remember(approvedWorks, selectedMemberId) {
        approvedWorks.filter {
            it.record.memberId == selectedMemberId &&
                it.record.approvalStatus == WorkApprovalStatus.APPROVED &&
                it.remainingPayableIrr > 0L
        }
    }

    val allocatedSum = FinancialMath.safeSum(allocationSelections.values.toList())
    val enteredAmount = amountText.toLongOrNull() ?: 0L
    val unallocatedRemainder = (enteredAmount - allocatedSum).coerceAtLeast(0L)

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
            Text(fin.quickNewPayment, style = MaterialTheme.typography.titleLarge)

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
                            onClick = {
                                selectedMemberId = m.id
                                allocationSelections.clear()
                                memberExpanded = false
                            }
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

            Text(fin.paymentMethodLabel, style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { m ->
                    FilterChip(
                        selected = method == m,
                        onClick = { method = m },
                        label = { Text(strings.paymentMethodLabel(m)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = JalaliDateUtil.toLatinDigits(it).filter(Char::isDigit)
                        errorMessage = null
                    },
                    label = { Text(fin.paymentAmountIrr) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("payment_amount_input")
                )
                OutlinedTextField(
                    value = dateJalali,
                    onValueChange = { dateJalali = it; errorMessage = null },
                    label = { Text(fin.paymentDateJalali) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (memberPayableWorks.isNotEmpty()) {
                Text(fin.allocateToApprovedWorkTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(fin.unallocatedHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                memberPayableWorks.forEach { workItem ->
                    val wid = workItem.record.id
                    val currentAlloc = allocationSelections[wid] ?: 0L
                    val isSelected = currentAlloc > 0L
                    StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, contentPadding = PaddingValues(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        val suggested = if (enteredAmount > allocatedSum) {
                                            minOf(workItem.remainingPayableIrr, enteredAmount - allocatedSum)
                                        } else {
                                            workItem.remainingPayableIrr
                                        }
                                        val safeAmt = suggested.coerceAtLeast(1L).coerceAtMost(workItem.remainingPayableIrr)
                                        allocationSelections[wid] = safeAmt
                                        if (amountText.isBlank()) {
                                            amountText = FinancialMath.safeSum(allocationSelections.values.toList()).toString()
                                        }
                                    } else {
                                        allocationSelections.remove(wid)
                                    }
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(workItem.record.activityName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${fin.outstandingBalance}: ${strings.formatIrr(workItem.remainingPayableIrr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isSelected) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = currentAlloc.toString(),
                                onValueChange = { raw ->
                                    val digits = JalaliDateUtil.toLatinDigits(raw).filter(Char::isDigit).toLongOrNull() ?: 0L
                                    allocationSelections[wid] = digits.coerceAtMost(workItem.remainingPayableIrr)
                                },
                                label = { Text(fin.allocatedTotalLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${fin.allocatedTotalLabel}: ${strings.formatIrr(allocatedSum)}", style = MaterialTheme.typography.labelMedium)
                    Text("${fin.unallocatedRemainderLabel}: ${strings.formatIrr(unallocatedRemainder)}", style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedTextField(
                value = referenceNumber,
                onValueChange = { referenceNumber = it },
                label = { Text(fin.paymentReference) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("payment_ref_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(fin.paymentDescription) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("payment_desc_input")
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.taskNotesLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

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
                        val amt = amountText.toLongOrNull()
                        val epoch = JalaliDateUtil.parseJalaliToEpochMillis(dateJalali)
                        when {
                            selectedMemberId.isBlank() || amt == null || amt <= 0L ->
                                errorMessage = strings.requiredFieldError
                            epoch == null ->
                                errorMessage = strings.invalidJalaliDateError
                            allocatedSum > amt ->
                                errorMessage = "${fin.allocatedTotalLabel} > ${fin.paymentAmountIrr}"
                            else -> {
                                onSave(
                                    selectedMemberId,
                                    selectedProjectId,
                                    amt,
                                    method,
                                    epoch,
                                    description,
                                    referenceNumber,
                                    notes,
                                    allocationSelections.entries.filter { it.value > 0L }.map { it.key to it.value }
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("save_payment_button")
                ) { Text(strings.save) }
            }
        }
    }
}

@Composable
fun ReversePaymentDialog(
    payment: PaymentRecordWithDetails,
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
        title = { Text(fin.reversePaymentAction) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${payment.member?.fullName ?: ""} • ${strings.formatIrr(payment.record.amountIrr)}")
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; hasError = false },
                    label = { Text(fin.reversalReasonLabel) },
                    isError = hasError,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("reverse_payment_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (reason.isBlank()) hasError = true else onConfirm(reason) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_reverse_payment_button")
            ) { Text(strings.confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun OverpaymentConfirmDialog(
    prompt: OverpaymentPromptState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.fin()
    ArmanConfirmDialog(
        title = fin.overpaymentWarningTitle,
        message = fin.overpaymentWarningBody.format(strings.formatIrr(prompt.outstandingBeforeIrr)),
        confirmLabel = strings.confirm,
        dismissLabel = strings.cancel,
        isDestructive = true,
        confirmTag = "confirm_overpayment_button",
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}
