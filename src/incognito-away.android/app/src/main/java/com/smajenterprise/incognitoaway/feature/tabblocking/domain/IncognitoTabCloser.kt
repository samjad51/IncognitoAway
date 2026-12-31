package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import android.util.Log

/**
 * Created by samja on 14-May-17.
 */
class IncognitoTabCloser {
    /**
     * Checks whether the notification is a Chrome incognito one
     * If so, it will invoke the notification, else do nothing
     *
     * @param notification
     * @return
     */
    fun validateNotification(notification: NotificationHolder): Boolean {
        if (notification.isIncognitoOpenNotification) {
            notification.invokeContentIntent()
            Log.d(
                "APP_LOG",
                "Notification was validated as Incognito Tab Open. Action taken to close it."
            )

            return true
        }

        Log.d(
            "APP_LOG",
            "Notification was validated and was NOT a Chrome Incognito. Nothing was invoked."
        )

        return false
    }
}
