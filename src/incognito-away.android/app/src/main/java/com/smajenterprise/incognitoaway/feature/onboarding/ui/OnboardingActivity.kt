package com.smajenterprise.incognitoaway.feature.onboarding.ui

import android.Manifest
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.security.Authentication
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.IconBadge
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.PasswordField
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.SwitchRow
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.ui.components.colors
import com.smajenterprise.incognitoaway.core.ui.components.openNotificationAccessSettings
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.feature.changelock.domain.PartnerToken
import com.smajenterprise.incognitoaway.feature.changelock.ui.PARTNER_EMAIL_ERROR
import com.smajenterprise.incognitoaway.feature.changelock.ui.PartnerEmailField
import com.smajenterprise.incognitoaway.feature.changelock.ui.USER_NAME_ERROR
import com.smajenterprise.incognitoaway.feature.changelock.ui.UserNameField
import com.smajenterprise.incognitoaway.feature.dashboard.ui.DashboardActivity
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts
import kotlinx.coroutines.launch
import com.smajenterprise.incognitoaway.feature.webfilter.service.ContentFilterVpnService

/** First-run setup: what the app does, who it's for, notification access, the web filter, and what protects the settings. */
class OnboardingActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences
    private var hasNotificationAccess by mutableStateOf(false)
    private var webFilterOn by mutableStateOf(false)
    private val vpnPermissionLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) startWebFilter()
        else showMessage("To use the web filter, allow the VPN when Android asks")
    }
    private val alertPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { openHome() }
    private val willAskForAlerts get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !HealthAlerts.canBeShown(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)
        setContent {
            IncognitoAwayTheme(brand = true) {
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
        hasNotificationAccess = prefConfig.checkAppHasNotificationAccess(applicationContext)
        webFilterOn = prefConfig.contentFilterEnabled
    }

    private fun turnOnWebFilter() {
        val permission = runCatching { VpnService.prepare(this) }.getOrElse { return showMessage("This phone doesn't support the web filter") }
        if (permission != null) vpnPermissionLauncher.launch(permission) else startWebFilter()
    }

    private fun startWebFilter() {
        prefConfig.contentFilterEnabled = true
        ContentFilterVpnService.start(this)
        webFilterOn = true
    }

    /** Saved before notification access is asked for, so nothing is recorded when logging should start off. */
    private fun applySetupFor(choice: SetupFor, recordActivity: Boolean) {
        prefConfig.setupFor = choice
        prefConfig.activityLoggingMode = if (recordActivity) ActivityLoggingMode.ALWAYS else ActivityLoggingMode.OFF
        // On your own phone, a tab that vanishes without a word looks like a fault.
        prefConfig.closedTabMessageEnabled = choice == SetupFor.SELF
    }

    private fun finishOnboarding() {
        prefConfig.setMonitoringEnabled(true)
        prefConfig.onboardingComplete = true
        if (willAskForAlerts) alertPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else openHome()
    }

    private fun openHome() {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }

    @Composable
    private fun OnboardingScreen() {
        val pages = 5
        val pagerState = rememberPagerState(pageCount = { pages })
        val scope = rememberCoroutineScope()
        var setupFor by rememberSaveable { mutableStateOf<SetupFor?>(null) }
        var recordActivity by rememberSaveable { mutableStateOf(false) }
        // Kept here and only saved at the end, so setup can't be interrupted into a half-locked app.
        var password by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }
        var passwordError by remember { mutableStateOf<String?>(null) }
        val savePassword = {
            passwordError = Authentication.newPasswordError(password, confirmPassword)
            if (passwordError == null) { prefConfig.appPassword = password; finishOnboarding() }
        }
        var partnerEmail by rememberSaveable { mutableStateOf("") }
        var partnerError by rememberSaveable { mutableStateOf<String?>(null) }
        var userName by rememberSaveable { mutableStateOf("") }
        var userNameError by rememberSaveable { mutableStateOf<String?>(null) }
        val turnOnDelay = {
            val hasPartner = partnerEmail.isNotBlank()
            val partner = PartnerToken.normaliseEmail(partnerEmail)
            val name = PartnerAlerts.normaliseName(userName)
            if (hasPartner && partner == null) partnerError = PARTNER_EMAIL_ERROR
            if (hasPartner && name == null) userNameError = USER_NAME_ERROR
            if (!hasPartner || (partner != null && name != null)) {
                if (hasPartner) prefConfig.partnerUserName = name.orEmpty()
                PartnerAlerts.setPartner(this, partner.orEmpty())
                prefConfig.changeMethod = ChangeMethod.DELAY
                finishOnboarding()
            }
        }
        val goTo: (Int) -> Unit = { page -> scope.launch { pagerState.animateScrollToPage(page) } }

        BackHandler(enabled = pagerState.currentPage > 0) { goTo(pagerState.currentPage - 1) }

        Column(modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f), userScrollEnabled = false) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.xl, vertical = Spacing.xxl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    when (page) {
                        0 -> WelcomePage()
                        1 -> SetupForPage(
                            selected = setupFor,
                            onSelect = { if (it != setupFor) recordActivity = it.startingLoggingMode != ActivityLoggingMode.OFF; setupFor = it },
                            recordActivity = recordActivity,
                            onRecordActivity = { recordActivity = it }
                        )
                        2 -> NotificationPage()
                        3 -> WebFilterPage()
                        else -> if (setupFor == SetupFor.SOMEONE_ELSE) PasswordPage(
                            password, { password = it; passwordError = null },
                            confirmPassword, { confirmPassword = it; passwordError = null },
                            passwordError, onDone = savePassword
                        ) else DelayPage(partnerEmail, { partnerEmail = it; partnerError = null }, partnerError, userName, { userName = it; userNameError = null }, userNameError, onDone = turnOnDelay)
                    }
                }
            }

            // Footer: progress dots + primary action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xl),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.weight(1f)) {
                    repeat(pages) { i -> PageDot(active = i == pagerState.currentPage) }
                }
                when (pagerState.currentPage) {
                    0 -> Button(onClick = { goTo(1) }) { Text("Get started") }
                    1 -> Button(onClick = { setupFor?.let { applySetupFor(it, recordActivity); goTo(2) } }, enabled = setupFor != null) { Text("Next") }
                    2 -> NextOrSkip(done = hasNotificationAccess) { goTo(3) }
                    3 -> NextOrSkip(done = webFilterOn) { goTo(4) }
                    else -> {
                        TextButton(onClick = ::finishOnboarding) { Text("Skip for now") }
                        if (setupFor == SetupFor.SOMEONE_ELSE) {
                            Button(
                                onClick = savePassword,
                                enabled = password.isNotEmpty()
                            ) { Text("Set password") }
                        } else {
                            Button(onClick = turnOnDelay) { Text("Turn on delay") }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun NextOrSkip(done: Boolean, onClick: () -> Unit) {
        if (done) Button(onClick = onClick) { Text("Next") } else TextButton(onClick = onClick) { Text("Skip for now") }
    }

    @Composable
    private fun Done(text: String) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Tone.GOOD.colors().accent)
            Text(text, style = MaterialTheme.typography.titleMedium)
        }
    }

    @Composable
    private fun PageDot(active: Boolean) {
        val width by animateDpAsState(if (active) 24.dp else 8.dp, label = "dot")
        val color by animateColorAsState(
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "dotColor"
        )
        Box(modifier = Modifier.height(8.dp).width(width).background(color, CircleShape))
    }

    @Composable
    private fun PageTitle(title: String, body: String) {
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    @Composable
    private fun WelcomePage() {
        Image(painter = painterResource(R.drawable.ia_shield), contentDescription = null, modifier = Modifier.height(132.dp))
        PageTitle("Welcome to ${AppConstants.APP_NAME}", "Let's make browsing safer on this phone.")
        Spacer(Modifier.height(Spacing.sm))
        Feature(Icons.Default.Block, "Closes incognito tabs", "Closes private tabs in Chrome, Edge, Brave and some other browsers as soon as they open.")
        Feature(Icons.Default.Shield, "Filters websites", "Blocks adult sites, plus any others you choose. Optional.")
        Feature(Icons.Default.Lock, "Harder to switch off", if (BuildConfig.STRICT_MODE) "Add a password, or lock everything in place with Strict protection."
            else "Add a password or a 3-day wait, so settings here can't be changed on impulse.")
    }

    @Composable
    private fun Feature(icon: ImageVector, title: String, body: String) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
            IconBadge(icon)
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    @Composable
    private fun SetupForPage(selected: SetupFor?, onSelect: (SetupFor) -> Unit, recordActivity: Boolean, onRecordActivity: (Boolean) -> Unit) {
        IconBadge(Icons.Default.People)
        PageTitle("Who is this for?", "You can change this later in Settings.")
        Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            SetupFor.entries.forEach { SetupForCard(it, selected = it == selected, onClick = { onSelect(it) }) }
        }
        if (selected != null) {
            SettingsGroup {
                SwitchRow(
                    icon = Icons.Default.History,
                    title = "Record videos, music, downloads and incognito tabs on this phone",
                    summary = "The list stays on this phone, under Activity.",
                    checked = recordActivity,
                    onCheckedChange = onRecordActivity
                )
            }
        }
    }

    @Composable
    private fun SetupForCard(option: SetupFor, selected: Boolean, onClick: () -> Unit) {
        val colors = MaterialTheme.colorScheme
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
            shape = MaterialTheme.shapes.large,
            color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
            border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                RadioButton(selected = selected, onClick = null)
                Column {
                    Text(option.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        option.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                    )
                }
            }
        }
    }

    @Composable
    private fun NotificationPage() {
        IconBadge(Icons.Default.NotificationsActive)
        PageTitle(
            "Allow notification access",
            "When an incognito tab opens, the browser shows a notification. ${AppConstants.APP_NAME} uses it to close the tab."
        )
        InfoBanner(
            icon = Icons.Default.Lock,
            title = "Your privacy",
            message = "Only browser notifications are checked, and they never leave your phone.",
            tone = Tone.NEUTRAL
        )
        if (hasNotificationAccess) {
            Done("Access allowed")
        } else {
            Button(onClick = { openNotificationAccessSettings(this@OnboardingActivity) }, modifier = Modifier.fillMaxWidth()) {
                Text("Open settings")
            }
            Text(
                "Find ${AppConstants.APP_NAME} in the list, switch it on, then come back.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    /** Says what the VPN does before Android asks to allow it, which Google Play requires. */
    @Composable
    private fun WebFilterPage() {
        IconBadge(Icons.Default.Shield)
        PageTitle(
            "Block adult sites",
            "To block sites, this app runs a small VPN on your phone, which blocks sites covered by the filter. The VPN will also block sites that you add yourself."
        )
        InfoBanner(
            icon = Icons.Default.Lock,
            title = "Your privacy",
            message = "The service sees the addresses of the sites and services your phone uses, but not the pages you view or anything you type.",
            tone = Tone.NEUTRAL
        )
        if (webFilterOn) {
            Done("Web filter is on")
        } else {
            Button(onClick = ::turnOnWebFilter, modifier = Modifier.fillMaxWidth()) { Text("Turn on web filter") }
            Text(
                "Next, Android will ask you to allow a VPN connection.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    @Composable
    private fun PasswordPage(password: String, onPassword: (String) -> Unit, confirm: String, onConfirm: (String) -> Unit, error: String?, onDone: () -> Unit) {
        IconBadge(Icons.Default.Lock)
        PageTitle("Set an app password", "You'll need this to open the app, and to turn off or unblock anything. Keep it somewhere safe.")
        PasswordField(password, onPassword, "New password", imeAction = ImeAction.Next)
        PasswordField(confirm, onConfirm, "Confirm password", error = error, onImeAction = onDone)
    }

    @Composable
    private fun DelayPage(
        partnerEmail: String, onPartnerEmail: (String) -> Unit, partnerError: String?,
        userName: String, onUserName: (String) -> Unit, userNameError: String?,
        onDone: () -> Unit
    ) {
        IconBadge(Icons.Default.HourglassEmpty)
        PageTitle(
            "Add a 3-day delay?",
            "Give yourself time to change your mind. To turn off or unblock anything, you'll need an unlock code that you created 3 days earlier."
        )
        InfoBanner(
            icon = Icons.Default.Lock,
            title = "This applies to the delay too",
            message = "Once it's on, you'll also need a code to turn it off. You can always add more protection straight away.",
            tone = Tone.NEUTRAL
        )
        Text(
            "You can also add an accountability partner: someone you trust, who can give you a code without the 3-day wait. If they accept, we'll also email them when protection stops or is turned off, or if the app is uninstalled. Make sure their email is correct.",
            style = MaterialTheme.typography.bodyMedium
        )
        PartnerEmailField(partnerEmail, onPartnerEmail, "Their email (optional)", partnerError, onDone)
        if (partnerEmail.isNotBlank()) UserNameField(userName, onUserName, userNameError, onDone)
    }
}
