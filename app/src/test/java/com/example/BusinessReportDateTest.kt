package com.example

import com.example.data.Beam
import com.example.data.Powerloom
import com.example.data.Taka
import com.example.ui.businessLocalDateNoon
import com.example.ui.businessPeriodLabel
import com.example.ui.businessProductionDateValid
import com.example.ui.businessProductionTimestamp
import com.example.ui.businessQualityOutputs
import com.example.ui.businessReportDays
import com.example.ui.businessReportWindow
import com.example.ui.businessReportedTakas
import com.example.ui.businessUnitAssignments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class BusinessReportDateTest {
    private fun date(y: Int, m: Int, d: Int): Long =
        businessLocalDateNoon(y, m - 1, d)

    @Test fun reportWindowsRespectLocalCalendarAndToday() {
        val now = date(2026, 11, 19)
        val last7 = businessReportWindow("Last 7 days", now, now, now)!!
        assertEquals(7, last7.dayCount)
        assertEquals(date(2026, 11, 13), last7.startMillis + 12L * 60 * 60 * 1000)
        assertEquals(date(2026, 11, 20), last7.endExclusiveMillis + 12L * 60 * 60 * 1000)

        val month = businessReportWindow("This month", now, now, now)!!
        assertEquals(19, month.dayCount)
        val today = businessReportWindow("Today", now, now, now)!!
        assertEquals(1, today.dayCount)
        assertEquals(month.endExclusiveMillis, today.endExclusiveMillis)
        assertEquals(30, businessReportWindow("Last 30 days", now, now, now)!!.dayCount)
    }

    @Test fun historicalCustomWindowIncludesBothSelectedDates() {
        val now = date(2026, 11, 19)
        val from = date(2026, 10, 30)
        val through = date(2026, 11, 2)
        val window = businessReportWindow("Custom", now, from, through)!!
        assertEquals(4, window.dayCount)
        val takas = listOf(
            Taka("t1", "b", 1, "PRODUCED", 123.0, 9.0, updateTime = from),
            Taka("t2", "b", 2, "PRODUCED", 100.0, 8.0,
                updateTime = date(2026, 11, 1)),
            Taka("t3", "b", 3, "REMAINING", updateTime = through),
            Taka("t4", "b", 4, "PRODUCED", 140.0, 10.0,
                updateTime = date(2026, 11, 3))
        )
        val reported = businessReportedTakas(takas, window)
        assertEquals(2, reported.size)
        assertEquals(listOf(1, 0, 1, 0),
            businessReportDays(takas, window).map { it.cuts })
        assertEquals(223.0, businessReportDays(takas, window).sumOf { it.meters }, 0.0001)
    }

    @Test fun rejectsFutureAndOversizedCustomDateWindows() {
        val now = date(2026, 11, 19)
        assertNull(businessReportWindow("Custom", now,
            date(2026, 11, 20), date(2026, 11, 20)))
        assertNull(businessReportWindow("Custom", now,
            date(2026, 11, 18), date(2026, 11, 17)))
        assertNull(businessReportWindow("Custom", now,
            date(2026, 10, 1), date(2026, 11, 19)))
        assertNotNull(businessReportWindow("Custom", now,
            date(2026, 10, 20), date(2026, 11, 19)))
        assertFalse(businessProductionDateValid(date(2026, 11, 20), now))
        assertTrue(businessProductionDateValid(date(2026, 11, 18), now))
        assertEquals(now, businessProductionTimestamp(now, now))
    }

    @Test fun qualityAndUnitChartsUseActualSavedRows() {
        val beam = Beam(
            id = "B1", beamNumber = "001", warpingMachineId = "WM1",
            beamType = "Cotton", status = "CREATED", dateString = "11-2026", totalCuts = 2
        )
        val outputs = businessQualityOutputs(listOf(
            Taka("1", "B1", 1, "PRODUCED", 125.0, 10.0),
            Taka("2", "B1", 2, "PRODUCED", 150.0, 12.0)
        ), listOf(beam))
        assertEquals(1, outputs.size)
        assertEquals(2, outputs.single().cuts)
        assertEquals(275.0, outputs.single().meters, 0.0001)
        val units = businessUnitAssignments(listOf(
            Powerloom("Unit 1-1", "Unit 1", "1", "B1"),
            Powerloom("Unit 1-2", "Unit 1", "2", null)
        ))
        assertEquals(2, units.single().total)
        assertEquals(1, units.single().mounted)
    }
}
