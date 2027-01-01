package com.smajenterprise.incognitoaway.feature.health.service

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.app.LauncherActivity
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionHealth
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem

/**
 * One notification saying that protection needs attention. It appears on the protected phone, so the wording
 * is deliberately neutral: what's wrong is only shown inside the app, behind the password.
 */
object HealthAlerts {
    private const val TAG = "HealthAlerts"
    private const val CHANNEL_ID = "protection_status"
    private const val NOTIFICATION_ID = 1002
    private const val REMIND_AFTER_MS = 24 * 60 * 60 * 1000L

    /** False if notifications are off for the whole app, or just for the alerts category. */
    fun canBeShown(context: Context): Boolean {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        // The category doesn't exist until the first alert, and it's on when it's created.
        return manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** Called after a background check. Alerts about anything new, and reminds once a day. */
    fun update(context: Context, problems: List<ProtectionProblem>) {
        val prefs = AppPreferences(context)
        val keys = problems.map { it.key }.toSet()
        if (keys.isEmpty()) {
            clear(context)
            return
        }
        // Not recorded as alerted, so the user is told as soon as notifications are allowed.
        if (!canBeShown(context)) return
        val now = System.currentTimeMillis()
        if (shouldAlert(keys, prefs.alertedProblems, prefs.lastAlertAt, now)) {
            show(context)
            prefs.lastAlertAt = now
        }
        prefs.alertedProblems = keys
    }

    /**
     * Alerts straight away if [kind] is a problem now and the user hasn't been told. Leaves other problems to the
     * background check. A failure here must never take down the protection services that call it.
     */
    fun alertNow(context: Context, kind: ProtectionProblem.Kind) {
        runCatching {
            val prefs = AppPreferences(context)
            if (!prefs.protectionAlertsEnabled || !prefs.onboardingComplete || !canBeShown(context)) return
            val keys = ProtectionHealth.check(context).filter { it.kind == kind }.map { it.key }.toSet()
            val alerted = prefs.alertedProblems
            if (alerted.containsAll(keys)) return
            show(context)
            prefs.lastAlertAt = System.currentTimeMillis()
            prefs.alertedProblems = alerted + keys
        }.onFailure { AppLog.d(TAG, "Couldn't alert: ${it.message}") }
    }

    /** Called when Home is showing [problems], so there's no need to alert about them as well. */
    fun seen(context: Context, problems: List<ProtectionProblem>) {
        clear(context)
        if (problems.isEmpty()) return
        val prefs = AppPreferences(context)
        prefs.alertedProblems = problems.map { it.key }.toSet()
        prefs.lastAlertAt = System.currentTimeMillis()
    }

    fun clear(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        AppPreferences(context).alertedProblems = emptySet()
    }

    fun shouldAlert(current: Set<String>, alerted: Set<String>, lastAlertAt: Long, now: Long): Boolean = when {
        current.isEmpty() -> false
        (current - alerted).isNotEmpty() -> true
        else -> now - lastAlertAt >= REMIND_AFTER_MS || now < lastAlertAt // the clock was moved back
    }

    @SuppressLint("MissingPermission") // checked by canBeShown
    private fun show(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Protection status", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Tells you when something needs attention" }
            )
        }
        // Opens the lock screen first. Uses the activity, not its launcher alias, which is disabled when the icon is hidden.
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, LauncherActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_shield)
                .setContentTitle("Protection needs attention")
                .setContentText("Open the app to see what needs fixing.")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        )
    }
}
