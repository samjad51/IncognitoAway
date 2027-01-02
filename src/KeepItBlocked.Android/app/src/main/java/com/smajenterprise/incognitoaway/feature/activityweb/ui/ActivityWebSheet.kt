package com.smajenterprise.incognitoaway.feature.activityweb.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.feature.activityweb.domain.ActivityWebView

/**
 * Explains viewing activity on the web before it's turned on, and asks for whatever is missing first.
 *
 * @param partner who will be emailed the link. Empty if there's no partner yet.
 * @param recording whether activity history is on. If not, turning this on turns it on too.
 */
@Composable
fun TurnOnActivityWebSheet(
    partner: String,
    setupFor: SetupFor,
    passwordLongEnough: Boolean,
    recording: Boolean,
    onTurnOn: () -> Unit,
    onAddPartner: () -> Unit,
    onSetPassword: () -> Unit,
    onDismiss: () -> Unit
) {
    AppSheet(
        title = "View activity on the web?",
        confirmLabel = when {
            partner.isEmpty() -> "Add ${setupFor.contact}"
            !passwordLongEnough -> "Set password"
            else -> "Turn on"
        },
        onConfirm = when {
            partner.isEmpty() -> onAddPartner
            !passwordLongEnough -> onSetPassword
            else -> onTurnOn
        },
        onDismiss = onDismiss
    ) {
        Text(
            "We'll email ${partner.ifEmpty { "your ${setupFor.contact}" }} a link that shows this phone's activity in any browser. " +
                    "They'll need your app password to see it. That password also opens this app, so only share it with someone you trust.\n\n" +
                    "New activity is securely encrypted with your app password before it's uploaded. Keep It Blocked cannot see any of your activity. Only someone with the app password can. " +
                    "It's kept for 30 days, or until you delete it here.",
            style = MaterialTheme.typography.bodyMedium
        )
        if (!recording) {
            Text("Activity history is off, so this turns it on too. It records videos, music, downloads and incognito tabs.", style = MaterialTheme.typography.bodyMedium)
        }
        if (partner.isEmpty()) {
            Text("First, add ${setupFor.aContact} on the Lock screen.", style = MaterialTheme.typography.bodyMedium)
        } else if (!passwordLongEnough) {
            Text(
                "First, set an app password of at least ${ActivityWebView.MIN_PASSWORD_LENGTH} characters. Use one that's hard to guess.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/**
 * @param message what happened when the link was last sent from here.
 * @param showActions whether to offer sending the link again and turning it off.
 */
@Composable
fun ActivityWebSheet(
    partner: String,
    linkSent: Boolean,
    sending: Boolean,
    message: String?,
    showActions: Boolean,
    onSend: () -> Unit,
    onTurnOff: () -> Unit,
    onDismiss: () -> Unit
) {
    AppSheet("View on the web", "Done", onConfirm = onDismiss, onDismiss = onDismiss, dismissLabel = null) {
        Text(
            if (linkSent) "We've emailed a link to $partner. It opens in any browser with your app password, and lasts a year.\n\n" +
                    "If they can't find it, ask them to search their email for \"${ActivityWebView.EMAIL_SUBJECT}\"."
            else "We haven't been able to email the link to $partner yet. We'll keep trying while this phone has a connection.",
            style = MaterialTheme.typography.bodyMedium
        )
        message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
        if (showActions) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            TextButton(onClick = onSend, enabled = !sending) { Text(if (sending) "Sending…" else if (linkSent) "Send again" else "Send now") }
            TextButton(onClick = onTurnOff) { Text("Turn off", color = MaterialTheme.colorScheme.error) }
        }
    }
}
