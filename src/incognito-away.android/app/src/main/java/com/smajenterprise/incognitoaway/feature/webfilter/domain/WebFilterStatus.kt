package com.smajenterprise.incognitoaway.feature.webfilter.domain

/** What the Basic web filter is actually doing, as opposed to what the user asked for. */
enum class WebFilterStatus {
    /** Switched off in the app. */
    OFF,
    ON,
    /** Switched on in the app, but the VPN was turned off outside it or replaced by another VPN. */
    TURNED_OFF_OUTSIDE,
    /** Switched on in the app, but the VPN isn't running, e.g. after a restart or force stop. */
    NOT_RUNNING;

    /** The user wants the filter on, but it isn't filtering. */
    val stopped: Boolean get() = this == TURNED_OFF_OUTSIDE || this == NOT_RUNNING

    companion object {
        fun of(wanted: Boolean, vpnRunning: Boolean, turnedOffOutside: Boolean): WebFilterStatus = when {
            !wanted -> OFF
            vpnRunning -> ON
            turnedOffOutside -> TURNED_OFF_OUTSIDE
            else -> NOT_RUNNING
        }
    }
}
