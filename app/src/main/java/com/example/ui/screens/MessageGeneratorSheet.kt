package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.local.entity.MessageTemplateEntity
import com.example.data.model.AppLanguage
import com.example.data.model.TaskWithDetails
import com.example.data.repository.TaskMessageFormatter

@Composable
fun MessageGeneratorSheet(
    taskDetail: TaskWithDetails,
    templates: List<MessageTemplateEntity>,
    onSaveCustomTemplate: (editingId: String?, title: String, language: AppLanguage, body: String) -> Unit,
    onDeleteCustomTemplate: (String) -> Unit,
    onCopiedMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val initialTemplate = remember(templates, strings.language) {
        templates.firstOrNull { it.language == strings.language } ?: templates.firstOrNull()
    }
    var selectedTemplate by remember { mutableStateOf(initialTemplate) }
    var messageBody by remember {
        mutableStateOf(
            initialTemplate?.let { TaskMessageFormatter.render(it.bodyTemplate, taskDetail, strings) }
                ?: taskDetail.task.title
        )
    }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(templates) {
        if (selectedTemplate == null && templates.isNotEmpty()) {
            val first = templates.firstOrNull { it.language == strings.language } ?: templates.first()
            selectedTemplate = first
            messageBody = TaskMessageFormatter.render(first.bodyTemplate, taskDetail, strings)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(strings.messageGeneratorTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.messageTemplateSelectLabel, style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(templates, key = { it.id }) { tpl ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = selectedTemplate?.id == tpl.id,
                                onClick = {
                                    selectedTemplate = tpl
                                    messageBody = TaskMessageFormatter.render(tpl.bodyTemplate, taskDetail, strings)
                                },
                                label = { Text(tpl.title) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("msg_tpl_chip_${tpl.id}")
                            )
                            if (!tpl.isBuiltIn) {
                                IconButton(
                                    onClick = { onDeleteCustomTemplate(tpl.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = strings.delete,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = messageBody,
                    onValueChange = { messageBody = it },
                    label = { Text(strings.messageBodyPreviewLabel) },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("message_preview_input")
                )

                Text(
                    text = strings.messagePlaceholdersHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = { showSaveTemplateDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("save_custom_msg_template_btn")
                ) {
                    Icon(Icons.Outlined.BookmarkAdd, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(strings.messageSaveCustomTemplateAction)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("ARMAN AGENT", messageBody))
                    onCopiedMessage(strings.messageCopiedToast)
                    onDismiss()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("copy_generated_message_button")
            ) {
                Icon(Icons.Outlined.ContentCopy, null, Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(strings.messageCopyAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(strings.close)
            }
        }
    )

    if (showSaveTemplateDialog) {
        var tplTitle by remember { mutableStateOf("") }
        var tplBody by remember { mutableStateOf(selectedTemplate?.bodyTemplate ?: messageBody) }
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(strings.messageSaveCustomTemplateAction) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tplTitle,
                        onValueChange = { tplTitle = it },
                        label = { Text(strings.messageCustomTemplateTitleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tplBody,
                        onValueChange = { tplBody = it },
                        label = { Text(strings.messageBodyPreviewLabel) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = strings.messagePlaceholdersHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tplTitle.isNotBlank() && tplBody.isNotBlank()) {
                            onSaveCustomTemplate(null, tplTitle, strings.language, tplBody)
                            showSaveTemplateDialog = false
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
