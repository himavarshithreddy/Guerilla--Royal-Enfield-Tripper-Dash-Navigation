package com.reau.app.trips

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A single local GPS sample recorded during a ride. */
data class TripPoint(
    val lat: Double,
    val lng: Double,
    val speedMps: Float,
    val timestampMs: Long,
)

/** A completed ride persisted 100% locally on-device. */
data class TripRecord(
    val id: String,
    val startedAtMs: Long,
    val endedAtMs: Long,
    val durationMs: Long,
    val distanceMeters: Double,
    val avgSpeedMps: Float,
    val maxSpeedMps: Float,
    val routePoints: List<TripPoint> = emptyList(),
)

/** Live telemetry of the currently active ride projection. */
data class ActiveTripState(
    val isRecording: Boolean = false,
    val startedAtMs: Long = 0L,
    val elapsedMs: Long = 0L,
    val distanceMeters: Double = 0.0,
    val currentSpeedMps: Float = 0f,
    val avgSpeedMps: Float = 0f,
    val maxSpeedMps: Float = 0f,
    val pointsCount: Int = 0,
    val gpsActive: Boolean = false,
)

/** Pure distance and speed helpers for local trip recording. */
object TripMath {
    private const val EARTH_RADIUS_M = 6_371_000.0

    /** Haversine distance in meters between two WGS84 coordinates. */
    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_M * c
    }

    fun avgSpeedMps(distanceMeters: Double, durationMs: Long): Float {
        if (durationMs <= 0L || distanceMeters <= 0.0) return 0f
        return (distanceMeters / (durationMs / 1_000.0)).toFloat()
    }
}
