package com.reau.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reau.app.data.IncidentCorrelator
import com.reau.app.data.RideIndex
import com.reau.app.ui.components.hairline
import com.reau.app.ui.theme.LocalREauStatus
import com.reau.app.ui.theme.REauMono
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class ExplorerData(
    val loaded: Boolean = false,
    val rides: List<RideIndex.RideRecord> = emptyList(),
    val incidents: List<IncidentCorrelator.IncidentRecord> = emptyList(),
)

/**
 * In-app diagnostics explorer for evidence-based incident breakdown, historical ride comparisons,
 * and an explicit observation-layer reference (on-device vs. root vs. external 802.11 hardware).
 */
@Composable
internal fun DiagnosticsExplorer(dir: File?) {
    val data by produceState(ExplorerData(), dir) {
        value = withContext(Dispatchers.IO) {
            ExplorerData(
                loaded = true,
                rides = RideIndex.loadRides(dir),
                incidents = IncidentCorrelator.loadRecent(dir),
            )
        }
    }
    var section by remember { mutableIntStateOf(0) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var compareA by remember { mutableStateOf<RideIndex.RideRecord?>(null) }
    var compareB by remember { mutableStateOf<RideIndex.RideRecord?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, hairline(0.18f), MaterialTheme.shapes.medium),
        ) {
            SectionTab("Incidents (${data.incidents.size})", selected = section == 0, Modifier.weight(1f)) { section = 0 }
            SectionTab("Rides (${data.rides.size})", selected = section == 1, Modifier.weight(1f)) { section = 1 }
            SectionTab("Layers", selected = section == 2, Modifier.weight(1f)) { section = 2 }
        }

        if (!data.loaded) return@Column

        when (section) {
            0 -> IncidentTimeline(data.incidents, expandedId) { id ->
                expandedId = if (expandedId == id) null else id
            }
            1 -> RidesHistory(
                rides = data.rides,
                compareA = compareA,
                compareB = compareB,
                onSelect = { r ->
                    when {
                        compareA?.rideId == r.rideId -> compareA = null
                        compareB?.rideId == r.rideId -> compareB = null
                        compareA == null -> compareA = r
                        else -> compareB = r
                    }
                },
            )
            else -> CaptureScopeCard()
        }
    }
}

@Composable
private fun SectionTab(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainer
    val fg = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        text = label,
        color = fg,
        style = REauMono.copy(fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
        modifier = modifier
            .clickable(role = Role.Tab, onClick = onClick)
            .background(bg)
            .padding(vertical = 10.dp, horizontal = 8.dp),
    )
}

@Composable
private fun IncidentTimeline(
    incidents: List<IncidentCorrelator.IncidentRecord>,
    expandedId: String?,
    onToggle: (String) -> Unit,
) {
    val stamp = remember { SimpleDateFormat("dd/MM HH:mm:ss", Locale.US) }
    val status = LocalREauStatus.current
    if (incidents.isEmpty()) {
        Text(
            "No correlated incidents recorded yet. Incidents appear automatically whenever a silence, watchdog, socket error, or drop occurs.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(8.dp),
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(incidents, key = { it.id }) { inc ->
            val sevColor = if (inc.severity == "ERROR") status.errorText else status.warningText
            val expanded = expandedId == inc.id
            val shape = MaterialTheme.shapes.medium
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, hairline(if (expanded) 0.45f else 0.18f), shape)
                    .clickable(role = Role.Button) { onToggle(inc.id) }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(inc.type, color = sevColor, style = REauMono.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold))
                    Text("${stamp.format(Date(inc.wallMs))} · ${inc.id}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = REauMono.copy(fontSize = 11.sp))
                }
                Text(inc.trigger, color = MaterialTheme.colorScheme.onSurface, style = REauMono.copy(fontSize = 12.sp))
                if (inc.correlations.isNotEmpty()) {
                    Text(
                        "correlated: ${inc.correlations.joinToString(", ")}",
                        color = status.infoText,
                        style = REauMono.copy(fontSize = 11.5.sp),
                    )
                }
                if (expanded) {
                    HorizontalDivider(Modifier.padding(vertical = 3.dp), thickness = 1.dp, color = hairline(0.14f))
                    if (inc.context.isNotEmpty()) {
                        Text("ctx: ${inc.context}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = REauMono.copy(fontSize = 11.sp))
                    }
                    if (inc.observations.isNotEmpty()) {
                        EvidenceSection("Observed (confirmed)", inc.observations, MaterialTheme.colorScheme.onSurface)
                    }
                    if (inc.probableExplanations.isNotEmpty()) {
                        EvidenceSection("Probable explanations", inc.probableExplanations, status.warningText)
                    }
                    if (inc.unverifiedHypotheses.isNotEmpty()) {
                        EvidenceSection("Unverified hypotheses", inc.unverifiedHypotheses, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (inc.trail.isNotEmpty()) {
                        EvidenceSection("Preceding timeline", inc.trail, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (inc.crc32.isNotEmpty()) {
                        Text("integrity crc32=${inc.crc32}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = REauMono.copy(fontSize = 10.sp))
                    }
                } else {
                    Text(
                        "Tap for evidence breakdown & timeline",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = REauMono.copy(fontSize = 10.5.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EvidenceSection(title: String, items: List<String>, color: androidx.compose.ui.graphics.Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = color, style = REauMono.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
        Text(
            items.joinToString("\n") { "• $it" },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = REauMono.copy(fontSize = 10.5.sp),
        )
    }
}

@Composable
private fun RidesHistory(
    rides: List<RideIndex.RideRecord>,
    compareA: RideIndex.RideRecord?,
    compareB: RideIndex.RideRecord?,
    onSelect: (RideIndex.RideRecord) -> Unit,
) {
    val stamp = remember { SimpleDateFormat("dd/MM HH:mm", Locale.US) }
    if (rides.isEmpty()) {
        Text(
            "No completed rides indexed yet. Ride summaries are stored automatically when a projection stops.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(8.dp),
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (compareA != null && compareB != null) {
            item(key = "compare_card") { CompareCard(compareA, compareB) }
        }
        items(rides, key = { "${it.rideId}-${it.endedWallMs}" }) { r ->
            val tag = when {
                compareA?.rideId == r.rideId -> " [A]"
                compareB?.rideId == r.rideId -> " [B]"
                else -> ""
            }
            val shape = MaterialTheme.shapes.medium
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, hairline(if (tag.isNotEmpty()) 0.55f else 0.18f), shape)
                    .clickable(role = Role.Button) { onSelect(r) }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "${stamp.format(Date(r.startedWallMs))} · ${fmtMs(r.durationMs)}$tag",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = REauMono.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        "drops=${r.dashDrops} wd=${r.watchdogs} inc=${r.incidentCount}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = REauMono.copy(fontSize = 11.5.sp),
                    )
                }
                Text(
                    "stream=${fmtMs(r.streamingMs)} noImg=${fmtMs(r.noImageMs)} saver=${r.powerSaveOn ?: "?"} bat=${r.batteryStart ?: "?"}→${r.batteryEnd ?: "?"}% app=${r.appVersion}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = REauMono.copy(fontSize = 11.sp),
                )
                if (r.topCorrelations.isNotEmpty()) {
                    Text("top: ${r.topCorrelations.joinToString(", ")}", color = LocalREauStatus.current.infoText, style = REauMono.copy(fontSize = 11.sp))
                }
            }
        }
    }
}

@Composable
private fun CompareCard(a: RideIndex.RideRecord, b: RideIndex.RideRecord) {
    val shape = MaterialTheme.shapes.medium
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.dp, hairline(0.35f), shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Comparison: A (${a.rideId}) vs B (${b.rideId})", style = REauMono.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
        Text("App: ${a.appVersion} vs ${b.appVersion}", style = REauMono.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Duration: ${fmtMs(a.durationMs)} vs ${fmtMs(b.durationMs)}", style = REauMono.copy(fontSize = 11.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Streaming: ${fmtMs(a.streamingMs)} vs ${fmtMs(b.streamingMs)} | No-image: ${fmtMs(a.noImageMs)} vs ${fmtMs(b.noImageMs)}", style = REauMono.copy(fontSize = 11.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Dash drops: ${a.dashDrops} vs ${b.dashDrops} | Watchdogs: ${a.watchdogs} vs ${b.watchdogs} | Incidents: ${a.incidentCount} vs ${b.incidentCount}", style = REauMono.copy(fontSize = 11.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CaptureScopeCard() {
    val shape = MaterialTheme.shapes.medium
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, hairline(0.18f), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("1. App & IP/Socket Layer (On-Device)", style = REauMono.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
        Text(
            "K1G TX/RX TLVs (DashDump), RTP/IDR burst timing (BlackBox), RX inter-packet gap anomalies, UDP send failures, PanelProbe TCP SYN check, CRC32-verified incident & ride JSONL.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(thickness = 1.dp, color = hairline(0.12f))
        Text("2. Wi-Fi Framework & System Layer (On-Device)", style = REauMono.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
        Text(
            "ConnectivityManager callbacks (lost/losing/blocked/iface/MTU), WifiInfo (RSSI, MHz, Mbps, Wi-Fi standard), supplicant state transitions, CPU/memory/thermal/battery/Doze/Power Saver & OwnLogcat.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(thickness = 1.dp, color = hairline(0.12f))
        Text("3. Driver, 802.11 Radio & Dash Firmware (External)", style = REauMono.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
        Text(
            "• wpa_supplicant deauth/disassoc reason codes: enable Developer Options → Wi-Fi verbose logging and capture `adb bugreport`.\n" +
                "• Raw 802.11 monitor-mode pcap: requires root + driver support or an external 2.4 GHz capture adapter (integrates via IncidentCorrelator.ExternalCaptureEntry).\n" +
                "• Tripper Dash internal firmware logs: not exposed over K1G/IP.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun fmtMs(ms: Long): String {
    val s = (ms / 1000L).coerceAtLeast(0L)
    val m = s / 60L
    return if (m == 0L) "${s}s" else "${m}m${(s % 60L).toString().padStart(2, '0')}s"
}
