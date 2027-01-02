package com.smajenterprise.incognitoaway.feature.tabblocking.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.content.ContextCompat
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.model.Browsers
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.activitylog.data.ActivityLogDatabase
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import com.smajenterprise.incognitoaway.feature.activityweb.domain.ActivityWebView
import com.smajenterprise.incognitoaway.feature.activityweb.service.ActivitySyncWorker
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import com.smajenterprise.incognitoaway.feature.partneralerts.service.PartnerSyncWorker
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.BrowserNotification
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.MonitoringPolicy
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.ClosedTabMessage

/**
 * Closes incognito tabs and records activity, using browsers' notifications. It runs whenever notification access is
 * allowed, so it also catches newly installed apps and keeps the background checks scheduled.
 */
class NotificationListener : NotificationListenerService() {
    private val prefs by lazy { AppPreferences(applicationContext) }
    private val database by lazy { ActivityLogDatabase(applicationContext) }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val pkg = intent.data?.schemeSpecificPart ?: return
            DeviceOwnerManager(context.applicationContext).onPackageInstalled(pkg)
        }
    }

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(this, packageReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }, ContextCompat.RECEIVER_NOT_EXPORTED) // system broadcasts still arrive
        Thread { DeviceOwnerManager(applicationContext).enforceBlockList() }.start()
    }

    override fun onDestroy() {
        unregisterReceiver(packageReceiver)
        database.close()
        super.onDestroy()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        // Also starts the regular check after an app update, without the user having to open the app.
        HealthCheckWorker.schedule(this)
        PartnerSyncWorker.schedule(this)
        ActivitySyncWorker.schedule(this)
        HealthCheckWorker.runSoon(this)
        closeTabsAlreadyOpen()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        HealthCheckWorker.runSoon(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val notification = BrowserNotification.from(sbn) ?: return
        val type = notification.type() ?: return
        val closed = type == EventLog.Type.INCOGNITO_TAB && onIncognitoTab(sbn)
        if (MonitoringPolicy.shouldRecordActivity(prefs)) {
            ActivityWebView.record(this, database, EventLog(type, notification.title, notification.text, notification.postedAt, closed))
        }
    }

    /** Browsers don't post their notification again for more tabs, so these would otherwise stay open. */
    private fun closeTabsAlreadyOpen() {
        if (!MonitoringPolicy.shouldBlockIncognito(prefs)) return
        runCatching { activeNotifications }.getOrNull().orEmpty()
            .filter { BrowserNotification.from(it)?.type() == EventLog.Type.INCOGNITO_TAB }
            .forEach(::onNotificationPosted)
    }

    /** Returns whether the tab was closed. */
    private fun onIncognitoTab(sbn: StatusBarNotification): Boolean {
        // Saved even if the tab is left open, e.g. outside the scheduled hours: it shows detection works.
        prefs.recordIncognitoDetected(sbn.packageName)
        val allowed = sbn.packageName in Browsers.CHROME && DeviceOwnerManager(applicationContext).isChromeIncognitoAllowed()
        if (allowed || !MonitoringPolicy.shouldBlockIncognito(prefs)) return false

        val closed = BrowserNotification.closeTabs(sbn)
        AppLog.d(TAG, if (closed) "Closed incognito tabs" else "Couldn't close incognito tabs")
        if (closed) ClosedTabMessage.show(this, prefs)
        return closed
    }

    private companion object {
        const val TAG = "NotificationListener"
    }
}
