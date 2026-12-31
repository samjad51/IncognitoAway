package com.smajenterprise.incognitoaway.feature.protection.ui

import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.app.navigation.TopLevelDestination
import com.smajenterprise.incognitoaway.app.navigation.openTab
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.core.model.DnsProvider
import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.core.model.ProtectionLevel
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.IconBadge
import com.smajenterprise.incognitoaway.core.ui.components.Links
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.StatusDot
import com.smajenterprise.incognitoaway.core.ui.components.StatusPill
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.ui.components.colors
import com.smajenterprise.incognitoaway.core.ui.components.openNotificationAccessSettings
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.feature.changelock.ui.ApproveChangeSheet
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.protection.domain.StrictResult
import com.smajenterprise.incognitoaway.feature.protection.domain.StrictStatus
import com.smajenterprise.incognitoaway.feature.settings.ui.SettingsActivity
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoCoverage
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.NotificationAccessSheet

class ProtectionLevelActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences
    private lateinit var deviceOwnerManager: DeviceOwnerManager

    private var currentLevel by mutableStateOf(ProtectionLevel.BASIC)
    private var isDeviceOwner by mutableStateOf(false)
    private var strictStatus by mutableStateOf<StrictStatus?>(null)
    private var showStrictSection by mutableStateOf(false)
    private var busyMessage by mutableStateOf<String?>(null)

    // Dialog state
    private var releaseTarget by mutableStateOf<ProtectionLevel?>(null)
    private var showPasswordRequired by mutableStateOf(false)
    private var applyErrors by mutableStateOf<StrictResult?>(null)
    private var showNotificationDialog by mutableStateOf(false)
    private var dnsHost by mutableStateOf(DnsProvider.DEFAULT.host!!)
    private val dnsPicker = DnsFilterPicker(this) { refresh() }
    private var showStrictConfirm by mutableStateOf(false)
    private var coverage by mutableStateOf<IncognitoCoverage?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)
        deviceOwnerManager = DeviceOwnerManager(applicationContext)
        refresh()

        setContent {
            IncognitoAwayTheme {
                AppScaffold(activity = this, title = "Protection level", snackbarHostState = snackbarHostState) {
                    ProtectionLevelScreen()
                }
                Dialogs()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        prefConfig = AppPreferences(applicationContext)
        currentLevel = prefConfig.protectionLevel
        dnsHost = prefConfig.dnsFilterHost
        coverage = IncognitoCoverage.from(applicationContext)
        isDeviceOwner = deviceOwnerManager.isDeviceOwner()
        strictStatus = if (isDeviceOwner) deviceOwnerManager.getStrictStatus() else null
        if (currentLevel == ProtectionLevel.STRICT || isDeviceOwner) showStrictSection = true
    }

    // ---- Level changes ----

    private fun onLevelSelected(level: ProtectionLevel) {
        if (busyMessage != null) return
        if (level == currentLevel && level != ProtectionLevel.STRICT) return
        if (level != ProtectionLevel.STRICT && isDeviceOwner) {
            releaseTarget = level
            return
        }
        when (level) {
            ProtectionLevel.BASIC -> enableBasic()
            ProtectionLevel.STRICT -> startStrictFlow()
        }
    }

    /** Basic keeps whatever web filter choice the user has made on the Filters screen. */
    private fun enableBasic(afterStrict: Boolean = false) {
        prefConfig.setMonitoringEnabled(true)
        prefConfig.protectionLevel = ProtectionLevel.BASIC
        showStrictSection = false
        refresh()
        showMessage(
            if (afterStrict && !prefConfig.contentFilterEnabled)
                "Strict removed. To keep blocking adult sites and your blocked sites, turn on the web filter on the Websites screen."
            else "Protection level set to Basic",
            long = afterStrict
        )
        promptForNotificationAccessIfNeeded()
    }

    private fun startStrictFlow() {
        if (!DeviceOwnerManager.isStrictSupported()) {
            showMessage("Strict protection needs Android 10 or later")
            return
        }
        if (!prefConfig.appPasswordExists()) {
            showPasswordRequired = true
            return
        }
        showStrictSection = true
        if (!isDeviceOwner) return
        // Upgrading from Basic: explain what changes first. Re-applying needs no confirmation.
        if (currentLevel != ProtectionLevel.STRICT) showStrictConfirm = true else applyStrict()
    }

    private fun applyStrict() {
        busyMessage = "Applying Strict protection…"
        Thread {
            val result = deviceOwnerManager.applyStrictPolicies()
            runOnUiThread {
                busyMessage = null
                if (result.success) {
                    prefConfig.setMonitoringEnabled(true)
                    prefConfig.protectionLevel = ProtectionLevel.STRICT
                    showMessage("Strict protection is on. Reopen Chrome to apply its settings.", long = true)
                } else {
                    applyErrors = result
                }
                refresh()
                if (result.success) promptForNotificationAccessIfNeeded()
            }
        }.start()
    }

    private fun releaseDevice() {
        busyMessage = "Removing Strict protection…"
        Thread {
            val released = deviceOwnerManager.releaseDevice()
            runOnUiThread {
                busyMessage = null
                refresh()
                if (!released) {
                    showMessage("Couldn't remove Strict protection. Please try again.")
                    return@runOnUiThread
                }
                prefConfig.protectionLevel = ProtectionLevel.BASIC
                currentLevel = ProtectionLevel.BASIC
                enableBasic(afterStrict = true)
            }
        }.start()
    }

    private fun promptForNotificationAccessIfNeeded() {
        if (!prefConfig.checkAppHasNotificationAccess(applicationContext)) showNotificationDialog = true
    }

    private fun emailErrors(result: StrictResult) {
        val body = "\n\n---\n${AppConstants.APP_NAME} ${AppConstants.APP_VERSION}, Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}\n" +
                (result.problems + result.details).joinToString("\n")
        if (!Links.emailDeveloper(this, "Strict protection: ${AppConstants.APP_NAME}", body)) showMessage("No email app found")
    }

    // ---- UI ----

    @Composable
    private fun ProtectionLevelScreen() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Text(
                "Choose how hard protection should be to turn off.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BusyBar()

            ProtectionLevel.entries.forEach { level ->
                val supported = level != ProtectionLevel.STRICT || DeviceOwnerManager.isStrictSupported()
                LevelOption(level, selected = level == currentLevel, enabled = supported && busyMessage == null) {
                    onLevelSelected(level)
                }
            }

            if (showStrictSection && DeviceOwnerManager.isStrictSupported()) {
                SectionHeader("Strict protection")
                DnsFilterGroup()
                if (isDeviceOwner) StrictStatusCard() else StrictSetupCard()
            }
        }
    }

    @Composable
    private fun LevelOption(level: ProtectionLevel, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled || selected) 1f else 0.5f),
            shape = MaterialTheme.shapes.large,
            border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
            colors = CardDefaults.cardColors(
                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Row(
                modifier = Modifier
                    .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                    .padding(Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                RadioButton(selected = selected, onClick = null, enabled = enabled)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text(level.title, style = MaterialTheme.typography.titleMedium)
                        if (selected) StatusPill("Current", Tone.NEUTRAL)
                    }
                    Text(level.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (level == ProtectionLevel.STRICT && !DeviceOwnerManager.isStrictSupported()) "Needs Android 10 or later"
                        else level.requirements,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    @Composable
    private fun BusyBar() {
        val message = busyMessage ?: return
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    @Composable
    private fun DnsFilterGroup() {
        SettingsGroup {
            dnsPicker.FilterRow(
                host = dnsHost,
                note = if (isDeviceOwner) "locked on this phone" else "will be locked on this phone",
                enabled = busyMessage == null
            )
        }
    }

    @Composable
    private fun StrictSetupCard() {
        SettingsGroup {
            Column(modifier = Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    IconBadge(Icons.Default.Usb)
                    Column {
                        Text("One-time setup from a computer", style = MaterialTheme.typography.titleMedium)
                        Text("You'll need a USB cable. Allow extra time to back up your phone.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    "Open our step-by-step guide on the computer:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
                    SelectionContainer(modifier = Modifier.padding(Spacing.md)) {
                        Text(StrictFeature.SETUP_GUIDE_WEBSITE.removePrefix("https://"), style = MaterialTheme.typography.titleMedium)
                    }
                }
                OutlinedButton(
                    onClick = { if (!Links.open(this@ProtectionLevelActivity, StrictFeature.SETUP_GUIDE_WEBSITE)) showMessage("No browser found") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open the guide on this phone") }
                Text("When you've finished, come back here and tap Check again.", style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = {
                        refresh()
                        if (isDeviceOwner) startStrictFlow() else showMessage("Not set up yet. Finish the setup guide on your computer first.")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Check again") }
            }
        }
    }

    @Composable
    private fun StrictStatusCard() {
        val status = strictStatus
        SettingsGroup {
            Column(modifier = Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                StatusLine("Computer setup", status?.isDeviceOwner == true)
                StatusLine("Adult sites blocked", status?.privateDnsSet == true)
                StatusLine("Filter locked", status?.dnsSettingsLocked == true)
                StatusLine("VPN changes blocked", status?.vpnSettingsLocked == true)
                if (status?.chromeIncognitoAllowed == true) {
                    StatusLine("Chrome incognito", status.chromeIncognitoAsChosen, okLabel = "Allowed", okTone = Tone.NEUTRAL)
                } else {
                    StatusLine("Chrome incognito turned off", status?.chromeIncognitoDisabled == true)
                }
                StatusLine("SafeSearch in Chrome", status?.chromeSafeSearchForced == true)
                StatusLine("App can't be uninstalled", status?.uninstallBlocked == true)
                coverage?.let { cov ->
                    StatusLine(
                        "Tab blocking for other browsers",
                        cov.tabBlockingWorking && cov.silencedBrowsers.isEmpty(),
                        badTone = Tone.WARNING,
                        badLabel = when {
                            !cov.hasNotificationAccess -> "Needs access"
                            !cov.tabBlockingOn -> "Off"
                            else -> "Partly"
                        },
                        onClick = when {
                            !cov.hasNotificationAccess -> { { showNotificationDialog = true } }
                            !cov.tabBlockingOn || cov.silencedBrowsers.isNotEmpty() -> { { openTab(this@ProtectionLevelActivity, TopLevelDestination.BLOCKING) } }
                            else -> null
                        }
                    )
                }
                Text(
                    "Close and reopen Chrome after applying so it picks up the new settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = ::startStrictFlow, enabled = busyMessage == null, modifier = Modifier.fillMaxWidth()) {
                    Text(if (status?.allApplied == true) "Re-apply Strict protection" else "Apply Strict protection")
                }
                OutlinedButton(
                    onClick = { releaseTarget = ProtectionLevel.BASIC },
                    enabled = busyMessage == null,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Remove Strict protection", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    @Composable
    private fun StatusLine(
        label: String,
        ok: Boolean,
        okLabel: String = "On",
        okTone: Tone = Tone.GOOD,
        badLabel: String = "Off",
        badTone: Tone = Tone.CRITICAL,
        onClick: (() -> Unit)? = null
    ) {
        val tone = if (ok) okTone else badTone
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
        ) {
            StatusDot(tone)
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                if (ok) okLabel else badLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (tone == Tone.NEUTRAL) MaterialTheme.colorScheme.onSurfaceVariant else tone.colors().accent
            )
        }
    }

    @Composable
    private fun Dialogs() {
        releaseTarget?.let { _ ->
            val appCount = prefConfig.blockedApps.size
            ApproveChangeSheet(
                title = "Remove Strict protection?",
                message = "Your phone goes back to Basic protection, and this app can be uninstalled.\n\n" +
                        "• Incognito comes back in Chrome, but tab blocking will close the tabs.\n" +
                        (if (appCount > 0) "• Your $appCount blocked app${if (appCount == 1) "" else "s"} can be opened again, unless app blocking is on.\n" else "") +
                        "• Adult sites and your blocked sites can be opened until you turn on the web filter.\n\n" +
                        "To use Strict again, you'll need to repeat the computer setup.",
                confirmLabel = "Remove",
                event = PartnerEvent.STRICT_REMOVED,
                destructive = true,
                onApproved = { releaseTarget = null; releaseDevice() },
                onDismiss = { releaseTarget = null }
            )
        }
        if (showPasswordRequired) {
            ConfirmSheet(
                title = "Set a password first",
                message = "Strict protection needs an app password, so no one else can open the app and remove it.",
                confirmLabel = "Set password",
                onConfirm = {
                    showPasswordRequired = false
                    startActivity(SettingsActivity.setPasswordIntent(this))
                },
                onDismiss = { showPasswordRequired = false }
            )
        }
        applyErrors?.let { result ->
            AppSheet(
                title = "Some protections aren't on",
                confirmLabel = "Try again",
                onConfirm = { applyErrors = null; applyStrict() },
                onDismiss = { applyErrors = null },
                dismissLabel = "Close"
            ) {
                Text(result.problems.joinToString("\n") { "• $it" }, style = MaterialTheme.typography.bodyMedium)
                Text("If it keeps happening, email us. The email includes technical details that help us fix it.", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { emailErrors(result) }) { Text("Email us") }
            }
        }
        dnsPicker.Dialogs()
        if (showStrictConfirm) {
            val changes = buildList {
                add("• Adult sites are blocked on Wi-Fi and mobile data, and this is locked on")
                if (prefConfig.customBlockedSites.isNotEmpty()) add("• Your blocked sites are blocked in Chrome only")
                MediaBlock.names(prefConfig.blockedMedia)?.let { add("• Pictures and videos on $it are no longer hidden") }
                add("• Incognito is removed from Chrome")
                add("• Incognito tabs are still closed in other supported browsers" +
                        if (coverage?.hasNotificationAccess == false) ", once you allow notification access" else "")
                add("• SafeSearch is always on in Chrome" + if (prefConfig.forceSafeSearch) ", but no longer in other browsers and apps" else "")
                add("• Blocked apps can't be opened at all")
                add("• Other VPNs can't be set up, and ${AppConstants.APP_NAME} can't be uninstalled")
            }
            ConfirmSheet(
                title = "Turn on Strict protection?",
                message = changes.joinToString("\n") + "\n\nYou can undo all of this with " + when (prefConfig.changeMethod) {
                    ChangeMethod.PASSWORD -> "your app password."
                    ChangeMethod.DELAY -> "an unlock code."
                    ChangeMethod.PARTNER -> "a code sent to ${prefConfig.accountabilityPartner}. If that address is wrong, the only other way is a factory reset."
                },
                confirmLabel = "Turn on Strict",
                onConfirm = { showStrictConfirm = false; applyStrict() },
                onDismiss = { showStrictConfirm = false }
            )
        }
        if (showNotificationDialog) {
            NotificationAccessSheet(
                onContinue = { showNotificationDialog = false; openNotificationAccessSettings(this) },
                onDismiss = { showNotificationDialog = false },
                coverage = coverage
            )
        }
    }
}
