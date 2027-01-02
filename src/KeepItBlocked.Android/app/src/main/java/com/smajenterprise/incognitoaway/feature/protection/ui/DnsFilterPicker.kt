package com.smajenterprise.incognitoaway.feature.protection.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.core.model.DnsProvider
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.feature.changelock.ui.ApproveChangeSheet
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager

/**
 * The DNS filter choice, shared by the Web filter and Protection level screens. One setting serves both levels:
 * Strict locks Private DNS to it; the Basic web filter forwards allowed lookups to it.
 *
 * Flow: pick → app password or unlock code (changing the filter could weaken it), or a warning if the partner will be emailed → check the server → save.
 */
class DnsFilterPicker(
    private val activity: ScreenActivity,
    /** What this screen calls the setting. */
    private val title: String = "Filter type",
    private val onChanged: () -> Unit
) {
    /** The host being checked, while a change is in progress. */
    var checking by mutableStateOf<String?>(null)
        private set
    private var showPicker by mutableStateOf(false)
    private var pendingHost by mutableStateOf<String?>(null)

    fun open() {
        if (checking == null) showPicker = true
    }

    private fun onChosen(host: String) {
        showPicker = false
        val prefs = AppPreferences(activity.applicationContext)
        if (host == prefs.dnsFilterHost) return
        val needsSheet = prefs.appPasswordExists() || prefs.changeMethod.needsCode ||
                PartnerAlerts.emailWarning(prefs.alertsPartner, PartnerAlerts.status(prefs)) != null
        if (needsSheet) pendingHost = host else apply(host)
    }

    private fun apply(host: String) {
        checking = host
        val dom = DeviceOwnerManager(activity.applicationContext)
        Thread {
            val error = dom.changeDnsHost(host)
            // Here rather than on approval, because the change can fail, and doesn't need approval without a password.
            if (error == null) PartnerAlerts.record(activity, PartnerEvent.filterChangedTo(DnsProvider.forHost(host)))
            activity.runOnUiThread {
                checking = null
                onChanged()
                val name = tierLabel(host)
                val prefs = AppPreferences(activity.applicationContext)
                activity.showMessage(
                    when {
                        error != null -> error
                        dom.isDeviceOwner() -> "$title changed to $name"
                        prefs.contentFilterEnabled -> "$title changed to $name"
                        else -> "Saved. $name will be used when the web filter is on."
                    },
                    long = error != null
                )
            }
        }.start()
    }

    /** The settings row that shows the current filter and opens the picker. */
    @Composable
    fun FilterRow(host: String, note: String, enabled: Boolean = true) {
        SettingsRow(
            icon = Icons.Default.Dns,
            title = title,
            summary = checking?.let { "Checking ${tierLabel(it)}…" } ?: "${tierLabel(host)} · $note",
            enabled = enabled && checking == null,
            onClick = ::open,
            trailing = checking?.let { { CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) } }
        )
    }

    @Composable
    fun Dialogs() {
        if (showPicker) {
            BlockListSheet(
                title = title,
                currentHost = AppPreferences(activity.applicationContext).dnsFilterHost,
                onConfirm = ::onChosen,
                onDismiss = { showPicker = false }
            )
        }
        pendingHost?.let { host ->
            ApproveChangeSheet(
                title = "Change $title?",
                message = "Switch to ${tierLabel(host)}.",
                confirmLabel = "Change",
                event = null, // reported once it's changed
                warnOfEmail = true,
                onApproved = { pendingHost = null; apply(host) },
                onDismiss = { pendingHost = null }
            )
        }
    }

    companion object {
        /** "Adult + ads", or the hostname for a custom server. */
        fun tierLabel(host: String): String = DnsProvider.forHost(host).let { if (it == DnsProvider.CUSTOM) host else it.tier }
    }
}
