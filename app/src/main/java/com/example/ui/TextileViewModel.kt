package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TextileViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: TextileRepository
    private val prefs = application.getSharedPreferences("textile_prefs", Context.MODE_PRIVATE)
    private val _isFirstTimeUser = MutableStateFlow(prefs.getBoolean("is_first_time_user", true))
    val isFirstTimeUser: StateFlow<Boolean> = _isFirstTimeUser.asStateFlow()

    private var backupBeforeTutorialJson: String? = null

    fun backupCurrentData() {
        if (backupBeforeTutorialJson == null) {
            backupBeforeTutorialJson = exportBackupJson()
        }
    }

    fun restoreOriginalData() {
        val backup = backupBeforeTutorialJson
        if (backup != null) {
            restoreBackupJson(backup, onSuccess = {}, onError = {})
            backupBeforeTutorialJson = null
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
        backupCurrentData()
        viewModelScope.launch {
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
        viewModelScope.launch {
            val monthStr = getAppCurrentMonthStr()
            val beamId = "DEMO-B1_$monthStr"
            repository.placeBeamOnLoom(beamId, "Unit 1", "1", "Ramesh Kumar")
        }
    }

    fun registerDemoTakaForTutorial() {
        viewModelScope.launch {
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

    val supabaseSyncManager: SupabaseSyncManager

    private val _autoSyncEnabled = MutableStateFlow(false)
    val autoSyncEnabled: StateFlow<Boolean> = _autoSyncEnabled.asStateFlow()

    private val _isSupabaseSyncing = MutableStateFlow(false)
    val isSupabaseSyncing: StateFlow<Boolean> = _isSupabaseSyncing.asStateFlow()

    private val _supabaseSyncProgress = MutableStateFlow<String?>(null)
    val supabaseSyncProgress: StateFlow<String?> = _supabaseSyncProgress.asStateFlow()

    fun setAutoSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("supabase_auto_sync", enabled).apply()
        _autoSyncEnabled.value = enabled
    }

    fun triggerAutoSync() {
        if (_autoSyncEnabled.value && supabaseSyncManager.isConfigured()) {
            viewModelScope.launch {
                try {
                    supabaseSyncManager.pushToSupabase {}
                } catch (e: Exception) {
                    android.util.Log.e("TextileViewModel", "Auto-sync failed", e)
                }
            }
        }
    }

    fun launchWithSync(block: suspend () -> Unit) {
        viewModelScope.launch {
            block()
            triggerAutoSync()
        }
    }

    fun pushToSupabase(onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _isSupabaseSyncing.value = true
            _supabaseSyncProgress.value = "Starting connection..."
            val result = supabaseSyncManager.pushToSupabase { progress ->
                _supabaseSyncProgress.value = progress
            }
            _isSupabaseSyncing.value = false
            _supabaseSyncProgress.value = null
            onComplete(result.first, result.second)
        }
    }

    fun pullFromSupabase(onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _isSupabaseSyncing.value = true
            _supabaseSyncProgress.value = "Downloading data..."
            val result = supabaseSyncManager.pullFromSupabase { progress ->
                _supabaseSyncProgress.value = progress
            }
            _isSupabaseSyncing.value = false
            _supabaseSyncProgress.value = null
            onComplete(result.first, result.second)
        }
    }

    init {
        val database = AppDatabase.getDatabase(application)
        repository = TextileRepository(database)
        supabaseSyncManager = SupabaseSyncManager(repository, application)
        _autoSyncEnabled.value = prefs.getBoolean("supabase_auto_sync", false)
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
        launchWithSync {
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
        launchWithSync {
            repository.insertGalaRate(GalaRateConfig(clean, hamalRate.coerceAtLeast(0.0)))
        }
    }

    fun deleteGalaRate(config: GalaRateConfig) {
        launchWithSync {
            repository.deleteGalaRate(config)
        }
    }

    fun addHamalWorker(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        launchWithSync {
            repository.insertHamalWorker(HamalWorker(clean))
        }
    }

    fun deleteHamalWorker(worker: HamalWorker) {
        launchWithSync {
            repository.deleteHamalWorker(worker)
        }
    }

    fun updateBeamOperators(beamId: String, operatorName: String, operatorShares: String?) {
        launchWithSync {
            repository.updateBeamOperators(beamId, operatorName, operatorShares)
        }
    }

    fun updateBeamHamal(beamId: String, transportedBy: String?, hamalRate: Double, transportTime: Long? = null) {
        launchWithSync {
            repository.updateBeamHamal(beamId, transportedBy, hamalRate, transportTime)
        }
    }

    fun deleteWarpingMachine(machine: WarpingMachine) {
        launchWithSync {
            repository.deleteMachine(machine)
        }
    }

    fun addPowerloom(unitId: String, loomNumber: String) {
        launchWithSync {
            val loomId = "$unitId-$loomNumber"
            repository.insertPowerloom(Powerloom(loomId, unitId, loomNumber))
        }
    }

    fun addPowerloomsBulk(unitId: String, startLoom: Int, endLoom: Int) {
        launchWithSync {
            val looms = (startLoom..endLoom).map { i ->
                val loomNumber = i.toString()
                Powerloom("$unitId-$loomNumber", unitId, loomNumber)
            }
            repository.insertPowerlooms(looms)
        }
    }

    fun clearPowerloomsForUnit(unitId: String) {
        launchWithSync {
            repository.deletePowerloomsByUnit(unitId)
        }
    }

    fun deletePowerloom(loom: Powerloom) {
        launchWithSync {
            repository.deletePowerloom(loom)
        }
    }
    
    fun addWarehouseLocation(name: String) {
        launchWithSync {
            repository.insertWarehouseLocation(WarehouseLocation(name))
        }
    }
    
    fun deleteWarehouseLocation(location: WarehouseLocation) {
        launchWithSync {
            repository.deleteWarehouseLocation(location)
        }
    }

    fun addBeamType(name: String, description: String, ends: Int, defaultCuts: Int, operatorRate: Double) {
        launchWithSync {
            repository.insertBeamType(BeamTypeConfig(name, description, ends, defaultCuts, operatorRate))
        }
    }

    fun deleteBeamType(beamType: BeamTypeConfig) {
        launchWithSync {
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
            // Find machine to validate range
            val machine = allMachines.value.find { it.id == machineId }
            if (machine == null) {
                onError("Select a valid warping machine")
                return@launch
            }

            val resolvedOpName = operatorName.trim().ifBlank { machine.operatorName.trim() }

            // Extract digits from the beam number
            val digits = beamNumberStr.filter { it.isDigit() }
            if (digits.isEmpty()) {
                onError("Beam ID must contain a numeric part for range validation (e.g. B-1050 or 1050)")
                return@launch
            }
            val numValue = digits.toIntOrNull()
            if (numValue == null) {
                onError("Invalid numeric value in Beam ID: $digits")
                return@launch
            }

            // If quantity is more than 1, validate max number in sequence
            val maxNumValue = numValue + quantity - 1
            if (numValue !in machine.rangeStart..machine.rangeEnd) {
                onError("Starting Beam number $numValue is out of the machine's range (${machine.rangeStart} to ${machine.rangeEnd})")
                return@launch
            }
            if (maxNumValue !in machine.rangeStart..machine.rangeEnd) {
                onError("Highest Beam number in sequence ($maxNumValue) is out of the machine's range (${machine.rangeStart} to ${machine.rangeEnd})")
                return@launch
            }

            // Generate beams to be created
            val beamsToCreate = mutableListOf<Beam>()
            val existingBeams = mutableListOf<String>()

            for (i in 0 until quantity) {
                val currentNumVal = numValue + i
                val formattedNumStr = currentNumVal.toString().padStart(digits.length, '0')
                val currentBeamNumber = beamNumberStr.replace(digits, formattedNumStr)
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

            // Save all generated beams
            beamsToCreate.forEach { beam ->
                repository.createBeam(beam)
            }
            triggerAutoSync()
            onSuccess()
        }
    }

    fun sendBeamToWarehouse(
        beamId: String,
        location: String,
        transportedBy: String?,
        hamalRate: Double? = null
    ) {
        launchWithSync {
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
        launchWithSync {
            repository.placeBeamOnLoom(beamId, unitId, loomNumber, transportedBy, hamalRate)
        }
    }

    fun unmountBeamFromLoom(loomId: String, beamId: String) {
        launchWithSync {
            repository.unmountBeam(loomId, beamId)
        }
    }

    fun updateTakaProduction(takaId: String, meter: Double, weight: Double, status: String, updateTime: Long, customTakaNumber: String? = null) {
        launchWithSync {
            repository.updateTakaOutput(takaId, meter, weight, status, updateTime, customTakaNumber)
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
        launchWithSync {
            repository.swapCutDetails(beamId, cutA, cutB)
        }
    }

    fun deleteBeam(beamId: String) {
        launchWithSync {
            repository.deleteBeam(beamId)
        }
    }

    fun updateBeamType(beamId: String, newBeamType: String) {
        launchWithSync {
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
        launchWithSync {
            repository.insertPrefix(com.example.data.UnitFabricPrefix(unitId, fabricType, prefix))
        }
    }

    // --- Clean JSON-Based Data Backup & Recovery Support ---

    fun exportBackupJson(): String {
        val root = org.json.JSONObject()
        
        // 1. Warehouse Locations
        val locationsArray = org.json.JSONArray()
        allWarehouseLocations.value.forEach { loc ->
            val obj = org.json.JSONObject()
            obj.put("name", loc.name)
            locationsArray.put(obj)
        }
        root.put("warehouse_locations", locationsArray)

        // 2. Warping Machines
        val machinesArray = org.json.JSONArray()
        allMachines.value.forEach { m ->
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
        allPowerlooms.value.forEach { l ->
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
        allBeams.value.forEach { b ->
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
        allBeamTypes.value.forEach { bt ->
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
        allTakas.value.forEach { t ->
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
        allPrefixes.value.forEach { p ->
            val obj = org.json.JSONObject()
            obj.put("unitId", p.unitId)
            obj.put("fabricType", p.fabricType)
            obj.put("prefix", p.prefix)
            prefixesArray.put(obj)
        }
        root.put("prefixes", prefixesArray)

        // 8. Gala Rates
        val galaRatesArray = org.json.JSONArray()
        allGalaRates.value.forEach { g ->
            val obj = org.json.JSONObject()
            obj.put("galaName", g.galaName)
            obj.put("hamalRate", g.hamalRate)
            galaRatesArray.put(obj)
        }
        root.put("gala_rates", galaRatesArray)

        // 9. Hamal Workers
        val hamalWorkersArray = org.json.JSONArray()
        allHamalWorkers.value.forEach { h ->
            val obj = org.json.JSONObject()
            obj.put("name", h.name)
            hamalWorkersArray.put(obj)
        }
        root.put("hamal_workers", hamalWorkersArray)

        return root.toString(4)
    }

    fun restoreBackupJson(jsonString: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val parsed = withContext(Dispatchers.Default) {
                    val root = org.json.JSONObject(jsonString)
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

                    listOf(
                        locationsList, machinesList, loomsList, beamsList,
                        beamTypesList, takasList, prefixesList, galaRatesList, hamalWorkersList
                    )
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
                    parsed[8] as List<HamalWorker>
                )
                onSuccess()
            } catch (e: Exception) {
                onError("Failed to parse backup format: ${e.localizedMessage ?: "Unknown JSON error"}")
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
