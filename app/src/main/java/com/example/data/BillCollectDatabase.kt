package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CustomerEntity::class,
        BillEntity::class,
        HandoverAuditEntity::class,
        AuditLogEntity::class,
        ExpenseEntity::class,
        NotificationScheduleEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BillCollectDatabase : RoomDatabase() {
    abstract fun dao(): BillCollectDao

    companion object {
        @Volatile
        private var INSTANCE: BillCollectDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bills ADD COLUMN isPaymentGiven INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): BillCollectDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BillCollectDatabase::class.java,
                    "bill_collect.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
}
