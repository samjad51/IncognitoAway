package com.smajenterprise.incognitoaway.feature.webfilter.ui

import android.app.Activity
import android.net.VpnService
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent
import com.smajenterprise.incognitoaway.feature.webfilter.domain.AlwaysOnVpn
import com.smajenterprise.incognitoaway.feature.webfilter.domain.WebFilterStatus
import com.smajenterprise.incognitoaway.feature.webfilter.service.ContentFilterVpnService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Turns the Basic web filter on and off from any screen. Create it with the activity, and show [Dialogs] in its content. */
class WebFilterSwitch(private val activity: ScreenActivity, private val onChanged: () -> Unit) {
    private val gate = ChangeGate()
    private var showExplainer by mutableStateOf(false)
    private var showAlwaysOnGuide by mutableStateOf(false)

    private val permissionLauncher = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) start()
        else activity.showMessage("To use the web filter, allow the VPN when Android asks")
    }

    fun turnOn() {
        val permission = runCatching { VpnService.prepare(activity) }
            .getOrElse { return activity.showMessage("This phone doesn't support the web filter") }
        if (permission != null) showExplainer = true else start()
    }

    fun turnOff() = gate.weaken(
        "Turn off the web filter?", "Adult sites and your blocked sites can be opened.", "Turn off", PartnerEvent.WEB_FILTER_TURNED_OFF
    ) {
        AppPreferences(activity.applicationContext).contentFilterEnabled = false
        ContentFilterVpnService.stop(activity)
        onChanged()
        activity.showMessage("Web filter is off")
    }

    fun explainAlwaysOn() {
        showAlwaysOnGuide = true
    }

    private fun start() {
        val prefs = AppPreferences(activity.applicationContext)
        prefs.contentFilterEnabled = true
        ContentFilterVpnService.start(activity)
        onChanged()
        activity.showMessage("Web filter is on")
        // The first time, explain Always-on VPN so the filter survives restarts. Wait for the VPN to connect first.
        if (!prefs.alwaysOnGuideShown) {
            activity.lifecycleScope.launch {
                delay(1500)
                onChanged()
                if (ContentFilterVpnService.status(prefs) == WebFilterStatus.ON && ContentFilterVpnService.alwaysOn(prefs) != AlwaysOnVpn.ON) {
                    prefs.alwaysOnGuideShown = true
                    showAlwaysOnGuide = true
                }
            }
        }
    }

    @Composable
    fun Dialogs() {
        gate.Dialog()
        if (showAlwaysOnGuide) {
            AlwaysOnVpnSheet(
                onOpenSettings = { showAlwaysOnGuide = false; openVpnSettings(activity) },
                onDismiss = { showAlwaysOnGuide = false }
            )
        }
        // Says what the VPN does before Android asks to allow it, which Google Play requires.
        if (showExplainer) {
            ConfirmSheet(
                title = "Allow the web filter",
                message = "To block sites, this app runs a small VPN on your phone, which blocks sites covered by the filter. The VPN will also block sites that you add yourself.\n\n" +
                        "The service sees the addresses of the sites and services your phone uses, but not the pages you view or anything you type.\n\n" +
                        "Next, Android will ask you to allow a VPN connection.",
                confirmLabel = "Continue",
                onConfirm = {
                    showExplainer = false
                    VpnService.prepare(activity)?.let { permissionLauncher.launch(it) } ?: start()
                },
                onDismiss = { showExplainer = false }
            )
        }
    }
}
