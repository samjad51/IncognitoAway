package com.smajenterprise.incognitoaway.feature.uninstallprotection.receiver

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionHealth
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts

/** Only in the play flavour's manifest. The class name must never change: Android stores device admin access against it. */
class UninstallProtectionReceiver : DeviceAdminReceiver() {
    /** Android shows this before it lets the user deactivate the app. */
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence? =
        if (AppPreferences(context).uninstallProtectionEnabled) "This turns off uninstall protection." else null

    /** Reports it straight away, because the app may be about to be uninstalled. */
    override fun onDisabled(context: Context, intent: Intent) {
        if (!AppPreferences(context).uninstallProtectionEnabled) return
        HealthAlerts.alertNow(context, ProtectionProblem.Kind.UNINSTALL_PROTECTION_STOPPED)
        PartnerAlerts.reportProblems(context, ProtectionHealth.check(context))
    }
}
