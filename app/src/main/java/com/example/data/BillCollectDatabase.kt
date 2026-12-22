package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CustomerEntity::class,
        BillEntity::class,
        HandoverAuditEntity::class,
        AuditLogEntity::class,
        ExpenseEntity::class,
        NotificationScheduleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BillCollectDatabase : RoomDatabase() {
    abstract fun dao(): BillCollectDao

    companion object {
        @Volatile
        private var INSTANCE: BillCollectDatabase? = null

        fun getInstance(context: Context): BillCollectDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BillCollectDatabase::class.java,
                    "bill_collect.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
