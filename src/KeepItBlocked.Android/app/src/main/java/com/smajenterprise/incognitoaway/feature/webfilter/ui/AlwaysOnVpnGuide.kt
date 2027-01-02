package com.smajenterprise.incognitoaway.feature.webfilter.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.GuideStep
import com.smajenterprise.incognitoaway.core.ui.components.showSettingsHint
import com.smajenterprise.incognitoaway.core.util.DeviceState

/** Opens Android's VPN settings, where Always-on VPN is switched on. [hint] says what to do there. */
fun openVpnSettings(activity: Activity, hint: String? = "Tap ⚙ by ${AppConstants.APP_NAME}, then turn on Always-on VPN") {
    try {
        activity.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
    } catch (e: ActivityNotFoundException) {
        activity.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    }
    hint?.let { showSettingsHint(activity, it) }
}

/**
 * Step-by-step guide to making the web filter Android's Always-on VPN, so it starts after a restart
 * and comes back if it stops. Android doesn't let apps switch this on themselves.
 */
@Composable
fun AlwaysOnVpnSheet(onOpenSettings: () -> Unit, onDismiss: () -> Unit) {
    AppSheet("Keep the filter on after a restart", "Open VPN settings", onOpenSettings, onDismiss, dismissLabel = "Not now") {
        Text(
            "With this setting on, Android restarts the web filter for you.",
            style = MaterialTheme.typography.bodyMedium
        )
        GuideStep(1, "Tap Open VPN settings below.")
        GuideStep(2, "Tap the settings icon (⚙) next to ${AppConstants.APP_NAME}.")
        GuideStep(3, "Turn on Always-on VPN.")
        GuideStep(4, "Leave Block connections without VPN off. Turning it on would stop your internet working.")
        GuideStep(5, "Come back to this app.")
        if (DeviceState.isSamsung) {
            Text(
                "On Samsung phones, VPN settings are under Settings › Connections › More connection settings › VPN.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
