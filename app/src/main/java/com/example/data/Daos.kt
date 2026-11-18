package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class TakaNumberCandidate(val id: String, val takaNumber: String?)

@Dao
interface WarpingMachineDao {
    @Query("SELECT * FROM warping_machines ORDER BY id ASC")
    fun getAllMachines(): Flow<List<WarpingMachine>>

    @Query("SELECT * FROM warping_machines ORDER BY id ASC")
    suspend fun getAllMachinesList(): List<WarpingMachine>

    @Query("SELECT * FROM warping_machines WHERE instr(lower(id), lower(:needle)) > 0 OR instr(lower(operatorName), lower(:needle)) > 0 ORDER BY id ASC LIMIT 60")
    fun searchMachines(needle: String): Flow<List<WarpingMachine>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMachine(machine: WarpingMachine)

    @Delete
    suspend fun deleteMachine(machine: WarpingMachine)
}

@Dao
interface WarehouseLocationDao {
    @Query("SELECT * FROM warehouse_locations ORDER BY name ASC")
    fun getAllLocations(): Flow<List<WarehouseLocation>>

    @Query("SELECT * FROM warehouse_locations ORDER BY name ASC")
    suspend fun getAllLocationsList(): List<WarehouseLocation>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocation(location: WarehouseLocation)

    @Delete
    suspend fun deleteLocation(location: WarehouseLocation)
}

@Dao
interface BeamTypeConfigDao {
    @Query("SELECT * FROM beam_types ORDER BY name ASC")
    fun getAllBeamTypes(): Flow<List<BeamTypeConfig>>

    @Query("SELECT * FROM beam_types ORDER BY name ASC")
    suspend fun getAllBeamTypesList(): List<BeamTypeConfig>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBeamType(beamType: BeamTypeConfig)

    @Delete
    suspend fun deleteBeamType(beamType: BeamTypeConfig)
}

@Dao
interface PowerloomDao {
    @Query("SELECT * FROM powerlooms ORDER BY unitId ASC, CAST(loomNumber AS INTEGER) ASC, loomNumber ASC")
    fun getAllPowerlooms(): Flow<List<Powerloom>>

    @Query("SELECT * FROM powerlooms ORDER BY unitId ASC, loomNumber ASC")
    suspend fun getAllPowerloomsList(): List<Powerloom>

    @Query("SELECT * FROM powerlooms WHERE instr(lower(id), lower(:needle)) > 0 OR instr(lower(unitId), lower(:needle)) > 0 OR instr(lower(loomNumber), lower(:needle)) > 0 OR instr(lower(COALESCE(activeBeamId,'')), lower(:needle)) > 0 ORDER BY unitId, CAST(loomNumber AS INTEGER) ASC LIMIT 60")
    fun searchLooms(needle: String): Flow<List<Powerloom>>

    @Query("SELECT * FROM powerlooms WHERE id = :loomId LIMIT 1")
    suspend fun getPowerloomById(loomId: String): Powerloom?

    @Query("SELECT * FROM powerlooms WHERE unitId = :unitId")
    suspend fun getPowerloomsByUnit(unitId: String): List<Powerloom>

    // A repeated bulk-add must never reset the active beam on an existing loom.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPowerloom(loom: Powerloom)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPowerlooms(looms: List<Powerloom>)

    @Update
    suspend fun updatePowerloom(loom: Powerloom)

    @Query("UPDATE powerlooms SET activeBeamId = :beamId WHERE id = :loomId AND (activeBeamId IS NULL OR activeBeamId = :beamId)")
    suspend fun assignBeamIfVacant(loomId: String, beamId: String): Int

    @Query("UPDATE powerlooms SET activeBeamId = NULL WHERE activeBeamId = :beamId")
    suspend fun clearBeamAssignments(beamId: String): Int

    @Query("DELETE FROM powerlooms WHERE unitId = :unitId")
    suspend fun deletePowerloomsByUnit(unitId: String)

    @Delete
    suspend fun deletePowerloom(loom: Powerloom)
}

@Dao
interface BeamDao {
    @Query("SELECT * FROM beams ORDER BY createdTime DESC")
    fun getAllBeams(): Flow<List<Beam>>

    @Query("SELECT * FROM beams ORDER BY id ASC")
    suspend fun getAllBeamsList(): List<Beam>

    @Query("SELECT * FROM beams WHERE instr(lower(id), lower(:needle)) > 0 OR instr(lower(beamNumber), lower(:needle)) > 0 OR instr(lower(beamType), lower(:needle)) > 0 OR instr(lower(status), lower(:needle)) > 0 OR instr(lower(warpingMachineId), lower(:needle)) > 0 OR instr(lower(COALESCE(unitId,'')), lower(:needle)) > 0 OR instr(lower(COALESCE(loomNumber,'')), lower(:needle)) > 0 OR instr(lower(COALESCE(warehouseLocation,'')), lower(:needle)) > 0 OR instr(lower(operatorName), lower(:needle)) > 0 OR instr(lower(COALESCE(transportedBy,'')), lower(:needle)) > 0 ORDER BY createdTime DESC LIMIT 60")
    fun searchBeams(needle: String): Flow<List<Beam>>

    @Query("SELECT * FROM beams WHERE id = :beamId")
    suspend fun getBeamById(beamId: String): Beam?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBeam(beam: Beam)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNewBeam(beam: Beam)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBeams(beams: List<Beam>)

    @Update
    suspend fun updateBeam(beam: Beam)

    @Query("DELETE FROM beams WHERE id = :beamId")
    suspend fun deleteBeamById(beamId: String)
}

@Dao
interface TakaDao {
    @Query("SELECT * FROM takas ORDER BY updateTime DESC")
    fun getAllTakas(): Flow<List<Taka>>

    @Query("SELECT * FROM takas")
    suspend fun getAllTakasList(): List<Taka>

    @Query("SELECT id, takaNumber FROM takas WHERE updateTime >= :start AND updateTime < :end AND takaNumber IS NOT NULL")
    suspend fun getNumbersForMonth(start: Long, end: Long): List<TakaNumberCandidate>

    // Read only the selected production day, not every TAKA since factory startup.
    @Query("SELECT t.* FROM takas t LEFT JOIN beams b ON t.beamId = b.id WHERE t.status = 'PRODUCED' AND t.updateTime >= :start AND t.updateTime < :end AND (:needle = '' OR instr(lower(t.id), lower(:needle)) > 0 OR instr(lower(COALESCE(t.takaNumber,'')), lower(:needle)) > 0 OR instr(lower(t.beamId), lower(:needle)) > 0 OR instr(lower(COALESCE(b.beamNumber,'')), lower(:needle)) > 0 OR instr(lower(COALESCE(b.unitId,'')), lower(:needle)) > 0) ORDER BY t.updateTime DESC, t.id DESC")
    fun observeProducedOnDay(start: Long, end: Long, needle: String): Flow<List<Taka>>

    @Query("SELECT t.* FROM takas t LEFT JOIN beams b ON t.beamId = b.id WHERE instr(lower(t.id), lower(:needle)) > 0 OR instr(lower(COALESCE(t.takaNumber,'')), lower(:needle)) > 0 OR instr(lower(t.beamId), lower(:needle)) > 0 OR instr(lower(t.status), lower(:needle)) > 0 OR instr(lower(COALESCE(b.beamNumber,'')), lower(:needle)) > 0 ORDER BY t.updateTime DESC, t.id DESC LIMIT 60")
    fun searchTakas(needle: String): Flow<List<Taka>>

    @Query("SELECT COALESCE(MAX(CAST(SUBSTR(id, 4) AS INTEGER)), 0) FROM takas WHERE id GLOB 'TK-[0-9]*'")
    suspend fun getMaxNumericTakaId(): Int

    @Query("SELECT * FROM takas WHERE beamId = :beamId ORDER BY cutNumber ASC")
    fun getTakasForBeam(beamId: String): Flow<List<Taka>>

    @Query("SELECT * FROM takas WHERE beamId = :beamId ORDER BY cutNumber ASC")
    suspend fun getTakasListForBeam(beamId: String): List<Taka>

    @Query("SELECT * FROM takas WHERE id = :takaId")
    suspend fun getTakaById(takaId: String): Taka?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTakas(takas: List<Taka>)

    @Update
    suspend fun updateTaka(taka: Taka)

    @Query("DELETE FROM takas WHERE beamId = :beamId")
    suspend fun deleteTakasByBeam(beamId: String)
}

@Dao
interface UnitFabricPrefixDao {
    @Query("SELECT * FROM unit_fabric_prefixes")
    fun getAllPrefixesFlow(): Flow<List<UnitFabricPrefix>>

    @Query("SELECT * FROM unit_fabric_prefixes")
    suspend fun getAllPrefixes(): List<UnitFabricPrefix>

    @Query("SELECT * FROM unit_fabric_prefixes WHERE unitId = :unitId AND fabricType = :fabricType LIMIT 1")
    suspend fun getPrefix(unitId: String, fabricType: String): UnitFabricPrefix?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrefix(prefix: UnitFabricPrefix)

    @Delete
    suspend fun deletePrefix(prefix: UnitFabricPrefix)
}

@Dao
interface GalaRateConfigDao {
    @Query("SELECT * FROM gala_rates ORDER BY galaName ASC")
    fun getAllGalaRates(): Flow<List<GalaRateConfig>>

    @Query("SELECT * FROM gala_rates ORDER BY galaName ASC")
    suspend fun getAllGalaRatesList(): List<GalaRateConfig>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGalaRate(config: GalaRateConfig)

    @Delete
    suspend fun deleteGalaRate(config: GalaRateConfig)
}

@Dao
interface HamalWorkerDao {
    @Query("SELECT * FROM hamal_workers ORDER BY name ASC")
    fun getAllHamalWorkers(): Flow<List<HamalWorker>>

    @Query("SELECT * FROM hamal_workers ORDER BY name ASC")
    suspend fun getAllHamalWorkersList(): List<HamalWorker>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHamalWorker(worker: HamalWorker)

    @Delete
    suspend fun deleteHamalWorker(worker: HamalWorker)
}


@Dao
interface BeamMovementDao {
    @Query("SELECT * FROM beam_movements ORDER BY occurredAt DESC, id DESC")
    fun observeMovements(): Flow<List<BeamMovement>>

    @Query("SELECT * FROM beam_movements WHERE :needle = '' OR instr(lower(beamId), lower(:needle)) > 0 OR instr(lower(beamNumber), lower(:needle)) > 0 OR instr(lower(action), lower(:needle)) > 0 OR instr(lower(COALESCE(fromLocation,'')), lower(:needle)) > 0 OR instr(lower(COALESCE(toLocation,'')), lower(:needle)) > 0 OR instr(lower(COALESCE(handledBy,'')), lower(:needle)) > 0 ORDER BY occurredAt DESC, id DESC LIMIT 300")
    fun searchRecentMovements(needle: String): Flow<List<BeamMovement>>

    @Query("SELECT * FROM beam_movements WHERE beamId = :beamId ORDER BY occurredAt ASC, id ASC")
    suspend fun forBeam(beamId: String): List<BeamMovement>

    @Query("SELECT * FROM beam_movements ORDER BY occurredAt ASC, id ASC")
    suspend fun allForBackup(): List<BeamMovement>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMovement(movement: BeamMovement): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun restoreMovements(movements: List<BeamMovement>)
}

@Dao
interface TakaAuditDao {
    @Query("SELECT * FROM taka_audit ORDER BY changedAt DESC, id DESC")
    fun observeAudit(): Flow<List<TakaAudit>>

    @Query("SELECT * FROM taka_audit WHERE :needle = '' OR instr(lower(beamId), lower(:needle)) > 0 OR instr(lower(takaId), lower(:needle)) > 0 OR instr(lower(action), lower(:needle)) > 0 OR instr(lower(oldStatus), lower(:needle)) > 0 OR instr(lower(newStatus), lower(:needle)) > 0 OR instr(lower(COALESCE(oldTakaNumber,'')), lower(:needle)) > 0 OR instr(lower(COALESCE(newTakaNumber,'')), lower(:needle)) > 0 ORDER BY changedAt DESC, id DESC LIMIT 300")
    fun searchRecentAudits(needle: String): Flow<List<TakaAudit>>

    @Query("SELECT * FROM taka_audit WHERE takaId = :takaId ORDER BY changedAt ASC, id ASC")
    suspend fun forTaka(takaId: String): List<TakaAudit>

    @Query("SELECT * FROM taka_audit ORDER BY changedAt ASC, id ASC")
    suspend fun allForBackup(): List<TakaAudit>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAudit(audit: TakaAudit): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun restoreAudits(audits: List<TakaAudit>)
}
