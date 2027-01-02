package com.smajenterprise.incognitoaway.feature.onboarding.domain

import com.smajenterprise.incognitoaway.feature.dashboard.domain.SetupSteps

/** The screens of first-run setup, in order. */
enum class OnboardingStep {
    /** Asks whose phone it is. */
    WELCOME,
    SITES,
    TABS,
    /** Accessibility access and uninstall protection. */
    GUARD,
    SUMMARY;

    /**
     * The next screen.
     *
     * @param summaryReached the steps are being finished off from the summary, so any that are done are passed over.
     */
    fun next(done: SetupSteps, summaryReached: Boolean): OnboardingStep =
        if (!summaryReached) entries[ordinal + 1] else entries.first { it > this && !it.isDone(done) }

    /**
     * The screen Back goes to, or null to leave.
     *
     * @param summaryReached Back from a step returns there, and setup can't be started again.
     */
    fun previous(summaryReached: Boolean): OnboardingStep? = when {
        this == WELCOME || this == SUMMARY -> null
        summaryReached -> SUMMARY
        else -> entries[ordinal - 1]
    }

    private fun isDone(done: SetupSteps): Boolean = when (this) {
        SITES -> done.webFilter
        TABS -> done.incognito
        GUARD -> done.guard
        WELCOME, SUMMARY -> false
    }
}
