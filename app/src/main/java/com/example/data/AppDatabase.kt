package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WarpingMachine::class,
        Powerloom::class,
        Beam::class,
        Taka::class,
        WarehouseLocation::class,
        BeamTypeConfig::class,
        UnitFabricPrefix::class,
        GalaRateConfig::class,
        HamalWorker::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun warpingMachineDao(): WarpingMachineDao
    abstract fun powerloomDao(): PowerloomDao
    abstract fun beamDao(): BeamDao
    abstract fun takaDao(): TakaDao
    abstract fun warehouseLocationDao(): WarehouseLocationDao
    abstract fun beamTypeConfigDao(): BeamTypeConfigDao
    abstract fun unitFabricPrefixDao(): UnitFabricPrefixDao
    abstract fun galaRateConfigDao(): GalaRateConfigDao
    abstract fun hamalWorkerDao(): HamalWorkerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE beams ADD COLUMN operatorName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE beams ADD COLUMN operatorShares TEXT")
                db.execSQL("ALTER TABLE beams ADD COLUMN hamalRate REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE beams ADD COLUMN transportTime INTEGER")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS gala_rates (" +
                        "galaName TEXT NOT NULL PRIMARY KEY, " +
                        "hamalRate REAL NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS hamal_workers (" +
                        "name TEXT NOT NULL PRIMARY KEY)"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "textile_tracker_database"
                )
                .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(MIGRATION_6_7)
                // No destructive fallback: older schemas must migrate explicitly.
                // 'fallbackToDestructiveMigration(false)' still deletes managed tables!
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

