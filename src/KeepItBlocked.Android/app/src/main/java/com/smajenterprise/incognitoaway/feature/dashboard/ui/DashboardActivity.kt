package com.smajenterprise.incognitoaway.feature.dashboard.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.core.model.ProtectionLevel
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.HeroButton
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.Links
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.StatusHero
import com.smajenterprise.incognitoaway.core.ui.components.StatusPill
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.ui.components.colors
import com.smajenterprise.incognitoaway.core.ui.components.openAppNotificationSettings
import com.smajenterprise.incognitoaway.core.ui.components.openNotificationAccessSettings
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.feature.activitylog.ui.LogViewActivity
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlockingStatus
import com.smajenterprise.incognitoaway.feature.appblocking.service.AppBlockService
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionHealth
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import com.smajenterprise.incognitoaway.feature.health.ui.BatterySheet
import com.smajenterprise.incognitoaway.feature.health.ui.openBatterySettings
import com.smajenterprise.incognitoaway.feature.partneralerts.service.PartnerSyncWorker
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.protection.ui.StrictFeature
import com.smajenterprise.incognitoaway.feature.settings.ui.SettingsActivity
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoCoverage
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.NotificationAccessSheet
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.label
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.openBrowserNotificationSettings
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.timeLabel
import com.smajenterprise.incognitoaway.feature.webfilter.domain.AlwaysOnVpn
import com.smajenterprise.incognitoaway.feature.webfilter.domain.WebFilterStatus
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.TabBlockingActivity
import com.smajenterprise.incognitoaway.feature.webfilter.service.ContentFilterVpnService
import com.smajenterprise.incognitoaway.feature.webfilter.ui.AlwaysOnVpnSheet
import com.smajenterprise.incognitoaway.feature.webfilter.ui.ContentFilterActivity
import com.smajenterprise.incognitoaway.feature.webfilter.ui.openVpnSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class DashboardActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences

    /** Something the user should do. Shown as a banner with a one-tap fix. Neutral ones are only suggestions. */
    private data class Issue(
        val icon: ImageVector,
        val title: String,
        val message: String,
        val tone: Tone,
        val actionLabel: String,
        val action: () -> Unit
    )

    private data class FeatureState(val summary: String, val pill: String, val tone: Tone)

    private data class HomeState(
        val level: ProtectionLevel = ProtectionLevel.BASIC,
        val issues: List<Issue> = emptyList(),
        val tabBlocking: FeatureState = FeatureState("", "", Tone.NEUTRAL),
        val webFilter: FeatureState = FeatureState("", "", Tone.NEUTRAL),
        val appBlocking: FeatureState = FeatureState("", "", Tone.NEUTRAL),
        val activity: FeatureState = FeatureState("", "", Tone.NEUTRAL),
        /** e.g. "21:00 to 07:00", or null when incognito tabs are closed all day. */
        val tabBlockingHours: String? = null,
        val tabBlockingUntested: Boolean = false,
        val chromeIncognitoAllowed: Boolean = false,
        val webFilterOn: Boolean = false,
        val appBlockingOn: Boolean = false
    )

    private companion object {
        const val MAX_SUGGESTIONS = 2
    }

    private var state by mutableStateOf(HomeState())
    private var filterWatcher: Job? = null
    private var showNotificationDialog by mutableStateOf(false)
    private var showAlwaysOnGuide by mutableStateOf(false)
    private var showBatteryGuide by mutableStateOf(false)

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
                if (showAlwaysOnGuide) {
                    AlwaysOnVpnSheet(
                        onOpenSettings = { showAlwaysOnGuide = false; openVpnSettings(this) },
                        onDismiss = { showAlwaysOnGuide = false }
                    )
                }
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
        val monitoringOn = prefConfig.monitoringEnabled()
        val deviceOwner = DeviceOwnerManager(applicationContext)
        val strictStatus = if (deviceOwner.isDeviceOwner()) deviceOwner.getStrictStatus() else null
        val coverage = IncognitoCoverage.from(applicationContext)

        val filterStatus = ContentFilterVpnService.status(prefConfig)
        val appBlockingStatus = AppBlocking.status(applicationContext, prefConfig)

        val issues = mutableListOf<Issue>()
        val problems = ProtectionHealth.check(applicationContext, coverage)
        HealthAlerts.seen(applicationContext, problems)
        problems.mapTo(issues, ::toIssue)
        if (!monitoringOn) {
            val (title, message) = coverage.tabBlockingOffIssue
            issues += Issue(
                Icons.Default.Block, title, message,
                Tone.WARNING, "Turn on"
            ) {
                prefConfig.setMonitoringEnabled(true)
                refresh()
                showMessage("Tab blocking is on")
            }
        }
        // Suggestions, most useful first.
        if (!prefConfig.appPasswordExists()) {
            val someoneElse = prefConfig.setupFor == SetupFor.SOMEONE_ELSE
            if (!prefConfig.changeMethod.needsCode) {
                issues += Issue(
                    Icons.Default.Key, "Set up an unlock method",
                    if (someoneElse) "Right now, the person using this phone can change these settings and turn everything off."
                    else "Make sure protection can't be turned off on impulse, or by someone else. Choose a password, a 3-day delay or codes from someone you trust.",
                    if (someoneElse) Tone.WARNING else Tone.NEUTRAL, "Set up"
                ) {
                    startActivity(SettingsActivity.setUpUnlockMethodIntent(this))
                }
            } else if (someoneElse) {
                issues += Issue(
                    Icons.Default.Key, "Set an app password",
                    "Recommended. Stops them opening this app and seeing its settings.",
                    Tone.NEUTRAL, "Set password"
                ) {
                    startActivity(SettingsActivity.setPasswordIntent(this))
                }
            }
        }
        if (prefConfig.isDevicePowerSavingApp(this)) {
            issues += Issue(
                Icons.Default.BatteryAlert, "Turn off battery optimisation",
                "Android may stop protection in the background to save battery. Change one setting to prevent that.",
                Tone.NEUTRAL, "Show me how"
            ) { showBatteryGuide = true }
        }
        coverage.unconfirmedNames?.let { names ->
            issues += Issue(
                Icons.Default.Block, "Test tab blocking",
                "Check that incognito tabs are really closed in $names. It takes a few seconds.",
                Tone.NEUTRAL, if (prefConfig.incognitoTestBrowser != null) "Finish test" else "Test"
            ) { openTab(this, TopLevelDestination.BLOCKING) { putExtra(TabBlockingActivity.EXTRA_START_TEST, true) } }
        }
        if (strictStatus == null && filterStatus == WebFilterStatus.ON && ContentFilterVpnService.alwaysOn(prefConfig) == AlwaysOnVpn.OFF) {
            issues += Issue(
                Icons.Default.RestartAlt, "Keep the web filter on after a restart",
                "Right now it stops when the phone restarts. Update one Android setting to fix it permanently.",
                Tone.NEUTRAL, "Show me how"
            ) { showAlwaysOnGuide = true }
        }
        if (prefConfig.protectionAlertsEnabled && !HealthAlerts.canBeShown(this)) {
            issues += Issue(
                Icons.Default.NotificationsNone, "Know if protection stops",
                "Turn on push notifications, including \"Protection status\", and we'll tell you if something stops working.",
                Tone.NEUTRAL, "Allow"
            ) {
                // If only the alerts category is off, the permission is already granted and asking for it would do nothing.
                val appAllowed = NotificationManagerCompat.from(this).areNotificationsEnabled()
                if (!appAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) alertPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else openAppNotificationSettings(this, packageName)
            }
        }
        val chrome = coverage.chromeSummary
        val tabBlocking = when {
            !coverage.tabBlockingWorking && chrome != null ->
                FeatureState("$chrome · other browsers not covered", "PARTIAL", Tone.WARNING)
            !coverage.tabBlockingWorking -> FeatureState("Not active", "OFF", Tone.CRITICAL)
            coverage.silencedNames != null ->
                FeatureState("Not working in ${coverage.silencedNames}. Incognito tabs there stay open.", "PARTIAL", coverage.gapTone)
            coverage.unconfirmedNames != null && !coverage.pausedBySchedule ->
                FeatureState("On, but not tested in ${coverage.unconfirmedNames}", "TEST", Tone.WARNING)
            coverage.schedule != null -> {
                val scope = if (chrome != null) "$chrome · other browsers" else "Incognito tabs"
                if (coverage.pausedBySchedule) FeatureState("$scope blocked from ${timeLabel(this, coverage.schedule.start)}", "PAUSED", Tone.NEUTRAL)
                else FeatureState("$scope blocked until ${timeLabel(this, coverage.schedule.end)}", "ON", Tone.GOOD)
            }
            chrome != null -> FeatureState("$chrome · other browsers blocked", "ON", Tone.GOOD)
            else -> FeatureState("Incognito tabs are closed automatically", "ON", Tone.GOOD)
        }
        val siteCount = prefConfig.customBlockedSites.size
        val mediaNames = MediaBlock.names(prefConfig.blockedMedia)
        val appCount = prefConfig.blockedApps.size
        fun plural(n: Int, word: String) = "$n $word${if (n == 1) "" else "s"}"
        val webFilter = when {
            strictStatus?.privateDnsSet == true -> FeatureState(
                listOfNotNull(
                    "Adult sites blocked and locked (${prefConfig.dnsFilterProvider.let { if (it == DnsProvider.CUSTOM) prefConfig.dnsFilterHost else it.title }})",
                    if (siteCount > 0) plural(siteCount, "site") + " blocked in Chrome" else null
                ).joinToString(" · "),
                "LOCKED", Tone.GOOD
            )
            strictStatus != null -> FeatureState("Adult sites aren't being blocked. Open Protection level to fix it.", "OFF", Tone.CRITICAL)
            filterStatus.stopped -> FeatureState("Stopped. Adult sites aren't being blocked.", "STOPPED", Tone.CRITICAL)
            filterStatus == WebFilterStatus.ON -> FeatureState(
                "Blocking adult sites" + (if (siteCount > 0) " and ${plural(siteCount, "site")} you chose" else "") +
                        (mediaNames?.let { " · No pictures or videos on $it" } ?: "") +
                        (if (prefConfig.forceSafeSearch) " · SafeSearch on" else ""),
                "ON", Tone.GOOD
            )
            siteCount > 0 -> FeatureState("Web filter is off, so your ${plural(siteCount, "blocked site")} can still be opened", "OFF", Tone.WARNING)
            mediaNames != null -> FeatureState("Web filter is off, so pictures and videos on $mediaNames aren't blocked", "OFF", Tone.WARNING)
            prefConfig.forceSafeSearch -> FeatureState("Turn on the web filter to use SafeSearch", "OFF", Tone.WARNING)
            else -> FeatureState("Optional. Block adult sites and sites you choose.", "OFF", Tone.NEUTRAL)
        }

        state = HomeState(
            level = level,
            issues = issues,
            tabBlocking = tabBlocking,
            webFilter = webFilter,
            appBlocking = when {
                strictStatus == null && appBlockingStatus == AppBlockingStatus.STOPPED ->
                    FeatureState("Stopped. Your blocked apps can be opened.", "STOPPED", Tone.CRITICAL)
                strictStatus == null && appBlockingStatus == AppBlockingStatus.OFF ->
                    if (appCount > 0) FeatureState("App blocking is off, so your ${plural(appCount, "blocked app")} can still be opened", "OFF", Tone.WARNING)
                    else FeatureState("Optional. Block apps like TikTok and Reddit.", "OFF", Tone.NEUTRAL)
                strictStatus == null && appCount > 0 -> FeatureState("${plural(appCount, "app")} blocked", "ON", Tone.GOOD)
                appCount > 0 -> FeatureState("${plural(appCount, "app")} can't be opened", "ON", Tone.GOOD)
                else -> FeatureState("No apps blocked yet", "OFF", Tone.NEUTRAL)
            },
            activity = prefConfig.activityLoggingMode.let {
                FeatureState(it.summary, if (it == ActivityLoggingMode.OFF) "OFF" else "ON", if (it == ActivityLoggingMode.OFF) Tone.NEUTRAL else Tone.GOOD)
            },
            tabBlockingHours = coverage.schedule?.label(this),
            tabBlockingUntested = coverage.unconfirmedNames != null,
            chromeIncognitoAllowed = coverage.chromeAllowed,
            webFilterOn = filterStatus == WebFilterStatus.ON,
            appBlockingOn = appCount > 0 && appBlockingStatus != AppBlockingStatus.OFF && appBlockingStatus != AppBlockingStatus.STOPPED
        )
    }

    private fun toIssue(problem: ProtectionProblem): Issue {
        val (icon, actionLabel, action) = when (problem.kind) {
            ProtectionProblem.Kind.NOTIFICATION_ACCESS ->
                Triple(Icons.Default.NotificationsActive, "Allow access") { showNotificationDialog = true }
            ProtectionProblem.Kind.BROWSER_SILENCED ->
                Triple(Icons.Default.NotificationsActive, "Fix now") { openBrowserNotificationSettings(this, problem.packageName!!) }
            ProtectionProblem.Kind.WEB_FILTER_STOPPED -> Triple(Icons.Default.Shield, "Turn back on") {
                openTab(this, TopLevelDestination.FILTER) { putExtra(ContentFilterActivity.EXTRA_TURN_ON, true) }
            }
            ProtectionProblem.Kind.APP_BLOCKING_STOPPED ->
                Triple(Icons.Default.Apps, "Fix now") { openTab(this, TopLevelDestination.APPS) }
            ProtectionProblem.Kind.STRICT_INCOMPLETE ->
                Triple(Icons.Default.Warning, "Fix now") { StrictFeature.openProtectionLevel(this) }
            ProtectionProblem.Kind.UNINSTALL_PROTECTION_STOPPED ->
                Triple(Icons.Default.Lock, "Fix now") { startActivity(Intent(this, SettingsActivity::class.java)) }
        }
        return Issue(icon, problem.title, problem.message, problem.tone, actionLabel, action)
    }

    /** Re-applies Strict policies in the background if anything has gone missing. */
    private fun repairStrictPoliciesIfNeeded() {
        if (prefConfig.protectionLevel != ProtectionLevel.STRICT) return
        val manager = DeviceOwnerManager(applicationContext)
        if (!manager.isDeviceOwner()) return
        Thread {
            // Catches blocked apps installed while the install watcher wasn't running.
            manager.enforceBlockedApps()
            if (!manager.getStrictStatus().allApplied && manager.applyStrictPolicies().success) runOnUiThread { refresh() }
        }.start()
    }

    // ---- UI ----

    @Composable
    private fun HomeScreen() {
        val s = state
        // With only one level, naming it would just be confusing.
        val levelName = if (BuildConfig.STRICT_MODE) "${s.level.title} protection" else "protection"
        val blocking = s.issues.filter { it.tone == Tone.CRITICAL || it.tone == Tone.WARNING }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            when {
                blocking.isNotEmpty() -> StatusHero(
                    icon = Icons.Default.Warning,
                    eyebrow = levelName.replaceFirstChar { it.uppercase() },
                    title = "Action needed",
                    description = if (blocking.size == 1) "Fix 1 item below to get protected."
                    else "Fix ${blocking.size} items below to get protected.",
                    tone = if (blocking.any { it.tone == Tone.CRITICAL }) Tone.CRITICAL else Tone.WARNING
                )
                s.level == ProtectionLevel.BASIC -> BasicHero(s.webFilterOn, s.appBlockingOn, s.tabBlockingHours, s.tabBlockingUntested)
                else -> StatusHero(
                    icon = Icons.Default.CheckCircle,
                    eyebrow = "${s.level.title} protection",
                    title = "You're protected",
                    description = if (s.chromeIncognitoAllowed)
                        "Adult sites are blocked, SafeSearch is on and this app can't be uninstalled. You've allowed incognito in Chrome."
                    else s.level.summary,
                    tone = Tone.GOOD
                )
            }

            if (blocking.isNotEmpty()) {
                SectionHeader("Needs attention")
                blocking.forEach { IssueBanner(it) }
            }

            // The rest come back as these are done, so the list never looks like a chore.
            val suggestions = (s.issues - blocking.toSet()).take(MAX_SUGGESTIONS)
            if (suggestions.isNotEmpty()) {
                SectionHeader("Suggestions")
                suggestions.forEach { IssueBanner(it) }
            }

            if (BuildConfig.STRICT_MODE) {
                SectionHeader("Protection level")
                LevelCard(s.level)
            }

            SectionHeader("Features")
            SettingsGroup {
                FeatureRow(Icons.Default.Block, "Incognito", s.tabBlocking) {
                    openTab(this@DashboardActivity, TopLevelDestination.BLOCKING)
                }
                GroupDivider()
                FeatureRow(Icons.Default.Shield, "Websites", s.webFilter) {
                    openTab(this@DashboardActivity, TopLevelDestination.FILTER)
                }
                GroupDivider()
                FeatureRow(Icons.Default.Apps, "Apps", s.appBlocking) {
                    openTab(this@DashboardActivity, TopLevelDestination.APPS)
                }
                GroupDivider()
                FeatureRow(Icons.Default.History, "Activity", s.activity) {
                    startActivity(Intent(this@DashboardActivity, LogViewActivity::class.java))
                }
            }

            if (!BuildConfig.STRICT_MODE) {
                InfoBanner(
                    icon = Icons.Default.Shield,
                    title = "Want stronger protection?",
                    modifier = Modifier.padding(top = Spacing.md),
                    message = "Strict protection can't be uninstalled or turned off without your password. " +
                            "It's a separate version that you set up from a computer.",
                    actionLabel = "Find out more",
                    onAction = {
                        if (!Links.open(this@DashboardActivity, AppConstants.STRICT_MODE_WEBSITE)) showMessage("No browser found")
                    }
                )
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

    /** Basic is working, but it can be switched off on the phone, so it doesn't claim full protection. */
    @Composable
    private fun BasicHero(webFilterOn: Boolean, appBlockingOn: Boolean, tabBlockingHours: String?, untested: Boolean) {
        val tabs = (if (untested) "Incognito tabs should be closed" else "Incognito tabs are closed") + if (tabBlockingHours != null) " from $tabBlockingHours" else ""
        val canUpgrade = DeviceOwnerManager.isStrictSupported()
        StatusHero(
            icon = if (webFilterOn) Icons.Default.CheckCircle else Icons.Default.Warning,
            eyebrow = if (BuildConfig.STRICT_MODE) "Basic protection" else "Protection",
            title = if (webFilterOn) "Basics covered" else "Partly protected",
            description = "$tabs. Web filter is ${if (webFilterOn) "on" else "off"}. " +
                    "App blocking is ${if (appBlockingOn) "on" else "off"}." +
                    // Builds without Strict link to it from the banner at the bottom of this screen.
                    if (canUpgrade || !BuildConfig.STRICT_MODE) "" else "",
            tone = if (webFilterOn) Tone.GOOD else Tone.WARNING,
            action = if (!canUpgrade && webFilterOn) null else {
                {
                    if (canUpgrade) HeroButton("Upgrade to Strict") { StrictFeature.openProtectionLevel(this@DashboardActivity) }
                    if (!webFilterOn) HeroButton("Turn on web filter") {
                        openTab(this@DashboardActivity, TopLevelDestination.FILTER) { putExtra(ContentFilterActivity.EXTRA_TURN_ON, true) }
                    }
                }
            }
        )
    }

    @Composable
    private fun FeatureRow(icon: ImageVector, title: String, feature: FeatureState, onClick: () -> Unit) {
        SettingsRow(icon = icon, title = title, summary = feature.summary, onClick = onClick) {
            StatusPill(feature.pill, feature.tone)
        }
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

