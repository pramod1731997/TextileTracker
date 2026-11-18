package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.Beam
import com.example.data.TextileRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * An actual Room v7->v9 open test. A v9 database is built first to obtain
 * the complete Room schema, then Phase 3 tables and Phase 4 indexes are removed
 * to simulate an older v7 device safely upgrading through both migrations.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase3DatabaseMigrationTest {
    @Test
    fun upgradeFromSevenPreservesBeamsAndCutsAndCreatesBaseline() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val fileName = "phase3_migration_test.db"
        context.deleteDatabase(fileName)
        val original = Room.databaseBuilder(context, AppDatabase::class.java, fileName)
            .addMigrations(AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9)
            .allowMainThreadQueries()
            .build()
        val before = TextileRepository(original)
        before.createBeam(
            Beam(
                id = "B2001", beamNumber = "B2001",
                warpingMachineId = "M1", beamType = "Cotton",
                status = "CREATED", dateString = "11-2026",
                totalCuts = 3, ends = 3500
            )
        )
        assertEquals(3, original.takaDao().getTakasListForBeam("B2001").size)
        original.close()

        // Simulate the pre-Phase-3 database, without modifying legacy data tables.
        context.openOrCreateDatabase(fileName, Context.MODE_PRIVATE, null).use { raw ->
            raw.execSQL("DROP TABLE IF EXISTS beam_movements")
            raw.execSQL("DROP TABLE IF EXISTS taka_audit")
            listOf(
                "index_powerlooms_unitId",
                "index_beams_status",
                "index_beams_createdTime",
                "index_takas_beamId",
                "index_takas_updateTime"
            ).forEach { indexName ->
                raw.execSQL("DROP INDEX IF EXISTS $indexName")
            }
            raw.version = 7
        }

        val upgraded = Room.databaseBuilder(context, AppDatabase::class.java, fileName)
            .addMigrations(AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = TextileRepository(upgraded)
            val beam = repo.getBeamById("B2001")
            assertNotNull("Beam must not be removed during migration", beam)
            assertEquals(3, upgraded.takaDao().getTakasListForBeam("B2001").size)
            val baseline = repo.getBeamMovementHistory("B2001")
            assertEquals(1, baseline.size)
            assertEquals("BASELINE", baseline.single().action)
            assertTrue(baseline.single().notes.orEmpty().contains("earlier movements not recorded"))
        } finally {
            upgraded.close()
            context.deleteDatabase(fileName)
        }
    }
}
