package com.example.ui.navigation

object ArmanRoutes {
    const val DASHBOARD = "dashboard"
    const val PROJECTS = "projects"
    const val MEMBERS = "members"
    const val CONTENT_PRODUCTION = "content_production"
    const val CALENDAR = "calendar"
    const val TASKS = "tasks"
    const val CHECKLIST = "checklist"
    const val REMINDERS = "reminders"
    const val NOTIFICATION_SETTINGS = "notification_settings"
    const val FINANCIALS = "financials"
    const val SETTINGS = "settings"

    const val PROJECT_DETAIL = "project_detail/{projectId}"
    const val MEMBER_DETAIL = "member_detail/{memberId}"
    const val CONTENT_DETAIL = "content_detail/{contentId}"
    const val TASK_DETAIL = "task_detail/{taskId}"
    const val EMPLOYEE_PAYROLL = "employee_payroll/{memberId}"
    const val PROJECT_FINANCIALS = "project_financials/{projectId}"

    fun projectDetail(projectId: String): String = "project_detail/$projectId"
    fun memberDetail(memberId: String): String = "member_detail/$memberId"
    fun contentDetail(contentId: String): String = "content_detail/$contentId"
    fun taskDetail(taskId: String): String = "task_detail/$taskId"
    fun employeePayroll(memberId: String): String = "employee_payroll/$memberId"
    fun projectFinancials(projectId: String): String = "project_financials/$projectId"
}

enum class MainSection(
    val route: String,
    val isActive: Boolean
) {
    DASHBOARD(ArmanRoutes.DASHBOARD, true),
    TASKS(ArmanRoutes.TASKS, true),
    PROJECTS(ArmanRoutes.PROJECTS, true),
    CONTENT_PRODUCTION(ArmanRoutes.CONTENT_PRODUCTION, true),
    CALENDAR(ArmanRoutes.CALENDAR, true),
    CHECKLIST(ArmanRoutes.CHECKLIST, true),
    REMINDERS(ArmanRoutes.REMINDERS, true),
    MEMBERS(ArmanRoutes.MEMBERS, true),
    FINANCIALS(ArmanRoutes.FINANCIALS, true),
    SETTINGS(ArmanRoutes.SETTINGS, true)
}
