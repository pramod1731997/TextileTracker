package com.example.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Beam
import com.example.data.Taka
import com.example.ui.theme.AtelierEmptyState
import com.example.ui.theme.AtelierTopBar
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LoomFlowTheme
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TakaRegisterScreen(viewModel: TextileViewModel, onQuickEntry: () -> Unit = {}) {
    val context = LocalContext.current
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val powerlooms by viewModel.allPowerlooms.collectAsStateWithLifecycle()

    var selectedMonth by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedUnit by remember { mutableStateOf("All Units") }
    var searchQuery by remember { mutableStateOf("") }
    var searchCategory by remember { mutableStateOf("All Fields") } // All Fields, Loom Number, Beam Number, Taka Number, Fabric Type
    var isSearchFocused by remember { mutableStateOf(false) }
    var showEditTakaDialog by remember { mutableStateOf<Taka?>(null) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var shareMenuExpanded by remember { mutableStateOf(false) }

    val monthFormatter = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }
    val displayMonth = remember(selectedMonth) { monthFormatter.format(selectedMonth.time) }

    // Map beams for rapid lookup
    val beamsMap = remember(beams) { beams.associateBy { it.id } }

    // List of active units in powerlooms + "All Units"
    val unitList = remember(powerlooms) {
        val list = mutableListOf("All Units")
        val uniqueUnits = powerlooms.map { it.unitId }.distinct().sorted()
        list.addAll(uniqueUnits)
        list
    }

    // Filter and compute registered takas (Produced takas)
    val filteredTakas = remember(takas, beamsMap, selectedMonth, selectedUnit, searchQuery, searchCategory) {
        val startOfMonth = selectedMonth.clone() as Calendar
        startOfMonth.set(Calendar.DAY_OF_MONTH, 1)
        startOfMonth.set(Calendar.HOUR_OF_DAY, 0)
        startOfMonth.set(Calendar.MINUTE, 0)
        startOfMonth.set(Calendar.SECOND, 0)
        startOfMonth.set(Calendar.MILLISECOND, 0)

        val endOfMonth = startOfMonth.clone() as Calendar
        endOfMonth.add(Calendar.MONTH, 1)

        takas.filter { taka ->
            // Filter 1: Only produced (completed) takas go on the physical register
            taka.status == "PRODUCED"
        }.filter { taka ->
            // Filter 2: Monthly view
            val takaTime = taka.updateTime ?: beamsMap[taka.beamId]?.createdTime ?: System.currentTimeMillis()
            takaTime >= startOfMonth.timeInMillis && takaTime < endOfMonth.timeInMillis
        }.filter { taka ->
            // Filter 3: Unit Wise Register
            val beam = beamsMap[taka.beamId]
            val beamUnit = beam?.unitId ?: "Unknown"
            selectedUnit == "All Units" || beamUnit.equals(selectedUnit, ignoreCase = true)
        }.filter { taka ->
            // Filter 4: Search Query categorized
            if (searchQuery.isBlank()) true else {
                val beam = beamsMap[taka.beamId]
                val beamNumber = beam?.beamNumber ?: ""
                val takaNumber = taka.id
                val customTakaNo = taka.takaNumber ?: ""
                val loomNumber = beam?.loomNumber ?: ""
                val fabricType = beam?.beamType ?: ""
                
                when (searchCategory) {
                    "Loom Number" -> {
                        loomNumber.contains(searchQuery, ignoreCase = true)
                    }
                    "Beam Number" -> {
                        beamNumber.contains(searchQuery, ignoreCase = true)
                    }
                    "Taka Number" -> {
                        takaNumber.contains(searchQuery, ignoreCase = true) ||
                        customTakaNo.contains(searchQuery, ignoreCase = true)
                    }
                    "Fabric Type" -> {
                        fabricType.contains(searchQuery, ignoreCase = true)
                    }
                    else -> { // All Fields
                        takaNumber.contains(searchQuery, ignoreCase = true) ||
                        customTakaNo.contains(searchQuery, ignoreCase = true) ||
                        beamNumber.contains(searchQuery, ignoreCase = true) ||
                        loomNumber.contains(searchQuery, ignoreCase = true) ||
                        fabricType.contains(searchQuery, ignoreCase = true)
                    }
                }
            }
        }.sortedWith(
            compareByDescending<Taka> {
                val serial = PdfReportHelper.getTakaSerialNumber(it.id, takas, beamsMap)
                serial.substringBeforeLast("-", "")
            }.thenByDescending {
                val serial = PdfReportHelper.getTakaSerialNumber(it.id, takas, beamsMap)
                serial.substringAfterLast("-", "").toIntOrNull() ?: 0
            }
        )
    }

    // Calculations for the statistics cards
    val totalMeters = remember(filteredTakas) { filteredTakas.sumOf { it.meter } }
    val totalWeight = remember(filteredTakas) { filteredTakas.sumOf { it.weight } }
    val avgWeightRatio = remember(totalMeters, totalWeight) {
        if (totalMeters > 0) totalWeight / totalMeters else 0.0
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            AtelierTopBar(
                eyebrow = "Management / Mill Ledger",
                title = "Taka Register",
                actions = {
                    TextButton(
                        onClick = onQuickEntry,
                        modifier = Modifier.testTag("weave_open_operator_mode")
                    ) {
                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Quick", fontWeight = FontWeight.SemiBold)
                    }
                }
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
                    .widthIn(max = 900.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                // Monthly Selector Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(18.dp),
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
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(LoomFlowTheme.colors.primary.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = "Calendar Icon",
                                    tint = LoomFlowTheme.colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = displayMonth.uppercase(),
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = LoomFlowTheme.colors.onSurface,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    val newCal = selectedMonth.clone() as Calendar
                                    newCal.add(Calendar.MONTH, -1)
                                    selectedMonth = newCal
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronLeft,
                                    contentDescription = "Previous Month",
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Text(
                                text = "Switch",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomFlowTheme.colors.onSurfaceVariant
                            )

                            IconButton(
                                onClick = {
                                    val newCal = selectedMonth.clone() as Calendar
                                    newCal.add(Calendar.MONTH, 1)
                                    selectedMonth = newCal
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Next Month",
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // Combine Search bar, Unit Filter, and Share icon into a single row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Search bar widget taking remaining width
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .onFocusChanged { isSearchFocused = it.isFocused }
                            .testTag("taka_register_search"),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 13.5.sp,
                            color = LoomFlowTheme.colors.onSurface,
                            fontWeight = FontWeight.Normal
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(LoomFlowTheme.colors.primary),
                        decorationBox = { innerTextField ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        color = if (isSearchFocused) {
                                            LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.25f)
                                        } else {
                                            LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.12f)
                                        },
                                        shape = CircleShape
                                    )
                                    .border(
                                        width = if (isSearchFocused) 1.5.dp else 1.0.dp,
                                        color = if (isSearchFocused) {
                                            LoomFlowTheme.colors.primary.copy(alpha = 0.85f)
                                        } else {
                                            LoomFlowTheme.colors.outline.copy(alpha = 0.18f)
                                        },
                                        shape = CircleShape
                                    )
                                    .padding(start = 14.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search icon",
                                    tint = LoomFlowTheme.colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = when (searchCategory) {
                                                "Loom Number" -> "Enter loom number (e.g. 5)..."
                                                "Beam Number" -> "Enter beam number (e.g. B-1050)..."
                                                "Taka Number" -> "Enter Taka number..."
                                                "Fabric Type" -> "Enter fabric type..."
                                                else -> "Search Taka, Beam..."
                                            },
                                            fontSize = 13.sp,
                                            color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    }
                                    innerTextField()
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear search",
                                            tint = LoomFlowTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )

                    // Unit Filter dropdown trigger button
                    Box {
                        OutlinedButton(
                            onClick = { filterMenuExpanded = true },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(48.dp),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outline.copy(alpha = 0.2f))
                        ) {
                            Text(
                                text = when (selectedUnit) {
                                    "All Units" -> "ALL"
                                    "Unit 1" -> "U1"
                                    "Unit 2" -> "U2"
                                    "Unit 3" -> "U3"
                                    else -> selectedUnit.replace("Unit ", "U")
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomFlowTheme.colors.primary
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Select Unit",
                                modifier = Modifier.size(16.dp),
                                tint = LoomFlowTheme.colors.primary
                            )
                        }
                        DropdownMenu(
                            expanded = filterMenuExpanded,
                            onDismissRequest = { filterMenuExpanded = false }
                        ) {
                            unitList.forEach { unit ->
                                DropdownMenuItem(
                                    text = { Text(unit, fontSize = 13.sp) },
                                    onClick = {
                                        selectedUnit = unit
                                        filterMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Single share icon button returning share pop up choices
                    Box {
                        IconButton(
                            onClick = { shareMenuExpanded = true },
                            modifier = Modifier
                                .size(48.dp)
                                .background(LoomFlowTheme.colors.primaryContainer.copy(alpha = 0.2f), CircleShape)
                                .border(1.dp, LoomFlowTheme.colors.primary.copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Options",
                                tint = LoomFlowTheme.colors.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = shareMenuExpanded,
                            onDismissRequest = { shareMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = { Text("Export PDF Document", fontSize = 13.sp) },
                                onClick = {
                                    shareMenuExpanded = false
                                    PdfReportHelper.generateTakaRegisterPdf(
                                        context = context,
                                        displayMonth = displayMonth,
                                        selectedUnit = selectedUnit,
                                        filteredTakas = filteredTakas,
                                        beamsMap = beamsMap,
                                        allTakas = takas
                                    )
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = { Text("Share WhatsApp Ledger", fontSize = 13.sp) },
                                onClick = {
                                    shareMenuExpanded = false
                                    val reportString = buildTakaRegisterReport(
                                        month = displayMonth,
                                        unit = selectedUnit,
                                        registeredTakas = filteredTakas,
                                        beamsMap = beamsMap,
                                        allTakas = takas
                                    )
                                    shareTakaRegisterReport(
                                        context = context,
                                        text = reportString,
                                        title = "Powerloom Fabric Register ($selectedUnit - $displayMonth)"
                                    )
                                }
                            )
                        }
                    }
                }

                // Beautifully designed search selection category row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Search by:".uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoomFlowTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    
                    val searchOptions = listOf("All Fields", "Loom Number", "Beam Number", "Taka Number", "Fabric Type")
                    searchOptions.forEach { option ->
                        val isSelected = searchCategory == option
                        Box(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) LoomFlowTheme.colors.primary
                                    else LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.2f)
                                )
                                .clickable { searchCategory = option }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) LoomFlowTheme.colors.onPrimary else LoomFlowTheme.colors.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Statistic summary CARDS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.surface),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "ROLLS",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.5.sp,
                                color = LoomFlowTheme.colors.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${filteredTakas.size} cuts",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = LoomFlowTheme.colors.onSurface
                            )
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1.1f),
                        colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.primaryContainer.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, LoomFlowTheme.colors.primary.copy(alpha = 0.28f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "METERS",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.5.sp,
                                color = LoomFlowTheme.colors.primary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "%.1f m".format(totalMeters),
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = LoomFlowTheme.colors.primary
                            )
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1.15f),
                        colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.secondaryContainer.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, LoomFlowTheme.colors.secondary.copy(alpha = 0.28f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "WEIGHT",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.5.sp,
                                color = LoomFlowTheme.colors.secondary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "%.1f kg".format(totalWeight),
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = LoomFlowTheme.colors.secondary
                            )
                        }
                    }
                }

                // Table Header Row for structured ledger view
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.primary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Taka & Quality", modifier = Modifier.weight(1.4f), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = LoomFlowTheme.colors.onPrimary)
                        Text("Loom", modifier = Modifier.weight(0.9f), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = LoomFlowTheme.colors.onPrimary, textAlign = TextAlign.Center)
                        Text("Length", modifier = Modifier.weight(0.9f), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = LoomFlowTheme.colors.onPrimary, textAlign = TextAlign.End)
                        Text("Weight", modifier = Modifier.weight(1.0f), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = LoomFlowTheme.colors.onPrimary, textAlign = TextAlign.End)
                        Text("Density", modifier = Modifier.weight(1.1f), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = LoomFlowTheme.colors.onPrimary, textAlign = TextAlign.End)
                    }
                }

                // LazyColumn ledger list
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = 8.dp, bottom = LocalBottomBarClearance.current),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filteredTakas.isEmpty()) {
                        item {
                            AtelierEmptyState(
                                title = "No Taka Production Registered",
                                subtitle = "Try changing the month, unit filter, or search query.",
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    } else {
                        items(filteredTakas, key = { it.id }) { taka ->
                            val beam = beamsMap[taka.beamId]
                            val beamNo = beam?.beamNumber ?: "Unknown"
                            val unitName = beam?.unitId ?: "Unknown"
                            val loomNo = beam?.loomNumber ?: "Unknown"

                            // Custom color border side stripe representing unit
                            val unitColor = when {
                                unitName.contains("1") -> LoomFlowTheme.colors.primary
                                unitName.contains("2") -> LoomFlowTheme.colors.success
                                unitName.contains("3") -> LoomFlowTheme.colors.tertiary
                                else -> LoomFlowTheme.colors.secondary
                            }

                            // Weight-meter density ratio
                            val takaDensity = if (taka.meter > 0) taka.weight / taka.meter else 0.0
                            val deviation = if (avgWeightRatio > 0.0) {
                                Math.abs(takaDensity - avgWeightRatio) / avgWeightRatio
                            } else {
                                0.0
                            }

                            val (densityLabel, densityLabelColor) = when {
                                deviation <= 0.05 -> "Perfect Density" to LoomFlowTheme.colors.success
                                deviation <= 0.12 -> "Uniform" to LoomFlowTheme.colors.primary
                                else -> "High Deviation" to LoomFlowTheme.colors.warning
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showEditTakaDialog = taka }
                                    .testTag("taka_badge_${taka.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.surface),
                                border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Custom Left Unit Stripe
                                    Box(
                                        modifier = Modifier
                                            .width(5.dp)
                                            .fillMaxHeight()
                                            .background(unitColor)
                                    )

                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Taka Number & Density Badge
                                        Column(modifier = Modifier.weight(1.4f)) {
                                            Text(
                                                text = PdfReportHelper.getTakaSerialNumber(taka.id, takas, beamsMap),
                                                fontFamily = DisplayFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = LoomFlowTheme.colors.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(densityLabelColor.copy(alpha = 0.12f))
                                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = densityLabel,
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = densityLabelColor
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "#${taka.cutNumber}",
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 11.sp,
                                                    color = LoomFlowTheme.colors.onSurfaceVariant,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        // Loom Number & Unit Badge
                                        Column(
                                            modifier = Modifier.weight(0.9f),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "#$loomNo",
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = LoomFlowTheme.colors.secondary
                                            )
                                            Text(
                                                text = unitName.replace("Unit ", "U"),
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = LoomFlowTheme.colors.onSurfaceVariant
                                            )
                                        }

                                        // Meter Length
                                        Text(
                                            text = "%.2f m".format(taka.meter),
                                            modifier = Modifier.weight(0.9f),
                                            textAlign = TextAlign.End,
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            color = LoomFlowTheme.colors.onSurface
                                        )

                                        // Net Weight
                                        Text(
                                            text = "%.3f kg".format(taka.weight),
                                            modifier = Modifier.weight(1.0f),
                                            textAlign = TextAlign.End,
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            color = LoomFlowTheme.colors.onSurface
                                        )

                                        // Fabric Density Ratio
                                        Text(
                                            text = "%.4f".format(taka.averageWeight),
                                            modifier = Modifier.weight(1.1f),
                                            textAlign = TextAlign.End,
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = LoomFlowTheme.colors.primary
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

    if (showEditTakaDialog != null) {
        val currentTaka = showEditTakaDialog!!
        EditTakaDialog(
            taka = currentTaka,
            onDismiss = { showEditTakaDialog = null },
            onSave = { meters, weight, dateLong, customTakaNo ->
                viewModel.updateTakaProduction(currentTaka.id, meters, weight, "PRODUCED", dateLong, customTakaNo)
                showEditTakaDialog = null
            },
            onDelete = {
                viewModel.updateTakaProduction(currentTaka.id, 0.0, 0.0, "REMAINING", System.currentTimeMillis(), null)
                showEditTakaDialog = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTakaDialog(
    taka: Taka,
    onDismiss: () -> Unit,
    onSave: (Double, Double, Long, String?) -> Unit,
    onDelete: () -> Unit
) {
    var metersInput by remember { mutableStateOf(if (taka.meter > 0) taka.meter.toString() else "") }
    var weightInput by remember { mutableStateOf(if (taka.weight > 0) taka.weight.toString() else "") }
    var takaNumberInput by remember { mutableStateOf(taka.takaNumber ?: "") }

    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = taka.updateTime ?: System.currentTimeMillis())
    val selectedDate = remember(datePickerState.selectedDateMillis) {
        val millis = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
        Date(millis)
    }

    val readableDateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    val readableDateString = remember(selectedDate) { readableDateFormatter.format(selectedDate) }

    val meters = metersInput.toDoubleOrNull() ?: 0.0
    val weight = weightInput.toDoubleOrNull() ?: 0.0
    val avgWeight = if (meters > 0) weight / meters else 0.0

    val metersError = remember(metersInput) {
        if (metersInput.isNotEmpty()) {
            val m = metersInput.toDoubleOrNull()
            if (m == null || m <= 0.0) "Must be a valid positive number" else null
        } else null
    }

    val weightError = remember(weightInput) {
        if (weightInput.isNotEmpty()) {
            val w = weightInput.toDoubleOrNull()
            if (w == null || w <= 0.0) "Must be a valid positive number" else null
        } else null
    }

    val isValid = meters > 0 && metersError == null && weight > 0 && weightError == null

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(
                            color = LoomFlowTheme.colors.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EditCalendar,
                        contentDescription = null,
                        tint = LoomFlowTheme.colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Edit TAKA Roll Details",
                        fontWeight = FontWeight.Bold,
                        style = LoomFlowTheme.typography.titleMedium
                    )
                    Text(
                        text = "ID: ${taka.id}",
                        style = LoomFlowTheme.typography.bodySmall,
                        color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Date selection field modeled like an OutlinedTextField
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.12f))
                        .border(
                            width = 1.dp,
                            color = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Production Date",
                                fontSize = 11.sp,
                                color = LoomFlowTheme.colors.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = readableDateString,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = LoomFlowTheme.colors.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Select Date",
                            tint = LoomFlowTheme.colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Taka number field
                OutlinedTextField(
                    value = takaNumberInput,
                    onValueChange = { takaNumberInput = it },
                    label = { Text("TAKA Number (Override / Edit)") },
                    placeholder = { Text("e.g. U1-GL-0001") },
                    leadingIcon = { 
                        Icon(
                            imageVector = Icons.Default.Edit, 
                            contentDescription = null, 
                            tint = LoomFlowTheme.colors.primary, 
                            modifier = Modifier.size(18.dp)
                        ) 
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                        unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                    ),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )

                // Length meters field
                Column {
                    OutlinedTextField(
                        value = metersInput,
                        onValueChange = { metersInput = it },
                        label = { Text("Length (Meters)") },
                        leadingIcon = { 
                            Icon(
                                imageVector = Icons.Default.Straighten, 
                                contentDescription = null, 
                                tint = LoomFlowTheme.colors.primary, 
                                modifier = Modifier.size(18.dp)
                            ) 
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                            unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                        ),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        suffix = { Text("m", fontWeight = FontWeight.Bold) },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                        isError = metersError != null
                    )
                    if (metersError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(metersError, color = LoomFlowTheme.colors.error, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Weight kilograms field
                Column {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        label = { Text("Weight (Kilograms)") },
                        leadingIcon = { 
                            Icon(
                                imageVector = Icons.Default.LineWeight, 
                                contentDescription = null, 
                                tint = LoomFlowTheme.colors.primary, 
                                modifier = Modifier.size(18.dp)
                            ) 
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                            unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                        ),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        suffix = { Text("kg", fontWeight = FontWeight.Bold) },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                        isError = weightError != null
                    )
                    if (weightError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(weightError, color = LoomFlowTheme.colors.error, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Info card
                Card(
                    colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "CALCULATED METRICS",
                            style = LoomFlowTheme.typography.labelSmall,
                            color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Fabric Density Ratio:",
                                style = LoomFlowTheme.typography.bodySmall,
                                color = LoomFlowTheme.colors.onSurfaceVariant
                            )
                            Text(
                                "%.4f kg / m".format(avgWeight),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = LoomFlowTheme.colors.primary
                            )
                        }
                    }
                }
            }

            if (showDatePicker) {
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = { showDatePicker = false }) { Text("OK") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                    }
                ) {
                    DatePicker(state = datePickerState)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isValid) {
                        onSave(meters, weight, selectedDate.time, takaNumberInput)
                    }
                },
                enabled = isValid,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Changes")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { onDelete() },
                    colors = ButtonDefaults.textButtonColors(contentColor = LoomFlowTheme.colors.error)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

fun buildTakaRegisterReport(
    month: String,
    unit: String,
    registeredTakas: List<Taka>,
    beamsMap: Map<String, Beam>,
    allTakas: List<Taka>
): String {
    val sb = StringBuilder()
    sb.appendLine("==================================================")
    sb.appendLine("FABRIC TAKA REGISTER - $unit ($month)")
    sb.appendLine("==================================================")
    sb.appendLine("Generated on: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}")
    sb.appendLine("--------------------------------------------------")

    if (registeredTakas.isEmpty()) {
        sb.appendLine("No fabric outputs recorded matching selections.")
    } else {
        val totalMeters = registeredTakas.sumOf { it.meter }
        val totalWeight = registeredTakas.sumOf { it.weight }
        val avgTotalRatio = if (totalMeters > 0) totalWeight / totalMeters else 0.0

        sb.appendLine("SUMMARY METRICS COMPILATION:")
        sb.appendLine(" - Total Reaped TAKAs (Cuts): ${registeredTakas.size}")
        sb.appendLine(" - Cumulative Length: %.2f meters".format(totalMeters))
        sb.appendLine(" - Cumulative Net Weight: %.3f kg".format(totalWeight))
        sb.appendLine(" - Average Density Metric Ratio: %.4f kg/m".format(avgTotalRatio))
        sb.appendLine("==================================================")
        sb.appendLine("%-15s %-10s %-10s %-10s %-10s".format("Taka No", "Loom", "Length(m)", "Weight(kg)", "Avg Wt"))
        sb.appendLine("--------------------------------------------------")

        registeredTakas.forEach { taka ->
            val beam = beamsMap[taka.beamId]
            val beamNo = beam?.beamNumber ?: "Unknown"
            val loomNo = beam?.loomNumber ?: "Unknown"
            val takaNoFormatter = PdfReportHelper.getTakaSerialNumber(taka.id, allTakas, beamsMap)

            sb.appendLine("%-15s %-10s %-10.2f %-10.3f %-10.4f".format(
                takaNoFormatter,
                "#$loomNo",
                taka.meter,
                taka.weight,
                taka.averageWeight
            ))
        }
    }

    sb.appendLine("==================================================")
    sb.appendLine("End of Registered Output Report")
    return sb.toString()
}

fun shareTakaRegisterReport(context: Context, text: String, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share Fabric Register Ledger via..."))
}
