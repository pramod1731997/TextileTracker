package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Beam
import com.example.data.Powerloom
import com.example.ui.theme.LoomFlowTheme

/**
 * Interactive factory-floor visualization using saved loom-beam assignments.
 * Status does NOT represent actual running or stoppage without sensor data.
 */
@Composable
fun BusinessLoomMap(
    looms: List<Powerloom>,
    beamsById: Map<String, Beam>,
    remainingCuts: Map<String, Int>,
    onManage: () -> Unit
) {
    val units = remember(looms) { looms.map { it.unitId }.distinct().sorted() }
    var unit by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val currentUnit = unit?.takeIf { it in units } ?: units.firstOrNull().orEmpty()
    val displayed = remember(looms, currentUnit) {
        looms.filter { it.unitId == currentUnit }.sortedWith(
            compareBy<Powerloom> { it.loomNumber.toIntOrNull() ?: Int.MAX_VALUE }
                .thenBy { it.loomNumber }
        )
    }
    val shown = if (expanded) displayed else displayed.take(25)
    val selected = shown.find { it.id == selectedId }
    val selectedBeam = selected?.activeBeamId?.let { beamsById[it] }
    val colors = LoomFlowTheme.colors

    BusinessCard {
        BusinessSection("Interactive loom map",
            if (units.isEmpty()) "No units" else currentUnit + " · " + displayed.size + " looms")
        if (units.isEmpty()) {
            Text("Set up a powerloom unit to see your floor map.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
            TextButton(onClick = onManage) { Text("Configure looms") }
        } else {
            BusinessFilters(units, currentUnit) {
                unit = it
                selectedId = null
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                shown.chunked(5).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()) {
                        row.forEach { loom ->
                            val beam = loom.activeBeamId?.let { beamsById[it] }
                            val left = beam?.let { remainingCuts[it.id] }
                            val base = when {
                                beam == null -> colors.surfaceVariant
                                left == 0 -> colors.primaryContainer
                                else -> colors.secondaryContainer
                            }
                            val selected = selectedId == loom.id
                            val surface by animateColorAsState(
                                targetValue = if (selected) colors.primary else base,
                                animationSpec = tween(180), label = "loom-cell"
                            )
                            val foreground = if (selected) colors.onPrimary
                                else colors.onSurface
                            Column(
                                modifier = Modifier.weight(1f).height(61.dp)
                                    .background(surface, RoundedCornerShape(9.dp))
                                    .clickable(role = Role.Button) {
                                        selectedId = if (selectedId == loom.id) null else loom.id
                                    }
                                    .testTag("loom_map_" + loom.id)
                                    .semantics {
                                        contentDescription = "Loom " + loom.loomNumber +
                                            if (beam == null) ", available" else ", beam mounted"
                                    }
                                    .padding(vertical = 8.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(loom.loomNumber, fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp, color = foreground, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                Text(
                                    when {
                                        beam == null -> "Empty"
                                        left == 0 -> "Done"
                                        else -> "Beam"
                                    },
                                    fontSize = 10.sp, color = foreground, maxLines = 1
                                )
                            }
                        }
                        repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (displayed.size > 25) {
                TextButton(
                    onClick = {
                        expanded = !expanded
                        if (!expanded) selectedId = null
                    },
                    modifier = Modifier.testTag("loom_map_expand")
                ) {
                    Text(if (expanded) "Show first 25 looms"
                        else "Show all " + displayed.size + " looms")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                Text("■ Available", fontSize = 11.sp,
                    color = colors.onSurfaceVariant)
                Text("■ Mounted", fontSize = 11.sp,
                    color = colors.secondary)
                Text("■ Cuts done", fontSize = 11.sp,
                    color = colors.primary)
            }
            if (selected != null) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .background(colors.surfaceVariant, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Loom " + selected.loomNumber + " · " + selected.unitId,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold)
                        Text(
                            if (selectedBeam == null) "No beam mounted"
                            else "Beam " + selectedBeam.beamNumber + " · " +
                                (remainingCuts[selectedBeam.id] ?: 0) + " remaining cuts",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onManage) { Text("Open") }
                }
            } else {
                Text("Tap a loom to view its assigned beam and remaining cuts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
            }
        }
    }
}
