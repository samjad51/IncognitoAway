package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import java.util.Calendar

/** Decides whether incognito tabs should be closed, and activity recorded, right now. */
object MonitoringPolicy {
    fun shouldBlockIncognito(prefs: AppPreferences): Boolean =
        shouldBlock(prefs.monitoringEnabled(), prefs.activeSchedule, minuteOfDay())

    fun shouldActivityLog(prefs: AppPreferences): Boolean =
        shouldLog(prefs.activityLoggingMode, prefs.activeSchedule, minuteOfDay())

    /** Tab blocking is on, but it's outside the scheduled hours. */
    fun isPausedBySchedule(prefs: AppPreferences): Boolean =
        prefs.monitoringEnabled() && !shouldBlockIncognito(prefs)

    /** [schedule] is null when blocking all day. */
    fun shouldBlock(enabled: Boolean, schedule: BlockingSchedule?, minuteOfDay: Int): Boolean =
        enabled && schedule?.contains(minuteOfDay) != false

    fun shouldLog(mode: ActivityLoggingMode, schedule: BlockingSchedule?, minuteOfDay: Int): Boolean = when (mode) {
        ActivityLoggingMode.ALWAYS -> true
        ActivityLoggingMode.SCHEDULED -> schedule?.contains(minuteOfDay) != false
        ActivityLoggingMode.OFF -> false
    }

    private fun minuteOfDay(): Int =
        Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
}
