package com.smajenterprise.incognitoaway.feature.changelock.ui

import android.app.Activity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.EmailWarning
import com.smajenterprise.incognitoaway.core.ui.components.Links
import com.smajenterprise.incognitoaway.core.ui.components.PasswordField
import com.smajenterprise.incognitoaway.feature.activityweb.domain.ActivityWebView
import com.smajenterprise.incognitoaway.feature.changelock.domain.AppPassword
import com.smajenterprise.incognitoaway.feature.changelock.domain.PasswordResetToken
import com.smajenterprise.incognitoaway.feature.changelock.domain.PasswordResets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Asks for the app password, and calls [onCorrect] with it once it's been entered. Otherwise the sheet stays open and shows
 * an error.
 */
@Composable
fun PasswordPromptSheet(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean = false,
    emailWarning: String? = null,
    onCorrect: (password: String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var forgotten by rememberSaveable { mutableStateOf(false) }
    val app = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()

    if (forgotten) {
        ForgotPasswordSheet(onReset = { forgotten = false; password = ""; error = null }, onDismiss = { forgotten = false })
        return
    }
    fun submit() {
        if (checking || password.isEmpty()) return
        val entered = password
        checking = true
        scope.launch {
            val correct = withContext(Dispatchers.Default) { AppPassword.matches(app, entered) }
            checking = false
            if (correct) onCorrect(entered) else error = "Incorrect password. Try again."
        }
    }
    AppSheet(title, confirmLabel, ::submit, onDismiss, confirmEnabled = password.isNotEmpty() && !checking, destructive = destructive) {
        Text(message, style = MaterialTheme.typography.bodyMedium)
        emailWarning?.let { EmailWarning(it) }
        PasswordField(
            value = password,
            onValueChange = { password = it; error = null },
            label = "App password",
            error = error,
            onImeAction = ::submit
        )
        // The unlock screen has this link too, but it's skipped if the app opens without the password.
        TextButton(onClick = { forgotten = true }) { Text("Forgot password?") }
    }
}

/** Replaces a forgotten app password, using a code from support. */
@Composable
fun ForgotPasswordSheet(onReset: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext
    val resets = remember { PasswordResets(app) }
    val phoneId = remember { resets.phoneId }
    val website = "${AppConstants.FORGOT_PASSWORD_WEBSITE}?phone=$phoneId"
    val scope = rememberCoroutineScope()
    var token by rememberSaveable { mutableStateOf("") }
    var accepted by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    if (accepted) {
        ResetPasswordSheet(onReset, onDismiss)
        return
    }
    fun submit() {
        checking = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { resets.check(token) }
            checking = false
            error = resetTokenError(result)
            accepted = error == null
        }
    }
    AppSheet("Forgot your password?", if (checking) "Checking…" else "Continue", ::submit, onDismiss, confirmEnabled = token.isNotBlank() && !checking) {
        Text(
            "Ask us for a reset code on our website. We'll email it to you, and you can paste it here to choose a new password.\n\n" +
                    "This phone's ID is $phoneId. The code only works on this phone.",
            style = MaterialTheme.typography.bodyMedium
        )
        TextButton(onClick = {
            val opened = (context as? Activity)?.let { Links.open(it, website) } ?: false
            if (!opened) error = "No browser found. Visit ${AppConstants.FORGOT_PASSWORD_WEBSITE}"
        }) { Text("Get a reset code") }
        OutlinedTextField(
            value = token,
            onValueChange = { token = it; error = null },
            label = { Text("Reset code") },
            enabled = !checking,
            maxLines = 3,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth()
        )
        TextButton(onClick = { token = clipboardText(context) ?: token; error = null }, enabled = !checking) { Text("Paste") }
    }
}

@Composable
private fun ResetPasswordSheet(onReset: () -> Unit, onDismiss: () -> Unit) {
    val app = LocalContext.current.applicationContext
    val fields = rememberNewPassword(ActivityWebView.minPasswordLength(remember { AppPreferences(app) }), onSaved = onReset)
    AppSheet("Choose a new password", "Save", fields::save, onDismiss, confirmEnabled = fields.canSave) {
        Text("Your reset code can't be used again after this. Keep the new password somewhere safe.", style = MaterialTheme.typography.bodyMedium)
        NewPasswordFields(fields)
    }
}

/** Null if the code works. */
private fun resetTokenError(result: PasswordResetToken.Result): String? = when (result) {
    PasswordResetToken.Result.VALID -> null
    PasswordResetToken.Result.EXPIRED -> "This code has expired. Ask us for a new one."
    PasswordResetToken.Result.INVALID -> "That code isn't right. Check that you copied all of it."
    PasswordResetToken.Result.WRONG_PHONE -> "This code is for a different phone, or has already been used. Ask us for a new one."
    PasswordResetToken.Result.CLOCK_NOT_AUTOMATIC -> CLOCK_MESSAGE
}
