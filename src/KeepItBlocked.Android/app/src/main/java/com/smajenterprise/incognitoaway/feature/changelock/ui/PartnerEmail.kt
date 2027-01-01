package com.smajenterprise.incognitoaway.feature.changelock.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.feature.changelock.domain.PartnerToken
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts

private const val PARTNER_EMAIL_ERROR = "Enter a full email address, such as name@example.com"
private const val USER_NAME_ERROR = "Enter a name. Use only letters, spaces, hyphens and apostrophes, up to 40 characters."

@Composable
private fun PartnerEmailField(value: String, onValueChange: (String) -> Unit, label: String, error: String?, onDone: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth()
    )
}

/** The name of the person who uses the phone, for the emails their partner gets. */
@Composable
private fun UserNameField(value: String, onValueChange: (String) -> Unit, setupFor: SetupFor, error: String?, onDone: () -> Unit) {
    val focus = remember { FocusRequester() }
    // Also scrolls it into view, because the keyboard can be covering it.
    LaunchedEffect(error) { if (error != null) focus.requestFocus() }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(if (setupFor == SetupFor.SELF) "Your name" else "Name of the person using this phone") },
        singleLine = true,
        isError = error != null,
        supportingText = { Text(error ?: "Shown in the emails, so it's clear whose phone they're about") },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth().focusRequester(focus)
    )
}

/** Why [PartnerSheet] is being shown. */
enum class PartnerPurpose {
    /** The 3-day delay was only just turned on, so saving doesn't need approval yet. */
    SET_UP_DELAY,
    /** Choosing to accept only the partner's codes. */
    PARTNER_ONLY,
    EDIT
}

/**
 * Asks for the accountability partner's email, and the name of the person who uses the phone if alerts are on.
 *
 * @param alertsOn the current partner is emailed when protection stops.
 * @param givesCodes unlock codes are in use, so the partner can give them.
 * @param approval what's needed to add or change the partner, such as "an unlock code", or null if nothing is.
 * @param onSave gets a valid name and address, in their normalised forms. The name is unchanged if alerts are off.
 * @param onRemove null if there has to be a partner.
 */
@Composable
fun PartnerSheet(
    current: String,
    currentName: String,
    purpose: PartnerPurpose,
    setupFor: SetupFor,
    alertsOn: Boolean,
    givesCodes: Boolean,
    approval: String?,
    onSave: (name: String, email: String) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(currentName) }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var email by rememberSaveable { mutableStateOf(current) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val isNew = current.isEmpty()
    val alerts = alertsOn && !isNew

    fun save() {
        val normalised = PartnerToken.normaliseEmail(email)
        val normalisedName = if (alerts) PartnerAlerts.normaliseName(name) else currentName
        if (normalised == null) error = PARTNER_EMAIL_ERROR
        if (normalisedName == null) nameError = USER_NAME_ERROR
        if (normalised != null && normalisedName != null) onSave(normalisedName, normalised)
    }

    AppSheet(
        title = if (isNew) "Add ${setupFor.aContact}" else setupFor.contactTitle,
        confirmLabel = if (purpose == PartnerPurpose.PARTNER_ONLY) "Continue" else "Save",
        onConfirm = ::save,
        onDismiss = onDismiss,
        dismissLabel = if (purpose == PartnerPurpose.SET_UP_DELAY) "Skip" else "Cancel",
        confirmEnabled = email.isNotBlank() && (!alerts || name.isNotBlank())
    ) {
        Text(
            (if (setupFor == SetupFor.SELF) "Choose someone you trust to give you unlock codes." else "Enter your own email, or another parent or guardian's, to get unlock codes.") +
                    "\n\nWhen a code is requested on our website, we send it to them, and they decide whether to share it. It works straight away, with no 3-day wait." +
                    (if (givesCodes) "" else "\n\nTo use codes, choose 3-day delay or ${setupFor.contactTitle} only as the unlock method in Settings.") +
                    when {
                        isNew -> ""
                        alerts -> "\n\nEmail alerts are on, so they're also emailed if protection stops, once they accept."
                        else -> "\n\nThey aren't emailed alerts. You can turn that on separately in Settings."
                    },
            style = MaterialTheme.typography.bodyMedium
        )
        PartnerEmailField(email, { email = it; error = null }, "Their email", error, onDone = ::save)
        if (alerts) UserNameField(name, { name = it; nameError = null }, setupFor, nameError, onDone = ::save)
        val rule = when {
            purpose == PartnerPurpose.SET_UP_DELAY -> "After this, you'll need an unlock code to add or change it."
            purpose == PartnerPurpose.PARTNER_ONLY -> null
            onRemove == null && current.isNotEmpty() -> "You'll need a code from your current ${setupFor.contact} to change this. To remove them, first choose another unlock method."
            approval != null -> "You'll need $approval to add, change or remove ${setupFor.aContact}."
            else -> null
        }
        rule?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (current.isNotEmpty() && onRemove != null) {
            TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                Text("Remove ${setupFor.contact}", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/**
 * Explains email alerts before they're turned on, and asks for the name of the person who uses the phone.
 *
 * @param justAdded the partner was only just saved, and this is being offered as the next step.
 * @param sending the invitation is being sent.
 * @param error why the last attempt failed, or null.
 */
@Composable
fun EmailAlertsSheet(
    partner: String,
    currentName: String,
    setupFor: SetupFor,
    justAdded: Boolean,
    sending: Boolean,
    error: String?,
    onTurnOn: (name: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(currentName) }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }

    fun save() {
        val normalised = PartnerAlerts.normaliseName(name)
        if (normalised == null) nameError = USER_NAME_ERROR else if (!sending) onTurnOn(normalised)
    }

    AppSheet(
        title = if (justAdded) "Email them alerts too?" else "Turn on email alerts?",
        confirmLabel = if (sending) "Sending invitation…" else "Turn on",
        onConfirm = ::save,
        onDismiss = onDismiss,
        dismissLabel = if (sending) null else if (justAdded) "Not now" else "Cancel",
        confirmEnabled = name.isNotBlank() && !sending,
        dismissible = !sending
    ) {
        Text(
            (if (justAdded) "$partner is saved, and can give you unlock codes.\n\n" else "") +
                    "We'll ask ${if (justAdded) "them" else partner} to accept. After that, we'll email them when protection is turned off, reduced or stops working, " +
                    "and if the app stops checking in, such as when it's uninstalled.\n\n" +
                    "They won't see which sites are visited or which apps are used.",
            style = MaterialTheme.typography.bodyMedium
        )
        error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
        UserNameField(name, { name = it; nameError = null }, setupFor, nameError, onDone = ::save)
    }
}
