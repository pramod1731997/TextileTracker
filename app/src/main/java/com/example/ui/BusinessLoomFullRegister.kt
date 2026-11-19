package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
 * Expanded, register-style overview. Every loom is present in one continuous vertically
 * scrollable grid; no Show limit and no horizontal paging. Only visible rows are composed.
 */
@Composable
internal fun BusinessLoomFullRegister(
    looms: List<Powerloom>,
    beamsById: Map<String, Beam>,
    remainingCuts: Map<String, Int>,
    columns: Int,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LoomFlowTheme.colors
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns.coerceIn(2, 10)),
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceVariant.copy(alpha = 0.38f))
            .testTag("loom_map_full_register"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp)
    ) {
        items(looms, key = { it.id }) { loom ->
            val beam = loom.activeBeamId?.let { beamsById[it] }
            val remaining = beam?.let { remainingCuts[it.id] }
            val selected = loom.id == selectedId
            val base = when {
                loom.activeBeamId == null -> colors.surface
                remaining == 0 -> colors.primaryContainer
                else -> colors.secondaryContainer
            }
            val surface by animateColorAsState(
                targetValue = if (selected) colors.primary else base,
                animationSpec = tween(170), label = "loom_full_cell"
            )
            val foreground = if (selected) colors.onPrimary else colors.onSurface
            Column(
                modifier = Modifier.fillMaxWidth().height(59.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(surface)
                    .clickable(role = Role.Button) { onSelect(loom.id) }
                    .testTag("loom_full_" + loom.id)
                    .semantics {
                        contentDescription = "Loom " + loom.loomNumber +
                            if (loom.activeBeamId == null) ", available" else ", beam mounted"
                    }
                    .padding(horizontal = 2.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    loom.loomNumber, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, color = foreground,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (columns <= 6) {
                    Text(
                        when {
                            loom.activeBeamId == null -> "Empty"
                            remaining == 0 -> "Done"
                            else -> "Beam"
                        },
                        color = foreground, fontSize = 9.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
