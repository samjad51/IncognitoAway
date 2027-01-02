package com.smajenterprise.incognitoaway.feature.activityweb.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.network.ApiClient
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.feature.activityweb.domain.ActivityWebView
import com.smajenterprise.incognitoaway.feature.activityweb.service.ActivitySyncWorker
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.changelock.ui.PasswordPromptSheet
import com.smajenterprise.incognitoaway.feature.lock.ui.LockActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Turns viewing activity on the web on and off from any screen. Create it with the activity, call [refresh] when the
 * screen refreshes, and show [Dialogs] in its content.
 */
class ActivityWebSwitch(
    private val activity: ScreenActivity,
    private val onSetPassword: () -> Unit = { activity.startActivity(LockActivity.setPasswordIntent(activity)) },
    private val onChanged: () -> Unit
) {
    private val prefs by lazy { AppPreferences(activity.applicationContext) }
    private val gate = ChangeGate()
    var isOn by mutableStateOf(false)
        private set
    var turningOn by mutableStateOf(false)
        private set
    private var partner by mutableStateOf("")
    var linkSent by mutableStateOf(false)
        private set
    private var recording by mutableStateOf(true)
    private var sendingLink by mutableStateOf(false)
    private var linkMessage by mutableStateOf<String?>(null)
    private var showSheet by mutableStateOf(false)
    /** It was only just turned on, so the sheet just confirms that. */
    private var justTurnedOn by mutableStateOf(false)
    private var confirmPassword by mutableStateOf(false)

    val summary: String
        get() = when {
            turningOn -> "Setting up…"
            !isOn -> "Off"
            !recording -> "On, but activity history is off, so there's nothing new to see."
            !linkSent -> "On. The link hasn't been emailed yet."
            else -> "On. Link sent to $partner"
        }

    fun refresh() {
        isOn = prefs.activityWebOn
        partner = prefs.accountabilityPartner
        linkSent = prefs.activityWebLinkSent
        recording = prefs.activityLoggingMode != ActivityLoggingMode.OFF
    }

    /** Opens the link's details if it's on, or what's needed to turn it on. */
    fun open() {
        refresh()
        linkMessage = null
        justTurnedOn = false
        showSheet = true
    }

    fun confirmTurnOff() {
        showSheet = false
        gate.weaken(
            "Stop viewing activity on the web?",
            "The link we emailed to $partner will stop working, and the encrypted copy will be deleted. Activity on this phone is kept.",
            "Turn off",
            event = null
        ) {
            ActivityWebView.turnOff(activity)
            changed()
            activity.showMessage("Viewing on the web is off")
        }
    }

    private fun changed() {
        refresh()
        onChanged()
    }

    private fun turnOn(password: String) {
        turningOn = true
        activity.lifecycleScope.launch {
            val failure = withContext(Dispatchers.IO) { runCatching { ActivityWebView.turnOn(activity.applicationContext, password) } }.exceptionOrNull()
            turningOn = false
            if (failure == null && !recording) prefs.activityLoggingMode = ActivityLoggingMode.ALWAYS
            changed()
            when (failure) {
                null -> {
                    open()
                    justTurnedOn = true
                }
                is ApiClient.TooManyRequests -> activity.showMessage("Not turned on. We've emailed $partner several times today. Try again tomorrow.")
                else -> activity.showMessage("Not turned on. Check your connection and try again.")
            }
        }
    }

    private fun sendLink() {
        sendingLink = true
        linkMessage = null
        activity.lifecycleScope.launch {
            val failure = withContext(Dispatchers.IO) { runCatching { ActivityWebView.resendLink(activity.applicationContext) } }.exceptionOrNull()
            if (failure != null) ActivitySyncWorker.runSoon(activity.applicationContext) // repairs whatever the API was missing
            sendingLink = false
            changed()
            linkMessage = when (failure) {
                null -> "Email sent"
                is ApiClient.TooManyRequests -> "We've emailed them several times today. Try again tomorrow."
                else -> "Couldn't send it. Check your connection and try again."
            }
        }
    }

    @Composable
    fun Dialogs() {
        gate.Dialog()
        if (showSheet) {
            if (isOn) {
                ActivityWebSheet(
                    partner, linkSent, sendingLink, linkMessage,
                    showActions = !justTurnedOn,
                    onSend = ::sendLink, onTurnOff = ::confirmTurnOff, onDismiss = { showSheet = false }
                )
            } else {
                TurnOnActivityWebSheet(
                    partner = partner,
                    setupFor = prefs.setupFor,
                    passwordLongEnough = prefs.activityWebPasswordSuitable,
                    recording = recording,
                    onTurnOn = { showSheet = false; confirmPassword = true },
                    onAddPartner = { showSheet = false; activity.startActivity(LockActivity.editPartnerIntent(activity)) },
                    onSetPassword = { showSheet = false; onSetPassword() },
                    onDismiss = { showSheet = false }
                )
            }
        }
        if (confirmPassword) {
            PasswordPromptSheet(
                title = "View activity on the web",
                message = "Enter your app password. Activity is encrypted with it.",
                confirmLabel = "Turn on",
                onCorrect = { confirmPassword = false; turnOn(it) },
                onDismiss = { confirmPassword = false }
            )
        }
    }
}
