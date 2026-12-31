package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import com.smajenterprise.incognitoaway.feature.tabblocking.domain.BrowserCheck.Status
import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserCheckTest {
    @Test
    fun onlyConfirmedOnceATabHasBeenDetected() {
        assertEquals(Status.UNCONFIRMED, BrowserCheck.statusOf(notificationsAllowed = true, testFailed = false, lastDetectedAt = 0))
        assertEquals(Status.CONFIRMED, BrowserCheck.statusOf(notificationsAllowed = true, testFailed = false, lastDetectedAt = 1))
    }

    @Test
    fun problemsOutrankAnEarlierDetection() {
        assertEquals(Status.NOT_DETECTED, BrowserCheck.statusOf(notificationsAllowed = true, testFailed = true, lastDetectedAt = 1))
        assertEquals(Status.NOTIFICATIONS_OFF, BrowserCheck.statusOf(notificationsAllowed = false, testFailed = true, lastDetectedAt = 1))
    }
}
