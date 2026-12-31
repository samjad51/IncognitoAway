package com.smajenterprise.incognitoaway.feature.protection.receiver

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.smajenterprise.incognitoaway.core.logging.AppLog

/**
 * Device admin receiver. Becomes the Device Owner component when set up from a computer with
 * tools/setup-device-owner.
 */
class AdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        AppLog.i(TAG, "Device admin enabled")
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "This turns off Keep It Blocked's protection."
    }

    override fun onDisabled(context: Context, intent: Intent) {
        AppLog.i(TAG, "Device admin disabled")
    }

    companion object {
        private const val TAG = "AdminReceiver"
    }
}
