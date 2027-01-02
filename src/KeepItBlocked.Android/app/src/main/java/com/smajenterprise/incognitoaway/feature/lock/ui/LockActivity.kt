package com.smajenterprise.incognitoaway.feature.lock.ui

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.app.navigation.TopLevelDestination
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.network.ApiClient
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.security.Authentication
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.Links
import com.smajenterprise.incognitoaway.core.ui.components.PasswordField
import com.smajenterprise.incognitoaway.core.ui.components.PasswordPromptSheet
import com.smajenterprise.incognitoaway.core.ui.components.RadioRow
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.SwitchRow
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.ui.components.openAccessibilitySettings
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.feature.activityweb.domain.ActivityWebView
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.changelock.ui.ApproveChangeSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.changelock.ui.CreateTokenSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.EmailAlertsSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.PartnerPurpose
import com.smajenterprise.incognitoaway.feature.changelock.ui.PartnerSheet
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerStatus
import com.smajenterprise.incognitoaway.feature.partneralerts.service.PartnerSyncWorker
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.protection.ui.StrictFeature
import com.smajenterprise.incognitoaway.feature.uninstallprotection.domain.UninstallProtection
import com.smajenterprise.incognitoaway.feature.uninstallprotection.domain.UninstallProtectionStatus
import com.smajenterprise.incognitoaway.feature.uninstallprotection.ui.UninstallProtectionSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What it takes to turn protection off: the unlock method, accountability partner and uninstall protection. */
class LockActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences

    private enum class PasswordStep { NONE, VERIFY_CURRENT, SET_NEW, CONFIRM_REMOVE }

    private var hasPassword by mutableStateOf(false)
    private var strictActive by mutableStateOf(false)

    private var passwordStep by mutableStateOf(PasswordStep.NONE)
    /** Going back to the app password is approved, and takes effect once a password has been created. */
    private var switchingToPassword by mutableStateOf(false)
    private val gate = ChangeGate()
    private var setupFor by mutableStateOf(SetupFor.SELF)
    private var changeMethod by mutableStateOf(ChangeMethod.PASSWORD)
    private var removingUnlockMethod by mutableStateOf(false)
    /** Chosen, but not approved yet. */
    private var newMethod by mutableStateOf<ChangeMethod?>(null)
    private var partner by mutableStateOf("")
    private var partnerAlertsOn by mutableStateOf(true)
    private var partnerStatus by mutableStateOf<PartnerStatus?>(null)
    private var statusListener: SharedPreferences.OnSharedPreferenceChangeListener? = null
    private var removingPartner by mutableStateOf(false)
    /** Why the partner's email is being asked for, or null if it isn't. */
    private var partnerSheet by mutableStateOf<PartnerPurpose?>(null)
    /** Entered, but not approved yet. */
    private var newPartner by mutableStateOf<String?>(null)
    /** The partner to switch to partner-only with, once the address has been checked. */
    private var newOnlyPartner by mutableStateOf<String?>(null)
    private var confirmEmailAlerts by mutableStateOf(false)
    /** The first partner was only just saved, so alerts are being offered as the next step. */
    private var partnerJustAdded by mutableStateOf(false)
    private var turningOnAlerts by mutableStateOf(false)
    private var emailAlertsError by mutableStateOf<String?>(null)
    private var pullRefreshing by mutableStateOf(false)
    private var resending by mutableStateOf(false)
    private var creatingToken by mutableStateOf(false)
    private var askOnOpen by mutableStateOf(true)
    private var confirmOpenWithoutPassword by mutableStateOf(false)
    private var uninstallProtection by mutableStateOf(UninstallProtectionStatus.OFF)
    private var explainUninstallProtection by mutableStateOf(false)
    /** Opened by another screen for one task, so Back returns there instead of to Home. */
    private var openedForTask by mutableStateOf(false)

    private val adminLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (UninstallProtection.isAdminActive(this)) onAdminActivated()
        else showMessage("To turn on uninstall protection, activate the device admin app when Android asks")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)
        refresh()

        openRequestedDialog()

        setContent {
            IncognitoAwayTheme {
                AppScaffold(
                    activity = this,
                    title = "Lock",
                    destination = TopLevelDestination.LOCK,
                    snackbarHostState = snackbarHostState
                ) {
                    BackHandler(enabled = openedForTask) { finish() }
                    LockScreen()
                }
                Dialogs()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openRequestedDialog()
    }

    private fun openRequestedDialog() {
        val task = intent.getStringExtra(EXTRA_TASK)
        openedForTask = task != null
        when (task) {
            null, TASK_CHOOSE_METHOD -> Unit
            TASK_PASSWORD -> startPasswordFlow()
            TASK_PARTNER -> partnerSheet = PartnerPurpose.EDIT
            else -> onMethodChosen(ChangeMethod.fromName(task))
        }
        intent.removeExtra(EXTRA_TASK)
    }

    override fun onStart() {
        super.onStart()
        statusListener = prefConfig.watchPartnerStatus(::refresh)
        // Finds out whether the partner has answered since the last check-in.
        if (prefConfig.alertsPartner.isNotEmpty() && partnerStatus != PartnerStatus.CONFIRMED) PartnerSyncWorker.runSoon(this)
    }

    override fun onStop() {
        statusListener?.let(prefConfig::stopWatching)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        prefConfig = AppPreferences(applicationContext)
        hasPassword = prefConfig.appPasswordExists()
        askOnOpen = prefConfig.askPasswordOnOpen
        setupFor = prefConfig.setupFor
        changeMethod = prefConfig.changeMethod
        partner = prefConfig.accountabilityPartner
        partnerAlertsOn = prefConfig.partnerAlertsEnabled
        partnerStatus = PartnerAlerts.status(prefConfig)
        strictActive = DeviceOwnerManager(applicationContext).isDeviceOwner()
        uninstallProtection = UninstallProtection.status(this, prefConfig)
    }

    /** Updates the screen, and finds out whether the partner has answered. */
    private fun onPullToRefresh() {
        if (pullRefreshing) return
        pullRefreshing = true
        lifecycleScope.launch {
            refresh()
            val updated = when {
                prefConfig.alertsPartner.isEmpty() -> {
                    delay(MIN_REFRESH_MILLIS)
                    true
                }
                !isOnline() -> {
                    delay(MIN_REFRESH_MILLIS)
                    false
                }
                else -> PartnerSyncWorker.runAndWait(applicationContext)
            }
            refresh()
            pullRefreshing = false
            if (!updated) showMessage("Couldn't refresh. Check your connection and try again.")
        }
    }

    private fun startPasswordFlow() {
        passwordStep = if (prefConfig.appPasswordExists()) PasswordStep.VERIFY_CURRENT else PasswordStep.SET_NEW
    }

    private fun removePassword() {
        PartnerAlerts.record(this, PartnerEvent.PASSWORD_REMOVED)
        prefConfig.appPassword = ""
        ActivityWebView.turnOff(this) // it's encrypted with the password
        prefConfig.askPasswordOnOpen = true // the default for the next password
        passwordStep = PasswordStep.NONE
        refresh()
        showMessage("Password removed")
    }

    private fun removeUnlockMethod() {
        if (changeMethod.needsCode) PartnerAlerts.record(this, PartnerEvent.CHANGED_TO_PASSWORD)
        if (hasPassword) PartnerAlerts.record(this, PartnerEvent.PASSWORD_REMOVED)
        prefConfig.changeMethod = ChangeMethod.PASSWORD
        prefConfig.appPassword = ""
        ActivityWebView.turnOff(this) // it's encrypted with the password
        prefConfig.askPasswordOnOpen = true // the default for the next password
        removingUnlockMethod = false
        refresh()
        showMessage("Unlock method removed")
    }

    private fun onMethodChosen(method: ChangeMethod) {
        when {
            method == changeMethod -> if (method == ChangeMethod.PASSWORD && !hasPassword) startPasswordFlow()
            method == ChangeMethod.PARTNER -> partnerSheet = PartnerPurpose.PARTNER_ONLY
            else -> newMethod = method
        }
    }

    private fun onRemoveMethod() {
        if (strictActive) showMessage("Remove Strict protection before removing the unlock method")
        else removingUnlockMethod = true
    }

    private fun savePartner(email: String) {
        val isFirst = partner.isEmpty() && email.isNotEmpty()
        changePartner(email)
        partnerSheet = null
        newPartner = null
        refresh()
        if (isFirst) offerEmailAlerts()
        else showMessage(if (email.isEmpty()) "${setupFor.contactTitle} removed" else if (partnerAlertsOn) "Saved. We'll email them to ask if they accept." else "Saved")
    }

    private fun changePartner(email: String) {
        val changed = email != prefConfig.accountabilityPartner
        PartnerAlerts.setPartner(this, email)
        if (changed) ActivityWebView.partnerChanged(this)
    }

    private fun offerEmailAlerts() {
        partnerJustAdded = true
        emailAlertsError = null
        confirmEmailAlerts = true
    }

    private fun resendInvitation() {
        resending = true
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { PartnerAlerts.resendInvitation(applicationContext) } }
            resending = false
            refresh()
            showMessage(
                when {
                    result.exceptionOrNull() is ApiClient.TooManyRequests -> "We've emailed them several times today. Try again tomorrow."
                    result.isFailure -> "Couldn't send it. Check your connection and try again."
                    partnerStatus == PartnerStatus.PENDING -> "Invitation sent again"
                    else -> "They've already answered"
                }
            )
        }
    }

    private fun turnOnPartnerOnly(email: String) {
        PartnerAlerts.record(this, PartnerEvent.CHANGED_TO_PARTNER) // before the change, so a partner being replaced hears too
        val isFirst = partner.isEmpty()
        changePartner(email)
        prefConfig.changeMethod = ChangeMethod.PARTNER
        newOnlyPartner = null
        refresh()
        if (isFirst) offerEmailAlerts() else showMessage("Only codes sent to your ${setupFor.contact} will work now")
    }

    private fun updatePartnerAlerts(on: Boolean) {
        when {
            on -> { partnerJustAdded = false; emailAlertsError = null; confirmEmailAlerts = true }
            else -> gate.weaken(
                "Turn off email alerts?",
                "$partner won't be told if protection stops or is turned off, or if the app is uninstalled. If they've been getting alerts, we'll email them to say they've stopped." +
                        if (changeMethod.needsCode) " They can still be sent unlock codes." else "",
                "Turn off", event = null // the API tells them
            ) { turnOffEmailAlerts() }
        }
    }

    private fun turnOffEmailAlerts() {
        PartnerAlerts.turnOffEmailAlerts(this)
        refresh()
        showMessage("Email alerts are off")
    }

    private fun turnOnEmailAlerts(name: String) {
        turningOnAlerts = true
        emailAlertsError = null
        lifecycleScope.launch {
            val failure = withContext(Dispatchers.IO) { runCatching { PartnerAlerts.turnOnEmailAlerts(applicationContext, name) } }.exceptionOrNull()
            turningOnAlerts = false
            refresh()
            if (failure == null) {
                confirmEmailAlerts = false
                showMessage(if (partnerStatus == PartnerStatus.CONFIRMED) "Email alerts are on" else "We've emailed them to ask if they accept")
            } else {
                emailAlertsError = when {
                    failure is ApiClient.TooManyRequests -> "We can't send any more invitations right now. Please try again later."
                    !isOnline() -> "You're not connected to the internet. Connect, then try again."
                    else -> "We couldn't turn on email alerts. Please try again later."
                }
            }
        }
    }

    private fun isOnline(): Boolean = getSystemService(ConnectivityManager::class.java)?.activeNetwork != null

    private fun saveAskOnOpen(on: Boolean) {
        prefConfig.askPasswordOnOpen = on
        refresh()
        showMessage(if (on) "The password is needed to open the app" else "The app opens without the password")
    }

    private fun turnOnUninstallProtection() {
        explainUninstallProtection = false
        if (UninstallProtection.isAdminActive(this)) onAdminActivated()
        else runCatching { adminLauncher.launch(UninstallProtection.requestAdminIntent(this)) }
            .onFailure { showMessage("This phone doesn't support uninstall protection") }
    }

    private fun onAdminActivated() {
        prefConfig.uninstallProtectionEnabled = true
        refresh()
        if (AppBlocking.hasAccess(this)) showMessage("Uninstall protection is on") else openAccessibilitySettings(this)
    }

    private fun confirmUninstallProtectionOff() = gate.weaken(
        "Turn off uninstall protection?", "Anyone using this phone will be able to uninstall ${AppConstants.APP_NAME}.",
        "Turn off", PartnerEvent.UNINSTALL_PROTECTION_TURNED_OFF
    ) {
        UninstallProtection.turnOff(this, prefConfig)
        refresh()
        showMessage("Uninstall protection is off")
    }

    // ---- UI ----

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun LockScreen() {
        PullToRefreshBox(isRefreshing = pullRefreshing, onRefresh = ::onPullToRefresh, modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.screen),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                UnlockMethodSection()

                SectionHeader(setupFor.contactTitle)
                PartnerGroup()

                if (UninstallProtection.isSupported(this@LockActivity)) {
                    SectionHeader("Uninstalling")
                    UninstallProtectionGroup()
                }

                if (hasPassword || changeMethod.needsCode) {
                    SectionHeader("Opening the app")
                    PasswordGroup()
                }

                SectionHeader("Strict protection")
                SettingsGroup {
                    if (BuildConfig.STRICT_MODE) {
                        SettingsRow(
                            icon = Icons.Default.Tune,
                            title = "Protection level",
                            summary = prefConfig.protectionLevel.title,
                            onClick = { StrictFeature.openProtectionLevel(this@LockActivity) }
                        )
                    } else {
                        SettingsRow(
                            icon = Icons.Default.Tune,
                            title = "Get Strict protection",
                            summary = "A separate version that can't be uninstalled or turned off without your password. You set it up from a computer.",
                            onClick = {
                                if (!Links.open(this@LockActivity, AppConstants.STRICT_MODE_WEBSITE)) showMessage("No browser found")
                            }
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun UnlockMethodSection() {
        val methodSet = changeMethod.needsCode || hasPassword
        val recommended = if (setupFor == SetupFor.SELF) ChangeMethod.DELAY else ChangeMethod.PASSWORD
        Text(
            "Choose what it takes to turn off or unblock anything.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.xs)
        )
        if (!methodSet) {
            InfoBanner(
                icon = Icons.Default.LockOpen,
                title = "Not locked",
                message = "Anyone using this phone can turn protection off straight away.",
                tone = Tone.WARNING
            )
        }
        SettingsGroup(Modifier.selectableGroup()) {
            ChangeMethod.entries.forEachIndexed { i, method ->
                if (i > 0) GroupDivider()
                RadioRow(
                    title = method.title(setupFor) + if (!methodSet && method == recommended) " (recommended)" else "",
                    summary = method.summary(setupFor),
                    selected = methodSet && method == changeMethod,
                    onClick = { onMethodChosen(method) }
                )
            }
        }
        if (methodSet) {
            SettingsGroup {
                if (changeMethod == ChangeMethod.DELAY) {
                    SettingsRow(
                        icon = Icons.Default.HourglassEmpty,
                        title = "Create an unlock code",
                        summary = "Works in 3 days, for 24 hours. Save it yourself, because you won't see it again.",
                        onClick = { creatingToken = true }
                    )
                    GroupDivider()
                }
                SettingsRow(
                    icon = Icons.Default.LockOpen,
                    title = "Remove the unlock method",
                    summary = when {
                        changeMethod == ChangeMethod.PARTNER -> "Needs a code from your ${setupFor.contact}"
                        changeMethod == ChangeMethod.DELAY -> "Needs an unlock code"
                        else -> "Needs your app password"
                    },
                    onClick = ::onRemoveMethod
                )
            }
        }
    }

    @Composable
    private fun PartnerGroup() {
        SettingsGroup {
            SettingsRow(
                icon = Icons.Default.Handshake,
                title = if (partner.isEmpty()) "Add ${setupFor.aContact}" else partner,
                summary = partnerSummary(),
                onClick = { partnerSheet = PartnerPurpose.EDIT }
            )
            if (partner.isNotEmpty()) {
                GroupDivider()
                SwitchRow(
                    icon = Icons.Default.Email,
                    title = "Email them alerts",
                    summary = if (partnerAlertsOn) partnerAlertsSummary() else "Off. Turn on to tell them if protection stops or the app is uninstalled.",
                    checked = partnerAlertsOn,
                    onCheckedChange = ::updatePartnerAlerts
                )
            }
            if (partner.isNotEmpty() && partnerStatus == PartnerStatus.PENDING) {
                GroupDivider()
                SettingsRow(
                    icon = Icons.Default.Email,
                    title = "Resend invitation",
                    summary = "If they can't find our email. Ask them to check their spam folder too.",
                    enabled = !resending,
                    onClick = ::resendInvitation
                )
            }
        }
    }

    @Composable
    private fun PasswordGroup() {
        SettingsGroup {
            SettingsRow(
                icon = Icons.Default.Key,
                title = if (hasPassword) "App password" else "Set an app password",
                summary = when {
                    !hasPassword -> "Stops other people opening this app"
                    changeMethod.needsCode -> "On. Turning protection off needs an unlock code instead."
                    else -> "Change it or turn it off"
                },
                onClick = ::startPasswordFlow
            )
            if (hasPassword) {
                GroupDivider()
                SwitchRow(
                    icon = Icons.Default.Lock,
                    title = "Ask when opening the app",
                    summary = (if (askOnOpen) "The app opens with your password." else "The app opens without your password.") +
                            if (changeMethod.needsCode) " Turning protection off always needs an unlock code."
                            else " Turning protection off always needs it.",
                    checked = askOnOpen,
                    onCheckedChange = { on -> if (on) saveAskOnOpen(true) else confirmOpenWithoutPassword = true }
                )
            }
        }
    }

    @Composable
    private fun UninstallProtectionGroup() {
        SettingsGroup {
            SwitchRow(
                icon = Icons.Default.Lock,
                title = "Uninstall protection",
                summary = when (uninstallProtection) {
                    UninstallProtectionStatus.ON ->
                        if (changeMethod.needsCode || hasPassword) "The app can't be uninstalled until this is turned off."
                        else "On, but anyone can turn it off here. Set up an unlock method above to prevent that."
                    UninstallProtectionStatus.STOPPED -> "Stopped, because some of its access was turned off. Turn it back on."
                    UninstallProtectionStatus.OFF -> "Stop ${AppConstants.APP_NAME} being uninstalled."
                },
                checked = uninstallProtection == UninstallProtectionStatus.ON,
                onCheckedChange = { on -> if (on) explainUninstallProtection = true else confirmUninstallProtectionOff() }
            )
            if (uninstallProtection == UninstallProtectionStatus.STOPPED) {
                GroupDivider()
                SettingsRow(Icons.Default.Close, "Leave it off", "Stop being told about it", onClick = ::confirmUninstallProtectionOff)
            }
        }
    }

    private fun partnerSummary(): String = when {
        partner.isNotEmpty() && changeMethod.needsCode -> "Can give you unlock codes"
        partner.isNotEmpty() -> "Can give you unlock codes, if you change the unlock method to use them"
        setupFor == SetupFor.SELF -> "Someone you trust, who can give you an unlock code without the 3-day wait.\n\nThey can also be notified if you disable any protections or uninstall the app (opt in)."
        else -> "Get unlock codes sent to your own email, without the 3-day wait."
    }

    private fun partnerAlertsSummary(): String = when {
        prefConfig.partnerUserName.isEmpty() ->
            if (setupFor == SetupFor.SELF) "Tap the email address above and add your name to start email alerts"
            else "Tap the email address above and add the name of the person using this phone to start email alerts"
        partnerStatus == PartnerStatus.CONFIRMED -> "Alerts are being delivered"
        partnerStatus == PartnerStatus.STOPPED -> "Not getting alerts. They declined or stopped them."
        partnerStatus == PartnerStatus.PENDING -> "Waiting for them to accept email alerts"
        else -> "Waiting for a connection to set up email alerts"
    }

    private fun webViewWarning(): String =
        if (prefConfig.activityWebOn) "\n\nYou won't be able to view activity on the web any more, and the copy there will be deleted." else ""

    @Composable
    private fun Dialogs() {
        when (passwordStep) {
            PasswordStep.VERIFY_CURRENT -> PasswordPromptSheet(
                title = "Enter current password",
                message = "To change or remove your app password, enter the current one first.",
                confirmLabel = "Continue",
                onSubmit = { input ->
                    Authentication.validatePassword(prefConfig.appPassword, input).also { ok ->
                        if (ok) passwordStep = PasswordStep.SET_NEW
                    }
                },
                onDismiss = { passwordStep = PasswordStep.NONE }
            )
            PasswordStep.SET_NEW -> NewPasswordSheet()
            PasswordStep.CONFIRM_REMOVE -> ConfirmSheet(
                title = "Turn off the password?",
                message = PartnerAlerts.withEmailWarning(
                    prefConfig,
                    "Anyone using this phone will be able to open ${AppConstants.APP_NAME} and see its settings and recorded activity.\n\n" +
                            (if (changeMethod.needsCode) "Turning off or unblocking anything will still need an unlock code."
                            else "They'll also be able to turn off protection and unblock sites and apps.") + webViewWarning()
                ),
                confirmLabel = "Turn off password",
                destructive = true,
                onConfirm = ::removePassword,
                onDismiss = { passwordStep = PasswordStep.NONE }
            )
            PasswordStep.NONE -> Unit
        }

        gate.Dialog()
        if (explainUninstallProtection) {
            UninstallProtectionSheet(
                needsAccessibility = !AppBlocking.hasAccess(this),
                onAgree = ::turnOnUninstallProtection,
                onDismiss = { explainUninstallProtection = false }
            )
        }
        if (creatingToken) CreateTokenSheet(onDismiss = { creatingToken = false })
        if (removingUnlockMethod) {
            ApproveChangeSheet(
                title = "Remove the unlock method?",
                message = "Anyone using this phone will be able to turn off protection and unblock sites and apps straight away." +
                        if (hasPassword) "\n\nYour app password will be removed too, so anyone can open ${AppConstants.APP_NAME} and see its settings and recorded activity." + webViewWarning() else "",
                confirmLabel = "Remove",
                event = null, // removeUnlockMethod reports it
                warnOfEmail = true,
                destructive = true,
                offerPassword = false,
                onApproved = ::removeUnlockMethod,
                onDismiss = { removingUnlockMethod = false }
            )
        }
        newMethod?.let { method ->
            val delay = method == ChangeMethod.DELAY
            ApproveChangeSheet(
                title = if (delay && changeMethod == ChangeMethod.PARTNER) "Allow 3-day codes too?" else if (delay) "Turn on the 3-day delay?" else "Use the app password instead?",
                message = if (delay) "To turn off or unblock anything, including this delay, you'll create an unlock code, save it, then wait 3 days before you can use it.\n\nTo skip the wait, you'll need a code from ${setupFor.aContact}. Your password won't skip the wait."
                else if (hasPassword) "You'll be able to turn things off straight away with your app password."
                else "Next, you'll create an app password. Once it's saved, you'll be able to turn things off straight away with it.",
                confirmLabel = if (delay) "Turn on" else if (hasPassword) "Change" else "Continue",
                event = PartnerEvent.changedTo(method).takeIf { delay || hasPassword }, // otherwise reported once the password is saved
                warnOfEmail = true,
                offerPassword = false,
                onApproved = {
                    newMethod = null
                    if (!delay && !hasPassword) {
                        switchingToPassword = true
                        passwordStep = PasswordStep.SET_NEW
                        return@ApproveChangeSheet
                    }
                    if (delay && partner.isEmpty()) partnerSheet = PartnerPurpose.SET_UP_DELAY
                    prefConfig.changeMethod = method
                    refresh()
                    showMessage(if (delay) "The 3-day delay is on" else "Your app password is used now")
                },
                onDismiss = { newMethod = null }
            )
        }
        partnerSheet?.let { purpose ->
            PartnerSheet(
                current = partner,
                currentName = prefConfig.partnerUserName,
                purpose = purpose,
                setupFor = setupFor,
                alertsOn = partnerAlertsOn,
                givesCodes = changeMethod.needsCode || purpose == PartnerPurpose.PARTNER_ONLY,
                approval = if (changeMethod.needsCode) "an unlock code" else if (hasPassword) "your app password" else null,
                onSave = { name, email ->
                    partnerSheet = null
                    if (name != prefConfig.partnerUserName) {
                        prefConfig.partnerUserName = name
                        PartnerSyncWorker.runSoon(this)
                        refresh()
                    }
                    when {
                        purpose == PartnerPurpose.SET_UP_DELAY -> savePartner(email)
                        purpose == PartnerPurpose.PARTNER_ONLY -> newOnlyPartner = email
                        email != partner -> newPartner = email
                    }
                },
                // With partner-only, removing them would make unlocking impossible.
                onRemove = { partnerSheet = null; removingPartner = true }.takeIf { purpose != PartnerPurpose.PARTNER_ONLY && changeMethod != ChangeMethod.PARTNER },
                onDismiss = { partnerSheet = null }
            )
        }
        if (confirmEmailAlerts) {
            EmailAlertsSheet(
                partner = partner,
                currentName = prefConfig.partnerUserName,
                setupFor = setupFor,
                justAdded = partnerJustAdded,
                sending = turningOnAlerts,
                error = emailAlertsError,
                onTurnOn = ::turnOnEmailAlerts,
                onDismiss = {
                    confirmEmailAlerts = false
                    if (partnerJustAdded) showMessage("Saved. You can turn on email alerts later.")
                }
            )
        }
        if (removingPartner) {
            // Otherwise the alerts could be stopped just before turning everything off.
            ApproveChangeSheet(
                title = "Remove your ${setupFor.contact}?",
                message = (if (partnerAlertsOn) "$partner will be told, and won't get any more alerts." else "$partner will be removed from this phone.") +
                        (if (changeMethod.needsCode) " You'll only be able to use codes created 3 days earlier." else "") +
                        if (prefConfig.activityWebOn) " Their link to this phone's activity will stop working, and the copy on the web will be deleted." else "",
                confirmLabel = "Remove",
                event = null, // the API tells them
                destructive = true,
                offerPassword = false,
                onApproved = { removingPartner = false; savePartner("") },
                onDismiss = { removingPartner = false }
            )
        }
        newOnlyPartner?.let { email ->
            val title = "Only accept codes from your ${setupFor.contact}?"
            val message = "A code sent to $email will be the only way to turn off or unblock anything, including this setting. " +
                    "Your password and 3-day codes won't work." +
                    if (prefConfig.activityWebOn && email != partner) "\n\nWe'll email them a link to view this phone's activity. The link we sent to $partner will stop working." else ""
            // Already a partner on the 3-day delay: this only takes a way out away, so it doesn't need approval.
            if (changeMethod == ChangeMethod.DELAY && email == partner) {
                ConfirmSheet(title, PartnerAlerts.withEmailWarning(prefConfig, message), "Turn on", onConfirm = { turnOnPartnerOnly(email) }, onDismiss = { newOnlyPartner = null })
            } else {
                ApproveChangeSheet(
                    title = title, message = message, confirmLabel = "Turn on", event = null, offerPassword = false, // turnOnPartnerOnly reports it
                    warnOfEmail = true,
                    onApproved = { turnOnPartnerOnly(email) },
                    onDismiss = { newOnlyPartner = null }
                )
            }
        }
        newPartner?.let { email ->
            // Otherwise the delay could be skipped by entering your own address.
            ApproveChangeSheet(
                title = if (partner.isEmpty()) "Add this ${setupFor.contact}?" else "Change your ${setupFor.contact}?",
                message = "New address: $email" +
                        (if (!partnerAlertsOn) "" else "\n\nWe'll ask them to accept email alerts" + if (partner.isEmpty()) "." else ", and tell your current ${setupFor.contact} they've been replaced.") +
                        (if (changeMethod.needsCode) "\n\nUnlock codes sent here will work straight away on this phone." else "") +
                        if (prefConfig.activityWebOn) "\n\nWe'll email them a link to view this phone's activity. The link we sent to $partner will stop working." else "",
                confirmLabel = if (partner.isEmpty()) "Add" else "Change",
                event = null, // the API tells the old partner
                offerPassword = false,
                onApproved = { savePartner(email) },
                onDismiss = { newPartner = null }
            )
        }
        if (confirmOpenWithoutPassword) {
            // Always the password, even with unlock codes: this is about who can open the app, not weakening protection.
            PasswordPromptSheet(
                title = "Open without the password?",
                message = "Anyone using this phone will be able to open ${AppConstants.APP_NAME} and see its settings and recorded activity.\n\n" +
                        (if (changeMethod.needsCode) "Turning off or unblocking anything will still need an unlock code."
                        else "Turning off or unblocking anything will still need the password, every time."),
                confirmLabel = "Turn off",
                onSubmit = { input ->
                    Authentication.validatePassword(prefConfig.appPassword, input).also { ok ->
                        if (ok) { confirmOpenWithoutPassword = false; saveAskOnOpen(false) }
                    }
                },
                onDismiss = { confirmOpenWithoutPassword = false }
            )
        }
    }

    @Composable
    private fun NewPasswordSheet() {
        var password by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        val exists = hasPassword

        fun save() {
            error = Authentication.newPasswordError(password, confirm, ActivityWebView.minPasswordLength(prefConfig))
            if (error == null) {
                prefConfig.appPassword = password
                if (switchingToPassword) {
                    PartnerAlerts.record(this, PartnerEvent.CHANGED_TO_PASSWORD)
                    prefConfig.changeMethod = ChangeMethod.PASSWORD
                    switchingToPassword = false
                }
                passwordStep = PasswordStep.NONE
                refresh()
                showMessage(if (exists) "Password changed" else "Password set")
            }
        }

        AppSheet(
            title = if (exists) "Change password" else "Create an app password",
            confirmLabel = "Save",
            onConfirm = ::save,
            onDismiss = { passwordStep = PasswordStep.NONE; switchingToPassword = false },
            confirmEnabled = password.isNotEmpty()
        ) {
                    Text(
                        if (changeMethod.needsCode && !switchingToPassword) "You'll need this to open ${AppConstants.APP_NAME}. Turning protection off needs an unlock code instead."
                        else "You'll need this to open the app, and to turn off or unblock anything. Keep it somewhere safe.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (prefConfig.activityWebOn) {
                        Text(
                            "It also encrypts your activity on the web, so it needs at least ${ActivityWebView.MIN_PASSWORD_LENGTH} characters. " +
                                    "Activity that's already there keeps the old password. If someone else knows the old one, turn View on the web off and on again to delete it.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    PasswordField(password, { password = it; error = null }, "New password", imeAction = ImeAction.Next)
                    PasswordField(confirm, { confirm = it; error = null }, "Confirm password", error = error, onImeAction = ::save)
                    if (exists) {
                        TextButton(
                            onClick = {
                                if (strictActive) {
                                    error = "Remove Strict protection before turning off the password"
                                } else {
                                    passwordStep = PasswordStep.CONFIRM_REMOVE
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Turn off password", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        }
                    }
        }
    }

    companion object {
        /** [TASK_PASSWORD], [TASK_PARTNER], [TASK_CHOOSE_METHOD], or the name of the [ChangeMethod] to set up. */
        private const val EXTRA_TASK = "Task"
        private const val TASK_PASSWORD = "AppPassword"
        private const val TASK_PARTNER = "Partner"
        private const val TASK_CHOOSE_METHOD = "ChooseMethod"
        /** Keeps the refresh indicator up long enough to be seen when there's nothing to wait for. */
        private const val MIN_REFRESH_MILLIS = 500L

        /** Opens the screen ready to set or change the app password. */
        fun setPasswordIntent(context: Context): Intent = taskIntent(context, TASK_PASSWORD)

        /** Opens the screen ready to add or change the partner. */
        fun editPartnerIntent(context: Context): Intent = taskIntent(context, TASK_PARTNER)

        fun chooseMethodIntent(context: Context): Intent = taskIntent(context, TASK_CHOOSE_METHOD)

        /** Starts the steps to set up [method]. */
        fun setUpIntent(context: Context, method: ChangeMethod): Intent = taskIntent(context, method.name)

        private fun taskIntent(context: Context, task: String): Intent = Intent(context, LockActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            .putExtra(EXTRA_TASK, task)
    }
}
