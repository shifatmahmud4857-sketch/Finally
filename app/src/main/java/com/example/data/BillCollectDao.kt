package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BillCollectDao {
    // --- Customers ---
    @Query("SELECT * FROM customers WHERE isDeleted = 0 ORDER BY customerId ASC")
    fun observeActiveCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY customerId ASC")
    suspend fun getAllCustomersRaw(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE customerId = :customerId LIMIT 1")
    suspend fun getCustomerById(customerId: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE customerId = :customerId AND isDeleted = 0 LIMIT 1")
    suspend fun getActiveCustomerById(customerId: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomerStrict(customer: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("UPDATE customers SET isDeleted = :deleted, updatedAt = :timestamp WHERE customerId = :customerId")
    suspend fun setCustomerDeleted(customerId: String, deleted: Boolean, timestamp: Long)

    // --- Bills ---
    @Query("SELECT * FROM bills WHERE isDeleted = 0 ORDER BY collectionDate DESC, createdAt DESC")
    fun observeActiveBills(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills ORDER BY collectionDate DESC, createdAt DESC")
    suspend fun getAllBillsRaw(): List<BillEntity>

    @Query("SELECT * FROM bills WHERE id = :billId LIMIT 1")
    suspend fun getBillById(billId: Long): BillEntity?

    @Query("SELECT * FROM bills WHERE customerId = :customerId AND isDeleted = 0 ORDER BY collectionDate DESC, createdAt DESC")
    fun observeBillsForCustomer(customerId: String): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE customerId = :customerId AND isDeleted = 0 ORDER BY collectionDate DESC, createdAt DESC")
    suspend fun getBillsForCustomer(customerId: String): List<BillEntity>

    @Query("SELECT * FROM bills WHERE collectionDate = :date AND isDeleted = 0 ORDER BY createdAt DESC")
    fun observeBillsForDate(date: String): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE collectionMonth = :month AND isDeleted = 0 ORDER BY collectionDate DESC, createdAt DESC")
    suspend fun getBillsForMonth(month: String): List<BillEntity>

    @Query("SELECT * FROM bills WHERE collectionYear = :year AND isDeleted = 0 ORDER BY collectionDate DESC, createdAt DESC")
    suspend fun getBillsForYear(year: String): List<BillEntity>

    @Query("SELECT COUNT(*) FROM bills WHERE customerId = :customerId AND collectionDate = :date AND isDeleted = 0")
    suspend fun countBillsForCustomerOnDate(customerId: String, date: String): Int

    @Query("SELECT COUNT(*) FROM bills WHERE customerId = :customerId AND collectionMonth = :month AND isDeleted = 0")
    suspend fun countBillsForCustomerInMonth(customerId: String, month: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillEntity): Long

    @Update
    suspend fun updateBill(bill: BillEntity)

    @Query("UPDATE bills SET isHandedOver = :handedOver, handoverUpdatedAt = :updatedAt, updatedAt = :updatedAt WHERE id = :billId")
    suspend fun updateBillHandover(billId: Long, handedOver: Boolean, updatedAt: Long)

    @Query("UPDATE bills SET isDeleted = :deleted, updatedAt = :timestamp WHERE id = :billId")
    suspend fun setBillDeleted(billId: Long, deleted: Boolean, timestamp: Long)

    // --- Handover Audit ---
    @Query("SELECT * FROM handover_audit ORDER BY changedAt DESC")
    fun observeHandoverAudits(): Flow<List<HandoverAuditEntity>>

    @Query("SELECT * FROM handover_audit WHERE collectionDate = :date ORDER BY changedAt DESC")
    fun observeHandoverAuditsForDate(date: String): Flow<List<HandoverAuditEntity>>

    @Query("SELECT * FROM handover_audit ORDER BY changedAt DESC")
    suspend fun getAllHandoverAuditsRaw(): List<HandoverAuditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHandoverAudit(audit: HandoverAuditEntity): Long

    // --- Edit & Delete Audit Log ---
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    suspend fun getAllAuditLogsRaw(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity): Long

    @Query("UPDATE audit_logs SET isRestored = 1 WHERE id = :logId")
    suspend fun markAuditLogRestored(logId: Long)

    // --- Expenses ---
    @Query("SELECT * FROM expenses WHERE isDeleted = 0 ORDER BY expenseDate DESC, createdAt DESC")
    fun observeActiveExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC, createdAt DESC")
    suspend fun getAllExpensesRaw(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: Long): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("UPDATE expenses SET isDeleted = :deleted, updatedAt = :timestamp WHERE id = :id")
    suspend fun setExpenseDeleted(id: Long, deleted: Boolean, timestamp: Long)

    // --- Notification Schedules ---
    @Query("SELECT * FROM notification_schedules WHERE isActive = 1 ORDER BY triggerAtMillis ASC")
    fun observeActiveSchedules(): Flow<List<NotificationScheduleEntity>>

    @Query("SELECT * FROM notification_schedules ORDER BY triggerAtMillis ASC")
    suspend fun getAllSchedulesRaw(): List<NotificationScheduleEntity>

    @Query("SELECT * FROM notification_schedules WHERE customerId = :customerId LIMIT 1")
    suspend fun getScheduleByCustomerId(customerId: String): NotificationScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(schedule: NotificationScheduleEntity)

    @Query("DELETE FROM notification_schedules WHERE customerId = :customerId")
    suspend fun deleteSchedule(customerId: String)

    // --- Backup Clear Operations ---
    @Query("DELETE FROM customers")
    suspend fun clearCustomers()

    @Query("DELETE FROM bills")
    suspend fun clearBills()

    @Query("DELETE FROM handover_audit")
    suspend fun clearHandoverAudits()

    @Query("DELETE FROM audit_logs")
    suspend fun clearAuditLogs()

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    @Query("DELETE FROM notification_schedules")
    suspend fun clearSchedules()
}
