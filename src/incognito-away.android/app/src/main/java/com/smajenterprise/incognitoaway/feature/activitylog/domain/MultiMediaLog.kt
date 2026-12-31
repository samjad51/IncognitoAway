package com.smajenterprise.incognitoaway.feature.activitylog.domain

import android.util.Log
import java.util.Locale

/**
 * Created by samja on 19-Aug-17.
 */
class MultiMediaLog(title: String?, body: String?, extras: String?, timestamp: String?) :
    EventLog() {
    init {
        this.title = title
        this.body = body
        this.extras = extras
        this.timestamp = strToTimeStamp(timestamp)
    }

    val uRL: String
        get() = this.body!!

    val multiMediaContentName: String?
        get() = this.title

    override val type: String get() {
        return EventLog.Companion.MULTIMEDIA_LOG_TYPE
    }

    override val primaryText: String get() {
        var url: String = this.uRL
        url = url.replaceFirst("www.".toRegex(), "")
        url = url.replaceFirst("https://".toRegex(), "") //order important
        url = url.replaceFirst("http://".toRegex(), "")

        return url
    }

    override val secondaryText: String? get() {
        return this.title // title will have the video/song name
    }

    override val shortText: String get() {
        var url: String = this.uRL.lowercase(Locale.getDefault())
        if (url.contains("youtube")) {
            return "YT"
        }
        if (url.contains("dailymotion")) {
            return "DM"
        }
        if (url.contains("facebook")) {
            return "FB"
        }
        if (url.contains("twitter")) {
            return "TW"
        }
        if (url.contains("vimeo")) {
            return "VM"
        }

        try {
            url = url.replaceFirst("www.".toRegex(), "")
            url = url.replaceFirst("https://".toRegex(), "") //order important
            url = url.replaceFirst("http://".toRegex(), "")
            val urlComponents = url.split("/".toRegex()).dropLastWhile { it.isEmpty() }
                .toTypedArray() //split the url by the forward slashes

            if (urlComponents[0] != null) {
                val component = urlComponents[0]
                var shortText = component.substring(0, 1) //first letter of component

                val halfWay = component.length / 2
                shortText += component.substring(
                    halfWay,
                    halfWay + 1
                ) //second letter is whatever halfway through the string
                return shortText.uppercase(Locale.getDefault())
            }
        } catch (e: Exception) {
            Log.d("APP_LOG", "Failed to parse short text. E: " + e.message)
        }


        return "NA"
    }
}
