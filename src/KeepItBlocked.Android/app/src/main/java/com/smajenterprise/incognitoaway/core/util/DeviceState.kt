package com.smajenterprise.incognitoaway.core.util

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/** What Android says about this phone and the access it has given the app. */
object DeviceState {
    val isSamsung: Boolean get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

    fun hasNotificationAccess(context: Context): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

    /** Android may stop this app in the background to save battery. */
    fun isBatteryOptimised(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == false

    /** Whether the phone sets both its time and its time zone itself. Otherwise either could be changed to get around blocking hours. */
    fun isClockAutomatic(context: Context): Boolean =
        listOf(Settings.Global.AUTO_TIME, Settings.Global.AUTO_TIME_ZONE)
            .all { Settings.Global.getInt(context.contentResolver, it, 0) == 1 }
}
