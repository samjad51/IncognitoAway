package com.smajenterprise.incognitoaway.feature.onboarding.domain

import com.smajenterprise.incognitoaway.feature.dashboard.domain.SetupSteps
import com.smajenterprise.incognitoaway.feature.onboarding.domain.OnboardingStep.GUARD
import com.smajenterprise.incognitoaway.feature.onboarding.domain.OnboardingStep.SITES
import com.smajenterprise.incognitoaway.feature.onboarding.domain.OnboardingStep.SUMMARY
import com.smajenterprise.incognitoaway.feature.onboarding.domain.OnboardingStep.TABS
import com.smajenterprise.incognitoaway.feature.onboarding.domain.OnboardingStep.WELCOME
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnboardingStepTest {
    private val nothing = SetupSteps(webFilter = false, incognito = false, guard = false, lock = false)

    private val everything = SetupSteps(webFilter = true, incognito = true, guard = true, lock = true)

    @Test
    fun `goes through every step the first time, even if some are done`() {
        for (done in listOf(nothing, everything)) {
            assertEquals(SITES, WELCOME.next(done, summaryReached = false))
            assertEquals(TABS, SITES.next(done, summaryReached = false))
            assertEquals(GUARD, TABS.next(done, summaryReached = false))
            assertEquals(SUMMARY, GUARD.next(done, summaryReached = false))
        }
    }

    @Test
    fun `passes over finished steps once the summary has been reached`() {
        assertEquals(TABS, SITES.next(nothing, summaryReached = true))
        assertEquals(GUARD, SITES.next(nothing.copy(incognito = true), summaryReached = true))
        assertEquals(SUMMARY, SITES.next(nothing.copy(incognito = true, guard = true), summaryReached = true))
    }

    @Test
    fun `back goes to the step before`() {
        assertEquals(TABS, GUARD.previous(summaryReached = false))
        assertEquals(WELCOME, SITES.previous(summaryReached = false))
        assertNull(WELCOME.previous(summaryReached = false))
    }

    @Test
    fun `back returns to the summary once it has been reached`() {
        assertEquals(SUMMARY, SITES.previous(summaryReached = true))
        assertEquals(SUMMARY, GUARD.previous(summaryReached = true))
        assertNull(SUMMARY.previous(summaryReached = true))
    }
}
