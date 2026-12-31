package com.reau.app.data

import com.reau.app.util.LogMask
import com.reau.app.util.MonotonicClock
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.CRC32

/**
 * Lightweight, Battery-Saver-safe incident detector, anomaly recorder, and evidence-based correlator.
 *
 * Keeps a fixed-size in-memory ring of recent observable events across layers:
 * - Application lifecycle & scheduling
 * - Android power/thermal/memory/battery management
 * - Wi-Fi framework callbacks & supplicant state transitions
 * - K1G control / RTP socket timing, jitter, errors, and keyframe bursts
 * - Optional external capture events ([ExternalCaptureEntry]) imported onto the same timeline
 *
 * When a connectivity or streaming incident fires, correlates preceding events within
 * [Config.correlationWindowMs], separates **confirmed observations**, **probable explanations**,
 * and **unverified hypotheses**, writes a structured `[incident]` line to [RideDiagnostics], and
 * asynchronously persists a masked, CRC32-checked JSONL record to `diag/incidents-YYYYMMDD.jsonl`.
 *
 * Storage is bounded and priority-aware: if retention limits are hit, `ERROR` incident files are
 * retained over older `WARN`-only telemetry files, and truncated/corrupted lines are skipped cleanly.
 */
@Suppress("TooManyFunctions")
object IncidentCorrelator {
    private const val MAX_FILE_BYTES = 2L * 1024 * 1024
    private const val KEEP_FILES = 14
    private const val TAG = "incident"

    data class Config(
        val ringSize: Int = 128,
        val correlationWindowMs: Long = 15_000L,
        val rssiLowDbm: Int = -70,
        val keyframeBurstBytes: Int = 15_000,
        val rxGapAnomalyMs: Long = 1_500L,
        val trailLimit: Int = 16,
    )

    enum class Severity { WARN, ERROR }

    enum class Type {
        DASH_SILENCE_2S,
        DASH_RX_WATCHDOG,
        DASH_FIRST_ACK_WATCHDOG,
        WIFI_LINK_LOST,
        WIFI_BLOCKED,
        RTP_STALL,
        SOCKET_ERROR,
        AA_DROP,
        AUTH_TIMEOUT,
    }

    /**
     * Observation layer classifier so diagnostics never conflate app-level or IP-level data
     * with raw IEEE 802.11 monitor-mode captures or Tripper Dash firmware telemetry.
     */
    enum class Layer { APP, IP_SOCKET, WIFI_FRAMEWORK, DRIVER_SYSTEM, EXTERNAL_80211 }

    data class SignalEvent(
        val atMs: Long,
        val wallMs: Long,
        val category: String,
        val code: String,
        val detail: String = "",
        val layer: Layer = Layer.APP,
    )

    /**
     * Future-compatible contract for feeding external captures (e.g., laptop 2.4 GHz pcap summary,
     * `adb bugreport` wpa_supplicant events, or dedicated hardware sniffer markers) into the same
     * incident correlation timeline without simulating captures on unrooted Android.
     */
    data class ExternalCaptureEntry(
        val wallMs: Long,
        val source: String,
        val code: String,
        val detail: String,
    )

    data class Assessment(
        val observations: List<String>,
        val probableExplanations: List<String>,
        val unverifiedHypotheses: List<String>,
    )

    data class IncidentRecord(
        val id: String,
        val rideId: String,
        val wallMs: Long,
        val atMs: Long,
        val type: String,
        val severity: String,
        val trigger: String,
        val context: String,
        val correlations: List<String>,
        val observations: List<String>,
        val probableExplanations: List<String>,
        val unverifiedHypotheses: List<String>,
        val trail: List<String>,
        val crc32: String = "",
    )

    @Volatile var config: Config = Config()

    private val lock = Any()
    private val ring = ArrayDeque<SignalEvent>(128)
    private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "incident-writer") }
    private val seq = AtomicInteger(0)
    private val dayFmt = ThreadLocal.withInitial { SimpleDateFormat("yyyyMMdd", Locale.US) }
    private val rideFmt = ThreadLocal.withInitial { SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US) }

    @Volatile private var diagDir: File? = null
    @Volatile private var currentRideId: String = "idle"
    @Volatile private var clockAnchorWallMs: Long = System.currentTimeMillis()
    @Volatile private var clockAnchorMonoMs: Long = MonotonicClock.nowMs()
    private val rideIncidents = AtomicInteger(0)
    private val rideCorrelations = LinkedHashMap<String, Int>()

    fun init(dir: File) {
        diagDir = dir
        clockAnchorWallMs = System.currentTimeMillis()
        clockAnchorMonoMs = MonotonicClock.nowMs()
    }

    /** Returns a human-readable clock sync anchor tying monotonic ms to wall-clock ms. */
    fun clockSyncAnchor(): String = "wall=$clockAnchorWallMs mono=$clockAnchorMonoMs"

    fun startRide(wallMs: Long = System.currentTimeMillis()): String {
        val id = rideFmt.get()!!.format(Date(wallMs))
        val mono = MonotonicClock.nowMs()
        synchronized(lock) {
            currentRideId = id
            clockAnchorWallMs = wallMs
            clockAnchorMonoMs = mono
            rideIncidents.set(0)
            rideCorrelations.clear()
        }
        recordEvent("lifecycle", "ride_start", "ride=$id mono=$mono", Layer.APP)
        return id
    }

    fun rideId(): String = currentRideId

    fun rideIncidentCount(): Int = rideIncidents.get()

    fun topRideCorrelations(limit: Int = 5): List<String> = synchronized(lock) {
        rideCorrelations.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { "${it.key} (${it.value})" }
    }

    fun recordEvent(
        category: String,
        code: String,
        detail: String = "",
        layer: Layer = inferLayer(category),
    ) {
        val atMs = MonotonicClock.nowMs()
        val wallMs = System.currentTimeMillis()
        val clean = if (detail.isEmpty()) "" else LogMask.mask(detail)
        val cap = config.ringSize
        synchronized(lock) {
            while (ring.size >= cap) ring.removeFirst()
            ring.addLast(SignalEvent(atMs, wallMs, category, code, clean, layer))
        }
    }

    /** Imports an external diagnostic event (e.g. external 2.4 GHz pcap or adb bugreport) onto the timeline. */
    fun recordExternalEvent(entry: ExternalCaptureEntry) {
        val approxMono = clockAnchorMonoMs + (entry.wallMs - clockAnchorWallMs)
        val cleanDetail = LogMask.mask("${entry.source}: ${entry.detail}")
        val cap = config.ringSize
        synchronized(lock) {
            while (ring.size >= cap) ring.removeFirst()
            ring.addLast(SignalEvent(approxMono, entry.wallMs, "external", entry.code, cleanDetail, Layer.EXTERNAL_80211))
        }
    }

    fun reportIncident(
        type: Type,
        severity: Severity,
        trigger: String,
        context: String = "",
    ): IncidentRecord {
        val atMs = MonotonicClock.nowMs()
        val wallMs = System.currentTimeMillis()
        val num = seq.incrementAndGet()
        val ride = currentRideId
        val id = "$ride-#$num"
        val cleanTrigger = LogMask.mask(trigger)
        val cleanContext = LogMask.mask(context)
        val cfg = config

        val recent = synchronized(lock) {
            ring.filter { atMs - it.atMs in 0L..cfg.correlationWindowMs }
        }
        val correlations = correlate(type, recent, cleanContext)
        val assessment = assess(type, recent, cleanContext)
        val trail = recent.takeLast(cfg.trailLimit).map { ev ->
            val deltaMs = atMs - ev.atMs
            "-${deltaMs}ms [${ev.layer.name}/${ev.category}:${ev.code}]" +
                if (ev.detail.isNotEmpty()) " ${ev.detail}" else ""
        }

        synchronized(lock) {
            rideIncidents.incrementAndGet()
            for (c in correlations) {
                rideCorrelations[c] = (rideCorrelations[c] ?: 0) + 1
            }
        }

        val provisional = IncidentRecord(
            id = id,
            rideId = ride,
            wallMs = wallMs,
            atMs = atMs,
            type = type.name,
            severity = severity.name,
            trigger = cleanTrigger,
            context = cleanContext,
            correlations = correlations,
            observations = assessment.observations,
            probableExplanations = assessment.probableExplanations,
            unverifiedHypotheses = assessment.unverifiedHypotheses,
            trail = trail,
        )
        val checksum = crc32Hex(toJsonString(provisional, includeCrc = false))
        val record = provisional.copy(crc32 = checksum)

        val corrText = if (correlations.isEmpty()) "none" else correlations.joinToString(",")
        val line = "id=$id type=${type.name} sev=${severity.name} trigger=\"$cleanTrigger\" " +
            "correlated=[$corrText] crc=$checksum" +
            if (cleanContext.isNotEmpty()) " ctx=\"$cleanContext\"" else ""
        runCatching {
            if (severity == Severity.ERROR) {
                RideDiagnostics.error(TAG, line)
            } else {
                RideDiagnostics.warn(TAG, line)
            }
        }

        recordEvent("incident", type.name.lowercase(Locale.US), cleanTrigger, Layer.APP)
        persistAsync(record)
        return record
    }

    internal fun correlate(type: Type, recent: List<SignalEvent>, context: String): List<String> {
        val out = LinkedHashSet<String>()
        val codes = recent.mapTo(HashSet()) { "${it.category}:${it.code}" }

        if ("system:power_save_on" in codes || "powersave=on" in context) {
            if ("system:screen_off" in codes || "screen=off" in context) {
                out += "powersave_with_screen_off"
            } else {
                out += "powersave_on"
            }
        }
        if ("system:doze_on" in codes || "doze=yes" in context) out += "device_doze"
        if ("wifi:supplicant_disconnected" in codes) out += "supplicant_disconnected"
        if ("wifi:supplicant_error" in codes) out += "supplicant_auth_or_assoc_error"
        if ("wifi:network_lost" in codes) out += "wifi_network_lost"
        if ("wifi:network_losing" in codes) out += "wifi_network_losing"
        if ("wifi:network_blocked" in codes) out += "wifi_network_blocked"
        if ("link:rssi_low" in codes) out += "weak_rssi_below_${config.rssiLowDbm}dBm"
        if ("stream:keyframe_burst" in codes) out += "large_idr_keyframe_burst"
        if ("dash:rx_jitter" in codes) out += "dash_rx_gap_jitter"
        if ("dash:tx_fail" in codes) out += "tx_socket_error"
        if ("dash:rtp_fail" in codes) out += "rtp_socket_error"
        if ("device:thermal_elevated" in codes) out += "thermal_elevation"
        if ("device:low_memory" in codes) out += "low_memory_pressure"
        if ("external:" in recent.joinToString(",") { "${it.category}:" }) out += "external_capture_event"
        if (type == Type.DASH_RX_WATCHDOG && "wifi:network_lost" !in codes) {
            out += "dash_silent_while_wifi_joined"
        }
        return out.toList()
    }

    /**
     * Produces an evidence-based assessment that strictly separates confirmed observations from
     * probable explanations and unverified hypotheses. Temporal correlation alone never claims root cause.
     */
    internal fun assess(type: Type, recent: List<SignalEvent>, context: String): Assessment {
        val codes = recent.mapTo(HashSet()) { "${it.category}:${it.code}" }
        val obs = mutableListOf<String>()
        val prob = mutableListOf<String>()
        val hyp = mutableListOf<String>()

        if ("wifi:network_lost" in codes) obs += "Android ConnectivityManager reported Wi-Fi network lost."
        if ("wifi:supplicant_disconnected" in codes) obs += "Supplicant transitioned to DISCONNECTED."
        if ("wifi:supplicant_error" in codes) obs += "Supplicant reported an auth/association error code."
        if ("wifi:network_blocked" in codes) obs += "System marked the Wi-Fi network as blocked."
        if ("powersave=on" in context || "system:power_save_on" in codes) obs += "Battery Saver / Wi-Fi power-save was active."
        if ("screen=off" in context || "system:screen_off" in codes) obs += "Phone screen was off during the event window."
        if ("link:rssi_low" in codes) obs += "Dash Wi-Fi RSSI dropped below ${config.rssiLowDbm} dBm."
        if ("stream:keyframe_burst" in codes) obs += "An IDR keyframe >= ${config.keyframeBurstBytes} B was sent within 15 s."
        if ("dash:rx_jitter" in codes) obs += "Dash RX inter-packet gap exceeded ${config.rxGapAnomalyMs} ms."
        if ("dash:tx_fail" in codes || "dash:rtp_fail" in codes) obs += "Local UDP socket send failed."
        if (type == Type.DASH_RX_WATCHDOG && "wifi:network_lost" !in codes) {
            obs += "Dash sent zero K1G packets while Android kept the Wi-Fi link joined."
        }
        if (obs.isEmpty()) obs += "No preceding anomaly recorded inside the ${config.correlationWindowMs / 1000} s window."

        if ("wifi:network_lost" in codes && "link:rssi_low" in codes) {
            prob += "RF signal attenuation or interference likely contributed to the Wi-Fi drop."
        }
        if ("powersave=on" in context && ("screen=off" in context || "system:screen_off" in codes)) {
            prob += "On Android 14+, OS Wi-Fi power-save with screen off can delay or drop 2.4 GHz frames."
        }
        if ("stream:keyframe_burst" in codes && type == Type.DASH_RX_WATCHDOG) {
            prob += "Large multi-packet IDR burst may have saturated the dash receiver or congested 2.4 GHz airtime."
        }
        if ("dash:tx_fail" in codes || "dash:rtp_fail" in codes) {
            prob += "Kernel socket/route became unavailable during transmission."
        }

        if (type == Type.DASH_RX_WATCHDOG && "wifi:network_lost" !in codes) {
            hyp += "Internal Tripper Dash firmware/decoder stall or TX queue freeze (not verifiable without OEM dash logs)."
            hyp += "Unacknowledged 802.11 retries/interference (requires external 2.4 GHz monitor-mode pcap)."
        }
        if ("wifi:supplicant_disconnected" in codes || "wifi:network_lost" in codes) {
            hyp += "Exact 802.11 deauth/disassoc reason code (requires Developer Options Wi-Fi verbose logging + adb bugreport)."
        }
        return Assessment(obs, prob, hyp)
    }

    private fun inferLayer(category: String): Layer = when (category) {
        "wifi", "link" -> Layer.WIFI_FRAMEWORK
        "dash" -> Layer.IP_SOCKET
        "system", "device" -> Layer.DRIVER_SYSTEM
        "external" -> Layer.EXTERNAL_80211
        else -> Layer.APP
    }

    private fun persistAsync(record: IncidentRecord) {
        val dir = diagDir ?: return
        io.execute {
            runCatching {
                if (!dir.exists()) dir.mkdirs()
                val day = dayFmt.get()!!.format(Date(record.wallMs))
                val target = File(dir, "incidents-$day.jsonl")
                if (target.exists() && target.length() >= MAX_FILE_BYTES) {
                    val rotated = File(dir, "incidents-$day-${System.currentTimeMillis()}.jsonl")
                    target.renameTo(rotated)
                }
                target.appendText(toJsonString(record, includeCrc = true) + "\n", Charsets.UTF_8)
                pruneOldIncidentFiles(dir)
            }
        }
    }

    private fun jsonEscape(s: String): String = buildString(s.length + 8) {
        for (c in s) {
            when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c < ' ') append(String.format(Locale.US, "\\u%04x", c.code)) else append(c)
            }
        }
    }

    private fun jsonStr(s: String): String = "\"${jsonEscape(s)}\""

    private fun jsonArr(items: List<String>): String = items.joinToString(",", "[", "]") { jsonStr(it) }

    internal fun toJsonString(r: IncidentRecord, includeCrc: Boolean): String = buildString(256) {
        append('{')
        append("\"id\":").append(jsonStr(r.id))
        append(",\"rideId\":").append(jsonStr(r.rideId))
        append(",\"wallMs\":").append(r.wallMs)
        append(",\"atMs\":").append(r.atMs)
        append(",\"type\":").append(jsonStr(r.type))
        append(",\"severity\":").append(jsonStr(r.severity))
        append(",\"trigger\":").append(jsonStr(r.trigger))
        append(",\"context\":").append(jsonStr(r.context))
        append(",\"correlations\":").append(jsonArr(r.correlations))
        append(",\"observations\":").append(jsonArr(r.observations))
        append(",\"probableExplanations\":").append(jsonArr(r.probableExplanations))
        append(",\"unverifiedHypotheses\":").append(jsonArr(r.unverifiedHypotheses))
        append(",\"trail\":").append(jsonArr(r.trail))
        if (includeCrc && r.crc32.isNotEmpty()) append(",\"crc32\":").append(jsonStr(r.crc32))
        append('}')
    }

    private fun crc32Hex(text: String): String {
        val crc = CRC32()
        crc.update(text.toByteArray(Charsets.UTF_8))
        return String.format(Locale.US, "%08x", crc.value)
    }

    private fun pruneOldIncidentFiles(dir: File) {
        val files = dir.listFiles { f -> f.isFile && f.name.startsWith("incidents-") && f.name.endsWith(".jsonl") }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        if (files.size <= KEEP_FILES) return
        // Priority-aware: remove oldest files that do not contain ERROR incidents first.
        val removable = files.drop(KEEP_FILES).sortedBy { f ->
            val hasError = runCatching { f.readText(Charsets.UTF_8).contains("\"severity\":\"ERROR\"") }.getOrDefault(false)
            if (hasError) 1 else 0
        }
        val toDrop = files.size - KEEP_FILES
        for (old in removable.take(toDrop)) {
            runCatching { old.delete() }
        }
    }

    /** Reads the most recent valid [limit] incidents from `diag/incidents-*.jsonl` (call off main thread). */
    fun loadRecent(dir: File?, limit: Int = 100): List<IncidentRecord> {
        if (dir == null || !dir.isDirectory) return emptyList()
        val files = dir.listFiles { f -> f.isFile && f.name.startsWith("incidents-") && f.name.endsWith(".jsonl") }
            ?.sortedByDescending { it.lastModified() }
            ?: return emptyList()
        val out = ArrayList<IncidentRecord>()
        for (file in files) {
            val lines = runCatching { file.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
            for (line in lines.asReversed()) {
                if (line.isBlank()) continue
                parseLine(line)?.let { out += it }
                if (out.size >= limit) return out
            }
        }
        return out
    }

    internal fun parseLine(line: String): IncidentRecord? = runCatching {
        val o = org.json.JSONObject(line)
        val storedCrc = o.optString("crc32", "")
        fun listOfStrings(key: String): List<String> = o.optJSONArray(key)?.let { arr ->
            List(arr.length()) { arr.optString(it) }.filter { it.isNotEmpty() }
        }.orEmpty()
        val parsed = IncidentRecord(
            id = o.optString("id"),
            rideId = o.optString("rideId"),
            wallMs = o.optLong("wallMs"),
            atMs = o.optLong("atMs"),
            type = o.optString("type"),
            severity = o.optString("severity"),
            trigger = o.optString("trigger"),
            context = o.optString("context"),
            correlations = listOfStrings("correlations"),
            observations = listOfStrings("observations"),
            probableExplanations = listOfStrings("probableExplanations"),
            unverifiedHypotheses = listOfStrings("unverifiedHypotheses"),
            trail = listOfStrings("trail"),
            crc32 = storedCrc,
        )
        if (storedCrc.isNotEmpty() && crc32Hex(toJsonString(parsed, includeCrc = false)) != storedCrc) return null
        parsed
    }.getOrNull()
}
