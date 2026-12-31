package com.smajenterprise.incognitoaway.feature.tabblocking.ui

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences

/** The optional message shown when an incognito tab is closed. */
object ClosedTabMessage {
    private const val TAG = "ClosedTabMessage"
    private const val VIBRATE_MS = 100L
    /** Longer messages are shown twice, to give time to read them. */
    private const val SHORT_MESSAGE_LENGTH = 10

    /** Android hides messages from background apps that aren't allowed to send notifications. */
    fun canBeShown(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun show(context: Context, prefs: AppPreferences) {
        if (!prefs.closedTabMessageEnabled) return
        val message = prefs.closedTabMessage
        Handler(Looper.getMainLooper()).post {
            repeat(if (message.length > SHORT_MESSAGE_LENGTH) 2 else 1) {
                Toast.makeText(context.applicationContext, message, Toast.LENGTH_LONG).show()
            }
        }
        if (prefs.closedTabVibrate) vibrate(context)
    }

    @SuppressLint("MissingPermission") // declared in the manifest
    @Suppress("DEPRECATION")
    private fun vibrate(context: Context) {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (!vibrator.hasVibrator()) return
        // Android ignores vibrations from background apps unless they're marked as a notification.
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(VIBRATE_MS, VibrationEffect.DEFAULT_AMPLITUDE), attributes)
            } else {
                vibrator.vibrate(VIBRATE_MS, attributes)
            }
        }.onFailure { AppLog.d(TAG, "Couldn't vibrate: ${it.message}") }
    }
}
