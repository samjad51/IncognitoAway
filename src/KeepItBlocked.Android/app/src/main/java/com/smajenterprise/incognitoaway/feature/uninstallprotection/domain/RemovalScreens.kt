package com.smajenterprise.incognitoaway.feature.uninstallprotection.domain

/**
 * Recognises the screens in Android's settings where this app's device admin or accessibility access can be turned off,
 * from the class and title that Android sends when a window opens.
 */
class RemovalScreens(
    /** The title of our page in accessibility settings. */
    private val serviceLabel: String,
    private val settingsPackages: Set<String>
) {
    private var inVpnSettings = false

    /** Call for every window that opens, because our VPN page has the same title and is told apart by the screen before it. */
    fun isRemovalScreen(pkg: String, className: String, texts: List<String>): Boolean {
        // Its title is the same for every app, so this includes other apps' device admin pages.
        if (DEVICE_ADMIN_PAGE in className) return true
        if (pkg !in settingsPackages) {
            inVpnSettings = false
            return false
        }
        if ("Dialog" in className || className.startsWith("android.widget.")) return false
        if (serviceLabel in texts) return !inVpnSettings
        inVpnSettings = "Vpn" in className || "VPN" in texts
        return false
    }

    private companion object {
        const val DEVICE_ADMIN_PAGE = "DeviceAdminAdd"
    }
}
