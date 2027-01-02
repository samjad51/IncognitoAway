package com.smajenterprise.incognitoaway.feature.partneralerts.service

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.await
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.network.ApiClient
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.partneralerts.data.PartnerAlertsApi
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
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
        val partner = prefs.alertsPartner
        if (partner.isEmpty() && !prefs.partnerOnWebsite) return Result.success()
        if (partner.isNotEmpty() && prefs.partnerUserName.isEmpty()) return Result.success() // Settings asks for it

        return try {
            if (partner.isEmpty()) removePartner(prefs) else checkIn(prefs, partner)
            Result.success()
        } catch (e: IOException) {
            AppLog.d(TAG, "Couldn't check in: ${e.message}")
            Result.retry()
        } catch (e: ApiClient.Refused) {
            AppLog.d(TAG, "Check-in refused: ${e.message}")
            Result.failure()
        }
    }

    private fun checkIn(prefs: AppPreferences, partner: String) {
        val token = PartnerAlerts.deviceToken(prefs)
        val status = try {
            if (PartnerAlerts.isPartnerSaved(prefs)) sync(prefs, token) else PartnerAlerts.savePartner(prefs, token)
        } catch (e: ApiClient.UnknownDevice) {
            PartnerAlerts.forgetDeviceToken(prefs, token)
            throw e // tried again with a new token
        }
        // If the partner was changed during the request, another one is already waiting to run.
        if (prefs.alertsPartner == partner) PartnerAlerts.saveStatus(applicationContext, status)
    }

    private fun sync(prefs: AppPreferences, token: String): PartnerStatus {
        val events = PartnerAlerts.queue(prefs)
        PartnerAlertsApi.sync(token, events)
        PartnerAlerts.removeSent(prefs, events)
        val status = PartnerAlertsApi.getPartner(token)
        if (status == null) {
            prefs.partnerSaved = ""
            throw IOException("The API has no partner") // tried again, which saves them
        }
        return status
    }

    /** Sends waiting events first, so the partner being removed still hears about them. */
    private fun removePartner(prefs: AppPreferences) {
        val events = PartnerAlerts.queue(prefs)
        val token = prefs.partnerDeviceToken
        // Without a token, no partner was ever invited.
        if (token.isNotEmpty()) {
            try {
                PartnerAlerts.sendEvents(prefs, token)
                PartnerAlertsApi.removePartner(token)
            } catch (e: ApiClient.UnknownDevice) {
                PartnerAlerts.forgetDeviceToken(prefs, token) // the API has nothing left to remove
            }
        }
        prefs.partnerSaved = ""
        PartnerAlerts.removeSent(prefs, events)
        if (prefs.alertsPartner.isEmpty()) {
            PartnerAlerts.saveStatus(applicationContext, null)
            prefs.partnerOnWebsite = false
        }
    }

    companion object {
        private const val TAG = "PartnerSync"
        private const val PERIODIC_WORK = "partner_sync"
        private const val SOON_WORK = "partner_sync_soon"
        /** Well under the API's 24 hours, because Android may run it late. */
        private const val INTERVAL_HOURS = 6L
        private const val BACKOFF_SECONDS = 30L
        private const val WAIT_MILLIS = 20_000L

        private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Starts regular check-ins if a partner gets alerts and they aren't already scheduled. */
        fun schedule(context: Context) = withWorkManager(context) {
            if (AppPreferences(context.applicationContext).alertsPartner.isNotEmpty()) {
                enqueueUniquePeriodicWork(
                    PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<PartnerSyncWorker>(INTERVAL_HOURS, TimeUnit.HOURS).setConstraints(online).build()
                )
            }
        }

        /** Checks in as soon as there's a connection. */
        fun runSoon(context: Context) = withWorkManager(context) {
            enqueueUniqueWork(SOON_WORK, ExistingWorkPolicy.REPLACE, soonRequest())
        }

        /**
         * Checks in and waits for the first attempt to finish. Returns whether it succeeded. If it didn't, it's
         * still tried again in the background, unless the API refused it.
         */
        suspend fun runAndWait(context: Context): Boolean {
            val request = soonRequest()
            var succeeded = false
            withWorkManager(context) {
                val info = withTimeoutOrNull(WAIT_MILLIS) {
                    enqueueUniqueWork(SOON_WORK, ExistingWorkPolicy.REPLACE, request).await()
                    // It's null if another check-in replaced this one, and enqueued again if it's waiting to retry.
                    getWorkInfoByIdFlow(request.id).first {
                        it == null || it.state.isFinished || (it.state == WorkInfo.State.ENQUEUED && it.runAttemptCount > 0)
                    }
                }
                succeeded = info?.state == WorkInfo.State.SUCCEEDED
            }
            return succeeded
        }

        private fun soonRequest() = OneTimeWorkRequestBuilder<PartnerSyncWorker>()
            .setConstraints(online)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()

        /** A failure here must never take down the screens and services that call it. */
        private inline fun withWorkManager(context: Context, block: WorkManager.() -> Unit) {
            runCatching { WorkManager.getInstance(context.applicationContext).block() }
                .onFailure { AppLog.d(TAG, "WorkManager unavailable: ${it.message}") }
        }
    }
}
