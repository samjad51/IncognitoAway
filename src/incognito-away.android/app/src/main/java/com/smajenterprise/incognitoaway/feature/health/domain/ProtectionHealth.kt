package com.smajenterprise.incognitoaway.feature.health.domain

import android.content.Context
import com.smajenterprise.incognitoaway.core.model.ProtectionLevel
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlockingStatus
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoCoverage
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
    enum class Kind { NOTIFICATION_ACCESS, BROWSER_SILENCED, WEB_FILTER_STOPPED, APP_BLOCKING_STOPPED, STRICT_INCOMPLETE }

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
                    val reason = if (filter == WebFilterStatus.TURNED_OFF_OUTSIDE) "Its VPN was turned off outside this app, or another VPN replaced it."
                    else "Its VPN isn't running. This can happen after a restart or if the app was stopped." +
                            if (ContentFilterVpnService.alwaysOn(prefs) == AlwaysOnVpn.ON) "" else " Always-on VPN helps prevent this."
                    val strictHint = if (prefs.protectionLevel == ProtectionLevel.BASIC && DeviceOwnerManager.isStrictSupported())
                        " Strict locks web filtering on, so it can't be switched off like this." else ""
                    add(ProtectionProblem(ProtectionProblem.Kind.WEB_FILTER_STOPPED, "Web filter has stopped", reason + strictHint, Tone.CRITICAL))
                }
                if (AppBlocking.status(context, prefs) == AppBlockingStatus.STOPPED) {
                    add(ProtectionProblem(
                        ProtectionProblem.Kind.APP_BLOCKING_STOPPED, "App blocking has stopped",
                        "Accessibility access was turned off, so your blocked apps can be opened.", Tone.CRITICAL
                    ))
                }
            }
            if (prefs.protectionLevel == ProtectionLevel.STRICT && strictStatus?.allApplied != true) {
                add(ProtectionProblem(
                    ProtectionProblem.Kind.STRICT_INCOMPLETE, "Strict protection needs attention",
                    if (strictStatus == null) "Device Owner setup hasn't been finished." else "Some Strict protections are missing.",
                    Tone.CRITICAL
                ))
            }
        }
    }
}
