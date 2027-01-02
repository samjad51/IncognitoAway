package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.icu.text.ListFormatter
import android.net.Uri
import android.os.Build
import com.smajenterprise.incognitoaway.core.model.Browsers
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

/** An installed browser that tab blocking doesn't work in. It can only be blocked as an app. */
data class UnsupportedBrowser(val packageName: String, val name: String)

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
        return Browsers.SUPPORTED
            .filter { includeChrome || it !in Browsers.CHROME }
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

    /** Installed browsers whose private tabs can't be closed, such as Samsung Internet and Firefox. */
    fun unsupported(context: Context): List<UnsupportedBrowser> {
        val pm = context.packageManager
        return pm.queryIntentActivities(anyWebsite(), PackageManager.MATCH_ALL)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName !in Browsers.SUPPORTED && it.packageName != context.packageName }
            .map { UnsupportedBrowser(it.packageName, pm.getApplicationLabel(it).toString()) }
            .sortedBy { it.name.lowercase() }
    }

    /** Why [browsers], the unsupported ones on this phone, are blocked. */
    fun unsupportedSummary(browsers: List<UnsupportedBrowser>): String {
        val names = browsers.map { it.name }
        return when {
            names.isEmpty() -> "Such as Samsung Internet and Firefox, where we can't close incognito tabs. None are on this phone yet."
            names.size > 3 -> "We can't close incognito tabs in ${names.take(2).joinToString()} and ${names.size - 2} others."
            else -> "We can't close incognito tabs in ${ListFormatter.getInstance().format(names)}."
        }
    }

    fun isUnsupported(context: Context, pkg: String): Boolean =
        pkg !in Browsers.SUPPORTED && pkg != context.packageName &&
                context.packageManager.queryIntentActivities(anyWebsite().setPackage(pkg), PackageManager.MATCH_ALL).isNotEmpty()

    /** With no address, only apps that open every website match, not ones that open links to their own site. */
    private fun anyWebsite() = Intent(Intent.ACTION_VIEW, Uri.fromParts("http", "", null)).addCategory(Intent.CATEGORY_BROWSABLE)

    /** Whether the browser may send notifications at all. Can't be read below Android 13, so assumed true there. */
    fun notificationsAllowed(context: Context, pkg: String): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.packageManager.checkPermission(Manifest.permission.POST_NOTIFICATIONS, pkg) == PackageManager.PERMISSION_GRANTED
}
