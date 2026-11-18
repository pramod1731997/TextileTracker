package com.example.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Beam
import com.example.data.Powerloom
import com.example.data.Taka
import com.example.ui.theme.LoomFlowTheme
import com.example.ui.theme.WeavePageHeading
import com.example.ui.theme.WeaveSurface
import java.util.Locale

/**
 * Operator mode — today's production only. Historical entries and corrections
 * remain available through the full TAKA register.
 *
 * This screen never bypasses repository validation or writes directly to Room.
 */
@Composable
fun WeaveQuickEntryScreen(
    viewModel: TextileViewModel,
    onBack: () -> Unit,
    onFullRegister: () -> Unit,
    onManageLooms: () -> Unit
) {
    val powerlooms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val beamMap = remember(beams) { beams.associateBy { it.id } }
    val takasByBeam = remember(takas) { takas.groupBy { it.beamId } }

    val mountedLooms = remember(powerlooms, beams) {
        powerlooms.filter { loom ->
            val assignedBeam = loom.activeBeamId?.let(beamMap::get)
            assignedBeam != null && assignedBeam.status == "ON_LOOM"
        }
    }
    val units = remember(mountedLooms) {
        mountedLooms.map { it.unitId }.distinct().sorted()
    }
    var unit by rememberSaveable { mutableStateOf("") }
    var loomId by rememberSaveable { mutableStateOf("") }
    var loomSearch by rememberSaveable { mutableStateOf("") }
    var metersText by rememberSaveable { mutableStateOf("") }
    var weightText by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmation by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var savedMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(units) {
        if (unit !in units) unit = units.firstOrNull().orEmpty()
    }
    val loomsInUnit = remember(mountedLooms, unit, loomSearch) {
        mountedLooms.filter {
            it.unitId == unit && it.loomNumber.contains(loomSearch.trim(), ignoreCase = true)
        }.sortedWith(loomNumberComparator())
    }
    LaunchedEffect(unit, mountedLooms) {
        if (mountedLooms.none { it.unitId == unit && it.id == loomId }) {
            loomId = mountedLooms.filter { it.unitId == unit }
                .sortedWith(loomNumberComparator()).firstOrNull()?.id.orEmpty()
            metersText = ""
            weightText = ""
            error = null
        }
    }
    val chosenLoom = mountedLooms.find { it.id == loomId && it.unitId == unit }
    val selectedBeam = chosenLoom?.activeBeamId?.let(beamMap::get)
    val cuts = selectedBeam?.let { takasByBeam[it.id].orEmpty() }.orEmpty()
    val pending = cuts.filter { it.status == "REMAINING" }.minByOrNull { it.cutNumber }
    val produced = cuts.count { it.status == "PRODUCED" }

    val meters = metersText.toDoubleOrNull()
    val weight = weightText.toDoubleOrNull()
    // Searching must never allow saving to a loom hidden by the current filter.
    val valid = pending != null && loomsInUnit.any { it.id == loomId } &&
        meters != null && meters.isFinite() && meters > 0.0 &&
        weight != null && weight.isFinite() && weight > 0.0 && !saving
    val average = if (valid && meters != null && weight != null)
        String.format(Locale.getDefault(), "%.4f", weight / meters) else "—"

    Scaffold(
        containerColor = LoomFlowTheme.colors.background,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("quick_entry_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to mill floor")
                }
                Text(
                    "Production entry",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)
                    .testTag("weave_quick_entry"),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top = 10.dp, bottom = LocalBottomBarClearance.current + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    WeavePageHeading(
                        eyebrow = "WEAVE OS / Operator mode",
                        title = "Record a TAKA",
                        subtitle = "A focused workflow for today's factory output"
                    )
                }
                if (mountedLooms.isEmpty()) {
                    item {
                        WeaveSurface(Modifier.fillMaxWidth()) {
                            Text("No beams are currently mounted", fontWeight = FontWeight.Bold)
                            Text(
                                "Assign a beam to a loom first, then return to record a cut.",
                                color = LoomFlowTheme.colors.onSurfaceVariant
                            )
                            Button(onClick = onManageLooms) { Text("Go to Looms") }
                        }
                    }
                } else {
                    item {
                        WeaveSurface(Modifier.fillMaxWidth()) {
                            Text("1  SELECT A LOOM", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(units, key = { "unit-" + it }) { name ->
                                    FilterChip(
                                        selected = unit == name,
                                        onClick = {
                                            if (!saving) {
                                                unit = name
                                                loomSearch = ""
                                            }
                                        },
                                        label = { Text(name) },
                                        enabled = !saving
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = loomSearch,
                                onValueChange = {
                                    loomSearch = it
                                    error = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Find loom by number") },
                                singleLine = true
                            )
                            if (loomsInUnit.isEmpty()) {
                                Text("No mounted looms match this filter.", color = LoomFlowTheme.colors.onSurfaceVariant)
                            } else {
                                if (loomsInUnit.none { it.id == loomId }) {
                                    Text(
                                        "Tap a loom from these results before saving.",
                                        color = LoomFlowTheme.colors.warning,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(loomsInUnit, key = { "loom-" + it.id }) { loom ->
                                        FilterChip(
                                            selected = loom.id == loomId,
                                            onClick = {
                                                if (!saving) {
                                                    loomId = loom.id
                                                    metersText = ""
                                                    weightText = ""
                                                    error = null
                                                    savedMessage = null
                                                }
                                            },
                                            label = { Text("Loom " + loom.loomNumber) },
                                            enabled = !saving
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (selectedBeam != null) {
                        item {
                            WeaveSurface(Modifier.fillMaxWidth()) {
                                Text("2  CURRENT BEAM", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    (chosenLoom?.unitId ?: "") + " / Loom " + (chosenLoom?.loomNumber ?: "—"),
                                    color = LoomFlowTheme.colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    selectedBeam.beamNumber,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    selectedBeam.beamType + "  •  " + selectedBeam.ends + " ends",
                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Produced " + produced + " / " + selectedBeam.totalCuts)
                                    Text(
                                        if (pending == null) "No cuts left" else "Next: cut " + pending.cutNumber,
                                        color = LoomFlowTheme.colors.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = {
                                        if (selectedBeam.totalCuts > 0)
                                            (produced.toFloat() / selectedBeam.totalCuts).coerceIn(0f, 1f)
                                        else 0f
                                    },
                                    modifier = Modifier.fillMaxWidth().height(7.dp),
                                    color = LoomFlowTheme.colors.success,
                                    trackColor = LoomFlowTheme.colors.surfaceVariant
                                )
                            }
                        }
                        if (pending != null) {
                            item {
                                WeaveSurface(Modifier.fillMaxWidth()) {
                                    Text("3  ENTER MEASUREMENTS", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(
                                        value = metersText,
                                        onValueChange = {
                                            metersText = it
                                            error = null
                                            savedMessage = null
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("quick_entry_meters"),
                                        label = { Text("Fabric length (meters)") },
                                        placeholder = { Text("e.g. 195.50") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        enabled = !saving
                                    )
                                    OutlinedTextField(
                                        value = weightText,
                                        onValueChange = {
                                            weightText = it
                                            error = null
                                            savedMessage = null
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("quick_entry_weight"),
                                        label = { Text("Weight (kg)") },
                                        placeholder = { Text("e.g. 12.80") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        enabled = !saving
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Calculated kg per meter", color = LoomFlowTheme.colors.onSurfaceVariant)
                                        Text(average, fontWeight = FontWeight.Bold)
                                    }
                                    if (error != null) {
                                        Text(
                                            error.orEmpty(),
                                            color = LoomFlowTheme.colors.error,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Button(
                                        onClick = { confirmation = true },
                                        modifier = Modifier.fillMaxWidth().height(54.dp)
                                            .testTag("quick_entry_review"),
                                        shape = RoundedCornerShape(15.dp),
                                        enabled = valid
                                    ) {
                                        Icon(Icons.Default.EditNote, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (saving) "Saving..." else "Review and Save")
                                    }
                                    Text(
                                        "Uses local Room transactions. No internet connection is required.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LoomFlowTheme.colors.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            item {
                                WeaveSurface(Modifier.fillMaxWidth()) {
                                    Text("All cuts for this beam are recorded.", fontWeight = FontWeight.Bold)
                                    TextButton(onClick = onFullRegister) { Text("Open full TAKA register") }
                                }
                            }
                        }
                    }
                }
                if (savedMessage != null) {
                    item {
                        WeaveSurface(Modifier.fillMaxWidth(), background = LoomFlowTheme.colors.primaryContainer) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LoomFlowTheme.colors.success)
                                Spacer(Modifier.width(8.dp))
                                Text(savedMessage.orEmpty(), color = LoomFlowTheme.colors.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onFullRegister,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Full register / historical corrections")
                    }
                }
            }
        }
    }

    val confirmedTaka = pending
    if (confirmation && confirmedTaka != null && valid) {
        AlertDialog(
            onDismissRequest = { confirmation = false },
            title = { Text("Confirm recorded production") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(unit + " / Loom " + (chosenLoom?.loomNumber ?: "—"))
                    Text("Beam: " + (selectedBeam?.beamNumber ?: "—") + "  •  Cut " + confirmedTaka.cutNumber)
                    Text(metersText + " meters  •  " + weightText + " kg", fontWeight = FontWeight.Bold)
                    Text(
                        "Date: today. The TAKA number will be assigned automatically when the entry is saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LoomFlowTheme.colors.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !saving,
                    onClick = {
                        val targetId = confirmedTaka.id
                        val targetBeam = selectedBeam?.beamNumber.orEmpty()
                        val targetCut = confirmedTaka.cutNumber
                        val enteredMeters = meters
                        val enteredWeight = weight
                        if (!saving && enteredMeters != null && enteredWeight != null) {
                            saving = true
                            confirmation = false
                            viewModel.saveQuickProduction(
                                takaId = targetId,
                                meter = enteredMeters,
                                weight = enteredWeight,
                                onSaved = {
                                    saving = false
                                    metersText = ""
                                    weightText = ""
                                    error = null
                                    savedMessage = "Cut " + targetCut + " saved for " + targetBeam
                                },
                                onError = { reason ->
                                    saving = false
                                    error = reason
                                }
                            )
                        }
                    }
                ) { Text("Save TAKA") }
            },
            dismissButton = {
                TextButton(onClick = { confirmation = false }) { Text("Cancel") }
            }
        )
    }
}
