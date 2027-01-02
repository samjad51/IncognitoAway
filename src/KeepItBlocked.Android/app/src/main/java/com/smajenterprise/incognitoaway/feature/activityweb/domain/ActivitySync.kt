package com.smajenterprise.incognitoaway.feature.activityweb.domain

import com.smajenterprise.incognitoaway.core.network.ApiClient
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import com.smajenterprise.incognitoaway.feature.activityweb.data.ActivityHistoryApi

/** Brings the website's encrypted copy of the activity up to date. */
class ActivitySync(private val api: ActivityHistoryApi, private val state: State, private val logs: Logs) {
    /** What's remembered between syncs. See the properties of the same names in AppPreferences. */
    interface State {
        val on: Boolean
        val partnerEmail: String
        var savedToken: String
        var savedPartner: String
        var deletePending: Boolean

        /** The key made from the current app password. Slow the first time. */
        fun encryptionKey(deviceId: String): ByteArray

        /** The token that identifies this phone to the API, which may have to be registered to get one. */
        fun deviceToken(): String
        fun existingDeviceToken(): String
        fun forgetDeviceToken(token: String)
    }

    interface Logs {
        fun toUpload(limit: Int): Map<String, EventLog>
        fun deletions(limit: Int): List<String>
        fun markSynced(uploadedIds: Collection<String>, deletedIds: Collection<String>)
        fun uploadAgain()
    }

    /** Blocks. Throws like ApiClient. */
    fun run() {
        if (state.deletePending) delete()
        if (!state.on) return
        sync { token, _ -> upload(token) }
    }

    /** Emails the partner the link, even if they've had it before. Blocks. Throws like ApiClient. */
    fun resendLink() = sync { token, justSent -> if (!justSent) api.sendLink(token) }

    /** Runs [action] once the API has the current partner. `justSent` is true if that emailed them the link. */
    private fun sync(action: (token: String, justSent: Boolean) -> Unit) {
        val token = state.deviceToken()
        try {
            val isSaved = state.savedPartner == state.partnerEmail && state.savedToken == token
            if (!isSaved) saveSettings(token)
            action(token, !isSaved)
        } catch (e: ApiClient.UnknownDevice) {
            state.forgetDeviceToken(token)
            throw e // tried again with a new token
        } catch (e: ApiClient.NotFound) {
            state.savedToken = ""
            throw e // tried again, which saves the settings
        }
    }

    private fun delete() {
        val token = state.existingDeviceToken()
        if (token.isNotEmpty()) {
            try {
                api.delete(token)
            } catch (e: ApiClient.UnknownDevice) {
                state.forgetDeviceToken(token) // the API has nothing left to delete
            }
        }
        state.savedToken = ""
        state.deletePending = false
    }

    /** Also emails the partner the link. */
    private fun saveSettings(token: String) {
        val partnerEmail = state.partnerEmail
        if (state.savedToken != token) logs.uploadAgain()
        api.save(token, partnerEmail)
        if (!state.on) return // turned off during the request
        state.savedToken = token
        state.savedPartner = partnerEmail // if the partner has changed since, they're saved next time
    }

    private fun upload(token: String) {
        val deviceId = ActivityEntries.deviceId(token)
        // Sent even if there's nothing new, because the API forgets phones that stop checking in.
        do {
            if (!state.on || state.deletePending) return
            val entries = logs.toUpload(BATCH).mapValues { (id, log) ->
                ActivityCrypto.encryptEntry(state.encryptionKey(deviceId), deviceId, id, ActivityEntries.toJson(log))
            }
            val deletedIds = logs.deletions(BATCH)
            api.sync(token, entries, deletedIds)
            logs.markSynced(entries.keys, deletedIds)
        } while (entries.size == BATCH || deletedIds.size == BATCH)
    }

    companion object {
        /** The most the API accepts at once. */
        const val BATCH = 100
    }
}
