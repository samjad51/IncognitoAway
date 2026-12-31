package com.smajenterprise.incognitoaway.core.network

import com.smajenterprise.incognitoaway.core.AppConstants
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** A P-256 public key in JWK form. [x] and [y] are base64url. */
data class UnlockKey(val kid: String, val x: String, val y: String)

/** The public keys that accountability partner codes are checked with. */
object UnlockKeys {
    /** Used when the website can't be reached. The same key is in the website's unlock-keys.ts. */
    val BUILT_IN = listOf(
        UnlockKey(
            kid = "BUxn4YPKD23u5hw_",
            x = "Ff1vQ3JevhLe-uHHm32C2FaXE0AfNKajCnDeuL0s2AY",
            y = "Meir794GGVk17ZX7298pFWp-WC42s8y-tlFag3yd8RI"
        )
    )

    /**
     * The website's keys, or [BUILT_IN] if they can't be fetched. A good answer replaces the built-in key rather than
     * adding to it, so a leaked key can be withdrawn. Blocks: call off the main thread.
     */
    fun current(download: () -> String = ::download): List<UnlockKey> =
        runCatching { parse(download()) }.getOrDefault(BUILT_IN)

    /** Throws if [json] isn't a key set. Keys of other kinds are skipped. */
    private fun parse(json: String): List<UnlockKey> {
        val keys = JSONObject(json).getJSONArray("keys")
        return (0 until keys.length()).map { keys.getJSONObject(it) }
            .filter { it.optString("kty") == "EC" && it.optString("crv") == "P-256" }
            .map { UnlockKey(it.getString("kid"), it.getString("x"), it.getString("y")) }
    }

    private fun download(): String {
        val connection = URL(AppConstants.UNLOCK_KEYS_URL).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/json")
            check(connection.responseCode == HttpURLConnection.HTTP_OK) { "HTTP ${connection.responseCode}" }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private const val TIMEOUT_MS = 4000
}
