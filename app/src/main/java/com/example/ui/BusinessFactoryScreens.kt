package com.example.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Beam
import com.example.data.Powerloom
import com.example.ui.theme.LoomFlowTheme
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

fun businessDayRange(timestamp: Long): Pair<Long,Long> {
    val c = Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY,0); set(Calendar.MINUTE,0)
        set(Calendar.SECOND,0); set(Calendar.MILLISECOND,0)
    }
    val start = c.timeInMillis
    c.add(Calendar.DAY_OF_YEAR,1)
    return start to c.timeInMillis
}

/** Keeps date-sensitive dashboards accurate when the app stays open overnight. */
@Composable
fun rememberBusinessDayClock(): Long {
    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            val current = System.currentTimeMillis()
            if (businessDayRange(clock).first != businessDayRange(current).first) {
                clock = current
            }
        }
    }
    return clock
}

/** Seven calendar days including today, starting at local midnight six days ago. */
fun businessLastSevenDaysStart(timestamp: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = businessDayRange(timestamp).first
        add(Calendar.DAY_OF_YEAR, -6)
    }.timeInMillis

@Composable
fun BusinessHomePage(
    viewModel: TextileViewModel,
    onBeams: () -> Unit,
    onLooms: () -> Unit,
    onProduction: () -> Unit
) {
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()

    val clock = rememberBusinessDayClock()
    val (dayStart, nextDay) = remember(clock) { businessDayRange(clock) }
    val today = remember(takas, dayStart, nextDay) {
        takas.filter { it.status=="PRODUCED" && it.updateTime != null &&
            it.updateTime >= dayStart && it.updateTime < nextDay }
    }
    val assigned = remember(looms) { looms.count { it.activeBeamId != null } }
    val openBeams = remember(beams) {
        beams.count { it.status == "CREATED" || it.status == "WAREHOUSE" }
    }
    val recent = remember(takas) {
        takas.filter { it.status == "PRODUCED" }.sortedByDescending { it.updateTime ?: 0L }.take(4)
    }
    val beamMap = remember(beams) { beams.associateBy { it.id } }
    BusinessPage("Home", "Textile Tracker · Factory overview") {
        item(key = "summary-caption") { BusinessSection("Today's overview", "Recorded activity") }
        item(key = "summary") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BusinessStat("TAKAs produced", today.size.toString(), "Today",
                        modifier = Modifier.weight(1f))
                    BusinessStat("Fabric meters",
                        String.format(Locale.US,"%.0f",today.sumOf { it.meter }),
                        "Today's recorded output", modifier = Modifier.weight(1f),
                        tint = LoomFlowTheme.colors.secondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BusinessStat("Looms mounted", assigned.toString(),
                        "of " + looms.size + " looms", modifier = Modifier.weight(1f),
                        tint = LoomFlowTheme.colors.onSurface)
                    BusinessStat("Beams awaiting", openBeams.toString(),
                        "Created or stored", modifier = Modifier.weight(1f),
                        tint = LoomFlowTheme.colors.warning)
                }
            }
        }
        item(key = "home-trend") {
            BusinessProductionChart(takas = takas, days = 7, title = "Production trend", now = clock)
        }
        item(key = "home-occupancy") {
            BusinessOccupancyChart(looms = looms)
        }
        item(key = "quick-head") { BusinessSection("Quick actions") }
        item(key = "quick") {
            BusinessCard {
                BusinessRow("Record TAKA", "Enter fabric length and weight",
                    leadingIcon = Icons.AutoMirrored.Filled.ReceiptLong, onClick = onProduction)
                BusinessRow("Beam movements", "Create, transfer or mount a beam",
                    leadingIcon = Icons.Default.Layers, onClick = onBeams)
                BusinessRow("Loom assignments", "Find and manage unit looms",
                    leadingIcon = Icons.Default.Factory, onClick = onLooms)
            }
        }
        item(key = "recents-head") { BusinessSection("Latest production", "Last 4 entries") }
        if (recent.isEmpty()) {
            item(key = "empty") {
                BusinessEmpty("No production recorded yet",
                    "Use Record TAKA after mounting a beam on a loom.",
                    action="Start recording",onAction=onProduction)
            }
        } else {
            item(key = "recents") {
                BusinessCard {
                    recent.forEach { taka ->
                        val beam = beamMap[taka.beamId]
                        BusinessRow(
                            title = taka.takaNumber ?: "Cut " + taka.cutNumber,
                            subtitle = (beam?.beamNumber ?: taka.beamId) +
                                " · " + String.format(Locale.US, "%.1f m · %.2f kg", taka.meter, taka.weight),
                            status = "Saved",
                            statusColor = LoomFlowTheme.colors.success,
                            onClick = onProduction
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BusinessBeamsPage(
    viewModel: TextileViewModel,
    onManage: () -> Unit,
    onTakaRegister: () -> Unit
) {
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val cuts = remember(takas) { takas.groupBy { it.beamId } }
    var term by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var quality by rememberSaveable { mutableStateOf("All") }
    var selectedBeamId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTakaId by rememberSaveable { mutableStateOf<String?>(null) }
    val statuses = listOf("All","Stored","On loom","Completed")
    val qualities = remember(beams) { listOf("All") + beams.map { it.beamType }.distinct().sorted() }
    val selectedQuality = quality.takeIf { it in qualities } ?: "All"
    val visible = remember(beams, term, filter, selectedQuality) {
        beams.asSequence().filter { b ->
            (selectedQuality == "All" || b.beamType == selectedQuality) &&
            (filter == "All" || when (filter) {
                "Stored" -> b.status == "CREATED" || b.status == "WAREHOUSE"
                "On loom" -> b.status == "ON_LOOM"
                else -> b.status == "COMPLETED"
            }) &&
            (term.isBlank() || listOf(b.beamNumber,b.beamType,b.warpingMachineId,
                b.unitId.orEmpty(),b.warehouseLocation.orEmpty()).any {
                it.contains(term.trim(),ignoreCase=true)
            })
        }.sortedByDescending { it.createdTime }.take(250).toList()
    }
    BusinessPage("Beams", "Warping and beam movement register",
        action="Add beam",onAction=onManage) {
        item(key="beam-summary") {
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                BusinessStat("Total",beams.size.toString(),"Beam records",
                    modifier=Modifier.weight(1f))
                BusinessStat("On loom",beams.count{it.status=="ON_LOOM"}.toString(),
                    "Currently assigned",modifier=Modifier.weight(1f),
                    tint=LoomFlowTheme.colors.secondary)
            }
        }
        item(key="beam-search"){BusinessSearch(term,{term=it},"Search beam, fabric, machine or gala")}
        item(key="beam-status"){BusinessFilters(statuses,filter){filter=it}}
        if (qualities.size > 2) {
            item(key="beam-quality") {
                BusinessFilters(qualities,selectedQuality){quality=it}
            }
        }
        item(key="beam-head"){BusinessSection("Beam register",visible.size.toString()+" shown")}
        if(visible.isEmpty())item(key="empty"){BusinessEmpty("No matching beams",
            "Try another search or create a new beam.","Create beam",onManage)}
        items(visible,key={"beam-"+it.id}){b->
            val done=cuts[b.id].orEmpty().count{it.status=="PRODUCED"}
            BusinessCard {
                BusinessRow(
                    title=b.beamNumber,
                    subtitle=b.beamType+" · "+done+"/"+b.totalCuts+" TAKAs · "+
                        (b.warehouseLocation ?: b.unitId ?: "Warping"),
                    status=when(b.status){
                        "ON_LOOM"->"Mounted"
                        "WAREHOUSE"->"Stored"
                        "COMPLETED"->"Completed"
                        else->"Created"
                    },
                    statusColor=when(b.status){
                        "ON_LOOM"->LoomFlowTheme.colors.success
                        "COMPLETED"->LoomFlowTheme.colors.info
                        "WAREHOUSE"->LoomFlowTheme.colors.warning
                        else->LoomFlowTheme.colors.onSurfaceVariant
                    },
                    onClick={ selectedBeamId = b.id }
                )
                BusinessBeamProgress(cuts[b.id].orEmpty(), b.totalCuts)
            }
        }
        if(beams.size>250)item { Text("For older records, narrow the search.",
            style=MaterialTheme.typography.bodySmall,
            color=LoomFlowTheme.colors.onSurfaceVariant) }
    }
    val chosenTaka = takas.firstOrNull { it.id == selectedTakaId }
    val chosenBeam = beams.firstOrNull { it.id == selectedBeamId }
    if (chosenTaka != null) {
        BusinessTakaDetailsSheet(
            taka = chosenTaka,
            beam = beams.firstOrNull { it.id == chosenTaka.beamId },
            onDismiss = { selectedTakaId = null },
            onFullRegister = onTakaRegister
        )
    } else if (chosenBeam != null) {
        BusinessBeamDetailsSheet(
            beam = chosenBeam,
            cuts = cuts[chosenBeam.id].orEmpty(),
            onDismiss = { selectedBeamId = null },
            onManage = onManage,
            onOpenTaka = { taka ->
                selectedBeamId = null
                selectedTakaId = taka.id
            }
        )
    }
}

@Composable
fun BusinessLoomsPage(
    viewModel: TextileViewModel,
    onManage: () -> Unit,
    onTakaRegister: () -> Unit
) {
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val byId = remember(beams) { beams.associateBy{it.id} }
    val cutsByBeam = remember(takas) { takas.groupBy { it.beamId } }
    val remaining = remember(cutsByBeam) { cutsByBeam.mapValues { (_, cuts) ->
        cuts.count { it.status == "REMAINING" }
    } }
    var query by rememberSaveable{mutableStateOf("")}
    var unit by rememberSaveable{mutableStateOf("All")}
    var status by rememberSaveable{mutableStateOf("All")}
    var view by rememberSaveable { mutableStateOf("Floor map") }
    var selectedLoomId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedBeamId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTakaId by rememberSaveable { mutableStateOf<String?>(null) }
    val units=remember(looms){listOf("All")+looms.map{it.unitId}.distinct().sorted()}
    val selectedUnit = unit.takeIf { it in units } ?: "All"
    val visible=remember(looms,beams,query,selectedUnit,status){
        looms.filter{l->
            (selectedUnit=="All"||l.unitId==selectedUnit) &&
            (status=="All"||(status=="Mounted"&&l.activeBeamId!=null)||
                (status=="Available"&&l.activeBeamId==null)) &&
            (query.isBlank()||listOf(
                l.unitId, l.loomNumber, l.id,
                l.activeBeamId?.let { byId[it] }?.beamNumber.orEmpty(),
                l.activeBeamId?.let { byId[it] }?.beamType.orEmpty()
            ).any{ it.contains(query.trim(),true) })
        }.sortedWith(compareBy<Powerloom>{it.unitId}
            .thenBy{it.loomNumber.toIntOrNull()?:Int.MAX_VALUE}
            .thenBy{it.loomNumber})
    }
    BusinessPage("Powerlooms", "Unit-wise assignments and beam positions",
        action="Manage",onAction=onManage) {
        item(key="loom-summary") {
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                BusinessStat("Mounted",looms.count{it.activeBeamId!=null}.toString(),
                    "Assigned beams",Modifier.weight(1f),
                    tint=LoomFlowTheme.colors.secondary)
                BusinessStat("Available",looms.count{it.activeBeamId==null}.toString(),
                    "Unassigned looms",Modifier.weight(1f))
            }
        }
        item(key="loom-view") {
            BusinessFilters(listOf("Floor map", "Register"), view) { view = it }
        }
        if (view == "Floor map") {
            item(key="loom-floor-map") {
                BusinessLoomMap(
                    looms = looms,
                    beamsById = byId,
                    remainingCuts = remaining,
                    onManage = onManage
                )
            }
        } else {
            item(key="loom-filter") { BusinessFilters(units,selectedUnit){unit=it} }
            item(key="loom-search") {
                BusinessSearch(query,{query=it},"Search loom, unit, beam or quality")
            }
            item(key="loom-status") {
                BusinessFilters(listOf("All","Mounted","Available"),status){status=it}
            }
            item(key="loom-register-count") {
                BusinessSection("Loom register", visible.size.toString() + " matching")
            }
            if(visible.isEmpty())item(key="no-matching-looms") {
                BusinessEmpty("No looms found",
                    "Try another filter or configure a loom in Factory Setup.",
                    action="Manage looms",onAction=onManage)
            }
            visible.groupBy{it.unitId}.forEach{(group,entries)->
                item(key="unit-"+group){BusinessSection(group,entries.size.toString()+" looms")}
                items(entries,key={"loom-"+it.id}){l->
                    val beam=l.activeBeamId?.let{byId[it]}
                    BusinessCard {
                        BusinessRow(
                            title="Loom "+l.loomNumber,
                            subtitle=if(beam==null) "No beam assigned"
                                else "Beam "+beam.beamNumber+" · "+(remaining[beam.id]?:0)+" cuts left",
                            status=if(beam==null)"Available" else "Mounted",
                            statusColor=if(beam==null)LoomFlowTheme.colors.onSurfaceVariant
                                else LoomFlowTheme.colors.success,
                            onClick={selectedLoomId=l.id}
                        )
                        if(beam!=null) {
                            BusinessBeamProgress(
                                cutsByBeam[beam.id].orEmpty(), beam.totalCuts
                            )
                        }
                    }
                }
            }
        }
    }
    val chosenTaka = takas.firstOrNull { it.id == selectedTakaId }
    val chosenBeam = beams.firstOrNull { it.id == selectedBeamId }
    val chosenLoom = looms.firstOrNull { it.id == selectedLoomId }
    if (chosenTaka != null) {
        BusinessTakaDetailsSheet(chosenTaka, byId[chosenTaka.beamId],
            onDismiss = { selectedTakaId = null }, onFullRegister = onTakaRegister)
    } else if (chosenBeam != null) {
        BusinessBeamDetailsSheet(chosenBeam,
            cutsByBeam[chosenBeam.id].orEmpty(),
            onDismiss = { selectedBeamId = null },
            onManage = onManage,
            onOpenTaka = { taka -> selectedBeamId = null; selectedTakaId = taka.id })
    } else if (chosenLoom != null) {
        val beam = chosenLoom.activeBeamId?.let { byId[it] }
        BusinessLoomDetailsSheet(
            loom = chosenLoom, beam = beam,
            cuts = beam?.let { cutsByBeam[it.id] }.orEmpty(),
            onDismiss = { selectedLoomId = null },
            onManage = onManage,
            onOpenBeam = { b -> selectedLoomId = null; selectedBeamId = b.id }
        )
    }
}
