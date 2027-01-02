package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences

/** Decides whether incognito tabs should be closed, and activity recorded, right now. */
object MonitoringPolicy {
    fun shouldBlockIncognito(prefs: AppPreferences): Boolean =
        shouldBlock(prefs.tabBlockingEnabled, prefs.scheduleInForce, BlockingSchedule.minuteNow())

    /** Follows the scheduled hours even while the phone's clock is set by hand, so nothing is recorded that wasn't asked for. */
    fun shouldRecordActivity(prefs: AppPreferences): Boolean =
        shouldRecord(prefs.activityLoggingMode, prefs.activeSchedule, BlockingSchedule.minuteNow())

    /** Tab blocking is on, but it's outside the scheduled hours. */
    fun isPausedBySchedule(prefs: AppPreferences): Boolean =
        prefs.tabBlockingEnabled && !shouldBlockIncognito(prefs)

    /** [schedule] is null when blocking all day. */
    fun shouldBlock(enabled: Boolean, schedule: BlockingSchedule?, minuteOfDay: Int): Boolean =
        enabled && schedule?.contains(minuteOfDay) != false

    fun shouldRecord(mode: ActivityLoggingMode, schedule: BlockingSchedule?, minuteOfDay: Int): Boolean = when (mode) {
        ActivityLoggingMode.ALWAYS -> true
        ActivityLoggingMode.SCHEDULED -> schedule?.contains(minuteOfDay) != false
        ActivityLoggingMode.OFF -> false
    }
}
