package com.smajenterprise.incognitoaway.feature.appblocking.ui

import androidx.compose.runtime.Composable
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet

/**
 * Disclosure and consent for the accessibility service. Google Play requires this before sending the
 * user to settings: keep it saying what is accessed, why, and what happens to it.
 */
@Composable
fun AccessibilityAccessSheet(onAgree: () -> Unit, onDismiss: () -> Unit) {
    ConfirmSheet(
        title = "Allow accessibility access",
        message = "${AppConstants.APP_NAME} uses Android's Accessibility API to block apps. It sees which app is opened, " +
                "and if that app is on your blocked list, covers it with a block screen.\n\n" +
                "It can't read what's on your screen or what you type. Which apps you open isn't stored or sent anywhere.\n\n" +
                "If you agree, find ${AppConstants.APP_NAME} on the next screen (it may be under Installed or Downloaded apps), switch it on, then come back.",
        confirmLabel = "Agree",
        dismissLabel = "Not now",
        onConfirm = onAgree,
        onDismiss = onDismiss
    )
}
