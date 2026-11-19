package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Powerloom
import com.example.data.Taka
import com.example.ui.theme.LoomFlowTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ProductionDay(
    val startMillis: Long,
    val endMillis: Long,
    val label: String,
    val cuts: Int,
    val meters: Double,
    val weight: Double
)

/** Real local-calendar windows; no fixed 24h arithmetic at DST changes. */
fun summarizeProductionDays(takas: List<Taka>, now: Long, dayCount: Int): List<ProductionDay> {
    require(dayCount in 1..31)
    val calendar = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -(dayCount - 1))
    }
    val format = SimpleDateFormat("EEE", Locale.getDefault())
    val windows = (0 until dayCount).map {
        val start = calendar.timeInMillis
        val label = format.format(Date(start))
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        ProductionDay(start, calendar.timeInMillis, label, 0, 0.0, 0.0)
    }
    val counts = IntArray(dayCount)
    val lengths = DoubleArray(dayCount)
    val weights = DoubleArray(dayCount)
    takas.forEach { cut ->
        val timestamp = cut.updateTime
        if (cut.status == "PRODUCED" && timestamp != null) {
            val index = windows.indexOfFirst { timestamp >= it.startMillis && timestamp < it.endMillis }
            if (index >= 0) {
                counts[index]++
                lengths[index] += cut.meter
                weights[index] += cut.weight
            }
        }
    }
    return windows.mapIndexed { i, day ->
        day.copy(cuts = counts[i], meters = lengths[i], weight = weights[i])
    }
}

data class LoomOccupancy(val total: Int, val mounted: Int, val available: Int)
fun summarizeLoomOccupancy(looms: List<Powerloom>): LoomOccupancy {
    val assigned = looms.count { !it.activeBeamId.isNullOrBlank() }
    return LoomOccupancy(looms.size, assigned, looms.size - assigned)
}

@Composable
fun BusinessProductionChart(
    takas: List<Taka>,
    days: Int = 7,
    title: String = "Production trend",
    modifier: Modifier = Modifier,
    now: Long = System.currentTimeMillis()
) {
    var rangeDays by rememberSaveable { mutableIntStateOf(days) }
    val points = remember(takas, rangeDays, now) {
        summarizeProductionDays(takas, now, rangeDays)
    }
    var metric by rememberSaveable { mutableStateOf("TAKAs") }
    var selected by rememberSaveable(rangeDays) { mutableIntStateOf(rangeDays - 1) }
    val safeIndex = selected.coerceIn(0, rangeDays - 1)
    val chosen = points[safeIndex]
    val amounts = remember(points, metric) {
        points.map { if (metric == "TAKAs") it.cuts.toDouble() else it.meters }
    }
    val max = (amounts.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    val colors = LoomFlowTheme.colors
    BusinessCard(modifier) {
        Row(modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(
                modifier = Modifier.testTag("production_range_toggle"),
                onClick = { rangeDays = if (rangeDays == 7) 14 else 7 }
            ) {
                Text(if (rangeDays == 7) "14 days" else "7 days",
                    style = MaterialTheme.typography.labelMedium)
            }
        }
        BusinessFilters(listOf("TAKAs", "Meters"), metric) { metric = it }
        Row(verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                if (metric == "TAKAs") chosen.cuts.toString()
                else String.format(Locale.US, "%.1f", chosen.meters),
                fontSize = 25.sp, fontWeight = FontWeight.Bold, color = colors.primary
            )
            Text(if (metric == "TAKAs") "cuts" else "meters",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
            Spacer(Modifier.weight(1f))
            Text(SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(chosen.startMillis)),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
        }
        Box(Modifier.fillMaxWidth().height(135.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                for (line in 1..3) {
                    val y = size.height * (line / 4f)
                    drawLine(colors.outlineVariant, Offset(0f, y),
                        Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
            }
            Row(modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                points.forEachIndexed { index, day ->
                    val target = (amounts[index] / max).toFloat().coerceIn(0f, 1f)
                    val fraction by animateFloatAsState(
                        targetValue = target, animationSpec = tween(320),
                        label = "production-bar-" + index)
                    val tint by animateColorAsState(
                        targetValue = if (index == safeIndex) colors.tertiary
                            else if (index % 2 == 0) colors.primary.copy(alpha = 0.66f)
                            else colors.secondary.copy(alpha = 0.66f),
                        animationSpec = tween(170), label = "production-color-" + index)
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight()
                            .clickable(role = Role.Button) { selected = index }
                            .testTag("production_day_" + index)
                            .semantics {
                                contentDescription = day.label + ": " + day.cuts + " TAKAs, " +
                                    String.format(Locale.US, "%.1f meters", day.meters)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.BottomCenter) {
                            Box(Modifier.fillMaxWidth(0.62f)
                                .fillMaxHeight((fraction * 0.94f).coerceAtLeast(0.025f))
                                .background(tint, RoundedCornerShape(
                                    topStart = 5.dp, topEnd = 5.dp)))
                        }
                        Text(
                            if (rangeDays <= 7) day.label else
                                SimpleDateFormat("d", Locale.getDefault()).format(Date(day.startMillis)),
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 5.dp))
                    }
                }
            }
        }
        Text("Tap a bar to inspect a day · " + rangeDays + "-day view",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant)
    }
}

@Composable
fun BusinessOccupancyChart(looms: List<Powerloom>, modifier: Modifier = Modifier) {
    val status = remember(looms) { summarizeLoomOccupancy(looms) }
    val fraction = if (status.total == 0) 0f else
        status.mounted.toFloat() / status.total
    val animated by animateFloatAsState(
        targetValue = fraction, animationSpec = tween(500),
        label = "assigned-loom-ring"
    )
    val colors = LoomFlowTheme.colors
    BusinessCard(modifier) {
        Text("Loom assignments", style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold)
        Row(modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 12.dp.toPx()
                    val start = Offset(stroke / 2f, stroke / 2f)
                    val bounds = Size(size.width - stroke, size.height - stroke)
                    drawArc(colors.surfaceVariant, -90f, 360f, false, start, bounds,
                        style = Stroke(stroke, cap = StrokeCap.Round))
                    if (animated > 0) {
                        drawArc(colors.secondary, -90f, animated * 360f,
                            false, start, bounds,
                            style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(((fraction * 100).toInt()).toString() + "%",
                        fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        color = colors.onSurface)
                    Text("assigned", style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(status.mounted.toString() + " mounted",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold, color = colors.secondary)
                Text(status.available.toString() + " available",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant)
                Text(status.total.toString() + " total looms",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
            }
        }
        Text("Beam assignments only; not live machine status",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant)
    }
}

@Composable
fun BusinessQualityChart(
    qualityMeters: List<Pair<String, Double>>,
    modifier: Modifier = Modifier
) {
    val rows = remember(qualityMeters) {
        qualityMeters.filter { it.second > 0.0 }.sortedByDescending { it.second }.take(6)
    }
    val max = (rows.firstOrNull()?.second ?: 1.0).coerceAtLeast(1.0)
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val active = selected?.takeIf { s -> rows.any { it.first == s } }
    val colors = LoomFlowTheme.colors
    BusinessCard(modifier) {
        Text("Output by fabric quality",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold)
        if (rows.isEmpty()) {
            Text("Record production to see fabric-quality charts.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
        } else {
            val accents = listOf(
                colors.primary, colors.secondary, colors.tertiary,
                if (colors.isDark) colors.heroAccent else colors.heroEnd
            )
            rows.forEachIndexed { i, item ->
                val accent = accents[i % accents.size]
                val highlighted = active == item.first || (active == null && i == 0)
                val share by animateFloatAsState(
                    (item.second / max).toFloat().coerceIn(0f, 1f),
                    animationSpec = tween(320), label = "quality-" + i)
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .clickable(role = Role.Button) { selected = item.first }
                        .padding(vertical = 3.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.first, style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1, modifier = Modifier.weight(1f))
                        Text(String.format(Locale.US, "%.0f m", item.second),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (highlighted) accent
                                else colors.onSurfaceVariant)
                    }
                    Box(Modifier.fillMaxWidth().height(9.dp)
                        .background(colors.surfaceVariant, RoundedCornerShape(5.dp))) {
                        Box(Modifier.fillMaxWidth(share.coerceAtLeast(0.02f))
                            .fillMaxHeight().background(
                                if (highlighted) accent
                                else accent.copy(alpha = 0.64f),
                                RoundedCornerShape(5.dp)))
                    }
                }
            }
            Text("Tap a quality to highlight its production",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
        }
    }
}
