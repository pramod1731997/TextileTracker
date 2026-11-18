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
        HamalWorker::class,
        BeamMovement::class,
        TakaAudit::class
    ],
    version = 9,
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
    abstract fun beamMovementDao(): BeamMovementDao
    abstract fun takaAuditDao(): TakaAuditDao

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

        /**
         * Explicit additive migration: retain every factory record and seed one truthful
         * baseline event for beams which existed before movement tracking was installed.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS beam_movements (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "beamId TEXT NOT NULL, beamNumber TEXT NOT NULL, " +
                        "action TEXT NOT NULL, fromLocation TEXT, toLocation TEXT, " +
                        "handledBy TEXT, occurredAt INTEGER NOT NULL, notes TEXT)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_beam_movements_beamId ON beam_movements (beamId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_beam_movements_occurredAt ON beam_movements (occurredAt)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS taka_audit (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "beamId TEXT NOT NULL, takaId TEXT NOT NULL, cutNumber INTEGER NOT NULL, " +
                        "action TEXT NOT NULL, oldStatus TEXT NOT NULL, newStatus TEXT NOT NULL, " +
                        "oldMeter REAL NOT NULL, newMeter REAL NOT NULL, " +
                        "oldWeight REAL NOT NULL, newWeight REAL NOT NULL, " +
                        "oldTakaNumber TEXT, newTakaNumber TEXT, " +
                        "changedAt INTEGER NOT NULL, details TEXT)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_taka_audit_takaId ON taka_audit (takaId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_taka_audit_changedAt ON taka_audit (changedAt)")
                db.execSQL(
                    "INSERT INTO beam_movements " +
                        "(beamId, beamNumber, action, fromLocation, toLocation, handledBy, occurredAt, notes) " +
                        "SELECT id, beamNumber, 'BASELINE', NULL, " +
                        "CASE WHEN status='ON_LOOM' AND unitId IS NOT NULL AND loomNumber IS NOT NULL " +
                        "THEN unitId || '-' || loomNumber " +
                        "WHEN status='WAREHOUSE' THEN COALESCE(warehouseLocation, unitId) " +
                        "ELSE status END, NULL, " +
                        "(CAST(strftime('%s','now') AS INTEGER) * 1000), " +
                        "'Imported at upgrade; earlier movements not recorded' FROM beams"
                )
            }
        }

        /**
         * Additive indexes for production-day queries, TAKA numbering and factory lists.
         * SQLite leaves all existing beam/TAKA records untouched.
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_powerlooms_unitId ON powerlooms (unitId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_beams_status ON beams (status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_beams_createdTime ON beams (createdTime)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_takas_beamId ON takas (beamId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_takas_updateTime ON takas (updateTime)")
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
                .addMigrations(MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                // No destructive fallback: older schemas must migrate explicitly.
                // 'fallbackToDestructiveMigration(false)' still deletes managed tables!
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

