package com.smajenterprise.incognitoaway.feature.appblocking.domain

/** What app blocking at Basic (the accessibility service) is actually doing. Strict suspends apps instead. */
enum class AppBlockingStatus {
    /** Accessibility access hasn't been given, or was taken away with nothing left to block. */
    OFF,
    ON,
    /** It was on and there are apps to block, but accessibility access was turned off, e.g. by a force stop. */
    STOPPED;

    companion object {
        fun of(accessOn: Boolean, wasOn: Boolean, hasBlockedApps: Boolean): AppBlockingStatus = when {
            accessOn -> ON
            wasOn && hasBlockedApps -> STOPPED
            else -> OFF
        }
    }
}
