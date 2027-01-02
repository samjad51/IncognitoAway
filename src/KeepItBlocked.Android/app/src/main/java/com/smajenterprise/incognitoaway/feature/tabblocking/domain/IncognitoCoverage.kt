package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import android.content.Context
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.model.Browsers
import com.smajenterprise.incognitoaway.core.model.ProtectionLevel
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.util.DeviceState
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager

/**
 * One description of how incognito browsing is handled, so the Home, Incognito and
 * Protection level screens all say the same thing.
 *
 * Two mechanisms can be involved:
 *  - Tab blocking (every level): closes incognito tabs using notification access.
 *  - Chrome policy (Strict only): removes incognito from Chrome, unless the parent allows it.
 */
data class IncognitoCoverage(
    val level: ProtectionLevel,
    val isDeviceOwner: Boolean,
    val chromeLocked: Boolean,
    val chromeAllowed: Boolean,
    val hasNotificationAccess: Boolean,
    val tabBlockingOn: Boolean,
    /** The hours tab blocking is limited to now, or null when it runs all day. */
    val schedule: BlockingSchedule? = null,
    /** Tab blocking is on, but it's outside those hours right now. */
    val pausedBySchedule: Boolean = false,
    /** Installed browsers tab blocking is responsible for. Empty while tab blocking isn't working at all. */
    val browsers: List<BrowserCheck> = emptyList()
) {
    val strict: Boolean get() = isDeviceOwner && level == ProtectionLevel.STRICT

    /** Tab blocking is set up and on. It may still be waiting for its scheduled hours: see [pausedBySchedule]. */
    val tabBlockingWorking: Boolean get() = hasNotificationAccess && tabBlockingOn

    /** Browsers whose incognito tabs can't be detected. */
    val silencedBrowsers: List<BrowserCheck> get() = browsers.filter { it.status.notWorking }

    /** e.g. "Chrome and Edge", or null if no browser is silenced. */
    val silencedNames: String? get() = names(silencedBrowsers)

    /** Browsers that look fine but where no incognito tab has been detected yet, or null if there are none. */
    val unconfirmedNames: String? get() = names(browsers.filter { it.status == BrowserCheck.Status.UNCONFIRMED })

    private fun names(browsers: List<BrowserCheck>): String? = browsers.map { it.name }.let { names ->
        when (names.size) {
            0 -> null
            1 -> names.first()
            else -> names.dropLast(1).joinToString(", ") + " and " + names.last()
        }
    }

    /** Issue shown for a browser whose incognito tabs can't be detected. */
    fun silencedIssue(browser: BrowserCheck): Pair<String, String> {
        val strictHint = if (!isDeviceOwner && DeviceOwnerManager.isStrictSupported() && browser.packageName in Browsers.CHROME)
            " Or use Strict protection, which removes incognito mode entirely from Chrome." else ""
        return if (browser.status == BrowserCheck.Status.NOT_DETECTED) {
            "Incognito tabs aren't being closed in ${browser.name}" to
                    "In ${browser.name}'s notification settings, turn on Incognito Notifications. Then test it again on the Incognito tabs screen." + strictHint
        } else {
            "${browser.name}'s notifications are off" to
                    "Turn on ${browser.name}'s notifications so its incognito tabs can be closed." + strictHint
        }
    }

    /** Which browsers tab blocking is responsible for. */
    val tabBlockingScope: String
        get() = when {
            chromeLocked || chromeAllowed -> "Edge, Brave and other browsers"
            else -> "Chrome, Edge, Brave and other browsers"
        }

    /**
     * How serious it is that tab blocking isn't working. When Strict has removed incognito
     * from Chrome, the most-used browser is still covered, so it's a warning rather than critical.
     */
    val gapTone: Tone get() = if (chromeLocked) Tone.WARNING else Tone.CRITICAL

    /** Issue shown when notification access is missing. */
    val notificationAccessIssue: Pair<String, String>
        get() = when {
            chromeLocked -> "Other browsers aren't covered" to
                    "Incognito is off in Chrome. Allow notification access so incognito tabs in $tabBlockingScope are closed too."
            chromeAllowed -> "Other browsers aren't covered" to
                    "You've allowed incognito in Chrome. Allow notification access so incognito tabs in $tabBlockingScope are still closed."
            else -> "Allow notification access" to
                    "Incognito tabs can't be closed until you allow this."
        }

    /** Issue shown when tab blocking is switched off. */
    val tabBlockingOffIssue: Pair<String, String>
        get() = if (chromeLocked) "Tab blocking is off" to "Incognito is still off in Chrome, but other browsers aren't covered."
        else "Tab blocking is off" to "Incognito tabs aren't being closed."

    /** One-line summary of Chrome's state, or null below Strict. */
    val chromeSummary: String?
        get() = when {
            chromeLocked -> "Incognito turned off in Chrome"
            chromeAllowed -> "Incognito allowed in Chrome"
            else -> null
        }

    companion object {
        fun from(context: Context): IncognitoCoverage {
            val prefs = AppPreferences(context)
            val dom = DeviceOwnerManager(context)
            val owner = dom.isDeviceOwner()
            val status = if (owner) dom.getStrictStatus() else null
            val chromeLocked = status?.chromeIncognitoDisabled == true
            val chromeAllowed = owner && prefs.allowChromeIncognito
            val hasAccess = DeviceState.hasNotificationAccess(context)
            val blockingOn = prefs.tabBlockingEnabled
            return IncognitoCoverage(
                level = prefs.protectionLevel,
                isDeviceOwner = owner,
                chromeLocked = chromeLocked,
                chromeAllowed = chromeAllowed,
                hasNotificationAccess = hasAccess,
                tabBlockingOn = blockingOn,
                schedule = prefs.scheduleInForce,
                pausedBySchedule = MonitoringPolicy.isPausedBySchedule(prefs),
                browsers = if (hasAccess && blockingOn) BrowserChecks.all(context, includeChrome = !chromeLocked && !chromeAllowed) else emptyList()
            )
        }
    }
}
