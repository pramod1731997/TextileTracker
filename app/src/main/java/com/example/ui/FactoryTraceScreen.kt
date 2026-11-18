package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Beam
import com.example.data.Taka
import com.example.ui.theme.AtelierTopBar
import com.example.ui.theme.LoomFlowTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private fun localDayStart(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun changeDay(millis: Long, days: Int): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    add(Calendar.DAY_OF_YEAR, days)
}.timeInMillis

private fun dateLabel(millis: Long, pattern: String = "dd MMM yyyy"): String =
    SimpleDateFormat(pattern, Locale.getDefault()).format(java.util.Date(millis))

// The Material date picker stores UTC midnight, while the production register
// uses local calendar days. Map the selected UTC date to local Y/M/D explicitly.
private fun dateFromPicker(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    return Calendar.getInstance().apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

private fun utcForLocalDate(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

private fun readable(value: Double): String = String.format(Locale.getDefault(), "%.2f", value)

@Composable
private fun TraceRecord(
    title: String,
    description: String,
    detail: String? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LoomFlowTheme.colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = LoomFlowTheme.colors.onSurface
            )
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = LoomFlowTheme.colors.onSurfaceVariant
            )
            if (!detail.isNullOrBlank()) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = LoomFlowTheme.colors.secondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FactoryTraceScreen(viewModel: TextileViewModel) {
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val machines by viewModel.allMachines.collectAsStateWithLifecycle()
    val movements by viewModel.allMovements.collectAsStateWithLifecycle()
    val corrections by viewModel.allTakaAudits.collectAsStateWithLifecycle()
    val beamById = remember(beams) { beams.associateBy { it.id } }

    var section by rememberSaveable { mutableStateOf("Daily") }
    var search by rememberSaveable { mutableStateOf("") }
    var selectedDay by rememberSaveable {
        mutableLongStateOf(localDayStart(System.currentTimeMillis()))
    }
    var showDatePicker by remember { mutableStateOf(false) }
    val query = search.trim()

    // Historical report dates are taken from taka production dates, not the
    // later time a correction was entered in the audit log.
    val dayEnd = remember(selectedDay) { changeDay(selectedDay, 1) }
    val daily = remember(takas, selectedDay, dayEnd, beams, query) {
        takas.filter { taka ->
            val updated = taka.updateTime
            taka.status == "PRODUCED" &&
                updated != null && updated >= selectedDay && updated < dayEnd &&
                (query.isBlank() || listOf(
                    taka.id, taka.takaNumber.orEmpty(), taka.beamId,
                    beamById[taka.beamId]?.beamNumber.orEmpty(),
                    beamById[taka.beamId]?.unitId.orEmpty()
                ).any { it.contains(query, ignoreCase = true) })
        }.sortedWith(compareByDescending<Taka> { it.updateTime ?: 0L }.thenBy { it.id })
    }
    val shownMovements = remember(movements, query) {
        movements.filter { m ->
            query.isBlank() || listOf(
                m.beamId, m.beamNumber, m.action,
                m.fromLocation.orEmpty(), m.toLocation.orEmpty(), m.handledBy.orEmpty()
            ).any { it.contains(query, ignoreCase = true) }
        }.take(300)
    }
    val shownCorrections = remember(corrections, query) {
        corrections.filter { audit ->
            query.isBlank() || listOf(
                audit.beamId, audit.takaId, audit.action, audit.oldStatus, audit.newStatus,
                audit.oldTakaNumber.orEmpty(), audit.newTakaNumber.orEmpty(),
                beamById[audit.beamId]?.beamNumber.orEmpty()
            ).any { it.contains(query, ignoreCase = true) }
        }.take(300)
    }
    val searchBeams = remember(beams, query) {
        if (query.length < 2) emptyList() else beams.filter { b ->
            listOf(
                b.id, b.beamNumber, b.beamType, b.status,
                b.warpingMachineId, b.unitId.orEmpty(), b.loomNumber.orEmpty(),
                b.warehouseLocation.orEmpty(), b.operatorName, b.transportedBy.orEmpty()
            ).any { it.contains(query, ignoreCase = true) }
        }.take(60)
    }
    val searchTakas = remember(takas, query) {
        if (query.length < 2) emptyList() else takas.filter { t ->
            listOf(t.id, t.takaNumber.orEmpty(), t.beamId, t.status,
                beamById[t.beamId]?.beamNumber.orEmpty()).any {
                it.contains(query, ignoreCase = true)
            }
        }.take(60)
    }
    val searchLooms = remember(looms, query) {
        if (query.length < 2) emptyList() else looms.filter { l ->
            listOf(l.id, l.unitId, l.loomNumber, l.activeBeamId.orEmpty()).any {
                it.contains(query, ignoreCase = true)
            }
        }.take(60)
    }
    val searchMachines = remember(machines, query) {
        if (query.length < 2) emptyList() else machines.filter { machine ->
            listOf(machine.id, machine.operatorName).any {
                it.contains(query, ignoreCase = true)
            }
        }.take(60)
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            AtelierTopBar(
                eyebrow = "Factory operations",
                title = "Trace & Production"
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf("Daily", "Movements", "Corrections", "Search").forEach { option ->
                    FilterChip(
                        selected = section == option,
                        onClick = { section = option },
                        label = { Text(option, maxLines = 1) }
                    )
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text(if (section == "Search") "Search factory records" else "Filter this register") },
                placeholder = { Text("Beam, unit, taka no., operator...") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                singleLine = true,
                shape = RoundedCornerShape(15.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 6.dp,
                    bottom = LocalBottomBarClearance.current
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (section) {
                    "Daily" -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(onClick = { selectedDay = changeDay(selectedDay, -1) }) {
                                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous day")
                                    }
                                    TextButton(onClick = { showDatePicker = true }) {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(dateLabel(selectedDay), fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(onClick = { selectedDay = changeDay(selectedDay, 1) }) {
                                        Icon(Icons.Default.ChevronRight, contentDescription = "Next day")
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${daily.size} produced TAKAs", fontWeight = FontWeight.SemiBold)
                                    TextButton(onClick = { selectedDay = localDayStart(System.currentTimeMillis()) }) {
                                        Text("Today")
                                    }
                                }
                                Text(
                                    "${readable(daily.sumOf { it.meter })} m  ·  ${readable(daily.sumOf { it.weight })} kg",
                                    color = LoomFlowTheme.colors.secondary,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                        if (daily.isEmpty()) {
                            item { Text("No produced TAKAs match this date and filter.") }
                        }
                        items(daily, key = { "daily-${it.id}" }) { taka ->
                            val beam = beamById[taka.beamId]
                            TraceRecord(
                                title = taka.takaNumber ?: "Cut ${taka.cutNumber} · ${taka.id}",
                                description = "Beam ${beam?.beamNumber ?: taka.beamId} · Cut ${taka.cutNumber}" +
                                    " · ${readable(taka.meter)} m · ${readable(taka.weight)} kg",
                                detail = "Recorded: ${dateLabel(taka.updateTime ?: 0L, "hh:mm a")}" +
                                    " · Current unit: ${beam?.unitId ?: "Unassigned"}"
                            )
                        }
                    }
                    "Movements" -> {
                        item {
                            Text(
                                "Beam movement history",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "History begins when Phase 3 was installed. Older beams have a baseline entry only.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LoomFlowTheme.colors.onSurfaceVariant
                            )
                        }
                        if (shownMovements.isEmpty()) item { Text("No matching beam movements.") }
                        items(shownMovements, key = { "movement-${it.id}" }) { movement ->
                            TraceRecord(
                                title = "${movement.beamNumber} · ${movement.action.replace('_', ' ')}",
                                description = "${movement.fromLocation ?: "—"}  →  ${movement.toLocation ?: "—"}",
                                detail = dateLabel(movement.occurredAt, "dd MMM yyyy, hh:mm a") +
                                    (movement.handledBy?.let { " · Hamal: $it" } ?: "") +
                                    (movement.notes?.let { " · $it" } ?: "")
                            )
                        }
                        if (movements.size > 300) {
                            item { Text("Showing the latest 300 matching movement events.") }
                        }
                    }
                    "Corrections" -> {
                        item {
                            Text(
                                "TAKA entry and correction audit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Records registration, edits, reversals and swaps. Times show when the action was saved.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LoomFlowTheme.colors.onSurfaceVariant
                            )
                        }
                        if (shownCorrections.isEmpty()) item { Text("No matching production changes.") }
                        items(shownCorrections, key = { "audit-${it.id}" }) { audit ->
                            TraceRecord(
                                title = "${audit.action} · ${audit.newTakaNumber ?: audit.takaId}",
                                description = "${audit.oldStatus} → ${audit.newStatus} · " +
                                    "${readable(audit.oldMeter)} → ${readable(audit.newMeter)} m · " +
                                    "${readable(audit.oldWeight)} → ${readable(audit.newWeight)} kg",
                                detail = "Beam ${beamById[audit.beamId]?.beamNumber ?: audit.beamId}" +
                                    " · Cut ${audit.cutNumber} · " +
                                    dateLabel(audit.changedAt, "dd MMM yyyy, hh:mm a") +
                                    (audit.details?.let { " · $it" } ?: "")
                            )
                        }
                        if (corrections.size > 300) {
                            item { Text("Showing the latest 300 matching audit events.") }
                        }
                    }
                    else -> {
                        if (query.length < 2) {
                            item {
                                Text(
                                    "Type at least two characters to search beams, TAKAs, looms and machines.",
                                    color = LoomFlowTheme.colors.onSurfaceVariant
                                )
                            }
                        } else {
                            item {
                                Text(
                                    "Search results",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (searchBeams.isNotEmpty()) {
                                item { Text("BEAMS (${searchBeams.size} shown)", color = LoomFlowTheme.colors.secondary) }
                                items(searchBeams, key = { "search-beam-${it.id}" }) { beam ->
                                    TraceRecord(
                                        beam.beamNumber,
                                        "${beam.beamType} · ${beam.status}",
                                        "Current: ${beam.unitId ?: beam.warehouseLocation ?: "Warping"}" +
                                            (beam.loomNumber?.let { " / Loom $it" } ?: "")
                                    )
                                }
                            }
                            if (searchTakas.isNotEmpty()) {
                                item { Text("TAKAs (${searchTakas.size} shown)", color = LoomFlowTheme.colors.secondary) }
                                items(searchTakas, key = { "search-taka-${it.id}" }) { taka ->
                                    TraceRecord(
                                        taka.takaNumber ?: taka.id,
                                        "Beam ${beamById[taka.beamId]?.beamNumber ?: taka.beamId} · Cut ${taka.cutNumber}",
                                        "${taka.status} · ${readable(taka.meter)} m"
                                    )
                                }
                            }
                            if (searchLooms.isNotEmpty()) {
                                item { Text("LOOMS (${searchLooms.size} shown)", color = LoomFlowTheme.colors.secondary) }
                                items(searchLooms, key = { "search-loom-${it.id}" }) { loom ->
                                    TraceRecord(
                                        "Loom ${loom.loomNumber}",
                                        loom.unitId,
                                        loom.activeBeamId?.let { "Beam: $it" } ?: "Empty"
                                    )
                                }
                            }
                            if (searchMachines.isNotEmpty()) {
                                item { Text("MACHINES (${searchMachines.size} shown)", color = LoomFlowTheme.colors.secondary) }
                                items(searchMachines, key = { "search-machine-${it.id}" }) { machine ->
                                    TraceRecord(
                                        machine.id,
                                        "Beams ${machine.rangeStart}–${machine.rangeEnd}",
                                        "Operators: ${machine.operatorName.ifBlank { "Unassigned" }}"
                                    )
                                }
                            }
                            if (shownMovements.isNotEmpty()) {
                                item { Text("MOVEMENT HISTORY (${shownMovements.size} shown)", color = LoomFlowTheme.colors.secondary) }
                                items(shownMovements.take(30), key = { "search-movement-${it.id}" }) { m ->
                                    TraceRecord(
                                        "${m.beamNumber} · ${m.action.replace('_', ' ')}",
                                        "${m.fromLocation ?: "—"} → ${m.toLocation ?: "—"}",
                                        dateLabel(m.occurredAt, "dd MMM yyyy, hh:mm a")
                                    )
                                }
                            }
                            if (shownCorrections.isNotEmpty()) {
                                item { Text("CORRECTION AUDIT (${shownCorrections.size} shown)", color = LoomFlowTheme.colors.secondary) }
                                items(shownCorrections.take(30), key = { "search-audit-${it.id}" }) { a ->
                                    TraceRecord(
                                        "${a.action} · ${a.newTakaNumber ?: a.takaId}",
                                        "${a.oldStatus} → ${a.newStatus}",
                                        dateLabel(a.changedAt, "dd MMM yyyy, hh:mm a")
                                    )
                                }
                            }
                            if (searchBeams.isEmpty() && searchTakas.isEmpty() &&
                                searchLooms.isEmpty() && searchMachines.isEmpty() &&
                                shownMovements.isEmpty() && shownCorrections.isEmpty()) {
                                item { Text("No matching factory or history records.") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = utcForLocalDate(selectedDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { selectedDay = dateFromPicker(it) }
                    showDatePicker = false
                }) { Text("Select date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = picker) }
    }
}
