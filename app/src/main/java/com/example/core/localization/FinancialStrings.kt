package com.example.core.localization

import com.example.core.util.JalaliDateUtil
import com.example.data.model.AppLanguage
import com.example.data.model.FinancialAuditAction
import com.example.data.model.FinancialRecordType
import com.example.data.model.JalaliDateRangePreset
import com.example.data.model.PaymentMethod
import com.example.data.model.WorkApprovalStatus
import com.example.data.model.WorkSourceType
import com.example.data.repository.FinancialReportType
import java.text.NumberFormat
import java.util.Locale

fun AppStrings.formatIrr(amountIrr: Long, includeSuffix: Boolean = true): String {
    val formatter = NumberFormat.getIntegerInstance(Locale.US)
    val absFormatted = formatter.format(kotlin.math.abs(amountIrr))
    val signed = if (amountIrr < 0L) "-$absFormatted" else absFormatted
    val localizedDigits = if (language == AppLanguage.FA) JalaliDateUtil.toPersianDigits(signed) else signed
    if (!includeSuffix) return localizedDigits
    return if (language == AppLanguage.FA) "$localizedDigits ریال" else "$localizedDigits IRR"
}

fun AppStrings.workApprovalStatusLabel(status: WorkApprovalStatus): String = when (status) {
    WorkApprovalStatus.DRAFT -> if (language == AppLanguage.FA) "پیش‌نویس" else "Draft"
    WorkApprovalStatus.PENDING_APPROVAL -> if (language == AppLanguage.FA) "در انتظار تأیید" else "Pending Approval"
    WorkApprovalStatus.APPROVED -> if (language == AppLanguage.FA) "تأییدشده" else "Approved"
    WorkApprovalStatus.REJECTED -> if (language == AppLanguage.FA) "ردشده" else "Rejected"
    WorkApprovalStatus.REVERSED -> if (language == AppLanguage.FA) "برگشت‌خورده / ابطال" else "Reversed"
}

fun AppStrings.workSourceTypeLabel(source: WorkSourceType): String = when (source) {
    WorkSourceType.MANUAL -> if (language == AppLanguage.FA) "ثبت دستی" else "Manual Entry"
    WorkSourceType.TASK -> if (language == AppLanguage.FA) "وظیفه تکمیل‌شده" else "Completed Task"
    WorkSourceType.PRODUCTION_STAGE -> if (language == AppLanguage.FA) "مرحله تولید" else "Production Stage"
}

fun AppStrings.paymentMethodLabel(method: PaymentMethod): String = when (method) {
    PaymentMethod.CASH -> if (language == AppLanguage.FA) "نقدی" else "Cash"
    PaymentMethod.BANK_TRANSFER -> if (language == AppLanguage.FA) "انتقال بانکی" else "Bank Transfer"
    PaymentMethod.CARD_TO_CARD -> if (language == AppLanguage.FA) "کارت به کارت" else "Card to Card"
    PaymentMethod.OTHER -> if (language == AppLanguage.FA) "سایر" else "Other"
}

fun AppStrings.financialRecordTypeLabel(type: FinancialRecordType): String = when (type) {
    FinancialRecordType.EMPLOYEE_PAYMENT -> if (language == AppLanguage.FA) "پرداخت کامل" else "Employee Payment"
    FinancialRecordType.PARTIAL_PAYMENT -> if (language == AppLanguage.FA) "پرداخت جزئی" else "Partial Payment"
    FinancialRecordType.PAYMENT_CORRECTION -> if (language == AppLanguage.FA) "اصلاح پرداخت" else "Payment Correction"
    FinancialRecordType.PAYMENT_REVERSAL -> if (language == AppLanguage.FA) "برگشت پرداخت" else "Payment Reversal"
    FinancialRecordType.SALARY_ACCRUAL -> if (language == AppLanguage.FA) "حقوق ثبت‌شده" else "Salary Accrual"
    FinancialRecordType.BONUS -> if (language == AppLanguage.FA) "پاداش" else "Bonus"
    FinancialRecordType.ADVANCE -> if (language == AppLanguage.FA) "مساعده" else "Advance"
    FinancialRecordType.EXPENSE -> if (language == AppLanguage.FA) "هزینه" else "Expense"
    FinancialRecordType.CLIENT_INVOICE -> if (language == AppLanguage.FA) "سند قبلی" else "Legacy Entry"
}

fun AppStrings.jalaliDateRangeLabel(preset: JalaliDateRangePreset): String = when (preset) {
    JalaliDateRangePreset.THIS_MONTH -> if (language == AppLanguage.FA) "این ماه" else "This Month"
    JalaliDateRangePreset.PREVIOUS_MONTH -> if (language == AppLanguage.FA) "ماه قبل" else "Previous Month"
    JalaliDateRangePreset.LAST_3_MONTHS -> if (language == AppLanguage.FA) "۳ ماه اخیر" else "Last 3 Months"
    JalaliDateRangePreset.LAST_6_MONTHS -> if (language == AppLanguage.FA) "۶ ماه اخیر" else "Last 6 Months"
    JalaliDateRangePreset.CUSTOM -> if (language == AppLanguage.FA) "بازه دلخواه" else "Custom"
    JalaliDateRangePreset.ALL_TIME -> if (language == AppLanguage.FA) "همه زمان‌ها" else "All Time"
}

fun AppStrings.financialAuditActionLabel(action: FinancialAuditAction): String = when (action) {
    FinancialAuditAction.WORK_DRAFT_CREATED -> if (language == AppLanguage.FA) "ایجاد پیش‌نویس کار" else "Work Draft Created"
    FinancialAuditAction.WORK_SUBMITTED_FOR_APPROVAL -> if (language == AppLanguage.FA) "ارسال برای تأیید مالی" else "Submitted for Approval"
    FinancialAuditAction.WORK_APPROVED -> if (language == AppLanguage.FA) "تأیید کارکرد" else "Work Approved"
    FinancialAuditAction.WORK_REJECTED -> if (language == AppLanguage.FA) "رد کارکرد" else "Work Rejected"
    FinancialAuditAction.WORK_CORRECTED -> if (language == AppLanguage.FA) "اصلاح رکورد کار" else "Work Corrected"
    FinancialAuditAction.WORK_REVERSED -> if (language == AppLanguage.FA) "ابطال کارکرد تأییدشده" else "Work Reversed"
    FinancialAuditAction.PAYMENT_RECORDED -> if (language == AppLanguage.FA) "ثبت پرداخت" else "Payment Recorded"
    FinancialAuditAction.PAYMENT_REVERSED -> if (language == AppLanguage.FA) "برگشت پرداخت" else "Payment Reversed"
    FinancialAuditAction.RATE_CREATED -> if (language == AppLanguage.FA) "تعریف نرخ فعالیت" else "Activity Rate Created"
    FinancialAuditAction.RATE_UPDATED -> if (language == AppLanguage.FA) "به‌روزرسانی نرخ" else "Activity Rate Updated"
}

fun AppStrings.financialReportTitle(type: FinancialReportType): String = when (type) {
    FinancialReportType.MONTHLY_EMPLOYEE_COMPENSATION ->
        if (language == AppLanguage.FA) "۱. کارکرد و دستمزد ماهانه همکاران" else "1. Monthly Employee Compensation"
    FinancialReportType.EMPLOYEE_PAYMENT_HISTORY ->
        if (language == AppLanguage.FA) "۲. تاریخچه پرداختی همکاران" else "2. Employee Payment History"
    FinancialReportType.OUTSTANDING_BALANCES ->
        if (language == AppLanguage.FA) "۳. مانده حساب و بدهی به همکاران" else "3. Outstanding Employee Balances"
    FinancialReportType.PROJECT_COST ->
        if (language == AppLanguage.FA) "۴. هزینه ثبت‌شده پروژه‌ها" else "4. Project Cost Report"
    FinancialReportType.ACTIVITY_CATEGORY_COST ->
        if (language == AppLanguage.FA) "۵. هزینه به تفکیک دسته فعالیت" else "5. Activity Category Cost Report"
    FinancialReportType.PENDING_AND_REJECTED_WORK ->
        if (language == AppLanguage.FA) "۶. کارکردهای در انتظار یا ردشده" else "6. Pending & Rejected Work"
}

data class FinancialUiText(
    val hubTitle: String,
    val offlineNotice: String,
    val tabOverview: String,
    val tabWorkApprovals: String,
    val tabPayments: String,
    val tabRates: String,
    val tabReports: String,
    val tabAudit: String,
    val kpiCurrentMonthApproved: String,
    val kpiCurrentMonthPaid: String,
    val kpiTotalOutstanding: String,
    val kpiPendingWork: String,
    val monthlyTrendsTitle: String,
    val employeeBalancesTitle: String,
    val projectCostsTitle: String,
    val quickNewWork: String,
    val quickNewPayment: String,
    val quickNewRate: String,
    val completedSourcesTitle: String,
    val completedSourcesSubtitle: String,
    val createDraftButton: String,
    val manualWorkButton: String,
    val approveButton: String,
    val rejectButton: String,
    val reverseCorrectButton: String,
    val submitApprovalButton: String,
    val reopenedWarningBadge: String,
    val snapshotLockedBadge: String,
    val manualOverrideBadge: String,
    val workActivityName: String,
    val workCategory: String,
    val workDescription: String,
    val workDateJalali: String,
    val workQuantity: String,
    val workUnitName: String,
    val workUnitRateIrr: String,
    val workTotalIrr: String,
    val autoRateAppliedHint: String,
    val submitForApprovalSwitch: String,
    val rejectionReasonLabel: String,
    val reversalReasonLabel: String,
    val createCorrectionDraftCheck: String,
    val approvalNoteOptional: String,
    val rateScopeGlobal: String,
    val rateScopeProject: String,
    val rateEffectiveFrom: String,
    val rateEffectiveUntil: String,
    val rateActiveLabel: String,
    val rateHistoryAction: String,
    val addCustomCategoryAction: String,
    val customCategoryFa: String,
    val customCategoryEn: String,
    val paymentMethodLabel: String,
    val paymentAmountIrr: String,
    val paymentDateJalali: String,
    val paymentReference: String,
    val paymentDescription: String,
    val allocateToApprovedWorkTitle: String,
    val unallocatedHint: String,
    val allocatedTotalLabel: String,
    val unallocatedRemainderLabel: String,
    val reversePaymentAction: String,
    val reversedBadge: String,
    val overpaymentWarningTitle: String,
    val overpaymentWarningBody: String,
    val employeePayrollTitle: String,
    val totalApprovedWork: String,
    val totalPaid: String,
    val allocatedPaid: String,
    val unallocatedPaid: String,
    val outstandingBalance: String,
    val pendingNotPayable: String,
    val rejectedNotPayable: String,
    val breakdownByProject: String,
    val breakdownByCategory: String,
    val projectFinancialTitle: String,
    val localCostOnlyDisclaimer: String,
    val localRecordedCost: String,
    val outstandingLiabilities: String,
    val pendingApprovalCost: String,
    val breakdownByEmployee: String,
    val breakdownByMonth: String,
    val exportCsvButton: String,
    val csvExportSuccess: String,
    val csvExportError: String,
    val allProjectsOption: String,
    val allMembersOption: String,
    val allCategoriesOption: String,
    val noWorkRecordsEmpty: String,
    val noPaymentsEmpty: String,
    val noRatesEmpty: String,
    val noAuditLogsEmpty: String,
    val recordPaymentCta: String
)

fun AppStrings.fin(): FinancialUiText = if (language == AppLanguage.FA) PersianFinText else EnglishFinText

private val PersianFinText = FinancialUiText(
    hubTitle = "امور مالی، کارکردها و تسویه حساب",
    offlineNotice = "تمام نرخ‌ها، تایید کارکردها، دستمزد و گزارش‌ها به‌صورت کاملاً آفلاین روی دستگاه مدیر ذخیره می‌شوند.",
    tabOverview = "نمای کلی",
    tabWorkApprovals = "کارکرد و تأیید",
    tabPayments = "پرداخت‌ها",
    tabRates = "نرخ فعالیت‌ها",
    tabReports = "گزارش‌ها",
    tabAudit = "لاگ تغییرات",
    kpiCurrentMonthApproved = "کارکرد تاییدشده این ماه",
    kpiCurrentMonthPaid = "پرداختی این ماه",
    kpiTotalOutstanding = "کل مانده تسویه‌نشده",
    kpiPendingWork = "کارکرد در انتظار تأیید",
    monthlyTrendsTitle = "روند کارکرد تاییدشده و پرداختی ماهانه",
    employeeBalancesTitle = "تراز مالی و دستمزد همکاران",
    projectCostsTitle = "هزینه ثبت‌شده پروژه‌ها (فقط هزینه محلی)",
    quickNewWork = "ثبت کارکرد جدید",
    quickNewPayment = "ثبت پرداخت",
    quickNewRate = "تعریف نرخ",
    completedSourcesTitle = "وظایف و مراحل تکمیل‌شده آماده ثبت مالی",
    completedSourcesSubtitle = "تکمیل وظیفه یا مرحله هرگز به‌طور خودکار کارکرد تاییدشده نمی‌سازد؛ از اینجا پیش‌نویس بسازید و بررسی کنید.",
    createDraftButton = "ایجاد پیش‌نویس مالی",
    manualWorkButton = "ثبت دستی کارکرد",
    approveButton = "تأیید و قفل نرخ",
    rejectButton = "رد کارکرد",
    reverseCorrectButton = "ابطال / اصلاح",
    submitApprovalButton = "ارسال برای تأیید",
    reopenedWarningBadge = "هشدار: وظیفه یا مرحله پس از تأیید مالی تغییر کرده است",
    snapshotLockedBadge = "نرخ تثبیت‌شده",
    manualOverrideBadge = "نرخ دستی",
    workActivityName = "عنوان فعالیت",
    workCategory = "دسته‌بندی فعالیت",
    workDescription = "توضیحات کار انجام‌شده",
    workDateJalali = "تاریخ انجام کار (شمسی)",
    workQuantity = "تعداد / مقدار (عدد صحیح)",
    workUnitName = "واحد اندازه‌گیری",
    workUnitRateIrr = "نرخ واحد (ریال)",
    workTotalIrr = "مبلغ کل (ریال)",
    autoRateAppliedHint = "نرخ پیش‌فرض فعال به‌صورت خودکار انتخاب شد (قبل از تأیید قابل تغییر است).",
    submitForApprovalSwitch = "ارسال مستقیم به لیست انتظار تأیید",
    rejectionReasonLabel = "علت رد کارکرد (الزامی)",
    reversalReasonLabel = "علت ابطال / اصلاح (الزامی)",
    createCorrectionDraftCheck = "ساخت پیش‌نویس اصلاحی جدید",
    approvalNoteOptional = "یادداشت تأیید مدیر (اختیاری)",
    rateScopeGlobal = "سراسری (همه پروژه‌ها)",
    rateScopeProject = "اختصاصی پروژه",
    rateEffectiveFrom = "شروع اعتبار (شمسی - اختیاری)",
    rateEffectiveUntil = "پایان اعتبار (شمسی - اختیاری)",
    rateActiveLabel = "نرخ فعال باشد",
    rateHistoryAction = "تاریخچه نرخ",
    addCustomCategoryAction = "دسته‌بندی سفارشی جدید",
    customCategoryFa = "نام فارسی دسته‌بندی",
    customCategoryEn = "نام انگلیسی (اختیاری)",
    paymentMethodLabel = "روش پرداخت",
    paymentAmountIrr = "مبلغ پرداختی (ریال)",
    paymentDateJalali = "تاریخ پرداخت (شمسی)",
    paymentReference = "شماره پیگیری / مرجع (اختیاری)",
    paymentDescription = "شرح پرداخت",
    allocateToApprovedWorkTitle = "تخصیص مبلغ به کارکردهای تاییدشده",
    unallocatedHint = "مبالغ تخصیص‌نیافته همچنان از مانده کل همکار کسر می‌شوند.",
    allocatedTotalLabel = "تخصیص‌یافته",
    unallocatedRemainderLabel = "تخصیص‌نیافته (حساب همکار)",
    reversePaymentAction = "برگشت پرداخت",
    reversedBadge = "برگشت‌خورده",
    overpaymentWarningTitle = "هشدار پرداخت مازاد بر مانده",
    overpaymentWarningBody = "مبلغ واردشده از مانده تاییدشده همکار (%s) بیشتر است. آیا پرداخت مازاد را تأیید می‌کنید؟",
    employeePayrollTitle = "پرونده مالی و حقوق همکار",
    totalApprovedWork = "جمع کارکرد تاییدشده",
    totalPaid = "جمع کل پرداختی",
    allocatedPaid = "پرداخت تخصیص‌یافته به کارها",
    unallocatedPaid = "پرداخت در سطح حساب همکار",
    outstandingBalance = "مانده قابل پرداخت",
    pendingNotPayable = "در انتظار تأیید (غیرقابل پرداخت)",
    rejectedNotPayable = "ردشده (غیرقابل پرداخت)",
    breakdownByProject = "تفکیک کارکرد بر اساس پروژه",
    breakdownByCategory = "تفکیک کارکرد بر اساس دسته‌بندی",
    projectFinancialTitle = "حسابداری هزینه پروژه",
    localCostOnlyDisclaimer = "این بخش فقط هزینه‌های دستمزد ثبت‌شده و پرداختی همکاران در دستگاه شما را نمایش می‌دهد (درآمد یا صورتحساب مشتری محاسبه نمی‌شود).",
    localRecordedCost = "کل هزینه ثبت‌شده محلی",
    outstandingLiabilities = "بدهی باقیمانده پروژه",
    pendingApprovalCost = "هزینه در انتظار تأیید",
    breakdownByEmployee = "هزینه به تفکیک همکار",
    breakdownByMonth = "روند هزینه به تفکیک ماه جلالی",
    exportCsvButton = "خروجی فایل CSV",
    csvExportSuccess = "فایل گزارش CSV با موفقیت ذخیره شد.",
    csvExportError = "خطا در ذخیره فایل CSV.",
    allProjectsOption = "همه پروژه‌ها",
    allMembersOption = "همه همکاران",
    allCategoriesOption = "همه دسته‌ها",
    noWorkRecordsEmpty = "هیچ رکورد کارکردی با فیلتر فعلی ثبت نشده است.",
    noPaymentsEmpty = "هیچ پرداختی ثبت نشده است.",
    noRatesEmpty = "نرخ فعالی یافت نشد.",
    noAuditLogsEmpty = "هنوز رویداد مالی ثبت نشده است.",
    recordPaymentCta = "ثبت پرداخت به همکار"
)

private val EnglishFinText = FinancialUiText(
    hubTitle = "Financials, Work Approval & Payroll",
    offlineNotice = "All activity rates, work approvals, payroll settlements, and CSV exports run 100% locally on your device.",
    tabOverview = "Overview",
    tabWorkApprovals = "Work & Approvals",
    tabPayments = "Payments",
    tabRates = "Activity Rates",
    tabReports = "Reports",
    tabAudit = "Audit Log",
    kpiCurrentMonthApproved = "This Month Approved",
    kpiCurrentMonthPaid = "This Month Paid",
    kpiTotalOutstanding = "Total Outstanding",
    kpiPendingWork = "Pending Approval",
    monthlyTrendsTitle = "Monthly Approved Work vs. Paid Trend",
    employeeBalancesTitle = "Employee Compensation & Balances",
    projectCostsTitle = "Project Local Recorded Costs",
    quickNewWork = "Record Work",
    quickNewPayment = "Record Payment",
    quickNewRate = "New Rate",
    completedSourcesTitle = "Completed Tasks & Stages Ready for Review",
    completedSourcesSubtitle = "Completing a task or stage never auto-approves pay. Explicitly create a draft here to review rates and totals.",
    createDraftButton = "Create Work Draft",
    manualWorkButton = "Manual Work Entry",
    approveButton = "Approve & Lock Rate",
    rejectButton = "Reject",
    reverseCorrectButton = "Reverse / Correct",
    submitApprovalButton = "Submit for Approval",
    reopenedWarningBadge = "Warning: Linked task or stage changed after approval",
    snapshotLockedBadge = "Locked Snapshot",
    manualOverrideBadge = "Manual Rate",
    workActivityName = "Activity Name",
    workCategory = "Activity Category",
    workDescription = "Work Description",
    workDateJalali = "Work Date (Jalali)",
    workQuantity = "Quantity (Integer)",
    workUnitName = "Unit Name",
    workUnitRateIrr = "Unit Rate (IRR)",
    workTotalIrr = "Total Amount (IRR)",
    autoRateAppliedHint = "Active rate applied automatically (editable before approval).",
    submitForApprovalSwitch = "Submit directly to Pending Approval queue",
    rejectionReasonLabel = "Rejection Reason (Required)",
    reversalReasonLabel = "Reversal / Correction Reason (Required)",
    createCorrectionDraftCheck = "Also create a new correction draft",
    approvalNoteOptional = "Admin Approval Note (Optional)",
    rateScopeGlobal = "Global (All Projects)",
    rateScopeProject = "Project Override",
    rateEffectiveFrom = "Effective From (Jalali Optional)",
    rateEffectiveUntil = "Effective Until (Jalali Optional)",
    rateActiveLabel = "Rate Active",
    rateHistoryAction = "Rate History",
    addCustomCategoryAction = "New Custom Category",
    customCategoryFa = "Category Name (Persian)",
    customCategoryEn = "Category Name (English)",
    paymentMethodLabel = "Payment Method",
    paymentAmountIrr = "Payment Amount (IRR)",
    paymentDateJalali = "Payment Date (Jalali)",
    paymentReference = "Reference / Receipt No. (Optional)",
    paymentDescription = "Payment Description",
    allocateToApprovedWorkTitle = "Allocate Across Approved Work Records",
    unallocatedHint = "Any unallocated portion still reduces overall employee outstanding balance.",
    allocatedTotalLabel = "Allocated",
    unallocatedRemainderLabel = "Unallocated (Employee Credit)",
    reversePaymentAction = "Reverse Payment",
    reversedBadge = "Reversed",
    overpaymentWarningTitle = "Overpayment Warning",
    overpaymentWarningBody = "Entered payment exceeds approved outstanding balance (%s). Confirm intentional overpayment?",
    employeePayrollTitle = "Employee Financial & Payroll",
    totalApprovedWork = "Total Approved Work",
    totalPaid = "Total Paid",
    allocatedPaid = "Allocated to Work Records",
    unallocatedPaid = "Unallocated Employee Payments",
    outstandingBalance = "Outstanding Balance",
    pendingNotPayable = "Pending (Excluded from Payable)",
    rejectedNotPayable = "Rejected (Excluded from Payable)",
    breakdownByProject = "Earnings by Project",
    breakdownByCategory = "Earnings by Category",
    projectFinancialTitle = "Project Cost Accounting",
    localCostOnlyDisclaimer = "Shows local recorded team work costs and payments only. Client billing and profit are not tracked.",
    localRecordedCost = "Local Recorded Cost",
    outstandingLiabilities = "Outstanding Liabilities",
    pendingApprovalCost = "Pending Approval Cost",
    breakdownByEmployee = "Cost by Employee",
    breakdownByMonth = "Cost by Jalali Month",
    exportCsvButton = "Export CSV",
    csvExportSuccess = "Financial report CSV exported successfully.",
    csvExportError = "Failed to export CSV report.",
    allProjectsOption = "All Projects",
    allMembersOption = "All Employees",
    allCategoriesOption = "All Categories",
    noWorkRecordsEmpty = "No work records match the current filters.",
    noPaymentsEmpty = "No payment records recorded yet.",
    noRatesEmpty = "No activity rates found.",
    noAuditLogsEmpty = "No financial audit log entries yet.",
    recordPaymentCta = "Pay Employee"
)
