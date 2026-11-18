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
 * The v8 -> v9 migration must add query-performance indexes only.
 * All user beams, TAKAs and movement history must survive the schema upgrade.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase4DatabaseMigrationTest {
    @Test
    fun upgradeFromEightKeepsProductionRecordsAndAddsIndexes() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "phase4_schema_upgrade.db"
        context.deleteDatabase(name)

        val original = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9)
            .allowMainThreadQueries().build()
        val repo = TextileRepository(original)
        repo.createBeam(
            Beam(
                id = "B4001", beamNumber = "B4001",
                warpingMachineId = "M1", beamType = "Cotton",
                status = "CREATED", dateString = "11-2026",
                totalCuts = 2, ends = 3000
            )
        )
        assertEquals(2, original.takaDao().getTakasListForBeam("B4001").size)
        assertTrue(repo.getBeamMovementHistory("B4001").isNotEmpty())
        original.close()

        // Construct the previous v8 schema by removing ONLY the five new v9 indexes.
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { raw ->
            listOf(
                "index_powerlooms_unitId",
                "index_beams_status",
                "index_beams_createdTime",
                "index_takas_beamId",
                "index_takas_updateTime"
            ).forEach { indexName -> raw.execSQL("DROP INDEX IF EXISTS $indexName") }
            raw.version = 8
        }

        val upgraded = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9)
            .allowMainThreadQueries().build()
        try {
            val verified = TextileRepository(upgraded)
            assertNotNull(verified.getBeamById("B4001"))
            assertEquals(2, upgraded.takaDao().getTakasListForBeam("B4001").size)
            assertEquals("CREATED", verified.getBeamMovementHistory("B4001").single().action)

            val indexNames = mutableSetOf<String>()
            upgraded.openHelper.readableDatabase.query(
                "SELECT name FROM sqlite_master WHERE type='index'"
            ).use { cursor ->
                while (cursor.moveToNext()) indexNames.add(cursor.getString(0))
            }
            assertTrue(indexNames.containsAll(setOf(
                "index_powerlooms_unitId", "index_beams_status",
                "index_beams_createdTime", "index_takas_beamId",
                "index_takas_updateTime"
            )))
        } finally {
            upgraded.close()
            context.deleteDatabase(name)
        }
    }
}
