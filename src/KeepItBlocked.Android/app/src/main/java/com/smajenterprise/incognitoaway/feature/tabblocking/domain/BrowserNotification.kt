package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import android.app.Notification
import android.app.PendingIntent
import android.service.notification.StatusBarNotification
import com.smajenterprise.incognitoaway.core.model.Browsers
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import com.smajenterprise.incognitoaway.feature.tabblocking.data.IncognitoWords
import java.util.Locale

/** A notification from one of the [Browsers.SUPPORTED] browsers. */
data class BrowserNotification(
    val packageName: String,
    val title: String,
    val text: String,
    /** Browsers keep each kind of notification in its own group. */
    val group: String,
    /** Milliseconds since 1970. */
    val postedAt: Long
) {
    /**
     * What the notification is about, or null if it isn't recorded, such as one from a website.
     *
     * @param language the phone's language, as a two-letter code
     */
    fun type(language: String = Locale.getDefault().language): EventLog.Type? = when {
        isIncognitoOpen(language) -> EventLog.Type.INCOGNITO_TAB
        group.has("download") && text.has("download") && text.has("complete") -> EventLog.Type.DOWNLOAD
        group.has("media") && group.has("playback") -> EventLog.Type.MULTIMEDIA
        else -> null
    }

    /** Browsers show a "Close all incognito tabs" notification for as long as one is open. */
    private fun isIncognitoOpen(language: String): Boolean {
        val private = packageName in Browsers.PRIVATE_TABS
        if (language == "en") return text.has("close") && text.has(if (private) "private" else "incognito")
        return (if (private) IncognitoWords.PRIVATE else IncognitoWords.INCOGNITO).any { text.has(it) }
    }

    private fun String.has(word: String) = contains(word, ignoreCase = true)

    companion object {
        /** Null if it isn't from a supported browser. */
        fun from(sbn: StatusBarNotification): BrowserNotification? {
            if (sbn.packageName !in Browsers.SUPPORTED) return null
            val extras = sbn.notification.extras
            return BrowserNotification(
                packageName = sbn.packageName,
                title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
                text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
                group = sbn.notification.group.orEmpty(),
                postedAt = sbn.postTime
            )
        }

        /** Taps the browser's "Close all incognito tabs" notification. Returns false if it couldn't be tapped. */
        fun closeTabs(sbn: StatusBarNotification): Boolean {
            val tap = sbn.notification.contentIntent ?: return false
            return try {
                tap.send()
                true
            } catch (_: PendingIntent.CanceledException) {
                false
            }
        }
    }
}
