package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences

/** Whether incognito tabs can be detected in one installed browser. */
data class BrowserCheck(
    val packageName: String,
    val name: String,
    val status: Status,
    /** When an incognito tab was last detected in it, or 0. */
    val lastDetectedAt: Long
) {
    enum class Status {
        /** All of the browser's notifications are off. */
        NOTIFICATIONS_OFF,
        /** The user tested it and the tab stayed open. Its Incognito notification category is probably off. */
        NOT_DETECTED,
        /** Nothing looks wrong, but no incognito tab has been detected yet. */
        UNCONFIRMED,
        CONFIRMED;

        val notWorking: Boolean get() = this == NOTIFICATIONS_OFF || this == NOT_DETECTED
    }

    companion object {
        fun statusOf(notificationsAllowed: Boolean, testFailed: Boolean, lastDetectedAt: Long): Status = when {
            !notificationsAllowed -> Status.NOTIFICATIONS_OFF
            testFailed -> Status.NOT_DETECTED
            lastDetectedAt > 0 -> Status.CONFIRMED
            else -> Status.UNCONFIRMED
        }
    }
}

/**
 * Tab blocking relies on the browser's incognito notification. Android only lets companion-device apps read
 * another app's notification categories, so whether the Incognito category is on can't be checked. Instead we
 * rely on evidence: having detected an incognito tab, or the user's test failing.
 */
object BrowserChecks {
    /** Installed browsers that tab blocking supports. */
    fun all(context: Context, includeChrome: Boolean): List<BrowserCheck> {
        val pm = context.packageManager
        val prefs = AppPreferences(context)
        val failed = prefs.failedIncognitoTests
        val chrome = if (includeChrome) AppConstants.CHROME_PACKAGE_NAMES.toList() else emptyList()
        return (chrome + AppConstants.EDGE_PACKAGE_NAMES + AppConstants.CHROMIUM_PACKAGE_NAMES)
            .filterNotNull()
            .mapNotNull { pkg ->
                val app = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()?.takeIf { it.enabled } ?: return@mapNotNull null
                val detectedAt = prefs.incognitoDetectedAt(pkg)
                BrowserCheck(
                    pkg, pm.getApplicationLabel(app).toString(),
                    BrowserCheck.statusOf(notificationsAllowed(context, pkg), pkg in failed, detectedAt),
                    detectedAt
                )
            }
    }

    /** Whether the browser may send notifications at all. Can't be read below Android 13, so assumed true there. */
    fun notificationsAllowed(context: Context, pkg: String): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.packageManager.checkPermission(Manifest.permission.POST_NOTIFICATIONS, pkg) == PackageManager.PERMISSION_GRANTED
}
