package com.smajenterprise.incognitoaway.feature.partneralerts.data

import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerStatus
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.QueuedEvent
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/** The API's endpoints for this phone and its partner. All of them block, so call them off the main thread. */
object PartnerAlertsApi {
    /** The API doesn't know the token, so this phone has to register again. */
    class UnknownDevice : IOException("HTTP ${HttpURLConnection.HTTP_UNAUTHORIZED}")

    class TooManyRequests : IOException("HTTP $HTTP_TOO_MANY_REQUESTS")

    /** The API refused the request, so sending the same thing again won't help. */
    class Refused(code: Int) : Exception("HTTP $code")

    /** Registers this phone and returns its token. */
    fun register(): String = parseToken(send("POST", "/devices"))

    /**
     * Checks in and hands over [events], which the API emails to the partner if they've accepted.
     *
     * @throws IOException if it's worth trying again.
     */
    fun sync(token: String, events: List<QueuedEvent>) {
        val body = JSONObject().put("events", eventsJson(events, TimeZone.getDefault()))
        send("POST", "/devices/sync", token, body, success = HttpURLConnection.HTTP_ACCEPTED)
    }

    /** The partner's answer so far, or null if the API has no partner for this phone. */
    fun getPartner(token: String): PartnerStatus? = parseStatus(send("GET", "/devices/partner", token, body = null))

    /**
     * Sets or changes the partner or the user's name. A new partner is sent an invitation, and the old one is told if
     * they had accepted.
     *
     * @return the partner's answer so far.
     */
    fun setPartner(token: String, partnerEmail: String, name: String): PartnerStatus? {
        val body = JSONObject().put("partnerEmail", partnerEmail).put("name", name)
        return parseStatus(send("PUT", "/devices/partner", token, body))
    }

    /** Removes the partner, and tells them if they had accepted. */
    fun removePartner(token: String) {
        send("DELETE", "/devices/partner", token, body = null, success = HttpURLConnection.HTTP_NO_CONTENT)
    }

    /**
     * Emails the invitation again, unless the partner has answered.
     *
     * @return the partner's answer so far, or null if the API has no partner for this phone.
     */
    fun resendInvitation(token: String): PartnerStatus? = parseStatus(send("POST", "/partner-alerts/resend-partner-invitation", token))

    private fun send(
        method: String,
        path: String,
        token: String? = null,
        body: JSONObject? = JSONObject(),
        success: Int = HttpURLConnection.HTTP_OK
    ): String {
        val connection = URL("${BuildConfig.API_BASE_URL}$path").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("X-API-Key", BuildConfig.API_KEY)
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = connection.responseCode
            when (code) {
                success -> Unit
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

    fun eventsJson(events: List<QueuedEvent>, timeZone: TimeZone): JSONArray = JSONArray().apply {
        events.forEach {
            put(JSONObject().put("id", it.id).put("category", it.category).put("detail", it.detail).put("at", isoTime(it.at, timeZone)))
        }
    }

    /** [at] in [timeZone], such as 2027-01-01T20:30:00+11:00. java.time needs Android 8. */
    private fun isoTime(at: Long, timeZone: TimeZone): String {
        val time = at.coerceIn(0, LATEST_TIME) // a phone's clock can be far enough out for the API to refuse the date
        val offset = timeZone.getOffset(time) / 60_000
        val local = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            .apply { this.timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date(time + offset * 60_000L))
        return local + String.format(Locale.US, "%s%02d:%02d", if (offset < 0) "-" else "+", abs(offset) / 60, abs(offset) % 60)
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
    /** The start of 2100. */
    private const val LATEST_TIME = 4_102_444_800_000L
    private const val HTTP_TOO_MANY_REQUESTS = 429
    private const val TIMEOUT_MS = 15_000
}
