package com.smajenterprise.incognitoaway.feature.changelock.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.feature.changelock.domain.PartnerToken

const val PARTNER_EMAIL_ERROR = "Enter a full email address, such as name@example.com"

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

/** Why [PartnerSheet] is being shown. */
enum class PartnerPurpose {
    /** The 3-day delay was only just turned on, so saving doesn't need approval yet. */
    SET_UP_DELAY,
    /** Choosing to accept only the partner's codes. */
    PARTNER_ONLY,
    EDIT
}

/**
 * Asks for the accountability partner's email.
 *
 * @param onSave gets a valid address in its normalised form.
 * @param onRemove null if there has to be a partner.
 */
@Composable
fun PartnerSheet(current: String, purpose: PartnerPurpose, onSave: (String) -> Unit, onRemove: (() -> Unit)?, onDismiss: () -> Unit) {
    var email by rememberSaveable { mutableStateOf(current) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    fun save() {
        val normalised = PartnerToken.normaliseEmail(email)
        if (normalised == null) error = PARTNER_EMAIL_ERROR else onSave(normalised)
    }

    AppSheet(
        title = if (current.isEmpty()) "Add an accountability partner" else "Accountability partner",
        confirmLabel = if (purpose == PartnerPurpose.PARTNER_ONLY) "Continue" else "Save",
        onConfirm = ::save,
        onDismiss = onDismiss,
        dismissLabel = if (purpose == PartnerPurpose.SET_UP_DELAY) "Skip" else "Cancel",
        confirmEnabled = email.isNotBlank()
    ) {
        Text(
            "Choose someone you trust. When you request an unlock code on our website, we send it to them, and they decide " +
                    "whether to share it with you. The code works straight away.",
            style = MaterialTheme.typography.bodyMedium
        )
        PartnerEmailField(email, { email = it; error = null }, "Their email", error, onDone = ::save)
        Text(
            "Make sure this is correct. Ask your partner to confirm the address, and that they can open emails sent to it. " +
                    "If it's wrong, they won't get your codes.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Text(
            when {
                purpose == PartnerPurpose.SET_UP_DELAY -> "After this, you'll need an unlock code to add or change it."
                purpose == PartnerPurpose.PARTNER_ONLY -> "You'll check the address once more before this is turned on."
                onRemove == null && current.isNotEmpty() -> "You'll need a code from your current partner to change this. To remove them, first choose another option under Disabling protection."
                else -> "You'll need an unlock code to add or change this."
            },
            style = MaterialTheme.typography.bodyMedium
        )
        if (current.isNotEmpty() && onRemove != null) {
            TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                Text("Remove partner", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
