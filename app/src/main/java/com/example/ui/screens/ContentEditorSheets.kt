package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.ContentItemEntity
import com.example.data.local.entity.CustomContentTypeEntity
import com.example.data.local.entity.ProductionStageRecordEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.StageTemplateEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ContentStatus
import com.example.data.model.MemberStatus
import com.example.data.model.ProductionStageStatus
import com.example.ui.components.StudioCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContentEditorSheet(
    editingItem: ContentItemEntity?,
    projects: List<ProjectEntity>,
    contentTypes: List<CustomContentTypeEntity>,
    occasions: List<CalendarOccasionEntity>,
    campaigns: List<CampaignEntity>,
    initialCampaignId: String? = null,
    onAddCustomContentType: (nameFa: String, nameEn: String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        editingId: String?,
        projectId: String,
        title: String,
        contentType: String,
        contentTypeId: String?,
        description: String,
        occasionId: String?,
        campaignId: String?,
        status: ContentStatus,
        plannedProductionEpochMillis: Long?,
        plannedDeliveryEpochMillis: Long?,
        plannedPublicationEpochMillis: Long?,
        actualProductionEpochMillis: Long?,
        actualDeliveryEpochMillis: Long?,
        actualPublicationEpochMillis: Long?,
        internalNotes: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedProject by remember(editingItem, projects) {
        mutableStateOf(
            projects.firstOrNull { it.id == editingItem?.projectId } ?: projects.first()
        )
    }
    var projectExpanded by remember { mutableStateOf(false) }

    var title by remember(editingItem) { mutableStateOf(editingItem?.title.orEmpty()) }
    val defaultTypeLabel = contentTypes.firstOrNull()?.let {
        if (strings.language == AppLanguage.FA) it.nameFa else it.nameEn
    } ?: "Reels"
    var selectedTypeLabel by remember(editingItem, contentTypes) {
        mutableStateOf(editingItem?.contentType ?: defaultTypeLabel)
    }
    var selectedTypeId by remember(editingItem, contentTypes) {
        mutableStateOf(editingItem?.contentTypeId ?: contentTypes.firstOrNull()?.id)
    }

    var description by remember(editingItem) { mutableStateOf(editingItem?.description.orEmpty()) }
    var selectedOccasionId by remember(editingItem) { mutableStateOf(editingItem?.occasionId) }
    var occasionExpanded by remember { mutableStateOf(false) }
    var selectedCampaignId by remember(editingItem, initialCampaignId) {
        mutableStateOf(editingItem?.campaignId ?: initialCampaignId)
    }
    var campaignExpanded by remember { mutableStateOf(false) }

    var status by remember(editingItem) { mutableStateOf(editingItem?.status ?: ContentStatus.PLANNED) }

    val todayStr = remember { JalaliDateUtil.currentJalaliString(false) }
    var plannedProdStr by remember(editingItem) {
        mutableStateOf(editingItem?.plannedProductionJalali ?: if (editingItem == null) todayStr else "")
    }
    var plannedDelivStr by remember(editingItem) { mutableStateOf(editingItem?.plannedDeliveryJalali.orEmpty()) }
    var plannedPubStr by remember(editingItem) { mutableStateOf(editingItem?.plannedPublicationJalali.orEmpty()) }
    var actualProdStr by remember(editingItem) { mutableStateOf(editingItem?.actualProductionJalali.orEmpty()) }
    var actualDelivStr by remember(editingItem) { mutableStateOf(editingItem?.actualDeliveryJalali.orEmpty()) }
    var actualPubStr by remember(editingItem) { mutableStateOf(editingItem?.actualPublicationJalali.orEmpty()) }
    var notes by remember(editingItem) { mutableStateOf(editingItem?.internalNotes.orEmpty()) }

    var titleError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var showCustomTypeDialog by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (editingItem == null) strings.addContentItem else strings.editContentItem,
                style = MaterialTheme.typography.titleLarge
            )

            ExposedDropdownMenuBox(
                expanded = projectExpanded,
                onExpandedChange = { projectExpanded = !projectExpanded }
            ) {
                OutlinedTextField(
                    value = selectedProject.name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.contentProjectLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = projectExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = projectExpanded,
                    onDismissRequest = { projectExpanded = false }
                ) {
                    projects.forEach { p ->
                        DropdownMenuItem(
                            text = { Text("${p.name} (${p.clientName})") },
                            onClick = {
                                selectedProject = p
                                projectExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = null
                },
                label = { Text(strings.contentTitleLabel) },
                isError = titleError != null,
                supportingText = titleError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("content_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.contentTypeLabel, style = MaterialTheme.typography.labelLarge)
                TextButton(
                    onClick = { showCustomTypeDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.addCustomContentType)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                contentTypes.forEach { type ->
                    val label = if (strings.language == AppLanguage.FA) type.nameFa else type.nameEn
                    FilterChip(
                        selected = selectedTypeId == type.id || selectedTypeLabel == label,
                        onClick = {
                            selectedTypeLabel = label
                            selectedTypeId = type.id
                        },
                        label = { Text(label) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.contentDescriptionLabel) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Occasion & Campaign optional associations
            val occasionName = occasions.firstOrNull { it.id == selectedOccasionId }?.let {
                if (strings.language == AppLanguage.FA) it.titleFa else it.titleEn
            } ?: strings.noneOption
            ExposedDropdownMenuBox(
                expanded = occasionExpanded,
                onExpandedChange = { occasionExpanded = !occasionExpanded }
            ) {
                OutlinedTextField(
                    value = occasionName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.contentOccasionOptional) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = occasionExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = occasionExpanded,
                    onDismissRequest = { occasionExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.noneOption) },
                        onClick = {
                            selectedOccasionId = null
                            occasionExpanded = false
                        }
                    )
                    occasions.forEach { occ ->
                        val label = if (strings.language == AppLanguage.FA) occ.titleFa else occ.titleEn
                        DropdownMenuItem(
                            text = { Text("$label (${occ.jalaliYear}/${occ.jalaliMonth}/${occ.jalaliDay})") },
                            onClick = {
                                selectedOccasionId = occ.id
                                occasionExpanded = false
                            }
                        )
                    }
                }
            }

            val campaignName = campaigns.firstOrNull { it.id == selectedCampaignId }?.title ?: strings.noneOption
            ExposedDropdownMenuBox(
                expanded = campaignExpanded,
                onExpandedChange = { campaignExpanded = !campaignExpanded }
            ) {
                OutlinedTextField(
                    value = campaignName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.contentCampaignOptional) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = campaignExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = campaignExpanded,
                    onDismissRequest = { campaignExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.noneOption) },
                        onClick = {
                            selectedCampaignId = null
                            campaignExpanded = false
                        }
                    )
                    campaigns.forEach { camp ->
                        DropdownMenuItem(
                            text = { Text(camp.title) },
                            onClick = {
                                selectedCampaignId = camp.id
                                campaignExpanded = false
                            }
                        )
                    }
                }
            }

            Text(
                text = strings.contentPlannedDatesTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = plannedProdStr,
                    onValueChange = { plannedProdStr = it; dateError = null },
                    label = { Text(strings.plannedProductionDateLabel) },
                    placeholder = { Text(strings.projectDateHint) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("content_planned_prod_input")
                )
                OutlinedTextField(
                    value = plannedDelivStr,
                    onValueChange = { plannedDelivStr = it; dateError = null },
                    label = { Text(strings.plannedDeliveryDateLabel) },
                    placeholder = { Text(strings.projectDateHint) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("content_planned_deliv_input")
                )
            }
            OutlinedTextField(
                value = plannedPubStr,
                onValueChange = { plannedPubStr = it; dateError = null },
                label = { Text(strings.plannedPublicationDateLabel) },
                placeholder = { Text(strings.projectDateHint) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("content_planned_pub_input")
            )

            if (editingItem != null) {
                Text(
                    text = strings.contentActualDatesTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = actualProdStr,
                        onValueChange = { actualProdStr = it; dateError = null },
                        label = { Text(strings.actualProductionDateLabel) },
                        placeholder = { Text(strings.projectDateHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = actualDelivStr,
                        onValueChange = { actualDelivStr = it; dateError = null },
                        label = { Text(strings.actualDeliveryDateLabel) },
                        placeholder = { Text(strings.projectDateHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = actualPubStr,
                    onValueChange = { actualPubStr = it; dateError = null },
                    label = { Text(strings.actualPublicationDateLabel) },
                    placeholder = { Text(strings.projectDateHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            dateError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.contentInternalNotesLabel) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) { Text(strings.cancel) }
                Button(
                    onClick = {
                        if (title.trim().isEmpty()) {
                            titleError = strings.requiredFieldError
                            return@Button
                        }
                        val pProd = parseOptionalJalali(plannedProdStr)
                        val pDeliv = parseOptionalJalali(plannedDelivStr)
                        val pPub = parseOptionalJalali(plannedPubStr)
                        val aProd = parseOptionalJalali(actualProdStr)
                        val aDeliv = parseOptionalJalali(actualDelivStr)
                        val aPub = parseOptionalJalali(actualPubStr)
                        if (pProd.second || pDeliv.second || pPub.second || aProd.second || aDeliv.second || aPub.second) {
                            dateError = strings.invalidJalaliDateError
                            return@Button
                        }
                        onSave(
                            editingItem?.id,
                            selectedProject.id,
                            title,
                            selectedTypeLabel,
                            selectedTypeId,
                            description,
                            selectedOccasionId,
                            selectedCampaignId,
                            status,
                            pProd.first,
                            pDeliv.first,
                            pPub.first,
                            aProd.first,
                            aDeliv.first,
                            aPub.first,
                            notes
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("content_save_button")
                ) { Text(strings.save) }
            }
        }
    }

    if (showCustomTypeDialog) {
        var nameFa by remember { mutableStateOf("") }
        var nameEn by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomTypeDialog = false },
            title = { Text(strings.addCustomContentType) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameFa,
                        onValueChange = { nameFa = it },
                        label = { Text(strings.customContentTypeNameFa) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it },
                        label = { Text(strings.customContentTypeNameEn) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameFa.trim().isNotEmpty()) {
                            onAddCustomContentType(nameFa, nameEn)
                            selectedTypeLabel = if (strings.language == AppLanguage.FA) nameFa.trim() else nameEn.trim().ifEmpty { nameFa.trim() }
                            showCustomTypeDialog = false
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTypeDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StageEditorSheet(
    editingStage: ProductionStageRecordEntity?,
    availableMembers: List<TeamMemberEntity>,
    onDismiss: () -> Unit,
    onSave: (
        stageName: String,
        assignedMemberId: String?,
        status: ProductionStageStatus,
        plannedStartEpochMillis: Long?,
        plannedDeadlineEpochMillis: Long?,
        actualCompletionEpochMillis: Long?,
        plannedFeeIrr: Long?,
        activityQuantity: Double,
        notes: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var stageName by remember(editingStage) { mutableStateOf(editingStage?.stageName.orEmpty()) }
    var selectedMemberId by remember(editingStage) { mutableStateOf(editingStage?.assignedMemberId) }
    var memberMenuExpanded by remember { mutableStateOf(false) }
    var status by remember(editingStage) {
        mutableStateOf(editingStage?.status ?: ProductionStageStatus.PLANNED)
    }
    var plannedStartStr by remember(editingStage) { mutableStateOf(editingStage?.plannedStartDateJalali.orEmpty()) }
    var plannedDeadlineStr by remember(editingStage) { mutableStateOf(editingStage?.plannedDateJalali.orEmpty()) }
    var actualCompletionStr by remember(editingStage) { mutableStateOf(editingStage?.actualCompletionJalali.orEmpty()) }
    var feeStr by remember(editingStage) { mutableStateOf(editingStage?.plannedFeeIrr?.toString().orEmpty()) }
    var qtyStr by remember(editingStage) { mutableStateOf((editingStage?.activityQuantity ?: 1.0).toString()) }
    var notes by remember(editingStage) { mutableStateOf(editingStage?.notes.orEmpty()) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (editingStage == null) strings.addExtraStageAction else strings.editStageTitle,
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = stageName,
                onValueChange = { stageName = it; nameError = null },
                label = { Text(strings.stageNameLabel) },
                isError = nameError != null,
                supportingText = nameError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("stage_name_input")
            )

            val memberLabel = availableMembers.firstOrNull { it.id == selectedMemberId }?.fullName
                ?: strings.unassignedLabel
            ExposedDropdownMenuBox(
                expanded = memberMenuExpanded,
                onExpandedChange = { memberMenuExpanded = !memberMenuExpanded }
            ) {
                OutlinedTextField(
                    value = memberLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.stageAssigneeLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("stage_assignee_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = memberMenuExpanded,
                    onDismissRequest = { memberMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.unassignedLabel) },
                        onClick = {
                            selectedMemberId = null
                            memberMenuExpanded = false
                        }
                    )
                    availableMembers.filter { it.status == MemberStatus.ACTIVE || it.id == selectedMemberId }.forEach { member ->
                        DropdownMenuItem(
                            text = { Text(member.fullName) },
                            onClick = {
                                selectedMemberId = member.id
                                memberMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Text(strings.stageStatusLabel, style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProductionStageStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(strings.stageStatusLabel(st)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = plannedStartStr,
                    onValueChange = { plannedStartStr = it; dateError = null },
                    label = { Text(strings.stagePlannedStartLabel) },
                    placeholder = { Text(strings.projectDateHint) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = plannedDeadlineStr,
                    onValueChange = { plannedDeadlineStr = it; dateError = null },
                    label = { Text(strings.stagePlannedDeadlineLabel) },
                    placeholder = { Text(strings.projectDateHint) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = actualCompletionStr,
                onValueChange = { actualCompletionStr = it; dateError = null },
                label = { Text(strings.stageActualCompletionLabel) },
                placeholder = { Text(strings.projectDateHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            dateError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = feeStr,
                    onValueChange = { feeStr = it.filter(Char::isDigit) },
                    label = { Text(strings.stagePlannedFeeLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = qtyStr,
                    onValueChange = { qtyStr = it },
                    label = { Text(strings.stageActivityQtyLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }
            Text(
                text = strings.stageCostPrepHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.stageNotesLabel) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) { Text(strings.cancel) }
                Button(
                    onClick = {
                        if (stageName.trim().isEmpty()) {
                            nameError = strings.requiredFieldError
                            return@Button
                        }
                        val pStart = parseOptionalJalali(plannedStartStr)
                        val pDead = parseOptionalJalali(plannedDeadlineStr)
                        val aComp = parseOptionalJalali(actualCompletionStr)
                        if (pStart.second || pDead.second || aComp.second) {
                            dateError = strings.invalidJalaliDateError
                            return@Button
                        }
                        onSave(
                            stageName,
                            selectedMemberId,
                            status,
                            pStart.first,
                            pDead.first,
                            aComp.first,
                            feeStr.toLongOrNull(),
                            qtyStr.toDoubleOrNull() ?: 1.0,
                            notes
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("stage_save_button")
                ) { Text(strings.save) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StageTemplatesSheet(
    templates: List<StageTemplateEntity>,
    onAddTemplate: (nameFa: String, nameEn: String, defaultPlannedFeeIrr: Long?) -> Unit,
    onUpdateTemplate: (
        templateId: String,
        nameFa: String,
        nameEn: String,
        isEnabledForFutureContent: Boolean,
        defaultPlannedFeeIrr: Long?
    ) -> Unit,
    onMoveTemplateOrder: (templateId: String, moveUp: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCreateOrEdit by remember { mutableStateOf<StageTemplateEntity?>(null) }
    var creatingNew by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.stageTemplatesTitle, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(
                    onClick = { creatingNew = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.addStageTemplateAction)
                }
            }
            Text(
                text = strings.stageTemplatesSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            templates.forEachIndexed { idx, tpl ->
                StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.formatInt(tpl.sortOrder)}. ${if (strings.language == AppLanguage.FA) tpl.nameFa else tpl.nameEn}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            tpl.defaultPlannedFeeIrr?.let { fee ->
                                Text(
                                    text = "${strings.formatDigits(fee.toString())} IRR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (idx > 0) {
                                IconButton(onClick = { onMoveTemplateOrder(tpl.id, true) }) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < templates.lastIndex) {
                                IconButton(onClick = { onMoveTemplateOrder(tpl.id, false) }) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { showCreateOrEdit = tpl }) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.edit, modifier = Modifier.size(18.dp))
                            }
                            Switch(
                                checked = tpl.isEnabledForFutureContent,
                                onCheckedChange = { enabled ->
                                    onUpdateTemplate(
                                        tpl.id,
                                        tpl.nameFa,
                                        tpl.nameEn,
                                        enabled,
                                        tpl.defaultPlannedFeeIrr
                                    )
                                }
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.padding(bottom = 16.dp))
        }
    }

    if (creatingNew || showCreateOrEdit != null) {
        val editing = showCreateOrEdit
        var nameFa by remember(editing) { mutableStateOf(editing?.nameFa.orEmpty()) }
        var nameEn by remember(editing) { mutableStateOf(editing?.nameEn.orEmpty()) }
        var feeStr by remember(editing) { mutableStateOf(editing?.defaultPlannedFeeIrr?.toString().orEmpty()) }
        AlertDialog(
            onDismissRequest = { creatingNew = false; showCreateOrEdit = null },
            title = { Text(if (editing == null) strings.addStageTemplateAction else strings.edit) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameFa,
                        onValueChange = { nameFa = it },
                        label = { Text(strings.stageNameFaLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it },
                        label = { Text(strings.stageNameEnLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = feeStr,
                        onValueChange = { feeStr = it.filter(Char::isDigit) },
                        label = { Text(strings.stagePlannedFeeLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (nameFa.trim().isNotEmpty()) {
                        if (editing == null) {
                            onAddTemplate(nameFa, nameEn, feeStr.toLongOrNull())
                        } else {
                            onUpdateTemplate(
                                editing.id,
                                nameFa,
                                nameEn,
                                editing.isEnabledForFutureContent,
                                feeStr.toLongOrNull()
                            )
                        }
                        creatingNew = false
                        showCreateOrEdit = null
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { creatingNew = false; showCreateOrEdit = null }) { Text(strings.cancel) }
            }
        )
    }
}

private fun parseOptionalJalali(raw: String): Pair<Long?, Boolean> {
    if (raw.isBlank()) return null to false
    val parsed = JalaliDateUtil.parseJalaliToEpochMillis(raw)
    return if (parsed == null) null to true else parsed to false
}
