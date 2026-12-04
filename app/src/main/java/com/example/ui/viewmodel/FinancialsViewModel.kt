package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.ActivityRateEntity
import com.example.data.local.entity.ActivityRateHistoryEntity
import com.example.data.local.entity.CustomActivityCategoryEntity
import com.example.data.local.entity.FinancialAuditLogEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.ActivityRateWithProject
import com.example.data.model.AppLanguage
import com.example.data.model.EligibleWorkSourceItem
import com.example.data.model.EmployeePayrollSummary
import com.example.data.model.FinancialDashboardOverview
import com.example.data.model.JalaliDateRangePreset
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecordWithDetails
import com.example.data.model.ProjectFinancialSummary
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkRecordWithDetails
import com.example.data.repository.FinancialLedgerRepository
import com.example.data.repository.FinancialMath
import com.example.data.repository.FinancialRateAndWorkRepository
import com.example.data.repository.FinancialReportFilter
import com.example.data.repository.FinancialReportGenerator
import com.example.data.repository.FinancialReportType
import com.example.data.repository.GeneratedFinancialReport
import com.example.data.repository.ProjectRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TeamRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FinancialHubTab {
    OVERVIEW,
    WORK_APPROVALS,
    PAYMENTS,
    RATES,
    REPORTS,
    AUDIT
}

data class FinancialFeedbackMessage(
    val messageFa: String,
    val messageEn: String,
    val isError: Boolean = false
)

data class OverpaymentPromptState(
    val memberId: String,
    val projectId: String?,
    val amountIrr: Long,
    val method: PaymentMethod,
    val recordDateEpochMillis: Long,
    val description: String,
    val referenceNumber: String,
    val notes: String,
    val allocations: List<Pair<String, Long>>,
    val outstandingBeforeIrr: Long
)

data class FinancialsUiState(
    val selectedTab: FinancialHubTab = FinancialHubTab.OVERVIEW,
    val language: AppLanguage = AppLanguage.FA,
    val searchQuery: String = "",
    val datePreset: JalaliDateRangePreset = JalaliDateRangePreset.ALL_TIME,
    val customFromJalali: String = "",
    val customToJalali: String = "",
    val memberFilterId: String? = null,
    val projectFilterId: String? = null,
    val categoryFilterKey: String? = null,
    val workStatusFilter: WorkApprovalStatus? = null,
    val overview: FinancialDashboardOverview = FinancialDashboardOverview(),
    val categories: List<CustomActivityCategoryEntity> = emptyList(),
    val rates: List<ActivityRateWithProject> = emptyList(),
    val workRecords: List<WorkRecordWithDetails> = emptyList(),
    val filteredWorkRecords: List<WorkRecordWithDetails> = emptyList(),
    val eligibleSources: List<EligibleWorkSourceItem> = emptyList(),
    val payments: List<PaymentRecordWithDetails> = emptyList(),
    val filteredPayments: List<PaymentRecordWithDetails> = emptyList(),
    val auditLogs: List<FinancialAuditLogEntity> = emptyList(),
    val members: List<TeamMemberEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val selectedReportType: FinancialReportType = FinancialReportType.MONTHLY_EMPLOYEE_COMPENSATION,
    val generatedReport: GeneratedFinancialReport? = null
)

class FinancialsViewModel(
    private val workRepository: FinancialRateAndWorkRepository,
    private val ledgerRepository: FinancialLedgerRepository,
    private val teamRepository: TeamRepository,
    private val projectRepository: ProjectRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(FinancialHubTab.OVERVIEW)
    private val searchQuery = MutableStateFlow("")
    private val datePreset = MutableStateFlow(JalaliDateRangePreset.ALL_TIME)
    private val customFromJalali = MutableStateFlow("")
    private val customToJalali = MutableStateFlow("")
    private val memberFilterId = MutableStateFlow<String?>(null)
    private val projectFilterId = MutableStateFlow<String?>(null)
    private val categoryFilterKey = MutableStateFlow<String?>(null)
    private val workStatusFilter = MutableStateFlow<WorkApprovalStatus?>(null)
    private val selectedReportType = MutableStateFlow(FinancialReportType.MONTHLY_EMPLOYEE_COMPENSATION)

    private val _feedback = MutableStateFlow<FinancialFeedbackMessage?>(null)
    val feedback: StateFlow<FinancialFeedbackMessage?> = _feedback.asStateFlow()

    private val _overpaymentPrompt = MutableStateFlow<OverpaymentPromptState?>(null)
    val overpaymentPrompt: StateFlow<OverpaymentPromptState?> = _overpaymentPrompt.asStateFlow()

    private val filterPartA = combine(
        selectedTab, searchQuery, datePreset, customFromJalali, customToJalali
    ) { tab, q, preset, fromJ, toJ ->
        FilterPartA(tab, q, preset, fromJ, toJ)
    }

    private val filterPartB = combine(
        memberFilterId, projectFilterId, categoryFilterKey, workStatusFilter, selectedReportType
    ) { mem, proj, cat, st, repType ->
        FilterPartB(mem, proj, cat, st, repType)
    }

    private val repoDataA = combine(
        workRepository.observeAllCategories(),
        workRepository.observeAllRatesWithProject(),
        workRepository.observeAllWorkRecordsWithDetails(),
        workRepository.observeEligibleCompletedSources(),
        ledgerRepository.observeAllPaymentsWithDetails()
    ) { cats, rates, works, sources, payments ->
        RepoBundleA(cats, rates, works, sources, payments)
    }

    private val repoDataB = combine(
        ledgerRepository.observeAllAuditLogs(),
        teamRepository.observeAllMembers(),
        projectRepository.observeProjectsWithAssignments(),
        settingsRepository.settingsFlow
    ) { logs, members, projWithAssignments, settings ->
        RepoBundleB(logs, members, projWithAssignments.map { it.project }, settings.language)
    }

    val uiState: StateFlow<FinancialsUiState> = combine(
        filterPartA,
        filterPartB,
        repoDataA,
        repoDataB
    ) { fa, fb, ra, rb ->
        val overview = FinancialLedgerRepository.computeOverview(
            workDetails = ra.works,
            paymentDetails = ra.payments,
            members = rb.members,
            projects = rb.projects,
            preset = fa.preset,
            customFromJalali = fa.customFrom,
            customToJalali = fa.customTo
        )
        val (fromDate, toDate) = FinancialMath.resolveJalaliDateRange(
            fa.preset, fa.customFrom.ifBlank { null }, fa.customTo.ifBlank { null }
        )
        val q = fa.query.trim().lowercase()

        val filteredWorks = ra.works.filter { item ->
            val rec = item.record
            val matchSearch = q.isEmpty() ||
                rec.activityName.lowercase().contains(q) ||
                rec.categoryLabel.lowercase().contains(q) ||
                (item.member?.fullName?.lowercase()?.contains(q) == true) ||
                (item.project?.name?.lowercase()?.contains(q) == true)
            val matchMember = fb.memberId == null || rec.memberId == fb.memberId
            val matchProject = fb.projectId == null || rec.projectId == fb.projectId
            val matchCategory = fb.categoryKey == null || rec.categoryKey == fb.categoryKey
            val matchStatus = fb.status == null || rec.approvalStatus == fb.status
            val matchDate = FinancialMath.isJalaliDateInRange(rec.workDateJalali, fromDate, toDate)
            matchSearch && matchMember && matchProject && matchCategory && matchStatus && matchDate
        }

        val filteredPayments = ra.payments.filter { item ->
            val rec = item.record
            val matchSearch = q.isEmpty() ||
                rec.description.lowercase().contains(q) ||
                rec.referenceNumber.lowercase().contains(q) ||
                (item.member?.fullName?.lowercase()?.contains(q) == true) ||
                (item.project?.name?.lowercase()?.contains(q) == true)
            val matchMember = fb.memberId == null || rec.memberId == fb.memberId
            val matchProject = fb.projectId == null || rec.projectId == fb.projectId ||
                item.allocations.any { it.workRecord?.projectId == fb.projectId }
            val matchDate = FinancialMath.isJalaliDateInRange(rec.recordDateJalali, fromDate, toDate)
            matchSearch && matchMember && matchProject && matchDate
        }

        val reportFilter = FinancialReportFilter(
            preset = fa.preset,
            customFromJalali = fa.customFrom.ifBlank { null },
            customToJalali = fa.customTo.ifBlank { null },
            memberId = fb.memberId,
            projectId = fb.projectId,
            categoryKey = fb.categoryKey,
            statusFilter = fb.status
        )
        val generatedReport = FinancialReportGenerator.generate(
            reportType = fb.reportType,
            language = rb.language,
            filter = reportFilter,
            workDetails = ra.works,
            paymentDetails = ra.payments,
            members = rb.members,
            projects = rb.projects
        )

        FinancialsUiState(
            selectedTab = fa.tab,
            language = rb.language,
            searchQuery = fa.query,
            datePreset = fa.preset,
            customFromJalali = fa.customFrom,
            customToJalali = fa.customTo,
            memberFilterId = fb.memberId,
            projectFilterId = fb.projectId,
            categoryFilterKey = fb.categoryKey,
            workStatusFilter = fb.status,
            overview = overview,
            categories = ra.categories,
            rates = ra.rates,
            workRecords = ra.works,
            filteredWorkRecords = filteredWorks,
            eligibleSources = ra.sources,
            payments = ra.payments,
            filteredPayments = filteredPayments,
            auditLogs = rb.logs,
            members = rb.members,
            projects = rb.projects,
            selectedReportType = fb.reportType,
            generatedReport = generatedReport
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FinancialsUiState())

    fun selectTab(tab: FinancialHubTab) { selectedTab.value = tab }
    fun setSearchQuery(q: String) { searchQuery.value = q }
    fun setDatePreset(preset: JalaliDateRangePreset) { datePreset.value = preset }
    fun setCustomDateRange(from: String, to: String) {
        customFromJalali.value = from
        customToJalali.value = to
        datePreset.value = JalaliDateRangePreset.CUSTOM
    }
    fun setMemberFilter(id: String?) { memberFilterId.value = id }
    fun setProjectFilter(id: String?) { projectFilterId.value = id }
    fun setCategoryFilter(key: String?) { categoryFilterKey.value = key }
    fun setWorkStatusFilter(status: WorkApprovalStatus?) { workStatusFilter.value = status }
    fun selectReportType(type: FinancialReportType) { selectedReportType.value = type }

    fun clearFilters() {
        searchQuery.value = ""
        datePreset.value = JalaliDateRangePreset.ALL_TIME
        customFromJalali.value = ""
        customToJalali.value = ""
        memberFilterId.value = null
        projectFilterId.value = null
        categoryFilterKey.value = null
        workStatusFilter.value = null
    }

    fun observeEmployeePayroll(
        memberId: String,
        presetFlow: Flow<JalaliDateRangePreset>,
        customFromFlow: Flow<String>,
        customToFlow: Flow<String>
    ): Flow<EmployeePayrollSummary?> {
        return combine(presetFlow, customFromFlow, customToFlow) { p, f, t -> Triple(p, f, t) }
            .flatMapLatest { (p, f, t) ->
                ledgerRepository.observeEmployeePayroll(
                    memberId = memberId,
                    preset = p,
                    customFromJalali = f.ifBlank { null },
                    customToJalali = t.ifBlank { null }
                )
            }
    }

    fun observeProjectFinancials(
        projectId: String,
        presetFlow: Flow<JalaliDateRangePreset>,
        customFromFlow: Flow<String>,
        customToFlow: Flow<String>
    ): Flow<ProjectFinancialSummary?> {
        return combine(presetFlow, customFromFlow, customToFlow) { p, f, t -> Triple(p, f, t) }
            .flatMapLatest { (p, f, t) ->
                ledgerRepository.observeProjectFinancials(
                    projectId = projectId,
                    preset = p,
                    customFromJalali = f.ifBlank { null },
                    customToJalali = t.ifBlank { null }
                )
            }
    }

    fun observeRateHistory(rateId: String): Flow<List<ActivityRateHistoryEntity>> =
        workRepository.observeRateHistory(rateId)

    suspend fun findApplicableRate(categoryKey: String, projectId: String?, dateJalali: String): ActivityRateEntity? =
        workRepository.findApplicableRate(categoryKey, projectId, dateJalali)

    fun saveCustomCategory(nameFa: String, nameEn: String) {
        viewModelScope.launch {
            runAction(
                faSuccess = "دسته‌بندی سفارشی با موفقیت ذخیره شد.",
                enSuccess = "Custom activity category saved."
            ) {
                workRepository.createCustomCategory(nameFa, nameEn)
            }
        }
    }

    fun saveRate(
        existingRateId: String?,
        activityName: String,
        categoryKey: String,
        categoryLabel: String,
        description: String,
        defaultUnit: String,
        unitRateIrr: Long,
        projectId: String?,
        effectiveFromJalali: String?,
        effectiveUntilJalali: String?,
        isActive: Boolean,
        changeNote: String
    ) {
        viewModelScope.launch {
            runAction(
                faSuccess = "نرخ فعالیت در پایگاه داده محلی ذخیره شد.",
                enSuccess = "Activity rate saved locally."
            ) {
                workRepository.createOrUpdateRate(
                    existingRateId = existingRateId,
                    activityName = activityName,
                    categoryKey = categoryKey,
                    categoryLabel = categoryLabel,
                    description = description,
                    defaultUnit = defaultUnit,
                    unitRateIrr = unitRateIrr,
                    projectId = projectId,
                    effectiveFromJalali = effectiveFromJalali,
                    effectiveUntilJalali = effectiveUntilJalali,
                    isActive = isActive,
                    changeNote = changeNote
                )
            }
        }
    }

    fun toggleRateActive(rateId: String, isActive: Boolean) {
        viewModelScope.launch {
            runAction(
                faSuccess = "وضعیت نرخ فعالیت به‌روزرسانی شد.",
                enSuccess = "Activity rate status updated."
            ) {
                workRepository.toggleRateActive(rateId, isActive)
            }
        }
    }

    fun createDraftFromTask(taskId: String, submitForApproval: Boolean = true, openFinancialsTab: Boolean = false) {
        viewModelScope.launch {
            runAction(
                faSuccess = "پیش‌نویس کارکرد از وظیفه تکمیل‌شده ایجاد شد.",
                enSuccess = "Work record draft created from completed task."
            ) {
                workRepository.createDraftFromTask(taskId, submitForApproval)
                if (openFinancialsTab) {
                    selectedTab.value = FinancialHubTab.WORK_APPROVALS
                }
            }
        }
    }

    fun createDraftFromStage(stageId: String, submitForApproval: Boolean = true) {
        viewModelScope.launch {
            runAction(
                faSuccess = "پیش‌نویس کارکرد از مرحله تکمیل‌شده ایجاد شد.",
                enSuccess = "Work record draft created from completed stage."
            ) {
                workRepository.createDraftFromStage(stageId, submitForApproval)
            }
        }
    }

    fun saveWorkRecord(
        editingWorkId: String?,
        memberId: String,
        projectId: String?,
        activityName: String,
        categoryKey: String,
        categoryLabel: String,
        workDescription: String,
        workDateEpochMillis: Long,
        quantity: Long,
        unitName: String,
        unitRateIrr: Long,
        appliedRateId: String?,
        rateOverriddenManually: Boolean,
        submitImmediately: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            runAction(
                faSuccess = "رکورد کارکرد ذخیره شد.",
                enSuccess = "Work record saved locally."
            ) {
                if (editingWorkId == null) {
                    workRepository.createManualWorkRecord(
                        memberId = memberId,
                        projectId = projectId,
                        activityName = activityName,
                        categoryKey = categoryKey,
                        categoryLabel = categoryLabel,
                        workDescription = workDescription,
                        workDateEpochMillis = workDateEpochMillis,
                        quantity = quantity,
                        unitName = unitName,
                        unitRateIrr = unitRateIrr,
                        appliedRateId = appliedRateId,
                        rateOverriddenManually = rateOverriddenManually,
                        submitImmediately = submitImmediately,
                        notes = notes
                    )
                } else {
                    workRepository.updateEditableWorkRecord(
                        workId = editingWorkId,
                        memberId = memberId,
                        projectId = projectId,
                        activityName = activityName,
                        categoryKey = categoryKey,
                        categoryLabel = categoryLabel,
                        workDescription = workDescription,
                        workDateEpochMillis = workDateEpochMillis,
                        quantity = quantity,
                        unitName = unitName,
                        unitRateIrr = unitRateIrr,
                        appliedRateId = appliedRateId,
                        rateOverriddenManually = rateOverriddenManually,
                        notes = notes
                    )
                }
            }
        }
    }

    fun submitForApproval(workId: String) {
        viewModelScope.launch {
            runAction("برای تأیید مالی ارسال شد.", "Submitted for financial approval.") {
                workRepository.submitForApproval(workId)
            }
        }
    }

    fun approveWorkRecord(workId: String, adminNote: String = "") {
        viewModelScope.launch {
            runAction("کارکرد تأیید و نرخ آن تثبیت شد.", "Work record approved and rate snapshot locked.") {
                workRepository.approveWorkRecord(workId, adminNote)
            }
        }
    }

    fun rejectWorkRecord(workId: String, reason: String) {
        viewModelScope.launch {
            runAction("کارکرد رد شد و به مانده حقوق اضافه نگردید.", "Work record rejected (excluded from payroll).") {
                workRepository.rejectWorkRecord(workId, reason)
            }
        }
    }

    fun reverseOrCorrectWorkRecord(workId: String, reason: String, createReplacementDraft: Boolean) {
        viewModelScope.launch {
            runAction("کارکرد با حفظ تاریخچه ابطال شد.", "Work record reversed with audit trail preserved.") {
                workRepository.reverseOrCorrectWorkRecord(workId, reason, createReplacementDraft)
            }
        }
    }

    fun recordPayment(
        memberId: String,
        projectId: String?,
        amountIrr: Long,
        method: PaymentMethod,
        recordDateEpochMillis: Long,
        description: String,
        referenceNumber: String,
        notes: String,
        allocations: List<Pair<String, Long>>,
        allowOverpayment: Boolean = false
    ) {
        viewModelScope.launch {
            try {
                ledgerRepository.recordPayment(
                    memberId = memberId,
                    projectId = projectId,
                    amountIrr = amountIrr,
                    method = method,
                    recordDateEpochMillis = recordDateEpochMillis,
                    description = description,
                    referenceNumber = referenceNumber,
                    notes = notes,
                    allocations = allocations,
                    allowOverpayment = allowOverpayment
                )
                _overpaymentPrompt.value = null
                _feedback.value = FinancialFeedbackMessage(
                    messageFa = "پرداخت با موفقیت در دفتر مالی ثبت شد.",
                    messageEn = "Payment recorded successfully."
                )
            } catch (e: IllegalStateException) {
                val msg = e.message.orEmpty()
                if (msg.startsWith("OVERPAYMENT_CONFIRMATION_REQUIRED:")) {
                    val outstanding = msg.substringAfter(":").toLongOrNull() ?: 0L
                    _overpaymentPrompt.value = OverpaymentPromptState(
                        memberId = memberId,
                        projectId = projectId,
                        amountIrr = amountIrr,
                        method = method,
                        recordDateEpochMillis = recordDateEpochMillis,
                        description = description,
                        referenceNumber = referenceNumber,
                        notes = notes,
                        allocations = allocations,
                        outstandingBeforeIrr = outstanding
                    )
                } else {
                    _feedback.value = FinancialFeedbackMessage(
                        messageFa = msg.ifBlank { "خطا در ثبت پرداخت." },
                        messageEn = msg.ifBlank { "Failed to record payment." },
                        isError = true
                    )
                }
            } catch (e: Exception) {
                _feedback.value = FinancialFeedbackMessage(
                    messageFa = e.message ?: "خطا در ثبت پرداخت.",
                    messageEn = e.message ?: "Failed to record payment.",
                    isError = true
                )
            }
        }
    }

    fun confirmOverpayment() {
        val pending = _overpaymentPrompt.value ?: return
        recordPayment(
            memberId = pending.memberId,
            projectId = pending.projectId,
            amountIrr = pending.amountIrr,
            method = pending.method,
            recordDateEpochMillis = pending.recordDateEpochMillis,
            description = pending.description,
            referenceNumber = pending.referenceNumber,
            notes = pending.notes,
            allocations = pending.allocations,
            allowOverpayment = true
        )
    }

    fun dismissOverpaymentPrompt() {
        _overpaymentPrompt.value = null
    }

    fun reversePayment(financialRecordId: String, reason: String) {
        viewModelScope.launch {
            runAction(
                faSuccess = "پرداخت برگشت خورد و مانده‌های قبلی بازیابی شدند.",
                enSuccess = "Payment reversed and outstanding balances restored."
            ) {
                ledgerRepository.reversePayment(financialRecordId, reason)
            }
        }
    }

    fun notifyCsvExportResult(success: Boolean) {
        _feedback.value = if (success) {
            FinancialFeedbackMessage(
                messageFa = "فایل گزارش CSV با موفقیت ذخیره شد.",
                messageEn = "CSV report exported successfully."
            )
        } else {
            FinancialFeedbackMessage(
                messageFa = "خطا در ذخیره‌سازی فایل گزارش CSV.",
                messageEn = "Failed to export CSV report.",
                isError = true
            )
        }
    }

    fun consumeFeedback() {
        _feedback.value = null
    }

    private suspend fun runAction(
        faSuccess: String,
        enSuccess: String,
        block: suspend () -> Unit
    ) {
        try {
            block()
            _feedback.value = FinancialFeedbackMessage(faSuccess, enSuccess)
        } catch (e: Exception) {
            val detail = e.message.orEmpty()
            _feedback.value = FinancialFeedbackMessage(
                messageFa = detail.ifBlank { "خطا در انجام عملیات مالی." },
                messageEn = detail.ifBlank { "Financial operation failed." },
                isError = true
            )
        }
    }

    private data class FilterPartA(
        val tab: FinancialHubTab,
        val query: String,
        val preset: JalaliDateRangePreset,
        val customFrom: String,
        val customTo: String
    )

    private data class FilterPartB(
        val memberId: String?,
        val projectId: String?,
        val categoryKey: String?,
        val status: WorkApprovalStatus?,
        val reportType: FinancialReportType
    )

    private data class RepoBundleA(
        val categories: List<CustomActivityCategoryEntity>,
        val rates: List<ActivityRateWithProject>,
        val works: List<WorkRecordWithDetails>,
        val sources: List<EligibleWorkSourceItem>,
        val payments: List<PaymentRecordWithDetails>
    )

    private data class RepoBundleB(
        val logs: List<FinancialAuditLogEntity>,
        val members: List<TeamMemberEntity>,
        val projects: List<ProjectEntity>,
        val language: AppLanguage
    )

    class Factory(
        private val workRepository: FinancialRateAndWorkRepository,
        private val ledgerRepository: FinancialLedgerRepository,
        private val teamRepository: TeamRepository,
        private val projectRepository: ProjectRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FinancialsViewModel(
                workRepository = workRepository,
                ledgerRepository = ledgerRepository,
                teamRepository = teamRepository,
                projectRepository = projectRepository,
                settingsRepository = settingsRepository
            ) as T
        }
    }
}
