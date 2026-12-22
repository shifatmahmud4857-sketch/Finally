package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppConstants
import com.example.data.AppPreferences
import com.example.data.BillCollectDatabase
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = AppPreferences(context).current()
                if (!prefs.notificationsEnabled) return@launch

                val customerId = intent.getStringExtra(ReminderScheduler.EXTRA_CUSTOMER_ID) ?: return@launch
                val customerName = intent.getStringExtra(ReminderScheduler.EXTRA_CUSTOMER_NAME).orEmpty()
                val address = intent.getStringExtra(ReminderScheduler.EXTRA_ADDRESS).orEmpty()
                val amount = intent.getIntExtra(ReminderScheduler.EXTRA_BILL_AMOUNT, 0)
                val nextBillDate = intent.getStringExtra(ReminderScheduler.EXTRA_NEXT_BILL_DATE).orEmpty()
                val reqCode = intent.getIntExtra(
                    ReminderScheduler.EXTRA_REQUEST_CODE,
                    ReminderScheduler.requestCodeFor(customerId)
                )

                val isBn = prefs.languageCode == "bn"
                ReminderScheduler.ensureNotificationChannel(context)

                val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED

                if (hasPermission) {
                    val openIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val openPending = PendingIntent.getActivity(
                        context,
                        reqCode,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val displayDate = DateUtils.formatDisplayDate(nextBillDate, isBn)
                    val title = if (isBn) {
                        "বিল রিমাইন্ডার: $customerId - $customerName"
                    } else {
                        "Bill Reminder: $customerId - $customerName"
                    }
                    val body = if (isBn) {
                        "এলাকা: $address | বিল: ${DateUtils.formatMoney(amount, true)} | সম্ভাব্য তারিখ: $displayDate"
                    } else {
                        "Area: $address | Bill: ${DateUtils.formatMoney(amount, false)} | Next Date: $displayDate"
                    }

                    val notification = NotificationCompat.Builder(context, AppConstants.NOTIFICATION_CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(title)
                        .setContentText(body)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setContentIntent(openPending)
                        .build()

                    NotificationManagerCompat.from(context).notify(reqCode, notification)
                }

                // Automatically roll schedule forward to next month so every month reminds again
                if (reqCode != 999999) {
                    val dao = BillCollectDatabase.getInstance(context).dao()
                    val existing = dao.getScheduleByCustomerId(customerId)
                    if (existing != null && existing.isActive) {
                        val nextBillRoll = DateUtils.computeNextExpectedBillDate(existing.nextBillDate)
                        val nextReminderDate = DateUtils.computeReminderDate(existing.nextBillDate)
                        val triggerMs = DateUtils.computeReminderTriggerMillis(
                            nextReminderDate,
                            prefs.reminderHour,
                            prefs.reminderMinute
                        )
                        val rolled = existing.copy(
                            nextBillDate = nextBillRoll,
                            reminderDate = nextReminderDate,
                            triggerAtMillis = triggerMs
                        )
                        dao.upsertSchedule(rolled)
                        ReminderScheduler.schedule(context, rolled)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
