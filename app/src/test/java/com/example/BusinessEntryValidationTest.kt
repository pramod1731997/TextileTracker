package com.example

import com.example.data.Powerloom
import com.example.ui.businessMeasurementValidation
import com.example.ui.businessPrefixValidation
import com.example.ui.businessSearchMountedLooms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Phase 4 business-form helpers: no Room mutation or Android services required. */
class BusinessEntryValidationTest {
    @Test fun measuredLengthAndWeightMustBeFiniteAndPositive() {
        listOf("192.75", "0.01", "1", "  18.5 ").forEach {
            assertNull(businessMeasurementValidation(it))
        }
        listOf("0", "-1", "NaN", "Infinity", "-Infinity", "abc", "1.2.3").forEach {
            assertEquals("Enter a positive number", businessMeasurementValidation(it))
        }
        assertNull(businessMeasurementValidation(""))
    }

    @Test fun prefixesAllowOnlyUpToTwelveLettersAndNumbers() {
        listOf("COT", "V1", "A12345678901").forEach {
            assertNull(businessPrefixValidation(it))
        }
        listOf("COT-1", "ABC DEF", "ABCDEFGHIJKLM", "COT/1").forEach {
            assertEquals("Use 1–12 letters or digits, without spaces",
                businessPrefixValidation(it))
        }
    }

    @Test fun mountedLoomPickerCanFindNinetiethLoom() {
        val looms = (1..90).map {
            Powerloom("Unit 1-$it", "Unit 1", it.toString())
        }
        assertEquals(90, businessSearchMountedLooms(looms, "").size)
        assertEquals(listOf("90"),
            businessSearchMountedLooms(looms, "90").map { it.loomNumber })
        assertEquals(90, businessSearchMountedLooms(looms, "Unit 1").size)
        assertEquals(0, businessSearchMountedLooms(looms, "not-a-loom").size)
    }
}
