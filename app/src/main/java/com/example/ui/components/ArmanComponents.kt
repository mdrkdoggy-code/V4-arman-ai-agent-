package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.core.localization.LocalAppStrings
import com.example.data.model.AssignmentStatus
import com.example.data.model.CalendarEventItem
import com.example.data.model.CalendarEventKind
import com.example.data.model.CampaignStatus
import com.example.data.model.ContentStatus
import com.example.data.model.MemberStatus
import com.example.data.model.OccasionImportance
import com.example.data.model.ProductionStageStatus
import com.example.data.model.ProjectStatus
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.ui.theme.CalendarAttentionOrange
import com.example.ui.theme.CalendarCampaignPurple
import com.example.ui.theme.CalendarCompletedGreen
import com.example.ui.theme.CalendarImportantRed
import com.example.ui.theme.CalendarPlannedBlue
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.StatusActiveColor
import com.example.ui.theme.StatusArchivedColor
import com.example.ui.theme.StatusCompletedColor
import com.example.ui.theme.StatusPausedColor
import com.example.ui.theme.StudioTeal
import java.io.File

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun projectStatusColor(status: ProjectStatus): Color = when (status) {
    ProjectStatus.ACTIVE -> StatusActiveColor
    ProjectStatus.PAUSED -> StatusPausedColor
    ProjectStatus.COMPLETED -> StatusCompletedColor
    ProjectStatus.ARCHIVED -> StatusArchivedColor
}

fun memberStatusColor(status: MemberStatus): Color = when (status) {
    MemberStatus.ACTIVE -> StatusActiveColor
    MemberStatus.INACTIVE -> StatusPausedColor
    MemberStatus.ARCHIVED -> StatusArchivedColor
}

fun assignmentStatusColor(status: AssignmentStatus): Color = when (status) {
    AssignmentStatus.ACTIVE -> StatusActiveColor
    AssignmentStatus.PAUSED -> StatusPausedColor
    AssignmentStatus.COMPLETED -> StatusCompletedColor
    AssignmentStatus.REMOVED -> StatusArchivedColor
}

fun contentStatusColor(status: ContentStatus): Color = when (status) {
    ContentStatus.PLANNED -> CalendarPlannedBlue
    ContentStatus.IN_PRODUCTION -> CalendarAttentionOrange
    ContentStatus.AWAITING_PUBLICATION, ContentStatus.REVIEW, ContentStatus.APPROVED -> StatusPausedColor
    ContentStatus.PUBLISHED -> CalendarCompletedGreen
    ContentStatus.CANCELLED -> StatusArchivedColor
}

fun stageStatusColor(status: ProductionStageStatus): Color = when (status) {
    ProductionStageStatus.NOT_STARTED -> StatusArchivedColor
    ProductionStageStatus.PLANNED -> CalendarPlannedBlue
    ProductionStageStatus.IN_PROGRESS -> CalendarAttentionOrange
    ProductionStageStatus.WAITING_FOR_REVIEW -> StatusPausedColor
    ProductionStageStatus.APPROVED, ProductionStageStatus.COMPLETED -> CalendarCompletedGreen
    ProductionStageStatus.REJECTED, ProductionStageStatus.CANCELLED -> CalendarImportantRed
}

fun campaignStatusColor(status: CampaignStatus): Color = when (status) {
    CampaignStatus.PLANNED -> CalendarPlannedBlue
    CampaignStatus.ACTIVE -> CalendarCampaignPurple
    CampaignStatus.COMPLETED -> CalendarCompletedGreen
    CampaignStatus.CANCELLED -> StatusArchivedColor
}

fun taskStatusColor(status: TaskStatus, isOverdue: Boolean = false): Color {
    if (isOverdue && status != TaskStatus.COMPLETED && status != TaskStatus.CANCELLED) {
        return CalendarImportantRed
    }
    return when (status) {
        TaskStatus.NOT_STARTED, TaskStatus.TODO -> StatusArchivedColor
        TaskStatus.PLANNED, TaskStatus.BLOCKED -> CalendarPlannedBlue
        TaskStatus.IN_PROGRESS -> CalendarAttentionOrange
        TaskStatus.WAITING_FOR_REVIEW -> StatusPausedColor
        TaskStatus.COMPLETED -> CalendarCompletedGreen
        TaskStatus.CANCELLED -> StatusArchivedColor
    }
}

fun taskPriorityColor(priority: TaskPriority): Color = when (priority) {
    TaskPriority.LOW -> StatusArchivedColor
    TaskPriority.NORMAL -> StudioTeal
    TaskPriority.HIGH -> CalendarAttentionOrange
    TaskPriority.URGENT -> CalendarImportantRed
}

fun occasionImportanceColor(importance: OccasionImportance, isHoliday: Boolean): Color {
    if (isHoliday || importance == OccasionImportance.CRITICAL || importance == OccasionImportance.HIGH) {
        return CalendarImportantRed
    }
    return when (importance) {
        OccasionImportance.LOW -> StatusArchivedColor
        OccasionImportance.NORMAL -> CalendarPlannedBlue
        OccasionImportance.HIGH, OccasionImportance.CRITICAL -> CalendarImportantRed
    }
}

fun calendarEventColor(event: CalendarEventItem): Color {
    if (event.isDelayed) return CalendarImportantRed
    return when (event.kind) {
        CalendarEventKind.CAMPAIGN -> CalendarCampaignPurple
        CalendarEventKind.PERSONAL_REMINDER -> ChampagneGold
        CalendarEventKind.TASK -> {
            event.taskStatus?.let { taskStatusColor(it, event.isDelayed) } ?: CalendarPlannedBlue
        }
        CalendarEventKind.OCCASION -> occasionImportanceColor(
            event.occasionImportance ?: OccasionImportance.NORMAL,
            event.isHoliday
        )
        CalendarEventKind.PRODUCTION, CalendarEventKind.DELIVERY, CalendarEventKind.PUBLICATION -> {
            when (event.contentStatus) {
                ContentStatus.PUBLISHED -> CalendarCompletedGreen
                ContentStatus.CANCELLED -> StatusArchivedColor
                ContentStatus.IN_PRODUCTION -> CalendarPlannedBlue
                ContentStatus.AWAITING_PUBLICATION, ContentStatus.REVIEW, ContentStatus.APPROVED -> CalendarAttentionOrange
                else -> CalendarPlannedBlue
            }
        }
        CalendarEventKind.STAGE_DEADLINE -> {
            event.stageStatus?.let(::stageStatusColor) ?: CalendarPlannedBlue
        }
    }
}

@Composable
fun MemberAvatar(
    fullName: String,
    avatarUri: String?,
    size: Dp = 44.dp,
    isActive: Boolean = true
) {
    val initials = fullName
        .trim()
        .split(" ")
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "A" }

    val borderColor = if (isActive) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outline
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUri.isNullOrBlank()) {
            val model: Any = if (avatarUri.startsWith("/")) File(avatarUri) else avatarUri
            Image(
                painter = rememberAsyncImagePainter(model = model),
                contentDescription = fullName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun OfflineBadge(modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = strings.offlineBadge,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = strings.offlineBadge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun <T> SearchAndFilterHeader(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilter: T?,
    filterOptions: List<Pair<T?, String>>,
    onFilterSelected: (T?) -> Unit,
    searchTag: String,
    filterTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = strings.searchPlaceholder
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.close
                        )
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(searchTag)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(filterOptions) { (value, label) ->
                val selected = selectedFilter == value
                FilterChip(
                    selected = selected,
                    onClick = { onFilterSelected(value) },
                    label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${filterTagPrefix}_${value?.toString() ?: "all"}")
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionTag: String = "empty_action_button",
    modifier: Modifier = Modifier
) {
    StudioCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onActionClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(actionTag)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ArmanConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    isDestructive: Boolean = false,
    confirmTag: String = "confirm_dialog_ok",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(confirmTag)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(dismissLabel)
            }
        }
    )
}

@Composable
fun SectionHeader(
    title: String,
    trailingText: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
