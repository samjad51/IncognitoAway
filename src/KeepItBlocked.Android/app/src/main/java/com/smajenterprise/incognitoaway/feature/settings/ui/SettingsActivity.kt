package com.smajenterprise.incognitoaway.feature.settings.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarRate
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
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.model.ThemeMode
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.Links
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
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import com.smajenterprise.incognitoaway.feature.help.ui.HelpActivity
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent

class SettingsActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences

    private var iconHidden by mutableStateOf(false)
    private var alertsOn by mutableStateOf(true)
    private var alertsAllowed by mutableStateOf(true)
    private var setupFor by mutableStateOf(SetupFor.SELF)
    private var choosingSetupFor by mutableStateOf(false)
    private var confirmHideIcon by mutableStateOf(false)
    private val gate = ChangeGate()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)
        refresh()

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
        setupFor = prefConfig.setupFor
        iconHidden = prefConfig.appIconHidden()
        alertsOn = prefConfig.protectionAlertsEnabled
        alertsAllowed = HealthAlerts.canBeShown(this)
    }

    private fun updateAlerts(on: Boolean) {
        if (on) saveAlerts(true)
        else gate.weaken(
            "Turn off alerts on this phone?",
            if (prefConfig.alertsPartner.isEmpty()) "You won't be told if protection stops working." else "You won't be told on this phone if protection stops working. Your ${setupFor.contact} will still get emails.",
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
            SectionHeader("This phone")
            SettingsGroup {
                SettingsRow(Icons.Default.People, "Set up for", if (setupFor == SetupFor.SELF) "Me" else "Someone else", onClick = { choosingSetupFor = true })
                GroupDivider()
                SwitchRow(
                    icon = Icons.Default.NotificationsActive,
                    title = "Alerts on this phone",
                    summary = if (alertsOn && !alertsAllowed) "Allow notifications for this app, including \"Protection status\"."
                    else "Get a push notification on this phone if something stops working.",
                    checked = alertsOn && alertsAllowed,
                    onCheckedChange = ::updateAlerts
                )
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
        gate.Dialog()
        if (choosingSetupFor) SetupForSheet()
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
    private fun SetupForSheet() {
        var selected by remember { mutableStateOf(setupFor) }
        AppSheet(
            title = "Who is this set up for?",
            confirmLabel = "Save",
            onConfirm = { choosingSetupFor = false; prefConfig.setupFor = selected; refresh() },
            onDismiss = { choosingSetupFor = false }
        ) {
            Column {
                SetupFor.entries.forEach { SheetOption(it.title, it.summary, it == selected) { selected = it } }
            }
            Text(
                (if (selected == SetupFor.SOMEONE_ELSE) "Tell them that ${AppConstants.APP_NAME} is on their phone. " else "") + "Your other settings stay the same.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
