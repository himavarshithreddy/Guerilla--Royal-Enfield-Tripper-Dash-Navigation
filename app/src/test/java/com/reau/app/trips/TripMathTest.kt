package com.reau.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripMathTest {
    @Test
    fun `distanceMeters returns zero for identical coordinates`() {
        assertEquals(0.0, TripMath.distanceMeters(12.9716, 77.5946, 12.9716, 77.5946), 0.001)
    }

    @Test
    fun `distanceMeters computes realistic Haversine distance`() {
        // ~1.11 km per 0.01 degree of latitude
        val d = TripMath.distanceMeters(12.9700, 77.5900, 12.9800, 77.5900)
        assertTrue("Expected ~1112m, got $d", d in 1100.0..1125.0)
    }

    @Test
    fun `avgSpeedMps handles zero duration and computes m per s`() {
        assertEquals(0f, TripMath.avgSpeedMps(1000.0, 0L), 0.001f)
        assertEquals(10f, TripMath.avgSpeedMps(1000.0, 100_000L), 0.001f)
    }
}
