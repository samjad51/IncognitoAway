package com.smajenterprise.incognitoaway.feature.onboarding.ui

import android.Manifest
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.SwitchRow
import com.smajenterprise.incognitoaway.core.ui.components.openAccessibilitySettings
import com.smajenterprise.incognitoaway.core.ui.components.openAppInfo
import com.smajenterprise.incognitoaway.core.ui.components.openAppNotificationSettings
import com.smajenterprise.incognitoaway.core.ui.components.openNotificationAccessSettings
import com.smajenterprise.incognitoaway.core.ui.components.showSettingsHint
import com.smajenterprise.incognitoaway.core.ui.theme.KeepItBlockedTheme
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.appblocking.service.AppBlockService
import com.smajenterprise.incognitoaway.feature.dashboard.domain.SetupSteps
import com.smajenterprise.incognitoaway.feature.dashboard.ui.DashboardActivity
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import com.smajenterprise.incognitoaway.feature.onboarding.domain.OnboardingStep
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.BrowserCheck
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoCoverage
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.openBrowserNotificationSettings
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.startIncognitoTest
import com.smajenterprise.incognitoaway.feature.uninstallprotection.domain.UninstallProtection
import com.smajenterprise.incognitoaway.feature.webfilter.domain.WebFilterStatus
import com.smajenterprise.incognitoaway.feature.webfilter.service.ContentFilterVpnService
import kotlinx.coroutines.launch

/** First-run setup: whose phone it is, the web filter, tab blocking, accessibility access with uninstall protection, and a summary. */
class OnboardingActivity : ScreenActivity() {
    private var steps by mutableStateOf(SetupSteps(webFilter = false, incognito = false, guard = false, lock = false))
    private var hasNotificationAccess by mutableStateOf(false)
    private var browsers by mutableStateOf(emptyList<BrowserCheck>())
    private var recordActivity by mutableStateOf(false)
    private var alertsOn by mutableStateOf(false)
    private var hasAccessibility by mutableStateOf(false)
    private val canGuard by lazy { UninstallProtection.isSupported(this) }
    /** The user has agreed to uninstall protection, so device admin is asked for as soon as accessibility access is on. */
    private var guardAgreed = false
    /** The user has been to accessibility settings from here, so if it's still off they may be stuck. */
    private var triedAccessibility by mutableStateOf(false)
    private val adminLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (UninstallProtection.isAdminActive(this)) finishGuard()
        else showMessage("To stop the app being uninstalled, tap Activate when Android asks")
    }
    private val vpnPermissionLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) startWebFilter()
        else showMessage("To block adult sites, tap OK when Android asks")
    }
    private val alertPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        refresh()
        if (!allowed) showMessage("Notifications are off for ${AppConstants.APP_NAME}. You can turn them on in Android's settings.")
    }

    /** A browser whose incognito tabs can't be closed until its notifications are fixed. */
    private val silencedBrowser get() = browsers.find { it.status.notWorking }
    private val browserToTest get() = browsers.find { it.status == BrowserCheck.Status.UNCONFIRMED }
    private val tabClosingSeen get() = browsers.any { it.status == BrowserCheck.Status.CONFIRMED }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        guardAgreed = savedInstanceState?.getBoolean(KEY_GUARD_AGREED) == true
        triedAccessibility = savedInstanceState?.getBoolean(KEY_TRIED_ACCESSIBILITY) == true
        refresh()
        // The VPN can fail to connect after it's been started.
        lifecycleScope.launch { ContentFilterVpnService.running.collect { refresh() } }
        // Android can take a moment to connect the service after the user comes back.
        lifecycleScope.launch {
            AppBlockService.connected.collect {
                refresh()
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) continueGuard()
            }
        }
        setContent {
            KeepItBlockedTheme(brand = true) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    Box {
                        OnboardingScreen()
                        SnackbarHost(snackbarHostState, Modifier.align(Alignment.TopCenter).systemBarsPadding())
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        continueGuard()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_GUARD_AGREED, guardAgreed)
        outState.putBoolean(KEY_TRIED_ACCESSIBILITY, triedAccessibility)
    }

    private fun refresh() {
        val coverage = IncognitoCoverage.from(applicationContext)
        hasNotificationAccess = coverage.hasNotificationAccess
        browsers = coverage.browsers
        steps = SetupSteps(
            webFilter = ContentFilterVpnService.status(prefs) == WebFilterStatus.ON,
            incognito = coverage.tabBlockingWorking && coverage.silencedBrowsers.isEmpty(),
            guard = UninstallProtection.isGuarded(this, prefs),
            lock = prefs.changeMethod.needsCode || prefs.hasAppPassword
        )
        hasAccessibility = AppBlocking.hasAccess(this)
        recordActivity = prefs.activityLoggingMode != ActivityLoggingMode.OFF
        alertsOn = prefs.protectionAlertsEnabled && HealthAlerts.canBeShown(this)
    }

    // ---- Actions ----

    /** Saved before notification access is asked for, so nothing is recorded when logging should start off. */
    private fun applySetupFor(choice: SetupFor) {
        prefs.setupFor = choice
        prefs.activityLoggingMode = choice.startingLoggingMode
        // On your own phone, a tab that vanishes without a word looks like a fault.
        prefs.closedTabMessageEnabled = choice == SetupFor.SELF
        prefs.protectionAlertsEnabled = choice == SetupFor.SELF
        prefs.tabBlockingEnabled = true
        refresh()
    }

    private fun turnOnWebFilter() {
        val permission = runCatching { VpnService.prepare(this) }.getOrElse { return showMessage("This phone doesn't support the web filter") }
        if (permission != null) vpnPermissionLauncher.launch(permission) else startWebFilter()
    }

    private fun startWebFilter() {
        prefs.contentFilterEnabled = true
        ContentFilterVpnService.start(this)
        refresh()
    }

    private fun saveRecordActivity(on: Boolean) {
        prefs.activityLoggingMode = if (on) ActivityLoggingMode.ALWAYS else ActivityLoggingMode.OFF
        refresh()
    }

    /** Call this only once the user has agreed to what [Guard] says. */
    private fun turnOnGuard() {
        guardAgreed = canGuard
        if (hasAccessibility) return continueGuard()
        triedAccessibility = true
        openAccessibilitySettings(this)
    }

    /** Goes on to ask for device admin, if the user has agreed and accessibility access is on. */
    private fun continueGuard() {
        if (!guardAgreed || !hasAccessibility) return
        guardAgreed = false // so that it's only asked for once
        if (UninstallProtection.isAdminActive(this)) return finishGuard()
        runCatching { adminLauncher.launch(UninstallProtection.requestAdminIntent(this)) }
            .onSuccess { showSettingsHint(this, UninstallProtection.ADMIN_HINT) }
            .onFailure { showMessage("This phone doesn't support uninstall protection") }
    }

    private fun finishGuard() {
        UninstallProtection.turnOn(prefs)
        refresh()
    }

    private fun setAlerts(on: Boolean) {
        prefs.protectionAlertsEnabled = on
        refresh()
        if (!on || alertsOn) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) alertPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else openAppNotificationSettings(this, packageName)
    }

    private fun openHome() {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }

    // ---- UI ----

    @Composable
    private fun OnboardingScreen() {
        var step by rememberSaveable { mutableStateOf(OnboardingStep.WELCOME) }
        var setupFor by rememberSaveable { mutableStateOf<SetupFor?>(null) }
        var summaryReached by rememberSaveable { mutableStateOf(false) }
        val self = setupFor != SetupFor.SOMEONE_ELSE

        fun goTo(next: OnboardingStep) {
            if (next == OnboardingStep.SUMMARY) {
                summaryReached = true
                prefs.onboardingComplete = true
            }
            step = next
        }

        val goOn = { goTo(step.next(steps, summaryReached)) }
        val nextLabel = nextLabel(step, summaryReached)
        val back = step.previous(summaryReached)

        BackHandler(enabled = back != null) { back?.let(::goTo) }
        // Otherwise Back would close the app.
        BackHandler(enabled = step == OnboardingStep.SUMMARY, onBack = ::openHome)

        when (step) {
            OnboardingStep.WELCOME -> Welcome { choice ->
                if (choice != setupFor) applySetupFor(choice)
                setupFor = choice
                goOn()
            }
            OnboardingStep.SITES ->
                if (steps.webFilter) Page(step, back, ::goTo, shieldHeight = 220, primary = Action(nextLabel, goOn)) { SitesOn() }
                else Page(step, back, ::goTo, primary = Action("Turn on", ::turnOnWebFilter), secondary = Action("Not now", goOn)) { Sites() }
            OnboardingStep.TABS -> TabsPage(back, ::goTo, next = Action(nextLabel, goOn), askAboutRecording = !self && !steps.lock)
            OnboardingStep.GUARD ->
                if (steps.guard) Page(step, back, ::goTo, shieldHeight = 220, primary = Action(nextLabel, goOn)) { GuardOn() }
                else Page(
                    step, back, ::goTo, shieldHeight = 88,
                    primary = Action(if (hasAccessibility) "Agree and activate" else "Agree and open settings", ::turnOnGuard), secondary = Action("Not now", goOn)
                ) { Guard() }
            OnboardingStep.SUMMARY -> Page(step, back, ::goTo, shieldHeight = 150, primary = Action("Go to Home", ::openHome)) { Summary(self, ::goTo) }
        }
    }

    @Composable
    private fun TabsPage(back: OnboardingStep?, goTo: (OnboardingStep) -> Unit, next: Action, askAboutRecording: Boolean) {
        val step = OnboardingStep.TABS
        val silenced = silencedBrowser
        val toTest = browserToTest.takeUnless { tabClosingSeen }
        val skip = Action("Not now", next.onClick)
        when {
            !hasNotificationAccess -> Page(
                step, back, goTo,
                primary = Action("Open Android settings", { openNotificationAccessSettings(this) }), secondary = skip
            ) { Tabs(askAboutRecording) }
            silenced != null -> Page(
                step, back, goTo,
                primary = Action("Open notification settings", { openBrowserNotificationSettings(this, silenced.packageName) }), secondary = skip
            ) {
                Title("Turn on ${silenced.name}'s notifications")
                Body("They're how we know that an incognito tab is open. Until they're on, incognito tabs in ${silenced.name} won't be closed.")
                if (askAboutRecording) RecordSwitch()
            }
            toTest != null -> Page(
                step, back, goTo, shieldHeight = 220,
                primary = Action("Try it in ${toTest.name}", { startIncognitoTest(this, toTest) }), secondary = next
            ) { TabsOn("See it work: open an incognito tab in ${toTest.name}, and watch it disappear.", askAboutRecording) }
            else -> Page(step, back, goTo, shieldHeight = 220, primary = next) {
                TabsOn("They'll close as soon as they're opened in Chrome, Edge, Brave and some other browsers.", askAboutRecording)
            }
        }
    }

    private fun nextLabel(step: OnboardingStep, summaryReached: Boolean): String = when (step.takeIf { it != OnboardingStep.SUMMARY }?.next(steps, summaryReached)) {
        OnboardingStep.TABS -> "Next: incognito tabs"
        OnboardingStep.GUARD -> if (canGuard) "Next: uninstall protection" else "Next: app blocking"
        else -> "Finish"
    }

    private class Action(val label: String, val onClick: () -> Unit)

    /** A step's screen: the shield and [content] scroll, and the buttons stay in view. */
    @Composable
    private fun Page(
        step: OnboardingStep,
        back: OnboardingStep?,
        goTo: (OnboardingStep) -> Unit,
        shieldHeight: Int = 116,
        primary: Action,
        secondary: Action? = null,
        content: @Composable () -> Unit
    ) {
        val scroll = rememberScrollState()
        val height by animateDpAsState(shieldHeight.dp, label = "shield")
        LaunchedEffect(step) { scroll.scrollTo(0) }
        Column(modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            Box(modifier = Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                if (back != null) {
                    IconButton(onClick = { goTo(back) }, modifier = Modifier.align(Alignment.CenterStart).padding(start = Spacing.sm)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        "Step ${step.ordinal} of ${SetupSteps.TOTAL}",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(scroll).padding(horizontal = Spacing.xl, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                ProgressShield(steps, Modifier.height(height).align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(Spacing.xs))
                content()
            }
            Column(modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Button(onClick = primary.onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(primary.label) }
                if (secondary != null) {
                    TextButton(onClick = secondary.onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(secondary.label) }
                }
            }
        }
    }

    @Composable
    private fun Title(text: String, centred: Boolean = false) {
        Text(
            text, style = MaterialTheme.typography.headlineLarge, textAlign = if (centred) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth().semantics { heading() }
        )
    }

    @Composable
    private fun Body(text: String, centred: Boolean = false) {
        Text(
            text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = if (centred) TextAlign.Center else TextAlign.Start, modifier = Modifier.fillMaxWidth()
        )
    }

    @Composable
    private fun Privacy(text: String) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    @Composable
    private fun Welcome(onChosen: (SetupFor) -> Unit) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(horizontal = Spacing.xl, vertical = Spacing.xxl),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                    Image(painterResource(R.drawable.ia_shield), contentDescription = AppConstants.APP_NAME, modifier = Modifier.height(132.dp))
                    Spacer(Modifier.height(Spacing.xs))
                    Text("Block it once.\nKeep it blocked.", style = MaterialTheme.typography.displaySmall, modifier = Modifier.semantics { heading() })
                    Body("Adult sites, incognito tabs and the apps you choose, on this phone.")
                }
                Column(modifier = Modifier.padding(top = Spacing.xxl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Text("Whose phone is this?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    val colors = MaterialTheme.colorScheme
                    WhoseButton("It's mine", "I want to block things for myself", colors.primary, colors.onPrimary) { onChosen(SetupFor.SELF) }
                    WhoseButton("It's my child's, or someone else's", "I'm setting it up for them", colors.primaryContainer, colors.onSurface) { onChosen(SetupFor.SOMEONE_ELSE) }
                }
            }
        }
    }

    @Composable
    private fun WhoseButton(title: String, summary: String, container: Color, content: Color, onClick: () -> Unit) {
        Surface(onClick = onClick, shape = MaterialTheme.shapes.large, color = container, contentColor = content, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(horizontal = 20.dp, vertical = Spacing.lg), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(summary, style = MaterialTheme.typography.bodyMedium)
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }

    /** Says what the VPN does before Android asks to allow it, which Google Play requires. */
    @Composable
    private fun Sites() {
        Title("Block adult sites")
        Body("${AppConstants.APP_NAME} runs a small VPN on this phone. It stops adult sites on this device, and any sites you add later.")
        AndroidPreview("Android will ask you about this. Tap OK.") {
            Column(modifier = Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("Connection request", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
                        Text("OK", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
                    }
                }
            }
        }
        Privacy("The filter service sees the addresses of the sites and services this phone uses. It can't see the pages you view or anything you type.")
    }

    @Composable
    private fun SitesOn() {
        Title("Adult sites are blocked", centred = true)
        Body("SafeSearch is on too. You can change it on the Web filter screen, and add more sites and apps from the Block list.", centred = true)
    }

    @Composable
    private fun Tabs(askAboutRecording: Boolean) {
        Title("Close incognito tabs")
        Body("Browsers show a notification when an incognito tab opens. With notification access, we close the tab straight away.")
        SwitchPreview("In Android's list, switch on ${AppConstants.APP_NAME}, then come back.")
        if (askAboutRecording) RecordSwitch()
        Privacy("We only check notifications from browsers, and they never leave this phone.")
    }

    /**
     * Disclosure and consent for the accessibility service and device admin. Google Play requires this before sending
     * the user to settings: keep it saying what is accessed, why, and how to turn it off.
     */
    @Composable
    private fun Guard() {
        Title(if (canGuard) "Stop it being uninstalled" else "Get ready to block apps")
        when {
            !canGuard -> Body("With accessibility access, we can cover an app with a block screen when it's on your Block list.")
            hasAccessibility -> Body("Accessibility access is on. Android just needs you to activate the device admin app.")
            else -> Body("With accessibility access, we can block apps, and the settings that would remove ${AppConstants.APP_NAME}.")
        }
        if (!hasAccessibility) {
            SwitchPreview(
                "Find ${AppConstants.APP_NAME} (it may be under Installed or Downloaded apps), switch it on, then come back." +
                        if (canGuard) " Android will then ask about device admin. Tap Activate." else ""
            )
        }
        if (triedAccessibility && !hasAccessibility && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Privacy("Can't switch it on? If Android says \"Restricted setting\", open App info, tap the menu in the top corner and choose Allow restricted settings. Then try again.")
            TextButton(onClick = { openAppInfo(this) }) { Text("Open App info") }
        }
        Privacy(
            "${AppConstants.APP_NAME} uses Android's Accessibility API to see which app is opened and the title of the screen. It covers apps you've blocked" +
                    (if (canGuard) ", and the settings screens that would turn this off, including other apps' device admin screens" else "") +
                    ". It can't see what you type, and nothing it sees is stored or sent."
        )
        Privacy("While the web filter is on, it also sees what's tapped in a browser's settings, so it can cover the DNS setting that skips the filter.")
        Privacy("Browsers we can't close incognito tabs in, such as Samsung Internet and Firefox, will be blocked too. You can change this on the Block list.")
        if (canGuard) Privacy("Android won't uninstall a device admin app. It can't lock or erase your phone. You can turn this off on the Lock tab.")
    }

    @Composable
    private fun GuardOn() {
        Title(if (canGuard) "It can't be uninstalled" else "Ready to block apps", centred = true)
        Body(
            if (canGuard) "To uninstall ${AppConstants.APP_NAME}, first turn off Uninstall protection on the Lock tab."
            else "Choose which ones on the Block list.",
            centred = true
        )
    }

    /** The switch to look for in Android's settings. */
    @Composable
    private fun SwitchPreview(instruction: String) {
        AndroidPreview(instruction) {
            Row(
                modifier = Modifier.padding(Spacing.md),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Image(painterResource(R.drawable.ia_shield), contentDescription = null, modifier = Modifier.height(32.dp))
                Text(AppConstants.APP_NAME, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                    Box(modifier = Modifier.size(width = 48.dp, height = 28.dp).padding(4.dp), contentAlignment = Alignment.CenterEnd) {
                        Surface(modifier = Modifier.size(20.dp), shape = CircleShape, color = MaterialTheme.colorScheme.onSurface) {}
                    }
                }
            }
        }
    }

    @Composable
    private fun TabsOn(body: String, askAboutRecording: Boolean) {
        Title("Incognito tabs will close themselves", centred = true)
        Body(body, centred = true)
        if (tabClosingSeen) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.inverseSurface, contentColor = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(Spacing.md).semantics { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("Incognito tab closed. It works.", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        if (askAboutRecording) RecordSwitch()
    }

    @Composable
    private fun RecordSwitch() {
        SettingsGroup {
            SwitchRow(
                icon = Icons.Default.History,
                title = "Keep a record too",
                summary = "Videos, music, downloads and incognito tabs. It stays on this phone, unless you choose to view it on the web.",
                checked = recordActivity,
                onCheckedChange = ::saveRecordActivity
            )
        }
    }

    /** Shows what Android is about to ask, in a light card like Android's own. */
    @Composable
    private fun AndroidPreview(instruction: String, content: @Composable () -> Unit) {
        SettingsGroup {
            Column(modifier = Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(instruction, style = MaterialTheme.typography.titleSmall)
                Surface(
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    content = content
                )
            }
        }
    }

    @Composable
    private fun Summary(self: Boolean, goTo: (OnboardingStep) -> Unit) {
        val on = SetupSteps.TOTAL - steps.remaining
        Title(
            when {
                !steps.complete -> if (on == 0) "Nothing is on yet" else "$on of ${SetupSteps.TOTAL} are on"
                self -> "You're protected"
                else -> "This phone is protected"
            },
            centred = true
        )
        Body(if (steps.complete) "Everything is on. When you're ready, the Lock tab can make it harder to turn off." else "You can finish the rest now, or later from Home.", centred = true)
        SettingsGroup {
            SummaryRow("Adult sites", if (steps.webFilter) "Blocked everywhere" else "Not blocked yet", steps.webFilter) { goTo(OnboardingStep.SITES) }
            GroupDivider(inset = Spacing.lg)
            SummaryRow("Incognito tabs", tabsSummary(), steps.incognito) { goTo(OnboardingStep.TABS) }
            GroupDivider(inset = Spacing.lg)
            if (canGuard) SummaryRow("Uninstall protection", if (steps.guard) "The app can't be uninstalled" else "The app can be uninstalled", steps.guard) { goTo(OnboardingStep.GUARD) }
            else SummaryRow("App blocking", if (steps.guard) "Ready for the apps you choose" else "Needs accessibility access", steps.guard) { goTo(OnboardingStep.GUARD) }
        }
        if (self) {
            SettingsGroup {
                SwitchRow(
                    icon = Icons.Default.NotificationsActive,
                    title = "Tell me if something stops",
                    summary = "Get a notification if Android turns any of this off.",
                    checked = alertsOn,
                    onCheckedChange = ::setAlerts
                )
            }
        }
    }

    private fun tabsSummary(): String {
        val silenced = silencedBrowser
        return when {
            steps.incognito -> "Closed automatically"
            silenced != null -> "${silenced.name}'s notifications are off"
            else -> "Not closed yet"
        }
    }

    @Composable
    private fun SummaryRow(title: String, summary: String, done: Boolean, onSetUp: () -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (done) {
                Icon(Icons.Default.Check, contentDescription = "On", tint = MaterialTheme.colorScheme.primary)
            } else {
                FilledTonalButton(
                    onClick = onSetUp,
                    colors = ButtonDefaults.filledTonalButtonColors(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.semantics { contentDescription = "Set up: $title" }
                ) { Text("Set up") }
            }
        }
    }

    private companion object {
        const val KEY_GUARD_AGREED = "guardAgreed"
        const val KEY_TRIED_ACCESSIBILITY = "triedAccessibility"
    }
}
