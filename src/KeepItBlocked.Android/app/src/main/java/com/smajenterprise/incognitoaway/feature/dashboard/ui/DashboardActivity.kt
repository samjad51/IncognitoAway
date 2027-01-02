package com.smajenterprise.incognitoaway.feature.dashboard.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.app.navigation.TopLevelDestination
import com.smajenterprise.incognitoaway.app.navigation.openTab
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.model.DnsProvider
import com.smajenterprise.incognitoaway.core.model.ProtectionLevel
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.HeroButton
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.StatusHero
import com.smajenterprise.incognitoaway.core.ui.components.StatusMark
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.ui.components.colors
import com.smajenterprise.incognitoaway.core.ui.components.label
import com.smajenterprise.incognitoaway.core.ui.components.openAccessibilitySettings
import com.smajenterprise.incognitoaway.core.ui.components.openAppNotificationSettings
import com.smajenterprise.incognitoaway.core.ui.components.openNotificationAccessSettings
import com.smajenterprise.incognitoaway.core.ui.components.timeLabel
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.feature.activitylog.ui.LogViewActivity
import com.smajenterprise.incognitoaway.feature.activityweb.service.ActivitySyncWorker
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlockingStatus
import com.smajenterprise.incognitoaway.feature.appblocking.service.AppBlockService
import com.smajenterprise.incognitoaway.feature.appblocking.ui.AccessibilityAccessSheet
import com.smajenterprise.incognitoaway.feature.blocklist.domain.BlockList
import com.smajenterprise.incognitoaway.feature.blocklist.domain.Blocks
import com.smajenterprise.incognitoaway.feature.dashboard.domain.HomeStage
import com.smajenterprise.incognitoaway.feature.dashboard.domain.SetupSteps
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionHealth
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import com.smajenterprise.incognitoaway.feature.health.ui.BatterySheet
import com.smajenterprise.incognitoaway.feature.health.ui.openBatterySettings
import com.smajenterprise.incognitoaway.feature.lock.ui.LockActivity
import com.smajenterprise.incognitoaway.feature.partneralerts.service.PartnerSyncWorker
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.protection.ui.StrictFeature
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoCoverage
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.NotificationAccessSheet
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.TabBlockingActivity
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.openBrowserNotificationSettings
import com.smajenterprise.incognitoaway.feature.uninstallprotection.domain.UninstallProtection
import com.smajenterprise.incognitoaway.feature.uninstallprotection.domain.UninstallProtectionStatus
import com.smajenterprise.incognitoaway.feature.webfilter.domain.AlwaysOnVpn
import com.smajenterprise.incognitoaway.feature.webfilter.domain.WebFilterStatus
import com.smajenterprise.incognitoaway.feature.webfilter.service.ContentFilterVpnService
import com.smajenterprise.incognitoaway.feature.webfilter.ui.ContentFilterActivity
import com.smajenterprise.incognitoaway.feature.webfilter.ui.WebFilterSwitch
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class DashboardActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences

    /** Something the user should do, with a one-tap fix. Neutral ones are only suggestions. */
    private data class Issue(
        val icon: ImageVector,
        val title: String,
        val message: String,
        val tone: Tone,
        val actionLabel: String,
        val action: () -> Unit,
        val leaveOff: (() -> Unit)? = null
    )

    private data class FeatureState(val summary: String, val tone: Tone, val offLabel: String = "Off")

    private data class HomeState(
        val stage: HomeStage = HomeStage.COVERED,
        val steps: SetupSteps = SetupSteps(webFilter = true, incognito = true, lock = true),
        val level: ProtectionLevel = ProtectionLevel.BASIC,
        /** Protection that has stopped, most important first. */
        val problems: List<Issue> = emptyList(),
        val suggestions: List<Issue> = emptyList(),
        val tabBlocking: FeatureState = FeatureState("", Tone.NEUTRAL),
        val webFilter: FeatureState = FeatureState("", Tone.NEUTRAL),
        val blockList: FeatureState = FeatureState("", Tone.NEUTRAL),
        val lock: FeatureState = FeatureState("", Tone.NEUTRAL),
        val lockTitle: String = "",
        val activity: FeatureState = FeatureState("", Tone.NEUTRAL),
        /** e.g. "21:00 to 07:00", or null when incognito tabs are closed all day. */
        val tabBlockingHours: String? = null,
        val tabBlockingUntested: Boolean = false,
        val chromeIncognitoAllowed: Boolean = false
    )

    private companion object {
        const val MAX_SUGGESTIONS = 2
    }

    private var state by mutableStateOf(HomeState())
    private var filterWatcher: Job? = null
    private var showNotificationDialog by mutableStateOf(false)
    private var showBatteryGuide by mutableStateOf(false)
    private var showAccessibilityDialog by mutableStateOf(false)
    private val webFilter = WebFilterSwitch(this) { refresh() }

    private val alertPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Android stops showing its prompt once it's been refused twice, so send the user to settings instead.
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        ) openAppNotificationSettings(this, packageName)
        refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)
        HealthCheckWorker.schedule(this)
        PartnerSyncWorker.schedule(this)
        ActivitySyncWorker.schedule(this)

        setContent {
            IncognitoAwayTheme {
                AppScaffold(
                    activity = this,
                    title = AppConstants.APP_NAME,
                    destination = TopLevelDestination.HOME,
                    snackbarHostState = snackbarHostState
                ) {
                    HomeScreen()
                }
                if (showNotificationDialog) {
                    NotificationAccessSheet(
                        onContinue = { showNotificationDialog = false; openNotificationAccessSettings(this) },
                        onDismiss = { showNotificationDialog = false },
                        coverage = IncognitoCoverage.from(applicationContext)
                    )
                }
                if (showBatteryGuide) {
                    BatterySheet(
                        onOpenSettings = { showBatteryGuide = false; openBatterySettings(this) },
                        onDismiss = { showBatteryGuide = false }
                    )
                }
                if (showAccessibilityDialog) {
                    AccessibilityAccessSheet(
                        onAgree = { showAccessibilityDialog = false; openAccessibilitySettings(this) },
                        onDismiss = { showAccessibilityDialog = false }
                    )
                }
                webFilter.Dialogs()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Update straight away if the VPN is stopped while this screen is open (e.g. from quick settings).
        filterWatcher = lifecycleScope.launch {
            launch { ContentFilterVpnService.running.drop(1).collect { refresh() } }
            launch { ContentFilterVpnService.connected.drop(1).collect { refresh() } }
            launch { AppBlockService.connected.drop(1).collect { refresh() } }
        }
    }

    override fun onStop() {
        filterWatcher?.cancel()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refresh()
        repairStrictPoliciesIfNeeded()
    }

    private fun refresh() {
        prefConfig = AppPreferences(applicationContext)
        val level = prefConfig.protectionLevel
        val deviceOwner = DeviceOwnerManager(applicationContext)
        val strictStatus = if (deviceOwner.isDeviceOwner()) deviceOwner.getStrictStatus() else null
        val coverage = IncognitoCoverage.from(applicationContext)

        val filterStatus = ContentFilterVpnService.status(prefConfig)
        val appBlockingStatus = AppBlocking.status(applicationContext, prefConfig)

        val strict = strictStatus != null || level == ProtectionLevel.STRICT
        val someoneElse = prefConfig.setupFor == SetupFor.SOMEONE_ELSE
        val steps = SetupSteps(
            webFilter = strict || filterStatus != WebFilterStatus.OFF,
            incognito = coverage.tabBlockingWorking,
            lock = strict || prefConfig.changeMethod.needsCode || prefConfig.appPasswordExists()
        )
        if (steps.complete) prefConfig.setupFinished = true

        val found = ProtectionHealth.check(applicationContext, coverage)
        HealthAlerts.seen(applicationContext, found)
        // During setup, notification access is one of the steps.
        val problems = found
            .filter { strict || prefConfig.setupFinished || it.kind != ProtectionProblem.Kind.NOTIFICATION_ACCESS }
            .sortedBy { it.tone != Tone.CRITICAL }
            .map(::toIssue)
        val issues = mutableListOf<Issue>()
        // Suggestions, most useful first.
        if (!steps.lock && !someoneElse) {
            issues += Issue(
                Icons.Default.Key, "Set up an unlock method",
                "Make sure protection can't be turned off on impulse, or by someone else. Choose a password, a 3-day delay or codes from someone you trust.",
                Tone.NEUTRAL, "Set up", ::openLockSetup
            )
        } else if (someoneElse && prefConfig.changeMethod.needsCode && !prefConfig.appPasswordExists()) {
            issues += Issue(
                Icons.Default.Key, "Set an app password",
                "Recommended. Stops them opening this app and seeing its settings.",
                Tone.NEUTRAL, "Set password", { startActivity(LockActivity.setPasswordIntent(this)) }
            )
        }
        if (prefConfig.isDevicePowerSavingApp(this)) {
            issues += Issue(
                Icons.Default.BatteryAlert, "Turn off battery optimisation",
                "Android may stop protection in the background to save battery. Change one setting to prevent that.",
                Tone.NEUTRAL, "Show me how", { showBatteryGuide = true }
            )
        }
        coverage.unconfirmedNames?.let { names ->
            issues += Issue(
                Icons.Default.Block, "Test tab blocking",
                "Check that incognito tabs are really closed in $names. It takes a few seconds.",
                Tone.NEUTRAL, if (prefConfig.incognitoTestBrowser != null) "Finish test" else "Test"
            , { startActivity(Intent(this, TabBlockingActivity::class.java).putExtra(TabBlockingActivity.EXTRA_START_TEST, true)) })
        }
        if (strictStatus == null && filterStatus == WebFilterStatus.ON && ContentFilterVpnService.alwaysOn(prefConfig) == AlwaysOnVpn.OFF) {
            issues += Issue(
                Icons.Default.RestartAlt, "Keep the web filter on after a restart",
                "Right now it stops when the phone restarts. Update one Android setting to fix it permanently.",
                Tone.NEUTRAL, "Show me how", webFilter::explainAlwaysOn
            )
        }
        if (prefConfig.protectionAlertsEnabled && !HealthAlerts.canBeShown(this)) {
            issues += Issue(
                Icons.Default.NotificationsNone, "Know if protection stops",
                "Turn on push notifications, including \"Protection status\", and we'll tell you if something stops working.",
                Tone.NEUTRAL, "Allow", {
                // If only the alerts category is off, the permission is already granted and asking for it would do nothing.
                val appAllowed = NotificationManagerCompat.from(this).areNotificationsEnabled()
                if (!appAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) alertPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else openAppNotificationSettings(this, packageName)
            })
        }
        val chrome = coverage.chromeSummary
        val tabBlocking = when {
            !coverage.hasNotificationAccess && coverage.tabBlockingOn -> FeatureState(if (chrome != null) "$chrome · other browsers not covered" else "Needs notification access", coverage.gapTone)
            !coverage.tabBlockingWorking && chrome != null -> FeatureState("$chrome · other browsers not covered", Tone.WARNING)
            !coverage.tabBlockingWorking -> FeatureState("Not blocked", Tone.WARNING)
            coverage.silencedNames != null -> FeatureState("Not working in ${coverage.silencedNames}. Incognito tabs there stay open.", coverage.gapTone)
            coverage.unconfirmedNames != null && !coverage.pausedBySchedule -> FeatureState("On, but not tested in ${coverage.unconfirmedNames}", Tone.WARNING)
            coverage.schedule != null -> {
                val scope = if (chrome != null) "$chrome · other browsers" else "Incognito tabs"
                if (coverage.pausedBySchedule) FeatureState("$scope blocked from ${timeLabel(this, coverage.schedule.start)}", Tone.NEUTRAL, "Paused")
                else FeatureState("$scope blocked until ${timeLabel(this, coverage.schedule.end)}", Tone.GOOD)
            }
            chrome != null -> FeatureState("$chrome · other browsers blocked", Tone.GOOD)
            else -> FeatureState("Closed automatically", Tone.GOOD)
        }
        val webFilter = when {
            strictStatus?.privateDnsSet == true -> FeatureState(
                "Blocked and locked (${prefConfig.dnsFilterProvider.let { if (it == DnsProvider.CUSTOM) prefConfig.dnsFilterHost else it.title }})", Tone.GOOD
            )
            strictStatus != null -> FeatureState("Not blocked. Open Protection level to fix it.", Tone.CRITICAL)
            filterStatus.stopped -> FeatureState("Not blocked. The web filter has stopped.", Tone.CRITICAL)
            filterStatus == WebFilterStatus.ON -> FeatureState("In every app and browser" + if (prefConfig.forceSafeSearch) " · SafeSearch on" else "", Tone.GOOD)
            else -> FeatureState("Not blocked. The web filter is off.", Tone.WARNING)
        }
        val uninstallProtected = UninstallProtection.status(this, prefConfig) == UninstallProtectionStatus.ON

        state = HomeState(
            stage = HomeStage.of(problems.isNotEmpty(), strict, prefConfig.setupFinished, steps, someoneElse, uninstallProtected),
            steps = steps,
            level = level,
            problems = problems,
            suggestions = issues,
            tabBlocking = tabBlocking,
            webFilter = webFilter,
            blockList = blockListState(Blocks(
                site = strictStatus != null || filterStatus == WebFilterStatus.ON,
                app = strictStatus != null || appBlockingStatus == AppBlockingStatus.ON,
                media = strictStatus == null && filterStatus == WebFilterStatus.ON
            )),
            lockTitle = when {
                prefConfig.changeMethod.needsCode -> prefConfig.changeMethod.title(prefConfig.setupFor)
                prefConfig.appPasswordExists() -> "App password"
                else -> "Nothing"
            },
            lock = when {
                !steps.lock -> FeatureState("Anyone using this phone can turn protection off", Tone.WARNING)
                uninstallProtected -> FeatureState("Uninstall protection is on", Tone.GOOD)
                UninstallProtection.isSupported(this) -> FeatureState("The app can still be uninstalled", Tone.GOOD)
                else -> FeatureState("Needed to turn off or unblock anything", Tone.GOOD)
            },
            activity = prefConfig.activityLoggingMode.let { FeatureState(it.summary, if (it == ActivityLoggingMode.OFF) Tone.NEUTRAL else Tone.GOOD) },
            tabBlockingHours = coverage.schedule?.label(this),
            tabBlockingUntested = coverage.unconfirmedNames != null,
            chromeIncognitoAllowed = coverage.chromeAllowed
        )
    }

    private fun blockListState(working: Blocks): FeatureState {
        val items = BlockList.items(prefConfig)
        val gaps = items.count { (it.blocks - working).any }
        val count = "${items.size} ${if (items.size == 1) "item" else "items"}"
        return when {
            items.isEmpty() -> FeatureState("Optional. Block sites and apps you choose.", Tone.NEUTRAL, "None")
            gaps == 0 -> FeatureState("$count on your block list", Tone.GOOD)
            else -> FeatureState("${items.size - gaps} of $count fully blocked", Tone.WARNING)
        }
    }

    private fun openLockSetup() = startActivity(LockActivity.chooseMethodIntent(this))

    private fun blockIncognito() {
        prefConfig.setMonitoringEnabled(true)
        if (prefConfig.checkAppHasNotificationAccess(applicationContext)) showMessage("Tab blocking is on") else showNotificationDialog = true
        refresh()
    }

    private fun toIssue(problem: ProtectionProblem): Issue {
        val (icon, actionLabel, action) = when (problem.kind) {
            ProtectionProblem.Kind.NOTIFICATION_ACCESS ->
                Triple(Icons.Default.NotificationsActive, "Allow access") { showNotificationDialog = true }
            ProtectionProblem.Kind.BROWSER_SILENCED ->
                Triple(Icons.Default.NotificationsActive, "Fix now") { openBrowserNotificationSettings(this, problem.packageName!!) }
            ProtectionProblem.Kind.WEB_FILTER_STOPPED -> Triple(Icons.Default.Shield, "Turn back on", webFilter::turnOn)
            ProtectionProblem.Kind.APP_BLOCKING_STOPPED ->
                Triple(Icons.Default.Apps, "Turn back on") { showAccessibilityDialog = true }
            ProtectionProblem.Kind.STRICT_INCOMPLETE ->
                Triple(Icons.Default.Warning, "Fix now") { StrictFeature.openProtectionLevel(this) }
            ProtectionProblem.Kind.UNINSTALL_PROTECTION_STOPPED ->
                Triple(Icons.Default.Lock, "Fix now") { openTab(this, TopLevelDestination.LOCK) }
        }
        val leaveOff = webFilter::turnOff.takeIf { problem.kind == ProtectionProblem.Kind.WEB_FILTER_STOPPED }
        return Issue(icon, problem.title, problem.message, problem.tone, actionLabel, action, leaveOff)
    }

    /** Re-applies Strict policies in the background if anything has gone missing. */
    private fun repairStrictPoliciesIfNeeded() {
        if (prefConfig.protectionLevel != ProtectionLevel.STRICT) return
        val manager = DeviceOwnerManager(applicationContext)
        if (!manager.isDeviceOwner()) return
        Thread {
            // Catches blocked apps installed while the install watcher wasn't running.
            manager.enforceBlockList()
            if (!manager.getStrictStatus().allApplied && manager.applyStrictPolicies().success) runOnUiThread { refresh() }
        }.start()
    }

    // ---- UI ----

    @Composable
    private fun HomeScreen() {
        val s = state
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Hero(s)

            if (s.problems.size > 1) {
                SectionHeader("Also needs attention")
                s.problems.drop(1).forEach { IssueBanner(it) }
            }

            if (s.stage == HomeStage.SETUP) {
                SetupStepsCard(s.steps)
            } else {
                SectionHeader("What's blocked")
                SettingsGroup {
                    FeatureRow(Icons.Default.Shield, "Adult sites", s.webFilter) { startActivity(Intent(this@DashboardActivity, ContentFilterActivity::class.java)) }
                    GroupDivider()
                    FeatureRow(Icons.Default.VisibilityOff, "Incognito tabs", s.tabBlocking) { startActivity(Intent(this@DashboardActivity, TabBlockingActivity::class.java)) }
                    GroupDivider()
                    BlockListRow(s.blockList)
                }

                SectionHeader("What it takes to turn off")
                SettingsGroup {
                    FeatureRow(Icons.Default.Lock, s.lockTitle, s.lock) { openTab(this@DashboardActivity, TopLevelDestination.LOCK) }
                }

                // The rest come back as these are done, so the list never looks like a chore.
                val suggestions = s.suggestions.take(MAX_SUGGESTIONS)
                if (suggestions.isNotEmpty()) {
                    SectionHeader("Suggestions")
                    suggestions.forEach { IssueBanner(it) }
                }
            }

            if (BuildConfig.STRICT_MODE) {
                SectionHeader("Protection level")
                LevelCard(s.level)
            }

            SettingsGroup(Modifier.padding(top = Spacing.sm)) {
                if (s.stage == HomeStage.SETUP) {
                    BlockListRow(s.blockList)
                    GroupDivider()
                }
                SettingsRow(Icons.Default.History, "Activity", s.activity.summary, onClick = {
                    startActivity(Intent(this@DashboardActivity, LogViewActivity::class.java))
                })
            }
        }
    }

    @Composable
    private fun BlockListRow(feature: FeatureState) =
        FeatureRow(Icons.Default.Block, "Sites and apps", feature) { openTab(this, TopLevelDestination.BLOCK_LIST) }

    /** The one thing to know, and the one thing to do about it. */
    @Composable
    private fun Hero(s: HomeState) {
        val eyebrow = if (BuildConfig.STRICT_MODE) "${s.level.title} protection" else "Protection"
        when (s.stage) {
            HomeStage.PROBLEM -> {
                val problem = s.problems.first()
                StatusHero(problem.icon, "Needs attention", problem.title, problem.message, problem.tone) {
                    HeroButton(problem.actionLabel, onClick = problem.action)
                    problem.leaveOff?.let { HeroButton("Leave off", secondary = true, onClick = it) }
                }
            }
            HomeStage.SETUP -> StatusHero(
                icon = Icons.Default.Lock,
                eyebrow = "Setup",
                title = "Finish setting up",
                description = if (s.steps.remaining == 1) "1 step to go." else "${s.steps.remaining} steps to go.",
                tone = Tone.GOOD
            ) { StepBars(total = 3, done = 3 - s.steps.remaining) }
            HomeStage.PARTIAL -> StatusHero(
                icon = Icons.Default.Warning,
                eyebrow = eyebrow,
                title = "Partly protected",
                description = listOfNotNull(
                    "Adult sites aren't blocked.".takeIf { !s.steps.webFilter },
                    "Incognito tabs aren't being closed.".takeIf { !s.steps.incognito },
                    "Anyone using this phone can turn protection off.".takeIf { !s.steps.lock }
                ).joinToString(" "),
                tone = Tone.WARNING
            ) {
                when {
                    !s.steps.webFilter -> HeroButton("Turn on web filter", onClick = webFilter::turnOn)
                    !s.steps.incognito -> HeroButton("Close incognito tabs", onClick = ::blockIncognito)
                    else -> HeroButton("Set up an unlock method", onClick = ::openLockSetup)
                }
            }
            HomeStage.COVERED -> {
                // It can still be switched off on the phone, so it doesn't claim full protection.
                val canUpgrade = DeviceOwnerManager.isStrictSupported()
                val lockFirst = !s.steps.lock || UninstallProtection.isSupported(this)
                StatusHero(
                    icon = Icons.Default.CheckCircle,
                    eyebrow = eyebrow,
                    title = "Basics covered",
                    description = "${workingSummary(s)} " +
                            if (!s.steps.lock) "Protection can still be turned off on impulse." else "The app can still be uninstalled.",
                    tone = Tone.GOOD,
                    action = when {
                        canUpgrade -> { { HeroButton("Upgrade to Strict") { StrictFeature.openProtectionLevel(this@DashboardActivity) } } }
                        lockFirst -> { { HeroButton("Make it harder to undo") { openTab(this@DashboardActivity, TopLevelDestination.LOCK) } } }
                        else -> null
                    }
                )
            }
            HomeStage.PROTECTED -> StatusHero(
                icon = Icons.Default.CheckCircle,
                eyebrow = eyebrow,
                title = "You're protected",
                description = when {
                    s.level != ProtectionLevel.STRICT -> workingSummary(s)
                    s.chromeIncognitoAllowed -> "Adult sites are blocked, SafeSearch is on and this app can't be uninstalled. You've allowed incognito in Chrome."
                    else -> s.level.summary
                },
                tone = Tone.GOOD
            )
        }
    }

    private fun workingSummary(s: HomeState): String =
        "Adult sites are blocked. " + (if (s.tabBlockingUntested) "Incognito tabs should be closed" else "Incognito tabs are closed") +
                (s.tabBlockingHours?.let { " from $it" } ?: "") + "."

    @Composable
    private fun RowScope.StepBars(total: Int, done: Int) {
        repeat(total) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .background(if (i < done) Tone.GOOD.colors().edge else Color.White.copy(alpha = 0.3f), CircleShape)
            )
        }
    }

    /** The first step that isn't done has the button. The others can be tapped too. */
    @Composable
    private fun SetupStepsCard(steps: SetupSteps) {
        val next = if (!steps.webFilter) 1 else if (!steps.incognito) 2 else 3
        SettingsGroup {
            SetupStep(1, "Block adult sites", "In every app and browser. Android will ask you to allow a VPN.", steps.webFilter, next, "Turn on", webFilter::turnOn)
            GroupDivider(inset = 64.dp)
            SetupStep(2, "Close incognito tabs", "Needs notification access.", steps.incognito, next, "Allow access", ::blockIncognito)
            GroupDivider(inset = 64.dp)
            SetupStep(3, "Lock it", "Choose a password, a 3-day delay or a partner, so it can't be turned off on impulse.", steps.lock, next, "Choose", ::openLockSetup)
        }
        TextButton(onClick = { prefConfig.setupFinished = true; refresh() }, modifier = Modifier.fillMaxWidth()) { Text("Do this later") }
    }

    @Composable
    private fun SetupStep(number: Int, title: String, summary: String, done: Boolean, next: Int, actionLabel: String, action: () -> Unit) {
        val active = number == next
        val colors = MaterialTheme.colorScheme
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (done || active) Modifier else Modifier.clickable(onClickLabel = actionLabel, onClick = action))
                .padding(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Surface(
                shape = CircleShape,
                color = if (active) colors.primary else colors.surfaceContainerHighest,
                contentColor = if (active) colors.onPrimary else colors.onSurface
            ) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    if (done) Icon(Icons.Default.Check, contentDescription = "Done", modifier = Modifier.size(20.dp), tint = Tone.GOOD.colors().accent)
                    else Text("$number", style = MaterialTheme.typography.labelLarge)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (!done) Text(summary, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                if (active) {
                    Button(onClick = action, modifier = Modifier.padding(top = Spacing.md).fillMaxWidth().heightIn(min = 52.dp)) { Text(actionLabel) }
                }
            }
        }
    }

    @Composable
    private fun IssueBanner(issue: Issue) {
        InfoBanner(
            icon = issue.icon,
            title = issue.title,
            message = issue.message,
            tone = issue.tone,
            actionLabel = issue.actionLabel,
            onAction = issue.action
        )
    }

    @Composable
    private fun FeatureRow(icon: ImageVector, title: String, feature: FeatureState, onClick: () -> Unit) {
        SettingsRow(icon = icon, title = title, summary = feature.summary, onClick = onClick) { StatusMark(feature.tone, feature.offLabel) }
    }

    @Composable
    private fun LevelCard(level: ProtectionLevel) {
        val levels = ProtectionLevel.entries
        val index = levels.indexOf(level)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(level.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Level ${index + 1} of ${levels.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(onClick = { StrictFeature.openProtectionLevel(this@DashboardActivity) }) {
                        Text(if (level == ProtectionLevel.STRICT) "Manage" else "Change")
                    }
                }
                LinearProgressIndicator(
                    progress = { (index + 1f) / levels.size },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    levels.forEach {
                        Text(
                            it.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (it == level) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.size(0.dp))
                Text(level.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
