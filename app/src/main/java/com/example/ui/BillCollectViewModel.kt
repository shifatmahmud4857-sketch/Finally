package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BillCollectApp
import com.example.data.AppPrefsState
import com.example.data.AuditLogEntity
import com.example.data.BackupManager
import com.example.data.BillEntity
import com.example.data.CustomerEntity
import com.example.data.ExpenseEntity
import com.example.data.HandoverAuditEntity
import com.example.data.NotificationScheduleEntity
import com.example.data.SaveBillResult
import com.example.data.SaveCustomerResult
import com.example.notifications.ReminderScheduler
import com.example.util.DateUtils
import com.example.util.PdfReportGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val todayTotalCollection: Int = 0,
    val thisMonthTotalCollection: Int = 0,
    val todayPayingCustomersCount: Int = 0,
    val thisMonthBillsCount: Int = 0,
    val todayOfficeHandoverAmount: Int = 0,
    val totalPendingHandoverAmount: Int = 0,
    val todayNewBillsCount: Int = 0,
    val thisMonthHandedOverAmount: Int = 0,
    val thisMonthPendingHandoverAmount: Int = 0,
    val totalHandedOverAmount: Int = 0,
    val totalCustomersCount: Int = 0,
    val thisMonthExpenseTotal: Int = 0,
    val activeRemindersCount: Int = 0
)

class BillCollectViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as BillCollectApp
    val repository = app.repository
    private val preferences = app.preferences
    private val backupManager = app.backupManager

    val prefs: StateFlow<AppPrefsState> = preferences.state.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppPrefsState()
    )

    val customers: StateFlow<List<CustomerEntity>> = repository.customers.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val bills: StateFlow<List<BillEntity>> = repository.bills.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val handoverAudits: StateFlow<List<HandoverAuditEntity>> = repository.handoverAudits.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val expenses: StateFlow<List<ExpenseEntity>> = repository.expenses.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val notificationSchedules: StateFlow<List<NotificationScheduleEntity>> =
        repository.notificationSchedules.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        bills,
        customers,
        expenses,
        notificationSchedules
    ) { allBills, allCustomers, allExpenses, allSchedules ->
        val today = DateUtils.todayIso()
        val month = DateUtils.currentMonthIso()

        val todayBills = allBills.filter { it.collectionDate == today }
        val monthBills = allBills.filter { it.collectionMonth == month }
        val monthExpenses = allExpenses.filter { it.expenseMonth == month }

        DashboardMetrics(
            todayTotalCollection = todayBills.sumOf { it.billAmount },
            thisMonthTotalCollection = monthBills.sumOf { it.billAmount },
            todayPayingCustomersCount = todayBills.map { it.customerId }.distinct().size,
            thisMonthBillsCount = monthBills.size,
            todayOfficeHandoverAmount = todayBills.filter { it.isHandedOver }.sumOf { it.billAmount },
            totalPendingHandoverAmount = allBills.filter { !it.isHandedOver }.sumOf { it.billAmount },
            todayNewBillsCount = todayBills.size,
            thisMonthHandedOverAmount = monthBills.filter { it.isHandedOver }.sumOf { it.billAmount },
            thisMonthPendingHandoverAmount = monthBills.filter { !it.isHandedOver }.sumOf { it.billAmount },
            totalHandedOverAmount = allBills.filter { it.isHandedOver }.sumOf { it.billAmount },
            totalCustomersCount = allCustomers.size,
            thisMonthExpenseTotal = monthExpenses.sumOf { it.amount },
            activeRemindersCount = allSchedules.count { it.isActive }
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DashboardMetrics()
    )

    // UI Feedback Toast/Snackbar message
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun showMessage(text: String) {
        _message.value = text
    }

    fun clearMessage() {
        _message.value = null
    }

    // --- Auth & Security ---
    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (prefs.value.languageCode == "bn") "en" else "bn"
            preferences.setLanguage(next)
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { preferences.setLanguage(code) }
    }

    suspend fun login(username: String, password: String, remember: Boolean): Boolean {
        val ok = preferences.verifyCredentials(username, password)
        if (ok) {
            preferences.saveRememberedCredentials(remember, username, password)
            preferences.setLoggedIn(true)
        }
        return ok
    }

    suspend fun unlockWithPin(pin: String): Boolean {
        val ok = preferences.verifyPin(pin)
        if (ok) preferences.setLocked(false)
        return ok
    }

    suspend fun unlockWithPassword(password: String): Boolean {
        val ok = preferences.verifyPassword(password)
        if (ok) preferences.setLocked(false)
        return ok
    }

    suspend fun unlockWithPattern(pattern: String): Boolean {
        val ok = preferences.verifyPattern(pattern)
        if (ok) preferences.setLocked(false)
        return ok
    }

    suspend fun loginWithPattern(pattern: String): Boolean {
        val ok = preferences.verifyPattern(pattern)
        if (ok) preferences.setLoggedIn(true)
        return ok
    }

    fun lockNow() {
        viewModelScope.launch {
            if (prefs.value.isLoggedIn) {
                preferences.setLocked(true)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            preferences.setLoggedIn(false)
        }
    }

    fun recordUserActivity() {
        viewModelScope.launch {
            if (prefs.value.isLoggedIn && !prefs.value.isLocked) {
                preferences.updateLastActive(System.currentTimeMillis())
            }
        }
    }

    fun checkAutoLock() {
        viewModelScope.launch {
            val p = preferences.current()
            if (!p.isLoggedIn || p.isLocked || p.autoLockSeconds <= 0) return@launch
            val elapsedMs = System.currentTimeMillis() - p.lastActiveEpochMillis
            if (p.lastActiveEpochMillis > 0L && elapsedMs >= p.autoLockSeconds * 1000L) {
                preferences.setLocked(true)
            }
        }
    }

    suspend fun changePassword(
        currentPassword: String,
        newUsername: String?,
        newPassword: String
    ): Boolean {
        if (!preferences.verifyPassword(currentPassword)) return false
        preferences.updatePassword(newUsername, newPassword)
        return true
    }

    suspend fun changePin(currentPin: String, newPin: String): Boolean {
        if (!preferences.verifyPin(currentPin)) return false
        preferences.updatePin(newPin)
        return true
    }

    suspend fun updatePatternWithPassword(currentPassword: String, newPattern: String): Boolean {
        if (!preferences.verifyPassword(currentPassword)) return false
        preferences.updatePattern(newPattern)
        return true
    }

    fun setPatternEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setPatternEnabled(enabled) }
    }

    fun setShowPatternPath(visible: Boolean) {
        viewModelScope.launch { preferences.setShowPatternPath(visible) }
    }

    suspend fun clearPatternWithPassword(currentPassword: String): Boolean {
        if (!preferences.verifyPassword(currentPassword)) return false
        preferences.clearPattern()
        return true
    }

    fun setAutoLockSeconds(seconds: Int) {
        viewModelScope.launch { preferences.setAutoLockSeconds(seconds) }
    }

    fun updateNotificationSettings(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferences.setNotificationSettings(enabled, hour, minute)
            repository.rescheduleAllReminders()
        }
    }

    fun sendTestNotification() {
        ReminderScheduler.sendTestNotification(app, prefs.value.languageCode == "bn")
    }

    fun rescheduleReminders(doneMsg: String) {
        viewModelScope.launch {
            repository.rescheduleAllReminders()
            showMessage(doneMsg)
        }
    }

    // --- Customers & Bills ---
    suspend fun lookupCustomer(suffixOrId: String): CustomerEntity? {
        return repository.getCustomerById(suffixOrId)
    }

    suspend fun saveNewCustomer(
        idSuffix: String,
        name: String,
        address: String,
        monthlyBillAmount: Int
    ): SaveCustomerResult {
        return repository.saveNewCustomer(idSuffix, name, address, monthlyBillAmount)
    }

    suspend fun updateCustomer(
        customerId: String,
        newName: String,
        newAddress: String,
        newAmount: Int
    ): Result<Unit> {
        return repository.updateCustomer(customerId, newName, newAddress, newAmount)
    }

    suspend fun deleteCustomer(customerId: String): Result<Unit> {
        return repository.softDeleteCustomer(customerId)
    }

    suspend fun collectBill(
        idSuffix: String,
        customerName: String,
        address: String,
        billAmount: Int,
        collectionDateIso: String,
        allowSameMonthOverride: Boolean = false,
        isPaymentGiven: Boolean = false
    ): SaveBillResult {
        return repository.collectBill(
            idSuffix,
            customerName,
            address,
            billAmount,
            collectionDateIso,
            allowSameMonthOverride,
            isPaymentGiven
        )
    }

    suspend fun getBillById(billId: Long): BillEntity? = repository.getBillById(billId)

    suspend fun updateBill(
        billId: Long,
        newName: String,
        newAddress: String,
        newAmount: Int,
        newDate: String
    ): Result<Unit> = repository.updateBill(billId, newName, newAddress, newAmount, newDate)

    fun toggleHandover(bill: BillEntity, handedOver: Boolean) {
        viewModelScope.launch {
            repository.toggleBillHandover(bill, handedOver)
        }
    }

    suspend fun deleteBill(billId: Long): Result<Unit> = repository.softDeleteBill(billId)

    // --- Expenses ---
    suspend fun addExpense(
        dateIso: String,
        category: String,
        description: String,
        amount: Int
    ): Result<Long> = repository.addExpense(dateIso, category, description, amount)

    suspend fun updateExpense(
        id: Long,
        dateIso: String,
        category: String,
        description: String,
        amount: Int
    ): Result<Unit> = repository.updateExpense(id, dateIso, category, description, amount)

    suspend fun deleteExpense(id: Long): Result<Unit> = repository.softDeleteExpense(id)

    // --- Audit Restore ---
    suspend fun restoreRecord(log: AuditLogEntity): Result<Unit> =
        repository.restoreDeletedRecord(log)

    // --- Backup & Restore ---
    suspend fun saveBackup(uri: Uri): Result<Unit> = backupManager.writeBackupToUri(uri)
    suspend fun shareBackup(): Result<Intent> = backupManager.shareBackup()
    suspend fun restoreBackup(uri: Uri): Result<BackupManager.RestoreSummary> =
        backupManager.restoreFromUri(uri)

    // --- PDF Reports ---
    suspend fun savePdf(report: PdfReportGenerator.ReportContent, uri: Uri): Result<Unit> =
        PdfReportGenerator.saveToUri(app, report, uri)

    suspend fun sharePdf(report: PdfReportGenerator.ReportContent): Result<Intent> =
        PdfReportGenerator.sharePdf(app, report)

    suspend fun printPdf(report: PdfReportGenerator.ReportContent): Result<Unit> =
        PdfReportGenerator.printPdf(app, report)
}
