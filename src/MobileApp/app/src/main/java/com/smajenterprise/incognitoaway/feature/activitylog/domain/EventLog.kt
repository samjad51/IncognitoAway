package com.smajenterprise.incognitoaway.feature.activitylog.domain

import java.sql.Timestamp
import java.text.SimpleDateFormat

/**
 * Created by samja on 19-Aug-17.
 */
abstract class EventLog {
    var id: Int = 0
    var title: String? = null
    var body: String? = null
    var extras: String? = null
        set(value) {
            field = if (value == null || value == "") "" else value
        }
    var timestamp: Timestamp? = null

    fun strToTimeStamp(timestampString: String?): Timestamp? {
        return Timestamp.valueOf(timestampString)
    }

    abstract val type: String?

    val timeStamp: Timestamp?
        get() = timestamp

    fun setLogTimestamp(timestamp: Timestamp?) {
        this.timestamp = this.timestamp
    }

    fun formattedTimeStamp(): String {
        val date = SimpleDateFormat("dd MMM yyyy").format(this.timestamp)
        val time = SimpleDateFormat("hh:mm a").format(this.timestamp)

        return date + " at " + time
    }


    abstract val primaryText: String?

    abstract val secondaryText: String?

    abstract val shortText: String?

    val timestampText: String
        get() = formattedTimeStamp()

    companion object {
        const val WAS_ALLOWED_EXTRA: String = "wasAllowed"
        const val WAS_BLOCKED_EXTRA: String = "wasBlocked"

        const val INCOGNITO_LOG_TYPE: String = "IncognitoTab"
        const val LEGACY_UNINSTALL_GUARD_LOG_TYPE: String = "UninstallGuard"
        const val DOWNLOAD_LOG_TYPE: String = "Download"
        const val MULTIMEDIA_LOG_TYPE: String = "MultiMedia"
    }
}
