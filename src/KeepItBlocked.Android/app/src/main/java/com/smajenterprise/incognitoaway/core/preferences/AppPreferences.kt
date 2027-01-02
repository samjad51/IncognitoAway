package com.smajenterprise.incognitoaway.core.preferences

import android.content.Context
import android.content.SharedPreferences
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.core.model.DnsProvider
import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.core.model.ProtectionLevel
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.model.ThemeMode
import com.smajenterprise.incognitoaway.core.util.DeviceState

/** The app's settings, and what it has to remember between runs. */
class AppPreferences(private val context: Context) {
    private val preferences: SharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    // ---- Setup and appearance ----

    var onboardingComplete by preferences.boolean()

    /** The setup steps on Home have all been done once, or the user chose to do them later. */
    var setupFinished by preferences.boolean()

    /** Who the app was set up for. Asked during onboarding, and can be changed in Settings. */
    var setupFor by preferences.enum(SetupFor.SELF)

    /** Use [com.smajenterprise.incognitoaway.core.ui.theme.ThemeSetting] to change this, so open screens update. */
    var themeMode by preferences.enum(ThemeMode.SYSTEM)

    // ---- Lock ----

    /** Empty if there isn't a password. Change it with AppPassword. */
    var appPasswordHash by preferences.string()

    val hasAppPassword: Boolean get() = appPasswordHash.isNotEmpty()

    /** Use PasswordResets.phoneId, which creates it. */
    var passwordResetId by preferences.string()

    /** Ask for the app password when the app is opened. Weakening protection asks for it either way. */
    var askPasswordOnOpen by preferences.boolean(default = true)

    val passwordNeededToOpen: Boolean get() = hasAppPassword && askPasswordOnOpen

    private var savedChangeMethod by preferences.enum(ChangeMethod.PASSWORD)

    /** What it takes to weaken protection. */
    var changeMethod: ChangeMethod
        // Without a partner nobody could ever unlock it, so fall back to codes made in the app.
        get() = savedChangeMethod.let { if (it == ChangeMethod.PARTNER && accountabilityPartner.isEmpty()) ChangeMethod.DELAY else it }
        set(value) { savedChangeMethod = value }

    /** Play flavour only. It has been set up. Stays on if Android's side of it is taken away, so that can be reported. */
    var uninstallProtectionEnabled by preferences.boolean()

    /** The user switched it off. Otherwise it's on, and waiting for access until [uninstallProtectionEnabled]. */
    var uninstallProtectionDeclined by preferences.boolean()

    private var savedProtectionLevel by preferences.enum(ProtectionLevel.BASIC)

    var protectionLevel: ProtectionLevel
        get() = if (BuildConfig.STRICT_MODE) savedProtectionLevel else ProtectionLevel.BASIC
        set(value) { savedProtectionLevel = value }

    // ---- Tab blocking ----

    var tabBlockingEnabled by preferences.boolean(default = true)

    var scheduleEnabled by preferences.boolean()

    private var savedSchedule by preferences.string()

    /** The chosen hours, kept while the schedule is off. Null if none have been saved. */
    var schedule: BlockingSchedule?
        get() = BlockingSchedule.parse(savedSchedule)
        set(value) { savedSchedule = value?.format().orEmpty() }

    /** The hours tab blocking is limited to, or null when it runs all day. */
    val activeSchedule: BlockingSchedule? get() = if (scheduleEnabled) schedule else null

    /** The [activeSchedule] that applies now. It doesn't while the phone's clock is set by hand, so tab blocking runs all day. */
    val scheduleInForce: BlockingSchedule? get() = activeSchedule?.takeIf { clockIsAutomatic }

    /** See [DeviceState.isClockAutomatic]. */
    val clockIsAutomatic: Boolean get() = DeviceState.isClockAutomatic(context)

    var closedTabMessageEnabled by preferences.boolean()

    var closedTabVibrate by preferences.boolean()

    private var savedClosedTabMessage by preferences.string()

    var closedTabMessage: String
        get() = savedClosedTabMessage.ifBlank { DEFAULT_CLOSED_TAB_MESSAGE }
        set(value) { savedClosedTabMessage = value }

    /** When an incognito tab was last detected in each browser, by package name. */
    private var incognitoDetections by preferences.map(Long::toString, String::toLongOrNull)

    /** When an incognito tab was last detected in a browser, or 0 if never. */
    fun incognitoDetectedAt(pkg: String): Long = incognitoDetections[pkg] ?: 0

    /** Proof that tab blocking can see incognito tabs in [pkg]: also clears any failed or unfinished test. */
    fun recordIncognitoDetected(pkg: String) {
        incognitoDetections += pkg to System.currentTimeMillis()
        if (pkg in failedIncognitoTests) failedIncognitoTests -= pkg
        if (incognitoTestBrowser == pkg) incognitoTestBrowser = ""
    }

    /** Browsers where the user tested tab blocking and the incognito tab stayed open. */
    var failedIncognitoTests by preferences.stringSet()

    /**
     * The browser being tested, until a tab is detected or the user says what happened. Otherwise empty. Saved because the
     * user leaves the app to test.
     */
    var incognitoTestBrowser by preferences.string()

    /** Strict only: the parent has chosen to leave incognito available in Chrome. */
    var allowChromeIncognito by preferences.boolean()

    // ---- Activity ----

    var activityLoggingMode by preferences.enum(ActivityLoggingMode.ALWAYS)

    /** The note about what Activity can't show has been closed. */
    var activityLimitsDismissed by preferences.boolean()

    /** New activity is uploaded for the website. Use ActivityWebView to change it. */
    var activityWebOn by preferences.boolean()

    /** The app password is long enough to encrypt activity with. */
    var activityWebPasswordSuitable by preferences.boolean()

    /** The app password, encrypted by ActivityWebView, which needs it to encrypt activity. Empty while web viewing is off. */
    var activityWebPassword by preferences.string()

    /** The device token that the API last saved the web view under. Empty if it has none. */
    var activityWebToken by preferences.string()

    /** The partner's address that the API last saved. */
    var activityWebSavedPartner by preferences.string()

    /** The API has saved the current partner and emailed them a link to the activity. */
    val activityWebLinkSent: Boolean get() = activityWebToken.isNotEmpty() && activityWebSavedPartner == accountabilityPartner

    /** Web viewing was turned off, and the API hasn't been told yet. */
    var activityWebDeletePending by preferences.boolean()

    // ---- Protection alerts ----

    /** Notify when protection stops working. */
    var protectionAlertsEnabled by preferences.boolean(default = true)

    /** Problems the user already knows about, and when they were last told. */
    var alertedProblems by preferences.stringSet()

    var lastAlertAt by preferences.long()

    /** Someone wants to know when protection stops working: the user, their partner, or both. */
    val healthChecksNeeded: Boolean get() = protectionAlertsEnabled || alertsPartner.isNotEmpty()

    // ---- Accountability partner ----

    /**
     * Email of the person who's told when protection is weakened if [partnerAlertsEnabled], and who's sent unlock codes unless [changeMethod] is
     * the password. Empty if there isn't one. Change it with PartnerAlerts.setPartner, so the API knows.
     */
    var accountabilityPartner by preferences.string()

    /**
     * Whether [accountabilityPartner] is emailed alerts. Change it with PartnerAlerts.turnOnEmailAlerts and
     * turnOffEmailAlerts, so the API knows.
     */
    var partnerAlertsEnabled by preferences.boolean()

    /** Who gets email alerts, or empty if nobody does. The API only knows about this partner. */
    val alertsPartner: String get() = if (partnerAlertsEnabled) accountabilityPartner else ""

    /** The user's name, so the partner knows whose phone an email is about. */
    var partnerUserName by preferences.string()

    /** Whether the partner accepted alerts: a PartnerStatus name, or empty if the API hasn't answered yet. */
    var partnerStatus by preferences.string()

    /** The API may have a partner for this phone, so it has to be told if they're removed. */
    var partnerOnWebsite by preferences.boolean()

    /** The name and email the API last accepted, in the form PartnerAlerts compares. Empty if it has none. */
    var partnerSaved by preferences.string()

    /** Use PartnerAlerts.deviceToken, which registers the phone to get it. */
    var partnerDeviceToken by preferences.string()

    /** Events waiting to be sent, as JSON. */
    var partnerEventQueue by preferences.string()

    /** Problems the partner has been told about that haven't been fixed since. */
    var partnerOpenProblems by preferences.stringSet()

    /** When the partner was last told about each problem. */
    var partnerProblemTimes by preferences.map(Long::toString, String::toLongOrNull)

    /** Calls [onChange] when [partnerStatus] changes. Keep the result, and pass it to [stopWatching] when done. */
    fun watchPartnerStatus(onChange: () -> Unit): SharedPreferences.OnSharedPreferenceChangeListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == ::partnerStatus.name) onChange() }
            .also(preferences::registerOnSharedPreferenceChangeListener)

    fun stopWatching(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        preferences.unregisterOnSharedPreferenceChangeListener(listener)

    // ---- Web filter ----

    var contentFilterEnabled by preferences.boolean()

    /** The VPN was last stopped from outside the app: Android's settings or another VPN app. */
    var contentFilterTurnedOffOutside by preferences.boolean()

    /** Android's last answer on whether this app is the Always-on VPN. Null if it has never said. */
    var alwaysOnVpnLastKnown: Boolean? by StoredValue(
        preferences,
        { if (contains(it)) getBoolean(it, false) else null },
        { key, value -> if (value == null) remove(key) else putBoolean(key, value) }
    )

    /** The Always-on VPN guide has been shown automatically once (after the web filter was first turned on). */
    var alwaysOnGuideShown by preferences.boolean()

    private var savedDnsFilterHost by preferences.string()

    /**
     * The DNS filter used at both levels: Strict locks Private DNS to it, and the Basic web filter (VPN)
     * forwards allowed lookups to it. Only saved once it's been checked.
     */
    var dnsFilterHost: String
        get() = savedDnsFilterHost.ifBlank { DnsProvider.DEFAULT.host!! }
        set(value) { savedDnsFilterHost = value }

    val dnsFilterProvider: DnsProvider get() = DnsProvider.forHost(dnsFilterHost)

    /** Websites the user has chosen to block, as bare domains (e.g. "reddit.com"). Subdomains are blocked too. */
    var customBlockedSites by preferences.stringSet()

    private var savedBlockedMedia by preferences.stringSet()

    /** Sites whose pictures and videos are blocked by the web filter (Basic only). */
    var blockedMedia: Set<MediaBlock>
        get() = savedBlockedMedia.let { names -> MediaBlock.entries.filter { it.name in names }.toSet() }
        set(value) { savedBlockedMedia = value.map { it.name }.toSet() }

    /** Every domain the web filter blocks on the phone, at any time of day: the user's sites, plus the hosts behind [blockedMedia]. */
    val webFilterBlockedHosts: Set<String> get() = customBlockedSites + blockedMedia.flatMap { it.hosts }

    /** The web filter forces SafeSearch on search sites (Basic only). */
    var forceSafeSearch by preferences.boolean(default = true)

    /** The web filter forces Restricted Mode on YouTube (Basic only). */
    var restrictYouTube by preferences.boolean()

    /** The DNS settings in browsers are covered with a block screen (Basic only). Needs accessibility access. */
    var blockBrowserDns by preferences.boolean(default = true)

    /** Whether the notification shows while the web filter is on. The filter works the same without it. */
    var webFilterNotificationShown by preferences.boolean()

    /** The user's own text for that notification, or blank for the standard text. */
    var webFilterMessage by preferences.string()

    // ---- App blocking ----

    /** Package names to block: suspended at Strict, covered by the accessibility service at Basic. */
    var blockedApps by preferences.stringSet()

    /** Browsers whose incognito tabs can't be closed are blocked all day, as well as [blockedApps]. */
    var blockUnsupportedBrowsers by preferences.boolean(default = true)

    /** Accessibility access has been on at some point, so if it's off now, app blocking has stopped. */
    var appBlockingWasOn by preferences.boolean()

    /** The user's own text for the block screen, or blank for the standard text. */
    var blockedAppMessage by preferences.string()

    /** The hours when things on the block list are blocked, by BlockHours key. Anything that isn't here is blocked all day. */
    var blockHours by preferences.map(BlockingSchedule::format, BlockingSchedule::parse)

    companion object {
        const val DEFAULT_CLOSED_TAB_MESSAGE = "Incognito tab closed"
    }
}
