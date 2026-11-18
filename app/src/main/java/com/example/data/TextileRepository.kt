package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class TextileRepository(private val database: AppDatabase) {
    private val machineDao = database.warpingMachineDao()
    private val loomDao = database.powerloomDao()
    private val beamDao = database.beamDao()
    private val takaDao = database.takaDao()
    private val warehouseDao = database.warehouseLocationDao()
    private val beamTypeDao = database.beamTypeConfigDao()
    private val unitFabricPrefixDao = database.unitFabricPrefixDao()
    private val galaRateDao = database.galaRateConfigDao()
    private val hamalWorkerDao = database.hamalWorkerDao()

    val allWarehouseLocations: Flow<List<WarehouseLocation>> = warehouseDao.getAllLocations()
    val allBeamTypes: Flow<List<BeamTypeConfig>> = beamTypeDao.getAllBeamTypes()
    val allPrefixes: Flow<List<UnitFabricPrefix>> = unitFabricPrefixDao.getAllPrefixesFlow()
    val allGalaRates: Flow<List<GalaRateConfig>> = galaRateDao.getAllGalaRates()
    val allHamalWorkers: Flow<List<HamalWorker>> = hamalWorkerDao.getAllHamalWorkers()

    suspend fun insertGalaRate(config: GalaRateConfig) {
        galaRateDao.insertGalaRate(config)
    }

    suspend fun deleteGalaRate(config: GalaRateConfig) {
        galaRateDao.deleteGalaRate(config)
    }

    suspend fun insertHamalWorker(worker: HamalWorker) {
        val clean = worker.name.trim()
        if (clean.isNotEmpty()) {
            hamalWorkerDao.insertHamalWorker(HamalWorker(clean))
        }
    }

    suspend fun deleteHamalWorker(worker: HamalWorker) {
        hamalWorkerDao.deleteHamalWorker(worker)
    }

    suspend fun insertPrefix(prefix: UnitFabricPrefix) {
        unitFabricPrefixDao.insertPrefix(prefix)
    }

    suspend fun deletePrefix(prefix: UnitFabricPrefix) {
        unitFabricPrefixDao.deletePrefix(prefix)
    }

    suspend fun insertWarehouseLocation(location: WarehouseLocation) {
        warehouseDao.insertLocation(location)
    }

    suspend fun deleteWarehouseLocation(location: WarehouseLocation) {
        warehouseDao.deleteLocation(location)
    }

    suspend fun insertBeamType(beamType: BeamTypeConfig) {
        beamTypeDao.insertBeamType(beamType)
    }

    suspend fun deleteBeamType(beamType: BeamTypeConfig) {
        beamTypeDao.deleteBeamType(beamType)
    }

    // --- Warping Machines ---
    val allMachines: Flow<List<WarpingMachine>> = machineDao.getAllMachines()

    suspend fun insertMachine(machine: WarpingMachine) {
        machineDao.insertMachine(machine)
    }

    suspend fun deleteMachine(machine: WarpingMachine) {
        machineDao.deleteMachine(machine)
    }

    // --- Powerlooms ---
    val allPowerlooms: Flow<List<Powerloom>> = loomDao.getAllPowerlooms()

    suspend fun insertPowerloom(loom: Powerloom) {
        loomDao.insertPowerloom(loom)
    }

    suspend fun insertPowerlooms(looms: List<Powerloom>) {
        if (looms.isNotEmpty()) {
            loomDao.insertPowerlooms(looms)
        }
    }

    suspend fun deletePowerloomsByUnit(unitId: String) {
        loomDao.deletePowerloomsByUnit(unitId)
    }

    suspend fun deletePowerloom(loom: Powerloom) {
        loomDao.deletePowerloom(loom)
    }

    // --- Beams ---
    val allBeams: Flow<List<Beam>> = beamDao.getAllBeams()

    suspend fun getBeamById(beamId: String): Beam? {
        return beamDao.getBeamById(beamId)
    }

    // Creating a beam automatically creates its cuts (TAKAs)
    suspend fun createBeam(beam: Beam) = database.withTransaction {
        beamDao.insertBeam(beam)
        
        // Find last taka generated
        val lastTaka = takaDao.getLastTakaGenerated()
        var lastIdNum = 0
        if (lastTaka != null && lastTaka.id.startsWith("TK-")) {
            lastIdNum = lastTaka.id.substring(3).toIntOrNull() ?: 0
        }
        
        val cutsToGenerate = beam.totalCuts
        
        // Pre-create cuts (TAKAs) for this beam
        val takas = (1..cutsToGenerate).map { index ->
            lastIdNum++
            Taka(
                id = "TK-${lastIdNum.toString().padStart(5, '0')}",
                beamId = beam.id,
                cutNumber = index,
                status = "REMAINING"
            )
        }
        takaDao.insertTakas(takas)
    }

    suspend fun updateBeam(beam: Beam) {
        beamDao.insertBeam(beam)
    }

    suspend fun updateBeamOperators(beamId: String, operatorName: String, operatorShares: String?) {
        val beam = beamDao.getBeamById(beamId) ?: return
        beamDao.insertBeam(
            beam.copy(
                operatorName = operatorName.trim(),
                operatorShares = operatorShares?.takeIf { it.isNotBlank() }
            )
        )
    }

    suspend fun updateBeamHamal(beamId: String, transportedBy: String?, hamalRate: Double, transportTime: Long?) {
        val beam = beamDao.getBeamById(beamId) ?: return
        val cleanHamal = transportedBy?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanHamal != null) {
            insertHamalWorker(HamalWorker(cleanHamal))
        }
        beamDao.insertBeam(
            beam.copy(
                transportedBy = cleanHamal,
                hamalRate = if (cleanHamal != null) hamalRate else 0.0,
                transportTime = if (cleanHamal != null) (transportTime ?: beam.transportTime ?: beam.placementTime ?: System.currentTimeMillis()) else null
            )
        )
    }

    private suspend fun resolveGalaRate(galaName: String): Double {
        val rates = allGalaRates.firstOrNull() ?: emptyList()
        return rates.find { it.galaName.trim().equals(galaName.trim(), ignoreCase = true) }?.hamalRate ?: 0.0
    }

    // Move beam to warehouse / unit storage
    suspend fun moveBeamToWarehouse(
        beamId: String,
        location: String,
        transportedBy: String?,
        hamalRate: Double? = null
    ) {
        val beam = beamDao.getBeamById(beamId)
        if (beam != null) {
            val cleanHamal = transportedBy?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanHamal != null) {
                insertHamalWorker(HamalWorker(cleanHamal))
            }
            val resolvedRate = when {
                cleanHamal == null -> 0.0
                hamalRate != null -> hamalRate
                else -> resolveGalaRate(location)
            }
            val updatedBeam = beam.copy(
                status = "WAREHOUSE",
                warehouseLocation = location,
                unitId = location, // Location is actually the selected UnitID/Gala!
                loomNumber = null,
                transportedBy = cleanHamal,
                hamalRate = resolvedRate,
                transportTime = if (cleanHamal != null) System.currentTimeMillis() else null
            )
            beamDao.insertBeam(updatedBeam)
        }
    }

    suspend fun swapCutDetails(beamId: String, cutA: Int, cutB: Int) = database.withTransaction {
        val takas = takaDao.getTakasListForBeam(beamId)
        val takaA = takas.find { it.cutNumber == cutA }
        val takaB = takas.find { it.cutNumber == cutB }
        if (takaA != null && takaB != null) {
            val updatedA = takaA.copy(
                meter = takaB.meter,
                weight = takaB.weight,
                averageWeight = takaB.averageWeight,
                status = takaB.status,
                updateTime = takaB.updateTime,
                takaNumber = takaB.takaNumber
            )
            val updatedB = takaB.copy(
                meter = takaA.meter,
                weight = takaA.weight,
                averageWeight = takaA.averageWeight,
                status = takaA.status,
                updateTime = takaA.updateTime,
                takaNumber = takaA.takaNumber
            )
            takaDao.updateTaka(updatedA)
            takaDao.updateTaka(updatedB)
        }
    }

    // Assign beam to powerloom (placement)
    suspend fun placeBeamOnLoom(
        beamId: String,
        unitId: String,
        loomNumber: String,
        transportedBy: String?,
        hamalRate: Double? = null
    ) = database.withTransaction {
        val beam = beamDao.getBeamById(beamId)
        if (beam != null) {
            // First, if there was another loom holding this beam, clear it
            if (beam.unitId != null && beam.loomNumber != null) {
                val oldLoomId = "${beam.unitId}-${beam.loomNumber}"
                loomDao.updateActiveBeam(oldLoomId, null)
            }

            val cleanHamal = transportedBy?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanHamal != null) {
                insertHamalWorker(HamalWorker(cleanHamal))
            }
            val now = System.currentTimeMillis()
            val resolvedRate = when {
                cleanHamal == null -> 0.0
                hamalRate != null -> hamalRate
                beam.hamalRate > 0.0 && beam.unitId.equals(unitId, ignoreCase = true) -> beam.hamalRate
                else -> resolveGalaRate(unitId)
            }

            // Assign to new loom
            val loomId = "$unitId-$loomNumber"
            val updatedBeam = beam.copy(
                status = "ON_LOOM",
                unitId = unitId,
                loomNumber = loomNumber,
                transportedBy = cleanHamal,
                hamalRate = resolvedRate,
                placementTime = now,
                transportTime = if (cleanHamal != null) (beam.transportTime ?: now) else null
            )
            beamDao.insertBeam(updatedBeam)
            loomDao.updateActiveBeam(loomId, beamId)
        }
    }

    suspend fun unmountBeam(loomId: String, beamId: String) = database.withTransaction {
        loomDao.updateActiveBeam(loomId, null)
        val beam = beamDao.getBeamById(beamId)
        if (beam != null) {
            val updatedBeam = beam.copy(
                status = "WAREHOUSE",
                warehouseLocation = beam.unitId, // keep stored in its current unit
                loomNumber = null
            )
            beamDao.insertBeam(updatedBeam)
        }
    }

    suspend fun deleteBeam(beamId: String) = database.withTransaction {
        beamDao.deleteBeamById(beamId)
        takaDao.deleteTakasByBeam(beamId)
    }

    // --- TAKA (Cuts) ---
    val allTakas: Flow<List<Taka>> = takaDao.getAllTakas()

    fun getTakasForBeam(beamId: String): Flow<List<Taka>> {
        return takaDao.getTakasForBeam(beamId)
    }

    // Record or update daily TAKA output with selected date
    suspend fun updateTakaOutput(takaId: String, meter: Double, weight: Double, status: String, updateTime: Long, customTakaNumber: String? = null) = database.withTransaction {
        val taka = takaDao.getTakaById(takaId) ?: return@withTransaction
        val calculatedAvgWeight = if (meter > 0) weight / meter else 0.0
        
        var nextTakaNumber = if (!customTakaNumber.isNullOrEmpty()) customTakaNumber else taka.takaNumber
        if (status == "PRODUCED" && (nextTakaNumber == null || nextTakaNumber.isEmpty())) {
            // Find the associated beam to get the unit and fabric type
            val beam = beamDao.getBeamById(taka.beamId)
            if (beam != null) {
                val unitId = beam.unitId ?: "Unit 1"
                val fabricType = beam.beamType
                
                // Fetch the configured prefix for this (unitId, fabricType) with robust case-insensitive trimming
                val allPrefixes = unitFabricPrefixDao.getAllPrefixes()
                val configuredPrefix = allPrefixes.find {
                    it.unitId.trim().equals(unitId.trim(), ignoreCase = true) &&
                    it.fabricType.trim().equals(fabricType.trim(), ignoreCase = true)
                }?.prefix?.trim()?.takeIf { it.isNotEmpty() }
                
                val prefix = configuredPrefix ?: run {
                    val uClean = unitId.replace(" ", "")
                    val fClean = fabricType.take(4).uppercase()
                    "$uClean-$fClean"
                }

                // Query all existing produced takas to find matching prefix seq within the same calendar month
                val calTarget = java.util.Calendar.getInstance().apply { timeInMillis = updateTime }
                val targetYear = calTarget.get(java.util.Calendar.YEAR)
                val targetMonth = calTarget.get(java.util.Calendar.MONTH)

                val allTakasInDb = takaDao.getAllTakasList()
                val matchingTakas = allTakasInDb.filter { 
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
                nextTakaNumber = "$prefix-${nextSeq.toString().padStart(4, '0')}"
            }
        } else if (status == "REMAINING") {
            nextTakaNumber = null
        }
        
        val updatedTaka = taka.copy(
            meter = meter,
            weight = weight,
            averageWeight = calculatedAvgWeight,
            status = status,
            updateTime = updateTime,
            takaNumber = nextTakaNumber
        )
        takaDao.updateTaka(updatedTaka)

        // Check if all cuts belonging to this beam are finished PRODUCED
        val beamId = taka.beamId
        // Fetch all current takas for this beam from database safely
        val allBeamTakas = takaDao.getTakasListForBeam(beamId)
        
        // Look at the status of other takas, considering the updated one
        val updatedList = allBeamTakas.map { if (it.id == takaId) updatedTaka else it }
        val allProduced = updatedList.isNotEmpty() && updatedList.all { it.status == "PRODUCED" }

        if (allProduced) {
            val beam = beamDao.getBeamById(beamId)
            if (beam != null) {
                // Mark beam as COMPLETED
                val completedBeam = beam.copy(
                    status = "COMPLETED",
                    completionTime = updateTime // Align completion with last added Taka
                )
                beamDao.insertBeam(completedBeam)

                // Free up the powerloom
                if (beam.unitId != null && beam.loomNumber != null) {
                    val loomId = "${beam.unitId}-${beam.loomNumber}"
                    loomDao.updateActiveBeam(loomId, null)
                }
            }
        }
    }

    // Overwrite database tables completely using newly provided backup lists in a safe atomic transaction
    suspend fun restoreAllData(
        locations: List<WarehouseLocation>,
        machines: List<WarpingMachine>,
        looms: List<Powerloom>,
        beams: List<Beam>,
        beamTypes: List<BeamTypeConfig>,
        takas: List<Taka>,
        prefixes: List<UnitFabricPrefix>,
        galaRates: List<GalaRateConfig> = emptyList(),
        hamalWorkers: List<HamalWorker> = emptyList()
    ) = database.withTransaction {
        // Safe database clear with built-in Room call
        database.clearAllTables()

        // Load new records in a single batch transaction
        locations.forEach { warehouseDao.insertLocation(it) }
        machines.forEach { machineDao.insertMachine(it) }
        looms.forEach { loomDao.insertPowerloom(it) }
        beams.forEach { beamDao.insertBeam(it) }
        beamTypes.forEach { beamTypeDao.insertBeamType(it) }
        takaDao.insertTakas(takas)
        prefixes.forEach { unitFabricPrefixDao.insertPrefix(it) }
        galaRates.forEach { galaRateDao.insertGalaRate(it) }
        hamalWorkers.forEach { hamalWorkerDao.insertHamalWorker(it) }
    }

    // Prepopulate some default data if empty
    suspend fun prepopulateIfEmpty() {
        // Since we are running on flow, we can pull first elements
        val currentLocations = allWarehouseLocations.firstOrNull() ?: emptyList()
        if (currentLocations.isEmpty()) {
            insertWarehouseLocation(WarehouseLocation("Warehouse A (Main Roll Section)"))
            insertWarehouseLocation(WarehouseLocation("Warehouse B (Secondary Storage)"))
            insertWarehouseLocation(WarehouseLocation("Warehouse C (Yarn Store)"))
            insertWarehouseLocation(WarehouseLocation("Warping Department Buffer Area"))
            insertWarehouseLocation(WarehouseLocation("Weaving Hall Transit Rack"))
        }

        val currentBeamTypes = allBeamTypes.firstOrNull() ?: emptyList()
        if (currentBeamTypes.isEmpty()) {
            insertBeamType(BeamTypeConfig("Cotton Filament", "Standard cotton blend", ends = 4800, defaultCuts = 9, operatorRate = 120.0))
            insertBeamType(BeamTypeConfig("Polyester Blend", "Poly-viscose standard", ends = 5200, defaultCuts = 10, operatorRate = 135.0))
            insertBeamType(BeamTypeConfig("Viscose Premium", "High end viscose", ends = 3800, defaultCuts = 8, operatorRate = 100.0))
            insertBeamType(BeamTypeConfig("Pure Silk", "Delicate silk warp", ends = 2400, defaultCuts = 6, operatorRate = 200.0))
            insertBeamType(BeamTypeConfig("Nylon High-Tenacity", "Industrial nylon", ends = 6000, defaultCuts = 12, operatorRate = 180.0))
        }

        val currentMachines = allMachines.firstOrNull() ?: emptyList()
        if (currentMachines.isEmpty()) {
            // Add some default warping machines with ranges and corresponding operator names
            insertMachine(WarpingMachine("Machine 1", 1000, 1999, "Ramesh Kumar, Mahesh Verma"))
            insertMachine(WarpingMachine("Machine 2", 2000, 2999, "Suresh Patel"))
            insertMachine(WarpingMachine("Machine 3", 3000, 3999, "Anil Singh"))

            // Add default powerlooms across multiple units
            // Unit 1
            for (i in 1..5) {
                insertPowerloom(Powerloom("Unit 1-$i", "Unit 1", i.toString()))
            }
            // Unit 2
            for (i in 1..4) {
                insertPowerloom(Powerloom("Unit 2-$i", "Unit 2", i.toString()))
            }
            // Unit 3
            for (i in 1..3) {
                insertPowerloom(Powerloom("Unit 3-$i", "Unit 3", i.toString()))
            }

            // Default Gala-based Hamal rates for fresh factories
            val currentGalaRates = allGalaRates.firstOrNull() ?: emptyList()
            if (currentGalaRates.isEmpty()) {
                insertGalaRate(GalaRateConfig("Unit 1", 30.0))
                insertGalaRate(GalaRateConfig("Unit 2", 40.0))
                insertGalaRate(GalaRateConfig("Unit 3", 50.0))
            }
        }
    }
}
