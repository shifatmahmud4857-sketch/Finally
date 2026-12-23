package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "customers",
    indices = [Index(value = ["customerId"], unique = true)]
)
data class CustomerEntity(
    @PrimaryKey val customerId: String,
    val name: String,
    val address: String,
    val monthlyBillAmount: Int,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bills",
    indices = [
        Index(value = ["customerId"]),
        Index(value = ["collectionDate"]),
        Index(value = ["collectionMonth"]),
        Index(value = ["collectionYear"])
    ]
)
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: String,
    val customerName: String,
    val address: String,
    val billAmount: Int,
    val collectionDate: String,
    val collectionMonth: String,
    val collectionYear: String,
    val collectionTime: String,
    val isHandedOver: Boolean = false,
    val handoverUpdatedAt: Long? = null,
    val isPaymentGiven: Boolean = false,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "handover_audit",
    indices = [Index(value = ["billId"]), Index(value = ["collectionDate"])]
)
data class HandoverAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billId: Long,
    val customerId: String,
    val customerName: String,
    val collectionDate: String,
    val billAmount: Int,
    val oldStatus: Boolean,
    val newStatus: Boolean,
    val changedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["entityType"]), Index(value = ["timestamp"])]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,   // CUSTOMER | BILL | EXPENSE
    val actionType: String,   // EDIT | DELETE | RESTORE
    val recordKey: String,    // DI-001 or bill id / expense id
    val summary: String,
    val oldValue: String,
    val newValue: String,
    val snapshotJson: String = "",
    val isRestored: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["expenseDate"]), Index(value = ["expenseMonth"])]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expenseDate: String,
    val expenseMonth: String,
    val expenseYear: String,
    val category: String,
    val description: String,
    val amount: Int,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notification_schedules")
data class NotificationScheduleEntity(
    @PrimaryKey val customerId: String,
    val customerName: String,
    val address: String,
    val monthlyBillAmount: Int,
    val lastBillDate: String,
    val nextBillDate: String,
    val reminderDate: String,
    val triggerAtMillis: Long,
    val requestCode: Int,
    val isActive: Boolean = true
)
