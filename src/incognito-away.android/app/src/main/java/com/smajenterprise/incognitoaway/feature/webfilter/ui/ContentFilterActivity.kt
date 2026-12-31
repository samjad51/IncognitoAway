package com.smajenterprise.incognitoaway.feature.webfilter.ui

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.app.navigation.TopLevelDestination
import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.core.model.ProtectionLevel
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.HeroButton
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.Reveal
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.StatusHero
import com.smajenterprise.incognitoaway.core.ui.components.StatusPill
import com.smajenterprise.incognitoaway.core.ui.components.SwitchRow
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.ui.components.openAppNotificationSettings
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.feature.changelock.ui.ApproveChangeSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.protection.ui.DnsFilterPicker
import com.smajenterprise.incognitoaway.feature.webfilter.domain.AlwaysOnVpn
import com.smajenterprise.incognitoaway.feature.webfilter.domain.BlockedSites
import com.smajenterprise.incognitoaway.feature.webfilter.domain.SafeSearch
import com.smajenterprise.incognitoaway.feature.webfilter.domain.WebFilterStatus
import com.smajenterprise.incognitoaway.feature.webfilter.service.ContentFilterVpnService
import com.smajenterprise.incognitoaway.feature.webfilter.service.VpnNotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Everything that's blocked besides incognito: adult sites (VPN at Basic, locked DNS at Strict),
 * and the user's own blocked sites. Apps are blocked on the App Blocking screen.
 */
class ContentFilterActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences
    private val gate = ChangeGate(this)

    private var filterStatus by mutableStateOf(WebFilterStatus.OFF)
    /** The filter is really running, not just switched on. */
    private val filterEnabled get() = filterStatus == WebFilterStatus.ON
    private var strict by mutableStateOf(false)
    private var dnsLabel by mutableStateOf("")
    private var sites by mutableStateOf(emptyList<String>())
    private var blockedMedia by mutableStateOf(emptySet<MediaBlock>())

    private var showVpnExplainer by mutableStateOf(false)
    private var showAddSite by mutableStateOf(false)
    private var siteToRemove by mutableStateOf<String?>(null)
    private var forceSafeSearch by mutableStateOf(false)
    private var notificationShown by mutableStateOf(true)
    private var notificationAllowed by mutableStateOf(true)
    private var notificationMessage by mutableStateOf("")
    private var showMessageDialog by mutableStateOf(false)
    private var confirmSafeSearchOff by mutableStateOf(false)
    private var mediaToUnblock by mutableStateOf<MediaBlock?>(null)
    /** Null when it can't be told (filter not running, or Android older than 10). */
    private var alwaysOn by mutableStateOf(AlwaysOnVpn.UNKNOWN)
    private var lockdown by mutableStateOf<Boolean?>(null)
    private var showAlwaysOnGuide by mutableStateOf(false)
    private var dnsHost by mutableStateOf("")
    private val dnsPicker = DnsFilterPicker(this, title = "Block List") { refresh() }

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) startFilter()
        else showMessage("The web filter needs VPN permission to work")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)
        refresh()

        setContent {
            IncognitoAwayTheme {
                AppScaffold(
                    activity = this,
                    title = "Web Filtering",
                    destination = TopLevelDestination.FILTER,
                    snackbarHostState = snackbarHostState
                ) {
                    FiltersScreen()
                }
                Dialogs()
            }
        }

        // Update straight away if the VPN is stopped while this screen is open (e.g. from quick settings).
        lifecycleScope.launch {
            combine(ContentFilterVpnService.running, ContentFilterVpnService.connected) { _, _ -> }.collect {
                filterStatus = ContentFilterVpnService.status(prefConfig)
                alwaysOn = ContentFilterVpnService.alwaysOn(prefConfig)
                lockdown = ContentFilterVpnService.isLockdown()
            }
        }
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_TURN_ON, false) && !strict) onToggle(true)
    }

    /** This screen was already open in the background when it was asked for again. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        refresh()
        if (intent.getBooleanExtra(EXTRA_TURN_ON, false) && !strict && !filterEnabled) onToggle(true)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        prefConfig = AppPreferences(applicationContext)
        filterStatus = ContentFilterVpnService.status(prefConfig)
        alwaysOn = ContentFilterVpnService.alwaysOn(prefConfig)
        lockdown = ContentFilterVpnService.isLockdown()
        strict = prefConfig.protectionLevel == ProtectionLevel.STRICT && DeviceOwnerManager(this).isDeviceOwner()
        dnsHost = prefConfig.dnsFilterHost
        dnsLabel = DnsFilterPicker.label(dnsHost)
        sites = prefConfig.customBlockedSites.sorted()
        blockedMedia = prefConfig.blockedMedia
        forceSafeSearch = prefConfig.forceSafeSearch
        notificationShown = prefConfig.webFilterNotificationShown
        notificationAllowed = VpnNotificationHelper.canBeShown(this)
        notificationMessage = prefConfig.webFilterMessage
    }

    // ---- Web filter (Basic) ----

    private fun onToggle(enabled: Boolean) {
        if (!enabled) {
            gate.weaken("Turn off the web filter?", "Adult sites and your blocked sites can be opened.", "Turn off") {
                prefConfig.contentFilterEnabled = false
                ContentFilterVpnService.stop(this)
                refresh()
                showMessage("Web filter is off")
            }
            return
        }
        requestVpn()
    }

    private fun requestVpn() {
        if (VpnService.prepare(this) != null) showVpnExplainer = true else startFilter()
    }

    private fun startFilter() {
        prefConfig.contentFilterEnabled = true
        ContentFilterVpnService.start(this)
        refresh()
        showMessage("Web filter is on")
        // The first time, explain Always-on VPN so the filter survives restarts. Wait for the VPN to connect first.
        if (!prefConfig.alwaysOnGuideShown) {
            lifecycleScope.launch {
                delay(1500)
                refresh()
                if (filterEnabled && alwaysOn != AlwaysOnVpn.ON) {
                    prefConfig.alwaysOnGuideShown = true
                    showAlwaysOnGuide = true
                }
            }
        }
    }

    // ---- Blocked sites ----

    private fun addSite(site: String) {
        prefConfig.customBlockedSites = prefConfig.customBlockedSites + site
        sitesChanged()
        showMessage(
            when {
                strict -> "$site is blocked in Chrome"
                filterEnabled -> "$site is blocked"
                else -> "$site added. Turn on the web filter to block it."
            }
        )
    }

    private fun removeSite(site: String) {
        prefConfig.customBlockedSites = prefConfig.customBlockedSites - site
        sitesChanged()
        showMessage("$site unblocked")
    }

    private fun blockMedia(media: MediaBlock) {
        prefConfig.blockedMedia = prefConfig.blockedMedia + media
        refresh()
        showMessage(
            if (filterEnabled) "Pictures and videos on ${media.site} are blocked"
            else "Turn on the web filter to block pictures and videos on ${media.site}"
        )
    }

    private fun unblockMedia(media: MediaBlock) {
        prefConfig.blockedMedia = prefConfig.blockedMedia - media
        refresh()
        showMessage("Pictures and videos on ${media.site} unblocked")
    }

    private fun updateSafeSearch(on: Boolean) {
        prefConfig.forceSafeSearch = on
        refresh()
        showMessage(
            when {
                !on -> "SafeSearch is no longer forced"
                filterEnabled -> "SafeSearch is forced"
                else -> "Turn on the web filter to force SafeSearch"
            }
        )
    }

    private fun updateNotificationShown(shown: Boolean) {
        prefConfig.webFilterNotificationShown = shown
        ContentFilterVpnService.refreshNotification()
        if (shown && !notificationAllowed) openAppNotificationSettings(this, packageName)
        refresh()
    }

    private fun saveNotificationMessage(message: String) {
        prefConfig.webFilterMessage = message
        ContentFilterVpnService.refreshNotification()
        refresh()
        showMessage("Notification message saved")
    }

    /** The VPN reads the list live; Chrome's policy needs re-sending at Strict. */
    private fun sitesChanged() {
        if (strict) DeviceOwnerManager(applicationContext).refreshChromePolicy()
        refresh()
    }

    // ---- UI ----

    @Composable
    private fun FiltersScreen() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Hero()

            SectionHeader("Adult websites")
            if (strict) StrictAdultSection() else BasicAdultSection()

            SectionHeader("Your blocked sites")
            BlockedSitesSection()

            SectionHeader("Pictures and videos")
            MediaSection()

            SectionHeader("Safe search")
            SafeSearchSection()

            if (!strict) { // Strict doesn't use the VPN, so there's no notification
                SectionHeader("Notification")
                NotificationSection()
            }
        }
    }

    @Composable
    private fun Hero() {
        val siteText = if (sites.isEmpty()) "" else " and your ${sites.size} blocked site${if (sites.size == 1) "" else "s"}"
        when {
            strict -> StatusHero(
                icon = Icons.Default.Lock,
                eyebrow = "Web filtering · Strict",
                title = "Locked on",
                description = "Adult sites are blocked by the locked DNS filter in every app." +
                        (if (sites.isNotEmpty()) " Your blocked sites are blocked in Chrome." else ""),
                tone = Tone.GOOD
            )
            filterEnabled -> StatusHero(
                icon = Icons.Default.CheckCircle,
                eyebrow = "Web filtering",
                title = "Filtering",
                description = "Adult sites$siteText are blocked in every app and browser, on Wi-Fi and mobile data. Adult sites are identified by $dnsLabel." +
                        (MediaBlock.names(blockedMedia)?.let { " Pictures and videos on $it are blocked too." } ?: "") +
                        (if (forceSafeSearch) " SafeSearch is forced." else ""),
                tone = Tone.GOOD
            )
            filterStatus.stopped -> StatusHero(
                icon = Icons.Default.Warning,
                eyebrow = "Web filtering",
                title = "Stopped",
                description = if (filterStatus == WebFilterStatus.TURNED_OFF_OUTSIDE)
                    "The filter's VPN was turned off outside this app, or another VPN replaced it. Adult sites$siteText aren't being blocked."
                else "The filter's VPN isn't running. This can happen after a restart or if the app was stopped. Adult sites$siteText aren't being blocked.",
                tone = Tone.CRITICAL
            ) {
                HeroButton("Turn back on") { onToggle(true) }
                HeroButton("Leave off", secondary = true) { onToggle(false) }
            }
            sites.isNotEmpty() || blockedMedia.isNotEmpty() || forceSafeSearch -> StatusHero(
                icon = Icons.Default.Warning,
                eyebrow = "Web filtering",
                title = "Not filtering",
                description = when {
                    sites.isNotEmpty() -> "Your blocked sites aren't blocked until you turn on the web filter."
                    blockedMedia.isNotEmpty() -> "Pictures and videos on ${MediaBlock.names(blockedMedia)} aren't blocked until you turn on the web filter."
                    else -> "SafeSearch isn't forced until you turn on the web filter."
                },
                tone = Tone.WARNING
            ) { HeroButton("Turn on") { onToggle(true) } }
            else -> StatusHero(
                icon = Icons.Default.PowerSettingsNew,
                eyebrow = "Web filtering",
                title = "Off",
                description = "Optional. Turn on the web filter to block adult sites and any sites you choose.",
                tone = Tone.NEUTRAL
            )
        }
    }

    @Composable
    private fun BasicAdultSection() {
        SettingsGroup {
            SwitchRow(
                icon = Icons.Default.VpnKey,
                title = "Web filter",
                summary = "Blocks adult sites and your blocked sites in every app, using an on-device VPN",
                checked = filterEnabled,
                onCheckedChange = ::onToggle
            )
            GroupDivider()
            dnsPicker.FilterRow(
                host = dnsHost,
                note = if (filterEnabled) "used in every app" else "used when the web filter is on"
            )
        }
        if (DeviceOwnerManager.isStrictSupported()) Footnote("The same block list is used if you move to Strict, where it's locked in place.")
        if (filterEnabled || filterStatus.stopped) {
            AlwaysOnStatus()
            BlockConnectionsWarning()
        }
        Reveal(filterEnabled) {
            InfoBanner(
                icon = Icons.Default.Info,
                title = "One VPN at a time",
                message = "Android only allows one VPN. If you turn on another VPN app, the web filter stops."
            )
        }
    }

    /** Whether the filter will come back after a restart, and how to make it. */
    @Composable
    private fun AlwaysOnStatus() {
        when {
            alwaysOn == AlwaysOnVpn.ON -> SettingsGroup {
                SettingsRow(
                    icon = Icons.Default.RestartAlt,
                    title = "Starts automatically",
                    summary = if (filterStatus.stopped) "Always-on VPN was on when the filter last ran. Android can't restart the filter after a force stop, so turn it back on above."
                    else "Always-on VPN is enabled, so Android restarts the filter for you.",
                    onClick = { openVpnSettings(this@ContentFilterActivity) }
                ) { StatusPill("ON", Tone.GOOD) }
            }
            alwaysOn == AlwaysOnVpn.UNKNOWN -> InfoBanner(
                icon = Icons.Default.RestartAlt,
                title = "Check Always-on VPN",
                message = "The filter needs Always-on VPN to start by itself when the phone restarts. This app can't tell whether it's on at the moment.",
                actionLabel = "Show me how",
                onAction = { showAlwaysOnGuide = true }
            )
            else -> InfoBanner(
                icon = Icons.Default.RestartAlt,
                title = "Keep the filter on after a restart",
                message = if (filterStatus.stopped) "Turn on Always-on VPN and Android will restart the filter for you, after a restart or if it stops."
                else "At the moment the filter stops when the phone restarts. Turn on Always-on VPN and Android starts it for you.",
                tone = Tone.WARNING,
                actionLabel = "Show me how",
                onAction = { showAlwaysOnGuide = true }
            )
        }
    }

    /**
     * "Block connections without VPN" sits next to Always-on VPN in Android's settings, but must stay off: the
     * filter's VPN only carries DNS, and with it on Android blocks everything the VPN doesn't carry.
     */
    @Composable
    private fun BlockConnectionsWarning() {
        if (lockdown == true) {
            InfoBanner(
                icon = Icons.Default.Warning,
                title = "Internet not working?",
                message = "Block connections without VPN is on in Android's VPN settings. The web filter only handles website lookups, " +
                        "so this stops everything from loading. Turn it off and leave Always-on VPN on.",
                tone = Tone.CRITICAL,
                actionLabel = "Open VPN settings",
                onAction = { openVpnSettings(this) }
            )
        }
    }

    @Composable
    private fun StrictAdultSection() {
        SettingsGroup {
            dnsPicker.FilterRow(host = dnsHost, note = "locked as Private DNS for every app")
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun BlockedSitesSection() {
        SettingsGroup {
            sites.forEachIndexed { i, site ->
                if (i > 0) GroupDivider()
                SettingsRow(icon = Icons.Default.Public, title = site, summary = "Includes subdomains") {
                    IconButton(onClick = { siteToRemove = site }) { Icon(Icons.Default.Close, contentDescription = "Unblock $site") }
                }
            }
            if (sites.isNotEmpty()) GroupDivider()
            SettingsRow(icon = Icons.Default.Add, title = "Add a website", onClick = { showAddSite = true })
        }

        val suggestions = BlockedSites.SUGGESTIONS - sites.toSet()
        if (suggestions.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                suggestions.forEach { s ->
                    AssistChip(
                        onClick = { addSite(s) },
                        label = { Text(s) },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }

        when {
            sites.isEmpty() -> Unit
            strict -> Footnote(
                "Blocked in Chrome, including incognito tabs. Other browsers can still open these sites, " +
                        "so block any other browsers in App Blocking."
            )
            filterEnabled -> Footnote("Blocked in every app and browser. Pages that are already open may take a minute to stop loading.")
            else -> InfoBanner(
                icon = Icons.Default.Warning,
                title = "Not blocked yet",
                message = if (filterStatus.stopped) "These sites are blocked by the web filter, which has stopped."
                else "These sites are blocked by the web filter, which is off.",
                tone = Tone.WARNING,
                actionLabel = "Turn on",
                onAction = { onToggle(true) }
            )
        }
    }

    /** Blocks the hosts a site serves its media from, and leaves the site itself working. Needs the VPN. */
    @Composable
    private fun MediaSection() {
        SettingsGroup {
            MediaBlock.entries.forEachIndexed { i, media ->
                if (i > 0) GroupDivider()
                SwitchRow(
                    icon = Icons.Default.HideImage,
                    title = "Block media on ${media.site}",
                    summary = "Hides pictures and videos. Posts and replies still work.",
                    checked = !strict && media in blockedMedia,
                    enabled = !strict,
                    onCheckedChange = { on -> if (on) blockMedia(media) else mediaToUnblock = media }
                )
            }
        }
        when {
            // Chrome's URLBlocklist policy only stops pages being opened, not the pictures inside them.
            strict -> InfoBanner(
                icon = Icons.Default.Info,
                title = "Not available at Strict",
                message = "These switches need the web filter, which Strict replaces with a locked DNS filter. To block media at Strict, " +
                        "choose a custom DNS filter such as NextDNS or Control D, turn on its adult content blocking, and add these to its deny list.\n\n" +
                        MediaBlock.entries.joinToString("\n\n") { "${it.site}: ${it.hosts.joinToString(", ")}" }
            )
            blockedMedia.isEmpty() -> Unit
            filterEnabled -> Footnote(
                "Profile pictures and icons are hidden too. Pictures you've already seen may still show until the browser's or app's cache is cleared. " +
                        "Media hosted on other sites isn't blocked."
            )
            else -> Footnote("Not blocked yet. Turn on the web filter above.")
        }
    }

    /** Sends search sites to their own "safe" servers. Needs the VPN; Strict uses Chrome's policies instead. */
    @Composable
    private fun SafeSearchSection() {
        SettingsGroup {
            SwitchRow(
                icon = Icons.AutoMirrored.Filled.ManageSearch,
                title = "Force SafeSearch",
                summary = if (strict) "Locked on by Strict for Google and YouTube in Chrome."
                else "Hides explicit results on ${SafeSearch.SITES}. Yahoo Search is blocked, because it can't be forced.",
                checked = strict || forceSafeSearch,
                enabled = !strict,
                onCheckedChange = { on -> if (on) updateSafeSearch(true) else confirmSafeSearchOff = true }
            )
        }
        when {
            strict -> Footnote("Other search sites and apps depend on your DNS filter.")
            forceSafeSearch && !filterEnabled -> Footnote("Not forced yet. Turn on the web filter above.")
            forceSafeSearch -> Footnote(
                "YouTube uses Restricted Mode, in its app too. It also hides comments and some ordinary videos, but suggestive ones can still appear. " +
                        "Close and reopen apps and tabs that are already open. It may take a few minutes to start."
            )
            else -> Footnote("")
        }
    }

    @Composable
    private fun NotificationSection() {
        val visible = notificationShown && notificationAllowed
        SettingsGroup {
            SwitchRow(
                icon = Icons.Default.Notifications,
                title = "Show notification",
                summary = when {
                    !notificationShown -> "Hidden. The web filter works the same."
                    !notificationAllowed -> "Can't be shown. Notifications are off for this app."
                    else -> "Stays in the notification list while the web filter is on."
                },
                checked = visible,
                onCheckedChange = ::updateNotificationShown
            )
            if (visible) {
                GroupDivider()
                SettingsRow(
                    icon = Icons.Default.Edit,
                    title = "Notification message",
                    summary = "\"${notificationMessage.ifBlank { VpnNotificationHelper.DEFAULT_MESSAGE }}\"",
                    onClick = { showMessageDialog = true }
                )
            }
        }
        if (!visible) Footnote("Android still shows a small key icon in the status bar while any VPN is on. Apps can't hide it.")
    }

    @Composable
    private fun Footnote(text: String) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.lg)
        )
    }

    // ---- Dialogs ----

    @Composable
    private fun Dialogs() {
        if (showAlwaysOnGuide) {
            AlwaysOnVpnSheet(
                onOpenSettings = { showAlwaysOnGuide = false; openVpnSettings(this) },
                onDismiss = { showAlwaysOnGuide = false }
            )
        }
        dnsPicker.Dialogs()
        gate.Dialog()
        if (showVpnExplainer) {
            ConfirmSheet(
                title = "Allow the web filter",
                message = "The filter works by running a small VPN on this phone that sends website address lookups to a DNS filter ($dnsLabel), which blocks adult sites. Your own blocked sites are blocked on the phone.\n\n" +
                        "The DNS filter sees the addresses you look up, but not the pages you view or anything you type into them.\n\n" +
                        "Android will ask you to approve the connection next.",
                confirmLabel = "Continue",
                onConfirm = {
                    showVpnExplainer = false
                    VpnService.prepare(this)?.let { vpnPermissionLauncher.launch(it) } ?: startFilter()
                },
                onDismiss = { showVpnExplainer = false }
            )
        }
        if (showAddSite) AddSiteSheet()
        mediaToUnblock?.let { UnblockMediaSheet(it) }
        if (confirmSafeSearchOff) SafeSearchOffSheet()
        if (showMessageDialog) NotificationMessageSheet()
        siteToRemove?.let { site ->
            ApproveChangeSheet(
                title = "Unblock $site?",
                message = "$site and its subdomains will load again.",
                confirmLabel = "Unblock",
                destructive = true,
                onApproved = { siteToRemove = null; removeSite(site) },
                onDismiss = { siteToRemove = null }
            )
        }
    }

    /** Needs the same approval as unblocking a site. */
    @Composable
    private fun UnblockMediaSheet(media: MediaBlock) {
        ApproveChangeSheet(
            title = "Unblock media on ${media.site}?",
            message = "Pictures and videos on ${media.site} will load again.",
            confirmLabel = "Unblock",
            destructive = true,
            onApproved = { mediaToUnblock = null; unblockMedia(media) },
            onDismiss = { mediaToUnblock = null }
        )
    }

    /** Needs the same approval as unblocking a site. */
    @Composable
    private fun SafeSearchOffSheet() {
        ApproveChangeSheet(
            title = "Stop forcing SafeSearch?",
            message = "SafeSearch can be turned off on ${SafeSearch.SITES}, unless your block list forces it. Yahoo Search is unblocked.",
            confirmLabel = "Stop forcing",
            destructive = true,
            onApproved = { confirmSafeSearchOff = false; updateSafeSearch(false) },
            onDismiss = { confirmSafeSearchOff = false }
        )
    }

    @Composable
    private fun NotificationMessageSheet() {
        var text by remember { mutableStateOf(notificationMessage) }
        fun save() {
            showMessageDialog = false
            saveNotificationMessage(text.trim())
        }
        AppSheet("Notification message", "Save", ::save, onDismiss = { showMessageDialog = false }) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(MAX_MESSAGE_LENGTH) },
                    label = { Text("Message") },
                    placeholder = { Text(VpnNotificationHelper.DEFAULT_MESSAGE) },
                    supportingText = { Text("Android also shows the app's name. Leave this empty for the standard message.") },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                    modifier = Modifier.fillMaxWidth()
                )
        }
    }

    @Composable
    private fun AddSiteSheet() {
        var input by remember { mutableStateOf("") }
        var submitted by remember { mutableStateOf(false) }
        val parsed = remember(input) { BlockedSites.parse(input) }
        val site = parsed.getOrNull()
        val duplicate = site != null && site in sites
        val error = when {
            duplicate -> "$site is already blocked"
            submitted -> parsed.exceptionOrNull()?.message
            else -> null
        }
        fun save() {
            submitted = true
            if (site != null && !duplicate) { showAddSite = false; addSite(site) }
        }
        AppSheet("Block a website", "Block", ::save, onDismiss = { showAddSite = false }, confirmEnabled = site != null && !duplicate) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it; submitted = false },
                    label = { Text("Website") },
                    placeholder = { Text("reddit.com") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = {
                        Text(error ?: if (site != null) "Blocks $site and all its subdomains" else "A link works too, e.g. https://www.reddit.com/r/all")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                    modifier = Modifier.fillMaxWidth()
                )
        }
    }

    companion object {
        /** Turn the filter on as soon as the screen opens. */
        const val EXTRA_TURN_ON = "turnOn"
        private const val MAX_MESSAGE_LENGTH = 150
    }
}
