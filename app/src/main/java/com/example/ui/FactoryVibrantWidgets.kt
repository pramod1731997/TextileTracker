package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LoomFlowTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A compact production dashboard with a textile-inspired warp/weft motif.
 * Every figure comes from existing persisted TAKAs; there are no mock KPIs.
 */
@Composable
internal fun HomeProductionHero(
    produced: Int,
    meters: Double,
    kilograms: Double,
    today: Long,
    onRecord: () -> Unit
) {
    val colors = LoomFlowTheme.colors
    val dayLabel = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(today))
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = 156.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(Brush.linearGradient(listOf(colors.heroStart, colors.heroEnd)))
            .testTag("home_vibrant_hero")
    ) {
        Canvas(Modifier.matchParentSize()) {
            val stepX = size.width / 12f
            val stepY = size.height / 7f
            for (index in 0..12) {
                val x = stepX * index
                drawLine(
                    Color.White.copy(alpha = if (index % 3 == 0) 0.19f else 0.09f),
                    Offset(x, 0f), Offset(x + stepX * 2.2f, size.height),
                    strokeWidth = if (index % 3 == 0) 1.6.dp.toPx() else 0.9.dp.toPx()
                )
            }
            for (row in 1..7) {
                val y = stepY * row
                drawLine(
                    colors.heroAccent.copy(alpha = 0.11f),
                    Offset(0f, y), Offset(size.width, y),
                    strokeWidth = 0.8.dp.toPx()
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "TODAY'S PRODUCTION",
                    fontSize = 10.sp, letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.heroAccent,
                    modifier = Modifier.weight(1f)
                )
                Text(dayLabel, fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.85f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        produced.toString(),
                        fontSize = 37.sp, lineHeight = 41.sp,
                        fontWeight = FontWeight.Bold, color = Color.White
                    )
                    Text("TAKAs recorded", fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f))
                }
                Column(horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        String.format(Locale.US, "%,.0f m", meters),
                        fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        color = Color.White, maxLines = 1
                    )
                    Text(
                        String.format(Locale.US, "%.1f kg woven", kilograms),
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Saved production · offline",
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.weight(1f))
                Surface(
                    onClick = onRecord,
                    shape = RoundedCornerShape(11.dp),
                    color = Color.White,
                    contentColor = colors.heroStart,
                    modifier = Modifier.testTag("home_hero_record")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("Record", fontSize = 12.sp,
                            fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.ArrowForward,
                            contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun FactoryQuickActions(
    onRecord: () -> Unit,
    onBeams: () -> Unit,
    onLooms: () -> Unit
) {
    val colors = LoomFlowTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().testTag("home_color_actions"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FactoryActionTile("TAKAs", "Record cut",
            Icons.AutoMirrored.Filled.ReceiptLong, colors.primary,
            onRecord, modifier = Modifier.weight(1f))
        FactoryActionTile("Beams", "Manage",
            Icons.Default.Layers, colors.tertiary,
            onBeams, modifier = Modifier.weight(1f))
        FactoryActionTile("Looms", "Explore",
            Icons.Default.Factory, colors.secondary,
            onLooms, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun FactoryActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val colors = LoomFlowTheme.colors
    val tile = lerp(colors.surface, accent, if (colors.isDark) 0.22f else 0.13f)
    Column(
        modifier = modifier.heightIn(min = 97.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(tile)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("home_action_" + title.lowercase(Locale.ROOT))
            .padding(11.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = accent,
            contentColor = if (colors.isDark) colors.background else Color.White
        ) {
            Box(Modifier.size(33.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, fontSize = 11.sp,
            color = colors.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A distinct, colorful workspace switcher replaces repetitive menu rows. */
@Composable
internal fun BusinessWorkspaceTiles(
    onReports: () -> Unit,
    onActivity: () -> Unit,
    onSetup: () -> Unit,
    onBackup: () -> Unit
) {
    val colors = LoomFlowTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().testTag("more_workspace_tiles"),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            FactoryActionTile(
                "Reports", "Trends & exports", Icons.Default.BarChart,
                colors.primary, onReports, Modifier.weight(1f)
            )
            FactoryActionTile(
                "Activity", "History & audit", Icons.Default.History,
                colors.tertiary, onActivity, Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            FactoryActionTile(
                "Factory", "Setup & masters", Icons.Default.Factory,
                colors.secondary, onSetup, Modifier.weight(1f)
            )
            FactoryActionTile(
                "Backup", "Save & restore", Icons.Default.Backup,
                if (colors.isDark) colors.heroAccent else colors.heroEnd,
                onBackup, Modifier.weight(1f)
            )
        }
    }
}
