package com.smajenterprise.incognitoaway.feature.activityweb.service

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
import com.smajenterprise.incognitoaway.core.network.ApiClient
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.activityweb.domain.ActivityWebView
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Keeps the website's encrypted copy of the activity up to date. WorkManager stores this class's name, so don't rename it. */
class ActivitySyncWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result = try {
        ActivityWebView.sync(applicationContext)
        Result.success()
    } catch (e: IOException) {
        AppLog.d(TAG, "Couldn't sync activity: ${e.message}")
        Result.retry()
    } catch (e: ApiClient.Refused) {
        AppLog.d(TAG, "Activity refused: ${e.message}")
        Result.failure()
    }

    companion object {
        private const val TAG = "ActivitySync"
        private const val PERIODIC_WORK = "activity_sync"
        private const val SOON_WORK = "activity_sync_soon"
        private const val INTERVAL_HOURS = 6L
        private const val BACKOFF_SECONDS = 30L
        /** Lets entries recorded close together be sent together. */
        private const val ACTIVITY_DELAY_SECONDS = 30L

        private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Starts regular syncs if web viewing is on and they aren't already scheduled. */
        fun schedule(context: Context) = withWorkManager(context) {
            if (AppPreferences(context.applicationContext).activityWebOn) {
                enqueueUniquePeriodicWork(
                    PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<ActivitySyncWorker>(INTERVAL_HOURS, TimeUnit.HOURS).setConstraints(online).build()
                )
            }
        }

        /** Syncs as soon as there's a connection. */
        fun runSoon(context: Context) = withWorkManager(context) {
            enqueueUniqueWork(SOON_WORK, ExistingWorkPolicy.REPLACE, request(delaySeconds = 0))
        }

        /** Syncs shortly, unless that's already going to happen. */
        fun runAfterActivity(context: Context) = withWorkManager(context) {
            enqueueUniqueWork(SOON_WORK, ExistingWorkPolicy.KEEP, request(ACTIVITY_DELAY_SECONDS))
        }

        private fun request(delaySeconds: Long) = OneTimeWorkRequestBuilder<ActivitySyncWorker>()
            .setConstraints(online)
            .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()

        /** A failure here must never take down the screens and services that call it. */
        private inline fun withWorkManager(context: Context, block: WorkManager.() -> Unit) {
            runCatching { WorkManager.getInstance(context.applicationContext).block() }
                .onFailure { AppLog.d(TAG, "WorkManager unavailable: ${it.message}") }
        }
    }
}
