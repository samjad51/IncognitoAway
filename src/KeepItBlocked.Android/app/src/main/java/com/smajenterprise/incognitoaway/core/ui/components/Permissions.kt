package com.smajenterprise.incognitoaway.core.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Opens the system screen where the user grants notification access. */
fun openNotificationAccessSettings(activity: Activity) {
    activity.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
}

/** Opens the system screen where the user turns on the app blocking accessibility service. */
fun openAccessibilitySettings(activity: Activity) {
    activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
}

/** Opens another app's notification settings, e.g. to turn Chrome's notifications back on. */
fun openAppNotificationSettings(activity: Activity, packageName: String) {
    val notifications = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    runCatching { activity.startActivity(notifications) }.onFailure {
        activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }
}

/** Opens the system screen where the phone's time and time zone are set. */
fun openDateSettings(context: Context) {
    runCatching { context.startActivity(Intent(Settings.ACTION_DATE_SETTINGS)) }
}

/** This app's own page in Android's settings, where "Allow restricted settings" lives. */
fun openAppInfo(activity: Activity) {
    activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null)))
}
