package com.smajenterprise.incognitoaway.feature.health.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.GuideStep
import com.smajenterprise.incognitoaway.core.ui.components.openAppInfo
import com.smajenterprise.incognitoaway.core.ui.components.showSettingsHint
import com.smajenterprise.incognitoaway.core.util.DeviceState

/** Settings.ACTION_VIEW_ADVANCED_POWER_USAGE_DETAIL, which isn't in the SDK. Opens one app's battery page. */
private const val ACTION_APP_BATTERY_USAGE = "android.settings.VIEW_ADVANCED_POWER_USAGE_DETAIL"

private val hasAppBatteryPage = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Opens this app's battery page, or the list of every app before Android 12. */
fun openBatterySettings(activity: Activity) {
    val intent = if (hasAppBatteryPage) Intent(ACTION_APP_BATTERY_USAGE, Uri.fromParts("package", activity.packageName, null))
    else Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    runCatching { activity.startActivity(intent) }
        .onSuccess {
            showSettingsHint(
                activity,
                if (hasAppBatteryPage) "Tap Allow background usage, then choose Unrestricted"
                else "Choose All apps, tap ${AppConstants.APP_NAME}, then Don't optimise"
            )
        }
        .onFailure { openAppInfo(activity, "Tap Battery, then choose Unrestricted") }
}

/**
 * Step-by-step guide to turning off battery optimisation for this app. Asking for it with Android's own prompt needs a
 * permission that Google Play restricts.
 */
@Composable
fun BatterySheet(onOpenSettings: () -> Unit, onDismiss: () -> Unit) {
    AppSheet("Turn off battery optimisation", "Open battery settings", onOpenSettings, onDismiss, dismissLabel = "Not now") {
        Text(
            "To save battery, Android can stop apps that run in the background. That can stop your protection too. " +
                    "Turning this off for ${AppConstants.APP_NAME} may use a little more battery.",
            style = MaterialTheme.typography.bodyMedium
        )
        GuideStep(1, "Tap Open battery settings below.")
        if (hasAppBatteryPage) {
            GuideStep(2, "If you see Allow background usage, make sure it's on, then tap its name.")
            GuideStep(3, "Choose Unrestricted.")
            GuideStep(4, "Come back to this app.")
        } else {
            GuideStep(2, "Tap Not optimised at the top, and choose All apps.")
            GuideStep(3, "Tap ${AppConstants.APP_NAME} in the list.")
            GuideStep(4, "Choose Don't optimise, then tap Done.")
            GuideStep(5, "Come back to this app.")
        }
        if (DeviceState.isSamsung) {
            Text(
                "On Samsung phones, also check that ${AppConstants.APP_NAME} isn't under Sleeping apps or Deep sleeping apps, in Settings › Battery › Background usage limits.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
