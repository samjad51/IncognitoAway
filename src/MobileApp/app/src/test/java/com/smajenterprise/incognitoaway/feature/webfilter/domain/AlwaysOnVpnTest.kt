package com.smajenterprise.incognitoaway.feature.webfilter.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AlwaysOnVpnTest {
    @Test
    fun liveAnswerWins() {
        assertEquals(AlwaysOnVpn.ON, AlwaysOnVpn.of(live = true, lastKnown = false))
        assertEquals(AlwaysOnVpn.OFF, AlwaysOnVpn.of(live = false, lastKnown = true))
    }

    @Test
    fun rememberedWhileTheFilterIsStopped() {
        assertEquals(AlwaysOnVpn.ON, AlwaysOnVpn.of(live = null, lastKnown = true))
        assertEquals(AlwaysOnVpn.OFF, AlwaysOnVpn.of(live = null, lastKnown = false))
    }

    @Test
    fun notMistakenForOffWhenNeverKnown() {
        assertEquals(AlwaysOnVpn.UNKNOWN, AlwaysOnVpn.of(live = null, lastKnown = null))
    }
}
