package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Beam
import com.example.data.Taka
import com.example.ui.theme.LoomFlowTheme

/** Status is a recorded workflow state, never a claim that a machine is running. */
internal data class WarpingHallCounts(
    val all: Int,
    val warped: Int,
    val stored: Int,
    val onLoom: Int,
    val completed: Int
) {
    val other: Int get() = (all - warped - stored - onLoom - completed).coerceAtLeast(0)
    fun forStatus(status: String): Int = when (status) {
        "CREATED" -> warped
        "WAREHOUSE" -> stored
        "ON_LOOM" -> onLoom
        "COMPLETED" -> completed
        else -> all
    }
}

internal fun warpingHallCounts(beams: List<Beam>): WarpingHallCounts {
    var warped = 0
    var stored = 0
    var onLoom = 0
    var completed = 0
    for (beam in beams) {
        when (beam.status) {
            "CREATED" -> warped++
            "WAREHOUSE" -> stored++
            "ON_LOOM" -> onLoom++
            "COMPLETED" -> completed++
        }
    }
    return WarpingHallCounts(beams.size, warped, stored, onLoom, completed)
}

internal fun warpingHallProducedCuts(takas: List<Taka>): Int =
    takas.count { it.status == "PRODUCED" }

internal fun warpingHallProgress(takas: List<Taka>, planned: Int): Float =
    if (planned <= 0) 0f else (warpingHallProducedCuts(takas).toFloat() / planned)
        .coerceIn(0f, 1f)

@Composable
internal fun WarpingHallOverview(
    counts: WarpingHallCounts,
    selectedStatus: String,
    onStatus: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LoomFlowTheme.colors
    val statusEntries = listOf(
        Triple("CREATED", "Warped", counts.warped),
        Triple("WAREHOUSE", "Stored", counts.stored),
        Triple("ON_LOOM", "On looms", counts.onLoom),
        Triple("COMPLETED", "Completed", counts.completed)
    )
    val statusColors = listOf(colors.primary, colors.secondary, colors.tertiary, colors.success)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BusinessCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .testTag("warping_flow_overview")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Warping hall overview", fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    Text(
                        "Recorded beam movement through the factory",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    counts.all.toString(),
                    fontSize = 27.sp, lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold, color = colors.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(9.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.surfaceVariant),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (counts.all > 0) {
                    statusEntries.forEachIndexed { index, entry ->
                        if (entry.third > 0) {
                            Box(
                                Modifier.weight(entry.third.toFloat()).fillMaxHeight()
                                    .background(statusColors[index])
                            )
                        }
                    }
                    if (counts.other > 0) {
                        Box(Modifier.weight(counts.other.toFloat()).fillMaxHeight()
                            .background(colors.outline))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                statusEntries.forEachIndexed { index, entry ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)) {
                        Text(
                            entry.third.toString(),
                            color = statusColors[index],
                            fontSize = 14.sp, fontWeight = FontWeight.Bold
                        )
                        Text(
                            entry.second,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth().testTag("warping_status_filters"),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            val entries = listOf(
                Triple("ALL", "All", counts.all),
                Triple("CREATED", "Warped", counts.warped),
                Triple("WAREHOUSE", "Stored", counts.stored),
                Triple("ON_LOOM", "On looms", counts.onLoom),
                Triple("COMPLETED", "Done", counts.completed)
            )
            items(entries, key = { it.first }) { (status, label, count) ->
                FilterChip(
                    selected = selectedStatus == status,
                    onClick = { onStatus(status) },
                    label = {
                        Text("$label $count", fontSize = 12.sp,
                            fontWeight = if (selectedStatus == status)
                                FontWeight.SemiBold else FontWeight.Medium)
                    },
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.testTag("warping_filter_$status")
                )
            }
        }
    }
}

@Composable
internal fun WarpingBeamProgress(
    takas: List<Taka>,
    planned: Int,
    modifier: Modifier = Modifier
) {
    val colors = LoomFlowTheme.colors
    val produced = warpingHallProducedCuts(takas)
    val ratio = warpingHallProgress(takas, planned)
    Column(
        modifier = modifier.fillMaxWidth().testTag("warping_beam_progress"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Cut progress", modifier = Modifier.weight(1f),
                fontSize = 11.sp, color = colors.onSurfaceVariant
            )
            Text(
                "$produced / $planned TAKAs",
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
        }
        Box(
            modifier = Modifier.fillMaxWidth().height(5.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(colors.primaryContainer)
        ) {
            Box(Modifier.fillMaxWidth(ratio).height(5.dp)
                .background(colors.secondary, RoundedCornerShape(5.dp)))
        }
    }
}
