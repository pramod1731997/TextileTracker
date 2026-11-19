package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class TextileViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: TextileRepository
    private val prefs = application.getSharedPreferences("textile_prefs", Context.MODE_PRIVATE)
    private val _isFirstTimeUser = MutableStateFlow(prefs.getBoolean("is_first_time_user", true))
    val isFirstTimeUser: StateFlow<Boolean> = _isFirstTimeUser.asStateFlow()

    private var backupBeforeTutorialJson: String? = null

    private suspend fun backupCurrentData() {
        if (backupBeforeTutorialJson == null) {
            backupBeforeTutorialJson = exportBackupJson()
        }
    }

    fun restoreOriginalData() {
        val backup = backupBeforeTutorialJson
        if (backup != null) {
            restoreBackupJson(
                backup,
                onSuccess = { backupBeforeTutorialJson = null },
                onError = { error -> _operationErrors.tryEmit("Tutorial data restore failed: $error") }
            )
        }
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean("is_first_time_user", false).apply()
        _isFirstTimeUser.value = false
        restoreOriginalData()
    }

    fun resetOnboarding() {
        prefs.edit().putBoolean("is_first_time_user", true).apply()
        _isFirstTimeUser.value = true
        backupBeforeTutorialJson = null
    }

    fun loadTutorialDemoData() {
        launchLocalChange {
            // The Room snapshot must finish before adding tutorial records.
            backupCurrentData()
            val monthStr = getAppCurrentMonthStr()
            
            // 1. Insert Locations
            repository.insertWarehouseLocation(WarehouseLocation("Main Warp Warehouse"))
            repository.insertWarehouseLocation(WarehouseLocation("Weaving Hall Transit Rack"))
            
            // 2. Insert Beam Types
            repository.insertBeamType(BeamTypeConfig("Cotton Filament 40s", "Premium Cotton Warp", ends = 4800, defaultCuts = 9, operatorRate = 120.0))
            repository.insertBeamType(BeamTypeConfig("Viscose Royal 60s", "High-End Royal Viscose", ends = 5200, defaultCuts = 8, operatorRate = 140.0))
            
            // 3. Insert Unit Fabric Prefixes
            repository.insertPrefix(com.example.data.UnitFabricPrefix("Unit 1", "Cotton Filament 40s", "DEMO-COT"))
            repository.insertPrefix(com.example.data.UnitFabricPrefix("Unit 2", "Viscose Royal 60s", "DEMO-VIS"))
            
            // 4. Insert Warping Machines
            repository.insertMachine(WarpingMachine("SuperWarp-01", 1000, 1999, "Ramesh Kumar"))
            repository.insertMachine(WarpingMachine("SpeedWarp-02", 2000, 2999, "Suresh Patel"))
            
            // 5. Insert Powerlooms (make sure Loom 1 & 2 in Unit 1 and 2 exist)
            repository.insertPowerloom(Powerloom("Unit 1-1", "Unit 1", "1"))
            repository.insertPowerloom(Powerloom("Unit 1-2", "Unit 1", "2"))
            repository.insertPowerloom(Powerloom("Unit 2-1", "Unit 2", "1"))
            
            // 6. Create Demo Beam 1 (Stored in warehouse ready to be mounted)
            val beam1Id = "DEMO-B1_$monthStr"
            if (repository.getBeamById(beam1Id) == null) {
                val beam1 = Beam(
                    id = beam1Id,
                    beamNumber = "DEMO-B1",
                    warpingMachineId = "SuperWarp-01",
                    beamType = "Cotton Filament 40s",
                    status = "WAREHOUSE",
                    warehouseLocation = "Main Warp Warehouse",
                    unitId = "Unit 1",
                    dateString = monthStr,
                    totalCuts = 9,
                    ends = 4800,
                    operatorRate = 120.0,
                    createdTime = System.currentTimeMillis() - 3600000L
                )
                repository.createBeam(beam1)
            }
        }
    }

    fun mountDemoBeamForTutorial() {
        launchLocalChange {
            val monthStr = getAppCurrentMonthStr()
            val beamId = "DEMO-B1_$monthStr"
            repository.placeBeamOnLoom(beamId, "Unit 1", "1", "Ramesh Kumar")
        }
    }

    fun registerDemoTakaForTutorial() {
        launchLocalChange {
            val monthStr = getAppCurrentMonthStr()
            val beamId = "DEMO-B1_$monthStr"
            val beamTakas = repository.getTakasForBeam(beamId).firstOrNull() ?: emptyList()
            val remainingTaka = beamTakas.find { it.status == "REMAINING" }
            if (remainingTaka != null) {
                repository.updateTakaOutput(
                    takaId = remainingTaka.id,
                    meter = 102.5,
                    weight = 12.3,
                    status = "PRODUCED",
                    updateTime = System.currentTimeMillis()
                )
            }
        }
    }

    private fun getAppCurrentMonthStr(): String {
        val cal = java.util.Calendar.getInstance()
        return "%02d-%04d".format(cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.YEAR))
    }

    // Repository errors must be visible to operators rather than crash a UI coroutine.
    private val _operationErrors = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val operationErrors: SharedFlow<String> = _operationErrors.asSharedFlow()

    // Local Room writes only; future AWS sync will have a separate implementation.
    private fun launchLocalChange(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("TextileViewModel", "Local database operation rejected", e)
                val reason = if (e is IllegalStateException || e is IllegalArgumentException) {
                    e.message ?: "Cannot complete this operation."
                } else {
                    "Unable to save data. Please check the entry and try again."
                }
                _operationErrors.emit(reason)
            }
        }
    }

    init {
        val database = AppDatabase.getDatabase(application)
        repository = TextileRepository(database)
        // Clear obsolete cloud configuration from earlier installations; Room data is preserved.
        application.deleteSharedPreferences("supabase_prefs")
        prefs.edit().remove("supabase_auto_sync").apply()
        viewModelScope.launch {
            repository.prepopulateIfEmpty()
        }
    }

    // --- State Flows ---
    val allMachines: StateFlow<List<WarpingMachine>> = repository.allMachines
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allPowerlooms: StateFlow<List<Powerloom>> = repository.allPowerlooms
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allBeams: StateFlow<List<Beam>> = repository.allBeams
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allTakas: StateFlow<List<Taka>> = repository.allTakas
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Keep optional full history subscriptions dormant unless a consumer needs them.
    // Trace itself uses bounded SQL queries below.
    val allMovements: StateFlow<List<BeamMovement>> = repository.allMovements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTakaAudits: StateFlow<List<TakaAudit>> = repository.allAudits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private data class TraceRequest(
        val section: String,
        val needle: String,
        val dayStart: Long,
        val dayEnd: Long
    )

    private val requestedTrace = MutableStateFlow(TraceRequest("Daily", "", 0L, 0L))
    // Debounce user typing and cancel obsolete Room queries automatically.
    private val activeTrace = requestedTrace
        .debounce(200)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), requestedTrace.value)

    fun setTraceRequest(section: String, search: String, dayStart: Long, dayEnd: Long) {
        val next = TraceRequest(section, search.trim(), dayStart, dayEnd)
        if (requestedTrace.value != next) requestedTrace.value = next
    }

    val traceDaily: StateFlow<List<Taka>> = activeTrace
        .flatMapLatest { req ->
            if (req.section == "Daily" && req.dayEnd > req.dayStart)
                repository.observeProducedOnDay(req.dayStart, req.dayEnd, req.needle)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val traceMovements: StateFlow<List<BeamMovement>> = activeTrace
        .flatMapLatest { req ->
            if (req.section == "Movements" || (req.section == "Search" && req.needle.length >= 2))
                repository.searchRecentMovements(req.needle)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val traceCorrections: StateFlow<List<TakaAudit>> = activeTrace
        .flatMapLatest { req ->
            if (req.section == "Corrections" || (req.section == "Search" && req.needle.length >= 2))
                repository.searchRecentAudits(req.needle)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val traceSearchBeams: StateFlow<List<Beam>> = activeTrace
        .flatMapLatest { req ->
            if (req.section == "Search" && req.needle.length >= 2)
                repository.searchBeams(req.needle)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val traceSearchTakas: StateFlow<List<Taka>> = activeTrace
        .flatMapLatest { req ->
            if (req.section == "Search" && req.needle.length >= 2)
                repository.searchTakas(req.needle)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val traceSearchLooms: StateFlow<List<Powerloom>> = activeTrace
        .flatMapLatest { req ->
            if (req.section == "Search" && req.needle.length >= 2)
                repository.searchLooms(req.needle)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val traceSearchMachines: StateFlow<List<WarpingMachine>> = activeTrace
        .flatMapLatest { req ->
            if (req.section == "Search" && req.needle.length >= 2)
                repository.searchMachines(req.needle)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWarehouseLocations: StateFlow<List<WarehouseLocation>> = repository.allWarehouseLocations
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allBeamTypes: StateFlow<List<BeamTypeConfig>> = repository.allBeamTypes
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allPrefixes: StateFlow<List<com.example.data.UnitFabricPrefix>> = repository.allPrefixes
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allGalaRates: StateFlow<List<GalaRateConfig>> = repository.allGalaRates
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allHamalWorkers: StateFlow<List<HamalWorker>> = repository.allHamalWorkers
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val knownHamals: StateFlow<List<String>> = combine(allHamalWorkers, allBeams) { workers, beams ->
        val seen = LinkedHashMap<String, String>()
        (workers.map { it.name } + beams.mapNotNull { it.transportedBy })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { name ->
                val key = name.lowercase()
                if (!seen.containsKey(key)) seen[key] = name
            }
        seen.values.sortedBy { it.lowercase() }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val knownGalaNames: StateFlow<List<String>> = combine(allPowerlooms, allGalaRates) { looms, rates ->
        val seen = LinkedHashMap<String, String>()
        (looms.map { it.unitId } + rates.map { it.galaName })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { gala ->
                val key = gala.lowercase()
                if (!seen.containsKey(key)) seen[key] = gala
            }
        seen.values.toList()
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Derived & Helper Reactive States ---

    // Map of Beam ID -> list of its cuts
    val beamTakasMap: StateFlow<Map<String, List<Taka>>> = allTakas
        .map { takas -> takas.groupBy { it.beamId } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Map of Powerloom ID -> remaining TAKAs (cuts) count on it
    val loomRemainingTakaCounts: StateFlow<Map<String, Int>> = combine(
        allPowerlooms,
        beamTakasMap
    ) { looms, takasMap ->
        looms.associate { loom ->
            val activeBeamId = loom.activeBeamId
            val remainingCount = if (activeBeamId != null) {
                takasMap[activeBeamId]?.count { it.status == "REMAINING" } ?: 9
            } else {
                0
            }
            loom.id to remainingCount
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Map of Unit ID -> total remaining TAKAs on that Unit's looms + stored unplaced beams in it
    val unitTakaCounts: StateFlow<Map<String, Int>> = combine(
        allPowerlooms,
        loomRemainingTakaCounts,
        allBeams,
        beamTakasMap
    ) { looms, remainingOnLooms, beams, takasMap ->
        val unitIds = looms.map { it.unitId }.distinct()
        val countsMap = unitIds.associateWith { 0 }.toMutableMap()

        // 1. Add remaining on active looms
        looms.forEach { loom ->
            val countOnLoom = remainingOnLooms[loom.id] ?: 0
            val unit = loom.unitId
            countsMap[unit] = (countsMap[unit] ?: 0) + countOnLoom
        }

        // 2. Add remaining from unplaced beams stored/assigned within each unit
        beams.forEach { beam ->
            if (beam.status == "CREATED" || beam.status == "WAREHOUSE") {
                val targetUnit = beam.warehouseLocation ?: beam.unitId
                if (targetUnit != null && countsMap.containsKey(targetUnit)) {
                    val remainingCuts = takasMap[beam.id]?.count { it.status == "REMAINING" } ?: beam.totalCuts
                    countsMap[targetUnit] = (countsMap[targetUnit] ?: 0) + remainingCuts
                }
            }
        }
        countsMap
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Current warehouse beams (available to be assigned to powerloom)
    val warehouseBeams: StateFlow<List<Beam>> = allBeams
        .map { beams -> beams.filter { it.status == "WAREHOUSE" || it.status == "CREATED" } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- UI Operations & Event Handling ---

    fun addWarpingMachine(id: String, rangeStart: Int, rangeEnd: Int, operatorName: String) {
        launchLocalChange {
            repository.insertMachine(WarpingMachine(id, rangeStart, rangeEnd, operatorName))
        }
    }

    fun getGalaRateForLocation(galaName: String): Double {
        val clean = galaName.trim()
        if (clean.isEmpty()) return 0.0
        return allGalaRates.value.find { it.galaName.trim().equals(clean, ignoreCase = true) }?.hamalRate ?: 0.0
    }

    fun saveGalaRate(galaName: String, hamalRate: Double) {
        val clean = galaName.trim()
        if (clean.isEmpty()) return
        launchLocalChange {
            repository.insertGalaRate(GalaRateConfig(clean, hamalRate.coerceAtLeast(0.0)))
        }
    }

    fun deleteGalaRate(config: GalaRateConfig) {
        launchLocalChange {
            repository.deleteGalaRate(config)
        }
    }

    fun addHamalWorker(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        launchLocalChange {
            repository.insertHamalWorker(HamalWorker(clean))
        }
    }

    fun deleteHamalWorker(worker: HamalWorker) {
        launchLocalChange {
            repository.deleteHamalWorker(worker)
        }
    }

    fun updateBeamOperators(beamId: String, operatorName: String, operatorShares: String?) {
        launchLocalChange {
            repository.updateBeamOperators(beamId, operatorName, operatorShares)
        }
    }

    fun updateBeamHamal(beamId: String, transportedBy: String?, hamalRate: Double, transportTime: Long? = null) {
        launchLocalChange {
            repository.updateBeamHamal(beamId, transportedBy, hamalRate, transportTime)
        }
    }

    fun deleteWarpingMachine(machine: WarpingMachine) {
        launchLocalChange {
            repository.deleteMachine(machine)
        }
    }

    fun addPowerloom(unitId: String, loomNumber: String) {
        launchLocalChange {
            val loomId = "$unitId-$loomNumber"
            repository.insertPowerloom(Powerloom(loomId, unitId, loomNumber))
        }
    }

    fun addPowerloomsBulk(unitId: String, startLoom: Int, endLoom: Int) {
        launchLocalChange {
            val looms = (startLoom..endLoom).map { i ->
                val loomNumber = i.toString()
                Powerloom("$unitId-$loomNumber", unitId, loomNumber)
            }
            repository.insertPowerlooms(looms)
        }
    }

    fun clearPowerloomsForUnit(unitId: String) {
        launchLocalChange {
            repository.deletePowerloomsByUnit(unitId)
        }
    }

    fun deletePowerloom(loom: Powerloom) {
        launchLocalChange {
            repository.deletePowerloom(loom)
        }
    }
    
    fun addWarehouseLocation(name: String) {
        launchLocalChange {
            repository.insertWarehouseLocation(WarehouseLocation(name))
        }
    }
    
    fun deleteWarehouseLocation(location: WarehouseLocation) {
        launchLocalChange {
            repository.deleteWarehouseLocation(location)
        }
    }

    fun addBeamType(name: String, description: String, ends: Int, defaultCuts: Int, operatorRate: Double) {
        launchLocalChange {
            repository.insertBeamType(BeamTypeConfig(name, description, ends, defaultCuts, operatorRate))
        }
    }

    fun deleteBeamType(beamType: BeamTypeConfig) {
        launchLocalChange {
            repository.deleteBeamType(beamType)
        }
    }

    fun createBeam(
        beamNumberStr: String,
        machineId: String,
        beamType: String,
        dateString: String,
        totalCuts: Int,
        ends: Int,
        operatorRate: Double,
        createdTime: Long,
        quantity: Int = 1,
        operatorName: String = "",
        operatorShares: String? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            if (quantity !in 1..1000 || totalCuts !in 1..1000 ||
                ends < 0 || !operatorRate.isFinite() || operatorRate < 0.0
            ) {
                onError("Enter 1-1000 beams, 1-1000 cuts, non-negative ends and a valid operator rate.")
                return@launch
            }
            if (beamNumberStr.isBlank() || beamType.isBlank() || dateString.isBlank() || createdTime <= 0L) {
                onError("Please enter a beam number, type and valid date.")
                return@launch
            }
            // Find machine to validate range
            val machine = allMachines.value.find { it.id == machineId }
            if (machine == null) {
                onError("Select a valid warping machine")
                return@launch
            }

            val resolvedOpName = operatorName.trim().ifBlank { machine.operatorName.trim() }

            // Preserve any prefix while incrementing the final numeric segment.
            val numericMatch = Regex("""\d+""").findAll(beamNumberStr).lastOrNull()
            if (numericMatch == null) {
                onError("Beam number must include digits (e.g. B-1050).")
                return@launch
            }
            val digits = numericMatch.value
            val numValue = digits.toIntOrNull()
            if (numValue == null) {
                onError("Invalid beam number: $digits")
                return@launch
            }

            val maxNumValue = numValue.toLong() + quantity - 1L
            if (numValue !in machine.rangeStart..machine.rangeEnd) {
                onError("Starting Beam number $numValue is out of the machine's range (${machine.rangeStart} to ${machine.rangeEnd})")
                return@launch
            }
            if (maxNumValue !in machine.rangeStart.toLong()..machine.rangeEnd.toLong()) {
                onError("Highest Beam number in sequence ($maxNumValue) is out of the machine's range (${machine.rangeStart} to ${machine.rangeEnd})")
                return@launch
            }

            // Generate beams to be created
            val beamsToCreate = mutableListOf<Beam>()
            val existingBeams = mutableListOf<String>()

            for (i in 0 until quantity) {
                val currentNumVal = numValue + i
                val formattedNumStr = currentNumVal.toString().padStart(digits.length, '0')
                val currentBeamNumber = beamNumberStr.replaceRange(numericMatch.range, formattedNumStr)
                val internalBeamId = "${currentBeamNumber}_${dateString}"

                val existing = repository.getBeamById(internalBeamId)
                if (existing != null) {
                    existingBeams.add(currentBeamNumber)
                } else {
                    beamsToCreate.add(
                        Beam(
                            id = internalBeamId,
                            beamNumber = currentBeamNumber,
                            warpingMachineId = machineId,
                            beamType = beamType,
                            status = "CREATED",
                            dateString = dateString,
                            totalCuts = totalCuts,
                            ends = ends,
                            operatorRate = operatorRate,
                            operatorName = resolvedOpName,
                            operatorShares = operatorShares?.takeIf { it.isNotBlank() },
                            createdTime = createdTime + (i * 1000L) // slightly offset times so they stay ordered
                        )
                    )
                }
            }

            if (existingBeams.isNotEmpty()) {
                onError("Beam(s) ${existingBeams.joinToString(", ")} already exist for month '$dateString'")
                return@launch
            }

            // All or nothing: a conflicting beam may have been added after the UI check.
            try {
                repository.createBeams(beamsToCreate)
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e.message ?: "Unable to create the beams.")
            }
        }
    }

    fun sendBeamToWarehouse(
        beamId: String,
        location: String,
        transportedBy: String?,
        hamalRate: Double? = null
    ) {
        launchLocalChange {
            repository.moveBeamToWarehouse(beamId, location, transportedBy, hamalRate)
        }
    }

    fun placeBeamOnLoom(
        beamId: String,
        unitId: String,
        loomNumber: String,
        transportedBy: String?,
        hamalRate: Double? = null
    ) {
        launchLocalChange {
            repository.placeBeamOnLoom(beamId, unitId, loomNumber, transportedBy, hamalRate)
        }
    }

    fun unmountBeamFromLoom(loomId: String, beamId: String) {
        launchLocalChange {
            repository.unmountBeam(loomId, beamId)
        }
    }

    fun updateTakaProduction(takaId: String, meter: Double, weight: Double, status: String, updateTime: Long, customTakaNumber: String? = null) {
        launchLocalChange {
            repository.updateTakaOutput(takaId, meter, weight, status, updateTime, customTakaNumber)
        }
    }

    /** Quick-entry feedback is emitted only after the repository transaction commits. */
    fun saveBusinessTaka(
        takaId: String,
        meter: Double,
        weight: Double,
        productionDate: Long,
        customTakaNumber: String,
        onSaved: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                require(meter.isFinite() && meter > 0) { "Enter valid meters above zero." }
                require(weight.isFinite() && weight > 0) { "Enter valid weight above zero." }
                val now = System.currentTimeMillis()
                require(businessProductionDateValid(productionDate, now)) {
                    "Choose a valid production date, not a future date."
                }
                val number = customTakaNumber.trim()
                require(number.isNotBlank() && number.length <= 100) {
                    "Enter a TAKA number up to 100 characters."
                }
                repository.updateTakaOutput(
                    takaId = takaId,
                    meter = meter,
                    weight = weight,
                    status = "PRODUCED",
                    updateTime = businessProductionTimestamp(productionDate, now),
                    customTakaNumber = number,
                    requireRemaining = true
                )
                onSaved()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.util.Log.e("TextileViewModel", "Production save failed", failure)
                onError(failure.message ?: "Could not save TAKA.")
            }
        }
    }

    fun generateDefaultTakaNumber(taka: Taka, updateTime: Long): String {
        val beam = allBeams.value.find { it.id == taka.beamId } ?: return ""
        val unitId = beam.unitId ?: "Unit 1"
        val fabricType = beam.beamType

        val configuredPrefix = allPrefixes.value.find {
            it.unitId.trim().equals(unitId.trim(), ignoreCase = true) &&
            it.fabricType.trim().equals(fabricType.trim(), ignoreCase = true)
        }?.prefix?.trim()?.takeIf { it.isNotEmpty() }

        val prefix = configuredPrefix ?: run {
            val uClean = unitId.replace(" ", "")
            val fClean = fabricType.take(4).uppercase()
            "$uClean-$fClean"
        }

        val calTarget = java.util.Calendar.getInstance().apply { timeInMillis = updateTime }
        val targetYear = calTarget.get(java.util.Calendar.YEAR)
        val targetMonth = calTarget.get(java.util.Calendar.MONTH)

        val matchingTakas = allTakas.value.filter { 
            if (it.takaNumber == null || !it.takaNumber.startsWith("$prefix-") || it.updateTime == null) {
                false
            } else {
                val calTaka = java.util.Calendar.getInstance().apply { timeInMillis = it.updateTime }
                calTaka.get(java.util.Calendar.YEAR) == targetYear && calTaka.get(java.util.Calendar.MONTH) == targetMonth
            }
        }
        val highestSeq = matchingTakas.mapNotNull { t ->
            t.takaNumber?.substringAfterLast("-")?.toIntOrNull()
        }.maxOrNull() ?: 0

        val nextSeq = highestSeq + 1
        return "$prefix-${nextSeq.toString().padStart(4, '0')}"
    }

    fun swapCutDetails(beamId: String, cutA: Int, cutB: Int) {
        launchLocalChange {
            repository.swapCutDetails(beamId, cutA, cutB)
        }
    }

    fun deleteBeam(beamId: String) {
        launchLocalChange {
            repository.deleteBeam(beamId)
        }
    }

    fun updateBeamType(beamId: String, newBeamType: String) {
        launchLocalChange {
            val config = allBeamTypes.value.find { it.name == newBeamType }
            val beam = repository.getBeamById(beamId)
            if (beam != null) {
                val updatedBeam = beam.copy(
                    beamType = newBeamType,
                    ends = config?.ends ?: beam.ends,
                    operatorRate = config?.operatorRate ?: beam.operatorRate
                )
                repository.updateBeam(updatedBeam)
            }
        }
    }

    fun savePrefix(unitId: String, fabricType: String, prefix: String) {
        launchLocalChange {
            repository.insertPrefix(com.example.data.UnitFabricPrefix(unitId, fabricType, prefix))
        }
    }

    /** Business Setup uses a commit-aware writer for unit/fabric numbering. */
    fun saveBusinessPrefix(
        unitId: String, fabricType: String, prefix: String,
        onSaved: () -> Unit, onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val cleanUnit = unitId.trim()
                val cleanFabric = fabricType.trim()
                val cleanPrefix = prefix.trim().uppercase(java.util.Locale.ROOT)
                require(cleanUnit.isNotEmpty() && cleanFabric.isNotEmpty()) { "Select a unit and quality." }
                require(cleanPrefix.matches(Regex("[A-Z0-9]{1,12}"))) {
                    "Use 1–12 letters or digits for the prefix."
                }
                repository.insertPrefix(
                    com.example.data.UnitFabricPrefix(cleanUnit, cleanFabric, cleanPrefix)
                )
                onSaved()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                onError(failure.message ?: "Could not save numbering prefix.")
            }
        }
    }

    // --- Clean JSON-Based Data Backup & Recovery Support ---

    suspend fun exportBackupJson(): String = withContext(Dispatchers.Default) {
        val snapshot = repository.readBackupSnapshot()
        val root = org.json.JSONObject()
        root.put("backup_format_version", 3)
        root.put("room_schema_version", 9)
        root.put("exported_at", System.currentTimeMillis())
        
        // 1. Warehouse Locations
        val locationsArray = org.json.JSONArray()
        snapshot.locations.forEach { loc ->
            val obj = org.json.JSONObject()
            obj.put("name", loc.name)
            locationsArray.put(obj)
        }
        root.put("warehouse_locations", locationsArray)

        // 2. Warping Machines
        val machinesArray = org.json.JSONArray()
        snapshot.machines.forEach { m ->
            val obj = org.json.JSONObject()
            obj.put("id", m.id)
            obj.put("rangeStart", m.rangeStart)
            obj.put("rangeEnd", m.rangeEnd)
            obj.put("operatorName", m.operatorName)
            machinesArray.put(obj)
        }
        root.put("warping_machines", machinesArray)

        // 3. Powerlooms
        val loomsArray = org.json.JSONArray()
        snapshot.looms.forEach { l ->
            val obj = org.json.JSONObject()
            obj.put("id", l.id)
            obj.put("unitId", l.unitId)
            obj.put("loomNumber", l.loomNumber)
            obj.put("activeBeamId", l.activeBeamId ?: org.json.JSONObject.NULL)
            loomsArray.put(obj)
        }
        root.put("powerlooms", loomsArray)

        // 4. Beams
        val beamsArray = org.json.JSONArray()
        snapshot.beams.forEach { b ->
            val obj = org.json.JSONObject()
            obj.put("id", b.id)
            obj.put("beamNumber", b.beamNumber)
            obj.put("warpingMachineId", b.warpingMachineId)
            obj.put("beamType", b.beamType)
            obj.put("status", b.status)
            obj.put("warehouseLocation", b.warehouseLocation ?: org.json.JSONObject.NULL)
            obj.put("unitId", b.unitId ?: org.json.JSONObject.NULL)
            obj.put("loomNumber", b.loomNumber ?: org.json.JSONObject.NULL)
            obj.put("dateString", b.dateString)
            obj.put("totalCuts", b.totalCuts)
            obj.put("ends", b.ends)
            obj.put("operatorRate", b.operatorRate)
            obj.put("operatorName", b.operatorName)
            obj.put("operatorShares", b.operatorShares ?: org.json.JSONObject.NULL)
            obj.put("transportedBy", b.transportedBy ?: org.json.JSONObject.NULL)
            obj.put("hamalRate", b.hamalRate)
            obj.put("createdTime", b.createdTime)
            obj.put("placementTime", b.placementTime ?: org.json.JSONObject.NULL)
            obj.put("completionTime", b.completionTime ?: org.json.JSONObject.NULL)
            obj.put("transportTime", b.transportTime ?: org.json.JSONObject.NULL)
            beamsArray.put(obj)
        }
        root.put("beams", beamsArray)

        // 5. Beam types
        val beamTypesArray = org.json.JSONArray()
        snapshot.beamTypes.forEach { bt ->
            val obj = org.json.JSONObject()
            obj.put("name", bt.name)
            obj.put("description", bt.description)
            obj.put("ends", bt.ends)
            obj.put("defaultCuts", bt.defaultCuts)
            obj.put("operatorRate", bt.operatorRate)
            beamTypesArray.put(obj)
        }
        root.put("beam_types", beamTypesArray)

        // 6. Takas
        val takasArray = org.json.JSONArray()
        snapshot.takas.forEach { t ->
            val obj = org.json.JSONObject()
            obj.put("id", t.id)
            obj.put("beamId", t.beamId)
            obj.put("cutNumber", t.cutNumber)
            obj.put("status", t.status)
            obj.put("meter", t.meter)
            obj.put("weight", t.weight)
            obj.put("averageWeight", t.averageWeight)
            obj.put("updateTime", t.updateTime ?: org.json.JSONObject.NULL)
            obj.put("takaNumber", t.takaNumber ?: org.json.JSONObject.NULL)
            takasArray.put(obj)
        }
        root.put("takas", takasArray)

        // 7. Unit Prefixes
        val prefixesArray = org.json.JSONArray()
        snapshot.prefixes.forEach { p ->
            val obj = org.json.JSONObject()
            obj.put("unitId", p.unitId)
            obj.put("fabricType", p.fabricType)
            obj.put("prefix", p.prefix)
            prefixesArray.put(obj)
        }
        root.put("prefixes", prefixesArray)

        // 8. Gala Rates
        val galaRatesArray = org.json.JSONArray()
        snapshot.galaRates.forEach { g ->
            val obj = org.json.JSONObject()
            obj.put("galaName", g.galaName)
            obj.put("hamalRate", g.hamalRate)
            galaRatesArray.put(obj)
        }
        root.put("gala_rates", galaRatesArray)

        // 9. Hamal Workers
        val hamalWorkersArray = org.json.JSONArray()
        snapshot.hamalWorkers.forEach { h ->
            val obj = org.json.JSONObject()
            obj.put("name", h.name)
            hamalWorkersArray.put(obj)
        }
        root.put("hamal_workers", hamalWorkersArray)

        // 10. Beam movements, including baseline records and deleted beams' histories
        val movementsArray = org.json.JSONArray()
        snapshot.movements.forEach { m ->
            movementsArray.put(org.json.JSONObject().apply {
                put("id", m.id)
                put("beamId", m.beamId)
                put("beamNumber", m.beamNumber)
                put("action", m.action)
                put("fromLocation", m.fromLocation ?: org.json.JSONObject.NULL)
                put("toLocation", m.toLocation ?: org.json.JSONObject.NULL)
                put("handledBy", m.handledBy ?: org.json.JSONObject.NULL)
                put("occurredAt", m.occurredAt)
                put("notes", m.notes ?: org.json.JSONObject.NULL)
            })
        }
        root.put("beam_movements", movementsArray)

        // 11. Append-only before/after correction audit
        val auditsArray = org.json.JSONArray()
        snapshot.audits.forEach { a ->
            auditsArray.put(org.json.JSONObject().apply {
                put("id", a.id)
                put("beamId", a.beamId)
                put("takaId", a.takaId)
                put("cutNumber", a.cutNumber)
                put("action", a.action)
                put("oldStatus", a.oldStatus)
                put("newStatus", a.newStatus)
                put("oldMeter", a.oldMeter)
                put("newMeter", a.newMeter)
                put("oldWeight", a.oldWeight)
                put("newWeight", a.newWeight)
                put("oldTakaNumber", a.oldTakaNumber ?: org.json.JSONObject.NULL)
                put("newTakaNumber", a.newTakaNumber ?: org.json.JSONObject.NULL)
                put("changedAt", a.changedAt)
                put("details", a.details ?: org.json.JSONObject.NULL)
            })
        }
        root.put("taka_audit", auditsArray)

        root.toString(4)
    }

    fun restoreBackupJson(jsonString: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val parsed = withContext(Dispatchers.Default) {
                    val root = org.json.JSONObject(jsonString)
                    val requiredTables = listOf(
                        "warehouse_locations", "warping_machines", "powerlooms",
                        "beams", "beam_types", "takas", "prefixes",
                        "gala_rates", "hamal_workers"
                    )
                    val formatVersion = root.optInt("backup_format_version", 1)
                    require(formatVersion in 1..3) {
                        "Unsupported backup format version $formatVersion."
                    }
                    val historyTables = listOf("beam_movements", "taka_audit")
                    val expectedTables = if (formatVersion >= 3) {
                        requiredTables + historyTables
                    } else {
                        requiredTables
                    }
                    expectedTables.forEach { table ->
                        require(root.optJSONArray(table) != null) {
                            "Backup is incomplete: missing or invalid table '$table'."
                        }
                    }
                    val locationsList = mutableListOf<WarehouseLocation>()
                    val machinesList = mutableListOf<WarpingMachine>()
                    val loomsList = mutableListOf<Powerloom>()
                    val beamsList = mutableListOf<Beam>()
                    val beamTypesList = mutableListOf<BeamTypeConfig>()
                    val takasList = mutableListOf<Taka>()

                    if (root.has("warehouse_locations")) {
                        val array = root.getJSONArray("warehouse_locations")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val nameValue = obj.optString("name", "").trim()
                            if (nameValue.isNotEmpty()) {
                                locationsList.add(WarehouseLocation(nameValue))
                            }
                        }
                    }

                    if (root.has("warping_machines")) {
                        val array = root.getJSONArray("warping_machines")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val machId = obj.optString("id", "").trim()
                            if (machId.isNotEmpty()) {
                                machinesList.add(
                                    WarpingMachine(
                                        id = machId,
                                        rangeStart = obj.optInt("rangeStart", 0),
                                        rangeEnd = obj.optInt("rangeEnd", 9999),
                                        operatorName = obj.optString("operatorName", "")
                                    )
                                )
                            }
                        }
                    }

                    if (root.has("powerlooms")) {
                        val array = root.getJSONArray("powerlooms")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val loomId = obj.optString("id", "").trim()
                            if (loomId.isNotEmpty()) {
                                loomsList.add(
                                    Powerloom(
                                        id = loomId,
                                        unitId = obj.optString("unitId", "Unit 1"),
                                        loomNumber = obj.optString("loomNumber", ""),
                                        activeBeamId = if (obj.isNull("activeBeamId")) null else obj.optString("activeBeamId", "").trim().takeIf { it.isNotEmpty() }
                                    )
                                )
                            }
                        }
                    }

                    if (root.has("beams")) {
                        val array = root.getJSONArray("beams")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val beamId = obj.optString("id", "").trim()
                            if (beamId.isNotEmpty()) {
                                beamsList.add(
                                    Beam(
                                        id = beamId,
                                        beamNumber = obj.optString("beamNumber", ""),
                                        warpingMachineId = obj.optString("warpingMachineId", ""),
                                        beamType = obj.optString("beamType", "Cotton"),
                                        status = obj.optString("status", "CREATED"),
                                        warehouseLocation = if (obj.isNull("warehouseLocation")) null else obj.optString("warehouseLocation", "").trim().takeIf { it.isNotEmpty() },
                                        unitId = if (obj.isNull("unitId")) null else obj.optString("unitId", "").trim().takeIf { it.isNotEmpty() },
                                        loomNumber = if (obj.isNull("loomNumber")) null else obj.optString("loomNumber", "").trim().takeIf { it.isNotEmpty() },
                                        dateString = obj.optString("dateString", ""),
                                        totalCuts = obj.optInt("totalCuts", 9),
                                        ends = obj.optInt("ends", 0),
                                        operatorRate = obj.optDouble("operatorRate", 0.0),
                                        operatorName = obj.optString("operatorName", ""),
                                        operatorShares = if (obj.has("operatorShares") && !obj.isNull("operatorShares")) obj.optString("operatorShares", "").trim().takeIf { it.isNotEmpty() } else null,
                                        transportedBy = if (obj.isNull("transportedBy")) null else obj.optString("transportedBy", "").trim().takeIf { it.isNotEmpty() },
                                        hamalRate = obj.optDouble("hamalRate", 0.0),
                                        createdTime = obj.optLong("createdTime", System.currentTimeMillis()),
                                        placementTime = if (obj.isNull("placementTime") || !obj.has("placementTime")) null else obj.optLong("placementTime"),
                                        completionTime = if (obj.isNull("completionTime") || !obj.has("completionTime")) null else obj.optLong("completionTime"),
                                        transportTime = if (obj.isNull("transportTime") || !obj.has("transportTime")) null else obj.optLong("transportTime")
                                    )
                                )
                            }
                        }
                    }

                    if (root.has("beam_types")) {
                        val array = root.getJSONArray("beam_types")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val nameValue = obj.optString("name", "").trim()
                            if (nameValue.isNotEmpty()) {
                                beamTypesList.add(
                                    BeamTypeConfig(
                                        name = nameValue,
                                        description = obj.optString("description", ""),
                                        ends = obj.optInt("ends", 0),
                                        defaultCuts = obj.optInt("defaultCuts", 9),
                                        operatorRate = obj.optDouble("operatorRate", 0.0)
                                    )
                                )
                            }
                        }
                    }

                    if (root.has("takas")) {
                        val array = root.getJSONArray("takas")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val takaId = obj.optString("id", "").trim()
                            if (takaId.isNotEmpty()) {
                                takasList.add(
                                    Taka(
                                        id = takaId,
                                        beamId = obj.optString("beamId", ""),
                                        cutNumber = obj.optInt("cutNumber", 0),
                                        status = obj.optString("status", "REMAINING"),
                                        meter = obj.optDouble("meter", 0.0),
                                        weight = obj.optDouble("weight", 0.0),
                                        averageWeight = obj.optDouble("averageWeight", 0.0),
                                        updateTime = if (obj.isNull("updateTime") || !obj.has("updateTime")) null else obj.optLong("updateTime"),
                                        takaNumber = if (obj.has("takaNumber") && !obj.isNull("takaNumber")) obj.optString("takaNumber", "").trim().takeIf { it.isNotEmpty() } else null
                                    )
                                )
                            }
                        }
                    }

                    val prefixesList = mutableListOf<com.example.data.UnitFabricPrefix>()
                    if (root.has("prefixes")) {
                        val array = root.getJSONArray("prefixes")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val unitIdVal = obj.optString("unitId", "").trim()
                            val fabricTypeVal = obj.optString("fabricType", "").trim()
                            if (unitIdVal.isNotEmpty() && fabricTypeVal.isNotEmpty()) {
                                prefixesList.add(
                                    com.example.data.UnitFabricPrefix(
                                        unitId = unitIdVal,
                                        fabricType = fabricTypeVal,
                                        prefix = obj.optString("prefix", "")
                                    )
                                )
                            }
                        }
                    }

                    val galaRatesList = mutableListOf<GalaRateConfig>()
                    if (root.has("gala_rates")) {
                        val array = root.getJSONArray("gala_rates")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val galaNameVal = obj.optString("galaName", "").trim()
                            if (galaNameVal.isNotEmpty()) {
                                galaRatesList.add(
                                    GalaRateConfig(
                                        galaName = galaNameVal,
                                        hamalRate = obj.optDouble("hamalRate", 0.0)
                                    )
                                )
                            }
                        }
                    }

                    val hamalWorkersList = mutableListOf<HamalWorker>()
                    if (root.has("hamal_workers")) {
                        val array = root.getJSONArray("hamal_workers")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val nameVal = obj.optString("name", "").trim()
                            if (nameVal.isNotEmpty()) {
                                hamalWorkersList.add(HamalWorker(name = nameVal))
                            }
                        }
                    }

                    val movementsList = mutableListOf<BeamMovement>()
                    root.optJSONArray("beam_movements")?.let { array ->
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            movementsList.add(
                                BeamMovement(
                                    id = obj.getLong("id"),
                                    beamId = obj.getString("beamId"),
                                    beamNumber = obj.getString("beamNumber"),
                                    action = obj.getString("action"),
                                    fromLocation = obj.optString("fromLocation", "").takeIf {
                                        !obj.isNull("fromLocation") && it.isNotBlank()
                                    },
                                    toLocation = obj.optString("toLocation", "").takeIf {
                                        !obj.isNull("toLocation") && it.isNotBlank()
                                    },
                                    handledBy = obj.optString("handledBy", "").takeIf {
                                        !obj.isNull("handledBy") && it.isNotBlank()
                                    },
                                    occurredAt = obj.getLong("occurredAt"),
                                    notes = obj.optString("notes", "").takeIf {
                                        !obj.isNull("notes") && it.isNotBlank()
                                    }
                                )
                            )
                        }
                    }

                    val auditList = mutableListOf<TakaAudit>()
                    root.optJSONArray("taka_audit")?.let { array ->
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            auditList.add(
                                TakaAudit(
                                    id = obj.getLong("id"),
                                    beamId = obj.getString("beamId"),
                                    takaId = obj.getString("takaId"),
                                    cutNumber = obj.getInt("cutNumber"),
                                    action = obj.getString("action"),
                                    oldStatus = obj.getString("oldStatus"),
                                    newStatus = obj.getString("newStatus"),
                                    oldMeter = obj.getDouble("oldMeter"),
                                    newMeter = obj.getDouble("newMeter"),
                                    oldWeight = obj.getDouble("oldWeight"),
                                    newWeight = obj.getDouble("newWeight"),
                                    oldTakaNumber = obj.optString("oldTakaNumber", "").takeIf {
                                        !obj.isNull("oldTakaNumber") && it.isNotBlank()
                                    },
                                    newTakaNumber = obj.optString("newTakaNumber", "").takeIf {
                                        !obj.isNull("newTakaNumber") && it.isNotBlank()
                                    },
                                    changedAt = obj.getLong("changedAt"),
                                    details = obj.optString("details", "").takeIf {
                                        !obj.isNull("details") && it.isNotBlank()
                                    }
                                )
                            )
                        }
                    }
                    val decoded = listOf(
                        locationsList, machinesList, loomsList, beamsList,
                        beamTypesList, takasList, prefixesList, galaRatesList,
                        hamalWorkersList, movementsList, auditList
                    )
                    // Never silently drop malformed rows from a backup.
                    expectedTables.forEachIndexed { index, table ->
                        require(decoded[index].size == root.getJSONArray(table).length()) {
                            "Backup '$table' contains a record with a missing or invalid identifier."
                        }
                    }
                    decoded
                }

                @Suppress("UNCHECKED_CAST")
                repository.restoreAllData(
                    parsed[0] as List<WarehouseLocation>,
                    parsed[1] as List<WarpingMachine>,
                    parsed[2] as List<Powerloom>,
                    parsed[3] as List<Beam>,
                    parsed[4] as List<BeamTypeConfig>,
                    parsed[5] as List<Taka>,
                    parsed[6] as List<com.example.data.UnitFabricPrefix>,
                    parsed[7] as List<GalaRateConfig>,
                    parsed[8] as List<HamalWorker>,
                    parsed[9] as List<BeamMovement>,
                    parsed[10] as List<TakaAudit>
                )
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Backup not restored: ${e.localizedMessage ?: "Invalid data or storage error"}")
            }
        }
    }

    // --- Direct Copy-Paste Bulk Import Functions ---

    fun importBulkWarpingBeams(
        rawText: String,
        onComplete: (successCount: Int, failedRows: List<String>) -> Unit
    ) {
        viewModelScope.launch {
            val (successCount, failedRows) = withContext(Dispatchers.Default) {
                var count = 0
                val failed = mutableListOf<String>()
                val lines = rawText.split("\n")
                val separatorRegex = Regex("[\t,;]")

                for (line in lines) {
                    val cleanLine = line.trim()
                    if (cleanLine.isEmpty() || cleanLine.startsWith("Beam Number") || cleanLine.startsWith("BeamNo") || cleanLine.startsWith("#")) {
                        continue // skip empty lines or headers
                    }

                    try {
                        val parts = cleanLine.split(separatorRegex).map { it.trim() }
                        if (parts.isEmpty() || parts[0].isEmpty()) {
                            failed.add("$cleanLine (Empty beam number)")
                            continue
                        }

                        val beamNo = parts[0]

                        val machineId = parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() } ?: run {
                            allMachines.value.firstOrNull()?.id ?: run {
                                repository.insertMachine(WarpingMachine("Machine 1", 1000, 9999, "Auto Gen Operator"))
                                "Machine 1"
                            }
                        }

                        val bType = parts.getOrNull(2)?.trim()?.takeIf { it.isNotEmpty() } ?: run {
                            allBeamTypes.value.firstOrNull()?.name ?: "Cotton Filament"
                        }

                        val parsedDateString = parts.getOrNull(3)?.trim()?.takeIf { it.isNotEmpty() } ?: run {
                            val cal = java.util.Calendar.getInstance()
                            "%02d-%04d".format(cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.YEAR))
                        }
                        val formattedMonth = parseMonthString(parsedDateString)

                        val cuts = parts.getOrNull(4)?.trim()?.toIntOrNull() ?: 9
                        val ends = parts.getOrNull(5)?.trim()?.toIntOrNull() ?: run {
                            allBeamTypes.value.find { it.name == bType }?.ends ?: 4800
                        }
                        val rate = parts.getOrNull(6)?.trim()?.toDoubleOrNull() ?: run {
                            allBeamTypes.value.find { it.name == bType }?.operatorRate ?: 120.0
                        }

                        val internalBeamId = "${beamNo}_$formattedMonth"
                        val existingBeam = repository.getBeamById(internalBeamId)
                        if (existingBeam != null) {
                            val updated = existingBeam.copy(
                                warpingMachineId = machineId,
                                beamType = bType,
                                totalCuts = cuts,
                                ends = ends,
                                operatorRate = rate
                            )
                            repository.updateBeam(updated)
                        } else {
                            val newBeam = Beam(
                                id = internalBeamId,
                                beamNumber = beamNo,
                                warpingMachineId = machineId,
                                beamType = bType,
                                status = "CREATED",
                                dateString = formattedMonth,
                                totalCuts = cuts,
                                ends = ends,
                                operatorRate = rate,
                                createdTime = System.currentTimeMillis()
                            )
                            repository.createBeam(newBeam)
                        }
                        count++
                    } catch (e: Exception) {
                        failed.add("$cleanLine (Error: ${e.localizedMessage})")
                    }
                }
                count to failed
            }
            onComplete(successCount, failedRows)
        }
    }

    fun importBulkWeavingTakas(
        rawText: String,
        onComplete: (successCount: Int, failedRows: List<String>) -> Unit
    ) {
        viewModelScope.launch {
            val (successCount, failedRows) = withContext(Dispatchers.Default) {
                var count = 0
                val failed = mutableListOf<String>()
                val lines = rawText.split("\n")
                val separatorRegex = Regex("[\t,;]")

                for (line in lines) {
                    val cleanLine = line.trim()
                    if (cleanLine.isEmpty() || cleanLine.startsWith("Beam Number") || cleanLine.startsWith("BeamNo") || cleanLine.startsWith("#")) {
                        continue // skip empty lines or header
                    }

                    try {
                        val parts = cleanLine.split(separatorRegex).map { it.trim() }
                        if (parts.size < 4) {
                            failed.add("$cleanLine (Insufficient columns - need Beam, CutNo, Meter, Weight)")
                            continue
                        }

                        val beamNo = parts[0]
                        if (beamNo.isEmpty()) {
                            failed.add("$cleanLine (Empty beam number)")
                            continue
                        }

                        val cutNo = parts[1].toIntOrNull() ?: 1
                        val meter = parts[2].toDoubleOrNull() ?: 0.0
                        val weight = parts[3].toDoubleOrNull() ?: 0.0

                        val rawDate = parts.getOrNull(4)?.trim()?.takeIf { it.isNotEmpty() }
                        val takaMillis = if (rawDate != null) {
                            parseDailyDateToMillis(rawDate)
                        } else {
                            System.currentTimeMillis()
                        }

                        val customTakaNo = parts.getOrNull(5)?.trim()?.takeIf { it.isNotEmpty() }

                        val cal = java.util.Calendar.getInstance().apply { timeInMillis = takaMillis }
                        val monthStr = "%02d-%04d".format(cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.YEAR))

                        val beamId = "${beamNo}_$monthStr"
                        var beam = repository.getBeamById(beamId)

                        if (beam == null) {
                            val defaultMachine = allMachines.value.firstOrNull()?.id ?: run {
                                repository.insertMachine(WarpingMachine("Machine 1", 1000, 9999, "Auto Gen Operator"))
                                "Machine 1"
                            }
                            val defaultType = allBeamTypes.value.firstOrNull()?.name ?: "Cotton Filament"
                            val defaultEnds = allBeamTypes.value.firstOrNull()?.ends ?: 4800
                            val defaultRate = allBeamTypes.value.firstOrNull()?.operatorRate ?: 120.0

                            beam = Beam(
                                id = beamId,
                                beamNumber = beamNo,
                                warpingMachineId = defaultMachine,
                                beamType = defaultType,
                                status = "WAREHOUSE",
                                dateString = monthStr,
                                totalCuts = 9,
                                ends = defaultEnds,
                                operatorRate = defaultRate,
                                createdTime = takaMillis - 86400000L
                            )
                            repository.createBeam(beam)
                        }

                        val beamTakas = repository.getTakasForBeam(beamId).firstOrNull() ?: emptyList()
                        val targetTaka = beamTakas.find { it.cutNumber == cutNo }

                        if (targetTaka != null) {
                            repository.updateTakaOutput(
                                takaId = targetTaka.id,
                                meter = meter,
                                weight = weight,
                                status = "PRODUCED",
                                updateTime = takaMillis,
                                customTakaNumber = customTakaNo
                            )
                            count++
                        } else {
                            failed.add("$cleanLine (Cut $cutNo exceeds total cuts of Beam $beamNo)")
                        }
                    } catch (e: Exception) {
                        failed.add("$cleanLine (Error: ${e.localizedMessage})")
                    }
                }
                count to failed
            }
            onComplete(successCount, failedRows)
        }
    }

    // --- Helper date/month parsers ---
    private fun parseDailyDateToMillis(dateStr: String): Long {
        val clean = dateStr.trim()
        val formats = listOf(
            "dd-MM-yyyy", "dd/MM/yyyy", "yyyy-MM-dd", "yyyy/MM/dd", "dd.MM.yyyy"
        )
        for (f in formats) {
            try {
                val sdf = java.text.SimpleDateFormat(f, java.util.Locale.getDefault())
                sdf.isLenient = false
                val parsed = sdf.parse(clean)
                if (parsed != null) return parsed.time
            } catch (e: Exception) {}
        }
        // Fallback split
        try {
            val parts = clean.split(Regex("[-/.]"))
            if (parts.size >= 3) {
                val d = parts[0].toIntOrNull() ?: 1
                val m = parts[1].toIntOrNull() ?: 1
                val y = parts[2].toIntOrNull() ?: 2026
                val cal = java.util.Calendar.getInstance()
                cal.set(y, m - 1, d, 12, 0, 0)
                return cal.timeInMillis
            }
        } catch (e: Exception) {}
        return System.currentTimeMillis()
    }

    private fun parseMonthString(dateStr: String): String {
        val clean = dateStr.trim()
        val formats = listOf("MM-yyyy", "MM/yyyy", "yyyy-MM", "yyyy/MM")
        for (f in formats) {
            try {
                val sdf = java.text.SimpleDateFormat(f, java.util.Locale.getDefault())
                val date = sdf.parse(clean)
                if (date != null) {
                    return java.text.SimpleDateFormat("MM-yyyy", java.util.Locale.getDefault()).format(date)
                }
            } catch (e: Exception) {}
        }
        // Fallback split
        val parts = clean.split(Regex("[-/.]"))
        if (parts.size >= 2) {
            val p1 = parts[0].trim().toIntOrNull() ?: 1
            val p2 = parts[1].trim().toIntOrNull() ?: 2026
            val month = if (p1 > 12) p2 else p1
            val year = if (p1 > 12) p1 else p2
            return "%02d-%04d".format(month, year)
        }
        val cal = java.util.Calendar.getInstance()
        return "%02d-%04d".format(cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.YEAR))
    }
}
