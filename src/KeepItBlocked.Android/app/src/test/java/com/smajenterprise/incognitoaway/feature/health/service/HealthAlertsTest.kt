package com.smajenterprise.incognitoaway.feature.health.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthAlertsTest {
    private val hour = 60 * 60 * 1000L
    private val start = 1_000 * hour

    @Test
    fun alertsOnlyAboutNewProblems() {
        assertTrue(HealthAlerts.shouldAlert(setOf("A"), emptySet(), 0, start))
        assertFalse(HealthAlerts.shouldAlert(setOf("A"), setOf("A"), start, start + hour))
        assertTrue(HealthAlerts.shouldAlert(setOf("A", "B"), setOf("A"), start, start + hour))
        assertFalse(HealthAlerts.shouldAlert(setOf("A"), setOf("A", "B"), start, start + hour))
    }

    @Test
    fun remindsOnceADay() {
        assertFalse(HealthAlerts.shouldAlert(setOf("A"), setOf("A"), start, start + 23 * hour))
        assertTrue(HealthAlerts.shouldAlert(setOf("A"), setOf("A"), start, start + 24 * hour))
    }

    @Test
    fun neverAlertsWhenEverythingWorks() {
        assertFalse(HealthAlerts.shouldAlert(emptySet(), setOf("A"), 0, start))
    }

    @Test
    fun movingTheClockBackDoesNotSilenceReminders() {
        assertTrue(HealthAlerts.shouldAlert(setOf("A"), setOf("A"), start, start - hour))
    }
}
