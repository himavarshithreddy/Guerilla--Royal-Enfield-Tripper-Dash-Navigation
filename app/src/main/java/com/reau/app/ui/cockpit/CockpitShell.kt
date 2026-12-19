package com.reau.app.ui.cockpit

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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reau.app.R
import com.reau.app.service.Phase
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
import com.reau.app.ui.components.REauTopBar
import com.reau.app.ui.theme.TachometerRed

enum class CockpitTab { RIDE, BIKE, SETTINGS }

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
@Composable
fun CockpitShell(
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
    onClearTrips: () -> Unit,
    onDeleteTrip: (String) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onSaveSettings: (REauSettings) -> Unit,
    extras: MainExtras,
) {
    var currentTab by rememberSaveable { mutableStateOf(CockpitTab.RIDE) }
    var showCustomizeSheet by rememberSaveable { mutableStateOf(false) }
    val cards by dashboardStore.cards.collectAsStateWithLifecycle()

    AppTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                REauTopBar(
                    title = when (currentTab) {
                        CockpitTab.RIDE -> null
                        CockpitTab.BIKE -> stringResource(R.string.nav_bike)
                        CockpitTab.SETTINGS -> stringResource(R.string.nav_settings)
                    },
                    actions = {
                        if (currentTab == CockpitTab.RIDE && state.lockModeOn &&
                            state.projection.phase != Phase.STOPPED
                        ) {
                            IconButton(
                                onClick = extras.onLockScreen,
                                modifier = Modifier.size(48.dp),
                            ) {
                                MsIcon(
                                    R.drawable.ic_ms_lock,
                                    22.dp,
                                    TachometerRed,
                                    description = stringResource(R.string.cockpit_pocket_lock),
                                )
                            }
                        }
                        if (currentTab == CockpitTab.RIDE || currentTab == CockpitTab.BIKE) {
                            IconButton(
                                onClick = { showCustomizeSheet = true },
                                modifier = Modifier.size(48.dp),
                            ) {
                                MsIcon(
                                    R.drawable.ic_ms_tune,
                                    22.dp,
                                    LocalContentColor.current,
                                    description = stringResource(R.string.cockpit_customize_cards),
                                )
                            }
                        }
                    },
                )
            },
            bottomBar = {
                GuerillaBottomBar(
                    current = currentTab,
                    onSelect = { currentTab = it },
                )
            },
        ) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                when (currentTab) {
                    CockpitTab.RIDE -> RideTab(
                        state = state,
                        activeTrip = activeTrip,
                        cards = cards,
                        onToggle = onToggleProjection,
                        onOpenAndroidAutoSettings = onOpenAndroidAutoSettings,
                        onOpenFit = onOpenFit,
                        onOpenWifi = onOpenWifi,
                        onOpenPermissions = onOpenPermissions,
                        extras = extras,
                    )
                    CockpitTab.BIKE -> BikeAndTripsTab(
                        trips = trips,
                        onDeleteTrip = onDeleteTrip,
                        onClearTrips = onClearTrips,
                    )
                    CockpitTab.SETTINGS -> CockpitSettingsTab(
                        settings = settings,
                        aaVersion = state.androidAutoVersion,
                        reauVersion = state.reauVersion,
                        onSave = { onSaveSettings(it.sanitized()) },
                        onOpenWifi = onOpenWifi,
                        onOpenFit = onOpenFit,
                        onOpenJoystick = onOpenJoystick,
                        onOpenPermissions = onOpenPermissions,
                        onOpenAboutData = onOpenAboutData,
                        onOpenTerms = onOpenTerms,
                        onCustomizeCards = { showCustomizeSheet = true },
                        onClearTrips = onClearTrips,
                        onLanguage = onLanguage,
                    )
                }
            }
        }

        if (showCustomizeSheet) {
            ModalBottomSheet(
                onDismissRequest = { showCustomizeSheet = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                CustomizeCardsSheet(
                    cards = cards,
                    onToggle = dashboardStore::toggle,
                    onMoveUp = dashboardStore::moveUp,
                    onMoveDown = dashboardStore::moveDown,
                    onReset = dashboardStore::reset,
                )
            }
        }
    }
}

@Composable
private fun GuerillaBottomBar(
    current: CockpitTab,
    onSelect: (CockpitTab) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().height(60.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomTabItem(
                selected = current == CockpitTab.RIDE,
                icon = R.drawable.ic_ms_map,
                label = stringResource(R.string.nav_ride),
                onClick = { onSelect(CockpitTab.RIDE) },
                modifier = Modifier.weight(1f),
            )
            BottomTabItem(
                selected = current == CockpitTab.BIKE,
                icon = R.drawable.ic_ms_two_wheeler,
                label = stringResource(R.string.nav_bike),
                onClick = { onSelect(CockpitTab.BIKE) },
                modifier = Modifier.weight(1f),
            )
            BottomTabItem(
                selected = current == CockpitTab.SETTINGS,
                icon = R.drawable.ic_ms_tune,
                label = stringResource(R.string.nav_settings),
                onClick = { onSelect(CockpitTab.SETTINGS) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BottomTabItem(
    selected: Boolean,
    icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier
            .height(60.dp)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .width(28.dp)
                    .height(2.dp)
                    .background(TachometerRed),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            MsIcon(icon, 20.dp, if (selected) TachometerRed else tint)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun CustomizeCardsSheet(
    cards: List<DashboardCardItem>,
    onToggle: (DashboardCardId) -> Unit,
    onMoveUp: (DashboardCardId) -> Unit,
    onMoveDown: (DashboardCardId) -> Unit,
    onReset: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.cockpit_cards_sheet_title),
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(onClick = onReset) {
                Text(stringResource(R.string.cockpit_cards_reset), color = TachometerRed)
            }
        }
        Text(
            stringResource(R.string.cockpit_cards_sheet_sub),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        cards.forEachIndexed { idx, item ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    cardTitle(item.id),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                IconButton(
                    onClick = { onMoveUp(item.id) },
                    enabled = idx > 0,
                    modifier = Modifier.size(48.dp),
                ) {
                    MsIcon(
                        R.drawable.ic_ms_keyboard_arrow_up,
                        20.dp,
                        if (idx > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        description = "Move up",
                    )
                }
                IconButton(
                    onClick = { onMoveDown(item.id) },
                    enabled = idx < cards.lastIndex,
                    modifier = Modifier.size(48.dp),
                ) {
                    MsIcon(
                        R.drawable.ic_ms_keyboard_arrow_down,
                        20.dp,
                        if (idx < cards.lastIndex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        description = "Move down",
                    )
                }
                Switch(
                    checked = item.enabled,
                    onCheckedChange = { onToggle(item.id) },
                )
            }
            if (idx < cards.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun cardTitle(id: DashboardCardId): String = when (id) {
    DashboardCardId.AA_PREVIEW -> stringResource(R.string.cockpit_card_aa_preview)
    DashboardCardId.CONNECTION_HEALTH -> stringResource(R.string.cockpit_card_connection_health)
    DashboardCardId.ACTIVE_TRIP -> stringResource(R.string.cockpit_card_active_trip)
    DashboardCardId.FUEL_RANGE -> stringResource(R.string.cockpit_card_fuel_range)
}
