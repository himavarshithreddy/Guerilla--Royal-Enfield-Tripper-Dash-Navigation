package com.reau.app.service

import android.content.Intent
import android.os.PowerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Runtime protection policy for phones that stay in Battery Saver mode continuously.
 *
 * Android cannot let a third-party app disable Battery Saver, so Guerilla cooperates with it deeply:
 * 1. Keeps partial CPU and Wi-Fi locks verified and re-acquired across Power Save, Doze, and screen-off transitions.
 * 2. Reduces our own local TripTracker GPS polling 5x while Battery Saver is active (Android Auto Maps keeps its own nav GPS).
 * 3. Provides exact fps ceiling guidance and OEM whitelist detection without touching wire-level `aa/` or `dash/protocol/` logic.
 */
object PowerSaveGuard {
    internal const val GPS_INTERVAL_NORMAL_MS = 2_000L
    internal const val GPS_INTERVAL_SAVER_MS = 10_000L
    internal const val GPS_MIN_DIST_NORMAL_M = 5f
    internal const val GPS_MIN_DIST_SAVER_M = 15f
    internal const val SAVER_FPS_CEILING = 4

    private val AGGRESSIVE_OEMS = setOf(
        "samsung", "xiaomi", "redmi", "poco", "realme", "oppo", "vivo", "oneplus", "huawei", "honor",
    )

    private val _powerSaveActive = MutableStateFlow(false)
    val powerSaveActive: StateFlow<Boolean> = _powerSaveActive.asStateFlow()

    @Volatile private var listener: ((action: String, saverOn: Boolean?, dozing: Boolean?) -> Unit)? = null

    fun setListener(cb: (action: String, saverOn: Boolean?, dozing: Boolean?) -> Unit) {
        listener = cb
    }

    fun clearListener() {
        listener = null
    }

    fun seed(saverOn: Boolean?) {
        if (saverOn != null) _powerSaveActive.value = saverOn
    }

    /** Called by [SystemEvents] on power-save, doze, or screen-off transitions. */
    fun onPowerEvent(action: String, dozing: Boolean?, saverOn: Boolean?) {
        if (saverOn != null) _powerSaveActive.value = saverOn
        if (shouldRefreshLocks(action)) {
            listener?.invoke(action, saverOn, dozing)
        }
    }

    /** Whether Guerilla can reliably bypass Battery Saver's background network/CPU restrictions. */
    fun isProtected(batteryExempt: Boolean): Boolean = batteryExempt

    /** Local trip-logger GPS interval (ms). Android Auto navigation keeps its own independent GPS fix. */
    fun tripGpsIntervalMs(powerSaveOn: Boolean): Long =
        if (powerSaveOn) GPS_INTERVAL_SAVER_MS else GPS_INTERVAL_NORMAL_MS

    /** Local trip-logger GPS minimum displacement (meters). */
    fun tripGpsMinDistanceM(powerSaveOn: Boolean): Float =
        if (powerSaveOn) GPS_MIN_DIST_SAVER_M else GPS_MIN_DIST_NORMAL_M

    /** Caps optional higher frame rates under Battery Saver to prevent thermal throttling and OS kills. */
    fun effectiveFpsCeiling(requestedFps: Int, powerSaveOn: Boolean): Int =
        if (powerSaveOn) requestedFps.coerceAtMost(SAVER_FPS_CEILING) else requestedFps

    /** Transitions where Android/OEM power managers are known to drop or throttle locks/sockets. */
    fun shouldRefreshLocks(action: String): Boolean = action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED ||
        action == PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED ||
        action == Intent.ACTION_SCREEN_OFF

    /** Manufacturers with extra background-kill policies beyond standard Android Battery Optimization. */
    fun needsOemBackgroundSetting(manufacturer: String?): Boolean =
        manufacturer?.trim()?.lowercase() in AGGRESSIVE_OEMS
}
