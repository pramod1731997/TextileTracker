package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Machine
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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

    BusinessPage(
        title = "Factory Setup",
        subtitle = "Configure masters, users and data protection"
    ) {
        item(key = "setup-overview") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BusinessStat("Warping", machines.size.toString(), "Machines",
                    modifier = Modifier.weight(1f))
                BusinessStat("Powerlooms", looms.size.toString(), "Stations",
                    modifier = Modifier.weight(1f))
            }
        }
        item(key = "factory-masters-heading") { BusinessSection("Factory & machines") }
        item(key = "factory-masters") {
            BusinessCard {
                BusinessRow("Warping machines",
                    machines.size.toString() + " machines, ranges and operators",
                    leadingIcon = Icons.Default.PrecisionManufacturing,
                    onClick = { openSection("MACHINES") })
                BusinessRow("Powerloom units",
                    looms.map { it.unitId }.distinct().size.toString() + " units / " +
                        looms.size + " looms",
                    leadingIcon = Icons.Default.Factory,
                    onClick = { openSection("LOOMS") })
                BusinessRow("Galas & transport",
                    locations.size.toString() + " locations · " + galaRates.size + " transport rates",
                    leadingIcon = Icons.Default.LocalShipping,
                    onClick = { openSection("HAMAL_RATES") })
            }
        }
        item(key = "production-masters-heading") { BusinessSection("Production configuration") }
        item(key = "production-masters") {
            BusinessCard {
                BusinessRow("Beam types & qualities",
                    types.size.toString() + " saved fabric configurations",
                    leadingIcon = Icons.Default.Layers,
                    onClick = { openSection("BEAM_TYPES") })
                BusinessRow("TAKA numbering prefixes",
                    prefixes.size.toString() + " unit / fabric combinations",
                    leadingIcon = Icons.Default.Tag,
                    onClick = openPrefixes)
                BusinessRow("Bulk factory data entry",
                    "Add machines and loom records in groups",
                    leadingIcon = Icons.Default.FileUpload,
                    onClick = { openSection("BULK_IMPORT") })
            }
        }
        item(key = "people-heading") { BusinessSection("Workers & charges") }
        item(key = "people") {
            BusinessCard {
                BusinessRow("Hamal workers & rates",
                    hamals.size.toString() + " workers · " + galaRates.size + " saved rates",
                    leadingIcon = Icons.Default.People,
                    onClick = { openSection("HAMAL_RATES") })
                BusinessRow("Warping operators",
                    "Manage operators under their warping machines",
                    leadingIcon = Icons.Default.PrecisionManufacturing,
                    onClick = { openSection("MACHINES") })
            }
        }
        item(key = "safety-heading") { BusinessSection("Data & support") }
        item(key = "data") {
            BusinessCard {
                BusinessRow("Backup & restore",
                    "Export or import an offline JSON backup",
                    leadingIcon = Icons.Default.Backup,
                    onClick = { openSection("BACKUP") })
                BusinessRow("Factory user guide",
                    "Setup instructions and app help",
                    leadingIcon = Icons.Default.MenuBook,
                    onClick = { openSection("TUTORIAL") })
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
                    leadingIcon = Icons.Default.Summarize, onClick = onReports)
                BusinessRow("Activity & audit", "Beam movements and corrections",
                    leadingIcon = Icons.Default.History, onClick = onActivity)
            }
        }
        item(key = "more-settings") {
            BusinessSection("Manage your factory")
            BusinessCard {
                BusinessRow("Factory Setup", "Machines, looms, qualities, galas and workers",
                    leadingIcon = Icons.Default.Factory, onClick = onSetup)
                BusinessRow("Backup & restore", "Open the Data & support section",
                    leadingIcon = Icons.Default.Backup, onClick = onSetup)
            }
        }
    }
}
