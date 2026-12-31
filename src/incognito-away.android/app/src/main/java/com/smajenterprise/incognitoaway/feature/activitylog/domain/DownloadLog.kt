package com.smajenterprise.incognitoaway.feature.activitylog.domain

/**
 * Created by samja on 19-Aug-17.
 */
class DownloadLog(title: String?, body: String?, extras: String?, timestamp: String?) :
    EventLog() {
    init {
        this.title = title
        this.body = body
        this.extras = extras
        this.timestamp = strToTimeStamp(timestamp)
    }

    override val type: String get() {
        return EventLog.Companion.DOWNLOAD_LOG_TYPE
    }

    override val primaryText: String get() {
        return "File Download"
    }

    override val secondaryText: String? get() {
        return this.title // the title contains the filename downloaded
    }

    override val shortText: String get() {
        return "DL"
    }
}
