package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LoomFlowTheme
import com.example.ui.theme.MonoFontFamily

/**
 * MILL ATLAS: a distinct utilitarian interface, not a recolored LoomFlow card UI.
 * Flat ruled surfaces, numbered sections, huge data types and rectangular controls.
 */
@Composable
fun AtlasPage(
    index: String,
    eyebrow: String,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    Scaffold(containerColor = LoomFlowTheme.colors.background) { padding ->
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(padding).testTag("atlas_page_$index"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 18.dp,
                bottom = LocalBottomBarClearance.current + 22.dp
            )
        ) {
            item(key = "atlas-heading") {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.background(LoomFlowTheme.colors.onBackground)
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text("ATLAS / $index", color = LoomFlowTheme.colors.background,
                                fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(eyebrow.uppercase(), fontFamily = MonoFontFamily,
                            fontSize = 10.sp, fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.onSurfaceVariant)
                    }
                    Text(title, fontFamily = DisplayFontFamily, fontSize = 34.sp,
                        lineHeight = 38.sp, fontWeight = FontWeight.Bold,
                        color = LoomFlowTheme.colors.onBackground, maxLines = 2)
                    Text(description, style = MaterialTheme.typography.bodyMedium,
                        color = LoomFlowTheme.colors.onSurfaceVariant)
                    if (actionLabel != null && onAction != null) {
                        Button(
                            onClick = onAction,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(actionLabel, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowOutward, contentDescription = null,
                                modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(color = LoomFlowTheme.colors.outline)
                }
            }
            content()
        }
    }
}

@Composable
fun AtlasPanel(
    modifier: Modifier = Modifier,
    label: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        color = LoomFlowTheme.colors.surface,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, LoomFlowTheme.colors.outline),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            if (!label.isNullOrBlank()) {
                Text(label.uppercase(), fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 10.sp,
                    letterSpacing = 0.7.sp, color = LoomFlowTheme.colors.primary)
                HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)
            }
            content()
        }
    }
}

@Composable
fun AtlasKpi(
    label: String,
    value: String,
    note: String,
    modifier: Modifier = Modifier,
    signal: Boolean = false
) {
    Column(
        modifier = modifier.background(
            if (signal) LoomFlowTheme.colors.primaryContainer else LoomFlowTheme.colors.surface
        ).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label.uppercase(), fontFamily = MonoFontFamily, fontSize = 9.sp,
            color = LoomFlowTheme.colors.onSurfaceVariant,
            maxLines = 2, lineHeight = 12.sp)
        Text(value, fontFamily = DisplayFontFamily, fontSize = 28.sp,
            fontWeight = FontWeight.Bold, lineHeight = 30.sp,
            color = LoomFlowTheme.colors.onSurface, maxLines = 1)
        Text(note, fontSize = 11.sp, color = LoomFlowTheme.colors.onSurfaceVariant,
            maxLines = 2, lineHeight = 14.sp)
    }
}

@Composable
fun AtlasSectionTitle(number: String, title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("$number / ", fontSize = 12.sp, fontFamily = MonoFontFamily,
            color = LoomFlowTheme.colors.secondary, fontWeight = FontWeight.Bold)
        Text(title.uppercase(), modifier = Modifier.weight(1f),
            fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold,
            color = LoomFlowTheme.colors.onBackground, fontSize = 16.sp)
        if (action != null && onAction != null) {
            OutlinedButton(onClick = onAction, shape = RoundedCornerShape(4.dp)) {
                Text(action, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun AtlasDataRow(
    index: String,
    title: String,
    subtitle: String,
    status: String? = null,
    accent: Color = LoomFlowTheme.colors.primary,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickable = if (onClick != null)
        modifier.clickable(role = Role.Button, onClick = onClick) else modifier
    Row(
        modifier = clickable.fillMaxWidth().padding(vertical = 10.dp, horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(index, fontFamily = MonoFontFamily, fontSize = 11.sp,
            color = LoomFlowTheme.colors.onSurfaceVariant)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = LoomFlowTheme.colors.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = LoomFlowTheme.colors.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (status != null) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.size(6.dp).background(accent))
                Text(status.uppercase(), color = accent, fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 9.sp, maxLines = 1)
            }
        } else if (onClick != null) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                tint = LoomFlowTheme.colors.primary, modifier = Modifier.size(18.dp))
        }
    }
    HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)
}

@Composable
fun AtlasStatusKey(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(7.dp).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = LoomFlowTheme.colors.onSurfaceVariant)
    }
}
