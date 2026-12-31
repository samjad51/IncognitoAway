package com.smajenterprise.incognitoaway.feature.settings.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.compose.setContent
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
import com.smajenterprise.incognitoaway.feature.protection.ui.StrictFeature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences

    private enum class PasswordStep { NONE, VERIFY_CURRENT, SET_NEW, CONFIRM_REMOVE }

    private var level by mutableStateOf(ProtectionLevel.BASIC)
    private var hasPassword by mutableStateOf(false)
    private var iconHidden by mutableStateOf(false)
    private var strictActive by mutableStateOf(false)
    private var alertsOn by mutableStateOf(true)
    private var alertsAllowed by mutableStateOf(true)

    private var passwordStep by mutableStateOf(PasswordStep.NONE)
    private val gate = ChangeGate()
    private var setupFor by mutableStateOf(SetupFor.SELF)
    private var changeMethod by mutableStateOf(ChangeMethod.PASSWORD)
    private var choosingSetupFor by mutableStateOf(false)
    private var choosingMethod by mutableStateOf(false)
    /** Chosen, but not approved yet. */
    private var newMethod by mutableStateOf<ChangeMethod?>(null)
    private var partner by mutableStateOf("")
    private var partnerStatus by mutableStateOf<PartnerStatus?>(null)
    private var statusListener: SharedPreferences.OnSharedPreferenceChangeListener? = null
    private var removingPartner by mutableStateOf(false)
    /** Why the partner's email is being asked for, or null if it isn't. */
    private var partnerSheet by mutableStateOf<PartnerPurpose?>(null)
    /** Entered, but not approved yet. */
    private var newPartner by mutableStateOf<String?>(null)
    /** The partner to switch to partner-only with, once the address has been checked. */
    private var newOnlyPartner by mutableStateOf<String?>(null)
    private var resending by mutableStateOf(false)
    private var creatingToken by mutableStateOf(false)
    private var askOnOpen by mutableStateOf(true)
    private var confirmOpenWithoutPassword by mutableStateOf(false)
    private var confirmHideIcon by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)
        refresh()

        if (intent.getStringExtra(FLAG_OPEN_DIALOG) == OPEN_PASSWORD_DIALOG) startPasswordFlow()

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
        if (intent.getStringExtra(FLAG_OPEN_DIALOG) == OPEN_PASSWORD_DIALOG) startPasswordFlow()
    }

    override fun onStart() {
        super.onStart()
        statusListener = prefConfig.watchPartnerStatus(::refresh)
        // Finds out whether the partner has answered since the last check-in.
        if (prefConfig.accountabilityPartner.isNotEmpty() && partnerStatus != PartnerStatus.CONFIRMED) PartnerSyncWorker.runSoon(this)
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
        partnerStatus = PartnerAlerts.status(prefConfig)
        iconHidden = prefConfig.appIconHidden()
        strictActive = DeviceOwnerManager(applicationContext).isDeviceOwner()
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

    private fun savePartner(email: String) {
        PartnerAlerts.setPartner(this, email)
        partnerSheet = null
        newPartner = null
        refresh()
        showMessage(if (email.isEmpty()) "Accountability partner removed" else "Saved. We'll email them to ask if they accept.")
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
        PartnerAlerts.setPartner(this, email)
        prefConfig.changeMethod = ChangeMethod.PARTNER
        newOnlyPartner = null
        refresh()
        showMessage("Only your partner's codes will work now")
    }

    private fun updateAlerts(on: Boolean) {
        if (on) saveAlerts(true)
        else gate.weaken(
            "Turn off protection alerts?",
            if (partner.isEmpty()) "You won't be told if protection stops working." else "You won't be told on this phone if protection stops working. Your partner will still get emails.",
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

    private fun saveAskOnOpen(on: Boolean) {
        prefConfig.askPasswordOnOpen = on
        refresh()
        showMessage(if (on) "The password is needed to open the app" else "The app opens without the password")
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
                GroupDivider()
                SwitchRow(
                    icon = Icons.Default.NotificationsActive,
                    title = "Protection alerts",
                    summary = if (alertsOn && !alertsAllowed) "Allow notifications for this app, including \"Protection status\"."
                    else "Get a notification on this phone if something stops working.",
                    checked = alertsOn && alertsAllowed,
                    onCheckedChange = ::updateAlerts
                )
            }

            SectionHeader("Setup")
            SettingsGroup {
                SettingsRow(Icons.Default.People, "Set up for", if (setupFor == SetupFor.SELF) "Me" else "Someone else", onClick = { choosingSetupFor = true })
                GroupDivider()
                SettingsRow(
                    icon = Icons.Default.LockClock,
                    title = "Disabling protection",
                    summary = when {
                        changeMethod == ChangeMethod.PARTNER -> "Needs a code from your accountability partner"
                        changeMethod == ChangeMethod.DELAY -> if (partner.isEmpty()) "Needs an unlock code created 3 days earlier" else "Needs an unlock code"
                        hasPassword -> "Needs your app password"
                        else -> "Not protected. Set an app password."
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
                GroupDivider()
                SettingsRow(
                    icon = Icons.Default.Handshake,
                    title = "Accountability partner",
                    summary = partnerSummary(),
                    onClick = { partnerSheet = PartnerPurpose.EDIT }
                )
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

            SectionHeader("Appearance")
            SettingsGroup { ThemePicker() }

            SectionHeader("Security")
            SettingsGroup {
                SettingsRow(
                    icon = Icons.Default.Key,
                    title = "App password",
                    summary = when {
                        hasPassword && changeMethod.needsCode -> "On. Disabling protection needs an unlock code instead."
                        hasPassword -> "On. Always needed to turn off or unblock anything."
                        else -> "Off. We recommend setting one."
                    },
                    onClick = ::startPasswordFlow
                )
                if (hasPassword) {
                    GroupDivider()
                    SwitchRow(
                        icon = Icons.Default.Lock,
                        title = "Ask when opening the app",
                        summary = (if (askOnOpen) "The app opens with your password." else "The app opens without your password.") +
                                if (changeMethod.needsCode) " Disabling protection always needs an unlock code."
                                else " Disabling protection always needs it.",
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
        partner.isEmpty() -> "Not set. Someone who's emailed if protection stops or is turned off" +
                if (changeMethod.needsCode) ", and who can give you an unlock code." else "."
        prefConfig.partnerUserName.isEmpty() -> "$partner\nAdd your name to turn on email alerts"
        else -> "$partner\n" + when (partnerStatus) {
            PartnerStatus.CONFIRMED -> "Getting email alerts"
            PartnerStatus.STOPPED -> "Not getting alerts. They declined or stopped them."
            PartnerStatus.PENDING -> "Waiting for them to accept email alerts"
            null -> "Waiting for a connection to set up email alerts"
        }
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
                message = "Anyone using this phone will be able to open ${AppConstants.APP_NAME} and see its settings and recorded activity.\n\n" +
                        if (changeMethod.needsCode) "Turning off or unblocking anything will still need an unlock code."
                        else "They'll also be able to turn off protection and unblock sites and apps.",
                confirmLabel = "Turn off password",
                destructive = true,
                onConfirm = ::removePassword,
                onDismiss = { passwordStep = PasswordStep.NONE }
            )
            PasswordStep.NONE -> Unit
        }

        gate.Dialog()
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
            ChoiceSheet(
                title = "Disabling protection",
                options = ChangeMethod.entries.map { Triple(it, it.title, it.summary) },
                current = changeMethod,
                note = {
                    val recommended = if (setupFor == SetupFor.SELF) ChangeMethod.DELAY else ChangeMethod.PASSWORD
                    "You can always add protection straight away.\n\n" +
                            if (it == ChangeMethod.PARTNER) "Be careful: if your partner's email is wrong or they can't be reached, you won't be able to turn anything off."
                            else "Best for ${if (setupFor == SetupFor.SELF) "you" else "someone else"}: ${recommended.title}."
                },
                onSave = {
                    choosingMethod = false
                    if (it == ChangeMethod.PARTNER) { if (it != changeMethod) partnerSheet = PartnerPurpose.PARTNER_ONLY }
                    else if (it != changeMethod) newMethod = it
                },
                onDismiss = { choosingMethod = false }
            )
        }
        newMethod?.let { method ->
            val delay = method == ChangeMethod.DELAY
            ApproveChangeSheet(
                title = if (delay && changeMethod == ChangeMethod.PARTNER) "Allow 3-day codes too?" else if (delay) "Turn on the 3-day delay?" else "Go back to the app password?",
                message = if (delay) "To turn off or unblock anything, including this delay, you'll need an unlock code you created 3 days earlier, or one from an accountability partner. Your password won't skip the wait."
                else if (hasPassword) "You'll be able to turn things off straight away with your app password."
                else "Anyone will be able to turn things off straight away, because no app password is set.",
                confirmLabel = if (delay) "Turn on" else "Change",
                event = PartnerEvent.changedTo(method),
                offerPassword = false,
                onApproved = {
                    newMethod = null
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
        if (removingPartner) {
            // Otherwise the alerts could be stopped just before turning everything off.
            ApproveChangeSheet(
                title = "Remove your partner?",
                message = "$partner will be told, and won't get any more alerts." +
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
            val title = "Is this email correct?"
            val message = "$email\n\nCheck every letter. This will be the only way to turn off or unblock anything, including this setting. " +
                    "Your password and 3-day codes won't work.\n\n" +
                    "If the address is wrong, or your partner can't open its emails, you'll be locked out of these changes" +
                    (if (strictActive) ". Because Strict is on, the only way out would be a factory reset." else ".") +
                    if (email == partner && partnerStatus == PartnerStatus.CONFIRMED) ""
                    else "\n\nThey haven't accepted your invitation yet, so we don't know that our emails reach them. It's safer to wait until they do."
            // Already a partner on the 3-day delay: this only takes a way out away, so it doesn't need approval.
            if (changeMethod == ChangeMethod.DELAY && email == partner) {
                ConfirmSheet(title, message, "Yes, turn on", onConfirm = { turnOnPartnerOnly(email) }, onDismiss = { newOnlyPartner = null })
            } else {
                ApproveChangeSheet(
                    title = title, message = message, confirmLabel = "Yes, turn on", event = null, offerPassword = false, // turnOnPartnerOnly reports it
                    onApproved = { turnOnPartnerOnly(email) },
                    onDismiss = { newOnlyPartner = null }
                )
            }
        }
        newPartner?.let { email ->
            // Otherwise the delay could be skipped by entering your own address.
            ApproveChangeSheet(
                title = if (partner.isEmpty()) "Add this partner?" else "Change your partner?",
                message = "New address: $email\n\nCheck every letter. We'll ask them to accept email alerts" +
                        (if (partner.isEmpty()) "." else ", and tell your current partner they've been replaced.") +
                        (if (changeMethod.needsCode) " Unlock codes sent here will work straight away on this phone." else "") +
                        if (changeMethod == ChangeMethod.PARTNER) " If it's wrong, you won't be able to turn anything off." else "",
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
        onDismiss: () -> Unit
    ) {
        var selected by remember { mutableStateOf(current) }
        AppSheet(title, "Save", { onSave(selected) }, onDismiss) {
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
                passwordStep = PasswordStep.NONE
                refresh()
                showMessage(if (exists) "Password changed" else "Password set")
            }
        }

        AppSheet(
            title = if (exists) "Change password" else "Set an app password",
            confirmLabel = "Save",
            onConfirm = ::save,
            onDismiss = { passwordStep = PasswordStep.NONE },
            confirmEnabled = password.isNotEmpty()
        ) {
                    Text(
                        if (changeMethod.needsCode) "You'll need this to open ${AppConstants.APP_NAME}. Disabling protection needs an unlock code instead."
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

        /** Opens Settings ready to set or change the app password, reusing the screen if it's already open. */
        fun setPasswordIntent(context: Context): Intent = Intent(context, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(FLAG_OPEN_DIALOG, OPEN_PASSWORD_DIALOG)
    }
}
