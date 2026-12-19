package com.reau.app.trips

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 100% local persistence for recorded motorcycle rides.
 * Stored in internal app storage (`filesDir/trips/trips.json`, excluded from cloud backups).
 */
class TripRepository(private val file: File) {
    private val lock = Any()
    private val _trips = MutableStateFlow<List<TripRecord>>(emptyList())
    val trips: StateFlow<List<TripRecord>> = _trips.asStateFlow()

    init {
        _trips.value = readFromDisk()
    }

    fun saveTrip(record: TripRecord) {
        synchronized(lock) {
            val updated = (listOf(record) + _trips.value).take(MAX_STORED_TRIPS)
            _trips.value = updated
            writeToDisk(updated)
        }
    }

    fun deleteTrip(id: String) {
        synchronized(lock) {
            val updated = _trips.value.filterNot { it.id == id }
            _trips.value = updated
            writeToDisk(updated)
        }
    }

    fun restoreTrip(record: TripRecord) {
        synchronized(lock) {
            if (_trips.value.any { it.id == record.id }) return
            val updated = (_trips.value + record)
                .sortedByDescending { it.startedAtMs }
                .take(MAX_STORED_TRIPS)
            _trips.value = updated
            writeToDisk(updated)
        }
    }

    fun clearAll() {
        synchronized(lock) {
            _trips.value = emptyList()
            runCatching { if (file.exists()) file.delete() }
        }
    }

    private fun readFromDisk(): List<TripRecord> = runCatching {
        if (!file.exists()) return emptyList()
        val raw = file.readText()
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val ptsArr = obj.optJSONArray("points")
                val points = if (ptsArr == null) {
                    emptyList()
                } else {
                    buildList(ptsArr.length()) {
                        for (j in 0 until ptsArr.length()) {
                            val p = ptsArr.getJSONObject(j)
                            add(
                                TripPoint(
                                    lat = p.getDouble("lat"),
                                    lng = p.getDouble("lng"),
                                    speedMps = p.optDouble("spd", 0.0).toFloat(),
                                    timestampMs = p.getLong("ts"),
                                ),
                            )
                        }
                    }
                }
                add(
                    TripRecord(
                        id = obj.getString("id"),
                        startedAtMs = obj.getLong("start"),
                        endedAtMs = obj.getLong("end"),
                        durationMs = obj.getLong("dur"),
                        distanceMeters = obj.getDouble("dist"),
                        avgSpeedMps = obj.optDouble("avg", 0.0).toFloat(),
                        maxSpeedMps = obj.optDouble("max", 0.0).toFloat(),
                        routePoints = points,
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun writeToDisk(list: List<TripRecord>) {
        runCatching {
            file.parentFile?.mkdirs()
            val arr = JSONArray()
            for (t in list) {
                val obj = JSONObject()
                obj.put("id", t.id)
                obj.put("start", t.startedAtMs)
                obj.put("end", t.endedAtMs)
                obj.put("dur", t.durationMs)
                obj.put("dist", t.distanceMeters)
                obj.put("avg", t.avgSpeedMps.toDouble())
                obj.put("max", t.maxSpeedMps.toDouble())
                val pts = JSONArray()
                for (p in t.routePoints) {
                    val po = JSONObject()
                    po.put("lat", p.lat)
                    po.put("lng", p.lng)
                    po.put("spd", p.speedMps.toDouble())
                    po.put("ts", p.timestampMs)
                    pts.put(po)
                }
                obj.put("points", pts)
                arr.put(obj)
            }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(file)) {
                file.writeText(arr.toString())
                tmp.delete()
            }
        }
    }

    companion object {
        private const val MAX_STORED_TRIPS = 200
        @Volatile private var instance: TripRepository? = null

        fun open(context: Context): TripRepository = instance ?: synchronized(this) {
            instance ?: TripRepository(File(File(context.applicationContext.filesDir, "trips"), "trips.json"))
                .also { instance = it }
        }
    }
}
