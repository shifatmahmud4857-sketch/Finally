package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.AppConstants
import com.example.data.NotificationScheduleEntity

object ReminderScheduler {

    const val EXTRA_CUSTOMER_ID = "extra_customer_id"
    const val EXTRA_CUSTOMER_NAME = "extra_customer_name"
    const val EXTRA_ADDRESS = "extra_address"
    const val EXTRA_BILL_AMOUNT = "extra_bill_amount"
    const val EXTRA_NEXT_BILL_DATE = "extra_next_bill_date"
    const val EXTRA_REQUEST_CODE = "extra_request_code"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                AppConstants.NOTIFICATION_CHANNEL_ID,
                AppConstants.NOTIFICATION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Monthly WiFi/ISP bill collection reminders one day before next bill date."
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun requestCodeFor(customerId: String): Int {
        return (customerId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1000)
    }

    fun schedule(context: Context, schedule: NotificationScheduleEntity) {
        if (!schedule.isActive) {
            cancel(context, schedule.customerId, schedule.requestCode)
            return
        }
        ensureNotificationChannel(context)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_CUSTOMER_ID, schedule.customerId)
            putExtra(EXTRA_CUSTOMER_NAME, schedule.customerName)
            putExtra(EXTRA_ADDRESS, schedule.address)
            putExtra(EXTRA_BILL_AMOUNT, schedule.monthlyBillAmount)
            putExtra(EXTRA_NEXT_BILL_DATE, schedule.nextBillDate)
            putExtra(EXTRA_REQUEST_CODE, schedule.requestCode)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            schedule.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAt = schedule.triggerAtMillis
        if (triggerAt <= System.currentTimeMillis()) {
            // If calculated reminder time is already in the past, skip scheduling until next bill
            return
        }

        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        } catch (_: SecurityException) {
            // Fallback safe alarm
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context, customerId: String, requestCode: Int = requestCodeFor(customerId)) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun sendTestNotification(context: Context, isBengali: Boolean) {
        ensureNotificationChannel(context)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_CUSTOMER_ID, "DI-001")
            putExtra(EXTRA_CUSTOMER_NAME, if (isBengali) "টেস্ট গ্রাহক" else "Test Customer")
            putExtra(EXTRA_ADDRESS, AppConstants.FIXED_AREAS.first())
            putExtra(EXTRA_BILL_AMOUNT, 700)
            putExtra(EXTRA_NEXT_BILL_DATE, com.example.util.DateUtils.todayIso())
            putExtra(EXTRA_REQUEST_CODE, 999999)
        }
        context.sendBroadcast(intent)
    }
}
