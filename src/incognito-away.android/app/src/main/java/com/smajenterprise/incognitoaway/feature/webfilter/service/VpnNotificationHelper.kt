package com.smajenterprise.incognitoaway.feature.webfilter.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.app.LauncherActivity
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences

object VpnNotificationHelper {

    private const val CHANNEL_ID = "content_filter_vpn"
    private const val CHANNEL_NAME = "Web filter"
    const val NOTIFICATION_ID = 1001

    const val DEFAULT_MESSAGE = "Web filter is on"

    /** False if notifications are off in Android's settings, for the whole app or just this one. */
    fun canBeShown(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val channel = context.getSystemService(NotificationManager::class.java).getNotificationChannel(CHANNEL_ID)
        return channel?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun createNotification(context: Context): Notification {
        createNotificationChannel(context)

        // Goes through the lock screen, so the notification can't be used to get past the app password.
        val openIntent = Intent(context, LauncherActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pendingIntent = PendingIntent.getActivity(
            context, 2, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // No Stop button: it would let anyone holding the phone turn the filter off without the app password.
        val message = AppPreferences(context).webFilterMessage
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .apply {
                if (message.isBlank()) {
                    setContentTitle(DEFAULT_MESSAGE)
//                    setContentText("Tap to open ${AppConstants.APP_NAME}")
                } else {
                    setContentText(message)
                    setStyle(NotificationCompat.BigTextStyle().bigText(message)) // long messages can be expanded
                }
            }
            .setSmallIcon(R.drawable.ic_notification_shield)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows while the web filter is on"
                setShowBadge(false)
            }
            val notificationManager = context.getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
}
