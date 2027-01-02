package com.smajenterprise.incognitoaway.feature.uninstallprotection.domain

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.uninstallprotection.receiver.UninstallProtectionReceiver

enum class UninstallProtectionStatus {
    OFF,
    /** It's on by default, but the user hasn't allowed device admin and accessibility access yet. */
    NEEDS_ACCESS,
    ON,
    /** It was turned on, but device admin or accessibility access has been taken away. */
    STOPPED;

    companion object {
        fun of(enabled: Boolean, declined: Boolean, adminActive: Boolean, accessOn: Boolean): UninstallProtectionStatus = when {
            !enabled -> if (declined) OFF else NEEDS_ACCESS
            adminActive && accessOn -> ON
            else -> STOPPED
        }
    }
}

/**
 * Makes the app hard to uninstall (play flavour only: Strict does this in the direct one). Android won't uninstall, force
 * stop or clear the data of a device admin, and the accessibility service covers the screens where either access can be
 * turned off. Safe mode and a factory reset still get past it.
 */
object UninstallProtection {
    fun isSupported(context: Context): Boolean =
        !BuildConfig.STRICT_MODE && context.packageManager.hasSystemFeature(PackageManager.FEATURE_DEVICE_ADMIN)

    fun status(context: Context, prefs: AppPreferences): UninstallProtectionStatus = UninstallProtectionStatus.of(
        enabled = prefs.uninstallProtectionEnabled,
        declined = prefs.uninstallProtectionDeclined,
        adminActive = isAdminActive(context),
        accessOn = AppBlocking.hasAccess(context)
    )

    /** Accessibility access is on, and uninstall protection too where it's supported. */
    fun isGuarded(context: Context, prefs: AppPreferences): Boolean =
        if (isSupported(context)) status(context, prefs) == UninstallProtectionStatus.ON else AppBlocking.hasAccess(context)

    /** Whether to cover the screens that would undo it. False while it's being set up, which needs the same screens. */
    fun shouldCover(context: Context, prefs: AppPreferences): Boolean =
        prefs.uninstallProtectionEnabled && isAdminActive(context)

    fun isAdminActive(context: Context): Boolean =
        context.getSystemService(DevicePolicyManager::class.java)?.isAdminActive(admin(context)) == true

    /** What to do on the screen that [requestAdminIntent] opens. */
    const val ADMIN_HINT = "Tap Activate, which may be at the bottom"

    /** Opens Android's screen that asks the user to make this app a device admin. */
    fun requestAdminIntent(context: Context): Intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
        .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin(context))
        .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, context.getString(R.string.uninstall_protection_description))

    /** Call this once the user has made the app a device admin. */
    fun turnOn(prefs: AppPreferences) {
        prefs.uninstallProtectionEnabled = true
        prefs.uninstallProtectionDeclined = false
    }

    fun turnOff(context: Context, prefs: AppPreferences) {
        prefs.uninstallProtectionDeclined = true
        prefs.uninstallProtectionEnabled = false // first, so it isn't reported as a problem
        if (isAdminActive(context)) context.getSystemService(DevicePolicyManager::class.java)?.removeActiveAdmin(admin(context))
    }

    fun removalScreens(context: Context): RemovalScreens {
        val settingsPackages = listOf(Settings.ACTION_SETTINGS, Settings.ACTION_ACCESSIBILITY_SETTINGS).mapNotNull {
            context.packageManager.resolveActivity(Intent(it), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        }
        return RemovalScreens(context.getString(R.string.app_name), settingsPackages.toSet() + "com.android.settings")
    }

    private fun admin(context: Context) = ComponentName(context, UninstallProtectionReceiver::class.java)
}
