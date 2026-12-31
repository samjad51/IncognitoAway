package com.smajenterprise.incognitoaway.core.model

import com.smajenterprise.incognitoaway.BuildConfig

enum class ProtectionLevel(val title: String, val summary: String, val requirements: String) {
    BASIC(
        "Basic",
        "Incognito tabs are closed automatically. You can also turn on the web filter to block adult sites and sites you choose, and app blocking to cover apps you choose.",
        "Requires: Notification access. The web filter also needs VPN permission, and app blocking needs accessibility access."
    ),
    /** Only reachable in the direct flavour. Its wording is left out of the play build. */
    STRICT(
        "Strict",
        if (!BuildConfig.STRICT_MODE) "" else "The app becomes Device Owner. Private DNS is locked to an adult filter, Chrome incognito is turned off, SafeSearch is forced, apps you block can't be opened, and the app can't be uninstalled.",
        "Requires a one-time setup from a computer."
    );
}
