package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.example.data.Beam
import com.example.data.Powerloom
import com.example.data.Taka
import com.example.ui.theme.LoomFlowTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun BusinessReportPeriodChart(
    takas: List<Taka>,
    window: BusinessReportWindow,
    modifier: Modifier = Modifier
) {
    val colors = LoomFlowTheme.colors
    val points = remember(takas, window) { businessReportDays(takas, window) }
    var metric by rememberSaveable { mutableStateOf("TAKAs") }
    var chosenTime by rememberSaveable(window.startMillis, window.endExclusiveMillis) {
        mutableStateOf(points.last().startMillis)
    }
    val selected = points.indexOfFirst { it.startMillis == chosenTime }
        .takeIf { it >= 0 } ?: points.lastIndex
    val current = points[selected]
    val values = points.map {
        when (metric) {
            "Meters" -> it.meters
            "Kg" -> it.weight
            else -> it.cuts.toDouble()
        }
    }
    val peak = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    val dateFormat = remember { SimpleDateFormat("dd", Locale.getDefault()) }
    BusinessCard(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Daily production", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${window.dayCount} days",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant)
        }
        BusinessFilters(listOf("TAKAs", "Meters", "Kg"), metric) { metric = it }
        Row(modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                when (metric) {
                    "Meters" -> String.format(Locale.US, "%.1f", current.meters)
                    "Kg" -> String.format(Locale.US, "%.2f", current.weight)
                    else -> current.cuts.toString()
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold, color = colors.primary
            )
            Text(metric, style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp).weight(1f))
            Text(current.label, style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth().height(134.dp)
                .testTag("report_daily_chart"),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            itemsIndexed(points, key = { _, point -> point.startMillis }) { index, point ->
                val active = index == selected
                val fraction by animateFloatAsState(
                    (values[index] / peak).toFloat().coerceIn(0f, 1f),
                    animationSpec = tween(260), label = "report_day_bar_$index"
                )
                val tint by animateColorAsState(
                    if (active) colors.tertiary else colors.secondary.copy(alpha = 0.55f),
                    animationSpec = tween(160), label = "report_day_tint_$index"
                )
                Column(
                    modifier = Modifier.width(if (window.dayCount <= 7) 43.dp else 31.dp)
                        .fillMaxHeight()
                        .clickable(role = Role.Button) { chosenTime = point.startMillis }
                        .testTag("report_day_$index")
                        .semantics {
                            contentDescription = point.label + ", ${point.cuts} TAKAs, " +
                                String.format(Locale.US, "%.1f meters", point.meters)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.width(if (window.dayCount <= 7) 23.dp else 17.dp)
                            .fillMaxHeight((fraction * 0.94f).coerceAtLeast(0.025f))
                            .background(tint, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)))
                    }
                    Text(dateFormat.format(Date(point.startMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) colors.tertiary else colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        Text("Swipe across days · tap a bar for its recorded totals",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant)
    }
}

@Composable
internal fun BusinessReportQualityChart(
    outputs: List<BusinessQualityOutput>,
    modifier: Modifier = Modifier
) {
    val colors = LoomFlowTheme.colors
    var metric by rememberSaveable { mutableStateOf("Meters") }
    var showAll by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val sorted = outputs.sortedByDescending { output ->
        when (metric) {
            "TAKAs" -> output.cuts.toDouble()
            "Kg" -> output.weight
            else -> output.meters
        }
    }
    val displayed = if (showAll) sorted else sorted.take(6)
    val accents = listOf(
        colors.primary, colors.secondary, colors.tertiary,
        if (colors.isDark) colors.heroAccent else colors.heroEnd
    )
    val total = sorted.sumOf {
        when (metric) {
            "TAKAs" -> it.cuts.toDouble()
            "Kg" -> it.weight
            else -> it.meters
        }
    }
    val peak = (sorted.maxOfOrNull {
        when (metric) {
            "TAKAs" -> it.cuts.toDouble()
            "Kg" -> it.weight
            else -> it.meters
        }
    } ?: 0.0).coerceAtLeast(1.0)
    BusinessCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Fabric quality breakdown", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${outputs.size} qualities", style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant)
        }
        BusinessFilters(listOf("Meters", "TAKAs", "Kg"), metric) { metric = it }
        if (outputs.isEmpty()) {
            Text("No production recorded for the selected dates.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
        } else {
            displayed.forEachIndexed { index, item ->
                val accent = accents[index % accents.size]
                val value = when (metric) {
                    "TAKAs" -> item.cuts.toDouble()
                    "Kg" -> item.weight
                    else -> item.meters
                }
                val percent = if (total > 0) value / total * 100.0 else 0.0
                val active = selected == item.name
                Column(modifier = Modifier.fillMaxWidth()
                    .clickable(role = Role.Button) {
                        selected = if (selected == item.name) null else item.name
                    }
                    .testTag("report_quality_" + item.name)
                    .padding(vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(item.name, modifier = Modifier.weight(1f),
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (metric == "TAKAs") "${item.cuts} · ${percent.toInt()}%"
                            else String.format(Locale.US, "%.1f %s · %.0f%%",
                                value, if (metric == "Kg") "kg" else "m", percent),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) colors.primary else colors.onSurfaceVariant
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(9.dp)
                        .background(colors.surfaceVariant, RoundedCornerShape(5.dp))) {
                        Box(Modifier.fillMaxWidth((value / peak).toFloat().coerceIn(0f, 1f))
                            .height(9.dp)
                            .background(
                                if (active) accent else accent.copy(alpha = 0.66f),
                                RoundedCornerShape(5.dp)))
                    }
                    if (active) {
                        Text(String.format(Locale.US,
                            "%d TAKAs · %.1f m · %.2f kg", item.cuts, item.meters, item.weight),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant)
                    }
                }
            }
            if (sorted.size > 6) {
                TextButton(onClick = { showAll = !showAll },
                    modifier = Modifier.testTag("report_qualities_show_all")) {
                    Text(if (showAll) "Show fewer" else "Show all ${sorted.size} qualities")
                }
            }
        }
    }
}

@Composable
internal fun BusinessReportFactorySnapshot(
    beams: List<Beam>,
    looms: List<Powerloom>
) {
    val colors = LoomFlowTheme.colors
    val units = remember(looms) { businessUnitAssignments(looms) }
    val completed = beams.count { it.status == "COMPLETED" }
    val mountedBeams = beams.count { it.status == "ON_LOOM" }
    BusinessCard(Modifier.fillMaxWidth()) {
        Text("Factory allocation snapshot", style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold)
        Text("$completed of ${beams.size} beams completed · $mountedBeams beams mounted",
            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        if (units.isEmpty()) {
            Text("Configure loom units to see assignments.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
        } else {
            units.forEach { unit ->
                val ratio = if (unit.total == 0) 0f else unit.mounted.toFloat() / unit.total
                Column(verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(unit.unit, modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium)
                        Text("${unit.mounted}/${unit.total} mounted",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant)
                    }
                    Box(Modifier.fillMaxWidth().height(8.dp)
                        .background(colors.surfaceVariant, RoundedCornerShape(5.dp))) {
                        Box(Modifier.fillMaxWidth(ratio).height(8.dp)
                            .background(colors.secondary, RoundedCornerShape(5.dp)))
                    }
                }
            }
        }
        Text("Current beam/loom assignments only; not historical utilization or live run status.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant)
    }
}
