package com.smajenterprise.incognitoaway.core.network

import com.smajenterprise.incognitoaway.BuildConfig
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Sends requests to the API. They block, so send them off the main thread. */
object ApiClient {
    /** The API doesn't know the token, so this phone has to register again. */
    class UnknownDevice : IOException("HTTP ${HttpURLConnection.HTTP_UNAUTHORIZED}")

    class NotFound : IOException("HTTP ${HttpURLConnection.HTTP_NOT_FOUND}")

    class TooManyRequests : IOException("HTTP $HTTP_TOO_MANY_REQUESTS")

    /** The API refused the request, so sending the same thing again won't help. */
    class Refused(code: Int) : Exception("HTTP $code")

    /**
     * @return the body of the answer.
     * @throws IOException if it's worth trying again.
     */
    fun send(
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
                HttpURLConnection.HTTP_NOT_FOUND -> throw NotFound()
                HTTP_TOO_MANY_REQUESTS -> throw TooManyRequests()
                else -> throw IOException("HTTP $code")
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private const val HTTP_TOO_MANY_REQUESTS = 429
    private const val TIMEOUT_MS = 15_000
}
