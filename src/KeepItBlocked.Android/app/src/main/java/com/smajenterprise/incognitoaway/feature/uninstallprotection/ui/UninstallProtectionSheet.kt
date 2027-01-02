package com.smajenterprise.incognitoaway.feature.uninstallprotection.ui

import androidx.compose.runtime.Composable
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet

/**
 * Disclosure and consent for uninstall protection. Google Play requires this before the accessibility service is used
 * for it: keep it saying what is accessed, why, and how to turn it off.
 */
@Composable
fun UninstallProtectionSheet(needsAccessibility: Boolean, onAgree: () -> Unit, onDismiss: () -> Unit) {
    ConfirmSheet(
        title = "Turn on uninstall protection",
        message = "${AppConstants.APP_NAME} can't be uninstalled until you turn this off here.\n\n" +
                "It makes the app a device admin, which Android won't uninstall. It can't lock or erase your phone.\n\n" +
                "It also uses Android's Accessibility API to see the titles of the screens you open in Android's settings, and covers the ones " +
                "that would turn this off. That includes other apps' device admin screens. Nothing it sees is stored or sent.\n\n" +
                (if (needsAccessibility) "The same access covers browsers that we can't close incognito tabs in and, while the web filter is on, sees what's tapped in a browser's settings, " +
                        "so it can cover the DNS setting that skips the filter. You can turn these off.\n\n" else "") +
                "Next, Android will ask you to activate the device admin app." +
                if (needsAccessibility) " Then find ${AppConstants.APP_NAME} in accessibility settings (it may be under Installed or Downloaded apps) and switch it on." else "",
        confirmLabel = "Agree",
        dismissLabel = "Not now",
        onConfirm = onAgree,
        onDismiss = onDismiss
    )
}
