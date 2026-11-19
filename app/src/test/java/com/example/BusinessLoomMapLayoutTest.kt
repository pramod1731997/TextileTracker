package com.example

import com.example.data.Powerloom
import com.example.ui.businessLoomColumnChoices
import com.example.ui.businessLoomDisplayChoices
import com.example.ui.businessSortedLoomsForUnit
import com.example.ui.businessVisibleLooms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure layout selection tests do not require a device or alter any factory database. */
class BusinessLoomMapLayoutTest {
    private val looms = (1..90).map {
        Powerloom("Unit 1-$it", "Unit 1", it.toString())
    } + listOf(
        Powerloom("Unit 2-11", "Unit 2", "11"),
        Powerloom("Unit 2-2", "Unit 2", "2")
    )

    @Test fun configurableCountHandlesNinetyLooms() {
        val unit = businessSortedLoomsForUnit(looms, "Unit 1")
        assertEquals(90, unit.size)
        assertEquals(10, businessVisibleLooms(unit, "10").size)
        assertEquals(20, businessVisibleLooms(unit, "20").size)
        assertEquals(50, businessVisibleLooms(unit, "50").size)
        assertEquals(90, businessVisibleLooms(unit, "All").size)
        assertEquals("90", businessVisibleLooms(unit, "All").last().loomNumber)
    }

    @Test fun mapUsesHorizontalPagesWithFourRowsAndNoMissingLooms() {
        val unit = businessSortedLoomsForUnit(looms, "Unit 1")
        val pages = com.example.ui.businessLoomPages(unit, 5)
        assertEquals(5, pages.size)
        assertEquals(listOf(20, 20, 20, 20, 10), pages.map { it.size })
        assertEquals("1", pages.first().first().loomNumber)
        assertEquals("20", pages.first().last().loomNumber)
        assertEquals("21", pages[1].first().loomNumber)
        assertEquals("90", pages.last().last().loomNumber)
        assertEquals(unit.map { it.id }, pages.flatten().map { it.id })
        assertEquals(8, com.example.ui.businessLoomPages(unit, 3).size)
    }

    @Test fun unitFilteringAndNumericOrderingAreStable() {
        val unit2 = businessSortedLoomsForUnit(looms, "Unit 2")
        assertEquals(listOf("2", "11"), unit2.map { it.loomNumber })
        assertTrue(unit2.all { it.unitId == "Unit 2" })
        assertTrue(businessSortedLoomsForUnit(looms, "Missing").isEmpty())
    }

    @Test fun invalidOrShortUnitChoicesRemainSafe() {
        val unit2 = businessSortedLoomsForUnit(looms, "Unit 2")
        assertEquals(2, businessVisibleLooms(unit2, "50").size)
        assertEquals(2, businessVisibleLooms(unit2, "All").size)
        assertEquals(2, businessVisibleLooms(unit2, "bad").size)
        assertEquals(listOf("10", "20", "50", "All"), businessLoomDisplayChoices)
        assertEquals(listOf(4, 5, 6, 8, 10), businessLoomColumnChoices)
    }
}
