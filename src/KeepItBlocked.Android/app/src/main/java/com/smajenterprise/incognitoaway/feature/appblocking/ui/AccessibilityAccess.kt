package com.smajenterprise.incognitoaway.feature.appblocking.ui

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.openAccessibilitySettings

/** Explains why app blocking needs accessibility access, then opens the setting for it. Show [Dialog] in the screen's content. */
class AccessibilityAccessPrompt(private val activity: Activity, private val onOpenSettings: () -> Unit = {}) {
    private var visible by mutableStateOf(false)

    fun show() {
        visible = true
    }

    @Composable
    fun Dialog() {
        if (!visible) return
        AccessibilityAccessSheet(
            onAgree = { visible = false; onOpenSettings(); openAccessibilitySettings(activity) },
            onDismiss = { visible = false }
        )
    }
}

/**
 * Disclosure and consent for the accessibility service. Google Play requires this before sending the
 * user to settings: keep it saying what is accessed, why, and what happens to it.
 */
@Composable
private fun AccessibilityAccessSheet(onAgree: () -> Unit, onDismiss: () -> Unit) {
    ConfirmSheet(
        title = "Allow accessibility access",
        message = "To block apps, ${AppConstants.APP_NAME} uses Android's Accessibility API. It sees which app is opened and the title of the screen, " +
                "and covers it with a block screen if you've blocked it. Browsers that we can't close incognito tabs in are covered too, unless you turn that off.\n\n" +
                "While the web filter is on, it also sees what's tapped in a browser's settings, so it can cover the DNS setting that skips the filter.\n\n" +
                "It can't see what you type, and it never stores or sends which apps you open.\n\n" +
                "If you agree, find ${AppConstants.APP_NAME} on the next screen (it may be under Installed or Downloaded apps), switch it on, then come back.",
        confirmLabel = "Agree",
        dismissLabel = "Not now",
        onConfirm = onAgree,
        onDismiss = onDismiss
    )
}
