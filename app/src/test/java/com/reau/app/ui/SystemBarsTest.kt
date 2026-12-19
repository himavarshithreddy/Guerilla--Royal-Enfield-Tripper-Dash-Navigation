package com.reau.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemBarsTest {
    @Test
    fun `the navigation bar takes dark icons on the light theme's Marfim page and light ones on the dark theme's Grafite`() {
        assertTrue(SystemBars.darkNavigationIcons(darkTheme = false))
        assertFalse(SystemBars.darkNavigationIcons(darkTheme = true))
    }

    @Test
    fun `the status bar takes dark icons on light theme and light icons on dark theme`() {
        assertTrue(SystemBars.darkStatusIcons(darkTheme = false))
        assertFalse(SystemBars.darkStatusIcons(darkTheme = true))
    }
}
