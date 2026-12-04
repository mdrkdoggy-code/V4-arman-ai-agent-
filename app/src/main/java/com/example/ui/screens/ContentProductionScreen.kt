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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.data.local.entity.ContentItemEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ContentItemWithDetails
import com.example.data.model.ContentStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.contentStatusColor
import com.example.ui.viewmodel.ContentProductionUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentProductionScreen(
    uiState: ContentProductionUiState,
    onSearchQueryChange: (String) -> Unit,
    onProjectFilterChange: (String?) -> Unit,
    onStatusFilterChange: (ContentStatus?) -> Unit,
    onTypeFilterChange: (String?) -> Unit,
    onStageFilterChange: (String?) -> Unit,
    onOpenContentEditor: (ContentItemEntity?) -> Unit,
    onOpenContentDetail: (String) -> Unit,
    onOpenStageTemplates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var projectMenuExpanded by remember { mutableStateOf(false) }
    var stageMenuExpanded by remember { mutableStateOf(false) }

    val statusOptions = listOf(
        null to strings.filterAll,
        ContentStatus.PLANNED to strings.contentStatusLabel(ContentStatus.PLANNED),
        ContentStatus.IN_PRODUCTION to strings.contentStatusLabel(ContentStatus.IN_PRODUCTION),
        ContentStatus.AWAITING_PUBLICATION to strings.contentStatusLabel(ContentStatus.AWAITING_PUBLICATION),
        ContentStatus.PUBLISHED to strings.contentStatusLabel(ContentStatus.PUBLISHED),
        ContentStatus.CANCELLED to strings.contentStatusLabel(ContentStatus.CANCELLED)
    )

    val stageNames = remember(uiState.filteredItems, uiState.stageTemplates, strings.language) {
        val fromTemplates = uiState.stageTemplates.map {
            if (strings.language == AppLanguage.FA) it.nameFa else it.nameEn
        }
        val fromItems = uiState.filteredItems.flatMap { item -> item.stages.map { it.stage.stageName } }
        (fromTemplates + fromItems).filter { it.isNotBlank() }.distinct()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(strings.searchPlaceholder) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Search, contentDescription = strings.searchPlaceholder)
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = strings.close)
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("content_search_input")
                    )

                    OutlinedButton(
                        onClick = onOpenStageTemplates,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manage_stage_templates_button")
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(strings.manageStageTemplatesAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                // Status Filter Row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(statusOptions) { (status, label) ->
                        FilterChip(
                            selected = uiState.selectedStatus == status,
                            onClick = { onStatusFilterChange(status) },
                            label = { Text(label) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("content_status_filter_${status?.name ?: "all"}")
                        )
                    }
                }

                // Project + Stage + ContentType compact selectors
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val selectedProjectName = uiState.projects
                        .firstOrNull { it.id == uiState.selectedProjectId }?.name ?: strings.filterAll
                    ExposedDropdownMenuBox(
                        expanded = projectMenuExpanded,
                        onExpandedChange = { projectMenuExpanded = !projectMenuExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = selectedProjectName,
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text(strings.contentProjectLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = projectMenuExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("content_filter_project_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = projectMenuExpanded,
                            onDismissRequest = { projectMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.filterAll) },
                                onClick = {
                                    onProjectFilterChange(null)
                                    projectMenuExpanded = false
                                }
                            )
                            uiState.projects.forEach { project ->
                                DropdownMenuItem(
                                    text = { Text(project.name) },
                                    onClick = {
                                        onProjectFilterChange(project.id)
                                        projectMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = stageMenuExpanded,
                        onExpandedChange = { stageMenuExpanded = !stageMenuExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = uiState.selectedStageName ?: strings.filterAll,
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text(strings.calendarFilterStageLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stageMenuExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("content_filter_stage_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = stageMenuExpanded,
                            onDismissRequest = { stageMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.filterAll) },
                                onClick = {
                                    onStageFilterChange(null)
                                    stageMenuExpanded = false
                                }
                            )
                            stageNames.forEach { stage ->
                                DropdownMenuItem(
                                    text = { Text(stage) },
                                    onClick = {
                                        onStageFilterChange(stage)
                                        stageMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Content type filter chips
                if (uiState.contentTypes.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.selectedContentType == null,
                                onClick = { onTypeFilterChange(null) },
                                label = { Text("${strings.contentTypeLabel}: ${strings.filterAll}") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        items(uiState.contentTypes, key = { it.id }) { type ->
                            val typeName = if (strings.language == AppLanguage.FA) type.nameFa else type.nameEn
                            FilterChip(
                                selected = uiState.selectedContentType == typeName,
                                onClick = {
                                    onTypeFilterChange(
                                        if (uiState.selectedContentType == typeName) null else typeName
                                    )
                                },
                                label = { Text(typeName) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.projects.isEmpty() -> {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        EmptyStateCard(
                            icon = Icons.Outlined.MovieCreation,
                            title = strings.emptyContentTitle,
                            subtitle = strings.createProjectFirstMessage
                        )
                    }
                }
                uiState.allItemsCount == 0 -> {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        EmptyStateCard(
                            icon = Icons.Outlined.MovieCreation,
                            title = strings.emptyContentTitle,
                            subtitle = strings.emptyContentSubtitle,
                            actionLabel = strings.addContentItem,
                            onActionClick = { onOpenContentEditor(null) },
                            actionTag = "empty_add_content_button"
                        )
                    }
                }
                uiState.filteredItems.isEmpty() -> {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        EmptyStateCard(
                            icon = Icons.Outlined.MovieCreation,
                            title = strings.noResultsTitle,
                            subtitle = strings.noResultsSubtitle
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("content_items_list"),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        items(uiState.filteredItems, key = { it.item.id }) { detail ->
                            Box(modifier = Modifier.widthIn(max = 920.dp)) {
                                ContentItemListCard(
                                    detail = detail,
                                    onClick = { onOpenContentDetail(detail.item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.projects.isNotEmpty()) {
            FloatingActionButton(
                onClick = { onOpenContentEditor(null) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("add_content_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = strings.addContentItem)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContentItemListCard(
    detail: ContentItemWithDetails,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val item = detail.item
    val totalStages = detail.stages.size
    val doneStages = detail.completedStageCount

    StudioCard(
        onClick = onClick,
        modifier = Modifier.testTag("content_card_${item.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${detail.project.name} • ${item.contentType}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                label = strings.contentStatusLabel(item.status),
                accentColor = contentStatusColor(item.status)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item.plannedProductionJalali?.let {
                Text(
                    text = "${strings.plannedProductionDateLabel}: ${strings.formatDigits(it)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item.plannedDeliveryJalali?.let {
                Text(
                    text = "${strings.plannedDeliveryDateLabel}: ${strings.formatDigits(it)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item.plannedPublicationJalali?.let {
                Text(
                    text = "${strings.plannedPublicationDateLabel}: ${strings.formatDigits(it)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        if (detail.occasion != null || detail.campaign != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                detail.occasion?.let { occ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (strings.language == AppLanguage.FA) occ.titleFa else occ.titleEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                detail.campaign?.let { camp ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = camp.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        if (totalStages > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.currentStage.ifBlank { strings.productionStagesTitle },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${strings.formatInt(doneStages)}/${strings.formatInt(totalStages)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { doneStages.toFloat() / totalStages.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp),
                color = contentStatusColor(item.status),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }
    }
}
