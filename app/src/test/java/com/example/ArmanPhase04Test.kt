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
import com.example.data.model.PaymentMethod
import com.example.data.model.ProjectStatus
import com.example.data.model.TaskStatus
import com.example.data.model.WorkApprovalStatus
import com.example.data.repository.FinancialLedgerRepository
import com.example.data.repository.FinancialRateAndWorkRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.TaskRepository
import com.example.data.repository.TeamRepository
import com.example.service.backup.BackupValidationResult
import com.example.service.backup.LocalBackupService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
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
class ArmanPhase04Test {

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
    fun migration_v3_to_v4_preserves_data_and_seeds_default_categories_and_rates(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_mig_v3_v4_${System.currentTimeMillis()}.db"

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
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val rawDb = FrameworkSQLiteOpenHelperFactory().create(helperConfig).writableDatabase
        DatabaseMigrations.MIGRATION_2_3.migrate(rawDb)
        rawDb.version = 3
        rawDb.execSQL(
            "INSERT INTO team_members (id, fullName, avatarUri, email, phone, contactInfo, internalNotes, status, createdAtEpochMillis, createdAtJalali, updatedAtEpochMillis) VALUES ('m_pre', 'Pre Migration Member', NULL, '', '', '', '', 'ACTIVE', 1700000000000, '1405/01/01', 1700000000000)"
        )
        rawDb.execSQL(
            "INSERT INTO projects (id, name, clientName, description, status, startDateEpochMillis, startDateJalali, endDateEpochMillis, endDateJalali, internalNotes, createdAtEpochMillis, updatedAtEpochMillis, target_reelsTarget, target_postsTarget, target_storiesTarget, target_motionTarget, target_notes) VALUES ('p_pre', 'Pre Migration Project', 'Client', '', 'ACTIVE', 1700000000000, '1405/01/01', NULL, NULL, '', 1700000000000, 1700000000000, 0, 0, 0, 0, '')"
        )
        rawDb.close()

        val migratedDb = Room.databaseBuilder(context, ArmanDatabase::class.java, dbName)
            .addMigrations(DatabaseMigrations.MIGRATION_1_2, DatabaseMigrations.MIGRATION_2_3, DatabaseMigrations.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()

        val member = migratedDb.teamMemberDao().getMemberById("m_pre")
        val project = migratedDb.projectDao().getProjectById("p_pre")
        assertNotNull(member)
        assertNotNull(project)

        val categories = migratedDb.financialDao().getAllCategoriesOnce()
        val rates = migratedDb.financialDao().getAllRatesOnce()
        assertTrue(categories.isNotEmpty())
        assertTrue(rates.isNotEmpty())
        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun workApprovalRateLockingOverpaymentGuardReversalAndBackupRoundTripWorkEndToEnd(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ArmanDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val teamRepo = TeamRepository(db.teamMemberDao(), db.projectAssignmentDao(), db.projectDao(), db.futureModuleDao())
        val projectRepo = ProjectRepository(db.projectDao(), db.projectAssignmentDao(), db.teamMemberDao(), db.futureModuleDao())
        val taskRepo = TaskRepository(db.taskDao(), db.contentProductionDao(), db.projectDao(), db.teamMemberDao(), null)
        val workRepo = FinancialRateAndWorkRepository(db, db.financialDao(), db.projectDao(), db.teamMemberDao(), db.taskDao(), db.contentProductionDao())
        val ledgerRepo = FinancialLedgerRepository(db, db.financialDao(), db.teamMemberDao(), db.projectDao(), workRepo)
        val backupService = LocalBackupService(db)

        val now = JalaliDateUtil.parseJalaliToEpochMillis("1405/04/10")!!
        val member = teamRepo.createMember("Reza Karimi", null, "", "", "", "")
        val project = projectRepo.createProject(
            "Brand X", "Client X", "", now, null, "", com.example.data.model.MonthlyContentTarget()
        )

        // Define rate & ensure project override lookup works
        val rate = workRepo.createOrUpdateRate(
            activityName = "Reels Editing",
            categoryKey = "EDITING",
            categoryLabel = "Video Editing",
            description = "",
            defaultUnit = "video",
            unitRateIrr = 3_000_000L,
            projectId = project.id
        )

        // Complete a task -> verify NO auto-approved work record exists yet!
        val task = taskRepo.saveTask(
            editingTaskId = null,
            title = "Edit Launch Reel",
            description = "",
            projectId = project.id,
            assignedMemberId = member.id,
            contentItemId = null,
            stageId = null,
            origin = com.example.data.model.TaskOrigin.ADMIN_ASSIGNED,
            category = com.example.data.model.TaskCategory.PRODUCTION,
            plannedDateEpochMillis = now,
            plannedStartTimeMinutes = null,
            deadlineDateEpochMillis = now,
            deadlineTimeMinutes = null,
            priority = com.example.data.model.TaskPriority.HIGH,
            status = TaskStatus.COMPLETED,
            internalNotes = "",
            reminderEnabled = false,
            reminderOffsetMinutes = 60,
            soundUri = null,
            soundDisplayName = ""
        )
        assertEquals(0, db.financialDao().getAllWorkRecordsOnce().size)

        // Explicit admin draft creation & approval locks snapshot
        val draft = workRepo.createDraftFromTask(task.id, submitForApproval = true)
        assertEquals(WorkApprovalStatus.PENDING_APPROVAL, draft.approvalStatus)
        assertEquals(3_000_000L, draft.totalAmountIrr)

        workRepo.approveWorkRecord(draft.id, "Looks great")

        // Updating rate afterwards MUST NOT alter approved snapshot!
        workRepo.createOrUpdateRate(
            existingRateId = rate.id,
            activityName = "Reels Editing",
            categoryKey = "EDITING",
            categoryLabel = "Video Editing",
            description = "",
            defaultUnit = "video",
            unitRateIrr = 5_000_000L,
            projectId = project.id,
            changeNote = "Raised rate"
        )
        val approvedRecord = db.financialDao().getWorkRecordById(draft.id)!!
        assertEquals(3_000_000L, approvedRecord.totalAmountIrr)

        // Overpayment requires confirmation
        val overpayError = runCatching {
            ledgerRepo.recordPayment(
                memberId = member.id,
                projectId = project.id,
                amountIrr = 4_000_000L,
                method = PaymentMethod.BANK_TRANSFER,
                recordDateEpochMillis = now,
                description = "Too much",
                referenceNumber = "",
                notes = "",
                allocations = emptyList(),
                allowOverpayment = false
            )
        }.exceptionOrNull()
        assertTrue(overpayError?.message?.startsWith("OVERPAYMENT_CONFIRMATION_REQUIRED") == true)

        // Partial payment -> reversal restores balance
        val pay = ledgerRepo.recordPayment(
            memberId = member.id,
            projectId = project.id,
            amountIrr = 1_200_000L,
            method = PaymentMethod.CARD_TO_CARD,
            recordDateEpochMillis = now,
            description = "Part 1",
            referenceNumber = "1234",
            notes = "",
            allocations = listOf(draft.id to 1_200_000L)
        )
        var summary = ledgerRepo.observeEmployeePayroll(member.id).first()!!
        assertEquals(1_800_000L, summary.outstandingBalanceIrr)

        ledgerRepo.reversePayment(pay.id, "Wrong transfer")
        summary = ledgerRepo.observeEmployeePayroll(member.id).first()!!
        assertEquals(3_000_000L, summary.outstandingBalanceIrr)

        // Full v4 Backup & Restore round-trip
        val json = backupService.exportToJson()
        val parsed = backupService.validateBackupJson(json)
        assertTrue(parsed is BackupValidationResult.Valid)
        backupService.restoreFromValidatedPayload((parsed as BackupValidationResult.Valid).payload)
        assertEquals(1, db.financialDao().getAllWorkRecordsOnce().size)
        assertEquals(2, db.financialDao().getAllFinancialRecordsOnce().size) // original + reversal
        db.close()
    }

    @Test
    fun composeNavigationOpensFinancialsHubAndTabs(): Unit {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_financial_summary_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("financials_hub_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("financial_tab_WORK_APPROVALS").performClick()
        composeRule.onNodeWithTag("financial_work_list").assertIsDisplayed()
        composeRule.onNodeWithTag("financial_tab_RATES").performClick()
        composeRule.onNodeWithTag("financial_rates_list").assertIsDisplayed()
        composeRule.onNodeWithTag("financial_tab_REPORTS").performClick()
        composeRule.onNodeWithTag("financial_reports_list").assertIsDisplayed()
    }
}
