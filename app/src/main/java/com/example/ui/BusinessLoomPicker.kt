package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Powerloom
import com.example.ui.theme.LoomFlowTheme

/**
 * Select from even a 90-loom unit without a long horizontal line of chips.
 * This sheet selects a stored loom; it never changes assignments itself.
 */
internal fun businessSearchMountedLooms(looms: List<Powerloom>, term: String): List<Powerloom> {
    val q = term.trim()
    return if (q.isBlank()) looms else looms.filter {
        it.loomNumber.contains(q, ignoreCase = true) ||
            it.unitId.contains(q, ignoreCase = true)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessLoomPicker(
    looms: List<Powerloom>,
    selectedId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var search by rememberSaveable { mutableStateOf("") }
    val shown = businessSearchMountedLooms(looms, search)
    ModalBottomSheet(onDismissRequest = onDismiss,
        modifier = Modifier.testTag("business_loom_picker"),
        containerColor = LoomFlowTheme.colors.background) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Choose powerloom",
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleLarge)
            Text("${looms.size} mounted looms in this unit",
                style = MaterialTheme.typography.bodySmall,
                color = LoomFlowTheme.colors.onSurfaceVariant)
            BusinessSearch(search, { search = it }, "Find loom number")
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)
                    .testTag("business_loom_picker_list"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (shown.isEmpty()) {
                    item {
                        Text("No matching mounted looms",
                            modifier = Modifier.padding(16.dp),
                            color = LoomFlowTheme.colors.onSurfaceVariant)
                    }
                }
                items(shown, key = { it.id }) { loom ->
                    val selected = loom.id == selectedId
                    Column(modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            onSelect(loom.id)
                            onDismiss()
                        }
                        .testTag("choose_loom_" + loom.id)
                        .padding(vertical = 10.dp, horizontal = 12.dp)
                    ) {
                        Text("Loom " + loom.loomNumber,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) LoomFlowTheme.colors.primary
                                else LoomFlowTheme.colors.onSurface)
                        Text(if (selected) "Selected" else loom.unitId,
                            style = MaterialTheme.typography.labelSmall,
                            color = LoomFlowTheme.colors.onSurfaceVariant)
                    }
                    HorizontalDivider(color = LoomFlowTheme.colors.outlineVariant)
                }
            }
        }
    }
}
