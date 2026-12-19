@file:Suppress("LongParameterList")

package com.reau.app.ui.guerilla

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reau.app.R
import com.reau.app.dash.video.VideoEncoder
import com.reau.app.settings.AppLanguage
import com.reau.app.settings.AppLanguages
import com.reau.app.settings.MapTheme
import com.reau.app.settings.REauSettings
import com.reau.app.settings.VideoPace
import com.reau.app.ui.components.MsIcon
import com.reau.app.ui.theme.LocalREauStatus

@Composable
fun GuerillaSetupScreen(
    settings: REauSettings,
    autoStartNav: Boolean,
    allowBatterySaver: Boolean,
    appDarkMode: Boolean,
    onAutoStartNav: (Boolean) -> Unit,
    onAllowBatterySaver: (Boolean) -> Unit,
    onAppDarkMode: (Boolean) -> Unit,
    dashName: String,
    permissionsMissing: Int,
    aaVersion: String?,
    appVersion: String,
    onSave: (REauSettings) -> Unit,
    onOpenWifi: () -> Unit,
    onOpenFit: () -> Unit,
    onOpenJoystick: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenAboutData: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenMetrics: () -> Unit,
    onOpenAllSettings: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenServer: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenKeepAlive: () -> Unit,
    onOpenTips: () -> Unit,
    onSendWallpaper: () -> Unit,
    isStopped: Boolean,
    onClearTrips: () -> Unit,
    onLanguage: (AppLanguage) -> Unit,
) {
    val context = LocalContext.current
    val status = LocalREauStatus.current
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var askClearTrips by rememberSaveable { mutableStateOf(false) }

    val currentLang = remember(context) { AppLanguages.current(context) }

    Column(Modifier.fillMaxSize()) {
        GuerillaScreenHeader(
            title = stringResource(R.string.g_setup_title),
            subtitle = if (dashName.isNotBlank()) {
                stringResource(R.string.g_setup_sub_paired, dashName, appVersion)
            } else {
                stringResource(R.string.g_setup_sub_unpaired, appVersion)
            },
        )
        GuerillaHairline()

        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
        Spacer(Modifier.height(8.dp))

        // 2×2 Open Hairline Action Grid — Swiss clarity, zero box fills or borders
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            QuickGridCell(
                title = stringResource(R.string.g_tile_fit),
                subtitle = stringResource(R.string.g_tile_fit_sub),
                onClick = onOpenFit,
                modifier = Modifier.weight(1f),
                leading = { MiniDialIcon(settings.cropPercent) },
            )
            Box(
                Modifier
                    .width(1.dp)
                    .fillMaxHeight(),
            ) {
                androidx.compose.material3.VerticalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            QuickGridCell(
                title = stringResource(R.string.g_tile_wifi),
                subtitle = if (dashName.isNotBlank()) {
                    dashName
                } else {
                    stringResource(R.string.g_tile_wifi_unset)
                },
                statusDot = if (dashName.isNotBlank()) status.success else status.warning,
                onClick = onOpenWifi,
                modifier = Modifier.weight(1f),
                leading = {
                    MsIcon(
                        R.drawable.ic_ms_wifi,
                        22.dp,
                        if (dashName.isNotBlank()) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
        }
        GuerillaHairline()
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            QuickGridCell(
                title = stringResource(R.string.g_tile_joystick),
                subtitle = stringResource(R.string.g_tile_joystick_sub),
                onClick = onOpenJoystick,
                modifier = Modifier.weight(1f),
                leading = {
                    MsIcon(R.drawable.ic_ms_gamepad, 22.dp, MaterialTheme.colorScheme.onBackground)
                },
            )
            Box(Modifier.width(1.dp).fillMaxHeight()) {
                androidx.compose.material3.VerticalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            QuickGridCell(
                title = stringResource(R.string.g_tile_perms),
                subtitle = if (permissionsMissing == 0) {
                    stringResource(R.string.g_tile_perms_ok)
                } else {
                    stringResource(R.string.g_tile_perms_need, permissionsMissing)
                },
                statusDot = if (permissionsMissing == 0) status.success else status.warning,
                onClick = onOpenPermissions,
                modifier = Modifier.weight(1f),
                leading = {
                    MsIcon(
                        R.drawable.ic_ms_shield,
                        22.dp,
                        if (permissionsMissing == 0) MaterialTheme.colorScheme.onBackground else status.warning,
                    )
                },
            )
        }
        GuerillaHairline()

        Spacer(Modifier.height(28.dp))

        // Connection & Maps
        GuerillaSectionTitle(stringResource(R.string.g_sec_connection))
        Spacer(Modifier.height(6.dp))
        GuerillaToggleRow(
            title = stringResource(R.string.g_auto_start_title),
            subtitle = stringResource(R.string.g_auto_start_sub),
            checked = autoStartNav,
            onToggle = onAutoStartNav,
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaToggleRow(
            title = stringResource(R.string.g_auto_join_title),
            subtitle = stringResource(R.string.g_auto_join_sub),
            checked = settings.autoJoinWifi,
            onToggle = { onSave(settings.copy(autoJoinWifi = it)) },
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaToggleRow(
            title = stringResource(R.string.g_allow_saver_title),
            subtitle = stringResource(R.string.g_allow_saver_sub),
            checked = allowBatterySaver,
            onToggle = onAllowBatterySaver,
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaToggleRow(
            title = stringResource(R.string.g_app_dark_title),
            subtitle = stringResource(R.string.g_app_dark_sub),
            checked = appDarkMode,
            onToggle = onAppDarkMode,
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaChoiceRow(
            title = stringResource(R.string.g_map_look_title),
            options = listOf(
                stringResource(R.string.g_map_look_auto),
                stringResource(R.string.g_map_look_day),
                stringResource(R.string.g_map_look_night),
            ),
            selectedIndex = MapTheme.entries.indexOf(settings.mapTheme).coerceAtLeast(0),
            onSelect = { onSave(settings.copy(mapTheme = MapTheme.entries[it])) },
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaChoiceRow(
            title = stringResource(R.string.g_pace_title),
            options = listOf(
                stringResource(R.string.g_pace_standard),
                stringResource(R.string.g_pace_smooth),
            ),
            selectedIndex = VideoPace.entries.indexOf(settings.videoPace).coerceAtLeast(0),
            onSelect = { onSave(settings.copy(videoPace = VideoPace.entries[it])) },
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaChoiceRow(
            title = stringResource(R.string.g_encoder_title),
            options = listOf(
                stringResource(R.string.g_encoder_phone),
                stringResource(R.string.g_encoder_sw),
            ),
            selectedIndex = VideoEncoder.entries.indexOf(settings.videoEncoder).coerceAtLeast(0),
            onSelect = { onSave(settings.copy(videoEncoder = VideoEncoder.entries[it], videoEncoderMediaTekDefault = false)) },
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaToggleRow(
            title = stringResource(R.string.g_lock_mode_title),
            subtitle = stringResource(R.string.g_lock_mode_sub),
            checked = settings.lockMode,
            onToggle = { onSave(settings.copy(lockMode = it)) },
        )

        Spacer(Modifier.height(24.dp))

        // Alerts & display
        GuerillaSectionTitle(stringResource(R.string.g_sec_audio_display))
        Spacer(Modifier.height(6.dp))
        GuerillaToggleRow(
            title = stringResource(R.string.g_spoken_title),
            subtitle = stringResource(R.string.g_spoken_sub),
            checked = settings.spokenAlerts,
            onToggle = { onSave(settings.copy(spokenAlerts = it)) },
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaActionRow(
            title = stringResource(R.string.g_metrics_title),
            subtitle = stringResource(R.string.g_metrics_sub),
            onClick = onOpenMetrics,
        )

        Spacer(Modifier.height(24.dp))

        // Dash & advanced (exposes every original REau feature & screen)
        GuerillaSectionTitle(stringResource(R.string.g_sec_advanced))
        Spacer(Modifier.height(6.dp))
        GuerillaActionRow(
            title = stringResource(R.string.g_all_settings_title),
            subtitle = stringResource(R.string.g_all_settings_sub),
            onClick = onOpenAllSettings,
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaActionRow(
            title = stringResource(R.string.g_weather_title),
            subtitle = stringResource(R.string.g_weather_sub),
            onClick = onOpenWeather,
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaActionRow(
            title = stringResource(R.string.g_server_title),
            subtitle = stringResource(R.string.g_server_sub),
            onClick = onOpenServer,
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaActionRow(
            title = stringResource(R.string.g_logs_title),
            subtitle = stringResource(R.string.g_logs_sub),
            onClick = onOpenLogs,
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaActionRow(
            title = stringResource(R.string.g_keep_alive_title),
            subtitle = stringResource(R.string.g_keep_alive_sub),
            onClick = onOpenKeepAlive,
        )

        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaActionRow(
            title = stringResource(R.string.g_send_wallpaper_title),
            subtitle = if (isStopped) stringResource(R.string.g_send_wallpaper_sub) else stringResource(R.string.g_send_wallpaper_busy),
            onClick = { if (isStopped) onSendWallpaper() },
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaActionRow(
            title = stringResource(R.string.tips_title),
            subtitle = stringResource(R.string.g_tips_sub),
            onClick = onOpenTips,
        )

        Spacer(Modifier.height(24.dp))

        // App
        GuerillaSectionTitle(stringResource(R.string.g_sec_app))
        Spacer(Modifier.height(6.dp))
        GuerillaActionRow(
            title = stringResource(R.string.g_language_title),
            value = languageDisplayName(currentLang),
            onClick = { showLanguageDialog = true },
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaActionRow(
            title = stringResource(R.string.g_about_title),
            subtitle = stringResource(R.string.g_about_setup_sub),
            onClick = onOpenAboutData,
        )
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
        GuerillaActionRow(
            title = stringResource(R.string.g_clear_history_title),
            subtitle = stringResource(R.string.g_clear_history_sub),
            onClick = { askClearTrips = true },
            destructive = true,
        )

        Spacer(Modifier.height(24.dp))

        GuerillaActionRow(
            title = stringResource(R.string.g_versions_title),
            subtitle = stringResource(
                R.string.g_versions_sub,
                appVersion,
                aaVersion ?: stringResource(R.string.g_aa_not_found),
            ),
            onClick = {},
            showChevron = false,
        )
        @Suppress("UNUSED_EXPRESSION")
        onOpenTerms

        Spacer(Modifier.height(32.dp))
        }
    }

    if (showLanguageDialog) {
        GuerillaSheet(onDismiss = { showLanguageDialog = false }) {
            Text(
                stringResource(R.string.g_language_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(8.dp))
            GuerillaHairline()
            AppLanguage.entries.forEach { lang ->
                val selected = lang == currentLang
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.RadioButton) {
                            showLanguageDialog = false
                            onLanguage(lang)
                        }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = languageDisplayName(lang),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                    )
                    if (selected) {
                        GuerillaStatusDot(MaterialTheme.colorScheme.primary, size = 7.dp)
                    }
                }
                GuerillaHairline(Modifier.padding(horizontal = 24.dp))
            }
        }
    }

    if (askClearTrips) {
        AlertDialog(
            onDismissRequest = { askClearTrips = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.g_clear_title), style = MaterialTheme.typography.headlineSmall) },
            text = { Text(stringResource(R.string.g_clear_body), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        askClearTrips = false
                        onClearTrips()
                    },
                ) {
                    Text(stringResource(R.string.g_clear_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { askClearTrips = false }) {
                    Text(stringResource(R.string.g_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }
}

@Composable
private fun QuickGridCell(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    statusDot: Color? = null,
    leading: @Composable () -> Unit,
) {
    Column(
        modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            leading()
            if (statusDot != null) {
                GuerillaStatusDot(statusDot, size = 7.dp)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** Tiny architectural circle preview visualizing the rider's current map crop percentage. */
@Composable
private fun MiniDialIcon(cropPercent: Int) {
    val outer = MaterialTheme.colorScheme.onBackground
    val accent = MaterialTheme.colorScheme.primary
    val innerFraction = (cropPercent / 100f).coerceIn(0.35f, 0.92f)
    Canvas(Modifier.size(22.dp)) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = outer, radius = r - 1.dp.toPx(), center = c, style = Stroke(1.5.dp.toPx()))
        drawCircle(color = accent, radius = (r - 2.dp.toPx()) * innerFraction, center = c, style = Stroke(1.5.dp.toPx()))
    }
}

private fun languageDisplayName(lang: AppLanguage): String = when (lang) {
    AppLanguage.AUTO -> "System default"
    AppLanguage.PT -> "Português (Brasil)"
    AppLanguage.EN -> "English"
    AppLanguage.ES -> "Español"
    AppLanguage.HI -> "हिन्दी"
}
