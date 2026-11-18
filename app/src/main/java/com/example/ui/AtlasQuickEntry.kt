package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Powerloom
import com.example.ui.theme.LoomFlowTheme
import java.util.Locale

/**
 * A fully redesigned recording form. The confirmation callback runs only after
 * the existing repository's Room transaction has committed.
 */
@Composable
fun AtlasQuickEntryPage(
    viewModel: TextileViewModel,
    onBack: () -> Unit,
    onFullRegister: () -> Unit
) {
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val beamsById=remember(beams){beams.associateBy{it.id}}
    val cutsByBeam=remember(takas){takas.groupBy{it.beamId}}
    val mounted=remember(looms,beams){
        looms.filter{it.activeBeamId?.let{b->beamsById[b]?.status=="ON_LOOM"}==true}
            .sortedWith(compareBy<Powerloom>{it.unitId}.thenBy{it.loomNumber.toIntOrNull()?:Int.MAX_VALUE})
    }
    val units=remember(mounted){mounted.map{it.unitId}.distinct().sorted()}
    var unit by rememberSaveable{mutableStateOf("")}
    var loomId by rememberSaveable{mutableStateOf("")}
    var meters by rememberSaveable{mutableStateOf("")}
    var weight by rememberSaveable{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var confirm by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf("")}
    var saved by remember{mutableStateOf("")}
    LaunchedEffect(units) {
        if(unit !in units)unit=units.firstOrNull().orEmpty()
    }
    LaunchedEffect(unit,mounted){
        if(mounted.none{it.id==loomId&&it.unitId==unit}) {
            loomId=mounted.firstOrNull{it.unitId==unit}?.id.orEmpty()
            meters=""
            weight=""
            // Preserve successful feedback when the last cut completes a beam,
            // causing the loom to leave the mounted list after Room commits.
        }
    }
    val selected=mounted.firstOrNull{it.id==loomId&&it.unitId==unit}
    val beam=selected?.activeBeamId?.let{beamsById[it]}
    val cuts=beam?.let{cutsByBeam[it.id].orEmpty()}.orEmpty()
    val next=cuts.filter{it.status=="REMAINING"}.minByOrNull{it.cutNumber}
    val m=meters.toDoubleOrNull()
    val w=weight.toDoubleOrNull()
    val ready=next!=null&&!busy&&m!=null&&m.isFinite()&&m>0.0&&
        w!=null&&w.isFinite()&&w>0.0

    AtlasPage("04A","Operator station / Fast entry","Record a TAKA",
        "Enter one completed fabric cut at a time. Your existing numbered register stays intact.",
        actionLabel="Back to production",onAction=onBack) {
        if(mounted.isEmpty()) {
            item(key="no-beams"){
                AtlasPanel(label="No active loom"){
                    Text("Mount a beam from the Looms screen before recording a cut.")
                    OutlinedButton(onClick=onBack){Text("Return to workbench")}
                }
            }
        } else {
            item(key="unit-selector"){
                AtlasSectionTitle("A","Select production unit")
                AtlasFilterTabs(units,unit){if(!busy){unit=it;error=""}}
            }
            item(key="loom-selector"){
                AtlasSectionTitle("B","Select loom")
                Row(modifier=Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    mounted.filter{it.unitId==unit}.forEach{loom->
                        FilterChip(
                            selected=loom.id==loomId,
                            onClick={if(!busy){loomId=loom.id;meters="";weight="";error="";saved=""}},
                            label={Text("Loom "+loom.loomNumber)},
                            shape=RoundedCornerShape(4.dp),
                            enabled=!busy
                        )
                    }
                }
            }
            if(beam!=null) {
                item(key="selected-beam"){
                    AtlasPanel(label="Current assignment"){
                        Text("Beam "+beam.beamNumber,style=MaterialTheme.typography.headlineSmall,
                            fontWeight=FontWeight.Bold)
                        Text(beam.beamType+" · "+beam.ends+" ends",
                            color=LoomFlowTheme.colors.onSurfaceVariant)
                        Text(cuts.count{it.status=="PRODUCED"}.toString()+
                            " / "+beam.totalCuts+" TAKAs recorded",
                            fontWeight=FontWeight.SemiBold)
                        Text(if(next==null)"All cuts complete" else "Next: cut "+next.cutNumber,
                            color=LoomFlowTheme.colors.primary)
                    }
                }
            }
            if(next!=null){
                item(key="entry-fields"){
                    AtlasSectionTitle("C","Measurements")
                    AtlasPanel {
                        OutlinedTextField(
                            value=meters,onValueChange={meters=it;error="";saved=""},
                            label={Text("Length / meters")},
                            modifier=Modifier.fillMaxWidth().testTag("atlas_input_meters"),
                            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),
                            singleLine=true,shape=RoundedCornerShape(4.dp),enabled=!busy
                        )
                        OutlinedTextField(
                            value=weight,onValueChange={weight=it;error="";saved=""},
                            label={Text("Net weight / kg")},
                            modifier=Modifier.fillMaxWidth().testTag("atlas_input_weight"),
                            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),
                            singleLine=true,shape=RoundedCornerShape(4.dp),enabled=!busy
                        )
                        Text("kg per meter: "+if(m!=null&&m>0&&w!=null)
                            String.format(Locale.US,"%.4f",w/m) else "—",
                            color=LoomFlowTheme.colors.onSurfaceVariant)
                        if(error.isNotBlank())Text(error,color=LoomFlowTheme.colors.error)
                        Button(
                            enabled=ready,
                            onClick={confirm=true},
                            modifier=Modifier.fillMaxWidth().height(52.dp)
                                .testTag("atlas_review_taka"),
                            shape=RoundedCornerShape(4.dp)
                        ){Text(if(busy)"Saving…" else "Review and save TAKA")}
                    }
                }
            } else {
                item(key="all-done"){AtlasPanel{Text("No remaining cuts on the selected beam.")}}
            }
        }
        if(saved.isNotBlank())item(key="saved"){
            AtlasPanel(label="Transaction completed"){
                Text(saved,color=LoomFlowTheme.colors.success,fontWeight=FontWeight.Bold)
                Text("Your Room record and correction history are updated.",
                    color=LoomFlowTheme.colors.onSurfaceVariant)
            }
        }
        item(key="advanced"){
            TextButton(onClick=onFullRegister){Text("Open full register for dates, edits and exports")}
        }
    }
    val cut=next
    if(confirm&&ready&&cut!=null){
        AlertDialog(
            onDismissRequest={confirm=false},
            shape=RoundedCornerShape(6.dp),
            title={Text("Confirm production")},
            text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                Text(unit+" / Loom "+(selected?.loomNumber?:"—"))
                Text("Beam "+(beam?.beamNumber?:"—")+" / Cut "+cut.cutNumber)
                Text(meters+" meters · "+weight+" kg",fontWeight=FontWeight.Bold)
                Text("Recorded using the current local date. Automatic TAKA numbering applies.")
            }},
            confirmButton={
                Button(
                    enabled=!busy,
                    onClick={
                        val id=cut.id
                        val number=cut.cutNumber
                        val b=beam?.beamNumber.orEmpty()
                        if(!busy&&m!=null&&w!=null){
                            busy=true
                            confirm=false
                            viewModel.saveAtlasTaka(id,m,w,
                                onSaved={
                                    busy=false
                                    meters=""
                                    weight=""
                                    error=""
                                    saved="Cut "+number+" saved for beam "+b
                                },
                                onError={msg->busy=false;error=msg}
                            )
                        }
                    },
                    shape=RoundedCornerShape(4.dp)
                ){Text("Save")}
            },
            dismissButton={TextButton(onClick={confirm=false}){Text("Cancel")}}
        )
    }
}
