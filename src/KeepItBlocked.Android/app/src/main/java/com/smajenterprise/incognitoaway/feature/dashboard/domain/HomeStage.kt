package com.smajenterprise.incognitoaway.feature.dashboard.domain

/** The steps Home shows until setup is finished. */
data class SetupSteps(val webFilter: Boolean, val incognito: Boolean, val lock: Boolean) {
    val remaining: Int get() = listOf(webFilter, incognito, lock).count { !it }
    val complete: Boolean get() = remaining == 0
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
