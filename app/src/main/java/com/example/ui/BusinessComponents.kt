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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LoomFlowTheme

/** Screen context without oversized title cards or extra status bar padding. */
internal fun businessPageContext(title: String): String = when (title) {
    "Home" -> "FACTORY OVERVIEW"
    "Beams" -> "WARPING & MOVEMENTS"
    "Powerlooms" -> "WEAVING FLOOR"
    "TAKA Register" -> "FABRIC PRODUCTION"
    "Record TAKA" -> "QUICK ENTRY"
    "TAKA Prefixes" -> "NUMBERING"
    "Activity" -> "FACTORY HISTORY"
    "Reports" -> "BUSINESS INSIGHTS"
    "Factory Setup" -> "MASTER DATA"
    "More" -> "WORKSPACES"
    else -> "TEXTILE TRACKER"
}

@Composable
fun BusinessPageHeader(
    title: String,
    subtitle: String,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = LoomFlowTheme.colors
    val largeText = LocalDensity.current.fontScale >= 1.3f
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            .testTag("business_page_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.width(3.dp).height(40.dp)
                .background(colors.primary, RoundedCornerShape(3.dp))
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                businessPageContext(title),
                color = colors.secondary,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                maxLines = 1
            )
            Text(
                title,
                color = colors.onBackground,
                fontSize = 22.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = if (largeText) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = if (largeText) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (action != null && onAction != null) {
            FilledTonalButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = if (largeText) 48.dp else 40.dp)
                    .testTag("business_header_action"),
                shape = RoundedCornerShape(11.dp),
                contentPadding = PaddingValues(horizontal = 11.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.primaryContainer,
                    contentColor = colors.primary
                )
            ) {
                Text(action, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** One predictable layout rhythm for the entire mobile business application. */
@Composable
fun BusinessPage(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    // The parent navigation Scaffold already applies status-bar and bottom-nav insets.
    // A second nested Scaffold doubled the blank space above every page.
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("business_page_" + title),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp
        ),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item(key = "header") {
            BusinessPageHeader(title, subtitle, action, onAction)
        }
        content()
    }
}

@Composable
fun BusinessCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = LoomFlowTheme.colors.surface,
        border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun BusinessStat(
    label: String,
    value: String,
    footnote: String,
    modifier: Modifier = Modifier,
    tint: Color = LoomFlowTheme.colors.primary
) {
    BusinessCard(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium,
            color = LoomFlowTheme.colors.onSurfaceVariant, maxLines = 2)
        Text(value, fontSize = 23.sp, lineHeight = 28.sp,
            fontWeight = FontWeight.Bold, color = tint, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
        Text(footnote, style = MaterialTheme.typography.bodySmall,
            color = LoomFlowTheme.colors.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
fun BusinessSection(title: String, info: String? = null) {
    val colors = LoomFlowTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(3.dp).height(16.dp)
                .background(colors.secondary, RoundedCornerShape(3.dp))
        )
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (info != null) {
            Text(
                info,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BusinessRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    status: String? = null,
    statusColor: Color = LoomFlowTheme.colors.onSurfaceVariant,
    onClick: (() -> Unit)? = null
) {
    val row = if (onClick == null) modifier else modifier.clickable(
        role = Role.Button, onClick = onClick
    )
    Row(
        modifier = row.fillMaxWidth().heightIn(min = 64.dp)
            .padding(horizontal = 2.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leadingIcon != null) {
            Surface(shape = RoundedCornerShape(9.dp),
                color = LoomFlowTheme.colors.primaryContainer) {
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(leadingIcon, contentDescription = null,
                        tint = LoomFlowTheme.colors.primary,
                        modifier = Modifier.size(19.dp))
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge,
                color = LoomFlowTheme.colors.onSurface, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = LoomFlowTheme.colors.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (status != null) {
            Text(status, style = MaterialTheme.typography.labelMedium, color = statusColor,
                maxLines = 1)
        }
        if (onClick != null) {
            Icon(Icons.Default.ChevronRight, contentDescription = null,
                tint = LoomFlowTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp))
        }
    }
    HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)
}

@Composable
fun BusinessFilters(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)) {
        items(options, key = { it }) { item ->
            FilterChip(selected = selected == item, onClick = { onSelect(item) },
                shape = RoundedCornerShape(10.dp),
                label = { Text(item, style = MaterialTheme.typography.labelMedium) })
        }
    }
}

@Composable
fun BusinessSearch(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
        textStyle = TextStyle(fontSize = 15.sp),
        placeholder = { Text(placeholder, fontSize = 14.sp) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null,
            modifier = Modifier.size(20.dp)) },
        trailingIcon = {
            if (value.isNotBlank()) {
                TextButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear search",
                        modifier = Modifier.size(18.dp))
                }
            }
        },
        shape = RoundedCornerShape(10.dp),
        singleLine = true
    )
}

@Composable
fun BusinessInput(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    decimal: Boolean = false,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    isError: Boolean = false,
    hint: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        label = { Text(label, fontSize = 13.sp) },
        textStyle = TextStyle(fontSize = 16.sp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Text,
            imeAction = imeAction
        ),
        keyboardActions = keyboardActions,
        supportingText = hint?.let { text -> { Text(text, fontSize = 11.sp) } },
        isError = isError,
        shape = RoundedCornerShape(10.dp),
        singleLine = true,
        enabled = enabled
    )
}

@Composable
fun BusinessEmpty(title: String, message: String, action: String? = null, onAction: (() -> Unit)? = null) {
    BusinessCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium,
            color = LoomFlowTheme.colors.onSurface)
        Text(message, style = MaterialTheme.typography.bodyMedium,
            color = LoomFlowTheme.colors.onSurfaceVariant)
        if (action != null && onAction != null) {
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}
