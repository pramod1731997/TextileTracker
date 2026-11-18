package com.example

import com.example.data.Beam
import com.example.data.Powerloom
import com.example.data.Taka
import com.example.ui.calculateMillOverview
import com.example.ui.theme.classifyWeaveLoom
import com.example.ui.loomNumberComparator
import com.example.ui.recordedLocalDayBounds
import com.example.ui.theme.WeaveLoomState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeaveOverviewModelTest {
    private fun beam(id: String) = Beam(
        id = id,
        beamNumber = id,
        warpingMachineId = "M1",
        beamType = "Polyester",
        status = "ON_LOOM",
        unitId = "Unit 1",
        loomNumber = "01",
        dateString = "11-2026"
    )

    @Test
    fun overviewUsesActualAssignmentsAndNotEstimatedMachineState() {
        val looms = listOf(
            Powerloom("Unit 1-01", "Unit 1", "01", activeBeamId = "B1"),
            Powerloom("Unit 1-02", "Unit 1", "02"),
            Powerloom("Unit 1-03", "Unit 1", "03")
        )
        val stored = beam("B2").copy(status = "WAREHOUSE")
        val waiting = beam("B3").copy(status = "CREATED")
        val metrics = calculateMillOverview(
            looms, listOf(beam("B1"), stored, waiting), emptyList(), 1000L, 2000L
        )
        assertEquals(3, metrics.totalLooms)
        assertEquals(1, metrics.mountedLooms)
        assertEquals(2, metrics.emptyLooms)
        assertEquals(2, metrics.createdOrStoredBeams)
        assertEquals(0, metrics.recordedTodayCuts)
    }

    @Test
    fun todaysProductionOnlyIncludesRecordedCutsInLocalDateWindow() {
        val takas = listOf(
            Taka("T1", "B1", 1, "PRODUCED", 195.0, 12.0, updateTime = 1100L),
            Taka("T2", "B1", 2, "PRODUCED", 200.0, 13.0, updateTime = 1999L),
            Taka("T3", "B1", 3, "PRODUCED", 300.0, 20.0, updateTime = 2000L),
            Taka("T4", "B1", 4, "REMAINING", updateTime = 1500L),
            Taka("T5", "B1", 5, "PRODUCED", 100.0, 10.0, updateTime = null)
        )
        val metrics = calculateMillOverview(emptyList(), emptyList(), takas, 1000L, 2000L)
        assertEquals(2, metrics.recordedTodayCuts)
        assertEquals(395.0, metrics.recordedTodayMeters, 0.00001)
        assertEquals(25.0, metrics.recordedTodayWeight, 0.00001)
    }

    @Test
    fun loomGridSortsNumbersNaturallyAndHighlightsLastCuts() {
        val looms = listOf(
            Powerloom("Unit 1-12", "Unit 1", "12", "B1"),
            Powerloom("Unit 1-2", "Unit 1", "2", "B1"),
            Powerloom("Unit 1-1", "Unit 1", "1")
        )
        assertEquals(listOf("1", "2", "12"), looms.sortedWith(loomNumberComparator()).map { it.loomNumber })
        assertEquals(WeaveLoomState.EMPTY, classifyWeaveLoom(looms.last(), null, null))
        assertEquals(WeaveLoomState.MOUNTED, classifyWeaveLoom(looms[0], beam("B1"), 5))
        assertEquals(WeaveLoomState.LAST_CUTS, classifyWeaveLoom(looms[0], beam("B1"), 1))
        assertEquals(WeaveLoomState.CHECK_DATA, classifyWeaveLoom(looms[0], null, null))
    }

    @Test
    fun todayCalendarBoundsAlwaysContainTheSuppliedTime() {
        val now = System.currentTimeMillis()
        val (start, nextDay) = recordedLocalDayBounds(now)
        assertTrue(now >= start)
        assertTrue(now < nextDay)
        assertTrue(nextDay > start)
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidDateRangeCannotProduceFakeDailyTotals() {
        calculateMillOverview(emptyList(), emptyList(), emptyList(), 1000L, 1000L)
    }
}
