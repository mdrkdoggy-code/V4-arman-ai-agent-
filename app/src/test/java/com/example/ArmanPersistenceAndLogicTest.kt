package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.util.JalaliDateUtil
import com.example.data.local.ArmanDatabase
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.model.AssignmentStatus
import com.example.data.model.DataSourceType
import com.example.data.model.MemberStatus
import com.example.data.model.MonthlyContentTarget
import com.example.data.model.OccasionCategory
import com.example.data.model.ProjectStatus
import com.example.data.repository.CalendarOccasionRepository
import com.example.data.repository.DashboardRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.TeamRepository
import com.example.service.backup.BackupErrorCode
import com.example.service.backup.BackupValidationResult
import com.example.service.backup.LocalBackupService
import com.example.service.calendar.CalendarSyncResult
import com.example.service.calendar.OccasionDataProvider
import com.example.service.calendar.OccasionSyncCoordinator
import com.example.service.calendar.ProviderFetchOutcome
import com.example.ui.viewmodel.MembersViewModel
import com.example.ui.viewmodel.ProjectsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArmanPersistenceAndLogicTest {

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
    fun `full team project role lifecycle persists across database close and reopen`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_persistence_${System.currentTimeMillis()}.db"

        val db1 = Room.databaseBuilder(context, ArmanDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()

        val teamRepo1 = TeamRepository(
            db1.teamMemberDao(),
            db1.projectAssignmentDao(),
            db1.projectDao(),
            db1.futureModuleDao()
        )
        val projectRepo1 = ProjectRepository(
            db1.projectDao(),
            db1.projectAssignmentDao(),
            db1.teamMemberDao(),
            db1.futureModuleDao()
        )

        val employeeA = teamRepo1.createMember(
            fullName = "آرمان محمدی",
            avatarUri = null,
            email = "arman@agency.ir",
            phone = "09121112233",
            contactInfo = "@arman_edit",
            internalNotes = "تدوین‌گر ارشد"
        )
        val employeeB = teamRepo1.createMember(
            fullName = "سارا کریمی",
            avatarUri = null,
            email = "sara@agency.ir",
            phone = "09124445566",
            contactInfo = "@sara_design",
            internalNotes = "طراح ارشد"
        )

        teamRepo1.updateMember(
            memberId = employeeA.id,
            fullName = "آرمان محمدی‌پور",
            avatarUri = null,
            email = "arman.pour@agency.ir",
            phone = "09121112233",
            contactInfo = "@arman_edit",
            internalNotes = "تدوین‌گر ارشد و کارگردان"
        )

        teamRepo1.setMemberStatus(employeeB.id, MemberStatus.INACTIVE)
        assertEquals(MemberStatus.INACTIVE, db1.teamMemberDao().getMemberById(employeeB.id)?.status)
        teamRepo1.setMemberStatus(employeeB.id, MemberStatus.ACTIVE)
        assertEquals(MemberStatus.ACTIVE, db1.teamMemberDao().getMemberById(employeeB.id)?.status)

        val now = System.currentTimeMillis()
        val alpha = projectRepo1.createProject(
            name = "کمپین پاییزه آلفا",
            clientName = "برند آلفا",
            description = "تولید ریلز و محتوای اینستاگرام",
            startDateEpochMillis = now,
            endDateEpochMillis = null,
            internalNotes = "اولویت بالا",
            monthlyTargets = MonthlyContentTarget(reelsTarget = 12, postsTarget = 8, storiesTarget = 30, motionTarget = 2)
        )
        val beta = projectRepo1.createProject(
            name = "بازطراحی برند بتا",
            clientName = "گروه بتا",
            description = "مدیریت پیج",
            startDateEpochMillis = now,
            endDateEpochMillis = null,
            internalNotes = "",
            monthlyTargets = MonthlyContentTarget(reelsTarget = 4, postsTarget = 12)
        )
        val gamma = projectRepo1.createProject(
            name = "موشن گاما",
            clientName = "استارتاپ گاما",
            description = "تیزرهای محصول",
            startDateEpochMillis = now,
            endDateEpochMillis = null,
            internalNotes = "",
            monthlyTargets = MonthlyContentTarget(motionTarget = 6)
        )

        projectRepo1.assignOrUpdateMember(alpha.id, employeeA.id, "Video Editor", "تدوین ریلزهای هفتگی", AssignmentStatus.ACTIVE)
        projectRepo1.assignOrUpdateMember(alpha.id, employeeB.id, "Designer", "طراحی کاور پست‌ها", AssignmentStatus.ACTIVE)
        projectRepo1.assignOrUpdateMember(beta.id, employeeA.id, "Content Manager", "برنامه‌ریزی تقویم محتوایی", AssignmentStatus.ACTIVE)
        projectRepo1.assignOrUpdateMember(gamma.id, employeeA.id, "Designer", "طراحی استوری‌بورد", AssignmentStatus.ACTIVE)

        projectRepo1.updateProject(
            projectId = alpha.id,
            name = "کمپین زمستانه آلفا",
            clientName = "برند آلفا",
            description = "نسخه به‌روز شده کمپین",
            status = ProjectStatus.ACTIVE,
            startDateEpochMillis = now,
            endDateEpochMillis = null,
            internalNotes = "تایید شده",
            monthlyTargets = MonthlyContentTarget(reelsTarget = 16, postsTarget = 10, storiesTarget = 30, motionTarget = 4)
        )

        projectRepo1.setProjectStatus(beta.id, ProjectStatus.ARCHIVED)
        assertEquals(ProjectStatus.ARCHIVED, db1.projectDao().getProjectById(beta.id)?.status)
        assertEquals(1, db1.projectAssignmentDao().observeAssignmentsForProject(beta.id).first().size)
        projectRepo1.setProjectStatus(beta.id, ProjectStatus.ACTIVE)
        assertEquals(ProjectStatus.ACTIVE, db1.projectDao().getProjectById(beta.id)?.status)

        db1.close()

        val db2 = Room.databaseBuilder(context, ArmanDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()

        val teamRepo2 = TeamRepository(
            db2.teamMemberDao(),
            db2.projectAssignmentDao(),
            db2.projectDao(),
            db2.futureModuleDao()
        )
        val projectRepo2 = ProjectRepository(
            db2.projectDao(),
            db2.projectAssignmentDao(),
            db2.teamMemberDao(),
            db2.futureModuleDao()
        )
        val dashboardRepo2 = DashboardRepository(
            db2.projectDao(),
            db2.teamMemberDao(),
            db2.projectAssignmentDao(),
            db2.calendarOccasionDao(),
            db2.futureModuleDao(),
            db2.contentProductionDao(),
            db2.campaignDao()
        )

        val membersAfterReopen = teamRepo2.observeMembersWithAssignments().first()
        assertEquals(2, membersAfterReopen.size)
        val reloadedA = membersAfterReopen.first { it.member.id == employeeA.id }
        assertEquals("آرمان محمدی‌پور", reloadedA.member.fullName)
        assertEquals(3, reloadedA.assignments.size)
        val rolesByProject = reloadedA.assignments.associate { it.project.id to it.assignment.role }
        assertEquals("Video Editor", rolesByProject[alpha.id])
        assertEquals("Content Manager", rolesByProject[beta.id])
        assertEquals("Designer", rolesByProject[gamma.id])

        val reloadedAlpha = projectRepo2.observeProjectDetail(alpha.id).first()
        assertNotNull(reloadedAlpha)
        assertEquals("کمپین زمستانه آلفا", reloadedAlpha!!.project.name)
        assertEquals(16, reloadedAlpha.project.monthlyTargets.reelsTarget)
        assertEquals(2, reloadedAlpha.assignments.size)

        val membersVm = MembersViewModel(teamRepo2)
        membersVm.onSearchQueryChanged("سارا")
        val filteredMembers = membersVm.uiState.first { !it.isLoading && it.filteredMembers.size == 1 }
        assertEquals(employeeB.id, filteredMembers.filteredMembers.first().member.id)

        val projectsVm = ProjectsViewModel(projectRepo2, teamRepo2)
        projectsVm.onSearchQueryChanged("زمستانه")
        val filteredProjects = projectsVm.uiState.first { !it.isLoading && it.filteredProjects.size == 1 }
        assertEquals(alpha.id, filteredProjects.filteredProjects.first().project.id)

        projectsVm.onSearchQueryChanged("")
        projectsVm.onStatusFilterChanged(ProjectStatus.PAUSED)
        val pausedOnly = projectsVm.uiState.first { !it.isLoading && it.statusFilter == ProjectStatus.PAUSED }
        assertEquals(0, pausedOnly.filteredProjects.size)

        val summary = dashboardRepo2.observeDashboardSummary().first()
        assertEquals(3, summary.activeProjectCount)
        assertEquals(2, summary.activeMemberCount)

        db2.close()
        File(context.getDatabasePath(dbName).absolutePath).delete()
        Unit
    }

    @Test
    fun `backup export validates checksum prevents tampered restore and restores cleanly`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = ArmanDatabase.createInMemory(context)
        val teamRepo = TeamRepository(db.teamMemberDao(), db.projectAssignmentDao(), db.projectDao(), db.futureModuleDao())
        val projectRepo = ProjectRepository(db.projectDao(), db.projectAssignmentDao(), db.teamMemberDao(), db.futureModuleDao())
        val occasionRepo = CalendarOccasionRepository(db.calendarOccasionDao(), db)
        val backupService = LocalBackupService(db)

        val m1 = teamRepo.createMember("نگار حسینی", null, "negar@agency.ir", "09120001122", "", "")
        val p1 = projectRepo.createProject("پروژه تست بکاپ", "کلاینت نمونه", "", System.currentTimeMillis(), null, "", MonthlyContentTarget(reelsTarget = 5))
        projectRepo.assignOrUpdateMember(p1.id, m1.id, "Content Manager", "مدیریت انتشار")
        occasionRepo.addCustomOccasion("رویداد برند", "Brand Day", 1405, 9, 15, isHoliday = false, isLunar = false, notes = "")

        val exportedJson = backupService.exportToJson()
        val validResult = backupService.validateBackupJson(exportedJson)
        assertTrue(validResult is BackupValidationResult.Valid)
        val validPayload = (validResult as BackupValidationResult.Valid).payload
        assertEquals(1, validPayload.summary.memberCount)
        assertEquals(1, validPayload.summary.projectCount)
        assertEquals(1, validPayload.summary.assignmentCount)
        assertEquals(1, validPayload.summary.occasionCount)

        val tamperedJson = exportedJson.replace("نگار حسینی", "هکر")
        val tamperedResult = backupService.validateBackupJson(tamperedJson)
        assertTrue(tamperedResult is BackupValidationResult.Invalid)
        assertEquals(BackupErrorCode.CHECKSUM_MISMATCH, (tamperedResult as BackupValidationResult.Invalid).errorCode)

        val wrongSig = JSONObject(exportedJson).apply { put("appSignature", "OTHER_APP") }.toString()
        val wrongSigResult = backupService.validateBackupJson(wrongSig)
        assertEquals(BackupErrorCode.UNSUPPORTED_APP_SIGNATURE, (wrongSigResult as BackupValidationResult.Invalid).errorCode)

        db.projectAssignmentDao().deleteAll()
        db.projectDao().deleteAll()
        db.teamMemberDao().deleteAll()
        assertEquals(0, db.teamMemberDao().getAllMembersOnce().size)

        backupService.restoreFromValidatedPayload(validPayload)
        assertEquals(1, db.teamMemberDao().getAllMembersOnce().size)
        assertEquals(1, db.projectDao().getAllProjectsOnce().size)
        assertEquals(1, db.projectAssignmentDao().getAllAssignmentsOnce().size)
        assertEquals(1, db.calendarOccasionDao().getAllOccasionsOnce().size)

        db.close()
        Unit
    }

    @Test
    fun `calendar occasion deduplication and lunar correction work with sync coordinator`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = ArmanDatabase.createInMemory(context)
        val occasionRepo = CalendarOccasionRepository(db.calendarOccasionDao(), db)

        var batchToReturn = listOf(
            CalendarOccasionEntity(
                id = "sync-1",
                externalKey = "ir-lunar-1405-fitr",
                titleFa = "عید فطر",
                titleEn = "Eid al-Fitr",
                category = OccasionCategory.IRANIAN_RELIGIOUS,
                isHoliday = true,
                isLunar = true,
                jalaliYear = 1405,
                jalaliMonth = 1,
                jalaliDay = 1,
                gregorianDateIso = "2026-03-21",
                sourceType = DataSourceType.ONLINE_SYNCED,
                syncYear = 1405,
                lastSyncedAtEpochMillis = 1000L
            )
        )

        val fakeProvider = object : OccasionDataProvider {
            override val providerId = "test_iranian"
            override val displayNameFa = "تست"
            override val displayNameEn = "Test"
            override val supportedCategories = setOf(OccasionCategory.IRANIAN_RELIGIOUS)
            override suspend fun fetchOccasions(jalaliYear: Int) =
                ProviderFetchOutcome.Fetched(providerId, batchToReturn)
        }

        val syncService = OccasionSyncCoordinator(
            context = context,
            occasionRepository = occasionRepo,
            settingsRepository = null,
            providers = listOf(fakeProvider),
            networkChecker = { true }
        )

        occasionRepo.addCustomOccasion("افتتاحیه کمپین", "Campaign Launch", 1405, 1, 5, isHoliday = false, isLunar = false, notes = "")

        val res1 = syncService.syncOccasionsForYear(1405)
        assertTrue(res1 is CalendarSyncResult.Success)
        assertEquals(2, occasionRepo.observeTotalCount().first())

        // Lunar correction on resync updates existing record without duplicating
        batchToReturn = listOf(
            batchToReturn.first().copy(id = "sync-99", jalaliDay = 2, gregorianDateIso = "2026-03-22", lastSyncedAtEpochMillis = 2000L)
        )
        val res2 = syncService.syncOccasionsForYear(1405)
        assertTrue(res2 is CalendarSyncResult.Success)
        val all = db.calendarOccasionDao().getAllOccasionsOnce()
        assertEquals(2, all.size)
        val lunar = all.first { it.externalKey == "ir-lunar-1405-fitr" }
        assertEquals(2, lunar.jalaliDay)

        val parsedMillis = JalaliDateUtil.parseJalaliToEpochMillis("1405/09/12")
        assertNotNull(parsedMillis)
        assertEquals("1405/09/12", JalaliDateUtil.formatJalali(parsedMillis!!, usePersianDigits = false))

        db.close()
        Unit
    }
}
