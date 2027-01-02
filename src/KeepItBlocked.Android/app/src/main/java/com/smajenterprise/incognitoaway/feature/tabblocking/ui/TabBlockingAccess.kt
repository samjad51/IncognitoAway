package com.smajenterprise.incognitoaway.feature.tabblocking.ui

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.Browsers
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.openAppNotificationSettings
import com.smajenterprise.incognitoaway.core.ui.components.openNotificationAccessSettings
import com.smajenterprise.incognitoaway.core.ui.components.showSettingsHint
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.BrowserCheck
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.BrowserChecks
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoCoverage

/**
 * Opens the setting that stops incognito tabs being detected in a browser: all its notifications if they're
 * off, otherwise its Incognito category. Only Chrome's category ID is known, so other browsers open their full list.
 */
fun openBrowserNotificationSettings(activity: Activity, packageName: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && packageName in Browsers.CHROME &&
        BrowserChecks.notificationsAllowed(activity, packageName)
    ) {
        val category = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, "incognito")
        if (runCatching { activity.startActivity(category) }.isSuccess) {
            return showSettingsHint(activity, "Turn on Incognito notifications, then come back")
        }
    }
    openAppNotificationSettings(activity, packageName)
}

/** Opens [browser] so the user can open an incognito tab, to check that it gets closed. */
fun startIncognitoTest(screen: ScreenActivity, browser: BrowserCheck) {
    val open = screen.packageManager.getLaunchIntentForPackage(browser.packageName)
        ?: return screen.showMessage("Couldn't open ${browser.name}")
    AppPreferences(screen.applicationContext).incognitoTestBrowser = browser.packageName
    screen.startActivity(open)
    // A toast stays visible over the browser, unlike a snackbar.
    Toast.makeText(screen.applicationContext, "Open an incognito tab, then come back to ${AppConstants.APP_NAME}", Toast.LENGTH_LONG).show()
}

/** Explains why notification access is needed, then opens the setting for it. Show [Dialog] in the screen's content. */
class NotificationAccessPrompt(private val activity: Activity) {
    private var visible by mutableStateOf(false)

    fun show() {
        visible = true
    }

    @Composable
    fun Dialog() {
        if (!visible) return
        NotificationAccessSheet(
            coverage = remember { IncognitoCoverage.from(activity.applicationContext) },
            onContinue = { visible = false; openNotificationAccessSettings(activity) },
            onDismiss = { visible = false }
        )
    }
}

@Composable
private fun NotificationAccessSheet(coverage: IncognitoCoverage, onContinue: () -> Unit, onDismiss: () -> Unit) {
    val why = when {
        coverage.chromeLocked ->
            "Strict protection has already turned off incognito in Chrome. Notification access lets ${AppConstants.APP_NAME} close incognito tabs in ${coverage.tabBlockingScope} too.\n\n"
        coverage.chromeAllowed ->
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
