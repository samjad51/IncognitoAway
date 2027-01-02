package com.smajenterprise.incognitoaway.feature.health.domain

import android.content.Context
import com.smajenterprise.incognitoaway.core.model.ProtectionLevel
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlockingStatus
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoCoverage
import com.smajenterprise.incognitoaway.feature.uninstallprotection.domain.UninstallProtection
import com.smajenterprise.incognitoaway.feature.uninstallprotection.domain.UninstallProtectionStatus
import com.smajenterprise.incognitoaway.feature.webfilter.domain.AlwaysOnVpn
import com.smajenterprise.incognitoaway.feature.webfilter.domain.WebFilterStatus
import com.smajenterprise.incognitoaway.feature.webfilter.service.ContentFilterVpnService

/** Protection the user has turned on that isn't working. */
data class ProtectionProblem(
    val kind: Kind,
    val title: String,
    val message: String,
    val tone: Tone,
    /** The affected browser, for [Kind.BROWSER_SILENCED]. */
    val packageName: String? = null
) {
    enum class Kind { NOTIFICATION_ACCESS, BROWSER_SILENCED, WEB_FILTER_STOPPED, APP_BLOCKING_STOPPED, STRICT_INCOMPLETE, UNINSTALL_PROTECTION_STOPPED }

    /** Identifies the problem between checks, so the same one isn't alerted repeatedly. */
    val key: String get() = listOfNotNull(kind.name, packageName).joinToString(":")
}

/**
 * The one check behind both Home's "Needs attention" list and background alerts, so they always agree.
 * Suggestions, and things the user switched off in the app, don't belong here: Home adds those itself.
 */
object ProtectionHealth {
    fun check(context: Context, coverage: IncognitoCoverage = IncognitoCoverage.from(context)): List<ProtectionProblem> {
        val prefs = AppPreferences(context)
        val dom = DeviceOwnerManager(context)
        val strictStatus = if (dom.isDeviceOwner()) dom.getStrictStatus() else null

        return buildList {
            if (!coverage.hasNotificationAccess && coverage.tabBlockingOn) {
                val (title, message) = coverage.notificationAccessIssue
                add(ProtectionProblem(ProtectionProblem.Kind.NOTIFICATION_ACCESS, title, message, coverage.gapTone))
            }
            coverage.silencedBrowsers.forEach { browser ->
                val (title, message) = coverage.silencedIssue(browser)
                add(ProtectionProblem(ProtectionProblem.Kind.BROWSER_SILENCED, title, message, coverage.gapTone, browser.packageName))
            }
            // Strict replaces the web filter VPN and the app blocking service, so they're only checked without it.
            if (strictStatus == null) {
                val filter = ContentFilterVpnService.status(prefs)
                if (filter.stopped) {
                    val reason = if (filter == WebFilterStatus.TURNED_OFF_OUTSIDE) "It was turned off in Android's settings, or another VPN app took over."
                    else "This can happen after a restart, or if the app was stopped." +
                            if (ContentFilterVpnService.alwaysOn(prefs) == AlwaysOnVpn.ON) "" else " Always-on VPN helps prevent this."
                    val strictHint = if (prefs.protectionLevel == ProtectionLevel.BASIC && DeviceOwnerManager.isStrictSupported())
                        " Strict locks web filtering on, so it can't be switched off like this." else ""
                    add(ProtectionProblem(ProtectionProblem.Kind.WEB_FILTER_STOPPED, "Web filter has stopped", reason + strictHint, Tone.CRITICAL))
                }
                if (AppBlocking.status(context, prefs) == AppBlockingStatus.STOPPED) {
                    add(ProtectionProblem(
                        ProtectionProblem.Kind.APP_BLOCKING_STOPPED, "App blocking has stopped",
                        "Accessibility access was turned off, so blocked apps and browsers can be opened.", Tone.CRITICAL
                    ))
                } else if (prefs.blockBrowserDns && prefs.contentFilterEnabled && prefs.appBlockingWasOn && !AppBlocking.hasAccess(context)) {
                    add(ProtectionProblem(
                        ProtectionProblem.Kind.APP_BLOCKING_STOPPED, "Browser DNS settings aren't blocked",
                        "Accessibility access was turned off, so a browser can be set to skip the web filter.", Tone.CRITICAL
                    ))
                }
            }
            if (UninstallProtection.status(context, prefs) == UninstallProtectionStatus.STOPPED) {
                add(ProtectionProblem(
                    ProtectionProblem.Kind.UNINSTALL_PROTECTION_STOPPED, "Uninstall protection has stopped",
                    if (UninstallProtection.isAdminActive(context)) "Accessibility access was turned off, so the app's access can be removed in Android's settings."
                    else "The app is no longer a device admin, so it can be uninstalled.",
                    Tone.CRITICAL
                ))
            }
            if (prefs.protectionLevel == ProtectionLevel.STRICT && strictStatus?.allApplied != true) {
                add(ProtectionProblem(
                    ProtectionProblem.Kind.STRICT_INCOMPLETE, "Strict protection needs attention",
                    if (strictStatus == null) "The computer setup isn't finished yet." else "Some protections have been turned off.",
                    Tone.CRITICAL
                ))
            }
        }
    }
}
