package com.smajenterprise.incognitoaway.feature.dashboard.domain

/**
 * The steps of setting up, and which are done. Onboarding goes through them, and Home shows them until they're finished.
 *
 * @param guard accessibility access is on, and uninstall protection too if this version has it.
 * @param lock an unlock method has been chosen. This isn't a step of setting up.
 */
data class SetupSteps(val webFilter: Boolean, val incognito: Boolean, val guard: Boolean, val lock: Boolean) {
    val remaining: Int get() = listOf(webFilter, incognito, guard).count { !it }
    val complete: Boolean get() = remaining == 0

    companion object {
        const val TOTAL = 3
    }
}

/** What the panel at the top of Home is about. */
enum class HomeStage {
    /** Something that was working has stopped. */
    PROBLEM,
    SETUP,
    /** Setup is finished or was put off, and something important is off. */
    PARTIAL,
    /** Everything is on, but it can still be turned off or uninstalled easily. */
    COVERED,
    PROTECTED;

    companion object {
        /** @param setupFinished the steps have all been done once, or the user put them off. */
        fun of(
            hasProblem: Boolean,
            strict: Boolean,
            setupFinished: Boolean,
            steps: SetupSteps,
            forSomeoneElse: Boolean,
            uninstallProtected: Boolean
        ): HomeStage = when {
            hasProblem -> PROBLEM
            !strict && !setupFinished && !steps.complete -> SETUP
            !steps.webFilter || !steps.incognito || (forSomeoneElse && !steps.lock) -> PARTIAL
            strict || (steps.lock && uninstallProtected) -> PROTECTED
            else -> COVERED
        }
    }
}
