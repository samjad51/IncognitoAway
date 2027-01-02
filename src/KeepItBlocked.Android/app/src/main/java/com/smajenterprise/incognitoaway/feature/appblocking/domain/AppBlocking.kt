package com.smajenterprise.incognitoaway.feature.appblocking.domain

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.BrowserChecks

/** App blocking at Basic, which uses an accessibility service. Strict suspends apps: see [DeviceOwnerManager]. */
object AppBlocking {
    private val ALWAYS_ALLOWED = setOf(
        "android", "com.android.systemui", "com.android.settings",
        "com.android.phone", "com.android.server.telecom", "com.android.incallui"
    )

    /** Whether the user has turned on our accessibility service in Android's settings. */
    fun hasAccess(context: Context): Boolean {
        val manager = context.getSystemService(AccessibilityManager::class.java) ?: return false
        return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo?.serviceInfo?.packageName == context.packageName }
    }

    /** Whether our service is switched on in Android's settings, even if Android has disconnected it for now. */
    fun isSwitchedOn(context: Context): Boolean =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            .split(':')
            .any { ComponentName.unflattenFromString(it)?.packageName == context.packageName }

    fun status(context: Context, prefs: AppPreferences): AppBlockingStatus = AppBlockingStatus.of(
        accessOn = hasAccess(context),
        wasOn = prefs.appBlockingWasOn,
        hasBlockedApps = prefs.blockedApps.isNotEmpty() || blockedBrowsers(context, prefs).isNotEmpty()
    )

    /** The installed browsers that are blocked because they're unsupported, by package name. */
    fun blockedBrowsers(context: Context, prefs: AppPreferences): Set<String> =
        if (prefs.blockUnsupportedBrowsers) BrowserChecks.unsupported(context).map { it.packageName }.toSet() else emptySet()

    fun isBlockedBrowser(context: Context, prefs: AppPreferences, pkg: String): Boolean =
        prefs.blockUnsupportedBrowsers && BrowserChecks.isUnsupported(context, pkg)

    /** Apps the phone can't be used safely without: home screen, phone, settings, keyboards and this app. */
    fun isEssential(context: Context, pkg: String): Boolean {
        if (pkg == context.packageName || pkg in ALWAYS_ALLOWED) return true
        fun handles(intent: Intent) = runCatching {
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == pkg
        }.getOrDefault(false)
        if (handles(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))) return true
        if (handles(Intent(Settings.ACTION_SETTINGS))) return true
        if (runCatching { context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull() == pkg) return true
        return runCatching {
            context.getSystemService(InputMethodManager::class.java)?.enabledInputMethodList?.any { it.packageName == pkg }
        }.getOrNull() == true
    }
}
