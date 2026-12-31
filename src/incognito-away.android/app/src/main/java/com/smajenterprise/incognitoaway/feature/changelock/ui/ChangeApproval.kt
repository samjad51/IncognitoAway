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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.security.Authentication
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.PasswordPromptSheet
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.feature.changelock.domain.DelayToken
import com.smajenterprise.incognitoaway.feature.changelock.domain.DelayTokens

/**
 * Asks for whatever the user has chosen to need before protection is weakened: a delay token, the app
 * password, or just a confirmation if there's no password. Use it for every change that weakens protection.
 */
@Composable
fun ApproveChangeSheet(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean = false,
    onApproved: () -> Unit,
    onDismiss: () -> Unit
) {
    val prefs = AppPreferences(LocalContext.current.applicationContext)
    when {
        prefs.changeMethod == ChangeMethod.DELAY -> DelayTokenPrompt(title, message, confirmLabel, destructive, onApproved, onDismiss)
        prefs.appPasswordExists() -> PasswordPromptSheet(
            title = title,
            message = message,
            confirmLabel = confirmLabel,
            destructive = destructive,
            onSubmit = { input -> Authentication.validatePassword(prefs.appPassword, input).also { ok -> if (ok) onApproved() } },
            onDismiss = onDismiss
        )
        else -> ConfirmSheet(title, message, confirmLabel, destructive, onConfirm = onApproved, onDismiss = onDismiss)
    }
}

/**
 * For changes that need no confirmation when there's nothing protecting them. If there's an app password or the
 * 3-day delay is on, they always need it, even if the password was just used to open the app. Show [Dialog] in
 * the screen's content.
 */
class ChangeGate(private val activity: Activity) {
    private class Request(val title: String, val message: String, val confirmLabel: String, val action: () -> Unit)

    private var request by mutableStateOf<Request?>(null)

    fun weaken(title: String, message: String, confirmLabel: String, action: () -> Unit) {
        val prefs = AppPreferences(activity.applicationContext)
        if (prefs.changeMethod == ChangeMethod.DELAY || prefs.appPasswordExists()) request = Request(title, message, confirmLabel, action)
        else action()
    }

    @Composable
    fun Dialog() {
        request?.let { r ->
            ApproveChangeSheet(
                r.title, r.message, r.confirmLabel, destructive = true,
                onApproved = { request = null; r.action() },
                onDismiss = { request = null }
            )
        }
    }
}

@Composable
private fun DelayTokenPrompt(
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

    if (creating) {
        CreateTokenSheet(onDismiss = { creating = false })
        return
    }
    fun submit() {
        error = when (val result = DelayTokens(context.applicationContext).check(token)) {
            DelayToken.Result.Valid -> null
            is DelayToken.Result.NotYet -> "This code isn't ready yet. Try again from ${dateTime(context, result.readyAt)}."
            DelayToken.Result.Expired -> "This code has expired. Create a new one and wait 3 days."
            DelayToken.Result.Invalid -> "That code isn't right. Check that you copied all of it, and that you created it on this phone."
            DelayToken.Result.ClockNotAutomatic -> CLOCK_MESSAGE
        }
        if (error == null) onApproved()
    }
    AppSheet(title, confirmLabel, ::submit, onDismiss, confirmEnabled = token.isNotBlank(), destructive = destructive) {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                Text("Paste an unlock code you created at least 3 days ago.", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it; error = null },
                    label = { Text("Unlock code") },
                    maxLines = 3,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    TextButton(onClick = { token = clipboardText(context) ?: token; error = null }) { Text("Paste") }
                    TextButton(onClick = { creating = true }) { Text("Create a code") }
                }
    }
}

/** Creates a token and offers to copy or share it. The app doesn't keep it. */
@Composable
fun CreateTokenSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val createdAt = rememberSaveable { System.currentTimeMillis() }
    val saved = rememberSaveable { mutableStateOf(DelayTokens(context.applicationContext).create()) }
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
