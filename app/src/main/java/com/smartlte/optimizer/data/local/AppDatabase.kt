package com.smartlte.optimizer.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SignalSampleEntity::class,
        SpeedTestEntity::class,
        OptimizationRunEntity::class,
        SpotMeasurementEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): HistoryDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        /** Adds the spot-finder table; existing history is kept. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `spot_measurements` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`sessionId` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`timestampMs` INTEGER NOT NULL, " +
                        "`rsrp` INTEGER, `rsrq` INTEGER, `sinr` INTEGER, " +
                        "`bands` TEXT, `eci` INTEGER, `pci` INTEGER, " +
                        "`downloadMbps` REAL, `uploadMbps` REAL, `pingMs` REAL, `jitterMs` REAL, " +
                        "`bytesUsed` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_spot_measurements_sessionId` " +
                        "ON `spot_measurements` (`sessionId`)"
                )
            }
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "smartlte.db"
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
