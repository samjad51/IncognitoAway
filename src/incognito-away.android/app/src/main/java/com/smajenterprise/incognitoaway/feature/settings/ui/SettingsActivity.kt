package com.smajenterprise.incognitoaway.feature.settings.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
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
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import com.smajenterprise.incognitoaway.feature.help.ui.HelpActivity
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.protection.ui.StrictFeature

class SettingsActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences

    private enum class PasswordStep { NONE, VERIFY_CURRENT, SET_NEW }

    private var level by mutableStateOf(ProtectionLevel.BASIC)
    private var hasPassword by mutableStateOf(false)
    private var iconHidden by mutableStateOf(false)
    private var strictActive by mutableStateOf(false)
    private var alertsOn by mutableStateOf(true)
    private var alertsAllowed by mutableStateOf(true)

    private var passwordStep by mutableStateOf(PasswordStep.NONE)
    private val gate = ChangeGate(this)
    private var setupFor by mutableStateOf(SetupFor.SELF)
    private var changeMethod by mutableStateOf(ChangeMethod.PASSWORD)
    private var choosingSetupFor by mutableStateOf(false)
    private var choosingMethod by mutableStateOf(false)
    /** Chosen, but not approved yet. */
    private var newMethod by mutableStateOf<ChangeMethod?>(null)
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
        iconHidden = prefConfig.appIconHidden()
        strictActive = DeviceOwnerManager(applicationContext).isDeviceOwner()
        alertsOn = prefConfig.protectionAlertsEnabled
        alertsAllowed = HealthAlerts.canBeShown(this)
    }

    private fun startPasswordFlow() {
        passwordStep = if (prefConfig.appPasswordExists()) PasswordStep.VERIFY_CURRENT else PasswordStep.SET_NEW
    }

    private fun updateAlerts(on: Boolean) {
        if (on) saveAlerts(true)
        else gate.weaken("Turn off protection alerts?", "You won't be told if protection stops working.", "Turn off") { saveAlerts(false) }
    }

    private fun saveAlerts(on: Boolean) {
        prefConfig.protectionAlertsEnabled = on
        if (on) {
            HealthCheckWorker.schedule(this)
            if (!alertsAllowed) openAppNotificationSettings(this, packageName)
        } else {
            HealthCheckWorker.cancel(this)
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
                        title = "Upgrade to Strict mode",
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
                    summary = if (alertsOn && !alertsAllowed) "Can't be shown. Allow notifications for this app, including \"Protection status\"."
                    else "Notify on this phone if protection stops working. The alert doesn't say what's wrong.",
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
                    title = "Changing settings",
                    summary = when {
                        changeMethod == ChangeMethod.DELAY -> "Weakening protection needs a token created 3 days earlier"
                        hasPassword -> "Weakening protection always needs your app password"
                        else -> "Not protected. No app password is set."
                    },
                    onClick = { choosingMethod = true }
                )
                if (changeMethod == ChangeMethod.DELAY) {
                    GroupDivider()
                    SettingsRow(
                        icon = Icons.Default.HourglassEmpty,
                        title = "Create a delay token",
                        summary = "Works in 3 days, for 24 hours",
                        onClick = { creatingToken = true }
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
                        hasPassword && changeMethod == ChangeMethod.DELAY -> "On. Weakening protection needs a delay token instead."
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
                                if (changeMethod == ChangeMethod.DELAY) " Weakening protection always needs a delay token."
                                else " Weakening protection always needs it.",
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
                title = "Changing settings",
                options = ChangeMethod.entries.map { Triple(it, it.title, it.summary) },
                current = changeMethod,
                note = {
                    val recommended = if (setupFor == SetupFor.SELF) ChangeMethod.DELAY else ChangeMethod.PASSWORD
                    "This applies to turning things off or unblocking them. You can always add protection straight away.\n\n" +
                            "Recommended when it's set up for ${if (setupFor == SetupFor.SELF) "you" else "someone else"}: ${recommended.title}."
                },
                onSave = { choosingMethod = false; if (it != changeMethod) newMethod = it },
                onDismiss = { choosingMethod = false }
            )
        }
        newMethod?.let { method ->
            val delay = method == ChangeMethod.DELAY
            ApproveChangeSheet(
                title = if (delay) "Turn on the 3-day delay?" else "Go back to the app password?",
                message = if (delay) "To weaken your protection, or to turn this delay off, you'll need a token that you created 3 days earlier. Your app password and password recovery won't get around it."
                else if (hasPassword) "Protection can then be weakened straight away with the app password."
                else "Protection can then be weakened straight away. No app password is set.",
                confirmLabel = if (delay) "Turn on" else "Change",
                onApproved = {
                    newMethod = null
                    prefConfig.changeMethod = method
                    refresh()
                    showMessage(if (delay) "The 3-day delay is on" else "The 3-day delay is off")
                },
                onDismiss = { newMethod = null }
            )
        }
        if (confirmOpenWithoutPassword) {
            // Always the password, even with the 3-day delay: this is about who can open the app, not weakening protection.
            PasswordPromptSheet(
                title = "Open without the password?",
                message = "Anyone using this phone will be able to open ${AppConstants.APP_NAME} and see its settings and recorded activity.\n\n" +
                        (if (changeMethod == ChangeMethod.DELAY) "Turning off or unblocking anything will still need a delay token."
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
            ConfirmSheet(
                title = "Hide the app icon?",
                message = "${AppConstants.APP_NAME} will disappear from your app list. To open it again, either:\n\n" +
                        "• dial ${AppConstants.SECRET_CODE_TO_LAUNCH_APP} in the Phone app, or\n" +
                        "• visit ${AppConstants.URL_TO_LAUNCH_APP}\n\n" +
                        "Protection keeps working while the icon is hidden.",
                confirmLabel = "Hide icon",
                onConfirm = { confirmHideIcon = false; updateIconHidden(true) },
                onDismiss = { confirmHideIcon = false }
            )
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
            error = when {
                password.length < 4 -> "Use at least 4 characters"
                password != confirm -> "The passwords don't match"
                else -> null
            }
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
                        if (changeMethod == ChangeMethod.DELAY) "You'll need this to open ${AppConstants.APP_NAME}. Weakening protection needs a delay token instead."
                        else "You'll always need this to turn off or unblock anything" + (if (BuildConfig.STRICT_MODE) ", or to remove Strict protection" else "") +
                                ". You can choose whether it's also asked for when the app opens.",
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
                                    prefConfig.appPassword = ""
                                    prefConfig.askPasswordOnOpen = true // the default for the next password
                                    passwordStep = PasswordStep.NONE
                                    refresh()
                                    showMessage("Password removed")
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
    }
}
