package com.example

import android.app.Application
import com.example.data.AppPreferences
import com.example.data.BackupManager
import com.example.data.BillCollectDatabase
import com.example.data.BillCollectRepository
import com.example.notifications.ReminderScheduler

class BillCollectApp : Application() {
    lateinit var database: BillCollectDatabase
        private set
    lateinit var preferences: AppPreferences
        private set
    lateinit var repository: BillCollectRepository
        private set
    lateinit var backupManager: BackupManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = BillCollectDatabase.getInstance(this)
        preferences = AppPreferences(this)
        repository = BillCollectRepository(this, database, preferences)
        backupManager = BackupManager(this, database, preferences)
        ReminderScheduler.ensureNotificationChannel(this)
    }
}
