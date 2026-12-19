package com.reau.app.service

import android.content.Intent
import android.os.PowerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerSaveGuardTest {
    @Test
    fun protectedOnlyWhenBatteryOptimizationExempt() {
        assertTrue(PowerSaveGuard.isProtected(batteryExempt = true))
        assertFalse(PowerSaveGuard.isProtected(batteryExempt = false))
    }

    @Test
    fun gpsPollingSlowsDownUnderBatterySaver() {
        assertEquals(2_000L, PowerSaveGuard.tripGpsIntervalMs(powerSaveOn = false))
        assertEquals(10_000L, PowerSaveGuard.tripGpsIntervalMs(powerSaveOn = true))
        assertEquals(5f, PowerSaveGuard.tripGpsMinDistanceM(powerSaveOn = false))
        assertEquals(15f, PowerSaveGuard.tripGpsMinDistanceM(powerSaveOn = true))
    }

    @Test
    fun fpsCeilingCapsAtStandardUnderBatterySaver() {
        assertEquals(6, PowerSaveGuard.effectiveFpsCeiling(6, powerSaveOn = false))
        assertEquals(4, PowerSaveGuard.effectiveFpsCeiling(6, powerSaveOn = true))
        assertEquals(4, PowerSaveGuard.effectiveFpsCeiling(4, powerSaveOn = true))
        assertEquals(2, PowerSaveGuard.effectiveFpsCeiling(2, powerSaveOn = true))
    }

    @Test
    fun refreshesLocksOnPowerTransitionsOnly() {
        assertTrue(PowerSaveGuard.shouldRefreshLocks(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        assertTrue(PowerSaveGuard.shouldRefreshLocks(PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED))
        assertTrue(PowerSaveGuard.shouldRefreshLocks(Intent.ACTION_SCREEN_OFF))
        assertFalse(PowerSaveGuard.shouldRefreshLocks(Intent.ACTION_SCREEN_ON))
        assertFalse(PowerSaveGuard.shouldRefreshLocks(Intent.ACTION_BATTERY_LOW))
    }

    @Test
    fun detectsAggressiveOemManufacturers() {
        assertTrue(PowerSaveGuard.needsOemBackgroundSetting("Samsung"))
        assertTrue(PowerSaveGuard.needsOemBackgroundSetting("samsung"))
        assertTrue(PowerSaveGuard.needsOemBackgroundSetting("Xiaomi"))
        assertTrue(PowerSaveGuard.needsOemBackgroundSetting("realme"))
        assertFalse(PowerSaveGuard.needsOemBackgroundSetting("Google"))
        assertFalse(PowerSaveGuard.needsOemBackgroundSetting(null))
    }
}
