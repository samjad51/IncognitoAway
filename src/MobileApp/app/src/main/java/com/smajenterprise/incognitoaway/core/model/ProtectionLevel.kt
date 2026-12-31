package com.smajenterprise.incognitoaway.core.model

import com.smajenterprise.incognitoaway.BuildConfig

enum class ProtectionLevel(val title: String, val summary: String, val requirements: String) {
    BASIC(
        "Basic",
        "Closes incognito tabs, and can block websites and apps. It can still be turned off in Android's settings.",
        "Set up on this phone. No computer needed."
    ),
    /** Only reachable in the direct flavour. Its wording is left out of the play build. */
    STRICT(
        "Strict",
        if (!BuildConfig.STRICT_MODE) "" else "Locks everything in place. Adult sites and Chrome's incognito tabs are blocked, SafeSearch stays on in Chrome, blocked apps can't be opened, and this app can't be uninstalled.",
        "Needs a one-time setup from a computer."
    );
}
