package com.smajenterprise.incognitoaway.feature.changelock.domain

import android.content.Context
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.security.PasswordHash
import com.smajenterprise.incognitoaway.feature.activityweb.domain.ActivityWebView

/** The password that opens the app, and approves changes unless unlock codes are on. Only a hash of it is saved. */
object AppPassword {
    /** Slow: call off the main thread. */
    fun matches(context: Context, password: String): Boolean =
        PasswordHash.matches(password, AppPreferences(context.applicationContext).appPasswordHash)

    /** Also stops any reset code that was waiting to be used. Slow: call off the main thread. */
    fun set(context: Context, password: String) {
        val prefs = AppPreferences(context.applicationContext)
        prefs.appPasswordHash = PasswordHash.create(password)
        prefs.passwordResetId = ""
        ActivityWebView.passwordChanged(context, password)
    }

    fun clear(context: Context) {
        val prefs = AppPreferences(context.applicationContext)
        prefs.appPasswordHash = ""
        prefs.passwordResetId = ""
        prefs.askPasswordOnOpen = true // the default for the next password
        ActivityWebView.turnOff(context) // it's encrypted with the password
    }
}
