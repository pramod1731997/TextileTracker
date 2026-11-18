package com.example.data

import android.content.Context
import android.util.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class SupabaseSyncManager(
    private val repository: TextileRepository,
    private val context: Context
) {
    private val sharedPrefs = context.getSharedPreferences("supabase_prefs", Context.MODE_PRIVATE)

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val TAG = "SupabaseSync"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        // Detailed DDL script that users can run in Supabase SQL editor
        val SQL_SCHEMA_DDL = """
            -- 1. Create warehouse_locations table
            CREATE TABLE IF NOT EXISTS warehouse_locations (
                name TEXT PRIMARY KEY
            );

            -- 2. Create warping_machines table
            CREATE TABLE IF NOT EXISTS warping_machines (
                id TEXT PRIMARY KEY,
                "rangeStart" INTEGER NOT NULL,
                "rangeEnd" INTEGER NOT NULL,
                "operatorName" TEXT NOT NULL DEFAULT ''
            );

            -- 3. Create powerlooms table
            CREATE TABLE IF NOT EXISTS powerlooms (
                id TEXT PRIMARY KEY,
                "unitId" TEXT NOT NULL,
                "loomNumber" TEXT NOT NULL,
                "activeBeamId" TEXT
            );

            -- 4. Create beam_types table
            CREATE TABLE IF NOT EXISTS beam_types (
                name TEXT PRIMARY KEY,
                description TEXT NOT NULL,
                ends INTEGER NOT NULL,
                "defaultCuts" INTEGER NOT NULL,
                "operatorRate" NUMERIC NOT NULL
            );

            -- 5. Create beams table
            CREATE TABLE IF NOT EXISTS beams (
                id TEXT PRIMARY KEY,
                "beamNumber" TEXT NOT NULL,
                "warpingMachineId" TEXT NOT NULL,
                "beamType" TEXT NOT NULL,
                status TEXT NOT NULL,
                "warehouseLocation" TEXT,
                "unitId" TEXT,
                "loomNumber" TEXT,
                "dateString" TEXT NOT NULL,
                "totalCuts" INTEGER NOT NULL DEFAULT 9,
                ends INTEGER NOT NULL DEFAULT 0,
                "operatorRate" NUMERIC NOT NULL DEFAULT 0.0,
                "operatorName" TEXT NOT NULL DEFAULT '',
                "operatorShares" TEXT,
                "transportedBy" TEXT,
                "hamalRate" NUMERIC NOT NULL DEFAULT 0.0,
                "createdTime" BIGINT NOT NULL,
                "placementTime" BIGINT,
                "completionTime" BIGINT,
                "transportTime" BIGINT
            );

            -- Upgrade columns if upgrading an existing schema
            ALTER TABLE warping_machines ADD COLUMN IF NOT EXISTS "operatorName" TEXT NOT NULL DEFAULT '';
            ALTER TABLE beams ADD COLUMN IF NOT EXISTS "operatorName" TEXT NOT NULL DEFAULT '';
            ALTER TABLE beams ADD COLUMN IF NOT EXISTS "operatorShares" TEXT;
            ALTER TABLE beams ADD COLUMN IF NOT EXISTS "hamalRate" NUMERIC NOT NULL DEFAULT 0.0;
            ALTER TABLE beams ADD COLUMN IF NOT EXISTS "transportTime" BIGINT;

            -- 6. Create takas table
            CREATE TABLE IF NOT EXISTS takas (
                id TEXT PRIMARY KEY,
                "beamId" TEXT NOT NULL,
                "cutNumber" INTEGER NOT NULL,
                status TEXT NOT NULL,
                meter NUMERIC NOT NULL DEFAULT 0.0,
                weight NUMERIC NOT NULL DEFAULT 0.0,
                "averageWeight" NUMERIC NOT NULL DEFAULT 0.0,
                "updateTime" BIGINT,
                "takaNumber" TEXT
            );
            ALTER TABLE takas ADD COLUMN IF NOT EXISTS "takaNumber" TEXT;

            -- 7. Create unit_fabric_prefixes table
            CREATE TABLE IF NOT EXISTS unit_fabric_prefixes (
                "unitId" TEXT NOT NULL,
                "fabricType" TEXT NOT NULL,
                prefix TEXT NOT NULL,
                PRIMARY KEY ("unitId", "fabricType")
            );

            -- 8. Create gala_rates table (Hamal rates per Gala/Unit)
            CREATE TABLE IF NOT EXISTS gala_rates (
                "galaName" TEXT PRIMARY KEY,
                "hamalRate" NUMERIC NOT NULL DEFAULT 0.0
            );

            -- 9. Create hamal_workers table
            CREATE TABLE IF NOT EXISTS hamal_workers (
                name TEXT PRIMARY KEY
            );

            -- Enable Row Level Security (RLS)
            ALTER TABLE warehouse_locations ENABLE ROW LEVEL SECURITY;
            ALTER TABLE warping_machines ENABLE ROW LEVEL SECURITY;
            ALTER TABLE powerlooms ENABLE ROW LEVEL SECURITY;
            ALTER TABLE beam_types ENABLE ROW LEVEL SECURITY;
            ALTER TABLE beams ENABLE ROW LEVEL SECURITY;
            ALTER TABLE takas ENABLE ROW LEVEL SECURITY;
            ALTER TABLE unit_fabric_prefixes ENABLE ROW LEVEL SECURITY;
            ALTER TABLE gala_rates ENABLE ROW LEVEL SECURITY;
            ALTER TABLE hamal_workers ENABLE ROW LEVEL SECURITY;

            -- Idempotent policies allowing anonymous select, insert, update, delete
            DROP POLICY IF EXISTS "Allow anon select" ON warehouse_locations;
            DROP POLICY IF EXISTS "Allow anon insert" ON warehouse_locations;
            DROP POLICY IF EXISTS "Allow anon update" ON warehouse_locations;
            DROP POLICY IF EXISTS "Allow anon delete" ON warehouse_locations;
            CREATE POLICY "Allow anon select" ON warehouse_locations FOR SELECT USING (true);
            CREATE POLICY "Allow anon insert" ON warehouse_locations FOR INSERT WITH CHECK (true);
            CREATE POLICY "Allow anon update" ON warehouse_locations FOR UPDATE USING (true);
            CREATE POLICY "Allow anon delete" ON warehouse_locations FOR DELETE USING (true);

            DROP POLICY IF EXISTS "Allow anon select wm" ON warping_machines;
            DROP POLICY IF EXISTS "Allow anon insert wm" ON warping_machines;
            DROP POLICY IF EXISTS "Allow anon update wm" ON warping_machines;
            DROP POLICY IF EXISTS "Allow anon delete wm" ON warping_machines;
            CREATE POLICY "Allow anon select wm" ON warping_machines FOR SELECT USING (true);
            CREATE POLICY "Allow anon insert wm" ON warping_machines FOR INSERT WITH CHECK (true);
            CREATE POLICY "Allow anon update wm" ON warping_machines FOR UPDATE USING (true);
            CREATE POLICY "Allow anon delete wm" ON warping_machines FOR DELETE USING (true);

            DROP POLICY IF EXISTS "Allow anon select pl" ON powerlooms;
            DROP POLICY IF EXISTS "Allow anon insert pl" ON powerlooms;
            DROP POLICY IF EXISTS "Allow anon update pl" ON powerlooms;
            DROP POLICY IF EXISTS "Allow anon delete pl" ON powerlooms;
            CREATE POLICY "Allow anon select pl" ON powerlooms FOR SELECT USING (true);
            CREATE POLICY "Allow anon insert pl" ON powerlooms FOR INSERT WITH CHECK (true);
            CREATE POLICY "Allow anon update pl" ON powerlooms FOR UPDATE USING (true);
            CREATE POLICY "Allow anon delete pl" ON powerlooms FOR DELETE USING (true);

            DROP POLICY IF EXISTS "Allow anon select bt" ON beam_types;
            DROP POLICY IF EXISTS "Allow anon insert bt" ON beam_types;
            DROP POLICY IF EXISTS "Allow anon update bt" ON beam_types;
            DROP POLICY IF EXISTS "Allow anon delete bt" ON beam_types;
            CREATE POLICY "Allow anon select bt" ON beam_types FOR SELECT USING (true);
            CREATE POLICY "Allow anon insert bt" ON beam_types FOR INSERT WITH CHECK (true);
            CREATE POLICY "Allow anon update bt" ON beam_types FOR UPDATE USING (true);
            CREATE POLICY "Allow anon delete bt" ON beam_types FOR DELETE USING (true);

            DROP POLICY IF EXISTS "Allow anon select b" ON beams;
            DROP POLICY IF EXISTS "Allow anon insert b" ON beams;
            DROP POLICY IF EXISTS "Allow anon update b" ON beams;
            DROP POLICY IF EXISTS "Allow anon delete b" ON beams;
            CREATE POLICY "Allow anon select b" ON beams FOR SELECT USING (true);
            CREATE POLICY "Allow anon insert b" ON beams FOR INSERT WITH CHECK (true);
            CREATE POLICY "Allow anon update b" ON beams FOR UPDATE USING (true);
            CREATE POLICY "Allow anon delete b" ON beams FOR DELETE USING (true);

            DROP POLICY IF EXISTS "Allow anon select t" ON takas;
            DROP POLICY IF EXISTS "Allow anon insert t" ON takas;
            DROP POLICY IF EXISTS "Allow anon update t" ON takas;
            DROP POLICY IF EXISTS "Allow anon delete t" ON takas;
            CREATE POLICY "Allow anon select t" ON takas FOR SELECT USING (true);
            CREATE POLICY "Allow anon insert t" ON takas FOR INSERT WITH CHECK (true);
            CREATE POLICY "Allow anon update t" ON takas FOR UPDATE USING (true);
            CREATE POLICY "Allow anon delete t" ON takas FOR DELETE USING (true);

            DROP POLICY IF EXISTS "Allow anon select ufp" ON unit_fabric_prefixes;
            DROP POLICY IF EXISTS "Allow anon insert ufp" ON unit_fabric_prefixes;
            DROP POLICY IF EXISTS "Allow anon update ufp" ON unit_fabric_prefixes;
            DROP POLICY IF EXISTS "Allow anon delete ufp" ON unit_fabric_prefixes;
            CREATE POLICY "Allow anon select ufp" ON unit_fabric_prefixes FOR SELECT USING (true);
            CREATE POLICY "Allow anon insert ufp" ON unit_fabric_prefixes FOR INSERT WITH CHECK (true);
            CREATE POLICY "Allow anon update ufp" ON unit_fabric_prefixes FOR UPDATE USING (true);
            CREATE POLICY "Allow anon delete ufp" ON unit_fabric_prefixes FOR DELETE USING (true);

            DROP POLICY IF EXISTS "Allow anon select gr" ON gala_rates;
            DROP POLICY IF EXISTS "Allow anon insert gr" ON gala_rates;
            DROP POLICY IF EXISTS "Allow anon update gr" ON gala_rates;
            DROP POLICY IF EXISTS "Allow anon delete gr" ON gala_rates;
            CREATE POLICY "Allow anon select gr" ON gala_rates FOR SELECT USING (true);
            CREATE POLICY "Allow anon insert gr" ON gala_rates FOR INSERT WITH CHECK (true);
            CREATE POLICY "Allow anon update gr" ON gala_rates FOR UPDATE USING (true);
            CREATE POLICY "Allow anon delete gr" ON gala_rates FOR DELETE USING (true);

            DROP POLICY IF EXISTS "Allow anon select hw" ON hamal_workers;
            DROP POLICY IF EXISTS "Allow anon insert hw" ON hamal_workers;
            DROP POLICY IF EXISTS "Allow anon update hw" ON hamal_workers;
            DROP POLICY IF EXISTS "Allow anon delete hw" ON hamal_workers;
            CREATE POLICY "Allow anon select hw" ON hamal_workers FOR SELECT USING (true);
            CREATE POLICY "Allow anon insert hw" ON hamal_workers FOR INSERT WITH CHECK (true);
            CREATE POLICY "Allow anon update hw" ON hamal_workers FOR UPDATE USING (true);
            CREATE POLICY "Allow anon delete hw" ON hamal_workers FOR DELETE USING (true);
        """.trimIndent()
    }

    fun saveConfig(url: String, anonKey: String) {
        sharedPrefs.edit()
            .putString("url", url.trim().trimEnd('/'))
            .putString("anon_key", anonKey.trim())
            .apply()
    }

    fun getUrl(): String {
        return sharedPrefs.getString("url", "") ?: ""
    }

    fun getAnonKey(): String {
        return sharedPrefs.getString("anon_key", "") ?: ""
    }

    fun isConfigured(): Boolean {
        return getUrl().isNotEmpty() && getAnonKey().isNotEmpty()
    }

    suspend fun testConnection(url: String, anonKey: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val cleanUrl = url.trim().trimEnd('/')
            if (cleanUrl.isEmpty() || anonKey.trim().isEmpty()) {
                return@withContext Pair(false, "Supabase URL and Anon Key cannot be empty.")
            }

            // Test by fetching a simple table or doing a root check. Since warehouse_locations is small, we request it.
            val requestUrl = "$cleanUrl/rest/v1/warehouse_locations?limit=1"
            val request = Request.Builder()
                .url(requestUrl)
                .addHeader("apikey", anonKey.trim())
                .addHeader("Authorization", "Bearer ${anonKey.trim()}")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    return@withContext Pair(true, "Successfully connected to Supabase!")
                } else {
                    val body = response.body?.string() ?: ""
                    Log.e(TAG, "Test connection failed: Code ${response.code}, Body: $body")
                    if (response.code == 404) {
                        return@withContext Pair(true, "Connected, but tables not found. Please run the SQL DDL schema in Supabase first!")
                    }
                    if (response.code == 401 || response.code == 403) {
                        return@withContext Pair(false, "Authentication failure. Check your Anon Service Key.")
                    }
                    return@withContext Pair(false, "Failed to connect: HTTP ${response.code} ${response.message}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Test connection error", e)
            return@withContext Pair(false, "Connection error: ${e.localizedMessage ?: "Please check your URL configuration (must start with https://)"}")
        }
    }

    suspend fun pushToSupabase(
        onProgress: (String) -> Unit
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val url = getUrl()
        val anonKey = getAnonKey()
        if (url.isEmpty() || anonKey.isEmpty()) {
            return@withContext Pair(false, "Supabase is not configured. Go to Settings and set your credentials first.")
        }

        try {
            // Fetch local database state
            onProgress("Querying local data...")
            val locations = repository.allWarehouseLocations.firstOrNull() ?: emptyList()
            val machines = repository.allMachines.firstOrNull() ?: emptyList()
            val looms = repository.allPowerlooms.firstOrNull() ?: emptyList()
            val beamTypes = repository.allBeamTypes.firstOrNull() ?: emptyList()
            val beams = repository.allBeams.firstOrNull() ?: emptyList()
            val takas = repository.allTakas.firstOrNull() ?: emptyList()
            val prefixes = repository.allPrefixes.firstOrNull() ?: emptyList()
            val galaRates = repository.allGalaRates.firstOrNull() ?: emptyList()
            val hamalWorkers = repository.allHamalWorkers.firstOrNull() ?: emptyList()

            // Helper to execute upserts
            suspend fun upsertTable(tableName: String, jsonArray: JSONArray): Boolean {
                if (jsonArray.length() == 0) return true
                val requestUrl = "$url/rest/v1/$tableName"
                val requestBody = jsonArray.toString().toRequestBody(JSON_MEDIA_TYPE)
                
                val request = Request.Builder()
                    .url(requestUrl)
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $anonKey")
                    .addHeader("Prefer", "resolution=merge-duplicates")
                    .post(requestBody)
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val body = response.body?.string() ?: ""
                        Log.e(TAG, "Upsert failed for $tableName: ${response.code} $body")
                        throw IOException("Failed to upsert $tableName (HTTP ${response.code}): $body")
                    }
                }
                return true
            }

            // 1. Warehouse Locations
            onProgress("Uploading warehouse locations...")
            val locationsArray = JSONArray()
            locations.forEach {
                val obj = JSONObject()
                obj.put("name", it.name)
                locationsArray.put(obj)
            }
            upsertTable("warehouse_locations", locationsArray)

            // 2. Warping Machines
            onProgress("Uploading warping machines...")
            val machinesArray = JSONArray()
            machines.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("rangeStart", it.rangeStart)
                obj.put("rangeEnd", it.rangeEnd)
                obj.put("operatorName", it.operatorName)
                machinesArray.put(obj)
            }
            upsertTable("warping_machines", machinesArray)

            // 3. Powerlooms
            onProgress("Uploading powerlooms...")
            val loomsArray = JSONArray()
            looms.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("unitId", it.unitId)
                obj.put("loomNumber", it.loomNumber)
                obj.put("activeBeamId", it.activeBeamId ?: JSONObject.NULL)
                loomsArray.put(obj)
            }
            upsertTable("powerlooms", loomsArray)

            // 4. Beam Types
            onProgress("Uploading beam type configs...")
            val beamTypesArray = JSONArray()
            beamTypes.forEach {
                val obj = JSONObject()
                obj.put("name", it.name)
                obj.put("description", it.description)
                obj.put("ends", it.ends)
                obj.put("defaultCuts", it.defaultCuts)
                obj.put("operatorRate", it.operatorRate)
                beamTypesArray.put(obj)
            }
            upsertTable("beam_types", beamTypesArray)

            // 5. Beams
            onProgress("Uploading beams...")
            val beamsArray = JSONArray()
            beams.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("beamNumber", it.beamNumber)
                obj.put("warpingMachineId", it.warpingMachineId)
                obj.put("beamType", it.beamType)
                obj.put("status", it.status)
                obj.put("warehouseLocation", it.warehouseLocation ?: JSONObject.NULL)
                obj.put("unitId", it.unitId ?: JSONObject.NULL)
                obj.put("loomNumber", it.loomNumber ?: JSONObject.NULL)
                obj.put("dateString", it.dateString)
                obj.put("totalCuts", it.totalCuts)
                obj.put("ends", it.ends)
                obj.put("operatorRate", it.operatorRate)
                obj.put("operatorName", it.operatorName)
                obj.put("operatorShares", it.operatorShares ?: JSONObject.NULL)
                obj.put("transportedBy", it.transportedBy ?: JSONObject.NULL)
                obj.put("hamalRate", it.hamalRate)
                obj.put("createdTime", it.createdTime)
                obj.put("placementTime", it.placementTime ?: JSONObject.NULL)
                obj.put("completionTime", it.completionTime ?: JSONObject.NULL)
                obj.put("transportTime", it.transportTime ?: JSONObject.NULL)
                beamsArray.put(obj)
            }
            upsertTable("beams", beamsArray)

            // 6. Takas
            onProgress("Uploading produced cuts (takas)...")
            val takasArray = JSONArray()
            takas.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("beamId", it.beamId)
                obj.put("cutNumber", it.cutNumber)
                obj.put("status", it.status)
                obj.put("meter", it.meter)
                obj.put("weight", it.weight)
                obj.put("averageWeight", it.averageWeight)
                obj.put("updateTime", it.updateTime ?: JSONObject.NULL)
                obj.put("takaNumber", it.takaNumber ?: JSONObject.NULL)
                takasArray.put(obj)
            }
            upsertTable("takas", takasArray)

            // 7. Unit fabric prefixes
            onProgress("Uploading unit fabric prefixes...")
            val prefixesArray = JSONArray()
            prefixes.forEach {
                val obj = JSONObject()
                obj.put("unitId", it.unitId)
                obj.put("fabricType", it.fabricType)
                obj.put("prefix", it.prefix)
                prefixesArray.put(obj)
            }
            upsertTable("unit_fabric_prefixes", prefixesArray)

            // 8. Gala Rates (optional if remote schema upgraded)
            if (galaRates.isNotEmpty()) {
                onProgress("Uploading Gala Hamal rates...")
                val galaArray = JSONArray()
                galaRates.forEach {
                    val obj = JSONObject()
                    obj.put("galaName", it.galaName)
                    obj.put("hamalRate", it.hamalRate)
                    galaArray.put(obj)
                }
                upsertTable("gala_rates", galaArray)
            }

            // 9. Hamal Workers
            if (hamalWorkers.isNotEmpty()) {
                onProgress("Uploading Hamal workers...")
                val hamalsArray = JSONArray()
                hamalWorkers.forEach {
                    val obj = JSONObject()
                    obj.put("name", it.name)
                    hamalsArray.put(obj)
                }
                upsertTable("hamal_workers", hamalsArray)
            }

            onProgress("Finishing sync...")
            return@withContext Pair(true, "All tables upserted to Supabase successfully!")
        } catch (e: Exception) {
            Log.e(TAG, "Push sync error", e)
            val msg = e.localizedMessage ?: "Unknown database transmission error"
            val hints = if (msg.contains("404")) {
                "\n\nHint: It looks like the tables do not exist yet. Please view the 'SQL Schema DDL' and run it in the Supabase SQL editor!"
            } else ""
            return@withContext Pair(false, "Push failed: $msg$hints")
        }
    }

    suspend fun pullFromSupabase(
        onProgress: (String) -> Unit
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val url = getUrl()
        val anonKey = getAnonKey()
        if (url.isEmpty() || anonKey.isEmpty()) {
            return@withContext Pair(false, "Supabase is not configured. Go to Settings and set your credentials first.")
        }

        try {
            suspend fun fetchTable(tableName: String, optional: Boolean = false): JSONArray {
                val requestUrl = "$url/rest/v1/$tableName"
                val request = Request.Builder()
                    .url(requestUrl)
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $anonKey")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val body = response.body?.string() ?: ""
                        if (optional && response.code == 404) {
                            Log.w(TAG, "Optional table $tableName not found on remote; skipping")
                            return JSONArray()
                        }
                        Log.e(TAG, "Fetch failed for $tableName: ${response.code} $body")
                        throw IOException("Failed to fetch $tableName (HTTP ${response.code}): $body")
                    }
                    val rawJson = response.body?.string() ?: "[]"
                    return JSONArray(rawJson)
                }
            }

            // 1. Warehouse Locations
            onProgress("Fetching warehouse locations...")
            val locationsList = mutableListOf<WarehouseLocation>()
            val locationsJson = fetchTable("warehouse_locations")
            for (i in 0 until locationsJson.length()) {
                val obj = locationsJson.getJSONObject(i)
                val name = obj.optString("name", "").trim()
                if (name.isNotEmpty()) {
                    locationsList.add(WarehouseLocation(name))
                }
            }

            // 2. Warping Machines
            onProgress("Fetching warping machines...")
            val machinesList = mutableListOf<WarpingMachine>()
            val machinesJson = fetchTable("warping_machines")
            for (i in 0 until machinesJson.length()) {
                val obj = machinesJson.getJSONObject(i)
                val id = obj.optString("id", "").trim()
                if (id.isNotEmpty()) {
                    machinesList.add(
                        WarpingMachine(
                            id = id,
                            rangeStart = obj.optInt("rangeStart", 0),
                            rangeEnd = obj.optInt("rangeEnd", 9999),
                            operatorName = obj.optString("operatorName", "")
                        )
                    )
                }
            }

            // 3. Powerlooms
            onProgress("Fetching powerlooms...")
            val loomsList = mutableListOf<Powerloom>()
            val loomsJson = fetchTable("powerlooms")
            for (i in 0 until loomsJson.length()) {
                val obj = loomsJson.getJSONObject(i)
                val id = obj.optString("id", "").trim()
                if (id.isNotEmpty()) {
                    loomsList.add(
                        Powerloom(
                            id = id,
                            unitId = obj.optString("unitId", "Unit 1"),
                            loomNumber = obj.optString("loomNumber", ""),
                            activeBeamId = if (obj.isNull("activeBeamId")) null else obj.optString("activeBeamId", "").trim().takeIf { it.isNotEmpty() }
                        )
                    )
                }
            }

            // 4. Beam Types
            onProgress("Fetching beam types...")
            val beamTypesList = mutableListOf<BeamTypeConfig>()
            val beamTypesJson = fetchTable("beam_types")
            for (i in 0 until beamTypesJson.length()) {
                val obj = beamTypesJson.getJSONObject(i)
                val name = obj.optString("name", "").trim()
                if (name.isNotEmpty()) {
                    beamTypesList.add(
                        BeamTypeConfig(
                            name = name,
                            description = obj.optString("description", ""),
                            ends = obj.optInt("ends", 0),
                            defaultCuts = obj.optInt("defaultCuts", 9),
                            operatorRate = obj.optDouble("operatorRate", 0.0)
                        )
                    )
                }
            }

            // 5. Beams
            onProgress("Fetching beams...")
            val beamsList = mutableListOf<Beam>()
            val beamsJson = fetchTable("beams")
            for (i in 0 until beamsJson.length()) {
                val obj = beamsJson.getJSONObject(i)
                val id = obj.optString("id", "").trim()
                if (id.isNotEmpty()) {
                    beamsList.add(
                        Beam(
                            id = id,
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

            // 6. Takas
            onProgress("Fetching produced cuts (takas)...")
            val takasList = mutableListOf<Taka>()
            val takasJson = fetchTable("takas")
            for (i in 0 until takasJson.length()) {
                val obj = takasJson.getJSONObject(i)
                val id = obj.optString("id", "").trim()
                if (id.isNotEmpty()) {
                    takasList.add(
                        Taka(
                            id = id,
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

            // 7. Unit Fabric Prefixes
            onProgress("Fetching fabric prefixes...")
            val prefixesList = mutableListOf<UnitFabricPrefix>()
            val prefixesJson = fetchTable("unit_fabric_prefixes")
            for (i in 0 until prefixesJson.length()) {
                val obj = prefixesJson.getJSONObject(i)
                val unitId = obj.optString("unitId", "").trim()
                val fabricType = obj.optString("fabricType", "").trim()
                if (unitId.isNotEmpty() && fabricType.isNotEmpty()) {
                    prefixesList.add(
                        UnitFabricPrefix(
                            unitId = unitId,
                            fabricType = fabricType,
                            prefix = obj.optString("prefix", "")
                        )
                    )
                }
            }

            // 8. Gala Rates (optional for backward compatibility)
            onProgress("Fetching Gala Hamal rates...")
            val galaRatesList = mutableListOf<GalaRateConfig>()
            val galaRatesJson = fetchTable("gala_rates", optional = true)
            for (i in 0 until galaRatesJson.length()) {
                val obj = galaRatesJson.getJSONObject(i)
                val galaName = obj.optString("galaName", "").trim()
                if (galaName.isNotEmpty()) {
                    galaRatesList.add(
                        GalaRateConfig(
                            galaName = galaName,
                            hamalRate = obj.optDouble("hamalRate", 0.0)
                        )
                    )
                }
            }

            // 9. Hamal Workers (optional for backward compatibility)
            onProgress("Fetching Hamal workers...")
            val hamalWorkersList = mutableListOf<HamalWorker>()
            val hamalWorkersJson = fetchTable("hamal_workers", optional = true)
            for (i in 0 until hamalWorkersJson.length()) {
                val obj = hamalWorkersJson.getJSONObject(i)
                val name = obj.optString("name", "").trim()
                if (name.isNotEmpty()) {
                    hamalWorkersList.add(HamalWorker(name = name))
                }
            }

            onProgress("Replacing local database...")
            // Replace local SQLite database contents in a transaction
            repository.restoreAllData(
                locations = locationsList,
                machines = machinesList,
                looms = loomsList,
                beams = beamsList,
                beamTypes = beamTypesList,
                takas = takasList,
                prefixes = prefixesList,
                galaRates = galaRatesList,
                hamalWorkers = hamalWorkersList
            )

            return@withContext Pair(true, "Successfully restored local database with data downloaded from Supabase!")
        } catch (e: Exception) {
            Log.e(TAG, "Pull sync error", e)
            val msg = e.localizedMessage ?: "Unknown database download error"
            val hints = if (msg.contains("404")) {
                "\n\nHint: It looks like the tables do not exist yet. Please view the 'SQL Schema DDL' and run it in the Supabase SQL editor!"
            } else ""
            return@withContext Pair(false, "Pull failed: $msg$hints")
        }
    }
}
