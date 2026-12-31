package com.smajenterprise.incognitoaway.feature.activitylog.domain

import android.util.Log

/**
 * Created by samja on 20-Aug-17.
 */
object LogFactory {
    fun createLog(
        title: String?,
        body: String?,
        extras: String?,
        type: String,
        timestamp: String?
    ): EventLog? {
        var log: EventLog? = null
        try {
            when (type) {
                EventLog.Companion.DOWNLOAD_LOG_TYPE -> log =
                    DownloadLog(title, body, extras, timestamp)

                EventLog.Companion.MULTIMEDIA_LOG_TYPE -> log =
                    MultiMediaLog(title, body, extras, timestamp)

                EventLog.Companion.INCOGNITO_LOG_TYPE -> log =
                    IncognitoTabLog(title, body, extras, timestamp)

                // Logs from the removed Uninstall Guard feature are no longer shown
                EventLog.Companion.LEGACY_UNINSTALL_GUARD_LOG_TYPE -> log = null

                else -> Log.d("APP_LOG", "Serious Error: Log to be created type was not known!")
            }
        } catch (e: Exception) {
            Log.d("APP_LOG", "Serious Error: Exception thrown on LogFactory. E: " + e.message)
        }


        return log
    }
}
