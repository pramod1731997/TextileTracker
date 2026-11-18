package com.example

import com.example.data.Beam
import com.example.data.GalaRateConfig
import com.example.data.WarpingMachine
import com.example.data.effectiveGalaName
import com.example.data.effectiveHamalRate
import com.example.data.encodeOperatorShares
import com.example.data.parseOperatorNames
import com.example.data.parseOperatorShares
import com.example.data.resolveOperatorNames
import com.example.data.resolveOperatorShares
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SalaryAndSplitUnitTest {

    @Test
    fun parseOperatorNames_deduplicatesCaseInsensitivelyAndTrims() {
        val parsed = parseOperatorNames(" Ramesh Kumar , mahesh verma , ramesh kumar , , Amit ")
        assertEquals(listOf("Ramesh Kumar", "mahesh verma", "Amit"), parsed)
    }

    @Test
    fun resolveOperatorShares_equalSplitAcrossMultipleOperatorsOnSameMachine() {
        val machine = WarpingMachine("M1", 1000, 1999, "Ramesh, Mahesh")
        val beam = Beam(
            id = "B1001_05-2026",
            beamNumber = "1001",
            warpingMachineId = "M1",
            beamType = "Cotton",
            status = "CREATED",
            dateString = "05-2026",
            operatorRate = 150.0,
            operatorName = "Ramesh, Mahesh, Suresh"
        )

        val shares = beam.resolveOperatorShares(listOf(machine))
        assertEquals(3, shares.size)
        assertEquals(50.0, shares["Ramesh"] ?: 0.0, 0.001)
        assertEquals(50.0, shares["Mahesh"] ?: 0.0, 0.001)
        assertEquals(50.0, shares["Suresh"] ?: 0.0, 0.001)
    }

    @Test
    fun resolveOperatorShares_customSplitRoundTrip() {
        val encoded = encodeOperatorShares(linkedMapOf("Ramesh" to 80.0, "Mahesh" to 40.0))
        val parsed = parseOperatorShares(encoded)
        assertEquals(80.0, parsed["Ramesh"] ?: 0.0, 0.001)
        assertEquals(40.0, parsed["Mahesh"] ?: 0.0, 0.001)

        val beam = Beam(
            id = "B1002_05-2026",
            beamNumber = "1002",
            warpingMachineId = "M1",
            beamType = "Cotton",
            status = "CREATED",
            dateString = "05-2026",
            operatorRate = 120.0,
            operatorName = "Ramesh, Mahesh",
            operatorShares = encoded
        )

        val resolved = beam.resolveOperatorShares(emptyList())
        assertEquals(80.0, resolved["Ramesh"] ?: 0.0, 0.001)
        assertEquals(40.0, resolved["Mahesh"] ?: 0.0, 0.001)
        assertNull(encodeOperatorShares(emptyMap()))
    }

    @Test
    fun resolveOperatorShares_legacyBeamFallsBackToMachineOperators() {
        val machine = WarpingMachine("M1", 1000, 1999, "Ramesh Kumar, Mahesh Verma")
        val legacyBeam = Beam(
            id = "B1003_05-2026",
            beamNumber = "1003",
            warpingMachineId = "M1",
            beamType = "Cotton",
            status = "CREATED",
            dateString = "05-2026",
            operatorRate = 120.0,
            operatorName = ""
        )

        val names = legacyBeam.resolveOperatorNames(listOf(machine))
        assertEquals(listOf("Ramesh Kumar", "Mahesh Verma"), names)

        val shares = legacyBeam.resolveOperatorShares(listOf(machine))
        assertEquals(60.0, shares["Ramesh Kumar"] ?: 0.0, 0.001)
        assertEquals(60.0, shares["Mahesh Verma"] ?: 0.0, 0.001)
    }

    @Test
    fun effectiveHamalRate_usesSnapshotOrFallsBackCaseInsensitivelyToGalaRate() {
        val galaRates = listOf(
            GalaRateConfig("Unit 1", 30.0),
            GalaRateConfig("Unit 2", 45.0),
            GalaRateConfig("Warehouse A", 25.0)
        )

        val snapshotBeam = Beam(
            id = "B2001_05-2026",
            beamNumber = "2001",
            warpingMachineId = "M1",
            beamType = "Cotton",
            status = "ON_LOOM",
            unitId = "Unit 2",
            loomNumber = "5",
            dateString = "05-2026",
            transportedBy = "Suresh",
            hamalRate = 55.0
        )
        assertEquals(55.0, snapshotBeam.effectiveHamalRate(galaRates), 0.001)

        val fallbackBeam = Beam(
            id = "B2002_05-2026",
            beamNumber = "2002",
            warpingMachineId = "M1",
            beamType = "Cotton",
            status = "ON_LOOM",
            unitId = "unit 2",
            loomNumber = "7",
            dateString = "05-2026",
            transportedBy = "Suresh",
            hamalRate = 0.0
        )
        assertEquals("unit 2", fallbackBeam.effectiveGalaName())
        assertEquals(45.0, fallbackBeam.effectiveHamalRate(galaRates), 0.001)

        val warehouseBeam = Beam(
            id = "B2003_05-2026",
            beamNumber = "2003",
            warpingMachineId = "M1",
            beamType = "Cotton",
            status = "WAREHOUSE",
            warehouseLocation = "Warehouse A",
            dateString = "05-2026",
            transportedBy = "Raju",
            hamalRate = 0.0
        )
        assertEquals(25.0, warehouseBeam.effectiveHamalRate(galaRates), 0.001)

        val unassignedHamalBeam = warehouseBeam.copy(transportedBy = null)
        assertEquals(0.0, unassignedHamalBeam.effectiveHamalRate(galaRates), 0.001)
    }
}
