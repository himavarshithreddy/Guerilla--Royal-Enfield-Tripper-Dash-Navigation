package com.reau.app.trips

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.reau.app.settings.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Local ride & GPS trip tracker tied to the active projection session.
 * Gracefully records session duration even if location permission or GPS is disabled.
 */
object TripTracker {
    private const val MIN_TRIP_DURATION_MS = 10_000L
    private const val MIN_GPS_STEP_M = 8.0
    private const val MAX_ACCURACY_M = 35f
    private const val MAX_ROUTE_POINTS = 5_000

    private val lock = Any()
    private val _active = MutableStateFlow(ActiveTripState())
    val active: StateFlow<ActiveTripState> = _active.asStateFlow()

    private var appContext: Context? = null
    private var locationManager: LocationManager? = null
    private var listener: LocationListener? = null
    private var startedWallMs = 0L
    private var startedMonoMs = 0L
    private var distanceMeters = 0.0
    private var maxSpeedMps = 0f
    private var lastPoint: TripPoint? = null
    private val points = mutableListOf<TripPoint>()

    fun start(context: Context, nowWallMs: Long = System.currentTimeMillis(), nowMonoMs: Long = android.os.SystemClock.elapsedRealtime()) {
        val ctx = context.applicationContext
        synchronized(lock) {
            if (_active.value.isRecording) return
            appContext = ctx
            startedWallMs = nowWallMs
            startedMonoMs = nowMonoMs
            distanceMeters = 0.0
            maxSpeedMps = 0f
            lastPoint = null
            points.clear()

            val gpsStarted = startGpsIfPermitted(ctx)
            _active.value = ActiveTripState(
                isRecording = true,
                startedAtMs = nowWallMs,
                elapsedMs = 0L,
                distanceMeters = 0.0,
                currentSpeedMps = 0f,
                avgSpeedMps = 0f,
                maxSpeedMps = 0f,
                pointsCount = 0,
                gpsActive = gpsStarted,
            )
        }
    }

    fun stopAndSave(nowWallMs: Long = System.currentTimeMillis(), nowMonoMs: Long = android.os.SystemClock.elapsedRealtime()) {
        val record: TripRecord?
        val ctx: Context?
        synchronized(lock) {
            if (!_active.value.isRecording) return
            stopGps()
            ctx = appContext
            val durationMs = (nowMonoMs - startedMonoMs).coerceAtLeast(0L)
            record = if (durationMs >= MIN_TRIP_DURATION_MS || distanceMeters >= MIN_GPS_STEP_M) {
                TripRecord(
                    id = UUID.randomUUID().toString(),
                    startedAtMs = startedWallMs,
                    endedAtMs = nowWallMs,
                    durationMs = durationMs,
                    distanceMeters = distanceMeters,
                    avgSpeedMps = TripMath.avgSpeedMps(distanceMeters, durationMs),
                    maxSpeedMps = maxSpeedMps,
                    routePoints = points.toList(),
                )
            } else {
                null
            }
            _active.value = ActiveTripState()
            points.clear()
            lastPoint = null
        }
        if (record != null && ctx != null) {
            TripRepository.open(ctx).saveTrip(record)
        }
    }

    fun refreshElapsed(nowMonoMs: Long = android.os.SystemClock.elapsedRealtime()) {
        synchronized(lock) {
            val cur = _active.value
            if (!cur.isRecording) return
            val elapsed = (nowMonoMs - startedMonoMs).coerceAtLeast(0L)
            _active.value = cur.copy(
                elapsedMs = elapsed,
                avgSpeedMps = TripMath.avgSpeedMps(distanceMeters, elapsed),
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun startGpsIfPermitted(ctx: Context): Boolean {
        val useLocation = runCatching { SettingsStore.open(ctx).load().useLocation }.getOrDefault(true)
        if (!useLocation) return false
        val fineGranted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!fineGranted) return false
        val lm = ctx.getSystemService(LocationManager::class.java) ?: return false
        val enabled = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        if (!enabled) return false
        val powerSave = runCatching {
            ctx.getSystemService(android.os.PowerManager::class.java)?.isPowerSaveMode == true
        }.getOrDefault(false)
        val intervalMs = com.reau.app.service.PowerSaveGuard.tripGpsIntervalMs(powerSave)
        val minDistM = com.reau.app.service.PowerSaveGuard.tripGpsMinDistanceM(powerSave)
        // Reuse Google Maps / Android Auto's active location stream instead of waking a second dedicated GPS session.
        val provider = when {
            powerSave && lm.allProviders.contains(LocationManager.PASSIVE_PROVIDER) -> LocationManager.PASSIVE_PROVIDER
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
                lm.allProviders.contains(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
            else -> LocationManager.GPS_PROVIDER
        }

        val l = LocationListener { loc -> onLocation(loc) }
        return runCatching {
            lm.requestLocationUpdates(
                provider,
                intervalMs,
                minDistM,
                l,
                Looper.getMainLooper(),
            )
            locationManager = lm
            listener = l
            true
        }.getOrDefault(false)
    }

    private fun stopGps() {
        val lm = locationManager
        val l = listener
        locationManager = null
        listener = null
        if (lm != null && l != null) {
            runCatching { lm.removeUpdates(l) }
        }
    }

    private fun onLocation(loc: Location) {
        if (loc.hasAccuracy() && loc.accuracy > MAX_ACCURACY_M) return
        val nowMono = android.os.SystemClock.elapsedRealtime()
        synchronized(lock) {
            if (!_active.value.isRecording) return
            val speed = if (loc.hasSpeed()) loc.speed.coerceAtLeast(0f) else 0f
            val pt = TripPoint(
                lat = loc.latitude,
                lng = loc.longitude,
                speedMps = speed,
                timestampMs = loc.time,
            )
            val prev = lastPoint
            if (prev != null) {
                val delta = TripMath.distanceMeters(prev.lat, prev.lng, pt.lat, pt.lng)
                if (delta >= MIN_GPS_STEP_M) {
                    distanceMeters += delta
                    lastPoint = pt
                    if (points.size < MAX_ROUTE_POINTS) points.add(pt)
                }
            } else {
                lastPoint = pt
                points.add(pt)
            }
            if (speed > maxSpeedMps) maxSpeedMps = speed
            val elapsed = (nowMono - startedMonoMs).coerceAtLeast(0L)
            _active.value = _active.value.copy(
                elapsedMs = elapsed,
                distanceMeters = distanceMeters,
                currentSpeedMps = speed,
                avgSpeedMps = TripMath.avgSpeedMps(distanceMeters, elapsed),
                maxSpeedMps = maxSpeedMps,
                pointsCount = points.size,
                gpsActive = true,
            )
        }
    }
}
