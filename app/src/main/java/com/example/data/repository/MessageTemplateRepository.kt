package com.example.data.repository

import com.example.core.localization.AppStrings
import com.example.core.util.JalaliDateUtil
import com.example.data.local.dao.MessageTemplateDao
import com.example.data.local.entity.MessageTemplateEntity
import com.example.data.model.AppLanguage
import com.example.data.model.TaskWithDetails
import kotlinx.coroutines.flow.Flow
import java.util.UUID

object TaskMessageFormatter {
    fun render(
        templateBody: String,
        taskDetail: TaskWithDetails,
        strings: AppStrings
    ): String {
        val employee = taskDetail.assignedMember?.fullName?.ifBlank { strings.unassignedLabel }
            ?: strings.unassignedLabel
        val project = taskDetail.project?.name ?: strings.taskNoProjectLabel
        val stage = taskDetail.stage?.stageName ?: "—"
        val deadlineDate = strings.formatDigits(taskDetail.effectiveDueDateJalali)
        val deadlineTime = taskDetail.task.deadlineTimeMinutes?.let {
            JalaliDateUtil.formatTimeMinutes(it, strings.language == AppLanguage.FA)
        }?.ifBlank { "—" } ?: "—"

        return templateBody
            .replace("{employee}", employee)
            .replace("{project}", project)
            .replace("{task}", taskDetail.task.title)
            .replace("{stage}", stage)
            .replace("{deadlineDate}", deadlineDate)
            .replace("{deadlineTime}", deadlineTime)
    }
}

class MessageTemplateRepository(
    private val messageTemplateDao: MessageTemplateDao
) {
    fun observeAllTemplates(): Flow<List<MessageTemplateEntity>> =
        messageTemplateDao.observeAllTemplates()

    suspend fun saveCustomTemplate(
        editingId: String?,
        title: String,
        language: AppLanguage,
        bodyTemplate: String
    ): MessageTemplateEntity {
        val entity = MessageTemplateEntity(
            id = editingId ?: UUID.randomUUID().toString(),
            title = title.trim(),
            language = language,
            bodyTemplate = bodyTemplate.trim(),
            isBuiltIn = false,
            updatedAtEpochMillis = System.currentTimeMillis()
        )
        messageTemplateDao.upsertTemplate(entity)
        return entity
    }

    suspend fun deleteCustomTemplate(templateId: String) {
        messageTemplateDao.deleteCustomTemplate(templateId)
    }
}
