package com.example

import com.example.data.Powerloom
import com.example.data.Taka
import com.example.ui.businessLastSevenDaysStart
import com.example.ui.summarizeLoomOccupancy
import com.example.ui.summarizeProductionDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class BusinessVisualizationTest {
    private fun at(year:Int,month:Int,day:Int,hour:Int=12):Long =
        Calendar.getInstance().apply {
            clear()
            set(year,month-1,day,hour,0)
        }.timeInMillis

    @Test
    fun sevenDayChartUsesOnlyProducedCutsAndDoesNotCrossMidnight() {
        val now = at(2026,11,18,15)
        val takas = listOf(
            Taka("a","B1",1,"PRODUCED",195.5,12.4,updateTime=at(2026,11,18)),
            Taka("b","B1",2,"PRODUCED",185.0,11.6,updateTime=at(2026,11,17)),
            Taka("c","B1",3,"REMAINING",500.0,45.0,updateTime=at(2026,11,18)),
            Taka("d","B1",4,"PRODUCED",400.0,38.0,updateTime=at(2026,11,10))
        )
        val graph = summarizeProductionDays(takas,now,7)
        assertEquals(7,graph.size)
        assertEquals(1,graph.last().cuts)
        assertEquals(195.5,graph.last().meters,0.0001)
        assertEquals(12.4,graph.last().weight,0.0001)
        assertEquals(1,graph[5].cuts)
        assertEquals(185.0,graph[5].meters,0.0001)
        assertEquals(2,graph.sumOf{it.cuts})
        assertTrue(graph.zipWithNext().all{(a,b)->a.endMillis==b.startMillis})
    }

    @Test
    fun graphPreservesDatesAcrossMonthBoundary() {
        val graph = summarizeProductionDays(
            listOf(
                Taka("T1","B1",1,"PRODUCED",200.0,15.0,updateTime=at(2026,10,31)),
                Taka("T2","B1",2,"PRODUCED",210.0,16.0,updateTime=at(2026,11,1))
            ), at(2026,11,2), 4
        )
        assertEquals(listOf(0,1,1,0),graph.map{it.cuts})
    }

    @Test
    fun emptyDataProducesReadableZeroCharts() {
        val graph = summarizeProductionDays(emptyList(),at(2026,11,18),14)
        assertEquals(14,graph.size)
        assertTrue(graph.all{it.cuts==0 && it.meters==0.0})
    }

    @Test
    fun occupancyIsAssignmentNotSensorStatus() {
        val looms = listOf(
            Powerloom("Unit 1-1","Unit 1","1","B1"),
            Powerloom("Unit 1-2","Unit 1","2",null),
            Powerloom("Unit 1-3","Unit 1","3","B3"),
            Powerloom("Unit 1-4","Unit 1","4",null)
        )
        val stats = summarizeLoomOccupancy(looms)
        assertEquals(4,stats.total)
        assertEquals(2,stats.mounted)
        assertEquals(2,stats.available)
        val empty = summarizeLoomOccupancy(emptyList())
        assertEquals(0,empty.total)
        assertEquals(0,empty.mounted)
    }

    @Test
    fun lastSevenDayRangeIncludesSixEarlierMidnightsAcrossMonthBoundaries() {
        assertEquals(at(2026, 11, 13, 0),
            businessLastSevenDaysStart(at(2026, 11, 19, 15)))
        assertEquals(at(2026, 10, 27, 0),
            businessLastSevenDaysStart(at(2026, 11, 2, 22)))
    }

    @Test(expected=IllegalArgumentException::class)
    fun tooManyGraphDaysIsRejected() {
        summarizeProductionDays(emptyList(),System.currentTimeMillis(),100)
    }
}
