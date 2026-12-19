@file:Suppress("LongParameterList", "CyclomaticComplexMethod", "LongMethod")

package com.reau.app.ui.guerilla

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reau.app.R
import com.reau.app.aa.AaLinkState
import com.reau.app.dash.DashReadings
import com.reau.app.dash.DashReport
import com.reau.app.service.DashLink
import com.reau.app.service.Phase
import com.reau.app.settings.DashboardCardId
import com.reau.app.settings.DashboardCardItem
import com.reau.app.trips.ActiveTripState
import com.reau.app.ui.MainExtras
import com.reau.app.ui.MainLook
import com.reau.app.ui.MainLook.Warning
import com.reau.app.ui.MainUiState
import com.reau.app.ui.components.MsIcon
import com.reau.app.ui.theme.GuerillaNumeric
import com.reau.app.ui.theme.LocalREauStatus
import com.reau.app.video.PhonePreview
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private data class ReadinessItem(
    val title: String,
    val detail: String,
    val accent: Color,
    val actionLabel: String?,
    val onAction: () -> Unit,
)

@Composable
fun GuerillaRideScreen(
    state: MainUiState,
    activeTrip: ActiveTripState,
    cards: List<DashboardCardItem>,
    allowBatterySaver: Boolean,
    onAllowBatterySaver: () -> Unit,
    onToggleProjection: () -> Unit,
    onOpenAndroidAutoSettings: () -> Unit,
    onOpenFit: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenPermissions: () -> Unit,
    extras: MainExtras,
) {
    val status = LocalREauStatus.current
    val readings by DashReadings.all.collectAsStateWithLifecycle()
    val dashSettings by DashReadings.settings.collectAsStateWithLifecycle()

    val projection = state.projection
    val isStopped = projection.phase == Phase.STOPPED && !projection.stopping
    val isStopping = projection.stopping
    val isLive = projection.phase == Phase.RUNNING &&
        projection.dash == DashLink.READY &&
        projection.androidAuto == AaLinkState.ACTIVE
    val isConnecting = projection.phase == Phase.PREPARING ||
        (projection.phase == Phase.RUNNING && !isLive)

    val warnings = remember(state) {
        MainLook.warnings(
            projection,
            state.battery,
            vpn = state.vpnHoldsREau,
            locationOff = state.locationOff,
            wifiRadioOff = state.wifiRadioOff,
        )
    }

    val readinessItems = buildReadinessItems(
        state = state,
        warnings = warnings,
        allowBatterySaver = allowBatterySaver,
        onAllowBatterySaver = onAllowBatterySaver,
        status = status,
        onOpenAndroidAutoSettings = onOpenAndroidAutoSettings,
        onOpenWifi = onOpenWifi,
        onOpenPermissions = onOpenPermissions,
        extras = extras,
    )

    val showPreview = cards.find { it.id == DashboardCardId.AA_PREVIEW }?.enabled != false
    val showHealth = cards.find { it.id == DashboardCardId.CONNECTION_HEALTH }?.enabled != false
    val showTrip = cards.find { it.id == DashboardCardId.ACTIVE_TRIP }?.enabled != false
    val showFuel = cards.find { it.id == DashboardCardId.FUEL_RANGE }?.enabled != false

    var showReadinessSheet by rememberSaveable { mutableStateOf(false) }
    var askStopRide by rememberSaveable { mutableStateOf(false) }

    val rangeKm = remember(readings) { DashReport.rangeKm(readings["0C07"]?.hex) }
    val rangeText = rangeKm?.let { DashReport.rangeText(it, dashSettings.distance) }
        ?: stringResource(R.string.g_dash_empty)

    val headline = when {
        isStopping -> stringResource(R.string.g_headline_stopping)
        isLive -> stringResource(R.string.g_headline_live)
        isConnecting && projection.dash == DashLink.DROPPED -> stringResource(R.string.g_headline_lost)
        isConnecting && projection.dash != DashLink.READY -> stringResource(R.string.g_headline_searching)
        isConnecting -> stringResource(R.string.g_headline_connecting)
        state.wifiRadioOff -> stringResource(R.string.g_headline_wifi_off)
        readinessItems.isNotEmpty() -> stringResource(R.string.g_headline_checks)
        else -> stringResource(R.string.g_headline_ready)
    }

    val dialContent = resolveDialFace(
        state = state,
        readinessCount = readinessItems.size,
        isLive = isLive,
        isConnecting = isConnecting,
        status = status,
    )

    Column(Modifier.fillMaxSize()) {
        GuerillaScreenHeader(
            title = headline,
            eyebrow = (if (state.dashName.isNotBlank()) state.dashName else stringResource(R.string.g_brand)).uppercase(Locale.US),
            trailing = if (isLive && state.lockModeOn) {
                {
                    TextButton(onClick = extras.onLockScreen) {
                        MsIcon(R.drawable.ic_ms_lock, 18.dp, MaterialTheme.colorScheme.onBackground)
                    }
                }
            } else {
                null
            },
        )
        // Full-width precision rule with ember zero-mark
        Box(Modifier.fillMaxWidth()) {
            GuerillaHairline(Modifier.align(Alignment.Center))
            Box(
                Modifier
                    .padding(start = 24.dp)
                    .size(width = 40.dp, height = 2.dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }

        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val dialSize = (minOf(maxWidth - 64.dp, maxHeight * 0.56f)).coerceIn(190.dp, 268.dp)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically),
            ) {
                if (showPreview) {
                    TripperDial(
                        size = dialSize,
                        showLiveVideo = isLive,
                        isConnecting = isConnecting && !isLive,
                        accent = dialContent.accent,
                        title = dialContent.title,
                        subtitle = dialContent.subtitle,
                        onClick = onOpenFit,
                    )
                }

                Crossfade(
                    targetState = isLive,
                    animationSpec = tween(180),
                    label = "stripCrossfade",
                ) { live ->
                    if (live) {
                        if (showTrip || showFuel) {
                            ActiveRideStrip(
                                activeTrip = activeTrip,
                                rangeText = rangeText,
                                showTrip = showTrip,
                                showFuel = showFuel,
                            )
                        }
                    } else if (showHealth) {
                        NavigationPipelineStrip(
                            wifiOn = !state.wifiRadioOff,
                            dashPaired = state.dashName.isNotBlank(),
                            dashLink = projection.dash,
                            aaInstalled = state.androidAutoInstalled,
                            aaState = projection.androidAuto,
                            isConnecting = isConnecting,
                            onWifi = { if (state.wifiRadioOff) extras.onOpenWifiPanel() else onOpenWifi() },
                            onDash = onOpenWifi,
                            onMaps = onOpenAndroidAutoSettings,
                        )
                    }
                }

                if (readinessItems.isNotEmpty()) {
                    val label = if (readinessItems.size == 1) {
                        readinessItems.first().title
                    } else {
                        stringResource(R.string.g_review_first_more, readinessItems.first().title, readinessItems.size - 1)
                    }
                    Column(Modifier.fillMaxWidth()) {
                        GuerillaHairline()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { showReadinessSheet = true }
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(width = 2.dp, height = 18.dp)
                                    .background(status.warning),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.g_review_action).uppercase(Locale.US),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            MsIcon(R.drawable.ic_ms_chevron_right, 16.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        GuerillaHairline()
                    }
                }
            }
        }

        // Thumb-zone primary action bar
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                isStopping -> {
                    GuerillaPrimaryButton(
                        label = stringResource(R.string.g_headline_stopping),
                        onClick = {},
                        enabled = false,
                        loading = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                isLive -> {
                    if (state.lockModeOn) {
                        GuerillaSecondaryButton(
                            label = stringResource(R.string.g_btn_lock),
                            onClick = extras.onLockScreen,
                            leadingIcon = R.drawable.ic_ms_lock,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    GuerillaPrimaryButton(
                        label = stringResource(R.string.g_btn_stop_ride),
                        onClick = { askStopRide = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.weight(if (state.lockModeOn) 1.4f else 1f),
                    )
                }
                isConnecting -> {
                    GuerillaSecondaryButton(
                        label = stringResource(R.string.g_btn_cancel),
                        onClick = onToggleProjection,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                !state.androidAutoInstalled -> {
                    GuerillaPrimaryButton(
                        label = stringResource(R.string.g_btn_open_aa),
                        onClick = onOpenAndroidAutoSettings,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                state.wifiRadioOff -> {
                    GuerillaPrimaryButton(
                        label = stringResource(R.string.g_btn_turn_on_wifi),
                        onClick = extras.onOpenWifiPanel,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                else -> {
                    GuerillaPrimaryButton(
                        label = stringResource(R.string.g_btn_start_ride).uppercase(Locale.US),
                        onClick = onToggleProjection,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showReadinessSheet) {
        ReadinessSheet(
            items = readinessItems,
            onDismiss = { showReadinessSheet = false },
        )
    }

    if (askStopRide) {
        AlertDialog(
            onDismissRequest = { askStopRide = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text(stringResource(R.string.g_stop_confirm_title), style = MaterialTheme.typography.headlineSmall) },
            text = { Text(stringResource(R.string.g_stop_confirm_body), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        askStopRide = false
                        onToggleProjection()
                    },
                ) {
                    Text(
                        stringResource(R.string.g_stop_confirm_yes),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { askStopRide = false }) {
                    Text(
                        stringResource(R.string.g_stop_confirm_no),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
        )
    }
}

private data class DialFace(val title: String, val subtitle: String, val accent: Color)

@Composable
private fun resolveDialFace(
    state: MainUiState,
    readinessCount: Int,
    isLive: Boolean,
    isConnecting: Boolean,
    status: com.reau.app.ui.theme.REauStatusColors,
): DialFace {
    val p = state.projection
    return when {
        isLive && p.aaNoVideo -> DialFace(
            stringResource(R.string.g_dial_no_video),
            stringResource(R.string.g_dial_no_video_sub),
            status.warning,
        )
        isLive && p.aaImageStale -> DialFace(
            stringResource(R.string.g_dial_stale),
            stringResource(R.string.g_dial_stale_sub),
            status.warning,
        )
        isLive -> DialFace(
            stringResource(R.string.g_headline_live),
            stringResource(R.string.g_dial_live_sub),
            status.success,
        )
        isConnecting && p.dash == DashLink.TAKEN -> DialFace(
            stringResource(R.string.g_dial_taken),
            stringResource(R.string.g_dial_taken_sub),
            status.warning,
        )
        isConnecting && p.androidAuto == AaLinkState.SERVER_OFF -> DialFace(
            stringResource(R.string.g_dial_aa_server),
            stringResource(R.string.g_dial_aa_server_sub),
            status.warning,
        )
        isConnecting && p.dash == DashLink.DROPPED -> DialFace(
            stringResource(R.string.g_dial_lost),
            stringResource(R.string.g_dial_lost_sub),
            status.warning,
        )
        isConnecting && p.dashFirstJoin -> DialFace(
            stringResource(R.string.g_dial_join_ask),
            stringResource(R.string.g_dial_join_ask_sub),
            MaterialTheme.colorScheme.primary,
        )
        isConnecting && p.dash != DashLink.READY -> DialFace(
            stringResource(R.string.g_dial_searching),
            stringResource(R.string.g_dial_searching_sub),
            MaterialTheme.colorScheme.primary,
        )
        isConnecting -> DialFace(
            stringResource(R.string.g_dial_starting),
            stringResource(R.string.g_dial_starting_sub),
            MaterialTheme.colorScheme.primary,
        )
        state.wifiRadioOff -> DialFace(
            stringResource(R.string.g_dial_wifi_off),
            stringResource(R.string.g_dial_wifi_off_sub),
            status.error,
        )
        readinessCount > 0 -> DialFace(
            stringResource(R.string.g_dial_ready),
            stringResource(R.string.g_dial_ready_sub),
            MaterialTheme.colorScheme.primary,
        )
        else -> DialFace(
            stringResource(R.string.g_dial_ready),
            stringResource(R.string.g_dial_ready_sub),
            status.success,
        )
    }
}

/**
 * The signature circular Tripper Dash instrument centerpiece.
 * Honors the round 4" motorcycle dash bezel with 60 architectural radial tick marks,
 * a calm terracotta progress sweep while linking, and a real circular live map preview when streaming.
 */
@Composable
private fun TripperDial(
    size: Dp,
    showLiveVideo: Boolean,
    isConnecting: Boolean,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val faceColor = MaterialTheme.colorScheme.surfaceContainer

    val powerSave by com.reau.app.service.PowerSaveGuard.powerSaveActive.collectAsStateWithLifecycle()
    val sweepAngle = if (isConnecting && !powerSave) {
        val transition = rememberInfiniteTransition(label = "dialSweep")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "sweepStart",
        )
        angle
    } else {
        -1f
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle matte dial face & architectural ticks
        Canvas(Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            drawCircle(color = faceColor, radius = radius - 6.dp.toPx(), center = center)
            drawCircle(
                color = ringColor,
                radius = radius - 1.dp.toPx(),
                center = center,
                style = Stroke(width = 1.75.dp.toPx()),
            )

            // 60 sharp radial tick marks — taut roadster tach feel
            val outerTick = radius - 7.dp.toPx()
            val arcRadius = radius - 1.dp.toPx()
            // Subtle high-RPM redline zone arc on upper-right quadrant (30°–75° from top)
            drawArc(
                color = accent.copy(alpha = 0.28f),
                startAngle = -35f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Butt),
            )
            for (i in 0 until 60) {
                val major = i % 5 == 0
                val cardinal = i % 15 == 0
                val innerTick = outerTick - when {
                    cardinal -> 14.dp.toPx()
                    major -> 10.dp.toPx()
                    else -> 5.dp.toPx()
                }
                val rad = Math.toRadians((i * 6.0) - 90.0)
                val sx = center.x + (cos(rad) * innerTick).toFloat()
                val sy = center.y + (sin(rad) * innerTick).toFloat()
                val ex = center.x + (cos(rad) * outerTick).toFloat()
                val ey = center.y + (sin(rad) * outerTick).toFloat()
                drawLine(
                    color = when {
                        cardinal -> accent
                        major -> tickColor.copy(alpha = 0.78f)
                        else -> tickColor.copy(alpha = 0.28f)
                    },
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = when {
                        cardinal -> 2.5.dp.toPx()
                        major -> 1.75.dp.toPx()
                        else -> 1.dp.toPx()
                    },
                    cap = StrokeCap.Butt,
                )
            }

            if (sweepAngle >= 0f) {
                drawArc(
                    color = accent,
                    startAngle = sweepAngle,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Butt),
                )
            } else {
                drawCircle(
                    color = accent.copy(alpha = 0.34f),
                    radius = radius - 26.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }

        if (showLiveVideo) {
            Box(
                Modifier
                    .size(size - 40.dp)
                    .clip(CircleShape)
                    .background(Color.Black),
            ) {
                LiveCircularPreview()
            }
        } else {
            Column(
                Modifier.padding(horizontal = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GuerillaStatusDot(accent, size = 8.dp)
                Text(
                    text = title.uppercase(Locale.US),
                    style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 0.8.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun LiveCircularPreview() {
    DisposableEffect(Unit) {
        onDispose { PhonePreview.hide() }
    }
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
}

/**
 * Open 3-step Navigation Journey strip: Wi-Fi -> Dash -> Maps.
 * Replaces generic device health status so every glance tells the rider where navigation stands.
 */
@Composable
private fun NavigationPipelineStrip(
    wifiOn: Boolean,
    dashPaired: Boolean,
    dashLink: DashLink,
    aaInstalled: Boolean,
    aaState: AaLinkState,
    isConnecting: Boolean,
    onWifi: () -> Unit,
    onDash: () -> Unit,
    onMaps: () -> Unit,
) {
    val status = LocalREauStatus.current
    val dashReady = dashLink == DashLink.READY
    val aaActive = aaState == AaLinkState.ACTIVE

    val wifiColor = if (wifiOn) status.success else status.error
    val wifiText = stringResource(if (wifiOn) R.string.g_status_on else R.string.g_status_off)

    val dashColor = when {
        dashReady -> status.success
        dashLink == DashLink.DROPPED || dashLink == DashLink.TAKEN -> status.warning
        isConnecting && dashPaired -> MaterialTheme.colorScheme.primary
        !dashPaired -> status.warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dashText = when {
        dashReady -> stringResource(R.string.g_status_ready)
        dashLink == DashLink.DROPPED -> stringResource(R.string.g_dial_lost)
        dashLink == DashLink.TAKEN -> stringResource(R.string.g_dial_taken)
        isConnecting && dashPaired -> stringResource(R.string.g_pipe_linking)
        !dashPaired -> stringResource(R.string.g_pipe_pair)
        else -> stringResource(R.string.g_pipe_idle)
    }

    val mapsColor = when {
        aaActive -> status.success
        aaState == AaLinkState.SERVER_OFF || aaState == AaLinkState.UNRESPONSIVE -> status.warning
        !aaInstalled -> status.error
        isConnecting -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val mapsText = when {
        aaActive -> stringResource(R.string.g_pipe_live)
        aaState == AaLinkState.SERVER_OFF || aaState == AaLinkState.UNRESPONSIVE -> stringResource(R.string.g_status_check)
        !aaInstalled -> stringResource(R.string.g_status_missing)
        isConnecting -> stringResource(R.string.g_pipe_waiting)
        else -> stringResource(R.string.g_pipe_idle)
    }

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OpenStatusColumn(
            step = "01",
            label = stringResource(R.string.g_pipe_wifi),
            value = wifiText,
            dotColor = wifiColor,
            onClick = onWifi,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .width(18.dp)
                .height(1.5.dp)
                .background(
                    if (wifiOn && dashPaired) status.success.copy(alpha = 0.75f)
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
        )
        OpenStatusColumn(
            step = "02",
            label = stringResource(R.string.g_pipe_dash),
            value = dashText,
            dotColor = dashColor,
            onClick = onDash,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .width(18.dp)
                .height(1.5.dp)
                .background(
                    if (dashReady && aaInstalled) status.success.copy(alpha = 0.75f)
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
        )
        OpenStatusColumn(
            step = "03",
            label = stringResource(R.string.g_pipe_maps),
            value = mapsText,
            dotColor = mapsColor,
            onClick = onMaps,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun OpenStatusColumn(
    step: String,
    label: String,
    value: String,
    dotColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = "$step · ${label.uppercase(Locale.US)}",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GuerillaStatusDot(dotColor, size = 6.dp)
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
            )
        }
    }
}

/** Open live telemetry columns while projecting (real `ActiveTripState` + `DashReport`). */
@Composable
private fun ActiveRideStrip(
    activeTrip: ActiveTripState,
    rangeText: String,
    showTrip: Boolean,
    showFuel: Boolean,
) {
    val elapsed = formatDuration(activeTrip.elapsedMs)
    val distKm = String.format(Locale.US, "%.1f km", activeTrip.distanceMeters / 1000.0)
    val speedKmh = Math.round(activeTrip.currentSpeedMps * 3.6f)
    val avgKmh = Math.round(activeTrip.avgSpeedMps * 3.6f)

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            if (showTrip) {
                MetricColumn(stringResource(R.string.g_strip_time), elapsed, Modifier.weight(1f))
                MetricColumn(stringResource(R.string.g_strip_distance), distKm, Modifier.weight(1f))
            }
            if (showFuel) {
                MetricColumn(stringResource(R.string.g_strip_range), rangeText, Modifier.weight(1f))
            }
        }
        if (showTrip && activeTrip.gpsActive && (speedKmh > 0 || avgKmh > 0)) {
            Text(
                text = "${stringResource(R.string.g_live_speed, speedKmh.toString())} · ${stringResource(R.string.g_live_avg, avgKmh.toString())}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            style = GuerillaNumeric,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

@Composable
private fun ReadinessSheet(
    items: List<ReadinessItem>,
    onDismiss: () -> Unit,
) {
    GuerillaSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.g_sheet_readiness_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                stringResource(R.string.g_sheet_readiness_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        GuerillaHairline()
        items.forEachIndexed { index, item ->
            if (index > 0) GuerillaHairline(Modifier.padding(horizontal = 24.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GuerillaStatusDot(item.accent, size = 7.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        item.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (item.actionLabel != null) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            item.onAction()
                        },
                    ) {
                        Text(
                            item.actionLabel,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun buildReadinessItems(
    state: MainUiState,
    warnings: List<Warning>,
    allowBatterySaver: Boolean,
    onAllowBatterySaver: () -> Unit,
    status: com.reau.app.ui.theme.REauStatusColors,
    onOpenAndroidAutoSettings: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenPermissions: () -> Unit,
    extras: MainExtras,
): List<ReadinessItem> {
    val fixLabel = stringResource(R.string.g_fix)
    val items = mutableListOf<ReadinessItem>()
    if (!state.androidAutoInstalled) {
        items += ReadinessItem(
            stringResource(R.string.g_check_aa_missing),
            stringResource(R.string.g_check_aa_missing_sub),
            status.error,
            fixLabel,
            onOpenAndroidAutoSettings,
        )
    }
    if (state.dashName.isBlank()) {
        items += ReadinessItem(
            stringResource(R.string.g_check_wifi_unpaired),
            stringResource(R.string.g_check_wifi_unpaired_sub),
            status.warning,
            fixLabel,
            onOpenWifi,
        )
    }
    if (state.permissionsMissing > 0) {
        items += ReadinessItem(
            stringResource(R.string.g_check_perms, state.permissionsMissing),
            stringResource(R.string.g_check_perms_sub),
            status.warning,
            fixLabel,
            onOpenPermissions,
        )
    }
    for (w in warnings) {
        when (w) {
            Warning.BATTERY_EXEMPTION -> items += ReadinessItem(
                stringResource(R.string.g_check_battery_opt),
                stringResource(R.string.g_check_battery_opt_sub),
                status.warning,
                fixLabel,
                extras.onAskBatteryExemption,
            )
            Warning.BATTERY_SAVER -> if (!allowBatterySaver) {
                val protected = com.reau.app.service.PowerSaveGuard.isProtected(state.battery.exempt)
                items += ReadinessItem(
                    stringResource(R.string.g_check_battery_saver),
                    stringResource(R.string.g_check_battery_saver_sub),
                    if (protected) status.info else status.warning,
                    if (protected) stringResource(R.string.g_keep_saver_action) else fixLabel,
                    if (protected) onAllowBatterySaver else extras.onAskBatteryExemption,
                )
            }
            Warning.WIFI_OFF -> items += ReadinessItem(
                stringResource(R.string.g_check_wifi_off),
                stringResource(R.string.g_check_wifi_off_sub),
                status.error,
                fixLabel,
                extras.onOpenWifiPanel,
            )
            Warning.LOCATION_OFF -> items += ReadinessItem(
                stringResource(R.string.g_check_location_off),
                stringResource(R.string.g_check_location_off_sub),
                status.warning,
                null,
                {},
            )
            Warning.VPN -> items += ReadinessItem(
                stringResource(R.string.g_check_vpn),
                stringResource(R.string.g_check_vpn_sub),
                status.warning,
                null,
                {},
            )
            Warning.ALERTS_MUTED -> items += ReadinessItem(
                stringResource(R.string.g_check_alerts_muted),
                stringResource(R.string.g_check_alerts_muted_sub),
                status.warning,
                fixLabel,
                extras.onOpenAlertSettings,
            )
            Warning.ALERTS_BLOCKED -> items += ReadinessItem(
                stringResource(R.string.g_check_alerts_blocked),
                stringResource(R.string.g_check_alerts_blocked_sub),
                status.error,
                fixLabel,
                extras.onOpenAlertSettings,
            )
            Warning.SERVER_OFF -> items += ReadinessItem(
                stringResource(R.string.g_check_aa_server),
                stringResource(R.string.g_check_aa_server_sub),
                status.warning,
                fixLabel,
                onOpenAndroidAutoSettings,
            )
            Warning.REPAIR -> items += ReadinessItem(
                stringResource(R.string.g_check_aa_repair),
                stringResource(R.string.g_check_aa_repair_sub),
                status.error,
                fixLabel,
                onOpenAndroidAutoSettings,
            )
            Warning.CLOSING_PREVIOUS -> items += ReadinessItem(
                stringResource(R.string.g_check_aa_wait),
                stringResource(R.string.g_check_aa_wait_sub),
                status.warning,
                null,
                {},
            )
            Warning.UNRESPONSIVE -> items += ReadinessItem(
                stringResource(R.string.g_check_aa_unresponsive),
                stringResource(R.string.g_check_aa_unresponsive_sub),
                status.error,
                fixLabel,
                onOpenAndroidAutoSettings,
            )
            Warning.NOT_CALLING -> items += ReadinessItem(
                stringResource(R.string.g_check_aa_not_calling),
                stringResource(R.string.g_check_aa_not_calling_sub),
                status.warning,
                fixLabel,
                onOpenAndroidAutoSettings,
            )
            Warning.NO_VIDEO -> items += ReadinessItem(
                stringResource(R.string.g_check_no_video),
                stringResource(R.string.g_check_no_video_sub),
                status.warning,
                fixLabel,
                onOpenAndroidAutoSettings,
            )
            Warning.NAME_NEEDED -> items += ReadinessItem(
                stringResource(R.string.g_check_dash_name),
                stringResource(R.string.g_check_dash_name_sub),
                status.warning,
                fixLabel,
                onOpenWifi,
            )
            Warning.DASH_TAKEN -> items += ReadinessItem(
                stringResource(R.string.g_check_dash_taken),
                stringResource(R.string.g_check_dash_taken_sub),
                status.warning,
                null,
                {},
            )
            Warning.SYSTEM_CLOSED -> items += ReadinessItem(
                stringResource(R.string.g_check_system_closed),
                stringResource(R.string.g_check_system_closed_sub),
                status.error,
                fixLabel,
                extras.onAskBatteryExemption,
            )
            Warning.KEEP_ALIVE_ADVICE -> Unit
        }
    }
    return items
}

internal fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

internal fun formatDurationHuman(ms: Long): String {
    val totalMin = (ms / 60_000L).coerceAtLeast(0L)
    val hrs = totalMin / 60L
    val mins = totalMin % 60L
    return when {
        hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
        hrs > 0 -> "${hrs}h"
        mins > 0 -> "$mins min"
        else -> "< 1 min"
    }
}
