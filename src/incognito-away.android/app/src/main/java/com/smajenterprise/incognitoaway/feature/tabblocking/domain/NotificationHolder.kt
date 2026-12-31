package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import android.app.Notification
import android.app.PendingIntent
import android.app.PendingIntent.CanceledException
import android.os.Build
import android.util.Log
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.util.SharedFunctions
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import java.sql.Timestamp
import java.util.Arrays
import java.util.LinkedList
import java.util.Locale

/**
 * Created by samja on 14-May-17.
 */
class NotificationHolder {
    private val notification: Notification
    var packageName: String? = ""
        private set
    private var postTime: Long = 0

    constructor(notification: Notification) {
        this.notification = notification
    }

    constructor(notification: Notification, packageName: String?, postTime: Long) {
        this.notification = notification
        this.packageName = packageName
        this.postTime = postTime
    }

    val title: String?
        get() {
            if (notification.extras != null) {
                val extras = notification.extras
                return extras.getString("android.title")
            }
            return ""
        }

    val text: String
        get() {
            if (notification.extras != null) {
                val extras = notification.extras
                if (extras.getCharSequence("android.text") != null) {
                    return extras.getCharSequence("android.text").toString()
                }
            }
            return ""
        }

    val ticker: String?
        get() {
            if (notification.tickerText != null) {
                return notification.tickerText.toString()
            }

            return null
        }

    private fun invokePendingIntent(pIntent: PendingIntent?): Boolean {
        if (pIntent != null) {
            Log.i("APP_LOG", "Trying to Invoke a Pending Intent: " + pIntent.toString())
            try {
                pIntent.send()
                Log.i("APP_LOG", "PIntent was invoked: " + pIntent.toString())
                return true
            } catch (e: CanceledException) {
                e.printStackTrace()
                Log.i(
                    "APP_LOG",
                    "PendingIntentException - PIntent was tried to be invoked, however was cancelled. E: " + e.message
                )
            }
        } else {
            Log.i("APP_LOG", "PIntent passed to be invoked was null.")
        }


        return false
    }

    /**
     * This is the intent to be invoked to close incognito tabs
     *
     * @return
     */
    fun invokeContentIntent(): Boolean {
        val pIntent = this.notification.contentIntent
        return invokePendingIntent(pIntent)
    }

    fun invokeFullScreenIntent(): Boolean {
        val pIntent = this.notification.fullScreenIntent
        return invokePendingIntent(pIntent)
    }

    fun invokeOnDeleteIntent(): Boolean {
        val pIntent = this.notification.deleteIntent
        return invokePendingIntent(pIntent)
    }

    /**
     * Runs all of the actions for a notification (as if a user had clicked on the notification
     */
    fun invokeNotificationAction() {
        Log.i("APP_LOG", "PIntents: " + this.pendingIntents.toString())

        for (pIntent in this.pendingIntents) {
            invokePendingIntent(pIntent)
        }
    }

    private val pendingIntents: MutableList<PendingIntent?>
        get() {
            val pIntents: MutableList<PendingIntent?> =
                LinkedList<PendingIntent?>()

            for (action in this.actions) {
                val pendingIntent: PendingIntent? = action.actionIntent
                pIntents.add(pendingIntent)
            }
            return pIntents
        }

    private val actions: Array<Notification.Action>
        get() {
            if (this.notification.actions != null) {
                return this.notification.actions
            }

            val emptyArray =
                arrayOf<Notification.Action>()
            return emptyArray
        }

    val isDownloadNotification: Boolean
        /**
         * Checking whether the notification is a Download
         * Notification Groups introduced in API 20. Hence, if device is >= API 20, has a better check ito accuracy
         * If not API 20, as long as its not not incognito, will be classed as download
         * Note: Cannot do check with isMediaPlayback here, as it will lead to infinite loop. See below for more details.
         *
         * @return
         */
        get() {
            if (Build.VERSION.SDK_INT >= 20) {
                val group = this.notification.getGroup()
                if (SharedFunctions.validateNotNullOrEmpty(group)) {
                    if (group.lowercase(Locale.getDefault()).contains("download")) {
                        if (this.text.lowercase(Locale.getDefault())
                                .contains("download") && this.text.lowercase(Locale.getDefault())
                                .contains("complete")
                        ) {
                            return true
                        }
                    }
                }
            } else {
                if (this.text.lowercase(Locale.getDefault())
                        .contains("download") && this.text.lowercase(Locale.getDefault())
                        .contains("complete")
                ) {
                    return true //do not do a check with isMediaPLaybackNotification here!! If you did, there would be an infinite loop, as isMediaPlayback
                    //checks if its a download notification, and then download would check if its a media playback, etc.
                }
            }
            return false
        }

    private val isMediaPlaybackNotification: Boolean
        /**
         * Checking whether the notification is a Media Playback one
         * Notification Groups introduced in API 20. Hence, if device is >= API 20, has a better check ito accuracy
         * If not API 20, as long as its not download notiication, and not incognito, will be classed as media playback
         *
         * @return
         */
        get() {
            if (Build.VERSION.SDK_INT >= 20) {
                val group = this.notification.getGroup()
                if (SharedFunctions.validateNotNullOrEmpty(group)) {
                    if (group.lowercase(Locale.getDefault())
                            .contains("media") && group.lowercase(Locale.getDefault())
                            .contains("playback")
                    ) {
                        return true
                    }
                }
            } else {
                if (!this.isDownloadNotification && !this.isIncognitoOpenNotification) {
                    return true
                }
            }
            return false
        }

    val notificationEventLogType: String?
        /**
         * Returns what type of event that this notification is of is
         *
         * @return
         */
        get() {
            if (this.isSupportedBrowserNotification) {
                if (this.isIncognitoOpenNotification) {
                    return EventLog.Companion.INCOGNITO_LOG_TYPE
                }
                if (this.isDownloadNotification) {
                    return EventLog.Companion.DOWNLOAD_LOG_TYPE
                }
                if (this.isMediaPlaybackNotification) {
                    return EventLog.Companion.MULTIMEDIA_LOG_TYPE
                }
            }

            return null
        }

    val timeStamp: Timestamp
        get() = Timestamp(this.postTime)

    val isNotificationFromChrome: Boolean
        get() = Arrays.asList<String?>(*AppConstants.CHROME_PACKAGE_NAMES)
            .contains(this.packageName) //if the notification's package name is a chrome package

    val isNotificationFromEdge: Boolean
        get() = Arrays.asList<String?>(*AppConstants.EDGE_PACKAGE_NAMES).contains(
            this.packageName
        ) //if the notification's package name is a chrome package

    val isNotificationFromChromium: Boolean
        get() = Arrays.asList<String?>(*AppConstants.CHROMIUM_PACKAGE_NAMES).contains(
            this.packageName
        ) //if the notification's package name is a chrome package

    val isSupportedBrowserNotification: Boolean
        get() = this.isNotificationFromChrome || this.isNotificationFromEdge || this.isNotificationFromChromium

    val isIncognitoOpenNotification: Boolean
        get() = IncognitoTabNotificationValidator(this).isIncognitoTabOpenNotification


    override fun toString(): String {
        return this.ticker + " " + this.title + " " + this.text
    }
}
