package com.example.data.model

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    FA("fa", true),
    EN("en", false)
}

enum class MemberStatus {
    ACTIVE,
    INACTIVE,
    ARCHIVED
}

enum class ProjectStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    ARCHIVED
}

enum class AssignmentStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    REMOVED
}

enum class OccasionCategory {
    IRANIAN_NATIONAL,
    IRANIAN_RELIGIOUS,
    IRANIAN_OFFICIAL_HOLIDAY,
    IRANIAN_OFFICIAL, // Legacy Phase 01 alias preserved for backward compatibility
    INTERNATIONAL,
    COMMERCIAL_MARKETING,
    CUSTOM_ADMIN
}

enum class OccasionImportance {
    LOW,
    NORMAL,
    HIGH,
    CRITICAL
}

enum class DataSourceType {
    LOCAL_ADMIN,
    ONLINE_SYNCED
}

enum class ContentStatus {
    PLANNED,
    IN_PRODUCTION,
    AWAITING_PUBLICATION,
    PUBLISHED,
    CANCELLED,
    // Legacy Phase 01 aliases preserved for backward compatibility
    REVIEW,
    APPROVED
}

enum class ProductionStageStatus {
    NOT_STARTED,
    PLANNED,
    IN_PROGRESS,
    WAITING_FOR_REVIEW,
    APPROVED,
    COMPLETED,
    REJECTED,
    CANCELLED
}

enum class CampaignStatus {
    PLANNED,
    ACTIVE,
    COMPLETED,
    CANCELLED
}

enum class TaskStatus {
    NOT_STARTED,
    PLANNED,
    IN_PROGRESS,
    WAITING_FOR_REVIEW,
    COMPLETED,
    CANCELLED,
    // Legacy Phase 01/02 aliases preserved for backward compatibility
    TODO,
    BLOCKED
}

enum class TaskPriority {
    LOW,
    NORMAL,
    HIGH,
    URGENT
}

enum class TaskOrigin {
    PRODUCTION_STAGE,
    EXTRA_STAGE_ACTIVITY,
    ADMIN_ASSIGNED,
    ADMIN_INDEPENDENT,
    PERSONAL_REMINDER
}

enum class TaskCategory {
    PRODUCTION,
    REVIEW,
    COORDINATION,
    ADMIN,
    CREATIVE,
    PERSONAL,
    OTHER
}

enum class RecurrenceType {
    NONE,
    DAILY,
    SELECTED_WEEKDAYS,
    WEEKLY,
    MONTHLY,
    CUSTOM_DAYS
}

enum class ReminderKind {
    PERSONAL_MANAGER,
    EMPLOYEE_TASK_DEADLINE
}

enum class ApprovalStatus {
    PENDING,
    APPROVED,
    REVISION_REQUIRED
}

enum class FinancialRecordType {
    EMPLOYEE_PAYMENT,
    PARTIAL_PAYMENT,
    PAYMENT_CORRECTION,
    PAYMENT_REVERSAL,
    // Legacy Phase 01 aliases preserved for backward compatibility
    SALARY_ACCRUAL,
    BONUS,
    ADVANCE,
    EXPENSE,
    CLIENT_INVOICE
}

enum class ActivityCategory {
    IDEA_DEVELOPMENT,
    SCRIPTWRITING,
    FILMING,
    EDITING,
    POST_PRODUCTION,
    COVER_DESIGN,
    PHOTOGRAPHY,
    GRAPHIC_DESIGN,
    CONTENT_PUBLISHING,
    OTHER_CUSTOM
}

enum class WorkApprovalStatus {
    DRAFT,
    PENDING_APPROVAL,
    APPROVED,
    REJECTED,
    REVERSED
}

enum class WorkSourceType {
    MANUAL,
    TASK,
    PRODUCTION_STAGE
}

enum class PaymentMethod {
    CASH,
    BANK_TRANSFER,
    CARD_TO_CARD,
    OTHER
}

enum class FinancialAuditAction {
    WORK_DRAFT_CREATED,
    WORK_SUBMITTED_FOR_APPROVAL,
    WORK_APPROVED,
    WORK_REJECTED,
    WORK_CORRECTED,
    WORK_REVERSED,
    PAYMENT_RECORDED,
    PAYMENT_REVERSED,
    RATE_CREATED,
    RATE_UPDATED
}

enum class JalaliDateRangePreset {
    THIS_MONTH,
    PREVIOUS_MONTH,
    LAST_3_MONTHS,
    LAST_6_MONTHS,
    CUSTOM,
    ALL_TIME
}

enum class CalendarViewMode {
    MONTHLY,
    WEEKLY,
    DAILY
}

enum class CalendarEventKind {
    PRODUCTION,
    DELIVERY,
    PUBLICATION,
    STAGE_DEADLINE,
    TASK,
    PERSONAL_REMINDER,
    OCCASION,
    CAMPAIGN
}
