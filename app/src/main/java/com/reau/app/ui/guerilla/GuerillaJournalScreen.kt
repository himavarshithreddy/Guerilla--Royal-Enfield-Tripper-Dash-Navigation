package com.reau.app.ui.guerilla

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reau.app.R
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import com.reau.app.dash.DashReading
import com.reau.app.dash.DashReadings
import com.reau.app.dash.DashReport
import com.reau.app.ui.FuelIconLook
import com.reau.app.ui.components.MsIcon
import com.reau.app.ui.dayAndTime
import com.reau.app.ui.displayLocale
import com.reau.app.ui.fuelBlinkHidden
import com.reau.app.ui.theme.REauMono
import kotlinx.coroutines.delay
import com.reau.app.trips.TripRecord
import com.reau.app.ui.dayAndTime
import com.reau.app.ui.displayLocale
import com.reau.app.ui.theme.GuerillaNumeric
import com.reau.app.ui.theme.LocalREauStatus
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GuerillaJournalScreen(
    trips: List<TripRecord>,
    dashName: String,
    onOpenWifi: () -> Unit,
    onDeleteTrip: (String) -> Unit,
    onRestoreTrip: (TripRecord) -> Unit = {},
    onClearTrips: () -> Unit,
) {
    val status = LocalREauStatus.current
    val locale = displayLocale()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val deletedMsg = stringResource(R.string.g_ride_deleted)
    val undoLabel = stringResource(R.string.g_ride_undo)
    val deleteWithUndo: (TripRecord) -> Unit = { trip ->
        onDeleteTrip(trip.id)
        snackbarScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = deletedMsg,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                onRestoreTrip(trip)
            }
        }
    }
    val readings by DashReadings.all.collectAsStateWithLifecycle()
    val dashSettings by DashReadings.settings.collectAsStateWithLifecycle()

    var selectedTrip by remember { mutableStateOf<TripRecord?>(null) }
    var tripToDelete by remember { mutableStateOf<TripRecord?>(null) }
    var askClear by rememberSaveable { mutableStateOf(false) }

    val totalDistanceKm = remember(trips) { trips.sumOf { it.distanceMeters } / 1000.0 }
    val totalDurationMs = remember(trips) { trips.sumOf { it.durationMs } }
    val avgKmh = remember(totalDistanceKm, totalDurationMs) {
        if (totalDurationMs > 0L) Math.round(totalDistanceKm / (totalDurationMs / 3_600_000.0)) else 0L
    }
    val maxKmh = remember(trips) {
        trips.maxOfOrNull { Math.round(it.maxSpeedMps * 3.6f) } ?: 0
    }

    val rangeKm = remember(readings) { DashReport.rangeKm(readings["0C07"]?.hex) }
    val absState = remember(readings) { DashReport.abs(readings["0C14"]?.hex) }
    val lowFuel = remember(readings) { DashReport.lowFuel(readings["0C05"]?.hex) }
    val partitions = remember(readings) { DashReport.partitions(readings["0B02"]?.hex) }
    val hasAnyDashReading = rangeKm != null || absState != null || lowFuel != null || partitions.isNotEmpty()

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        GuerillaScreenHeader(
            title = stringResource(R.string.g_journal_title),
            trailing = if (trips.isNotEmpty()) {
                {
                    TextButton(onClick = { askClear = true }) {
                        Text(
                            stringResource(R.string.g_journal_clear),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            } else {
                null
            },
        )

        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
        // Full-width precision rule with ember zero-mark (matches Maps tab)
        Box(Modifier.fillMaxWidth()) {
            GuerillaHairline(Modifier.align(Alignment.Center))
            Box(
                Modifier
                    .padding(start = 24.dp)
                    .size(width = 40.dp, height = 2.dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.g_journal_hero_distance).uppercase(Locale.US),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground)) {
                            append(String.format(Locale.US, "%.1f", totalDistanceKm))
                        }
                        append(" ")
                        withStyle(
                            SpanStyle(
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = MaterialTheme.typography.headlineSmall.fontSize,
                            ),
                        ) {
                            append(stringResource(R.string.g_journal_unit_km).uppercase(Locale.US))
                        }
                    },
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp, lineHeight = 60.sp, letterSpacing = (-2).sp),
                )
                val summary = when {
                    trips.isEmpty() -> stringResource(R.string.g_journal_summary_empty)
                    trips.size == 1 -> stringResource(R.string.g_journal_summary_one, formatDurationHuman(totalDurationMs))
                    else -> stringResource(R.string.g_journal_summary_many, trips.size, formatDurationHuman(totalDurationMs))
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(Modifier.fillMaxWidth()) {
                GuerillaHairline()
                // Sharp motorsport telemetry strip: Fuel range left (dash 0C07) | Avg speed | Top speed
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    HeroStatColumn(
                        label = stringResource(R.string.g_journal_highlight_range),
                        value = rangeKm?.let { DashReport.rangeText(it, dashSettings.distance) }
                            ?: stringResource(R.string.g_dash_empty),
                        valueColor = if (lowFuel == true) status.warning else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1.15f).padding(vertical = 14.dp, horizontal = 2.dp),
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight().width(1.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    HeroStatColumn(
                        label = stringResource(R.string.g_journal_highlight_avg),
                        value = if (trips.isNotEmpty()) "$avgKmh km/h" else stringResource(R.string.g_dash_empty),
                        modifier = Modifier.weight(1f).padding(vertical = 14.dp, horizontal = 12.dp),
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight().width(1.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    HeroStatColumn(
                        label = stringResource(R.string.g_journal_highlight_max),
                        value = if (trips.isNotEmpty()) "$maxKmh km/h" else stringResource(R.string.g_dash_empty),
                        modifier = Modifier.weight(1f).padding(vertical = 14.dp, horizontal = 12.dp),
                    )
                }
                GuerillaHairline()
            }

            Text(
                text = stringResource(R.string.g_journal_mileage_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(12.dp))
        GuerillaHairline()
        Spacer(Modifier.height(20.dp))

        // Complete Tripper Dash telemetry (Last read, Range, Firmware, Variant, Safe mode, Units, ABS, Low fuel)
        GuerillaBikeDataSection()

        Spacer(Modifier.height(16.dp))
        if (!hasAnyDashReading && dashName.isBlank()) {
            TextButton(
                onClick = onOpenWifi,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Text(
                    stringResource(R.string.g_bike_pair_link),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        GuerillaHairline()
        Spacer(Modifier.height(20.dp))

        // Chronological ride log
        GuerillaSectionTitle(stringResource(R.string.g_rides_heading))
        Spacer(Modifier.height(8.dp))

        if (trips.isEmpty()) {
            GuerillaEmptyNote(
                title = stringResource(R.string.g_rides_empty_title),
                body = stringResource(R.string.g_rides_empty_body),
            )
        } else {
            trips.forEachIndexed { index, trip ->
                if (index > 0) GuerillaHairline(Modifier.padding(horizontal = 24.dp))
                val dateText = remember(trip.startedAtMs, locale) {
                    dayAndTime(trip.startedAtMs, locale)
                }
                val distText = String.format(Locale.US, "%.1f km", trip.distanceMeters / 1000.0)
                val avgText = Math.round(trip.avgSpeedMps * 3.6f).toString()
                val topText = Math.round(trip.maxSpeedMps * 3.6f).toString()
                val dismissState = rememberSwipeToDismissBoxState()
                LaunchedEffect(dismissState.currentValue) {
                    if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                        deleteWithUndo(trip)
                    }
                }
                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = false,
                    backgroundContent = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Text(
                                text = stringResource(R.string.g_ride_delete),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    },
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .combinedClickable(
                                role = Role.Button,
                                onClick = { selectedTrip = trip },
                                onLongClick = { tripToDelete = trip },
                            )
                            .padding(start = if (index == 0) 22.dp else 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (index == 0) {
                            Box(
                                Modifier
                                    .size(width = 2.dp, height = 36.dp)
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${formatDurationHuman(trip.durationMs)} · $avgText avg · $topText max",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = distText,
                            style = GuerillaNumeric.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                            color = if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        }
    }
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) { data ->
        Snackbar(
            snackbarData = data,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onBackground,
            actionColor = MaterialTheme.colorScheme.primary,
        )
    }
    }

    selectedTrip?.let { trip ->
        GuerillaSheet(onDismiss = { selectedTrip = null }) {
            Column(
                Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        dayAndTime(trip.startedAtMs, locale),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        String.format(Locale.US, "%.2f km", trip.distanceMeters / 1000.0),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                GuerillaHairline()
                DetailLine(stringResource(R.string.g_ride_detail_duration), formatDuration(trip.durationMs))
                DetailLine(
                    stringResource(R.string.g_ride_detail_avg),
                    "${Math.round(trip.avgSpeedMps * 3.6f)} km/h",
                )
                DetailLine(
                    stringResource(R.string.g_ride_detail_max),
                    "${Math.round(trip.maxSpeedMps * 3.6f)} km/h",
                )
                if (trip.routePoints.isNotEmpty()) {
                    DetailLine(stringResource(R.string.g_ride_detail_points), trip.routePoints.size.toString())
                }
                GuerillaHairline()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = {
                            onDeleteTrip(trip.id)
                            selectedTrip = null
                        },
                    ) {
                        Text(
                            stringResource(R.string.g_ride_delete),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }

    tripToDelete?.let { trip ->
        AlertDialog(
            onDismissRequest = { tripToDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.g_ride_delete), style = MaterialTheme.typography.headlineSmall) },
            text = { Text(dayAndTime(trip.startedAtMs, locale), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteWithUndo(trip)
                        tripToDelete = null
                    },
                ) {
                    Text(stringResource(R.string.g_ride_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { tripToDelete = null }) {
                    Text(stringResource(R.string.g_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    if (askClear) {
        AlertDialog(
            onDismissRequest = { askClear = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.g_clear_title), style = MaterialTheme.typography.headlineSmall) },
            text = { Text(stringResource(R.string.g_clear_body), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        askClear = false
                        onClearTrips()
                    },
                ) {
                    Text(stringResource(R.string.g_clear_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { askClear = false }) {
                    Text(stringResource(R.string.g_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }
}

@Composable
private fun HeroStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onBackground,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            style = GuerillaNumeric.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize),
            color = valueColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = GuerillaNumeric.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun GuerillaBikeDataSection() {
    val all by DashReadings.all.collectAsStateWithLifecycle()
    val said = stringResource(R.string.bike_not_said)
    val last = all.values.maxOfOrNull { it.atMs }

    val rangeReading = all["0C07"]
    val km = DashReport.rangeKm(rangeReading?.hex)
    val set = DashReport.settings(all)
    val fuel = DashReport.lowFuel(all["0C05"]?.hex)

    val parts = DashReport.partitions(all["0B02"]?.hex)
    val safe = DashReport.safeMode(all["0F04"]?.hex)
    val abs = DashReport.abs(all["0C14"]?.hex)

    val tempText = when (set.temperature) {
        DashReport.TempUnit.CELSIUS -> stringResource(R.string.bike_celsius)
        DashReport.TempUnit.FAHRENHEIT -> stringResource(R.string.bike_fahrenheit)
        null -> said
    }
    val distanceText = when (set.distance) {
        DashReport.DistanceUnit.KM -> stringResource(R.string.bike_km)
        DashReport.DistanceUnit.MILES -> stringResource(R.string.bike_miles)
        null -> said
    }
    val themeText = when (set.theme) {
        DashReport.Theme.AUTO -> stringResource(R.string.bike_theme_auto)
        DashReport.Theme.DARK -> stringResource(R.string.bike_theme_dark)
        null -> said
    }
    val consumptionText = when (set.consumption) {
        DashReport.ConsumptionUnit.KM_PER_L -> stringResource(R.string.bike_kml)
        DashReport.ConsumptionUnit.L_PER_100KM -> stringResource(R.string.bike_l100)
        DashReport.ConsumptionUnit.MPG_UK -> stringResource(R.string.bike_mpg_uk)
        DashReport.ConsumptionUnit.MPG_US -> stringResource(R.string.bike_mpg_us)
        null -> said
    }
    val clockText = when (set.clock) {
        DashReport.ClockFormat.H24 -> stringResource(R.string.bike_h24)
        DashReport.ClockFormat.H12 -> stringResource(R.string.bike_h12)
        null -> said
    }
    val languageText = when (set.language) {
        DashReport.Language.EN -> stringResource(R.string.bike_lang_en)
        DashReport.Language.IT -> stringResource(R.string.bike_lang_it)
        DashReport.Language.ES -> stringResource(R.string.bike_lang_es)
        DashReport.Language.PT -> stringResource(R.string.bike_lang_pt)
        DashReport.Language.DE -> stringResource(R.string.bike_lang_de)
        DashReport.Language.FR -> stringResource(R.string.bike_lang_fr)
        null -> said
    }

    Column(Modifier.fillMaxWidth()) {
        GuerillaSectionTitle(stringResource(R.string.g_bike_snapshot_title))
        GuerillaTelemetryRow(
            label = stringResource(R.string.bike_last_read_title),
            value = if (last == null) stringResource(R.string.bike_never) else dayAndTime(last, displayLocale(), seconds = true),
            mono = last != null,
            tag = "bike_last_read",
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))

        GuerillaTelemetryRow(
            label = stringResource(R.string.bike_range),
            value = if (km == null) said else DashReport.rangeText(km, set.distance),
            mono = km != null,
            tag = "bike_range",
            valuePrefix = { GuerillaFuelWarningIcon(fuel) },
        )
        if (km != null && rangeReading != null) {
            GuerillaHairline(Modifier.padding(horizontal = 24.dp))
            GuerillaTelemetryRow(
                label = stringResource(R.string.bike_range_at),
                value = dayAndTime(rangeReading.atMs, displayLocale(), seconds = true),
                mono = true,
                tag = "bike_range_at",
            )
        }
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))

        GuerillaTelemetryRow(
            label = stringResource(R.string.bike_abs),
            value = abs?.let { stringResource(if (it.on) R.string.bike_fuel_on else R.string.bike_fuel_off) } ?: said,
            mono = false,
            tag = "bike_abs",
        )

        Spacer(Modifier.height(20.dp))
        GuerillaSectionTitle(stringResource(R.string.bike_group_version))
        GuerillaTelemetryRow(stringResource(R.string.bike_firmware), parts.getOrNull(1)?.version ?: said, mono = true, tag = "bike_firmware")
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaTelemetryRow(
            label = stringResource(R.string.bike_parts),
            value = if (parts.isEmpty()) said else parts.joinToString("\n") { "%02d  %s".format(it.block, it.version) },
            mono = true,
            tag = "bike_parts",
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaTelemetryRow(stringResource(R.string.bike_variant), DashReport.text(all["0F0B"]?.hex) ?: said, mono = true, tag = "bike_variant")
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaTelemetryRow(
            label = stringResource(R.string.bike_safe_mode),
            value = when (safe) {
                true -> stringResource(R.string.bike_safe_mode_on)
                false -> stringResource(R.string.bike_safe_mode_off)
                null -> said
            },
            mono = false,
            tag = "bike_safe_mode",
        )

        Spacer(Modifier.height(20.dp))
        GuerillaSectionTitle(stringResource(R.string.bike_group_settings))
        GuerillaTelemetryRow(stringResource(R.string.bike_set_temperature), tempText, mono = false, tag = "bike_set_temperature")
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaTelemetryRow(stringResource(R.string.bike_set_distance), distanceText, mono = false, tag = "bike_set_distance")
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaTelemetryRow(stringResource(R.string.bike_set_theme), themeText, mono = false, tag = "bike_set_theme")
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaTelemetryRow(stringResource(R.string.bike_set_consumption), consumptionText, mono = false, tag = "bike_set_consumption")
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaTelemetryRow(stringResource(R.string.bike_set_clock), clockText, mono = false, tag = "bike_set_clock")
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaTelemetryRow(stringResource(R.string.bike_set_language), languageText, mono = false, tag = "bike_set_language")
    }
}

@Composable
private fun GuerillaTelemetryRow(
    label: String,
    value: String,
    mono: Boolean,
    tag: String,
    valuePrefix: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 14.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f).padding(end = 16.dp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            valuePrefix?.invoke()
            Text(
                text = value,
                style = if (mono) REauMono else GuerillaNumeric.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GuerillaFuelWarningIcon(warning: Boolean?) {
    var lit by remember { mutableStateOf(true) }
    LaunchedEffect(warning) {
        lit = true
        while (warning == true) {
            delay(FuelIconLook.BLINK_MS.toLong())
            lit = !lit
        }
    }
    val look = FuelIconLook.of(warning, lit, MaterialTheme.colorScheme.onSurface)
    val state = when (warning) {
        true -> stringResource(R.string.bike_fuel_on)
        false -> stringResource(R.string.bike_fuel_off)
        null -> stringResource(R.string.bike_not_said)
    }
    Box(
        Modifier
            .size(28.dp)
            .alpha(if (look.hidden) 0f else 1f)
            .semantics { fuelBlinkHidden = look.hidden }
            .testTag("bike_fuel_box")
            .let { m -> look.chip?.let { m.background(it, CircleShape) } ?: m },
        contentAlignment = Alignment.Center,
    ) {
        val size = if (look.chip == null) 22.dp else 18.dp
        MsIcon(
            R.drawable.ic_ms_local_gas_station,
            size,
            look.tint,
            Modifier.testTag("bike_fuel"),
            "${stringResource(R.string.bike_fuel)}: $state",
        )
    }
}
