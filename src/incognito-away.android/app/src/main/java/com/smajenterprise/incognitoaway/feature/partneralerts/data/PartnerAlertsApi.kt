package com.smajenterprise.incognitoaway.feature.partneralerts.data

import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.EventQueue
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerStatus
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.QueuedEvent
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.TimeZone

/** The website's partner alerts endpoint. Each call also counts as this phone checking in. */
object PartnerAlertsApi {
    /** The website refused the request, so sending the same thing again won't help. */
    class Refused(code: Int) : Exception("HTTP $code")

    /**
     * Blocks: call off the main thread.
     *
     * @param partnerEmail empty if the partner was removed.
     * @return the partner's answer so far, or null if there's no partner.
     * @throws IOException if it's worth trying again.
     */
    fun sync(token: String, partnerEmail: String, name: String, events: List<QueuedEvent>): PartnerStatus? {
        val body = JSONObject()
            .put("partnerEmail", partnerEmail)
            .put("name", name)
            .put("events", EventQueue.toJson(events))
            .put("utcOffsetMinutes", TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60_000)
        val connection = URL("${BuildConfig.API_BASE_URL}/api/partner-alerts").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_BAD_REQUEST || code == HttpURLConnection.HTTP_UNAUTHORIZED) throw Refused(code)
            if (code != HttpURLConnection.HTTP_OK) throw IOException("HTTP $code")
            return parseStatus(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    /** A Wi-Fi sign-in page can also answer with 200, so anything unexpected counts as not sent. */
    fun parseStatus(json: String): PartnerStatus? {
        val status = runCatching { JSONObject(json).getString("status") }.getOrElse { throw IOException("Unexpected answer", it) }
        if (status == "none") return null
        return PartnerStatus.entries.firstOrNull { it.name.equals(status, ignoreCase = true) } ?: throw IOException("Unknown status")
    }

    private const val TIMEOUT_MS = 15_000
}
