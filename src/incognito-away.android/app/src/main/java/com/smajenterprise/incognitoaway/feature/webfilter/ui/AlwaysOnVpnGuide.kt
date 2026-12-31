package com.smajenterprise.incognitoaway.feature.webfilter.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.Spacing

/** Opens Android's VPN settings, where Always-on VPN is switched on. */
fun openVpnSettings(activity: Activity) {
    try {
        activity.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
    } catch (e: ActivityNotFoundException) {
        activity.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    }
}

/**
 * Step-by-step guide to making the web filter Android's Always-on VPN, so it starts after a restart
 * and comes back if it stops. Android doesn't let apps switch this on themselves.
 */
@Composable
fun AlwaysOnVpnSheet(onOpenSettings: () -> Unit, onDismiss: () -> Unit) {
    val samsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
    AppSheet("Keep the filter on after a restart", "Open VPN settings", onOpenSettings, onDismiss, dismissLabel = "Not now") {
                Text(
                    "Set ${AppConstants.APP_NAME} as your Always-on VPN. Android will then start the web filter " +
                            "when the phone restarts, and bring it back if it stops.",
                    style = MaterialTheme.typography.bodyMedium
                )
                GuideStep(1, "Tap Open VPN settings below.")
                GuideStep(2, "Tap the settings icon (⚙) next to ${AppConstants.APP_NAME}.")
                GuideStep(3, "Turn on Always-on VPN.")
                GuideStep(4, "Leave Block connections without VPN off. Turning it on would stop your internet working.")
                GuideStep(5, "Come back to this app.")
                if (samsung) {
                    Text(
                        "On Samsung phones, VPN settings are under Settings › Connections › More connection settings › VPN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
    }
}

@Composable
private fun GuideStep(number: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
            Text("$number", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
