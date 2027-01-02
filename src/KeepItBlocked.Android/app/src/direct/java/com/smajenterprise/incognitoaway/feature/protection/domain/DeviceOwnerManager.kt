package com.smajenterprise.incognitoaway.feature.protection.domain

import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.UserManager
import androidx.annotation.WorkerThread
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.model.Browsers
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.blocklist.domain.BlockHours
import com.smajenterprise.incognitoaway.feature.protection.receiver.AdminReceiver
import com.smajenterprise.incognitoaway.feature.protection.receiver.BlockHoursReceiver
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.BrowserChecks
import com.smajenterprise.incognitoaway.feature.webfilter.service.ContentFilterVpnService

/**
 * Applies, reports on and removes the Strict (Device Owner) protection policies.
 */
class DeviceOwnerManager(context: Context) : ProtectionPolicies(context) {
    private val dpm = this.context.getSystemService(DevicePolicyManager::class.java)
    private val admin = ComponentName(this.context, AdminReceiver::class.java)

    override fun isDeviceOwner(): Boolean = dpm?.isDeviceOwnerApp(context.packageName) == true

    /**
     * Applies all Strict policies. Safe to call repeatedly. Must not run on the main thread,
     * because setting Private DNS checks the hostname over the network.
     */
    @SuppressLint("NewApi")
    @WorkerThread
    override fun applyStrictPolicies(): StrictResult {
        if (!isStrictSupported()) return StrictResult(false, listOf("Strict protection needs Android 10 or later."))
        if (!isDeviceOwner()) return StrictResult(false, listOf("The computer setup isn't finished yet."))

        val problems = mutableSetOf<String>() // several details can be the same problem to the user
        val details = mutableListOf<String>()
        fun failed(problem: String, detail: String) { problems += problem; details += detail }

        // The VPN filter is replaced by Private DNS at this level.
        val prefs = AppPreferences(context)
        if (prefs.contentFilterEnabled) {
            prefs.contentFilterEnabled = false
            ContentFilterVpnService.stop(context)
        }

        setPrivateDns(prefs.dnsFilterHost)?.let { failed("Adult sites aren't blocked. ${it.message}", it.detail) }

        for ((restriction, problem) in STRICT_RESTRICTIONS) {
            runCatching { dpm.addUserRestriction(admin, restriction) }
                .onFailure { failed(problem, "$restriction: ${it.message}") }
        }

        for (pkg in Browsers.CHROME) {
            runCatching { dpm.setApplicationRestrictions(admin, pkg, chromePolicyBundle()) }
                .onFailure { failed("Chrome's incognito and SafeSearch settings weren't changed.", "Chrome policy for $pkg: ${it.message}") }
        }

        runCatching { dpm.setUninstallBlocked(admin, context.packageName, true) }
            .onFailure { failed("This app can still be uninstalled.", "Uninstall block: ${it.message}") }

        enforceBlockList()

        details.forEach { AppLog.w(TAG, it) }
        return StrictResult(problems.isEmpty(), problems.toList(), details)
    }

    @SuppressLint("NewApi")
    override fun getStrictStatus(): StrictStatus {
        if (!isDeviceOwner() || !isStrictSupported()) {
            return StrictStatus(isDeviceOwner(), false, false, false, false, false, false)
        }
        val restrictions = runCatching { dpm.getUserRestrictions(admin) }.getOrDefault(Bundle())
        val activeHost = runCatching {
            if (dpm.getGlobalPrivateDnsMode(admin) == DevicePolicyManager.PRIVATE_DNS_MODE_PROVIDER_HOSTNAME)
                dpm.getGlobalPrivateDnsHost(admin) else null
        }.getOrNull()
        val chrome = runCatching {
            dpm.getApplicationRestrictions(admin, Browsers.CHROME.first())
        }.getOrDefault(Bundle())
        return StrictStatus(
            isDeviceOwner = true,
            privateDnsSet = activeHost != null && activeHost == AppPreferences(context).dnsFilterHost,
            dnsSettingsLocked = restrictions.getBoolean(UserManager.DISALLOW_CONFIG_PRIVATE_DNS),
            vpnSettingsLocked = restrictions.getBoolean(UserManager.DISALLOW_CONFIG_VPN),
            chromeIncognitoDisabled = chrome.getInt(CHROME_INCOGNITO_KEY, 0) == 1,
            chromeSafeSearchForced = chrome.getBoolean(CHROME_SAFESEARCH_KEY, false),
            uninstallBlocked = runCatching { dpm.isUninstallBlocked(admin, context.packageName) }.getOrDefault(false),
            dnsHost = activeHost,
            chromeIncognitoAllowed = AppPreferences(context).allowChromeIncognito
        )
    }

    /** True when Strict is active and the parent has allowed incognito in Chrome. Tab blocking then skips Chrome. */
    override fun isChromeIncognitoAllowed(): Boolean = AppPreferences(context).allowChromeIncognito && isDeviceOwner()

    /**
     * Allows or turns off incognito in Chrome while keeping every other Chrome policy.
     * Chrome may need restarting before its menu changes. Returns false if the policy couldn't be applied.
     */
    override fun setChromeIncognitoAllowed(allowed: Boolean): Boolean {
        if (!isDeviceOwner()) return false
        AppPreferences(context).allowChromeIncognito = allowed
        return Browsers.CHROME.all { pkg ->
            runCatching { dpm.setApplicationRestrictions(admin, pkg, chromePolicyBundle()) }.isSuccess
        }
    }

    // ---- Block list ----

    @SuppressLint("NewApi")
    fun isSuspended(pkg: String): Boolean =
        isDeviceOwner() && runCatching { dpm.isPackageSuspended(admin, pkg) }.getOrDefault(false)

    override fun applyAppBlocking(packages: Collection<String>, blocked: Boolean): List<String> =
        if (isDeviceOwner()) setSuspended(packages, blocked) else super.applyAppBlocking(packages, blocked)

    /** Also sets an alarm for when it next needs to run. Only changes what's out of date, so it can be called often. */
    override fun enforceBlockList() {
        if (!isDeviceOwner()) return
        val prefs = AppPreferences(context)
        val blockedNow = BlockHours.appsNow(prefs) + AppBlocking.blockedBrowsers(context, prefs)
        val (toSuspend, toRestore) = (prefs.blockedApps + unsupportedBrowsers())
            .filter { isInstalled(it) && isSuspended(it) != (it in blockedNow) }
            .partition { it in blockedNow }
        setSuspended(toSuspend, true)
        setSuspended(toRestore, false)
        if (toSuspend.isNotEmpty() || toRestore.isNotEmpty()) AppLog.i(TAG, "Suspended $toSuspend, restored $toRestore")

        val sites = blockedSitesNow()
        for (pkg in Browsers.CHROME) {
            runCatching {
                if (!dpm.getApplicationRestrictions(admin, pkg).getStringArray(CHROME_BLOCKLIST_KEY).contentEquals(sites)) {
                    dpm.setApplicationRestrictions(admin, pkg, chromePolicyBundle())
                }
            }.onFailure { AppLog.w(TAG, "Chrome blocked sites for $pkg: ${it.message}") }
        }
        BlockHoursReceiver.scheduleNext(context, prefs)
    }

    /** Called when a package is installed or updated. */
    override fun onPackageInstalled(pkg: String) {
        if (!isDeviceOwner()) return
        val prefs = AppPreferences(context)
        if (pkg in BlockHours.appsNow(prefs) || AppBlocking.isBlockedBrowser(context, prefs, pkg)) {
            setSuspended(listOf(pkg), true)
            AppLog.i(TAG, "Suspended newly installed blocked app $pkg")
        }
    }

    private fun unsupportedBrowsers(): List<String> = BrowserChecks.unsupported(context).map { it.packageName }

    @SuppressLint("NewApi")
    private fun setSuspended(packages: Collection<String>, suspended: Boolean): List<String> {
        val installed = packages.filter { isInstalled(it) && it != context.packageName }
        if (installed.isEmpty()) return emptyList()
        return runCatching { dpm.setPackagesSuspended(admin, installed.toTypedArray(), suspended).toList() }
            .getOrElse { installed }
    }

    /**
     * Switches the Strict DNS filter. Android checks the server answers DNS-over-TLS before
     * accepting it; if it doesn't, the previous filter stays in place and nothing is saved.
     * Below Strict the choice is used by the web filter (VPN); a custom server is checked first.
     * Returns null on success, otherwise a message for the user.
     */
    @SuppressLint("NewApi")
    @WorkerThread
    override fun changeDnsHost(host: String): String? {
        if (!isDeviceOwner() || !isStrictSupported()) return super.changeDnsHost(host)
        val prefs = AppPreferences(context)
        val error = setPrivateDns(host)
        if (error != null) {
            setPrivateDns(prefs.dnsFilterHost) // keep the device filtered
            AppLog.w(TAG, error.detail)
            return error.message
        }
        prefs.dnsFilterHost = host
        AppLog.i(TAG, "Strict DNS changed to $host")
        return null
    }

    /** [message] is for the user, [detail] for logs and support emails. */
    private class DnsError(val message: String, val detail: String)

    /** Returns null on success. */
    @SuppressLint("NewApi")
    @WorkerThread
    private fun setPrivateDns(host: String): DnsError? = try {
        when (val result = dpm.setGlobalPrivateDnsModeSpecifiedHost(admin, host)) {
            DevicePolicyManager.PRIVATE_DNS_SET_NO_ERROR -> null
            DevicePolicyManager.PRIVATE_DNS_SET_ERROR_HOST_NOT_SERVING ->
                DnsError("We couldn't connect to $host. Check the address and your internet connection.", "Private DNS: $host isn't serving")
            else -> DnsError("The filter couldn't be turned on. Please try again.", "Private DNS: error $result")
        }
    } catch (e: Exception) {
        DnsError("The filter couldn't be turned on. Please try again.", "Private DNS: ${e.message}")
    }

    /**
     * Reverses every Strict policy, then gives up Device Owner. After this the app is a normal app.
     */
    @SuppressLint("NewApi")
    @WorkerThread
    fun releaseDevice(): Boolean {
        if (!isDeviceOwner()) return true
        AppPreferences(context).allowChromeIncognito = false
        // Un-suspend blocked apps before giving up the ability to do so. The list is kept for next time.
        setSuspended(AppPreferences(context).blockedApps + unsupportedBrowsers(), false)
        runCatching { dpm.setUninstallBlocked(admin, context.packageName, false) }
        for (pkg in Browsers.CHROME) {
            runCatching { dpm.setApplicationRestrictions(admin, pkg, Bundle()) }
        }
        for (restriction in STRICT_RESTRICTIONS.keys) {
            runCatching { dpm.clearUserRestriction(admin, restriction) }
        }
        if (isStrictSupported()) {
            runCatching {
                dpm.setGlobalPrivateDnsModeOpportunistic(admin)
            }
        }
        return try {
            @Suppress("DEPRECATION")
            dpm.clearDeviceOwnerApp(context.packageName)
            AppLog.i(TAG, "Device Owner released")
            true
        } catch (e: Exception) {
            AppLog.e(TAG, "Could not release Device Owner: ${e.message}")
            false
        }
    }

    private fun chromePolicyBundle() = Bundle().apply {
        // 0 = available, 1 = disabled
        putInt(CHROME_INCOGNITO_KEY, if (AppPreferences(context).allowChromeIncognito) 0 else 1)
        putString("DnsOverHttpsMode", "off") // stop Chrome bypassing Private DNS with its own DoH
        putBoolean(CHROME_SAFESEARCH_KEY, true)
        putInt("ForceYouTubeRestrict", 1) // 1 = moderate restricted mode
        // "reddit.com" blocks the site and all its subdomains, in normal and incognito tabs.
        putStringArray(CHROME_BLOCKLIST_KEY, blockedSitesNow())
    }

    private fun blockedSitesNow(): Array<String> = BlockHours.sitesNow(AppPreferences(context)).sorted().toTypedArray()

    companion object {
        private const val TAG = "DeviceOwnerManager"
        private const val CHROME_INCOGNITO_KEY = "IncognitoModeAvailability"
        private const val CHROME_SAFESEARCH_KEY = "ForceGoogleSafeSearch"
        private const val CHROME_BLOCKLIST_KEY = "URLBlocklist"

        /** What Android is told to lock, and what to tell the user if that fails. */
        private val STRICT_RESTRICTIONS = mapOf(
            UserManager.DISALLOW_CONFIG_PRIVATE_DNS to "The filter can still be changed in Android's settings.",
            UserManager.DISALLOW_CONFIG_VPN to "Other VPNs can still be set up."
        )

        fun isStrictSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    }
}
