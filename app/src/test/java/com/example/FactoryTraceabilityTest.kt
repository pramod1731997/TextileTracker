package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.Beam
import com.example.data.Powerloom
import com.example.data.TextileRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FactoryTraceabilityTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: TextileRepository

    @Before
    fun start() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        repository = TextileRepository(db)
    }

    @After
    fun stop() { db.close() }

    private fun beam(id: String, cuts: Int = 2) = Beam(
        id = id,
        beamNumber = id,
        warpingMachineId = "M1",
        beamType = "Cotton",
        status = "CREATED",
        dateString = "11-2026",
        totalCuts = cuts,
        ends = 3200
    )

    @Test
    fun beamMovementLifecycleIsChronologicalAndSurvivesDeletion() = runBlocking {
        repository.insertPowerloom(Powerloom("Unit 1-1", "Unit 1", "1"))
        repository.createBeam(beam("B1"))
        repository.moveBeamToWarehouse("B1", "Gala A", "Raju")
        repository.placeBeamOnLoom("B1", "Unit 1", "1", "Raju")
        repository.unmountBeam("Unit 1-1", "B1")
        repository.deleteBeam("B1")

        val history = repository.getBeamMovementHistory("B1")
        assertEquals(
            listOf("CREATED", "TO_WAREHOUSE", "INSTALLED", "UNMOUNTED", "DELETED"),
            history.map { it.action }
        )
        assertEquals("Gala A", history[1].toLocation)
        assertEquals("Raju", history[1].handledBy)
        assertEquals("Unit 1-1", history[2].toLocation)
        assertEquals("Unit 1-1", history[3].fromLocation)
        assertNull(repository.getBeamById("B1"))
        assertEquals(0, db.takaDao().getTakasListForBeam("B1").size)
    }

    @Test
    fun noMovementLoggedWhenOccupiedLoomRejectsPlacement() = runBlocking {
        repository.insertPowerloom(Powerloom("Unit 1-1", "Unit 1", "1"))
        repository.createBeam(beam("B1"))
        repository.createBeam(beam("B2"))
        repository.placeBeamOnLoom("B1", "Unit 1", "1", null)
        val before = repository.getBeamMovementHistory("B2").size

        try {
            repository.placeBeamOnLoom("B2", "Unit 1", "1", null)
            throw AssertionError("Expected occupied loom rejection")
        } catch (_: IllegalStateException) {
            // expected
        }
        assertEquals(before, repository.getBeamMovementHistory("B2").size)
        assertEquals("B1", db.powerloomDao().getPowerloomById("Unit 1-1")?.activeBeamId)
    }

    @Test
    fun productionRegistrationCorrectionAndReversalKeepBeforeAfter() = runBlocking {
        repository.createBeam(beam("B1", 2))
        val cut = db.takaDao().getTakasListForBeam("B1").first()
        val date = 1794931200000L
        repository.updateTakaOutput(cut.id, 100.0, 10.0, "PRODUCED", date, "COT-001")
        repository.updateTakaOutput(cut.id, 120.0, 11.0, "PRODUCED", date, "COT-001")
        repository.updateTakaOutput(cut.id, 0.0, 0.0, "REMAINING", date)

        val events = repository.getTakaCorrectionHistory(cut.id)
        assertEquals(listOf("REGISTERED", "CORRECTED", "REVERSED"), events.map { it.action })
        assertEquals(100.0, events[1].oldMeter, 0.00001)
        assertEquals(120.0, events[1].newMeter, 0.00001)
        assertEquals("PRODUCED", events[2].oldStatus)
        assertEquals("REMAINING", events[2].newStatus)
        assertEquals("COT-001", events[2].oldTakaNumber)
        assertNull(events[2].newTakaNumber)
    }

    @Test
    fun completingThenReopeningBeamRecordsBothTransitions() = runBlocking {
        repository.createBeam(beam("B1", 1))
        val taka = db.takaDao().getTakasListForBeam("B1").single()
        val date = 1794931200000L
        repository.updateTakaOutput(taka.id, 100.0, 10.0, "PRODUCED", date)
        repository.updateTakaOutput(taka.id, 0.0, 0.0, "REMAINING", date)
        assertEquals(
            listOf("CREATED", "COMPLETED", "REOPENED"),
            repository.getBeamMovementHistory("B1").map { it.action }
        )
        assertEquals("WAREHOUSE", repository.getBeamById("B1")?.status)
    }

    @Test
    fun swappingCutProductionDetailsWritesTwoAuditEntries() = runBlocking {
        repository.createBeam(beam("B1", 3))
        val cuts = db.takaDao().getTakasListForBeam("B1")
        repository.updateTakaOutput(cuts[0].id, 100.0, 10.0, "PRODUCED", 1794931200000L)
        repository.swapCutDetails("B1", 1, 2)
        val first = repository.getTakaCorrectionHistory(cuts[0].id)
        val second = repository.getTakaCorrectionHistory(cuts[1].id)
        assertEquals("SWAPPED", first.last().action)
        assertEquals("SWAPPED", second.last().action)
        assertEquals("PRODUCED", second.last().newStatus)
    }

    @Test
    fun backupRoundTripKeepsMovementAndAuditEvents() = runBlocking {
        repository.insertPowerloom(Powerloom("Unit 1-1", "Unit 1", "1"))
        repository.createBeam(beam("B1", 1))
        val cut = db.takaDao().getTakasListForBeam("B1").single()
        repository.moveBeamToWarehouse("B1", "Gala A", null)
        repository.updateTakaOutput(cut.id, 98.0, 10.0, "PRODUCED", 1794931200000L)
        val before = repository.readBackupSnapshot()
        assertTrue(before.movements.isNotEmpty())
        assertTrue(before.audits.isNotEmpty())

        repository.restoreAllData(
            before.locations, before.machines, before.looms, before.beams,
            before.beamTypes, before.takas, before.prefixes, before.galaRates,
            before.hamalWorkers, before.movements, before.audits
        )

        val after = repository.readBackupSnapshot()
        assertEquals(before.movements, after.movements)
        assertEquals(before.audits, after.audits)
    }

    @Test
    fun restoringLegacyBackupCreatesBaselineNotFakeMovements() = runBlocking {
        repository.createBeam(beam("B1", 1))
        val original = repository.readBackupSnapshot()
        repository.restoreAllData(
            original.locations, original.machines, original.looms,
            original.beams, original.beamTypes, original.takas,
            original.prefixes, original.galaRates, original.hamalWorkers
        )
        val events = repository.getBeamMovementHistory("B1")
        assertEquals(listOf("BASELINE"), events.map { it.action })
        assertTrue(events[0].notes.orEmpty().contains("prior movements unavailable"))
    }

    @Test
    fun correctionAuditSurvivesBeamAndTakaDeletion() = runBlocking {
        repository.createBeam(beam("B1", 2))
        val cut = db.takaDao().getTakasListForBeam("B1").first()
        repository.updateTakaOutput(cut.id, 100.0, 10.0, "PRODUCED", 1794931200000L)
        repository.deleteBeam("B1")
        assertEquals(1, repository.getTakaCorrectionHistory(cut.id).size)
        assertEquals("REGISTERED", repository.getTakaCorrectionHistory(cut.id).first().action)
    }
}
