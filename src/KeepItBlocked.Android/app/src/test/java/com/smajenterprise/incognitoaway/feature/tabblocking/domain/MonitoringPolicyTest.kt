package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonitoringPolicyTest {
    private val nights = BlockingSchedule(21 * 60, 7 * 60)
    private val night = 22 * 60
    private val day = 12 * 60

    @Test
    fun blocksAllDayWithoutASchedule() {
        assertTrue(MonitoringPolicy.shouldBlock(true, null, day))
        assertFalse(MonitoringPolicy.shouldBlock(false, null, day))
    }

    @Test
    fun followsTheScheduleOnlyWhenOn() {
        assertTrue(MonitoringPolicy.shouldBlock(true, nights, night))
        assertFalse(MonitoringPolicy.shouldBlock(true, nights, day))
        assertFalse(MonitoringPolicy.shouldBlock(false, nights, night))
    }

    @Test
    fun logging() {
        assertTrue(MonitoringPolicy.shouldRecord(ActivityLoggingMode.ALWAYS, nights, day))
        assertTrue(MonitoringPolicy.shouldRecord(ActivityLoggingMode.SCHEDULED, nights, night))
        assertFalse(MonitoringPolicy.shouldRecord(ActivityLoggingMode.SCHEDULED, nights, day))
        assertTrue(MonitoringPolicy.shouldRecord(ActivityLoggingMode.SCHEDULED, null, day))
        assertFalse(MonitoringPolicy.shouldRecord(ActivityLoggingMode.OFF, null, night))
    }
}
