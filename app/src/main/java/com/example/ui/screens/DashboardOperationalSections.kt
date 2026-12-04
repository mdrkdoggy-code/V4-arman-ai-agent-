package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.util.JalaliDateUtil
import com.example.data.model.AppLanguage
import com.example.data.model.DashboardSummary
import com.example.data.model.TaskWithDetails
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.campaignStatusColor
import com.example.ui.components.projectStatusColor
import com.example.ui.components.taskPriorityColor
import com.example.ui.components.taskStatusColor
import com.example.ui.viewmodel.TaskHubTab

@Composable
fun DashboardOperationalOverview(
    summary: DashboardSummary,
    onOpenTasksTab: (TaskHubTab) -> Unit,
    onOpenTaskDetail: (String) -> Unit,
    onOpenChecklist: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenContentDetail: (String) -> Unit,
    onOpenCalendarClick: () -> Unit,
    onOpenProjectDetail: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isFa = strings.language == AppLanguage.FA

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. Overdue Tasks
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "${strings.dashboardOverdueTasksTitle} (${strings.formatInt(summary.overdueTasks.size)})",
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { onOpenTasksTab(TaskHubTab.ALL) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(strings.dashboardViewAllTasks)
                }
            }
            if (summary.overdueTasks.isEmpty()) {
                StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.TaskAlt, null, tint = MaterialTheme.colorScheme.secondary)
                        Text(strings.dashboardNoOverdueGood, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                summary.overdueTasks.take(4).forEach { detail ->
                    DashboardCompactTaskRow(detail = detail, onClick = { onOpenTaskDetail(detail.task.id) })
                }
            }
        }

        // 2. Today's Tasks
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "${strings.dashboardTodayTasksTitle} (${strings.formatInt(summary.todayTasks.size)})",
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { onOpenTasksTab(TaskHubTab.TODAY) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("dash_view_today_tasks")
                ) {
                    Text(strings.dashboardViewAllTasks)
                }
            }
            if (summary.todayTasks.isEmpty()) {
                StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text(strings.taskEmptyToday, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                summary.todayTasks.take(4).forEach { detail ->
                    DashboardCompactTaskRow(detail = detail, onClick = { onOpenTaskDetail(detail.task.id) })
                }
            }
        }

        // 3. Tomorrow's Tasks
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "${strings.dashboardTomorrowTasksTitle} (${strings.formatInt(summary.tomorrowTasks.size)})",
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { onOpenTasksTab(TaskHubTab.TOMORROW) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("dash_view_tomorrow_tasks")
                ) {
                    Text(strings.dashboardViewAllTasks)
                }
            }
            if (summary.tomorrowTasks.isEmpty()) {
                StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text(strings.taskEmptyTomorrow, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                summary.tomorrowTasks.take(4).forEach { detail ->
                    DashboardCompactTaskRow(detail = detail, onClick = { onOpenTaskDetail(detail.task.id) })
                }
            }
        }

        // 4. Waiting for Review (Stages + Tasks)
        val reviewCount = summary.waitingReviewStages.size + summary.waitingReviewTasks.size
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader(title = "${strings.dashboardWaitingReviewTitle} (${strings.formatInt(reviewCount)})")
            if (reviewCount == 0) {
                StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text(strings.dashboardNoWaitingReview, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                summary.waitingReviewStages.take(3).forEach { stageItem ->
                    StudioCard(onClick = { onOpenContentDetail(stageItem.contentItem.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${stageItem.contentItem.title} — ${stageItem.stage.stageName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${stageItem.project.name} • ${stageItem.assignee?.fullName ?: strings.unassignedLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(strings.stageStatusLabel(stageItem.stage.status), MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
                summary.waitingReviewTasks.take(3).forEach { detail ->
                    DashboardCompactTaskRow(detail = detail, onClick = { onOpenTaskDetail(detail.task.id) })
                }
            }
        }

        // 5. Personal Checklist & Reminders Summary
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader(title = strings.dashboardChecklistRemindersTitle)
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Checklist, null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.checklistTitle, style = MaterialTheme.typography.titleSmall)
                    }
                    StatusPill(
                        label = strings.dashboardChecklistProgressFormat.format(
                            strings.formatInt(summary.todayChecklistCompleted),
                            strings.formatInt(summary.todayChecklistTotal)
                        ),
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                }
                if (summary.todayChecklistTotal > 0) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { summary.todayChecklistCompleted.toFloat() / summary.todayChecklistTotal.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenChecklist,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dash_open_checklist_btn")
                    ) {
                        Icon(Icons.Outlined.Checklist, null, Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(strings.dashboardOpenChecklist, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenReminders,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dash_open_reminders_btn")
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, null, Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            "${strings.dashboardOpenReminders} (${strings.formatInt(summary.upcomingPersonalReminders.size)})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (summary.upcomingPersonalReminders.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    summary.upcomingPersonalReminders.take(3).forEach { rem ->
                        val tStr = JalaliDateUtil.formatTimeMinutes(rem.reminder.triggerTimeMinutes, isFa)
                        Text(
                            text = "• ${rem.reminder.title} (${strings.formatDigits(rem.reminder.triggerDateJalali)} $tStr)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 6. Upcoming Occasions & Campaigns
        if (summary.recentOccasions.isNotEmpty() || summary.upcomingCampaigns.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = strings.dashboardUpcomingOccasionsCampaignsTitle,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenCalendarClick, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text(strings.dashboardViewAllTasks)
                    }
                }
                StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    summary.upcomingCampaigns.take(3).forEach { camp ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Campaign, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(camp.campaign.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            StatusPill(strings.campaignStatusLabel(camp.campaign.status), campaignStatusColor(camp.campaign.status))
                        }
                    }
                    summary.recentOccasions.take(3).forEach { occ ->
                        val label = if (isFa) occ.titleFa else occ.titleEn.ifBlank { occ.titleFa }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                                Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            val occDate = "%04d/%02d/%02d".format(occ.jalaliYear, occ.jalaliMonth, occ.jalaliDay)
                            Text(
                                text = strings.formatDigits(occDate),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 7. Project Progress
        if (summary.projectProgressList.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = strings.dashboardProjectProgressTitle)
                summary.projectProgressList.take(5).forEach { prog ->
                    StudioCard(onClick = { onOpenProjectDetail(prog.project.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = prog.project.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                label = strings.projectStatusLabel(prog.project.status),
                                accentColor = projectStatusColor(prog.project.status)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { prog.overallProgressFraction },
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.dashboardProgressContentFormat.format(
                                    strings.formatInt(prog.completedContentCount),
                                    strings.formatInt(prog.totalContentCount)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = strings.dashboardProgressTaskFormat.format(
                                    strings.formatInt(prog.completedTaskCount),
                                    strings.formatInt(prog.totalTaskCount)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardCompactTaskRow(
    detail: TaskWithDetails,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isFa = strings.language == AppLanguage.FA
    val timeText = JalaliDateUtil.formatTimeMinutes(detail.task.deadlineTimeMinutes, isFa)

    StudioCard(onClick = onClick, contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = detail.task.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    append(detail.assignedMember?.fullName ?: strings.unassignedLabel)
                    append(" • ")
                    append(detail.project?.name ?: strings.taskNoProjectLabel)
                    append(" • ")
                    append(strings.formatDigits(detail.effectiveDueDateJalali))
                    if (timeText.isNotBlank()) append(" $timeText")
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(
                    label = if (detail.isOverdue) {
                        if (detail.overdueDays > 0) {
                            strings.taskOverdueDaysFormat.format(strings.formatInt(detail.overdueDays))
                        } else {
                            strings.taskOverdueBadge
                        }
                    } else {
                        strings.taskPriorityLabel(detail.task.priority)
                    },
                    accentColor = if (detail.isOverdue) MaterialTheme.colorScheme.error else taskPriorityColor(detail.task.priority)
                )
                StatusPill(
                    label = strings.taskStatusLabel(detail.task.status),
                    accentColor = taskStatusColor(detail.task.status, detail.isOverdue)
                )
            }
        }
    }
}
