package com.example.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Beam
import com.example.data.GalaRateConfig
import com.example.data.HamalWorker
import com.example.data.WarpingMachine
import com.example.data.effectiveGalaName
import com.example.data.effectiveHamalRate
import com.example.data.effectiveTransportTime
import com.example.data.resolveOperatorNames
import com.example.data.resolveOperatorShares
import com.example.ui.theme.AtelierEmptyState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LoomFlowTheme
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.*

data class OperatorBeamShareEntry(
    val beam: Beam,
    val operatorName: String,
    val earnedShare: Double,
    val coOperatorsCount: Int
)

data class HamalBeamDeliveryEntry(
    val beam: Beam,
    val hamalName: String,
    val galaName: String,
    val rate: Double,
    val transportTimestamp: Long
)

@Composable
fun OperatorSalaryTab(beams: List<Beam>, machines: List<WarpingMachine>) {
    val context = LocalContext.current
    var selectedMonth by remember { mutableStateOf(Calendar.getInstance()) }

    val monthFormatter = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }
    val displayMonth = remember(selectedMonth) { monthFormatter.format(selectedMonth.time) }

    val monthBeams = remember(beams, selectedMonth) {
        val startOfMonth = selectedMonth.clone() as Calendar
        startOfMonth.set(Calendar.DAY_OF_MONTH, 1)
        startOfMonth.set(Calendar.HOUR_OF_DAY, 0)
        startOfMonth.set(Calendar.MINUTE, 0)
        startOfMonth.set(Calendar.SECOND, 0)
        startOfMonth.set(Calendar.MILLISECOND, 0)

        val endOfMonth = startOfMonth.clone() as Calendar
        endOfMonth.add(Calendar.MONTH, 1)

        beams.filter { it.createdTime >= startOfMonth.timeInMillis && it.createdTime < endOfMonth.timeInMillis }
    }

    // Aggregate beam earnings per individual operator (handles multi-operator co-working splits cleanly)
    val salaryByOperator = remember(monthBeams, machines) {
        val displayNames = LinkedHashMap<String, String>()
        val grouped = LinkedHashMap<String, MutableList<OperatorBeamShareEntry>>()

        monthBeams.forEach { beam ->
            val shares = beam.resolveOperatorShares(machines)
            val coCount = shares.size.coerceAtLeast(1)
            shares.forEach { (rawName, shareAmt) ->
                val cleanName = rawName.trim().ifBlank { "Operator (${beam.warpingMachineId})" }
                val key = cleanName.lowercase()
                val canonicalName = displayNames.getOrPut(key) { cleanName }
                grouped.getOrPut(canonicalName) { mutableListOf() }.add(
                    OperatorBeamShareEntry(
                        beam = beam,
                        operatorName = canonicalName,
                        earnedShare = shareAmt,
                        coOperatorsCount = coCount
                    )
                )
            }
        }
        grouped.toMap()
    }

    // Total factory salary uses distinct beams once (no double counting on shared beams)
    val totalFactorySalary = remember(monthBeams) {
        monthBeams.sumOf { it.operatorRate }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            MonthSelectorBar(
                displayMonth = displayMonth,
                onPrevMonth = {
                    val newCal = selectedMonth.clone() as Calendar
                    newCal.add(Calendar.MONTH, -1)
                    selectedMonth = newCal
                },
                onNextMonth = {
                    val newCal = selectedMonth.clone() as Calendar
                    newCal.add(Calendar.MONTH, 1)
                    selectedMonth = newCal
                },
                prevTag = "operator_salary_prev_month",
                nextTag = "operator_salary_next_month"
            )

            // Factory Total Salary Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.heroStart),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, LoomFlowTheme.colors.heroAccent.copy(alpha = 0.45f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FACTORY WARPING PAYROLL",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.heroAccent,
                            fontSize = 11.5.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        val sharedBeamsCount = monthBeams.count { it.resolveOperatorNames(machines).size > 1 }
                        Text(
                            text = if (sharedBeamsCount > 0) {
                                "${monthBeams.size} beams • $sharedBeamsCount shared • ${salaryByOperator.size} operators"
                            } else {
                                "${monthBeams.size} active beams • ${salaryByOperator.size} operators"
                            },
                            color = LoomFlowTheme.colors.heroOnDark.copy(alpha = 0.88f),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "₹%.1f".format(totalFactorySalary),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Operator-wise Salary Ledger",
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = LoomFlowTheme.colors.primary,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (salaryByOperator.isEmpty()) {
                    item {
                        EmptyMonthLedgerCard("No warping output registered in $displayMonth.")
                    }
                } else {
                    items(salaryByOperator.keys.toList()) { operatorName ->
                        val opEntries = salaryByOperator[operatorName] ?: emptyList()
                        val machinesWorked = opEntries.map { it.beam.warpingMachineId }.distinct().joinToString(", ")
                        val sharedCount = opEntries.count { it.coOperatorsCount > 1 }

                        val cal = Calendar.getInstance()
                        val p1Entries = opEntries.filter {
                            cal.timeInMillis = it.beam.createdTime
                            cal.get(Calendar.DAY_OF_MONTH) <= 15
                        }
                        val p2Entries = opEntries.filter {
                            cal.timeInMillis = it.beam.createdTime
                            cal.get(Calendar.DAY_OF_MONTH) > 15
                        }

                        val p1Salary = p1Entries.sumOf { it.earnedShare }
                        val p2Salary = p2Entries.sumOf { it.earnedShare }
                        val opTotal = p1Salary + p2Salary

                        var isExpanded by remember { mutableStateOf(false) }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("operator_salary_card_$operatorName")
                                .clickable { isExpanded = !isExpanded },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.surface),
                            border = BorderStroke(
                                width = if (isExpanded) 1.5.dp else 1.dp,
                                color = if (isExpanded) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.outlineVariant
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 2.5.dp else 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = operatorName,
                                                fontFamily = DisplayFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp,
                                                color = LoomFlowTheme.colors.onSurface
                                            )
                                            if (sharedCount > 0) {
                                                Surface(
                                                    color = LoomFlowTheme.colors.tertiaryContainer,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = "$sharedCount shared",
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = LoomFlowTheme.colors.onTertiaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "Machines: $machinesWorked • ${opEntries.size} Beams",
                                            fontSize = 13.5.sp,
                                            color = LoomFlowTheme.colors.onSurfaceVariant,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "₹%.1f".format(opTotal),
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 21.sp,
                                            color = LoomFlowTheme.colors.primary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                                            tint = LoomFlowTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                PhaseSplitRow(p1Label = "1st to 15th", p1Amount = p1Salary, p2Label = "16th to End", p2Amount = p2Salary)

                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "BEAMS ROLL LEDGER",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        color = LoomFlowTheme.colors.secondary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
                                    opEntries.sortedByDescending { it.beam.createdTime }.forEach { entry ->
                                        val beam = entry.beam
                                        val d = dateFmt.format(Date(beam.createdTime))
                                        val coWorkers = if (entry.coOperatorsCount > 1) {
                                            beam.resolveOperatorNames(machines)
                                                .filterNot { it.equals(operatorName, ignoreCase = true) }
                                        } else {
                                            emptyList()
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${beam.beamNumber} (${beam.beamType}) • ${beam.warpingMachineId}",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = LoomFlowTheme.colors.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "₹%.1f ($d)".format(entry.earnedShare),
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = LoomFlowTheme.colors.primary
                                                )
                                            }
                                            if (entry.coOperatorsCount > 1) {
                                                val coDesc = if (coWorkers.isNotEmpty()) {
                                                    "Split 1/${entry.coOperatorsCount} of ₹%.0f (with ${coWorkers.joinToString(", ")})".format(beam.operatorRate)
                                                } else {
                                                    "Split 1/${entry.coOperatorsCount} of ₹%.0f".format(beam.operatorRate)
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = coDesc,
                                                    fontSize = 12.5.sp,
                                                    color = LoomFlowTheme.colors.tertiary,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = LocalBottomBarClearance.current),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        PdfReportHelper.generateOperatorSalaryPdf(
                            context = context,
                            displayMonth = displayMonth,
                            salaryByOperator = salaryByOperator,
                            totalFactorySalary = totalFactorySalary
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_operator_salary_pdf_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.primary)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        val reportText = buildSalaryReport(
                            month = displayMonth,
                            salaryByOperator = salaryByOperator,
                            totalSalary = totalFactorySalary
                        )
                        shareTextReport(context, reportText, "Operator Salary Report - $displayMonth")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_operator_salary_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.secondary)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Ledger", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun HamalSalaryTab(
    beams: List<Beam>,
    galaRates: List<GalaRateConfig>,
    hamalWorkers: List<HamalWorker>,
    knownGalas: List<String>,
    onSaveGalaRate: (String, Double) -> Unit
) {
    val context = LocalContext.current
    var selectedMonth by remember { mutableStateOf(Calendar.getInstance()) }
    val monthFormatter = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }
    val displayMonth = remember(selectedMonth) { monthFormatter.format(selectedMonth.time) }

    // Inline Gala rate editor state
    var editingGalaName by remember { mutableStateOf<String?>(null) }
    var editingGalaRateInput by remember { mutableStateOf("") }
    var showAddGalaDialog by remember { mutableStateOf(false) }
    var newGalaInput by remember { mutableStateOf("") }
    var newGalaRateInput by remember { mutableStateOf("") }

    val monthRange = remember(selectedMonth) {
        val startOfMonth = selectedMonth.clone() as Calendar
        startOfMonth.set(Calendar.DAY_OF_MONTH, 1)
        startOfMonth.set(Calendar.HOUR_OF_DAY, 0)
        startOfMonth.set(Calendar.MINUTE, 0)
        startOfMonth.set(Calendar.SECOND, 0)
        startOfMonth.set(Calendar.MILLISECOND, 0)

        val endOfMonth = startOfMonth.clone() as Calendar
        endOfMonth.add(Calendar.MONTH, 1)
        startOfMonth.timeInMillis to endOfMonth.timeInMillis
    }

    val monthDispatchedBeams = remember(beams, monthRange) {
        val (startMs, endMs) = monthRange
        beams.filter { beam ->
            val hasGala = beam.status in listOf("WAREHOUSE", "ON_LOOM", "COMPLETED") ||
                !beam.unitId.isNullOrBlank() ||
                !beam.warehouseLocation.isNullOrBlank()
            val tTime = beam.effectiveTransportTime()
            hasGala && tTime >= startMs && tTime < endMs
        }
    }

    val unassignedHamalBeams = remember(monthDispatchedBeams) {
        monthDispatchedBeams.filter { it.transportedBy.isNullOrBlank() }
    }

    val salaryByHamal = remember(monthDispatchedBeams, galaRates) {
        val canonicalNames = LinkedHashMap<String, String>()
        val grouped = LinkedHashMap<String, MutableList<HamalBeamDeliveryEntry>>()

        monthDispatchedBeams
            .filter { !it.transportedBy.isNullOrBlank() }
            .forEach { beam ->
                val rawHamal = beam.transportedBy!!.trim()
                val key = rawHamal.lowercase()
                val displayHamal = canonicalNames.getOrPut(key) { rawHamal }
                val gala = beam.effectiveGalaName()
                val rate = beam.effectiveHamalRate(galaRates)
                val ts = beam.effectiveTransportTime()
                grouped.getOrPut(displayHamal) { mutableListOf() }.add(
                    HamalBeamDeliveryEntry(
                        beam = beam,
                        hamalName = displayHamal,
                        galaName = gala,
                        rate = rate,
                        transportTimestamp = ts
                    )
                )
            }
        grouped.toMap()
    }

    val totalHamalWages = remember(salaryByHamal) {
        salaryByHamal.values.flatten().sumOf { it.rate }
    }
    val totalDeliveries = remember(salaryByHamal) {
        salaryByHamal.values.sumOf { it.size }
    }

    // Combined Gala list from known Galas + configured GalaRates
    val allDisplayGalas = remember(knownGalas, galaRates) {
        val merged = LinkedHashMap<String, String>()
        (galaRates.map { it.galaName } + knownGalas).forEach { gala ->
            val trimmed = gala.trim()
            if (trimmed.isNotEmpty() && !merged.containsKey(trimmed.lowercase())) {
                merged[trimmed.lowercase()] = trimmed
            }
        }
        merged.values.toList()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            MonthSelectorBar(
                displayMonth = displayMonth,
                onPrevMonth = {
                    val newCal = selectedMonth.clone() as Calendar
                    newCal.add(Calendar.MONTH, -1)
                    selectedMonth = newCal
                },
                onNextMonth = {
                    val newCal = selectedMonth.clone() as Calendar
                    newCal.add(Calendar.MONTH, 1)
                    selectedMonth = newCal
                },
                prevTag = "hamal_salary_prev_month",
                nextTag = "hamal_salary_next_month"
            )

            // Total Hamal Wages Summary Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.heroStart),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, LoomFlowTheme.colors.heroAccent.copy(alpha = 0.45f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HAMAL GALA WAGES TOTAL",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.heroAccent,
                            fontSize = 11.5.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "$totalDeliveries deliveries • ${salaryByHamal.size} active Hamals (${hamalWorkers.size} saved)",
                            color = LoomFlowTheme.colors.heroOnDark.copy(alpha = 0.88f),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "₹%.1f".format(totalHamalWages),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Gala Rate Quick Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                allDisplayGalas.forEach { gala ->
                    val configured = galaRates.find { it.galaName.trim().equals(gala, ignoreCase = true) }?.hamalRate
                    val isConfigured = configured != null && configured > 0.0
                    FilterChip(
                        selected = isConfigured,
                        onClick = {
                            editingGalaName = gala
                            editingGalaRateInput = if (configured != null && configured > 0.0) "%.0f".format(configured) else ""
                        },
                        label = {
                            Text(
                                text = if (isConfigured) "$gala: ₹%.0f".format(configured) else "$gala: Set Rate",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isConfigured) Icons.Default.Warehouse else Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        modifier = Modifier.testTag("gala_rate_chip_$gala")
                    )
                }

                AssistChip(
                    onClick = {
                        newGalaInput = ""
                        newGalaRateInput = ""
                        showAddGalaDialog = true
                    },
                    label = { Text("+ Add Gala Rate", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("add_gala_rate_chip")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (unassignedHamalBeams.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.tertiaryContainer.copy(alpha = 0.65f)),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.tertiary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = "Missing Hamal Assignment",
                                    tint = LoomFlowTheme.colors.onTertiaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${unassignedHamalBeams.size} Gala beam(s) missing Hamal name",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = LoomFlowTheme.colors.onTertiaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "Beams: ${unassignedHamalBeams.take(4).joinToString(", ") { it.beamNumber }}${if (unassignedHamalBeams.size > 4) "…" else ""}. Open Beam Management → Edit Hamal / Rate to include them.",
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                        color = LoomFlowTheme.colors.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Hamal-wise Gala Salary Ledger",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = LoomFlowTheme.colors.primary
                    )
                }

                if (salaryByHamal.isEmpty()) {
                    item {
                        EmptyMonthLedgerCard("No Hamal beam deliveries recorded in $displayMonth.")
                    }
                } else {
                    items(salaryByHamal.keys.toList()) { hamalName ->
                        val entries = salaryByHamal[hamalName] ?: emptyList()
                        val cal = Calendar.getInstance()
                        val p1Salary = entries.filter {
                            cal.timeInMillis = it.transportTimestamp
                            cal.get(Calendar.DAY_OF_MONTH) <= 15
                        }.sumOf { it.rate }
                        val p2Salary = entries.filter {
                            cal.timeInMillis = it.transportTimestamp
                            cal.get(Calendar.DAY_OF_MONTH) > 15
                        }.sumOf { it.rate }
                        val hamalTotal = p1Salary + p2Salary

                        val galaGroups = entries.groupBy { it.galaName }
                        val unratedCount = entries.count { it.rate <= 0.0 }
                        var isExpanded by remember { mutableStateOf(false) }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hamal_salary_card_$hamalName")
                                .clickable { isExpanded = !isExpanded },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.surface),
                            border = BorderStroke(
                                width = if (isExpanded) 1.5.dp else 1.dp,
                                color = if (isExpanded) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.outlineVariant
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 2.5.dp else 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = hamalName,
                                                fontFamily = DisplayFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp,
                                                color = LoomFlowTheme.colors.onSurface
                                            )
                                            if (unratedCount > 0) {
                                                Surface(
                                                    color = LoomFlowTheme.colors.errorContainer,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = "$unratedCount unrated",
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = LoomFlowTheme.colors.onErrorContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "${entries.size} Beams Moved • ${galaGroups.size} Gala(s)",
                                            fontSize = 13.5.sp,
                                            color = LoomFlowTheme.colors.onSurfaceVariant,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "₹%.1f".format(hamalTotal),
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 21.sp,
                                            color = LoomFlowTheme.colors.primary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                                            tint = LoomFlowTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Gala breakdown summary pills
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    galaGroups.forEach { (gala, galaEntries) ->
                                        val avgGalaRate = galaEntries.map { it.rate }.distinct().singleOrNull()
                                        val label = if (avgGalaRate != null && avgGalaRate > 0.0) {
                                            "$gala: ${galaEntries.size}×₹%.0f".format(avgGalaRate)
                                        } else {
                                            val galaSum = galaEntries.sumOf { it.rate }
                                            if (galaSum > 0.0) "$gala: ${galaEntries.size} (₹%.0f)".format(galaSum)
                                            else "$gala: ${galaEntries.size} (Rate ₹0)"
                                        }
                                        Surface(
                                            color = if (galaEntries.any { it.rate <= 0.0 })
                                                LoomFlowTheme.colors.errorContainer.copy(alpha = 0.65f)
                                            else
                                                LoomFlowTheme.colors.secondaryContainer.copy(alpha = 0.7f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (galaEntries.any { it.rate <= 0.0 })
                                                    LoomFlowTheme.colors.onErrorContainer
                                                else
                                                    LoomFlowTheme.colors.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                PhaseSplitRow(p1Label = "1st to 15th", p1Amount = p1Salary, p2Label = "16th to End", p2Amount = p2Salary)

                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "GALA DELIVERY LEDGER",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        color = LoomFlowTheme.colors.secondary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
                                    entries.sortedByDescending { it.transportTimestamp }.forEach { entry ->
                                        val d = dateFmt.format(Date(entry.transportTimestamp))
                                        val destLabel = entry.beam.loomNumber?.let { "${entry.galaName} • L-$it" } ?: entry.galaName
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${entry.beam.beamNumber} (${entry.beam.beamType})",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = LoomFlowTheme.colors.onSurface
                                                )
                                                Text(
                                                    text = "Gala: $destLabel • $d",
                                                    fontSize = 12.5.sp,
                                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "₹%.1f".format(entry.rate),
                                                fontFamily = MonoFontFamily,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (entry.rate > 0.0) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = LocalBottomBarClearance.current),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        PdfReportHelper.generateHamalSalaryPdf(
                            context = context,
                            displayMonth = displayMonth,
                            salaryByHamal = salaryByHamal,
                            totalHamalWages = totalHamalWages
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_hamal_salary_pdf_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.primary)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        val reportText = buildHamalSalaryReport(
                            month = displayMonth,
                            salaryByHamal = salaryByHamal,
                            totalHamalWages = totalHamalWages
                        )
                        shareTextReport(context, reportText, "Hamal Gala Salary Report - $displayMonth")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_hamal_salary_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.secondary)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Ledger", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }

    // Inline Quick-Edit Gala Rate Dialog
    editingGalaName?.let { galaTarget ->
        AlertDialog(
            onDismissRequest = { editingGalaName = null },
            title = { Text("Set Rate for $galaTarget", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Hamal wage per beam delivered to $galaTarget (₹).",
                        fontSize = 13.sp,
                        color = LoomFlowTheme.colors.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = editingGalaRateInput,
                        onValueChange = { editingGalaRateInput = it },
                        label = { Text("Hamal Rate (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_edit_gala_rate_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = editingGalaRateInput.toDoubleOrNull()
                        if (parsed != null && parsed >= 0.0) {
                            onSaveGalaRate(galaTarget, parsed)
                            editingGalaName = null
                        }
                    },
                    modifier = Modifier.testTag("quick_edit_gala_rate_save_button")
                ) {
                    Text("Save Rate")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingGalaName = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddGalaDialog) {
        AlertDialog(
            onDismissRequest = { showAddGalaDialog = false },
            title = { Text("Add Gala Hamal Rate", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newGalaInput,
                        onValueChange = { newGalaInput = it },
                        label = { Text("Gala / Unit / Warehouse Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_gala_name_input")
                    )
                    OutlinedTextField(
                        value = newGalaRateInput,
                        onValueChange = { newGalaRateInput = it },
                        label = { Text("Hamal Rate per Beam (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_gala_rate_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val galaClean = newGalaInput.trim()
                        val rateVal = newGalaRateInput.toDoubleOrNull()
                        if (galaClean.isNotEmpty() && rateVal != null && rateVal >= 0.0) {
                            onSaveGalaRate(galaClean, rateVal)
                            showAddGalaDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_new_gala_rate_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddGalaDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MonthSelectorBar(
    displayMonth: String,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    prevTag: String,
    nextTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = LoomFlowTheme.colors.surface,
        border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "Calendar Icon",
                    tint = LoomFlowTheme.colors.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = displayMonth,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = LoomFlowTheme.colors.onSurface
                )
            }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevMonth,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(prevTag)
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Previous Month",
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = "Switch",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = LoomFlowTheme.colors.onSurfaceVariant
            )

            IconButton(
                onClick = onNextMonth,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(nextTag)
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Next Month",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        }
    }
}

@Composable
private fun PhaseSplitRow(
    p1Label: String,
    p1Amount: Double,
    p2Label: String,
    p2Amount: Double
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.45f))
                .padding(14.dp)
        ) {
            Column {
                Text(
                    text = p1Label.uppercase(),
                    fontFamily = MonoFontFamily,
                    fontSize = 11.5.sp,
                    color = LoomFlowTheme.colors.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "₹%.1f".format(p1Amount),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = LoomFlowTheme.colors.onSurface
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.45f))
                .padding(14.dp)
        ) {
            Column {
                Text(
                    text = p2Label.uppercase(),
                    fontFamily = MonoFontFamily,
                    fontSize = 11.5.sp,
                    color = LoomFlowTheme.colors.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "₹%.1f".format(p2Amount),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = LoomFlowTheme.colors.onSurface
                )
            }
        }
    }
}

@Composable
private fun EmptyMonthLedgerCard(message: String) {
    AtelierEmptyState(
        title = "No Payroll Entries",
        subtitle = message,
        icon = Icons.Default.Payments,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

fun buildSalaryReport(
    month: String,
    salaryByOperator: Map<String, List<OperatorBeamShareEntry>>,
    totalSalary: Double
): String {
    val sb = StringBuilder()
    sb.appendLine("==================================================")
    sb.appendLine("OPERATOR-WISE SALARY REPORT - $month")
    sb.appendLine("==================================================")

    if (salaryByOperator.isEmpty()) {
        sb.appendLine("\nNo output registered for this month.")
    } else {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        salaryByOperator.forEach { (operatorName, opEntries) ->
            sb.appendLine("\nOperator Name: $operatorName")
            val machinesWorked = opEntries.map { it.beam.warpingMachineId }.distinct().joinToString(", ")
            sb.appendLine("Machines Worked: $machinesWorked")

            val calendar = Calendar.getInstance()
            val phase1 = opEntries.filter {
                calendar.timeInMillis = it.beam.createdTime
                calendar.get(Calendar.DAY_OF_MONTH) <= 15
            }
            val phase2 = opEntries.filter {
                calendar.timeInMillis = it.beam.createdTime
                calendar.get(Calendar.DAY_OF_MONTH) > 15
            }

            val s1 = phase1.sumOf { it.earnedShare }
            val s2 = phase2.sumOf { it.earnedShare }

            sb.appendLine(" - Phase 1 (1st to 15th): ₹%.2f (${phase1.size} beams)".format(s1))
            phase1.forEach { entry ->
                val d = dateFormat.format(Date(entry.beam.createdTime))
                val splitTag = if (entry.coOperatorsCount > 1) " [1/${entry.coOperatorsCount} of ₹%.0f]".format(entry.beam.operatorRate) else ""
                sb.appendLine("    * ${entry.beam.beamNumber} (${entry.beam.beamType}): ₹%.2f$splitTag (on $d)".format(entry.earnedShare))
            }

            sb.appendLine(" - Phase 2 (16th to End): ₹%.2f (${phase2.size} beams)".format(s2))
            phase2.forEach { entry ->
                val d = dateFormat.format(Date(entry.beam.createdTime))
                val splitTag = if (entry.coOperatorsCount > 1) " [1/${entry.coOperatorsCount} of ₹%.0f]".format(entry.beam.operatorRate) else ""
                sb.appendLine("    * ${entry.beam.beamNumber} (${entry.beam.beamType}): ₹%.2f$splitTag (on $d)".format(entry.earnedShare))
            }
            sb.appendLine(" - Operator Total Salary: ₹%.2f".format(s1 + s2))
            sb.appendLine("--------------------------------------------------")
        }
    }

    sb.appendLine("\n==================================================")
    sb.appendLine("GRAND TOTAL FACTORY SALARY: ₹%.2f".format(totalSalary))
    sb.appendLine("==================================================")
    return sb.toString()
}

fun buildHamalSalaryReport(
    month: String,
    salaryByHamal: Map<String, List<HamalBeamDeliveryEntry>>,
    totalHamalWages: Double
): String {
    val sb = StringBuilder()
    sb.appendLine("==================================================")
    sb.appendLine("HAMAL GALA-WISE SALARY REPORT - $month")
    sb.appendLine("==================================================")

    if (salaryByHamal.isEmpty()) {
        sb.appendLine("\nNo Hamal deliveries recorded for this month.")
    } else {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        salaryByHamal.forEach { (hamalName, entries) ->
            sb.appendLine("\nHamal Name: $hamalName")
            val galaSummary = entries.groupBy { it.galaName }
                .entries.joinToString(", ") { (gala, list) -> "$gala (${list.size})" }
            sb.appendLine("Galas Served: $galaSummary")

            val cal = Calendar.getInstance()
            val p1 = entries.filter {
                cal.timeInMillis = it.transportTimestamp
                cal.get(Calendar.DAY_OF_MONTH) <= 15
            }
            val p2 = entries.filter {
                cal.timeInMillis = it.transportTimestamp
                cal.get(Calendar.DAY_OF_MONTH) > 15
            }
            val s1 = p1.sumOf { it.rate }
            val s2 = p2.sumOf { it.rate }

            sb.appendLine(" - Phase 1 (1st to 15th): ₹%.2f (${p1.size} beams)".format(s1))
            p1.forEach { entry ->
                val d = dateFormat.format(Date(entry.transportTimestamp))
                sb.appendLine("    * ${entry.beam.beamNumber} -> ${entry.galaName}: ₹%.2f ($d)".format(entry.rate))
            }
            sb.appendLine(" - Phase 2 (16th to End): ₹%.2f (${p2.size} beams)".format(s2))
            p2.forEach { entry ->
                val d = dateFormat.format(Date(entry.transportTimestamp))
                sb.appendLine("    * ${entry.beam.beamNumber} -> ${entry.galaName}: ₹%.2f ($d)".format(entry.rate))
            }
            sb.appendLine(" - Hamal Total Gala Wages: ₹%.2f".format(s1 + s2))
            sb.appendLine("--------------------------------------------------")
        }
    }

    sb.appendLine("\n==================================================")
    sb.appendLine("GRAND TOTAL HAMAL WAGES: ₹%.2f".format(totalHamalWages))
    sb.appendLine("==================================================")
    return sb.toString()
}

fun shareTextReport(context: Context, text: String, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share Report via..."))
}
