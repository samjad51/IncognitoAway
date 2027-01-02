package com.smajenterprise.incognitoaway.feature.protection.domain

import android.content.Context
import androidx.annotation.WorkerThread
import com.smajenterprise.incognitoaway.core.model.DnsProvider
import com.smajenterprise.incognitoaway.core.network.UpstreamDns
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking

data class StrictStatus(
    val isDeviceOwner: Boolean,
    val privateDnsSet: Boolean,
    val dnsSettingsLocked: Boolean,
    val vpnSettingsLocked: Boolean,
    /** Chrome's incognito policy is set to "off". */
    val chromeIncognitoDisabled: Boolean,
    val chromeSafeSearchForced: Boolean,
    val uninstallBlocked: Boolean,
    /** The Private DNS host currently in effect, if any. */
    val dnsHost: String? = null,
    /** The parent chose to allow incognito in Chrome. */
    val chromeIncognitoAllowed: Boolean = false
) {
    /** Chrome's incognito policy matches what the parent chose. */
    val chromeIncognitoAsChosen: Boolean
        get() = chromeIncognitoDisabled != chromeIncognitoAllowed

    val allApplied: Boolean
        get() = isDeviceOwner && privateDnsSet && dnsSettingsLocked && vpnSettingsLocked &&
                chromeIncognitoAsChosen && chromeSafeSearchForced && uninstallBlocked
}

/** [problems] are for the user. [details] is the technical side, for a support email. */
data class StrictResult(val success: Boolean, val problems: List<String>, val details: List<String> = emptyList())

/**
 * What the shared code can ask of the protection level, with the behaviour at Basic. Each flavour has its own
 * DeviceOwnerManager: the direct one adds Strict (Device Owner), the play one is just this.
 * Keep device admin APIs out of this file, because it ships on Google Play.
 */
abstract class ProtectionPolicies(context: Context) {
    protected val context: Context = context.applicationContext

    open fun isDeviceOwner(): Boolean = false

    /** Applies all Strict policies. Must not run on the main thread. */
    @WorkerThread
    open fun applyStrictPolicies(): StrictResult = StrictResult(false, listOf("Strict protection isn't available."))

    open fun getStrictStatus(): StrictStatus = StrictStatus(false, false, false, false, false, false, false)

    /** True when Strict is active and the parent has allowed incognito in Chrome. Tab blocking then skips Chrome. */
    open fun isChromeIncognitoAllowed(): Boolean = false

    /** Returns false if the policy couldn't be applied. */
    open fun setChromeIncognitoAllowed(allowed: Boolean): Boolean = false

    fun isInstalled(pkg: String): Boolean =
        runCatching { context.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)

    /**
     * Adds or removes apps from the blocked list. At Strict the installed ones are suspended or restored;
     * at Basic the accessibility service reads the list live.
     * Returns the packages that can't be blocked (e.g. essential system apps).
     */
    fun setAppsBlocked(packages: Collection<String>, blocked: Boolean): List<String> {
        val prefs = AppPreferences(context)
        val failed = applyAppBlocking(packages, blocked)
        val refused = failed.toSet()
        prefs.blockedApps = if (blocked) prefs.blockedApps + (packages - refused) else prefs.blockedApps - packages.toSet()
        return failed
    }

    /** Returns the packages that can't be blocked. */
    protected open fun applyAppBlocking(packages: Collection<String>, blocked: Boolean): List<String> =
        if (blocked) packages.filter { AppBlocking.isEssential(context, it) } else emptyList()

    /**
     * Strict only: makes the suspended apps and Chrome's blocked sites match what the block list blocks right now.
     * Call it after the list or its hours change. Basic checks both as they're needed.
     */
    open fun enforceBlockList() {}

    /** Called when a package is installed or updated. */
    open fun onPackageInstalled(pkg: String) {}

    /**
     * Switches the DNS filter. At Basic it's used by the web filter (VPN). A server with
     * no plain DNS fallback is checked first, because nothing would load if it couldn't be reached.
     * Returns null on success, otherwise a message for the user.
     */
    @WorkerThread
    open fun changeDnsHost(host: String): String? {
        if (DnsProvider.forHost(host).plainAddresses.isEmpty() && !UpstreamDns.test(host)) {
            return "We couldn't connect to $host. Check the address and your internet connection."
        }
        AppPreferences(context).dnsFilterHost = host
        return null
    }
}
