package com.reau.app.ui

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.reau.app.R
import com.reau.app.ui.components.ButtonOverlayPreview
import com.reau.app.ui.components.MsIcon
import com.reau.app.ui.components.PanelMaskOverlay
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.reau.app.ui.guerilla.GuerillaHairline
import com.reau.app.ui.guerilla.GuerillaScreenHeader
import com.reau.app.ui.theme.REauTheme
import com.reau.app.ui.theme.LocalREauNight
import com.reau.app.ui.components.StatsOverlayPreview
import com.reau.app.ui.components.hairline
import com.reau.app.ui.theme.Grafite
import com.reau.app.ui.theme.REauSpace
import com.reau.app.video.ButtonOverlay
import com.reau.app.video.PhonePreview
import com.reau.app.video.StatsOverlay

/**
 * Android Auto running in the background, on the phone's own screen: the compositor draws Android Auto's whole
 * picture on this screen's surface while it is open ([PhonePreview]). View only, unless the rider switched on touching
 * it ([touch]): then a finger on the picture goes to Android Auto (PhoneTouch). The top bar with the mask's chip and
 * the picture stay; only the fit ([fit]) scrolls. With the phone on its side the screen is the picture alone, full screen
 * ([AaFullScreen]): the whole of Android Auto's picture, on black, with the system bars hidden; Back leaves the full screen first.
 */
@Composable
fun AndroidAutoScreen(
    onBack: () -> Unit,
    touch: Boolean = false,
    mask: AaScreenMask? = null,
    fit: AaScreenFit? = null,
    stats: StatsOverlay? = null,
    button: ButtonOverlay? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val landscape = AaFullScreen.isLandscape(LocalConfiguration.current.orientation)
    var dismissed by rememberSaveable { mutableStateOf(false) }
    var manualFull by rememberSaveable { mutableStateOf(false) }
    var selectedTab by remember(fit?.screen) { mutableStateOf(FitTab.opening(fit?.screen ?: com.reau.app.aa.AaScreen.APPS)) }
    val latestFit by rememberUpdatedState(fit)
    val latestTab by rememberUpdatedState(selectedTab)
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }
    val onDragMask: ((Float, Float, Int, Int) -> Unit)? = if (fit != null) {
        { dx, dy, boxW, boxH ->
            val f = latestFit
            if (f != null) {
                val viewport = com.reau.app.video.CompositorMath.previewViewport(
                    com.reau.app.aa.AaVideo.WIDTH, com.reau.app.aa.AaVideo.HEIGHT, boxW, boxH,
                )
                if (viewport.w > 0 && viewport.h > 0) {
                    dragAccumX += dx * com.reau.app.aa.AaVideo.WIDTH.toFloat() / viewport.w
                    dragAccumY += dy * com.reau.app.aa.AaVideo.HEIGHT.toFloat() / viewport.h
                    val stepX = dragAccumX.toInt()
                    val stepY = dragAccumY.toInt()
                    if (stepX != 0 || stepY != 0) {
                        dragAccumX -= stepX
                        dragAccumY -= stepY
                        val s = f.settings
                        val tab = latestTab
                        val p = if (tab == FitTab.NAV) s.navFit else s.appsFit
                        val updated = when (p.fit) {
                            com.reau.app.settings.Fit.CROP -> {
                                val (rangeX, rangeY) = com.reau.app.video.FrameFit.cropRange(s.content, p.cropPercent, s.frameSize)
                                val baseX = p.cropX ?: ((rangeX.first + rangeX.last) / 2)
                                val baseY = p.cropY ?: ((rangeY.first + rangeY.last) / 2)
                                p.copy(
                                    cropX = (baseX + stepX).coerceIn(rangeX),
                                    cropY = (baseY + stepY).coerceIn(rangeY),
                                )
                            }
                            com.reau.app.settings.Fit.WHOLE_VISIBLE -> p.copy(
                                moveX = (p.moveX - stepX).coerceIn(com.reau.app.settings.REauSettings.MOVE),
                                moveY = (p.moveY - stepY).coerceIn(com.reau.app.settings.REauSettings.MOVE),
                            )
                        }
                        f.change(if (tab == FitTab.NAV) s.copy(navFit = updated) else s.withAppsFit(updated))
                    }
                }
            }
        }
    } else null
    val activeMask = mask?.let { m ->
        if (fit != null) {
            val mapping = if (selectedTab == FitTab.NAV) fit.settings.navMapping else fit.settings.mapping
            AaScreenMask(m.on, mapping, m.sourceW, m.sourceH, m.area, m.onChange)
        } else {
            m
        }
    }
    LaunchedEffect(landscape) { dismissed = AaFullScreen.dismissedAfter(landscape, dismissed) }
    val full = manualFull || AaFullScreen.on(landscape, dismissed)
    DisposableEffect(manualFull) {
        val act = context.findActivity()
        if (manualFull) {
            act?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            act?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            act?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    // The first Back leaves the full screen (and stays on this screen); the next one leaves the screen.
    BackHandler(enabled = full) {
        manualFull = false
        dismissed = true
    }
    BackHandler(enabled = !full, onBack = onBack)
    ImmersiveWhile(full)
    DisposableEffect(Unit) { onDispose { PhonePreview.hide() } }
    val dark = LocalREauNight.current
    SystemBarIcons(dark)
    REauTheme(dark = dark) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxSize(),
            color = if (full) Color.Black else MaterialTheme.colorScheme.background,
        ) {
            Column(Modifier.fillMaxSize()) {
                if (!full) {
                    GuerillaScreenHeader(
                        title = stringResource(R.string.aa_screen_title),
                        onBack = onBack,
                        titleStyle = MaterialTheme.typography.titleLarge,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                activeMask?.let { MaskToggle(it) }
                                androidx.compose.material3.IconButton(
                                    onClick = { manualFull = true },
                                    modifier = Modifier.size(44.dp).testTag("aa_screen_expand"),
                                ) {
                                    MsIcon(
                                        R.drawable.ic_ms_fit_screen,
                                        22.dp,
                                        MaterialTheme.colorScheme.onBackground,
                                        description = stringResource(R.string.aa_screen_expand),
                                    )
                                }
                            }
                        },
                    )
                }
                Box(if (full) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
                    Column(if (full) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
                        PictureBox(full, touch, activeMask, fit != null, stats, button, onDragMask)
                    }
                    if (full && manualFull) {
                        androidx.compose.material3.IconButton(
                            onClick = { manualFull = false },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .windowInsetsPadding(WindowInsets.displayCutout)
                                .padding(12.dp)
                                .size(44.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .testTag("aa_screen_collapse"),
                        ) {
                            MsIcon(
                                R.drawable.ic_ms_fit_screen,
                                20.dp,
                                Color.White,
                                description = stringResource(R.string.aa_screen_collapse),
                            )
                        }
                    }
                }
                if (!full) TouchLine(touch)
                if (!full && fit != null) {
                    Column(
                        Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding()
                            .padding(top = 12.dp, bottom = 28.dp),
                    ) { FitPanel(fit.settings, fit.change, fit.screen, fit.assistant, tab = selectedTab, onTab = { selectedTab = it }) }
                }
            }
        }
    }
}

/**
 * The picture: a box with the surface and, over it and only when not full screen, what is drawn for the dash (the mask, the stats text, the last button).
 * Full screen the surface takes the whole window (inside a display cutout) and the compositor draws the whole picture on it, centred, on black; the same
 * view stays in the tree, so turning the phone only changes its size.
 */
@Composable
private fun ColumnScope.PictureBox(
    full: Boolean, touch: Boolean, mask: AaScreenMask?, withFit: Boolean, stats: StatsOverlay?, button: ButtonOverlay?,
    onDragMask: ((Float, Float, Int, Int) -> Unit)? = null,
) {
    // With the fit here, the picture takes just its own shape and the fit scrolls under it
    val picture = if (withFit) Modifier.fillMaxWidth().aspectRatio(PICTURE_SHAPE) else Modifier.fillMaxWidth().weight(1f)
    val box = if (full) {
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).testTag("aa_screen_full")
    } else {
        Modifier.padding(horizontal = 8.dp, vertical = 6.dp).then(picture).clip(RoundedCornerShape(4.dp)).background(Color.Black)
    }
    Box(box) {
        AndroidView(
            factory = { context ->
                PictureSurface(context).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) = Unit
                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) =
                            PhonePreview.show(holder.surface, width, height)
                        override fun surfaceDestroyed(holder: SurfaceHolder) = PhonePreview.hide()
                    })
                }
            },
            update = { view -> view.setOnTouchListener(if (touch) FingerToAndroidAuto else null) },
            modifier = Modifier.fillMaxSize().testTag("aa_screen_picture"),
        )
        if (!full && mask != null) {
            // Over the picture, drawing only: the finger still reaches the picture under it.
            if (mask.on) {
                val dragModifier = if (onDragMask != null) {
                    val currentDrag by rememberUpdatedState(onDragMask)
                    Modifier.pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            currentDrag(dragAmount.x, dragAmount.y, size.width, size.height)
                        }
                    }
                } else {
                    Modifier
                }
                PanelMaskOverlay(mask, Modifier.matchParentSize().then(dragModifier).testTag("aa_screen_mask"))
            }
            // The stats text where it lands on the dash's frame, with the switch on; a sample of its numbers.
            if (stats?.on == true) StatsOverlayPreview(mask, stats, Modifier.matchParentSize().testTag("aa_screen_stats"))
            // The last-button text likewise: the last press, or a sample before any.
            if (button?.on == true) ButtonOverlayPreview(mask, button, Modifier.matchParentSize().testTag("aa_screen_button"))
        }
    }
}

/** What a finger on the picture does, under it, with a thin line below. */
@Composable
private fun TouchLine(touch: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MsIcon(R.drawable.ic_ms_touch_app, 18.dp, if (touch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(if (touch) R.string.aa_screen_touch_short else R.string.aa_screen_view_only),
                style = MaterialTheme.typography.bodySmall,
                color = if (touch) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        GuerillaHairline(Modifier.padding(horizontal = 24.dp))
    }
}

/** Simple icon-only header button for toggling the dash mask. */
@Composable
private fun MaskToggle(mask: AaScreenMask) {
    val colors = MaterialTheme.colorScheme
    val what = stringResource(R.string.aa_screen_mask)
    val ink = if (mask.on) colors.onBackground else colors.onSurfaceVariant
    androidx.compose.material3.IconButton(
        onClick = { mask.onChange(!mask.on) },
        modifier = Modifier
            .size(44.dp)
            .semantics { contentDescription = what }
            .testTag("aa_screen_mask_switch"),
    ) {
        MsIcon(if (mask.on) R.drawable.ic_ms_visibility else R.drawable.ic_ms_visibility_off, 22.dp, ink)
    }
}

private const val PICTURE_SHAPE = 800f / 480f

/** The finger, one at a time: the first pointer's down, moves and lift (or cancel) go to [PhonePreview.touch]. */
private object FingerToAndroidAuto : android.view.View.OnTouchListener {
    override fun onTouch(view: android.view.View, event: android.view.MotionEvent): Boolean {
        val action = when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> com.reau.app.aa.PhoneTouch.Action.DOWN
            android.view.MotionEvent.ACTION_MOVE -> com.reau.app.aa.PhoneTouch.Action.MOVE
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> com.reau.app.aa.PhoneTouch.Action.UP
            else -> null
        } ?: return true
        PhonePreview.touch(com.reau.app.aa.PhoneTouch(action, event.getX(0), event.getY(0)))
        if (event.actionMasked == android.view.MotionEvent.ACTION_UP) view.performClick()
        return true
    }
}

/** The picture's surface; it takes a click so a finger listener on it stays accessible (lint's ClickableViewAccessibility). */
private class PictureSurface(context: android.content.Context) : SurfaceView(context) {
    override fun performClick(): Boolean = super.performClick()
}

private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
