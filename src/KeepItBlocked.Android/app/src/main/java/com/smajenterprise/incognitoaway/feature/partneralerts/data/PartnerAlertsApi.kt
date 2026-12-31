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

/** The API's endpoints for this phone and its partner. All of them block, so call them off the main thread. */
object PartnerAlertsApi {
    /** The API doesn't know the token, so this phone has to register again. */
    class UnknownDevice : IOException("HTTP ${HttpURLConnection.HTTP_UNAUTHORIZED}")

    class TooManyRequests : IOException("HTTP $HTTP_TOO_MANY_REQUESTS")

    /** The API refused the request, so sending the same thing again won't help. */
    class Refused(code: Int) : Exception("HTTP $code")

    /** Registers this phone and returns its token. */
    fun register(): String = parseToken(post("/devices"))

    /**
     * Checks in.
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
        return parseStatus(post("/partner-alerts", token, body))
    }

    /**
     * Emails the invitation again, unless the partner has answered.
     *
     * @return the partner's answer so far, or null if the API has no partner for this phone.
     */
    fun resendInvitation(token: String): PartnerStatus? = parseStatus(post("/partner-alerts/invitation", token))

    private fun post(path: String, token: String? = null, body: JSONObject = JSONObject()): String {
        val connection = URL("${BuildConfig.API_BASE_URL}$path").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = connection.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> Unit
                HttpURLConnection.HTTP_BAD_REQUEST -> throw Refused(code)
                HttpURLConnection.HTTP_UNAUTHORIZED -> throw UnknownDevice()
                HTTP_TOO_MANY_REQUESTS -> throw TooManyRequests()
                else -> throw IOException("HTTP $code")
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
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

    /** Throws an [IOException] if [json] has no JWT, for the same reason as [parseStatus]. */
    fun parseToken(json: String): String {
        val token = runCatching { JSONObject(json).getString("token") }.getOrElse { throw IOException("Unexpected answer", it) }
        return token.takeIf(JWT::matches) ?: throw IOException("Unexpected token")
    }

    private val JWT = Regex("""[\w-]+\.[\w-]+\.[\w-]+""")
    private const val HTTP_TOO_MANY_REQUESTS = 429
    private const val TIMEOUT_MS = 15_000
}
