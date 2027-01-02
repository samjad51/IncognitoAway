package com.smajenterprise.incognitoaway.feature.activityweb.domain

import android.content.Context
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.security.Authentication
import com.smajenterprise.incognitoaway.feature.activitylog.data.ActivityLogDatabase
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import com.smajenterprise.incognitoaway.feature.activityweb.data.ActivityHistoryApi
import com.smajenterprise.incognitoaway.feature.activityweb.service.ActivitySyncWorker
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts
import java.sql.Timestamp
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Lets new activity be viewed on the website, encrypted with the app password. */
object ActivityWebView {
    /** Anyone with the encrypted activity can guess at the password, so it has to be longer than usual. */
    const val MIN_PASSWORD_LENGTH = 12
    /** The subject of the email with the link. Must match ActivityLinkEmails.Subject in the API. */
    const val EMAIL_SUBJECT = "Your link to view phone activity"
    private const val KEPT_DAYS = 30L
    /** The last key made, with the password and device ID it was made from, because making one is slow. */
    private var cachedKey: Pair<Pair<String, String>, ByteArray>? = null

    fun minPasswordLength(prefs: AppPreferences): Int = if (prefs.activityWebOn) MIN_PASSWORD_LENGTH else Authentication.MIN_LENGTH

    fun isPasswordLongEnough(prefs: AppPreferences): Boolean = prefs.appPassword.length >= MIN_PASSWORD_LENGTH

    /**
     * Also emails the partner a link. There has to be a partner. Stays off if the email can't be sent. Blocks, and throws like
     * ApiClient.
     */
    @Synchronized
    fun turnOn(context: Context) {
        val prefs = AppPreferences(context.applicationContext)
        prefs.activityWebOn = true
        runCatching { sync(context) }.onFailure {
            if (!prefs.activityWebLinkSent) {
                turnOff(context)
                throw it
            }
            ActivitySyncWorker.runSoon(context) // it's on, but something is still waiting to be uploaded
        }
        ActivitySyncWorker.schedule(context)
    }

    /** Also deletes the website's copy, as soon as there's a connection. */
    fun turnOff(context: Context) {
        val prefs = AppPreferences(context.applicationContext)
        if (!prefs.activityWebOn) return
        prefs.activityWebDeletePending = true
        prefs.activityWebOn = false
        prefs.activityWebToken = ""
        ActivityLogDatabase(context.applicationContext).use { it.forgetWebIds() }
        ActivitySyncWorker.runSoon(context)
    }

    /** Sends a new partner their own link and stops the old one. Turns web viewing off if there's no partner now. */
    fun partnerChanged(context: Context) {
        val prefs = AppPreferences(context.applicationContext)
        if (!prefs.activityWebOn) return
        if (prefs.accountabilityPartner.isEmpty()) return turnOff(context)
        ActivitySyncWorker.runSoon(context)
    }

    /** Saves [log] on the phone, and uploads it if web viewing is on. */
    fun record(context: Context, database: ActivityLogDatabase, log: EventLog?) {
        val upload = AppPreferences(context.applicationContext).activityWebOn
        database.insertLog(log, if (upload) UUID.randomUUID().toString() else null)
        if (upload) ActivitySyncWorker.runAfterActivity(context)
    }

    /** Uploads and deletes whatever is waiting. Blocks, and throws like ApiClient. */
    @Synchronized
    fun sync(context: Context) {
        val prefs = AppPreferences(context.applicationContext)
        if (!prefs.activityWebOn && !prefs.activityWebDeletePending) return
        withSync(context, prefs) { run() }
    }

    /** Emails the partner the link again. Web viewing has to be on. Blocks, and throws like ApiClient. */
    @Synchronized
    fun resendLink(context: Context) = withSync(context, AppPreferences(context.applicationContext)) { resendLink() }

    private fun withSync(context: Context, prefs: AppPreferences, action: ActivitySync.() -> Unit) =
        ActivityLogDatabase(context.applicationContext).use { ActivitySync(ActivityHistoryApi.Http, SavedState(prefs), SavedLogs(it)).action() }

    private class SavedState(private val prefs: AppPreferences) : ActivitySync.State {
        override val on get() = prefs.activityWebOn
        override val partnerEmail get() = prefs.accountabilityPartner
        override var savedToken by prefs::activityWebToken
        override var savedPartner by prefs::activityWebSavedPartner
        override var deletePending by prefs::activityWebDeletePending
        override fun encryptionKey(deviceId: String): ByteArray {
            val source = prefs.appPassword to deviceId
            return cachedKey?.takeIf { it.first == source }?.second
                ?: ActivityCrypto.deriveKey(source.first, source.second).also { cachedKey = source to it }
        }
        override fun deviceToken() = PartnerAlerts.deviceToken(prefs)
        override fun existingDeviceToken() = prefs.partnerDeviceToken
        override fun forgetDeviceToken(token: String) = PartnerAlerts.forgetDeviceToken(prefs, token)
    }

    private class SavedLogs(private val database: ActivityLogDatabase) : ActivitySync.Logs {
        override fun toUpload(limit: Int) = database.logsToUpload(limit)
        override fun deletions(limit: Int) = database.webDeletions(limit)
        override fun markSynced(uploadedIds: Collection<String>, deletedIds: Collection<String>) = database.markSynced(uploadedIds, deletedIds)
        override fun uploadAgain() = database.uploadAgain(Timestamp(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(KEPT_DAYS)))
    }
}
