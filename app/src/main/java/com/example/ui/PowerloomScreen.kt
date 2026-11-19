package com.example.ui

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Beam
import com.example.data.Powerloom
import com.example.data.Taka
import com.example.ui.theme.AtelierEmptyState
import com.example.ui.theme.AtelierTopBar
import com.example.ui.theme.LoomFlowTheme
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PowerloomScreen(viewModel: TextileViewModel) {
    val powerlooms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val beamTakasMap by viewModel.beamTakasMap.collectAsStateWithLifecycle()
    val loomRemainingTakaCounts by viewModel.loomRemainingTakaCounts.collectAsStateWithLifecycle()
    val galaRates by viewModel.allGalaRates.collectAsStateWithLifecycle()
    val knownHamals by viewModel.knownHamals.collectAsStateWithLifecycle()

    val haptic = LocalHapticFeedback.current
    var recentlyRegisteredLoomId by remember { mutableStateOf<String?>(null) }
    var recentlyRegisteredBeamId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(recentlyRegisteredLoomId, recentlyRegisteredBeamId) {
        if (recentlyRegisteredLoomId != null || recentlyRegisteredBeamId != null) {
            delay(1500)
            recentlyRegisteredLoomId = null
            recentlyRegisteredBeamId = null
        }
    }

    var selectedUnitFilter by rememberSaveable { mutableStateOf("ALL") } // ALL, Unit 1, Unit 2, Unit 3...
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var statusFilterMode by rememberSaveable { mutableStateOf("ALL") } // ALL, ACTIVE, EMPTY
    var selectedFabricFilter by rememberSaveable { mutableStateOf("ALL") } // ALL, Cotton, Polyester, etc.
    var isCompactBoardMode by rememberSaveable { mutableStateOf(false) }
    
    var showProductionDialog by remember { mutableStateOf<Taka?>(null) }
    var selectedLoomForDetails by remember { mutableStateOf<Powerloom?>(null) }
    var showInstallBeamDialogForLoom by remember { mutableStateOf<Powerloom?>(null) }
    var showUnloadBeamDialogForLoom by remember { mutableStateOf<Pair<Powerloom, Beam>?>(null) }
    var showFiltersPanel by remember { mutableStateOf(false) }

    // Unique unit names list
    val unitNames = remember(powerlooms) {
        listOf("ALL") + powerlooms.map { it.unitId }.distinct()
    }

    val beamById = remember(beams) { beams.associateBy { it.id } }

    // Dynamic fabric types based on database beams
    val fabricTypes = remember(beams) {
        listOf("ALL") + beams.map { it.beamType }.distinct()
    }

    val filteredLooms = remember(powerlooms, selectedUnitFilter, searchQuery, statusFilterMode, selectedFabricFilter, beamById) {
        var result = powerlooms
        if (selectedUnitFilter != "ALL") {
            result = result.filter { it.unitId == selectedUnitFilter }
        }
        val query = searchQuery.trim()
        if (query.isNotEmpty()) {
            result = result.filter { loom ->
                val beam = loom.activeBeamId?.let { beamById[it] }
                listOf(
                    loom.loomNumber, loom.unitId,
                    beam?.beamNumber.orEmpty(), beam?.beamType.orEmpty()
                ).any { it.contains(query, ignoreCase = true) }
            }
        }
        if (statusFilterMode != "ALL") {
            result = result.filter {
                if (statusFilterMode == "ACTIVE") it.activeBeamId != null
                else it.activeBeamId == null
            }
        }
        if (selectedFabricFilter != "ALL") {
            result = result.filter { loom ->
                val activeBeam = loom.activeBeamId?.let { beamById[it] }
                activeBeam?.beamType == selectedFabricFilter
            }
        }
        result
    }

    Scaffold(
        containerColor = Color.Transparent,
        // Host Scaffold already owns system bars and navigation insets.
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            AtelierTopBar(
                eyebrow = "Weaving Floor",
                title = "Powerlooms & Cuts"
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
            ) {
                // Slim live metrics calculated only from saved loom assignments.
                AdvancedRegisterMetrics(
                    metrics = listOf(
                        RegisterMetric("All looms", powerlooms.size.toString(), "Configured", 0),
                        RegisterMetric(
                            "Mounted", powerlooms.count { it.activeBeamId != null }.toString(),
                            "Beam assigned", 1
                        ),
                        RegisterMetric(
                            "Available", powerlooms.count { it.activeBeamId == null }.toString(),
                            "No beam assigned", 2
                        ),
                        RegisterMetric(
                            "Showing", filteredLooms.size.toString(),
                            "Matches filters", 3
                        )
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)
                )

                // Compact search, filters and view-mode controls.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Search & Toggle View Inline Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .weight(1f)
                                 .height(44.dp)
                                .onFocusChanged { isSearchFocused = it.isFocused },
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontSize = 14.sp,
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
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Loom, beam, quality...",
                                                fontSize = 13.5.sp,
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

                        // Unified Filters expansion button
                        FilterChip(
                            selected = showFiltersPanel,
                            onClick = { showFiltersPanel = !showFiltersPanel },
                            label = { 
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.FilterList, 
                                        contentDescription = null, 
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Filters", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        )

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.5f))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = { isCompactBoardMode = false },
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (!isCompactBoardMode) LoomFlowTheme.colors.secondaryContainer else Color.Transparent)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.FormatListBulleted,
                                    contentDescription = "List View",
                                    tint = if (!isCompactBoardMode) LoomFlowTheme.colors.onSecondaryContainer else LoomFlowTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { isCompactBoardMode = true },
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCompactBoardMode) LoomFlowTheme.colors.secondaryContainer else Color.Transparent)
                            ) {
                                Icon(
                                    Icons.Default.GridView,
                                    contentDescription = "Visual Grid Board",
                                    tint = if (isCompactBoardMode) LoomFlowTheme.colors.onSecondaryContainer else LoomFlowTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Filter Summaries Badge Row
                    val activeFiltersCount = (if (selectedUnitFilter != "ALL") 1 else 0) + 
                                             (if (statusFilterMode != "ALL") 1 else 0) + 
                                             (if (selectedFabricFilter != "ALL") 1 else 0)
                    
                    if (activeFiltersCount > 0 && !showFiltersPanel) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Text("Active:", fontSize = 11.5.sp, color = LoomFlowTheme.colors.onSurfaceVariant, fontWeight = FontWeight.Bold)
                            if (selectedUnitFilter != "ALL") {
                                SuggestionChip(
                                    onClick = { selectedUnitFilter = "ALL" },
                                    label = { Text("Unit: $selectedUnitFilter", fontSize = 11.sp) }
                                )
                            }
                            if (statusFilterMode != "ALL") {
                                SuggestionChip(
                                    onClick = { statusFilterMode = "ALL" },
                                    label = { Text("Status: $statusFilterMode", fontSize = 11.sp) }
                                )
                            }
                            if (selectedFabricFilter != "ALL") {
                                SuggestionChip(
                                    onClick = { selectedFabricFilter = "ALL" },
                                    label = { Text("Fabric: $selectedFabricFilter", fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    // Collapsible Advanced Filters
                    AnimatedVisibility(
                        visible = showFiltersPanel,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            HorizontalDivider(color = LoomFlowTheme.colors.outline.copy(alpha = 0.12f))
                            
                            // Unit Filters
                            Column {
                                Text("Filter by Plant Unit", style = LoomFlowTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = LoomFlowTheme.colors.primary)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    unitNames.forEach { unitName ->
                                        val isSelected = selectedUnitFilter == unitName
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { selectedUnitFilter = unitName },
                                            label = { Text(unitName, fontSize = 11.sp) },
                                            shape = RoundedCornerShape(50)
                                        )
                                    }
                                }
                            }

                            // Loom Status Filters
                            Column {
                                Text("Loom Occupancy Status", style = LoomFlowTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = LoomFlowTheme.colors.primary)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "ALL" to "All (${powerlooms.size})",
                                        "ACTIVE" to "Mounted (${powerlooms.count { it.activeBeamId != null }})",
                                        "EMPTY" to "Empty (${powerlooms.count { it.activeBeamId == null }})"
                                    ).forEach { (mode, label) ->
                                        val isSelected = statusFilterMode == mode
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { statusFilterMode = mode },
                                            label = { Text(label, fontSize = 11.sp) },
                                            shape = RoundedCornerShape(50)
                                        )
                                    }
                                }
                            }

                            // Fabric Type Filters
                            if (fabricTypes.size > 2) {
                                Column {
                                    Text("Fabric/Beam Type", style = LoomFlowTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = LoomFlowTheme.colors.primary)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        fabricTypes.forEach { fabric ->
                                            val isSelected = selectedFabricFilter == fabric
                                            val count = if (fabric == "ALL") {
                                                powerlooms.size
                                            } else {
                                                powerlooms.count { l ->
                                                    val activeB = beams.find { it.id == l.activeBeamId }
                                                    activeB?.beamType == fabric
                                                }
                                            }
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { selectedFabricFilter = fabric },
                                                label = { Text("$fabric ($count)", fontSize = 11.sp) },
                                                shape = RoundedCornerShape(50)
                                            )
                                        }
                                    }
                                }
                            }

                            // Reset Filters Link
                            if (activeFiltersCount > 0) {
                                TextButton(
                                    onClick = {
                                        selectedUnitFilter = "ALL"
                                        statusFilterMode = "ALL"
                                        selectedFabricFilter = "ALL"
                                    },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear All Filters", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // Beautiful Unplaced Beams stored in Unit Section
                val unplacedBeams = remember(beams, selectedUnitFilter) {
                    beams.filter { 
                        (it.status == "WAREHOUSE" || it.status == "CREATED") && 
                        (selectedUnitFilter == "ALL" || it.unitId == selectedUnitFilter)
                    }
                }

                if (filteredLooms.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AtelierEmptyState(
                            title = "No Powerlooms Match Criteria",
                            subtitle = "Try modifying filters or search query, or configure looms in Mill Setup.",
                            icon = Icons.Default.PrecisionManufacturing
                        )
                    }
                } else {
                    if (isCompactBoardMode) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 116.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .testTag("looms_grid_view"),
                            contentPadding = PaddingValues(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredLooms, key = { it.id }) { loom ->
                                val activeBeam = beams.find { it.id == loom.activeBeamId }
                                val remainingTakaCount = loomRemainingTakaCounts[loom.id] ?: 0
                                val hasBeam = activeBeam != null

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 104.dp)
                                        .clickable {
                                            selectedLoomForDetails = loom
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (hasBeam) {
                                            if (remainingTakaCount > 0) LoomFlowTheme.colors.primaryContainer
                                            else LoomFlowTheme.colors.tertiaryContainer
                                        } else {
                                            LoomFlowTheme.colors.surface
                                        }
                                    ),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (hasBeam) {
                                            if (remainingTakaCount > 0) LoomFlowTheme.colors.primary.copy(alpha = 0.25f)
                                            else LoomFlowTheme.colors.tertiary.copy(alpha = 0.25f)
                                        } else {
                                            LoomFlowTheme.colors.outlineVariant
                                        }
                                    ),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "No. ${loom.loomNumber}",
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = if (hasBeam) {
                                                if (remainingTakaCount > 0) LoomFlowTheme.colors.onPrimaryContainer
                                                else LoomFlowTheme.colors.onTertiaryContainer
                                            } else {
                                                LoomFlowTheme.colors.onSurface
                                            }
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = loom.unitId,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (hasBeam) {
                                                if (remainingTakaCount > 0) LoomFlowTheme.colors.onPrimaryContainer.copy(alpha = 0.8f)
                                                else LoomFlowTheme.colors.onTertiaryContainer.copy(alpha = 0.8f)
                                            } else {
                                                LoomFlowTheme.colors.onSurfaceVariant
                                            }
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        if (hasBeam) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (remainingTakaCount > 0) LoomFlowTheme.colors.primary.copy(alpha = 0.16f)
                                                        else LoomFlowTheme.colors.tertiary.copy(alpha = 0.16f)
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "Cuts $remainingTakaCount/${activeBeam?.totalCuts ?: 9}",
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (remainingTakaCount > 0) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.tertiary
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.6f))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "EMPTY",
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Inline unplaced beams inside Grid scrolling
                            if (unplacedBeams.isNotEmpty()) {
                                item(span = { GridItemSpan(maxCurrentLineSpan) }) {
                                    UnplacedBeamsSection(
                                        selectedUnitFilter = selectedUnitFilter,
                                        unplacedBeams = unplacedBeams,
                                        beamTakasMap = beamTakasMap,
                                        onRecordCut = { taka -> showProductionDialog = taka },
                                        recentlyRegisteredBeamId = recentlyRegisteredBeamId
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .testTag("looms_lazy_column"),
                            contentPadding = PaddingValues(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(filteredLooms, key = { it.id }) { loom ->
                                val activeBeam = beams.find { it.id == loom.activeBeamId }
                                val remainingTakaCount = loomRemainingTakaCounts[loom.id] ?: 0
                                val beamTakas = activeBeam?.let { beamTakasMap[it.id] } ?: emptyList()

                                val completedBeamsForLoom = remember(beams, loom) {
                                    beams.filter { 
                                        it.status == "COMPLETED" && 
                                        it.loomNumber == loom.loomNumber && 
                                        it.unitId == loom.unitId 
                                    }.sortedByDescending { it.completionTime ?: 0L }
                                }

                                PowerloomCard(
                                    loom = loom,
                                    activeBeam = activeBeam,
                                    remainingTakaCount = remainingTakaCount,
                                    beamTakas = beamTakas,
                                    onRecordCut = { taka -> showProductionDialog = taka },
                                    onSelectLoom = {
                                        selectedLoomForDetails = if (selectedLoomForDetails?.id == loom.id) null else loom
                                    },
                                    isExpanded = selectedLoomForDetails?.id == loom.id,
                                    isSuccessActive = recentlyRegisteredLoomId == loom.id,
                                    onInstallBeamClick = {
                                        showInstallBeamDialogForLoom = loom
                                    },
                                    onUnloadBeamClick = {
                                        if (activeBeam != null) {
                                            showUnloadBeamDialogForLoom = Pair(loom, activeBeam)
                                        }
                                    },
                                    completedBeams = completedBeamsForLoom,
                                    beamTakasMap = beamTakasMap
                                 )
                            }

                            // Inline unplaced beams inside List scrolling
                            if (unplacedBeams.isNotEmpty()) {
                                item {
                                    UnplacedBeamsSection(
                                        selectedUnitFilter = selectedUnitFilter,
                                        unplacedBeams = unplacedBeams,
                                        beamTakasMap = beamTakasMap,
                                        onRecordCut = { taka -> showProductionDialog = taka },
                                        recentlyRegisteredBeamId = recentlyRegisteredBeamId
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Visual High-Density Board Grid Item Popup Dialog ---
    if (isCompactBoardMode && selectedLoomForDetails != null) {
        val loom = selectedLoomForDetails!!
        val activeBeam = beams.find { it.id == loom.activeBeamId }
        val remainingTakaCount = loomRemainingTakaCounts[loom.id] ?: 0
        val beamTakas = activeBeam?.let { beamTakasMap[it.id] } ?: emptyList()

        val completedBeamsForLoom = remember(beams, loom) {
            beams.filter { 
                it.status == "COMPLETED" && 
                it.loomNumber == loom.loomNumber && 
                it.unitId == loom.unitId 
            }.sortedByDescending { it.completionTime ?: 0L }
        }

        AlertDialog(
            onDismissRequest = { selectedLoomForDetails = null },
            shape = RoundedCornerShape(16.dp),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                                imageVector = Icons.Default.DeveloperBoard,
                                contentDescription = null,
                                tint = LoomFlowTheme.colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "Loom No: ${loom.loomNumber}",
                                fontWeight = FontWeight.Bold,
                                style = LoomFlowTheme.typography.titleMedium
                            )
                            Text(
                                "Location: ${loom.unitId}",
                                style = LoomFlowTheme.typography.bodySmall,
                                color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(
                        onClick = { selectedLoomForDetails = null },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Board Detail",
                            modifier = Modifier.size(18.dp),
                            tint = LoomFlowTheme.colors.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeBeam != null) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.secondaryContainer.copy(alpha = 0.25f),
                                contentColor = LoomFlowTheme.colors.onSecondaryContainer
                            ),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.secondary.copy(alpha = 0.15f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "ACTIVE BEAM INSTALLED",
                                        style = LoomFlowTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = LoomFlowTheme.colors.secondary,
                                        letterSpacing = 1.1.sp
                                    )
                                    
                                    // Outlined Quick Unload Button
                                    TextButton(
                                        onClick = {
                                            selectedLoomForDetails = null // Dismiss popup first
                                            showUnloadBeamDialogForLoom = Pair(loom, activeBeam)
                                        },
                                        colors = ButtonDefaults.textButtonColors(contentColor = LoomFlowTheme.colors.error),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Unload", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Beam ID: ${activeBeam.beamNumber}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                Text("Warp Material: ${activeBeam.beamType}", style = LoomFlowTheme.typography.bodySmall, color = LoomFlowTheme.colors.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$remainingTakaCount of ${activeBeam.totalCuts} Cuts remaining on loom",
                                    fontSize = 12.sp,
                                    color = LoomFlowTheme.colors.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = "TAKA OPERATIONS (CLICK DOT TO RECORD CUT)",
                            style = LoomFlowTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.primary,
                            letterSpacing = 1.1.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (1..activeBeam.totalCuts).forEach { index ->
                                val matchedTaka = beamTakas.find { it.cutNumber == index }
                                val isProduced = matchedTaka?.status == "PRODUCED"
                                val isNextCut = matchedTaka != null && !isProduced && 
                                    (beamTakas.filter { it.status == "PRODUCED" }.size + 1 == index)

                                val boxColor = when {
                                    isProduced -> LoomFlowTheme.colors.tertiary
                                    isNextCut -> LoomFlowTheme.colors.primaryContainer
                                    else -> LoomFlowTheme.colors.errorContainer.copy(alpha = 0.25f)
                                }

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(boxColor)
                                        .then(
                                            if (isNextCut) Modifier.border(2.dp, LoomFlowTheme.colors.primary, CircleShape)
                                            else Modifier
                                        )
                                        .clickable {
                                            if (matchedTaka != null) {
                                                showProductionDialog = matchedTaka
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "C$index",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isProduced) LoomFlowTheme.colors.onTertiary else LoomFlowTheme.colors.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        HorizontalDivider(color = LoomFlowTheme.colors.outline.copy(alpha = 0.15f))
                        Text(
                            text = "CUT LOGS LIST:",
                            style = LoomFlowTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.primary,
                            letterSpacing = 1.1.sp
                        )

                        Box(modifier = Modifier.heightIn(max = 160.dp)) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(beamTakas) { taka ->
                                    val isProduced = taka.status == "PRODUCED"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showProductionDialog = taka }
                                            .background(if (isProduced) LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.35f) else Color.Transparent)
                                            .padding(vertical = 8.dp, horizontal = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isProduced) LoomFlowTheme.colors.tertiary else LoomFlowTheme.colors.errorContainer)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Cut #${taka.cutNumber}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }

                                        if (isProduced) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("%.2f m | %.3f kg".format(taka.meter, taka.weight), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                Text("Avg: %.3f kg/m".format(taka.averageWeight), fontSize = 11.sp, color = LoomFlowTheme.colors.primary, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Record Output", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LoomFlowTheme.colors.primary)
                                                Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp), tint = LoomFlowTheme.colors.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No active warp beam installed on this powerloom.",
                                    textAlign = TextAlign.Center,
                                    color = LoomFlowTheme.colors.onSurfaceVariant,
                                    style = LoomFlowTheme.typography.bodyMedium
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        selectedLoomForDetails = null // Dismiss popup first
                                        showInstallBeamDialogForLoom = loom
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Install Warp Beam", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (completedBeamsForLoom.isNotEmpty()) {
                        HorizontalDivider(color = LoomFlowTheme.colors.outline.copy(alpha = 0.15f))
                        Text(
                            text = "COMPLETED BEAMS ON THIS LOOM (${completedBeamsForLoom.size}):",
                            style = LoomFlowTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.tertiary,
                            letterSpacing = 1.1.sp
                        )
                        
                        Box(modifier = Modifier.heightIn(max = 140.dp)) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(completedBeamsForLoom) { pastBeam ->
                                    var pastBeamExpanded by remember { mutableStateOf(false) }
                                    val pastTakas = beamTakasMap[pastBeam.id] ?: emptyList()
                                    
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { pastBeamExpanded = !pastBeamExpanded },
                                        colors = CardDefaults.cardColors(
                                            containerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.12f)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, LoomFlowTheme.colors.outline.copy(alpha = 0.06f))
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = "Beam: ${pastBeam.beamNumber}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = LoomFlowTheme.colors.onSurface
                                                    )
                                                    Text(
                                                        text = "${pastBeam.beamType} • Completed",
                                                        fontSize = 11.sp,
                                                        color = LoomFlowTheme.colors.onSurfaceVariant
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (pastBeamExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = null,
                                                    tint = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            
                                            if (pastBeamExpanded) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                HorizontalDivider(color = LoomFlowTheme.colors.outline.copy(alpha = 0.05f))
                                                Spacer(modifier = Modifier.height(4.dp))
                                                
                                                pastTakas.forEach { taka ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .clickable { 
                                                                showProductionDialog = taka 
                                                            }
                                                            .padding(vertical = 4.dp, horizontal = 2.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "Cut #${taka.cutNumber} [${taka.takaNumber ?: ""}]",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 11.sp,
                                                            color = LoomFlowTheme.colors.onSurface
                                                        )
                                                        Text(
                                                            text = "%.1f m | %.2f kg".format(taka.meter, taka.weight),
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.5.sp,
                                                            color = LoomFlowTheme.colors.onSurface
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
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { selectedLoomForDetails = null },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close Board Details")
                }
            }
        )
    }

    // --- Install Beam Dialog ---
    if (showInstallBeamDialogForLoom != null) {
        val loom = showInstallBeamDialogForLoom!!
        val unplacedBeamsList = beams.filter { it.status == "CREATED" || it.status == "WAREHOUSE" }
        val unitGalaRate = remember(loom.unitId, galaRates) {
            viewModel.getGalaRateForLocation(loom.unitId)
        }
        InstallBeamDialog(
            loom = loom,
            unplacedBeams = unplacedBeamsList,
            knownHamals = knownHamals,
            defaultGalaRate = unitGalaRate,
            onDismiss = { showInstallBeamDialogForLoom = null },
            onInstall = { beamId, transporterName, hamalRate ->
                viewModel.placeBeamOnLoom(beamId, loom.unitId, loom.loomNumber, transporterName, hamalRate)
                showInstallBeamDialogForLoom = null
            }
        )
    }

    // --- Unload Beam Dialog Confirmation ---
    if (showUnloadBeamDialogForLoom != null) {
        val (loom, beam) = showUnloadBeamDialogForLoom!!
        UnloadBeamDialog(
            loom = loom,
            beam = beam,
            onDismiss = { showUnloadBeamDialogForLoom = null },
            onConfirm = {
                viewModel.unmountBeamFromLoom(loom.id, beam.id)
                showUnloadBeamDialogForLoom = null
            }
        )
    }

    // --- Taka Production Dialog ---
    if (showProductionDialog != null) {
        TakaProductionDialog(
            taka = showProductionDialog!!,
            onDismiss = { showProductionDialog = null },
            onSave = { meters, weight, dateLong, customTakaNo ->
                val associatedLoom = powerlooms.find { it.activeBeamId == showProductionDialog!!.beamId }
                if (associatedLoom != null) {
                    recentlyRegisteredLoomId = associatedLoom.id
                } else {
                    recentlyRegisteredBeamId = showProductionDialog!!.beamId
                }
                try {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                } catch (e: Exception) {}
                
                viewModel.updateTakaProduction(showProductionDialog!!.id, meters, weight, "PRODUCED", dateLong, customTakaNo)
                showProductionDialog = null
            },
            onSwap = { otherCut ->
                viewModel.swapCutDetails(showProductionDialog!!.beamId, showProductionDialog!!.cutNumber, otherCut)
                showProductionDialog = null
            },
            defaultTakaNumberProvider = { dateLong ->
                viewModel.generateDefaultTakaNumber(showProductionDialog!!, dateLong)
            }
        )
    }
}

@Composable
fun PowerloomCard(
    loom: Powerloom,
    activeBeam: Beam?,
    remainingTakaCount: Int,
    beamTakas: List<Taka>,
    onRecordCut: (Taka) -> Unit,
    onSelectLoom: () -> Unit,
    isExpanded: Boolean,
    onInstallBeamClick: () -> Unit,
    onUnloadBeamClick: () -> Unit,
    isSuccessActive: Boolean = false,
    completedBeams: List<Beam> = emptyList(),
    beamTakasMap: Map<String, List<Taka>> = emptyMap()
) {
    val scaleFactor by animateFloatAsState(
        targetValue = if (isSuccessActive) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "success_scale"
    )

    val borderGlowColor by animateColorAsState(
        targetValue = if (isSuccessActive) LoomFlowTheme.colors.success else LoomFlowTheme.colors.outline.copy(alpha = 0.12f),
        animationSpec = tween(durationMillis = 300),
        label = "success_border"
    )

    val successAlpha by animateFloatAsState(
        targetValue = if (isSuccessActive) 1f else 0f,
        animationSpec = if (isSuccessActive) tween(durationMillis = 200) else tween(durationMillis = 650),
        label = "success_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(
                scaleX = scaleFactor,
                scaleY = scaleFactor
            )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("loom_card_${loom.id}")
                .clickable { onSelectLoom() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isSuccessActive) {
                    LoomFlowTheme.colors.primaryContainer.copy(alpha = 0.25f)
                } else {
                    LoomFlowTheme.colors.surface
                }
            ),
            border = BorderStroke(
                width = if (isSuccessActive) 2.dp else 1.dp,
                color = if (isSuccessActive) LoomFlowTheme.colors.success else LoomFlowTheme.colors.outlineVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
        ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Snug Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .background(LoomFlowTheme.colors.primaryContainer, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Loom ${loom.loomNumber}",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = LoomFlowTheme.colors.onPrimaryContainer
                        )
                    }
                    Text(
                        text = loom.unitId,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LoomFlowTheme.colors.onSurfaceVariant
                    )
                }

                if (activeBeam != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(LoomFlowTheme.colors.secondaryContainer)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Beam ${activeBeam.beamNumber}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = LoomFlowTheme.colors.onSecondaryContainer
                            )
                        }

                        IconButton(
                            onClick = { onUnloadBeamClick() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cancel,
                                contentDescription = "Unload Beam",
                                tint = LoomFlowTheme.colors.error.copy(alpha = 0.8f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(LoomFlowTheme.colors.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "EMPTY",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = LoomFlowTheme.colors.onSurfaceVariant
                        )
                    }
                }
            }

            if (activeBeam != null) {
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Fabric: ${activeBeam.beamType}",
                            fontFamily = DisplayFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.onSurface
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "$remainingTakaCount of ${activeBeam.totalCuts} TAKAs left",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (remainingTakaCount > 2) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.error
                        )
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Expand Detail",
                        tint = LoomFlowTheme.colors.primary.copy(alpha = 0.75f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Interactive Taka Progress indicator dots
                Spacer(modifier = Modifier.height(14.dp))
                val producedCount = remember(beamTakas) { beamTakas.count { it.status == "PRODUCED" } }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..activeBeam.totalCuts).forEach { index ->
                        val matchedTaka = beamTakas.find { it.cutNumber == index }
                        val isProduced = matchedTaka?.status == "PRODUCED"
                        val isNextCut = matchedTaka != null && !isProduced && (producedCount + 1 == index)

                        val boxColor = when {
                            isProduced -> LoomFlowTheme.colors.tertiary.copy(alpha = 0.9f)
                            isNextCut -> LoomFlowTheme.colors.primaryContainer
                            else -> LoomFlowTheme.colors.surfaceVariant
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(boxColor)
                                .then(
                                    if (isNextCut) Modifier.border(2.dp, LoomFlowTheme.colors.primary, CircleShape)
                                    else Modifier
                                )
                                .clickable {
                                    if (matchedTaka != null) {
                                        onRecordCut(matchedTaka)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$index",
                                fontFamily = MonoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isProduced) LoomFlowTheme.colors.onTertiary else LoomFlowTheme.colors.onSurfaceVariant
                            )
                        }
                    }
                }

                // Expanded Section showing individual cut parameters list or completed beams history
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "CUT PRODUCTION LOGS",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.6.sp,
                            color = LoomFlowTheme.colors.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                            beamTakas.forEach { taka ->
                                val isProduced = taka.status == "PRODUCED"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onRecordCut(taka) }
                                        .background(
                                            if (isProduced) LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.3f)
                                            else Color.Transparent
                                        )
                                        .padding(vertical = 8.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isProduced) LoomFlowTheme.colors.tertiary
                                                    else LoomFlowTheme.colors.outline.copy(alpha = 0.5f)
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Cut #${taka.cutNumber}",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            color = LoomFlowTheme.colors.onSurface
                                        )
                                    }

                                    if (isProduced) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "%.1f m  |  %.2f kg".format(taka.meter, taka.weight),
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = LoomFlowTheme.colors.onSurface
                                            )
                                            Text(
                                                text = "Avg: %.2f kg/m".format(taka.averageWeight),
                                                fontFamily = MonoFontFamily,
                                                fontSize = 12.sp,
                                                color = LoomFlowTheme.colors.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "+ Record",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = LoomFlowTheme.colors.primary
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Icon(
                                                Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = LoomFlowTheme.colors.primary
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedButton(
                                onClick = { onUnloadBeamClick() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = LoomFlowTheme.colors.error),
                                border = BorderStroke(1.dp, LoomFlowTheme.colors.error.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                contentPadding = PaddingValues(vertical = 10.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Unload & Store Warp Beam", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                        // Completed Beams on this Loom History section
                        if (completedBeams.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = LoomFlowTheme.colors.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "COMPLETED BEAMS HISTORY (${completedBeams.size})",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = LoomFlowTheme.colors.tertiary
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            val compDateFormatter = remember { SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()) }
                            completedBeams.forEach { pastBeam ->
                                var pastBeamExpanded by remember { mutableStateOf(false) }
                                val pastTakas = beamTakasMap[pastBeam.id] ?: emptyList()

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable { pastBeamExpanded = !pastBeamExpanded },
                                    colors = CardDefaults.cardColors(
                                        containerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.25f)
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Beam: ${pastBeam.beamNumber}",
                                                    fontFamily = DisplayFontFamily,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = LoomFlowTheme.colors.onSurface
                                                )
                                                Text(
                                                    text = "Quality: ${pastBeam.beamType} • Cuts: ${pastBeam.totalCuts}",
                                                    fontSize = 12.5.sp,
                                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                                )
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                val compDate = pastBeam.completionTime?.let {
                                                    compDateFormatter.format(Date(it))
                                                } ?: ""
                                                if (compDate.isNotEmpty()) {
                                                    Text(
                                                        text = compDate,
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 12.sp,
                                                        color = LoomFlowTheme.colors.onSurfaceVariant,
                                                        modifier = Modifier.padding(end = 4.dp)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (pastBeamExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = null,
                                                    tint = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        if (pastBeamExpanded) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)
                                            Spacer(modifier = Modifier.height(6.dp))

                                            pastTakas.forEach { taka ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { onRecordCut(taka) }
                                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(7.dp)
                                                                .clip(CircleShape)
                                                                .background(LoomFlowTheme.colors.tertiary)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = "Cut #${taka.cutNumber}",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.5.sp,
                                                            color = LoomFlowTheme.colors.onSurface
                                                        )
                                                        if (taka.takaNumber != null) {
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(
                                                                text = "[${taka.takaNumber}]",
                                                                fontFamily = MonoFontFamily,
                                                                fontSize = 11.5.sp,
                                                                color = LoomFlowTheme.colors.primary,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "%.1f m | %.2f kg".format(taka.meter, taka.weight),
                                                        fontFamily = MonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = LoomFlowTheme.colors.onSurface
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
            } else {
                // Empty loom representation
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectLoom() }
                    ) {
                        Text(
                            text = if (completedBeams.isNotEmpty()) "No active beam • Tap to view history" else "No warp beam active",
                            fontSize = 13.5.sp,
                            color = LoomFlowTheme.colors.onSurfaceVariant
                        )
                        if (completedBeams.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Expand History",
                                tint = LoomFlowTheme.colors.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = { onInstallBeamClick() },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Install Beam", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    // Green success overlay checkmark flash
    if (successAlpha > 0f) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(12.dp))
                .background(LoomFlowTheme.colors.success.copy(alpha = 0.08f * successAlpha))
                .border(2.dp, LoomFlowTheme.colors.success.copy(alpha = 0.45f * successAlpha), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(LoomFlowTheme.colors.success.copy(alpha = 0.9f * successAlpha))
                    .padding(10.dp)
                    .graphicsLayer(
                        scaleX = successAlpha * 1.15f,
                        scaleY = successAlpha * 1.15f
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Success",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TakaProductionDialog(
    taka: Taka,
    onDismiss: () -> Unit,
    onSave: (Double, Double, Long, String?) -> Unit,
    onSwap: (Int) -> Unit,
    defaultTakaNumberProvider: (Long) -> String
) {
    var metersInput by remember { mutableStateOf(if (taka.meter > 0) taka.meter.toString() else "") }
    var weightInput by remember { mutableStateOf(if (taka.weight > 0) taka.weight.toString() else "") }
    
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
    val selectedDate = remember(datePickerState.selectedDateMillis) {
        val millis = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
        java.util.Date(millis)
    }
    
    val readableDateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    val readableDateString = remember(selectedDate) { readableDateFormatter.format(selectedDate) }
    
    val defaultNo = remember(selectedDate) { defaultTakaNumberProvider(selectedDate.time) }
    var isCustomByChoice by remember { mutableStateOf(false) }
    var takaNumberInput by remember { mutableStateOf(taka.takaNumber ?: defaultNo) }
    
    LaunchedEffect(defaultNo) {
        if (taka.takaNumber == null && !isCustomByChoice) {
            takaNumberInput = defaultNo
        }
    }
    
    var showSwapSection by remember { mutableStateOf(false) }

    // Derived values
    val meters = metersInput.toDoubleOrNull() ?: 0.0
    val weight = weightInput.toDoubleOrNull() ?: 0.0
    val avgWeight = if (meters > 0) weight / meters else 0.0

    val metersError = remember(metersInput) {
        if (metersInput.isNotEmpty()) {
            val m = metersInput.toDoubleOrNull()
            if (m == null || m <= 0.0) {
                "Must be a valid positive number"
            } else if (m > 1000.0) {
                "Fabric length represents an extremely large cut (Max: 1000m)"
            } else null
        } else null
    }

    val weightError = remember(weightInput) {
        if (weightInput.isNotEmpty()) {
            val w = weightInput.toDoubleOrNull()
            if (w == null || w <= 0.0) {
                "Must be a valid positive number"
            } else if (w > 200.0) {
                "Extreme weight entered. Standard rolls are below 200kg."
            } else null
        } else null
    }

    val isLengthWarning = meters > 0 && meters < 190.0 && metersError == null
    val isTakaFormValid = meters > 0 && metersError == null && weight > 0 && weightError == null

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                            text = "Daily Taka Production",
                            fontWeight = FontWeight.Bold,
                            style = LoomFlowTheme.typography.titleMedium
                        )
                        Text(
                            text = "Recording for Taka: ${taka.id}",
                            style = LoomFlowTheme.typography.bodySmall,
                            color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Header icon button to swap cut details
                IconButton(
                    onClick = { showSwapSection = !showSwapSection },
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = if (showSwapSection) LoomFlowTheme.colors.primaryContainer else Color.Transparent,
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "Swap Cut Details",
                        tint = if (showSwapSection) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Inline Swap Cut expansion
                if (showSwapSection) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(LoomFlowTheme.colors.tertiaryContainer.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .border(1.dp, LoomFlowTheme.colors.tertiary.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Swap Cut #${taka.cutNumber} with:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            color = LoomFlowTheme.colors.onTertiaryContainer
                        )
                        
                        var swapTargetCut by remember { mutableStateOf<Int?>(null) }
                        var dropdownExpanded by remember { mutableStateOf(false) }
                        
                        Box {
                            OutlinedButton(
                                onClick = { dropdownExpanded = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (swapTargetCut != null) "Cut #$swapTargetCut" else "Select Cut",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                (1..9).filter { it != taka.cutNumber }.forEach { cutNum ->
                                    DropdownMenuItem(
                                        text = { Text("Cut #$cutNum", fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                                        onClick = {
                                            swapTargetCut = cutNum
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        
                        IconButton(
                            onClick = {
                                swapTargetCut?.let { target ->
                                    onSwap(target)
                                    onDismiss()
                                }
                            },
                            enabled = swapTargetCut != null,
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    color = if (swapTargetCut != null) LoomFlowTheme.colors.tertiary else LoomFlowTheme.colors.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp)
                                )
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "Confirm Swap",
                                tint = if (swapTargetCut != null) LoomFlowTheme.colors.onTertiary else LoomFlowTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                
                // DATE SELECTION - Custom outlined look
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.12f))
                        .border(
                            width = 1.dp,
                            color = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(12.dp)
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
                                text = "Select Production Date",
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

                // TAKA NUMBER OVERRIDE / CUSTOM EDIT
                OutlinedTextField(
                    value = takaNumberInput,
                    onValueChange = {
                        takaNumberInput = it
                        isCustomByChoice = true
                    },
                    label = { Text("TAKA Number (Optional / Override)") },
                    placeholder = { Text(defaultNo) },
                    leadingIcon = { 
                        Icon(
                            imageVector = Icons.Default.Edit, 
                            contentDescription = null, 
                            tint = LoomFlowTheme.colors.primary, 
                            modifier = Modifier.size(18.dp)
                        ) 
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("visual_taka_number_override_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                        unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Column {
                    OutlinedTextField(
                        value = metersInput,
                        onValueChange = { metersInput = it },
                        label = { Text("Length (Meters)") },
                        placeholder = { Text("Enter length (e.g., 190)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        leadingIcon = { 
                            Icon(
                                imageVector = Icons.Default.Straighten, 
                                contentDescription = null, 
                                tint = LoomFlowTheme.colors.primary, 
                                modifier = Modifier.size(18.dp)
                            ) 
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("taka_meters_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                            unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        suffix = { Text("m", fontWeight = FontWeight.Bold) },
                        isError = metersError != null
                    )

                    if (metersError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = metersError,
                            color = LoomFlowTheme.colors.error,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (isLengthWarning) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ℹ️ Note: Standard rolls are 190m+, but shorter cuts are fully supported.",
                            color = LoomFlowTheme.colors.secondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Column {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        label = { Text("Weight (Kilograms)") },
                        placeholder = { Text("Weight of the produced fabric roll") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        leadingIcon = { 
                            Icon(
                                imageVector = Icons.Default.LineWeight, 
                                contentDescription = null, 
                                tint = LoomFlowTheme.colors.primary, 
                                modifier = Modifier.size(18.dp)
                            ) 
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("taka_weight_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                            unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        suffix = { Text("kg", fontWeight = FontWeight.Bold) },
                        isError = weightError != null
                    )

                    if (weightError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = weightError,
                            color = LoomFlowTheme.colors.error,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Calculated density card
                Card(
                    colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "CALCULATED METRICS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                            letterSpacing = 1.1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Fabric Density:",
                                fontWeight = FontWeight.Medium,
                                style = LoomFlowTheme.typography.bodyMedium,
                                color = LoomFlowTheme.colors.onSurfaceVariant
                            )
                            Text(
                                "%.4f kg / meter".format(avgWeight),
                                fontWeight = FontWeight.Bold,
                                color = LoomFlowTheme.colors.primary,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            }
            if (showDatePicker) {
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = { showDatePicker = false }) {
                            Text("OK")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) {
                            Text("Cancel")
                        }
                    }
                ) {
                    DatePicker(state = datePickerState)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isTakaFormValid) {
                        onSave(meters, weight, selectedDate.time, takaNumberInput.trim().takeIf { it.isNotEmpty() })
                    }
                },
                enabled = isTakaFormValid,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("taka_save_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Confirm & Produce")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun UnplacedBeamsSection(
    selectedUnitFilter: String,
    unplacedBeams: List<Beam>,
    beamTakasMap: Map<String, List<Taka>>,
    onRecordCut: (Taka) -> Unit,
    recentlyRegisteredBeamId: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 12.dp)
            .background(LoomFlowTheme.colors.surface, RoundedCornerShape(16.dp))
            .border(1.dp, LoomFlowTheme.colors.outlineVariant, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selectedUnitFilter == "ALL") "Unplaced Beams (All Units)" else "Unplaced Beams in $selectedUnitFilter",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = LoomFlowTheme.colors.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Stored beams in unit, ready to fit on looms. Cuts count regardless.",
                    fontSize = 13.sp,
                    color = LoomFlowTheme.colors.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(LoomFlowTheme.colors.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${unplacedBeams.size} BEAMS",
                    fontFamily = MonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoomFlowTheme.colors.onPrimaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            unplacedBeams.forEach { beam ->
                val takas = beamTakasMap[beam.id] ?: emptyList()
                val producedCuts = takas.count { it.status == "PRODUCED" }

                val isSuccessActive = recentlyRegisteredBeamId == beam.id
                val scaleFactor by animateFloatAsState(
                    targetValue = if (isSuccessActive) 1.02f else 1f,
                    label = "beam_success_scale"
                )
                val rowBorderColor by animateColorAsState(
                    targetValue = if (isSuccessActive) LoomFlowTheme.colors.success else LoomFlowTheme.colors.outlineVariant,
                    label = "beam_success_border"
                )
                val successAlpha by animateFloatAsState(
                    targetValue = if (isSuccessActive) 1f else 0f,
                    label = "beam_success_alpha"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer(scaleX = scaleFactor, scaleY = scaleFactor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isSuccessActive) LoomFlowTheme.colors.success.copy(alpha = 0.08f)
                                else LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.3f),
                                RoundedCornerShape(12.dp)
                            )
                            .border(
                                width = if (isSuccessActive) 1.5.dp else 1.dp,
                                color = rowBorderColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Inventory,
                                contentDescription = null,
                                tint = LoomFlowTheme.colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Beam Number: ${beam.beamNumber}",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = LoomFlowTheme.colors.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "Type: ${beam.beamType} • Storage Loc: ${beam.unitId ?: "N/A"}",
                            fontSize = 12.5.sp,
                            color = LoomFlowTheme.colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Cuts visual row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            for (cutIdx in 1..beam.totalCuts) {
                                val linkedTaka = takas.find { it.cutNumber == cutIdx }
                                val isProduced = linkedTaka?.status == "PRODUCED"
                                val isCurrent = linkedTaka == null || (!isProduced && (takas.filter { it.status == "PRODUCED" }.size + 1 == cutIdx))

                                val boxColor = when {
                                    isProduced -> LoomFlowTheme.colors.primary
                                    isCurrent -> Color.Transparent
                                    else -> LoomFlowTheme.colors.outline.copy(alpha = 0.3f)
                                }
                                val textColor = if (isProduced) LoomFlowTheme.colors.onPrimary else LoomFlowTheme.colors.onSurfaceVariant

                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(boxColor)
                                        .then(
                                            if (isCurrent) {
                                                Modifier.border(1.5.dp, LoomFlowTheme.colors.outline, RoundedCornerShape(8.dp))
                                            } else Modifier
                                        )
                                        .clickable {
                                            linkedTaka?.let {
                                                onRecordCut(it)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$cutIdx",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$producedCuts / ${beam.totalCuts} Cuts",
                            fontFamily = MonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.secondary
                        )
                        Text(
                            text = "Produced",
                            fontSize = 11.5.sp,
                            color = LoomFlowTheme.colors.onSurfaceVariant
                        )
                    }
                }

                // Success overlay
                if (successAlpha > 0f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LoomFlowTheme.colors.success.copy(alpha = 0.06f * successAlpha)),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clip(CircleShape)
                                .background(LoomFlowTheme.colors.success.copy(alpha = 0.9f * successAlpha))
                                .padding(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Success",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
fun InstallBeamDialog(
    loom: Powerloom,
    unplacedBeams: List<Beam>,
    knownHamals: List<String> = emptyList(),
    defaultGalaRate: Double = 0.0,
    onDismiss: () -> Unit,
    onInstall: (String, String?, Double?) -> Unit
) {
    var selectedBeamId by remember { mutableStateOf("") }
    var transporterName by remember { mutableStateOf("") }
    var hamalRateInput by remember(defaultGalaRate) {
        mutableStateOf(if (defaultGalaRate > 0.0) "%.0f".format(defaultGalaRate) else "")
    }
    LaunchedEffect(selectedBeamId) {
        val chosen = unplacedBeams.find { it.id == selectedBeamId }
        if (chosen != null) {
            if (transporterName.isBlank() && !chosen.transportedBy.isNullOrBlank()) {
                transporterName = chosen.transportedBy!!
            }
            if (defaultGalaRate > 0.0) {
                hamalRateInput = "%.0f".format(defaultGalaRate)
            } else if (chosen.hamalRate > 0.0) {
                hamalRateInput = "%.0f".format(chosen.hamalRate)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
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
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = LoomFlowTheme.colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Install Warp Beam",
                        fontWeight = FontWeight.Bold,
                        style = LoomFlowTheme.typography.titleMedium
                    )
                    Text(
                        text = "Loom: No. ${loom.loomNumber} in ${loom.unitId}",
                        style = LoomFlowTheme.typography.bodySmall,
                        color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (unplacedBeams.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.errorContainer.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, LoomFlowTheme.colors.error.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = LoomFlowTheme.colors.error,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No unplaced warp beams are available. Please create or release warp beams first before mounting.",
                                color = LoomFlowTheme.colors.onErrorContainer,
                                textAlign = TextAlign.Center,
                                style = LoomFlowTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Text(
                        text = "SELECT WARP BEAM",
                        style = LoomFlowTheme.typography.labelSmall,
                        color = LoomFlowTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        unplacedBeams.forEach { beam ->
                            val isSelected = selectedBeamId == beam.id
                            val containerColor = if (isSelected) {
                                LoomFlowTheme.colors.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.25f)
                            }
                            val borderColor = if (isSelected) {
                                LoomFlowTheme.colors.primary
                            } else {
                                LoomFlowTheme.colors.outline.copy(alpha = 0.12f)
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedBeamId = beam.id },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = containerColor),
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.0.dp, borderColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Beam No: ${beam.beamNumber}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isSelected) LoomFlowTheme.colors.onPrimaryContainer else LoomFlowTheme.colors.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Material: ${beam.beamType}  •  Cuts: ${beam.totalCuts}  •  Loc: ${beam.unitId ?: "Unassigned"}",
                                            fontSize = 11.sp,
                                            color = if (isSelected) LoomFlowTheme.colors.onPrimaryContainer.copy(alpha = 0.75f) else LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.75f)
                                        )
                                    }
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedBeamId = beam.id },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = LoomFlowTheme.colors.primary
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    if (knownHamals.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Quick Select Hamal:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomFlowTheme.colors.primary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                knownHamals.forEach { hamal ->
                                    FilterChip(
                                        selected = transporterName.trim().equals(hamal, ignoreCase = true),
                                        onClick = { transporterName = hamal },
                                        label = { Text(hamal, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = transporterName,
                        onValueChange = { transporterName = it },
                        label = { Text("Transporter / Hamal (Optional)") },
                        placeholder = { Text("Enter name of installer") },
                        leadingIcon = { 
                            Icon(
                                imageVector = Icons.Default.Person, 
                                contentDescription = null, 
                                tint = LoomFlowTheme.colors.primary, 
                                modifier = Modifier.size(18.dp)
                            ) 
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("install_beam_hamal_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                            unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = hamalRateInput,
                        onValueChange = { hamalRateInput = it },
                        label = { Text("Hamal Gala Rate for ${loom.unitId} (₹)") },
                        placeholder = { Text("Auto-filled from Gala settings") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.LocalShipping,
                                contentDescription = null,
                                tint = LoomFlowTheme.colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("install_beam_hamal_rate_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                            unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedBeamId.isNotEmpty()) {
                        onInstall(
                            selectedBeamId,
                            transporterName.takeIf { it.isNotBlank() },
                            hamalRateInput.toDoubleOrNull()
                        )
                    }
                },
                enabled = selectedBeamId.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_install_beam_on_loom_btn")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Confirm Mount")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun UnloadBeamDialog(
    loom: Powerloom,
    beam: Beam,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(
                            color = LoomFlowTheme.colors.errorContainer,
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = LoomFlowTheme.colors.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Unload Warp Beam",
                        fontWeight = FontWeight.Bold,
                        style = LoomFlowTheme.typography.titleMedium,
                        color = LoomFlowTheme.colors.error
                    )
                    Text(
                        text = "Loom ${loom.loomNumber} • ${loom.unitId}",
                        style = LoomFlowTheme.typography.bodySmall,
                        color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Are you sure you want to unload Beam '${beam.beamNumber}'?",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = LoomFlowTheme.colors.onSurface
                )
                Text(
                    text = "This will release the warp beam back into warehouse storage, so it can be stored or mounted elsewhere. Existing produced cuts and TAKA rolls are fully preserved.",
                    color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.error),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Unload Beam")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
