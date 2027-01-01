package com.smajenterprise.incognitoaway.feature.appblocking.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.appblocking.ui.AppBlockedActivity
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Covers blocked apps with a block screen when they're opened (Basic). It's only told which app a
 * window belongs to: res/xml/app_block_service.xml doesn't ask for window content.
 *
 * The class name must never change: Android stores the user's accessibility access against it.
 */
class AppBlockService : AccessibilityService() {
    private lateinit var prefs: AppPreferences

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = AppPreferences(this)
        prefs.appBlockingWasOn = true
        _connected.value = true
        HealthCheckWorker.runSoon(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || !::prefs.isInitialized) return
        val pkg = event.packageName?.toString() ?: return
        // Checked again here because the default home screen, phone app or keyboard can change after an app is blocked.
        if (pkg !in prefs.blockedApps || AppBlocking.isEssential(this, pkg)) return
        try {
            startActivity(AppBlockedActivity.intent(this, pkg))
        } catch (e: Exception) {
            AppLog.d(TAG, "Couldn't show the block screen: ${e.message}")
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        _connected.value = false
        if (!AppBlocking.isSwitchedOn(this)) HealthAlerts.alertNow(this, ProtectionProblem.Kind.APP_BLOCKING_STOPPED)
        HealthCheckWorker.runSoon(this)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AppBlockService"
        private val _connected = MutableStateFlow(false)
        /** Changes when access is turned on or off, so open screens can refresh. */
        val connected: StateFlow<Boolean> = _connected.asStateFlow()
    }
}
