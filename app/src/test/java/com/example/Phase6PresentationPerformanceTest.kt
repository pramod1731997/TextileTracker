package com.example

import com.example.data.Powerloom
import com.example.ui.businessLoomCellLabel
import com.example.ui.businessLoomPages
import com.example.ui.businessMotionDuration
import com.example.ui.businessSortedLoomsForUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase6PresentationPerformanceTest {
    @Test fun platformReducedMotionCanDisableCustomTransitions() {
        assertEquals(0, businessMotionDuration(200, 0f))
        assertEquals(100, businessMotionDuration(200, 0.5f))
        assertEquals(200, businessMotionDuration(200, 1f))
        assertEquals(0, businessMotionDuration(200, Float.NaN))
        assertEquals(800, businessMotionDuration(200, 10f))
        assertEquals(0, businessMotionDuration(0, 1f))
    }

    @Test fun factoryLoomStatusNeverInventsPhysicalRunningState() {
        assertEquals("Available", businessLoomCellLabel(false, null))
        assertEquals("Beam mounted", businessLoomCellLabel(true, 5))
        assertEquals("Cuts completed", businessLoomCellLabel(true, 0))
        assertEquals("Beam mounted", businessLoomCellLabel(true, null))
    }

    @Test fun largeFloorMapPagingKeepsAllRecordsInStableOrder() {
        val looms = (1..1000).reversed().map {
            Powerloom("Unit 1-$it", "Unit 1", it.toString())
        }
        val ordered = businessSortedLoomsForUnit(looms, "Unit 1")
        val pages = businessLoomPages(ordered, 5)
        assertEquals(50, pages.size)
        assertTrue(pages.all { it.size == 20 })
        assertEquals((1..1000).map(Int::toString), pages.flatten().map { it.loomNumber })
        assertEquals(1000, pages.flatten().map { it.id }.toSet().size)
    }
}
