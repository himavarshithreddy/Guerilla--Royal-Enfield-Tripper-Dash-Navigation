package com.reau.app.ui.cockpit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.reau.app.R
import com.reau.app.dash.video.VideoEncoder
import com.reau.app.settings.AppLanguage
import com.reau.app.settings.AppLanguages
import com.reau.app.settings.MapTheme
import com.reau.app.settings.REauSettings
import com.reau.app.settings.VideoPace
import com.reau.app.ui.components.NavRow
import com.reau.app.ui.components.SegmentedRow
import com.reau.app.ui.components.SettingsGroup
import com.reau.app.ui.components.SwitchRow
import com.reau.app.ui.components.ValueRow
import com.reau.app.ui.theme.LocalREauStatus

@Suppress("LongParameterList")
@Composable
fun CockpitSettingsTab(
    settings: REauSettings,
    aaVersion: String?,
    reauVersion: String,
    onSave: (REauSettings) -> Unit,
    onOpenWifi: () -> Unit,
    onOpenFit: () -> Unit,
    onOpenJoystick: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenAboutData: () -> Unit,
    onOpenTerms: () -> Unit,
    onCustomizeCards: () -> Unit,
    onClearTrips: () -> Unit,
    onLanguage: (AppLanguage) -> Unit,
) {
    val context = LocalContext.current
    var askClearTrips by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsGroup(
            R.drawable.ic_ms_wifi,
            stringResource(R.string.cockpit_cat_connection),
            listOf(
                { NavRow(stringResource(R.string.cockpit_wifi_pairing_title), onOpenWifi, "settings_wifi") },
                {
                    SwitchRow(
                        stringResource(R.string.cockpit_auto_wifi_title),
                        settings.autoJoinWifi,
                        { onSave(settings.copy(autoJoinWifi = it)) },
                        "auto_wifi",
                        sub = stringResource(R.string.cockpit_auto_wifi_sub),
                    )
                },
                {
                    SegmentedRow(
                        stringResource(R.string.video_pace_title),
                        listOf(
                            stringResource(R.string.video_pace_original) to "pace_orig",
                            stringResource(R.string.video_pace_reau) to "pace_reau",
                        ),
                        VideoPace.entries.indexOf(settings.videoPace),
                        { onSave(settings.copy(videoPace = VideoPace.entries[it])) },
                        sub = stringResource(R.string.video_pace_sub),
                        tag = "video_pace",
                    )
                },
                {
                    SegmentedRow(
                        stringResource(R.string.video_encoder_title),
                        listOf(
                            stringResource(R.string.video_encoder_phone) to "enc_phone",
                            stringResource(R.string.video_encoder_software) to "enc_sw",
                        ),
                        VideoEncoder.entries.indexOf(settings.videoEncoder),
                        { onSave(settings.copy(videoEncoder = VideoEncoder.entries[it], videoEncoderMediaTekDefault = false)) },
                        sub = stringResource(R.string.video_encoder_sub),
                        tag = "video_encoder",
                    )
                },
            ),
        )

        SettingsGroup(
            R.drawable.ic_ms_map,
            stringResource(R.string.cockpit_cat_navigation),
            listOf(
                {
                    NavRow(
                        stringResource(R.string.cockpit_screen_fit_title),
                        onOpenFit,
                        "settings_fit",
                        sub = stringResource(R.string.cockpit_screen_fit_sub),
                    )
                },
                {
                    SegmentedRow(
                        stringResource(R.string.map_theme_title),
                        listOf(
                            stringResource(R.string.cockpit_map_theme_auto) to "theme_auto",
                            stringResource(R.string.cockpit_map_theme_light) to "theme_light",
                            stringResource(R.string.cockpit_map_theme_dark) to "theme_dark",
                        ),
                        MapTheme.entries.indexOf(settings.mapTheme),
                        { onSave(settings.copy(mapTheme = MapTheme.entries[it])) },
                        tag = "map_theme",
                    )
                },
                {
                    SwitchRow(
                        stringResource(R.string.lock_mode_title),
                        settings.lockMode,
                        { onSave(settings.copy(lockMode = it)) },
                        "lock_mode",
                        sub = stringResource(R.string.lock_mode_sub),
                    )
                },
            ),
        )

        SettingsGroup(
            R.drawable.ic_ms_gamepad,
            stringResource(R.string.cockpit_cat_joystick),
            listOf(
                { NavRow(stringResource(R.string.joystick_title), onOpenJoystick, "settings_joystick") },
                {
                    SwitchRow(
                        stringResource(R.string.cockpit_answer_calls_title),
                        settings.answerCalls,
                        { onSave(settings.copy(answerCalls = it)) },
                        "answer_calls",
                    )
                },
                {
                    SwitchRow(
                        stringResource(R.string.gemini_title),
                        settings.gemini,
                        { onSave(settings.copy(gemini = it)) },
                        "gemini",
                    )
                },
            ),
        )

        SettingsGroup(
            R.drawable.ic_ms_tune,
            stringResource(R.string.cockpit_cat_hud),
            listOf(
                { NavRow(stringResource(R.string.cockpit_customize_cards), onCustomizeCards, "customize_cards") },
                { SwitchRow(stringResource(R.string.call_card_title), settings.callCard, { onSave(settings.copy(callCard = it)) }, "call_card") },
                { SwitchRow(stringResource(R.string.volume_card_title), settings.volumeCard, { onSave(settings.copy(volumeCard = it)) }, "volume_card") },
                { SwitchRow(stringResource(R.string.action_echo_title), settings.actionEcho, { onSave(settings.copy(actionEcho = it)) }, "action_echo") },
                { SwitchRow(stringResource(R.string.joystick_legend_title), settings.joystickLegend, { onSave(settings.copy(joystickLegend = it)) }, "joystick_legend") },
            ),
        )

        var chosenLang by remember { mutableStateOf(AppLanguages.current(context)) }
        val langNames = mapOf(
            AppLanguage.AUTO to R.string.language_auto,
            AppLanguage.PT to R.string.language_pt,
            AppLanguage.EN to R.string.language_en,
            AppLanguage.ES to R.string.language_es,
            AppLanguage.HI to R.string.language_hi,
        )
        SettingsGroup(
            R.drawable.ic_ms_tune,
            stringResource(R.string.cockpit_cat_appearance),
            listOf(
                {
                    SegmentedRow(
                        stringResource(R.string.language_title),
                        AppLanguage.entries.map { stringResource(langNames.getValue(it)) to "lang_${it.name}" },
                        AppLanguage.entries.indexOf(chosenLang),
                        {
                            chosenLang = AppLanguage.entries[it]
                            onLanguage(chosenLang)
                        },
                        tag = "language",
                    )
                },
            ),
        )

        SettingsGroup(
            R.drawable.ic_ms_folder_managed,
            stringResource(R.string.cockpit_cat_local),
            listOf(
                { SwitchRow(stringResource(R.string.use_location_title), settings.useLocation, { onSave(settings.copy(useLocation = it)) }, "use_location") },
                { SwitchRow(stringResource(R.string.cockpit_record_video_title), settings.recordVideo, { onSave(settings.copy(recordVideo = it)) }, "record_video") },
                { SwitchRow(stringResource(R.string.record_sessions_title), settings.recordSessions, { onSave(settings.copy(recordSessions = it)) }, "record_sessions") },
                { NavRow(stringResource(R.string.cockpit_trips_clear), { askClearTrips = true }, "clear_trips") },
            ),
        )

        SettingsGroup(
            R.drawable.ic_ms_info,
            stringResource(R.string.cockpit_cat_about),
            listOf(
                { NavRow(stringResource(R.string.cockpit_permissions_title), onOpenPermissions, "settings_permissions") },
                { NavRow(stringResource(R.string.cockpit_about_data_title), onOpenAboutData, "settings_about_data") },
                { NavRow(stringResource(R.string.cockpit_terms_title), onOpenTerms, "settings_terms") },
                { ValueRow("Guerilla", reauVersion, "version_reau", mono = true) },
                { ValueRow("Android Auto", aaVersion ?: "—", "version_aa", mono = true) },
            ),
        )
    }

    if (askClearTrips) {
        AlertDialog(
            onDismissRequest = { askClearTrips = false },
            title = { Text(stringResource(R.string.cockpit_trips_clear)) },
            text = { Text(stringResource(R.string.cockpit_trips_clear_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    askClearTrips = false
                    onClearTrips()
                }) {
                    Text(stringResource(R.string.cockpit_trips_clear), color = LocalREauStatus.current.errorText)
                }
            },
            dismissButton = {
                TextButton(onClick = { askClearTrips = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}
