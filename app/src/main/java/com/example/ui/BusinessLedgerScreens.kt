package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Taka
import com.example.ui.theme.LoomFlowTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun businessFormatDate(millis: Long?): String =
    if (millis == null) "Date not set" else
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))

@Composable
fun BusinessProductionPage(
    viewModel: TextileViewModel,
    onQuickEntry: () -> Unit,
    onFullRegister: () -> Unit
) {
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val beamById=remember(beams){beams.associateBy{it.id}}
    var period by rememberSaveable{mutableStateOf("Today")}
    var search by rememberSaveable{mutableStateOf("")}
    var quality by rememberSaveable{mutableStateOf("All")}
    var selectedTakaId by rememberSaveable{mutableStateOf<String?>(null)}
    var visibleLimit by rememberSaveable { mutableIntStateOf(120) }
    val now=rememberBusinessDayClock()
    val (startToday,endToday)=remember(now){businessDayRange(now)}
    val startMonth=remember(now){Calendar.getInstance().apply{
        timeInMillis=now
        set(Calendar.DAY_OF_MONTH,1)
        set(Calendar.HOUR_OF_DAY,0)
        set(Calendar.MINUTE,0)
        set(Calendar.SECOND,0)
        set(Calendar.MILLISECOND,0)
    }.timeInMillis}
    val weekStart = remember(now) { businessLastSevenDaysStart(now) }
    val qualityOptions = remember(beams) {
        listOf("All") + beams.map { it.beamType }.distinct().sorted()
    }
    val activeQuality = quality.takeIf { it in qualityOptions } ?: "All"
    val matches=remember(takas,beams,period,search,activeQuality,startToday,endToday,startMonth,weekStart){
        val start = when (period) {
            "Today" -> startToday
            "Last 7 days" -> weekStart
            "This month" -> startMonth
            else -> 0L
        }
        takas.filter {t ->
            t.status=="PRODUCED" &&
                (period == "All" || (t.updateTime != null &&
                    t.updateTime >= start && (period != "Today" || t.updateTime < endToday))) &&
                (activeQuality == "All" || beamById[t.beamId]?.beamType == activeQuality) &&
                (search.isBlank() || listOf(
                    t.id, t.takaNumber.orEmpty(), t.beamId,
                    beamById[t.beamId]?.beamNumber.orEmpty(),
                    beamById[t.beamId]?.beamType.orEmpty()
                ).any { it.contains(search.trim(), true) })
        }.sortedByDescending { it.updateTime ?: 0L }
    }
    val visible=remember(matches,visibleLimit){matches.take(visibleLimit)}
    BusinessPage("TAKA Register","Recorded fabric production",
        action="Record",onAction=onQuickEntry){
        item(key="production-metrics"){
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                BusinessStat("TAKAs",matches.size.toString(),"Recorded cuts",
                    modifier=Modifier.weight(1f),tint=LoomFlowTheme.colors.secondary)
                BusinessStat("Meters",String.format(Locale.US,"%.0f",matches.sumOf{it.meter}),
                    "Fabric length",modifier=Modifier.weight(1f))
            }
        }
        item(key="production-period"){
            BusinessFilters(listOf("Today","Last 7 days","This month","All"),period){period=it}
        }
        item(key="production-search"){
            BusinessSearch(search,{search=it},"Search TAKA, beam or quality")
        }
        if (qualityOptions.size > 2) {
            item(key="production-quality"){
                BusinessFilters(qualityOptions, activeQuality){quality=it}
            }
        }
        item(key="production-title"){
            BusinessSection("Production entries",
                "${visible.size} of ${matches.size} results")
        }
        if(matches.isEmpty())item(key="no-production"){
            BusinessEmpty("No matching TAKAs","Record a cut or change the date filter.",
                action="Record production",onAction=onQuickEntry)
        }
        items(visible,key={"taka-"+it.id}){t->
            val beam=beamById[t.beamId]
            BusinessCard{
                BusinessRow(
                    title=t.takaNumber?:"Cut "+t.cutNumber,
                    subtitle=(beam?.beamNumber?:t.beamId)+" · "+
                        String.format(Locale.US,"%.1f m · %.2f kg",t.meter,t.weight)+" · "+
                        businessFormatDate(t.updateTime),
                    status="Produced",
                    statusColor=LoomFlowTheme.colors.success,
                    onClick={selectedTakaId=t.id}
                )
            }
        }
        if (matches.size > visible.size) {
            item(key="production-more") {
                androidx.compose.material3.TextButton(
                    modifier = Modifier.fillMaxWidth().testTag("production_show_more"),
                    onClick = { visibleLimit += 120 }
                ) {
                    Text("Show more production entries")
                }
            }
        }
        item(key="production-footer"){
            BusinessCard {
                Text("For date corrections, cut swaps, detailed registers and exports, open the full editor.",
                    style=MaterialTheme.typography.bodySmall,
                    color=LoomFlowTheme.colors.onSurfaceVariant)
                androidx.compose.material3.TextButton(onClick=onFullRegister){
                    Text("Open full TAKA register")
                }
            }
        }
    }
    val selectedTaka = takas.firstOrNull { it.id == selectedTakaId }
    if (selectedTaka != null) {
        BusinessTakaDetailsSheet(
            taka = selectedTaka,
            beam = beamById[selectedTaka.beamId],
            onDismiss = { selectedTakaId = null },
            onFullRegister = onFullRegister
        )
    }
}

@Composable
fun BusinessActivityPage(
    viewModel: TextileViewModel,
    onFullTrace: () -> Unit
) {
    var type by rememberSaveable{mutableStateOf("Movements")}
    var search by rememberSaveable{mutableStateOf("")}
    val now=rememberBusinessDayClock()
    val (start,end)=remember(now){businessDayRange(now)}
    LaunchedEffect(type,search,start,end){
        viewModel.setTraceRequest(type,search,start,end)
    }
    val movements by viewModel.traceMovements.collectAsStateWithLifecycle()
    val corrections by viewModel.traceCorrections.collectAsStateWithLifecycle()
    val daily by viewModel.traceDaily.collectAsStateWithLifecycle()
    BusinessPage("Activity","Factory movement and correction history",
        action="Advanced",onAction=onFullTrace){
        item(key="activity-filters"){
            BusinessFilters(listOf("Movements","Corrections","Daily"),type){type=it}
        }
        item(key="activity-search"){
            BusinessSearch(search,{search=it},"Search beam, TAKA or action")
        }
        item(key="activity-title"){
            BusinessSection(when(type){
                "Movements"->"Beam movements"
                "Corrections"->"Production corrections"
                else->"Today's activity"
            })
        }
        if(type=="Movements"){
            if(movements.isEmpty())item{BusinessEmpty("No movement records",
                "Transfers, assignments and beam completion will appear here.")}
            items(movements.take(120),key={"movement-"+it.id}){m->
                BusinessCard{
                    BusinessRow(
                        title=m.beamNumber+" · "+m.action.replace('_',' '),
                        subtitle=businessFormatDate(m.occurredAt)+" · "+
                            (m.fromLocation?:"Created")+" → "+(m.toLocation?:"—"),
                        status="History",
                        statusColor=LoomFlowTheme.colors.info
                    )
                }
            }
        }else if(type=="Corrections"){
            if(corrections.isEmpty())item{BusinessEmpty("No corrections",
                "Edits, reversals and swaps appear here for review.")}
            items(corrections.take(120),key={"audit-"+it.id}){a->
                BusinessCard{
                    BusinessRow(
                        title=a.action.replace('_',' ')+" · Cut "+a.cutNumber,
                        subtitle=a.takaId+" · "+
                            String.format(Locale.US,"%.1f → %.1f m",a.oldMeter,a.newMeter),
                        status="Audit",
                        statusColor=LoomFlowTheme.colors.warning
                    )
                }
            }
        }else{
            if(daily.isEmpty())item{BusinessEmpty("No TAKAs today",
                "Today's saved production entries will appear here.")}
            items(daily.take(120),key={"activity-taka-"+it.id}){t->
                BusinessCard{
                    BusinessRow(
                        title=t.takaNumber?:t.id,
                        subtitle=String.format(Locale.US,"%.1f meters · %.2f kg",t.meter,t.weight),
                        status="Produced",
                        statusColor=LoomFlowTheme.colors.success
                    )
                }
            }
        }
        item(key="history-guide"){
            Text("Movement and correction records are stored locally. Older migrated beams may show a baseline rather than reconstructed activity.",
                style=MaterialTheme.typography.bodySmall,
                color=LoomFlowTheme.colors.onSurfaceVariant)
        }
    }
}

@Composable
fun BusinessReportsPage(viewModel: TextileViewModel,onFullReports: () -> Unit) {
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    var period by rememberSaveable{mutableStateOf("This month")}
    val now=rememberBusinessDayClock()
    val (startToday,endToday)=remember(now){businessDayRange(now)}
    val monthStart=remember(now){Calendar.getInstance().apply{
        timeInMillis=now;set(Calendar.DAY_OF_MONTH,1)
        set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0)
        set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)
    }.timeInMillis}
    val begin=when(period){
        "Today"->startToday
        "Last 7 days"->businessLastSevenDaysStart(now)
        else->monthStart
    }
    val reported=remember(takas,begin,period,endToday){
        takas.filter{t->t.status=="PRODUCED"&&t.updateTime!=null&&
            t.updateTime>=begin&&(period!="Today"||t.updateTime<endToday)}
    }
    val qualityByBeam=remember(beams){beams.associateBy{it.id}}
    val qualities=remember(reported,beams){
        reported.groupBy{qualityByBeam[it.beamId]?.beamType?:"Unknown"}
            .mapValues{entry->Pair(entry.value.size,entry.value.sumOf{it.meter})}
            .toList().sortedByDescending{it.second.second}
    }
    BusinessPage("Reports","Production overview and detailed business statements",
        action="All reports",onAction=onFullReports){
        item(key="report-period"){
            BusinessFilters(listOf("Today","Last 7 days","This month"),period){period=it}
        }
        item(key="report-kpi"){
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                BusinessStat("TAKAs",reported.size.toString(),"Produced",
                    modifier=Modifier.weight(1f),tint=LoomFlowTheme.colors.secondary)
                BusinessStat("Meters",String.format(Locale.US,"%.0f",reported.sumOf{it.meter}),
                    "Length",modifier=Modifier.weight(1f))
            }
        }
        item(key="report-trend") {
            BusinessProductionChart(takas = takas, days = 14, title = "Production trend", now = now)
        }
        item(key="report-weight"){
            BusinessCard{
                BusinessSection("Recorded fabric weight")
                Text(String.format(Locale.US,"%.2f kg",reported.sumOf{it.weight}),
                    style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
            }
        }
        item(key="quality-head"){BusinessSection("Fabric quality","Recorded output")}
        item(key="quality-chart") {
            BusinessQualityChart(
                qualityMeters = qualities.map { entry -> entry.first to entry.second.second }
            )
        }
        if(qualities.isEmpty())item{
            BusinessEmpty("Nothing recorded in this period","Try another date range.")
        }
        items(qualities,key={it.first}){(quality,counts)->
            BusinessCard {
                BusinessRow(title=quality,
                    subtitle=counts.first.toString()+" TAKAs",
                    status=String.format(Locale.US,"%.0f m",counts.second),
                    statusColor=LoomFlowTheme.colors.primary)
            }
        }
        item(key="report-links"){
            BusinessSection("More reporting")
            BusinessCard {
                BusinessRow("Operator payroll","Detailed salary, cut rates and payments",
                    leadingIcon=Icons.Default.BarChart,onClick=onFullReports)
                BusinessRow("Full production reports","Machine-wise breakdown, exports and PDFs",
                    leadingIcon=Icons.AutoMirrored.Filled.ReceiptLong,onClick=onFullReports)
            }
        }
        item(key="report-fact"){
            Text("Figures show recorded output, not live machine efficiency.",
                style=MaterialTheme.typography.bodySmall,
                color=LoomFlowTheme.colors.onSurfaceVariant)
        }
    }
}
