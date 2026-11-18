package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.Beam
import com.example.data.BeamMovement
import com.example.data.Powerloom
import com.example.data.TextileRepository
import com.example.data.UnitFabricPrefix
import com.example.data.WarpingMachine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase4PerformanceTest {
    private lateinit var database: AppDatabase
    private lateinit var repo: TextileRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TextileRepository(database)
    }

    @After
    fun tearDown() { database.close() }

    private fun at(year: Int, month: Int, day: Int): Long = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day, 12, 0)
    }.timeInMillis

    private fun monthStart(year: Int, month: Int): Long = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, 1)
    }.timeInMillis

    private fun sampleBeam(id: String, number: String = id) = Beam(
        id = id, beamNumber = number, warpingMachineId = "M1",
        beamType = "Cotton", status = "CREATED",
        unitId = "Unit 1", dateString = "11-2026", totalCuts = 1, ends = 3000
    )

    @Test
    fun monthlyNumberLookupScopesToSelectedMonth() = runBlocking {
        repo.insertPrefix(UnitFabricPrefix("Unit 1", "Cotton", "COT"))
        repo.createBeam(sampleBeam("B1"))
        repo.createBeam(sampleBeam("B2"))
        repo.createBeam(sampleBeam("B3"))
        val b1 = database.takaDao().getTakasListForBeam("B1").single()
        val b2 = database.takaDao().getTakasListForBeam("B2").single()
        val b3 = database.takaDao().getTakasListForBeam("B3").single()
        repo.updateTakaOutput(b1.id, 125.0, 12.5, "PRODUCED", at(2026, 11, 15))
        repo.updateTakaOutput(b2.id, 130.0, 13.0, "PRODUCED", at(2026, 11, 16))
        repo.updateTakaOutput(b3.id, 135.0, 13.5, "PRODUCED", at(2026, 12, 1))

        assertEquals("COT-0001", database.takaDao().getTakaById(b1.id)?.takaNumber)
        assertEquals("COT-0002", database.takaDao().getTakaById(b2.id)?.takaNumber)
        assertEquals("COT-0001", database.takaDao().getTakaById(b3.id)?.takaNumber)
        assertEquals(2, database.takaDao().getNumbersForMonth(
            monthStart(2026, 11), monthStart(2026, 12)
        ).size)
    }

    @Test
    fun selectedDayQueryFiltersByDateBeamAndTakaNumber() = runBlocking {
        repo.createBeam(sampleBeam("B1", "COT-1001"))
        repo.createBeam(sampleBeam("B2", "VSC-2001"))
        val a = database.takaDao().getTakasListForBeam("B1").single()
        val b = database.takaDao().getTakasListForBeam("B2").single()
        repo.updateTakaOutput(a.id, 125.0, 12.5, "PRODUCED", at(2026, 11, 15), "CUT-55")
        repo.updateTakaOutput(b.id, 140.0, 13.0, "PRODUCED", at(2026, 11, 16), "CUT-56")
        val start = monthStart(2026, 11) + 14L * 24 * 60 * 60 * 1000
        val end = start + 24L * 60 * 60 * 1000
        val day = repo.observeProducedOnDay(start, end, "").first()
        assertEquals(listOf(a.id), day.map { it.id })
        assertEquals(listOf(a.id), repo.observeProducedOnDay(start, end, "COT").first().map { it.id })
        assertEquals(listOf(a.id), repo.observeProducedOnDay(start, end, "cut-55").first().map { it.id })
        assertTrue(repo.observeProducedOnDay(start, end, "VSC").first().isEmpty())
    }

    @Test
    fun searchIsCaseInsensitiveAndPercentIsLiteralNotWildcard() = runBlocking {
        repo.insertMachine(WarpingMachine("M%1", 1000, 1999, "Test Operator"))
        repo.insertPowerloom(Powerloom("Unit 1-1", "Unit 1", "1"))
        repo.createBeam(sampleBeam("B1", "Cotton%100"))
        repo.createBeam(sampleBeam("B2", "Cotton_200"))

        assertEquals(listOf("B1"), repo.searchBeams("%").first().map { it.id })
        assertEquals(listOf("B2"), repo.searchBeams("_").first().map { it.id })
        assertEquals(listOf("B1", "B2").toSet(),
            repo.searchBeams("COTTON").first().map { it.id }.toSet())
        assertEquals(1, repo.searchMachines("%").first().size)
        assertEquals(1, repo.searchLooms("unit 1-1").first().size)
    }

    @Test
    fun historyQueryIsBoundedAndKeepsLatestEvents() = runBlocking {
        repeat(305) { index ->
            database.beamMovementDao().insertMovement(
                BeamMovement(
                    beamId = "B1",
                    beamNumber = "B1",
                    action = "TRANSFER",
                    fromLocation = "Gala A",
                    toLocation = "Gala B",
                    occurredAt = 1700000000000L + index
                )
            )
        }
        val latest = repo.searchRecentMovements("").first()
        assertEquals(300, latest.size)
        assertEquals(1700000000304L, latest.first().occurredAt)
        assertEquals(1700000000005L, latest.last().occurredAt)
        assertEquals(300, repo.searchRecentMovements("gala b").first().size)
    }

    @Test
    fun duplicateTakaNumberStillRejectedWithinMonth() = runBlocking {
        repo.createBeam(sampleBeam("B1"))
        repo.createBeam(sampleBeam("B2"))
        val a = database.takaDao().getTakasListForBeam("B1").single()
        val b = database.takaDao().getTakasListForBeam("B2").single()
        repo.updateTakaOutput(a.id, 100.0, 10.0, "PRODUCED", at(2026, 11, 15), "CUT-100")
        var rejected = false
        try {
            repo.updateTakaOutput(b.id, 100.0, 10.0, "PRODUCED", at(2026, 11, 16), "cut-100")
        } catch (_: IllegalStateException) {
            rejected = true
        }
        assertTrue("Duplicate month number must still be rejected", rejected)
        assertEquals("REMAINING", database.takaDao().getTakaById(b.id)?.status)
    }
}
