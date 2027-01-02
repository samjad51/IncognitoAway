package com.smajenterprise.incognitoaway.feature.changelock.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.security.Authentication
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.Links
import com.smajenterprise.incognitoaway.core.ui.components.PasswordPromptSheet
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.feature.changelock.domain.DelayToken
import com.smajenterprise.incognitoaway.feature.changelock.domain.DelayTokens
import com.smajenterprise.incognitoaway.feature.changelock.domain.PartnerToken
import com.smajenterprise.incognitoaway.feature.changelock.domain.PartnerTokens
import com.smajenterprise.incognitoaway.feature.lock.ui.LockActivity
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Asks for whatever the user has chosen to need before protection is weakened: an unlock code, the app
 * password, or just a confirmation if there's no password. Use it for every change that weakens protection.
 *
 * @param event what to tell the accountability partner if it's approved, or null if it doesn't weaken anything or is
 * reported another way.
 * @param warnOfEmail say that the partner will be emailed. Set it if the change is reported without [event].
 * @param offerPassword without a password, also suggest setting one.
 */
@Composable
fun ApproveChangeSheet(
    title: String,
    message: String,
    confirmLabel: String,
    event: PartnerEvent?,
    destructive: Boolean = false,
    offerPassword: Boolean = true,
    warnOfEmail: Boolean = event != null,
    onApproved: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val approved = {
        event?.let { PartnerAlerts.record(context, it) }
        onApproved()
    }
    val prefs = AppPreferences(context.applicationContext)
    val fullMessage = if (warnOfEmail) PartnerAlerts.withEmailWarning(prefs, message) else message
    when {
        prefs.changeMethod.needsCode -> UnlockCodePrompt(title, fullMessage, confirmLabel, destructive, approved, onDismiss)
        prefs.appPasswordExists() -> PasswordPromptSheet(
            title = title,
            message = fullMessage,
            confirmLabel = confirmLabel,
            destructive = destructive,
            onSubmit = { input -> Authentication.validatePassword(prefs.appPassword, input).also { ok -> if (ok) approved() } },
            onDismiss = onDismiss
        )
        else -> AppSheet(title, confirmLabel, onConfirm = approved, onDismiss = onDismiss, destructive = destructive) {
            Text(fullMessage, style = MaterialTheme.typography.bodyMedium)
            if (offerPassword) {
                Text("Anyone using this phone can do this. An app password stops that.", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { onDismiss(); context.startActivity(LockActivity.setPasswordIntent(context)) }) { Text("Set an app password") }
            }
        }
    }
}

/**
 * Holds a change that weakens protection until it's approved. If there's an app password or unlock codes are on,
 * it's always needed, even if the password was just used to open the app. Show [Dialog] in the screen's content.
 */
class ChangeGate {
    private class Request(val title: String, val message: String, val confirmLabel: String, val event: PartnerEvent?, val action: () -> Unit)

    private var request by mutableStateOf<Request?>(null)

    fun weaken(title: String, message: String, confirmLabel: String, event: PartnerEvent?, action: () -> Unit) {
        request = Request(title, message, confirmLabel, event, action)
    }

    @Composable
    fun Dialog() {
        request?.let { r ->
            ApproveChangeSheet(
                r.title, r.message, r.confirmLabel, r.event, destructive = true,
                onApproved = { request = null; r.action() },
                onDismiss = { request = null }
            )
        }
    }
}

@Composable
private fun UnlockCodePrompt(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean,
    onApproved: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var token by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val partner = remember { AppPreferences(context.applicationContext).accountabilityPartner }
    val setupFor = remember { AppPreferences(context.applicationContext).setupFor }
    val contact = setupFor.contact
    val partnerOnly = remember { AppPreferences(context.applicationContext).changeMethod == ChangeMethod.PARTNER }

    if (creating) {
        CreateTokenSheet(onDismiss = { creating = false })
        return
    }
    fun submit() {
        val app = context.applicationContext
        if (!PartnerToken.matches(token)) {
            if (partnerOnly) {
                error = "Only a code from your $contact works. Check that you copied all of it."
                return
            }
            error = delayTokenError(context, DelayTokens(app).check(token))
            if (error == null) onApproved()
            return
        }
        checking = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { PartnerTokens(app).check(token) }
            checking = false
            error = partnerTokenError(result, setupFor)
            if (error == null) onApproved()
        }
    }
    AppSheet(title, if (checking) "Checking…" else confirmLabel, ::submit, onDismiss, confirmEnabled = token.isNotBlank() && !checking, destructive = destructive) {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                Text(
                    when {
                        partnerOnly -> "Paste a code from your $contact."
                        partner.isNotEmpty() -> "Paste a code from your $contact, or one you created at least 3 days ago."
                        else -> "Paste an unlock code you created at least 3 days ago."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it; error = null },
                    label = { Text("Unlock code") },
                    enabled = !checking,
                    maxLines = 3,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    TextButton(onClick = { token = clipboardText(context) ?: token; error = null }, enabled = !checking) { Text("Paste") }
                    if (!partnerOnly) TextButton(onClick = { creating = true }, enabled = !checking) { Text("Create a code") }
                }
                if (partner.isNotEmpty()) {
                    Text("To request a code, enter your $contact's email on our website exactly as it's saved here: $partner", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = {
                        val opened = (context as? Activity)?.let { Links.open(it, AppConstants.REQUEST_UNLOCK_CODE_WEBSITE) } ?: false
                        if (!opened) error = "No browser found. Visit ${AppConstants.REQUEST_UNLOCK_CODE_WEBSITE}"
                    }) { Text("Request a code from your $contact") }
                }
    }
}

/** Null if the code works. */
private fun delayTokenError(context: Context, result: DelayToken.Result): String? = when (result) {
    DelayToken.Result.Valid -> null
    is DelayToken.Result.NotYet -> "This code isn't ready yet. Try again from ${dateTime(context, result.readyAt)}."
    DelayToken.Result.Expired -> "This code has expired. Create a new one and wait 3 days."
    DelayToken.Result.Invalid -> "That code isn't right. Check that you copied all of it. If you created it in the app, it only works on the same phone."
    DelayToken.Result.ClockNotAutomatic -> CLOCK_MESSAGE
}

/** Null if the code works. */
private fun partnerTokenError(result: PartnerToken.Result, setupFor: SetupFor): String? = when (result) {
    PartnerToken.Result.Valid -> null
    PartnerToken.Result.Expired -> "This code has expired. Request a new one."
    PartnerToken.Result.Invalid -> "That code isn't right. Check that you copied all of it."
    PartnerToken.Result.WrongPartner -> "This code was sent to a different email from the ${setupFor.contact} on the Lock screen."
    PartnerToken.Result.NoPartner -> "This code is from ${setupFor.aContact}, but you haven't added one on the Lock screen."
    PartnerToken.Result.ClockNotAutomatic -> CLOCK_MESSAGE
}

/** Creates a token and offers to copy or share it. The app doesn't keep it. Asks first if the partner will be emailed. */
@Composable
fun CreateTokenSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var confirmed by rememberSaveable {
        val prefs = AppPreferences(context.applicationContext)
        val emailed = PartnerAlerts.emailWarning(prefs.alertsPartner, PartnerAlerts.status(prefs)) != null
        mutableStateOf(!emailed || !DelayTokens(context.applicationContext).clockIsAutomatic)
    }
    if (!confirmed) {
        ConfirmSheet(
            title = "Create an unlock code?",
            message = PartnerAlerts.withEmailWarning(AppPreferences(context.applicationContext), "It will work in 3 days, for 24 hours."),
            confirmLabel = "Create code",
            onConfirm = { confirmed = true },
            onDismiss = onDismiss
        )
        return
    }
    val createdAt = rememberSaveable { System.currentTimeMillis() }
    val saved = rememberSaveable { 
        val created = DelayTokens(context.applicationContext).create()
        if (created != null) PartnerAlerts.record(context, PartnerEvent.UNLOCK_CODE_CREATED)
        mutableStateOf(created)
    }
    val token = saved.value
    var copied by remember { mutableStateOf(false) }

    if (token == null) {
        ConfirmSheet(
            title = "Turn on automatic date and time",
            message = CLOCK_MESSAGE,
            confirmLabel = "Open settings",
            onConfirm = { onDismiss(); runCatching { context.startActivity(Intent(Settings.ACTION_DATE_SETTINGS)) } },
            onDismiss = onDismiss
        )
        return
    }
    val readyAt = createdAt + DelayToken.DELAY_MS
    // The token can't be shown again, so don't lose it to a stray tap or swipe.
    AppSheet("Your unlock code", "Done", onConfirm = onDismiss, onDismiss = onDismiss, dismissLabel = null, dismissible = false) {
                Text(
                    "Save this now, such as in a note. You won't see it again.\n\n" +
                            "It works from ${dateTime(context, readyAt)} until ${dateTime(context, readyAt + DelayToken.VALID_MS)}, on this phone only.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                    SelectionContainer(Modifier.padding(Spacing.md)) {
                        Text(token, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    TextButton(onClick = {
                        clipboard(context)?.setPrimaryClip(ClipData.newPlainText("Unlock code", token))
                        copied = true
                    }) { Text(if (copied) "Copied" else "Copy") }
                    TextButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, token)
                        context.startActivity(Intent.createChooser(send, "Save your code"))
                    }) { Text("Share") }
                }
    }
}

private const val CLOCK_MESSAGE =
    "Unlock codes only work when your phone sets its date and time automatically. Turn that on in Android's settings first."

private fun dateTime(context: Context, time: Long): String = DateUtils.formatDateTime(
    context, time, DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL
)

private fun clipboard(context: Context) = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

private fun clipboardText(context: Context): String? =
    clipboard(context)?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
