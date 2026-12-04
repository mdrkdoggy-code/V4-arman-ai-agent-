package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.data.local.entity.ContentItemEntity
import com.example.data.local.entity.ProductionStageRecordEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ContentItemWithDetails
import com.example.data.model.ContentStatus
import com.example.data.model.ProductionStageStatus
import com.example.data.model.StageWithAssignee
import com.example.ui.components.ArmanConfirmDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.contentStatusColor
import com.example.ui.components.stageStatusColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContentDetailScreen(
    contentDetail: ContentItemWithDetails?,
    availableMembers: List<TeamMemberEntity>,
    onBack: () -> Unit,
    onEditContent: (ContentItemEntity) -> Unit,
    onDeleteContent: (String) -> Unit,
    onChangeContentStatus: (String, ContentStatus) -> Unit,
    onAddStage: (
        contentId: String,
        stageName: String,
        assignedMemberId: String?,
        plannedStartEpochMillis: Long?,
        plannedDeadlineEpochMillis: Long?,
        plannedFeeIrr: Long?,
        activityQuantity: Double,
        notes: String,
        isExtraActivity: Boolean
    ) -> Unit,
    onUpdateStage: (
        stageId: String,
        stageName: String,
        assignedMemberId: String?,
        status: ProductionStageStatus,
        plannedStartEpochMillis: Long?,
        plannedDeadlineEpochMillis: Long?,
        actualCompletionEpochMillis: Long?,
        plannedFeeIrr: Long?,
        activityQuantity: Double,
        notes: String
    ) -> Unit,
    onMoveStageOrder: (contentId: String, stageId: String, moveUp: Boolean) -> Unit,
    onDeleteStage: (contentId: String, stageId: String) -> Unit
) {
    val strings = LocalAppStrings.current
    BackHandler(onBack = onBack)

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var editingStage by remember { mutableStateOf<ProductionStageRecordEntity?>(null) }
    var showAddStageSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.contentDetailTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("content_detail_back")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    if (contentDetail != null) {
                        IconButton(
                            onClick = { onEditContent(contentDetail.item) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("content_detail_edit")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = strings.editContentItem)
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("content_detail_delete")
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        if (contentDetail == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val item = contentDetail.item
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${contentDetail.project.name} • ${item.contentType}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            StatusPill(
                                label = strings.contentStatusLabel(item.status),
                                accentColor = contentStatusColor(item.status)
                            )
                        }

                        if (item.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        contentDetail.occasion?.let { occ ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${strings.contentOccasionOptional}: ${if (strings.language == AppLanguage.FA) occ.titleFa else occ.titleEn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        contentDetail.campaign?.let { camp ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${strings.contentCampaignOptional}: ${camp.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.contentOverallStatusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val editableStatuses = listOf(
                            ContentStatus.PLANNED,
                            ContentStatus.IN_PRODUCTION,
                            ContentStatus.AWAITING_PUBLICATION,
                            ContentStatus.PUBLISHED,
                            ContentStatus.CANCELLED
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            editableStatuses.forEach { st ->
                                FilterChip(
                                    selected = item.status == st,
                                    onClick = { onChangeContentStatus(item.id, st) },
                                    label = { Text(strings.contentStatusLabel(st)) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("content_status_chip_${st.name}")
                                )
                            }
                        }

                        if (item.internalNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = strings.contentInternalNotesLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = item.internalNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Separate Planned vs Actual Dates Card
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        SectionHeader(title = strings.contentPlannedDatesTitle)
                        Spacer(modifier = Modifier.height(8.dp))
                        DateRow(strings.plannedProductionDateLabel, item.plannedProductionJalali)
                        DateRow(strings.plannedDeliveryDateLabel, item.plannedDeliveryJalali)
                        DateRow(strings.plannedPublicationDateLabel, item.plannedPublicationJalali)

                        Spacer(modifier = Modifier.height(12.dp))
                        SectionHeader(title = strings.contentActualDatesTitle)
                        Spacer(modifier = Modifier.height(8.dp))
                        DateRow(strings.actualProductionDateLabel, item.actualProductionJalali)
                        DateRow(strings.actualDeliveryDateLabel, item.actualDeliveryJalali)
                        DateRow(strings.actualPublicationDateLabel, item.actualPublicationJalali)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.contentDatesPreservedHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Stages Header
            item {
                Row(
                    modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = strings.productionStagesTitle,
                        trailingText = strings.formatInt(contentDetail.stages.size),
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = { showAddStageSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_extra_stage_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(strings.addExtraStageAction)
                    }
                }
            }

            itemsIndexed(contentDetail.stages, key = { _, s -> s.stage.id }) { index, stageWithAssignee ->
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    ProductionStageCard(
                        item = stageWithAssignee,
                        canMoveUp = index > 0,
                        canMoveDown = index < contentDetail.stages.lastIndex,
                        onEdit = { editingStage = stageWithAssignee.stage },
                        onMoveUp = { onMoveStageOrder(item.id, stageWithAssignee.stage.id, true) },
                        onMoveDown = { onMoveStageOrder(item.id, stageWithAssignee.stage.id, false) },
                        onDelete = { onDeleteStage(item.id, stageWithAssignee.stage.id) }
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && contentDetail != null) {
        ArmanConfirmDialog(
            title = strings.confirmDeleteContentTitle,
            message = strings.confirmDeleteContentMessage,
            confirmLabel = strings.delete,
            dismissLabel = strings.cancel,
            isDestructive = true,
            confirmTag = "confirm_delete_content_button",
            onConfirm = {
                onDeleteContent(contentDetail.item.id)
                showDeleteConfirm = false
                onBack()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showAddStageSheet && contentDetail != null) {
        StageEditorSheet(
            editingStage = null,
            availableMembers = availableMembers,
            onDismiss = { showAddStageSheet = false },
            onSave = { name, memberId, _, startMillis, deadlineMillis, _, feeIrr, qty, notes ->
                onAddStage(
                    contentDetail.item.id,
                    name,
                    memberId,
                    startMillis,
                    deadlineMillis,
                    feeIrr,
                    qty,
                    notes,
                    true
                )
                showAddStageSheet = false
            }
        )
    }

    editingStage?.let { target ->
        StageEditorSheet(
            editingStage = target,
            availableMembers = availableMembers,
            onDismiss = { editingStage = null },
            onSave = { name, memberId, status, startMillis, deadlineMillis, actualMillis, feeIrr, qty, notes ->
                onUpdateStage(
                    target.id,
                    name,
                    memberId,
                    status,
                    startMillis,
                    deadlineMillis,
                    actualMillis,
                    feeIrr,
                    qty,
                    notes
                )
                editingStage = null
            }
        )
    }
}

@Composable
private fun DateRow(label: String, value: String?) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value?.let { strings.formatDigits(it) } ?: "—",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductionStageCard(
    item: StageWithAssignee,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val stage = item.stage

    StudioCard(
        onClick = onEdit,
        modifier = Modifier.testTag("stage_card_${stage.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${strings.formatInt(stage.sequenceOrder)}. ${stage.stageName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Outlined.PersonOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = item.assignee?.fullName ?: strings.unassignedLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.assignee != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            StatusPill(
                label = strings.stageStatusLabel(stage.status),
                accentColor = stageStatusColor(stage.status)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (stage.isExtraActivity) {
                StatusPill(label = strings.stageIsExtraBadge, accentColor = MaterialTheme.colorScheme.tertiary)
            }
            if (stage.preparedForApproval) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = strings.stagePreparedApprovalBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            stage.plannedDateJalali?.let {
                Text(
                    text = "${strings.stagePlannedDeadlineLabel}: ${strings.formatDigits(it)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            stage.actualCompletionJalali?.let {
                Text(
                    text = "${strings.stageActualCompletionLabel}: ${strings.formatDigits(it)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            stage.plannedFeeIrr?.let { fee ->
                Text(
                    text = "${strings.formatDigits(fee.toString())} IRR × ${strings.formatDigits(stage.activityQuantity.toString())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (stage.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stage.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            if (canMoveUp) {
                IconButton(onClick = onMoveUp, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            if (canMoveDown) {
                IconButton(onClick = onMoveDown, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("edit_stage_${stage.id}")
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = strings.editStageTitle, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
            }
        }
    }
}
