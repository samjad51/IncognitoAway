package com.smajenterprise.incognitoaway.feature.activitylog.domain

/**
 * Created by samja on 19-Aug-17.
 */
class IncognitoTabLog(title: String?, body: String?, extras: String?, timestamp: String?) :
    EventLog() {
    init {
        this.title = title
        this.body = body
        this.extras = extras
        this.timestamp = strToTimeStamp(timestamp)
    }

    fun wasClosed(): Boolean {
        return this.extras == EventLog.Companion.WAS_BLOCKED_EXTRA
    }

    override val type: String get() {
        return EventLog.Companion.INCOGNITO_LOG_TYPE
    }

    override val primaryText: String get() {
        if (wasClosed()) {
            return "Incognito Tab Blocked"
        } else {
            return "Incognito Tab Allowed"
        }
    }

    override val secondaryText: String get() {
        if (wasClosed()) {
            return "Tab was blocked and automatically closed."
        } else {
            return "Tab was not closed - likely due to your Keep It Blocked settings."
        }
    }

    override val shortText: String get() {
        if (wasClosed()) {
            return "ITB"
        } else {
            return "ITA"
        }
    }
}
