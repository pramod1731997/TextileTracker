package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Beam
import com.example.data.Powerloom
import com.example.data.Taka
import com.example.ui.theme.LoomFlowTheme
import java.util.Locale

internal fun businessBeamProducedCount(cuts: List<Taka>): Int =
    cuts.count { it.status == "PRODUCED" }

internal fun businessBeamProgress(cuts: List<Taka>, totalCuts: Int): Float =
    if (totalCuts <= 0) 0f else (businessBeamProducedCount(cuts).toFloat() / totalCuts)
        .coerceIn(0f, 1f)

@Composable
fun BusinessBeamProgress(cuts: List<Taka>, totalCuts: Int, modifier: Modifier = Modifier) {
    val colors = LoomFlowTheme.colors
    val produced = businessBeamProducedCount(cuts)
    Column(modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TAKA progress", style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant)
            Text("$produced / $totalCuts", style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold, color = colors.onSurface)
        }
        Box(
            modifier = Modifier.fillMaxWidth().height(6.dp)
                .clip(RoundedCornerShape(6.dp)).background(colors.primaryContainer)
        ) {
            Box(modifier = Modifier.fillMaxWidth(businessBeamProgress(cuts, totalCuts))
                .height(6.dp).background(colors.secondary))
        }
    }
}

@Composable
private fun BusinessSheetField(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(label, modifier = Modifier.weight(0.43f),
            style = MaterialTheme.typography.bodySmall,
            color = LoomFlowTheme.colors.onSurfaceVariant)
        Text(value, modifier = Modifier.weight(0.57f),
            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
            color = LoomFlowTheme.colors.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessBeamDetailsSheet(
    beam: Beam,
    cuts: List<Taka>,
    onDismiss: () -> Unit,
    onManage: () -> Unit,
    onOpenTaka: (Taka) -> Unit
) {
    val colors = LoomFlowTheme.colors
    ModalBottomSheet(onDismissRequest = onDismiss,
        modifier = Modifier.testTag("beam_details_sheet"),
        containerColor = colors.background) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            .padding(bottom = 20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Beam " + beam.beamNumber,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(beam.beamType + " · " + beam.status.replace('_', ' '),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
            BusinessBeamProgress(cuts, beam.totalCuts)
            HorizontalDivider()
            BusinessSheetField("Warping machine", beam.warpingMachineId)
            BusinessSheetField("Location", when (beam.status) {
                "ON_LOOM" -> listOfNotNull(beam.unitId, beam.loomNumber)
                    .joinToString(" · Loom ")
                "WAREHOUSE" -> beam.warehouseLocation ?: beam.unitId ?: "Stored"
                "COMPLETED" -> "Completed"
                else -> "Warping"
            })
            BusinessSheetField("Total ends", beam.ends.toString())
            BusinessSheetField("Created", businessFormatDate(beam.createdTime))
            val produced = cuts.filter { it.status == "PRODUCED" }
            BusinessSheetField("Recorded fabric", String.format(Locale.US,
                "%.1f m · %.2f kg", produced.sumOf { it.meter },
                produced.sumOf { it.weight }))
            if (cuts.isNotEmpty()) {
                HorizontalDivider()
                Text("Cuts on this beam", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                cuts.sortedBy { it.cutNumber }.take(15).forEach { cut ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onOpenTaka(cut) }
                            .testTag("beam_cut_" + cut.id)
                            .padding(vertical = 9.dp, horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(cut.takaNumber ?: "Cut " + cut.cutNumber,
                            modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        Text(if (cut.status == "PRODUCED") "Produced" else "Remaining",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (cut.status == "PRODUCED") colors.success
                                else colors.onSurfaceVariant)
                    }
                }
                if (cuts.size > 15) {
                    Text("Showing 15 of ${cuts.size} cuts. Open management for the full list.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant)
                }
            }
            Button(onClick = { onDismiss(); onManage() },
                modifier = Modifier.fillMaxWidth().testTag("beam_sheet_manage")) {
                Text("Open beam management")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessLoomDetailsSheet(
    loom: Powerloom,
    beam: Beam?,
    cuts: List<Taka>,
    onDismiss: () -> Unit,
    onManage: () -> Unit,
    onOpenBeam: (Beam) -> Unit
) {
    val colors = LoomFlowTheme.colors
    ModalBottomSheet(onDismissRequest = onDismiss,
        modifier = Modifier.testTag("loom_details_sheet"),
        containerColor = colors.background) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Loom " + loom.loomNumber,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(loom.unitId, style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant)
            HorizontalDivider()
            BusinessSheetField("Assignment",
                if (loom.activeBeamId == null) "Available"
                else "Beam mounted (not live running status)")
            if (beam != null) {
                BusinessSheetField("Beam number", beam.beamNumber)
                BusinessSheetField("Quality", beam.beamType)
                BusinessBeamProgress(cuts, beam.totalCuts)
                TextButton(onClick = { onDismiss(); onOpenBeam(beam) },
                    modifier = Modifier.testTag("loom_sheet_open_beam")) {
                    Text("View beam " + beam.beamNumber)
                }
            } else if (loom.activeBeamId != null) {
                Text("Mounted beam record is not available.",
                    color = colors.onSurfaceVariant)
            }
            Button(onClick = { onDismiss(); onManage() },
                modifier = Modifier.fillMaxWidth()) {
                Text("Open loom management")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessTakaDetailsSheet(
    taka: Taka,
    beam: Beam?,
    onDismiss: () -> Unit,
    onFullRegister: () -> Unit
) {
    val colors = LoomFlowTheme.colors
    ModalBottomSheet(onDismissRequest = onDismiss,
        modifier = Modifier.testTag("taka_details_sheet"),
        containerColor = colors.background) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(taka.takaNumber ?: "Cut " + taka.cutNumber,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("TAKA record · " + taka.status,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
            HorizontalDivider()
            BusinessSheetField("Beam", beam?.beamNumber ?: taka.beamId)
            BusinessSheetField("Quality", beam?.beamType ?: "Unknown")
            BusinessSheetField("Cut", taka.cutNumber.toString())
            BusinessSheetField("Meters", String.format(Locale.US, "%.2f m", taka.meter))
            BusinessSheetField("Weight", String.format(Locale.US, "%.2f kg", taka.weight))
            BusinessSheetField("Recorded", businessFormatDate(taka.updateTime))
            Button(onClick = { onDismiss(); onFullRegister() },
                modifier = Modifier.fillMaxWidth()) {
                Text("Open full TAKA register")
            }
        }
    }
}
