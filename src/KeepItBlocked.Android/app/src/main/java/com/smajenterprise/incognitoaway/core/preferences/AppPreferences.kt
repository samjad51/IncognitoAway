package com.smajenterprise.incognitoaway.core.preferences

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.preference.PreferenceManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.core.model.DnsProvider
import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.core.model.ProtectionLevel
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.model.ThemeMode
import java.util.Locale

/**
 * Created by samja on 21-May-17.
 */
class AppPreferences(private val context: Context) {
    private val preferences: SharedPreferences

    init {
        preferences = PreferenceManager.getDefaultSharedPreferences(context)
    }

    var appPassword: String
        get() = preferences.getString("password", "")!!
        set(password) {
            preferences.edit().putString("password", password).apply()
        }

    fun appPasswordExists(): Boolean {
        return preferences.getString("password", "") != ""
    }

    fun checkAppHasNotificationAccess(context: Context): Boolean {
        val appsWithAccess = NotificationManagerCompat.getEnabledListenerPackages(context)

        for (appPackage in appsWithAccess) {
            if (appPackage.contains(context.getPackageName()))  //if the package name is within the set
            {
                return true
            }
        }

        return false
    }

    fun monitoringEnabled(): Boolean {
        val monitorValue: String = preferences.getString("toggleMonitoring", "-1")!!

        if (monitorValue == "0" || !monitoringValueExists())  //0 means monitoring is enabled. If no monitoring value exists, likely app not run. So default to YES - monitor
        {
            return true
        }

        return false
    }

    fun monitoringValueExists(): Boolean {
        return preferences.getString(
            "toggleMonitoring",
            "-1"
        ) != "-1" //if the monitoring value is not -1,  then it exists
    }

    fun setMonitoringEnabled(`val`: Boolean) {
        var valToSet = "0" //enabled
        if (!`val`) {
            valToSet = "1" //disabled
        }

        preferences.edit().putString("toggleMonitoring", valToSet).apply() //
    }

    // The keys below are the ones older versions used, so settings carry over when the app is updated.

    /** When to record activity. Stored as two flags; "always" wins, and is the default. */
    var activityLoggingMode: ActivityLoggingMode
        get() = when {
            preferences.getString("activityLoggingAlways", "true").toBoolean() -> ActivityLoggingMode.ALWAYS
            preferences.getString("activityLoggingSchedOnly", "false").toBoolean() -> ActivityLoggingMode.SCHEDULED
            else -> ActivityLoggingMode.OFF
        }
        set(value) {
            preferences.edit()
                .putString("activityLoggingAlways", (value == ActivityLoggingMode.ALWAYS).toString())
                .putString("activityLoggingSchedOnly", (value == ActivityLoggingMode.SCHEDULED).toString())
                .apply()
        }

    var scheduleEnabled: Boolean
        get() = preferences.getString("scheduledMonitoring", "false").toBoolean()
        set(value) { preferences.edit().putString("scheduledMonitoring", value.toString()).apply() }

    /** The chosen hours, kept while the schedule is off. Null if none have been saved. */
    var schedule: BlockingSchedule?
        get() = BlockingSchedule.parse(
            preferences.getString("schedMonitoringStart", null),
            preferences.getString("schedMonitoringEnd", null)
        )
        set(value) {
            preferences.edit()
                .putString("schedMonitoringStart", value?.let { BlockingSchedule.formatTime(it.start) })
                .putString("schedMonitoringEnd", value?.let { BlockingSchedule.formatTime(it.end) })
                .apply()
        }

    /** The hours tab blocking is limited to, or null when it runs all day. */
    val activeSchedule: BlockingSchedule? get() = if (scheduleEnabled) schedule else null

    /** When an incognito tab was last detected in a browser, or 0 if never. */
    fun incognitoDetectedAt(pkg: String): Long = preferences.getLong("incognitoDetectedAt:$pkg", 0)

    /** Proof that tab blocking can see incognito tabs in [pkg]: also clears any failed or unfinished test. */
    fun recordIncognitoDetected(pkg: String) {
        preferences.edit().putLong("incognitoDetectedAt:$pkg", System.currentTimeMillis()).apply()
        if (pkg in failedIncognitoTests) failedIncognitoTests = failedIncognitoTests - pkg
        if (incognitoTestBrowser == pkg) incognitoTestBrowser = null
    }

    /** Browsers where the user tested tab blocking and the incognito tab stayed open. */
    var failedIncognitoTests: Set<String>
        get() = preferences.getStringSet("failedIncognitoTests", null)?.toSet() ?: emptySet()
        set(value) { preferences.edit().putStringSet("failedIncognitoTests", value.toSet()).apply() }

    /** The browser being tested, until a tab is detected or the user says what happened. Saved because the user leaves the app to test. */
    var incognitoTestBrowser: String?
        get() = preferences.getString("incognitoTestBrowser", null)
        set(value) { preferences.edit().putString("incognitoTestBrowser", value).apply() }

    /** Notify when protection stops working. */
    var protectionAlertsEnabled: Boolean
        get() = preferences.getString("protectionAlerts", "true").toBoolean()
        set(value) { preferences.edit().putString("protectionAlerts", value.toString()).apply() }

    /** Problems the user already knows about, and when they were last told. */
    var alertedProblems: Set<String>
        get() = preferences.getStringSet("alertedProblems", null)?.toSet() ?: emptySet()
        set(value) { preferences.edit().putStringSet("alertedProblems", value.toSet()).apply() }

    var lastAlertAt: Long
        get() = preferences.getLong("lastAlertAt", 0)
        set(value) { preferences.edit().putLong("lastAlertAt", value).apply() }

    var closedTabMessageEnabled: Boolean
        get() = preferences.getString("incognitoMsgsEnabled", "false").toBoolean()
        set(value) { preferences.edit().putString("incognitoMsgsEnabled", value.toString()).apply() }

    var closedTabVibrate: Boolean
        get() = preferences.getString("vibrateOnIcogMsg", "false").toBoolean()
        set(value) { preferences.edit().putString("vibrateOnIcogMsg", value.toString()).apply() }

    var closedTabMessage: String
        get() = preferences.getString("incognitoMsgText", null)?.takeIf { it.isNotBlank() } ?: DEFAULT_CLOSED_TAB_MESSAGE
        set(value) { preferences.edit().putString("incognitoMsgText", value).apply() }

    val isFirstAppRun: Boolean
        get() = !monitoringValueExists() //if no value, then first time app has been run

    /**
     * Returns if the app icon is actually hidden
     *
     * @return
     */
    fun appIconHidden(): Boolean {
        val p = context.getPackageManager()
        val componentName = ComponentName(context.packageName, LAUNCHER_COMPONENT)
        return p.getComponentEnabledSetting(componentName) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        //return Boolean.parseBoolean(preferences.getString("appIconHidden", "false"));
        //there's no real need to set the value in the db, as what packagemanager is always the source of truth
    }

    /**
     * Sets the app icon hidden in package manager
     *
     * @param val
     * @return
     */
    fun setAppIconHidden(`val`: Boolean): Boolean {
        try {
            val p = context.getPackageManager()
            val componentName = ComponentName(context.packageName, LAUNCHER_COMPONENT)

            if (`val`)  //if want app icon hidden
            {
                p.setComponentEnabledSetting(
                    componentName,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            } else {
                p.setComponentEnabledSetting(
                    componentName,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            return true
        } catch (e: Exception) {
            Log.d("APP_LOG", "Error changing appIconHiddenState to " + `val` + " E: " + e.message)
            return false
        }
    }

    fun displayLoggingContentLimitationsMsg(): Boolean {
        return preferences.getString("loggingContentLimitationsMsg", "true").toBoolean()
    }

    fun setDisplayLoggingContentLimitationsMsg(`val`: Boolean) {
        preferences.edit().putString("loggingContentLimitationsMsg", "" + `val`).apply()
    }

    fun isDevicePowerSavingApp(context: Context): Boolean {
        var retVal = false
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            retVal =
                !pm.isIgnoringBatteryOptimizations(context.getPackageName()) //if power saving if not ignoring
        }

        return retVal
    }

    fun isDeviceVendorEqualTo(search: String?): Boolean {
        if (search != null) {
            val manufacturer = Build.MANUFACTURER
            if (manufacturer != null) {
                if (manufacturer.lowercase(Locale.getDefault()) == search.lowercase(Locale.getDefault())) {
                    return true
                }
            }
        }
        return false
    }


    // Content Filter preferences
    var contentFilterEnabled: Boolean
        get() = preferences.getString("contentFilterEnabled", "false").toBoolean()
        set(value) { preferences.edit().putString("contentFilterEnabled", value.toString()).apply() }

    /** The VPN was last stopped from outside the app: Android's settings or another VPN app. */
    var contentFilterTurnedOffOutside: Boolean
        get() = preferences.getString("contentFilterTurnedOffOutside", "false").toBoolean()
        set(value) { preferences.edit().putString("contentFilterTurnedOffOutside", value.toString()).apply() }

    /** Android's last answer on whether this app is the Always-on VPN. Null if it has never said. */
    var alwaysOnVpnLastKnown: Boolean?
        get() = preferences.getString("alwaysOnVpnLastKnown", null)?.toBoolean()
        set(value) { preferences.edit().putString("alwaysOnVpnLastKnown", value?.toString()).apply() }

    /** Existing users (who already have settings) skip onboarding. */
    var onboardingComplete: Boolean
        get() = preferences.getString("onboardingComplete", null)?.toBoolean() ?: !isFirstAppRun
        set(value) { preferences.edit().putString("onboardingComplete", value.toString()).apply() }

    /** The setup steps on Home have all been done once, or the user chose to do them later. */
    var setupFinished: Boolean
        get() = preferences.getString("setupFinished", "false").toBoolean()
        set(value) { preferences.edit().putString("setupFinished", value.toString()).apply() }

    /** Ask for the app password when the app is opened. Weakening protection asks for it either way. */
    var askPasswordOnOpen: Boolean
        get() = preferences.getBoolean("askPasswordOnOpen", true)
        set(value) { preferences.edit().putBoolean("askPasswordOnOpen", value).apply() }

    val passwordNeededToOpen: Boolean get() = appPasswordExists() && askPasswordOnOpen

    /** What it takes to weaken protection. */
    var changeMethod: ChangeMethod
        get() = ChangeMethod.fromName(preferences.getString("changeMethod", null))
            // Without a partner nobody could ever unlock it, so fall back to codes made in the app.
            .let { if (it == ChangeMethod.PARTNER && accountabilityPartner.isEmpty()) ChangeMethod.DELAY else it }
        set(value) { preferences.edit().putString("changeMethod", value.name).apply() }

    /**
     * Email of the person who's told when protection is weakened if [partnerAlertsEnabled], and who's sent unlock codes unless [changeMethod] is
     * the password. Empty if there isn't one. Change it with PartnerAlerts.setPartner, so the API knows.
     */
    var accountabilityPartner: String
        get() = preferences.getString("accountabilityPartner", null).orEmpty()
        set(value) { preferences.edit().putString("accountabilityPartner", value).apply() }

    /**
     * Whether [accountabilityPartner] is emailed alerts. On for partners who were added before this could be chosen.
     * Change it with PartnerAlerts.turnOnEmailAlerts and turnOffEmailAlerts, so the API knows.
     */
    var partnerAlertsEnabled: Boolean
        get() = preferences.getBoolean("partnerAlertsEnabled", accountabilityPartner.isNotEmpty())
        set(value) { preferences.edit().putBoolean("partnerAlertsEnabled", value).apply() }

    /** Who gets email alerts, or empty if nobody does. The API only knows about this partner. */
    val alertsPartner: String get() = if (partnerAlertsEnabled) accountabilityPartner else ""

    /** The user's name, so the partner knows whose phone an email is about. */
    var partnerUserName: String
        get() = preferences.getString("partnerUserName", null).orEmpty()
        set(value) { preferences.edit().putString("partnerUserName", value).apply() }

    /** Whether the partner accepted alerts: a PartnerStatus name, or empty if the API hasn't answered yet. */
    var partnerStatus: String
        get() = preferences.getString(PARTNER_STATUS, null).orEmpty()
        set(value) { preferences.edit().putString(PARTNER_STATUS, value).apply() }

    /** The API may have a partner for this phone, so it has to be told if they're removed. */
    var partnerOnWebsite: Boolean
        get() = preferences.getBoolean("partnerOnWebsite", false)
        set(value) { preferences.edit().putBoolean("partnerOnWebsite", value).apply() }

    /** The name and email the API last accepted, in the form PartnerAlerts compares. Empty if it has none. */
    var partnerSaved: String
        get() = preferences.getString("partnerSaved", null).orEmpty()
        set(value) { preferences.edit().putString("partnerSaved", value).apply() }

    /** Use PartnerAlerts.deviceToken, which registers the phone to get it. */
    var partnerDeviceToken: String
        get() = preferences.getString("partnerDeviceToken", null).orEmpty()
        set(value) { preferences.edit().putString("partnerDeviceToken", value).apply() }

    /** Events waiting to be sent, as JSON. */
    var partnerEventQueue: String
        get() = preferences.getString("partnerEventQueue", null).orEmpty()
        set(value) { preferences.edit().putString("partnerEventQueue", value).apply() }

    /** Problems the partner has been told about that haven't been fixed since. */
    var partnerOpenProblems: Set<String>
        get() = preferences.getStringSet("partnerOpenProblems", null)?.toSet() ?: emptySet()
        set(value) { preferences.edit().putStringSet("partnerOpenProblems", value.toSet()).apply() }

    /** When the partner was last told about each problem. */
    var partnerProblemTimes: Map<String, Long>
        get() = preferences.getStringSet("partnerProblemTimes", null).orEmpty().mapNotNull { entry ->
            entry.substringAfterLast('=').toLongOrNull()?.let { entry.substringBeforeLast('=') to it }
        }.toMap()
        set(value) { preferences.edit().putStringSet("partnerProblemTimes", value.map { "${it.key}=${it.value}" }.toSet()).apply() }

    /** Someone wants to know when protection stops working: the user, their partner, or both. */
    val healthChecksNeeded: Boolean get() = protectionAlertsEnabled || alertsPartner.isNotEmpty()

    /** Calls [onChange] when [partnerStatus] changes. Keep the result, and pass it to [stopWatching] when done. */
    fun watchPartnerStatus(onChange: () -> Unit): SharedPreferences.OnSharedPreferenceChangeListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == PARTNER_STATUS) onChange() }
            .also(preferences::registerOnSharedPreferenceChangeListener)

    fun stopWatching(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        preferences.unregisterOnSharedPreferenceChangeListener(listener)

    /** New activity is uploaded for the website. Use ActivityWebView to change it. */
    var activityWebOn: Boolean
        get() = preferences.getBoolean("activityWebOn", false)
        set(value) { preferences.edit().putBoolean("activityWebOn", value).apply() }

    /** The device token that the API last saved the web view under. Empty if it has none. */
    var activityWebToken: String
        get() = preferences.getString("activityWebToken", null).orEmpty()
        set(value) { preferences.edit().putString("activityWebToken", value).apply() }

    /** The partner's address that the API last saved. */
    var activityWebSavedPartner: String
        get() = preferences.getString("activityWebSavedPartner", null).orEmpty()
        set(value) { preferences.edit().putString("activityWebSavedPartner", value).apply() }

    /** The API has saved the current partner and emailed them a link to the activity. */
    val activityWebLinkSent: Boolean get() = activityWebToken.isNotEmpty() && activityWebSavedPartner == accountabilityPartner

    /** Web viewing was turned off, and the API hasn't been told yet. */
    var activityWebDeletePending: Boolean
        get() = preferences.getBoolean("activityWebDeletePending", false)
        set(value) { preferences.edit().putBoolean("activityWebDeletePending", value).apply() }

    /** Who the app was set up for. Asked during onboarding, and can be changed in Settings. */
    var setupFor: SetupFor
        get() = SetupFor.fromName(preferences.getString("setupFor", null))
        set(value) { preferences.edit().putString("setupFor", value.name).apply() }

    /** Use [com.smajenterprise.incognitoaway.core.ui.theme.ThemeSetting] to change this, so open screens update. */
    var themeMode: ThemeMode
        get() = preferences.getString("themeMode", null)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM
        set(value) { preferences.edit().putString("themeMode", value.name).apply() }

    var protectionLevel: ProtectionLevel
        get() {
            if (!BuildConfig.STRICT_MODE) return ProtectionLevel.BASIC
            val saved = preferences.getString("protectionLevel", null)
            return saved?.let { runCatching { ProtectionLevel.valueOf(it) }.getOrNull() }
                ?: ProtectionLevel.BASIC // includes the retired "STANDARD" level, which is now Basic + web filter
        }
        set(value) { preferences.edit().putString("protectionLevel", value.name).apply() }

    /**
     * The DNS filter used at both levels: Strict locks Private DNS to it, and the Basic web filter (VPN)
     * forwards allowed lookups to it. Stored under the original "strictDnsHost" key. Only saved once it's been checked.
     */
    var dnsFilterHost: String
        get() = preferences.getString("strictDnsHost", null)?.takeIf { it.isNotBlank() } ?: DnsProvider.DEFAULT.host!!
        set(value) { preferences.edit().putString("strictDnsHost", value).apply() }

    /** The Always-on VPN guide has been shown automatically once (after the web filter was first turned on). */
    var alwaysOnGuideShown: Boolean
        get() = preferences.getString("alwaysOnGuideShown", "false").toBoolean()
        set(value) { preferences.edit().putString("alwaysOnGuideShown", value.toString()).apply() }

    /** Websites the user has chosen to block, as bare domains (e.g. "reddit.com"). Subdomains are blocked too. */
    var customBlockedSites: Set<String>
        get() = preferences.getStringSet("customBlockedSites", null)?.toSet() ?: emptySet()
        set(value) { preferences.edit().putStringSet("customBlockedSites", value.toSet()).apply() }

    /** Sites whose pictures and videos are blocked by the web filter (Basic only). */
    var blockedMedia: Set<MediaBlock>
        get() = preferences.getStringSet("blockedMedia", null).orEmpty()
            .mapNotNull { name -> MediaBlock.entries.firstOrNull { it.name == name } }.toSet()
        set(value) { preferences.edit().putStringSet("blockedMedia", value.map { it.name }.toSet()).apply() }

    /** The web filter forces SafeSearch on search sites (Basic only). Changing this leaves [restrictYouTube] as it was. */
    var forceSafeSearch: Boolean
        get() = preferences.getBoolean("forceSafeSearch", false)
        set(value) { preferences.edit().putBoolean("restrictYouTube", restrictYouTube).putBoolean("forceSafeSearch", value).apply() }

    /** The web filter forces Restricted Mode on YouTube (Basic only). Until it's saved, it matches [forceSafeSearch], which used to control both. */
    var restrictYouTube: Boolean
        get() = preferences.getBoolean("restrictYouTube", forceSafeSearch)
        set(value) { preferences.edit().putBoolean("restrictYouTube", value).apply() }

    /** The DNS settings in browsers are covered with a block screen (Basic only). Needs accessibility access. */
    var blockBrowserDns: Boolean
        get() = preferences.getBoolean("blockBrowserDns", false)
        set(value) { preferences.edit().putBoolean("blockBrowserDns", value).apply() }

    /** Whether the notification shows while the web filter is on. The filter works the same without it. */
    var webFilterNotificationShown: Boolean
        get() = preferences.getBoolean("webFilterNotificationShown", false)
        set(value) { preferences.edit().putBoolean("webFilterNotificationShown", value).apply() }

    /** The user's own text for that notification, or blank for the standard text. */
    var webFilterMessage: String
        get() = preferences.getString("webFilterMessage", null).orEmpty()
        set(value) { preferences.edit().putString("webFilterMessage", value).apply() }

    /** Every domain the web filter blocks on the phone, at any time of day: the user's sites, plus the hosts behind [blockedMedia]. */
    val webFilterBlockedHosts: Set<String>
        get() = customBlockedSites + blockedMedia.flatMap { it.hosts }

    /** Accessibility access has been on at some point, so if it's off now, app blocking has stopped. */
    var appBlockingWasOn: Boolean
        get() = preferences.getString("appBlockingWasOn", "false").toBoolean()
        set(value) { preferences.edit().putString("appBlockingWasOn", value.toString()).apply() }

    /** Play flavour only. Stays on if Android's side of it is taken away, so that can be reported. */
    var uninstallProtectionEnabled: Boolean
        get() = preferences.getString("uninstallProtectionEnabled", "false").toBoolean()
        set(value) { preferences.edit().putString("uninstallProtectionEnabled", value.toString()).apply() }

    /** Package names to block: suspended at Strict, covered by the accessibility service at Basic. */
    var blockedApps: Set<String>
        get() = preferences.getStringSet("blockedApps", null)?.toSet() ?: emptySet()
        set(value) { preferences.edit().putStringSet("blockedApps", value.toSet()).apply() }

    /** The hours when things on the block list are blocked, by BlockHours key. Anything that isn't here is blocked all day. */
    var blockHours: Map<String, BlockingSchedule>
        get() = preferences.getStringSet("blockHours", null).orEmpty().mapNotNull { entry ->
            val times = entry.substringAfterLast('=')
            BlockingSchedule.parse(times.substringBefore('-'), times.substringAfter('-'))?.let { entry.substringBeforeLast('=') to it }
        }.toMap()
        set(value) {
            val entries = value.map { (key, hours) ->
                "$key=${BlockingSchedule.formatTime(hours.start)}-${BlockingSchedule.formatTime(hours.end)}"
            }
            preferences.edit().putStringSet("blockHours", entries.toSet()).apply()
        }

    /** Whether the phone sets both its time and its time zone itself. Otherwise either could be changed to get around blocking hours. */
    val clockIsAutomatic: Boolean
        get() = listOf(Settings.Global.AUTO_TIME, Settings.Global.AUTO_TIME_ZONE)
            .all { Settings.Global.getInt(context.contentResolver, it, 0) == 1 }

    /** The user's own text for the block screen, or blank for the standard text. */
    var blockedAppMessage: String
        get() = preferences.getString("blockedAppMessage", null).orEmpty()
        set(value) { preferences.edit().putString("blockedAppMessage", value).apply() }

    /** Strict only: the parent has chosen to leave incognito available in Chrome. */
    var allowChromeIncognito: Boolean
        get() = preferences.getString("allowChromeIncognito", "false").toBoolean()
        set(value) { preferences.edit().putString("allowChromeIncognito", value.toString()).apply() }

    val dnsFilterProvider: DnsProvider
        get() = DnsProvider.forHost(dnsFilterHost)

    /**
     * Returns whether the user wants the app icon to be hidden
     *
     *
     * UPDATE: Method no longer required, as there can no longer be a mismatch between the states of app icon being hidden, and if it should be hidden but isnt
     * See below :)
     */
    @Deprecated("")
    fun appIconShouldBeHidden(): Boolean {
        return preferences.getString("appIconHidden", "false").toBoolean()
    }

    /**
     * Set's user preference for if app Icon Should be hidden or not
     *
     * @param val
     */
    @Deprecated("")
    fun setAppIconShouldBeHidden(`val`: Boolean): Boolean {
        preferences.edit().putString("appIconHidden", "" + `val`).apply()
        return setAppIconHidden(`val`)
    }


    @get:Deprecated("")
    val isAppIconActualStateMismatched: Boolean
        /**
         * Returns whether or not the app icon is meant to be hidden, but it is currently not
         * Scenario:
         * User says to Hide App Icon. App Icon is Hidden. User launches app using Secret Key. If AppIcon hidden,
         * this will open the LauncherActivity (as you cant launch the LoginActivity directly with the DashboardActivity flag).
         * LauncherActivity now needs to go to LoginActivity, but it can't because LoginActivity is disabled (will get an exception)
         * Hence, we need to re-enable LoginActivity to be able to use it.
         * But wait! What happens when the user exits the app?? We need to remember to re-disable the app icon.
         * This method will return if we need to re-disable the app icon/activity
         * PS: To hide app icon, you need to disable the main activity.
         *
         *
         * **UPDATE** Changed logic so that have a dummy activity that is the launcher activity. If app icon is hidden, this launcher activity
         * was never used anyways for any real purpose, so all good. If user then dials secret key, then the LoginActivity is then launched
         * No longer disabling LoginActivity at all
         */
        get() = appIconHidden() != appIconShouldBeHidden()

    @Deprecated("")
    fun fixAppIconHideMismatch(): Boolean {
        //IF SHOULD BE HIDDEN, BUT IS NOT
        if (appIconShouldBeHidden() && !appIconHidden()) {
            return setAppIconHidden(true)
        }
        if (!appIconShouldBeHidden() && appIconHidden())  //if Should NOT be hidden, but it is
        {
            return setAppIconHidden(false)
        }

        return false
    }

    companion object {
        private const val PARTNER_STATUS = "partnerStatus"
        const val DEFAULT_CLOSED_TAB_MESSAGE = "Incognito tab closed"

        /**
         * The launcher activity-alias declared in AndroidManifest.xml. Hiding the app icon disables this
         * component, and the OS remembers that against the name, so it must never change.
         */
        const val LAUNCHER_COMPONENT = "com.smajenterprise.incognitoaway.LauncherActivity"
    }
}
