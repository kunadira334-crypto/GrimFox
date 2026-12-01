package com.grimfox.manager.ui

import com.grimfox.manager.ui.navigation.GrimNavMode
import com.grimfox.manager.ui.navigation.grimNavModeFor
import com.grimfox.manager.ui.screen.formatHudUptime
import org.junit.Assert.assertEquals
import org.junit.Test

class TacticalLogicTest {
    @Test fun phoneUsesTopNavigation() {
        assertEquals(GrimNavMode.Top, grimNavModeFor(320))
        assertEquals(GrimNavMode.Top, grimNavModeFor(599))
    }
    @Test fun widerWindowsKeepAdaptiveNavigation() {
        assertEquals(GrimNavMode.Rail, grimNavModeFor(600))
        assertEquals(GrimNavMode.Rail, grimNavModeFor(999))
        assertEquals(GrimNavMode.Sidebar, grimNavModeFor(1000))
    }
    @Test fun uptimeIsFormattedFromMilliseconds() {
        assertEquals("00:01:54", formatHudUptime(114_000))
        assertEquals("01:01:01", formatHudUptime(3_661_000))
    }
    @Test fun negativeAndSubSecondDurationsDoNotLeakIntoHud() {
        assertEquals("00:00:00", formatHudUptime(-1))
        assertEquals("00:00:00", formatHudUptime(999))
    }
    @Test fun longUptimesDoNotWrapAtMidnight() {
        assertEquals("24:00:00", formatHudUptime(86_400_000))
        assertEquals("100:00:00", formatHudUptime(360_000_000))
    }
}
