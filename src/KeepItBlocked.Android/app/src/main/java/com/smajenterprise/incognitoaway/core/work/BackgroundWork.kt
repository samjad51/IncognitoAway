package com.smajenterprise.incognitoaway.core.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.WorkManager
import com.smajenterprise.incognitoaway.core.logging.AppLog

val ONLINE: Constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

/** Runs [block], or logs if it fails: that must never take down the screens and protection services that schedule work. */
inline fun withWorkManager(context: Context, tag: String, block: WorkManager.() -> Unit) {
    runCatching { WorkManager.getInstance(context.applicationContext).block() }
        .onFailure { AppLog.w(tag, "WorkManager unavailable: ${it.message}") }
}
