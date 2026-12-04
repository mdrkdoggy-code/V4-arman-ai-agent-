package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.util.JalaliDate
import com.example.core.util.JalaliDateUtil
import com.example.data.local.ArmanDatabase
import com.example.data.local.DatabaseMigrations
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AssignmentStatus
import com.example.data.model.CalendarEventKind
import com.example.data.model.CampaignStatus
import com.example.data.model.ContentStatus
import com.example.data.model.DataSourceType
import com.example.data.model.MonthlyContentTarget
import com.example.data.model.OccasionCategory
import com.example.data.model.OccasionImportance
import com.example.data.model.ProductionStageStatus
import com.example.data.repository.CalendarOccasionRepository
import com.example.data.repository.CampaignRepository
import com.example.data.repository.ContentProductionRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TeamRepository
import com.example.service.backup.BackupValidationResult
import com.example.service.backup.LocalBackupService
import com.example.service.calendar.CalendarSyncResult
import com.example.service.calendar.ConfigurableFeedOccasionProvider
import com.example.service.calendar.OccasionDataProvider
import com.example.service.calendar.OccasionSyncCoordinator
import com.example.service.calendar.ProviderFetchOutcome
import com.example.ui.viewmodel.CalendarSystemViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArmanPhase02Test {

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
    fun `non destructive room migration v1 to v2 preserves all Phase 01 data and seeds defaults`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_mig_v1_v2_${System.currentTimeMillis()}.db"

        // Create genuine Phase 01 v1 SQLite schema manually and populate sample v1 data
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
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

                    db.execSQL("CREATE TABLE calendar_occasions (id TEXT NOT NULL PRIMARY KEY, externalKey TEXT, titleFa TEXT NOT NULL, titleEn TEXT NOT NULL, category TEXT NOT NULL, isHoliday INTEGER NOT NULL, isLunar INTEGER NOT NULL, jalaliYear INTEGER NOT NULL, jalaliMonth INTEGER NOT NULL, jalaliDay INTEGER NOT NULL, gregorianDateIso TEXT NOT NULL, sourceType TEXT NOT NULL, syncYear INTEGER, lastSyncedAtEpochMillis INTEGER, notes TEXT NOT NULL)")
                    db.execSQL("CREATE UNIQUE INDEX index_calendar_occasions_externalKey ON calendar_occasions(externalKey)")
                    db.execSQL("CREATE INDEX index_calendar_occasions_jalaliYear_jalaliMonth_jalaliDay ON calendar_occasions(jalaliYear, jalaliMonth, jalaliDay)")
                    db.execSQL("CREATE INDEX index_calendar_occasions_category ON calendar_occasions(category)")
                    db.execSQL("CREATE INDEX index_calendar_occasions_sourceType ON calendar_occasions(sourceType)")

                    db.execSQL("CREATE TABLE content_items (id TEXT NOT NULL PRIMARY KEY, projectId TEXT NOT NULL, title TEXT NOT NULL, contentType TEXT NOT NULL, currentStage TEXT NOT NULL, status TEXT NOT NULL, plannedDateEpochMillis INTEGER, plannedDateJalali TEXT, actualCompletionEpochMillis INTEGER, actualCompletionJalali TEXT, createdAtEpochMillis INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE production_stages (id TEXT NOT NULL PRIMARY KEY, contentItemId TEXT NOT NULL, stageName TEXT NOT NULL, assignedMemberId TEXT NOT NULL, sequenceOrder INTEGER NOT NULL, status TEXT NOT NULL, plannedDateEpochMillis INTEGER, plannedDateJalali TEXT, actualCompletionEpochMillis INTEGER, actualCompletionJalali TEXT)")

                    db.execSQL("CREATE TABLE planned_tasks (id TEXT NOT NULL PRIMARY KEY, projectId TEXT NOT NULL, assignedMemberId TEXT NOT NULL, title TEXT NOT NULL, plannedDateEpochMillis INTEGER NOT NULL, plannedDateJalali TEXT NOT NULL, actualCompletionEpochMillis INTEGER, actualCompletionJalali TEXT, status TEXT NOT NULL, approvalStatus TEXT NOT NULL, approvedAtEpochMillis INTEGER, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE, FOREIGN KEY(assignedMemberId) REFERENCES team_members(id) ON DELETE RESTRICT)")
                    db.execSQL("CREATE INDEX index_planned_tasks_projectId ON planned_tasks(projectId)")
                    db.execSQL("CREATE INDEX index_planned_tasks_assignedMemberId ON planned_tasks(assignedMemberId)")
                    db.execSQL("CREATE INDEX index_planned_tasks_status ON planned_tasks(status)")
                    db.execSQL("CREATE INDEX index_planned_tasks_approvalStatus ON planned_tasks(approvalStatus)")

                    db.execSQL("CREATE TABLE approved_work_records (id TEXT NOT NULL PRIMARY KEY, taskId TEXT NOT NULL, projectId TEXT NOT NULL, memberId TEXT NOT NULL, workUnits REAL NOT NULL, approvedAtEpochMillis INTEGER NOT NULL, approvedAtJalali TEXT NOT NULL, notes TEXT NOT NULL, FOREIGN KEY(taskId) REFERENCES planned_tasks(id) ON DELETE CASCADE, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE, FOREIGN KEY(memberId) REFERENCES team_members(id) ON DELETE RESTRICT)")
                    db.execSQL("CREATE INDEX index_approved_work_records_taskId ON approved_work_records(taskId)")
                    db.execSQL("CREATE INDEX index_approved_work_records_projectId ON approved_work_records(projectId)")
                    db.execSQL("CREATE INDEX index_approved_work_records_memberId ON approved_work_records(memberId)")

                    db.execSQL("CREATE TABLE financial_records (id TEXT NOT NULL PRIMARY KEY, projectId TEXT, memberId TEXT, approvedWorkRecordId TEXT, recordType TEXT NOT NULL, amountIrr INTEGER NOT NULL, recordDateEpochMillis INTEGER NOT NULL, recordDateJalali TEXT NOT NULL, notes TEXT NOT NULL, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE SET NULL, FOREIGN KEY(memberId) REFERENCES team_members(id) ON DELETE SET NULL, FOREIGN KEY(approvedWorkRecordId) REFERENCES approved_work_records(id) ON DELETE SET NULL)")
                    db.execSQL("CREATE INDEX index_financial_records_projectId ON financial_records(projectId)")
                    db.execSQL("CREATE INDEX index_financial_records_memberId ON financial_records(memberId)")
                    db.execSQL("CREATE INDEX index_financial_records_approvedWorkRecordId ON financial_records(approvedWorkRecordId)")

                    db.execSQL("CREATE TABLE local_reminders (id TEXT NOT NULL PRIMARY KEY, projectId TEXT, memberId TEXT, taskId TEXT, occasionId TEXT, title TEXT NOT NULL, triggerAtEpochMillis INTEGER NOT NULL, triggerDateJalali TEXT NOT NULL, isCompleted INTEGER NOT NULL, createdAtEpochMillis INTEGER NOT NULL, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE, FOREIGN KEY(memberId) REFERENCES team_members(id) ON DELETE CASCADE, FOREIGN KEY(taskId) REFERENCES planned_tasks(id) ON DELETE CASCADE, FOREIGN KEY(occasionId) REFERENCES calendar_occasions(id) ON DELETE SET NULL)")
                    db.execSQL("CREATE INDEX index_local_reminders_projectId ON local_reminders(projectId)")
                    db.execSQL("CREATE INDEX index_local_reminders_memberId ON local_reminders(memberId)")
                    db.execSQL("CREATE INDEX index_local_reminders_taskId ON local_reminders(taskId)")
                    db.execSQL("CREATE INDEX index_local_reminders_occasionId ON local_reminders(occasionId)")

                    db.execSQL("CREATE TABLE employee_activity_history (id TEXT NOT NULL PRIMARY KEY, memberId TEXT NOT NULL, projectId TEXT, actionType TEXT NOT NULL, summary TEXT NOT NULL, occurredAtEpochMillis INTEGER NOT NULL, occurredAtJalali TEXT NOT NULL, FOREIGN KEY(memberId) REFERENCES team_members(id) ON DELETE CASCADE, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE SET NULL)")
                    db.execSQL("CREATE INDEX index_employee_activity_history_memberId ON employee_activity_history(memberId)")
                    db.execSQL("CREATE INDEX index_employee_activity_history_projectId ON employee_activity_history(projectId)")
                    db.execSQL("CREATE INDEX index_employee_activity_history_occurredAtEpochMillis ON employee_activity_history(occurredAtEpochMillis)")

                    db.execSQL("INSERT INTO team_members VALUES ('m1', 'امیر رضایی', NULL, '', '0912', '', 'Note', 'ACTIVE', 1000, '1404/01/01', 1000)")
                    db.execSQL("INSERT INTO projects VALUES ('p1', 'پروژه قدیمی', 'برند قدیم', 'Desc', 'ACTIVE', 1000, '1404/01/01', NULL, NULL, '', 1000, 1000, 4, 4, 8, 1, '')")
                    db.execSQL("INSERT INTO project_member_assignments VALUES ('a1', 'p1', 'm1', 'Editor', 'Edit reels', 1000, '1404/01/01', 'ACTIVE', '', 1000)")
                    db.execSQL("INSERT INTO calendar_occasions VALUES ('o1', NULL, 'نوروز', 'Nowruz', 'IRANIAN_OFFICIAL', 1, 0, 1405, 1, 1, '2026-03-21', 'LOCAL_ADMIN', NULL, NULL, '')")
                    db.execSQL("INSERT INTO content_items VALUES ('c1', 'p1', 'ریلز نوروزی', 'Reels', 'Editing', 'PLANNED', 1000, '1405/01/05', NULL, NULL, 1000)")
                    db.execSQL("INSERT INTO production_stages VALUES ('s1', 'c1', 'Editing', 'm1', 1, 'TODO', 1000, '1405/01/05', NULL, NULL)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        v1Helper.writableDatabase.close()
        v1Helper.close()

        // Open v2 Room database with MIGRATION_1_2
        val v2Db = Room.databaseBuilder(context, ArmanDatabase::class.java, dbName)
            .addMigrations(DatabaseMigrations.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        assertEquals(1, v2Db.teamMemberDao().getAllMembersOnce().size)
        assertEquals(1, v2Db.projectDao().getAllProjectsOnce().size)
        assertEquals(1, v2Db.projectAssignmentDao().getAllAssignmentsOnce().size)
        assertEquals(1, v2Db.calendarOccasionDao().getAllOccasionsOnce().size)
        val migratedContent = v2Db.contentProductionDao().getContentById("c1")
        assertNotNull(migratedContent)
        assertEquals("ریلز نوروزی", migratedContent!!.title)
        assertEquals("1405/01/05", migratedContent.plannedProductionJalali)

        val migratedStage = v2Db.contentProductionDao().getStageById("s1")
        assertNotNull(migratedStage)
        assertEquals(ProductionStageStatus.NOT_STARTED, migratedStage!!.status)

        // Seeded defaults
        assertEquals(6, v2Db.contentProductionDao().getAllContentTypesOnce().size)
        assertEquals(5, v2Db.contentProductionDao().getStageTemplatesOnce().size)

        v2Db.close()
        File(context.getDatabasePath(dbName).absolutePath).delete()
        Unit
    }

    @Test
    fun `content production stages preserve planned dates snapshot fees and manual overall status`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = ArmanDatabase.createInMemory(context)
        val teamRepo = TeamRepository(db.teamMemberDao(), db.projectAssignmentDao(), db.projectDao(), db.futureModuleDao())
        val projectRepo = ProjectRepository(db.projectDao(), db.projectAssignmentDao(), db.teamMemberDao(), db.futureModuleDao())
        val contentRepo = ContentProductionRepository(
            db.contentProductionDao(),
            db.projectDao(),
            db.teamMemberDao(),
            db.calendarOccasionDao(),
            db.campaignDao(),
            db.futureModuleDao()
        )

        val editor = teamRepo.createMember("تدوین‌گر اول", null, "", "", "", "")
        val designer = teamRepo.createMember("طراح اول", null, "", "", "", "")
        val project = projectRepo.createProject("پروژه تست محتوا", "برند ایکس", "", System.currentTimeMillis(), null, "", MonthlyContentTarget())

        val customType = contentRepo.addCustomContentType("پادکست تصویری", "Video Podcast")

        // Set default template fee BEFORE creating content
        val templates = contentRepo.observeStageTemplates().first()
        val editingTemplate = templates.first { it.nameEn.contains("Editing") }
        contentRepo.updateStageTemplate(editingTemplate.id, editingTemplate.nameFa, editingTemplate.nameEn, true, 5_000_000L)

        val plannedProd = JalaliDateUtil.parseJalaliToEpochMillis("1405/02/10")!!
        val plannedDeliv = JalaliDateUtil.parseJalaliToEpochMillis("1405/02/12")!!
        val plannedPub = JalaliDateUtil.parseJalaliToEpochMillis("1405/02/15")!!

        val content = contentRepo.createContentItem(
            projectId = project.id,
            title = "قسمت اول پادکست",
            contentType = customType.nameEn,
            contentTypeId = customType.id,
            description = "ضبط استودیو",
            occasionId = null,
            campaignId = null,
            plannedProductionEpochMillis = plannedProd,
            plannedDeliveryEpochMillis = plannedDeliv,
            plannedPublicationEpochMillis = plannedPub,
            internalNotes = "",
            language = AppLanguage.EN
        )

        val stages = db.contentProductionDao().getStagesForContentOnce(content.id)
        assertEquals(5, stages.size)

        val editingStage = stages.first { it.stageTemplateId == editingTemplate.id }
        assertEquals(5_000_000L, editingStage.plannedFeeIrr)

        // Update template fee AFTER creation -> snapshot fee on existing stage MUST remain unchanged
        contentRepo.updateStageTemplate(editingTemplate.id, editingTemplate.nameFa, editingTemplate.nameEn, true, 9_000_000L)
        assertEquals(5_000_000L, db.contentProductionDao().getStageById(editingStage.id)?.plannedFeeIrr)

        // Assign different members to stages and mark stage COMPLETED
        val actualComp = JalaliDateUtil.parseJalaliToEpochMillis("1405/02/13")!!
        contentRepo.updateStage(
            stageId = editingStage.id,
            stageName = editingStage.stageName,
            assignedMemberId = editor.id,
            status = ProductionStageStatus.COMPLETED,
            plannedStartEpochMillis = plannedProd,
            plannedDeadlineEpochMillis = plannedDeliv,
            actualCompletionEpochMillis = actualComp,
            plannedFeeIrr = 5_000_000L,
            activityQuantity = 1.0,
            notes = "Done cleanly"
        )
        val coverStage = stages.last()
        contentRepo.updateStage(
            stageId = coverStage.id,
            stageName = coverStage.stageName,
            assignedMemberId = designer.id,
            status = ProductionStageStatus.IN_PROGRESS,
            plannedStartEpochMillis = plannedProd,
            plannedDeadlineEpochMillis = plannedDeliv,
            actualCompletionEpochMillis = null,
            plannedFeeIrr = null,
            activityQuantity = 1.0,
            notes = ""
        )

        // Overall status stays PLANNED (never auto-completed by stage completion)
        val reloadedContent = db.contentProductionDao().getContentById(content.id)!!
        assertEquals(ContentStatus.PLANNED, reloadedContent.status)

        // Verify planned dates are NEVER overwritten by actual dates
        contentRepo.updateContentItem(
            contentId = content.id,
            projectId = project.id,
            title = reloadedContent.title,
            contentType = reloadedContent.contentType,
            contentTypeId = reloadedContent.contentTypeId,
            description = reloadedContent.description,
            occasionId = null,
            campaignId = null,
            status = ContentStatus.PUBLISHED,
            plannedProductionEpochMillis = plannedProd,
            plannedDeliveryEpochMillis = plannedDeliv,
            plannedPublicationEpochMillis = plannedPub,
            actualProductionEpochMillis = JalaliDateUtil.parseJalaliToEpochMillis("1405/02/11"),
            actualDeliveryEpochMillis = JalaliDateUtil.parseJalaliToEpochMillis("1405/02/14"),
            actualPublicationEpochMillis = JalaliDateUtil.parseJalaliToEpochMillis("1405/02/18"),
            internalNotes = "Published"
        )
        val finalContent = db.contentProductionDao().getContentById(content.id)!!
        assertEquals("1405/02/10", finalContent.plannedProductionJalali)
        assertEquals("1405/02/12", finalContent.plannedDeliveryJalali)
        assertEquals("1405/02/15", finalContent.plannedPublicationJalali)
        assertEquals("1405/02/11", finalContent.actualProductionJalali)
        assertEquals("1405/02/14", finalContent.actualDeliveryJalali)
        assertEquals("1405/02/18", finalContent.actualPublicationJalali)

        // Extra activity stage preserves preparedForApproval without creating financial records
        val extra = contentRepo.addStageToContent(
            contentId = content.id,
            stageName = "اصلاح رنگ ویژه",
            assignedMemberId = editor.id,
            plannedStartEpochMillis = plannedProd,
            plannedDeadlineEpochMillis = plannedDeliv,
            plannedFeeIrr = 1_500_000L,
            activityQuantity = 2.0,
            notes = "",
            isExtraActivity = true
        )
        assertTrue(extra.isExtraActivity)
        assertEquals(0, db.futureModuleDao().observeFinancialRecordCount().first())

        db.close()
        Unit
    }

    @Test
    fun `jalali calendar leap years week grid and three calendar views avoid duplicates`(): Unit = runBlocking {
        // 1403 is a Jalali leap year (30 Esfand); 1404 is non-leap (29 Esfand)
        assertTrue(JalaliDateUtil.isJalaliLeapYear(1403))
        assertFalse(JalaliDateUtil.isJalaliLeapYear(1404))
        assertEquals(30, JalaliDateUtil.daysInJalaliMonth(1403, 12))
        assertEquals(29, JalaliDateUtil.daysInJalaliMonth(1404, 12))

        val week = JalaliDateUtil.weekDaysAround(1405, 1, 1)
        assertEquals(7, week.size)
        assertEquals(0, JalaliDateUtil.dayOfWeekSaturdayFirst(week.first().year, week.first().month, week.first().day))
        assertEquals(6, JalaliDateUtil.dayOfWeekSaturdayFirst(week.last().year, week.last().month, week.last().day))
        assertEquals(0, JalaliDateUtil.monthGridCells(1405, 1).size % 7)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = ArmanDatabase.createInMemory(context)
        val teamRepo = TeamRepository(db.teamMemberDao(), db.projectAssignmentDao(), db.projectDao(), db.futureModuleDao())
        val projectRepo = ProjectRepository(db.projectDao(), db.projectAssignmentDao(), db.teamMemberDao(), db.futureModuleDao())
        val occasionRepo = CalendarOccasionRepository(db.calendarOccasionDao(), db)
        val contentRepo = ContentProductionRepository(db.contentProductionDao(), db.projectDao(), db.teamMemberDao(), db.calendarOccasionDao(), db.campaignDao(), db.futureModuleDao())
        val campaignRepo = CampaignRepository(db, db.campaignDao(), db.calendarOccasionDao(), db.projectDao(), contentRepo)
        val settingsRepo = SettingsRepository(context)
        val syncCoordinator = OccasionSyncCoordinator(context, occasionRepo, settingsRepo, emptyList(), networkChecker = { false })

        val member = teamRepo.createMember("رضا علوی", null, "", "", "", "")
        val p1 = projectRepo.createProject("پروژه ۱", "برند ۱", "", System.currentTimeMillis(), null, "", MonthlyContentTarget())
        val p2 = projectRepo.createProject("پروژه ۲", "برند ۲", "", System.currentTimeMillis(), null, "", MonthlyContentTarget())
        projectRepo.assignOrUpdateMember(p1.id, member.id, "Editor", "", AssignmentStatus.ACTIVE)
        projectRepo.assignOrUpdateMember(p2.id, member.id, "Videographer", "", AssignmentStatus.ACTIVE)

        val d1 = JalaliDateUtil.parseJalaliToEpochMillis("1405/03/10")!!
        val c1 = contentRepo.createContentItem(p1.id, "ریلز ۱", "Reels", null, "", null, null, d1, d1, d1, "", AppLanguage.FA)
        val c2 = contentRepo.createContentItem(p2.id, "ویدیو ۲", "Video", null, "", null, null, d1, d1, d1, "", AppLanguage.FA)

        val s1 = db.contentProductionDao().getStagesForContentOnce(c1.id).first()
        val s2 = db.contentProductionDao().getStagesForContentOnce(c2.id).first()
        contentRepo.updateStage(s1.id, s1.stageName, member.id, ProductionStageStatus.IN_PROGRESS, d1, d1, null, null, 1.0, "")
        contentRepo.updateStage(s2.id, s2.stageName, member.id, ProductionStageStatus.PLANNED, d1, d1, null, null, 1.0, "")

        val occ = occasionRepo.addCustomOccasion("روز بازاریابی", "Marketing Day", 1405, 3, 10, category = OccasionCategory.COMMERCIAL_MARKETING, isHoliday = false, isLunar = false, notes = "")
        campaignRepo.setProjectOccasionSettings(p1.id, occ.id, isAssociated = true, isVisibleInProject = false)
        campaignRepo.setProjectOccasionSettings(p2.id, occ.id, isAssociated = true, isVisibleInProject = true)

        val camp = campaignRepo.createOrUpdateCampaign(null, occ.id, "کمپین خرداد", "توضیح", d1, CampaignStatus.ACTIVE, listOf(p1.id, p2.id), "")

        val vm = CalendarSystemViewModel(contentRepo, projectRepo, teamRepo, occasionRepo, campaignRepo, syncCoordinator, settingsRepo)
        vm.openEmployeeCalendar(member.id)
        val empState = vm.uiState.first { it.employeeEvents.size == 2 }
        assertEquals(2, empState.employeeEvents.map { it.stageId }.distinct().size)

        // Project 1 hides occ while Project 2 shows occ
        vm.openProjectCalendar(p1.id)
        val p1State = vm.uiState.first { it.activeProjectId == p1.id && it.projectEvents.isNotEmpty() }
        assertTrue(p1State.projectEvents.none { it.kind == CalendarEventKind.OCCASION && it.occasionId == occ.id })

        vm.openProjectCalendar(p2.id)
        val p2State = vm.uiState.first {
            it.activeProjectId == p2.id &&
                it.projectEvents.any { ev -> ev.kind == CalendarEventKind.OCCASION && ev.occasionId == occ.id }
        }
        assertTrue(p2State.projectEvents.any { it.kind == CalendarEventKind.OCCASION && it.occasionId == occ.id })

        // Deleting campaign does NOT alter underlying occasion
        campaignRepo.deleteCampaign(camp.id)
        assertNotNull(db.calendarOccasionDao().getOccasionById(occ.id))

        db.close()
        Unit
    }

    @Test
    fun `offline sync failure preserves existing occasions and protects local admin records`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = ArmanDatabase.createInMemory(context)
        val occasionRepo = CalendarOccasionRepository(db.calendarOccasionDao(), db)

        val localAdmin = occasionRepo.addCustomOccasion(
            titleFa = "افتتاح شعبه",
            titleEn = "Branch Opening",
            jalaliYear = 1405,
            jalaliMonth = 4,
            jalaliDay = 1,
            isHoliday = false,
            isLunar = false,
            notes = ""
        )

        val parsedFromJson = ConfigurableFeedOccasionProvider.parseOccasionFeedJson(
            rawJson = """[{"externalKey":"feed_1","titleFa":"عید غدیر","titleEn":"Ghadir","jalaliYear":1405,"jalaliMonth":3,"jalaliDay":14,"isHoliday":true,"isLunar":true}]""",
            targetJalaliYear = 1405,
            sourceName = "TestFeed",
            defaultCategory = OccasionCategory.IRANIAN_RELIGIOUS
        )
        occasionRepo.mergeSyncedOccasions(parsedFromJson)
        assertEquals(2, db.calendarOccasionDao().getAllOccasionsOnce().size)

        // Attempt sync while offline -> OfflineOrUnavailable, all existing records preserved
        val offlineSync = OccasionSyncCoordinator(
            context = context,
            occasionRepository = occasionRepo,
            settingsRepository = null,
            providers = listOf(
                object : OccasionDataProvider {
                    override val providerId = "fail_if_called"
                    override val displayNameFa = "تست"
                    override val displayNameEn = "Test"
                    override val supportedCategories = setOf(OccasionCategory.INTERNATIONAL)
                    override suspend fun fetchOccasions(jalaliYear: Int) = ProviderFetchOutcome.NetworkOrParseError(providerId, "offline")
                }
            ),
            networkChecker = { false }
        )
        val offlineRes = offlineSync.syncOccasionsForYear(1405)
        assertTrue(offlineRes is CalendarSyncResult.OfflineOrUnavailable)
        assertEquals(2, db.calendarOccasionDao().getAllOccasionsOnce().size)
        assertNotNull(db.calendarOccasionDao().getOccasionById(localAdmin.id))

        db.close()
        Unit
    }

    @Test
    fun `backup v2 restores phase02 entities and supports legacy phase01 v1 backups`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = ArmanDatabase.createInMemory(context)
        val teamRepo = TeamRepository(db.teamMemberDao(), db.projectAssignmentDao(), db.projectDao(), db.futureModuleDao())
        val projectRepo = ProjectRepository(db.projectDao(), db.projectAssignmentDao(), db.teamMemberDao(), db.futureModuleDao())
        val occasionRepo = CalendarOccasionRepository(db.calendarOccasionDao(), db)
        val contentRepo = ContentProductionRepository(db.contentProductionDao(), db.projectDao(), db.teamMemberDao(), db.calendarOccasionDao(), db.campaignDao(), db.futureModuleDao())
        val campaignRepo = CampaignRepository(db, db.campaignDao(), db.calendarOccasionDao(), db.projectDao(), contentRepo)
        val backupService = LocalBackupService(db)

        val member = teamRepo.createMember("سحر تدوین", null, "", "", "", "")
        val project = projectRepo.createProject("پروژه بکاپ ۲", "برند بکاپ", "", System.currentTimeMillis(), null, "", MonthlyContentTarget())
        val occ = occasionRepo.addCustomOccasion("بلک فرایدی", "Black Friday", 1405, 9, 5, category = OccasionCategory.COMMERCIAL_MARKETING, isHoliday = false, isLunar = false, notes = "")
        val targetMillis = JalaliDateUtil.parseJalaliToEpochMillis("1405/09/05")!!
        val camp = campaignRepo.createOrUpdateCampaign(null, occ.id, "کمپین جمعه سیاه", "", targetMillis, CampaignStatus.ACTIVE, listOf(project.id), "")
        campaignRepo.setProjectOccasionSettings(project.id, occ.id, isAssociated = true, isVisibleInProject = true)
        val content = contentRepo.createContentItem(project.id, "تیزر بلک فرایدی", "Reels", null, "", occ.id, camp.id, targetMillis, targetMillis, targetMillis, "", AppLanguage.FA)
        val stages = db.contentProductionDao().getStagesForContentOnce(content.id)
        contentRepo.updateStage(stages.first().id, stages.first().stageName, member.id, ProductionStageStatus.APPROVED, targetMillis, targetMillis, null, 2_000_000L, 1.0, "")

        val v2Json = backupService.exportToJson()
        val v2Valid = backupService.validateBackupJson(v2Json) as BackupValidationResult.Valid
        assertEquals(1, v2Valid.payload.summary.contentItemCount)
        assertEquals(1, v2Valid.payload.summary.campaignCount)
        assertEquals(5, v2Valid.payload.summary.productionStageCount)

        // Wipe and restore v2
        db.campaignDao().deleteAllCampaigns()
        db.contentProductionDao().deleteContentItem(content.id)
        db.projectDao().deleteAll()
        db.teamMemberDao().deleteAll()
        backupService.restoreFromValidatedPayload(v2Valid.payload)

        assertEquals(1, db.contentProductionDao().getAllContentItemsOnce().size)
        assertEquals(5, db.contentProductionDao().getAllStagesOnce().size)
        assertEquals(1, db.campaignDao().getAllCampaignsOnce().size)
        assertEquals(1, db.campaignDao().getAllProjectOccasionLinksOnce().size)

        // Build a valid Phase 01 (schemaVersion = 1) JSON and verify backward compatibility
        val dataV1 = JSONObject().apply {
            put("team_members", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "v1_m1")
                    put("fullName", "عضو فاز یک")
                    put("avatarUri", JSONObject.NULL)
                    put("email", "")
                    put("phone", "0912")
                    put("contactInfo", "")
                    put("status", "ACTIVE")
                    put("createdAtEpochMillis", 1000L)
                    put("createdAtJalali", "1404/01/01")
                    put("updatedAtEpochMillis", 1000L)
                    put("internalNotes", "")
                })
            })
            put("projects", JSONArray())
            put("project_member_assignments", JSONArray())
            put("calendar_occasions", JSONArray())
            put("employee_activity_history", JSONArray())
            put("planned_tasks", JSONArray())
            put("approved_work_records", JSONArray())
            put("financial_records", JSONArray())
            put("local_reminders", JSONArray())
        }
        val sha256 = MessageDigest.getInstance("SHA-256")
            .digest(dataV1.toString().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val v1Root = JSONObject().apply {
            put("appSignature", LocalBackupService.APP_SIGNATURE)
            put("schemaVersion", 1)
            put("exportedAtEpochMillis", 1000L)
            put("exportedAtJalali", "1404/01/01")
            put("checksumSha256", sha256)
            put("data", dataV1)
        }.toString()

        val v1Result = backupService.validateBackupJson(v1Root)
        assertTrue(v1Result is BackupValidationResult.Valid)
        backupService.restoreFromValidatedPayload((v1Result as BackupValidationResult.Valid).payload)
        assertEquals("عضو فاز یک", db.teamMemberDao().getAllMembersOnce().first().fullName)
        assertEquals(6, db.contentProductionDao().getAllContentTypesOnce().size)
        assertEquals(5, db.contentProductionDao().getStageTemplatesOnce().size)

        db.close()
        Unit
    }
}
