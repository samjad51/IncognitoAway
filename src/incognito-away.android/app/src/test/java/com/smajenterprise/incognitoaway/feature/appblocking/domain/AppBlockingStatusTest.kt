package com.smajenterprise.incognitoaway.feature.appblocking.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AppBlockingStatusTest {
    @Test
    fun onWheneverAccessIsOn() {
        assertEquals(AppBlockingStatus.ON, AppBlockingStatus.of(accessOn = true, wasOn = false, hasBlockedApps = false))
        assertEquals(AppBlockingStatus.ON, AppBlockingStatus.of(accessOn = true, wasOn = true, hasBlockedApps = true))
    }

    @Test
    fun stoppedOnlyIfItWasOnAndThereAreAppsToBlock() {
        assertEquals(AppBlockingStatus.STOPPED, AppBlockingStatus.of(accessOn = false, wasOn = true, hasBlockedApps = true))
        assertEquals(AppBlockingStatus.OFF, AppBlockingStatus.of(accessOn = false, wasOn = true, hasBlockedApps = false))
        assertEquals(AppBlockingStatus.OFF, AppBlockingStatus.of(accessOn = false, wasOn = false, hasBlockedApps = true))
    }
}
