package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.util.JalaliDateUtil
import com.example.data.model.AppLanguage
import com.example.data.repository.AppSettingsState
import com.example.service.backup.ParsedBackupPayload
import com.example.ui.components.ArmanConfirmDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioCard
import com.example.ui.viewmodel.RestoreDialogState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    settingsState: AppSettingsState,
    restoreDialogState: RestoreDialogState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenStageTemplates: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onGenerateBackupJson: suspend () -> String,
    onBackupExportCompleted: (fileName: String, success: Boolean) -> Unit,
    onInspectBackupJson: (String) -> Unit,
    onConfirmRestore: (ParsedBackupPayload) -> Unit,
    onDismissRestoreDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val json = onGenerateBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    true
                } catch (_: Exception) {
                    false
                }
            }
            val fileName = uri.lastPathSegment ?: "arman_agent_backup.json"
            onBackupExportCompleted(fileName, ok)
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    }.orEmpty()
                } catch (_: Exception) {
                    ""
                }
            }
            onInspectBackupJson(raw)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Language & RTL/LTR Section
        item {
            Column(
                modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = strings.settingsLanguageSection)
                StudioCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = strings.settingsLanguageSection,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.settingsLanguageSection,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = settingsState.language == AppLanguage.FA,
                            onClick = { onSelectLanguage(AppLanguage.FA) },
                            label = { Text(strings.settingsLanguagePersian) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("language_persian_chip")
                        )
                        FilterChip(
                            selected = settingsState.language == AppLanguage.EN,
                            onClick = { onSelectLanguage(AppLanguage.EN) },
                            label = { Text(strings.settingsLanguageEnglish) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("language_english_chip")
                        )
                    }
                }
            }
        }

        // Local Backup & Restore Section
        item {
            Column(
                modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = strings.settingsBackupSection)
                StudioCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = strings.settingsBackupSection,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.settingsLastBackupLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val backupLabel = settingsState.lastBackupEpochMillis?.let { ts ->
                                strings.formatDigits(
                                    JalaliDateUtil.formatJalaliVerbose(
                                        ts,
                                        isPersian = settingsState.language == AppLanguage.FA
                                    )
                                )
                            } ?: strings.settingsNeverBackedUp
                            Text(
                                text = backupLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val suggested = "arman_agent_backup_${JalaliDateUtil.currentJalaliString(false).replace('/', '-')}.json"
                            createBackupLauncher.launch(suggested)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("export_backup_button")
                    ) {
                        Icon(Icons.Outlined.Download, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(strings.settingsExportBackup)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("restore_backup_button")
                    ) {
                        Icon(Icons.Outlined.Restore, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(strings.settingsRestoreBackup)
                    }
                }
            }
        }

        // Offline Notification & Alarm Engine Settings
        item {
            Column(
                modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = strings.notificationSettingsTitle)
                StudioCard {
                    Text(
                        text = strings.batteryOptimizationDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenNotificationSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_notification_settings_button")
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(strings.navNotificationSettings)
                    }
                }
            }
        }

        // Production Stage Templates Shortcut
        item {
            Column(
                modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = strings.stageTemplatesTitle)
                StudioCard {
                    Text(
                        text = strings.stageTemplatesSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenStageTemplates,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_stage_templates_button")
                    ) {
                        Icon(Icons.Outlined.Tune, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(strings.manageStageTemplatesAction)
                    }
                }
            }
        }

        // Offline-First Status Card
        item {
            Column(
                modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = strings.settingsOfflineSection)
                StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = strings.settingsOfflineTitle,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = strings.settingsOfflineTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.settingsOfflineDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    when (restoreDialogState) {
        RestoreDialogState.Hidden -> Unit
        is RestoreDialogState.ValidationError -> {
            AlertDialog(
                onDismissRequest = onDismissRestoreDialog,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                title = { Text(strings.backupValidationFailedTitle) },
                text = {
                    Text(
                        text = strings.backupErrorMessage(restoreDialogState.code),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    FilledTonalButton(
                        onClick = onDismissRestoreDialog,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(strings.close)
                    }
                }
            )
        }
        is RestoreDialogState.ConfirmOverwrite -> {
            val summary = restoreDialogState.payload.summary
            val msg = strings.backupConfirmRestoreMessageFormat.format(
                strings.formatDigits(summary.exportedAtJalali),
                strings.formatInt(summary.memberCount),
                strings.formatInt(summary.projectCount),
                strings.formatInt(summary.assignmentCount),
                strings.formatInt(summary.contentItemCount),
                strings.formatInt(summary.campaignCount),
                strings.formatInt(restoreDialogState.currentMemberCount),
                strings.formatInt(restoreDialogState.currentProjectCount)
            )
            ArmanConfirmDialog(
                title = strings.backupConfirmRestoreTitle,
                message = msg,
                confirmLabel = strings.confirm,
                dismissLabel = strings.cancel,
                isDestructive = true,
                confirmTag = "confirm_restore_overwrite_button",
                onConfirm = { onConfirmRestore(restoreDialogState.payload) },
                onDismiss = onDismissRestoreDialog
            )
        }
    }
}
