package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.ActivityCategory
import com.example.data.model.AppLanguage
import com.example.data.model.ApprovalStatus
import com.example.data.model.AssignmentStatus
import com.example.data.model.CampaignStatus
import com.example.data.model.ContentStatus
import com.example.data.model.DataSourceType
import com.example.data.model.FinancialAuditAction
import com.example.data.model.FinancialRecordType
import com.example.data.model.MemberStatus
import com.example.data.model.OccasionCategory
import com.example.data.model.OccasionImportance
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductionStageStatus
import com.example.data.model.ProjectStatus
import com.example.data.model.RecurrenceType
import com.example.data.model.ReminderKind
import com.example.data.model.TaskCategory
import com.example.data.model.TaskOrigin
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkSourceType

class Converters {
    @TypeConverter fun fromAppLanguage(value: AppLanguage): String = value.name
    @TypeConverter fun toAppLanguage(value: String): AppLanguage = AppLanguage.valueOf(value)

    @TypeConverter fun fromMemberStatus(value: MemberStatus): String = value.name
    @TypeConverter fun toMemberStatus(value: String): MemberStatus = MemberStatus.valueOf(value)

    @TypeConverter fun fromProjectStatus(value: ProjectStatus): String = value.name
    @TypeConverter fun toProjectStatus(value: String): ProjectStatus = ProjectStatus.valueOf(value)

    @TypeConverter fun fromAssignmentStatus(value: AssignmentStatus): String = value.name
    @TypeConverter fun toAssignmentStatus(value: String): AssignmentStatus = AssignmentStatus.valueOf(value)

    @TypeConverter fun fromOccasionCategory(value: OccasionCategory): String = value.name
    @TypeConverter fun toOccasionCategory(value: String): OccasionCategory = OccasionCategory.valueOf(value)

    @TypeConverter fun fromOccasionImportance(value: OccasionImportance): String = value.name
    @TypeConverter fun toOccasionImportance(value: String): OccasionImportance = OccasionImportance.valueOf(value)

    @TypeConverter fun fromDataSourceType(value: DataSourceType): String = value.name
    @TypeConverter fun toDataSourceType(value: String): DataSourceType = DataSourceType.valueOf(value)

    @TypeConverter fun fromContentStatus(value: ContentStatus): String = value.name
    @TypeConverter fun toContentStatus(value: String): ContentStatus = ContentStatus.valueOf(value)

    @TypeConverter fun fromProductionStageStatus(value: ProductionStageStatus): String = value.name
    @TypeConverter fun toProductionStageStatus(value: String): ProductionStageStatus = ProductionStageStatus.valueOf(value)

    @TypeConverter fun fromCampaignStatus(value: CampaignStatus): String = value.name
    @TypeConverter fun toCampaignStatus(value: String): CampaignStatus = CampaignStatus.valueOf(value)

    @TypeConverter fun fromTaskStatus(value: TaskStatus): String = value.name
    @TypeConverter fun toTaskStatus(value: String): TaskStatus = TaskStatus.valueOf(value)

    @TypeConverter fun fromTaskPriority(value: TaskPriority): String = value.name
    @TypeConverter fun toTaskPriority(value: String): TaskPriority = TaskPriority.valueOf(value)

    @TypeConverter fun fromTaskOrigin(value: TaskOrigin): String = value.name
    @TypeConverter fun toTaskOrigin(value: String): TaskOrigin = TaskOrigin.valueOf(value)

    @TypeConverter fun fromTaskCategory(value: TaskCategory): String = value.name
    @TypeConverter fun toTaskCategory(value: String): TaskCategory = TaskCategory.valueOf(value)

    @TypeConverter fun fromRecurrenceType(value: RecurrenceType): String = value.name
    @TypeConverter fun toRecurrenceType(value: String): RecurrenceType = RecurrenceType.valueOf(value)

    @TypeConverter fun fromReminderKind(value: ReminderKind): String = value.name
    @TypeConverter fun toReminderKind(value: String): ReminderKind = ReminderKind.valueOf(value)

    @TypeConverter fun fromApprovalStatus(value: ApprovalStatus): String = value.name
    @TypeConverter fun toApprovalStatus(value: String): ApprovalStatus = ApprovalStatus.valueOf(value)

    @TypeConverter fun fromFinancialRecordType(value: FinancialRecordType): String = value.name
    @TypeConverter fun toFinancialRecordType(value: String): FinancialRecordType = FinancialRecordType.valueOf(value)

    @TypeConverter fun fromActivityCategory(value: ActivityCategory): String = value.name
    @TypeConverter fun toActivityCategory(value: String): ActivityCategory = ActivityCategory.valueOf(value)

    @TypeConverter fun fromWorkApprovalStatus(value: WorkApprovalStatus): String = value.name
    @TypeConverter fun toWorkApprovalStatus(value: String): WorkApprovalStatus = WorkApprovalStatus.valueOf(value)

    @TypeConverter fun fromWorkSourceType(value: WorkSourceType): String = value.name
    @TypeConverter fun toWorkSourceType(value: String): WorkSourceType = WorkSourceType.valueOf(value)

    @TypeConverter fun fromPaymentMethod(value: PaymentMethod): String = value.name
    @TypeConverter fun toPaymentMethod(value: String): PaymentMethod = PaymentMethod.valueOf(value)

    @TypeConverter fun fromFinancialAuditAction(value: FinancialAuditAction): String = value.name
    @TypeConverter fun toFinancialAuditAction(value: String): FinancialAuditAction = FinancialAuditAction.valueOf(value)
}
