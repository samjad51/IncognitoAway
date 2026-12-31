package com.smajenterprise.incognitoaway.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.auth.ui.LoginActivity
import com.smajenterprise.incognitoaway.feature.dashboard.ui.DashboardActivity
import com.smajenterprise.incognitoaway.feature.onboarding.ui.OnboardingActivity

/**
 * Invisible entry point. Sends the user to onboarding, the unlock screen or Home.
 * If the user hides the app icon this activity is disabled, and the secret dialer code
 * opens [LoginActivity] directly instead.
 */
class LauncherActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefConfig = AppPreferences(this)
        val next = when {
            !prefConfig.onboardingComplete -> OnboardingActivity::class.java
            prefConfig.passwordNeededToOpen -> LoginActivity::class.java
            else -> DashboardActivity::class.java
        }
        startActivity(Intent(this, next))
        finish()
    }
}
