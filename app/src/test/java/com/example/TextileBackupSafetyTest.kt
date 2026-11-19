package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.Beam
import com.example.data.BeamTypeConfig
import com.example.data.GalaRateConfig
import com.example.data.HamalWorker
import com.example.data.Powerloom
import com.example.data.TextileBackupSnapshot
import com.example.data.TextileRepository
import com.example.data.UnitFabricPrefix
import com.example.data.WarpingMachine
import com.example.data.WarehouseLocation
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Never test a destructive import against an installed factory database. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TextileBackupSafetyTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: TextileRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TextileRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun beam(id: String) = Beam(
        id = id,
        beamNumber = id,
        warpingMachineId = "M1",
        beamType = "Cotton",
        status = "CREATED",
        dateString = "11-2026",
        totalCuts = 2,
        ends = 2400
    )

    private suspend fun seed(): TextileBackupSnapshot {
        repository.insertWarehouseLocation(WarehouseLocation("Gala A"))
        repository.insertMachine(WarpingMachine("M1", 1000, 1999))
        repository.insertPowerloom(Powerloom("Unit 1-1", "Unit 1", "1"))
        repository.insertBeamType(BeamTypeConfig("Cotton", "", 2400, 2, 100.0))
        repository.insertPrefix(UnitFabricPrefix("Unit 1", "Cotton", "COT"))
        repository.insertGalaRate(GalaRateConfig("Unit 1", 30.0))
        repository.insertHamalWorker(HamalWorker("Raju"))
        repository.createBeam(beam("B1001"))
        return repository.readBackupSnapshot()
    }

    private suspend fun restore(snapshot: TextileBackupSnapshot) {
        repository.restoreAllData(
            snapshot.locations,
            snapshot.machines,
            snapshot.looms,
            snapshot.beams,
            snapshot.beamTypes,
            snapshot.takas,
            snapshot.prefixes,
            snapshot.galaRates,
            snapshot.hamalWorkers,
            snapshot.movements,
            snapshot.audits
        )
    }

    private suspend fun assertRestoreRejected(snapshot: TextileBackupSnapshot) {
        try {
            restore(snapshot)
        } catch (_: IllegalArgumentException) {
            return
        } catch (_: IllegalStateException) {
            return
        }
        throw AssertionError("Expected invalid backup to be rejected")
    }

    @Test
    fun snapshotIncludesAllFactoryTablesAndOriginalCutRecords() = runBlocking {
        val backup = seed()
        assertEquals(1, backup.locations.size)
        assertEquals(1, backup.machines.size)
        assertEquals(1, backup.looms.size)
        assertEquals(1, backup.beams.size)
        assertEquals(1, backup.beamTypes.size)
        assertEquals(2, backup.takas.size)
        assertEquals(1, backup.prefixes.size)
        assertEquals(1, backup.galaRates.size)
        assertEquals(1, backup.hamalWorkers.size)
        assertNotNull(backup.movements)
        assertNotNull(backup.audits)
    }

    @Test
    fun restoreRoundTripRestoresOriginalRecords() = runBlocking {
        val original = seed()
        repository.moveBeamToWarehouse("B1001", "Gala B", null)
        assertEquals("WAREHOUSE", repository.getBeamById("B1001")?.status)

        restore(original)

        val loaded = repository.readBackupSnapshot()
        assertEquals(original.locations, loaded.locations)
        assertEquals(original.machines, loaded.machines)
        assertEquals(original.looms, loaded.looms)
        assertEquals(original.beams, loaded.beams)
        assertEquals(original.beamTypes, loaded.beamTypes)
        assertEquals(original.takas.toSet(), loaded.takas.toSet())
        assertEquals(original.prefixes, loaded.prefixes)
        assertEquals(original.galaRates, loaded.galaRates)
        assertEquals(original.hamalWorkers, loaded.hamalWorkers)
        assertEquals(original.movements, loaded.movements)
        assertEquals(original.audits, loaded.audits)
    }

    @Test
    fun restoreRoundTripPreservesBeamHistoryAndTakaAudit() = runBlocking {
        val original = seed()
        repository.moveBeamToWarehouse("B1001", "Gala B", null)
        val firstTaka = original.takas.first()
        repository.updateTakaOutput(
            firstTaka.id, 100.5, 11.5, "PRODUCED", System.currentTimeMillis()
        )
        val saved = repository.readBackupSnapshot()
        assertTrue(saved.movements.isNotEmpty())
        assertTrue(saved.audits.isNotEmpty())

        restore(saved)
        val restored = repository.readBackupSnapshot()
        assertEquals(saved.movements, restored.movements)
        assertEquals(saved.audits, restored.audits)
        assertEquals(saved.takas.toSet(), restored.takas.toSet())
        assertEquals(saved.beams, restored.beams)
    }

    @Test
    fun largeFactorySnapshotRestoresAllLoomsCutsAndAuditWithoutLoss() = runBlocking {
        seed()
        // Simulate multiple loom units and months of retained production.
        for (number in 2..90) {
            repository.insertPowerloom(
                Powerloom("Unit 1-$number", "Unit 1", number.toString())
            )
        }
        for (number in 2..121) {
            repository.createBeam(beam("B$number"))
        }
        val cut = db.takaDao().getTakasListForBeam("B2").first()
        repository.updateTakaOutput(
            cut.id, 180.5, 12.2, "PRODUCED",
            System.currentTimeMillis() - 86400000L, "COT-9001"
        )
        val original = repository.readBackupSnapshot()
        assertEquals(90, original.looms.size)
        assertEquals(121, original.beams.size)
        assertEquals(242, original.takas.size)
        assertTrue(original.movements.size >= 121)
        assertTrue(original.audits.isNotEmpty())

        restore(original)
        val verified = repository.readBackupSnapshot()
        assertEquals(original.looms.toSet(), verified.looms.toSet())
        assertEquals(original.beams.toSet(), verified.beams.toSet())
        assertEquals(original.takas.toSet(), verified.takas.toSet())
        assertEquals(original.movements, verified.movements)
        assertEquals(original.audits, verified.audits)
        assertEquals(original.prefixes, verified.prefixes)
        assertEquals("COT-9001", verified.takas.first { it.id == cut.id }.takaNumber)
    }

    @Test
    fun emptyBackupCannotDeleteCurrentData() = runBlocking {
        val original = seed()
        val empty = original.copy(
            locations = emptyList(), machines = emptyList(), looms = emptyList(),
            beams = emptyList(), beamTypes = emptyList(), takas = emptyList(),
            prefixes = emptyList(), galaRates = emptyList(), hamalWorkers = emptyList()
        )
        assertRestoreRejected(empty)
        assertNotNull(repository.getBeamById("B1001"))
        assertEquals(2, db.takaDao().getTakasListForBeam("B1001").size)
    }

    @Test
    fun missingTakasCannotReplaceCurrentDatabase() = runBlocking {
        val snapshot = seed()
        assertRestoreRejected(snapshot.copy(takas = emptyList()))
        assertEquals(snapshot.takas.toSet(), repository.readBackupSnapshot().takas.toSet())
    }

    @Test
    fun duplicateBeamIdsCannotOverwriteCurrentData() = runBlocking {
        val snapshot = seed()
        assertRestoreRejected(snapshot.copy(beams = snapshot.beams + snapshot.beams.first()))
        assertEquals(1, repository.readBackupSnapshot().beams.size)
    }

    @Test
    fun missingBeamReferencedByTakaCannotReplaceCurrentData() = runBlocking {
        val snapshot = seed()
        assertRestoreRejected(snapshot.copy(beams = emptyList()))
        assertNotNull(repository.getBeamById("B1001"))
    }

    @Test
    fun invalidLoomBeamReferenceCannotReplaceCurrentData() = runBlocking {
        val snapshot = seed()
        val damagedLooms = snapshot.looms.map { it.copy(activeBeamId = "MISSING") }
        assertRestoreRejected(snapshot.copy(looms = damagedLooms))
        assertNull(db.powerloomDao().getPowerloomById("Unit 1-1")?.activeBeamId)
    }

    @Test
    fun duplicateTakaCutNumbersCannotReplaceCurrentData() = runBlocking {
        val snapshot = seed()
        val firstCut = snapshot.takas.first()
        val damaged = snapshot.takas.map { it.copy(cutNumber = firstCut.cutNumber) }
        assertRestoreRejected(snapshot.copy(takas = damaged))
        assertEquals(2, db.takaDao().getTakasListForBeam("B1001").size)
    }
}
