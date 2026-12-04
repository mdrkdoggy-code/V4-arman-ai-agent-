package com.example.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Extend calendar_occasions without deleting existing rows
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN importance TEXT NOT NULL DEFAULT 'NORMAL'")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN description TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN sourceName TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN externalSourceId TEXT")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN sourceUpdatedAtEpochMillis INTEGER")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN createdAtEpochMillis INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN updatedAtEpochMillis INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN isVisible INTEGER NOT NULL DEFAULT 1")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_calendar_occasions_isVisible ON calendar_occasions(isVisible)")

            // 2. Create custom_content_types
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS custom_content_types (
                    id TEXT NOT NULL PRIMARY KEY,
                    nameFa TEXT NOT NULL,
                    nameEn TEXT NOT NULL,
                    isBuiltIn INTEGER NOT NULL,
                    isActive INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_content_types_isActive ON custom_content_types(isActive)")

            // 3. Create stage_templates
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS stage_templates (
                    id TEXT NOT NULL PRIMARY KEY,
                    nameFa TEXT NOT NULL,
                    nameEn TEXT NOT NULL,
                    sortOrder INTEGER NOT NULL,
                    isBuiltIn INTEGER NOT NULL,
                    isEnabledForFutureContent INTEGER NOT NULL,
                    defaultPlannedFeeIrr INTEGER,
                    updatedAtEpochMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_stage_templates_sortOrder ON stage_templates(sortOrder)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_stage_templates_isEnabledForFutureContent ON stage_templates(isEnabledForFutureContent)")

            // 4. Create project_occasion_visibility
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS project_occasion_visibility (
                    id TEXT NOT NULL PRIMARY KEY,
                    projectId TEXT NOT NULL,
                    occasionId TEXT NOT NULL,
                    isAssociated INTEGER NOT NULL,
                    isVisibleInProject INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE,
                    FOREIGN KEY(occasionId) REFERENCES calendar_occasions(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_project_occasion_visibility_projectId ON project_occasion_visibility(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_project_occasion_visibility_occasionId ON project_occasion_visibility(occasionId)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_project_occasion_visibility_projectId_occasionId ON project_occasion_visibility(projectId, occasionId)")

            // 5. Create campaigns & campaign_projects
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS campaigns (
                    id TEXT NOT NULL PRIMARY KEY,
                    occasionId TEXT,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    targetDateEpochMillis INTEGER NOT NULL,
                    targetDateJalali TEXT NOT NULL,
                    status TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(occasionId) REFERENCES calendar_occasions(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_campaigns_occasionId ON campaigns(occasionId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_campaigns_status ON campaigns(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_campaigns_targetDateEpochMillis ON campaigns(targetDateEpochMillis)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS campaign_projects (
                    campaignId TEXT NOT NULL,
                    projectId TEXT NOT NULL,
                    PRIMARY KEY(campaignId, projectId),
                    FOREIGN KEY(campaignId) REFERENCES campaigns(id) ON DELETE CASCADE,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_campaign_projects_campaignId ON campaign_projects(campaignId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_campaign_projects_projectId ON campaign_projects(projectId)")

            // 6. Recreate content_items preserving all existing Phase 01 rows
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS content_items_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    projectId TEXT NOT NULL,
                    title TEXT NOT NULL,
                    contentType TEXT NOT NULL,
                    contentTypeId TEXT,
                    description TEXT NOT NULL,
                    occasionId TEXT,
                    campaignId TEXT,
                    currentStage TEXT NOT NULL,
                    status TEXT NOT NULL,
                    plannedDateEpochMillis INTEGER,
                    plannedDateJalali TEXT,
                    actualCompletionEpochMillis INTEGER,
                    actualCompletionJalali TEXT,
                    plannedProductionEpochMillis INTEGER,
                    plannedProductionJalali TEXT,
                    plannedDeliveryEpochMillis INTEGER,
                    plannedDeliveryJalali TEXT,
                    plannedPublicationEpochMillis INTEGER,
                    plannedPublicationJalali TEXT,
                    actualProductionEpochMillis INTEGER,
                    actualProductionJalali TEXT,
                    actualDeliveryEpochMillis INTEGER,
                    actualDeliveryJalali TEXT,
                    actualPublicationEpochMillis INTEGER,
                    actualPublicationJalali TEXT,
                    internalNotes TEXT NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE,
                    FOREIGN KEY(occasionId) REFERENCES calendar_occasions(id) ON DELETE SET NULL,
                    FOREIGN KEY(campaignId) REFERENCES campaigns(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO content_items_new (
                    id, projectId, title, contentType, contentTypeId, description,
                    occasionId, campaignId, currentStage, status,
                    plannedDateEpochMillis, plannedDateJalali,
                    actualCompletionEpochMillis, actualCompletionJalali,
                    plannedProductionEpochMillis, plannedProductionJalali,
                    plannedDeliveryEpochMillis, plannedDeliveryJalali,
                    plannedPublicationEpochMillis, plannedPublicationJalali,
                    actualProductionEpochMillis, actualProductionJalali,
                    actualDeliveryEpochMillis, actualDeliveryJalali,
                    actualPublicationEpochMillis, actualPublicationJalali,
                    internalNotes, createdAtEpochMillis, updatedAtEpochMillis
                )
                SELECT
                    id, projectId, title, contentType, NULL, '',
                    NULL, NULL, currentStage, status,
                    plannedDateEpochMillis, plannedDateJalali,
                    actualCompletionEpochMillis, actualCompletionJalali,
                    plannedDateEpochMillis, plannedDateJalali,
                    NULL, NULL,
                    NULL, NULL,
                    actualCompletionEpochMillis, actualCompletionJalali,
                    NULL, NULL,
                    NULL, NULL,
                    '', createdAtEpochMillis, createdAtEpochMillis
                FROM content_items
                """.trimIndent()
            )
            db.execSQL("DROP TABLE content_items")
            db.execSQL("ALTER TABLE content_items_new RENAME TO content_items")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_content_items_projectId ON content_items(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_content_items_status ON content_items(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_content_items_occasionId ON content_items(occasionId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_content_items_campaignId ON content_items(campaignId)")

            // 7. Recreate production_stages preserving any existing rows and making assignedMemberId nullable
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS production_stages_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    contentItemId TEXT NOT NULL,
                    stageTemplateId TEXT,
                    stageName TEXT NOT NULL,
                    assignedMemberId TEXT,
                    sequenceOrder INTEGER NOT NULL,
                    status TEXT NOT NULL,
                    plannedStartDateEpochMillis INTEGER,
                    plannedStartDateJalali TEXT,
                    plannedDateEpochMillis INTEGER,
                    plannedDateJalali TEXT,
                    actualCompletionEpochMillis INTEGER,
                    actualCompletionJalali TEXT,
                    notes TEXT NOT NULL,
                    plannedFeeIrr INTEGER,
                    activityQuantity REAL NOT NULL,
                    isExtraActivity INTEGER NOT NULL,
                    preparedForApproval INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(contentItemId) REFERENCES content_items(id) ON DELETE CASCADE,
                    FOREIGN KEY(assignedMemberId) REFERENCES team_members(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO production_stages_new (
                    id, contentItemId, stageTemplateId, stageName, assignedMemberId,
                    sequenceOrder, status, plannedStartDateEpochMillis, plannedStartDateJalali,
                    plannedDateEpochMillis, plannedDateJalali, actualCompletionEpochMillis, actualCompletionJalali,
                    notes, plannedFeeIrr, activityQuantity, isExtraActivity, preparedForApproval, updatedAtEpochMillis
                )
                SELECT
                    id, contentItemId, NULL, stageName, assignedMemberId,
                    sequenceOrder,
                    CASE status
                        WHEN 'TODO' THEN 'NOT_STARTED'
                        WHEN 'BLOCKED' THEN 'REJECTED'
                        ELSE status
                    END,
                    NULL, NULL,
                    plannedDateEpochMillis, plannedDateJalali, actualCompletionEpochMillis, actualCompletionJalali,
                    '', NULL, 1.0, 0, 0, 0
                FROM production_stages
                """.trimIndent()
            )
            db.execSQL("DROP TABLE production_stages")
            db.execSQL("ALTER TABLE production_stages_new RENAME TO production_stages")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_production_stages_contentItemId ON production_stages(contentItemId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_production_stages_assignedMemberId ON production_stages(assignedMemberId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_production_stages_status ON production_stages(status)")

            // 8. Recreate planned_tasks adding optional Phase 02 contentItemId & stageId links
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS planned_tasks_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    projectId TEXT NOT NULL,
                    contentItemId TEXT,
                    stageId TEXT,
                    assignedMemberId TEXT NOT NULL,
                    title TEXT NOT NULL,
                    plannedDateEpochMillis INTEGER NOT NULL,
                    plannedDateJalali TEXT NOT NULL,
                    actualCompletionEpochMillis INTEGER,
                    actualCompletionJalali TEXT,
                    status TEXT NOT NULL,
                    approvalStatus TEXT NOT NULL,
                    approvedAtEpochMillis INTEGER,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE,
                    FOREIGN KEY(contentItemId) REFERENCES content_items(id) ON DELETE SET NULL,
                    FOREIGN KEY(stageId) REFERENCES production_stages(id) ON DELETE SET NULL,
                    FOREIGN KEY(assignedMemberId) REFERENCES team_members(id) ON DELETE RESTRICT
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO planned_tasks_new (
                    id, projectId, contentItemId, stageId, assignedMemberId, title,
                    plannedDateEpochMillis, plannedDateJalali, actualCompletionEpochMillis,
                    actualCompletionJalali, status, approvalStatus, approvedAtEpochMillis
                )
                SELECT
                    id, projectId, NULL, NULL, assignedMemberId, title,
                    plannedDateEpochMillis, plannedDateJalali, actualCompletionEpochMillis,
                    actualCompletionJalali, status, approvalStatus, approvedAtEpochMillis
                FROM planned_tasks
                """.trimIndent()
            )
            db.execSQL("DROP TABLE planned_tasks")
            db.execSQL("ALTER TABLE planned_tasks_new RENAME TO planned_tasks")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_projectId ON planned_tasks(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_contentItemId ON planned_tasks(contentItemId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_stageId ON planned_tasks(stageId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_assignedMemberId ON planned_tasks(assignedMemberId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_status ON planned_tasks(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_approvalStatus ON planned_tasks(approvalStatus)")

            // 9. Seed built-in defaults
            seedDefaultCatalogs(db)
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Recreate planned_tasks with Phase 03 scheduling/priority/reminder fields and unique stageId index
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS planned_tasks_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    projectId TEXT,
                    contentItemId TEXT,
                    stageId TEXT,
                    assignedMemberId TEXT,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    origin TEXT NOT NULL,
                    category TEXT NOT NULL,
                    plannedDateEpochMillis INTEGER NOT NULL,
                    plannedDateJalali TEXT NOT NULL,
                    plannedStartTimeMinutes INTEGER,
                    deadlineDateEpochMillis INTEGER,
                    deadlineDateJalali TEXT,
                    deadlineTimeMinutes INTEGER,
                    actualCompletionEpochMillis INTEGER,
                    actualCompletionJalali TEXT,
                    actualCompletionTimeMinutes INTEGER,
                    priority TEXT NOT NULL,
                    status TEXT NOT NULL,
                    internalNotes TEXT NOT NULL,
                    reminderEnabled INTEGER NOT NULL,
                    reminderOffsetMinutes INTEGER NOT NULL,
                    soundUri TEXT,
                    soundDisplayName TEXT NOT NULL,
                    notificationRequestCode INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    approvalStatus TEXT NOT NULL,
                    approvedAtEpochMillis INTEGER,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE,
                    FOREIGN KEY(contentItemId) REFERENCES content_items(id) ON DELETE SET NULL,
                    FOREIGN KEY(stageId) REFERENCES production_stages(id) ON DELETE SET NULL,
                    FOREIGN KEY(assignedMemberId) REFERENCES team_members(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO planned_tasks_new (
                    id, projectId, contentItemId, stageId, assignedMemberId, title,
                    description, origin, category,
                    plannedDateEpochMillis, plannedDateJalali, plannedStartTimeMinutes,
                    deadlineDateEpochMillis, deadlineDateJalali, deadlineTimeMinutes,
                    actualCompletionEpochMillis, actualCompletionJalali, actualCompletionTimeMinutes,
                    priority, status, internalNotes,
                    reminderEnabled, reminderOffsetMinutes, soundUri, soundDisplayName,
                    notificationRequestCode, createdAtEpochMillis, updatedAtEpochMillis,
                    approvalStatus, approvedAtEpochMillis
                )
                SELECT
                    id, projectId, contentItemId, stageId, assignedMemberId, title,
                    '',
                    CASE WHEN stageId IS NOT NULL THEN 'PRODUCTION_STAGE' ELSE 'ADMIN_ASSIGNED' END,
                    'PRODUCTION',
                    plannedDateEpochMillis, plannedDateJalali, NULL,
                    plannedDateEpochMillis, plannedDateJalali, NULL,
                    actualCompletionEpochMillis, actualCompletionJalali, NULL,
                    'NORMAL',
                    CASE status
                        WHEN 'TODO' THEN 'NOT_STARTED'
                        WHEN 'BLOCKED' THEN 'PLANNED'
                        ELSE status
                    END,
                    '',
                    0, 60, NULL, '',
                    0, plannedDateEpochMillis, plannedDateEpochMillis,
                    approvalStatus, approvedAtEpochMillis
                FROM planned_tasks
                """.trimIndent()
            )
            db.execSQL("DROP TABLE planned_tasks")
            db.execSQL("ALTER TABLE planned_tasks_new RENAME TO planned_tasks")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_projectId ON planned_tasks(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_contentItemId ON planned_tasks(contentItemId)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_planned_tasks_stageId ON planned_tasks(stageId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_assignedMemberId ON planned_tasks(assignedMemberId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_status ON planned_tasks(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_approvalStatus ON planned_tasks(approvalStatus)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_plannedDateJalali ON planned_tasks(plannedDateJalali)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_deadlineDateJalali ON planned_tasks(deadlineDateJalali)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_priority ON planned_tasks(priority)")

            // 2. Recreate local_reminders preserving all existing v1/v2 rows
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS local_reminders_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    kind TEXT NOT NULL,
                    projectId TEXT,
                    memberId TEXT,
                    taskId TEXT,
                    occasionId TEXT,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    triggerAtEpochMillis INTEGER NOT NULL,
                    triggerDateJalali TEXT NOT NULL,
                    triggerTimeMinutes INTEGER,
                    isEnabled INTEGER NOT NULL,
                    repeatType TEXT NOT NULL,
                    repeatWeekdaysMask INTEGER NOT NULL,
                    repeatIntervalDays INTEGER NOT NULL,
                    priority TEXT NOT NULL,
                    soundUri TEXT,
                    soundDisplayName TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    snoozedUntilEpochMillis INTEGER,
                    isCompleted INTEGER NOT NULL,
                    completedAtEpochMillis INTEGER,
                    notificationRequestCode INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE,
                    FOREIGN KEY(memberId) REFERENCES team_members(id) ON DELETE CASCADE,
                    FOREIGN KEY(taskId) REFERENCES planned_tasks(id) ON DELETE CASCADE,
                    FOREIGN KEY(occasionId) REFERENCES calendar_occasions(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO local_reminders_new (
                    id, kind, projectId, memberId, taskId, occasionId,
                    title, description, triggerAtEpochMillis, triggerDateJalali, triggerTimeMinutes,
                    isEnabled, repeatType, repeatWeekdaysMask, repeatIntervalDays,
                    priority, soundUri, soundDisplayName, notes,
                    snoozedUntilEpochMillis, isCompleted, completedAtEpochMillis,
                    notificationRequestCode, createdAtEpochMillis, updatedAtEpochMillis
                )
                SELECT
                    id,
                    CASE WHEN taskId IS NOT NULL THEN 'EMPLOYEE_TASK_DEADLINE' ELSE 'PERSONAL_MANAGER' END,
                    projectId, memberId, taskId, occasionId,
                    title, '', triggerAtEpochMillis, triggerDateJalali, NULL,
                    1, 'NONE', 0, 1,
                    'NORMAL', NULL, '', '',
                    NULL, isCompleted, CASE WHEN isCompleted = 1 THEN createdAtEpochMillis ELSE NULL END,
                    0, createdAtEpochMillis, createdAtEpochMillis
                FROM local_reminders
                """.trimIndent()
            )
            db.execSQL("DROP TABLE local_reminders")
            db.execSQL("ALTER TABLE local_reminders_new RENAME TO local_reminders")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_local_reminders_projectId ON local_reminders(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_local_reminders_memberId ON local_reminders(memberId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_local_reminders_taskId ON local_reminders(taskId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_local_reminders_occasionId ON local_reminders(occasionId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_local_reminders_kind ON local_reminders(kind)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_local_reminders_isCompleted ON local_reminders(isCompleted)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_local_reminders_triggerAtEpochMillis ON local_reminders(triggerAtEpochMillis)")

            // 3. Create checklist_templates
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS checklist_templates (
                    id TEXT NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    isBuiltIn INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_checklist_templates_createdAtEpochMillis ON checklist_templates(createdAtEpochMillis)")

            // 4. Create admin_checklist_items
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS admin_checklist_items (
                    id TEXT NOT NULL PRIMARY KEY,
                    templateId TEXT,
                    title TEXT NOT NULL,
                    scheduledDateEpochMillis INTEGER NOT NULL,
                    scheduledDateJalali TEXT NOT NULL,
                    optionalTimeMinutes INTEGER,
                    priority TEXT NOT NULL,
                    recurrenceType TEXT NOT NULL,
                    recurrenceWeekdaysMask INTEGER NOT NULL,
                    recurrenceIntervalDays INTEGER NOT NULL,
                    isCompleted INTEGER NOT NULL,
                    completedAtEpochMillis INTEGER,
                    completedAtJalali TEXT,
                    notes TEXT NOT NULL,
                    sortOrder INTEGER NOT NULL,
                    reminderEnabled INTEGER NOT NULL,
                    soundUri TEXT,
                    notificationRequestCode INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(templateId) REFERENCES checklist_templates(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_checklist_items_templateId ON admin_checklist_items(templateId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_checklist_items_scheduledDateJalali ON admin_checklist_items(scheduledDateJalali)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_checklist_items_isCompleted ON admin_checklist_items(isCompleted)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_checklist_items_sortOrder ON admin_checklist_items(sortOrder)")

            // 5. Create admin_checklist_history
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS admin_checklist_history (
                    id TEXT NOT NULL PRIMARY KEY,
                    checklistItemId TEXT NOT NULL,
                    titleSnapshot TEXT NOT NULL,
                    occurrenceDateJalali TEXT NOT NULL,
                    completedAtEpochMillis INTEGER NOT NULL,
                    completedAtJalali TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    FOREIGN KEY(checklistItemId) REFERENCES admin_checklist_items(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_checklist_history_checklistItemId ON admin_checklist_history(checklistItemId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_checklist_history_occurrenceDateJalali ON admin_checklist_history(occurrenceDateJalali)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_checklist_history_completedAtEpochMillis ON admin_checklist_history(completedAtEpochMillis)")

            // 6. Create task_completion_history
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS task_completion_history (
                    id TEXT NOT NULL PRIMARY KEY,
                    taskId TEXT NOT NULL,
                    previousStatus TEXT NOT NULL,
                    newStatus TEXT NOT NULL,
                    changedAtEpochMillis INTEGER NOT NULL,
                    changedAtJalali TEXT NOT NULL,
                    changedTimeMinutes INTEGER,
                    note TEXT NOT NULL,
                    FOREIGN KEY(taskId) REFERENCES planned_tasks(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_task_completion_history_taskId ON task_completion_history(taskId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_task_completion_history_changedAtEpochMillis ON task_completion_history(changedAtEpochMillis)")

            // 7. Create message_templates
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS message_templates (
                    id TEXT NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    language TEXT NOT NULL,
                    bodyTemplate TEXT NOT NULL,
                    isBuiltIn INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_message_templates_language ON message_templates(language)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_message_templates_isBuiltIn ON message_templates(isBuiltIn)")

            // 8. Create scheduled_notification_meta
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS scheduled_notification_meta (
                    id TEXT NOT NULL PRIMARY KEY,
                    targetType TEXT NOT NULL,
                    targetId TEXT NOT NULL,
                    requestCode INTEGER NOT NULL,
                    channelId TEXT NOT NULL,
                    scheduledAtEpochMillis INTEGER NOT NULL,
                    soundUri TEXT,
                    isActive INTEGER NOT NULL,
                    lastScheduledAtEpochMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_scheduled_notification_meta_targetType_targetId ON scheduled_notification_meta(targetType, targetId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_scheduled_notification_meta_requestCode ON scheduled_notification_meta(requestCode)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_scheduled_notification_meta_isActive ON scheduled_notification_meta(isActive)")

            // 9. Seed Phase 03 defaults
            seedPhase03Defaults(db)
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Custom activity categories
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS custom_activity_categories (
                    id TEXT NOT NULL PRIMARY KEY,
                    key TEXT NOT NULL,
                    nameFa TEXT NOT NULL,
                    nameEn TEXT NOT NULL,
                    isBuiltIn INTEGER NOT NULL,
                    isActive INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_custom_activity_categories_key ON custom_activity_categories(key)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_activity_categories_isActive ON custom_activity_categories(isActive)")

            // 2. Activity rates & rate history
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS activity_rates (
                    id TEXT NOT NULL PRIMARY KEY,
                    activityName TEXT NOT NULL,
                    categoryKey TEXT NOT NULL,
                    categoryLabel TEXT NOT NULL,
                    description TEXT NOT NULL,
                    defaultUnit TEXT NOT NULL,
                    unitRateIrr INTEGER NOT NULL,
                    projectId TEXT,
                    effectiveFromJalali TEXT,
                    effectiveFromEpochMillis INTEGER,
                    effectiveUntilJalali TEXT,
                    effectiveUntilEpochMillis INTEGER,
                    isActive INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_activity_rates_categoryKey ON activity_rates(categoryKey)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_activity_rates_projectId ON activity_rates(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_activity_rates_isActive ON activity_rates(isActive)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS activity_rate_history (
                    id TEXT NOT NULL PRIMARY KEY,
                    rateId TEXT NOT NULL,
                    previousUnitRateIrr INTEGER,
                    newUnitRateIrr INTEGER NOT NULL,
                    changedAtEpochMillis INTEGER NOT NULL,
                    changedAtJalali TEXT NOT NULL,
                    note TEXT NOT NULL,
                    FOREIGN KEY(rateId) REFERENCES activity_rates(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_activity_rate_history_rateId ON activity_rate_history(rateId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_activity_rate_history_changedAtEpochMillis ON activity_rate_history(changedAtEpochMillis)")

            // 3. Stage financial_records_new & approved_work_records_new safely preserving all existing rows
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS approved_work_records_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    sourceType TEXT NOT NULL,
                    taskId TEXT,
                    stageId TEXT,
                    contentItemId TEXT,
                    projectId TEXT,
                    memberId TEXT NOT NULL,
                    activityName TEXT NOT NULL,
                    categoryKey TEXT NOT NULL,
                    categoryLabel TEXT NOT NULL,
                    workDescription TEXT NOT NULL,
                    workDateEpochMillis INTEGER NOT NULL,
                    workDateJalali TEXT NOT NULL,
                    quantity INTEGER NOT NULL,
                    unitName TEXT NOT NULL,
                    unitRateIrr INTEGER NOT NULL,
                    totalAmountIrr INTEGER NOT NULL,
                    appliedRateId TEXT,
                    rateOverriddenManually INTEGER NOT NULL,
                    approvalStatus TEXT NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    approvedAtEpochMillis INTEGER,
                    approvedAtJalali TEXT,
                    rejectionReason TEXT NOT NULL,
                    reversedByRecordId TEXT,
                    notes TEXT NOT NULL,
                    FOREIGN KEY(taskId) REFERENCES planned_tasks(id) ON DELETE SET NULL,
                    FOREIGN KEY(stageId) REFERENCES production_stages(id) ON DELETE SET NULL,
                    FOREIGN KEY(contentItemId) REFERENCES content_items(id) ON DELETE SET NULL,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE RESTRICT,
                    FOREIGN KEY(memberId) REFERENCES team_members(id) ON DELETE RESTRICT
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO approved_work_records_new (
                    id, sourceType, taskId, stageId, contentItemId, projectId, memberId,
                    activityName, categoryKey, categoryLabel, workDescription,
                    workDateEpochMillis, workDateJalali, quantity, unitName,
                    unitRateIrr, totalAmountIrr, appliedRateId, rateOverriddenManually,
                    approvalStatus, createdAtEpochMillis, updatedAtEpochMillis,
                    approvedAtEpochMillis, approvedAtJalali, rejectionReason, reversedByRecordId, notes
                )
                SELECT
                    id, 'TASK', taskId, NULL, NULL, projectId, memberId,
                    'Legacy Approved Work', 'OTHER_CUSTOM', 'Other', '',
                    approvedAtEpochMillis, approvedAtJalali,
                    CASE WHEN CAST(workUnits AS INTEGER) > 0 THEN CAST(workUnits AS INTEGER) ELSE 1 END,
                    'unit', 0, 0, NULL, 0,
                    'APPROVED', approvedAtEpochMillis, approvedAtEpochMillis,
                    approvedAtEpochMillis, approvedAtJalali, '', NULL, notes
                FROM approved_work_records
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS financial_records_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    projectId TEXT,
                    memberId TEXT,
                    approvedWorkRecordId TEXT,
                    recordType TEXT NOT NULL,
                    paymentMethod TEXT NOT NULL,
                    amountIrr INTEGER NOT NULL,
                    recordDateEpochMillis INTEGER NOT NULL,
                    recordDateJalali TEXT NOT NULL,
                    description TEXT NOT NULL,
                    referenceNumber TEXT NOT NULL,
                    relatedFinancialRecordId TEXT,
                    isReversed INTEGER NOT NULL,
                    reversedAtEpochMillis INTEGER,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    notes TEXT NOT NULL,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE RESTRICT,
                    FOREIGN KEY(memberId) REFERENCES team_members(id) ON DELETE RESTRICT,
                    FOREIGN KEY(approvedWorkRecordId) REFERENCES approved_work_records(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO financial_records_new (
                    id, projectId, memberId, approvedWorkRecordId, recordType, paymentMethod,
                    amountIrr, recordDateEpochMillis, recordDateJalali,
                    description, referenceNumber, relatedFinancialRecordId,
                    isReversed, reversedAtEpochMillis, createdAtEpochMillis, updatedAtEpochMillis, notes
                )
                SELECT
                    id, projectId, memberId, approvedWorkRecordId, recordType, 'BANK_TRANSFER',
                    amountIrr, recordDateEpochMillis, recordDateJalali,
                    notes, '', NULL,
                    0, NULL, recordDateEpochMillis, recordDateEpochMillis, notes
                FROM financial_records
                """.trimIndent()
            )

            db.execSQL("DROP TABLE financial_records")
            db.execSQL("DROP TABLE approved_work_records")
            db.execSQL("ALTER TABLE approved_work_records_new RENAME TO approved_work_records")
            db.execSQL("ALTER TABLE financial_records_new RENAME TO financial_records")

            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_approved_work_records_taskId ON approved_work_records(taskId)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_approved_work_records_stageId ON approved_work_records(stageId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_approved_work_records_contentItemId ON approved_work_records(contentItemId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_approved_work_records_projectId ON approved_work_records(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_approved_work_records_memberId ON approved_work_records(memberId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_approved_work_records_approvalStatus ON approved_work_records(approvalStatus)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_approved_work_records_workDateEpochMillis ON approved_work_records(workDateEpochMillis)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_approved_work_records_categoryKey ON approved_work_records(categoryKey)")

            db.execSQL("CREATE INDEX IF NOT EXISTS index_financial_records_projectId ON financial_records(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_financial_records_memberId ON financial_records(memberId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_financial_records_approvedWorkRecordId ON financial_records(approvedWorkRecordId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_financial_records_recordDateEpochMillis ON financial_records(recordDateEpochMillis)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_financial_records_recordType ON financial_records(recordType)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_financial_records_isReversed ON financial_records(isReversed)")

            // 4. Payment allocations
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS payment_allocations (
                    id TEXT NOT NULL PRIMARY KEY,
                    financialRecordId TEXT NOT NULL,
                    approvedWorkRecordId TEXT NOT NULL,
                    allocatedAmountIrr INTEGER NOT NULL,
                    isReversed INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(financialRecordId) REFERENCES financial_records(id) ON DELETE CASCADE,
                    FOREIGN KEY(approvedWorkRecordId) REFERENCES approved_work_records(id) ON DELETE RESTRICT
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_payment_allocations_financialRecordId ON payment_allocations(financialRecordId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_payment_allocations_approvedWorkRecordId ON payment_allocations(approvedWorkRecordId)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_payment_allocations_financialRecordId_approvedWorkRecordId ON payment_allocations(financialRecordId, approvedWorkRecordId)")

            // 5. Financial audit log
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS financial_audit_logs (
                    id TEXT NOT NULL PRIMARY KEY,
                    action TEXT NOT NULL,
                    targetType TEXT NOT NULL,
                    targetId TEXT NOT NULL,
                    memberId TEXT,
                    projectId TEXT,
                    amountIrr INTEGER,
                    summary TEXT NOT NULL,
                    occurredAtEpochMillis INTEGER NOT NULL,
                    occurredAtJalali TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_financial_audit_logs_targetType ON financial_audit_logs(targetType)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_financial_audit_logs_targetId ON financial_audit_logs(targetId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_financial_audit_logs_memberId ON financial_audit_logs(memberId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_financial_audit_logs_projectId ON financial_audit_logs(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_financial_audit_logs_occurredAtEpochMillis ON financial_audit_logs(occurredAtEpochMillis)")

            // 6. Seed Phase 04 default categories and sample configurable rates
            seedPhase04Defaults(db)
        }
    }

    fun seedDefaultCatalogs(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()
        val builtInTypes = listOf(
            Triple("type_reels", "ریلز", "Reels"),
            Triple("type_video", "ویدیو", "Video"),
            Triple("type_post", "پست", "Post"),
            Triple("type_story", "استوری", "Story"),
            Triple("type_carousel", "اسلاید / کاروسل", "Carousel"),
            Triple("type_cover", "طراحی کاور", "Cover Design")
        )
        builtInTypes.forEach { (id, fa, en) ->
            db.execSQL(
                "INSERT OR IGNORE INTO custom_content_types (id, nameFa, nameEn, isBuiltIn, isActive, createdAtEpochMillis) VALUES (?, ?, ?, 1, 1, ?)",
                arrayOf<Any>(id, fa, en, now)
            )
        }

        val defaultStages = listOf(
            Triple("stage_idea", "ایده‌پردازی", "Idea Development"),
            Triple("stage_script", "سناریونویسی", "Scriptwriting"),
            Triple("stage_filming", "فیلم‌برداری", "Filming"),
            Triple("stage_editing", "تدوین و پس‌تولید", "Editing and Post-production"),
            Triple("stage_cover", "طراحی کاور", "Cover Design")
        )
        defaultStages.forEachIndexed { index, (id, fa, en) ->
            db.execSQL(
                "INSERT OR IGNORE INTO stage_templates (id, nameFa, nameEn, sortOrder, isBuiltIn, isEnabledForFutureContent, defaultPlannedFeeIrr, updatedAtEpochMillis) VALUES (?, ?, ?, ?, 1, 1, NULL, ?)",
                arrayOf<Any>(id, fa, en, index + 1, now)
            )
        }

        seedPhase03Defaults(db)
        seedPhase04Defaults(db)
    }

    fun seedPhase03Defaults(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()
        db.execSQL(
            "INSERT OR IGNORE INTO checklist_templates (id, title, description, isBuiltIn, createdAtEpochMillis) VALUES (?, ?, ?, 1, ?)",
            arrayOf<Any>(
                "tpl_daily_manager",
                "روتین روزانه مدیر / Daily Manager Routine",
                "برنامه روزانه پیشنهادی مدیریت پیگیری‌ها و بررسی پیشرفت تولید",
                now
            )
        )
        db.execSQL(
            "INSERT OR IGNORE INTO message_templates (id, title, language, bodyTemplate, isBuiltIn, updatedAtEpochMillis) VALUES (?, ?, ?, ?, 1, ?)",
            arrayOf<Any>(
                "msg_tpl_fa_standard",
                "یادآوری استاندارد وظیفه (فارسی)",
                "FA",
                "سلام {employee} عزیز 👋\nیادآوری وظیفه در پروژه «{project}»:\n• عنوان: {task}\n• مرحله تولید: {stage}\n• مهلت تحویل: {deadlineDate} ساعت {deadlineTime}\nلطفاً در صورت نیاز به هماهنگی اطلاع دهید.",
                now
            )
        )
        db.execSQL(
            "INSERT OR IGNORE INTO message_templates (id, title, language, bodyTemplate, isBuiltIn, updatedAtEpochMillis) VALUES (?, ?, ?, ?, 1, ?)",
            arrayOf<Any>(
                "msg_tpl_fa_urgent",
                "پیگیری فوری و تحویل نزدیک (فارسی)",
                "FA",
                "{employee} گرامی،\nزمان تحویل وظیفه «{task}» ({stage}) برای پروژه «{project}» نزدیک است.\nموعد نهایی: {deadlineDate} - {deadlineTime}\nممنون می‌شوم وضعیت را اعلام کنید.",
                now
            )
        )
        db.execSQL(
            "INSERT OR IGNORE INTO message_templates (id, title, language, bodyTemplate, isBuiltIn, updatedAtEpochMillis) VALUES (?, ?, ?, ?, 1, ?)",
            arrayOf<Any>(
                "msg_tpl_en_standard",
                "Standard Task Follow-up (English)",
                "EN",
                "Hi {employee},\nQuick follow-up on project \"{project}\":\n• Task: {task}\n• Production Stage: {stage}\n• Deadline: {deadlineDate} at {deadlineTime}\nPlease let me know if you need anything.",
                now
            )
        )
    }

    fun seedPhase04Defaults(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()
        val categories = listOf(
            Triple("cat_idea", "IDEA_DEVELOPMENT", "ایده‌پردازی" to "Idea Development"),
            Triple("cat_script", "SCRIPTWRITING", "سناریونویسی" to "Scriptwriting"),
            Triple("cat_filming", "FILMING", "فیلم‌برداری" to "Filming"),
            Triple("cat_editing", "EDITING", "تدوین" to "Editing"),
            Triple("cat_post", "POST_PRODUCTION", "پس‌تولید" to "Post-production"),
            Triple("cat_cover", "COVER_DESIGN", "طراحی کاور" to "Cover Design"),
            Triple("cat_photo", "PHOTOGRAPHY", "عکاسی" to "Photography"),
            Triple("cat_graphic", "GRAPHIC_DESIGN", "طراحی گرافیک" to "Graphic Design"),
            Triple("cat_publish", "CONTENT_PUBLISHING", "انتشار محتوا" to "Content Publishing"),
            Triple("cat_other", "OTHER_CUSTOM", "سایر / سفارشی" to "Other / Custom")
        )
        categories.forEach { (id, key, names) ->
            db.execSQL(
                "INSERT OR IGNORE INTO custom_activity_categories (id, key, nameFa, nameEn, isBuiltIn, isActive, createdAtEpochMillis) VALUES (?, ?, ?, ?, 1, 1, ?)",
                arrayOf<Any>(id, key, names.first, names.second, now)
            )
        }

        data class DefaultRateSeed(
            val id: String,
            val activityName: String,
            val categoryKey: String,
            val categoryLabel: String,
            val unit: String,
            val rateIrr: Long
        )

        val starterRates = listOf(
            DefaultRateSeed("rate_idea_default", "ایده‌پردازی ریلز و پست / Idea Development", "IDEA_DEVELOPMENT", "ایده‌پردازی", "محتوا / Item", 2_500_000L),
            DefaultRateSeed("rate_script_default", "سناریونویسی / Scriptwriting", "SCRIPTWRITING", "سناریونویسی", "سناریو / Script", 3_500_000L),
            DefaultRateSeed("rate_filming_default", "فیلم‌برداری جلسه / Filming Session", "FILMING", "فیلم‌برداری", "جلسه / Session", 12_000_000L),
            DefaultRateSeed("rate_editing_default", "تدوین ریلز / Reel Editing", "EDITING", "تدوین", "ویدیو / Video", 6_500_000L),
            DefaultRateSeed("rate_post_default", "اصلاح رنگ و صدا / Post-production", "POST_PRODUCTION", "پس‌تولید", "ویدیو / Video", 4_000_000L),
            DefaultRateSeed("rate_cover_default", "طراحی کاور / Cover Design", "COVER_DESIGN", "طراحی کاور", "طرح / Design", 1_800_000L),
            DefaultRateSeed("rate_photo_default", "عکاسی / Photography", "PHOTOGRAPHY", "عکاسی", "مجموعه / Set", 8_000_000L),
            DefaultRateSeed("rate_graphic_default", "طراحی گرافیک / Graphic Design", "GRAPHIC_DESIGN", "طراحی گرافیک", "طرح / Design", 3_000_000L),
            DefaultRateSeed("rate_publish_default", "انتشار و زمان‌بندی / Content Publishing", "CONTENT_PUBLISHING", "انتشار محتوا", "پست / Post", 1_000_000L)
        )
        starterRates.forEach { seed ->
            db.execSQL(
                """
                INSERT OR IGNORE INTO activity_rates (
                    id, activityName, categoryKey, categoryLabel, description, defaultUnit, unitRateIrr,
                    projectId, effectiveFromJalali, effectiveFromEpochMillis, effectiveUntilJalali, effectiveUntilEpochMillis,
                    isActive, createdAtEpochMillis, updatedAtEpochMillis
                ) VALUES (?, ?, ?, ?, '', ?, ?, NULL, NULL, NULL, NULL, NULL, 1, ?, ?)
                """.trimIndent(),
                arrayOf<Any>(seed.id, seed.activityName, seed.categoryKey, seed.categoryLabel, seed.unit, seed.rateIrr, now, now)
            )
        }
    }
}
