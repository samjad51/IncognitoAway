package com.smajenterprise.incognitoaway.feature.webfilter.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebFilterStatusTest {
    @Test
    fun offWhenNotWanted_evenWhileVpnIsShuttingDown() {
        assertEquals(WebFilterStatus.OFF, WebFilterStatus.of(wanted = false, vpnRunning = true, turnedOffOutside = false))
        assertEquals(WebFilterStatus.OFF, WebFilterStatus.of(wanted = false, vpnRunning = false, turnedOffOutside = true))
    }

    @Test
    fun onOnlyWhenVpnIsRunning() {
        assertEquals(WebFilterStatus.ON, WebFilterStatus.of(wanted = true, vpnRunning = true, turnedOffOutside = false))
        assertEquals(WebFilterStatus.TURNED_OFF_OUTSIDE, WebFilterStatus.of(wanted = true, vpnRunning = false, turnedOffOutside = true))
        assertEquals(WebFilterStatus.NOT_RUNNING, WebFilterStatus.of(wanted = true, vpnRunning = false, turnedOffOutside = false))
    }

    @Test
    fun stoppedMeansWantedButNotFiltering() {
        assertTrue(WebFilterStatus.TURNED_OFF_OUTSIDE.stopped)
        assertTrue(WebFilterStatus.NOT_RUNNING.stopped)
        assertFalse(WebFilterStatus.ON.stopped)
        assertFalse(WebFilterStatus.OFF.stopped)
    }
}
