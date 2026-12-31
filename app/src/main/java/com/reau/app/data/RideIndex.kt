package com.reau.app.data

import com.reau.app.BuildConfig
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import java.util.zip.CRC32
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent structured index of completed rides (`diag/rides-index.jsonl`), written asynchronously at
 * projection stop so the in-app diagnostics explorer can compare historical rides instantaneously without
 * scanning multi-megabyte `.log` files.
 */
object RideIndex {
    private const val FILE_NAME = "rides-index.jsonl"
    private const val MAX_RIDES_KEPT = 120

    data class RideRecord(
        val rideId: String,
        val startedWallMs: Long,
        val endedWallMs: Long,
        val durationMs: Long,
        val streamingMs: Long,
        val dashDrops: Int,
        val aaDrops: Int,
        val dashRetries: Int,
        val watchdogs: Int,
        val frames: Long,
        val noImageMs: Long,
        val thermalMax: String,
        val batteryStart: Int?,
        val batteryEnd: Int?,
        val powerSaveOn: Boolean?,
        val incidentCount: Int,
        val topCorrelations: List<String>,
        val summaryLine: String,
        val appVersion: String = "${BuildConfig.VERSION_NAME} (${BuildConfig.GIT_COMMIT})",
        val crc32: String = "",
    )

    private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "ride-index-writer") }

    fun recordAsync(dir: File?, record: RideRecord) {
        if (dir == null) return
        io.execute {
            runCatching {
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, FILE_NAME)
                val existing = if (file.exists()) {
                    file.readLines(Charsets.UTF_8).filter { it.isNotBlank() }
                } else {
                    emptyList()
                }
                val payload = toJson(record, includeCrc = false).toString()
                val checked = record.copy(crc32 = crc32Hex(payload))
                val json = toJson(checked, includeCrc = true).toString()
                val kept = (existing + json).takeLast(MAX_RIDES_KEPT)
                file.writeText(kept.joinToString("\n", postfix = "\n"), Charsets.UTF_8)
            }
        }
    }

    /** Reads recorded rides newest first (call off main thread). */
    fun loadRides(dir: File?, limit: Int = 50): List<RideRecord> {
        if (dir == null || !dir.isDirectory) return emptyList()
        val file = File(dir, FILE_NAME)
        if (!file.isFile) return emptyList()
        val lines = runCatching { file.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
        return lines.asReversed()
            .asSequence()
            .filter { it.isNotBlank() }
            .mapNotNull(::parseLine)
            .take(limit)
            .toList()
    }

    private fun toJson(r: RideRecord, includeCrc: Boolean): JSONObject = JSONObject().apply {
        put("rideId", r.rideId)
        put("startedWallMs", r.startedWallMs)
        put("endedWallMs", r.endedWallMs)
        put("durationMs", r.durationMs)
        put("streamingMs", r.streamingMs)
        put("dashDrops", r.dashDrops)
        put("aaDrops", r.aaDrops)
        put("dashRetries", r.dashRetries)
        put("watchdogs", r.watchdogs)
        put("frames", r.frames)
        put("noImageMs", r.noImageMs)
        put("thermalMax", r.thermalMax)
        if (r.batteryStart != null) put("batteryStart", r.batteryStart)
        if (r.batteryEnd != null) put("batteryEnd", r.batteryEnd)
        if (r.powerSaveOn != null) put("powerSaveOn", r.powerSaveOn)
        put("incidentCount", r.incidentCount)
        put("topCorrelations", JSONArray(r.topCorrelations))
        put("summaryLine", r.summaryLine)
        put("appVersion", r.appVersion)
        if (includeCrc && r.crc32.isNotEmpty()) put("crc32", r.crc32)
    }

    private fun crc32Hex(text: String): String {
        val crc = CRC32()
        crc.update(text.toByteArray(Charsets.UTF_8))
        return String.format(Locale.US, "%08x", crc.value)
    }

    internal fun parseLine(line: String): RideRecord? = runCatching {
        val o = JSONObject(line)
        val storedCrc = o.optString("crc32", "")
        if (storedCrc.isNotEmpty()) {
            val checkObj = JSONObject(line)
            checkObj.remove("crc32")
            if (crc32Hex(checkObj.toString()) != storedCrc) return null
        }
        val corrs = o.optJSONArray("topCorrelations")?.let { arr ->
            List(arr.length()) { arr.optString(it) }.filter { it.isNotEmpty() }
        }.orEmpty()
        RideRecord(
            rideId = o.optString("rideId"),
            startedWallMs = o.optLong("startedWallMs"),
            endedWallMs = o.optLong("endedWallMs"),
            durationMs = o.optLong("durationMs"),
            streamingMs = o.optLong("streamingMs"),
            dashDrops = o.optInt("dashDrops"),
            aaDrops = o.optInt("aaDrops"),
            dashRetries = o.optInt("dashRetries"),
            watchdogs = o.optInt("watchdogs"),
            frames = o.optLong("frames"),
            noImageMs = o.optLong("noImageMs"),
            thermalMax = o.optString("thermalMax", "?"),
            batteryStart = if (o.has("batteryStart")) o.optInt("batteryStart") else null,
            batteryEnd = if (o.has("batteryEnd")) o.optInt("batteryEnd") else null,
            powerSaveOn = if (o.has("powerSaveOn")) o.optBoolean("powerSaveOn") else null,
            incidentCount = o.optInt("incidentCount"),
            topCorrelations = corrs,
            summaryLine = o.optString("summaryLine"),
            appVersion = o.optString("appVersion", "?"),
            crc32 = storedCrc,
        )
    }.getOrNull()
}
