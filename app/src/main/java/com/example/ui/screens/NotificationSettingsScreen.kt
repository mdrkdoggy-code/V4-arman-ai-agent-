package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.data.repository.AppSettingsState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    settingsState: AppSettingsState,
    hasNotificationPermission: () -> Boolean,
    canScheduleExactAlarms: () -> Boolean,
    onUpdateSettings: (defaultOffsetMinutes: Int, preferExactAlarms: Boolean) -> Unit,
    onSendTestNotification: (title: String, body: String) -> Unit,
    onRescheduleAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var permissionGranted by remember { mutableStateOf(hasNotificationPermission()) }
    val exactAlarmGranted = remember { mutableStateOf(canScheduleExactAlarms()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted || hasNotificationPermission()
    }

    val offsetOptions = listOf(
        15 to strings.reminderOffset15m,
        30 to strings.reminderOffset30m,
        60 to strings.reminderOffset1h,
        90 to strings.reminderOffset90m,
        120 to strings.reminderOffset2h
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.notificationSettingsTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = strings.back)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("notification_settings_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. POST_NOTIFICATIONS runtime status
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, null, tint = MaterialTheme.colorScheme.primary)
                                Text(strings.notificationPermissionTitle, style = MaterialTheme.typography.titleSmall)
                            }
                            StatusPill(
                                label = if (permissionGranted) strings.notificationPermissionGranted else strings.notificationPermissionMissing,
                                accentColor = if (permissionGranted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                            )
                        }
                        if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("grant_notification_permission_btn")
                            ) {
                                Text(strings.notificationPermissionGrantAction)
                            }
                        }
                    }
                }
            }

            // 2. Exact Alarms Status + Preference
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Alarm, null, tint = MaterialTheme.colorScheme.primary)
                                Text(strings.exactAlarmTitle, style = MaterialTheme.typography.titleSmall)
                            }
                            StatusPill(
                                label = if (exactAlarmGranted.value) strings.exactAlarmGranted else strings.exactAlarmRestricted,
                                accentColor = if (exactAlarmGranted.value) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.preferExactAlarmsLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = settingsState.preferExactAlarms,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings(settingsState.defaultReminderOffsetMinutes, enabled)
                                }
                            )
                        }
                        if (!exactAlarmGranted.value && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    try {
                                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Throwable) {
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                            ) {
                                Text(strings.exactAlarmOpenSettings)
                            }
                        }
                    }
                }
            }

            // 3. Default Lead Time Offset
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(title = strings.defaultOffsetSettingTitle)
                        StudioCard {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(offsetOptions) { (minutes, label) ->
                                    FilterChip(
                                        selected = settingsState.defaultReminderOffsetMinutes == minutes,
                                        onClick = {
                                            onUpdateSettings(minutes, settingsState.preferExactAlarms)
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Battery Optimization Guidance
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.BatteryAlert, null, tint = MaterialTheme.colorScheme.tertiary)
                            Text(strings.batteryOptimizationTitle, style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.batteryOptimizationDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                } catch (_: Throwable) {
                                }
                            },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                        ) {
                            Text(strings.exactAlarmOpenSettings)
                        }
                    }
                }
            }

            // 5. Test & Reschedule Actions
            item {
                Box(modifier = Modifier.widthIn(max = 920.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                onSendTestNotification(
                                    strings.appName,
                                    strings.testNotificationSentMessage
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("send_test_notification_btn")
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, null, Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.sendTestNotificationButton)
                        }
                        OutlinedButton(
                            onClick = onRescheduleAll,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("reschedule_all_notifications_btn")
                        ) {
                            Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.rescheduleAllNotificationsButton)
                        }
                    }
                }
            }
        }
    }
}
