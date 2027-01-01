package com.smajenterprise.incognitoaway.core.network

import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.core.AppConstants
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** A public key in JWK form. The numbers are base64url. */
sealed interface UnlockKey {
    val kid: String

    /** The only JWT algorithm the key is used with. */
    val algorithm: String

    /** On the P-256 curve. */
    data class Ec(override val kid: String, val x: String, val y: String) : UnlockKey {
        override val algorithm get() = "ES256"
    }

    data class Rsa(override val kid: String, val n: String, val e: String) : UnlockKey {
        override val algorithm get() = "RS256"
    }
}

/** The public keys that accountability partner codes are checked with. */
object UnlockKeys {
    /** Used when the API can't be reached. The production API's signing keys must include it. */
    val BUILT_IN = listOf(
        UnlockKey.Ec(
            kid = "BUxn4YPKD23u5hw_",
            x = "Ff1vQ3JevhLe-uHHm32C2FaXE0AfNKajCnDeuL0s2AY",
            y = "Meir794GGVk17ZX7298pFWp-WC42s8y-tlFag3yd8RI"
        )
    )

    /**
     * The API's keys, or [BUILT_IN] if they can't be fetched. A good answer replaces the built-in key rather than
     * adding to it, so a leaked key can be withdrawn. Blocks: call off the main thread.
     */
    fun current(download: () -> String = ::download): List<UnlockKey> =
        runCatching { parse(download()) }.getOrDefault(BUILT_IN)

    /** Throws if [json] isn't a key set. Keys of other kinds are skipped. */
    private fun parse(json: String): List<UnlockKey> {
        val keys = JSONObject(json).getJSONArray("keys")
        return (0 until keys.length()).map { keys.getJSONObject(it) }.mapNotNull {
            when {
                it.optString("kty") == "EC" && it.optString("crv") == "P-256" ->
                    UnlockKey.Ec(it.getString("kid"), it.getString("x"), it.getString("y"))
                it.optString("kty") == "RSA" -> UnlockKey.Rsa(it.getString("kid"), it.getString("n"), it.getString("e"))
                else -> null
            }
        }
    }

    private fun download(): String {
        val connection = URL(AppConstants.UNLOCK_KEYS_URL).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("X-API-Key", BuildConfig.API_KEY)
            connection.setRequestProperty("Accept", "application/json")
            check(connection.responseCode == HttpURLConnection.HTTP_OK) { "HTTP ${connection.responseCode}" }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private const val TIMEOUT_MS = 15_000
}
