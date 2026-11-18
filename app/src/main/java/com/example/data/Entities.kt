package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "warehouse_locations")
data class WarehouseLocation(
    @PrimaryKey val name: String
)

@Entity(tableName = "warping_machines")
data class WarpingMachine(
    @PrimaryKey val id: String,       // e.g., "M1" or "WM-01"
    val rangeStart: Int,              // e.g., 1000 (starting of its acceptable beam numbers)
    val rangeEnd: Int,                // e.g., 1999 (ending of its acceptable beam numbers)
    val operatorName: String = ""     // Comma-separated assigned operator name(s)
)

@Entity(tableName = "powerlooms", indices = [Index(value = ["unitId"])])
data class Powerloom(
    @PrimaryKey val id: String,       // Format: "UnitId-LoomNo" e.g., "Unit 1-12"
    val unitId: String,               // e.g., "Unit 1"
    val loomNumber: String,           // e.g., "12"
    val activeBeamId: String? = null  // Null if no beam is currently assigned/placed on it
)

@Entity(tableName = "beams", indices = [Index(value = ["status"]), Index(value = ["createdTime"])])
data class Beam(
    @PrimaryKey val id: String,       // internal id, e.g. UUID
    val beamNumber: String,           // The string user typed e.g. B-1050
    val warpingMachineId: String,     // Warping machine from which it was created
    val beamType: String,             // e.g., "Cotton", "Polyester", "Viscose", "Silk"
    val status: String,               // "CREATED", "WAREHOUSE", "ON_LOOM", "COMPLETED"
    val warehouseLocation: String? = null,
    val unitId: String? = null,       // Set when assigned to a powerloom Unit
    val loomNumber: String? = null,   // Set when assigned to a powerloom Loom No
    val dateString: String,           // "MM-yyyy" or similar for uniqueness per month
    val totalCuts: Int = 9,           // Number of cuts for this beam
    val ends: Int = 0,                // Number of ends
    val operatorRate: Double = 0.0,   // Total operator rate for this beam
    val operatorName: String = "",    // Comma-separated operator(s) who worked on this beam
    val operatorShares: String? = null, // Optional custom split: "Op1:60.0|Op2:60.0"
    val transportedBy: String? = null,// Name of Hamal who moved it
    val hamalRate: Double = 0.0,      // Hamal wage rate based on Gala destination
    val createdTime: Long = System.currentTimeMillis(),
    val placementTime: Long? = null,
    val completionTime: Long? = null,
    val transportTime: Long? = null   // Timestamp when Hamal delivered beam to Gala
)

@Entity(tableName = "gala_rates")
data class GalaRateConfig(
    @PrimaryKey val galaName: String, // e.g., "Unit 1", "Unit 2", "Warehouse A"
    val hamalRate: Double             // Rate paid to Hamal per beam delivered to this Gala
)

@Entity(tableName = "hamal_workers")
data class HamalWorker(
    @PrimaryKey val name: String      // Saved Hamal worker name for quick selection
)

@Entity(tableName = "beam_types")
data class BeamTypeConfig(
    @PrimaryKey val name: String,
    val description: String,
    val ends: Int,
    val defaultCuts: Int,
    val operatorRate: Double
)

@Entity(tableName = "takas", indices = [Index(value = ["beamId"]), Index(value = ["updateTime"])])
data class Taka(
    @PrimaryKey val id: String,       // e.g., "B1002-C1" to "B1002-C9"
    val beamId: String,               // Linked Beam ID
    val cutNumber: Int,               // Index from 1 to 9
    val status: String,               // "REMAINING" (on powerloom) or "PRODUCED" (completed/reaped)
    val meter: Double = 0.0,          // Meter measurement of the taka (usually > 190m)
    val weight: Double = 0.0,         // Weight in kilograms
    val averageWeight: Double = 0.0,  // Calculated as weight / meter
    val updateTime: Long? = null,     // Timestamp for report and filtering
    val takaNumber: String? = null    // Prefix-xxxx sequential number assigned upon production
)

/**
 * Immutable, local-first record of a beam transition.
 * No foreign key: deleting a beam must not erase its historical trail.
 * Older records receive a BASELINE marker after migration; past movements are not guessed.
 */
@Entity(
    tableName = "beam_movements",
    indices = [Index(value = ["beamId"]), Index(value = ["occurredAt"])]
)
data class BeamMovement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val beamId: String,
    val beamNumber: String,
    val action: String,
    val fromLocation: String? = null,
    val toLocation: String? = null,
    val handledBy: String? = null,
    val occurredAt: Long = System.currentTimeMillis(),
    val notes: String? = null
)

/**
 * Append-only log of production entry, revision, reversal and cut swaps.
 * Both before and after measurements are stored for subsequent verification.
 */
@Entity(
    tableName = "taka_audit",
    indices = [Index(value = ["takaId"]), Index(value = ["changedAt"])]
)
data class TakaAudit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val beamId: String,
    val takaId: String,
    val cutNumber: Int,
    val action: String,
    val oldStatus: String,
    val newStatus: String,
    val oldMeter: Double,
    val newMeter: Double,
    val oldWeight: Double,
    val newWeight: Double,
    val oldTakaNumber: String? = null,
    val newTakaNumber: String? = null,
    val changedAt: Long = System.currentTimeMillis(),
    val details: String? = null
)

@Entity(tableName = "unit_fabric_prefixes", primaryKeys = ["unitId", "fabricType"])
data class UnitFabricPrefix(
    val unitId: String,
    val fabricType: String,
    val prefix: String
)

fun parseOperatorNames(raw: String): List<String> {
    val seen = LinkedHashMap<String, String>()
    raw.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .forEach { name ->
            val key = name.lowercase()
            if (!seen.containsKey(key)) {
                seen[key] = name
            }
        }
    return seen.values.toList()
}

fun WarpingMachine.getOperatorsList(): List<String> = parseOperatorNames(operatorName)

fun encodeOperatorShares(shares: Map<String, Double>): String? {
    val cleanEntries = shares.entries
        .mapNotNull { (k, v) ->
            val cleanName = k.trim().replace("|", "").replace(":", "")
            if (cleanName.isNotEmpty()) cleanName to v else null
        }
    if (cleanEntries.isEmpty()) return null
    return cleanEntries.joinToString("|") { (name, amt) -> "$name:${"%.2f".format(java.util.Locale.US, amt)}" }
}

fun parseOperatorShares(encoded: String?): Map<String, Double> {
    if (encoded.isNullOrBlank()) return emptyMap()
    val result = LinkedHashMap<String, Double>()
    encoded.split("|").forEach { entry ->
        val sepIdx = entry.lastIndexOf(':')
        if (sepIdx > 0) {
            val name = entry.substring(0, sepIdx).trim()
            val amt = entry.substring(sepIdx + 1).trim().toDoubleOrNull()
            if (name.isNotEmpty() && amt != null) {
                result[name] = amt
            }
        }
    }
    return result
}

fun Beam.resolveOperatorNames(machines: List<WarpingMachine>): List<String> {
    val beamOps = parseOperatorNames(operatorName)
    if (beamOps.isNotEmpty()) return beamOps
    val machineOps = machines.find { it.id == warpingMachineId }?.getOperatorsList().orEmpty()
    if (machineOps.isNotEmpty()) return machineOps
    return listOf("Operator ($warpingMachineId)")
}

fun Beam.resolveOperatorShares(machines: List<WarpingMachine>): Map<String, Double> {
    val parsedCustom = parseOperatorShares(operatorShares)
    if (parsedCustom.isNotEmpty()) {
        return parsedCustom
    }
    val ops = resolveOperatorNames(machines)
    val count = ops.size.coerceAtLeast(1)
    val eachShare = operatorRate / count
    return ops.associateWith { eachShare }
}

fun Beam.effectiveGalaName(): String {
    return unitId?.trim()?.takeIf { it.isNotEmpty() }
        ?: warehouseLocation?.trim()?.takeIf { it.isNotEmpty() }
        ?: "Unassigned"
}

fun Beam.effectiveHamalRate(galaRates: List<GalaRateConfig>): Double {
    if (hamalRate > 0.0) return hamalRate
    if (transportedBy.isNullOrBlank()) return 0.0
    val gala = effectiveGalaName()
    return galaRates.find { it.galaName.trim().equals(gala, ignoreCase = true) }?.hamalRate ?: 0.0
}

fun Beam.effectiveTransportTime(): Long {
    return transportTime ?: placementTime ?: createdTime
}

