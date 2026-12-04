package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.util.JalaliDateUtil
import com.example.data.local.ArmanDatabase
import com.example.data.local.DatabaseMigrations
import com.example.data.model.AppLanguage
import com.example.data.model.MonthlyContentTarget
import com.example.data.model.ProductionStageStatus
import com.example.data.model.RecurrenceType
import com.example.data.model.TaskCategory
import com.example.data.model.TaskOrigin
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.repository.ChecklistRepository
import com.example.data.repository.ContentProductionRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.ReminderRepository
import com.example.data.repository.TaskRepository
import com.example.data.repository.TeamRepository
import com.example.service.backup.BackupValidationResult
import com.example.service.backup.LocalBackupService
import com.example.service.notification.SoundManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArmanPhase03Test {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun migration_v2_to_v3_preserves_phase02_data_and_adds_phase03_tables(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_mig_v2_v3_${System.currentTimeMillis()}.db"

        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE team_members (id TEXT NOT NULL PRIMARY KEY, fullName TEXT NOT NULL, avatarUri TEXT, email TEXT NOT NULL, phone TEXT NOT NULL, contactInfo TEXT NOT NULL, internalNotes TEXT NOT NULL, status TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL, createdAtJalali TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL)")
                    db.execSQL("CREATE INDEX index_team_members_status ON team_members(status)")
                    db.execSQL("CREATE INDEX index_team_members_fullName ON team_members(fullName)")

                    db.execSQL("CREATE TABLE projects (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, clientName TEXT NOT NULL, description TEXT NOT NULL, status TEXT NOT NULL, startDateEpochMillis INTEGER NOT NULL, startDateJalali TEXT NOT NULL, endDateEpochMillis INTEGER, endDateJalali TEXT, internalNotes TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, target_reelsTarget INTEGER NOT NULL, target_postsTarget INTEGER NOT NULL, target_storiesTarget INTEGER NOT NULL, target_motionTarget INTEGER NOT NULL, target_notes TEXT NOT NULL)")
                    db.execSQL("CREATE INDEX index_projects_status ON projects(status)")
                    db.execSQL("CREATE INDEX index_projects_name ON projects(name)")
                    db.execSQL("CREATE INDEX index_projects_clientName ON projects(clientName)")

                    db.execSQL("CREATE TABLE project_member_assignments (id TEXT NOT NULL PRIMARY KEY, projectId TEXT NOT NULL, memberId TEXT NOT NULL, role TEXT NOT NULL, responsibilities TEXT NOT NULL, assignmentDateEpochMillis INTEGER NOT NULL, assignmentDateJalali TEXT NOT NULL, status TEXT NOT NULL, internalNotes TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE, FOREIGN KEY(memberId) REFERENCES team_members(id) ON DELETE RESTRICT)")
                    db.execSQL("CREATE INDEX index_project_member_assignments_projectId ON project_member_assignments(projectId)")
                    db.execSQL("CREATE INDEX index_project_member_assignments_memberId ON project_member_assignments(memberId)")
                    db.execSQL("CREATE UNIQUE INDEX index_project_member_assignments_projectId_memberId ON project_member_assignments(projectId, memberId)")

                    db.execSQL("CREATE TABLE calendar_occasions (id TEXT NOT NULL PRIMARY KEY, externalKey TEXT, titleFa TEXT NOT NULL, titleEn TEXT NOT NULL, category TEXT NOT NULL, importance TEXT NOT NULL, isHoliday INTEGER NOT NULL, isLunar INTEGER NOT NULL, isVisible INTEGER NOT NULL, jalaliYear INTEGER NOT NULL, jalaliMonth INTEGER NOT NULL, jalaliDay INTEGER NOT NULL, jalaliDateKey TEXT NOT NULL, gregorianDateIso TEXT NOT NULL, description TEXT NOT NULL, sourceType TEXT NOT NULL, syncYear INTEGER, lastSyncedAtEpochMillis INTEGER, notes TEXT NOT NULL)")
                    db.execSQL("CREATE UNIQUE INDEX index_calendar_occasions_externalKey ON calendar_occasions(externalKey)")
                    db.execSQL("CREATE INDEX index_calendar_occasions_jalaliYear_jalaliMonth_jalaliDay ON calendar_occasions(jalaliYear, jalaliMonth, jalaliDay)")
                    db.execSQL("CREATE INDEX index_calendar_occasions_jalaliDateKey ON calendar_occasions(jalaliDateKey)")
                    db.execSQL("CREATE INDEX index_calendar_occasions_category ON calendar_occasions(category)")
                    db.execSQL("CREATE INDEX index_calendar_occasions_sourceType ON calendar_occasions(sourceType)")

                    db.execSQL("CREATE TABLE custom_content_types (id TEXT NOT NULL PRIMARY KEY, nameFa TEXT NOT NULL, nameEn TEXT NOT NULL, isBuiltIn INTEGER NOT NULL, isActive INTEGER NOT NULL, createdAtEpochMillis INTEGER NOT NULL)")
                    db.execSQL("CREATE INDEX index_custom_content_types_nameFa ON custom_content_types(nameFa)")

                    db.execSQL("CREATE TABLE stage_templates (id TEXT NOT NULL PRIMARY KEY, nameFa TEXT NOT NULL, nameEn TEXT NOT NULL, sortOrder INTEGER NOT NULL, isBuiltIn INTEGER NOT NULL, isEnabledForFutureContent INTEGER NOT NULL, defaultPlannedFeeIrr INTEGER, updatedAtEpochMillis INTEGER NOT NULL)")
                    db.execSQL("CREATE INDEX index_stage_templates_sortOrder ON stage_templates(sortOrder)")

                    db.execSQL("CREATE TABLE campaigns (id TEXT NOT NULL PRIMARY KEY, occasionId TEXT, title TEXT NOT NULL, description TEXT NOT NULL, targetDateEpochMillis INTEGER NOT NULL, targetDateJalali TEXT NOT NULL, status TEXT NOT NULL, notes TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, FOREIGN KEY(occasionId) REFERENCES calendar_occasions(id) ON DELETE SET NULL)")
                    db.execSQL("CREATE INDEX index_campaigns_occasionId ON campaigns(occasionId)")
                    db.execSQL("CREATE INDEX index_campaigns_targetDateJalali ON campaigns(targetDateJalali)")
                    db.execSQL("CREATE INDEX index_campaigns_status ON campaigns(status)")

                    db.execSQL("CREATE TABLE campaign_projects (campaignId TEXT NOT NULL, projectId TEXT NOT NULL, PRIMARY KEY(campaignId, projectId), FOREIGN KEY(campaignId) REFERENCES campaigns(id) ON DELETE CASCADE, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE)")
                    db.execSQL("CREATE INDEX index_campaign_projects_campaignId ON campaign_projects(campaignId)")
                    db.execSQL("CREATE INDEX index_campaign_projects_projectId ON campaign_projects(projectId)")

                    db.execSQL("CREATE TABLE project_occasion_visibility (id TEXT NOT NULL PRIMARY KEY, projectId TEXT NOT NULL, occasionId TEXT NOT NULL, isAssociated INTEGER NOT NULL, isVisibleInProject INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE, FOREIGN KEY(occasionId) REFERENCES calendar_occasions(id) ON DELETE CASCADE)")
                    db.execSQL("CREATE INDEX index_project_occasion_visibility_projectId ON project_occasion_visibility(projectId)")
                    db.execSQL("CREATE INDEX index_project_occasion_visibility_occasionId ON project_occasion_visibility(occasionId)")
                    db.execSQL("CREATE UNIQUE INDEX index_project_occasion_visibility_projectId_occasionId ON project_occasion_visibility(projectId, occasionId)")

                    db.execSQL("CREATE TABLE content_items (id TEXT NOT NULL PRIMARY KEY, projectId TEXT NOT NULL, title TEXT NOT NULL, contentType TEXT NOT NULL, contentTypeId TEXT, description TEXT NOT NULL, occasionId TEXT, campaignId TEXT, currentStage TEXT NOT NULL, status TEXT NOT NULL, plannedDateEpochMillis INTEGER, plannedDateJalali TEXT, actualCompletionEpochMillis INTEGER, actualCompletionJalali TEXT, plannedProductionEpochMillis INTEGER, plannedProductionJalali TEXT, plannedDeliveryEpochMillis INTEGER, plannedDeliveryJalali TEXT, plannedPublicationEpochMillis INTEGER, plannedPublicationJalali TEXT, actualProductionEpochMillis INTEGER, actualProductionJalali TEXT, actualDeliveryEpochMillis INTEGER, actualDeliveryJalali TEXT, actualPublicationEpochMillis INTEGER, actualPublicationJalali TEXT, internalNotes TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE, FOREIGN KEY(occasionId) REFERENCES calendar_occasions(id) ON DELETE SET NULL, FOREIGN KEY(campaignId) REFERENCES campaigns(id) ON DELETE SET NULL)")
                    db.execSQL("CREATE INDEX index_content_items_projectId ON content_items(projectId)")
                    db.execSQL("CREATE INDEX index_content_items_occasionId ON content_items(occasionId)")
                    db.execSQL("CREATE INDEX index_content_items_campaignId ON content_items(campaignId)")
                    db.execSQL("CREATE INDEX index_content_items_status ON content_items(status)")
                    db.execSQL("CREATE INDEX index_content_items_plannedProductionJalali ON content_items(plannedProductionJalali)")
                    db.execSQL("CREATE INDEX index_content_items_plannedDeliveryJalali ON content_items(plannedDeliveryJalali)")
                    db.execSQL("CREATE INDEX index_content_items_plannedPublicationJalali ON content_items(plannedPublicationJalali)")

                    db.execSQL("CREATE TABLE production_stages (id TEXT NOT NULL PRIMARY KEY, contentItemId TEXT NOT NULL, stageTemplateId TEXT, stageName TEXT NOT NULL, assignedMemberId TEXT, sequenceOrder INTEGER NOT NULL, status TEXT NOT NULL, plannedStartDateEpochMillis INTEGER, plannedStartDateJalali TEXT, plannedDateEpochMillis INTEGER, plannedDateJalali TEXT, actualCompletionEpochMillis INTEGER, actualCompletionJalali TEXT, notes TEXT NOT NULL, plannedFeeIrr INTEGER, activityQuantity REAL NOT NULL, isExtraActivity INTEGER NOT NULL, preparedForApproval INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, FOREIGN KEY(contentItemId) REFERENCES content_items(id) ON DELETE CASCADE, FOREIGN KEY(assignedMemberId) REFERENCES team_members(id) ON DELETE SET NULL)")
                    db.execSQL("CREATE INDEX index_production_stages_contentItemId ON production_stages(contentItemId)")
                    db.execSQL("CREATE INDEX index_production_stages_assignedMemberId ON production_stages(assignedMemberId)")
                    db.execSQL("CREATE INDEX index_production_stages_status ON production_stages(status)")

                    db.execSQL("CREATE TABLE planned_tasks (id TEXT NOT NULL PRIMARY KEY, projectId TEXT NOT NULL, assignedMemberId TEXT NOT NULL, title TEXT NOT NULL, plannedDateEpochMillis INTEGER NOT NULL, plannedDateJalali TEXT NOT NULL, actualCompletionEpochMillis INTEGER, actualCompletionJalali TEXT, status TEXT NOT NULL, approvalStatus TEXT NOT NULL, approvedAtEpochMillis INTEGER, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE, FOREIGN KEY(assignedMemberId) REFERENCES team_members(id) ON DELETE RESTRICT)")
                    db.execSQL("CREATE INDEX index_planned_tasks_projectId ON planned_tasks(projectId)")
                    db.execSQL("CREATE INDEX index_planned_tasks_assignedMemberId ON planned_tasks(assignedMemberId)")
                    db.execSQL("CREATE INDEX index_planned_tasks_status ON planned_tasks(status)")
                    db.execSQL("CREATE INDEX index_planned_tasks_approvalStatus ON planned_tasks(approvalStatus)")

                    db.execSQL("CREATE TABLE approved_work_records (id TEXT NOT NULL PRIMARY KEY, taskId TEXT NOT NULL, projectId TEXT NOT NULL, memberId TEXT NOT NULL, workUnits REAL NOT NULL, approvedAtEpochMillis INTEGER NOT NULL, approvedAtJalali TEXT NOT NULL, notes TEXT NOT NULL, FOREIGN KEY(taskId) REFERENCES planned_tasks(id) ON DELETE CASCADE, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE, FOREIGN KEY(memberId) REFERENCES team_members(id) ON DELETE RESTRICT)")
                    db.execSQL("CREATE INDEX index_approved_work_records_taskId ON approved_work_records(taskId)")
                    db.execSQL("CREATE INDEX index_approved_work_records_projectId ON approved_work_records(projectId)")
                    db.execSQL("CREATE INDEX index_approved_work_records_memberId ON approved_work_records(memberId)")

                    db.execSQL("CREATE TABLE financial_records (id TEXT NOT NULL PRIMARY KEY, projectId TEXT, memberId TEXT, approvedWorkRecordId TEXT, recordType TEXT NOT NULL, amountIrr INTEGER NOT NULL, recordDateEpochMillis INTEGER NOT NULL, recordDateJalali TEXT NOT NULL, notes TEXT NOT NULL)")
                    db.execSQL("CREATE INDEX index_financial_records_projectId ON financial_records(projectId)")
                    db.execSQL("CREATE INDEX index_financial_records_memberId ON financial_records(memberId)")
                    db.execSQL("CREATE INDEX index_financial_records_approvedWorkRecordId ON financial_records(approvedWorkRecordId)")

                    db.execSQL("CREATE TABLE local_reminders (id TEXT NOT NULL PRIMARY KEY, projectId TEXT, memberId TEXT, taskId TEXT, title TEXT NOT NULL, triggerAtEpochMillis INTEGER NOT NULL, triggerDateJalali TEXT NOT NULL, isEnabled INTEGER NOT NULL, soundUri TEXT, notes TEXT NOT NULL)")
                    db.execSQL("CREATE INDEX index_local_reminders_projectId ON local_reminders(projectId)")
                    db.execSQL("CREATE INDEX index_local_reminders_memberId ON local_reminders(memberId)")
                    db.execSQL("CREATE INDEX index_local_reminders_taskId ON local_reminders(taskId)")

                    db.execSQL("CREATE TABLE employee_activity_history (id TEXT NOT NULL PRIMARY KEY, memberId TEXT NOT NULL, projectId TEXT, actionType TEXT NOT NULL, summary TEXT NOT NULL, occurredAtEpochMillis INTEGER NOT NULL, occurredAtJalali TEXT NOT NULL)")
                    db.execSQL("CREATE INDEX index_employee_activity_history_memberId ON employee_activity_history(memberId)")
                    db.execSQL("CREATE INDEX index_employee_activity_history_projectId ON employee_activity_history(projectId)")
                    db.execSQL("CREATE INDEX index_employee_activity_history_occurredAtEpochMillis ON employee_activity_history(occurredAtEpochMillis)")

                    // Sample Phase 02 rows
                    db.execSQL("INSERT INTO team_members VALUES ('m1', 'مینا نوری', NULL, '', '0912', '', '', 'ACTIVE', 1000, '1405/01/01', 1000)")
                    db.execSQL("INSERT INTO projects VALUES ('p1', 'پروژه آوا', 'آوا', '', 'ACTIVE', 1000, '1405/01/01', NULL, NULL, '', 1000, 1000, 4, 4, 4, 0, '')")
                    db.execSQL("INSERT INTO planned_tasks VALUES ('pt1', 'p1', 'm1', 'Old v2 Task', 1000, '1405/01/02', NULL, NULL, 'PLANNED', 'PENDING', NULL)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(helperConfig).writableDatabase.close()

        val db = Room.databaseBuilder(context, ArmanDatabase::class.java, dbName)
            .addMigrations(DatabaseMigrations.MIGRATION_1_2, DatabaseMigrations.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        assertEquals(1, db.teamMemberDao().getAllMembersOnce().size)
        assertEquals(1, db.projectDao().getAllProjectsOnce().size)
        val tasks = db.taskDao().getAllTasksOnce()
        assertEquals(1, tasks.size)
        assertEquals("Old v2 Task", tasks.first().title)
        assertTrue(db.messageTemplateDao().observeAllTemplates().first().isNotEmpty())
        assertTrue(db.checklistDao().observeTemplates().first().isNotEmpty())

        db.close()
        context.deleteDatabase(dbName)
        Unit
    }

    @Test
    fun stage_dedup_actual_completion_checklist_recurrence_and_backup_v3(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = ArmanDatabase.createInMemory(context)
        val teamRepo = TeamRepository(db.teamMemberDao(), db.projectAssignmentDao(), db.projectDao(), db.futureModuleDao())
        val projectRepo = ProjectRepository(db.projectDao(), db.projectAssignmentDao(), db.teamMemberDao(), db.futureModuleDao())
        val occasionRepo = com.example.data.repository.CalendarOccasionRepository(db.calendarOccasionDao(), db)
        val taskRepo = TaskRepository(db.taskDao(), db.contentProductionDao(), db.projectDao(), db.teamMemberDao())
        val contentRepo = ContentProductionRepository(db.contentProductionDao(), db.projectDao(), db.teamMemberDao(), occasionRepo.let { db.calendarOccasionDao() }, db.campaignDao(), db.futureModuleDao(), taskRepo)
        val checklistRepo = ChecklistRepository(db.checklistDao())
        val reminderRepo = ReminderRepository(db.reminderDao(), db.projectDao(), db.calendarOccasionDao(), db.teamMemberDao(), db.taskDao())
        val backupService = LocalBackupService(db)

        val member = teamRepo.createMember("امیرحسین رضایی", null, "", "", "", "")
        val project = projectRepo.createProject("برند کیان", "کیان", "", System.currentTimeMillis(), null, "", MonthlyContentTarget())
        val dEpoch = JalaliDateUtil.parseJalaliToEpochMillis("1405/07/10")!!
        val content = contentRepo.createContentItem(project.id, "ریلز معرفی", "Reels", null, "", null, null, dEpoch, dEpoch, dEpoch, "", AppLanguage.FA)
        val firstStage = db.contentProductionDao().getStagesForContentOnce(content.id).first()
        contentRepo.updateStage(firstStage.id, firstStage.stageName, member.id, ProductionStageStatus.PLANNED, dEpoch, dEpoch, null, null, 1.0, "")

        // Virtual stage task shows up once; converting and saving twice keeps 1 row per stageId
        val allBefore = taskRepo.observeAllTasksWithDetails().first()
        val virtual = allBefore.first { it.stage?.id == firstStage.id }
        taskRepo.changeTaskStatus(virtual, TaskStatus.COMPLETED)

        val rowsAfterComplete = db.taskDao().getAllTasksOnce().filter { it.stageId == firstStage.id }
        assertEquals(1, rowsAfterComplete.size)
        val completedTask = rowsAfterComplete.first()
        assertEquals(TaskStatus.COMPLETED, completedTask.status)
        assertEquals("1405/07/10", completedTask.plannedDateJalali)
        assertEquals("1405/07/10", completedTask.deadlineDateJalali)
        assertNotNull(completedTask.actualCompletionJalali)
        // Zero Phase 04 financial transactions created!
        assertEquals(0, db.futureModuleDao().observeFinancialRecordCount().first())

        // Recurring checklist spawns next pending occurrence without changing history
        val item = checklistRepo.saveItem(
            editingId = null, templateId = null, title = "Check schedule",
            scheduledDateEpochMillis = dEpoch, optionalTimeMinutes = 540,
            priority = TaskPriority.HIGH, recurrenceType = RecurrenceType.DAILY,
            recurrenceWeekdaysMask = 0, recurrenceIntervalDays = 1, notes = "",
            reminderEnabled = false, soundUri = null
        )
        checklistRepo.toggleComplete(item.id)
        val itemsAfter = checklistRepo.observeAllItems().first()
        assertEquals(2, itemsAfter.size)
        assertTrue(itemsAfter.any { it.id == item.id && it.isCompleted })
        assertTrue(itemsAfter.any { it.id != item.id && !it.isCompleted && it.scheduledDateJalali == "1405/07/11" })
        assertEquals(1, checklistRepo.observeHistory().first().size)

        // Personal reminder + Backup v3 export & restore
        reminderRepo.savePersonalReminder(
            editingId = null, title = "Manager Alert", description = "Call client",
            dateEpochMillis = dEpoch, timeMinutes = 600, isEnabled = true,
            repeatType = RecurrenceType.NONE, repeatWeekdaysMask = 0, repeatIntervalDays = 1,
            priority = TaskPriority.URGENT, soundUri = "content://missing/file.mp3",
            soundDisplayName = "file.mp3", projectId = project.id, occasionId = null, notes = ""
        )
        assertFalse(SoundManager.isSoundUriReadable(context, "content://missing/file.mp3"))

        val v3Json = backupService.exportToJson()
        val parsed = backupService.validateBackupJson(v3Json) as BackupValidationResult.Valid
        assertEquals(1, parsed.payload.summary.reminderCount)
        assertEquals(2, parsed.payload.summary.checklistItemCount)

        db.reminderDao().deleteAllReminders()
        backupService.restoreFromValidatedPayload(parsed.payload)
        assertEquals(1, db.reminderDao().getAllRemindersOnce().size)

        db.close()
        Unit
    }

    @Test
    fun compose_phase03_navigation_and_screens_render_cleanly() {
        composeRule.onNodeWithTag("dashboard_list").assertIsDisplayed()
        composeRule.onNodeWithTag("top_tasks_button").performClick()
        composeRule.onNodeWithTag("tasks_tab_today").assertIsDisplayed()
        composeRule.onNodeWithTag("tasks_tab_tomorrow").performClick()
        composeRule.onNodeWithTag("tasks_tab_week").performClick()
        composeRule.onNodeWithTag("tasks_tab_all").performClick()

        composeRule.onNodeWithTag("top_reminders_button").performClick()
        composeRule.onNodeWithTag("reminders_tab_upcoming").assertIsDisplayed()

        composeRule.onNodeWithTag("top_settings_button").performClick()
        composeRule.onNodeWithTag("settings_notification_settings_button").performClick()
        composeRule.onNodeWithTag("notification_settings_list").assertIsDisplayed()
    }
}
