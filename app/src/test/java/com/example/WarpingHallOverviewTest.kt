package com.example

import com.example.data.Beam
import com.example.data.Taka
import com.example.ui.warpingHallCounts
import com.example.ui.warpingHallProducedCuts
import com.example.ui.warpingHallProgress
import org.junit.Assert.assertEquals
import org.junit.Test

/** Warping Hall cards and progress use saved beam/TAKA states only. */
class WarpingHallOverviewTest {
    private fun beam(id: String, status: String) = Beam(
        id = id, beamNumber = id, warpingMachineId = "M1",
        beamType = "Cotton", status = status,
        dateString = "11-2026", totalCuts = 4
    )

    @Test fun countsReflectAllRecordedBeamStatusesWithoutGuessingRunningState() {
        val counts = warpingHallCounts(listOf(
            beam("B1", "CREATED"), beam("B2", "CREATED"),
            beam("B3", "WAREHOUSE"), beam("B4", "ON_LOOM"),
            beam("B5", "COMPLETED"), beam("B6", "UNKNOWN")
        ))
        assertEquals(6, counts.all)
        assertEquals(2, counts.warped)
        assertEquals(1, counts.stored)
        assertEquals(1, counts.onLoom)
        assertEquals(1, counts.completed)
        assertEquals(1, counts.other)
        assertEquals(2, counts.forStatus("CREATED"))
        assertEquals(6, counts.forStatus("ALL"))
    }

    @Test fun progressUsesProducedCutsNotBeamLocationOrMachineStatus() {
        val cuts = listOf(
            Taka("c1", "b1", 1, "PRODUCED", meter = 170.0),
            Taka("c2", "b1", 2, "PRODUCED", meter = 180.0),
            Taka("c3", "b1", 3, "REMAINING"),
            Taka("c4", "b1", 4, "REMAINING")
        )
        assertEquals(2, warpingHallProducedCuts(cuts))
        assertEquals(0.5f, warpingHallProgress(cuts, 4), 0.00001f)
        assertEquals(0f, warpingHallProgress(cuts, 0), 0.00001f)
        assertEquals(1f, warpingHallProgress(cuts, 1), 0.00001f)
        assertEquals(0f, warpingHallProgress(emptyList(), 12), 0.00001f)
    }

    @Test fun emptyWarpingHallShowsZeroCounts() {
        val counts = warpingHallCounts(emptyList())
        assertEquals(0, counts.all)
        assertEquals(0, counts.forStatus("CREATED"))
        assertEquals(0, counts.forStatus("COMPLETED"))
    }
}
