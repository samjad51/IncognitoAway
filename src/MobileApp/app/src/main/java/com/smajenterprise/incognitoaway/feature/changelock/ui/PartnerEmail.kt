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
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.feature.changelock.domain.PartnerToken
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts

const val PARTNER_EMAIL_ERROR = "Enter a full email address, such as name@example.com"
const val USER_NAME_ERROR = "Enter your name. Use only letters, spaces, hyphens and apostrophes, up to 40 characters."

@Composable
fun PartnerEmailField(value: String, onValueChange: (String) -> Unit, label: String, error: String?, onDone: () -> Unit) {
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

/** The user's own name, for the emails their partner gets. */
@Composable
fun UserNameField(value: String, onValueChange: (String) -> Unit, error: String?, onDone: () -> Unit) {
    val focus = remember { FocusRequester() }
    // Also scrolls it into view, because the keyboard can be covering it.
    LaunchedEffect(error) { if (error != null) focus.requestFocus() }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text("Your name") },
        singleLine = true,
        isError = error != null,
        supportingText = { Text(error ?: "Shown in emails to your partner, so they know who it's about") },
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
 * Asks for the accountability partner's email and the user's name.
 *
 * @param givesCodes unlock codes are in use, so the partner can give them as well as getting alerts.
 * @param approval what's needed to add or change the partner, such as "an unlock code", or null if nothing is.
 * @param onSave gets a valid name and address, in their normalised forms.
 * @param onRemove null if there has to be a partner.
 */
@Composable
fun PartnerSheet(
    current: String,
    currentName: String,
    purpose: PartnerPurpose,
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

    fun save() {
        val normalised = PartnerToken.normaliseEmail(email)
        val normalisedName = PartnerAlerts.normaliseName(name)
        if (normalised == null) error = PARTNER_EMAIL_ERROR
        if (normalisedName == null) nameError = USER_NAME_ERROR
        if (normalised != null && normalisedName != null) onSave(normalisedName, normalised)
    }

    AppSheet(
        title = if (current.isEmpty()) "Add an accountability partner" else "Accountability partner",
        confirmLabel = if (purpose == PartnerPurpose.PARTNER_ONLY) "Continue" else "Save",
        onConfirm = ::save,
        onDismiss = onDismiss,
        dismissLabel = if (purpose == PartnerPurpose.SET_UP_DELAY) "Skip" else "Cancel",
        confirmEnabled = email.isNotBlank() && name.isNotBlank()
    ) {
        Text(
            "Choose someone you trust. If they accept, we'll email them when protection stops working or is turned off, " +
                    "and if the app stops checking in, such as when it's uninstalled. They won't see the sites you visit or the apps you use." +
                    if (givesCodes) "\n\nWhen you request an unlock code on our website, we send it to them, and they decide whether to share it with you. The code works straight away." else "",
            style = MaterialTheme.typography.bodyMedium
        )
        PartnerEmailField(email, { email = it; error = null }, "Their email", error, onDone = ::save)
        UserNameField(name, { name = it; nameError = null }, nameError, onDone = ::save)
        Text(
            "Make sure their email is correct. Ask your partner to confirm the address, and that they can open emails sent to it. " +
                    if (givesCodes) "If it's wrong, they won't get alerts or your codes." else "If it's wrong, they won't get alerts.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        val rule = when {
            purpose == PartnerPurpose.SET_UP_DELAY -> "After this, you'll need an unlock code to add or change it."
            purpose == PartnerPurpose.PARTNER_ONLY -> "You'll check the address once more before this is turned on."
            onRemove == null && current.isNotEmpty() -> "You'll need a code from your current partner to change this. To remove them, first choose another option under Disabling protection."
            approval != null -> "You'll need $approval to add, change or remove a partner."
            else -> null
        }
        rule?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (current.isNotEmpty() && onRemove != null) {
            TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                Text("Remove partner", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
