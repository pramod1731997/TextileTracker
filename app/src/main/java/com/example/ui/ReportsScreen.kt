package com.example.ui

import androidx.compose.animation.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Beam
import com.example.data.GalaRateConfig
import com.example.data.Taka
import com.example.data.Powerloom
import com.example.data.WarpingMachine
import com.example.ui.theme.AtelierTopBar
import com.example.ui.theme.ColorOSSuccess
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.data.effectiveHamalRate
import com.example.data.resolveOperatorNames
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.Brush

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(viewModel: TextileViewModel) {
    val context = LocalContext.current
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val machines by viewModel.allMachines.collectAsStateWithLifecycle()
    val powerlooms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val loomRemainingTakaCounts by viewModel.loomRemainingTakaCounts.collectAsStateWithLifecycle()
    val galaRates by viewModel.allGalaRates.collectAsStateWithLifecycle()
    val hamalWorkers by viewModel.allHamalWorkers.collectAsStateWithLifecycle()
    val knownGalaNames by viewModel.knownGalaNames.collectAsStateWithLifecycle()

    var reportPeriod by remember { mutableStateOf("WEEKLY") } // WEEKLY, MONTHLY, CUSTOM

    val now = remember { System.currentTimeMillis() }
    
    var customStartDate by remember { mutableStateOf(now - 7L * 24 * 60 * 60 * 1000L) }
    var customEndDate by remember { mutableStateOf(now) }
    
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    val startDatePickerState = rememberDatePickerState(initialSelectedDateMillis = customStartDate)
    val endDatePickerState = rememberDatePickerState(initialSelectedDateMillis = customEndDate)
    
    var calculatorDate by remember { mutableStateOf(now) }
    var showCalculatorPicker by remember { mutableStateOf(false) }
    val calculatorDatePickerState = rememberDatePickerState(initialSelectedDateMillis = calculatorDate)

    var dailyReportDate by remember { mutableStateOf(now) }
    var showDailyReportPicker by remember { mutableStateOf(false) }
    val dailyReportDatePickerState = rememberDatePickerState(initialSelectedDateMillis = dailyReportDate)
    
    val periodBeams = remember(beams, reportPeriod, customStartDate, customEndDate) {
        val thresh = if (reportPeriod == "WEEKLY") now - 7L * 24 * 60 * 60 * 1000L
                     else if (reportPeriod == "MONTHLY") {
                         val cal = java.util.Calendar.getInstance()
                         cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
                         cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                         cal.set(java.util.Calendar.MINUTE, 0)
                         cal.set(java.util.Calendar.SECOND, 0)
                         cal.set(java.util.Calendar.MILLISECOND, 0)
                         cal.timeInMillis
                     }
                     else 0L
        if (reportPeriod != "CUSTOM") {
            beams.filter { it.createdTime >= thresh }
        } else {
            beams.filter { it.createdTime in customStartDate..customEndDate }
        }
    }

    val periodProducedTakas = remember(takas, reportPeriod, customStartDate, customEndDate) {
        val thresh = if (reportPeriod == "WEEKLY") now - 7L * 24 * 60 * 60 * 1000L
                     else if (reportPeriod == "MONTHLY") {
                         val cal = java.util.Calendar.getInstance()
                         cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
                         cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                         cal.set(java.util.Calendar.MINUTE, 0)
                         cal.set(java.util.Calendar.SECOND, 0)
                         cal.set(java.util.Calendar.MILLISECOND, 0)
                         cal.timeInMillis
                     }
                     else 0L
        takas.filter { it.status == "PRODUCED" }.filter {
            val tTime = it.updateTime ?: 0L
            if (reportPeriod != "CUSTOM") {
                tTime >= thresh
            } else {
                tTime in customStartDate..customEndDate
            }
        }
    }

    // Calculate metrics
    val totalMeters = periodProducedTakas.sumOf { it.meter }
    val totalWeight = periodProducedTakas.sumOf { it.weight }
    val avgWeightPerMeter = if (totalMeters > 0) totalWeight / totalMeters else 0.0
    val totalTakasCount = periodProducedTakas.size

    var activeTab by remember { mutableStateOf("PERFORMANCE") }

    Scaffold(
        containerColor = Color.Transparent,
        // Host Scaffold already owns system bars and navigation insets.
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            AtelierTopBar(
                eyebrow = "Analytics & Payroll",
                title = "Reports & Salary"
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 912.dp)
                    .fillMaxWidth()
            ) {
                // Main Top Tabs styled elegantly with responsive custom pill surfaces and rich icons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        "PERFORMANCE" to Pair("Yield Performance", Icons.AutoMirrored.Filled.TrendingUp),
                        "LOOMS" to Pair("Loom TAKA Balance", Icons.AutoMirrored.Filled.FactCheck),
                        "WARPING" to Pair("Warping Reports", Icons.Default.PrecisionManufacturing),
                        "SALARY" to Pair("Operator Salary", Icons.Default.Payments),
                        "HAMAL_SALARY" to Pair("Hamal Salary", Icons.Default.LocalShipping),
                        "CALCULATOR" to Pair("Cost & Profit Tool", Icons.Default.Calculate)
                    ).forEach { (key, pair) ->
                        val (label, icon) = pair
                        val isSelected = activeTab == key
                        val contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val itemBgColor = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        val borderStroke = if (isSelected) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        }

                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeTab = key }
                                .testTag("tab_reports_$key"),
                            color = itemBgColor,
                            shape = RoundedCornerShape(12.dp),
                            border = borderStroke,
                            shadowElevation = if (isSelected) 2.dp else 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = contentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = contentColor
                                )
                            }
                        }
                    }
                }

            Spacer(modifier = Modifier.height(16.dp))

            if (activeTab == "PERFORMANCE") {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .testTag("reports_scroll_column"),
                    contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Period Toggle Tab Row
                    item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val periods = listOf("WEEKLY" to "Weekly", "MONTHLY" to "Monthly", "CUSTOM" to "Custom")
                        periods.forEach { (key, title) ->
                            val isSelected = reportPeriod == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else Color.Transparent
                                    )
                                    .clickable { reportPeriod = key }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                    if (reportPeriod == "CUSTOM") {
                        val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Start Date
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable { showStartPicker = true }
                                    .padding(12.dp)
                            ) {
                                Text("Start: ${dateFormatter.format(Date(customStartDate))}", fontSize = 12.sp)
                            }
                            // End Date
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable { showEndPicker = true }
                                    .padding(12.dp)
                            ) {
                                Text("End: ${dateFormatter.format(Date(customEndDate))}", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Summary Title Banner
            item {
                Text(
                    text = "Cumulative Performance Summary",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            // Cards showing major metrics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "TAKAs Produced",
                        value = "$totalTakasCount rolls",
                        icon = Icons.Default.Inventory,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Meters Produced",
                        value = "%.2f m".format(totalMeters),
                        icon = Icons.Default.Straighten,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Fabric Net Weight",
                        value = "%.3f kg".format(totalWeight),
                        icon = Icons.Default.Scale,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Average Weight Ratio",
                        value = "%.3f kg/m".format(avgWeightPerMeter),
                        icon = Icons.Default.BarChart,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2.5 Gala Remaining Stock Calculator Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("gala_remaining_calculator_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Gala Taka Balance Stock",
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    "View remaining cuts in Gala up to a specific date",
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val df = remember { SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()) }
                        Button(
                            onClick = { showCalculatorPicker = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gala_calc_date_button")
                        ) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("As of Date: ${df.format(Date(calculatorDate))}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Compute remaining cuts stock
                        val remainingCounts = remember(beams, takas, powerlooms, calculatorDate) {
                            val cal = Calendar.getInstance()
                            cal.timeInMillis = calculatorDate
                            cal.set(Calendar.HOUR_OF_DAY, 23)
                            cal.set(Calendar.MINUTE, 59)
                            cal.set(Calendar.SECOND, 59)
                            cal.set(Calendar.MILLISECOND, 999)
                            val endOfTargetDate = cal.timeInMillis

                            val unitIds = powerlooms.map { it.unitId }.distinct().sorted()
                            val countsMap = unitIds.associateWith { 0 }.toMutableMap()

                            beams.forEach { beam ->
                                if (beam.createdTime <= endOfTargetDate) {
                                    val beamTakas = takas.filter { it.beamId == beam.id }
                                    val producedOnOrBefore = beamTakas.count {
                                        it.status == "PRODUCED" && it.updateTime != null && it.updateTime <= endOfTargetDate
                                    }
                                    val remainingOnDate = (beam.totalCuts - producedOnOrBefore).coerceAtLeast(0)
                                    
                                    if (remainingOnDate > 0) {
                                        val targetUnit = beam.unitId ?: beam.warehouseLocation
                                        if (targetUnit != null) {
                                            countsMap[targetUnit] = (countsMap[targetUnit] ?: 0) + remainingOnDate
                                        }
                                    }
                                }
                            }
                            countsMap
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            remainingCounts.forEach { (unit, count) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = unit,
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "$count cuts left",
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Default.Inventory,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("export_center_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Production Export Center",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        
                        Text(
                            "Export comprehensive plant production logs, warping operator credit values, machine yields, and complete cut statistics.",
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // GROUP 1: Selected Filtered Period
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val customRangeDf = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
                            val activePeriodLabel = if (reportPeriod == "CUSTOM") {
                                "Custom (${customRangeDf.format(Date(customStartDate))} - ${customRangeDf.format(Date(customEndDate))})"
                            } else {
                                reportPeriod.lowercase().replaceFirstChar { it.uppercase() }
                            }

                            Text(
                                "ACTIVE FILTERED PERIOD: ${activePeriodLabel.uppercase()}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        ExcelExportHelper.exportAllDetailsToCsv(
                                            context = context,
                                            beams = periodBeams,
                                            takas = periodProducedTakas,
                                            machines = machines,
                                            title = "FILTERED YIELD LEDGER ($reportPeriod)",
                                            shareSubject = "Filtered Period Textile Excel Ledger",
                                            galaRates = galaRates
                                        )
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Period Excel", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        PdfReportHelper.generateYieldPerformancePdf(
                                            context = context,
                                            reportPeriod = reportPeriod,
                                            customStartDate = customStartDate,
                                            customEndDate = customEndDate,
                                            periodProducedTakas = periodProducedTakas,
                                            periodBeams = periodBeams,
                                            allBeams = beams,
                                            machines = machines,
                                            pdfTitle = "YIELD PERFORMANCE LEDGER"
                                        )
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Period PDF", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // GROUP 2: All Time Full Ledger
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "ALL-TIME COMPLETE FACTORY REGISTRY",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        ExcelExportHelper.exportAllDetailsToCsv(
                                            context = context,
                                            beams = beams,
                                            takas = takas,
                                            machines = machines,
                                            title = "COMPLETE FACTORY DATA EXCEL LEDGER",
                                            shareSubject = "All-Time Complete Textile Excel Registry",
                                            galaRates = galaRates
                                        )
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("All-Time Excel", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        PdfReportHelper.generateYieldPerformancePdf(
                                            context = context,
                                            reportPeriod = "ALL-TIME",
                                            customStartDate = 0L,
                                            customEndDate = System.currentTimeMillis(),
                                            periodProducedTakas = takas.filter { it.status == "PRODUCED" },
                                            periodBeams = beams,
                                            allBeams = beams,
                                            machines = machines,
                                            pdfTitle = "COMPLETE SYSTEM LEDGER"
                                        )
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("All-Time PDF", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Daily Report Center Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("daily_report_hub_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Daily Transactions Hub",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Text(
                            "Compile and export granular production transactions, roll yields, and operator wages for a selected working day.",
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Selected Date Button
                        val dayFormat = remember { SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()) }
                        val dailyFileDateFormat = remember { SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()) }
                        OutlinedButton(
                            onClick = { showDailyReportPicker = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Report Date: ${dayFormat.format(Date(dailyReportDate))}",
                                color = MaterialTheme.colorScheme.secondary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Daily Actions row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Helper computing 24 Hours Bounds
                            val (dayStart, dayEnd) = remember(dailyReportDate) {
                                val cal = Calendar.getInstance()
                                cal.timeInMillis = dailyReportDate
                                cal.set(Calendar.HOUR_OF_DAY, 0)
                                cal.set(Calendar.MINUTE, 0)
                                cal.set(Calendar.SECOND, 0)
                                cal.set(Calendar.MILLISECOND, 0)
                                val start = cal.timeInMillis

                                cal.set(Calendar.HOUR_OF_DAY, 23)
                                cal.set(Calendar.MINUTE, 59)
                                cal.set(Calendar.SECOND, 59)
                                cal.set(Calendar.MILLISECOND, 999)
                                start to cal.timeInMillis
                            }

                            val dailyBeams = remember(beams, dayStart, dayEnd) {
                                beams.filter { it.createdTime in dayStart..dayEnd }
                            }
                            val dailyProducedTakas = remember(takas, dayStart, dayEnd) {
                                takas.filter { it.status == "PRODUCED" && (it.updateTime ?: 0L) in dayStart..dayEnd }
                            }

                            // Daily Excel
                            Button(
                                onClick = {
                                    val dateStr = dailyFileDateFormat.format(Date(dailyReportDate))
                                    ExcelExportHelper.exportAllDetailsToCsv(
                                        context = context,
                                        beams = dailyBeams,
                                        takas = dailyProducedTakas,
                                        machines = machines,
                                        title = "DAILY WORK LEDGER ($dateStr)",
                                        shareSubject = "Daily Textile Ledger ($dateStr)",
                                        galaRates = galaRates
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Daily Excel", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            }

                            // Daily PDF
                            Button(
                                onClick = {
                                    PdfReportHelper.generateYieldPerformancePdf(
                                        context = context,
                                        reportPeriod = "CUSTOM",
                                        customStartDate = dayStart,
                                        customEndDate = dayEnd,
                                        periodProducedTakas = dailyProducedTakas,
                                        periodBeams = dailyBeams,
                                        allBeams = beams,
                                        machines = machines,
                                        pdfTitle = "DAILY WORK LEDGER"
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Daily PDF", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Warping Machines Beam Tally Chart/Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Warping Machines Output",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(Icons.Default.PrecisionManufacturing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        
                        Spacer(modifier = Modifier.height(14.dp))
                        
                        if (machines.isEmpty()) {
                            Text("No warping machines configured.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            machines.forEach { machine ->
                                val createdCount = periodBeams.count { it.warpingMachineId == machine.id }
                                val maxBeams = periodBeams.groupBy { it.warpingMachineId }.mapValues { it.value.size }.values.maxOrNull() ?: 1
                                val progress = if (maxBeams > 0) createdCount.toFloat() / maxBeams else 0f

                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(machine.id, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text("$createdCount beams", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Powerloom Unit Output breakdown
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Loom Units Fabrication Output",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(Icons.Default.Factory, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Extract Unit yield
                        val beamsMap = remember(beams) { beams.associateBy { it.id } }
                        val unitTakaMap = remember(periodProducedTakas, beamsMap) {
                            periodProducedTakas.groupBy { taka ->
                                beamsMap[taka.beamId]?.unitId ?: "Unknown/Archived"
                            }
                        }

                        if (unitTakaMap.isEmpty()) {
                            Text(
                                "No production recorded in this time range.",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            )
                        } else {
                            unitTakaMap.forEach { (unitId, takasInUnit) ->
                                val totalUnitMeters = takasInUnit.sumOf { it.meter }
                                val count = takasInUnit.size
                                val maxCuts = unitTakaMap.values.map { it.size }.maxOrNull() ?: 1
                                val progress = if (maxCuts > 0) count.toFloat() / maxCuts else 0f

                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(unitId, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            Text("%.1f meters".format(totalUnitMeters), fontFamily = MonoFontFamily, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("$count cuts (TAKA)", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = MaterialTheme.colorScheme.secondary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Material List breakdown
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "Production Output by Material Class",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        val beamsMap = remember(beams) { beams.associateBy { it.id } }
                        val materialGrouping = remember(periodProducedTakas, beamsMap) {
                            periodProducedTakas.groupBy { taka ->
                                beamsMap[taka.beamId]?.beamType ?: "Unassigned"
                            }
                        }

                        if (materialGrouping.isEmpty()) {
                            Text("No materials output recorded.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            materialGrouping.forEach { (type, list) ->
                                val meters = list.sumOf { it.meter }
                                val avgRatio = if (meters > 0) list.sumOf { it.weight } / meters else 0.0

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(type, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("%.1f m total".format(meters), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Ratio: %.3f kg/m".format(avgRatio), fontFamily = MonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 4.dp))
                            }
                        } // Closes else
                    } // Closes Column
                } // Closes Card
            } // Closes item
            } // Closes LazyColumn
        } else if (activeTab == "LOOMS") {
            LoomTakaReportTab(powerlooms, beams, takas)
        } else if (activeTab == "WARPING") {
            WarpingMachineReportTab(machines, beams, galaRates)
        } else if (activeTab == "SALARY") {
            OperatorSalaryTab(beams, machines)
        } else if (activeTab == "HAMAL_SALARY") {
            HamalSalaryTab(
                beams = beams,
                galaRates = galaRates,
                hamalWorkers = hamalWorkers,
                knownGalas = knownGalaNames,
                onSaveGalaRate = { gala, rate -> viewModel.saveGalaRate(gala, rate) }
            )
        } else if (activeTab == "CALCULATOR") {
            LoomProfitCalculatorTab()
        }
        } // Closes Column
        } // Closes Box
    } // Closes Scaffold
    
    if (showStartPicker) {
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = { 
                    customStartDate = startDatePickerState.selectedDateMillis ?: customStartDate
                    showStartPicker = false 
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = startDatePickerState)
        }
    }

    if (showEndPicker) {
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = { 
                    customEndDate = endDatePickerState.selectedDateMillis ?: customEndDate
                    showEndPicker = false 
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = endDatePickerState)
        }
    }

    if (showCalculatorPicker) {
        DatePickerDialog(
            onDismissRequest = { showCalculatorPicker = false },
            confirmButton = {
                TextButton(onClick = { 
                    calculatorDate = calculatorDatePickerState.selectedDateMillis ?: calculatorDate
                    showCalculatorPicker = false 
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showCalculatorPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = calculatorDatePickerState)
        }
    }

    if (showDailyReportPicker) {
        DatePickerDialog(
            onDismissRequest = { showDailyReportPicker = false },
            confirmButton = {
                TextButton(onClick = { 
                    dailyReportDate = dailyReportDatePickerState.selectedDateMillis ?: dailyReportDate
                    showDailyReportPicker = false 
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDailyReportPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dailyReportDatePickerState)
        }
    }
} // Closes ReportsScreen

fun buildComprehensiveYieldReport(
    beams: List<Beam>,
    takas: List<Taka>,
    machines: List<com.example.data.WarpingMachine>
): String {
    val sb = StringBuilder()
    sb.appendLine("==================================================")
    sb.appendLine("COMPLETE FACTORY YIELD & PERFORMANCE REPORT")
    val dStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
    sb.appendLine("Generated on: $dStr")
    sb.appendLine("==================================================")
    
    // Overall Metrics
    val completedTakas = takas.filter { it.status == "PRODUCED" }
    val totalMeters = completedTakas.sumOf { it.meter }
    val totalWeight = completedTakas.sumOf { it.weight }
    val avgWeightPerMeter = if (totalMeters > 0) totalWeight / totalMeters else 0.0
    
    sb.appendLine("\n[OVERALL PERFORMANCE METRICS]")
    sb.appendLine("Total Beams Registered: ${beams.size}")
    sb.appendLine("Total TAKAs Reaped (Cuts): ${completedTakas.size}")
    sb.appendLine("Total Fabric Length: %.1f meters".format(totalMeters))
    sb.appendLine("Total Fabric Net Weight: %.1f kg".format(totalWeight))
    sb.appendLine("Average Fabric Density Ratio: %.4f kg/m".format(avgWeightPerMeter))
    
    // Warping Machines Output
    sb.appendLine("\n[WARPING MACHINES OUTPUT BREAKDOWN]")
    if (machines.isEmpty()) {
         sb.appendLine("No configured warping machines.")
    } else {
         machines.forEach { machine ->
             val count = beams.count { it.warpingMachineId == machine.id }
             val opName = machine.operatorName.ifEmpty { "Unassigned" }
             sb.appendLine(" - ${machine.id} (Operator: $opName): $count beams registered")
         }
    }
    
    // Powerloom Units Output
    sb.appendLine("\n[POWERLOOM UNITS FABRICATION OUTPUT]")
    val beamsMap = beams.associateBy { it.id }
    val unitTakaMap = completedTakas.groupBy { taka ->
        beamsMap[taka.beamId]?.unitId ?: "Unknown Unit"
    }
    if (unitTakaMap.isEmpty()) {
        sb.appendLine("No powerloom unit output recorded.")
    } else {
        unitTakaMap.forEach { (unitId, list) ->
            val meters = list.sumOf { it.meter }
            val cuts = list.size
            sb.appendLine(" - $unitId: $cuts TAKAs reaped, total length %.1f meters".format(meters))
        }
    }
    
    // Material Classes
    sb.appendLine("\n[MATERIAL CLASS FABRICATION ANALYSIS]")
    val materialsMap = completedTakas.groupBy { taka ->
        beamsMap[taka.beamId]?.beamType ?: "Unassigned"
    }
    if (materialsMap.isEmpty()) {
         sb.appendLine("No material outputs recorded.")
    } else {
         materialsMap.forEach { (matType, list) ->
             val meters = list.sumOf { it.meter }
             val weight = list.sumOf { it.weight }
             val ratio = if (meters > 0) weight / meters else 0.0
             sb.appendLine(" - $matType: %.1f m, %.1f kg, Avg Ratio: %.4f kg/m".format(meters, weight, ratio))
         }
    }
    
    // All Beams Detail Logs
    sb.appendLine("\n[HISTORICAL METRICS LOGS - ALL BEAMS]")
    if (beams.isEmpty()) {
        sb.appendLine("No beam history records yet.")
    } else {
        beams.forEach { beam ->
            val date = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(beam.createdTime))
            sb.appendLine(" - Beam ${beam.beamNumber} (${beam.beamType}): Machine ${beam.warpingMachineId} | Cuts: ${beam.totalCuts} | Registered On: $date | Status: ${beam.status}")
        }
    }

    sb.appendLine("\n==================================================")
    sb.appendLine("End of Report")
    return sb.toString()
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.heightIn(min = 96.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title.uppercase(),
                fontFamily = MonoFontFamily,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

// Simple clickable container for toggle
@Composable
fun BoxModifierClickable(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.clickable { onClick() },
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoomProfitCalculatorTab() {
    var materialType by remember { mutableStateOf("Cotton") } // "Cotton", "Polyester"
    
    // Warp params
    var totalEnds by remember { mutableStateOf("3200") }
    var warpCountBySystem by remember { mutableStateOf("40") } // Eng Count or Denier (depending on system)
    var warpPricePerKg by remember { mutableStateOf("260") }
    
    // Weft params
    var ppi by remember { mutableStateOf("60") } // Picks per inch
    var fabricWidthInches by remember { mutableStateOf("56") }
    var weftCountBySystem by remember { mutableStateOf("40") }
    var weftPricePerKg by remember { mutableStateOf("220") }
    
    // Fabric Run params
    var runLengthMeters by remember { mutableStateOf("500") }
    var fabricSellingPricePerMeter by remember { mutableStateOf("95") }
    var operatorWageRatePerMeter by remember { mutableStateOf("8.5") }
    var overheadExpensePerMeter by remember { mutableStateOf("4.0") }

    // Convert inputs safely
    val ends = totalEnds.toDoubleOrNull() ?: 0.0
    val wCount = warpCountBySystem.toDoubleOrNull() ?: 1.0
    val wPrice = warpPricePerKg.toDoubleOrNull() ?: 0.0
    val picks = ppi.toDoubleOrNull() ?: 0.0
    val fWidth = fabricWidthInches.toDoubleOrNull() ?: 0.0
    val weftC = weftCountBySystem.toDoubleOrNull() ?: 1.0
    val weftP = weftPricePerKg.toDoubleOrNull() ?: 0.0
    val length = runLengthMeters.toDoubleOrNull() ?: 0.0
    val sellPrice = fabricSellingPricePerMeter.toDoubleOrNull() ?: 0.0
    val opRate = operatorWageRatePerMeter.toDoubleOrNull() ?: 0.0
    val overhead = overheadExpensePerMeter.toDoubleOrNull() ?: 0.0

    // Calculating Yarn Weights
    val warpWeightKg = if (materialType == "Cotton") {
        (ends * length * 1.0936) / (840.0 * wCount * 2.2046)
    } else {
        (ends * length * wCount) / 9000000.0
    }

    val weftWeightKg = if (materialType == "Cotton") {
        (picks * fWidth * length * 1.0936) / (840.0 * weftC * 2.2046)
    } else {
        (picks * fWidth * length * weftC) / 9000000.0
    }

    val totalWeightKg = warpWeightKg + weftWeightKg
    val warpYarnCost = warpWeightKg * wPrice
    val weftYarnCost = weftWeightKg * weftP
    val totalYarnCost = warpYarnCost + weftYarnCost
    
    val totalOpSalary = length * opRate
    val totalOverhead = length * overhead
    val totalProductionCost = totalYarnCost + totalOpSalary + totalOverhead
    
    val totalRevenue = length * sellPrice
    val totalNetProfit = totalRevenue - totalProductionCost
    val profitMarginPercent = if (totalRevenue > 0) (totalNetProfit / totalRevenue) * 100 else 0.0

    val densityRatio = if (length > 0) totalWeightKg / length else 0.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profit_calculator_tab")
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Material Preset
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        "Fabric System Preset",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                materialType = "Cotton"
                                if (warpCountBySystem == "150") warpCountBySystem = "40"
                                if (weftCountBySystem == "150") weftCountBySystem = "40"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (materialType == "Cotton") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                "Cotton Count (Ne)",
                                color = if (materialType == "Cotton") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Button(
                            onClick = {
                                materialType = "Polyester"
                                if (warpCountBySystem == "40") warpCountBySystem = "150"
                                if (weftCountBySystem == "40") weftCountBySystem = "150"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (materialType == "Polyester") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                "Polyester/Denier (D)",
                                color = if (materialType == "Polyester") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Live Calculations Gauge Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        totalNetProfit < 0 -> MaterialTheme.colorScheme.errorContainer
                        profitMarginPercent > 20 -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.secondaryContainer
                    }
                ),
                border = BorderStroke(
                    1.dp,
                    when {
                        totalNetProfit < 0 -> MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                        profitMarginPercent > 20 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        else -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (totalNetProfit >= 0) "PROJECTED NET REVENUE" else "PROJECTED DEFICIT",
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = when {
                            totalNetProfit < 0 -> MaterialTheme.colorScheme.onErrorContainer
                            profitMarginPercent > 20 -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "₹%.2f".format(totalNetProfit),
                        fontFamily = DisplayFontFamily,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            totalNetProfit < 0 -> MaterialTheme.colorScheme.error
                            profitMarginPercent > 20 -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.secondary
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (totalNetProfit >= 0) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = if (totalNetProfit >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "%.2f%% profit margin".format(profitMarginPercent),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (totalNetProfit >= 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Numerical Inputs Panels
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Loom Parameters Configuration",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = totalEnds,
                            onValueChange = { totalEnds = it },
                            label = { Text("Warp Ends") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = warpCountBySystem,
                            onValueChange = { warpCountBySystem = it },
                            label = { Text(if (materialType == "Cotton") "Warp Count (Ne)" else "Warp Denier (D)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ppi,
                            onValueChange = { ppi = it },
                            label = { Text("Picks (PPI)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = fabricWidthInches,
                            onValueChange = { fabricWidthInches = it },
                            label = { Text("Width (inches)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weftCountBySystem,
                            onValueChange = { weftCountBySystem = it },
                            label = { Text(if (materialType == "Cotton") "Weft Count (Ne)" else "Weft Denier (D)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = warpPricePerKg,
                            onValueChange = { warpPricePerKg = it },
                            label = { Text("Warp Rate (₹/kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weftPricePerKg,
                            onValueChange = { weftPricePerKg = it },
                            label = { Text("Weft Rate (₹/kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = runLengthMeters,
                            onValueChange = { runLengthMeters = it },
                            label = { Text("Yards/Length (m)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fabricSellingPricePerMeter,
                            onValueChange = { fabricSellingPricePerMeter = it },
                            label = { Text("Sales Price (₹/m)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = operatorWageRatePerMeter,
                            onValueChange = { operatorWageRatePerMeter = it },
                            label = { Text("Operator Rate (₹/m)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        }

        // Estimation summary details
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Technical Calculations Ledger",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Est. Warp Weight:", fontSize = 14.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                        Text("%.3f kg".format(warpWeightKg), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Est. Weft Weight:", fontSize = 14.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                        Text("%.3f kg".format(weftWeightKg), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Est. Total Yarn Weight:", fontSize = 14.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                        Text("%.3f kg (%.3f kg/m)".format(totalWeightKg, densityRatio), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }
                    
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Warp Yarn Cost:", fontSize = 14.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                        Text("₹%.2f".format(warpYarnCost), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Weft Yarn Cost:", fontSize = 14.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                        Text("₹%.2f".format(weftYarnCost), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Estimated Yarn Investment:", fontSize = 14.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                        Text("₹%.2f".format(totalYarnCost), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Operator Weaving Wages:", fontSize = 14.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                        Text("₹%.2f".format(totalOpSalary), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Fixed Plant Overhead (₹4/m):", fontSize = 14.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                        Text("₹%.2f".format(totalOverhead), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Production Cost:", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        Text("₹%.2f".format(totalProductionCost), fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Expected Fabric Revenue:", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        Text("₹%.2f".format(totalRevenue), fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.5.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // Extra layout spacing
        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun LoomTakaReportTab(
    looms: List<Powerloom>,
    beams: List<Beam>,
    takas: List<Taka>
) {
    val context = LocalContext.current
    var selectedUnit by remember { mutableStateOf("All Units") }
    var searchQuery by remember { mutableStateOf("") }

    val beamsMap = remember(beams) { beams.associateBy { it.id } }
    val units = remember(looms) {
        listOf("All Units") + looms.mapNotNull { it.unitId }.distinct().sorted()
    }

    // Filtered Looms
    val filteredLooms = remember(looms, selectedUnit, searchQuery, beamsMap) {
        looms.filter { loom ->
            val matchUnit = selectedUnit == "All Units" || loom.unitId == selectedUnit
            val matchSearch = searchQuery.isBlank() ||
                    loom.id.contains(searchQuery, ignoreCase = true) ||
                    loom.loomNumber.contains(searchQuery, ignoreCase = true) ||
                    (loom.activeBeamId?.let { beamsMap[it]?.beamNumber }?.contains(searchQuery, ignoreCase = true) ?: false)
            matchUnit && matchSearch
        }
    }

    // Calculate metrics
    val activeLoomsList = filteredLooms.filter { it.activeBeamId != null }
    val totalRemainingCuts = activeLoomsList.sumOf { loom ->
        val activeBeamId = loom.activeBeamId
        if (activeBeamId != null) {
            takas.count { it.beamId == activeBeamId && it.status == "REMAINING" }
        } else 0
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("looms_taka_tab")
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Dropdown Unit selectors, Search Bar and Exports Action row
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Filters & Actions", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // PDF Export Button
                            IconButton(
                                onClick = {
                                    PdfReportHelper.generateLoomTakaReportPdf(context, looms, beams, takas)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("export_loom_taka_pdf")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF", tint = MaterialTheme.colorScheme.error)
                            }
                            // Excel Export Button
                            IconButton(
                                onClick = {
                                    ExcelExportHelper.exportLoomTakaBalanceToCsv(context, looms, beams, takas)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("export_loom_taka_csv")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Export Excel (CSV)", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Unit scroll list of badges
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        units.forEach { unit ->
                            FilterChip(
                                selected = selectedUnit == unit,
                                onClick = { selectedUnit = unit },
                                label = { Text(unit, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                    }

                    // Search input
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search by Loom No or active Beam #...") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        }

        // Aggregate Metrics Cards Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Total Looms",
                    value = "${filteredLooms.size}",
                    icon = Icons.Default.GridOn,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Remaining TAKAs",
                    value = "$totalRemainingCuts cuts",
                    icon = Icons.AutoMirrored.Filled.FactCheck,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Capacity On-Loom",
                    value = "${activeLoomsList.size} active",
                    icon = Icons.Default.PlayArrow,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // List of Looms
        if (filteredLooms.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No looms match the current filters.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        } else {
            items(filteredLooms.size) { i ->
                val loom = filteredLooms[i]
                val activeBeamId = loom.activeBeamId
                val activeBeam = activeBeamId?.let { beamsMap[it] }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (activeBeam == null) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (activeBeam == null) 1.dp else 1.5.dp,
                        color = if (activeBeam == null) {
                            MaterialTheme.colorScheme.outlineVariant
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        }
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (activeBeam == null) 0.dp else 1.5.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Card Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            (if (activeBeam == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary).copy(alpha = 0.12f),
                                            RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (activeBeam == null) Icons.Default.PowerOff else Icons.Default.PrecisionManufacturing,
                                        contentDescription = null,
                                        tint = if (activeBeam == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = "${loom.unitId} - Loom ${loom.loomNumber}",
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Active / Idle badge
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (activeBeam == null) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                },
                                contentColor = if (activeBeam == null) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            ) {
                                Text(
                                    text = if (activeBeam == null) "IDLE" else "ON-WARP",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (activeBeam == null) {
                            Text(
                                "This loom currently does not have any active warps assigned. Install a warping beam to begin gathering fabric pieces.",
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        } else {
                            val beamTakas = remember(takas, activeBeamId) {
                                takas.filter { it.beamId == activeBeamId }
                            }
                            val producedTakas = beamTakas.filter { it.status == "PRODUCED" }
                            val remainingTakas = beamTakas.filter { it.status == "REMAINING" }

                            // Beam main attributes
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("BEAM REF", fontFamily = MonoFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(activeBeam.beamNumber, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Column {
                                    Text("YARN", fontFamily = MonoFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(activeBeam.beamType, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Column {
                                    Text("CAPACITY", fontFamily = MonoFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${activeBeam.totalCuts} cuts", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Column {
                                    Text("OP. WAGE", fontFamily = MonoFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("₹${activeBeam.operatorRate}", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }

                            // Dynamic remaining vs produced text
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Outstanding Cuts: ${remainingTakas.size} left",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (remainingTakas.isNotEmpty()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Reaped: ${producedTakas.size} / ${activeBeam.totalCuts}",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // --- Visual representation of Cuts (TAKAs) left ---
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Group beam's takas and display them sequentially
                                (1..activeBeam.totalCuts).forEach { cutSeq ->
                                    val matchedTaka = beamTakas.find { it.cutNumber == cutSeq }
                                    val isProduced = matchedTaka?.status == "PRODUCED"

                                    Box(
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isProduced) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                                } else {
                                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                                }
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isProduced) {
                                                    ColorOSSuccess.copy(alpha = 0.5f)
                                                } else {
                                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "Cut #$cutSeq",
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (isProduced) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Icon(
                                                imageVector = if (isProduced) Icons.Default.CheckCircle else Icons.Default.HourglassEmpty,
                                                contentDescription = null,
                                                tint = if (isProduced) ColorOSSuccess else MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Logistics notes
                            if (!activeBeam.transportedBy.isNullOrEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Icon(Icons.Default.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Carrier (Hamal): ${activeBeam.transportedBy}",
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WarpingMachineReportTab(
    machines: List<WarpingMachine>,
    beams: List<Beam>,
    galaRates: List<GalaRateConfig> = emptyList()
) {
    val context = LocalContext.current
    var selectedMachine by remember { mutableStateOf("All Machines") }
    var selectedStatus by remember { mutableStateOf("All Beams") }

    val machinesList = remember(machines) {
        listOf("All Machines") + machines.map { it.id }.distinct().sorted()
    }
    val statuses = listOf("All Beams", "CREATED", "WAREHOUSE", "ON_LOOM", "COMPLETED")

    // Filtered Beams
    val filteredBeams = remember(beams, selectedMachine, selectedStatus) {
        beams.filter { beam ->
            val matchMachine = selectedMachine == "All Machines" || beam.warpingMachineId == selectedMachine
            val matchStatus = selectedStatus == "All Beams" || beam.status == selectedStatus
            matchMachine && matchStatus
        }.sortedByDescending { it.createdTime }
    }

    // Calculate metrics
    val totalBeams = filteredBeams.size
    val createdCount = filteredBeams.count { it.status == "CREATED" }
    val warehouseCount = filteredBeams.count { it.status == "WAREHOUSE" }
    val onLoomCount = filteredBeams.count { it.status == "ON_LOOM" }
    val completedCount = filteredBeams.count { it.status == "COMPLETED" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("warping_reports_tab")
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Filters & Actions card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Filters & Actions", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // PDF Export Button
                            IconButton(
                                onClick = {
                                    PdfReportHelper.generateWarpingMachineReportPdf(context, machines, beams)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("export_warping_pdf")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF", tint = MaterialTheme.colorScheme.error)
                            }
                            // Excel Export Button
                            IconButton(
                                onClick = {
                                    ExcelExportHelper.exportWarpingMachineDetailsToCsv(context, machines, beams)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("export_warping_csv")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Export Excel (CSV)", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Machine chips
                    Text("SELECT WARPING MACHINE", fontFamily = MonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        machinesList.forEach { mId ->
                            FilterChip(
                                selected = selectedMachine == mId,
                                onClick = { selectedMachine = mId },
                                label = { Text(mId, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                    }

                    // Status chips
                    Text("SELECT WARP BEAM STATUS", fontFamily = MonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        statuses.forEach { statusL ->
                            FilterChip(
                                selected = selectedStatus == statusL,
                                onClick = { selectedStatus = statusL },
                                label = { Text(statusL, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                    }
                }
            }
        }

        // Metrics Rollout card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Warp Beams Summary (${selectedMachine})",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("TOTAL", fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("$totalBeams", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("WARP", fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("$createdCount", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("STORE", fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("$warehouseCount", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("LOOM", fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("$onLoomCount", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("DONE", fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("$completedCount", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = ColorOSSuccess)
                        }
                    }
                }
            }
        }

        // List of Beams with logistics and routing timeline details
        if (filteredBeams.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No warp beams match the selected filters.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        } else {
            items(filteredBeams.size) { index ->
                val beam = filteredBeams[index]
                val machineInfo = remember(machines, beam.warpingMachineId) {
                    machines.find { it.id == beam.warpingMachineId }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Title row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.PrecisionManufacturing, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                    Text("Beam ${beam.beamNumber}", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                val beamOps = beam.resolveOperatorNames(machines).joinToString(", ")
                                Text("Warper: ${beam.warpingMachineId} ($beamOps)", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Beam Status Badge
                            val statusColor = when (beam.status) {
                                "CREATED" -> MaterialTheme.colorScheme.surfaceVariant
                                "WAREHOUSE" -> MaterialTheme.colorScheme.secondaryContainer
                                "ON_LOOM" -> MaterialTheme.colorScheme.primaryContainer
                                "COMPLETED" -> ColorOSSuccess.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val statusLabelColor = when (beam.status) {
                                "CREATED" -> MaterialTheme.colorScheme.onSurfaceVariant
                                "WAREHOUSE" -> MaterialTheme.colorScheme.onSecondaryContainer
                                "ON_LOOM" -> MaterialTheme.colorScheme.onPrimaryContainer
                                "COMPLETED" -> ColorOSSuccess
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = statusColor,
                                contentColor = statusLabelColor
                            ) {
                                Text(
                                    text = beam.status,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Beam Specs Table
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("YARN", fontFamily = MonoFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(beam.beamType, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Column {
                                Text("ENDS", fontFamily = MonoFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${beam.ends}", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Column {
                                Text("CUTS", fontFamily = MonoFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${beam.totalCuts} cuts", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Column {
                                Text("WAGE", fontFamily = MonoFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("₹${beam.operatorRate}", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }

                        // Logistics Route Timeline
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("CURRENT DISPATCH & DELIVERY STATUS", fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val realIcon = if (beam.status == "WAREHOUSE") Icons.Default.Warehouse
                                               else if (beam.status == "ON_LOOM") Icons.Default.SettingsInputComponent
                                               else if (beam.status == "COMPLETED") Icons.Default.CheckCircle
                                               else Icons.Default.HourglassBottom

                                Icon(realIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when (beam.status) {
                                        "CREATED" -> "Located in Warp Creation Area"
                                        "WAREHOUSE" -> "Stored in Warehouse Sector: ${beam.warehouseLocation ?: "General Row"}"
                                        "ON_LOOM" -> "Weaving on Powerloom: Unit ${beam.unitId} - Loom ${beam.loomNumber}"
                                        "COMPLETED" -> "All cuts produced. Beam completed & detached."
                                        else -> "Ongoing state"
                                    },
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Handler details
                            if (!beam.transportedBy.isNullOrEmpty()) {
                                val resolvedRate = beam.effectiveHamalRate(galaRates)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (resolvedRate > 0.0) {
                                            "Dispatched by Hamal: ${beam.transportedBy} (Gala Wage: ₹%.0f)".format(resolvedRate)
                                        } else {
                                            "Dispatched and transported by: ${beam.transportedBy}"
                                        },
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Created Timing
                            val formattedCreatedDate = remember(beam.createdTime) {
                                SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(beam.createdTime))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Warped on Machine at: $formattedCreatedDate",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

