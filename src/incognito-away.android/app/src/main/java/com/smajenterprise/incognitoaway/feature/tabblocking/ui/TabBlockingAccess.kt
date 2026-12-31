package com.smajenterprise.incognitoaway.feature.tabblocking.ui

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.openAppNotificationSettings
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.BrowserChecks
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoCoverage

/**
 * Opens the setting that stops incognito tabs being detected in a browser: all its notifications if they're
 * off, otherwise its Incognito category. Only Chrome's category ID is known, so other browsers open their full list.
 */
fun openBrowserNotificationSettings(activity: Activity, packageName: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && packageName in AppConstants.CHROME_PACKAGE_NAMES &&
        BrowserChecks.notificationsAllowed(activity, packageName)
    ) {
        val category = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, "incognito")
        if (runCatching { activity.startActivity(category) }.isSuccess) return
    }
    openAppNotificationSettings(activity, packageName)
}

/** Explains why notification access is needed before sending the user to system settings. */
@Composable
fun NotificationAccessSheet(onContinue: () -> Unit, onDismiss: () -> Unit, coverage: IncognitoCoverage? = null) {
    val why = when {
        coverage?.chromeLocked == true ->
            "Strict protection has already turned off incognito in Chrome. Notification access lets ${AppConstants.APP_NAME} close incognito tabs in ${coverage.tabBlockingScope} too.\n\n"
        coverage?.chromeAllowed == true ->
            "You've allowed incognito in Chrome, so Chrome is left alone. Notification access lets ${AppConstants.APP_NAME} close incognito tabs in ${coverage.tabBlockingScope}.\n\n"
        else ->
            "When an incognito tab opens, the browser shows a notification. ${AppConstants.APP_NAME} uses it to close the tab.\n\n"
    }
    ConfirmSheet(
        title = "Allow notification access",
        message = why +
                "Only browser notifications are checked, and they never leave your phone.\n\n" +
                "On the next screen, find ${AppConstants.APP_NAME}, turn it on, then come back.",
        confirmLabel = "Open settings",
        dismissLabel = "Not now",
        onConfirm = onContinue,
        onDismiss = onDismiss
    )
}
