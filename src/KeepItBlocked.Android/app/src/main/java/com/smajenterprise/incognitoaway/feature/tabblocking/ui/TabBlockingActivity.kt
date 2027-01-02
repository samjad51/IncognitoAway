package com.smajenterprise.incognitoaway.feature.tabblocking.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.HeroButton
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.StatusHero
import com.smajenterprise.incognitoaway.core.ui.components.StatusPill
import com.smajenterprise.incognitoaway.core.ui.components.SwitchRow
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.ui.components.label
import com.smajenterprise.incognitoaway.core.ui.components.openAccessibilitySettings
import com.smajenterprise.incognitoaway.core.ui.components.openNotificationAccessSettings
import com.smajenterprise.incognitoaway.core.ui.components.timeLabel
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.feature.activitylog.ui.LogViewActivity
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlockingStatus
import com.smajenterprise.incognitoaway.feature.appblocking.ui.AccessibilityAccessSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.ApproveChangeSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.BrowserCheck
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.BrowserChecks
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoCoverage
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.UnsupportedBrowser

class TabBlockingActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences

    private var hasNotificationAccess by mutableStateOf(true)
    private var monitoringEnabled by mutableStateOf(true)
    private var coverage by mutableStateOf<IncognitoCoverage?>(null)
    private var confirmAllowChrome by mutableStateOf(false)

    private var showNotificationDialog by mutableStateOf(false)

    private enum class OptionDialog { SCHEDULE, MESSAGE, LOGGING }
    private var optionDialog by mutableStateOf<OptionDialog?>(null)
    private val gate = ChangeGate()
    private var messageSummary by mutableStateOf("")

    /** The browser whose test is being explained, before it's opened. */
    private var testToStart by mutableStateOf<BrowserCheck?>(null)
    /** The user came back from a test and no incognito tab was detected. */
    private var testToFinish by mutableStateOf<BrowserCheck?>(null)
    private var loggingMode by mutableStateOf(ActivityLoggingMode.ALWAYS)
    private var loggingSummary by mutableStateOf("")

    /** Tab blocking can't help in these, so the only cover is blocking the whole app. */
    private var unsupported by mutableStateOf(emptyList<UnsupportedBrowser>())
    private var blockedApps by mutableStateOf(emptySet<String>())
    private var appBlockingOn by mutableStateOf(false)
    private var showAccessibilityDialog by mutableStateOf(false)

    private val messagePermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        refresh()
        showMessage(
            if (granted) "Closed tab message is on"
            else "To see the message, allow notifications for this app",
            long = !granted
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)

        setContent {
            IncognitoAwayTheme {
                AppScaffold(
                    activity = this,
                    title = "Incognito tabs",
                    snackbarHostState = snackbarHostState
                ) {
                    TabBlockingScreen()
                }
                Dialogs()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        testToFinish = prefConfig.incognitoTestBrowser?.let { pkg -> coverage?.browsers?.find { it.packageName == pkg } }
        if (intent.getBooleanExtra(EXTRA_START_TEST, false)) {
            intent.removeExtra(EXTRA_START_TEST)
            if (testToFinish == null) testToStart = nextToTest()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun nextToTest(): BrowserCheck? = coverage?.browsers?.find { it.status == BrowserCheck.Status.UNCONFIRMED }

    private fun refresh() {
        prefConfig = AppPreferences(applicationContext)
        hasNotificationAccess = prefConfig.checkAppHasNotificationAccess(applicationContext)
        monitoringEnabled = prefConfig.monitoringEnabled()
        coverage = IncognitoCoverage.from(applicationContext)
        loggingMode = prefConfig.activityLoggingMode
        loggingSummary = activityHistorySummary(prefConfig)
        unsupported = BrowserChecks.unsupported(applicationContext)
        blockedApps = prefConfig.blockedApps
        appBlockingOn = DeviceOwnerManager(applicationContext).isDeviceOwner() ||
                AppBlocking.status(applicationContext, prefConfig) == AppBlockingStatus.ON
        messageSummary = when {
            !prefConfig.closedTabMessageEnabled -> "Off"
            !ClosedTabMessage.canBeShown(this) -> "Turn on notifications for this app to see it."
            else -> "\"${prefConfig.closedTabMessage}\"" + if (prefConfig.closedTabVibrate) " · vibrates" else ""
        }
    }

    // ---- Actions ----

    private fun startTest(browser: BrowserCheck) {
        val open = packageManager.getLaunchIntentForPackage(browser.packageName)
        if (open == null) {
            showMessage("Couldn't open ${browser.name}")
            return
        }
        prefConfig.incognitoTestBrowser = browser.packageName
        startActivity(open)
        // A toast stays visible over the browser, unlike a snackbar.
        Toast.makeText(
            applicationContext,
            "Open an incognito tab, then come back to ${AppConstants.APP_NAME}",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun finishTest(browser: BrowserCheck, tabOpened: Boolean) {
        testToFinish = null
        // A tab may have been detected while the question was on screen.
        if (prefConfig.incognitoTestBrowser == browser.packageName) {
            prefConfig.incognitoTestBrowser = null
            if (tabOpened) prefConfig.failedIncognitoTests = prefConfig.failedIncognitoTests + browser.packageName
        }
        refresh()
    }

    private fun setMonitoring(on: Boolean) {
        if (on) saveMonitoring(true)
        else gate.weaken("Turn off tab blocking?", "Incognito tabs will stay open.", "Turn off", PartnerEvent.TAB_BLOCKING_TURNED_OFF) { saveMonitoring(false) }
    }

    private fun saveMonitoring(on: Boolean) {
        prefConfig.setMonitoringEnabled(on)
        refresh()
        showMessage(if (on) "Tab blocking is on" else "Tab blocking is off")
    }

    private fun onScheduleChosen(enabled: Boolean, schedule: BlockingSchedule) {
        if (!BlockingSchedule.reducesHours(prefConfig.activeSchedule, if (enabled) schedule else null)) saveSchedule(enabled, schedule)
        else gate.weaken("Block for fewer hours?", "Incognito tabs will only be closed from ${schedule.label(this)}.", "Change hours", PartnerEvent.TAB_BLOCKING_HOURS_REDUCED) { saveSchedule(enabled, schedule) }
    }

    private fun onLoggingChosen(mode: ActivityLoggingMode) {
        gate.changeActivityHistory(prefConfig, mode, ::refresh)
    }

    private fun blockBrowser(browser: UnsupportedBrowser) {
        val failed = DeviceOwnerManager(applicationContext).setAppsBlocked(listOf(browser.packageName), true)
        refresh()
        when {
            failed.isNotEmpty() -> showMessage("${browser.name} can't be blocked, because it's a critical app for the device.")
            appBlockingOn -> showMessage("${browser.name} is blocked")
            else -> showAccessibilityDialog = true
        }
    }

    private fun saveSchedule(enabled: Boolean, schedule: BlockingSchedule) {
        prefConfig.scheduleEnabled = enabled
        if (enabled) prefConfig.schedule = schedule
        refresh()
        showMessage(if (enabled) "Blocking from ${schedule.label(this)}" else "Blocking all day")
    }

    private fun saveMessage(enabled: Boolean, message: String, vibrate: Boolean) {
        prefConfig.closedTabMessageEnabled = enabled
        if (enabled) {
            prefConfig.closedTabMessage = message
            prefConfig.closedTabVibrate = vibrate
        }
        refresh()
        if (enabled && !ClosedTabMessage.canBeShown(this) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            messagePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            showMessage(if (enabled) "Closed tab message is on" else "Closed tab message is off")
        }
    }

    private fun setChromeIncognitoAllowed(allowed: Boolean) {
        if (DeviceOwnerManager(applicationContext).setChromeIncognitoAllowed(allowed)) {
            showMessage(
                if (allowed) "Incognito allowed in Chrome. Close and reopen Chrome to see it."
                else "Incognito turned off in Chrome. Close and reopen Chrome to apply.",
                long = true
            )
        } else {
            showMessage("Couldn't update Chrome's settings. Please try again.")
        }
        refresh()
    }

    // ---- UI ----

    @Composable
    private fun TabBlockingScreen() {
        val cov = coverage
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            // At Strict, Chrome is handled by its own policy and tab blocking covers the other browsers.
            val strict = cov != null && cov.isDeviceOwner && (cov.chromeLocked || cov.chromeAllowed)
            if (strict) StrictHero(cov!!) else BasicHero()

            cov?.silencedBrowsers?.forEach { browser ->
                val (title, message) = cov.silencedIssue(browser)
                InfoBanner(
                    icon = Icons.Default.NotificationsActive,
                    title = title,
                    message = message,
                    tone = cov.gapTone,
                    actionLabel = "Fix now",
                    onAction = { openBrowserNotificationSettings(this@TabBlockingActivity, browser.packageName) }
                )
            }

            SectionHeader("Block incognito in")
            SettingsGroup {
                if (strict) {
                    SwitchRow(
                        icon = Icons.Default.Public,
                        title = "Chrome",
                        summary = if (cov!!.chromeAllowed) "Allowed. Incognito tabs stay open."
                        else "Blocked. Incognito is removed from Chrome's menu.",
                        checked = !cov.chromeAllowed,
                        onCheckedChange = { block -> if (block) setChromeIncognitoAllowed(false) else confirmAllowChrome = true }
                    )
                    GroupDivider()
                    SwitchRow(
                        icon = Icons.Default.Block,
                        title = "Other browsers",
                        summary = when {
                            !hasNotificationAccess -> "Needs notification access"
                            !monitoringEnabled -> "Off. Works in Edge, Brave and some other browsers."
                            cov?.silencedNames != null -> "Not working in ${cov.silencedNames}. Incognito tabs there stay open."
                            else -> "On${hours()}. Closes incognito tabs in Edge, Brave and some other browsers."
                        },
                        checked = monitoringEnabled && hasNotificationAccess,
                        onCheckedChange = { on -> if (on && !hasNotificationAccess) showNotificationDialog = true else setMonitoring(on) }
                    )
                } else {
                    SwitchRow(
                        icon = Icons.Default.Block,
                        title = "All supported browsers",
                        summary = when {
                            !hasNotificationAccess -> "Needs notification access"
                            !monitoringEnabled -> "Off. Works in Chrome, Edge, Brave and some other browsers."
                            cov?.silencedNames != null -> "Not working in ${cov.silencedNames}. Incognito tabs there stay open."
                            else -> "On${hours()}. Closes incognito tabs in Chrome, Edge, Brave and some other browsers."
                        },
                        checked = monitoringEnabled && hasNotificationAccess,
                        onCheckedChange = { on -> if (on && !hasNotificationAccess) showNotificationDialog = true else setMonitoring(on) }
                    )
                }
            }
            if (strict) {
                Text(
                    "Strict protection controls Chrome. " +
                            "Adult sites are blocked in every browser, incognito or not.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.lg)
                )
            }

            if (cov != null && cov.browsers.isNotEmpty()) {
                SectionHeader("Check it's working")
                SettingsGroup {
                    cov.browsers.forEachIndexed { i, browser ->
                        if (i > 0) GroupDivider()
                        BrowserRow(browser)
                    }
                }
                Text(
                    "If you change a browser's notification settings, test it again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.lg)
                )
            }

            if (unsupported.isNotEmpty()) {
                SectionHeader("Not supported")
                SettingsGroup {
                    unsupported.forEachIndexed { i, browser ->
                        if (i > 0) GroupDivider()
                        UnsupportedRow(browser)
                    }
                }
                Text(
                    "Private tabs can't be closed in these browsers. Block them to stop them being used at all.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.lg)
                )
            }

            SectionHeader("Options")
            SettingsGroup {
                SettingsRow(
                    icon = Icons.Default.Schedule,
                    title = "Scheduled hours",
                    summary = (cov?.schedule?.let { "Blocking from ${it.label(this@TabBlockingActivity)}" } ?: "Blocking all day") +
                            if (strict && cov?.schedule != null) ". Chrome isn't affected." else "",
                    onClick = { optionDialog = OptionDialog.SCHEDULE }
                )
                GroupDivider()
                SettingsRow(
                    icon = Icons.Default.ChatBubbleOutline,
                    title = "Closed tab message",
                    summary = messageSummary,
                    onClick = { optionDialog = OptionDialog.MESSAGE }
                )
            }

            SectionHeader("Activity")
            SettingsGroup {
                SettingsRow(
                    icon = Icons.Default.Assignment,
                    title = "Activity history",
                    summary = loggingSummary,
                    onClick = { optionDialog = OptionDialog.LOGGING }
                )
                GroupDivider()
                SettingsRow(
                    icon = Icons.Default.History,
                    title = "View activity",
                    onClick = { startActivity(Intent(this@TabBlockingActivity, LogViewActivity::class.java)) }
                )
            }
        }
    }

    @Composable
    private fun BrowserRow(browser: BrowserCheck) {
        val (summary, pill, tone) = when (browser.status) {
            BrowserCheck.Status.NOTIFICATIONS_OFF -> Triple("Notifications are off", "OFF", Tone.CRITICAL)
            BrowserCheck.Status.NOT_DETECTED -> Triple("The last test failed. Tap to test again.", "FAILED", Tone.CRITICAL)
            BrowserCheck.Status.UNCONFIRMED -> Triple("Not tested yet. Tap to test.", "TEST", Tone.WARNING)
            BrowserCheck.Status.CONFIRMED -> Triple(
                "Last worked ${DateUtils.getRelativeTimeSpanString(browser.lastDetectedAt)}. Tap to test again.", "WORKING", Tone.GOOD
            )
        }
        SettingsRow(
            icon = Icons.Default.Public,
            title = browser.name,
            summary = summary,
            onClick = {
                if (browser.status == BrowserCheck.Status.NOTIFICATIONS_OFF) openBrowserNotificationSettings(this, browser.packageName)
                else testToStart = browser
            }
        ) { StatusPill(pill, tone) }
    }

    @Composable
    private fun UnsupportedRow(browser: UnsupportedBrowser) {
        val chosen = browser.packageName in blockedApps
        SettingsRow(
            icon = Icons.Default.Public,
            title = browser.name,
            summary = when {
                !chosen -> "Private tabs stay open"
                appBlockingOn -> "Can't be used. Unblock it on the Block list screen."
                else -> "Not blocked yet. App blocking is off."
            }
        ) {
            when {
                !chosen -> TextButton(onClick = { blockBrowser(browser) }) { Text("Block this browser") }
                appBlockingOn -> StatusPill("BLOCKED", Tone.GOOD)
                else -> TextButton(onClick = { showAccessibilityDialog = true }) { Text("Turn on") }
            }
        }
    }

    /** " from 21:00 to 07:00", or nothing when blocking all day. */
    private fun hours(): String = coverage?.schedule?.let { " from ${it.label(this)}" } ?: ""

    /** Hero for Basic, where tab blocking is the only incognito protection. */
    @Composable
    private fun BasicHero() {
        when {
            !hasNotificationAccess -> StatusHero(
                icon = Icons.Default.NotificationsActive,
                eyebrow = "Incognito blocking",
                title = "Needs notification access",
                description = "Incognito tabs can't be closed until you allow this.",
                tone = Tone.CRITICAL
            ) { HeroButton("Allow access") { showNotificationDialog = true } }
            !monitoringEnabled -> StatusHero(
                icon = Icons.Default.Block,
                eyebrow = "Incognito blocking",
                title = "Off",
                description = "Incognito tabs aren't being closed.",
                tone = Tone.WARNING
            ) { HeroButton("Turn on") { setMonitoring(true) } }
            coverage?.silencedNames != null -> StatusHero(
                icon = Icons.Default.NotificationsActive,
                eyebrow = "Incognito blocking",
                title = "Not working in ${coverage?.silencedNames}",
                description = "Incognito tabs there stay open. Other supported browsers are still covered${hours()}.",
                tone = Tone.CRITICAL
            )
            coverage?.pausedBySchedule == true -> StatusHero(
                icon = Icons.Default.Schedule,
                eyebrow = "Incognito blocking",
                title = "Paused until ${timeLabel(this, coverage!!.schedule!!.start)}",
                description = "Incognito tabs can be used until then.",
                tone = Tone.NEUTRAL
            )
            coverage?.unconfirmedNames != null -> StatusHero(
                icon = Icons.Default.Block,
                eyebrow = "Incognito blocking",
                title = "On, but not tested",
                description = "Run a quick test to check that incognito tabs are closed in ${coverage?.unconfirmedNames}.",
                tone = Tone.WARNING
            ) {
                HeroButton("Test now") { testToStart = nextToTest() }
            }
            else -> StatusHero(
                icon = Icons.Default.CheckCircle,
                eyebrow = "Incognito blocking",
                title = "Blocking incognito tabs",
                description = "Incognito tabs are closed as soon as they're opened" +
                        (coverage?.schedule?.let { ", until ${timeLabel(this, it.end)}" } ?: "") + ".",
                tone = Tone.GOOD
            )
        }
    }

    /** Hero for Strict: sums up Chrome (policy) and other browsers (tab blocking) in one sentence. */
    @Composable
    private fun StrictHero(cov: IncognitoCoverage) {
        val othersBlocked = cov.tabBlockingWorking
        val othersGap = when {
            !hasNotificationAccess -> "Other browsers need notification access."
            !monitoringEnabled -> "Other browsers are switched off below."
            else -> null
        }
        val fix: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = when {
            !hasNotificationAccess -> { { HeroButton("Allow access") { showNotificationDialog = true } } }
            !monitoringEnabled -> { { HeroButton("Turn on") { setMonitoring(true) } } }
            else -> null
        }
        val (title, description, tone) = when {
            othersBlocked && cov.silencedNames != null -> Triple(
                "Not working in ${cov.silencedNames}",
                (if (cov.chromeAllowed) "You've allowed incognito in Chrome." else "Incognito is removed from Chrome.") +
                        " Incognito tabs in ${cov.silencedNames} stay open.",
                Tone.WARNING
            )
            othersBlocked && cov.unconfirmedNames != null -> Triple(
                "Not tested in ${cov.unconfirmedNames}",
                (if (cov.chromeAllowed) "You've allowed incognito in Chrome." else "Incognito is removed from Chrome.") +
                        " Test ${cov.unconfirmedNames} below to check that incognito tabs are closed.",
                Tone.WARNING
            )
            !cov.chromeAllowed && othersBlocked -> Triple("Blocking in all browsers", "Incognito is removed from Chrome and closed in other browsers.", Tone.GOOD)
            !cov.chromeAllowed -> Triple("Blocking in Chrome only", "Incognito is removed from Chrome. $othersGap", Tone.WARNING)
            othersBlocked -> Triple("Allowed in Chrome", "You've allowed incognito in Chrome. It's still closed in other browsers.", Tone.GOOD)
            else -> Triple("Not blocking", "You've allowed incognito in Chrome. $othersGap", Tone.WARNING)
        }
        val scheduleNote = cov.schedule?.takeIf { othersBlocked }?.let {
            " Other browsers are only covered from ${it.label(this)}" + if (cov.pausedBySchedule) ", so incognito works in them now." else "."
        } ?: ""
        StatusHero(if (tone == Tone.GOOD) Icons.Default.Lock else Icons.Default.Warning, "Incognito blocking · Strict", title, description + scheduleNote, tone, action = fix)
    }

    @Composable
    private fun Dialogs() {
        val close = { optionDialog = null }
        when (optionDialog) {
            OptionDialog.SCHEDULE -> ScheduleSheet(
                enabled = prefConfig.scheduleEnabled,
                schedule = prefConfig.schedule ?: BlockingSchedule.DEFAULT,
                onSave = { on, schedule -> close(); onScheduleChosen(on, schedule) },
                onDismiss = close
            )
            OptionDialog.MESSAGE -> ClosedTabMessageSheet(
                enabled = prefConfig.closedTabMessageEnabled,
                message = prefConfig.closedTabMessage,
                vibrate = prefConfig.closedTabVibrate,
                onSave = { on, message, vibrate -> close(); saveMessage(on, message, vibrate) },
                onDismiss = close
            )
            OptionDialog.LOGGING -> ActivityLoggingSheet(
                mode = loggingMode,
                onSave = { mode -> close(); onLoggingChosen(mode) },
                onDismiss = close
            )
            null -> Unit
        }
        gate.Dialog()
        testToStart?.let { browser ->
            ConfirmSheet(
                title = "Test ${browser.name}",
                message = "1. Tap Open ${browser.name} below.\n" +
                        "2. Open a new incognito (private) tab.\n" +
                        "3. Come back to this app.\n\n" +
                        if (coverage?.pausedBySchedule == true) "The tab will stay open because it's outside your scheduled hours, but the test still works."
                        else "The tab should close by itself.",
                confirmLabel = "Open ${browser.name}",
                onConfirm = { testToStart = null; startTest(browser) },
                onDismiss = { testToStart = null }
            )
        }
        testToFinish?.let { browser ->
            ConfirmSheet(
                title = "The test didn't find a tab",
                message = "Did you open an incognito tab in ${browser.name}?\n\n" +
                        "If you did, its incognito notifications are probably off. Tap Fix now on the next screen.",
                confirmLabel = "Yes, I did",
                dismissLabel = "No",
                onConfirm = { finishTest(browser, tabOpened = true) },
                onDismiss = { finishTest(browser, tabOpened = false) }
            )
        }
        if (showNotificationDialog) {
            NotificationAccessSheet(
                onContinue = { showNotificationDialog = false; openNotificationAccessSettings(this) },
                onDismiss = { showNotificationDialog = false },
                coverage = coverage
            )
        }
        if (showAccessibilityDialog) {
            AccessibilityAccessSheet(
                onAgree = { showAccessibilityDialog = false; openAccessibilitySettings(this) },
                onDismiss = { showAccessibilityDialog = false }
            )
        }
        if (confirmAllowChrome) {
            ApproveChangeSheet(
                title = "Allow incognito in Chrome?",
                message = "Incognito tabs in Chrome will stay open. Adult sites are still blocked in them, and SafeSearch stays on.",
                confirmLabel = "Allow",
                event = PartnerEvent.CHROME_INCOGNITO_ALLOWED,
                onApproved = { confirmAllowChrome = false; setChromeIncognitoAllowed(true) },
                onDismiss = { confirmAllowChrome = false }
            )
        }
    }

    companion object {
        /** Opens the sheet that starts the next browser test. */
        const val EXTRA_START_TEST = "StartTest"
    }
}
