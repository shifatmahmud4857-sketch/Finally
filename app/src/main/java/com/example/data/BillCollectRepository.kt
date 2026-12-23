package com.example.data

import android.content.Context
import com.example.notifications.ReminderScheduler
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

sealed interface SaveBillResult {
    data class Success(val billId: Long, val reminderDate: String, val isNewCustomer: Boolean) : SaveBillResult
    data class DuplicateBill(val reason: String) : SaveBillResult
    data class Error(val message: String) : SaveBillResult
}

sealed interface SaveCustomerResult {
    data object Success : SaveCustomerResult
    data object DuplicateId : SaveCustomerResult
    data class Error(val message: String) : SaveCustomerResult
}

class BillCollectRepository(
    private val context: Context,
    private val database: BillCollectDatabase,
    private val preferences: AppPreferences
) {
    private val dao = database.dao()

    val customers: Flow<List<CustomerEntity>> = dao.observeActiveCustomers()
    val bills: Flow<List<BillEntity>> = dao.observeActiveBills()
    val handoverAudits: Flow<List<HandoverAuditEntity>> = dao.observeHandoverAudits()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeActiveExpenses()
    val notificationSchedules: Flow<List<NotificationScheduleEntity>> = dao.observeActiveSchedules()

    fun observeBillsForDate(date: String): Flow<List<BillEntity>> = dao.observeBillsForDate(date)
    fun observeBillsForCustomer(customerId: String): Flow<List<BillEntity>> = dao.observeBillsForCustomer(customerId)

    suspend fun getCustomerById(customerId: String): CustomerEntity? =
        dao.getActiveCustomerById(normalizeCustomerId(customerId))

    suspend fun getBillById(billId: Long): BillEntity? = dao.getBillById(billId)

    suspend fun getScheduleForCustomer(customerId: String): NotificationScheduleEntity? =
        dao.getScheduleByCustomerId(normalizeCustomerId(customerId))

    fun normalizeCustomerId(rawInput: String): String {
        val cleaned = rawInput.trim().uppercase()
        val suffix = cleaned.removePrefix(AppConstants.CUSTOMER_ID_PREFIX).trim()
        return AppConstants.CUSTOMER_ID_PREFIX + suffix
    }

    suspend fun saveNewCustomer(
        customerIdSuffix: String,
        name: String,
        address: String,
        monthlyBillAmount: Int
    ): SaveCustomerResult {
        val id = normalizeCustomerId(customerIdSuffix)
        val suffix = id.removePrefix(AppConstants.CUSTOMER_ID_PREFIX)
        if (suffix.isBlank()) return SaveCustomerResult.Error("Customer ID required")
        if (name.isBlank()) return SaveCustomerResult.Error("Customer name required")
        if (monthlyBillAmount <= 0) return SaveCustomerResult.Error("Bill amount must be > 0")

        val existing = dao.getCustomerById(id)
        if (existing != null && !existing.isDeleted) {
            return SaveCustomerResult.DuplicateId
        }
        val entity = CustomerEntity(
            customerId = id,
            name = name.trim(),
            address = address,
            monthlyBillAmount = monthlyBillAmount,
            isDeleted = false,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertCustomer(entity)
        return SaveCustomerResult.Success
    }

    suspend fun updateCustomer(
        customerId: String,
        newName: String,
        newAddress: String,
        newMonthlyBillAmount: Int
    ): Result<Unit> = runCatching {
        val id = normalizeCustomerId(customerId)
        val old = dao.getCustomerById(id) ?: error("Customer not found")
        val updated = old.copy(
            name = newName.trim(),
            address = newAddress,
            monthlyBillAmount = newMonthlyBillAmount,
            updatedAt = System.currentTimeMillis()
        )
        dao.updateCustomer(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                entityType = "CUSTOMER",
                actionType = "EDIT",
                recordKey = id,
                summary = "$id (${updated.name})",
                oldValue = "Name: ${old.name}, Area: ${old.address}, Bill: ${old.monthlyBillAmount}",
                newValue = "Name: ${updated.name}, Area: ${updated.address}, Bill: ${updated.monthlyBillAmount}"
            )
        )
        // Update reminder metadata too
        dao.getScheduleByCustomerId(id)?.let { sched ->
            val updatedSched = sched.copy(
                customerName = updated.name,
                address = updated.address,
                monthlyBillAmount = updated.monthlyBillAmount
            )
            dao.upsertSchedule(updatedSched)
            if (preferences.current().notificationsEnabled) {
                ReminderScheduler.schedule(context, updatedSched)
            }
        }
    }

    suspend fun softDeleteCustomer(customerId: String): Result<Unit> = runCatching {
        val id = normalizeCustomerId(customerId)
        val old = dao.getCustomerById(id) ?: error("Customer not found")
        val now = System.currentTimeMillis()
        dao.setCustomerDeleted(id, true, now)
        ReminderScheduler.cancel(context, id)
        dao.insertAuditLog(
            AuditLogEntity(
                entityType = "CUSTOMER",
                actionType = "DELETE",
                recordKey = id,
                summary = "$id - ${old.name}",
                oldValue = "Name: ${old.name}, Area: ${old.address}, Bill: ${old.monthlyBillAmount}",
                newValue = "DELETED",
                snapshotJson = BackupManager.customerToJson(old).toString(),
                timestamp = now
            )
        )
    }

    suspend fun collectBill(
        customerIdSuffix: String,
        customerName: String,
        address: String,
        billAmount: Int,
        collectionDateIso: String,
        allowSameMonthOverride: Boolean = false,
        isPaymentGiven: Boolean = false
    ): SaveBillResult {
        val id = normalizeCustomerId(customerIdSuffix)
        val suffix = id.removePrefix(AppConstants.CUSTOMER_ID_PREFIX)
        if (suffix.isBlank()) return SaveBillResult.Error("Customer ID required")
        if (customerName.isBlank()) return SaveBillResult.Error("Customer name required")
        if (address.isBlank()) return SaveBillResult.Error("Address required")
        if (billAmount <= 0) return SaveBillResult.Error("Valid bill amount required")

        val collectionMonth = DateUtils.extractYearMonth(collectionDateIso)
        val collectionYear = DateUtils.extractYear(collectionDateIso)

        // Duplicate transaction prevention (same date always blocked, same month warns)
        val sameDateCount = dao.countBillsForCustomerOnDate(id, collectionDateIso)
        if (sameDateCount > 0) {
            return SaveBillResult.DuplicateBill("SAME_DATE")
        }
        if (!allowSameMonthOverride) {
            val sameMonthCount = dao.countBillsForCustomerInMonth(id, collectionMonth)
            if (sameMonthCount > 0) {
                return SaveBillResult.DuplicateBill("SAME_MONTH")
            }
        }

        val existingCustomer = dao.getCustomerById(id)
        val isNewCustomer = existingCustomer == null || existingCustomer.isDeleted
        val now = System.currentTimeMillis()

        if (isNewCustomer) {
            dao.upsertCustomer(
                CustomerEntity(
                    customerId = id,
                    name = customerName.trim(),
                    address = address,
                    monthlyBillAmount = billAmount,
                    isDeleted = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            val changed = existingCustomer.name != customerName.trim() ||
                existingCustomer.address != address ||
                existingCustomer.monthlyBillAmount != billAmount
            if (changed) {
                updateCustomer(id, customerName.trim(), address, billAmount)
            }
        }

        val bill = BillEntity(
            customerId = id,
            customerName = customerName.trim(),
            address = address,
            billAmount = billAmount,
            collectionDate = collectionDateIso,
            collectionMonth = collectionMonth,
            collectionYear = collectionYear,
            collectionTime = DateUtils.currentTimeDisplay(),
            isHandedOver = false,
            handoverUpdatedAt = null,
            isPaymentGiven = isPaymentGiven,
            isDeleted = false,
            createdAt = now,
            updatedAt = now
        )
        val billId = dao.insertBill(bill)

        // Schedule monthly reminder: next month, 1 day before collectionDate
        val prefs = preferences.current()
        val nextBillDate = DateUtils.computeNextExpectedBillDate(collectionDateIso)
        val reminderDate = DateUtils.computeReminderDate(collectionDateIso)
        val triggerAtMillis = DateUtils.computeReminderTriggerMillis(
            reminderDate,
            prefs.reminderHour,
            prefs.reminderMinute
        )
        val schedule = NotificationScheduleEntity(
            customerId = id,
            customerName = customerName.trim(),
            address = address,
            monthlyBillAmount = billAmount,
            lastBillDate = collectionDateIso,
            nextBillDate = nextBillDate,
            reminderDate = reminderDate,
            triggerAtMillis = triggerAtMillis,
            requestCode = ReminderScheduler.requestCodeFor(id),
            isActive = true
        )
        dao.upsertSchedule(schedule)
        if (prefs.notificationsEnabled) {
            ReminderScheduler.schedule(context, schedule)
        }

        return SaveBillResult.Success(
            billId = billId,
            reminderDate = reminderDate,
            isNewCustomer = isNewCustomer
        )
    }

    suspend fun updateBill(
        billId: Long,
        newName: String,
        newAddress: String,
        newAmount: Int,
        newCollectionDate: String
    ): Result<Unit> = runCatching {
        val old = dao.getBillById(billId) ?: error("Bill not found")
        val now = System.currentTimeMillis()
        val updated = old.copy(
            customerName = newName.trim(),
            address = newAddress,
            billAmount = newAmount,
            collectionDate = newCollectionDate,
            collectionMonth = DateUtils.extractYearMonth(newCollectionDate),
            collectionYear = DateUtils.extractYear(newCollectionDate),
            updatedAt = now
        )
        dao.updateBill(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                entityType = "BILL",
                actionType = "EDIT",
                recordKey = "${old.customerId} #$billId",
                summary = "${old.customerId} (${updated.customerName})",
                oldValue = "Name: ${old.customerName}, Area: ${old.address}, Bill: ${old.billAmount}, Date: ${old.collectionDate}",
                newValue = "Name: ${updated.customerName}, Area: ${updated.address}, Bill: ${updated.billAmount}, Date: ${updated.collectionDate}",
                timestamp = now
            )
        )
    }

    suspend fun toggleBillHandover(bill: BillEntity, newStatus: Boolean) {
        if (bill.isHandedOver == newStatus) return
        val now = System.currentTimeMillis()
        dao.updateBillHandover(bill.id, newStatus, now)
        dao.insertHandoverAudit(
            HandoverAuditEntity(
                billId = bill.id,
                customerId = bill.customerId,
                customerName = bill.customerName,
                collectionDate = bill.collectionDate,
                billAmount = bill.billAmount,
                oldStatus = bill.isHandedOver,
                newStatus = newStatus,
                changedAt = now
            )
        )
    }

    suspend fun softDeleteBill(billId: Long): Result<Unit> = runCatching {
        val old = dao.getBillById(billId) ?: error("Bill not found")
        val now = System.currentTimeMillis()
        dao.setBillDeleted(billId, true, now)
        dao.insertAuditLog(
            AuditLogEntity(
                entityType = "BILL",
                actionType = "DELETE",
                recordKey = "${old.customerId} #$billId",
                summary = "${old.customerId} - ${old.customerName} (৳${old.billAmount})",
                oldValue = "Date: ${old.collectionDate}, Area: ${old.address}, Bill: ${old.billAmount}, Handover: ${old.isHandedOver}",
                newValue = "DELETED",
                snapshotJson = BackupManager.billToJson(old).toString(),
                timestamp = now
            )
        )
    }

    suspend fun addExpense(
        dateIso: String,
        category: String,
        description: String,
        amount: Int
    ): Result<Long> = runCatching {
        if (amount <= 0) error("Invalid amount")
        val now = System.currentTimeMillis()
        dao.insertExpense(
            ExpenseEntity(
                expenseDate = dateIso,
                expenseMonth = DateUtils.extractYearMonth(dateIso),
                expenseYear = DateUtils.extractYear(dateIso),
                category = category,
                description = description.trim(),
                amount = amount,
                isDeleted = false,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateExpense(
        id: Long,
        dateIso: String,
        category: String,
        description: String,
        amount: Int
    ): Result<Unit> = runCatching {
        val old = dao.getExpenseById(id) ?: error("Expense not found")
        val now = System.currentTimeMillis()
        val updated = old.copy(
            expenseDate = dateIso,
            expenseMonth = DateUtils.extractYearMonth(dateIso),
            expenseYear = DateUtils.extractYear(dateIso),
            category = category,
            description = description.trim(),
            amount = amount,
            updatedAt = now
        )
        dao.updateExpense(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                entityType = "EXPENSE",
                actionType = "EDIT",
                recordKey = "EXP #$id",
                summary = "${updated.category} (৳${updated.amount})",
                oldValue = "Date: ${old.expenseDate}, Cat: ${old.category}, Desc: ${old.description}, Amt: ${old.amount}",
                newValue = "Date: ${updated.expenseDate}, Cat: ${updated.category}, Desc: ${updated.description}, Amt: ${updated.amount}",
                timestamp = now
            )
        )
    }

    suspend fun softDeleteExpense(id: Long): Result<Unit> = runCatching {
        val old = dao.getExpenseById(id) ?: error("Expense not found")
        val now = System.currentTimeMillis()
        dao.setExpenseDeleted(id, true, now)
        dao.insertAuditLog(
            AuditLogEntity(
                entityType = "EXPENSE",
                actionType = "DELETE",
                recordKey = "EXP #$id",
                summary = "${old.category} - ${old.description} (৳${old.amount})",
                oldValue = "Date: ${old.expenseDate}, Cat: ${old.category}, Desc: ${old.description}, Amt: ${old.amount}",
                newValue = "DELETED",
                snapshotJson = BackupManager.expenseToJson(old).toString(),
                timestamp = now
            )
        )
    }

    suspend fun restoreDeletedRecord(log: AuditLogEntity): Result<Unit> = runCatching {
        if (log.actionType != "DELETE" || log.isRestored || log.snapshotJson.isBlank()) {
            error("Cannot restore this record.")
        }
        val obj = JSONObject(log.snapshotJson)
        val now = System.currentTimeMillis()
        when (log.entityType) {
            "CUSTOMER" -> {
                val restored = BackupManager.customerFromJson(obj).copy(isDeleted = false, updatedAt = now)
                dao.upsertCustomer(restored)
            }
            "BILL" -> {
                val restored = BackupManager.billFromJson(obj).copy(isDeleted = false, updatedAt = now)
                dao.insertBill(restored)
            }
            "EXPENSE" -> {
                val restored = BackupManager.expenseFromJson(obj).copy(isDeleted = false, updatedAt = now)
                dao.insertExpense(restored)
            }
            else -> error("Unknown entity type")
        }
        dao.markAuditLogRestored(log.id)
        dao.insertAuditLog(
            AuditLogEntity(
                entityType = log.entityType,
                actionType = "RESTORE",
                recordKey = log.recordKey,
                summary = log.summary,
                oldValue = "DELETED",
                newValue = "RESTORED",
                timestamp = now
            )
        )
    }

    suspend fun rescheduleAllReminders() {
        val prefs = preferences.current()
        val schedules = dao.getAllSchedulesRaw()
        schedules.forEach { sched ->
            val newTrigger = DateUtils.computeReminderTriggerMillis(
                sched.reminderDate,
                prefs.reminderHour,
                prefs.reminderMinute
            )
            val updated = sched.copy(triggerAtMillis = newTrigger)
            dao.upsertSchedule(updated)
            if (prefs.notificationsEnabled && updated.isActive && newTrigger > System.currentTimeMillis()) {
                ReminderScheduler.schedule(context, updated)
            } else {
                ReminderScheduler.cancel(context, updated.customerId, updated.requestCode)
            }
        }
    }
}
