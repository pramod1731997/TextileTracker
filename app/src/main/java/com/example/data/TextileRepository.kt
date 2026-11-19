package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

/**
 * A point-in-time copy of all nine Room tables for offline backup and restore.
 */
data class TextileBackupSnapshot(
    val locations: List<WarehouseLocation>,
    val machines: List<WarpingMachine>,
    val looms: List<Powerloom>,
    val beams: List<Beam>,
    val beamTypes: List<BeamTypeConfig>,
    val takas: List<Taka>,
    val prefixes: List<UnitFabricPrefix>,
    val galaRates: List<GalaRateConfig>,
    val hamalWorkers: List<HamalWorker>,
    val movements: List<BeamMovement> = emptyList(),
    val audits: List<TakaAudit> = emptyList()
)

/**
 * Reject invalid or partial backups before any existing factory records are removed.
 * This also protects internal demo restore and future alternate import callers.
 */
internal fun validateBackupSnapshot(snapshot: TextileBackupSnapshot) {
    fun <T> unique(items: List<T>, key: (T) -> String, name: String) {
        val values = items.map(key)
        require(values.none { it.isBlank() } && values.size == values.toSet().size) {
            "Backup has missing or duplicate $name identifiers."
        }
    }

    unique(snapshot.locations, { it.name }, "warehouse")
    unique(snapshot.machines, { it.id }, "machine")
    unique(snapshot.looms, { it.id }, "loom")
    unique(snapshot.beams, { it.id }, "beam")
    unique(snapshot.beamTypes, { it.name }, "beam type")
    unique(snapshot.takas, { it.id }, "taka")
    unique(snapshot.galaRates, { it.galaName }, "gala rate")
    unique(snapshot.hamalWorkers, { it.name }, "worker")
    unique(snapshot.prefixes, { it.unitId + "\u0000" + it.fabricType }, "fabric prefix")
    require(snapshot.movements.all { it.id > 0L } &&
        snapshot.movements.map { it.id }.distinct().size == snapshot.movements.size) {
        "Duplicate or missing beam movement event IDs."
    }
    require(snapshot.audits.all { it.id > 0L } &&
        snapshot.audits.map { it.id }.distinct().size == snapshot.audits.size) {
        "Duplicate or missing correction audit IDs."
    }
    require(snapshot.movements.all {
        it.beamId.isNotBlank() && it.beamNumber.isNotBlank() &&
            it.action.isNotBlank() && it.occurredAt > 0L
    }) { "Beam history contains an invalid event." }
    require(snapshot.audits.all {
        it.beamId.isNotBlank() && it.takaId.isNotBlank() && it.cutNumber > 0 &&
            it.action.isNotBlank() && it.changedAt > 0L &&
            it.oldMeter.isFinite() && it.newMeter.isFinite() &&
            it.oldWeight.isFinite() && it.newWeight.isFinite()
    }) { "Taka audit contains an invalid event." }

    val totalRecords = snapshot.locations.size + snapshot.machines.size + snapshot.looms.size +
        snapshot.beams.size + snapshot.beamTypes.size + snapshot.takas.size +
        snapshot.prefixes.size + snapshot.galaRates.size + snapshot.hamalWorkers.size
    require(totalRecords > 0) { "Backup contains no records; refusing to erase the current database." }

    val beamById = snapshot.beams.associateBy { it.id }
    val loomById = snapshot.looms.associateBy { it.id }
    snapshot.beams.forEach { beam ->
        require(beam.id.isNotBlank() && beam.beamNumber.isNotBlank() && beam.totalCuts in 1..1000) {
            "Invalid beam record: ${beam.id}."
        }
        require(beam.status in setOf("CREATED", "WAREHOUSE", "ON_LOOM", "COMPLETED")) {
            "Unknown status for beam ${beam.id}."
        }
        require(beam.operatorRate.isFinite() && beam.operatorRate >= 0 &&
            beam.hamalRate.isFinite() && beam.hamalRate >= 0) {
            "Invalid wage rate for beam ${beam.id}."
        }
        if (beam.status == "ON_LOOM") {
            val loom = loomById["${beam.unitId}-${beam.loomNumber}"]
            require(loom?.activeBeamId == beam.id) {
                "Beam ${beam.id} has no matching occupied loom in the backup."
            }
        }
    }
    val activeBeamIds = snapshot.looms.mapNotNull { loom ->
        require(loom.id == "${loom.unitId}-${loom.loomNumber}") {
            "Loom ${loom.id} has mismatched unit details."
        }
        loom.activeBeamId?.also { id ->
            val beam = beamById[id]
            require(beam != null && beam.status == "ON_LOOM" &&
                beam.unitId == loom.unitId && beam.loomNumber == loom.loomNumber) {
                "Loom ${loom.id} references an invalid active beam."
            }
        }
    }
    require(activeBeamIds.size == activeBeamIds.toSet().size) {
        "A beam is assigned to multiple looms in this backup."
    }

    val cutsByBeam = snapshot.takas.groupBy { it.beamId }
    snapshot.takas.forEach { taka ->
        val beam = beamById[taka.beamId]
        require(beam != null && taka.cutNumber in 1..beam.totalCuts) {
            "Taka ${taka.id} refers to a missing beam or invalid cut."
        }
        require(taka.status in setOf("REMAINING", "PRODUCED") &&
            taka.meter.isFinite() && taka.meter >= 0.0 &&
            taka.weight.isFinite() && taka.weight >= 0.0 &&
            taka.averageWeight.isFinite() && taka.averageWeight >= 0.0) {
            "Taka ${taka.id} has invalid production data."
        }
    }
    snapshot.beams.forEach { beam ->
        val cuts = cutsByBeam[beam.id].orEmpty()
        require(cuts.size == beam.totalCuts && cuts.map { it.cutNumber }.toSet().size == cuts.size) {
            "Beam ${beam.id} has missing or duplicate taka cuts in the backup."
        }
    }
    snapshot.galaRates.forEach { require(it.hamalRate.isFinite() && it.hamalRate >= 0.0) }
    snapshot.beamTypes.forEach {
        require(it.defaultCuts in 1..1000 && it.operatorRate.isFinite() && it.operatorRate >= 0.0) {
            "Invalid beam type ${it.name} in backup."
        }
    }
}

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
    private val movementDao = database.beamMovementDao()
    private val auditDao = database.takaAuditDao()

    val allMovements: Flow<List<BeamMovement>> = movementDao.observeMovements()
    val allAudits: Flow<List<TakaAudit>> = auditDao.observeAudit()

    // Direct SQL filtering avoids loading years of production history into the Trace UI.
    fun observeProducedOnDay(start: Long, end: Long, needle: String): Flow<List<Taka>> =
        takaDao.observeProducedOnDay(start, end, needle)

    fun searchRecentMovements(needle: String): Flow<List<BeamMovement>> =
        movementDao.searchRecentMovements(needle)

    fun searchRecentAudits(needle: String): Flow<List<TakaAudit>> =
        auditDao.searchRecentAudits(needle)

    fun searchBeams(needle: String): Flow<List<Beam>> = beamDao.searchBeams(needle)
    fun searchTakas(needle: String): Flow<List<Taka>> = takaDao.searchTakas(needle)
    fun searchLooms(needle: String): Flow<List<Powerloom>> = loomDao.searchLooms(needle)
    fun searchMachines(needle: String): Flow<List<WarpingMachine>> = machineDao.searchMachines(needle)

    suspend fun getBeamMovementHistory(beamId: String): List<BeamMovement> =
        movementDao.forBeam(beamId)

    suspend fun getTakaCorrectionHistory(takaId: String): List<TakaAudit> =
        auditDao.forTaka(takaId)

    private fun beamLocation(beam: Beam): String = when (beam.status) {
        "ON_LOOM" -> listOfNotNull(beam.unitId, beam.loomNumber).joinToString("-")
        "WAREHOUSE" -> beam.warehouseLocation ?: beam.unitId ?: "Warehouse"
        "COMPLETED" -> "Completed"
        else -> "Warping / " + beam.warpingMachineId
    }

    private suspend fun recordMovement(
        beam: Beam,
        action: String,
        from: String?,
        to: String?,
        handledBy: String? = null,
        notes: String? = null
    ) {
        movementDao.insertMovement(
            BeamMovement(
                beamId = beam.id,
                beamNumber = beam.beamNumber,
                action = action,
                fromLocation = from,
                toLocation = to,
                handledBy = handledBy,
                notes = notes
            )
        )
    }

    private suspend fun recordTakaChange(
        before: Taka,
        after: Taka,
        action: String,
        notes: String? = null
    ) {
        auditDao.insertAudit(
            TakaAudit(
                beamId = before.beamId,
                takaId = before.id,
                cutNumber = before.cutNumber,
                action = action,
                oldStatus = before.status,
                newStatus = after.status,
                oldMeter = before.meter,
                newMeter = after.meter,
                oldWeight = before.weight,
                newWeight = after.weight,
                oldTakaNumber = before.takaNumber,
                newTakaNumber = after.takaNumber,
                details = notes
            )
        )
    }

    /** Consistent cross-table snapshot: writes cannot interleave midway through export. */
    suspend fun readBackupSnapshot(): TextileBackupSnapshot = database.withTransaction {
        TextileBackupSnapshot(
            locations = warehouseDao.getAllLocationsList(),
            machines = machineDao.getAllMachinesList(),
            looms = loomDao.getAllPowerloomsList(),
            beams = beamDao.getAllBeamsList(),
            beamTypes = beamTypeDao.getAllBeamTypesList(),
            takas = takaDao.getAllTakasList(),
            prefixes = unitFabricPrefixDao.getAllPrefixes(),
            galaRates = galaRateDao.getAllGalaRatesList(),
            hamalWorkers = hamalWorkerDao.getAllHamalWorkersList(),
            movements = movementDao.allForBackup(),
            audits = auditDao.allForBackup()
        )
    }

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

    suspend fun deletePowerloomsByUnit(unitId: String) = database.withTransaction {
        val looms = loomDao.getPowerloomsByUnit(unitId)
        check(looms.none { it.activeBeamId != null }) {
            "Cannot delete this unit while a loom has an active beam. Unmount its beam first."
        }
        loomDao.deletePowerloomsByUnit(unitId)
    }

    suspend fun deletePowerloom(loom: Powerloom) = database.withTransaction {
        val current = loomDao.getPowerloomById(loom.id) ?: return@withTransaction
        check(current.activeBeamId == null) {
            "Cannot delete an occupied loom. Unmount the beam first."
        }
        loomDao.deletePowerloom(current)
    }

    // --- Beams ---
    val allBeams: Flow<List<Beam>> = beamDao.getAllBeams()

    suspend fun getBeamById(beamId: String): Beam? {
        return beamDao.getBeamById(beamId)
    }

    // Create the complete batch atomically: duplicate beam IDs or taka IDs roll back all inserts.
    suspend fun createBeam(beam: Beam) = createBeams(listOf(beam))

    suspend fun createBeams(beams: List<Beam>) = database.withTransaction {
        require(beams.isNotEmpty()) { "Select at least one beam." }
        require(beams.map { it.id }.distinct().size == beams.size) {
            "The batch contains duplicate beam IDs."
        }

        var nextTakaId = takaDao.getMaxNumericTakaId()
        for (beam in beams) {
            require(beam.id.isNotBlank() && beam.beamNumber.isNotBlank()) {
                "Beam number cannot be empty."
            }
            require(beam.totalCuts in 1..1000) { "Cuts per beam must be between 1 and 1000." }
            require(beam.ends >= 0) { "Ends cannot be negative." }
            require(beam.operatorRate.isFinite() && beam.operatorRate >= 0.0) {
                "Operator rate must be a finite non-negative amount."
            }
            beamDao.insertNewBeam(beam)
            val takas = (1..beam.totalCuts).map { index ->
                nextTakaId++
                Taka(
                    id = "TK-" + nextTakaId.toString().padStart(5, '0'),
                    beamId = beam.id,
                    cutNumber = index,
                    status = "REMAINING"
                )
            }
            takaDao.insertTakas(takas)
            recordMovement(beam, "CREATED", null, beamLocation(beam), notes = "Beam generated")
        }
    }

    suspend fun updateBeam(beam: Beam) = database.withTransaction {
        val existing = beamDao.getBeamById(beam.id)
            ?: throw IllegalArgumentException("Cannot update a beam that does not exist.")
        check(existing.totalCuts == beam.totalCuts) {
            "Cannot change the cut count for an existing beam through this form. Its generated taka records would no longer match."
        }
        beamDao.updateBeam(beam)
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

    // Moving an installed beam must also vacate its loom inside the same transaction.
    suspend fun moveBeamToWarehouse(
        beamId: String,
        location: String,
        transportedBy: String?,
        hamalRate: Double? = null
    ) = database.withTransaction {
        val destination = location.trim()
        require(destination.isNotEmpty()) { "Choose a warehouse or gala before moving the beam." }
        require(hamalRate == null || (hamalRate.isFinite() && hamalRate >= 0.0)) {
            "Hamal rate must be a finite non-negative amount."
        }

        val beam = beamDao.getBeamById(beamId)
            ?: throw IllegalArgumentException("Beam not found.")
        check(beam.status != "COMPLETED") { "Completed beams cannot be moved back to a warehouse." }

        val cleanHamal = transportedBy?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanHamal != null) insertHamalWorker(HamalWorker(cleanHamal))
        val resolvedRate = when {
            cleanHamal == null -> 0.0
            hamalRate != null -> hamalRate
            else -> resolveGalaRate(destination)
        }

        loomDao.clearBeamAssignments(beamId)
        val from = beamLocation(beam)
        val updated = beam.copy(
            status = "WAREHOUSE",
            warehouseLocation = destination,
            unitId = destination,
            loomNumber = null,
            transportedBy = cleanHamal,
            hamalRate = resolvedRate,
            transportTime = if (cleanHamal != null) System.currentTimeMillis() else null
        )
        beamDao.updateBeam(updated)
        if (from != beamLocation(updated) || beam.status != updated.status) {
            recordMovement(beam, "TO_WAREHOUSE", from, beamLocation(updated), cleanHamal)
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
            if (updatedA != takaA || updatedB != takaB) {
                recordTakaChange(takaA, updatedA, "SWAPPED", "Swapped details with cut $cutB")
                recordTakaChange(takaB, updatedB, "SWAPPED", "Swapped details with cut $cutA")
            }
        }
    }

    // Placement, removal and deletion must keep loom + beam records consistent.
    suspend fun placeBeamOnLoom(
        beamId: String,
        unitId: String,
        loomNumber: String,
        transportedBy: String?,
        hamalRate: Double? = null
    ) = database.withTransaction {
        require(unitId.isNotBlank() && loomNumber.isNotBlank()) { "Select a valid unit and loom." }
        require(hamalRate == null || (hamalRate.isFinite() && hamalRate >= 0.0)) {
            "Hamal rate must be a finite non-negative amount."
        }
        val beam = beamDao.getBeamById(beamId)
            ?: throw IllegalArgumentException("Beam not found.")
        check(beam.status != "COMPLETED") { "A completed beam cannot be installed on a loom." }

        val loomId = unitId + "-" + loomNumber
        val destination = loomDao.getPowerloomById(loomId)
            ?: throw IllegalArgumentException("The selected loom does not exist.")
        check(destination.unitId == unitId && destination.loomNumber == loomNumber) {
            "Loom details are inconsistent. Please check the selected unit."
        }
        check(destination.activeBeamId == null || destination.activeBeamId == beamId) {
            "Loom " + loomId + " is already occupied by another beam."
        }
        if (beam.status == "ON_LOOM" &&
            beam.unitId == unitId && beam.loomNumber == loomNumber &&
            destination.activeBeamId == beamId
        ) return@withTransaction

        val cleanHamal = transportedBy?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanHamal != null) insertHamalWorker(HamalWorker(cleanHamal))
        val now = System.currentTimeMillis()
        val rate = when {
            cleanHamal == null -> 0.0
            hamalRate != null -> hamalRate
            beam.hamalRate > 0.0 && beam.unitId.equals(unitId, ignoreCase = true) -> beam.hamalRate
            else -> resolveGalaRate(unitId)
        }

        // Clears *only* references to this beam, never another beam's slot.
        loomDao.clearBeamAssignments(beamId)
        check(loomDao.assignBeamIfVacant(loomId, beamId) == 1) {
            "Could not reserve loom " + loomId + ". It may already be occupied."
        }
        val from = beamLocation(beam)
        val updated = beam.copy(
            status = "ON_LOOM",
            unitId = unitId,
            loomNumber = loomNumber,
            transportedBy = cleanHamal,
            hamalRate = rate,
            placementTime = now,
            transportTime = if (cleanHamal != null) (beam.transportTime ?: now) else null
        )
        beamDao.updateBeam(updated)
        recordMovement(beam, "INSTALLED", from, beamLocation(updated), cleanHamal)
    }

    suspend fun unmountBeam(loomId: String, beamId: String) = database.withTransaction {
        val loom = loomDao.getPowerloomById(loomId)
            ?: throw IllegalArgumentException("Loom not found.")
        check(loom.activeBeamId == beamId) {
            "This loom no longer holds the selected beam. Refresh and try again."
        }
        val beam = beamDao.getBeamById(beamId)
            ?: throw IllegalArgumentException("Beam not found.")
        check(beam.status == "ON_LOOM" &&
            beam.unitId + "-" + beam.loomNumber == loomId
        ) { "Beam and loom assignments do not match." }

        loomDao.clearBeamAssignments(beamId)
        val from = beamLocation(beam)
        val updated = beam.copy(
            status = "WAREHOUSE",
            warehouseLocation = beam.unitId,
            loomNumber = null
        )
        beamDao.updateBeam(updated)
        recordMovement(beam, "UNMOUNTED", from, beamLocation(updated))
    }

    suspend fun deleteBeam(beamId: String) = database.withTransaction {
        val existing = beamDao.getBeamById(beamId)
            ?: throw IllegalArgumentException("Beam not found.")
        loomDao.clearBeamAssignments(beamId)
        takaDao.deleteTakasByBeam(beamId)
        beamDao.deleteBeamById(beamId)
        recordMovement(
            existing, "DELETED", beamLocation(existing), null,
            notes = "Beam and related taka records removed; movement and correction history retained"
        )
    }

    // --- TAKA (Cuts) ---
    val allTakas: Flow<List<Taka>> = takaDao.getAllTakas()

    fun getTakasForBeam(beamId: String): Flow<List<Taka>> {
        return takaDao.getTakasForBeam(beamId)
    }

    // Input validation and number uniqueness happen inside a single Room transaction.
    suspend fun updateTakaOutput(
        takaId: String,
        meter: Double,
        weight: Double,
        status: String,
        updateTime: Long,
        customTakaNumber: String? = null,
        requireRemaining: Boolean = false
    ) = database.withTransaction {
        require(status == "PRODUCED" || status == "REMAINING") { "Invalid taka status." }
        require(meter.isFinite() && meter >= 0.0) { "Meters must be a non-negative finite number." }
        require(weight.isFinite() && weight >= 0.0) { "Weight must be a non-negative finite number." }
        if (status == "PRODUCED") {
            require(meter > 0.0) { "Enter meters greater than zero for a produced taka." }
            require(updateTime > 0L) { "Select a valid production date." }
        }

        val taka = takaDao.getTakaById(takaId)
            ?: throw IllegalArgumentException("Taka not found.")
        if (requireRemaining) {
            check(status == "PRODUCED" && taka.status == "REMAINING") {
                "This TAKA was already recorded or is no longer available. Refresh before saving."
            }
        }
        val beam = beamDao.getBeamById(taka.beamId)
            ?: throw IllegalStateException("The beam for this taka no longer exists.")
        val newNumber = if (status == "REMAINING") {
            null
        } else {
            // Only compare numbers from the selected local production month.
            // Reading every historical TAKA here was O(factory lifetime) per entry.
            val month = java.util.Calendar.getInstance().apply {
                timeInMillis = updateTime
                set(java.util.Calendar.DAY_OF_MONTH, 1)
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val start = month.timeInMillis
            month.add(java.util.Calendar.MONTH, 1)
            val end = month.timeInMillis
            val monthNumbers = takaDao.getNumbersForMonth(start, end)
            var number = customTakaNumber?.trim()?.takeIf { it.isNotEmpty() }
                ?: taka.takaNumber?.trim()?.takeIf { it.isNotEmpty() }

            if (number == null) {
                val unitId = beam.unitId ?: "Unit 1"
                val prefix = unitFabricPrefixDao.getAllPrefixes().find {
                    it.unitId.trim().equals(unitId.trim(), ignoreCase = true) &&
                        it.fabricType.trim().equals(beam.beamType.trim(), ignoreCase = true)
                }?.prefix?.trim()?.takeIf { it.isNotEmpty() }
                    ?: (unitId.replace(" ", "") + "-" + beam.beamType.take(4).uppercase())

                val highestSeq = monthNumbers.asSequence()
                    .filter { it.takaNumber?.startsWith(prefix + "-", ignoreCase = true) == true }
                    .mapNotNull { it.takaNumber?.substringAfterLast("-")?.toIntOrNull() }
                    .maxOrNull() ?: 0
                check(highestSeq < Int.MAX_VALUE) { "TAKA numbering sequence is full." }
                number = prefix + "-" + (highestSeq + 1).toString().padStart(4, '0')
            }
            require(number.length <= 100) { "Taka number is too long." }
            check(monthNumbers.none {
                it.id != takaId &&
                    it.takaNumber?.trim()?.equals(number, ignoreCase = true) == true
            }) { "Taka number " + number + " already exists for this month." }
            number
        }

        val updated = taka.copy(
            meter = if (status == "PRODUCED") meter else 0.0,
            weight = if (status == "PRODUCED") weight else 0.0,
            averageWeight = if (status == "PRODUCED") weight / meter else 0.0,
            status = status,
            updateTime = if (status == "PRODUCED") updateTime else null,
            takaNumber = newNumber
        )
        if (updated != taka) {
            takaDao.updateTaka(updated)
            val operation = when {
                taka.status == "REMAINING" && status == "PRODUCED" -> "REGISTERED"
                taka.status == "PRODUCED" && status == "REMAINING" -> "REVERSED"
                else -> "CORRECTED"
            }
            recordTakaChange(taka, updated, operation)
        }

        val cuts = takaDao.getTakasListForBeam(beam.id)
        val allProduced = cuts.isNotEmpty() && cuts.all { it.status == "PRODUCED" }
        if (allProduced && beam.status != "COMPLETED") {
            val completedAt = cuts.mapNotNull { it.updateTime }.maxOrNull() ?: updateTime
            val updatedBeam = beam.copy(status = "COMPLETED", completionTime = completedAt)
            beamDao.updateBeam(updatedBeam)
            loomDao.clearBeamAssignments(beam.id)
            recordMovement(beam, "COMPLETED", beamLocation(beam), "Completed")
        } else if (!allProduced && beam.status == "COMPLETED") {
            // Reopen in storage; do not reclaim a loom that may already be occupied.
            loomDao.clearBeamAssignments(beam.id)
            val reopened = beam.copy(
                status = "WAREHOUSE",
                warehouseLocation = beam.warehouseLocation ?: beam.unitId,
                loomNumber = null,
                completionTime = null
            )
            beamDao.updateBeam(reopened)
            recordMovement(beam, "REOPENED", "Completed", beamLocation(reopened))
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
        hamalWorkers: List<HamalWorker> = emptyList(),
        movements: List<BeamMovement> = emptyList(),
        audits: List<TakaAudit> = emptyList()
    ) = database.withTransaction {
        // Validate the full replacement before deleting even one existing record.
        validateBackupSnapshot(
            TextileBackupSnapshot(
                locations, machines, looms, beams, beamTypes, takas,
                prefixes, galaRates, hamalWorkers, movements, audits
            )
        )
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
        movementDao.restoreMovements(movements)
        auditDao.restoreAudits(audits)
        if (movements.isEmpty()) {
            // Legacy exports have no historical movement table. Never fabricate prior moves.
            beams.forEach { beam ->
                recordMovement(
                    beam, "BASELINE", null, beamLocation(beam),
                    notes = "Restored from legacy backup; prior movements unavailable"
                )
            }
        }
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
