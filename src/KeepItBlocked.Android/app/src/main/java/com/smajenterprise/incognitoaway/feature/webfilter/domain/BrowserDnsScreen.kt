package com.smajenterprise.incognitoaway.feature.webfilter.domain

/**
 * Recognises the page in a browser's settings where its own DNS can be chosen, which would skip the web filter. Works for
 * browsers built on Chromium that keep its settings screen, such as Chrome.
 *
 * Every settings page shares one window, and Android isn't told when the page changes. So the page is recognised from the
 * tap that opens it, or from the window's title if the browser comes back to it.
 */
class BrowserDnsScreen {
    /** Whether a browser's settings are open. Taps only need to be watched while they are. */
    var inBrowserSettings = false
        private set

    /** Call for every window that opens. Returns whether it's the DNS page. */
    fun onWindow(className: String, texts: List<String>): Boolean {
        // Menus, keyboards and the notification shade open on top, without closing what's behind them.
        if (className.startsWith("android.") || className.startsWith("androidx.")) return false
        inBrowserSettings = className == SETTINGS_SCREEN
        return inBrowserSettings && mentionsDns(texts)
    }

    /** Returns whether a tap on something with these [texts] opens the DNS page, or changes it. */
    fun onTap(texts: List<String>): Boolean = inBrowserSettings && mentionsDns(texts)

    private fun mentionsDns(texts: List<String>) = texts.any { "DNS" in it }

    private companion object {
        const val SETTINGS_SCREEN = "org.chromium.chrome.browser.settings.SettingsActivity"
    }
}
