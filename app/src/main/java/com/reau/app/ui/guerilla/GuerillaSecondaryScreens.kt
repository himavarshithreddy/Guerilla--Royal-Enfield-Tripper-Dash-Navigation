@file:Suppress("LongParameterList", "LongMethod", "TooManyFunctions")

package com.reau.app.ui.guerilla

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.reau.app.R
import com.reau.app.aa.AaVideo
import com.reau.app.aa.JoystickBindings
import com.reau.app.aa.JoystickBindings.Action
import com.reau.app.aa.JoystickBindings.Control
import com.reau.app.aa.JoystickBindings.Gesture
import com.reau.app.aa.JoystickBindings.Mode
import com.reau.app.aa.JoystickBindings.Slot
import com.reau.app.settings.AppPermissions
import com.reau.app.settings.REauSettings
import com.reau.app.ui.AppTheme
import com.reau.app.ui.PairingUi
import com.reau.app.ui.PermissionsActions
import com.reau.app.ui.SettingsActions
import com.reau.app.ui.components.MsIcon
import com.reau.app.ui.theme.GuerillaNumeric
import com.reau.app.ui.theme.LocalREauStatus
import com.reau.app.ui.theme.REauMono
import com.reau.app.video.PhonePreview
import kotlin.math.roundToInt

// ── 1. Bike Wi-Fi Pairing ───────────────────────────────────────────────────────────────────────────────────────────

@Composable
fun GuerillaWifiScreen(
    settings: REauSettings,
    pairing: PairingUi,
    actions: SettingsActions,
    wifiRadioOff: Boolean,
    scanAllowed: Boolean = true,
    projectionRunning: Boolean = false,
    onOpenWifiPanel: () -> Unit,
    onBack: () -> Unit,
) {
    val status = LocalREauStatus.current
    var ssid by rememberSaveable(pairing.ssid) { mutableStateOf(pairing.ssid) }
    var password by rememberSaveable(pairing.password) { mutableStateOf(pairing.password) }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var askForget by rememberSaveable { mutableStateOf(false) }
    val hasSaved = pairing.ssid.isNotBlank()

    AppTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding(),
        ) {
            GuerillaScreenHeader(title = stringResource(R.string.g_wifi_title), onBack = onBack)

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.g_wifi_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )

                if (wifiRadioOff) {
                    Spacer(Modifier.height(8.dp))
                    GuerillaHairline()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GuerillaStatusDot(status.error)
                        Text(
                            stringResource(R.string.g_wifi_radio_off),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onOpenWifiPanel) {
                            Text(stringResource(R.string.g_wifi_open_panel), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    GuerillaHairline()
                }

                if (!scanAllowed) {
                    Spacer(Modifier.height(8.dp))
                    GuerillaHairline()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GuerillaStatusDot(status.warning)
                        Text(
                            stringResource(R.string.wifi_scan_off),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    GuerillaHairline()
                }

                if (projectionRunning) {
                    Spacer(Modifier.height(8.dp))
                    GuerillaHairline()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GuerillaStatusDot(status.warning)
                        Text(
                            stringResource(R.string.wifi_running_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    GuerillaHairline()
                }

                if (hasSaved) {
                    Row(
                        Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GuerillaStatusDot(status.success)
                        Text(
                            stringResource(R.string.g_wifi_saved_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = status.successText,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Column(
                    Modifier.padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    OutlinedTextField(
                        value = ssid,
                        onValueChange = { ssid = it },
                        label = { Text(stringResource(R.string.g_wifi_ssid_label)) },
                        placeholder = { Text(stringResource(R.string.g_wifi_ssid_hint), style = REauMono) },
                        textStyle = REauMono.copy(color = MaterialTheme.colorScheme.onBackground),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            cursorColor = MaterialTheme.colorScheme.primary,
                        ),
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.g_wifi_pass_label)) },
                        placeholder = { Text(stringResource(R.string.g_wifi_pass_hint)) },
                        textStyle = REauMono.copy(color = MaterialTheme.colorScheme.onBackground),
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                MsIcon(
                                    if (showPassword) R.drawable.ic_ms_visibility_off else R.drawable.ic_ms_visibility,
                                    20.dp,
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            cursorColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }

                Spacer(Modifier.height(20.dp))
                GuerillaHairline()
                GuerillaToggleRow(
                    title = stringResource(R.string.g_auto_join_title),
                    subtitle = stringResource(R.string.g_auto_join_sub),
                    checked = settings.autoJoinWifi,
                    onToggle = { actions.onSettings(settings.copy(autoJoinWifi = it)) },
                )
                GuerillaHairline()

                if (hasSaved) {
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.Start) {
                        TextButton(onClick = { askForget = true }, enabled = !projectionRunning) {
                            Text(
                                stringResource(R.string.g_wifi_forget),
                                color = if (projectionRunning) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
                GuerillaPrimaryButton(
                    label = stringResource(R.string.g_wifi_save),
                    onClick = {
                        actions.onPairing(pairing.copy(ssid = ssid.trim(), password = password))
                        onBack()
                    },
                    enabled = ssid.trim().isNotEmpty() && !projectionRunning,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (askForget) {
        AlertDialog(
            onDismissRequest = { askForget = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.g_wifi_forget_title), style = MaterialTheme.typography.headlineSmall) },
            text = { Text(stringResource(R.string.g_wifi_forget_body), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        askForget = false
                        actions.onForgetDash()
                        onBack()
                    },
                ) {
                    Text(stringResource(R.string.g_wifi_forget), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { askForget = false }) {
                    Text(stringResource(R.string.g_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }
}

// ── 2. Circular Dash Fit ────────────────────────────────────────────────────────────────────────────────────────────

@Composable
fun GuerillaFitScreen(
    settings: REauSettings,
    isLive: Boolean = false,
    onSave: (REauSettings) -> Unit,
    onBack: () -> Unit,
) {
    val ratio = AaVideo.WIDTH.toFloat() / AaVideo.HEIGHT.toFloat()
    val maskColor = MaterialTheme.colorScheme.primary

    AppTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding(),
        ) {
            GuerillaScreenHeader(
                title = stringResource(R.string.g_fit_title),
                onBack = onBack,
                trailing = {
                    TextButton(
                        onClick = {
                            onSave(
                                settings.copy(
                                    cropPercent = 64,
                                    zoom = 100,
                                    moveX = 0,
                                    moveY = 0,
                                ),
                            )
                        },
                    ) {
                        Text(
                            stringResource(R.string.g_reset),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                },
            )

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.g_fit_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(12.dp))

                // Preview frame with optional authentic round Tripper Dash bezel mask
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .aspectRatio(ratio)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF141311)),
                    contentAlignment = Alignment.Center,
                ) {
                    DisposableEffect(Unit) { onDispose { PhonePreview.hide() } }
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
                    if (settings.dashMask) {
                        Canvas(Modifier.fillMaxSize()) {
                            val r = (size.minDimension * 0.45f) * (settings.cropPercent / 100f).coerceIn(0.35f, 1f)
                            val cx = size.width / 2f + settings.moveX * 0.5f
                            val cy = size.height / 2f + settings.moveY * 0.5f
                            drawCircle(
                                color = maskColor,
                                radius = r,
                                center = Offset(cx.coerceIn(0f, size.width), cy.coerceIn(0f, size.height)),
                                style = Stroke(width = 2.dp.toPx()),
                            )
                        }
                    }
                    if (!isLive) {
                        Text(
                            text = stringResource(R.string.g_fit_preview_waiting),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xB3F2EDE3),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 40.dp),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                GuerillaHairline()
                GuerillaToggleRow(
                    title = stringResource(R.string.g_fit_mask),
                    checked = settings.dashMask,
                    onToggle = { onSave(settings.copy(dashMask = it)) },
                )
                GuerillaHairline(Modifier.padding(horizontal = 24.dp))
                FitSliderRow(
                    label = stringResource(R.string.g_fit_crop),
                    valueText = "${settings.cropPercent}%",
                    value = settings.cropPercent.toFloat(),
                    range = 20f..100f,
                    onValueChange = { onSave(settings.copy(cropPercent = it.roundToInt())) },
                )
                GuerillaHairline(Modifier.padding(horizontal = 24.dp))
                FitSliderRow(
                    label = stringResource(R.string.g_fit_zoom),
                    valueText = "${settings.zoom}%",
                    value = settings.zoom.toFloat(),
                    range = 50f..200f,
                    onValueChange = { onSave(settings.copy(zoom = it.roundToInt())) },
                )
                GuerillaHairline(Modifier.padding(horizontal = 24.dp))
                FitSliderRow(
                    label = stringResource(R.string.g_fit_shift_x),
                    valueText = "${settings.moveX} px",
                    value = settings.moveX.toFloat(),
                    range = -150f..150f,
                    onValueChange = { onSave(settings.copy(moveX = it.roundToInt())) },
                )
                GuerillaHairline(Modifier.padding(horizontal = 24.dp))
                FitSliderRow(
                    label = stringResource(R.string.g_fit_shift_y),
                    valueText = "${settings.moveY} px",
                    value = settings.moveY.toFloat(),
                    range = -150f..150f,
                    onValueChange = { onSave(settings.copy(moveY = it.roundToInt())) },
                )
                GuerillaHairline(Modifier.padding(horizontal = 24.dp))
                GuerillaToggleRow(
                    title = stringResource(R.string.g_fit_touch),
                    subtitle = stringResource(R.string.g_fit_touch_sub),
                    checked = settings.phoneTouch,
                    onToggle = { onSave(settings.copy(phoneTouch = it)) },
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun FitSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(
                valueText,
                style = GuerillaNumeric.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }
}

// ── 3. Handlebar Controls ───────────────────────────────────────────────────────────────────────────────────────────

@Composable
fun GuerillaJoystickScreen(
    settings: REauSettings,
    onSave: (REauSettings) -> Unit,
    onBack: () -> Unit,
) {
    val bindings = remember(settings.joystick) { JoystickBindings.decode(settings.joystick) }
    var mode by rememberSaveable { mutableStateOf(Mode.MAP) }
    var selected by rememberSaveable { mutableStateOf(Control.LEFT) }
    var pickingGesture by rememberSaveable { mutableStateOf<Gesture?>(null) }

    val onceSlot = Slot(mode, selected, Gesture.ONCE)
    val holdSlot = Slot(mode, selected, Gesture.HOLD)
    val isLocked = JoystickBindings.isLocked(onceSlot)

    AppTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding(),
        ) {
            GuerillaScreenHeader(title = stringResource(R.string.g_joy_title), onBack = onBack)

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Box(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                    GuerillaUnderlineTabs(
                        options = listOf(stringResource(R.string.g_joy_mode_map), stringResource(R.string.g_joy_mode_media)),
                        selectedIndex = if (mode == Mode.MAP) 0 else 1,
                        onSelect = { mode = if (it == 0) Mode.MAP else Mode.MEDIA },
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Tactile cross pad mirroring the physical left-handlebar switch cube
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PadKey(stringResource(R.string.g_joy_up), selected == Control.UP) { selected = Control.UP }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PadKey(stringResource(R.string.g_joy_left), selected == Control.LEFT) { selected = Control.LEFT }
                        PadKey(stringResource(R.string.g_joy_center), selected == Control.CENTER) { selected = Control.CENTER }
                        PadKey(stringResource(R.string.g_joy_right), selected == Control.RIGHT) { selected = Control.RIGHT }
                    }
                    PadKey(stringResource(R.string.g_joy_down), selected == Control.DOWN) { selected = Control.DOWN }
                }

                Spacer(Modifier.height(28.dp))
                GuerillaHairline()

                if (isLocked) {
                    Text(
                        stringResource(R.string.g_joy_locked),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    )
                } else {
                    GuerillaActionRow(
                        title = stringResource(R.string.g_joy_tap),
                        value = actionLabel(bindings[onceSlot]),
                        onClick = { pickingGesture = Gesture.ONCE },
                    )
                    GuerillaHairline(Modifier.padding(horizontal = 24.dp))
                    GuerillaActionRow(
                        title = stringResource(R.string.g_joy_hold),
                        value = actionLabel(bindings[holdSlot]),
                        onClick = { pickingGesture = Gesture.HOLD },
                    )
                }
                GuerillaHairline()
            }
        }
    }

    pickingGesture?.let { gesture ->
        val slot = Slot(mode, selected, gesture)
        val currentAction = bindings[slot]
        val choices = Action.entries.filter { it.allowedAt(slot) }
        GuerillaSheet(onDismiss = { pickingGesture = null }) {
            Text(
                stringResource(R.string.g_joy_pick_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(8.dp))
            GuerillaHairline()
            Column(Modifier.verticalScroll(rememberScrollState())) {
                choices.forEach { act ->
                    val active = act == currentAction
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.RadioButton) {
                                val next = bindings.with(slot, act).encode()
                                onSave(settings.copy(joystick = next))
                                pickingGesture = null
                            }
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            actionLabel(act),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        )
                        if (active) GuerillaStatusDot(MaterialTheme.colorScheme.primary, size = 7.dp)
                    }
                    GuerillaHairline(Modifier.padding(horizontal = 24.dp))
                }
            }
        }
    }
}

@Composable
private fun PadKey(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainer
    val fg = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground
    val border = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant
    Box(
        Modifier
            .size(width = 88.dp, height = 56.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(1.25.dp, border, RoundedCornerShape(4.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = fg,
        )
    }
}

@Composable
private fun actionLabel(action: Action): String = when (action) {
    Action.NOTHING -> stringResource(R.string.g_joy_act_nothing)
    Action.WHEEL_PREVIOUS -> stringResource(R.string.g_joy_act_prev)
    Action.WHEEL_NEXT -> stringResource(R.string.g_joy_act_next)
    Action.CONFIRM -> stringResource(R.string.g_joy_act_confirm)
    Action.BACK -> stringResource(R.string.g_joy_act_back)
    Action.HOME -> stringResource(R.string.g_joy_act_home)
    Action.PLAY_PAUSE -> stringResource(R.string.g_joy_act_play)
    Action.NEXT_SONG -> stringResource(R.string.g_joy_act_next_song)
    Action.PREVIOUS_SONG -> stringResource(R.string.g_joy_act_prev_song)
    Action.VOLUME_UP -> stringResource(R.string.g_joy_act_vol_up)
    Action.VOLUME_DOWN -> stringResource(R.string.g_joy_act_vol_down)
    Action.ASSISTANT -> stringResource(R.string.g_joy_act_assistant)
    Action.ZOOM_IN -> stringResource(R.string.g_joy_act_zoom_in)
    Action.ZOOM_OUT -> stringResource(R.string.g_joy_act_zoom_out)
    Action.SWAP_MAP_MUSIC -> stringResource(R.string.g_joy_act_swap)
    Action.OPEN_NAVIGATION -> stringResource(R.string.g_joy_act_nav)
    Action.OPEN_MUSIC -> stringResource(R.string.g_joy_act_music)
    Action.INFO_RING -> stringResource(R.string.g_joy_act_info_ring)
}

// ── 4. Health & Permissions ─────────────────────────────────────────────────────────────────────────────────────────

@Composable
fun GuerillaPermissionsScreen(
    rows: List<AppPermissions.Row>,
    actions: PermissionsActions,
    locationAllowed: Boolean,
    functions: AppPermissions.Functions,
) {
    val status = LocalREauStatus.current
    val missingRuntime = remember(rows, locationAllowed, functions) {
        AppPermissions.askAll(rows, android.os.Build.VERSION.SDK_INT, locationAllowed, functions)
    }

    AppTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding(),
        ) {
            GuerillaScreenHeader(title = stringResource(R.string.g_perms_title), onBack = actions.onBack)

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    stringResource(R.string.g_perms_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                )
                Spacer(Modifier.height(12.dp))
                GuerillaHairline()
                rows.forEachIndexed { index, row ->
                    if (index > 0) GuerillaHairline(Modifier.padding(horizontal = 24.dp))
                    val ask = if (!row.granted) {
                        AppPermissions.ask(row, android.os.Build.VERSION.SDK_INT, locationAllowed)
                    } else {
                        null
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GuerillaStatusDot(if (row.granted) status.success else status.warning, size = 7.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                stringResource(row.explained.title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                stringResource(row.explained.why),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (row.granted) {
                            Text(
                                stringResource(R.string.g_perms_allowed),
                                style = MaterialTheme.typography.labelMedium,
                                color = status.successText,
                            )
                        } else if (ask != null) {
                            TextButton(onClick = { actions.onAsk(ask) }) {
                                Text(
                                    stringResource(R.string.g_perms_allow),
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
                GuerillaHairline()
                Spacer(Modifier.height(8.dp))
                GuerillaActionRow(
                    title = stringResource(R.string.g_perms_app_settings),
                    onClick = actions.onOpenAppSettings,
                )
                Spacer(Modifier.height(16.dp))
            }

            if (missingRuntime.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
                    GuerillaPrimaryButton(
                        label = stringResource(R.string.g_perms_allow_all),
                        onClick = { actions.onAskAll(missingRuntime) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

// ── 5. About Data (100% Local Statement) ────────────────────────────────────────────────────────────────────────────

@Composable
fun GuerillaAboutDataScreen(
    onBack: () -> Unit,
    onOpenCredits: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    AppTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding(),
        ) {
            GuerillaScreenHeader(title = stringResource(R.string.g_about_title), onBack = onBack)

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Column(
                    Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        stringResource(R.string.g_about_p1),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        stringResource(R.string.g_about_p2),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
                GuerillaHairline()
                GuerillaActionRow(
                    title = stringResource(R.string.g_about_credits_link),
                    onClick = onOpenCredits,
                )
                GuerillaHairline(Modifier.padding(horizontal = 24.dp))
                GuerillaActionRow(
                    title = stringResource(R.string.g_about_terms_link),
                    onClick = onOpenTerms,
                )
                GuerillaHairline()
            }
        }
    }
}
