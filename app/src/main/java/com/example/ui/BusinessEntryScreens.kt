package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Powerloom
import com.example.ui.theme.LoomFlowTheme
import java.util.Locale

/** Empty measurements are allowed while typing; nonpositive or malformed values are not. */
internal fun businessMeasurementValidation(value: String): String? {
    if (value.isBlank()) return null
    val number = value.trim().toDoubleOrNull()
    return if (number == null || !number.isFinite() || number <= 0.0) {
        "Enter a positive number"
    } else null
}

@Composable
fun BusinessQuickEntryPage(
    viewModel: TextileViewModel,
    onBack: () -> Unit,
    onFullRegister: () -> Unit,
    onManageLooms: () -> Unit
) {
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val prefixes by viewModel.allPrefixes.collectAsStateWithLifecycle()
    val beamsById = remember(beams){beams.associateBy{it.id}}
    val cutsByBeam = remember(takas){takas.groupBy{it.beamId}}
    val mounted = remember(looms,beams) {
        looms.filter { loom ->
            loom.activeBeamId?.let { id -> beamsById[id]?.status == "ON_LOOM" } == true
        }.sortedWith(compareBy<Powerloom>{it.unitId}
            .thenBy{it.loomNumber.toIntOrNull()?:Int.MAX_VALUE})
    }
    val units = remember(mounted){mounted.map{it.unitId}.distinct().sorted()}
    var unit by rememberSaveable { mutableStateOf("") }
    var loomId by rememberSaveable { mutableStateOf("") }
    var meters by rememberSaveable { mutableStateOf("") }
    var weight by rememberSaveable { mutableStateOf("") }
    var saving by remember{mutableStateOf(false)}
    var showConfirmation by remember{mutableStateOf(false)}
    var saveError by remember{mutableStateOf("")}
    var success by remember{mutableStateOf("")}
    var showLoomPicker by rememberSaveable { mutableStateOf(false) }
    var productionDay by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    val meterFocusRequester = remember { FocusRequester() }
    val weightFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(units){
        if(unit !in units) unit=units.firstOrNull().orEmpty()
    }
    LaunchedEffect(unit,mounted){
        if(mounted.none{it.id==loomId&&it.unitId==unit}){
            loomId=mounted.firstOrNull{it.unitId==unit}?.id.orEmpty()
            meters=""
            weight=""
        }
    }
    val loomsForUnit = remember(mounted, unit) { mounted.filter { it.unitId == unit } }
    val chosen = loomsForUnit.firstOrNull{it.id==loomId}
    val beam = chosen?.activeBeamId?.let{beamsById[it]}
    val cuts=beam?.let{cutsByBeam[it.id].orEmpty()}.orEmpty()
    val next=cuts.filter{it.status=="REMAINING"}.minByOrNull{it.cutNumber}
    val suggestedNumber = remember(next?.id, productionDay, takas, prefixes) {
        next?.let { viewModel.generateDefaultTakaNumber(it, productionDay) }.orEmpty()
    }
    var takaNumber by rememberSaveable(next?.id, productionDay) {
        mutableStateOf(suggestedNumber)
    }
    val numberError = when {
        takaNumber.isBlank() -> "Enter a TAKA number"
        takaNumber.trim().length > 100 -> "Use up to 100 characters"
        else -> null
    }
    val dateValid = businessProductionDateValid(productionDay, System.currentTimeMillis())
    val m=meters.trim().toDoubleOrNull()
    val w=weight.trim().toDoubleOrNull()
    val lengthError = businessMeasurementValidation(meters)
    val weightError = businessMeasurementValidation(weight)
    val canSave=!saving && next!=null && dateValid && numberError==null &&
        lengthError==null && weightError==null &&
        meters.isNotBlank() && weight.isNotBlank()

    BusinessPage("Record TAKA", "New production entry",
        action="Full register",onAction=onFullRegister) {
        if(mounted.isEmpty()){
            item(key="no-mounted"){BusinessEmpty(
                "No beams mounted on looms",
                "Mount a beam on a loom before recording its next cut.",
                action="Open Powerlooms",onAction=onManageLooms)}
        } else {
            item(key="selection") {
                BusinessCard {
                    BusinessSection("1. Select unit and loom")
                    BusinessFilters(units,unit){newUnit ->
                        if(!saving && newUnit != unit) {
                            unit=newUnit
                            loomId=""
                            meters=""
                            weight=""
                            saveError=""
                            success=""
                        }
                    }
                    OutlinedButton(
                        onClick = { showLoomPicker = true },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                            .testTag("business_choose_loom"),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Text(
                            if(chosen==null) "Choose mounted loom"
                            else "Loom " + chosen.loomNumber + "  ·  " + unit,
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(Icons.Default.KeyboardArrowDown,
                            contentDescription = "Browse mounted looms")
                    }
                    Text("${loomsForUnit.size} mounted looms · select to record the next remaining cut",
                        style=MaterialTheme.typography.bodySmall,
                        color=LoomFlowTheme.colors.onSurfaceVariant)
                }
            }
            if(beam!=null){
                item(key="beam-overview"){
                    BusinessCard{
                        BusinessSection("Current beam")
                        Text(beam.beamNumber,style=MaterialTheme.typography.titleLarge,
                            fontWeight=FontWeight.SemiBold)
                        Text(beam.beamType+" · "+
                            cuts.count{it.status=="PRODUCED"}+"/"+beam.totalCuts+" cuts produced",
                            color=LoomFlowTheme.colors.onSurfaceVariant,
                            style=MaterialTheme.typography.bodyMedium)
                        Text(if(next==null) "All cuts finished" else "Next remaining cut: "+next.cutNumber,
                            color=LoomFlowTheme.colors.primary,
                            style=MaterialTheme.typography.labelLarge)
                    }
                }
            }
            if(next!=null) {
                item(key="production-details"){
                    BusinessCard {
                        BusinessSection("2. Production date & number")
                        BusinessDatePickerField(
                            label = "Production date",
                            selectedDate = productionDay,
                            onSelect = { selected ->
                                if (!saving) {
                                    productionDay = selected
                                    saveError = ""
                                    success = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "quick_entry_production_date"
                        )
                        if (!dateValid) {
                            Text("Future production dates are not allowed.",
                                color = LoomFlowTheme.colors.error,
                                style = MaterialTheme.typography.bodySmall)
                        }
                        BusinessInput(
                            "TAKA number (editable)",
                            takaNumber,
                            onChange = { takaNumber = it; saveError = ""; success = "" },
                            modifier = Modifier.testTag("quick_entry_taka_number"),
                            enabled = !saving,
                            imeAction = ImeAction.Next,
                            keyboardActions = KeyboardActions(
                                onNext = { meterFocusRequester.requestFocus() }
                            ),
                            isError = numberError != null,
                            hint = numberError
                        )
                        TextButton(
                            onClick = { takaNumber = suggestedNumber; saveError = "" },
                            enabled = !saving && takaNumber != suggestedNumber,
                            modifier = Modifier.testTag("quick_entry_reset_number")
                        ) { Text("Use suggested number") }
                        Text("Cut ${next.cutNumber} is the fixed beam cut index. " +
                            "The editable TAKA number is checked for duplicates in the selected month.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LoomFlowTheme.colors.onSurfaceVariant)
                        if (businessLocalStartOfDay(productionDay) <
                            businessLocalStartOfDay(System.currentTimeMillis())) {
                            Text("Backdated entry: verify this beam was on this loom on that date. " +
                                "For unmounted historical beams use the full register or bulk import.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LoomFlowTheme.colors.onSurfaceVariant)
                        }
                    }
                }
                item(key="measurement-title"){BusinessSection("3. Measurements")}
                item(key="measurements"){
                    BusinessCard{
                        BusinessInput(
                            "Fabric length (meters)", meters,
                            onChange={meters=it;saveError="";success=""},
                            modifier=Modifier.testTag("business_meters")
                                .focusRequester(meterFocusRequester),
                            decimal=true, enabled=!saving,
                            imeAction=ImeAction.Next,
                            keyboardActions=KeyboardActions(
                                onNext = { weightFocusRequester.requestFocus() }
                            ),
                            isError=lengthError!=null,
                            hint=lengthError
                        )
                        BusinessInput(
                            "Fabric weight (kg)", weight,
                            onChange={weight=it;saveError="";success=""},
                            modifier=Modifier.testTag("business_weight")
                                .focusRequester(weightFocusRequester),
                            decimal=true, enabled=!saving,
                            imeAction=ImeAction.Done,
                            keyboardActions=KeyboardActions(onDone = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }),
                            isError=weightError!=null,
                            hint=weightError
                        )
                        Text("Weight per meter: "+
                            if(m!=null&&m>0&&w!=null&&w.isFinite())
                                String.format(Locale.US,"%.4f kg",w/m) else "—",
                            style=MaterialTheme.typography.bodySmall,
                            color=LoomFlowTheme.colors.onSurfaceVariant)
                        if(saveError.isNotBlank()){
                            Text(saveError,style=MaterialTheme.typography.bodySmall,
                                color=LoomFlowTheme.colors.error)
                        }
                        Button(
                            onClick={
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                showConfirmation=true
                            },
                            enabled=canSave,
                            modifier=Modifier.fillMaxWidth().height(50.dp)
                                .testTag("business_save_review"),
                            shape=RoundedCornerShape(10.dp)
                        ){
                            Text(if(saving)"Saving..." else "Review & Save",
                                style=MaterialTheme.typography.labelLarge)
                        }
                        Text("Saved locally with the selected production date and TAKA number.",
                            style=MaterialTheme.typography.bodySmall,
                            color=LoomFlowTheme.colors.onSurfaceVariant)
                    }
                }
            } else {
                item(key="no-remaining"){
                    BusinessEmpty("No remaining cuts","Select another loom or open the full register.")
                }
            }
        }
        if(success.isNotBlank()){
            item(key="save-confirmed"){
                BusinessCard{
                    Text("Saved successfully",style=MaterialTheme.typography.titleMedium,
                        color=LoomFlowTheme.colors.success)
                    Text(success,style=MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item(key="register-link"){
            TextButton(onClick=onFullRegister){
                Text("Older dates, corrections and exports")
            }
        }
    }
    if (showLoomPicker && loomsForUnit.isNotEmpty()) {
        BusinessLoomPicker(
            looms = loomsForUnit,
            selectedId = loomId,
            onSelect = { selected ->
                if (!saving && selected != loomId) {
                    loomId = selected
                    meters = ""
                    weight = ""
                    saveError = ""
                    success = ""
                }
            },
            onDismiss = { showLoomPicker = false }
        )
    }
    val target=next
    if(showConfirmation&&canSave&&target!=null){
        AlertDialog(
            onDismissRequest={showConfirmation=false},
            shape=RoundedCornerShape(12.dp),
            title={Text("Confirm TAKA entry",style=MaterialTheme.typography.titleLarge)},
            text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                Text(unit+" · Loom "+(chosen?.loomNumber?:"—"))
                Text("Beam "+(beam?.beamNumber?:"—")+" · Cut "+target.cutNumber)
                Text("TAKA number: "+takaNumber.trim(),fontWeight=FontWeight.SemiBold)
                Text(meters+" m  ·  "+weight+" kg",fontWeight=FontWeight.SemiBold)
                Text("Production date: "+businessDateLabel(productionDay),
                    style=MaterialTheme.typography.bodySmall,
                    color=LoomFlowTheme.colors.onSurfaceVariant)
            }},
            confirmButton={
                Button(
                    enabled=!saving,
                    onClick={
                        val id=target.id
                        val cut=target.cutNumber
                        val beamNo=beam?.beamNumber.orEmpty()
                        if(!saving&&m!=null&&w!=null){
                            val numberToSave = takaNumber.trim()
                            val dateToSave = productionDay
                            saving=true
                            showConfirmation=false
                            viewModel.saveBusinessTaka(
                                takaId = id,
                                meter = m, weight = w,
                                productionDate = dateToSave,
                                customTakaNumber = numberToSave,
                                onSaved={
                                    saving=false
                                    meters=""
                                    weight=""
                                    saveError=""
                                    success = "TAKA " + numberToSave + " · Beam " + beamNo +
                                        " · Cut " + cut + " · " + businessDateLabel(dateToSave)
                                },
                                onError={message->saving=false;saveError=message}
                            )
                        }
                    }
                ){Text("Save TAKA")}
            },
            dismissButton={TextButton(onClick={showConfirmation=false}){Text("Cancel")}}
        )
    }
}

internal fun businessPrefixValidation(prefix: String): String? =
    if (prefix.isBlank() || prefix.matches(Regex("[A-Z0-9]{1,12}"))) null
    else "Use 1–12 letters or digits, without spaces"

@Composable
fun BusinessPrefixesPage(
    viewModel: TextileViewModel,
    onBack: () -> Unit
) {
    val looms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val types by viewModel.allBeamTypes.collectAsStateWithLifecycle()
    val prefixes by viewModel.allPrefixes.collectAsStateWithLifecycle()
    val units=remember(looms){looms.map{it.unitId}.distinct().sorted()}
    val qualities=remember(types){types.map{it.name}.sorted()}
    var unit by rememberSaveable{mutableStateOf("")}
    var quality by rememberSaveable{mutableStateOf("")}
    var prefix by rememberSaveable{mutableStateOf("")}
    var saving by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf("")}
    var success by remember{mutableStateOf("")}
    LaunchedEffect(units){if(unit !in units)unit=units.firstOrNull().orEmpty()}
    LaunchedEffect(qualities){if(quality !in qualities)quality=qualities.firstOrNull().orEmpty()}
    LaunchedEffect(unit, quality, prefixes) {
        prefix = prefixes.firstOrNull {
            it.unitId == unit && it.fabricType == quality
        }?.prefix.orEmpty()
    }
    val prefixError = businessPrefixValidation(prefix)
    val validPrefix = prefix.isNotBlank() && prefixError == null

    BusinessPage("TAKA Prefixes", "Unit and fabric numbering",
        action="Back",onAction=onBack){
        item(key="prefix-info"){
            BusinessCard{
                Text("Each unit and quality can have its own automatic TAKA prefix.",
                    style=MaterialTheme.typography.bodyMedium)
                Text("Example: COT produces COT-0001, COT-0002...",
                    style=MaterialTheme.typography.bodySmall,
                    color=LoomFlowTheme.colors.onSurfaceVariant)
            }
        }
        if(units.isEmpty()||qualities.isEmpty()){
            item(key="prefix-unavailable"){
                BusinessEmpty("Factory masters required",
                    "Create a loom unit and a beam quality in Factory Setup first.")
            }
        }else{
            item(key="prefix-form"){
                BusinessSection("Set a prefix")
                BusinessCard{
                    Text("Unit",style=MaterialTheme.typography.labelLarge)
                    BusinessFilters(units,unit){unit=it;success="";error=""}
                    Text("Fabric quality",style=MaterialTheme.typography.labelLarge)
                    BusinessFilters(qualities,quality){quality=it;success="";error=""}
                    BusinessInput("Prefix (letters and digits)",prefix,{
                        prefix=it.uppercase(Locale.ROOT)
                        error="";success=""
                    },enabled=!saving,isError=prefixError!=null,hint=prefixError)
                    Text("Existing prefixes are shown when you select a saved unit and quality.",
                        style=MaterialTheme.typography.bodySmall,
                        color=LoomFlowTheme.colors.onSurfaceVariant)
                    if(error.isNotBlank())Text(error,color=LoomFlowTheme.colors.error,
                        style=MaterialTheme.typography.bodySmall)
                    if(success.isNotBlank())Text(success,color=LoomFlowTheme.colors.success,
                        style=MaterialTheme.typography.bodySmall)
                    Button(
                        enabled=!saving&&unit.isNotBlank()&&quality.isNotBlank()&&validPrefix,
                        onClick={
                            saving=true
                            viewModel.saveBusinessPrefix(unit,quality,prefix,
                                onSaved={saving=false;success="Prefix saved for "+unit+" / "+quality},
                                onError={msg->saving=false;error=msg})
                        },
                        modifier=Modifier.fillMaxWidth().height(50.dp),
                        shape=RoundedCornerShape(10.dp)
                    ){Text(if(saving)"Saving..." else "Save prefix")}
                }
            }
        }
        item(key="saved-heading"){
            BusinessSection("Saved prefixes",prefixes.size.toString())
        }
        if(prefixes.isEmpty())item{BusinessEmpty("No prefixes saved",
            "Add a unit and quality prefix above.")}
        items(prefixes,key={it.unitId+"_"+it.fabricType}){p->
            BusinessCard{
                BusinessRow(p.unitId+" · "+p.fabricType,
                    "Automatic TAKA numbering",status=p.prefix,
                    statusColor=LoomFlowTheme.colors.primary)
            }
        }
    }
}
