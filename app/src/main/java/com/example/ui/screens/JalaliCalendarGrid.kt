package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.util.JalaliDate
import com.example.core.util.JalaliDateUtil
import com.example.data.model.AppLanguage
import com.example.data.model.CalendarEventItem
import com.example.data.model.CalendarEventKind
import com.example.data.model.CalendarViewMode
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.calendarEventColor
import com.example.ui.components.taskPriorityColor
import com.example.ui.components.taskStatusColor
import com.example.ui.theme.CalendarAttentionOrange
import com.example.ui.theme.CalendarCampaignPurple
import com.example.ui.theme.CalendarCompletedGreen
import com.example.ui.theme.CalendarImportantRed
import com.example.ui.theme.CalendarPlannedBlue

@Composable
fun JalaliCalendarNavigator(
    focusedDate: JalaliDate,
    viewMode: CalendarViewMode,
    events: List<CalendarEventItem>,
    onSelectDate: (JalaliDate) -> Unit,
    onViewModeChange: (CalendarViewMode) -> Unit,
    onNavigatePeriod: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isPersian = strings.language == AppLanguage.FA
    val eventsByDate = events.groupBy { it.jalaliDate }
    val today = JalaliDateUtil.toJalali(System.currentTimeMillis())

    StudioCard(modifier = modifier) {
        // View Mode Switcher + Today
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CalendarViewMode.entries.forEach { mode ->
                    FilterChip(
                        selected = viewMode == mode,
                        onClick = { onViewModeChange(mode) },
                        label = { Text(strings.calendarViewModeLabel(mode)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_mode_${mode.name}")
                    )
                }
            }
            TextButton(
                onClick = onJumpToToday,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("calendar_today_button")
            ) {
                Icon(Icons.Outlined.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(strings.calendarTodayButton)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Period Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onNavigatePeriod(-1) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("calendar_prev_period")
            ) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = strings.back)
            }

            val headerTitle = when (viewMode) {
                CalendarViewMode.MONTHLY ->
                    "${JalaliDateUtil.monthName(focusedDate.month, isPersian)} ${strings.formatInt(focusedDate.year)}"
                CalendarViewMode.WEEKLY -> {
                    val week = JalaliDateUtil.weekDaysAround(focusedDate.year, focusedDate.month, focusedDate.day)
                    "${strings.formatDigits(week.first().formatted(false))} – ${strings.formatDigits(week.last().formatted(false))}"
                }
                CalendarViewMode.DAILY ->
                    "${JalaliDateUtil.weekdayName(JalaliDateUtil.dayOfWeekSaturdayFirst(focusedDate.year, focusedDate.month, focusedDate.day), isPersian)} ${strings.formatInt(focusedDate.day)} ${JalaliDateUtil.monthName(focusedDate.month, isPersian)} ${strings.formatInt(focusedDate.year)}"
            }
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            IconButton(
                onClick = { onNavigatePeriod(1) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("calendar_next_period")
            ) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (viewMode) {
            CalendarViewMode.MONTHLY -> {
                // Saturday-first weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (dow in 0..6) {
                        Text(
                            text = JalaliDateUtil.weekdayName(dow, isPersian, short = true),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dow == 6) CalendarImportantRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val cells = JalaliDateUtil.monthGridCells(focusedDate.year, focusedDate.month)
                cells.chunked(7).forEach { weekRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekRow.forEachIndexed { dowIndex, cellDate ->
                            if (cellDate == null) {
                                Box(modifier = Modifier.weight(1f).height(48.dp))
                            } else {
                                val dayEvents = eventsByDate[cellDate.formatted(false)].orEmpty()
                                val hasHoliday = dowIndex == 6 || dayEvents.any { it.isHoliday }
                                JalaliDayCell(
                                    date = cellDate,
                                    isSelected = cellDate == focusedDate,
                                    isToday = cellDate == today,
                                    isHoliday = hasHoliday,
                                    dayEvents = dayEvents,
                                    onClick = { onSelectDate(cellDate) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            CalendarViewMode.WEEKLY -> {
                val weekDays = JalaliDateUtil.weekDaysAround(focusedDate.year, focusedDate.month, focusedDate.day)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(weekDays) { day ->
                        val dayEvents = eventsByDate[day.formatted(false)].orEmpty()
                        val dow = JalaliDateUtil.dayOfWeekSaturdayFirst(day.year, day.month, day.day)
                        Surface(
                            onClick = { onSelectDate(day) },
                            shape = MaterialTheme.shapes.small,
                            color = if (day == focusedDate) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (day == focusedDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = JalaliDateUtil.weekdayName(dow, isPersian, short = true),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (dow == 6) CalendarImportantRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = strings.formatInt(day.day),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.formatInt(dayEvents.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            CalendarViewMode.DAILY -> Unit
        }
    }
}

@Composable
private fun JalaliDayCell(
    date: JalaliDate,
    isSelected: Boolean,
    isToday: Boolean,
    isHoliday: Boolean,
    dayEvents: List<CalendarEventItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isToday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = bgColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag("jalali_day_${date.year}_${date.month}_${date.day}")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.formatInt(date.day),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                color = if (isHoliday) CalendarImportantRed else MaterialTheme.colorScheme.onSurface
            )
            if (dayEvents.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    dayEvents.take(4).forEach { ev ->
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(calendarEventColor(ev))
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(5.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarLegendBar(modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    val legendItems = listOf(
        Triple(strings.calendarLegendPlanned, CalendarPlannedBlue, Icons.Outlined.MovieCreation),
        Triple(strings.calendarLegendCompleted, CalendarCompletedGreen, Icons.Outlined.CheckCircleOutline),
        Triple(strings.calendarLegendAttention, CalendarAttentionOrange, Icons.Outlined.Schedule),
        Triple(strings.calendarLegendImportantOccasion, CalendarImportantRed, Icons.Outlined.Event),
        Triple(strings.calendarLegendCampaign, CalendarCampaignPurple, Icons.Outlined.Campaign)
    )
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        legendItems.forEach { (label, color, icon) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarEventCard(
    event: CalendarEventItem,
    onClick: () -> Unit,
    onRescheduleClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val accent = calendarEventColor(event)
    val icon: ImageVector = when (event.kind) {
        CalendarEventKind.PRODUCTION -> Icons.Outlined.MovieCreation
        CalendarEventKind.DELIVERY -> Icons.Outlined.Inventory2
        CalendarEventKind.PUBLICATION -> Icons.Outlined.Public
        CalendarEventKind.STAGE_DEADLINE -> Icons.Outlined.Schedule
        CalendarEventKind.TASK -> Icons.Outlined.TaskAlt
        CalendarEventKind.PERSONAL_REMINDER -> Icons.Outlined.NotificationsActive
        CalendarEventKind.OCCASION -> Icons.Outlined.Event
        CalendarEventKind.CAMPAIGN -> Icons.Outlined.Campaign
    }

    StudioCard(
        onClick = onClick,
        borderColor = accent.copy(alpha = 0.45f),
        contentPadding = PaddingValues(12.dp),
        modifier = modifier.testTag("calendar_event_${event.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = strings.eventKindLabel(event.kind), tint = accent, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (event.subtitle.isNotBlank()) {
                        Text(
                            text = event.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            StatusPill(label = strings.eventKindLabel(event.kind), accentColor = accent)
        }

        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            event.contentStatus?.let {
                StatusPill(label = strings.contentStatusLabel(it), accentColor = accent)
            }
            event.stageStatus?.let {
                StatusPill(label = strings.stageStatusLabel(it), accentColor = accent)
            }
            event.taskStatus?.let {
                StatusPill(label = strings.taskStatusLabel(it), accentColor = taskStatusColor(it, event.isDelayed))
            }
            event.taskPriority?.let {
                StatusPill(label = strings.taskPriorityLabel(it), accentColor = taskPriorityColor(it))
            }
            event.occasionCategory?.let {
                StatusPill(label = strings.occasionCategoryLabel(it), accentColor = accent)
            }
            event.deadlineJalali?.let { d ->
                Text(
                    text = "${strings.stagePlannedDeadlineLabel}: ${strings.formatDigits(d)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            event.actualDateJalali?.let { a ->
                Text(
                    text = "${strings.stageActualCompletionLabel}: ${strings.formatDigits(a)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CalendarCompletedGreen
                )
            }
        }

        if (onRescheduleClick != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onRescheduleClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.EditCalendar, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.rescheduleDatesAction)
                }
            }
        }
    }
}
