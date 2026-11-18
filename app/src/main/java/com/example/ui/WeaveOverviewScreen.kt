package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Beam
import com.example.data.Powerloom
import com.example.ui.theme.LoomFlowTheme
import com.example.ui.theme.WeaveLegend
import com.example.ui.theme.WeaveLoomTile
import com.example.ui.theme.WeaveMetric
import com.example.ui.theme.WeavePageHeading
import com.example.ui.theme.WeaveSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * WEAVE OS 2.0: real Room-driven mill overview. The unit grid reflects assigned
 * beams and recorded cuts; it does not pretend to read live machine sensors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeaveOverviewScreen(
    viewModel: TextileViewModel,
    onCreateBeam: () -> Unit,
    onManageLooms: () -> Unit,
    onRecordTaka: () -> Unit,
    onOpenTrace: () -> Unit
) {
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val beamById = remember(beams) { beams.associateBy { it.id } }
    val cutsByBeam = remember(takas) { takas.groupBy { it.beamId } }

    // Re-evaluate at midnight for overnight shifts. The timer only runs while
    // the dashboard is composed and has no effect on stored production records.
    var clockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            if (recordedLocalDayBounds(now) != recordedLocalDayBounds(clockMillis)) {
                clockMillis = now
            }
            delay(60_000L)
        }
    }
    val dayBounds = remember(clockMillis) { recordedLocalDayBounds(clockMillis) }
    val metrics = remember(looms, beams, takas, dayBounds) {
        calculateMillOverview(looms, beams, takas, dayBounds.first, dayBounds.second)
    }
    val units = remember(looms) { looms.map { it.unitId }.distinct().sorted() }
    var selectedUnit by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(units) {
        if (selectedUnit !in units) selectedUnit = units.firstOrNull().orEmpty()
    }
    val unitLooms = remember(looms, selectedUnit) {
        looms.filter { it.unitId == selectedUnit }.sortedWith(loomNumberComparator())
    }
    val width = LocalConfiguration.current.screenWidthDp
    val columns = when {
        width >= 920 -> 10
        width >= 600 -> 7
        width < 360 -> 4
        else -> 5
    }
    val loomRows = remember(unitLooms, columns) { unitLooms.chunked(columns) }
    var selectedLoomId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedLoom = looms.find { it.id == selectedLoomId }
    val selectedBeam = selectedLoom?.activeBeamId?.let(beamById::get)
    val selectedCuts = selectedBeam?.let { cutsByBeam[it.id].orEmpty() }.orEmpty()
    val localDate = remember(clockMillis) {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(Date(clockMillis))
    }

    Scaffold(containerColor = LoomFlowTheme.colors.background) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .testTag("weave_mill_overview"),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = 18.dp,
                bottom = LocalBottomBarClearance.current + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "heading") {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    WeavePageHeading(
                        eyebrow = "WEAVE OS 2.0 / Factory",
                        title = "Mill Overview",
                        subtitle = localDate
                    )
                    Text(
                        "Based on your saved production and loom records",
                        style = MaterialTheme.typography.labelSmall,
                        color = LoomFlowTheme.colors.onSurfaceVariant
                    )
                }
            }

            item(key = "metrics") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WeaveMetric("Total", metrics.totalLooms.toString(), "Looms", Icons.Default.GridView, Modifier.weight(1f))
                    WeaveMetric("Mounted", metrics.mountedLooms.toString(), "Beam assigned", Icons.Default.Layers, Modifier.weight(1f), LoomFlowTheme.colors.success)
                    WeaveMetric("Empty", metrics.emptyLooms.toString(), "No beam", Icons.Default.Factory, Modifier.weight(1f), LoomFlowTheme.colors.warning)
                }
            }

            item(key = "today") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = LoomFlowTheme.colors.heroStart,
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = LoomFlowTheme.colors.heroAccent, modifier = Modifier.size(18.dp))
                            Text(
                                "TODAY'S RECORDED OUTPUT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = LoomFlowTheme.colors.heroOnDark.copy(alpha = 0.82f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    metrics.recordedTodayCuts.toString() + " TAKAs",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = LoomFlowTheme.colors.heroOnDark,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    String.format(Locale.getDefault(), "%.1f m  •  %.1f kg",
                                        metrics.recordedTodayMeters, metrics.recordedTodayWeight),
                                    color = LoomFlowTheme.colors.heroOnDark.copy(alpha = 0.80f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = onOpenTrace) {
                                Text("View", color = LoomFlowTheme.colors.heroOnDark)
                                Spacer(Modifier.width(3.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = LoomFlowTheme.colors.heroOnDark, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            item(key = "actions") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onRecordTaka,
                        modifier = Modifier.weight(1f).height(52.dp).testTag("weave_record_taka"),
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Record TAKA", maxLines = 1, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onCreateBeam,
                        modifier = Modifier.weight(1f).height(52.dp).testTag("weave_manage_beams"),
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Beams", maxLines = 1)
                    }
                }
            }

            item(key = "loom-section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Mill floor",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = LoomFlowTheme.colors.onBackground
                            )
                            Text(
                                "Tap a loom to inspect its recorded assignment",
                                style = MaterialTheme.typography.bodySmall,
                                color = LoomFlowTheme.colors.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onManageLooms) { Text("Manage") }
                    }
                    if (units.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(units, key = { "unit-" + it }) { unit ->
                                FilterChip(
                                    selected = selectedUnit == unit,
                                    onClick = { selectedUnit = unit },
                                    label = { Text(unit) }
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WeaveLegend("Mounted", LoomFlowTheme.colors.success)
                            WeaveLegend("Last cuts", LoomFlowTheme.colors.info)
                            WeaveLegend("Empty", LoomFlowTheme.colors.outline)
                        }
                    }
                }
            }

            if (units.isEmpty()) {
                item(key = "no-looms") {
                    WeaveSurface(modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, tint = LoomFlowTheme.colors.primary)
                        Text("No looms configured yet", fontWeight = FontWeight.Bold)
                        Text(
                            "Create a unit and add its looms in Mill Setup before tracking placements.",
                            color = LoomFlowTheme.colors.onSurfaceVariant
                        )
                        Button(onClick = onManageLooms) { Text("Set up looms") }
                    }
                }
            } else {
                itemsIndexed(loomRows, key = { index, _ -> "loom-row-" + selectedUnit + "-" + index }) { _, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        row.forEach { loom ->
                            val beam = loom.activeBeamId?.let(beamById::get)
                            val remaining = beam?.let { cutsByBeam[it.id]?.count { t -> t.status == "REMAINING" } }
                            WeaveLoomTile(
                                loom = loom,
                                beam = beam,
                                remainingCuts = remaining,
                                selected = selectedLoomId == loom.id,
                                onClick = { selectedLoomId = loom.id },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            item(key = "warehouse") {
                WeaveSurface(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warehouse, contentDescription = null, tint = LoomFlowTheme.colors.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Beams awaiting placement", fontWeight = FontWeight.Bold)
                            Text(
                                metrics.createdOrStoredBeams.toString() + " created or in warehouse",
                                style = MaterialTheme.typography.bodySmall,
                                color = LoomFlowTheme.colors.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onCreateBeam) { Text("Open") }
                    }
                }
            }
            item(key = "privacy-note") {
                Text(
                    "Operational statuses reflect entered records, not live machine telemetry.",
                    style = MaterialTheme.typography.labelSmall,
                    color = LoomFlowTheme.colors.onSurfaceVariant
                )
            }
        }
    }

    if (selectedLoom != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedLoomId = null },
            containerColor = LoomFlowTheme.colors.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                WeavePageHeading(
                    eyebrow = selectedLoom.unitId,
                    title = "Loom " + selectedLoom.loomNumber,
                    subtitle = if (selectedBeam == null) "No beam currently assigned" else "Beam " + selectedBeam.beamNumber
                )
                if (selectedBeam != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WeaveSurface(modifier = Modifier.weight(1f)) {
                            Text("Fabric", color = LoomFlowTheme.colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                            Text(selectedBeam.beamType, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        WeaveSurface(modifier = Modifier.weight(1f)) {
                            Text("Remaining", color = LoomFlowTheme.colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                            Text(
                                selectedCuts.count { it.status == "REMAINING" }.toString() + " / " + selectedBeam.totalCuts,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Button(
                        onClick = {
                            selectedLoomId = null
                            onRecordTaka()
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Record production")
                    }
                } else {
                    Text(
                        "An empty loom can be assigned a beam from the Loom Management screen.",
                        color = LoomFlowTheme.colors.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        selectedLoomId = null
                        onManageLooms()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Open loom management")
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
