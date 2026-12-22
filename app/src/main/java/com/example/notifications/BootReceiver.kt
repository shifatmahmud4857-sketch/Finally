package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppPreferences
import com.example.data.BillCollectDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prefs = AppPreferences(context).current()
                    if (!prefs.notificationsEnabled) return@launch
                    val schedules = BillCollectDatabase.getInstance(context).dao().getAllSchedulesRaw()
                    for (schedule in schedules) {
                        if (schedule.isActive && schedule.triggerAtMillis > System.currentTimeMillis()) {
                            ReminderScheduler.schedule(context, schedule)
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
