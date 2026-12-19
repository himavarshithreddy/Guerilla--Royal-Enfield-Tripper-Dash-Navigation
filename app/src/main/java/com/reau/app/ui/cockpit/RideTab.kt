package com.reau.app.ui.cockpit

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reau.app.R
import com.reau.app.aa.AaLinkState
import com.reau.app.aa.AaVideo
import com.reau.app.dash.DashReadings
import com.reau.app.dash.DashReport
import com.reau.app.service.DashLink
import com.reau.app.service.Phase
import com.reau.app.settings.DashboardCardId
import com.reau.app.settings.DashboardCardItem
import com.reau.app.trips.ActiveTripState
import com.reau.app.trips.TripTracker
import com.reau.app.ui.MainExtras
import com.reau.app.ui.MainLook
import com.reau.app.ui.MainLook.Warning
import com.reau.app.ui.MainUiState
import com.reau.app.ui.components.ComponentLogic
import com.reau.app.ui.components.MsIcon
import com.reau.app.ui.theme.InstrumentSlate
import com.reau.app.ui.theme.JetBrainsMono
import com.reau.app.ui.theme.LocalREauStatus
import com.reau.app.ui.theme.TachometerRed
import com.reau.app.video.PhonePreview
import kotlinx.coroutines.delay
import java.util.Locale

@Suppress("LongParameterList")
@Composable
fun RideTab(
    state: MainUiState,
    activeTrip: ActiveTripState,
    cards: List<DashboardCardItem>,
    onToggle: () -> Unit,
    onOpenAndroidAutoSettings: () -> Unit,
    onOpenFit: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenPermissions: () -> Unit,
    extras: MainExtras,
) {
    val p = state.projection
    val running = p.phase != Phase.STOPPED
    val clockNow = remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }

    LaunchedEffect(running) {
        while (running) {
            clockNow.longValue = android.os.SystemClock.elapsedRealtime()
            TripTracker.refreshElapsed(clockNow.longValue)
            delay(1_000L)
        }
    }

    val elapsedText = ComponentLogic.elapsedSince(running, state.startedAtMs, clockNow.longValue)

    Column(Modifier.fillMaxSize()) {
        // Scrollable cockpit instrument feed
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            val enabledCards = cards.filter { it.enabled }
            enabledCards.forEachIndexed { idx, card ->
                when (card.id) {
                    DashboardCardId.AA_PREVIEW -> LivePreviewSection(
                        aaActive = p.androidAuto == AaLinkState.ACTIVE && running,
                        onExpand = extras.onShowAndroidAuto,
                        onFit = onOpenFit,
                    )
                    DashboardCardId.CONNECTION_HEALTH -> ConnectionStatusStrip(
                        aaState = p.androidAuto,
                        dashState = p.dash,
                    )
                    DashboardCardId.ACTIVE_TRIP -> ActiveRideSection(activeTrip)
                    DashboardCardId.FUEL_RANGE -> FuelRangeSection()
                }
                if (idx < enabledCards.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            // Compact, single-line actionable notices (never giant boxes pushing the cockpit off-screen)
            val warnings = MainLook.warnings(p, state.battery, state.vpnHoldsREau, state.locationOff, state.wifiRadioOff) +
                MainLook.alertWarnings(state.alertLevel)
            if (warnings.isNotEmpty() || state.dashName.isBlank() || state.permissionsMissing > 0 || !state.androidAutoInstalled) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CompactAttentionList(
                    warnings = warnings,
                    dashKnown = state.dashName.isNotBlank(),
                    permissionsMissing = state.permissionsMissing,
                    aaInstalled = state.androidAutoInstalled,
                    onOpenAndroidAutoSettings = onOpenAndroidAutoSettings,
                    onOpenWifi = onOpenWifi,
                    onOpenPermissions = onOpenPermissions,
                    extras = extras,
                )
            }
        }

        // Bottom Connect / Stop bar
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val statusColors = LocalREauStatus.current
        val targetColor = when {
            running && pressed -> Color(0xFFD32F2F)
            running -> statusColors.error
            pressed -> Color(0xFFC62828)
            else -> TachometerRed
        }
        val ctaColor by animateColorAsState(
            targetValue = targetColor,
            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
            label = "ctaColor",
        )
        Column(Modifier.fillMaxWidth()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Button(
                    onClick = onToggle,
                    enabled = !p.stopping,
                    interactionSource = interactionSource,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ctaColor,
                        contentColor = Color.White,
                    ),
                ) {
                    val label = when {
                        p.stopping -> stringResource(R.string.cockpit_stopping)
                        running && elapsedText != null -> "${stringResource(R.string.cockpit_stop_nav)}  ·  $elapsedText"
                        running -> stringResource(R.string.cockpit_stop_nav)
                        else -> stringResource(R.string.cockpit_start_nav)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MsIcon(
                            if (running) R.drawable.ic_ms_stop_circle else R.drawable.ic_ms_power_settings_new,
                            20.dp,
                            Color.White,
                        )
                        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LivePreviewSection(
    aaActive: Boolean,
    onExpand: () -> Unit,
    onFit: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                stringResource(R.string.cockpit_preview_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onFit) {
                    Text(stringResource(R.string.cockpit_fit_short), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (aaActive) {
                    TextButton(onClick = onExpand) {
                        Text(stringResource(R.string.cockpit_preview_tap), color = TachometerRed)
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(AaVideo.WIDTH.toFloat() / AaVideo.HEIGHT.toFloat())
                .clip(RoundedCornerShape(6.dp))
                .background(InstrumentSlate)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                .clickable(enabled = aaActive, onClick = onExpand),
            contentAlignment = Alignment.Center,
        ) {
            if (aaActive) {
                AndroidView(
                    factory = { ctx ->
                        SurfaceView(ctx).apply {
                            holder.addCallback(object : SurfaceHolder.Callback {
                                override fun surfaceCreated(holder: SurfaceHolder) {
                                    PhonePreview.show(holder.surface, width, height)
                                }

                                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                                    PhonePreview.show(holder.surface, width, height)
                                }

                                override fun surfaceDestroyed(holder: SurfaceHolder) {
                                    PhonePreview.hide()
                                }
                            })
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                DisposableEffect(Unit) {
                    onDispose { PhonePreview.hide() }
                }
            } else {
                // Precision instrument calibration reticle when standby
                val reticleColor = MaterialTheme.colorScheme.outlineVariant
                Canvas(Modifier.fillMaxSize()) {
                    val pad = 18.dp.toPx()
                    val len = 14.dp.toPx()
                    val w = size.width
                    val h = size.height
                    // 4 corner calibration ticks
                    drawLine(reticleColor, Offset(pad, pad), Offset(pad + len, pad), 1.5.dp.toPx())
                    drawLine(reticleColor, Offset(pad, pad), Offset(pad, pad + len), 1.5.dp.toPx())
                    drawLine(reticleColor, Offset(w - pad, pad), Offset(w - pad - len, pad), 1.5.dp.toPx())
                    drawLine(reticleColor, Offset(w - pad, pad), Offset(w - pad, pad + len), 1.5.dp.toPx())
                    drawLine(reticleColor, Offset(pad, h - pad), Offset(pad + len, h - pad), 1.5.dp.toPx())
                    drawLine(reticleColor, Offset(pad, h - pad), Offset(pad, h - pad - len), 1.5.dp.toPx())
                    drawLine(reticleColor, Offset(w - pad, h - pad), Offset(w - pad - len, h - pad), 1.5.dp.toPx())
                    drawLine(reticleColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - len), 1.5.dp.toPx())
                }
                Column(
                    Modifier.padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MsIcon(R.drawable.ic_ms_map, 26.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stringResource(R.string.cockpit_preview_idle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusStrip(aaState: AaLinkState, dashState: DashLink) {
    val status = LocalREauStatus.current
    val (aaText, aaColor) = when (aaState) {
        AaLinkState.ACTIVE -> stringResource(R.string.cockpit_status_connected) to status.success
        AaLinkState.CONNECTING, AaLinkState.CLOSING_PREVIOUS -> stringResource(R.string.cockpit_status_connecting) to status.warning
        AaLinkState.SERVER_OFF -> stringResource(R.string.cockpit_status_off) to status.error
        AaLinkState.DROPPED, AaLinkState.UNRESPONSIVE, AaLinkState.NOT_CALLING ->
            stringResource(R.string.cockpit_status_reconnecting) to status.warning
        AaLinkState.IDLE -> stringResource(R.string.cockpit_status_idle) to status.idle
    }
    val (dashText, dashColor) = when (dashState) {
        DashLink.READY -> stringResource(R.string.cockpit_status_connected) to status.success
        DashLink.CONNECTING -> stringResource(R.string.cockpit_status_connecting) to status.warning
        DashLink.DROPPED -> stringResource(R.string.cockpit_status_reconnecting) to status.warning
        DashLink.TAKEN, DashLink.NAME_NEEDED -> stringResource(R.string.cockpit_status_off) to status.error
        DashLink.OFF -> stringResource(R.string.cockpit_status_idle) to status.idle
    }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusCell(stringResource(R.string.cockpit_aa_label), aaText, aaColor, Modifier.weight(1f))
        VerticalDivider(
            modifier = Modifier.height(32.dp).padding(horizontal = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        StatusCell(stringResource(R.string.cockpit_dash_label), dashText, dashColor, Modifier.weight(1f))
    }
}

@Composable
private fun StatusCell(title: String, statusText: String, dotColor: Color, modifier: Modifier = Modifier) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.width(3.dp).height(26.dp).background(dotColor))
        Column {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(statusText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ActiveRideSection(trip: ActiveTripState) {
    val distKm = trip.distanceMeters / 1_000.0
    val speedKmh = trip.currentSpeedMps * 3.6f
    val avgKmh = trip.avgSpeedMps * 3.6f

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.cockpit_trip_live),
                style = MaterialTheme.typography.labelMedium,
                color = TachometerRed,
            )
            Text(
                if (trip.gpsActive) stringResource(R.string.cockpit_trip_gps_on) else stringResource(R.string.cockpit_trip_gps_off),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            TripMetric(stringResource(R.string.cockpit_trip_distance), String.format(Locale.US, "%.1f km", distKm))
            TripMetric(stringResource(R.string.cockpit_trip_speed), String.format(Locale.US, "%.0f km/h", speedKmh))
            TripMetric(stringResource(R.string.cockpit_trip_avg), String.format(Locale.US, "%.0f km/h", avgKmh))
        }
    }
}

@Composable
private fun TripMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.End) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun FuelRangeSection() {
    val all by DashReadings.all.collectAsStateWithLifecycle()
    val km = DashReport.rangeKm(all["0C07"]?.hex)
    val unit = DashReport.settings(all).distance
    val lowFuel = DashReport.lowFuel(all["0C05"]?.hex) == true
    val status = LocalREauStatus.current

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MsIcon(
                R.drawable.ic_ms_local_gas_station,
                20.dp,
                if (lowFuel) status.warning else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(stringResource(R.string.cockpit_card_fuel_range), style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            if (km == null) stringResource(R.string.bike_not_said) else DashReport.rangeText(km, unit),
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
            color = if (lowFuel) status.warningText else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun CompactAttentionList(
    warnings: List<Warning>,
    dashKnown: Boolean,
    permissionsMissing: Int,
    aaInstalled: Boolean,
    onOpenAndroidAutoSettings: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenPermissions: () -> Unit,
    extras: MainExtras,
) {
    val status = LocalREauStatus.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (w in warnings) {
            val (text, actionLabel, onClick) = when (w) {
                Warning.BATTERY_EXEMPTION -> Triple(
                    stringResource(R.string.warn_battery_exemption_title),
                    stringResource(R.string.cockpit_setup_fix),
                    extras.onAskBatteryExemption,
                )
                Warning.BATTERY_SAVER -> Triple(
                    stringResource(R.string.warn_battery_saver_title),
                    stringResource(R.string.cockpit_setup_fix),
                    extras.onOpenBatterySaver,
                )
                Warning.WIFI_OFF -> Triple(
                    stringResource(R.string.warn_wifi_off_title),
                    stringResource(R.string.cockpit_setup_fix),
                    extras.onOpenWifiPanel,
                )
                Warning.VPN -> Triple(
                    stringResource(R.string.warn_vpn_title),
                    null,
                    {},
                )
                Warning.LOCATION_OFF -> Triple(
                    stringResource(R.string.warn_location_title),
                    null,
                    {},
                )
                Warning.ALERTS_MUTED -> Triple(
                    stringResource(R.string.warn_alerts_muted_title),
                    stringResource(R.string.cockpit_setup_fix),
                    extras.onOpenAlertSettings,
                )
                Warning.ALERTS_BLOCKED -> Triple(
                    stringResource(R.string.warn_alerts_blocked_title),
                    stringResource(R.string.cockpit_setup_fix),
                    extras.onOpenAlertSettings,
                )
                Warning.SERVER_OFF -> Triple(
                    stringResource(R.string.warn_server_title),
                    stringResource(R.string.cockpit_setup_fix),
                    onOpenAndroidAutoSettings,
                )
                Warning.NAME_NEEDED -> Triple(
                    stringResource(R.string.warn_name_title),
                    stringResource(R.string.cockpit_setup_fix),
                    onOpenWifi,
                )
                Warning.REPAIR -> Triple(
                    stringResource(R.string.warn_aa_repair_title),
                    stringResource(R.string.cockpit_setup_fix),
                    onOpenAndroidAutoSettings,
                )
                Warning.NOT_CALLING -> Triple(
                    stringResource(R.string.warn_not_calling_title),
                    stringResource(R.string.cockpit_setup_fix),
                    onOpenAndroidAutoSettings,
                )
                Warning.DASH_TAKEN -> Triple(
                    stringResource(R.string.warn_taken_title),
                    null,
                    {},
                )
                else -> Triple(w.name, null, {})
            }
            CompactAlertRow(text, status.warningText, actionLabel, onClick)
        }
        if (!aaInstalled) {
            CompactAlertRow(stringResource(R.string.cockpit_setup_aa), TachometerRed, stringResource(R.string.cockpit_setup_fix), onOpenAndroidAutoSettings)
        }
        if (!dashKnown) {
            CompactAlertRow(stringResource(R.string.cockpit_setup_wifi), TachometerRed, stringResource(R.string.cockpit_setup_fix), onOpenWifi)
        }
        if (permissionsMissing > 0) {
            CompactAlertRow(
                stringResource(R.string.cockpit_setup_perms, permissionsMissing),
                TachometerRed,
                stringResource(R.string.cockpit_setup_fix),
                onOpenPermissions,
            )
        }
    }
}

@Composable
private fun CompactAlertRow(
    label: String,
    accent: Color,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MsIcon(R.drawable.ic_ms_info, 16.dp, accent)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = TachometerRed, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
