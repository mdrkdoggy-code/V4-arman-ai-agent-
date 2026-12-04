package com.example.core.di

import android.content.Context
import com.example.data.local.ArmanDatabase
import com.example.data.repository.CalendarOccasionRepository
import com.example.data.repository.CampaignRepository
import com.example.data.repository.ChecklistRepository
import com.example.data.repository.ContentProductionRepository
import com.example.data.repository.DashboardRepository
import com.example.data.repository.FinancialLedgerRepository
import com.example.data.repository.FinancialRateAndWorkRepository
import com.example.data.repository.MessageTemplateRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.ReminderRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TaskRepository
import com.example.data.repository.TeamRepository
import com.example.service.backup.LocalBackupService
import com.example.service.calendar.CalendarOccasionSyncService
import com.example.service.calendar.OccasionSyncCoordinator
import com.example.service.notification.LocalNotificationScheduler

class AppContainer(context: Context) {
    val database: ArmanDatabase = ArmanDatabase.getInstance(context)

    val localNotificationScheduler = LocalNotificationScheduler(
        context = context.applicationContext,
        database = database
    )

    val teamRepository = TeamRepository(
        teamMemberDao = database.teamMemberDao(),
        assignmentDao = database.projectAssignmentDao(),
        projectDao = database.projectDao(),
        futureModuleDao = database.futureModuleDao()
    )

    val projectRepository = ProjectRepository(
        projectDao = database.projectDao(),
        assignmentDao = database.projectAssignmentDao(),
        teamMemberDao = database.teamMemberDao(),
        futureModuleDao = database.futureModuleDao()
    )

    val calendarOccasionRepository = CalendarOccasionRepository(
        occasionDao = database.calendarOccasionDao(),
        database = database
    )

    val taskRepository = TaskRepository(
        taskDao = database.taskDao(),
        contentDao = database.contentProductionDao(),
        projectDao = database.projectDao(),
        teamMemberDao = database.teamMemberDao(),
        notificationScheduler = localNotificationScheduler
    )

    val checklistRepository = ChecklistRepository(
        checklistDao = database.checklistDao(),
        notificationScheduler = localNotificationScheduler
    )

    val reminderRepository = ReminderRepository(
        reminderDao = database.reminderDao(),
        projectDao = database.projectDao(),
        occasionDao = database.calendarOccasionDao(),
        teamMemberDao = database.teamMemberDao(),
        taskDao = database.taskDao(),
        notificationScheduler = localNotificationScheduler
    )

    val messageTemplateRepository = MessageTemplateRepository(
        messageTemplateDao = database.messageTemplateDao()
    )

    val contentProductionRepository = ContentProductionRepository(
        contentDao = database.contentProductionDao(),
        projectDao = database.projectDao(),
        teamMemberDao = database.teamMemberDao(),
        occasionDao = database.calendarOccasionDao(),
        campaignDao = database.campaignDao(),
        futureModuleDao = database.futureModuleDao(),
        taskRepository = taskRepository
    )

    val campaignRepository = CampaignRepository(
        database = database,
        campaignDao = database.campaignDao(),
        occasionDao = database.calendarOccasionDao(),
        projectDao = database.projectDao(),
        contentRepository = contentProductionRepository
    )

    val financialRateAndWorkRepository = FinancialRateAndWorkRepository(
        database = database,
        financialDao = database.financialDao(),
        projectDao = database.projectDao(),
        teamMemberDao = database.teamMemberDao(),
        taskDao = database.taskDao(),
        contentDao = database.contentProductionDao()
    )

    val financialLedgerRepository = FinancialLedgerRepository(
        database = database,
        financialDao = database.financialDao(),
        teamMemberDao = database.teamMemberDao(),
        projectDao = database.projectDao(),
        workRepository = financialRateAndWorkRepository
    )

    val dashboardRepository = DashboardRepository(
        projectDao = database.projectDao(),
        teamMemberDao = database.teamMemberDao(),
        assignmentDao = database.projectAssignmentDao(),
        calendarOccasionDao = database.calendarOccasionDao(),
        futureModuleDao = database.futureModuleDao(),
        contentProductionDao = database.contentProductionDao(),
        campaignDao = database.campaignDao(),
        taskRepository = taskRepository,
        checklistDao = database.checklistDao(),
        reminderDao = database.reminderDao(),
        financialDao = database.financialDao()
    )

    val settingsRepository = SettingsRepository(context)
    val localBackupService = LocalBackupService(
        database = database,
        notificationScheduler = localNotificationScheduler
    )
    val calendarSyncService: CalendarOccasionSyncService = OccasionSyncCoordinator(
        context = context,
        occasionRepository = calendarOccasionRepository,
        settingsRepository = settingsRepository,
        providers = OccasionSyncCoordinator.buildDefaultProviders(settingsRepository)
    )
}
