package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.CalendarOccasionDao
import com.example.data.local.dao.CampaignDao
import com.example.data.local.dao.ChecklistDao
import com.example.data.local.dao.ContentProductionDao
import com.example.data.local.dao.FinancialDao
import com.example.data.local.dao.FutureModuleDao
import com.example.data.local.dao.MessageTemplateDao
import com.example.data.local.dao.NotificationMetaDao
import com.example.data.local.dao.ProjectAssignmentDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.dao.ReminderDao
import com.example.data.local.dao.TaskDao
import com.example.data.local.dao.TeamMemberDao
import com.example.data.local.entity.ActivityRateEntity
import com.example.data.local.entity.ActivityRateHistoryEntity
import com.example.data.local.entity.AdminChecklistCompletionHistoryEntity
import com.example.data.local.entity.AdminChecklistItemEntity
import com.example.data.local.entity.AdminChecklistTemplateEntity
import com.example.data.local.entity.ApprovedWorkRecordEntity
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.CampaignProjectCrossRefEntity
import com.example.data.local.entity.ContentItemEntity
import com.example.data.local.entity.CustomActivityCategoryEntity
import com.example.data.local.entity.CustomContentTypeEntity
import com.example.data.local.entity.EmployeeActivityLogEntity
import com.example.data.local.entity.FinancialAuditLogEntity
import com.example.data.local.entity.FinancialRecordEntity
import com.example.data.local.entity.LocalReminderEntity
import com.example.data.local.entity.MessageTemplateEntity
import com.example.data.local.entity.PaymentAllocationEntity
import com.example.data.local.entity.PlannedTaskEntity
import com.example.data.local.entity.ProductionStageRecordEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.ProjectMemberAssignmentEntity
import com.example.data.local.entity.ProjectOccasionVisibilityEntity
import com.example.data.local.entity.ScheduledNotificationMetaEntity
import com.example.data.local.entity.StageTemplateEntity
import com.example.data.local.entity.TaskCompletionHistoryEntity
import com.example.data.local.entity.TeamMemberEntity

@Database(
    entities = [
        TeamMemberEntity::class,
        ProjectEntity::class,
        ProjectMemberAssignmentEntity::class,
        CalendarOccasionEntity::class,
        ContentItemEntity::class,
        ProductionStageRecordEntity::class,
        CustomContentTypeEntity::class,
        StageTemplateEntity::class,
        ProjectOccasionVisibilityEntity::class,
        CampaignEntity::class,
        CampaignProjectCrossRefEntity::class,
        PlannedTaskEntity::class,
        ApprovedWorkRecordEntity::class,
        FinancialRecordEntity::class,
        LocalReminderEntity::class,
        EmployeeActivityLogEntity::class,
        AdminChecklistTemplateEntity::class,
        AdminChecklistItemEntity::class,
        AdminChecklistCompletionHistoryEntity::class,
        TaskCompletionHistoryEntity::class,
        MessageTemplateEntity::class,
        ScheduledNotificationMetaEntity::class,
        CustomActivityCategoryEntity::class,
        ActivityRateEntity::class,
        ActivityRateHistoryEntity::class,
        PaymentAllocationEntity::class,
        FinancialAuditLogEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ArmanDatabase : RoomDatabase() {
    abstract fun teamMemberDao(): TeamMemberDao
    abstract fun projectDao(): ProjectDao
    abstract fun projectAssignmentDao(): ProjectAssignmentDao
    abstract fun calendarOccasionDao(): CalendarOccasionDao
    abstract fun contentProductionDao(): ContentProductionDao
    abstract fun campaignDao(): CampaignDao
    abstract fun futureModuleDao(): FutureModuleDao
    abstract fun taskDao(): TaskDao
    abstract fun checklistDao(): ChecklistDao
    abstract fun reminderDao(): ReminderDao
    abstract fun messageTemplateDao(): MessageTemplateDao
    abstract fun notificationMetaDao(): NotificationMetaDao
    abstract fun financialDao(): FinancialDao

    companion object {
        const val DATABASE_NAME = "arman_agent_local.db"

        @Volatile
        private var INSTANCE: ArmanDatabase? = null

        private val seedCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                DatabaseMigrations.seedDefaultCatalogs(db)
            }
        }

        fun getInstance(context: Context): ArmanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArmanDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(
                        DatabaseMigrations.MIGRATION_1_2,
                        DatabaseMigrations.MIGRATION_2_3,
                        DatabaseMigrations.MIGRATION_3_4
                    )
                    .addCallback(seedCallback)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun createInMemory(context: Context): ArmanDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                ArmanDatabase::class.java
            )
                .addCallback(seedCallback)
                .allowMainThreadQueries()
                .build()
        }
    }
}
