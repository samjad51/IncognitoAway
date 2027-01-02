package com.smajenterprise.incognitoaway.feature.activityweb.data

import com.smajenterprise.incognitoaway.core.network.ApiClient.send
import com.smajenterprise.incognitoaway.feature.activityweb.domain.ActivityCrypto
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection

/** The API's endpoints for viewing activity on the web. All of them block, and throw like ApiClient. */
interface ActivityHistoryApi {
    /**
     * Saves the settings, and emails the partner a link to the activity. Changing [partnerEmail] stops links that were sent earlier.
     * If the email can't be sent, nothing is saved.
     *
     * @throws com.smajenterprise.incognitoaway.core.network.ApiClient.TooManyRequests if they've had too many emails today.
     */
    fun save(token: String, partnerEmail: String)

    /** Emails the partner the link again. Throws like [sync] if nothing is saved for this phone. */
    fun sendLink(token: String)

    /** Deletes the uploaded activity too. */
    fun delete(token: String)

    /**
     * Uploads encrypted entries by their ID, and deletes others.
     *
     * @throws com.smajenterprise.incognitoaway.core.network.ApiClient.NotFound if nothing is saved for this phone.
     */
    fun sync(token: String, entries: Map<String, String>, deletedIds: List<String>)

    object Http : ActivityHistoryApi {
        override fun save(token: String, partnerEmail: String) {
            val body = JSONObject()
                .put("iterations", ActivityCrypto.ITERATIONS)
                .put("partnerEmail", partnerEmail)
            send("POST", "/devices/activity-history", token, body, success = HttpURLConnection.HTTP_NO_CONTENT)
        }

        override fun sendLink(token: String) {
            send("POST", "/devices/activity-history/send-link", token, body = null, success = HttpURLConnection.HTTP_NO_CONTENT)
        }

        override fun delete(token: String) {
            send("DELETE", "/devices/activity-history", token, body = null, success = HttpURLConnection.HTTP_NO_CONTENT)
        }

        override fun sync(token: String, entries: Map<String, String>, deletedIds: List<String>) {
            val entriesJson = JSONArray()
            entries.forEach { (id, ciphertext) -> entriesJson.put(JSONObject().put("id", id).put("ciphertext", ciphertext)) }
            val body = JSONObject().put("entries", entriesJson).put("deletedIds", JSONArray(deletedIds))
            send("POST", "/devices/activity-history/sync", token, body, success = HttpURLConnection.HTTP_NO_CONTENT)
        }
    }
}
