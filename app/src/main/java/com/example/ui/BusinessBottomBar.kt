package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LoomFlowTheme

/** Shared destination model for phone navigation and tablet rail. */
internal data class BusinessDestination(val route: String, val label: String, val icon: ImageVector)
internal val businessPrimaryTabs = listOf(
    BusinessDestination("home", "Home", Icons.Default.Home),
    BusinessDestination("beams", "Beams", Icons.Default.Layers),
    BusinessDestination("looms", "Looms", Icons.Default.Factory),
    BusinessDestination("production", "TAKAs", Icons.AutoMirrored.Filled.ReceiptLong),
    BusinessDestination("more", "More", Icons.Default.MoreHoriz)
)
internal val businessRailTabs = businessPrimaryTabs.take(4) + listOf(
    BusinessDestination("activity", "Activity", Icons.Default.History),
    BusinessDestination("reports", "Reports", Icons.Default.BarChart),
    BusinessDestination("factory_setup", "Setup", Icons.Default.Settings)
)

/**
 * Compact inset-aware bottom dock. The parent Scaffold owns content spacing:
 * never add a second navigation spacer inside the individual pages.
 */
@Composable
fun BusinessBottomBar(activeRoot: String, onNavigate: (String) -> Unit) {
    val colors = LoomFlowTheme.colors
    val animationsEnabled = rememberBusinessAnimationsEnabled()
    val fontScale = LocalDensity.current.fontScale
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val systemHapticsEnabled = androidx.compose.runtime.remember(context) {
        android.provider.Settings.System.getInt(
            context.contentResolver,
            android.provider.Settings.System.HAPTIC_FEEDBACK_ENABLED, 1
        ) != 0
    }
    Box(
        modifier = Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 6.dp)
            .testTag("business_bottom_nav")
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(21.dp),
            color = colors.surface,
            contentColor = colors.onSurface,
            border = BorderStroke(1.dp, colors.outlineVariant),
            shadowElevation = 5.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                businessPrimaryTabs.forEach { tab ->
                    val isSelected = activeRoot == tab.route
                    val background by animateColorAsState(
                        targetValue = if (isSelected) colors.primary else colors.surface,
                        animationSpec = tween(durationMillis = if (animationsEnabled) 180 else 0),
                        label = "dock_background_${tab.route}"
                    )
                    val foreground by animateColorAsState(
                        targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                        animationSpec = tween(durationMillis = if (animationsEnabled) 180 else 0),
                        label = "dock_icon_${tab.route}"
                    )
                    Column(
                        modifier = Modifier.weight(1f)
                            .heightIn(min = if (fontScale >= 1.3f) 68.dp else 56.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                if (isSelected) Brush.horizontalGradient(
                                    listOf(colors.primary, colors.tertiary)
                                ) else Brush.linearGradient(listOf(background, background))
                            )
                            .clickable(role = Role.Tab) {
                                if (!isSelected) {
                                    if (systemHapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onNavigate(tab.route)
                                }
                            }
                            .semantics { selected = isSelected }
                            .testTag(
                                if (isSelected) "nav_item_selected_${tab.route}"
                                else "nav_item_${tab.route}"
                            )
                            .padding(horizontal = 2.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                    ) {
                        Box(
                            modifier = Modifier.height(2.dp).fillMaxWidth(0.38f)
                                .background(
                                    if (isSelected) colors.heroAccent else Color.Transparent,
                                    RoundedCornerShape(2.dp)
                                )
                        )
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = foreground,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = tab.label,
                            color = foreground,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
