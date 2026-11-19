package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.Beam
import com.example.data.Powerloom
import com.example.data.TextileRepository
import kotlinx.coroutines.flow.first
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

/**
 * Regression tests for production-record integrity.
 * Uses the real Room DAOs and a disposable, in-memory database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TextileRepositoryIntegrityTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: TextileRepository
    private val productionDate = 1784304000000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TextileRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun beam(id: String, cuts: Int = 2) = Beam(
        id = id,
        beamNumber = id,
        warpingMachineId = "M1",
        beamType = "Cotton",
        status = "CREATED",
        dateString = "07-2026",
        totalCuts = cuts,
        ends = 4000
    )

    private suspend fun addLoom(number: String = "1") {
        repository.insertPowerloom(Powerloom("Unit 1-" + number, "Unit 1", number))
    }

    private suspend fun expectRejected(action: suspend () -> Unit) {
        try {
            action()
        } catch (_: IllegalArgumentException) {
            return
        } catch (_: IllegalStateException) {
            return
        }
        throw AssertionError("Expected invalid operation to be rejected.")
    }

    @Test
    fun occupiedLoomCannotBeOverwritten() = runBlocking {
        addLoom()
        repository.createBeam(beam("B1"))
        repository.createBeam(beam("B2"))
        repository.placeBeamOnLoom("B1", "Unit 1", "1", null)

        expectRejected { repository.placeBeamOnLoom("B2", "Unit 1", "1", null) }

        assertEquals("B1", database.powerloomDao().getPowerloomById("Unit 1-1")?.activeBeamId)
        assertEquals("ON_LOOM", repository.getBeamById("B1")?.status)
        assertEquals("CREATED", repository.getBeamById("B2")?.status)
    }

    @Test
    fun duplicateLoomInsertionDoesNotEraseAnActiveAssignment() = runBlocking {
        addLoom()
        repository.createBeam(beam("B1"))
        repository.placeBeamOnLoom("B1", "Unit 1", "1", null)

        addLoom()

        assertEquals("B1", database.powerloomDao().getPowerloomById("Unit 1-1")?.activeBeamId)
    }

    @Test
    fun movingInstalledBeamToWarehouseFreesItsLoom() = runBlocking {
        addLoom()
        repository.createBeam(beam("B1"))
        repository.placeBeamOnLoom("B1", "Unit 1", "1", null)
        repository.moveBeamToWarehouse("B1", "Unit 2", null)

        val moved = repository.getBeamById("B1")!!
        assertEquals("WAREHOUSE", moved.status)
        assertEquals("Unit 2", moved.unitId)
        assertNull(moved.loomNumber)
        assertNull(database.powerloomDao().getPowerloomById("Unit 1-1")?.activeBeamId)
    }

    @Test
    fun deletingInstalledBeamClearsLoomAndItsTakas() = runBlocking {
        addLoom()
        repository.createBeam(beam("B1"))
        repository.placeBeamOnLoom("B1", "Unit 1", "1", null)
        repository.deleteBeam("B1")

        assertNull(repository.getBeamById("B1"))
        assertNull(database.powerloomDao().getPowerloomById("Unit 1-1")?.activeBeamId)
        assertTrue(database.takaDao().getTakasListForBeam("B1").isEmpty())
    }

    @Test
    fun unmountingIncorrectBeamNeverClearsAnOccupiedLoom() = runBlocking {
        addLoom()
        repository.createBeam(beam("B1"))
        repository.createBeam(beam("B2"))
        repository.placeBeamOnLoom("B1", "Unit 1", "1", null)

        expectRejected { repository.unmountBeam("Unit 1-1", "B2") }

        assertEquals("B1", database.powerloomDao().getPowerloomById("Unit 1-1")?.activeBeamId)
    }

    @Test
    fun completedBeamReopensWithoutStealingItsFormerLoom() = runBlocking {
        addLoom()
        repository.createBeam(beam("B1"))
        repository.createBeam(beam("B2"))
        repository.placeBeamOnLoom("B1", "Unit 1", "1", null)
        val cuts = database.takaDao().getTakasListForBeam("B1")

        repository.updateTakaOutput(cuts[0].id, 110.0, 11.0, "PRODUCED", productionDate)
        assertEquals("ON_LOOM", repository.getBeamById("B1")?.status)
        repository.updateTakaOutput(cuts[1].id, 120.0, 12.0, "PRODUCED", productionDate)

        assertEquals("COMPLETED", repository.getBeamById("B1")?.status)
        assertNull(database.powerloomDao().getPowerloomById("Unit 1-1")?.activeBeamId)

        repository.placeBeamOnLoom("B2", "Unit 1", "1", null)
        repository.updateTakaOutput(cuts[0].id, 0.0, 0.0, "REMAINING", productionDate)

        val reopened = repository.getBeamById("B1")!!
        assertEquals("WAREHOUSE", reopened.status)
        assertNull(reopened.completionTime)
        assertNull(reopened.loomNumber)
        assertEquals("B2", database.powerloomDao().getPowerloomById("Unit 1-1")?.activeBeamId)
        val cut = database.takaDao().getTakaById(cuts[0].id)!!
        assertNull(cut.takaNumber)
        assertNull(cut.updateTime)
        assertEquals(0.0, cut.meter, 0.0)
    }

    @Test
    fun duplicateTakaNumberInTheSameMonthIsRejected() = runBlocking {
        repository.createBeam(beam("B1", 1))
        repository.createBeam(beam("B2", 1))
        val taka1 = database.takaDao().getTakasListForBeam("B1").single()
        val taka2 = database.takaDao().getTakasListForBeam("B2").single()

        repository.updateTakaOutput(taka1.id, 120.0, 11.0, "PRODUCED", productionDate, "FAB-0001")
        expectRejected {
            repository.updateTakaOutput(taka2.id, 120.0, 11.0, "PRODUCED", productionDate, "fab-0001")
        }

        assertEquals("REMAINING", database.takaDao().getTakaById(taka2.id)?.status)
        assertNull(database.takaDao().getTakaById(taka2.id)?.takaNumber)
    }

    @Test
    fun automaticallyGeneratedTakaNumbersIncrement() = runBlocking {
        repository.createBeam(beam("B1", 2))
        val cuts = database.takaDao().getTakasListForBeam("B1")
        repository.updateTakaOutput(cuts[0].id, 105.0, 10.0, "PRODUCED", productionDate)
        repository.updateTakaOutput(cuts[1].id, 115.0, 11.0, "PRODUCED", productionDate)
        val recorded = database.takaDao().getTakasListForBeam("B1")

        assertEquals("Unit1-COTT-0001", recorded[0].takaNumber)
        assertEquals("Unit1-COTT-0002", recorded[1].takaNumber)
    }

    @Test
    fun quickEntryBackdatedRecordKeepsChosenNumberAndAuditHistory() = runBlocking {
        repository.createBeam(beam("BACK", 2))
        val cut = database.takaDao().getTakasListForBeam("BACK").first()
        repository.updateTakaOutput(
            takaId = cut.id,
            meter = 210.0,
            weight = 17.0,
            status = "PRODUCED",
            updateTime = productionDate,
            customTakaNumber = "MANUAL-007",
            requireRemaining = true
        )
        val saved = database.takaDao().getTakaById(cut.id)!!
        assertEquals("MANUAL-007", saved.takaNumber)
        assertEquals(productionDate, saved.updateTime)
        assertEquals(210.0, saved.meter, 0.001)
        val history = repository.getTakaCorrectionHistory(cut.id)
        assertTrue(history.any { it.action == "REGISTERED" &&
            it.newTakaNumber == "MANUAL-007" })
    }

    @Test
    fun quickEntryRejectsRepeatedSaveInsteadOfOverwritingProduction() = runBlocking {
        repository.createBeam(beam("BACK", 2))
        val cut = database.takaDao().getTakasListForBeam("BACK").first()
        repository.updateTakaOutput(
            cut.id, 110.0, 11.0, "PRODUCED", productionDate,
            "B-001", requireRemaining = true
        )
        val before = database.takaDao().getTakaById(cut.id)!!
        val historyBefore = repository.getTakaCorrectionHistory(cut.id).size
        expectRejected {
            repository.updateTakaOutput(
                cut.id, 220.0, 22.0, "PRODUCED", productionDate,
                "B-002", requireRemaining = true
            )
        }
        assertEquals(before, database.takaDao().getTakaById(cut.id))
        assertEquals(historyBefore, repository.getTakaCorrectionHistory(cut.id).size)
    }

    @Test
    fun backdatedDuplicateManualNumberIsRejectedInTheSameMonth() = runBlocking {
        repository.createBeam(beam("B1", 1))
        repository.createBeam(beam("B2", 1))
        val first = database.takaDao().getTakasListForBeam("B1").single()
        val second = database.takaDao().getTakasListForBeam("B2").single()
        repository.updateTakaOutput(
            first.id, 150.0, 12.0, "PRODUCED", productionDate,
            "HISTORY-04", requireRemaining = true
        )
        expectRejected {
            repository.updateTakaOutput(
                second.id, 160.0, 13.0, "PRODUCED",
                productionDate + 4L * 86_400_000L,
                "history-04", requireRemaining = true
            )
        }
        assertEquals("REMAINING", database.takaDao().getTakaById(second.id)?.status)
    }

    @Test
    fun invalidProductionValuesLeaveTakaUnchanged() = runBlocking {
        repository.createBeam(beam("B1", 1))
        val takaId = database.takaDao().getTakasListForBeam("B1").single().id

        expectRejected { repository.updateTakaOutput(takaId, 0.0, 1.0, "PRODUCED", productionDate) }
        expectRejected { repository.updateTakaOutput(takaId, Double.NaN, 1.0, "PRODUCED", productionDate) }
        expectRejected { repository.updateTakaOutput(takaId, 120.0, -5.0, "PRODUCED", productionDate) }
        expectRejected { repository.updateTakaOutput(takaId, 120.0, 11.0, "UNKNOWN", productionDate) }

        assertEquals("REMAINING", database.takaDao().getTakaById(takaId)?.status)
    }

    @Test
    fun batchCreationRollsBackWhenOneBeamAlreadyExists() = runBlocking {
        repository.createBeam(beam("EXISTING"))
        val originalTakas = database.takaDao().getTakasListForBeam("EXISTING").map { it.id }
        var rejected = false

        try {
            repository.createBeams(listOf(beam("NEW"), beam("EXISTING")))
        } catch (_: Exception) {
            rejected = true
        }

        assertTrue(rejected)
        assertNull(repository.getBeamById("NEW"))
        assertEquals(originalTakas, database.takaDao().getTakasListForBeam("EXISTING").map { it.id })
        assertEquals(1, repository.allBeams.first().size) // One original beam, no new beam.
    }

    @Test
    fun occupiedLoomAndUnitCannotBeDeleted() = runBlocking {
        addLoom()
        repository.createBeam(beam("B1"))
        repository.placeBeamOnLoom("B1", "Unit 1", "1", null)

        expectRejected {
            repository.deletePowerloom(Powerloom("Unit 1-1", "Unit 1", "1"))
        }
        expectRejected { repository.deletePowerloomsByUnit("Unit 1") }

        assertNotNull(database.powerloomDao().getPowerloomById("Unit 1-1"))
        assertEquals("B1", database.powerloomDao().getPowerloomById("Unit 1-1")?.activeBeamId)
    }

    @Test
    fun updatingBeamDoesNotAllowChangingExistingCutCount() = runBlocking {
        repository.createBeam(beam("B1", 2))
        val original = repository.getBeamById("B1")!!

        expectRejected { repository.updateBeam(original.copy(totalCuts = 9)) }

        assertEquals(2, repository.getBeamById("B1")?.totalCuts)
        assertEquals(2, database.takaDao().getTakasListForBeam("B1").size)
    }
}
