package com.smajenterprise.incognitoaway.feature.webfilter.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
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
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.core.model.ProtectionLevel
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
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
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.protection.ui.DnsFilterPicker
import com.smajenterprise.incognitoaway.feature.webfilter.domain.AlwaysOnVpn
import com.smajenterprise.incognitoaway.feature.webfilter.domain.SafeSearch
import com.smajenterprise.incognitoaway.feature.webfilter.domain.WebFilterStatus
import com.smajenterprise.incognitoaway.feature.webfilter.service.ContentFilterVpnService
import com.smajenterprise.incognitoaway.feature.webfilter.service.VpnNotificationHelper
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** The adult site filter (VPN at Basic, locked DNS at Strict) and SafeSearch. The user's own sites are on the Block list screen. */
class ContentFilterActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences

    private var filterStatus by mutableStateOf(WebFilterStatus.OFF)
    /** The filter is really running, not just switched on. */
    private val filterEnabled get() = filterStatus == WebFilterStatus.ON
    private var strict by mutableStateOf(false)
    private var sites by mutableStateOf(emptyList<String>())
    private var blockedMedia by mutableStateOf(emptySet<MediaBlock>())

    private var forceSafeSearch by mutableStateOf(false)
    private var notificationShown by mutableStateOf(false)
    private var notificationAllowed by mutableStateOf(true)
    private var notificationMessage by mutableStateOf("")
    private var showMessageDialog by mutableStateOf(false)
    private var confirmSafeSearchOff by mutableStateOf(false)
    /** Null when it can't be told (filter not running, or Android older than 10). */
    private var alwaysOn by mutableStateOf(AlwaysOnVpn.UNKNOWN)
    private var lockdown by mutableStateOf<Boolean?>(null)
    private var dnsHost by mutableStateOf("")
    private val dnsPicker = DnsFilterPicker(this, title = "Filter type") { refresh() }

    private val webFilter = WebFilterSwitch(this) { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)
        refresh()

        setContent {
            IncognitoAwayTheme {
                AppScaffold(
                    activity = this,
                    title = "Web filter",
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
        sites = prefConfig.customBlockedSites.sorted()
        blockedMedia = prefConfig.blockedMedia
        forceSafeSearch = prefConfig.forceSafeSearch
        notificationShown = prefConfig.webFilterNotificationShown
        notificationAllowed = VpnNotificationHelper.canBeShown(this)
        notificationMessage = prefConfig.webFilterMessage
    }

    private fun updateSafeSearch(on: Boolean) {
        prefConfig.forceSafeSearch = on
        refresh()
        showMessage(
            when {
                !on -> "SafeSearch is no longer locked on"
                filterEnabled -> "SafeSearch is on"
                else -> "Turn on the web filter to use SafeSearch"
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

            SectionHeader("Adult sites")
            if (strict) StrictAdultSection() else BasicAdultSection()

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
                eyebrow = "Web filter · Strict",
                title = "Locked on",
                description = "Adult sites are blocked in every app, and this can't be turned off." +
                        (if (sites.isNotEmpty()) " Your blocked sites are blocked in Chrome." else ""),
                tone = Tone.GOOD
            )
            filterEnabled -> StatusHero(
                icon = Icons.Default.CheckCircle,
                eyebrow = "Web filter",
                title = "Filtering",
                description = "Adult sites$siteText are blocked in every app and browser, on Wi-Fi and mobile data." +
                        (MediaBlock.names(blockedMedia)?.let { " Pictures and videos on $it are blocked too." } ?: "") +
                        (if (forceSafeSearch) " SafeSearch is on." else ""),
                tone = Tone.GOOD
            )
            filterStatus.stopped -> StatusHero(
                icon = Icons.Default.Warning,
                eyebrow = "Web filter",
                title = "Stopped",
                description = if (filterStatus == WebFilterStatus.TURNED_OFF_OUTSIDE)
                    "It was turned off in Android's settings, or another VPN app took over. Adult sites$siteText aren't being blocked."
                else "This can happen after a restart, or if the app was stopped. Adult sites$siteText aren't being blocked.",
                tone = Tone.CRITICAL
            ) {
                HeroButton("Turn back on") { webFilter.turnOn() }
                HeroButton("Leave off", secondary = true) { webFilter.turnOff() }
            }
            sites.isNotEmpty() || blockedMedia.isNotEmpty() || forceSafeSearch -> StatusHero(
                icon = Icons.Default.Warning,
                eyebrow = "Web filter",
                title = "Not filtering",
                description = when {
                    sites.isNotEmpty() -> "Your blocked sites aren't blocked until you turn on the web filter."
                    blockedMedia.isNotEmpty() -> "Pictures and videos on ${MediaBlock.names(blockedMedia)} aren't blocked until you turn on the web filter."
                    else -> "Turn on the web filter to use SafeSearch."
                },
                tone = Tone.WARNING
            ) { HeroButton("Turn on") { webFilter.turnOn() } }
            else -> StatusHero(
                icon = Icons.Default.PowerSettingsNew,
                eyebrow = "Web filter",
                title = "Off",
                description = "Optional. Turn on the web filter to block adult sites and any sites you choose.",
                tone = Tone.NEUTRAL
            ) { HeroButton("Turn on") { webFilter.turnOn() } }
        }
    }

    @Composable
    private fun BasicAdultSection() {
        SettingsGroup {
            SwitchRow(
                icon = Icons.Default.VpnKey,
                title = "Web filter",
                summary = "Blocks adult sites and your blocked sites in every app and browser",
                checked = filterEnabled,
                onCheckedChange = { on -> if (on) webFilter.turnOn() else webFilter.turnOff() }
            )
            GroupDivider()
            dnsPicker.FilterRow(
                host = dnsHost,
                note = if (filterEnabled) "used in every app" else "used when the web filter is on"
            )
        }
        if (filterEnabled || filterStatus.stopped) {
            AlwaysOnStatus()
            BlockConnectionsWarning()
        }
        Reveal(filterEnabled) {
            InfoBanner(
                icon = Icons.Default.Info,
                title = "One VPN at a time",
                message = "The web filter is a VPN, and Android only allows one. Turning on another VPN app stops the filter."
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
                    summary = if (filterStatus.stopped) "Android couldn't restart the filter this time. Turn it back on above."
                    else "The filter comes back on after a restart.",
                    onClick = { openVpnSettings(this@ContentFilterActivity) }
                ) { StatusPill("ON", Tone.GOOD) }
            }
            alwaysOn == AlwaysOnVpn.UNKNOWN -> InfoBanner(
                icon = Icons.Default.RestartAlt,
                title = "Check Always-on VPN",
                message = "This setting restarts the filter with your phone. We can't tell if it's on right now, so please check.",
                actionLabel = "Show me how",
                onAction = { webFilter.explainAlwaysOn() }
            )
            else -> InfoBanner(
                icon = Icons.Default.RestartAlt,
                title = "Keep the filter on after a restart",
                message = if (filterStatus.stopped) "Turn on Always-on VPN and Android will restart the filter for you, after a restart or if it stops."
                else "Right now, the filter stops when the phone restarts. Turn on Always-on VPN to fix that.",
                tone = Tone.WARNING,
                actionLabel = "Show me how",
                onAction = { webFilter.explainAlwaysOn() }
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
                message = "An Android setting called Block connections without VPN is stopping everything from loading. " +
                        "Turn it off, but leave Always-on VPN on.",
                tone = Tone.CRITICAL,
                actionLabel = "Open VPN settings",
                onAction = { openVpnSettings(this) }
            )
        }
    }

    @Composable
    private fun StrictAdultSection() {
        SettingsGroup {
            dnsPicker.FilterRow(host = dnsHost, note = "locked on in every app")
        }
    }

    /** Sends search sites to their own "safe" servers. Needs the VPN; Strict uses Chrome's policies instead. */
    @Composable
    private fun SafeSearchSection() {
        SettingsGroup {
            SwitchRow(
                icon = Icons.AutoMirrored.Filled.ManageSearch,
                title = "Always use SafeSearch",
                summary = if (strict) "Locked on by Strict for Google and YouTube in Chrome."
                else "Hides explicit results on ${SafeSearch.SITES}. Yahoo Search is blocked, because it has no safe version we can use.",
                checked = strict || forceSafeSearch,
                enabled = !strict,
                onCheckedChange = { on -> if (on) updateSafeSearch(true) else confirmSafeSearchOff = true }
            )
        }
        when {
            strict -> Footnote("Other search sites and apps depend on your filter.")
            forceSafeSearch && !filterEnabled -> Footnote("Not on yet. Turn on the web filter above.")
            forceSafeSearch -> Footnote(
                "YouTube switches to Restricted Mode, which also hides comments and some ordinary videos. It won't catch everything. " +
                        "Give it a few minutes, then reopen your apps and tabs."
            )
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
                    !notificationAllowed -> "Turn on notifications for this app to see it."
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
        webFilter.Dialogs()
        dnsPicker.Dialogs()
        if (confirmSafeSearchOff) SafeSearchOffSheet()
        if (showMessageDialog) NotificationMessageSheet()
    }

    /** Needs the same approval as unblocking a site. */
    @Composable
    private fun SafeSearchOffSheet() {
        ApproveChangeSheet(
            title = "Turn off SafeSearch?",
            message = "Explicit results may show on ${SafeSearch.SITES}. Yahoo Search will work again.",
            confirmLabel = "Turn off",
            event = PartnerEvent.SAFE_SEARCH_TURNED_OFF,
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

    companion object {
        private const val MAX_MESSAGE_LENGTH = 150
    }
}
