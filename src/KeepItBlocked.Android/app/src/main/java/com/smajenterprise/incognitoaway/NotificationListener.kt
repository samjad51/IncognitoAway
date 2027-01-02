package com.smajenterprise.incognitoaway

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.content.ContextCompat
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.activitylog.data.ActivityLogDatabase
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import com.smajenterprise.incognitoaway.feature.activitylog.domain.LogFactory
import com.smajenterprise.incognitoaway.feature.activityweb.domain.ActivityWebView
import com.smajenterprise.incognitoaway.feature.activityweb.service.ActivitySyncWorker
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import com.smajenterprise.incognitoaway.feature.partneralerts.service.PartnerSyncWorker
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoTabCloser
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.MonitoringPolicy
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.NotificationHolder
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.ClosedTabMessage

/**
 * Watches browser notifications to detect and close incognito tabs.
 *
 * This class deliberately lives in the root package and must never be moved or renamed: Android stores
 * the user's notification-access grant against its fully-qualified name, so changing it would silently
 * revoke access for everyone who updates.
 */
class NotificationListener : NotificationListenerService() {
    private var prefConfig: AppPreferences? = null
    private val tabManager = IncognitoTabCloser()
    private val database = ActivityLogDatabase(this)


    override fun onCreate() {
        super.onCreate()
        prefConfig = AppPreferences(getApplicationContext())
        // This service runs whenever notification access is allowed, so it's where new installs are caught.
        ContextCompat.registerReceiver(this, packageReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }, ContextCompat.RECEIVER_NOT_EXPORTED) // system broadcasts still arrive
        Thread { DeviceOwnerManager(applicationContext).enforceBlockList() }.start()
        AppLog.d("APP_LOG", "Service Created - NotificationListener Service was CREATED.")
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        // Also starts the regular check after an app update, without the user having to open the app.
        HealthCheckWorker.schedule(this)
        PartnerSyncWorker.schedule(this)
        ActivitySyncWorker.schedule(this)
        HealthCheckWorker.runSoon(this)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        HealthCheckWorker.runSoon(this)
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val pkg = intent.data?.schemeSpecificPart ?: return
            DeviceOwnerManager(context.applicationContext).onPackageInstalled(pkg)
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageReceiver) }
        AppLog.d("APP_LOG", "Service Destroyed - NotificationListener Service was DESTROYED.")
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) {
            return
        }

        val newNotification =
            NotificationHolder(sbn.getNotification(), sbn.getPackageName(), sbn.getPostTime())
        AppLog.d("APP_LOG", "Notification Posted: " + newNotification.toString())

        // Recorded whether or not the tab gets closed, e.g. outside scheduled hours: it shows detection works.
        if (newNotification.isIncognitoOpenNotification) {
            newNotification.packageName?.let { prefConfig!!.recordIncognitoDetected(it) }
        }

        // At Strict the parent can allow incognito in Chrome; Chrome tabs are then left open.
        val chromeAllowed = newNotification.packageName in AppConstants.CHROME_PACKAGE_NAMES &&
                DeviceOwnerManager(applicationContext).isChromeIncognitoAllowed()

        if (newNotification.isIncognitoOpenNotification && !chromeAllowed && MonitoringPolicy.shouldBlockIncognito(
                prefConfig!!
            )
        ) {
            val blocked = tabManager.validateNotification(newNotification)
            if (blocked) ClosedTabMessage.show(this, prefConfig!!)

            if (MonitoringPolicy.shouldActivityLog(prefConfig!!)) {
                var extras = ""
                if (blocked) {  //fyi, this check is redundant
                    extras = EventLog.WAS_BLOCKED_EXTRA
                }
                val log = LogFactory.createLog(
                    newNotification.title,
                    newNotification.text,
                    extras,
                    EventLog.INCOGNITO_LOG_TYPE,
                    newNotification.timeStamp.toString()
                )
                ActivityWebView.record(this, database, log)
                return
            }
        }

        //ASSERTION: Will only reach here if No Incognito Tab was closed
        // May not hve been closed because:
        //      - Was not an incognito tab
        //          - Not Incognito Tab, but was a Media notification for example (for Activity Logging
        //          - Was from a notification from non supported app (eg: whatsapp) for example (don't log)
        //      - Was incognito tab but tab blocking is off, it's outside the scheduled hours, or incognito is allowed in Chrome
        if (newNotification.isSupportedBrowserNotification && MonitoringPolicy.shouldActivityLog(
                prefConfig!!
            )
        ) {
            //Will check what type of notification it is. If it is Incognito type, and reached here, means that it wasn't closed
            //hence extras are all the same
            val noExtras = ""
            // Browsers also post notifications we don't record, e.g. from websites
            val type = newNotification.notificationEventLogType ?: return
            val log = LogFactory.createLog(
                newNotification.title,
                newNotification.text,
                noExtras,
                type,
                newNotification.timeStamp.toString()
            )

            ActivityWebView.record(this, database, log)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        //Do Nothing if Notification Removed
        if (sbn != null) {
            AppLog.d("APP_LOG", "Notification Removed " + sbn.toString())
        } else {
            AppLog.d("APP_LOG", "Notification Removed. Was null ")
        }
    }
}
