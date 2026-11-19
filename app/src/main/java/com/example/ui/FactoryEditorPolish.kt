package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Beam
import com.example.data.WarpingMachine
import com.example.ui.theme.LoomFlowTheme

/** A preview of the exact last-numeric-group sequencing used by TextileViewModel.createBeam. */
internal data class BeamBatchDraft(
    val ids: List<String>,
    val error: String? = null
)

internal fun beamBatchDraft(
    machine: WarpingMachine?,
    firstNumber: String,
    quantityText: String,
    month: String,
    existingBeams: List<Beam>
): BeamBatchDraft {
    if (machine == null) return BeamBatchDraft(emptyList(), "Select a warping machine.")
    val quantity = quantityText.toIntOrNull()
    if (quantity == null || quantity !in 1..1000) {
        return BeamBatchDraft(emptyList(), "Enter a batch of 1–1000 beams.")
    }
    if (firstNumber.isBlank()) return BeamBatchDraft(emptyList(), "Enter a starting beam number.")
    val match = Regex("""\d+""").findAll(firstNumber).lastOrNull()
        ?: return BeamBatchDraft(emptyList(), "Beam number must include digits.")
    val start = match.value.toIntOrNull()
        ?: return BeamBatchDraft(emptyList(), "Beam number is too large.")
    val end = start.toLong() + quantity.toLong() - 1L
    if (start !in machine.rangeStart..machine.rangeEnd ||
        end !in machine.rangeStart.toLong()..machine.rangeEnd.toLong()) {
        return BeamBatchDraft(
            emptyList(),
            "Batch must fit machine range ${machine.rangeStart}–${machine.rangeEnd}."
        )
    }

    val generated = (0 until quantity).map { offset ->
        val next = (start + offset).toString().padStart(match.value.length, '0')
        firstNumber.replaceRange(match.range, next)
    }
    // The database identifies beams by `number_month`. Check the exact IDs, not
    // just the display number, so historical beams from other months stay valid.
    val existingIds = existingBeams.asSequence().map { it.id }.toHashSet()
    val duplicates = generated.filter { "${it}_$month" in existingIds }
    if (duplicates.isNotEmpty()) {
        val sample = duplicates.take(3).joinToString(", ")
        return BeamBatchDraft(generated,
            "${duplicates.size} already recorded for $month: $sample")
    }
    return BeamBatchDraft(generated)
}

internal fun nextBeamNumber(first: String, count: Int): String {
    val match = Regex("""\d+""").findAll(first).lastOrNull() ?: return ""
    val start = match.value.toIntOrNull() ?: return ""
    val next = start.toLong() + count.toLong()
    if (next > Int.MAX_VALUE) return ""
    return first.replaceRange(match.range, next.toString().padStart(match.value.length, '0'))
}

/** Current saved masters only: this heading never implies that machines are running. */
internal data class FactoryEditorSummaryData(
    val title: String,
    val subtitle: String,
    val savedCount: Int?,
    val countLabel: String
)
internal fun factoryEditorSummaryData(
    section: String, machines: Int, looms: Int, types: Int,
    workers: Int, galas: Int
): FactoryEditorSummaryData = when (section) {
    "MACHINES" -> FactoryEditorSummaryData(
        "Warping machines", "Machine ranges and operator assignments",
        machines, "registered")
    "LOOMS" -> FactoryEditorSummaryData(
        "Powerloom units", "Add individual looms or a numbered batch",
        looms, "configured")
    "BEAM_TYPES" -> FactoryEditorSummaryData(
        "Beam qualities", "Warp ends, planned cuts and operator rates",
        types, "qualities")
    "HAMAL_RATES" -> FactoryEditorSummaryData(
        "Galas & hamals", "Destination-wise rates and transport workers",
        galas + workers, "saved entries")
    "BACKUP" -> FactoryEditorSummaryData(
        "Offline backup", "Export your data before installing updates",
        null, "manual")
    "BULK_IMPORT" -> FactoryEditorSummaryData(
        "Bulk production entry", "Import saved production carefully",
        null, "review first")
    else -> FactoryEditorSummaryData("Factory guide",
        "How the factory registers connect", null, "help")
}

@Composable
internal fun FactoryEditorHeader(
    section: String,
    machines: Int,
    looms: Int,
    beamTypes: Int,
    workers: Int,
    galas: Int
) {
    val colors = LoomFlowTheme.colors
    val info = factoryEditorSummaryData(section, machines, looms, beamTypes, workers, galas)
    val accent = when (section) {
        "MACHINES", "BEAM_TYPES" -> colors.tertiary
        "LOOMS", "HAMAL_RATES" -> colors.secondary
        else -> colors.primary
    }
    val icon = when (section) {
        "MACHINES" -> Icons.Default.Waves
        "LOOMS" -> Icons.Default.Factory
        "BEAM_TYPES" -> Icons.Default.Layers
        "HAMAL_RATES" -> Icons.Default.Groups
        "BACKUP" -> Icons.Default.Backup
        "BULK_IMPORT" -> Icons.Default.UploadFile
        else -> Icons.Default.Inventory2
    }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("factory_editor_header"),
        color = lerp(colors.surface, accent, if (colors.isDark) 0.21f else 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.20f)),
        shape = RoundedCornerShape(13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier.size(34.dp)
                    .background(accent, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White,
                    modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    info.title, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    color = colors.onSurface, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(info.subtitle, style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant, maxLines = 2)
            }
            if (info.savedCount != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(info.savedCount.toString(),
                        color = accent, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text(info.countLabel, color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
