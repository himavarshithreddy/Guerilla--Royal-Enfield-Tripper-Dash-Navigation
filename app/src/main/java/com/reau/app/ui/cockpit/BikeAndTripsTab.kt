package com.reau.app.ui.cockpit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reau.app.R
import com.reau.app.trips.TripRecord
import com.reau.app.ui.BikeDataGroups
import com.reau.app.ui.components.GroupLabel
import com.reau.app.ui.components.MsIcon
import com.reau.app.ui.dayAndTime
import com.reau.app.ui.displayLocale
import com.reau.app.ui.theme.JetBrainsMono
import com.reau.app.ui.theme.LocalREauStatus
import com.reau.app.ui.theme.TachometerRed
import java.util.Locale

@Composable
fun BikeAndTripsTab(
    trips: List<TripRecord>,
    onDeleteTrip: (String) -> Unit,
    onClearTrips: () -> Unit,
) {
    var askClear by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GroupLabel(null, stringResource(R.string.cockpit_bike_telemetry))
        BikeDataGroups()

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GroupLabel(null, stringResource(R.string.cockpit_trips_title))
            if (trips.isNotEmpty()) {
                TextButton(onClick = { askClear = true }) {
                    Text(stringResource(R.string.cockpit_trips_clear), color = LocalREauStatus.current.errorText)
                }
            }
        }

        if (trips.isEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MsIcon(R.drawable.ic_ms_map, 26.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    stringResource(R.string.cockpit_trips_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val totalKm = trips.sumOf { it.distanceMeters } / 1_000.0
            Text(
                stringResource(
                    R.string.cockpit_trips_summary,
                    trips.size,
                    String.format(Locale.US, "%.1f km", totalKm),
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                color = TachometerRed,
            )
            trips.forEachIndexed { idx, trip ->
                TripHistoryRow(trip, onDelete = { onDeleteTrip(trip.id) })
                if (idx < trips.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }

    if (askClear) {
        AlertDialog(
            onDismissRequest = { askClear = false },
            title = { Text(stringResource(R.string.cockpit_trips_clear)) },
            text = { Text(stringResource(R.string.cockpit_trips_clear_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    askClear = false
                    onClearTrips()
                }) {
                    Text(stringResource(R.string.cockpit_trips_clear), color = LocalREauStatus.current.errorText)
                }
            },
            dismissButton = {
                TextButton(onClick = { askClear = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun TripHistoryRow(trip: TripRecord, onDelete: () -> Unit) {
    val distKm = trip.distanceMeters / 1_000.0
    val avgKmh = trip.avgSpeedMps * 3.6f
    val maxKmh = trip.maxSpeedMps * 3.6f
    val mins = (trip.durationMs / 60_000L).coerceAtLeast(0L)
    val secs = ((trip.durationMs % 60_000L) / 1_000L).coerceAtLeast(0L)

    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                dayAndTime(trip.startedAtMs, displayLocale(), seconds = false),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
            )
            Text(
                String.format(
                    Locale.US,
                    "%02d:%02d  ·  %.1f km  ·  avg %.0f km/h  ·  max %.0f km/h",
                    mins,
                    secs,
                    distKm,
                    avgKmh,
                    maxKmh,
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            MsIcon(
                R.drawable.ic_ms_delete,
                18.dp,
                MaterialTheme.colorScheme.onSurfaceVariant,
                description = stringResource(R.string.cockpit_trip_delete),
            )
        }
    }
}
