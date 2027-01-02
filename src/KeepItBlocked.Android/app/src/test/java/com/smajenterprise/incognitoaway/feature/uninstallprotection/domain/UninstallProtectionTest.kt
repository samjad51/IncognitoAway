package com.smajenterprise.incognitoaway.feature.uninstallprotection.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UninstallProtectionTest {
    private val settings = "com.android.settings"
    private val subSettings = "com.android.settings.SubSettings"
    private val label = "Keep It Blocked"
    private val screens = RemovalScreens(label, setOf(settings))

    @Test fun recognisesDeviceAdminPages() {
        listOf("com.android.settings.DeviceAdminAdd", "com.android.settings.applications.specialaccess.deviceadmin.DeviceAdminAdd").forEach {
            assertTrue(it, screens.isRemovalScreen(settings, it, listOf("Device admin app")))
        }
    }

    @Test fun recognisesOurAccessibilityPage() {
        assertFalse(screens.isRemovalScreen(settings, "com.android.settings.Settings\$AccessibilitySettingsActivity", listOf("Accessibility")))
        assertTrue(screens.isRemovalScreen(settings, subSettings, listOf(label)))
    }

    @Test fun leavesOurVpnPageAlone() {
        listOf("com.android.settings.Settings\$VpnSettingsActivity", subSettings).forEach { vpn ->
            assertFalse(screens.isRemovalScreen(settings, vpn, listOf("VPN")))
            assertFalse(screens.isRemovalScreen(settings, subSettings, listOf(label)))
        }
        assertFalse(screens.isRemovalScreen(settings, subSettings, listOf("Accessibility")))
        assertTrue(screens.isRemovalScreen(settings, subSettings, listOf(label)))
    }

    @Test fun leavingSettingsForgetsTheVpnPage() {
        assertFalse(screens.isRemovalScreen(settings, subSettings, listOf("VPN")))
        assertFalse(screens.isRemovalScreen("com.android.launcher", "Launcher", emptyList()))
        assertTrue(screens.isRemovalScreen(settings, subSettings, listOf(label)))
    }

    @Test fun leavesOtherScreensAlone() {
        assertFalse(screens.isRemovalScreen(settings, "com.android.settings.spa.SpaActivity", listOf("App info")))
        assertFalse(screens.isRemovalScreen(settings, "androidx.appcompat.app.AlertDialog", listOf("Allow notification access?", label)))
        assertFalse(screens.isRemovalScreen("com.android.vending", "Details", listOf(label)))
    }

    @Test fun stoppedIfAnyAccessIsMissing() {
        assertEquals(UninstallProtectionStatus.ON, UninstallProtectionStatus.of(enabled = true, declined = false, adminActive = true, accessOn = true))
        assertEquals(UninstallProtectionStatus.STOPPED, UninstallProtectionStatus.of(enabled = true, declined = false, adminActive = false, accessOn = true))
        assertEquals(UninstallProtectionStatus.STOPPED, UninstallProtectionStatus.of(enabled = true, declined = false, adminActive = true, accessOn = false))
        assertEquals(UninstallProtectionStatus.OFF, UninstallProtectionStatus.of(enabled = false, declined = true, adminActive = true, accessOn = true))
    }

    @Test fun waitsForAccessUntilItIsSetUpOrSwitchedOff() {
        assertEquals(UninstallProtectionStatus.NEEDS_ACCESS, UninstallProtectionStatus.of(enabled = false, declined = false, adminActive = false, accessOn = false))
        assertEquals(UninstallProtectionStatus.NEEDS_ACCESS, UninstallProtectionStatus.of(enabled = false, declined = false, adminActive = false, accessOn = true))
        assertEquals(UninstallProtectionStatus.OFF, UninstallProtectionStatus.of(enabled = false, declined = true, adminActive = false, accessOn = false))
    }
}
