package com.smajenterprise.incognitoaway.feature.settings.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.smajenterprise.incognitoaway.core.ui.components.openAccessibilitySettings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.core.model.ProtectionLevel
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.model.ThemeMode
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.security.Authentication
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.Links
import com.smajenterprise.incognitoaway.core.ui.components.PasswordField
import com.smajenterprise.incognitoaway.core.ui.components.PasswordPromptSheet
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.SheetOption
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.SwitchRow
import com.smajenterprise.incognitoaway.core.ui.components.openAppNotificationSettings
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.core.ui.theme.ThemeSetting
import com.smajenterprise.incognitoaway.feature.about.ui.AboutActivity
import com.smajenterprise.incognitoaway.feature.changelock.ui.ApproveChangeSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.changelock.ui.CreateTokenSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.EmailAlertsSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.PartnerPurpose
import com.smajenterprise.incognitoaway.feature.changelock.ui.PartnerSheet
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import com.smajenterprise.incognitoaway.feature.help.ui.HelpActivity
import com.smajenterprise.incognitoaway.feature.partneralerts.data.PartnerAlertsApi
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerStatus
import com.smajenterprise.incognitoaway.feature.partneralerts.service.PartnerSyncWorker
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.protection.ui.StrictFeature
import com.smajenterprise.incognitoaway.feature.uninstallprotection.domain.UninstallProtection
import com.smajenterprise.incognitoaway.feature.uninstallprotection.domain.UninstallProtectionStatus
import com.smajenterprise.incognitoaway.feature.uninstallprotection.ui.UninstallProtectionSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences

    /** The options for the unlock method. [NONE] is the app password without one being set. */
    private enum class UnlockOption(val method: ChangeMethod?) {
        PASSWORD(ChangeMethod.PASSWORD), DELAY(ChangeMethod.DELAY), PARTNER(ChangeMethod.PARTNER), NONE(null)
    }

    private enum class PasswordStep { NONE, VERIFY_CURRENT, SET_NEW, CONFIRM_REMOVE }

    private var level by mutableStateOf(ProtectionLevel.BASIC)
    private var hasPassword by mutableStateOf(false)
    private var iconHidden by mutableStateOf(false)
    private var strictActive by mutableStateOf(false)
    private var alertsOn by mutableStateOf(true)
    private var alertsAllowed by mutableStateOf(true)

    private var passwordStep by mutableStateOf(PasswordStep.NONE)
    /** Going back to the app password is approved, and takes effect once a password has been created. */
    private var switchingToPassword by mutableStateOf(false)
    private val gate = ChangeGate()
    private var setupFor by mutableStateOf(SetupFor.SELF)
    private var changeMethod by mutableStateOf(ChangeMethod.PASSWORD)
    private var choosingSetupFor by mutableStateOf(false)
    private var removingUnlockMethod by mutableStateOf(false)
    private var choosingMethod by mutableStateOf(false)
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
    private var resending by mutableStateOf(false)
    private var creatingToken by mutableStateOf(false)
    private var askOnOpen by mutableStateOf(true)
    private var confirmOpenWithoutPassword by mutableStateOf(false)
    private var confirmHideIcon by mutableStateOf(false)
    private var uninstallProtection by mutableStateOf(UninstallProtectionStatus.OFF)
    private var explainUninstallProtection by mutableStateOf(false)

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
                AppScaffold(activity = this, title = "Settings", snackbarHostState = snackbarHostState) {
                    SettingsScreen()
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
        when (intent.getStringExtra(FLAG_OPEN_DIALOG)) {
            OPEN_PASSWORD_DIALOG -> startPasswordFlow()
            OPEN_UNLOCK_METHOD_DIALOG -> choosingMethod = true
        }
        intent.removeExtra(FLAG_OPEN_DIALOG)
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
        level = prefConfig.protectionLevel
        hasPassword = prefConfig.appPasswordExists()
        askOnOpen = prefConfig.askPasswordOnOpen
        setupFor = prefConfig.setupFor
        changeMethod = prefConfig.changeMethod
        partner = prefConfig.accountabilityPartner
        partnerAlertsOn = prefConfig.partnerAlertsEnabled
        partnerStatus = PartnerAlerts.status(prefConfig)
        iconHidden = prefConfig.appIconHidden()
        strictActive = DeviceOwnerManager(applicationContext).isDeviceOwner()
        uninstallProtection = UninstallProtection.status(this, prefConfig)
        alertsOn = prefConfig.protectionAlertsEnabled
        alertsAllowed = HealthAlerts.canBeShown(this)
    }

    private fun startPasswordFlow() {
        passwordStep = if (prefConfig.appPasswordExists()) PasswordStep.VERIFY_CURRENT else PasswordStep.SET_NEW
    }

    private fun removePassword() {
        PartnerAlerts.record(this, PartnerEvent.PASSWORD_REMOVED)
        prefConfig.appPassword = ""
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
        prefConfig.askPasswordOnOpen = true // the default for the next password
        removingUnlockMethod = false
        refresh()
        showMessage("Unlock method removed")
    }

    private fun onUnlockOptionChosen(option: UnlockOption) {
        when {
            option == UnlockOption.NONE -> when {
                !changeMethod.needsCode && !hasPassword -> Unit
                strictActive -> showMessage("Remove Strict protection before removing the unlock method")
                else -> removingUnlockMethod = true
            }
            option.method == changeMethod -> if (option == UnlockOption.PASSWORD && !hasPassword) startPasswordFlow()
            option == UnlockOption.PARTNER -> partnerSheet = PartnerPurpose.PARTNER_ONLY
            else -> newMethod = option.method
        }
    }

    private fun savePartner(email: String) {
        val isFirst = partner.isEmpty() && email.isNotEmpty()
        PartnerAlerts.setPartner(this, email)
        partnerSheet = null
        newPartner = null
        refresh()
        if (isFirst) offerEmailAlerts()
        else showMessage(if (email.isEmpty()) "${setupFor.contactTitle} removed" else if (partnerAlertsOn) "Saved. We'll email them to ask if they accept." else "Saved")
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
                    result.exceptionOrNull() is PartnerAlertsApi.TooManyRequests -> "We've emailed them several times today. Try again tomorrow."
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
        PartnerAlerts.setPartner(this, email)
        prefConfig.changeMethod = ChangeMethod.PARTNER
        newOnlyPartner = null
        refresh()
        if (isFirst) offerEmailAlerts() else showMessage("Only codes sent to your ${setupFor.contact} will work now")
    }

    private fun updateAlerts(on: Boolean) {
        if (on) saveAlerts(true)
        else gate.weaken(
            "Turn off alerts on this phone?",
            if (partner.isEmpty() || !partnerAlertsOn) "You won't be told if protection stops working." else "You won't be told on this phone if protection stops working. Your ${setupFor.contact} will still get emails.",
            "Turn off", PartnerEvent.ALERTS_TURNED_OFF
        ) { saveAlerts(false) }
    }

    private fun saveAlerts(on: Boolean) {
        prefConfig.protectionAlertsEnabled = on
        if (on) {
            HealthCheckWorker.reschedule(this)
            if (!alertsAllowed) openAppNotificationSettings(this, packageName)
        } else {
            HealthCheckWorker.reschedule(this) // still runs if there's a partner
            HealthAlerts.clear(this)
        }
        refresh()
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
                    failure is PartnerAlertsApi.TooManyRequests -> "We can't send any more invitations right now. Please try again later."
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

    private fun updateIconHidden(hide: Boolean) {
        if (!prefConfig.setAppIconHidden(hide)) {
            showMessage("Couldn't change the app icon. Please try again.")
        } else {
            showMessage(if (hide) "App icon hidden. It may take a minute to disappear." else "App icon restored")
        }
        refresh()
    }

    // ---- UI ----

    @Composable
    private fun SettingsScreen() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            SectionHeader("Protection")
            SettingsGroup {
                SettingsRow(Icons.Default.People, "Set up for", if (setupFor == SetupFor.SELF) "Me" else "Someone else", onClick = { choosingSetupFor = true })
                GroupDivider()
                if (BuildConfig.STRICT_MODE) {
                    SettingsRow(
                        icon = Icons.Default.Tune,
                        title = "Protection level",
                        summary = level.title,
                        onClick = { StrictFeature.openProtectionLevel(this@SettingsActivity) }
                    )
                } else {
                    SettingsRow(
                        icon = Icons.Default.Tune,
                        title = "Get Strict protection",
                        summary = "Lock your protection in place. Tap to find out more.",
                        onClick = {
                            if (!Links.open(this@SettingsActivity, AppConstants.STRICT_MODE_WEBSITE)) showMessage("No browser found")
                        }
                    )
                }
            }

            SectionHeader("Turning protection off")
            SettingsGroup {
                SettingsRow(
                    icon = Icons.Default.LockClock,
                    title = "Unlock method",
                    summary = when {
                        changeMethod == ChangeMethod.PARTNER -> "Needs a code from your ${setupFor.contact}"
                        changeMethod == ChangeMethod.DELAY -> if (partner.isEmpty()) "Needs an unlock code created 3 days earlier" else "Needs an unlock code"
                        hasPassword -> "Needs your app password"
                        else -> "Protection can be disabled without any password or delay at the moment.\n\nSetup an unlock method."
                    },
                    onClick = { choosingMethod = true }
                )
                if (changeMethod == ChangeMethod.DELAY) {
                    GroupDivider()
                    SettingsRow(
                        icon = Icons.Default.HourglassEmpty,
                        title = "Create an unlock code",
                        summary = "Works in 3 days, for 24 hours",
                        onClick = { creatingToken = true }
                    )
                }
                if (hasPassword) {
                    GroupDivider()
                    SettingsRow(
                        icon = Icons.Default.Key,
                        title = "App password",
                        summary = if (changeMethod.needsCode) "On. Turning protection off needs an unlock code instead." else "Change it or turn it off",
                        onClick = ::startPasswordFlow
                    )
                }
            }

            if (UninstallProtection.isSupported(this@SettingsActivity)) {
                SectionHeader("Uninstalling")
                UninstallProtectionGroup()
            }

            SectionHeader(setupFor.contactTitle)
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

            SectionHeader("This phone")
            SettingsGroup {
                SwitchRow(
                    icon = Icons.Default.NotificationsActive,
                    title = "Alerts on this phone",
                    summary = if (alertsOn && !alertsAllowed) "Allow notifications for this app, including \"Protection status\"."
                    else "Get a push notification on this phone if something stops working.",
                    checked = alertsOn && alertsAllowed,
                    onCheckedChange = ::updateAlerts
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
                GroupDivider()
                SwitchRow(
                    icon = Icons.Default.VisibilityOff,
                    title = "Hide app icon",
                    summary = "Open the app by dialling ${AppConstants.SECRET_CODE_TO_LAUNCH_APP}",
                    checked = iconHidden,
                    onCheckedChange = { hide -> if (hide) confirmHideIcon = true else updateIconHidden(false) }
                )
                GroupDivider()
                ThemePicker()
            }

            SectionHeader("Help & feedback")
            SettingsGroup {
                SettingsRow(Icons.AutoMirrored.Filled.Help, "Help & FAQ", onClick = { startActivity(Intent(this@SettingsActivity, HelpActivity::class.java)) })
                GroupDivider()
                SettingsRow(Icons.Default.Email, "Contact the developer", AppConstants.DEV_EMAIL, onClick = {
                    if (!Links.emailDeveloper(this@SettingsActivity)) showMessage("No email app found")
                })
                GroupDivider()
                if (!BuildConfig.STRICT_MODE) { // the direct build isn't on Google Play
                    SettingsRow(Icons.Default.StarRate, "Rate ${AppConstants.APP_NAME}", onClick = { Links.rateApp(this@SettingsActivity) })
                    GroupDivider()
                }
                SettingsRow(Icons.Default.Share, "Share ${AppConstants.APP_NAME}", onClick = { Links.shareApp(this@SettingsActivity) })
                GroupDivider()
                SettingsRow(Icons.Default.Info, "About", AppConstants.APP_VERSION_TEXT, onClick = {
                    startActivity(Intent(this@SettingsActivity, AboutActivity::class.java))
                })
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

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ThemePicker() {
        val current = ThemeSetting.get(this)
        SettingsRow(
            icon = Icons.Default.DarkMode,
            title = "Theme",
            summary = if (current == ThemeMode.SYSTEM) "Matches this phone's setting" else null
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg)
        ) {
            ThemeMode.entries.forEachIndexed { i, mode ->
                SegmentedButton(
                    selected = mode == current,
                    onClick = { ThemeSetting.set(this@SettingsActivity, mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = i, count = ThemeMode.entries.size)
                ) { Text(mode.title) }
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
                            if (changeMethod.needsCode) "Turning off or unblocking anything will still need an unlock code."
                            else "They'll also be able to turn off protection and unblock sites and apps."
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
        if (choosingSetupFor) {
            ChoiceSheet(
                title = "Who is this set up for?",
                options = SetupFor.entries.map { Triple(it, it.title, it.summary) },
                current = setupFor,
                note = {
                    if (it == SetupFor.SOMEONE_ELSE) "Tell them that ${AppConstants.APP_NAME} is on their phone. Your other settings stay the same."
                    else "Your other settings stay the same."
                },
                onSave = { choosingSetupFor = false; prefConfig.setupFor = it; refresh() },
                onDismiss = { choosingSetupFor = false }
            )
        }
        if (choosingMethod) {
            val recommended = if (setupFor == SetupFor.SELF) ChangeMethod.DELAY else ChangeMethod.PASSWORD
            val settingUp = !changeMethod.needsCode && !hasPassword
            ChoiceSheet(
                title = if (settingUp) "Set up an unlock method" else "Unlock method",
                intro = if (settingUp) "Choose what's needed to turn off or unblock anything. Next, we'll help you set it up." else null,
                confirmLabel = { if (settingUp && it != UnlockOption.NONE) "Next" else "Save" },
                options = UnlockOption.entries.map { option ->
                    val method = option.method
                    if (method == null) Triple(option, "None", "Protection can be disabled without any password or delay.")
                    else Triple(option, method.title(setupFor) + if (settingUp && method == recommended) " (recommended)" else "", method.summary(setupFor))
                },
                current = if (settingUp) UnlockOption.NONE else UnlockOption.entries.first { it.method == changeMethod },
                note = {
                    "Turning on protection is always instant.\n\n" +
                            "Best for ${if (setupFor == SetupFor.SELF) "you" else "someone else"}: ${recommended.title(setupFor)}."
                },
                onSave = { choosingMethod = false; onUnlockOptionChosen(it) },
                onDismiss = { choosingMethod = false }
            )
        }
        if (removingUnlockMethod) {
            ApproveChangeSheet(
                title = "Remove the unlock method?",
                message = "Anyone using this phone will be able to turn off protection and unblock sites and apps straight away." +
                        if (hasPassword) "\n\nYour app password will be removed too, so anyone can open ${AppConstants.APP_NAME} and see its settings and recorded activity." else "",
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
                message = if (delay) "To turn off or unblock anything, including this delay, you'll need to wait 3 days.\n\nTo instantly get an unlock code, you'll need to get a code from ${setupFor.aContact}. Your password won't skip the wait."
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
                        if (changeMethod.needsCode) " You'll only be able to use codes created 3 days earlier." else "",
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
                    "Your password and 3-day codes won't work."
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
                        if (changeMethod.needsCode) "\n\nUnlock codes sent here will work straight away on this phone." else "",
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
        if (confirmHideIcon) {
            HideIconSheet()
        }
    }

    /** Neither way back in works on every phone, so it asks people to try one while the icon is still there. */
    @Composable
    private fun HideIconSheet() {
        var copied by remember { mutableStateOf(false) }
        val link = "https://${AppConstants.URL_TO_LAUNCH_APP}"
        AppSheet(
            title = "Hide the app icon?",
            confirmLabel = "Hide icon",
            onConfirm = { confirmHideIcon = false; updateIconHidden(true) },
            onDismiss = { confirmHideIcon = false }
        ) {
            Text(
                "${AppConstants.APP_NAME} will disappear from your app list. To open it again, either:\n\n" +
                        "• dial ${AppConstants.SECRET_CODE_TO_LAUNCH_APP} in the Phone app, or\n" +
                        "• visit ${AppConstants.URL_TO_LAUNCH_APP}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Try one of these now, before you hide the icon. The code doesn't work on some Samsung phones.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                TextButton(onClick = {
                    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("${AppConstants.APP_NAME} link", link))
                    copied = true
                }) { Text(if (copied) "Copied" else "Copy link") }
                TextButton(onClick = {
                    if (!Links.open(this@SettingsActivity, link)) { confirmHideIcon = false; showMessage("No browser found") }
                }) { Text("Try the link") }
            }
            Text("Protection keeps working while the icon is hidden.", style = MaterialTheme.typography.bodyMedium)
        }
    }

    @Composable
    private fun <T> ChoiceSheet(
        title: String,
        options: List<Triple<T, String, String>>,
        current: T,
        note: (T) -> String,
        onSave: (T) -> Unit,
        onDismiss: () -> Unit,
        intro: String? = null,
        confirmLabel: (T) -> String = { "Save" }
    ) {
        var selected by remember { mutableStateOf(current) }
        AppSheet(title, confirmLabel(selected), { onSave(selected) }, onDismiss) {
            intro?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Column {
                options.forEach { (value, label, summary) -> SheetOption(label, summary, value == selected) { selected = value } }
            }
            Text(note(selected), style = MaterialTheme.typography.bodyMedium)
        }
    }

    @Composable
    private fun NewPasswordSheet() {
        var password by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        val exists = hasPassword

        fun save() {
            error = Authentication.newPasswordError(password, confirm)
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
        const val FLAG_OPEN_DIALOG: String = "OpenDialog"
        const val OPEN_PASSWORD_DIALOG: String = "Password"
        private const val OPEN_UNLOCK_METHOD_DIALOG = "UnlockMethod"

        /** Opens Settings ready to set or change the app password, reusing the screen if it's already open. */
        fun setPasswordIntent(context: Context): Intent = openDialogIntent(context, OPEN_PASSWORD_DIALOG)

        /** Starts choosing an unlock method, followed by the steps to set it up. */
        fun setUpUnlockMethodIntent(context: Context): Intent = openDialogIntent(context, OPEN_UNLOCK_METHOD_DIALOG)

        private fun openDialogIntent(context: Context, dialog: String): Intent = Intent(context, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(FLAG_OPEN_DIALOG, dialog)
    }
}
