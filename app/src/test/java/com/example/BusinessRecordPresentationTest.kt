package com.example

import com.example.data.Powerloom
import com.example.data.Taka
import com.example.ui.businessBeamProducedCount
import com.example.ui.businessBeamProgress
import com.example.ui.businessLoomPages
import com.example.ui.businessSortedLoomsForUnit
import org.junit.Assert.assertEquals
import org.junit.Test

/** Phase 3 presentation helpers use saved records, not inferred machine runtime. */
class BusinessRecordPresentationTest {
    private fun taka(id: String, produced: Boolean): Taka = Taka(
        id = id,
        beamId = "B1001",
        cutNumber = id.removePrefix("T").toInt(),
        status = if (produced) "PRODUCED" else "REMAINING",
        meter = if (produced) 190.0 else 0.0
    )

    @Test fun producedProgressIsBoundedAndCorrect() {
        val cuts = listOf(taka("T1", true), taka("T2", false),
            taka("T3", true), taka("T4", false))
        assertEquals(2, businessBeamProducedCount(cuts))
        assertEquals(0.5f, businessBeamProgress(cuts, 4), 0.0001f)
        assertEquals(0f, businessBeamProgress(emptyList(), 0), 0.0001f)
        assertEquals(1f, businessBeamProgress(cuts, 1), 0.0001f)
    }

    @Test fun expandedRegisterHasAllNinetyUnitLoomsRegardlessOfCompactPageLimit() {
        val looms = (1..90).map {
            Powerloom("Unit 1-$it", "Unit 1", it.toString())
        }
        val ordered = businessSortedLoomsForUnit(looms, "Unit 1")
        val compact = businessLoomPages(ordered.take(10), 5)
        assertEquals(10, compact.flatten().size)
        // The expanded view receives the full ordered list, not compact paging output.
        assertEquals(90, ordered.size)
        assertEquals("90", ordered.last().loomNumber)
    }
}
