package com.smajenterprise.incognitoaway.feature.appblocking.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.appblocking.ui.AppBlockedActivity
import com.smajenterprise.incognitoaway.feature.blocklist.domain.BlockHours
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import com.smajenterprise.incognitoaway.feature.uninstallprotection.domain.RemovalScreens
import com.smajenterprise.incognitoaway.feature.uninstallprotection.domain.UninstallProtection
import com.smajenterprise.incognitoaway.feature.webfilter.domain.BrowserDnsScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Covers blocked apps with a block screen when they're opened (Basic), the settings screens that would undo
 * [UninstallProtection], and the DNS settings in browsers. It's only told a window's app, class and title, and the label
 * of what's tapped while a browser's settings are open: res/xml/app_block_service.xml doesn't ask for window content.
 *
 * The class name must never change: Android stores the user's accessibility access against it.
 */
class AppBlockService : AccessibilityService() {
    private lateinit var prefs: AppPreferences
    private lateinit var removalScreens: RemovalScreens
    private val browserDns = BrowserDnsScreen()
    private val handler = Handler(Looper.getMainLooper())
    private var leavingBrowserDns = false
    /** The app on the block list that's open now, outside its hours. */
    private var waitingApp: String? = null
    private val everyMinute = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = coverWaitingApp()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        removalScreens = UninstallProtection.removalScreens(this)
        prefs = AppPreferences(this)
        prefs.appBlockingWasOn = true
        _connected.value = true
        HealthCheckWorker.runSoon(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!::prefs.isInitialized) return
        val texts = event.text.map { it.toString() }
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED) {
            if (browserDns.onTap(texts) && shouldCoverBrowserDns()) leaveBrowserDns()
            return
        }
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val className = event.className?.toString().orEmpty()
        val isBrowserDns = browserDns.onWindow(className, texts)
        watchTaps(browserDns.inBrowserSettings && shouldCoverBrowserDns())
        // Checked again here because the default home screen, phone app or keyboard can change after an app is blocked.
        val isBrowser = AppBlocking.isBlockedBrowser(this, prefs, pkg)
        val isListed = (isBrowser || pkg in prefs.blockedApps) && !AppBlocking.isEssential(this, pkg)
        val isBlockedNow = isListed && (isBrowser || BlockHours.isAppBlocked(prefs, pkg))
        // Android's own classes are dialogs, keyboards and the notification shade. Apps can also send one just after they're closed.
        if (!className.startsWith("android")) waitFor(pkg.takeIf { isListed && !isBlockedNow })
        if (removalScreens.isRemovalScreen(pkg, className, texts)
            && UninstallProtection.shouldCover(this, prefs)
        ) {
            cover(AppBlockedActivity.removalIntent(this))
            return
        }
        if (!isBlockedNow) {
            if (isBrowserDns && shouldCoverBrowserDns()) leaveBrowserDns()
            return
        }
        cover(AppBlockedActivity.intent(this, pkg))
    }

    /** Checks every minute whether the hours of [app] have started while it's open, or stops checking if it's null. */
    private fun waitFor(app: String?) {
        if (app != null && waitingApp == null) {
            ContextCompat.registerReceiver(this, everyMinute, IntentFilter(Intent.ACTION_TIME_TICK), ContextCompat.RECEIVER_NOT_EXPORTED)
        } else if (app == null && waitingApp != null) {
            unregisterReceiver(everyMinute)
        }
        waitingApp = app
    }

    private fun coverWaitingApp() {
        val app = waitingApp ?: return
        if (!BlockHours.isAppBlocked(prefs, app)) return
        waitFor(null)
        cover(AppBlockedActivity.intent(this, app))
    }

    private fun shouldCoverBrowserDns() = prefs.blockBrowserDns && prefs.contentFilterEnabled

    /** Asks Android for taps, in every app, or stops asking. */
    private fun watchTaps(watch: Boolean) {
        val info = serviceInfo ?: return
        val types = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or if (watch) AccessibilityEvent.TYPE_VIEW_CLICKED else 0
        if (info.eventTypes != types) serviceInfo = info.apply { eventTypes = types }
    }

    /** Goes back from the page before covering it, so the browser doesn't open on it next time. */
    private fun leaveBrowserDns() {
        if (leavingBrowserDns) return
        leavingBrowserDns = true
        performGlobalAction(GLOBAL_ACTION_BACK)
        handler.postDelayed({
            leavingBrowserDns = false
            cover(AppBlockedActivity.browserDnsIntent(this))
        }, GO_BACK_MILLIS)
    }

    private fun cover(blockScreen: Intent) {
        try {
            startActivity(blockScreen)
        } catch (e: Exception) {
            AppLog.d(TAG, "Couldn't show the block screen: ${e.message}")
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        waitFor(null)
        _connected.value = false
        if (!AppBlocking.isSwitchedOn(this)) {
            HealthAlerts.alertNow(this, ProtectionProblem.Kind.APP_BLOCKING_STOPPED)
            HealthAlerts.alertNow(this, ProtectionProblem.Kind.UNINSTALL_PROTECTION_STOPPED)
        }
        HealthCheckWorker.runSoon(this)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AppBlockService"
        /** Long enough for the browser to go back before the block screen opens, which would otherwise be closed instead. */
        private const val GO_BACK_MILLIS = 400L
        private val _connected = MutableStateFlow(false)
        /** Changes when access is turned on or off, so open screens can refresh. */
        val connected: StateFlow<Boolean> = _connected.asStateFlow()
    }
}
