package com.smajenterprise.incognitoaway.feature.changelock.domain

import android.content.Context
import com.smajenterprise.incognitoaway.core.network.UnlockKeys
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import java.security.SecureRandom

/** Checks [PasswordResetToken]s for this phone. */
class PasswordResets(private val context: Context) {
    private val prefs = AppPreferences(context)

    /** What support needs to make a code for this phone, such as "K7QM-2XHD". It changes when the password does. */
    val phoneId: String
        get() {
            if (prefs.passwordResetId.isEmpty()) {
                val random = SecureRandom()
                prefs.passwordResetId = (1..8).map { LETTERS[random.nextInt(LETTERS.length)] }.joinToString("").chunked(4).joinToString("-")
            }
            return prefs.passwordResetId
        }

    /** Blocks while it fetches the API's keys: call off the main thread. */
    fun check(token: String): PasswordResetToken.Result =
        // Otherwise an old code could be kept working by moving the clock back.
        if (!DelayTokens(context).clockIsAutomatic) PasswordResetToken.Result.CLOCK_NOT_AUTOMATIC
        else PasswordResetToken.check(token, phoneId, System.currentTimeMillis(), UnlockKeys.current())

    private companion object {
        /** None that look alike. */
        const val LETTERS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
    }
}
