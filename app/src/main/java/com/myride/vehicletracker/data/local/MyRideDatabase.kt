package com.myride.vehicletracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [VehicleEntity::class, VehicleRecord::class, ReminderEntity::class],
    version = 4,
    exportSchema = false
)
abstract class MyRideDatabase : RoomDatabase() {
    abstract fun vehicles(): VehicleDao
    abstract fun records(): RecordDao
    abstract fun reminders(): ReminderDao

    companion object {
        @Volatile
        private var INSTANCE: MyRideDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vehicle_records ADD COLUMN title TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vehicle_records ADD COLUMN place TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vehicle_records ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'UPI'")
                db.execSQL("ALTER TABLE vehicle_records ADD COLUMN isFullTank INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE vehicle_records ADD COLUMN missedPrevious INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE vehicle_records ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE vehicle_records ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 1")

                createSupportingTablesV2(db)
                migrateLegacyVehiclesIfReferenced(db)
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vehicles ADD COLUMN vehicleType TEXT NOT NULL DEFAULT 'CAR'")
                db.execSQL("ALTER TABLE vehicles ADD COLUMN imagePath TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vehicle_records ADD COLUMN invoicePath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vehicle_records ADD COLUMN invoiceName TEXT NOT NULL DEFAULT ''")
            }
        }

        private fun createSupportingTablesV2(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS vehicles (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    makeModel TEXT NOT NULL,
                    year INTEGER NOT NULL,
                    fuelType TEXT NOT NULL,
                    tankOrBatteryCapacity REAL NOT NULL,
                    licensePlate TEXT NOT NULL,
                    initialOdometerKm REAL NOT NULL,
                    isDeleted INTEGER NOT NULL,
                    syncPending INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS reminders (
                    id TEXT NOT NULL PRIMARY KEY,
                    vehicleId TEXT NOT NULL,
                    title TEXT NOT NULL,
                    category TEXT NOT NULL,
                    dueOdometerKm REAL,
                    intervalKm REAL,
                    dueDate TEXT,
                    intervalMonths INTEGER,
                    estimatedCost REAL NOT NULL,
                    notes TEXT NOT NULL,
                    isCompleted INTEGER NOT NULL,
                    lastCompletedDate TEXT,
                    lastCompletedOdometerKm REAL,
                    isDeleted INTEGER NOT NULL,
                    syncPending INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }

        private fun migrateLegacyVehiclesIfReferenced(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            db.execSQL(
                """
                INSERT OR IGNORE INTO vehicles (
                    id, name, makeModel, year, fuelType, tankOrBatteryCapacity,
                    licensePlate, initialOdometerKm, isDeleted, syncPending, updatedAt
                )
                SELECT 'gixxer', 'Gixxer SF FI', 'Suzuki Gixxer SF FI', 2018, 'PETROL',
                    12.0, '', 0.0, 0, 1, $now
                WHERE EXISTS (SELECT 1 FROM vehicle_records WHERE vehicleId = 'gixxer')
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO vehicles (
                    id, name, makeModel, year, fuelType, tankOrBatteryCapacity,
                    licensePlate, initialOdometerKm, isDeleted, syncPending, updatedAt
                )
                SELECT 'vida', 'Vida VX2 Plus', 'Vida VX2 Plus', 2025, 'ELECTRIC',
                    3.4, '', 0.0, 0, 1, $now
                WHERE EXISTS (SELECT 1 FROM vehicle_records WHERE vehicleId = 'vida')
                """.trimIndent()
            )
        }

        fun get(context: Context): MyRideDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MyRideDatabase::class.java,
                    "myride.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
