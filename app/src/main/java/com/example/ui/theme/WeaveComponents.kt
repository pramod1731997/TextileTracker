package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Beam
import com.example.data.Powerloom

/** WEAVE OS 2.0: common theme-aware surface and layout atoms. */
@Composable
fun WeaveSurface(
    modifier: Modifier = Modifier,
    background: Color = LoomFlowTheme.colors.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = background,
        border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun WeavePageHeading(eyebrow: String, title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = eyebrow.uppercase(),
            fontFamily = MonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.15.sp,
            color = LoomFlowTheme.colors.primary
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = LoomFlowTheme.colors.onBackground,
            fontWeight = FontWeight.Bold
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LoomFlowTheme.colors.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeaveMetric(
    title: String,
    value: String,
    detail: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: Color = LoomFlowTheme.colors.primary
) {
    WeaveSurface(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(
                title.uppercase(),
                fontFamily = MonoFontFamily,
                fontSize = 10.sp,
                color = LoomFlowTheme.colors.onSurfaceVariant,
                maxLines = 2,
                lineHeight = 14.sp
            )
        }
        Text(
            value,
            color = LoomFlowTheme.colors.onSurface,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            detail,
            style = MaterialTheme.typography.labelSmall,
            color = LoomFlowTheme.colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

enum class WeaveLoomState {
    EMPTY,
    MOUNTED,
    LAST_CUTS,
    CHECK_DATA
}

fun classifyWeaveLoom(loom: Powerloom, beam: Beam?, remaining: Int?): WeaveLoomState {
    if (loom.activeBeamId == null) return WeaveLoomState.EMPTY
    if (beam == null) return WeaveLoomState.CHECK_DATA
    if (remaining != null && remaining <= 2) return WeaveLoomState.LAST_CUTS
    return WeaveLoomState.MOUNTED
}

/** Tap targets are >=56 dp and never communicate status by colour alone. */
@Composable
fun WeaveLoomTile(
    loom: Powerloom,
    beam: Beam?,
    remainingCuts: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = classifyWeaveLoom(loom, beam, remainingCuts)
    val colors = LoomFlowTheme.colors
    val tint = when (state) {
        WeaveLoomState.EMPTY -> colors.onSurfaceVariant
        WeaveLoomState.MOUNTED -> colors.success
        WeaveLoomState.LAST_CUTS -> colors.info
        WeaveLoomState.CHECK_DATA -> colors.error
    }
    val background = if (selected) colors.primaryContainer else when (state) {
        WeaveLoomState.EMPTY -> colors.surfaceVariant
        WeaveLoomState.MOUNTED -> colors.success.copy(alpha = 0.12f)
        WeaveLoomState.LAST_CUTS -> colors.info.copy(alpha = 0.13f)
        WeaveLoomState.CHECK_DATA -> colors.errorContainer
    }
    val label = when (state) {
        WeaveLoomState.EMPTY -> "Empty"
        WeaveLoomState.MOUNTED -> "Mounted"
        WeaveLoomState.LAST_CUTS -> "Last cuts"
        WeaveLoomState.CHECK_DATA -> "Check data"
    }
    Column(
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Loom " + loom.loomNumber + ", " + label }
            .padding(horizontal = 3.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            loom.loomNumber,
            fontWeight = FontWeight.Bold,
            fontFamily = DisplayFontFamily,
            fontSize = 14.sp,
            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            when (state) {
                WeaveLoomState.EMPTY -> Icons.Default.HorizontalRule
                WeaveLoomState.MOUNTED -> Icons.Default.Layers
                WeaveLoomState.LAST_CUTS -> Icons.Default.CheckCircle
                WeaveLoomState.CHECK_DATA -> Icons.Default.Circle
            },
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            when (state) {
                WeaveLoomState.EMPTY -> "Empty"
                WeaveLoomState.MOUNTED -> "Active"
                WeaveLoomState.LAST_CUTS -> "Ending"
                WeaveLoomState.CHECK_DATA -> "Check"
            },
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
fun WeaveLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 11.sp, color = LoomFlowTheme.colors.onSurfaceVariant)
    }
}
