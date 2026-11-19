package com.example.ui

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Beam
import com.example.data.Powerloom
import com.example.ui.theme.LoomFlowTheme

/** A loom is 'mounted' only when a beam assignment exists; no running status is inferred. */
internal val businessLoomDisplayChoices = listOf("10", "20", "50", "All")
internal val businessLoomColumnChoices = listOf(4, 5, 6, 8, 10)
internal const val BUSINESS_MAP_ROWS = 4

internal fun businessSortedLoomsForUnit(looms: List<Powerloom>, unit: String): List<Powerloom> =
    looms.filter { it.unitId == unit }.sortedWith(
        compareBy<Powerloom> { it.loomNumber.toIntOrNull() ?: Int.MAX_VALUE }
            .thenBy { it.loomNumber }
    )

internal fun businessVisibleLooms(looms: List<Powerloom>, choice: String): List<Powerloom> =
    if (choice == "All") looms else looms.take(
        choice.toIntOrNull()?.takeIf { it > 0 } ?: 20
    )

/** Each horizontal page contains a fixed four-row grid. No vertical grid scrolling. */
internal fun businessLoomPages(looms: List<Powerloom>, columns: Int): List<List<Powerloom>> {
    require(columns > 0) { "Columns must be positive" }
    return looms.chunked(columns * BUSINESS_MAP_ROWS)
}

@Composable
fun BusinessLoomMap(
    looms: List<Powerloom>,
    beamsById: Map<String, Beam>,
    remainingCuts: Map<String, Int>,
    onManage: () -> Unit
) {
    val colors = LoomFlowTheme.colors
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("business_floor_map_layout", Context.MODE_PRIVATE)
    }
    val units = remember(looms) { looms.map { it.unitId }.distinct().sorted() }
    var requestedUnit by rememberSaveable { mutableStateOf(prefs.getString("unit", null)) }
    val unit = requestedUnit?.takeIf { it in units } ?: units.firstOrNull().orEmpty()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var fullscreen by rememberSaveable { mutableStateOf(false) }
    var countChoice by rememberSaveable(unit) {
        mutableStateOf(prefs.getString("count_$unit", "20")
            ?.takeIf { it in businessLoomDisplayChoices } ?: "20")
    }
    var columnChoice by rememberSaveable(unit) {
        mutableIntStateOf(prefs.getInt("columns_$unit", 5)
            .takeIf { it in businessLoomColumnChoices } ?: 5)
    }

    LaunchedEffect(unit, countChoice, columnChoice) {
        if (unit.isNotEmpty()) {
            prefs.edit().putString("unit", unit)
                .putString("count_$unit", countChoice)
                .putInt("columns_$unit", columnChoice)
                .apply()
        }
    }

    val ordered = remember(looms, unit) { businessSortedLoomsForUnit(looms, unit) }
    val shown = remember(ordered, countChoice) { businessVisibleLooms(ordered, countChoice) }
    val selected = shown.firstOrNull { it.id == selectedId }
    val selectedBeam = selected?.activeBeamId?.let { beamsById[it] }
    val mounted = ordered.count { it.activeBeamId != null }

    BusinessCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Factory floor", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Text(
                    if (units.isEmpty()) "No configured loom units"
                    else "$unit · ${ordered.size} looms · $mounted mounted",
                    fontSize = 12.sp, color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            if (units.isNotEmpty()) {
                IconButton(
                    onClick = { fullscreen = true },
                    modifier = Modifier.testTag("loom_map_fullscreen")
                ) {
                    Icon(Icons.Default.Fullscreen, contentDescription = "Expand floor map")
                }
            }
        }
        if (units.isEmpty()) {
            Text("Add powerloom units in Factory Setup to view the floor map.",
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            TextButton(onClick = onManage) { Text("Configure looms") }
        } else {
            BusinessFilters(units, unit) {
                requestedUnit = it
                selectedId = null
            }
            BusinessLoomCompactControls(
                countChoice, { countChoice = it; selectedId = null },
                columnChoice, { columnChoice = it }
            )
            BusinessLoomGrid(
                looms = shown, beamsById = beamsById, remainingCuts = remainingCuts,
                columns = columnChoice, selectedId = selectedId,
                onSelect = { selectedId = if (selectedId == it) null else it }
            )
            BusinessLoomLegend()
            BusinessLoomDetails(selected, selectedBeam, remainingCuts, onManage)
        }
    }

    if (fullscreen && units.isNotEmpty()) {
        Dialog(
            onDismissRequest = { fullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .testTag("loom_map_fullscreen_dialog"),
                color = colors.background
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$unit — Floor map",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${shown.size} of ${ordered.size} looms · $mounted mounted",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = { fullscreen = false },
                            modifier = Modifier.testTag("loom_map_close_fullscreen")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close floor map")
                        }
                    }
                    BusinessLoomCompactControls(
                        countChoice, { countChoice = it; selectedId = null },
                        columnChoice, { columnChoice = it },
                        tagPrefix = "loom_full"
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Zoom", modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium)
                        val index = businessLoomColumnChoices.indexOf(columnChoice)
                        IconButton(
                            onClick = {
                                if (index < businessLoomColumnChoices.lastIndex) {
                                    columnChoice = businessLoomColumnChoices[index + 1]
                                }
                            },
                            enabled = index < businessLoomColumnChoices.lastIndex,
                            modifier = Modifier.testTag("loom_map_zoom_out")
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out")
                        }
                        Text("$columnChoice across", fontSize = 12.sp,
                            color = colors.onSurfaceVariant)
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    columnChoice = businessLoomColumnChoices[index - 1]
                                }
                            },
                            enabled = index > 0,
                            modifier = Modifier.testTag("loom_map_zoom_in")
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in")
                        }
                    }
                    BusinessLoomGrid(
                        looms = shown, beamsById = beamsById, remainingCuts = remainingCuts,
                        columns = columnChoice, selectedId = selectedId,
                        onSelect = { selectedId = if (selectedId == it) null else it }
                    )
                    BusinessLoomLegend()
                    BusinessLoomDetails(selected, selectedBeam, remainingCuts, onManage)
                }
            }
        }
    }
}

/** The two settings share one short row instead of taking up multiple chip rows. */
@Composable
private fun BusinessLoomCompactControls(
    countChoice: String,
    onCount: (String) -> Unit,
    columnChoice: Int,
    onColumns: (Int) -> Unit,
    tagPrefix: String = "loom_map"
) {
    Row(
        modifier = Modifier.fillMaxWidth().testTag("loom_map_compact_controls"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BusinessMapDropdown(
            label = "Show",
            value = countChoice,
            choices = businessLoomDisplayChoices,
            onSelect = onCount,
            tagPrefix = "${tagPrefix}_count",
            modifier = Modifier.weight(1f)
        )
        BusinessMapDropdown(
            label = "Columns",
            value = columnChoice.toString(),
            choices = businessLoomColumnChoices.map { it.toString() },
            onSelect = { onColumns(it.toInt()) },
            tagPrefix = "${tagPrefix}_columns",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BusinessMapDropdown(
    label: String,
    value: String,
    choices: List<String>,
    onSelect: (String) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth().height(38.dp)
                .testTag("${tagPrefix}_trigger"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Text(
                "$label: $value",
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            choices.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice) },
                    onClick = {
                        expanded = false
                        onSelect(choice)
                    },
                    modifier = Modifier.testTag("${tagPrefix}_$choice")
                )
            }
        }
    }
}

/** Horizontal paging only: 4 fixed rows per page, no nested vertical scrolling. */
@Composable
private fun BusinessLoomGrid(
    looms: List<Powerloom>,
    beamsById: Map<String, Beam>,
    remainingCuts: Map<String, Int>,
    columns: Int,
    selectedId: String?,
    onSelect: (String) -> Unit
) {
    val colors = LoomFlowTheme.colors
    val pages = remember(looms, columns) { businessLoomPages(looms, columns) }
    val listState = rememberLazyListState()
    val pageIndex by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    LaunchedEffect(looms, columns) {
        if (pages.isNotEmpty()) listState.scrollToItem(0)
    }

    val cellHeight = 56.dp
    val gap = 5.dp
    val margin = 7.dp
    val boardHeight = cellHeight * BUSINESS_MAP_ROWS + gap * (BUSINESS_MAP_ROWS - 1) + margin * 2

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .testTag("loom_map_grid")
    ) {
        val pageWidth = maxWidth
        val cellWidth = ((pageWidth - margin * 2) - gap * (columns - 1)) / columns
        LazyRow(
            modifier = Modifier.fillMaxWidth().height(boardHeight),
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            userScrollEnabled = pages.size > 1
        ) {
            itemsIndexed(pages, key = { index, _ -> index }) { _, page ->
                Column(
                    modifier = Modifier.width(pageWidth).height(boardHeight)
                        .clip(RoundedCornerShape(13.dp))
                        .background(colors.surfaceVariant.copy(alpha = 0.55f))
                        .padding(margin),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    repeat(BUSINESS_MAP_ROWS) { row ->
                        val rowLooms = page.drop(row * columns).take(columns)
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            rowLooms.forEach { loom ->
                                val beam = loom.activeBeamId?.let { beamsById[it] }
                                val left = beam?.let { remainingCuts[it.id] }
                                val statusColor = when {
                                    loom.activeBeamId == null -> colors.surface
                                    left == 0 -> colors.primaryContainer
                                    else -> colors.secondaryContainer
                                }
                                val isSelected = selectedId == loom.id
                                val surface by animateColorAsState(
                                    targetValue = if (isSelected) colors.primary else statusColor,
                                    animationSpec = tween(170), label = "loom_status_cell"
                                )
                                val foreground = if (isSelected) colors.onPrimary
                                    else colors.onSurface
                                Column(
                                    modifier = Modifier.width(cellWidth).height(cellHeight)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(surface)
                                        .clickable(role = Role.Button) { onSelect(loom.id) }
                                        .testTag("loom_map_" + loom.id)
                                        .semantics {
                                            contentDescription = "Loom " + loom.loomNumber +
                                                if (loom.activeBeamId == null) ", available"
                                                else ", beam mounted"
                                        }
                                        .padding(vertical = 5.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        loom.loomNumber, fontSize = 14.sp, lineHeight = 17.sp,
                                        fontWeight = FontWeight.Bold, color = foreground,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                    if (columns <= 6) {
                                        Text(
                                            when {
                                                loom.activeBeamId == null -> "Empty"
                                                left == 0 -> "Done"
                                                else -> "Beam"
                                            },
                                            fontSize = 9.sp, lineHeight = 11.sp,
                                            color = foreground, maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(columns - rowLooms.size) { Spacer(Modifier.width(cellWidth)) }
                        }
                    }
                }
            }
        }
    }
    if (pages.size > 1) {
        val safePage = pageIndex.coerceIn(0, pages.lastIndex)
        val start = safePage * columns * BUSINESS_MAP_ROWS + 1
        val end = minOf(looms.size, (safePage + 1) * columns * BUSINESS_MAP_ROWS)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Swipe ← →  ·  $start–$end of ${looms.size}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.testTag("loom_map_scroll_hint")
            )
            Text(
                "${safePage + 1} / ${pages.size}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                modifier = Modifier.testTag("loom_map_page_indicator")
            )
        }
    }
}

@Composable
private fun BusinessLoomLegend() {
    val colors = LoomFlowTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("■ Available", fontSize = 11.sp, color = colors.onSurfaceVariant)
        Text("■ Mounted", fontSize = 11.sp, color = colors.secondary)
        Text("■ Cuts done", fontSize = 11.sp, color = colors.primary)
    }
}

@Composable
private fun BusinessLoomDetails(
    loom: Powerloom?,
    beam: Beam?,
    remainingCuts: Map<String, Int>,
    onManage: () -> Unit
) {
    val colors = LoomFlowTheme.colors
    if (loom == null) {
        Text("Tap any loom for its beam, quality and production progress.",
            fontSize = 12.sp, color = colors.onSurfaceVariant)
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceVariant)
            .padding(12.dp)
            .testTag("loom_map_selected_detail"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Loom ${loom.loomNumber} · ${loom.unitId}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(onClick = onManage) { Text("Manage") }
        }
        if (beam == null) {
            Text(
                if (loom.activeBeamId == null) "No beam assigned" else "Mounted beam record unavailable",
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            Text("Beam ${beam.beamNumber} · ${beam.beamType}",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            val remaining = remainingCuts[beam.id]
            if (remaining != null && beam.totalCuts > 0) {
                val produced = (beam.totalCuts - remaining).coerceIn(0, beam.totalCuts)
                Text("Produced $produced of ${beam.totalCuts} TAKAs · $remaining remaining",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
                Box(
                    modifier = Modifier.fillMaxWidth().height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.primaryContainer)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(produced.toFloat() / beam.totalCuts)
                            .height(5.dp).background(colors.secondary)
                    )
                }
            } else {
                Text("Production progress unavailable",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
            }
        }
    }
}
