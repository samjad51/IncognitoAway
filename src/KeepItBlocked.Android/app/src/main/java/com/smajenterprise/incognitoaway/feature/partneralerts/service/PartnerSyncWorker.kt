package com.smajenterprise.incognitoaway.feature.partneralerts.service

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.partneralerts.data.PartnerAlertsApi
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Checks in with the API and sends waiting events. If check-ins stop for 24 hours, the API emails the
 * partner, which is how they find out about an uninstall. WorkManager stores this class's name, so renaming it
 * would stop check-ins for existing users, and their partners would be told the app may have been uninstalled.
 */
class PartnerSyncWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = AppPreferences(applicationContext)
        val partner = prefs.accountabilityPartner
        if (partner.isEmpty() && !prefs.partnerOnWebsite) return Result.success()
        if (partner.isNotEmpty() && prefs.partnerUserName.isEmpty()) return Result.success() // Settings asks for it

        val events = PartnerAlerts.queue(prefs)
        // Set first: if the answer is lost, the API may still have the partner.
        if (partner.isNotEmpty()) prefs.partnerOnWebsite = true
        return try {
            val token = PartnerAlerts.deviceToken(prefs)
            val status = try {
                PartnerAlertsApi.sync(token, partner, prefs.partnerUserName, events)
            } catch (e: PartnerAlertsApi.UnknownDevice) {
                PartnerAlerts.forgetDeviceToken(prefs, token)
                throw e // tried again with a new token
            }
            PartnerAlerts.removeSent(prefs, events)
            // If the partner was changed during the request, another one is already waiting to run.
            if (prefs.accountabilityPartner == partner) {
                PartnerAlerts.saveStatus(applicationContext, status)
                if (partner.isEmpty()) prefs.partnerOnWebsite = false
            }
            Result.success()
        } catch (e: IOException) {
            AppLog.d(TAG, "Couldn't check in: ${e.message}")
            Result.retry()
        } catch (e: PartnerAlertsApi.Refused) {
            AppLog.d(TAG, "Check-in refused: ${e.message}")
            Result.failure()
        }
    }

    companion object {
        private const val TAG = "PartnerSync"
        private const val PERIODIC_WORK = "partner_sync"
        private const val SOON_WORK = "partner_sync_soon"
        /** Well under the API's 24 hours, because Android may run it late. */
        private const val INTERVAL_HOURS = 6L
        private const val BACKOFF_SECONDS = 30L

        private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Starts regular check-ins if there's a partner and they aren't already scheduled. */
        fun schedule(context: Context) = withWorkManager(context) {
            if (AppPreferences(context.applicationContext).accountabilityPartner.isNotEmpty()) {
                enqueueUniquePeriodicWork(
                    PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<PartnerSyncWorker>(INTERVAL_HOURS, TimeUnit.HOURS).setConstraints(online).build()
                )
            }
        }

        /** Checks in as soon as there's a connection. */
        fun runSoon(context: Context) = withWorkManager(context) {
            enqueueUniqueWork(
                SOON_WORK, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<PartnerSyncWorker>()
                    .setConstraints(online)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
                    .build()
            )
        }

        /** A failure here must never take down the screens and services that call it. */
        private fun withWorkManager(context: Context, block: WorkManager.() -> Unit) {
            runCatching { WorkManager.getInstance(context.applicationContext).block() }
                .onFailure { AppLog.d(TAG, "WorkManager unavailable: ${it.message}") }
        }
    }
}
