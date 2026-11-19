package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Powerloom
import com.example.data.WarpingMachine
import com.example.data.BeamTypeConfig
import com.example.data.GalaRateConfig
import com.example.data.HamalWorker
import com.example.data.getOperatorsList
import com.example.data.parseOperatorNames
import com.example.R
import com.example.ui.theme.AtelierTopBar
import com.example.ui.theme.LoomFlowTheme
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: TextileViewModel, initialTab: String = "MACHINES") {
    val context = androidx.compose.ui.platform.LocalContext.current
    val backupScope = rememberCoroutineScope()
    var restoreJsonInput by remember { mutableStateOf("") }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var isRestoreInProgress by remember { mutableStateOf(false) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            backupScope.launch {
                try {
                    // A single committed Room snapshot, never partially populated UI flows.
                    val jsonString = viewModel.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri)
                            ?: error("Unable to open the selected backup destination.")
                        stream.use { output ->
                            output.write(jsonString.toByteArray(Charsets.UTF_8))
                            output.flush()
                        }
                    }
                    android.widget.Toast.makeText(context, "Offline backup saved successfully!", android.widget.Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    android.widget.Toast.makeText(
                        context, "Backup failed: ${e.localizedMessage}", android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val getContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            backupScope.launch {
                try {
                    val jsonString = withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openInputStream(uri)
                            ?: error("Unable to open the selected backup file.")
                        stream.use { input ->
                            val bytes = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            val maxBytes = 64L * 1024L * 1024L
                            var total = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count == -1) break
                                total += count
                                require(total <= maxBytes) { "Backup exceeds the 64 MB safety limit." }
                                bytes.write(buffer, 0, count)
                            }
                            bytes.toString(Charsets.UTF_8.name())
                        }
                    }
                    restoreJsonInput = jsonString
                    showRestoreConfirm = true
                } catch (e: Exception) {
                    android.widget.Toast.makeText(
                        context, "Could not read backup: ${e.localizedMessage}", android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val machines by viewModel.allMachines.collectAsStateWithLifecycle()
    val powerlooms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val warehouseLocations by viewModel.allWarehouseLocations.collectAsStateWithLifecycle()
    val beamTypes by viewModel.allBeamTypes.collectAsStateWithLifecycle()
    val galaRates by viewModel.allGalaRates.collectAsStateWithLifecycle()
    val hamalWorkers by viewModel.allHamalWorkers.collectAsStateWithLifecycle()
    val knownGalaNames by viewModel.knownGalaNames.collectAsStateWithLifecycle()

    var activeTabSetting by remember(initialTab) { mutableStateOf(initialTab) }

    // Warping Machine stateform
    var machineNameInput by remember { mutableStateOf("") }
    var machineRangeStartInput by remember { mutableStateOf("") }
    var machineRangeEndInput by remember { mutableStateOf("") }
    var machineOperatorInput by remember { mutableStateOf("") }
    var newOperatorChipInput by remember { mutableStateOf("") }
    var machineFormError by remember { mutableStateOf<String?>(null) }
    var editingMachine by remember { mutableStateOf<WarpingMachine?>(null) }

    // Powerloom stateform
    var loomFormMode by remember { mutableStateOf("SINGLE") } // SINGLE, BULK
    var loomUnitInput by remember { mutableStateOf("Unit 1") }
    var loomNumberInput by remember { mutableStateOf("") }
    var bulkStartNumberInput by remember { mutableStateOf("1") }
    var bulkEndNumberInput by remember { mutableStateOf("90") }
    var loomFormError by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirmUnit by remember { mutableStateOf<String?>(null) }
    var showPrefixEditUnitId by remember { mutableStateOf<String?>(null) }

    // Warehouse stateform
    var warehouseNameInput by remember { mutableStateOf("") }
    var warehouseFormError by remember { mutableStateOf<String?>(null) }

    // Beam Type stateform
    var btNameInput by remember { mutableStateOf("") }
    var btDescInput by remember { mutableStateOf("") }
    var btEndsInput by remember { mutableStateOf("") }
    var btCutsInput by remember { mutableStateOf("") }
    var btRateInput by remember { mutableStateOf("") }
    var btFormError by remember { mutableStateOf<String?>(null) }

    // Hamal & Gala Rates stateform
    var galaNameInput by remember { mutableStateOf("") }
    var galaRateInput by remember { mutableStateOf("") }
    var galaFormError by remember { mutableStateOf<String?>(null) }
    var newHamalWorkerInput by remember { mutableStateOf("") }
    var hamalFormError by remember { mutableStateOf<String?>(null) }
    
    Scaffold(
        containerColor = Color.Transparent,
        // Host Scaffold already owns system bars and navigation insets.
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            AtelierTopBar(
                eyebrow = "Factory Setup",
                title = "Manage settings"
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 900.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
            Text(
                text = when (activeTabSetting) {
                    "MACHINES" -> "Warping machines"
                    "LOOMS" -> "Powerloom units"
                    "BEAM_TYPES" -> "Beam types & qualities"
                    "HAMAL_RATES" -> "Workers, galas & rates"
                    "BACKUP" -> "Backup & restore"
                    "BULK_IMPORT" -> "Bulk data entry"
                    else -> "Factory help"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(vertical = 4.dp),
                color = LoomFlowTheme.colors.onSurface
            )
            if (activeTabSetting == "MACHINES") {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("settings_machines_scroll"),
                    contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Entry/Creation Form
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LoomFlowTheme.colors.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = null,
                                            tint = LoomFlowTheme.colors.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "Warping machine",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = LoomFlowTheme.colors.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))

                                val nameError = remember(machineNameInput) {
                                    if (machineNameInput.isNotEmpty() && machineNameInput.trim().isEmpty()) {
                                        "Name cannot consist only of spaces"
                                    } else null
                                }

                                val startVal = remember(machineRangeStartInput) { machineRangeStartInput.toIntOrNull() }
                                val startError = remember(machineRangeStartInput, startVal) {
                                    if (machineRangeStartInput.isNotEmpty() && (startVal == null || startVal < 0)) {
                                        "Must be a valid positive integer"
                                    } else null
                                }

                                val endVal = remember(machineRangeEndInput) { machineRangeEndInput.toIntOrNull() }
                                val endError = remember(machineRangeEndInput, endVal, startVal) {
                                    if (machineRangeEndInput.isNotEmpty()) {
                                        if (endVal == null || endVal < 0) {
                                            "Must be a valid positive integer"
                                        } else if (startVal != null && endVal <= startVal) {
                                            "Must be greater than start ($startVal)"
                                        } else null
                                    } else null
                                }

                                val isMachineFormValid = machineNameInput.isNotBlank() && 
                                        nameError == null && 
                                        startVal != null && 
                                        startError == null && 
                                        endVal != null && 
                                        endError == null &&
                                        machineOperatorInput.isNotBlank()

                                OutlinedTextField(
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                    value = machineNameInput,
                                    onValueChange = { machineNameInput = it; machineFormError = null },
                                    label = { Text("Machine Name/No (e.g. Machine 4)") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_machine_name"),
                                    singleLine = true,
                                    isError = nameError != null || (machineFormError != null && machineNameInput.isBlank())
                                )
                                if (nameError != null) {
                                    Text(nameError, color = LoomFlowTheme.colors.error, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                    value = machineOperatorInput,
                                    onValueChange = { machineOperatorInput = it; machineFormError = null },
                                    label = { Text("Operator Name(s) (comma-separated)") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_machine_operator"),
                                    placeholder = { Text("e.g. Ramesh Kumar, Mahesh Verma") },
                                    singleLine = true,
                                    isError = machineFormError != null && machineOperatorInput.isBlank()
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                        value = newOperatorChipInput,
                                        onValueChange = { newOperatorChipInput = it },
                                        label = { Text("Add Co-Operator") },
                                        placeholder = { Text("Enter name to append") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("input_add_co_operator")
                                    )
                                    FilledTonalButton(
                                        onClick = {
                                            val candidate = newOperatorChipInput.trim()
                                            if (candidate.isNotEmpty()) {
                                                val merged = (parseOperatorNames(machineOperatorInput) + candidate)
                                                    .distinctBy { it.lowercase() }
                                                machineOperatorInput = merged.joinToString(", ")
                                                newOperatorChipInput = ""
                                                machineFormError = null
                                            }
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("btn_append_co_operator")
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = "Add Operator", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add")
                                    }
                                }

                                val parsedFormOps = remember(machineOperatorInput) { parseOperatorNames(machineOperatorInput) }
                                if (parsedFormOps.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        parsedFormOps.forEach { op ->
                                            InputChip(
                                                selected = true,
                                                onClick = {
                                                    machineOperatorInput = parsedFormOps
                                                        .filterNot { it.equals(op, ignoreCase = true) }
                                                        .joinToString(", ")
                                                },
                                                label = { Text(op, fontSize = 12.sp) },
                                                trailingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Remove $op",
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        OutlinedTextField(
                                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                            value = machineRangeStartInput,
                                            onValueChange = { machineRangeStartInput = it; machineFormError = null },
                                            label = { Text("Range Start No") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("input_machine_range_start"),
                                            singleLine = true,
                                            isError = startError != null
                                        )
                                        if (startError != null) {
                                            Text(startError, color = LoomFlowTheme.colors.error, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        OutlinedTextField(
                                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                            value = machineRangeEndInput,
                                            onValueChange = { machineRangeEndInput = it; machineFormError = null },
                                            label = { Text("Range End No") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("input_machine_range_end"),
                                            singleLine = true,
                                            isError = endError != null
                                        )
                                        if (endError != null) {
                                            Text(endError, color = LoomFlowTheme.colors.error, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                                        }
                                    }
                                }

                                if (machineFormError != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = machineFormError!!,
                                        color = if (machineFormError!!.contains("success", ignoreCase = true) || machineFormError!!.contains("saved", ignoreCase = true)) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.error,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Button(
                                    onClick = {
                                        val start = machineRangeStartInput.toIntOrNull()
                                        val end = machineRangeEndInput.toIntOrNull()
                                        
                                        if (machineNameInput.isBlank()) {
                                            machineFormError = "Machine code/name cannot be blank"
                                        } else if (start == null || end == null) {
                                            machineFormError = "Warp ranges must be valid integers"
                                        } else if (start >= end) {
                                            machineFormError = "Range start must be smaller than range end"
                                        } else if (machineOperatorInput.isBlank()) {
                                            machineFormError = "Operator Name cannot be blank"
                                        } else {
                                            viewModel.addWarpingMachine(machineNameInput.trim(), start, end, machineOperatorInput.trim())
                                            machineNameInput = ""
                                            machineRangeStartInput = ""
                                            machineRangeEndInput = ""
                                            machineOperatorInput = ""
                                            machineFormError = "Asset successfully saved!"
                                        }
                                    },
                                    enabled = isMachineFormValid,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("submit_add_machine")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Record Warping Machine", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Machines List Header
                    item {
                        Text(
                            "Registered Warping Machines",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    // Machine Items list
                    items(machines, key = { it.id }) { machine ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("machine_config_item_${machine.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val opsList = remember(machine.operatorName) { machine.getOperatorsList() }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = machine.id,
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp
                                        )
                                        if (opsList.size > 1) {
                                            Surface(
                                                color = LoomFlowTheme.colors.secondaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "${opsList.size} operators",
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = LoomFlowTheme.colors.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (opsList.isEmpty()) "Operators: None" else "Operators: ${opsList.joinToString(" • ")}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = LoomFlowTheme.colors.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Beam range: ${machine.rangeStart} to ${machine.rangeEnd}",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 13.sp,
                                        color = LoomFlowTheme.colors.onSurfaceVariant
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { editingMachine = machine },
                                        modifier = Modifier.size(48.dp).testTag("edit_machine_${machine.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit Machine & Operators",
                                            tint = LoomFlowTheme.colors.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteWarpingMachine(machine) },
                                        modifier = Modifier.size(48.dp).testTag("delete_machine_${machine.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete Machine",
                                            tint = LoomFlowTheme.colors.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeTabSetting == "LOOMS") {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("settings_looms_scroll"),
                    contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Entry/Creation Form
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LoomFlowTheme.colors.secondary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PrecisionManufacturing,
                                            contentDescription = null,
                                            tint = LoomFlowTheme.colors.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "Add powerlooms to a unit",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = LoomFlowTheme.colors.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))

                                // Toggle Pills for SINGLE vs BULK registration
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        "SINGLE" to "Add Single Loom",
                                        "BULK" to "Bulk Auto-Gen Range"
                                    ).forEach { (mode, label) ->
                                        val isSelected = loomFormMode == mode
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 42.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSelected) LoomFlowTheme.colors.secondaryContainer
                                                    else Color.Transparent
                                                )
                                                .clickable { loomFormMode = mode; loomFormError = null }
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = if (isSelected) LoomFlowTheme.colors.onSecondaryContainer else LoomFlowTheme.colors.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                val unitError = remember(loomUnitInput) {
                                    if (loomUnitInput.isNotEmpty() && loomUnitInput.trim().isEmpty()) {
                                        "Unit cannot consist only of spaces"
                                    } else if (loomUnitInput.isEmpty()) {
                                        "Unit cannot be empty"
                                    } else null
                                }

                                val singleLoomVal = remember(loomNumberInput) { loomNumberInput.toIntOrNull() }
                                val singleLoomError = remember(loomNumberInput, singleLoomVal) {
                                    if (loomFormMode == "SINGLE" && loomNumberInput.isNotEmpty() && (singleLoomVal == null || singleLoomVal <= 0)) {
                                        "Must be a positive integer"
                                    } else null
                                }

                                val bulkStartVal = remember(bulkStartNumberInput) { bulkStartNumberInput.toIntOrNull() }
                                val bulkStartError = remember(bulkStartNumberInput, bulkStartVal) {
                                    if (loomFormMode == "BULK" && bulkStartNumberInput.isNotEmpty() && (bulkStartVal == null || bulkStartVal <= 0)) {
                                        "Must be a positive integer"
                                    } else null
                                }

                                val bulkEndVal = remember(bulkEndNumberInput) { bulkEndNumberInput.toIntOrNull() }
                                val bulkEndError = remember(bulkEndNumberInput, bulkEndVal, bulkStartVal) {
                                    if (loomFormMode == "BULK" && bulkEndNumberInput.isNotEmpty()) {
                                        if (bulkEndVal == null || bulkEndVal <= 0) {
                                            "Must be a positive integer"
                                        } else if (bulkStartVal != null && bulkEndVal < bulkStartVal) {
                                            "Must be greater than or equal to start ($bulkStartVal)"
                                        } else if (bulkStartVal != null && (bulkEndVal.toLong() - bulkStartVal.toLong() + 1L > 150L)) {
                                            "Cannot generate more than 150 looms at once"
                                        } else null
                                    } else null
                                }

                                val isLoomFormValid = remember(loomFormMode, loomUnitInput, unitError, singleLoomError, bulkStartError, bulkEndError, loomNumberInput, bulkStartNumberInput, bulkEndNumberInput) {
                                    loomUnitInput.isNotBlank() && unitError == null && if (loomFormMode == "SINGLE") {
                                        loomNumberInput.isNotBlank() && singleLoomError == null
                                    } else {
                                        bulkStartNumberInput.isNotBlank() && bulkStartError == null &&
                                                bulkEndNumberInput.isNotBlank() && bulkEndError == null
                                    }
                                }

                                OutlinedTextField(
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                    value = loomUnitInput,
                                    onValueChange = { loomUnitInput = it; loomFormError = null },
                                    label = { Text("Unit name (e.g. Unit 1 or Unit A)") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_loom_unit"),
                                    singleLine = true,
                                    isError = unitError != null
                                )
                                if (unitError != null) {
                                    Text(unitError, color = LoomFlowTheme.colors.error, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (loomFormMode == "SINGLE") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledIconButton(
                                            onClick = {
                                                val current = loomNumberInput.toIntOrNull() ?: 1
                                                if (current > 1) {
                                                    loomNumberInput = (current - 1).toString()
                                                    loomFormError = null
                                                }
                                            },
                                            modifier = Modifier.size(48.dp),
                                            colors = IconButtonDefaults.filledIconButtonColors(
                                                containerColor = LoomFlowTheme.colors.primaryContainer,
                                                contentColor = LoomFlowTheme.colors.onPrimaryContainer
                                            )
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease Loom Number")
                                        }

                                        OutlinedTextField(
                                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                            value = loomNumberInput,
                                            onValueChange = { loomNumberInput = it; loomFormError = null },
                                            label = { Text("Loom Number (e.g. 14)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("input_loom_number"),
                                            singleLine = true,
                                            isError = singleLoomError != null
                                        )

                                        FilledIconButton(
                                            onClick = {
                                                val current = loomNumberInput.toIntOrNull() ?: 1
                                                loomNumberInput = (current + 1).toString()
                                                loomFormError = null
                                            },
                                            modifier = Modifier.size(48.dp),
                                            colors = IconButtonDefaults.filledIconButtonColors(
                                                containerColor = LoomFlowTheme.colors.primaryContainer,
                                                contentColor = LoomFlowTheme.colors.onPrimaryContainer
                                            )
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase Loom Number")
                                        }
                                    }
                                    if (singleLoomError != null) {
                                        Text(singleLoomError, color = LoomFlowTheme.colors.error, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            OutlinedTextField(
                                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                                value = bulkStartNumberInput,
                                                onValueChange = { bulkStartNumberInput = it; loomFormError = null },
                                                label = { Text("Start Loom No.") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("input_bulk_start"),
                                                singleLine = true,
                                                isError = bulkStartError != null
                                            )
                                            if (bulkStartError != null) {
                                                Text(bulkStartError, color = LoomFlowTheme.colors.error, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            OutlinedTextField(
                                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                                value = bulkEndNumberInput,
                                                onValueChange = { bulkEndNumberInput = it; loomFormError = null },
                                                label = { Text("End Loom No.") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("input_bulk_end"),
                                                singleLine = true,
                                                isError = bulkEndError != null
                                            )
                                            if (bulkEndError != null) {
                                                Text(bulkEndError, color = LoomFlowTheme.colors.error, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val startCount = bulkStartNumberInput.toIntOrNull()
                                    val endCount = bulkEndNumberInput.toIntOrNull()
                                    val validRange = startCount != null && endCount != null &&
                                        startCount > 0 && endCount >= startCount &&
                                        endCount.toLong() - startCount.toLong() + 1L <= 150L
                                    if (validRange && startCount != null && endCount != null) {
                                        val existingIds = remember(powerlooms, loomUnitInput) {
                                            powerlooms.filter { it.unitId == loomUnitInput.trim() }
                                                .map { it.loomNumber }.toSet()
                                        }
                                        val total = (endCount - startCount + 1)
                                        val alreadyThere = (startCount..endCount)
                                            .count { it.toString() in existingIds }
                                        Text(
                                            text = "$total selected · ${total - alreadyThere} new · $alreadyThere existing",
                                            fontFamily = MonoFontFamily,
                                            fontSize = 12.sp,
                                            color = LoomFlowTheme.colors.secondary,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.testTag("bulk_loom_preview")
                                        )
                                        Text("Existing loom assignments are preserved.",
                                            color = LoomFlowTheme.colors.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall)
                                    } else {
                                        Text("Enter a valid range of up to 150 loom numbers.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LoomFlowTheme.colors.onSurfaceVariant)
                                    }
                                }

                                if (loomFormError != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = loomFormError!!,
                                        color = if (loomFormError!!.contains("success", ignoreCase = true) || loomFormError!!.contains("created", ignoreCase = true)) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.error,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Button(
                                    onClick = {
                                        if (loomUnitInput.isBlank()) {
                                            loomFormError = "Unit location cannot be empty"
                                        } else if (loomFormMode == "SINGLE") {
                                            val testNumber = loomNumberInput.filter { it.isDigit() }
                                            if (loomNumberInput.isBlank() || testNumber.isEmpty()) {
                                                loomFormError = "Loom identifier must represent a number"
                                            } else {
                                                viewModel.addPowerloom(loomUnitInput.trim(), loomNumberInput.trim())
                                                loomNumberInput = ""
                                                loomFormError = "Loom registered successfully!"
                                            }
                                        } else {
                                            val start = bulkStartNumberInput.toIntOrNull()
                                            val end = bulkEndNumberInput.toIntOrNull()
                                            if (start == null || end == null) {
                                                loomFormError = "Ranges must be valid integers"
                                            } else if (start > end) {
                                                loomFormError = "Start loom number must be less than or equal to End loom number"
                                            } else if (end.toLong() - start.toLong() + 1L > 150L) {
                                                loomFormError = "Safety restriction: Auto-generation is capped at 150 looms at a time."
                                            } else {
                                                viewModel.addPowerloomsBulk(loomUnitInput.trim(), start, end)
                                                // Clear the submitted range immediately to prevent double taps.
                                                bulkStartNumberInput = ""
                                                bulkEndNumberInput = ""
                                                loomFormError = "Submitted successfully: looms $start to $end. Existing looms remain unchanged."
                                            }
                                        }
                                    },
                                    enabled = isLoomFormValid,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("submit_add_loom"),
                                    colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.secondary)
                                ) {
                                    Icon(Icons.Default.PrecisionManufacturing, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (loomFormMode == "SINGLE") "Record Powerloom Set" else "Auto-Generate Powerlooms",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Looms List grouped by Unit
                    item {
                        Text(
                            "Configured Powerlooms (Total: ${powerlooms.size})",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    val groupedPowerlooms = powerlooms.groupBy { it.unitId }

                    if (groupedPowerlooms.isEmpty()) {
                        item {
                            Text("No powerlooms saved yet.", color = LoomFlowTheme.colors.onSurfaceVariant, fontSize = 13.5.sp)
                        }
                    } else {
                        groupedPowerlooms.forEach { (unitId, looms) ->
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$unitId (${looms.size} Looms)",
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = LoomFlowTheme.colors.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )

                                        IconButton(
                                            onClick = { showPrefixEditUnitId = unitId },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Label,
                                                contentDescription = "Set TAKA Prefixes for unit",
                                                tint = LoomFlowTheme.colors.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        TextButton(
                                            onClick = { showDeleteConfirmUnit = unitId },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.ClearAll,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = LoomFlowTheme.colors.error
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                "Clear Looms",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = LoomFlowTheme.colors.error
                                            )
                                        }
                                    }
                                }
                            }

                            items(looms, key = { it.id }) { loom ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("loom_config_item_${loom.id}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = LoomFlowTheme.colors.surface,
                                    contentColor = LoomFlowTheme.colors.onSurface
                                ),
                                border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                            ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (loom.activeBeamId != null) LoomFlowTheme.colors.secondary.copy(alpha = 0.12f)
                                                        else LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.6f)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.SettingsInputComponent,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                    tint = if (loom.activeBeamId != null) LoomFlowTheme.colors.secondary else LoomFlowTheme.colors.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = "Loom No: ${loom.loomNumber}",
                                                    fontFamily = DisplayFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp
                                                )
                                                Text(
                                                    text = if (loom.activeBeamId != null) "Active Beam: ${loom.activeBeamId}" else "Available (Empty)",
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 12.5.sp,
                                                    color = if (loom.activeBeamId != null) LoomFlowTheme.colors.secondary else LoomFlowTheme.colors.onSurfaceVariant,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { viewModel.deletePowerloom(loom) },
                                            modifier = Modifier.size(48.dp).testTag("delete_loom_${loom.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete Powerloom",
                                                tint = LoomFlowTheme.colors.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeTabSetting == "BEAM_TYPES") {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("settings_beam_types_scroll"),
                    contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LoomFlowTheme.colors.secondary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = LoomFlowTheme.colors.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "Beam quality configuration",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = LoomFlowTheme.colors.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                    value = btNameInput,
                                    onValueChange = { btNameInput = it; btFormError = null },
                                    label = { Text("Quality Name (e.g. Cotton 40s)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                    value = btDescInput,
                                    onValueChange = { btDescInput = it; btFormError = null },
                                    label = { Text("Description") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                        value = btEndsInput,
                                        onValueChange = { btEndsInput = it; btFormError = null },
                                        label = { Text("Ends") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1.1f),
                                        singleLine = true
                                    )
                                    Column(
                                        modifier = Modifier.weight(1.5f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Default Cuts",
                                            style = LoomFlowTheme.typography.labelSmall,
                                            color = LoomFlowTheme.colors.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            FilledIconButton(
                                                onClick = {
                                                    val current = btCutsInput.toIntOrNull() ?: 1
                                                    if (current > 1) {
                                                        btCutsInput = (current - 1).toString()
                                                        btFormError = null
                                                    }
                                                },
                                                modifier = Modifier.size(48.dp),
                                                colors = IconButtonDefaults.filledIconButtonColors(
                                                    containerColor = LoomFlowTheme.colors.primaryContainer,
                                                    contentColor = LoomFlowTheme.colors.onPrimaryContainer
                                                )
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "Decrease Default Cuts", modifier = Modifier.size(18.dp))
                                            }

                                            OutlinedTextField(
                                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                                value = btCutsInput,
                                                onValueChange = { btCutsInput = it; btFormError = null },
                                                label = null,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f),
                                                singleLine = true
                                            )

                                            FilledIconButton(
                                                onClick = {
                                                    val current = btCutsInput.toIntOrNull() ?: 1
                                                    btCutsInput = (current + 1).toString()
                                                    btFormError = null
                                                },
                                                modifier = Modifier.size(48.dp),
                                                colors = IconButtonDefaults.filledIconButtonColors(
                                                    containerColor = LoomFlowTheme.colors.primaryContainer,
                                                    contentColor = LoomFlowTheme.colors.onPrimaryContainer
                                                )
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "Increase Default Cuts", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                    value = btRateInput,
                                    onValueChange = { btRateInput = it; btFormError = null },
                                    label = { Text("Operator Rate per Beam (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )

                                if (btFormError != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = btFormError!!,
                                        color = if (btFormError!!.contains("success", ignoreCase = true) || btFormError!!.contains("saved", ignoreCase = true)) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.error,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Button(
                                    onClick = {
                                        val ends = btEndsInput.toIntOrNull() ?: 0
                                        val cuts = btCutsInput.toIntOrNull() ?: 0
                                        val rate = btRateInput.toDoubleOrNull() ?: 0.0

                                        if (btNameInput.isBlank()) {
                                            btFormError = "Name cannot be empty"
                                        } else if (ends <= 0 || cuts <= 0 || rate < 0) {
                                            btFormError = "Please enter valid numbers for ends, cuts, and rate"
                                        } else {
                                            viewModel.addBeamType(btNameInput.trim(), btDescInput.trim(), ends, cuts, rate)
                                            btNameInput = ""
                                            btDescInput = ""
                                            btEndsInput = ""
                                            btCutsInput = ""
                                            btRateInput = ""
                                            btFormError = "Beam Type successfully saved!"
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.tertiary)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Beam Type", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Configured Beam Types",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    if (beamTypes.isEmpty()) {
                        item {
                            Text("No beam types configured.", color = LoomFlowTheme.colors.onSurfaceVariant, fontSize = 13.5.sp)
                        }
                    } else {
                        items(beamTypes, key = { it.name }) { type ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = LoomFlowTheme.colors.surface,
                                    contentColor = LoomFlowTheme.colors.onSurface
                                ),
                                border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = type.name,
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Ends: ${type.ends}  •  Cuts: ${type.defaultCuts}  •  Rate: ₹${type.operatorRate}",
                                            fontFamily = MonoFontFamily,
                                            fontSize = 13.sp,
                                            color = LoomFlowTheme.colors.onSurfaceVariant
                                        )
                                    }

                                    IconButton(
                                        onClick = { viewModel.deleteBeamType(type) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete Beam Type",
                                            tint = LoomFlowTheme.colors.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeTabSetting == "HAMAL_RATES") {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("settings_hamal_rates_scroll"),
                    contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Gala-Wise Hamal Rate Form
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LoomFlowTheme.colors.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocalShipping,
                                            contentDescription = null,
                                            tint = LoomFlowTheme.colors.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "Gala transport rate",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = LoomFlowTheme.colors.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Hamal wage is determined by which Gala (Powerloom Unit or Warehouse sector) the beam is carried to.",
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                )

                                if (knownGalaNames.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "QUICK SELECT DETECTED GALA",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LoomFlowTheme.colors.secondary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        knownGalaNames.forEach { gala ->
                                            val existingRate = galaRates.find {
                                                it.galaName.trim().equals(gala, ignoreCase = true)
                                            }?.hamalRate
                                            FilterChip(
                                                selected = galaNameInput.trim().equals(gala, ignoreCase = true),
                                                onClick = {
                                                    galaNameInput = gala
                                                    galaRateInput = if (existingRate != null && existingRate > 0.0) {
                                                        "%.0f".format(existingRate)
                                                    } else ""
                                                    galaFormError = null
                                                },
                                                label = {
                                                    Text(
                                                        text = if (existingRate != null && existingRate > 0.0)
                                                            "$gala (₹%.0f)".format(existingRate)
                                                        else gala,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                    value = galaNameInput,
                                    onValueChange = { galaNameInput = it; galaFormError = null },
                                    label = { Text("Gala / Unit / Warehouse Name") },
                                    placeholder = { Text("e.g. Unit 1, Unit 2, Warehouse A") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_gala_name")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                    value = galaRateInput,
                                    onValueChange = { galaRateInput = it; galaFormError = null },
                                    label = { Text("Hamal Wage Rate per Beam (₹)") },
                                    placeholder = { Text("e.g. 40") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_gala_rate")
                                )

                                if (galaFormError != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = galaFormError!!,
                                        color = if (galaFormError!!.contains("saved", ignoreCase = true))
                                            LoomFlowTheme.colors.primary
                                        else LoomFlowTheme.colors.error,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        val cleanGala = galaNameInput.trim()
                                        val rate = galaRateInput.toDoubleOrNull()
                                        if (cleanGala.isEmpty()) {
                                            galaFormError = "Gala name cannot be empty"
                                        } else if (rate == null || rate < 0.0) {
                                            galaFormError = "Enter a valid Hamal wage amount"
                                        } else {
                                            viewModel.saveGalaRate(cleanGala, rate)
                                            galaNameInput = ""
                                            galaRateInput = ""
                                            galaFormError = "Gala rate saved for $cleanGala!"
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("submit_gala_rate")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save Gala Hamal Rate")
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Configured Gala Rates",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }

                    if (galaRates.isEmpty()) {
                        item {
                            Text("No Gala rates configured yet.", color = LoomFlowTheme.colors.onSurfaceVariant, fontSize = 13.5.sp)
                        }
                    } else {
                        items(galaRates, key = { it.galaName }) { config ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = LoomFlowTheme.colors.surface,
                                    contentColor = LoomFlowTheme.colors.onSurface
                                ),
                                border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = config.galaName,
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Hamal Wage: ₹%.0f / beam".format(config.hamalRate),
                                            fontFamily = MonoFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = LoomFlowTheme.colors.primary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                galaNameInput = config.galaName
                                                galaRateInput = "%.0f".format(config.hamalRate)
                                                galaFormError = null
                                            },
                                            modifier = Modifier.size(48.dp).testTag("edit_gala_${config.galaName}")
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Edit Gala Rate",
                                                tint = LoomFlowTheme.colors.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteGalaRate(config) },
                                            modifier = Modifier.size(48.dp).testTag("delete_gala_${config.galaName}")
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete Gala Rate",
                                                tint = LoomFlowTheme.colors.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Registered Hamal Workers Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LoomFlowTheme.colors.secondary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Badge,
                                            contentDescription = null,
                                            tint = LoomFlowTheme.colors.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "Registered Hamal Workers",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = LoomFlowTheme.colors.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Save Hamal worker names for one-tap selection when moving or mounting beams.",
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                        value = newHamalWorkerInput,
                                        onValueChange = { newHamalWorkerInput = it; hamalFormError = null },
                                        label = { Text("Hamal Worker Name") },
                                        placeholder = { Text("e.g. Suresh") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("input_hamal_worker_name")
                                    )
                                    Button(
                                        onClick = {
                                            val clean = newHamalWorkerInput.trim()
                                            if (clean.isEmpty()) {
                                                hamalFormError = "Enter a Hamal name"
                                            } else {
                                                viewModel.addHamalWorker(clean)
                                                newHamalWorkerInput = ""
                                                hamalFormError = "Hamal worker added!"
                                            }
                                        },
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("submit_add_hamal")
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = "Add Hamal")
                                    }
                                }

                                if (hamalFormError != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = hamalFormError!!,
                                        color = if (hamalFormError!!.contains("added", ignoreCase = true))
                                            LoomFlowTheme.colors.primary
                                        else LoomFlowTheme.colors.error,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (hamalWorkers.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        hamalWorkers.forEach { worker ->
                                            InputChip(
                                                selected = true,
                                                onClick = { viewModel.deleteHamalWorker(worker) },
                                                label = { Text(worker.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
                                                trailingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Remove ${worker.name}",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeTabSetting == "BACKUP") {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("local_backup_settings"),
                    contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Storage,
                                        contentDescription = null,
                                        tint = LoomFlowTheme.colors.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "Local Room Database",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "Your factory records are stored on this device in the local Room database. " +
                                        "No server connection or app-level cloud sync is active. " +
                                        "Export JSON backups regularly, especially before reinstalling the app or changing devices.",
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Offline JSON backup and restore
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LoomFlowTheme.colors.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Backup,
                                            contentDescription = null,
                                            tint = LoomFlowTheme.colors.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "Export Data File (Offline)",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Save a consistent snapshot of supported local Room tables, including beams, looms, TAKAs, movement history, audit records, rates and workers, as a JSON file you control. No app-level cloud sync is used.",
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                )
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        createDocumentLauncher.launch("textile_tracker_backup.json")
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Save Database (.json)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, LoomFlowTheme.colors.error.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LoomFlowTheme.colors.error.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Restore,
                                            contentDescription = null,
                                            tint = LoomFlowTheme.colors.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "Restore Data File (Offline)",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = LoomFlowTheme.colors.error
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Restore checks that every required table is present and validates related beam, loom, and TAKA records before replacing local data. Export your current backup before restoring.",
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = LoomFlowTheme.colors.error
                                )
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        getContentLauncher.launch("application/json")
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.error)
                                ) {
                                    Icon(Icons.Default.Upload, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Select & Restore File (.json)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
 else if (activeTabSetting == "BULK_IMPORT") {
                var importType by remember { mutableStateOf("BEAMS") } // BEAMS or TAKAS
                var bulkPasteText by remember { mutableStateOf("") }
                var importStatusMessage by remember { mutableStateOf<String?>(null) }
                var isImportError by remember { mutableStateOf(false) }
                var importSuccessCount by remember { mutableStateOf(0) }
                var importFailedRows by remember { mutableStateOf<List<String>>(emptyList()) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("bulk_import_section"),
                    contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LoomFlowTheme.colors.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudUpload,
                                            contentDescription = null,
                                            tint = LoomFlowTheme.colors.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "Backdated Bulk Data Entry Assistant",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = LoomFlowTheme.colors.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "Save huge amounts of time by entering backdated logbooks in bulk! You can copy tables directly from Excel, Google Sheets, or WhatsApp, and paste them here to import them instantly.",
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Toggle Button for import modes
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    "BEAMS" to Pair("1. Import Warping Beams", Icons.Default.Layers),
                                    "TAKAS" to Pair("2. Import Weaving Logs", Icons.AutoMirrored.Filled.ReceiptLong)
                                ).forEach { (type, labelAndIcon) ->
                                    val (label, icon) = labelAndIcon
                                    val isSelected = importType == type
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSelected) LoomFlowTheme.colors.primaryContainer
                                                else Color.Transparent
                                            )
                                            .clickable { 
                                                importType = type
                                                importStatusMessage = null
                                                importFailedRows = emptyList()
                                            }
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (isSelected) LoomFlowTheme.colors.onPrimaryContainer else LoomFlowTheme.colors.onSurfaceVariant,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = label,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                color = if (isSelected) LoomFlowTheme.colors.onPrimaryContainer else LoomFlowTheme.colors.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Format Guides Accordion / Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.secondary.copy(alpha = 0.28f))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = if (importType == "BEAMS") "📋 Supported Excel Column Order (Warping Beams)" else "📋 Supported Excel Column Order (Weaving Logs)",
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = LoomFlowTheme.colors.secondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (importType == "BEAMS") {
                                        "1. Beam Number (Required)\n2. Warping Machine ID (e.g. Machine 1)\n3. Fabric / Beam Type\n4. Date (MM-yyyy, e.g. 05-2026)\n5. Total Cuts (Cuts count)\n6. Ends count\n7. Operator Rate (e.g. 120.0)"
                                    } else {
                                        "1. Beam Number (Required)\n2. Cut Number (index 1 to 9)\n3. Meter (e.g. 195.5)\n4. Weight in Kgs (e.g. 48.2)\n5. Weaving Date (dd-MM-yyyy)\n6. Unique Taka Number (Optional)"
                                    },
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    color = LoomFlowTheme.colors.onSurface
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "EXAMPLE DATA TO COPY-PASTE",
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = LoomFlowTheme.colors.onSurfaceVariant
                                            )
                                            Text(
                                                text = "TAP TO FILL SAMPLE",
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = LoomFlowTheme.colors.primary,
                                                modifier = Modifier
                                                    .clickable {
                                                        bulkPasteText = if (importType == "BEAMS") {
                                                            "B-1090, Machine 1, Cotton Filament, 05-2026, 9, 4800, 120.0\nB-1091, Machine 1, Cotton Filament, 05-2026, 9, 4800, 120.0\nB-1092, Machine 2, Polyester Blend, 06-2026, 10, 5200, 135.0"
                                                        } else {
                                                            "B-1090, 1, 195.5, 48.0, 15-05-2026, AUTO-T-01\nB-1090, 2, 201.2, 49.5, 16-05-2026, AUTO-T-02\nB-1091, 1, 192.0, 47.0, 20-05-2026"
                                                        }
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (importType == "BEAMS") {
                                                "B-1090, Machine 1, Cotton Filament, 05-2026, 9, 4800, 120.0\nB-1091, Machine 1, Cotton Filament, 05-2026, 9, 4800, 120.0"
                                            } else {
                                                "B-1090, 1, 195.5, 48.2, 15-05-2026\nB-1090, 2, 201.2, 49.5, 16-05-2026"
                                            },
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            fontFamily = MonoFontFamily,
                                            color = LoomFlowTheme.colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bulk Text Paste Area
                    item {
                        OutlinedTextField(
                            value = bulkPasteText,
                            onValueChange = { bulkPasteText = it },
                            label = { Text("Paste Excel table, CSV lines, or Tab/Comma-Separated columns here") },
                            placeholder = { Text("Example:\nB-1051, Machine 1, Cotton Filament, 05-2026, 9, 4800, 120.0") },
                            modifier = Modifier.fillMaxWidth().height(220.dp).testTag("bulk_paste_input"),
                            maxLines = 15,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = MonoFontFamily,
                                fontSize = 13.sp
                            )
                        )
                    }

                    // Display Import Messages / Warnings
                    if (importStatusMessage != null) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = LoomFlowTheme.colors.surface,
                                    contentColor = LoomFlowTheme.colors.onSurface
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isImportError) LoomFlowTheme.colors.error.copy(alpha = 0.45f)
                                    else LoomFlowTheme.colors.primary.copy(alpha = 0.45f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(13.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (isImportError) Icons.Default.Error else Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = if (isImportError) LoomFlowTheme.colors.error else LoomFlowTheme.colors.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = importStatusMessage ?: "",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = if (isImportError) LoomFlowTheme.colors.error else LoomFlowTheme.colors.primary
                                        )
                                    }

                                    if (importFailedRows.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("⚠️ Unparsed/invalid rows (skipped):", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = LoomFlowTheme.colors.error)
                                        Column(modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
                                            importFailedRows.take(5).forEach { row ->
                                                Text("• $row", fontSize = 12.sp, fontFamily = MonoFontFamily, color = LoomFlowTheme.colors.error)
                                            }
                                            if (importFailedRows.size > 5) {
                                                Text("... and ${importFailedRows.size - 5} more rows with parsing anomalies.", fontSize = 12.sp, color = LoomFlowTheme.colors.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Main Import trigger button
                    item {
                        Button(
                            onClick = {
                                if (bulkPasteText.isBlank()) {
                                    importStatusMessage = "Please paste some data first to import!"
                                    isImportError = true
                                    return@Button
                                }

                                if (importType == "BEAMS") {
                                    viewModel.importBulkWarpingBeams(bulkPasteText) { success, failed ->
                                        importSuccessCount = success
                                        importFailedRows = failed
                                        isImportError = success == 0
                                        importStatusMessage = "Successfully imported/updated $success warp beams!"
                                        if (failed.isNotEmpty()) {
                                            importStatusMessage += " (${failed.size} lines failed parsing/validation)"
                                        }
                                        if (success > 0) {
                                            bulkPasteText = "" // clear input on success!
                                        }
                                    }
                                } else {
                                    viewModel.importBulkWeavingTakas(bulkPasteText) { success, failed ->
                                        importSuccessCount = success
                                        importFailedRows = failed
                                        isImportError = success == 0
                                        importStatusMessage = "Successfully recorded $success completed taka cuts in register!"
                                        if (failed.isNotEmpty()) {
                                            importStatusMessage += " (${failed.size} lines had errors)"
                                        }
                                        if (success > 0) {
                                            bulkPasteText = "" // clear input on success!
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("perform_bulk_import_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.primary)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (importType == "BEAMS") "Parse & Seed Warp Beams" else "Parse & Append Cut Register",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            } else if (activeTabSetting == "TUTORIAL") {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("user_guide_section"),
                    contentPadding = PaddingValues(bottom = LocalBottomBarClearance.current),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_mill_emblem),
                                    contentDescription = "LoomFlow Emblem",
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Interactive Welcome Tour",
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = LoomFlowTheme.colors.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Would you like to play the interactive onboarding tour again? It will guide you step-by-step through LoomFlow's primary modules.",
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        viewModel.resetOnboarding()
                                        android.widget.Toast.makeText(context, "Welcome tour reset! Go to Dashboard to view.", android.widget.Toast.LENGTH_LONG).show()
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Start Welcome Tutorial", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Frequently Asked Questions",
                            fontFamily = DisplayFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoomFlowTheme.colors.primary,
                            modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                        )
                    }

                    // FAQ Cards
                    val faqList = listOf(
                        Triple(
                            "What is a Warping Machine vs a Powerloom?",
                            "A Warping machine is used to prepare the yarn by winding hundreds of ends sequentially onto a Warp Beam. A Powerloom is the actual weaving machine where the prepared Warp Beam is mounted to weave fabrics.",
                            Icons.Default.Settings
                        ),
                        Triple(
                            "How do I allocate a Beam to a Powerloom?",
                            "First, create a Warp Beam in the 'Beams' tab. When the Beam is prepared (Warped), go to the 'Looms' tab, click on any idle powerloom, select 'Mount Beam', and choose your prepared beam. This starts the active weaving session!",
                            Icons.Default.Factory
                        ),
                        Triple(
                            "How does TAKA registration work?",
                            "TAKA refers to a finished roll of fabric. As operators finish weaving specific lengths (cuts) on active looms, go to the 'Register' tab. Selecting an active loom automatically pulls up its mounted beam and lets you register a new fabric roll with custom prefixes.",
                            Icons.AutoMirrored.Filled.ReceiptLong
                        ),
                        Triple(
                            "How are Operator salaries calculated?",
                            "Under Settings > Beam Types, you define the 'Rate per Cut' for fabric types. When TAKA fabric rolls are registered, LoomFlow automatically attributes the piece-rate salary to the operator active on that loom based on the cuts produced.",
                            Icons.Default.Paid
                        )
                    )

                    items(faqList) { faq ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.surface,
                                contentColor = LoomFlowTheme.colors.onSurface
                            ),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.outlineVariant),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(
                                                color = LoomFlowTheme.colors.secondaryContainer,
                                                shape = RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = faq.third,
                                            contentDescription = null,
                                            tint = LoomFlowTheme.colors.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = faq.first,
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = LoomFlowTheme.colors.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = faq.second,
                                    fontSize = 13.5.sp,
                                    color = LoomFlowTheme.colors.onSurfaceVariant,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = {
                if (!isRestoreInProgress) showRestoreConfirm = false
            },
            shape = RoundedCornerShape(16.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                color = LoomFlowTheme.colors.errorContainer,
                                shape = RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = LoomFlowTheme.colors.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Factory Reset & Restore!",
                            fontWeight = FontWeight.Bold,
                            style = LoomFlowTheme.typography.titleMedium,
                            color = LoomFlowTheme.colors.error
                        )
                        Text(
                            text = "Database Replacement Proceeding",
                            style = LoomFlowTheme.typography.bodySmall,
                            color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            text = {
                Text(
                    text = "This will COMPLETELY WIPE the current database and replace it with the selected JSON file contents. This action cannot be undone. Are you absolutely sure?",
                    style = LoomFlowTheme.typography.bodyMedium,
                    color = LoomFlowTheme.colors.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!isRestoreInProgress) {
                            isRestoreInProgress = true
                            viewModel.restoreBackupJson(restoreJsonInput,
                                onSuccess = {
                                    isRestoreInProgress = false
                                    showRestoreConfirm = false
                                    restoreJsonInput = ""
                                    android.widget.Toast.makeText(context, "Restore complete!", android.widget.Toast.LENGTH_SHORT).show()
                                },
                                onError = {
                                    isRestoreInProgress = false
                                    showRestoreConfirm = false
                                    android.widget.Toast.makeText(context, "Restore failed: $it", android.widget.Toast.LENGTH_LONG).show()
                                }
                            )
                        }
                    },
                    enabled = !isRestoreInProgress,
                    colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.error),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore Exact Data")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRestoreConfirm = false },
                    enabled = !isRestoreInProgress
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirmUnit != null) {
        val targetUnit = showDeleteConfirmUnit!!
        AlertDialog(
            onDismissRequest = { showDeleteConfirmUnit = null },
            shape = RoundedCornerShape(16.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                color = LoomFlowTheme.colors.errorContainer,
                                shape = RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = LoomFlowTheme.colors.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Clear All Unit Looms",
                            fontWeight = FontWeight.Bold,
                            style = LoomFlowTheme.typography.titleMedium,
                            color = LoomFlowTheme.colors.error
                        )
                        Text(
                            text = "Unit Location: $targetUnit",
                            style = LoomFlowTheme.typography.bodySmall,
                            color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            text = {
                Text(
                    text = "Are you sure you want to quickly delete all registered powerlooms located in '$targetUnit'? This action cannot be undone.",
                    style = LoomFlowTheme.typography.bodyMedium,
                    color = LoomFlowTheme.colors.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearPowerloomsForUnit(targetUnit)
                        showDeleteConfirmUnit = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LoomFlowTheme.colors.error),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmUnit = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // --- Unit TAKA Prefix Edit Dialog ---
    if (showPrefixEditUnitId != null) {
        val unitId = showPrefixEditUnitId!!
        val prefixes by viewModel.allPrefixes.collectAsStateWithLifecycle()
        
        AlertDialog(
            onDismissRequest = { showPrefixEditUnitId = null },
            shape = RoundedCornerShape(16.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                color = LoomFlowTheme.colors.primaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = LoomFlowTheme.colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "TAKA Prefix Manager",
                            fontWeight = FontWeight.Bold,
                            style = LoomFlowTheme.typography.titleMedium
                        )
                        Text(
                            text = "Unit: $unitId",
                            style = LoomFlowTheme.typography.bodySmall,
                            color = LoomFlowTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Define separate serial prefixes for fabric types in this unit. Defaults to [Unit_Prefix]-[Fabric_Type]. Numbers start from 1 sequentially.",
                        fontSize = 13.sp,
                        color = LoomFlowTheme.colors.onSurfaceVariant
                    )
                    
                    HorizontalDivider(color = LoomFlowTheme.colors.outline.copy(alpha = 0.15f))
                    
                    if (beamTypes.isEmpty()) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = LoomFlowTheme.colors.errorContainer.copy(alpha = 0.15f),
                                contentColor = LoomFlowTheme.colors.onErrorContainer
                            ),
                            border = BorderStroke(1.dp, LoomFlowTheme.colors.error.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "No textile/beam types exist yet. Define them in the 'Beam Types' tab first.",
                                modifier = Modifier.padding(12.dp),
                                color = LoomFlowTheme.colors.onErrorContainer,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        beamTypes.forEach { type ->
                            val existingPrefixValue = prefixes.find {
                                it.unitId == unitId && it.fabricType == type.name
                            }?.prefix ?: ""
                            var inputVal by remember(unitId, type.name) { mutableStateOf(existingPrefixValue) }
                            var prefixSaving by remember(unitId, type.name) { mutableStateOf(false) }
                            var prefixFeedback by remember(unitId, type.name) { mutableStateOf("") }
                            val candidate = inputVal.trim().uppercase(java.util.Locale.ROOT)
                            val prefixValid = candidate.matches(Regex("[A-Z0-9]{1,12}"))

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Fabric Type: ${type.name}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = LoomFlowTheme.colors.primary
                                )
                                OutlinedTextField(
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                                    value = inputVal,
                                    onValueChange = {
                                        inputVal = it.uppercase(java.util.Locale.ROOT)
                                        prefixFeedback = ""
                                    },
                                    isError = inputVal.isNotBlank() && !prefixValid,
                                    supportingText = if (inputVal.isNotBlank() && !prefixValid) {
                                        { Text("Use 1–12 letters or digits", fontSize = 11.sp) }
                                    } else null,
                                    placeholder = { Text("${unitId.replace(" ", "")}-${type.name.take(4).uppercase()}") },
                                    label = { Text("Custom prefix") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = LoomFlowTheme.colors.surfaceVariant.copy(alpha = 0.15f),
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedBorderColor = LoomFlowTheme.colors.primary.copy(alpha = 0.85f),
                                        unfocusedBorderColor = LoomFlowTheme.colors.outline.copy(alpha = 0.25f),
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        prefixFeedback,
                                        color = if (prefixFeedback == "Saved") LoomFlowTheme.colors.primary
                                            else LoomFlowTheme.colors.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        enabled = prefixValid && !prefixSaving &&
                                            candidate != existingPrefixValue,
                                        modifier = Modifier.testTag("save_unit_prefix_" + type.name),
                                        onClick = {
                                            if (!prefixSaving) {
                                                prefixSaving = true
                                                viewModel.saveBusinessPrefix(
                                                    unitId, type.name, candidate,
                                                    onSaved = {
                                                        prefixSaving = false
                                                        prefixFeedback = "Saved"
                                                    },
                                                    onError = { message ->
                                                        prefixSaving = false
                                                        prefixFeedback = message
                                                    }
                                                )
                                            }
                                        }
                                    ) {
                                        Text(if (prefixSaving) "Saving..." else "Save prefix")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPrefixEditUnitId = null },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Finished")
                }
            }
        )
    }

    // --- Edit Warping Machine & Multi-Operators Dialog ---
    editingMachine?.let { targetMachine ->
        var editStart by remember(targetMachine.id) { mutableStateOf(targetMachine.rangeStart.toString()) }
        var editEnd by remember(targetMachine.id) { mutableStateOf(targetMachine.rangeEnd.toString()) }
        var editOps by remember(targetMachine.id) { mutableStateOf(targetMachine.operatorName) }
        var appendOpInput by remember(targetMachine.id) { mutableStateOf("") }
        var editError by remember(targetMachine.id) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingMachine = null },
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "Edit ${targetMachine.id}",
                    fontWeight = FontWeight.Bold,
                    style = LoomFlowTheme.typography.titleMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Configure beam number range and assign one or more operators for this warping machine.",
                        fontSize = 12.5.sp,
                        color = LoomFlowTheme.colors.onSurfaceVariant
                    )
                    OutlinedTextField(
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                        value = editOps,
                        onValueChange = { editOps = it; editError = null },
                        label = { Text("Operator Name(s) (comma-separated)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_dialog_machine_operators")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                            value = appendOpInput,
                            onValueChange = { appendOpInput = it },
                            label = { Text("Add Operator") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                val candidate = appendOpInput.trim()
                                if (candidate.isNotEmpty()) {
                                    editOps = (parseOperatorNames(editOps) + candidate)
                                        .distinctBy { it.lowercase() }
                                        .joinToString(", ")
                                    appendOpInput = ""
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("+ Add")
                        }
                    }

                    val parsedEditOps = parseOperatorNames(editOps)
                    if (parsedEditOps.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            parsedEditOps.forEach { op ->
                                InputChip(
                                    selected = true,
                                    onClick = {
                                        editOps = parsedEditOps
                                            .filterNot { it.equals(op, ignoreCase = true) }
                                            .joinToString(", ")
                                    },
                                    label = { Text(op, fontSize = 12.sp) },
                                    trailingIcon = {
                                        Icon(Icons.Default.Close, contentDescription = "Remove $op", modifier = Modifier.size(14.dp))
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                            value = editStart,
                            onValueChange = { editStart = it; editError = null },
                            label = { Text("Range Start") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                            value = editEnd,
                            onValueChange = { editEnd = it; editError = null },
                            label = { Text("Range End") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (editError != null) {
                        Text(editError!!, color = LoomFlowTheme.colors.error, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val s = editStart.toIntOrNull()
                        val e = editEnd.toIntOrNull()
                        val cleanOps = parseOperatorNames(editOps).joinToString(", ")
                        if (s == null || e == null || s >= e) {
                            editError = "Range start must be less than range end."
                        } else if (cleanOps.isEmpty()) {
                            editError = "At least one operator name is required."
                        } else {
                            viewModel.addWarpingMachine(targetMachine.id, s, e, cleanOps)
                            editingMachine = null
                        }
                    },
                    modifier = Modifier.testTag("save_edit_machine_button")
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMachine = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
