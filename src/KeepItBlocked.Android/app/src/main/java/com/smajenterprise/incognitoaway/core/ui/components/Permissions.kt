package com.smajenterprise.incognitoaway.core.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.util.DeviceState

/**
 * Says what to do on the Android screen that was just opened. A toast stays visible over it, unlike a snackbar.
 * Keep [hint] short: Android cuts toasts off after two lines, or about 60 characters.
 */
fun showSettingsHint(context: Context, hint: String) {
    Toast.makeText(context.applicationContext, hint, Toast.LENGTH_LONG).show()
}

/** Opens the system screen where the user grants notification access. */
fun openNotificationAccessSettings(activity: Activity) {
    activity.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    showSettingsHint(activity, "Turn on ${AppConstants.APP_NAME}, then come back")
}

/** Opens the system screen where the user turns on the app blocking accessibility service. */
fun openAccessibilitySettings(activity: Activity) {
    activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    showSettingsHint(
        activity,
        if (DeviceState.isSamsung) "Tap Installed apps, then ${AppConstants.APP_NAME}, and turn it on"
        else "Tap ${AppConstants.APP_NAME}, then turn it on"
    )
}

/** Opens an app's notification settings, e.g. to turn Chrome's notifications back on. */
fun openAppNotificationSettings(activity: Activity, packageName: String) {
    val notifications = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    runCatching { activity.startActivity(notifications) }.onFailure {
        activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }
    showSettingsHint(
        activity,
        if (packageName == activity.packageName) "Turn on notifications, then come back"
        else "Turn on all notifications, including Incognito"
    )
}

/** Opens the system screen where the phone's time and time zone are set. */
fun openDateSettings(context: Context) {
    runCatching { context.startActivity(Intent(Settings.ACTION_DATE_SETTINGS)) }
        .onSuccess { showSettingsHint(context, "Turn on automatic time and automatic time zone") }
}

/** This app's own page in Android's settings, where "Allow restricted settings" lives. */
fun openAppInfo(activity: Activity, hint: String = "Tap ⋮ at the top, then Allow restricted settings") {
    activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null)))
    showSettingsHint(activity, hint)
}
