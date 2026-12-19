package com.reau.app.ui.guerilla

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reau.app.R
import com.reau.app.settings.AppLanguage
import com.reau.app.settings.DashboardCardId
import com.reau.app.settings.DashboardCardItem
import com.reau.app.settings.DashboardConfigStore
import com.reau.app.settings.REauSettings
import com.reau.app.trips.ActiveTripState
import com.reau.app.trips.TripRecord
import com.reau.app.ui.AppTheme
import com.reau.app.ui.MainExtras
import com.reau.app.ui.MainUiState
import com.reau.app.ui.components.MsIcon

enum class GuerillaSpace { RIDE, JOURNAL, SETUP }

@Suppress("LongParameterList")
@Composable
fun GuerillaShell(
    state: MainUiState,
    settings: REauSettings,
    activeTrip: ActiveTripState,
    trips: List<TripRecord>,
    dashboardStore: DashboardConfigStore,
    onToggleProjection: () -> Unit,
    onOpenAndroidAutoSettings: () -> Unit,
    onOpenFit: () -> Unit,
    onOpenJoystick: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenAboutData: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenAllSettings: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenServer: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenKeepAlive: () -> Unit,
    onOpenTips: () -> Unit,
    onClearTrips: () -> Unit,
    onDeleteTrip: (String) -> Unit,
    onRestoreTrip: (com.reau.app.trips.TripRecord) -> Unit = {},
    onLanguage: (AppLanguage) -> Unit,
    onSaveSettings: (REauSettings) -> Unit,
    extras: MainExtras,
) {
    var currentSpace by rememberSaveable { mutableStateOf(GuerillaSpace.RIDE) }
    var showMetricsSheet by rememberSaveable { mutableStateOf(false) }
    val cards by dashboardStore.cards.collectAsStateWithLifecycle()
    val autoStartNav by dashboardStore.autoStartNav.collectAsStateWithLifecycle()
    val allowBatterySaver by dashboardStore.allowBatterySaver.collectAsStateWithLifecycle()
    val appDarkMode by dashboardStore.appDarkMode.collectAsStateWithLifecycle()

    AppTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                GuerillaBottomStrip(
                    current = currentSpace,
                    onSelect = { currentSpace = it },
                )
            },
        ) { innerPadding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                Crossfade(
                    targetState = currentSpace,
                    animationSpec = tween(160, easing = FastOutSlowInEasing),
                    label = "spaceCrossfade",
                ) { space ->
                    when (space) {
                        GuerillaSpace.RIDE -> GuerillaRideScreen(
                            state = state,
                            activeTrip = activeTrip,
                            cards = cards,
                            allowBatterySaver = allowBatterySaver,
                            onAllowBatterySaver = { dashboardStore.setAllowBatterySaver(true) },
                            onToggleProjection = onToggleProjection,
                            onOpenAndroidAutoSettings = onOpenAndroidAutoSettings,
                            onOpenFit = onOpenFit,
                            onOpenWifi = onOpenWifi,
                            onOpenPermissions = onOpenPermissions,
                            extras = extras,
                        )
                        GuerillaSpace.JOURNAL -> GuerillaJournalScreen(
                            trips = trips,
                            dashName = state.dashName,
                            onOpenWifi = onOpenWifi,
                            onDeleteTrip = onDeleteTrip,
                            onRestoreTrip = onRestoreTrip,
                            onClearTrips = onClearTrips,
                        )
                        GuerillaSpace.SETUP -> GuerillaSetupScreen(
                            settings = settings,
                            autoStartNav = autoStartNav,
                            allowBatterySaver = allowBatterySaver,
                            appDarkMode = appDarkMode,
                            onAutoStartNav = dashboardStore::setAutoStartNav,
                            onAllowBatterySaver = dashboardStore::setAllowBatterySaver,
                            onAppDarkMode = dashboardStore::setAppDarkMode,
                            dashName = state.dashName,
                            permissionsMissing = state.permissionsMissing,
                            aaVersion = state.androidAutoVersion,
                            appVersion = state.reauVersion,
                            onSave = onSaveSettings,
                            onOpenWifi = onOpenWifi,
                            onOpenFit = onOpenFit,
                            onOpenJoystick = onOpenJoystick,
                            onOpenPermissions = onOpenPermissions,
                            onOpenAboutData = onOpenAboutData,
                            onOpenTerms = onOpenTerms,
                            onOpenMetrics = { showMetricsSheet = true },
                            onOpenAllSettings = onOpenAllSettings,
                            onOpenWeather = onOpenWeather,
                            onOpenServer = onOpenServer,
                            onOpenLogs = onOpenLogs,
                            onOpenKeepAlive = onOpenKeepAlive,
                            onOpenTips = onOpenTips,
                            onSendWallpaper = extras.onCard,
                            isStopped = state.projection.phase == com.reau.app.service.Phase.STOPPED,
                            onClearTrips = onClearTrips,
                            onLanguage = onLanguage,
                        )
                    }
                }
            }

            if (showMetricsSheet) {
                GuerillaMetricsSheet(
                    cards = cards,
                    onToggle = dashboardStore::toggle,
                    onMoveUp = dashboardStore::moveUp,
                    onMoveDown = dashboardStore::moveDown,
                    onReset = dashboardStore::reset,
                    onDismiss = { showMetricsSheet = false },
                )
            }
        }
    }
}

/** Seamless open-canvas bottom navigation strip — zero Material pill, Leica-style dot indicator. */
@Composable
private fun GuerillaBottomStrip(
    current: GuerillaSpace,
    onSelect: (GuerillaSpace) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        GuerillaHairline()
        Row(
            Modifier
                .fillMaxWidth()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpaceNavItem(
                selected = current == GuerillaSpace.RIDE,
                icon = R.drawable.ic_ms_map,
                label = stringResource(R.string.g_tab_ride),
                onClick = { onSelect(GuerillaSpace.RIDE) },
                modifier = Modifier.weight(1f),
            )
            SpaceNavItem(
                selected = current == GuerillaSpace.JOURNAL,
                icon = R.drawable.ic_ms_description,
                label = stringResource(R.string.g_tab_journal),
                onClick = { onSelect(GuerillaSpace.JOURNAL) },
                modifier = Modifier.weight(1f),
            )
            SpaceNavItem(
                selected = current == GuerillaSpace.SETUP,
                icon = R.drawable.ic_ms_tune,
                label = stringResource(R.string.g_tab_setup),
                onClick = { onSelect(GuerillaSpace.SETUP) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SpaceNavItem(
    selected: Boolean,
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val iconColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "navIcon",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "navLabel",
    )
    Column(
        modifier
            .height(64.dp)
            .clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MsIcon(icon, 20.dp, iconColor)
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = labelColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun GuerillaMetricsSheet(
    cards: List<DashboardCardItem>,
    onToggle: (DashboardCardId) -> Unit,
    onMoveUp: (DashboardCardId) -> Unit,
    onMoveDown: (DashboardCardId) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    GuerillaSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.g_sheet_metrics_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                stringResource(R.string.g_sheet_metrics_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        GuerillaHairline()
        cards.forEachIndexed { index, item ->
            val label = when (item.id) {
                DashboardCardId.AA_PREVIEW -> stringResource(R.string.g_card_preview)
                DashboardCardId.CONNECTION_HEALTH -> stringResource(R.string.g_card_health)
                DashboardCardId.ACTIVE_TRIP -> stringResource(R.string.g_card_trip)
                DashboardCardId.FUEL_RANGE -> stringResource(R.string.g_card_fuel)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.IconButton(
                    onClick = { onMoveUp(item.id) },
                    enabled = index > 0,
                    modifier = Modifier.size(40.dp),
                ) {
                    MsIcon(
                        R.drawable.ic_ms_keyboard_arrow_up,
                        20.dp,
                        if (index > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                androidx.compose.material3.IconButton(
                    onClick = { onMoveDown(item.id) },
                    enabled = index < cards.lastIndex,
                    modifier = Modifier.size(40.dp),
                ) {
                    MsIcon(
                        R.drawable.ic_ms_keyboard_arrow_down,
                        20.dp,
                        if (index < cards.lastIndex) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                )
                Box(
                    Modifier
                        .clickable(role = Role.Switch) { onToggle(item.id) }
                        .padding(8.dp),
                ) {
                    GuerillaSwitch(item.enabled)
                }
            }
            GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            androidx.compose.material3.TextButton(onClick = onReset) {
                Text(
                    stringResource(R.string.g_reset),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
