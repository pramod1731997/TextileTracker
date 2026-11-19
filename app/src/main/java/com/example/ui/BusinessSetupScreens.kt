package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.LoomFlowTheme

/**
 * Tally-style master-data gateway: focused sections, not seven horizontal chips
 * followed by one long configuration form.
 */
@Composable
fun BusinessFactorySetupPage(
    viewModel: TextileViewModel,
    openSection: (String) -> Unit,
    openPrefixes: () -> Unit
) {
    val machines by viewModel.allMachines.collectAsStateWithLifecycle()
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val types by viewModel.allBeamTypes.collectAsStateWithLifecycle()
    val locations by viewModel.allWarehouseLocations.collectAsStateWithLifecycle()
    val hamals by viewModel.allHamalWorkers.collectAsStateWithLifecycle()
    val galaRates by viewModel.allGalaRates.collectAsStateWithLifecycle()
    val prefixes by viewModel.allPrefixes.collectAsStateWithLifecycle()
    // These three saved masters are required before ordinary production workflows.
    val configured = listOf(
        machines.isNotEmpty(), looms.isNotEmpty(), types.isNotEmpty()
    ).count { it }
    val nextStep = when {
        machines.isEmpty() -> Triple("Warping machines", "MACHINES", "Add machine ranges and operators")
        looms.isEmpty() -> Triple("Powerloom units", "LOOMS", "Create your loom numbers and units")
        types.isEmpty() -> Triple("Beam types", "BEAM_TYPES", "Configure fabric qualities and cuts")
        else -> Triple("Backup & restore", "BACKUP", "Export a secure offline factory backup")
    }

    BusinessPage(
        title = "Factory Setup",
        subtitle = "Configure masters, users and data protection"
    ) {
        item(key = "setup-overview") {
            BusinessCard(modifier = Modifier.fillMaxWidth().testTag("factory_setup_readiness")) {
                Row(modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Factory readiness", fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium)
                    Text("$configured / 3 essentials", color = LoomFlowTheme.colors.primary,
                        style = MaterialTheme.typography.labelMedium)
                }
                LinearProgressIndicator(
                    progress = { configured / 3f },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = LoomFlowTheme.colors.primary,
                    trackColor = LoomFlowTheme.colors.primaryContainer
                )
                Row(modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "${machines.size} machines  ·  ${looms.size} looms  ·  ${types.size} qualities",
                        color = LoomFlowTheme.colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (configured == 3) "Essentials configured" else "Next: " + nextStep.first,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(nextStep.third, color = LoomFlowTheme.colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(
                        modifier = Modifier.testTag("factory_setup_next"),
                        onClick = { openSection(nextStep.second) }
                    ) {
                        Text(if (configured == 3) "Backup" else "Set up")
                    }
                }
            }
        }
        item(key = "factory-masters-heading") { BusinessSection("Factory & machines") }
        item(key = "factory-masters") {
            BusinessCard {
                BusinessRow("Warping machines",
                    machines.size.toString() + " machines, ranges and operators",
                    leadingIcon = Icons.Default.PrecisionManufacturing,
                    onClick = { openSection("MACHINES") },
                    accent = LoomFlowTheme.colors.tertiary)
                BusinessRow("Powerloom units",
                    looms.map { it.unitId }.distinct().size.toString() + " units / " +
                        looms.size + " looms",
                    leadingIcon = Icons.Default.Factory,
                    onClick = { openSection("LOOMS") },
                    accent = LoomFlowTheme.colors.secondary)
            }
        }
        item(key = "production-masters-heading") { BusinessSection("Production configuration") }
        item(key = "production-masters") {
            BusinessCard {
                BusinessRow("Beam types & qualities",
                    types.size.toString() + " saved fabric configurations",
                    leadingIcon = Icons.Default.Layers,
                    onClick = { openSection("BEAM_TYPES") },
                    accent = LoomFlowTheme.colors.primary)
                BusinessRow("TAKA numbering prefixes",
                    prefixes.size.toString() + " unit / fabric combinations",
                    leadingIcon = Icons.Default.Tag,
                    onClick = openPrefixes,
                    accent = LoomFlowTheme.colors.tertiary)
                BusinessRow("Bulk factory data entry",
                    "Add machines and loom records in groups",
                    leadingIcon = Icons.Default.FileUpload,
                    onClick = { openSection("BULK_IMPORT") },
                    accent = LoomFlowTheme.colors.secondary)
            }
        }
        item(key = "people-heading") { BusinessSection("Workers & charges") }
        item(key = "people") {
            BusinessCard {
                BusinessRow("Galas, hamals & rates",
                    locations.size.toString() + " galas · " + hamals.size + " workers · " +
                        galaRates.size + " rates",
                    leadingIcon = Icons.Default.People,
                    onClick = { openSection("HAMAL_RATES") },
                    accent = LoomFlowTheme.colors.tertiary)
                BusinessRow("Warping operators",
                    "Manage operators under their warping machines",
                    leadingIcon = Icons.Default.PrecisionManufacturing,
                    onClick = { openSection("MACHINES") },
                    accent = LoomFlowTheme.colors.tertiary)
            }
        }
        item(key = "safety-heading") { BusinessSection("Data & support") }
        item(key = "data") {
            BusinessCard {
                BusinessRow("Backup & restore",
                    "Export or import an offline JSON backup",
                    leadingIcon = Icons.Default.Backup,
                    onClick = { openSection("BACKUP") },
                    accent = LoomFlowTheme.colors.secondary)
                BusinessRow("Factory user guide",
                    "Setup instructions and app help",
                    leadingIcon = Icons.Default.MenuBook,
                    onClick = { openSection("TUTORIAL") },
                    accent = LoomFlowTheme.colors.primary)
            }
        }
        item(key = "offline-note") {
            Text(
                "Data stays on this device in Room. AWS synchronization is not enabled.",
                style = MaterialTheme.typography.bodySmall,
                color = LoomFlowTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }
    }
}

@Composable
fun BusinessMorePage(
    onReports: () -> Unit,
    onActivity: () -> Unit,
    onSetup: () -> Unit
) {
    BusinessPage("More", "Reports, factory settings and history") {
        item(key = "more-reports") {
            BusinessSection("Business insights")
            BusinessCard {
                BusinessRow("Reports & payroll", "Production, salary and exports",
                    leadingIcon = Icons.Default.Summarize, onClick = onReports,
                    accent = LoomFlowTheme.colors.primary)
                BusinessRow("Activity & audit", "Beam movements and corrections",
                    leadingIcon = Icons.Default.History, onClick = onActivity,
                    accent = LoomFlowTheme.colors.tertiary)
            }
        }
        item(key = "more-settings") {
            BusinessSection("Manage your factory")
            BusinessCard {
                BusinessRow("Factory Setup", "Machines, looms, qualities, galas and workers",
                    leadingIcon = Icons.Default.Factory, onClick = onSetup,
                    accent = LoomFlowTheme.colors.secondary)
                BusinessRow("Backup & restore", "Open the Data & support section",
                    leadingIcon = Icons.Default.Backup, onClick = onSetup,
                    accent = LoomFlowTheme.colors.tertiary)
            }
        }
    }
}
