package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Taka
import com.example.ui.theme.LoomFlowTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun atlasDate(time: Long?): String =
    if (time == null) "Not recorded" else
        SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()).format(Date(time))

@Composable
fun AtlasProductionPage(
    viewModel: TextileViewModel,
    onQuickEntry: () -> Unit,
    onFullRegister: () -> Unit
) {
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val byId = remember(beams) { beams.associateBy { it.id } }
    var period by rememberSaveable { mutableStateOf("TODAY") }
    var query by rememberSaveable { mutableStateOf("") }
    val now = remember { System.currentTimeMillis() }
    val (dayStart, nextDay) = remember(now) { atlasDayBounds(now) }
    val monthStart = remember(now) { java.util.Calendar.getInstance().apply {
        timeInMillis = now
        set(java.util.Calendar.DAY_OF_MONTH, 1)
        set(java.util.Calendar.HOUR_OF_DAY,0)
        set(java.util.Calendar.MINUTE,0)
        set(java.util.Calendar.SECOND,0)
        set(java.util.Calendar.MILLISECOND,0)
    }.timeInMillis }
    val produced = remember(takas, period, query) {
        takas.filter { t ->
            t.status == "PRODUCED" &&
            (period == "ALL" || (t.updateTime != null &&
                t.updateTime >= (if (period == "TODAY") dayStart else monthStart) &&
                (period != "TODAY" || t.updateTime < nextDay))) &&
            (query.isBlank() || listOf(t.id,t.takaNumber.orEmpty(),t.beamId,
                byId[t.beamId]?.beamNumber.orEmpty()).any { it.contains(query.trim(), true) })
        }.sortedByDescending { it.updateTime ?: 0L }
    }
    val visible = remember(produced) { produced.take(200) }
    AtlasPage("04","Cut register / Shift entry","Production",
        "Record cloth output, verify cut totals and search the saved fabric register.",
        actionLabel="Record new TAKA",onAction=onQuickEntry) {
        item(key="production-kpis"){
            Row(horizontalArrangement=Arrangement.spacedBy(2.dp)){
                AtlasKpi("TAKAs",produced.size.toString(),"Matching records",Modifier.weight(1f),true)
                AtlasKpi("Meters",String.format(Locale.US,"%.0f",produced.sumOf{it.meter}),
                    "Recorded length",Modifier.weight(1f))
                AtlasKpi("Weight",String.format(Locale.US,"%.1f",produced.sumOf{it.weight}),
                    "Kilograms",Modifier.weight(1f))
            }
        }
        item(key="production-tools"){
            AtlasSectionTitle("A","Production ledger","Full editor",onFullRegister)
            AtlasFilterTabs(listOf("TODAY","MONTH","ALL"),period){period=it}
            OutlinedTextField(
                value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),
                label={Text("Search TAKA or beam number")},singleLine=true,
                leadingIcon={Icon(Icons.Default.Search,contentDescription=null)},
                shape=RoundedCornerShape(4.dp)
            )
        }
        item(key="production-register-title"){AtlasSectionTitle("B","Recorded fabric")}
        if(produced.isEmpty())item{AtlasPanel{Text("No production matches the selected period and search.")}}
        items(visible,key={"taka-"+it.id}){t->
            val beam=byId[t.beamId]
            AtlasDataRow(t.cutNumber.toString().padStart(2,'0'),
                t.takaNumber ?: "Cut "+t.cutNumber,
                (beam?.beamNumber ?: t.beamId)+" · "+
                    String.format(Locale.US,"%.1f m / %.2f kg",t.meter,t.weight)+" · "+atlasDate(t.updateTime),
                "PRODUCED",LoomFlowTheme.colors.success)
        }
        item(key="production-footer"){
            Text("Showing up to 200 records. Use the full register for monthly PDFs, exports and historical corrections.",
                style=MaterialTheme.typography.bodySmall,color=LoomFlowTheme.colors.onSurfaceVariant)
        }
    }
}

@Composable
fun AtlasTracePage(viewModel: TextileViewModel, onFullTrace: () -> Unit) {
    var section by rememberSaveable { mutableStateOf("MOVEMENTS") }
    var search by rememberSaveable { mutableStateOf("") }
    val (start,end) = remember { atlasDayBounds(System.currentTimeMillis()) }
    LaunchedEffect(section,search,start,end){
        viewModel.setTraceRequest(
            when(section){
                "MOVEMENTS"->"Movements"
                "CORRECTIONS"->"Corrections"
                else->"Daily"
            },search,start,end
        )
    }
    val movements by viewModel.traceMovements.collectAsStateWithLifecycle()
    val corrections by viewModel.traceCorrections.collectAsStateWithLifecycle()
    val daily by viewModel.traceDaily.collectAsStateWithLifecycle()
    AtlasPage("05","Quality control / Audit trail","Traceability",
        "Review movement history and changes recorded by the app.",
        actionLabel="Detailed search and date filters",onAction=onFullTrace){
        item(key="trace-tools"){
            AtlasSectionTitle("A","History stream")
            AtlasFilterTabs(listOf("MOVEMENTS","CORRECTIONS","DAILY"),section){section=it}
            OutlinedTextField(value=search,onValueChange={search=it},
                modifier=Modifier.fillMaxWidth(),singleLine=true,
                label={Text("Find beam, number, worker or event")},
                shape=RoundedCornerShape(4.dp),
                leadingIcon={Icon(Icons.Default.Search,contentDescription=null)})
        }
        item(key="trace-list-title"){
            AtlasSectionTitle("B",when(section){
                "MOVEMENTS"->"Beam movements"
                "CORRECTIONS"->"Production changes"
                else->"Today's production"
            })
        }
        if(section=="MOVEMENTS"){
            if(movements.isEmpty())item{AtlasPanel{Text("No matching movement history.")}}
            items(movements.take(200),key={"move-"+it.id}){m->
                AtlasDataRow(atlasDate(m.occurredAt),m.beamNumber+" / "+m.action.replace('_',' '),
                    (m.fromLocation?:"Origin")+" → "+(m.toLocation?:"Removed")+
                        (m.handledBy?.let{" · "+it}?:""),
                    "MOVEMENT")
            }
        }else if(section=="CORRECTIONS"){
            if(corrections.isEmpty())item{AtlasPanel{Text("No corrections match the search.")}}
            items(corrections.take(200),key={"audit-"+it.id}){a->
                AtlasDataRow(a.cutNumber.toString(),a.action+" / "+a.takaId,
                    a.oldStatus+" → "+a.newStatus+" · "+
                        String.format(Locale.US,"%.1f→%.1f m",a.oldMeter,a.newMeter),
                    "AUDIT",LoomFlowTheme.colors.secondary)
            }
        }else{
            if(daily.isEmpty())item{AtlasPanel{Text("No TAKAs recorded today for this filter.")}}
            items(daily.take(200),key={"trace-day-"+it.id}){t->
                AtlasDataRow(t.cutNumber.toString(),t.takaNumber?:t.id,
                    String.format(Locale.US,"%.1f m · %.2f kg",t.meter,t.weight)+" · "+atlasDate(t.updateTime),
                    "PRODUCED",LoomFlowTheme.colors.success)
            }
        }
        item(key="trace-history-note"){
            Text("Historical movements before the trace migration are represented by baseline records, not reconstructed events.",
                style=MaterialTheme.typography.bodySmall,color=LoomFlowTheme.colors.onSurfaceVariant)
        }
    }
}

@Composable
fun AtlasReportsPage(viewModel: TextileViewModel, onDetailedReports: () -> Unit) {
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    var range by rememberSaveable { mutableStateOf("7 DAYS") }
    val now=remember{System.currentTimeMillis()}
    val (todayStart,_)=remember(now){atlasDayBounds(now)}
    val from=when(range){
        "TODAY"->todayStart
        "30 DAYS"->now-30L*24*60*60*1000
        else->now-7L*24*60*60*1000
    }
    val rows=remember(takas,from){
        takas.filter{it.status=="PRODUCED"&&it.updateTime!=null&&it.updateTime>=from}
    }
    val byBeam=remember(beams){beams.associateBy{it.id}}
    val byQuality=remember(rows,beams){
        rows.groupBy{byBeam[it.beamId]?.beamType?:"Unknown"}.mapValues{e->
            Pair(e.value.size,e.value.sumOf{it.meter})
        }.entries.sortedByDescending{it.value.second}
    }
    AtlasPage("06","Analytics / Ledgers","Reports",
        "Production summaries based on recorded entries. Detailed salary and export tools remain available.",
        actionLabel="Full reporting, payroll & exports",onAction=onDetailedReports){
        item(key="report-range"){
            AtlasSectionTitle("A","Reporting period")
            AtlasFilterTabs(listOf("TODAY","7 DAYS","30 DAYS"),range){range=it}
        }
        item(key="report-metrics"){
            Row(horizontalArrangement=Arrangement.spacedBy(2.dp)){
                AtlasKpi("Produced",rows.size.toString(),"Recorded TAKAs",Modifier.weight(1f),true)
                AtlasKpi("Meters",String.format(Locale.US,"%.0f",rows.sumOf{it.meter}),"Length",Modifier.weight(1f))
                AtlasKpi("Weight",String.format(Locale.US,"%.0f",rows.sumOf{it.weight}),"Kilograms",Modifier.weight(1f))
            }
        }
        item(key="report-stations"){
            AtlasSectionTitle("B","Assignment snapshot")
            AtlasPanel {
                AtlasDataRow("01","Mounted looms",looms.count{it.activeBeamId!=null}.toString()+" with assigned beam")
                AtlasDataRow("02","Beams completed",beams.count{it.status=="COMPLETED"}.toString()+" records to date")
                AtlasDataRow("03","Beams in storage",beams.count{it.status=="WAREHOUSE"}.toString()+" awaiting placement")
            }
        }
        item(key="report-quality"){AtlasSectionTitle("C","Production by fabric quality")}
        if(byQuality.isEmpty())item{AtlasPanel{Text("No recorded production in the selected period.")}}
        items(byQuality,key={it.key}){r->
            AtlasDataRow(r.value.first.toString().padStart(3,'0'),r.key,
                String.format(Locale.US,"%.1f recorded meters",r.value.second),
                "QUALITY")
        }
        item(key="report-caution"){
            Text("Fabric groups reflect each beam's current quality record. For historical unit-level reports and payroll, use the detailed register.",
                style=MaterialTheme.typography.bodySmall,color=LoomFlowTheme.colors.onSurfaceVariant)
        }
    }
}

@Composable
fun AtlasSetupPage(viewModel: TextileViewModel, onManage: () -> Unit) {
    val machines by viewModel.allMachines.collectAsStateWithLifecycle()
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val locations by viewModel.allWarehouseLocations.collectAsStateWithLifecycle()
    val beamTypes by viewModel.allBeamTypes.collectAsStateWithLifecycle()
    val hamals by viewModel.allHamalWorkers.collectAsStateWithLifecycle()
    val galaRates by viewModel.allGalaRates.collectAsStateWithLifecycle()
    val prefixes by viewModel.allPrefixes.collectAsStateWithLifecycle()
    AtlasPage("07","System directory / Offline setup","Mill setup",
        "Manage your factory configuration, operator records and local database safely.",
        actionLabel="Open settings & backup tools",onAction=onManage){
        item(key="setup-summary"){
            Row(horizontalArrangement=Arrangement.spacedBy(2.dp)){
                AtlasKpi("Warping",machines.size.toString(),"Machines",Modifier.weight(1f))
                AtlasKpi("Looms",looms.size.toString(),"Stations",Modifier.weight(1f),true)
                AtlasKpi("Galas",locations.size.toString(),"Locations",Modifier.weight(1f))
            }
        }
        item(key="setup-catalog"){AtlasSectionTitle("A","Factory master data")}
        item(key="setup-items"){
            AtlasPanel {
                AtlasDataRow("01","Warping machines",machines.size.toString()+" configured",onClick=onManage)
                AtlasDataRow("02","Powerloom units",looms.map{it.unitId}.distinct().size.toString()+" units",onClick=onManage)
                AtlasDataRow("03","Warehouse & galas",locations.size.toString()+" locations",onClick=onManage)
                AtlasDataRow("04","Beam types & qualities",beamTypes.size.toString()+" qualities",onClick=onManage)
                AtlasDataRow("05","TAKA numbering",prefixes.size.toString()+" fabric prefixes",onClick=onManage)
                AtlasDataRow("06","Hamal workers",hamals.size.toString()+" workers",onClick=onManage)
                AtlasDataRow("07","Gala transport rates",galaRates.size.toString()+" rate entries",onClick=onManage)
            }
        }
        item(key="setup-backup"){
            AtlasSectionTitle("B","Data ownership")
            AtlasPanel(label="LOCAL / OFFLINE"){
                Text("Production data is stored in Room on this device.",
                    fontWeight=FontWeight.Bold)
                Text("Use the existing export and restore tools to create a JSON backup before moving to another device.",
                    color=LoomFlowTheme.colors.onSurfaceVariant,
                    style=MaterialTheme.typography.bodyMedium)
                Button(onClick=onManage,modifier=Modifier.fillMaxWidth(),
                    shape=RoundedCornerShape(4.dp)){Text("Open backup & restore")}
            }
        }
    }
}
