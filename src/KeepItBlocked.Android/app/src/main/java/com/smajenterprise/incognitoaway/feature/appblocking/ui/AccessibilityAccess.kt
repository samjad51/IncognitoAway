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
        message = "To block apps, ${AppConstants.APP_NAME} uses Android's Accessibility API. It sees which app is opened and the title of the screen, " +
                "and covers it with a block screen if you've blocked it.\n\n" +
                "It can't see what you type, and it never stores or sends which apps you open.\n\n" +
                "If you agree, find ${AppConstants.APP_NAME} on the next screen (it may be under Installed or Downloaded apps), switch it on, then come back.",
        confirmLabel = "Agree",
        dismissLabel = "Not now",
        onConfirm = onAgree,
        onDismiss = onDismiss
    )
}
