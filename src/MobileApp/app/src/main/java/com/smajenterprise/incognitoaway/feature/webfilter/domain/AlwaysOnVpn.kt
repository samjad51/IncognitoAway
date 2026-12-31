package com.smajenterprise.incognitoaway.feature.webfilter.domain

/** Whether this app is set as Android's Always-on VPN. Android only says while the filter's VPN is connected. */
enum class AlwaysOnVpn {
    ON,
    OFF,
    /** Android isn't saying, and never has: it's older than 10, or the filter hasn't connected yet. */
    UNKNOWN;

    companion object {
        /** [live] is Android's answer right now, or null when it can't be asked. Falls back to its last answer. */
        fun of(live: Boolean?, lastKnown: Boolean?): AlwaysOnVpn = when (live ?: lastKnown) {
            true -> ON
            false -> OFF
            null -> UNKNOWN
        }
    }
}
