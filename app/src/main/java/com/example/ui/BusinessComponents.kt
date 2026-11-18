package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LoomFlowTheme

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
    Scaffold(containerColor = LoomFlowTheme.colors.background) { padding ->
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(padding).testTag("business_page_" + title),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 16.dp,
                bottom = LocalBottomBarClearance.current + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title,
                                style = MaterialTheme.typography.titleLarge,
                                color = LoomFlowTheme.colors.onBackground,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                                color = LoomFlowTheme.colors.onSurfaceVariant)
                        }
                        if (action != null && onAction != null) {
                            TextButton(onClick = onAction) { Text(action, fontSize = 13.sp) }
                        }
                    }
                }
            }
            content()
        }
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
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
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
    Row(modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium,
            color = LoomFlowTheme.colors.onSurface, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f))
        if (info != null) {
            Text(info, style = MaterialTheme.typography.bodySmall,
                color = LoomFlowTheme.colors.onSurfaceVariant)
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
            Icon(Icons.AutoMirrored.Filled.ChevronRight, contentDescription = null,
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
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        label = { Text(label, fontSize = 13.sp) },
        textStyle = TextStyle(fontSize = 16.sp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Text
        ),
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
