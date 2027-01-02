package com.smajenterprise.incognitoaway.feature.onboarding.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.security.Authentication
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.feature.changelock.domain.PartnerToken
import com.smajenterprise.incognitoaway.feature.changelock.ui.NewPassword
import com.smajenterprise.incognitoaway.feature.changelock.ui.NewPasswordFields
import com.smajenterprise.incognitoaway.feature.changelock.ui.PARTNER_EMAIL_ERROR
import com.smajenterprise.incognitoaway.feature.changelock.ui.PartnerEmailField
import com.smajenterprise.incognitoaway.feature.changelock.ui.rememberNewPassword
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager

/** The unlock method being chosen, and what it needs. */
class LockChoice(
    method: ChangeMethod,
    email: String,
    val password: NewPassword,
    private val onReady: (method: ChangeMethod, partner: String) -> Unit
) {
    var method by mutableStateOf(method)
        private set
    var email by mutableStateOf(email)
        private set
    var emailError by mutableStateOf<String?>(null)
        private set
    /** A mistyped address would leave no way to unlock, so it's checked with the user before it's used. */
    var partnerToConfirm by mutableStateOf<String?>(null)

    val error: String? get() = if (method == ChangeMethod.PASSWORD) password.error else emailError

    val canLock: Boolean
        get() = when (method) {
            ChangeMethod.PASSWORD -> password.canSave
            ChangeMethod.DELAY -> true
            ChangeMethod.PARTNER -> email.isNotBlank()
        }

    fun choose(choice: ChangeMethod) {
        method = choice
        emailError = null
    }

    fun enterEmail(text: String) {
        email = text
        emailError = null
    }

    fun lock() {
        if (method == ChangeMethod.PASSWORD) return password.save()
        if (method == ChangeMethod.DELAY && email.isBlank()) return onReady(method, "")
        val partner = PartnerToken.normaliseEmail(email)
        when {
            partner == null -> emailError = PARTNER_EMAIL_ERROR
            method == ChangeMethod.PARTNER -> partnerToConfirm = partner
            else -> onReady(method, partner)
        }
    }

    fun confirmPartner() {
        val partner = partnerToConfirm ?: return
        partnerToConfirm = null
        onReady(ChangeMethod.PARTNER, partner)
    }
}

/** @param onReady called once the password is saved, or with a checked partner's address. It's empty if there's no partner. */
@Composable
fun rememberLockChoice(setupFor: SetupFor, onReady: (method: ChangeMethod, partner: String) -> Unit): LockChoice {
    val password = rememberNewPassword(Authentication.MIN_LENGTH) { onReady(ChangeMethod.PASSWORD, "") }
    var savedMethod by rememberSaveable(setupFor) { mutableStateOf(setupFor.recommendedMethod) }
    var savedEmail by rememberSaveable(setupFor) { mutableStateOf("") }
    val choice = remember(setupFor) { LockChoice(savedMethod, savedEmail, password, onReady) }
    savedMethod = choice.method
    savedEmail = choice.email
    return choice
}

@Composable
fun LockOptions(choice: LockChoice, setupFor: SetupFor) {
    val methods = ChangeMethod.entries.sortedBy { it != setupFor.recommendedMethod }
    Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        methods.forEach { method ->
            LockOption(
                title = if (method == ChangeMethod.PARTNER) codesTitle(setupFor) else method.title(setupFor),
                summary = summary(method, setupFor),
                recommended = method == setupFor.recommendedMethod,
                selected = method == choice.method,
                error = choice.error,
                onClick = { choice.choose(method) }
            ) {
                when (method) {
                    ChangeMethod.PASSWORD -> {
                        Detail("You'll need it to open this app, and to turn anything off. Use at least ${Authentication.MIN_LENGTH} characters.")
                        NewPasswordFields(choice.password)
                    }
                    ChangeMethod.DELAY -> {
                        DelayTimeline()
                        Detail("Can't wait? ${if (setupFor == SetupFor.SELF) "Someone you trust" else "A parent or guardian"} can give you a code that works straight away.")
                        PartnerEmailField(choice.email, choice::enterEmail, "Their email (optional)", choice.emailError, onDone = choice::lock)
                    }
                    ChangeMethod.PARTNER -> {
                        Detail("We email them the code when it's asked for, and nothing else will work.")
                        PartnerEmailField(
                            choice.email, choice::enterEmail, if (setupFor == SetupFor.SELF) "Their email" else "Your email, or theirs",
                            choice.emailError, onDone = choice::lock
                        )
                    }
                }
            }
        }
    }
    if (DeviceOwnerManager.isStrictSupported()) Detail("For the strongest lock, set up Strict protection from the Lock screen later.")
    choice.partnerToConfirm?.let { partner ->
        ConfirmSheet(
            title = "Is this address right?",
            message = "$partner\n\nA code sent here will be the only way to turn off or unblock anything, including this setting.",
            confirmLabel = "Yes, lock it",
            dismissLabel = "Change it",
            onConfirm = choice::confirmPartner,
            onDismiss = { choice.partnerToConfirm = null }
        )
    }
}

fun codesTitle(setupFor: SetupFor): String = if (setupFor == SetupFor.SELF) "Codes from someone you trust" else "Codes from a parent or guardian"

private fun summary(method: ChangeMethod, setupFor: SetupFor): String {
    val self = setupFor == SetupFor.SELF
    return when (method) {
        ChangeMethod.PASSWORD -> if (self) "Instant, so easier to give in to" else "Only you can change things"
        ChangeMethod.DELAY -> if (self) "Gives an impulse time to pass" else "For changes nobody can rush"
        ChangeMethod.PARTNER -> if (self) "They decide, not you" else "Sent by email"
    }
}

@OptIn(ExperimentalFoundationApi::class) // BringIntoViewRequester
@Composable
private fun LockOption(
    title: String, summary: String, recommended: Boolean, selected: Boolean, error: String?, onClick: () -> Unit,
    details: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
        contentColor = colors.onSurface,
        border = if (selected) BorderStroke(2.dp, colors.primary) else null
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                    .padding(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                RadioButton(selected = selected, onClick = null)
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(summary, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                if (recommended) {
                    Surface(shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary) {
                        Text("Best for you", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                    }
                }
            }
            if (selected) {
                val bottom = remember { BringIntoViewRequester() }
                LaunchedEffect(error) {
                    if (error == null) return@LaunchedEffect
                    repeat(2) { withFrameNanos {} } // the message has to be laid out first
                    bottom.bringIntoView()
                }
                Column(
                    modifier = Modifier.padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    details()
                    Spacer(Modifier.fillMaxWidth().height(1.dp).bringIntoViewRequester(bottom))
                }
            }
        }
    }
}

@Composable
private fun Detail(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun DelayTimeline() {
    Row(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        val line = Modifier.weight(1f).height(2.dp).background(MaterialTheme.colorScheme.primary)
        Text("Ask today", style = MaterialTheme.typography.bodyMedium)
        Box(line)
        Text("3 days", style = MaterialTheme.typography.labelLarge)
        Box(line)
        Text("Turn it off", style = MaterialTheme.typography.bodyMedium)
    }
}
