package com.example

import com.example.data.Beam
import com.example.data.WarpingMachine
import com.example.ui.beamBatchDraft
import com.example.ui.factoryEditorSummaryData
import com.example.ui.nextBeamNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FactoryEditorPolishTest {
    private val machine = WarpingMachine("WM1", 1000, 1999, "Operator A")

    @Test
    fun previewUsesTheLastNumericSegmentAndPreservesZeroPadding() {
        val draft = beamBatchDraft(machine, "M2-B-1007", "3", "11-2026", emptyList())
        assertNull(draft.error)
        assertEquals(listOf("M2-B-1007", "M2-B-1008", "M2-B-1009"), draft.ids)
        assertEquals("M2-B-1010", nextBeamNumber("M2-B-1007", 3))
    }

    @Test
    fun duplicateCheckUsesTheSameNumberAndMonthAsRoomIds() {
        val existing = listOf(
            Beam("M2-B-1008_11-2026", "M2-B-1008", "WM1", "Cotton",
                "CREATED", dateString = "11-2026"),
            Beam("M2-B-1007_10-2026", "M2-B-1007", "WM1", "Cotton",
                "CREATED", dateString = "10-2026")
        )
        val rejected = beamBatchDraft(machine, "M2-B-1007", "3", "11-2026", existing)
        assertTrue(rejected.error.orEmpty().contains("M2-B-1008"))
        assertEquals(3, rejected.ids.size)
        val nextMonth = beamBatchDraft(machine, "M2-B-1007", "1", "12-2026", existing)
        assertNull(nextMonth.error)
    }

    @Test
    fun invalidBatchQuantityDoesNotSilentlyConvertToOne() {
        for (invalid in listOf("", "abc", "0", "-4", "1001", "999999999999")) {
            assertTrue(beamBatchDraft(machine, "1000", invalid, "11-2026", emptyList())
                .error.orEmpty().contains("1–1000"))
        }
        assertEquals(1000, beamBatchDraft(machine, "1000", "1000", "11-2026", emptyList()).ids.size)
        assertTrue(beamBatchDraft(machine, "1999", "2", "11-2026", emptyList())
            .error.orEmpty().contains("range"))
        assertTrue(beamBatchDraft(machine, "B-NO-NUM", "1", "11-2026", emptyList())
            .error.orEmpty().contains("digits"))
        assertTrue(beamBatchDraft(null, "1000", "1", "11-2026", emptyList())
            .error.orEmpty().contains("machine"))
    }

    @Test
    fun configuredMasterCountsReflectOnlyTheSelectedEditor() {
        assertEquals(4, factoryEditorSummaryData("MACHINES", 4, 90, 5, 2, 3).savedCount)
        assertEquals(90, factoryEditorSummaryData("LOOMS", 4, 90, 5, 2, 3).savedCount)
        assertEquals(5, factoryEditorSummaryData("BEAM_TYPES", 4, 90, 5, 2, 3).savedCount)
        assertEquals(5, factoryEditorSummaryData("HAMAL_RATES", 4, 90, 5, 2, 3).savedCount)
        assertNull(factoryEditorSummaryData("BACKUP", 4, 90, 5, 2, 3).savedCount)
    }
}
