package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Beam
import com.example.data.Taka
import com.example.ui.theme.LoomFlowTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Keep the five-column accounting table on wide screens; never squeeze it on phones. */
internal fun registerUsesWideTable(screenWidthDp: Int): Boolean = screenWidthDp >= 700

internal data class RegisterMetric(
    val name: String,
    val value: String,
    val detail: String,
    val colorIndex: Int
)

/** Compact, horizontally scrollable KPIs without stacking huge cards above the ledger. */
@Composable
internal fun AdvancedRegisterMetrics(
    metrics: List<RegisterMetric>,
    modifier: Modifier = Modifier
) {
    val colors = LoomFlowTheme.colors
    val palette = listOf(colors.primary, colors.secondary, colors.tertiary, colors.success)
    LazyRow(
        modifier = modifier.fillMaxWidth().testTag("advanced_register_metrics"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(metrics, key = { it.name }) { metric ->
            val accent = palette[metric.colorIndex.mod(palette.size)]
            Surface(
                modifier = Modifier.width(144.dp),
                shape = RoundedCornerShape(13.dp),
                color = lerp(colors.surface, accent, if (colors.isDark) 0.22f else 0.10f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.18f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(6.dp)
                                .background(accent, RoundedCornerShape(3.dp))
                        )
                        Text(
                            metric.name, fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Text(
                        metric.value, fontSize = 20.sp, lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold, color = colors.onSurface,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        metric.detail, fontSize = 10.sp, lineHeight = 12.sp,
                        color = colors.onSurfaceVariant, maxLines = 1
                    )
                }
            }
        }
    }
}

/** Mobile-first registered TAKA: reads well without a compressed five-column table. */
@Composable
internal fun AdvancedTakaRegisterRow(
    taka: Taka,
    beam: Beam?,
    serial: String,
    onOpen: () -> Unit
) {
    val colors = LoomFlowTheme.colors
    val statusColor = colors.tertiary
    val recordedDate = taka.updateTime?.let {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(it))
    } ?: "Date not recorded"
    Surface(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .clickable(role = Role.Button, onClick = onOpen)
            .testTag("taka_badge_${taka.id}")
            .semantics { contentDescription = "TAKA $serial. Tap to inspect or edit" },
        color = colors.surface,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.width(4.dp).height(104.dp).background(statusColor))
            Column(
                modifier = Modifier.weight(1f).padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = statusColor, modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        serial, modifier = Modifier.weight(1f),
                        fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = colors.onSurface
                    )
                    Text(
                        "Cut ${taka.cutNumber}", fontSize = 11.sp,
                        color = colors.onSurfaceVariant
                    )
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "Open TAKA",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    "Beam ${beam?.beamNumber ?: "—"}  ·  ${beam?.beamType ?: "Unknown quality"}" +
                        "  ·  Loom ${beam?.loomNumber ?: "—"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        String.format(Locale.US, "%.2f m", taka.meter),
                        color = colors.primary,
                        fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                    Text(
                        String.format(Locale.US, "%.3f kg", taka.weight),
                        color = colors.secondary,
                        fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        recordedDate, fontSize = 10.sp,
                        color = colors.onSurfaceVariant, maxLines = 1
                    )
                }
            }
        }
    }
}
