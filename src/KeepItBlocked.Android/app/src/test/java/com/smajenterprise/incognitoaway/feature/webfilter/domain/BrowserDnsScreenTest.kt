package com.smajenterprise.incognitoaway.feature.webfilter.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserDnsScreenTest {
    private val settings = "org.chromium.chrome.browser.settings.SettingsActivity"
    private val screen = BrowserDnsScreen()

    @Test fun tappingTheDnsSettingIsRecognised() {
        assertFalse(screen.onWindow(settings, listOf("Settings")))
        assertFalse(screen.onTap(listOf("Safe Browsing", "Standard protection is on")))
        assertTrue(screen.onTap(listOf("Use secure DNS", "Automatic")))
    }

    @Test fun comingBackToTheDnsPageIsRecognised() = assertTrue(screen.onWindow(settings, listOf("Use secure DNS")))

    @Test fun tapsElsewhereAreIgnored() {
        assertFalse(screen.onTap(listOf("Use secure DNS")))
        screen.onWindow(settings, listOf("Settings"))
        assertFalse(screen.onWindow("org.chromium.chrome.browser.ChromeTabbedActivity", listOf("What is DNS?")))
        assertFalse(screen.onTap(listOf("DNS")))
    }

    @Test fun keyboardsAndMenusDontCloseTheSettings() {
        screen.onWindow(settings, listOf("Settings"))
        screen.onWindow("android.inputmethodservice.SoftInputWindow", emptyList())
        screen.onWindow("android.widget.FrameLayout", emptyList())
        assertTrue(screen.onTap(listOf("Use secure DNS")))
    }
}
