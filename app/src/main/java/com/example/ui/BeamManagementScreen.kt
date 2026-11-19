package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.HelpOutline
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Beam
import com.example.data.GalaRateConfig
import com.example.data.Taka
import com.example.data.WarpingMachine
import com.example.data.BeamTypeConfig
import com.example.ui.theme.AtelierEmptyState
import com.example.ui.theme.AtelierTopBar
import com.example.ui.theme.LoomFlowTheme
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.data.effectiveGalaName
import com.example.data.effectiveHamalRate
import com.example.data.encodeOperatorShares
import com.example.data.getOperatorsList
import com.example.data.parseOperatorNames
import com.example.data.resolveOperatorNames
import com.example.data.resolveOperatorShares
import java.text.SimpleDateFormat
import java.util.*

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeamManagementScreen(viewModel: TextileViewModel) {
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val beamTakasMap by viewModel.beamTakasMap.collectAsStateWithLifecycle()
    val machines by viewModel.allMachines.collectAsStateWithLifecycle()
    val powerlooms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val warehouseLocations by viewModel.allWarehouseLocations.collectAsStateWithLifecycle()
    val beamTypes by viewModel.allBeamTypes.collectAsStateWithLifecycle()
    val galaRates by viewModel.allGalaRates.collectAsStateWithLifecycle()
    val knownHamals by viewModel.knownHamals.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf<Beam?>(null) }
    var showPlaceOnLoomDialog by remember { mutableStateOf<Beam?>(null) }
    var showEditBeamTypeDialog by remember { mutableStateOf<Beam?>(null) }
    var showEditOperatorsDialog by remember { mutableStateOf<Beam?>(null) }
    var showEditHamalDialog by remember { mutableStateOf<Beam?>(null) }
    
    val lazyListState = rememberLazyListState()
    var showFilterSortDialog by remember { mutableStateOf(false) }
    
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, CREATED, WAREHOUSE, ON_LOOM, COMPLETED
    var searchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("DATE_DESC") }
    var selectedYarnFilter by remember { mutableStateOf("ALL") }
    var showGuidelineBanner by rememberSaveable { mutableStateOf(true) }

    val filteredBeams = remember(beams, selectedFilter, searchQuery, sortBy, selectedYarnFilter) {
        var result = if (selectedFilter == "ALL") {
            beams
        } else {
            beams.filter { it.status == selectedFilter }
        }

        if (selectedYarnFilter != "ALL") {
            result = result.filter { it.beamType.equals(selectedYarnFilter, ignoreCase = true) }
        }

        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            result = result.filter { beam ->
                beam.beamNumber.lowercase(Locale.getDefault()).contains(q) ||
                beam.warpingMachineId.lowercase(Locale.getDefault()).contains(q) ||
                beam.beamType.lowercase(Locale.getDefault()).contains(q) ||
                (beam.warehouseLocation?.lowercase(Locale.getDefault())?.contains(q) ?: false) ||
                (beam.unitId?.lowercase(Locale.getDefault())?.contains(q) ?: false) ||
                (beam.loomNumber?.lowercase(Locale.getDefault())?.contains(q) ?: false) ||
                (beam.transportedBy?.lowercase(Locale.getDefault())?.contains(q) ?: false)
            }
        }

        when (sortBy) {
            "DATE_DESC" -> result.sortedByDescending { it.createdTime }
            "DATE_ASC" -> result.sortedBy { it.createdTime }
            "BEAM_NUM_ASC" -> result.sortedWith { b1, b2 ->
                val num1 = b1.beamNumber.filter { it.isDigit() }.toIntOrNull()
                val num2 = b2.beamNumber.filter { it.isDigit() }.toIntOrNull()
                if (num1 != null && num2 != null) num1.compareTo(num2)
                else b1.beamNumber.compareTo(b2.beamNumber)
            }
            "BEAM_NUM_DESC" -> result.sortedWith { b1, b2 ->
                val num1 = b1.beamNumber.filter { it.isDigit() }.toIntOrNull()
                val num2 = b2.beamNumber.filter { it.isDigit() }.toIntOrNull()
                if (num1 != null && num2 != null) num2.compareTo(num1)
                else b2.beamNumber.compareTo(b1.beamNumber)
            }
            "TOTAL_CUTS" -> result.sortedByDescending { it.totalCuts }
            "ENDS_DESC" -> result.sortedByDescending { it.ends }
            else -> result.sortedByDescending { it.createdTime }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        // Host Scaffold already owns system bars and navigation insets.
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            AtelierTopBar(
                eyebrow = "Warping Hall",
                title = "Beam Inventory",
                actions = {
                    IconButton(
                        onClick = { showGuidelineBanner = !showGuidelineBanner },
                        modifier = Modifier.testTag("action_toggle_help")
                    ) {
                        Icon(
                            imageVector = if (showGuidelineBanner) Icons.AutoMirrored.Filled.Help else Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Toggle Guide",
                            tint = if (showGuidelineBanner) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            // LoomFlow Precision Floating Action Button
            Surface(
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = (LocalBottomBarClearance.current - 16.dp).coerceAtLeast(16.dp), end = 4.dp)
                    .size(56.dp)
                    .testTag("fab_create_beam"),
                shape = RoundedCornerShape(12.dp),
                color = LoomFlowTheme.colors.primary,
                contentColor = LoomFlowTheme.colors.onPrimary,
                shadowElevation = 10.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = LoomFlowTheme.colors.onPrimary.copy(alpha = 0.35f)
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Beam",
                        tint = LoomFlowTheme.colors.onPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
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
                val allCount = beams.size
                val warpedCount = beams.count { it.status == "CREATED" }
                val storedCount = beams.count { it.status == "WAREHOUSE" }
                val onLoomCount = beams.count { it.status == "ON_LOOM" }
                val completedCount = beams.count { it.status == "COMPLETED" }

                // Dynamic Dashboard and Filters Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatFilterCard(
                        title = "All Beams",
                        count = allCount,
                        icon = Icons.Default.AllInbox,
                        isSelected = selectedFilter == "ALL",
                        color = LoomFlowTheme.colors.onSurface,
                        onClick = { selectedFilter = "ALL" }
                    )
                    StatFilterCard(
                        title = "Newly Warped",
                        count = warpedCount,
                        icon = Icons.Default.Waves,
                        isSelected = selectedFilter == "CREATED",
                        color = LoomFlowTheme.colors.primary,
                        onClick = { selectedFilter = "CREATED" }
                    )
                    StatFilterCard(
                        title = "Stored in Unit",
                        count = storedCount,
                        icon = Icons.Default.Warehouse,
                        isSelected = selectedFilter == "WAREHOUSE",
                        color = LoomFlowTheme.colors.secondary,
                        onClick = { selectedFilter = "WAREHOUSE" }
                    )
                    StatFilterCard(
                        title = "On Looms",
                        count = onLoomCount,
                        icon = Icons.Default.SettingsInputComponent,
                        isSelected = selectedFilter == "ON_LOOM",
                        color = LoomFlowTheme.colors.tertiary,
                        onClick = { selectedFilter = "ON_LOOM" }
                    )
                    StatFilterCard(
                        title = "Completed",
                        count = completedCount,
                        icon = Icons.Default.CheckCircle,
                        isSelected = selectedFilter == "COMPLETED",
                        color = LoomFlowTheme.colors.success,
                        onClick = { selectedFilter = "COMPLETED" }
                    )
                }

                // Help guideline banner to make usage perfectly clear
                AnimatedVisibility(
                    visible = showGuidelineBanner,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("guideline_banner_card"),
                        colors = CardDefaults.cardColors(
                            containerColor = LoomFlowTheme.colors.primaryContainer.copy(alpha = 0.22f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LoomFlowTheme.colors.primary.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(60.dp)
                                    .align(Alignment.CenterVertically)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(LoomFlowTheme.colors.primary)
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = LoomFlowTheme.colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "INVENTORY WORKFLOW GUIDE",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LoomFlowTheme.colors.primary,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = "Tap any category filter card above. Warp-beams status pipeline: Newly Warped ➔ Stored in Unit ➔ Installed on Loom ➔ Completed.",
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = { showGuidelineBanner = false },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss guide",
                                    tint = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Search and Sort Control Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search Beam #, machine, location...", fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear Search",
                                        tint = LoomFlowTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                            unfocusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.05f),
                            focusedBorderColor = LoomFlowTheme.colors.primary,
                            unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("beam_search_input")
                    )

                    FilledTonalIconButton(
                        onClick = { showFilterSortDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("beam_filter_sort_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        val isFiltered = sortBy != "DATE_DESC" || selectedYarnFilter != "ALL"
                        BadgedBox(
                            badge = {
                                if (isFiltered) {
                                    Badge(
                                        containerColor = LoomFlowTheme.colors.primary,
                                        modifier = Modifier.offset(x = 1.dp, y = (-2).dp)
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Sort and Filter Options",
                                modifier = Modifier.size(20.dp),
                                tint = if (isFiltered) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.onSurfaceVariant
                            )
                        }
                    }
                }

                if (showFilterSortDialog) {
                    AlertDialog(
                        onDismissRequest = { showFilterSortDialog = false },
                        title = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sort & Filter Beams",
                                    style = LoomFlowTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { showFilterSortDialog = false }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        },
                        text = {
                            val dynamicYarnTypes = remember(beams) { listOf("ALL") + beams.map { it.beamType }.distinct().sorted() }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "SORT BY:",
                                    style = LoomFlowTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = LoomFlowTheme.colors.primary
                                )
                                
                                val sortOptions = listOf(
                                    "DATE_DESC" to "Newest Warped First",
                                    "DATE_ASC" to "Oldest Warped First",
                                    "BEAM_NUM_ASC" to "Beam Number (Low to High)",
                                    "BEAM_NUM_DESC" to "Beam Number (High to Low)",
                                    "TOTAL_CUTS" to "Highest Planned Cuts",
                                    "ENDS_DESC" to "Highest Ends Density"
                                )
                                
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    sortOptions.forEach { (optionCode, optionLabel) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { sortBy = optionCode }
                                                .padding(vertical = 8.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = sortBy == optionCode,
                                                onClick = { sortBy = optionCode }
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = optionLabel,
                                                style = LoomFlowTheme.typography.bodyMedium,
                                                color = if (sortBy == optionCode) LoomFlowTheme.colors.onSurface else LoomFlowTheme.colors.onSurfaceVariant,
                                                fontWeight = if (sortBy == optionCode) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                                
                                if (dynamicYarnTypes.size > 2) {
                                    HorizontalDivider(color = LoomFlowTheme.colors.outline.copy(alpha = 0.12f))
                                    Text(
                                        text = "FILTER BY FIBER/YARN:",
                                        style = LoomFlowTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = LoomFlowTheme.colors.primary
                                    )
                                    
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        dynamicYarnTypes.forEach { yarn ->
                                            val isYarnSelected = selectedYarnFilter.equals(yarn, ignoreCase = true)
                                            FilterChip(
                                                selected = isYarnSelected,
                                                onClick = { selectedYarnFilter = yarn },
                                                label = { Text(if (yarn == "ALL") "All Fibers" else yarn, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = { showFilterSortDialog = false }
                            ) {
                                Text("Apply", fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    sortBy = "DATE_DESC"
                                    selectedYarnFilter = "ALL"
                                }
                            ) {
                                Text("Reset Filters", color = LoomFlowTheme.colors.error)
                            }
                        }
                    )
                }

                if (filteredBeams.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AtelierEmptyState(
                            title = "No Beams Found",
                            subtitle = if (searchQuery.isNotEmpty()) "No beams found matching \"$searchQuery\"."
                            else if (selectedFilter == "ALL") "Register your first beam from a warping machine using the '+' button."
                            else "No beams match this filter state ($selectedFilter).",
                            icon = Icons.Default.Inventory
                        )
                    }
                } else {
                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("beams_lazy_column"),
                        contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(filteredBeams, key = { it.id }) { beam ->
                            BeamListItem(
                                beam = beam,
                                beamTakas = beamTakasMap[beam.id] ?: emptyList(),
                                machines = machines,
                                galaRates = galaRates,
                                onWarehouseClick = { showLocationDialog = beam },
                                onPlaceLoomClick = { showPlaceOnLoomDialog = beam },
                                onDeleteClick = { viewModel.deleteBeam(beam.id) },
                                onEditBeamTypeClick = { showEditBeamTypeDialog = beam },
                                onEditOperatorsClick = { showEditOperatorsDialog = beam },
                                onEditHamalClick = { showEditHamalDialog = beam }
                            )
                        }
                    }
                }
            }
        }

        // --- Create Beam Dialog ---
        if (showCreateDialog) {
            CreateBeamDialog(
                machines = machines,
                beamTypes = warehouseLocations.let { beamTypes }, // workaround to reference beamTypes
                allBeams = beams,
                onDismiss = { showCreateDialog = false },
                onCreate = { beamNumber, machineId, beamTypeName, dateString, totalCuts, ends, operatorRate, createdTime, quantity, operatorName, operatorShares, onSuccessHandler, onError ->
                    viewModel.createBeam(
                        beamNumberStr = beamNumber,
                        machineId = machineId,
                        beamType = beamTypeName,
                        dateString = dateString,
                        totalCuts = totalCuts,
                        ends = ends,
                        operatorRate = operatorRate,
                        createdTime = createdTime,
                        quantity = quantity,
                        operatorName = operatorName,
                        operatorShares = operatorShares,
                        onSuccess = { onSuccessHandler() },
                        onError = onError
                    )
                }
            )
        }

        // --- Powerloom Unit Location Dialog ---
        if (showLocationDialog != null) {
            val beam = showLocationDialog!!
            
            val powerloomUnits = powerlooms.map { it.unitId }.distinct()
            val warehouseOptions = (if (powerloomUnits.isEmpty()) {
                listOf("Unit 1", "Unit 2", "Unit 3")
            } else {
                powerloomUnits
            } + listOf("Specify Custom Unit...")).distinct()

            var dropdownExpanded by remember { mutableStateOf(false) }
            var selectedPreset by remember {
                mutableStateOf(
                    if (beam.warehouseLocation == null) {
                        warehouseOptions.first()
                    } else if (warehouseOptions.contains(beam.warehouseLocation)) {
                        beam.warehouseLocation!!
                    } else {
                        "Specify Custom Unit..."
                    }
                )
            }
            var customLocationText by remember {
                mutableStateOf(
                    if (beam.warehouseLocation != null && !warehouseOptions.contains(beam.warehouseLocation)) {
                        beam.warehouseLocation!!
                    } else {
                        ""
                    }
                )
            }

            val finalLocation = if (selectedPreset == "Specify Custom Unit...") customLocationText else selectedPreset
            var transporterName by remember { mutableStateOf(beam.transportedBy ?: "") }
            var hamalRateInput by remember(beam.id) { mutableStateOf("") }
            LaunchedEffect(finalLocation, galaRates) {
                val cleanLoc = finalLocation.trim()
                val rateVal = if (beam.hamalRate > 0.0 && cleanLoc.equals(beam.warehouseLocation ?: "", ignoreCase = true)) {
                    beam.hamalRate
                } else {
                    viewModel.getGalaRateForLocation(cleanLoc)
                }
                hamalRateInput = if (rateVal > 0.0) "%.0f".format(rateVal) else ""
            }
            val locationValidationError = remember(selectedPreset, customLocationText) {
                when {
                    finalLocation.trim().isBlank() -> "Powerloom Unit cannot be empty"
                    selectedPreset == "Specify Custom Unit..." && customLocationText.trim().length < 2 -> 
                        "Custom Unit Name must be at least 2 characters long"
                    selectedPreset == "Specify Custom Unit..." && !customLocationText.all { it.isLetterOrDigit() || it in " -_()/" } ->
                        "Unit name contains invalid characters (use alphanumeric, spaces, or '-' '_' '('/')' '/')"
                    else -> null
                }
            }

            AlertDialog(
                onDismissRequest = { showLocationDialog = null },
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
                                imageVector = Icons.Default.Home,
                                contentDescription = null,
                                tint = LoomFlowTheme.colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Assign to Unit Storage",
                                fontWeight = FontWeight.Bold,
                                style = LoomFlowTheme.typography.titleMedium
                            )
                            Text(
                                text = "Beam: No. ${beam.beamNumber}",
                                style = LoomFlowTheme.typography.bodySmall,
                                color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Record where the warp beam is currently stored and assign Hamal Gala wage.",
                            fontSize = 13.sp,
                            color = LoomFlowTheme.colors.onSurfaceVariant
                        )
                        
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = selectedPreset,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Select Powerloom Unit / Gala") },
                                trailingIcon = {
                                    IconButton(onClick = { dropdownExpanded = !dropdownExpanded }) {
                                        Icon(
                                            imageVector = if (dropdownExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                            contentDescription = "Expand Unit Menu"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("warehouse_preset_dropdown_trigger"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                                    unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { dropdownExpanded = true }
                            )

                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                warehouseOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option, fontWeight = FontWeight.Medium) },
                                        onClick = {
                                            selectedPreset = option
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (selectedPreset == "Specify Custom Unit...") {
                            OutlinedTextField(
                                value = customLocationText,
                                onValueChange = { customLocationText = it },
                                label = { Text("Custom Unit / Gala Name (e.g., Unit 4)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("warehouse_location_input"),
                                singleLine = true,
                                isError = locationValidationError != null,
                                placeholder = { Text("Enter unit name or storage section") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                                    unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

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
                            label = { Text("Transporter / Hamal Name (Optional)") },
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
                                .testTag("warehouse_hamal_name_input"),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                                unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = hamalRateInput,
                            onValueChange = { hamalRateInput = it },
                            label = { Text("Hamal Gala Rate for ${finalLocation.ifBlank { "Gala" }} (₹)") },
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
                                .testTag("warehouse_hamal_rate_input"),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                                unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (locationValidationError != null) {
                            Text(
                                text = locationValidationError,
                                color = LoomFlowTheme.colors.error,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (locationValidationError == null) {
                                viewModel.sendBeamToWarehouse(
                                    beamId = beam.id,
                                    location = finalLocation,
                                    transportedBy = transporterName.takeIf { it.isNotBlank() },
                                    hamalRate = hamalRateInput.toDoubleOrNull()
                                )
                                showLocationDialog = null
                            }
                        },
                        enabled = locationValidationError == null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("confirm_warehouse_save")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Location")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLocationDialog = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // --- Correct Beam Type Dialog ---
        if (showEditBeamTypeDialog != null) {
            val beamToEdit = showEditBeamTypeDialog!!
            var selectedBeamType by remember { mutableStateOf(beamToEdit.beamType) }
            
            AlertDialog(
                onDismissRequest = { showEditBeamTypeDialog = null },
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
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = LoomFlowTheme.colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Correct Beam Type",
                                fontWeight = FontWeight.Bold,
                                style = LoomFlowTheme.typography.titleMedium
                            )
                            Text(
                                text = "Beam: No. ${beamToEdit.beamNumber}",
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
                            .verticalScroll(rememberScrollState())
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Correct the textile or beam yarn type configuration if entered incorrectly during creation:",
                            fontSize = 13.sp,
                            color = LoomFlowTheme.colors.onSurfaceVariant
                        )
                        
                        beamTypes.forEach { typeConfig ->
                            val isSelected = selectedBeamType == typeConfig.name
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

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(containerColor)
                                    .border(if (isSelected) 1.5.dp else 1.0.dp, borderColor, RoundedCornerShape(12.dp))
                                    .clickable { selectedBeamType = typeConfig.name }
                                    .padding(vertical = 14.dp, horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = typeConfig.name,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) LoomFlowTheme.colors.onPrimaryContainer else LoomFlowTheme.colors.onSurface,
                                    fontSize = 14.sp
                                )
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = LoomFlowTheme.colors.primary)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updateBeamType(beamToEdit.id, selectedBeamType)
                            showEditBeamTypeDialog = null
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Correction")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditBeamTypeDialog = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // --- Place on Loom Dialog ---
        if (showPlaceOnLoomDialog != null) {
            val beam = showPlaceOnLoomDialog!!
            
            // Group powerlooms by Units
            val groupedLooms = remember(powerlooms) { powerlooms.groupBy { it.unitId } }
            var selectedUnit by remember { mutableStateOf(groupedLooms.keys.firstOrNull() ?: "") }
            var selectedLoom by remember {
                mutableStateOf(groupedLooms[selectedUnit]?.firstOrNull { it.activeBeamId == null }?.loomNumber ?: "")
            }
            var loomTransporterName by remember { mutableStateOf(beam.transportedBy ?: "") }
            var loomHamalRateInput by remember(beam.id) { mutableStateOf("") }
            LaunchedEffect(selectedUnit, galaRates) {
                val rateVal = if (beam.hamalRate > 0.0 && selectedUnit.equals(beam.unitId ?: "", ignoreCase = true)) {
                    beam.hamalRate
                } else {
                    viewModel.getGalaRateForLocation(selectedUnit)
                }
                loomHamalRateInput = if (rateVal > 0.0) "%.0f".format(rateVal) else ""
            }

            AlertDialog(
                onDismissRequest = { showPlaceOnLoomDialog = null },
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
                                text = "Install Beam on Loom",
                                fontWeight = FontWeight.Bold,
                                style = LoomFlowTheme.typography.titleMedium
                            )
                            Text(
                                text = "Beam No: ${beam.beamNumber} (${beam.beamType})",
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
                            .verticalScroll(rememberScrollState())
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Assign this warp beam to an active, vacant powerloom:",
                            fontSize = 13.sp,
                            color = LoomFlowTheme.colors.onSurfaceVariant
                        )
                        
                        if (groupedLooms.isEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.errorContainer.copy(alpha = 0.15f)),
                                border = BorderStroke(1.dp, LoomFlowTheme.colors.error.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "No Unit or Loom configurations detected. Please set them up in the app configuration settings.",
                                    modifier = Modifier.padding(12.dp),
                                    color = LoomFlowTheme.colors.onErrorContainer,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            // Select Unit Row
                            Text(
                                text = "1. SELECT POWERLOOM UNIT",
                                style = LoomFlowTheme.typography.labelSmall,
                                color = LoomFlowTheme.colors.primary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                groupedLooms.keys.forEach { unitId ->
                                    val isSelected = selectedUnit == unitId
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSelected) LoomFlowTheme.colors.primary
                                                else LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.3f)
                                            )
                                            .clickable {
                                                selectedUnit = unitId
                                                selectedLoom = groupedLooms[unitId]?.firstOrNull { it.activeBeamId == null }?.loomNumber ?: ""
                                            }
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            unitId,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) LoomFlowTheme.colors.onPrimary else LoomFlowTheme.colors.onSurfaceVariant,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
 
                            // Select Loom Number
                            Text(
                                text = "2. SELECT POWERLOOM NUMBER",
                                style = LoomFlowTheme.typography.labelSmall,
                                color = LoomFlowTheme.colors.primary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            )
                            val loomsInUnit = groupedLooms[selectedUnit] ?: emptyList()
                            
                            if (loomsInUnit.isEmpty()) {
                                Text("This unit has no configured looms.", fontSize = 12.sp, color = Color.Gray)
                            } else {
                                val innerScrollState = rememberScrollState()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 240.dp)
                                        .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                        .border(1.dp, LoomFlowTheme.colors.outline.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                        .padding(8.dp)
                                        .verticalScroll(innerScrollState)
                                        .testTag("powerlooms_scroll_container")
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        loomsInUnit.chunked(4).forEach { chunk ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                chunk.forEach { loom ->
                                                    val isLoomOccupied = loom.activeBeamId != null
                                                    val isSelected = selectedLoom == loom.loomNumber
                                                    
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(
                                                                when {
                                                                    isSelected -> LoomFlowTheme.colors.primaryContainer
                                                                    isLoomOccupied -> LoomFlowTheme.colors.errorContainer.copy(alpha = 0.2f)
                                                                    else -> LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.25f)
                                                                }
                                                            )
                                                            .border(
                                                                width = 1.dp,
                                                                color = when {
                                                                    isSelected -> LoomFlowTheme.colors.primary
                                                                    isLoomOccupied -> LoomFlowTheme.colors.error.copy(alpha = 0.3f)
                                                                    else -> Color.Transparent
                                                                },
                                                                shape = RoundedCornerShape(10.dp)
                                                            )
                                                            .clickable(enabled = !isLoomOccupied) {
                                                                selectedLoom = loom.loomNumber
                                                            }
                                                            .padding(vertical = 12.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text(
                                                                "Loom ${loom.loomNumber}",
                                                                fontWeight = FontWeight.Bold,
                                                                color = when {
                                                                    isSelected -> LoomFlowTheme.colors.onPrimaryContainer
                                                                    isLoomOccupied -> LoomFlowTheme.colors.onErrorContainer
                                                                    else -> LoomFlowTheme.colors.onSurface
                                                                },
                                                                fontSize = 12.sp
                                                            )
                                                            Text(
                                                                text = if (isLoomOccupied) "Active: ${loom.activeBeamId}" else "Empty",
                                                                fontSize = 11.sp,
                                                                color = when {
                                                                    isSelected -> LoomFlowTheme.colors.primary
                                                                    isLoomOccupied -> LoomFlowTheme.colors.error
                                                                    else -> LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f)
                                                                },
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }
                                                    }
                                                }
                                                // Handle grid alignment padding
                                                if (chunk.size < 4) {
                                                    Spacer(modifier = Modifier.weight((4 - chunk.size).toFloat()))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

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
                                            selected = loomTransporterName.trim().equals(hamal, ignoreCase = true),
                                            onClick = { loomTransporterName = hamal },
                                            label = { Text(hamal, fontSize = 12.sp) }
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = loomTransporterName,
                            onValueChange = { loomTransporterName = it },
                            label = { Text("Transporter / Hamal Name (Optional)") },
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
                                .testTag("loom_hamal_name_input"),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                                unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = loomHamalRateInput,
                            onValueChange = { loomHamalRateInput = it },
                            label = { Text("Hamal Gala Rate for ${selectedUnit.ifBlank { "Gala" }} (₹)") },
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
                                .testTag("loom_hamal_rate_input"),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                                unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (selectedUnit.isNotEmpty() && selectedLoom.isNotEmpty()) {
                                viewModel.placeBeamOnLoom(
                                    beamId = beam.id,
                                    unitId = selectedUnit,
                                    loomNumber = selectedLoom,
                                    transportedBy = loomTransporterName.takeIf { it.isNotBlank() },
                                    hamalRate = loomHamalRateInput.toDoubleOrNull()
                                )
                                showPlaceOnLoomDialog = null
                            }
                        },
                        enabled = selectedUnit.isNotEmpty() && selectedLoom.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("confirm_loom_assignment")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Place on Loom")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPlaceOnLoomDialog = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // --- Edit Beam Operator(s) & Wage Split Dialog ---
        showEditOperatorsDialog?.let { beamToEdit ->
            val machineOps = machines.find { it.id == beamToEdit.warpingMachineId }?.getOperatorsList().orEmpty()
            val allMachineOps = machines.flatMap { it.getOperatorsList() }
            val initialOps = beamToEdit.resolveOperatorNames(machines)
            val initialShares = beamToEdit.resolveOperatorShares(machines)

            var selectedOps by remember(beamToEdit.id) { mutableStateOf(initialOps) }
            var otherOpInput by remember(beamToEdit.id) { mutableStateOf("") }
            var useCustomSplit by remember(beamToEdit.id) { mutableStateOf(!beamToEdit.operatorShares.isNullOrBlank()) }
            var customSplits by remember(beamToEdit.id) {
                mutableStateOf(
                    initialOps.associateWith { op ->
                        val amt = initialShares[op] ?: (beamToEdit.operatorRate / initialOps.size.coerceAtLeast(1))
                        "%.0f".format(amt)
                    }
                )
            }

            val candidatePool = remember(machineOps, allMachineOps, selectedOps) {
                val merged = LinkedHashMap<String, String>()
                (machineOps + selectedOps + allMachineOps).forEach { op ->
                    val clean = op.trim()
                    if (clean.isNotEmpty() && !merged.containsKey(clean.lowercase())) {
                        merged[clean.lowercase()] = clean
                    }
                }
                merged.values.toList()
            }

            AlertDialog(
                onDismissRequest = { showEditOperatorsDialog = null },
                shape = RoundedCornerShape(16.dp),
                title = {
                    Text("Edit Beam Operator(s) • ${beamToEdit.beamNumber}", fontWeight = FontWeight.Bold, style = LoomFlowTheme.typography.titleMedium)
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Select one or more operators who worked on this beam (Rate: ₹%.0f).".format(beamToEdit.operatorRate),
                            fontSize = 12.5.sp,
                            color = LoomFlowTheme.colors.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            candidatePool.forEach { op ->
                                val isSelected = selectedOps.any { it.equals(op, ignoreCase = true) }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedOps = if (isSelected) {
                                            selectedOps.filterNot { it.equals(op, ignoreCase = true) }
                                        } else {
                                            selectedOps + op
                                        }
                                    },
                                    label = { Text(op, fontSize = 12.sp) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = otherOpInput,
                                onValueChange = { otherOpInput = it },
                                label = { Text("Add Other Operator") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = {
                                    val clean = otherOpInput.trim()
                                    if (clean.isNotEmpty() && selectedOps.none { it.equals(clean, ignoreCase = true) }) {
                                        selectedOps = selectedOps + clean
                                        otherOpInput = ""
                                    }
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("+ Add")
                            }
                        }

                        if (selectedOps.size > 1) {
                            val equalAmt = beamToEdit.operatorRate / selectedOps.size
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !useCustomSplit,
                                    onClick = { useCustomSplit = false },
                                    label = { Text("Equal (₹%.1f each)".format(equalAmt), fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = useCustomSplit,
                                    onClick = {
                                        useCustomSplit = true
                                        customSplits = selectedOps.associateWith { op ->
                                            customSplits[op] ?: "%.0f".format(equalAmt)
                                        }
                                    },
                                    label = { Text("Custom Split (₹)", fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (useCustomSplit) {
                                selectedOps.forEach { op ->
                                    OutlinedTextField(
                                        value = customSplits[op] ?: "",
                                        onValueChange = { v ->
                                            customSplits = customSplits.toMutableMap().apply { put(op, v) }
                                        },
                                        label = { Text("Share for $op (₹)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (selectedOps.isNotEmpty()) {
                                val opNameStr = selectedOps.joinToString(", ")
                                val sharesEncoded = if (useCustomSplit && selectedOps.size > 1) {
                                    val equalFallback = beamToEdit.operatorRate / selectedOps.size
                                    val shareMap = selectedOps.associateWith { op ->
                                        customSplits[op]?.toDoubleOrNull() ?: equalFallback
                                    }
                                    encodeOperatorShares(shareMap)
                                } else {
                                    null
                                }
                                viewModel.updateBeamOperators(beamToEdit.id, opNameStr, sharesEncoded)
                                showEditOperatorsDialog = null
                            }
                        },
                        enabled = selectedOps.isNotEmpty(),
                        modifier = Modifier.testTag("save_edit_beam_operators")
                    ) {
                        Text("Save Operators")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditOperatorsDialog = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // --- Edit Beam Hamal & Gala Rate Dialog ---
        showEditHamalDialog?.let { beamToEdit ->
            val currentGala = beamToEdit.effectiveGalaName()
            val configuredGalaRate = viewModel.getGalaRateForLocation(currentGala)
            var editHamalName by remember(beamToEdit.id) { mutableStateOf(beamToEdit.transportedBy ?: "") }
            var editHamalRate by remember(beamToEdit.id) {
                val initRate = beamToEdit.effectiveHamalRate(galaRates)
                mutableStateOf(if (initRate > 0.0) "%.0f".format(initRate) else "")
            }

            AlertDialog(
                onDismissRequest = { showEditHamalDialog = null },
                shape = RoundedCornerShape(16.dp),
                title = {
                    Text("Edit Hamal & Gala Wage • ${beamToEdit.beamNumber}", fontWeight = FontWeight.Bold, style = LoomFlowTheme.typography.titleMedium)
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Gala Destination: $currentGala" +
                                if (configuredGalaRate > 0.0) " (Default rate: ₹%.0f)".format(configuredGalaRate) else "",
                            fontSize = 12.5.sp,
                            color = LoomFlowTheme.colors.onSurfaceVariant
                        )
                        if (knownHamals.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                knownHamals.forEach { hamal ->
                                    FilterChip(
                                        selected = editHamalName.trim().equals(hamal, ignoreCase = true),
                                        onClick = { editHamalName = hamal },
                                        label = { Text(hamal, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = editHamalName,
                            onValueChange = { editHamalName = it },
                            label = { Text("Hamal Worker Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_dialog_hamal_name")
                        )
                        OutlinedTextField(
                            value = editHamalRate,
                            onValueChange = { editHamalRate = it },
                            label = { Text("Hamal Gala Wage (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_dialog_hamal_rate")
                        )
                        if (configuredGalaRate > 0.0) {
                            TextButton(
                                onClick = { editHamalRate = "%.0f".format(configuredGalaRate) }
                            ) {
                                Text("Use $currentGala Gala Rate (₹%.0f)".format(configuredGalaRate))
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val parsed = editHamalRate.toDoubleOrNull() ?: configuredGalaRate
                            viewModel.updateBeamHamal(
                                beamId = beamToEdit.id,
                                transportedBy = editHamalName.takeIf { it.isNotBlank() },
                                hamalRate = parsed.coerceAtLeast(0.0)
                            )
                            showEditHamalDialog = null
                        },
                        modifier = Modifier.testTag("save_edit_beam_hamal")
                    ) {
                        Text("Save Hamal Info")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditHamalDialog = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun StatusProgressStepper(status: String, beam: Beam) {
    val steps = listOf(
        Triple("Warped", "CREATED", Icons.Default.Waves),
        Triple("Stored", "WAREHOUSE", Icons.Default.Warehouse),
        Triple("On Loom", "ON_LOOM", Icons.Default.SettingsInputComponent),
        Triple("Done", "COMPLETED", Icons.Default.CheckCircle)
    )
    
    val currentStepIndex = when (status) {
        "CREATED" -> 0
        "WAREHOUSE" -> 1
        "ON_LOOM" -> 2
        "COMPLETED" -> 3
        else -> 0
    }
    
    val subtitleText = when (status) {
        "CREATED" -> "M/C ${beam.warpingMachineId}"
        "WAREHOUSE" -> beam.warehouseLocation ?: ""
        "ON_LOOM" -> beam.unitId?.let { "${it.replace("Unit ", "U")}-L${beam.loomNumber}" } ?: ""
        "COMPLETED" -> "Archived"
        else -> ""
    }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.25f))
            .padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, step ->
            val isCompleted = index < currentStepIndex
            val isCurrent = index == currentStepIndex
            val isActive = index <= currentStepIndex
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    // Line before (except first element)
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.5.dp)
                                .background(
                                    if (isActive) LoomFlowTheme.colors.primary
                                    else LoomFlowTheme.colors.outline.copy(alpha = 0.2f)
                                )
                        )
                    }
                    
                    // Node circle with Icon
                    val bgCol = if (isCurrent) {
                        LoomFlowTheme.colors.primary
                    } else if (isCompleted) {
                        LoomFlowTheme.colors.primary.copy(alpha = 0.15f)
                    } else {
                        LoomFlowTheme.colors.surfaceVariant
                    }
                    
                    val borderCol = if (isActive) {
                        LoomFlowTheme.colors.primary
                    } else {
                        LoomFlowTheme.colors.outline.copy(alpha = 0.3f)
                    }
                    
                    val iconCol = if (isCurrent) {
                        LoomFlowTheme.colors.onPrimary
                    } else if (isCompleted) {
                        LoomFlowTheme.colors.primary
                    } else {
                        LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.35f)
                    }

                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(bgCol, CircleShape)
                            .border(1.2.dp, borderCol, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = step.third,
                            contentDescription = null,
                            tint = iconCol,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    
                    // Line after (except last element)
                    if (index < steps.size - 1) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.5.dp)
                                .background(
                                    if (index < currentStepIndex) LoomFlowTheme.colors.primary
                                    else LoomFlowTheme.colors.outline.copy(alpha = 0.2f)
                                )
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = step.first,
                    fontSize = 11.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActive) LoomFlowTheme.colors.onSurface else LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.6f)
                )
                
                if (isCurrent && subtitleText.isNotEmpty()) {
                    Text(
                        text = subtitleText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoomFlowTheme.colors.primary,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatFilterCard(
    title: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(138.dp)
            .heightIn(min = 100.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) LoomFlowTheme.colors.primaryContainer
                             else LoomFlowTheme.colors.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.outlineVariant
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 2.dp else 0.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = (if (isSelected) LoomFlowTheme.colors.primary else color).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) LoomFlowTheme.colors.primary else color,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(LoomFlowTheme.colors.primary, CircleShape)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) LoomFlowTheme.colors.onPrimaryContainer else LoomFlowTheme.colors.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = count.toString(),
                fontFamily = DisplayFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) LoomFlowTheme.colors.onPrimaryContainer else LoomFlowTheme.colors.onSurface
            )
        }
    }
}

@Composable
fun QuickSortChip(
    text: String,
    isSelected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val bgCol = if (isSelected) LoomFlowTheme.colors.primaryContainer else LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.25f)
    val textCol = if (isSelected) LoomFlowTheme.colors.onPrimaryContainer else LoomFlowTheme.colors.onSurfaceVariant
    val borderCol = if (isSelected) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.outlineVariant

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgCol)
            .border(1.dp, borderCol, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            fontSize = 12.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = textCol
        )
    }
}

@Composable
fun QuickYarnChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgCol = if (isSelected) LoomFlowTheme.colors.secondaryContainer else LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.25f)
    val textCol = if (isSelected) LoomFlowTheme.colors.onSecondaryContainer else LoomFlowTheme.colors.onSurfaceVariant
    val borderCol = if (isSelected) LoomFlowTheme.colors.secondary else LoomFlowTheme.colors.outlineVariant

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgCol)
            .border(1.dp, borderCol, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = textCol
        )
    }
}

@Composable
fun BeamListItem(
    beam: Beam,
    beamTakas: List<Taka> = emptyList(),
    machines: List<WarpingMachine> = emptyList(),
    galaRates: List<GalaRateConfig> = emptyList(),
    onWarehouseClick: () -> Unit,
    onPlaceLoomClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onEditBeamTypeClick: () -> Unit,
    onEditOperatorsClick: () -> Unit = {},
    onEditHamalClick: () -> Unit = {}
) {
    val formatter = remember { SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()) }
    val formattedDate = remember(beam.createdTime) { formatter.format(Date(beam.createdTime)) }
    var isExpanded by remember { mutableStateOf(false) }

    val elapsedText = remember(beam.createdTime) {
        val diff = System.currentTimeMillis() - beam.createdTime
        val minutes = diff / (1000 * 60)
        val hours = minutes / 60
        val days = hours / 24
        when {
            days > 0 -> "$days d ago"
            hours > 0 -> "$hours h ago"
            minutes > 0 -> "$minutes m ago"
            else -> "just now"
        }
    }

    val statusTint = when (beam.status) {
        "CREATED" -> LoomFlowTheme.colors.primary
        "WAREHOUSE" -> LoomFlowTheme.colors.secondary
        "ON_LOOM" -> LoomFlowTheme.colors.tertiary
        "COMPLETED" -> LoomFlowTheme.colors.success
        else -> LoomFlowTheme.colors.onSurfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("beam_card_${beam.id}")
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.surface),
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = if (isExpanded) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 3.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(statusTint.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (beam.status) {
                                "CREATED" -> Icons.Default.Waves
                                "WAREHOUSE" -> Icons.Default.Warehouse
                                "ON_LOOM" -> Icons.Default.SettingsInputComponent
                                "COMPLETED" -> Icons.Default.CheckCircle
                                else -> Icons.Default.Inventory
                            },
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = statusTint
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Beam ${beam.beamNumber}",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.onSurface,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Fiber: ",
                                fontSize = 13.sp,
                                color = LoomFlowTheme.colors.onSurfaceVariant
                            )
                            Text(
                                text = beam.beamType,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomFlowTheme.colors.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(3.5.dp)
                                    .background(LoomFlowTheme.colors.outline, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = elapsedText,
                                fontSize = 13.sp,
                                color = LoomFlowTheme.colors.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = statusTint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = statusTint.copy(alpha = 0.35f)
                    )
                ) {
                    Text(
                        text = when (beam.status) {
                            "CREATED" -> "Newly Warped"
                            "WAREHOUSE" -> "Stored in Unit"
                            "ON_LOOM" -> "On Loom"
                            "COMPLETED" -> "Completed"
                            else -> "Unknown"
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        fontFamily = MonoFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusTint
                    )
                }
            }

            // Compact collapsed helper info row
            if (!isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.3f))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(14.dp), tint = LoomFlowTheme.colors.primary)
                        Text(
                            "${beam.ends} Ends",
                            fontFamily = MonoFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp), tint = LoomFlowTheme.colors.secondary)
                        Text(
                            "${beam.totalCuts} Cuts",
                            fontFamily = MonoFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(14.dp), tint = LoomFlowTheme.colors.success)
                        Text(
                            "₹${beam.operatorRate}",
                            fontFamily = MonoFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))

                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Expand",
                        tint = LoomFlowTheme.colors.primary.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Collapsible fully-detailed section
            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(14.dp))

                    // Spec Parameters Metrics Row (Grid capsules)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Ends/Strands Badge Module
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.35f))
                                .border(1.dp, LoomFlowTheme.colors.outlineVariant, RoundedCornerShape(14.dp))
                                .padding(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(LoomFlowTheme.colors.primary.copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Layers,
                                        contentDescription = null,
                                        tint = LoomFlowTheme.colors.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        "ENDS",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 10.5.sp,
                                        color = LoomFlowTheme.colors.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        "${beam.ends}",
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LoomFlowTheme.colors.onSurface
                                    )
                                }
                            }
                        }

                        // Planned Cuts Badge Module
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.35f))
                                .border(1.dp, LoomFlowTheme.colors.outlineVariant, RoundedCornerShape(14.dp))
                                .padding(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(LoomFlowTheme.colors.secondary.copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Build,
                                        contentDescription = null,
                                        tint = LoomFlowTheme.colors.secondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        "PLANNED",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 10.5.sp,
                                        color = LoomFlowTheme.colors.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        "${beam.totalCuts} cuts",
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LoomFlowTheme.colors.onSurface
                                    )
                                }
                            }
                        }

                        // Wage rate Badge Module
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.35f))
                                .border(1.dp, LoomFlowTheme.colors.outlineVariant, RoundedCornerShape(14.dp))
                                .padding(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(LoomFlowTheme.colors.success.copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = LoomFlowTheme.colors.success,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        "RATE",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 10.5.sp,
                                        color = LoomFlowTheme.colors.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        "₹${beam.operatorRate}",
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LoomFlowTheme.colors.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Beautiful status stepper timeline
                    Text(
                        text = "TRACKING STATUS TIMELINE",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoomFlowTheme.colors.onSurfaceVariant,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    StatusProgressStepper(status = beam.status, beam = beam)

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "PRODUCTION LOG & INFO",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoomFlowTheme.colors.primary,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    TextWithLabel(label = "Warping Machine Host:", value = "Machine ${beam.warpingMachineId}")

                    val resolvedShares = remember(beam, machines) { beam.resolveOperatorShares(machines) }
                    val operatorsSummary = remember(resolvedShares) {
                        if (resolvedShares.size <= 1) {
                            resolvedShares.keys.firstOrNull() ?: "Unassigned"
                        } else {
                            resolvedShares.entries.joinToString(", ") { (op, amt) -> "$op (₹%.0f)".format(amt) }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEditOperatorsClick() }
                            .testTag("edit_beam_operators_${beam.id}")
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Warping Operator(s):",
                            fontWeight = FontWeight.Medium,
                            color = LoomFlowTheme.colors.onSurfaceVariant,
                            fontSize = 13.5.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = operatorsSummary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = LoomFlowTheme.colors.primary,
                                textAlign = TextAlign.End
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Beam Operators",
                                tint = LoomFlowTheme.colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEditBeamTypeClick() }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Textile Yarn Config:",
                            fontWeight = FontWeight.Medium,
                            color = LoomFlowTheme.colors.onSurfaceVariant,
                            fontSize = 13.5.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = beam.beamType,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = LoomFlowTheme.colors.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Beam Type",
                                tint = LoomFlowTheme.colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    TextWithLabel(label = "Date Registered:", value = formattedDate)

                    if (beam.warehouseLocation != null) {
                        TextWithLabel(label = "Warehouse Storage Unit:", value = beam.warehouseLocation)
                    }

                    if (beam.unitId != null && beam.loomNumber != null) {
                        TextWithLabel(label = "Installed Loom Location:", value = "${beam.unitId} - Loom ${beam.loomNumber}")
                    }

                    val resolvedHamalRate = remember(beam, galaRates) { beam.effectiveHamalRate(galaRates) }
                    val hamalSummary = if (!beam.transportedBy.isNullOrBlank()) {
                        if (resolvedHamalRate > 0.0) {
                            "${beam.transportedBy} (₹%.0f • %s)".format(resolvedHamalRate, beam.effectiveGalaName())
                        } else {
                            beam.transportedBy!!
                        }
                    } else {
                        "Assign Hamal / Rate"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEditHamalClick() }
                            .testTag("edit_beam_hamal_${beam.id}")
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hamal & Gala Wage:",
                            fontWeight = FontWeight.Medium,
                            color = LoomFlowTheme.colors.onSurfaceVariant,
                            fontSize = 13.5.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = hamalSummary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (beam.transportedBy.isNullOrBlank()) LoomFlowTheme.colors.secondary else LoomFlowTheme.colors.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Hamal and Rate",
                                tint = LoomFlowTheme.colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    val elapsedDetailed = remember(beam.createdTime) {
                        val diff = System.currentTimeMillis() - beam.createdTime
                        val seconds = diff / 1000
                        val minutes = seconds / 60
                        val hours = minutes / 60
                        val days = hours / 24
                        when {
                            days > 0 -> "$days day(s), ${hours % 24} hours ago"
                            hours > 0 -> "$hours hour(s), ${minutes % 60} mins ago"
                            else -> "$minutes minute(s) ago"
                        }
                    }
                    TextWithLabel(label = "Total Storage Duration:", value = elapsedDetailed)

                    val producedTakas = remember(beamTakas) { beamTakas.filter { it.status == "PRODUCED" } }
                    if (producedTakas.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = LoomFlowTheme.colors.success,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PRODUCED TAKA CUTS LOGS (${producedTakas.size} / ${beam.totalCuts})",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoomFlowTheme.colors.success
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        producedTakas.forEach { taka ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.25f)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(LoomFlowTheme.colors.success)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Cut #${taka.cutNumber}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = LoomFlowTheme.colors.onSurface
                                        )
                                        if (!taka.takaNumber.isNullOrEmpty()) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "[${taka.takaNumber}]",
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.5.sp,
                                                color = LoomFlowTheme.colors.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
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
                                            fontSize = 11.5.sp,
                                            color = LoomFlowTheme.colors.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)

                    // Actions row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_beam_${beam.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete Beam",
                                tint = LoomFlowTheme.colors.error,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (beam.status == "CREATED" || beam.status == "WAREHOUSE" || beam.status == "ON_LOOM") {
                            FilledTonalButton(
                                onClick = onWarehouseClick,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("warehouse_btn_${beam.id}"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = LoomFlowTheme.colors.secondaryContainer.copy(alpha = 0.7f),
                                    contentColor = LoomFlowTheme.colors.onSecondaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (beam.warehouseLocation == null) "Send to Unit" else "Update Unit",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Button(
                                onClick = onPlaceLoomClick,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("place_loom_btn_${beam.id}"),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (beam.status == "ON_LOOM") Icons.Default.SwapHoriz else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (beam.status == "ON_LOOM") "Transfer Unit/Loom" else "Place on Loom",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Collapse",
                            tint = LoomFlowTheme.colors.primary.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TextWithLabel(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Medium,
            color = LoomFlowTheme.colors.onSurfaceVariant,
            fontSize = 13.5.sp
        )
        Text(
            text = value,
            fontWeight = FontWeight.SemiBold,
            color = LoomFlowTheme.colors.onSurface,
            fontSize = 14.sp
        )
    }
}

fun determineNextBeamNumber(
    machine: WarpingMachine,
    existingBeams: List<Beam>,
    targetMonth: String
): String {
    val machineBeams = existingBeams.filter { 
        it.warpingMachineId == machine.id && it.dateString == targetMonth 
    }
    if (machineBeams.isNotEmpty()) {
        // Find the beam with the maximum numeric part
        val maxNum = machineBeams.mapNotNull { it.beamNumber.toIntOrNull() }.maxOrNull()
        if (maxNum != null) {
            val nextNum = maxNum + 1
            val finalNum = if (nextNum in machine.rangeStart..machine.rangeEnd) nextNum else machine.rangeStart
            return finalNum.toString()
        }
    }
    // Form the default beam number matching the rangeStart of the selected machine with padding if needed
    return machine.rangeStart.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBeamDialog(
    machines: List<WarpingMachine>,
    beamTypes: List<BeamTypeConfig>,
    allBeams: List<Beam>,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, Int, Int, Double, Long, Int, String, String?, () -> Unit, (String) -> Unit) -> Unit
) {
    var machineId by remember(machines) { mutableStateOf(machines.firstOrNull()?.id ?: "") }
    var beamId by remember { mutableStateOf("") }
    var beamType by remember(beamTypes) { mutableStateOf(beamTypes.firstOrNull()?.name ?: "Cotton Filament") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var quantityInput by remember { mutableStateOf("1") }
    
    // For date selection
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
    
    val dateFormatter = remember { SimpleDateFormat("MM-yyyy", Locale.getDefault()) }
    val readableDateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val selectedDate = remember(datePickerState.selectedDateMillis) {
        datePickerState.selectedDateMillis?.let { Date(it) } ?: Date()
    }
    val formattedDateString = remember(selectedDate) { dateFormatter.format(selectedDate) }
    val readableDateString = remember(selectedDate) { readableDateFormatter.format(selectedDate) }

    val selectedMachine = remember(machines, machineId) { machines.find { it.id == machineId } }

    // Multi-operator assignment & wage split state
    var selectedOperators by remember { mutableStateOf<List<String>>(emptyList()) }
    var adhocOperatorInput by remember { mutableStateOf("") }
    var useCustomSplit by remember { mutableStateOf(false) }
    var customSplitInputs by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LaunchedEffect(machineId, machines) {
        val defaultOps = selectedMachine?.getOperatorsList().orEmpty()
        selectedOperators = defaultOps
        useCustomSplit = false
        customSplitInputs = emptyMap()
    }
    
    // Auto-generate beam number matching Selected Warping Machine, Existing Beams & Selected Month
    LaunchedEffect(machineId, allBeams, formattedDateString) {
        val machine = selectedMachine
        if (machine != null) {
            beamId = determineNextBeamNumber(machine, allBeams, formattedDateString)
        }
    }

    val digits = remember(beamId) { beamId.filter { it.isDigit() } }
    val numValue = remember(digits) { digits.toIntOrNull() }
    val quantity = remember(quantityInput) { quantityInput.toIntOrNull()?.coerceAtLeast(1) ?: 1 }

    val localValidationError = remember(beamId, selectedMachine, digits, numValue, quantity) {
        when {
            beamId.isBlank() -> "Beam ID cannot be blank"
            digits.isEmpty() -> "Beam ID must be numeric (e.g. 1050)"
            numValue == null -> "Invalid numeric value in Beam ID (numbers are too large)"
            selectedMachine != null -> {
                val lastNumValue = numValue + quantity - 1
                if (numValue !in selectedMachine.rangeStart..selectedMachine.rangeEnd) {
                    "Starting Beam number $numValue is out of machine range (${selectedMachine.rangeStart} to ${selectedMachine.rangeEnd})"
                } else if (lastNumValue !in selectedMachine.rangeStart..selectedMachine.rangeEnd) {
                    "Highest Beam number in sequence ($lastNumValue) exceeds machine range limit (${selectedMachine.rangeEnd})"
                } else null
            }
            else -> null
        }
    }

    val finalErrorText = errorText ?: localValidationError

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
                        imageVector = Icons.Default.Layers,
                        contentDescription = null,
                        tint = LoomFlowTheme.colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Warp New Warp-Beam",
                        fontWeight = FontWeight.Bold,
                        style = LoomFlowTheme.typography.titleMedium
                    )
                    Text(
                        text = "Industrial Loom Beam Production",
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
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (machines.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.errorContainer.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, LoomFlowTheme.colors.error.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Please register Warping Machines and their ranges in Settings first to generate warp-beams.",
                            modifier = Modifier.padding(16.dp),
                            color = LoomFlowTheme.colors.onErrorContainer,
                            style = LoomFlowTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    // 1st: SELECT WARPING MACHINE
                    Text(
                        text = "1. SELECT WARPING MACHINE",
                        style = LoomFlowTheme.typography.labelSmall,
                        color = LoomFlowTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    
                    var expandedMachine by remember { mutableStateOf(false) }
                    
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedMachine?.let { "${it.id} (Range: ${it.rangeStart} - ${it.rangeEnd})" } ?: "Select Machine",
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Warping Machine") },
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, "Select machine") },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = LoomFlowTheme.colors.onSurface,
                                disabledBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                                disabledLabelColor = LoomFlowTheme.colors.primary,
                                disabledTrailingIconColor = LoomFlowTheme.colors.onSurfaceVariant,
                                disabledPlaceholderColor = LoomFlowTheme.colors.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { expandedMachine = true }
                        )

                        DropdownMenu(
                            expanded = expandedMachine,
                            onDismissRequest = { expandedMachine = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            machines.forEach { machine ->
                                DropdownMenuItem(
                                    text = { 
                                        Column {
                                            Text(machine.id, fontWeight = FontWeight.Bold)
                                            Text("Range: ${machine.rangeStart} - ${machine.rangeEnd}", fontSize = 11.sp, color = Color.Gray)
                                        }
                                    },
                                    onClick = {
                                        machineId = machine.id
                                        errorText = null
                                        expandedMachine = false
                                    }
                                )
                            }
                        }
                    }

                    // 2nd: SELECT BEAM TYPE
                    Text(
                        text = "2. SELECT FIBER MATERIAL CLASS",
                        style = LoomFlowTheme.typography.labelSmall,
                        color = LoomFlowTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    
                    var expandedType by remember { mutableStateOf(false) }
                    
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = beamType,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Beam Type") },
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, "Select type") },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = LoomFlowTheme.colors.onSurface,
                                disabledBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                                disabledLabelColor = LoomFlowTheme.colors.primary,
                                disabledTrailingIconColor = LoomFlowTheme.colors.onSurfaceVariant,
                                disabledPlaceholderColor = LoomFlowTheme.colors.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("beam_type_selector"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { expandedType = true }
                        )

                        DropdownMenu(
                            expanded = expandedType,
                            onDismissRequest = { expandedType = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            beamTypes.forEach { typeConfig ->
                                DropdownMenuItem(
                                    text = { 
                                        Column {
                                            Text(typeConfig.name, fontWeight = FontWeight.Bold)
                                            Text("${typeConfig.ends} ends • ${typeConfig.defaultCuts} cuts", fontSize = 11.sp, color = Color.Gray)
                                        }
                                    },
                                    onClick = { 
                                        beamType = typeConfig.name
                                        expandedType = false 
                                    }
                                )
                            }
                        }
                    }

                    // WARPING OPERATOR(S) & WAGE SPLIT
                    val activeBeamConfig = remember(beamTypes, beamType) { beamTypes.find { it.name == beamType } }
                    val beamWageRate = activeBeamConfig?.operatorRate ?: 0.0
                    val machinePoolOps = remember(selectedMachine, machines, selectedOperators) {
                        val merged = LinkedHashMap<String, String>()
                        val machOps = selectedMachine?.getOperatorsList().orEmpty()
                        val otherOps = machines.flatMap { it.getOperatorsList() }
                        (machOps + selectedOperators + otherOps).forEach { op ->
                            val clean = op.trim()
                            if (clean.isNotEmpty() && !merged.containsKey(clean.lowercase())) {
                                merged[clean.lowercase()] = clean
                            }
                        }
                        merged.values.toList()
                    }

                    Text(
                        text = "WARPING OPERATOR(S) & SALARY SPLIT",
                        style = LoomFlowTheme.typography.labelSmall,
                        color = LoomFlowTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    if (machinePoolOps.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            machinePoolOps.forEach { op ->
                                val isOpSelected = selectedOperators.any { it.equals(op, ignoreCase = true) }
                                FilterChip(
                                    selected = isOpSelected,
                                    onClick = {
                                        selectedOperators = if (isOpSelected) {
                                            selectedOperators.filterNot { it.equals(op, ignoreCase = true) }
                                        } else {
                                            selectedOperators + op
                                        }
                                    },
                                    label = { Text(op, fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = adhocOperatorInput,
                            onValueChange = { adhocOperatorInput = it },
                            label = { Text("Add Co-Operator") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_beam_adhoc_op_input")
                        )
                        FilledTonalButton(
                            onClick = {
                                val clean = adhocOperatorInput.trim()
                                if (clean.isNotEmpty() && selectedOperators.none { it.equals(clean, ignoreCase = true) }) {
                                    selectedOperators = selectedOperators + clean
                                    adhocOperatorInput = ""
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("+ Add")
                        }
                    }

                    if (selectedOperators.size > 1) {
                        val equalShare = beamWageRate / selectedOperators.size
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !useCustomSplit,
                                onClick = { useCustomSplit = false },
                                label = { Text("Equal (₹%.1f each)".format(equalShare), fontSize = 11.5.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = useCustomSplit,
                                onClick = {
                                    useCustomSplit = true
                                    customSplitInputs = selectedOperators.associateWith { op ->
                                        customSplitInputs[op] ?: "%.0f".format(equalShare)
                                    }
                                },
                                label = { Text("Custom Split (₹)", fontSize = 11.5.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (useCustomSplit) {
                            selectedOperators.forEach { op ->
                                OutlinedTextField(
                                    value = customSplitInputs[op] ?: "",
                                    onValueChange = { v ->
                                        customSplitInputs = customSplitInputs.toMutableMap().apply { put(op, v) }
                                    },
                                    label = { Text("Wage for $op (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // 3rd: SELECT ENTRY DATE - Custom Outlined look
                    Text(
                        text = "3. ENTRY DATE",
                        style = LoomFlowTheme.typography.labelSmall,
                        color = LoomFlowTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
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
                                    text = "Select Entry Date",
                                    fontSize = 10.sp,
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

                    // 4th: BATCH QUANTITY INDICATION
                    Text(
                        text = "4. QUANTITY",
                        style = LoomFlowTheme.typography.labelSmall,
                        color = LoomFlowTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledIconButton(
                            onClick = {
                                val current = quantityInput.toIntOrNull() ?: 1
                                if (current > 1) {
                                    quantityInput = (current - 1).toString()
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("batch_quantity_decrement_btn"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = LoomFlowTheme.colors.primaryContainer,
                                contentColor = LoomFlowTheme.colors.onPrimaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Decrease Quantity"
                            )
                        }

                        OutlinedTextField(
                            value = quantityInput,
                            onValueChange = { newValue ->
                                if (newValue.isEmpty() || newValue.all { it.isDigit() }) {
                                    quantityInput = newValue
                                }
                            },
                            label = { Text("Batch Quantity (Beams count to make)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("batch_quantity_input"),
                            placeholder = { Text("Default sequence length is 1") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                                unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                            ),
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                            )
                        )

                        FilledIconButton(
                            onClick = {
                                val current = quantityInput.toIntOrNull() ?: 1
                                quantityInput = (current + 1).toString()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("batch_quantity_increment_btn"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = LoomFlowTheme.colors.primaryContainer,
                                contentColor = LoomFlowTheme.colors.onPrimaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Increase Quantity"
                            )
                        }
                    }

                    // 5th: BEAM ID AUTO-NUMBERED
                    Text(
                        text = "5. BEAM ID CONFIGURATION",
                        style = LoomFlowTheme.typography.labelSmall,
                        color = LoomFlowTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    OutlinedTextField(
                        value = beamId,
                        onValueChange = {
                            beamId = it
                            errorText = null
                        },
                        label = { Text("Beam ID (Auto-Generated / Editable)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("beam_id_input"),
                        placeholder = { Text("Numbers must match machine range") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                            unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                        ),
                        shape = RoundedCornerShape(12.dp),
                        isError = finalErrorText != null
                    )

                    // Live Sequence Draft Preview card
                    if (localValidationError == null && numValue != null && selectedMachine != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.primaryContainer.copy(alpha = 0.25f)),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.primary.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "SEQUENCE DRAFT PREVIEW",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LoomFlowTheme.colors.primary,
                                    letterSpacing = 1.1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val generatedIds = (0 until quantity).map { idx ->
                                    val currentNum = numValue + idx
                                    beamId.replace(digits, currentNum.toString())
                                }
                                Text(
                                    text = "Generates ${quantity} beam(s): " + generatedIds.joinToString(", "),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LoomFlowTheme.colors.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Machine: ${selectedMachine.id} • Target month: $formattedDateString",
                                    fontSize = 11.sp,
                                    color = LoomFlowTheme.colors.onPrimaryContainer.copy(alpha = 0.7f),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (finalErrorText != null) {
                        Text(
                            text = finalErrorText,
                            color = LoomFlowTheme.colors.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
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
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        if (localValidationError == null && beamId.isNotBlank() && machineId.isNotBlank()) {
                            val config = beamTypes.find { it.name == beamType }
                            if (config != null) {
                                val resolvedOps = selectedOperators.ifEmpty { selectedMachine?.getOperatorsList().orEmpty() }
                                val opNameStr = resolvedOps.joinToString(", ")
                                val sharesStr = if (useCustomSplit && resolvedOps.size > 1) {
                                    val eq = config.operatorRate / resolvedOps.size
                                    encodeOperatorShares(resolvedOps.associateWith { customSplitInputs[it]?.toDoubleOrNull() ?: eq })
                                } else null
                                onCreate(
                                    beamId, machineId, beamType, formattedDateString, config.defaultCuts, config.ends, config.operatorRate,
                                    selectedDate.time, quantity, opNameStr, sharesStr,
                                    {
                                        errorText = "Batch of $quantity beam(s) starting with $beamId created successfully! Enter next."
                                        // Auto-increment beam numeric part if possible
                                        val nums = beamId.filter { it.isDigit() }
                                        if (nums.isNotEmpty()) {
                                            val numberValue = nums.toIntOrNull()
                                            if (numberValue != null) {
                                                val length = nums.length
                                                val incremented = (numberValue + quantity).toString().padStart(length, '0')
                                                beamId = beamId.replace(nums, incremented)
                                            } else {
                                                beamId = ""
                                            }
                                        } else {
                                            beamId = ""
                                        }
                                        quantityInput = "1"
                                    },
                                    { errorMessage -> errorText = errorMessage }
                                )
                            }
                        }
                    },
                    enabled = machines.isNotEmpty() && beamId.isNotBlank() && localValidationError == null,
                    modifier = Modifier.fillMaxWidth().testTag("add_next_beam_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.secondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save & Add Next")
                }
                
                Button(
                    onClick = {
                        if (localValidationError == null && beamId.isNotBlank() && machineId.isNotBlank()) {
                            val config = beamTypes.find { it.name == beamType }
                            if (config != null) {
                                val resolvedOps = selectedOperators.ifEmpty { selectedMachine?.getOperatorsList().orEmpty() }
                                val opNameStr = resolvedOps.joinToString(", ")
                                val sharesStr = if (useCustomSplit && resolvedOps.size > 1) {
                                    val eq = config.operatorRate / resolvedOps.size
                                    encodeOperatorShares(resolvedOps.associateWith { customSplitInputs[it]?.toDoubleOrNull() ?: eq })
                                } else null
                                onCreate(
                                    beamId, machineId, beamType, formattedDateString, config.defaultCuts, config.ends, config.operatorRate,
                                    selectedDate.time, quantity, opNameStr, sharesStr,
                                    { onDismiss() },
                                    { errorMessage -> errorText = errorMessage }
                                )
                            } else {
                                errorText = "Invalid beam type"
                            }
                        } else {
                            errorText = "Please fill in all inputs correctly"
                        }
                    },
                    enabled = machines.isNotEmpty() && beamId.isNotBlank() && localValidationError == null,
                    modifier = Modifier.fillMaxWidth().testTag("submit_create_beam"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save & Close")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
