package com.smajenterprise.incognitoaway.feature.health.service

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionHealth
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts
import java.util.concurrent.TimeUnit

/**
 * Checks that protection is still working, and tells the user and their accountability partner if it isn't. WorkManager stores this class's
 * name, so renaming it stops checks for existing users until the app or its notification listener next starts.
 */
class HealthCheckWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = AppPreferences(applicationContext)
        if (!prefs.healthChecksNeeded || !prefs.onboardingComplete) return Result.success()

        var problems = ProtectionHealth.check(applicationContext)
        if (problems.isNotEmpty()) {
            // This check may have just started the app's process, with Android still restarting its services.
            Thread.sleep(RECHECK_AFTER_MS)
            if (isStopped) return Result.success()
            problems = ProtectionHealth.check(applicationContext)
        }
        if (prefs.protectionAlertsEnabled) HealthAlerts.update(applicationContext, problems)
        PartnerAlerts.reportProblems(applicationContext, problems)
        return Result.success()
    }

    companion object {
        private const val TAG = "HealthCheck"
        private const val PERIODIC_WORK = "protection_health"
        private const val SOON_WORK = "protection_health_soon"
        private const val INTERVAL_MINUTES = 20L
        private const val SOON_DELAY_SECONDS = 15L
        private const val RECHECK_AFTER_MS = 10_000L

        /** Starts the regular check if it isn't already scheduled. Android may run it later than asked to save battery. */
        fun schedule(context: Context) = withWorkManager(context) {
            if (AppPreferences(context).healthChecksNeeded) {
                enqueueUniquePeriodicWork(
                    PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<HealthCheckWorker>(INTERVAL_MINUTES, TimeUnit.MINUTES).build()
                )
            }
        }

        /** Checks shortly after something changed. The delay lets a restart, update or in-app change settle first. */
        fun runSoon(context: Context) = withWorkManager(context) {
            enqueueUniqueWork(
                SOON_WORK, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<HealthCheckWorker>().setInitialDelay(SOON_DELAY_SECONDS, TimeUnit.SECONDS).build()
            )
        }

        /** Starts or stops the regular check, after a change to who wants to know. */
        fun reschedule(context: Context) = if (AppPreferences(context).healthChecksNeeded) schedule(context) else cancel(context)

        private fun cancel(context: Context) = withWorkManager(context) {
            cancelUniqueWork(PERIODIC_WORK)
            cancelUniqueWork(SOON_WORK)
        }

        /** A failure here must never take down the protection services that call it. */
        private fun withWorkManager(context: Context, block: WorkManager.() -> Unit) {
            runCatching { WorkManager.getInstance(context.applicationContext).block() }
                .onFailure { AppLog.d(TAG, "WorkManager unavailable: ${it.message}") }
        }
    }
}
