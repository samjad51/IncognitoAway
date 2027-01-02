package com.smajenterprise.incognitoaway.app

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.auth.ui.LoginActivity
import com.smajenterprise.incognitoaway.feature.dashboard.ui.DashboardActivity
import com.smajenterprise.incognitoaway.feature.onboarding.ui.OnboardingActivity

/**
 * Invisible entry point. Sends the user to onboarding, the unlock screen or Home.
 * If the user hides the app icon, the secret dialer code opens [LoginActivity] directly instead.
 */
class LauncherActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = AppPreferences(this)
        val next = when {
            !prefs.onboardingComplete -> OnboardingActivity::class.java
            prefs.passwordNeededToOpen -> LoginActivity::class.java
            else -> DashboardActivity::class.java
        }
        startActivity(Intent(this, next))
        finish()
    }

    companion object {
        /**
         * For notifications: goes through the unlock screen, so they can't be used to get past the app password. Uses this
         * class rather than the manifest's alias, which is disabled while the app icon is hidden.
         */
        fun pendingIntent(context: Context): PendingIntent = PendingIntent.getActivity(
            context, 0, Intent(context, LauncherActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
