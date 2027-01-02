package com.smajenterprise.incognitoaway.feature.dashboard.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStageTest {
    private val done = SetupSteps(webFilter = true, incognito = true, guard = true, lock = true)

    private fun stage(
        steps: SetupSteps = done, hasProblem: Boolean = false, strict: Boolean = false, setupFinished: Boolean = true,
        forSomeoneElse: Boolean = false, uninstallProtected: Boolean = false
    ) = HomeStage.of(hasProblem, strict, setupFinished, steps, forSomeoneElse, uninstallProtected)

    @Test
    fun aProblemComesBeforeSetup() {
        assertEquals(HomeStage.PROBLEM, stage(SetupSteps(true, false, false, false), hasProblem = true, setupFinished = false))
    }

    @Test
    fun setupShowsUntilItIsFinishedOrPutOff() {
        val steps = SetupSteps(webFilter = true, incognito = false, guard = false, lock = false)
        assertEquals(2, steps.remaining)
        assertEquals(HomeStage.SETUP, stage(steps, setupFinished = false))
        assertEquals(HomeStage.PARTIAL, stage(steps))
    }

    @Test
    fun choosingALockIsNotPartOfSetup() {
        val steps = done.copy(lock = false)
        assertTrue(steps.complete)
        assertEquals(HomeStage.COVERED, stage(steps, setupFinished = false))
    }

    @Test
    fun noLockOnlyCountsAsPartialForSomeoneElse() {
        val steps = done.copy(lock = false)
        assertEquals(HomeStage.COVERED, stage(steps))
        assertEquals(HomeStage.PARTIAL, stage(steps, forSomeoneElse = true))
    }

    @Test
    fun protectedNeedsALockAndUninstallProtection() {
        assertEquals(HomeStage.COVERED, stage())
        assertEquals(HomeStage.COVERED, stage(done.copy(lock = false), uninstallProtected = true))
        assertEquals(HomeStage.PROTECTED, stage(uninstallProtected = true))
    }

    @Test
    fun strictSkipsSetupButNotAProblem() {
        assertEquals(HomeStage.PROTECTED, stage(strict = true, setupFinished = false))
        assertEquals(HomeStage.PARTIAL, stage(done.copy(incognito = false), strict = true, setupFinished = false))
        assertEquals(HomeStage.PROBLEM, stage(strict = true, hasProblem = true))
    }
}
