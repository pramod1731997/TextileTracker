package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Powerloom
import com.example.ui.theme.LoomFlowTheme
import com.example.ui.theme.MonoFontFamily
import java.util.Calendar
import java.util.Locale

@Composable
fun AtlasFilterTabs(options: List<String>, selected: String, onSelected: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelected(option) },
                shape = RoundedCornerShape(4.dp),
                label = { Text(option.uppercase(), fontFamily = MonoFontFamily, fontSize = 10.sp) }
            )
        }
    }
}

@Composable
private fun AtlasLoomTile(
    loom: Powerloom,
    selected: Boolean,
    remaining: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LoomFlowTheme.colors
    val signal = if (loom.activeBeamId == null) theme.onSurfaceVariant
    else if (remaining != null && remaining <= 2) theme.warning else theme.success
    Column(modifier = modifier.height(76.dp)
        .background(if (selected) theme.primaryContainer else theme.surface, RoundedCornerShape(3.dp))
        .clickable(onClick = onClick).padding(7.dp),
        verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(loom.loomNumber, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                color = theme.onSurface, modifier = Modifier.weight(1f), maxLines = 1)
            Box(Modifier.size(7.dp).background(signal))
        }
        Text(if (loom.activeBeamId == null) "EMPTY" else if (remaining == 0) "COMPLETE" else "MOUNTED",
            fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = signal)
    }
}

@Composable
fun AtlasFloorPage(
    viewModel: TextileViewModel,
    onBeams: () -> Unit,
    onLooms: () -> Unit,
    onProduction: () -> Unit,
    onTrace: () -> Unit
) {
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val beamsById = remember(beams) { beams.associateBy { it.id } }
    val cutsByBeam = remember(takas) { takas.groupBy { it.beamId } }
    val units = remember(looms) { looms.map { it.unitId }.distinct().sorted() }
    var unit by rememberSaveable { mutableStateOf("ALL") }
    var chosenId by rememberSaveable { mutableStateOf("") }
    val visible = remember(looms, unit) {
        looms.filter { unit == "ALL" || it.unitId == unit }.sortedWith(
            compareBy<Powerloom> { it.unitId }
                .thenBy { it.loomNumber.toIntOrNull() ?: Int.MAX_VALUE }
        )
    }
    val chosen = looms.firstOrNull { it.id == chosenId }
    val chosenBeam = chosen?.activeBeamId?.let { beamsById[it] }
    val (start, end) = remember { atlasDayBounds(System.currentTimeMillis()) }
    val today = remember(takas, start, end) {
        takas.filter { it.status == "PRODUCED" && it.updateTime != null &&
            it.updateTime >= start && it.updateTime < end }
    }
    AtlasPage("01", "Recorded status / Workstation", "Factory floor",
        "An accurate map of saved loom assignments, not live sensor monitoring.",
        actionLabel = "Record production", onAction = onProduction) {
        item(key = "floor-metrics") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    AtlasKpi("All looms", looms.size.toString(), "Configured", Modifier.weight(1f))
                    AtlasKpi("Mounted", looms.count { it.activeBeamId != null }.toString(), "Beam assigned", Modifier.weight(1f), true)
                    AtlasKpi("Available", looms.count { it.activeBeamId == null }.toString(), "Open", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    AtlasKpi("Today", today.size.toString(), "Recorded TAKAs", Modifier.weight(1f), true)
                    AtlasKpi("Meters", String.format(Locale.US, "%.0f", today.sumOf { it.meter }),
                        "Recorded today", Modifier.weight(1f))
                }
            }
        }
        item(key = "floor-section") { AtlasSectionTitle("A", "Machine map", "Manage", onLooms) }
        item(key = "floor-units") {
            AtlasFilterTabs(listOf("ALL") + units, unit) { unit = it; chosenId = "" }
        }
        if (visible.isEmpty()) {
            item { AtlasPanel(label = "No looms configured") {
                Text("Create a loom unit to begin using this floor plan.")
                Button(onClick = onLooms) { Text("Set up looms") }
            } }
        } else {
            val rows = visible.chunked(4)
            items(rows.size, key = { "loom-row-" + it }) { i ->
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    rows[i].forEach { loom ->
                        val beam = loom.activeBeamId?.let { beamsById[it] }
                        val left = beam?.let { b -> cutsByBeam[b.id]?.count { t -> t.status == "REMAINING" } }
                        AtlasLoomTile(loom, loom.id == chosenId, left,
                            onClick = { chosenId = if (chosenId == loom.id) "" else loom.id },
                            modifier = Modifier.weight(1f).testTag("atlas_loom_" + loom.id))
                    }
                    repeat(4 - rows[i].size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (chosen != null) item(key = "chosen-loom") {
            AtlasPanel(label = chosen.unitId + " / Loom " + chosen.loomNumber) {
                Text(if (chosenBeam == null) "Available for beam assignment" else
                    "Beam " + chosenBeam.beamNumber + " · " + chosenBeam.beamType,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (chosenBeam != null) Text(
                    cutsByBeam[chosenBeam.id].orEmpty().count { it.status == "REMAINING" }.toString() +
                    " cuts remaining", color = LoomFlowTheme.colors.onSurfaceVariant
                )
                Row {
                    TextButton(onClick = onLooms) { Text("Assignments") }
                    TextButton(onClick = onProduction) { Text("Production") }
                }
            }
        }
        item(key = "floor-tasks") {
            AtlasSectionTitle("B", "Work queues")
            AtlasPanel {
                AtlasDataRow("01","Beams awaiting placement",
                    beams.count { it.status in listOf("CREATED","WAREHOUSE") }.toString() + " awaiting", onClick = onBeams)
                AtlasDataRow("02","Movement & correction history","Review saved activity", onClick = onTrace)
            }
        }
    }
}

@Composable
fun AtlasBeamsPage(viewModel: TextileViewModel, onOperations: () -> Unit) {
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("ALL") }
    val cuts = remember(takas) { takas.groupBy { it.beamId } }
    val visible = remember(beams, query, filter) {
        beams.filter { b ->
            (filter == "ALL" || b.status == filter) &&
            (query.isBlank() || listOf(b.beamNumber, b.id, b.beamType, b.warpingMachineId,
                b.warehouseLocation.orEmpty(), b.unitId.orEmpty()).any {
                    it.contains(query.trim(), true)
                })
        }.sortedByDescending { it.createdTime }.take(250)
    }
    AtlasPage("02","Warping / Material chain", "Beam control",
        "Search beams by machine, fabric or gala and follow production progress.",
        actionLabel = "Create / move / edit beams", onAction = onOperations) {
        item(key = "beam-metrics") {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                AtlasKpi("Total", beams.size.toString(),"All beams",Modifier.weight(1f))
                AtlasKpi("Stored", beams.count { it.status == "WAREHOUSE" }.toString(),
                    "In galas",Modifier.weight(1f),true)
                AtlasKpi("Mounted", beams.count { it.status == "ON_LOOM" }.toString(),
                    "On looms",Modifier.weight(1f))
            }
        }
        item(key = "beam-filters") {
            AtlasSectionTitle("A","Inventory search")
            OutlinedTextField(value=query,onValueChange={query=it},
                modifier=Modifier.fillMaxWidth(),singleLine=true,
                label={Text("Beam number / quality / location")},
                leadingIcon={Icon(Icons.Default.Search,contentDescription=null)},
                shape=RoundedCornerShape(4.dp))
            AtlasFilterTabs(listOf("ALL","CREATED","WAREHOUSE","ON_LOOM","COMPLETED"),filter){filter=it}
        }
        item(key = "beam-title") { AtlasSectionTitle("B","Beam records / " + visible.size, "Actions", onOperations) }
        if (visible.isEmpty()) item { AtlasPanel { Text("No beams match this filter.") } }
        items(visible,key={"beam-"+it.id}){b->
            val done=cuts[b.id].orEmpty().count { it.status=="PRODUCED" }
            AtlasDataRow(b.warpingMachineId,b.beamNumber,
                b.beamType + " · " + done + "/" + b.totalCuts + " cuts · " +
                (b.warehouseLocation ?: b.unitId ?: "Warping"),
                b.status.replace('_',' '),atlasBeamColor(b.status))
        }
        if (beams.size > 250) item { Text("Up to 250 records are shown; narrow the search for older beams.") }
    }
}

@Composable
fun AtlasLoomsPage(viewModel: TextileViewModel, onOperations: () -> Unit) {
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val byId=remember(beams){beams.associateBy { it.id }}
    val remaining=remember(takas){takas.groupBy{it.beamId}.mapValues{p->p.value.count{it.status=="REMAINING"}}}
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("ALL") }
    val visible=remember(looms,query,filter){
        looms.filter {l->
            (filter=="ALL"||(filter=="MOUNTED"&&l.activeBeamId!=null)||
                (filter=="EMPTY"&&l.activeBeamId==null)) &&
            (query.isBlank()||listOf(l.id,l.unitId,l.loomNumber).any{it.contains(query.trim(),true)})
        }.sortedWith(compareBy<Powerloom>{it.unitId}.thenBy{it.loomNumber.toIntOrNull()?:Int.MAX_VALUE})
    }
    AtlasPage("03","Mill grid / Station worklist","Loom stations",
        "Locate empty stations, inspect mounted beams, and open installation actions.",
        actionLabel="Install / unload / enter cuts",onAction=onOperations){
        item(key="loom-metrics"){
            Row(horizontalArrangement=Arrangement.spacedBy(2.dp)){
                AtlasKpi("Total",looms.size.toString(),"Machines",Modifier.weight(1f))
                AtlasKpi("Mounted",looms.count{it.activeBeamId!=null}.toString(),"Assigned",Modifier.weight(1f),true)
                AtlasKpi("Open",looms.count{it.activeBeamId==null}.toString(),"Empty",Modifier.weight(1f))
            }
        }
        item(key="loom-filter"){
            AtlasSectionTitle("A","Find a station")
            OutlinedTextField(value=query,onValueChange={query=it},
                modifier=Modifier.fillMaxWidth(),singleLine=true,
                label={Text("Unit or loom number")},
                leadingIcon={Icon(Icons.Default.Search,contentDescription=null)},
                shape=RoundedCornerShape(4.dp))
            AtlasFilterTabs(listOf("ALL","MOUNTED","EMPTY"),filter){filter=it}
        }
        if (visible.isEmpty()) item { AtlasPanel { Text("No looms match this selection.") } }
        visible.groupBy{it.unitId}.forEach{(unit,values)->
            item(key="unit-"+unit){AtlasSectionTitle("B",unit+" / "+values.size+" looms")}
            items(values,key={"station-"+it.id}){loom->
                val beam=loom.activeBeamId?.let{byId[it]}
                AtlasDataRow(loom.loomNumber.padStart(3,'0'),"Loom "+loom.loomNumber,
                    if(beam==null)unit+" · Available" else
                        unit+" · Beam "+beam.beamNumber+" · "+(remaining[beam.id]?:0)+" cuts left",
                    if(beam==null)"EMPTY" else "MOUNTED",
                    if(beam==null)LoomFlowTheme.colors.onSurfaceVariant else LoomFlowTheme.colors.success,
                    onClick=onOperations)
            }
        }
    }
}

@Composable
fun atlasBeamColor(status: String): Color = when(status){
    "ON_LOOM"->LoomFlowTheme.colors.success
    "COMPLETED"->LoomFlowTheme.colors.info
    "WAREHOUSE"->LoomFlowTheme.colors.warning
    else->LoomFlowTheme.colors.onSurfaceVariant
}

fun atlasDayBounds(time:Long):Pair<Long,Long>{
    val cal=Calendar.getInstance().apply{
        timeInMillis=time
        set(Calendar.HOUR_OF_DAY,0)
        set(Calendar.MINUTE,0)
        set(Calendar.SECOND,0)
        set(Calendar.MILLISECOND,0)
    }
    val start=cal.timeInMillis
    cal.add(Calendar.DAY_OF_YEAR,1)
    return start to cal.timeInMillis
}
