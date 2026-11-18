package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.Beam
import com.example.data.GalaRateConfig
import com.example.data.Taka
import com.example.data.WarpingMachine
import com.example.data.effectiveGalaName
import com.example.data.effectiveHamalRate
import com.example.data.resolveOperatorNames
import com.example.data.resolveOperatorShares
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object ExcelExportHelper {

    fun exportAllDetailsToCsv(
        context: Context,
        beams: List<Beam>,
        takas: List<Taka>,
        machines: List<WarpingMachine>,
        title: String = "COMPLETE FACTORY DATA EXCEL LEDGER",
        shareSubject: String = "Textile Factory Excel Data Report",
        galaRates: List<GalaRateConfig> = emptyList()
    ) {
        try {
            val sb = StringBuilder()
            val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
            val dateLabel = dateFormat.format(Date())

            // General Header
            sb.appendLine("=========================================================")
            sb.appendLine("TEXTILE MANAGER - $title")
            sb.appendLine("Generated On: $dateLabel")
            sb.appendLine("=========================================================")
            sb.appendLine()

            // Quick Metrics Summary Board
            val completedTakas = takas.filter { it.status == "PRODUCED" }
            val totalMeters = completedTakas.sumOf { it.meter }
            val totalWeight = completedTakas.sumOf { it.weight }
            val avgRatio = if (totalMeters > 0) totalWeight / totalMeters else 0.0

            sb.appendLine("METRIC BOARD (OVERALL PLANT PERFORMANCE)")
            sb.appendLine("Total Registered Beams,${beams.size}")
            sb.appendLine("Total TAKAs Reaped (Cuts),${completedTakas.size}")
            sb.appendLine("Total Fabric Length (Meters),${"%.2f".format(totalMeters)}")
            sb.appendLine("Total Fabric Net Weight (Kg),${"%.3f".format(totalWeight)}")
            sb.appendLine("Average Fabric Density Ratio (Kg/m),${"%.4f".format(avgRatio)}")
            sb.appendLine()

            // SECTION 1: WARPING MACHINES REGISTER
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("SECTION 1: WARPING MACHINES REGISTER")
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("Warping Machine ID,Operator Name,Numeric Range Start,Numeric Range End,Beams Created Count")
            if (machines.isEmpty()) {
                sb.appendLine("No configured warping machines in system database.")
            } else {
                machines.forEach { machine ->
                    val beamCount = beams.count { it.warpingMachineId == machine.id }
                    sb.appendLine("${escapeCsv(machine.id)},${escapeCsv(machine.operatorName)},${machine.rangeStart},${machine.rangeEnd},$beamCount")
                }
            }
            sb.appendLine()

            // SECTION 2: WARP BEAMS LOGS
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("SECTION 2: REGISTERED WARP BEAMS LEDGER")
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("Beam Number,Warping Machine,Warping Operator(s),Beam Type,Total Cuts,Ends (Threads),Operator Wage Rate,Transported By (Hamal),Hamal Rate (Gala),Created On,Installed Unit,Installed Loom No,Status,Completed Time")
            if (beams.isEmpty()) {
                sb.appendLine("No beams registered in the database.")
            } else {
                val itemDateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                beams.forEach { beam ->
                    val createdDateStr = itemDateFormat.format(Date(beam.createdTime))
                    val completedDateStr = beam.completionTime?.let { itemDateFormat.format(Date(it)) } ?: "Ongoing"
                    val opNamesStr = beam.resolveOperatorNames(machines).joinToString(" & ")
                    val resolvedHamalRate = beam.effectiveHamalRate(galaRates)
                    sb.appendLine(
                        "${escapeCsv(beam.beamNumber)}," +
                        "${escapeCsv(beam.warpingMachineId)}," +
                        "${escapeCsv(opNamesStr)}," +
                        "${escapeCsv(beam.beamType)}," +
                        "${beam.totalCuts}," +
                        "${beam.ends}," +
                        "₹${"%.2f".format(beam.operatorRate)}," +
                        "${escapeCsv(beam.transportedBy ?: "N/A")}," +
                        "₹${"%.2f".format(resolvedHamalRate)}," +
                        "$createdDateStr," +
                        "${escapeCsv(beam.unitId ?: beam.warehouseLocation ?: "Warehouse")}," +
                        "${escapeCsv(beam.loomNumber ?: "N/A")}," +
                        "${escapeCsv(beam.status)}," +
                        "$completedDateStr"
                    )
                }
            }
            sb.appendLine()

            // SECTION 3: TAKA FABRIC LOGS
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("SECTION 3: FABRIC PIECES (TAKA PRODUCTION LOGS)")
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("Official Taka Number,System Cut ID,Cut No,Length (Meters),Net Weight (Kg),Average Density Ratio (Kg/m),Beam Reference,Status,Production Date")
            if (takas.isEmpty()) {
                sb.appendLine("No Taka cuts production recorded yet.")
            } else {
                val itemDateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                val beamsMap = beams.associateBy { it.id }
                
                takas.forEach { taka ->
                    val tDate = taka.updateTime?.let { itemDateFormat.format(Date(it)) } ?: "Pending"
                    val beam = beamsMap[taka.beamId]
                    val beamRef = beam?.beamNumber ?: "Unknown (#${taka.beamId})"
                    val takaSerial = taka.takaNumber ?: taka.id
                    sb.appendLine(
                        "${escapeCsv(takaSerial)}," +
                        "${escapeCsv(taka.id)}," +
                        "${taka.cutNumber}," +
                        "${"%.2f".format(taka.meter)}," +
                        "${"%.3f".format(taka.weight)}," +
                        "${"%.4f".format(taka.averageWeight)}," +
                        "${escapeCsv(beamRef)}," +
                        "${escapeCsv(taka.status)}," +
                        "$tDate"
                    )
                }
            }
            sb.appendLine()

            // SECTION 4: OPERATOR SALARY ACCRUATE LIST (MULTI-OPERATOR SPLIT AWARE)
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("SECTION 4: OPERATOR SALARY ACCRUAL SUMMARY")
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("Operator Name,Machines Operated,Total Beams Worked,Shared Beams Count,Total Wages Earned (₹)")

            data class OpAgg(
                var displayName: String,
                val machinesSet: MutableSet<String> = LinkedHashSet(),
                var beamCount: Int = 0,
                var sharedCount: Int = 0,
                var totalWage: Double = 0.0
            )
            val opAggMap = LinkedHashMap<String, OpAgg>()
            beams.forEach { beam ->
                val shares = beam.resolveOperatorShares(machines)
                val coCount = shares.size
                shares.forEach { (opName, share) ->
                    val key = opName.trim().lowercase()
                    val agg = opAggMap.getOrPut(key) { OpAgg(displayName = opName.trim()) }
                    agg.machinesSet.add(beam.warpingMachineId)
                    agg.beamCount += 1
                    if (coCount > 1) agg.sharedCount += 1
                    agg.totalWage += share
                }
            }

            if (opAggMap.isEmpty()) {
                sb.appendLine("No warping operator data accumulated.")
            } else {
                opAggMap.values.forEach { agg ->
                    sb.appendLine(
                        "${escapeCsv(agg.displayName)}," +
                        "${escapeCsv(agg.machinesSet.joinToString("; "))}," +
                        "${agg.beamCount}," +
                        "${agg.sharedCount}," +
                        "₹${"%.2f".format(agg.totalWage)}"
                    )
                }
            }
            sb.appendLine()

            // SECTION 4B: HAMAL SALARY ACCRUAL SUMMARY (BY GALA)
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("SECTION 4B: HAMAL SALARY ACCRUAL SUMMARY (BY GALA)")
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("Hamal Worker Name,Galas Served,Total Beams Delivered,Total Gala Wages Earned (₹)")

            data class HamalAgg(
                var displayName: String,
                val galasMap: MutableMap<String, Int> = LinkedHashMap(),
                var beamCount: Int = 0,
                var totalWage: Double = 0.0
            )
            val hamalAggMap = LinkedHashMap<String, HamalAgg>()
            beams.filter { !it.transportedBy.isNullOrBlank() }.forEach { beam ->
                val hName = beam.transportedBy!!.trim()
                val key = hName.lowercase()
                val gala = beam.effectiveGalaName()
                val rate = beam.effectiveHamalRate(galaRates)
                val agg = hamalAggMap.getOrPut(key) { HamalAgg(displayName = hName) }
                agg.galasMap[gala] = (agg.galasMap[gala] ?: 0) + 1
                agg.beamCount += 1
                agg.totalWage += rate
            }

            if (hamalAggMap.isEmpty()) {
                sb.appendLine("No Hamal delivery data accumulated.")
            } else {
                hamalAggMap.values.forEach { agg ->
                    val galaSummary = agg.galasMap.entries.joinToString("; ") { "${it.key} (${it.value})" }
                    sb.appendLine(
                        "${escapeCsv(agg.displayName)}," +
                        "${escapeCsv(galaSummary)}," +
                        "${agg.beamCount}," +
                        "₹${"%.2f".format(agg.totalWage)}"
                    )
                }
            }
            sb.appendLine()

            // SECTION 5: POWERLOOM UNITS & LOOMS DATA PRODUCTION BREAKDOWN
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("SECTION 5: POWERLOOM UNITS & LOOMS PRODUCTION STATS")
            sb.appendLine("---------------------------------------------------------")
            sb.appendLine("Unit Name,Powerloom Number,Assigned Beams,Produced Cuts (Taka Rolls),Remaining Cuts,Fabric Yield Length (Meters),Fabric Net Weight (Kg),Density Ratio (Kg/m)")
            
            val validBeams = beams.filter { !it.unitId.isNullOrBlank() && !it.loomNumber.isNullOrBlank() }
            if (validBeams.isEmpty()) {
                sb.appendLine("No installed beams found mapped to Powerloom Units or Loom numbers.")
            } else {
                val groupUnitLoom = validBeams.groupBy { Pair(it.unitId!!, it.loomNumber!!) }
                groupUnitLoom.forEach { (unitLoom, pBeams) ->
                    val (unitId, loomNo) = unitLoom
                    val loomBeamIds = pBeams.map { it.id }.toSet()
                    val loomTakas = takas.filter { it.beamId in loomBeamIds }
                    val producedCuts = loomTakas.count { it.status == "PRODUCED" }
                    val remainingCuts = loomTakas.count { it.status == "REMAINING" }
                    val producedMeters = loomTakas.filter { it.status == "PRODUCED" }.sumOf { it.meter }
                    val producedWeight = loomTakas.filter { it.status == "PRODUCED" }.sumOf { it.weight }
                    val avgDensityRatio = if (producedMeters > 0) producedWeight / producedMeters else 0.0

                    val beamNumbersStr = pBeams.joinToString(";") { it.beamNumber }
                    sb.appendLine(
                        "${escapeCsv(unitId)}," +
                        "${escapeCsv(loomNo)}," +
                        "${escapeCsv(beamNumbersStr)}," +
                        "$producedCuts," +
                        "$remainingCuts," +
                        "${"%.2f".format(producedMeters)}," +
                        "${"%.3f".format(producedWeight)}," +
                        "${"%.4f".format(avgDensityRatio)}"
                    )
                }
            }
            sb.appendLine()
            sb.appendLine("=========================================================")
            sb.appendLine("End of Excel Report - Textile Manager")
            sb.appendLine("=========================================================")

            // Write CSV output to a cache file
            val filePrefix = title.replace("[^a-zA-Z0-9]".toRegex(), "_")
            val fileName = "Textile_${filePrefix}_${System.currentTimeMillis()}.csv"
            val file = File(context.cacheDir, fileName)
            val stream = FileOutputStream(file)
            stream.write(sb.toString().toByteArray())
            stream.close()

            // Open share chooser
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Excel Sheet via...").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Failed to compile Excel sheet: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun exportLoomTakaBalanceToCsv(
        context: Context,
        looms: List<com.example.data.Powerloom>,
        beams: List<Beam>,
        takas: List<Taka>
    ) {
        try {
            val sb = StringBuilder()
            val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
            val dateLabel = dateFormat.format(Date())

            sb.appendLine("=========================================================")
            sb.appendLine("LOOM TAKA BALANCE OUTSTANDING REGISTER")
            sb.appendLine("Generated On: $dateLabel")
            sb.appendLine("=========================================================")
            sb.appendLine()

            val activeLooms = looms.filter { it.activeBeamId != null }
            val idleLooms = looms.filter { it.activeBeamId == null }
            val beamsMap = beams.associateBy { it.id }

            sb.appendLine("LOOM INVENTORY SUMMARY")
            sb.appendLine("Total Configured Looms,${looms.size}")
            sb.appendLine("Active Looms On-Warp,${activeLooms.size}")
            sb.appendLine("Idle/Off-Loom Machines,${idleLooms.size}")
            sb.appendLine()

            sb.appendLine("POWERLOOM TAKAS LEFT REPORT")
            sb.appendLine("Loom Designation,Status,Active Beam #,Yarn/Fabric Type,Total Cuts (Capacity),Produced Cuts,Remaining Cuts (TAKAs Left),Transit/Hamal Name")

            looms.forEach { loom ->
                val activeBeamId = loom.activeBeamId
                if (activeBeamId != null) {
                    val beam = beamsMap[activeBeamId]
                    val beamNo = beam?.beamNumber ?: "Unknown"
                    val bType = beam?.beamType ?: "N/A"
                    val totalCuts = beam?.totalCuts ?: 9
                    val beamTakas = takas.filter { it.beamId == activeBeamId }
                    val produced = beamTakas.count { it.status == "PRODUCED" }
                    val remaining = beamTakas.count { it.status == "REMAINING" }
                    val carrier = beam?.transportedBy ?: "N/A"
                    sb.appendLine("${escapeCsv(loom.id)},ACTIVE,${escapeCsv(beamNo)},${escapeCsv(bType)},$totalCuts,$produced,$remaining,${escapeCsv(carrier)}")
                } else {
                    sb.appendLine("${escapeCsv(loom.id)},IDLE,N/A,N/A,0,0,0,N/A")
                }
            }

            sb.appendLine()
            sb.appendLine("=========================================================")
            sb.appendLine("End of Loom TAKA Report")
            sb.appendLine("=========================================================")

            val fileName = "Loom_Taka_Balance_${System.currentTimeMillis()}.csv"
            val file = File(context.cacheDir, fileName)
            val stream = FileOutputStream(file)
            stream.write(sb.toString().toByteArray())
            stream.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Loom TAKA Balance Report")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share CSV Report via...").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Failed to compile Loom CSV: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun exportWarpingMachineDetailsToCsv(
        context: Context,
        machines: List<com.example.data.WarpingMachine>,
        beams: List<Beam>
    ) {
        try {
            val sb = StringBuilder()
            val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
            val dateLabel = dateFormat.format(Date())

            sb.appendLine("=========================================================")
            sb.appendLine("WARPING MACHINE LOGISTICS & PRODUCTION DISPATCH REGISTRY")
            sb.appendLine("Generated On: $dateLabel")
            sb.appendLine("=========================================================")
            sb.appendLine()

            sb.appendLine("WARPING MACHINE CAPACITY MATRIX")
            sb.appendLine("Machine ID,Assigned Operator,Acceptable Range,Total Beams Warped")
            machines.forEach { m ->
                val mBeams = beams.filter { it.warpingMachineId == m.id }
                sb.appendLine("${escapeCsv(m.id)},${escapeCsv(m.operatorName)},${m.rangeStart}-${m.rangeEnd},${mBeams.size}")
            }
            sb.appendLine()

            sb.appendLine("DETAILED DISPATCH & LOGISTICS TRACKER (ALL BEAMS PRODUCED)")
            sb.appendLine("Beam Number,Warping Machine,Warping Operator(s),Yarn/Fabric Type,Capacity (Cuts),Warp Wage Rate,Created Date,Current Status,Destination Dispatch Point,Transport Handler")

            val itemDateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            beams.sortedByDescending { it.createdTime }.forEach { beam ->
                val createdDateStr = itemDateFormat.format(Date(beam.createdTime))
                val opNamesStr = beam.resolveOperatorNames(machines).joinToString(" & ")
                val destination = when (beam.status) {
                    "WAREHOUSE" -> "Warehouse Area: ${beam.warehouseLocation ?: "General Storage"}"
                    "ON_LOOM" -> "Installed Loom Unit: ${beam.unitId ?: "N/A"} - Loom No: ${beam.loomNumber ?: "N/A"}"
                    "COMPLETED" -> "Completed & Harvested"
                    else -> "Created / Warping Section"
                }
                sb.appendLine(
                    "${escapeCsv(beam.beamNumber)}," +
                    "${escapeCsv(beam.warpingMachineId)}," +
                    "${escapeCsv(opNamesStr)}," +
                    "${escapeCsv(beam.beamType)}," +
                    "${beam.totalCuts}," +
                    "₹${"%.2f".format(beam.operatorRate)}," +
                    "$createdDateStr," +
                    "${escapeCsv(beam.status)}," +
                    "${escapeCsv(destination)}," +
                    "${escapeCsv(beam.transportedBy ?: "N/A")}"
                )
            }

            sb.appendLine()
            sb.appendLine("=========================================================")
            sb.appendLine("End of Warping Machine Registry Report")
            sb.appendLine("=========================================================")

            val fileName = "Warping_Machine_Dispatch_${System.currentTimeMillis()}.csv"
            val file = File(context.cacheDir, fileName)
            val stream = FileOutputStream(file)
            stream.write(sb.toString().toByteArray())
            stream.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Warping Machine Beams Report")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share CSV Report via...").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Failed to compile Warping Machine CSV: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun escapeCsv(value: Any?): String {
        if (value == null) return ""
        val str = value.toString()
        if (str.contains(",") || str.contains("\"") || str.contains("\n") || str.contains("\r")) {
            return "\"" + str.replace("\"", "\"\"") + "\""
        }
        return str
    }
}
