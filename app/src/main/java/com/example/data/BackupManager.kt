package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.example.notifications.ReminderScheduler
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class BackupManager(
    private val context: Context,
    private val database: BillCollectDatabase,
    private val preferences: AppPreferences
) {
    private val dao = database.dao()

    suspend fun buildBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", AppConstants.APP_NAME)
        root.put("version", AppConstants.APP_VERSION)
        root.put("backupVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("exportedDate", DateUtils.todayIso())

        // Customers
        val customersArr = JSONArray()
        dao.getAllCustomersRaw().forEach { c ->
            customersArr.put(customerToJson(c))
        }
        root.put("customers", customersArr)

        // Bills
        val billsArr = JSONArray()
        dao.getAllBillsRaw().forEach { b ->
            billsArr.put(billToJson(b))
        }
        root.put("bills", billsArr)

        // Handover audits
        val handoverArr = JSONArray()
        dao.getAllHandoverAuditsRaw().forEach { h ->
            handoverArr.put(JSONObject().apply {
                put("id", h.id)
                put("billId", h.billId)
                put("customerId", h.customerId)
                put("customerName", h.customerName)
                put("collectionDate", h.collectionDate)
                put("billAmount", h.billAmount)
                put("oldStatus", h.oldStatus)
                put("newStatus", h.newStatus)
                put("changedAt", h.changedAt)
            })
        }
        root.put("handoverAudits", handoverArr)

        // Audit logs
        val logsArr = JSONArray()
        dao.getAllAuditLogsRaw().forEach { l ->
            logsArr.put(JSONObject().apply {
                put("id", l.id)
                put("entityType", l.entityType)
                put("actionType", l.actionType)
                put("recordKey", l.recordKey)
                put("summary", l.summary)
                put("oldValue", l.oldValue)
                put("newValue", l.newValue)
                put("snapshotJson", l.snapshotJson)
                put("isRestored", l.isRestored)
                put("timestamp", l.timestamp)
            })
        }
        root.put("auditLogs", logsArr)

        // Expenses
        val expArr = JSONArray()
        dao.getAllExpensesRaw().forEach { e ->
            expArr.put(expenseToJson(e))
        }
        root.put("expenses", expArr)

        // Notification schedules
        val schedArr = JSONArray()
        dao.getAllSchedulesRaw().forEach { s ->
            schedArr.put(JSONObject().apply {
                put("customerId", s.customerId)
                put("customerName", s.customerName)
                put("address", s.address)
                put("monthlyBillAmount", s.monthlyBillAmount)
                put("lastBillDate", s.lastBillDate)
                put("nextBillDate", s.nextBillDate)
                put("reminderDate", s.reminderDate)
                put("triggerAtMillis", s.triggerAtMillis)
                put("requestCode", s.requestCode)
                put("isActive", s.isActive)
            })
        }
        root.put("notificationSchedules", schedArr)

        // Settings
        root.put("settings", preferences.exportToJson())

        root.toString(2)
    }

    suspend fun writeBackupToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = buildBackupJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open destination file.")
        }
    }

    suspend fun shareBackup(): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val json = buildBackupJson()
            val dir = File(context.cacheDir, "backups").apply { mkdirs() }
            val file = File(dir, "BillCollect_Backup_${DateUtils.todayIso()}.json")
            file.writeText(json, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Bill Collect Backup (${DateUtils.todayIso()})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    suspend fun restoreFromUri(uri: Uri): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            } ?: error("Unable to read backup file.")
            restoreFromJson(raw)
        }
    }

    suspend fun restoreFromJson(rawJson: String): RestoreSummary = withContext(Dispatchers.IO) {
        val root = JSONObject(rawJson)
        if (!root.has("customers") || !root.has("bills")) {
            error("Invalid Bill Collect backup file.")
        }

        val customers = mutableListOf<CustomerEntity>()
        val customersArr = root.getJSONArray("customers")
        for (i in 0 until customersArr.length()) {
            customers.add(customerFromJson(customersArr.getJSONObject(i)))
        }

        val bills = mutableListOf<BillEntity>()
        val billsArr = root.getJSONArray("bills")
        for (i in 0 until billsArr.length()) {
            bills.add(billFromJson(billsArr.getJSONObject(i)))
        }

        val audits = mutableListOf<HandoverAuditEntity>()
        val auditsArr = root.optJSONArray("handoverAudits") ?: JSONArray()
        for (i in 0 until auditsArr.length()) {
            val o = auditsArr.getJSONObject(i)
            audits.add(
                HandoverAuditEntity(
                    id = o.optLong("id", 0),
                    billId = o.optLong("billId", 0),
                    customerId = o.optString("customerId"),
                    customerName = o.optString("customerName"),
                    collectionDate = o.optString("collectionDate"),
                    billAmount = o.optInt("billAmount", 0),
                    oldStatus = o.optBoolean("oldStatus", false),
                    newStatus = o.optBoolean("newStatus", false),
                    changedAt = o.optLong("changedAt", System.currentTimeMillis())
                )
            )
        }

        val logs = mutableListOf<AuditLogEntity>()
        val logsArr = root.optJSONArray("auditLogs") ?: JSONArray()
        for (i in 0 until logsArr.length()) {
            val o = logsArr.getJSONObject(i)
            logs.add(
                AuditLogEntity(
                    id = o.optLong("id", 0),
                    entityType = o.optString("entityType"),
                    actionType = o.optString("actionType"),
                    recordKey = o.optString("recordKey"),
                    summary = o.optString("summary"),
                    oldValue = o.optString("oldValue"),
                    newValue = o.optString("newValue"),
                    snapshotJson = o.optString("snapshotJson"),
                    isRestored = o.optBoolean("isRestored", false),
                    timestamp = o.optLong("timestamp", System.currentTimeMillis())
                )
            )
        }

        val expenses = mutableListOf<ExpenseEntity>()
        val expArr = root.optJSONArray("expenses") ?: JSONArray()
        for (i in 0 until expArr.length()) {
            expenses.add(expenseFromJson(expArr.getJSONObject(i)))
        }

        val schedules = mutableListOf<NotificationScheduleEntity>()
        val schedArr = root.optJSONArray("notificationSchedules") ?: JSONArray()
        for (i in 0 until schedArr.length()) {
            val o = schedArr.getJSONObject(i)
            schedules.add(
                NotificationScheduleEntity(
                    customerId = o.getString("customerId"),
                    customerName = o.optString("customerName"),
                    address = o.optString("address"),
                    monthlyBillAmount = o.optInt("monthlyBillAmount", 0),
                    lastBillDate = o.optString("lastBillDate"),
                    nextBillDate = o.optString("nextBillDate"),
                    reminderDate = o.optString("reminderDate"),
                    triggerAtMillis = o.optLong("triggerAtMillis", 0L),
                    requestCode = o.optInt("requestCode", ReminderScheduler.requestCodeFor(o.getString("customerId"))),
                    isActive = o.optBoolean("isActive", true)
                )
            )
        }

        database.withTransaction {
            dao.clearCustomers()
            dao.clearBills()
            dao.clearHandoverAudits()
            dao.clearAuditLogs()
            dao.clearExpenses()
            dao.clearSchedules()

            customers.forEach { dao.upsertCustomer(it) }
            bills.forEach { dao.insertBill(it) }
            audits.forEach { dao.insertHandoverAudit(it) }
            logs.forEach { dao.insertAuditLog(it) }
            expenses.forEach { dao.insertExpense(it) }
            schedules.forEach { dao.upsertSchedule(it) }
        }

        root.optJSONObject("settings")?.let { preferences.importFromJson(it) }

        val prefs = preferences.current()
        if (prefs.notificationsEnabled) {
            schedules.forEach {
                if (it.isActive && it.triggerAtMillis > System.currentTimeMillis()) {
                    ReminderScheduler.schedule(context, it)
                }
            }
        }

        RestoreSummary(
            customersCount = customers.size,
            billsCount = bills.size,
            expensesCount = expenses.size
        )
    }

    data class RestoreSummary(
        val customersCount: Int,
        val billsCount: Int,
        val expensesCount: Int
    )

    companion object {
        fun customerToJson(c: CustomerEntity): JSONObject = JSONObject().apply {
            put("customerId", c.customerId)
            put("name", c.name)
            put("address", c.address)
            put("monthlyBillAmount", c.monthlyBillAmount)
            put("isDeleted", c.isDeleted)
            put("createdAt", c.createdAt)
            put("updatedAt", c.updatedAt)
        }

        fun customerFromJson(o: JSONObject): CustomerEntity = CustomerEntity(
            customerId = o.getString("customerId"),
            name = o.optString("name"),
            address = o.optString("address"),
            monthlyBillAmount = o.optInt("monthlyBillAmount", 600),
            isDeleted = o.optBoolean("isDeleted", false),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
        )

        fun billToJson(b: BillEntity): JSONObject = JSONObject().apply {
            put("id", b.id)
            put("customerId", b.customerId)
            put("customerName", b.customerName)
            put("address", b.address)
            put("billAmount", b.billAmount)
            put("collectionDate", b.collectionDate)
            put("collectionMonth", b.collectionMonth)
            put("collectionYear", b.collectionYear)
            put("collectionTime", b.collectionTime)
            put("isHandedOver", b.isHandedOver)
            if (b.handoverUpdatedAt != null) put("handoverUpdatedAt", b.handoverUpdatedAt)
            put("isPaymentGiven", b.isPaymentGiven)
            put("isDeleted", b.isDeleted)
            put("createdAt", b.createdAt)
            put("updatedAt", b.updatedAt)
        }

        fun billFromJson(o: JSONObject): BillEntity = BillEntity(
            id = o.optLong("id", 0),
            customerId = o.getString("customerId"),
            customerName = o.optString("customerName"),
            address = o.optString("address"),
            billAmount = o.optInt("billAmount", 0),
            collectionDate = o.optString("collectionDate"),
            collectionMonth = o.optString("collectionMonth"),
            collectionYear = o.optString("collectionYear"),
            collectionTime = o.optString("collectionTime"),
            isHandedOver = o.optBoolean("isHandedOver", false),
            handoverUpdatedAt = if (o.has("handoverUpdatedAt") && !o.isNull("handoverUpdatedAt")) {
                o.optLong("handoverUpdatedAt")
            } else null,
            isPaymentGiven = o.optBoolean("isPaymentGiven", false),
            isDeleted = o.optBoolean("isDeleted", false),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
        )

        fun expenseToJson(e: ExpenseEntity): JSONObject = JSONObject().apply {
            put("id", e.id)
            put("expenseDate", e.expenseDate)
            put("expenseMonth", e.expenseMonth)
            put("expenseYear", e.expenseYear)
            put("category", e.category)
            put("description", e.description)
            put("amount", e.amount)
            put("isDeleted", e.isDeleted)
            put("createdAt", e.createdAt)
            put("updatedAt", e.updatedAt)
        }

        fun expenseFromJson(o: JSONObject): ExpenseEntity = ExpenseEntity(
            id = o.optLong("id", 0),
            expenseDate = o.optString("expenseDate"),
            expenseMonth = o.optString("expenseMonth"),
            expenseYear = o.optString("expenseYear"),
            category = o.optString("category"),
            description = o.optString("description"),
            amount = o.optInt("amount", 0),
            isDeleted = o.optBoolean("isDeleted", false),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
        )
    }
}
