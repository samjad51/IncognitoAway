package com.smajenterprise.incognitoaway.feature.changelock.domain

import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.core.network.UnlockKey
import org.json.JSONObject
import java.math.BigInteger
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.RSAPublicKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Locale
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * An unlock code from the API (a JWT signed with ES256 or RS256), sent to the user's accountability partner. Unlike a [DelayToken]
 * it works straight away, because the partner decides whether to share it. The API's UnlockCodesService.cs creates them.
 */
@OptIn(ExperimentalEncodingApi::class)
object PartnerToken {
    sealed interface Result {
        data object Valid : Result
        data object Expired : Result
        /** Not a token, changed, or not signed by the API. */
        data object Invalid : Result
        /** A real code, but for a different accountability partner. */
        data object WrongPartner : Result
        data object NoPartner : Result
        /** The phone's clock is set by hand, so it can't be relied on. */
        data object ClockNotAutomatic : Result
    }

    /** Whether [token] says it's this kind of code. Doesn't check that it's real. */
    fun matches(token: String): Boolean = json(clean(token).substringBefore('.'))?.optString("alg") in ALGORITHMS

    /** [issuer] is the address of the API that the app uses. It must match tokenSigningOptions:issuer in the API's settings. */
    fun check(token: String, partnerEmail: String, now: Long, keys: List<UnlockKey>, issuer: String = BuildConfig.API_BASE_URL): Result {
        val parts = clean(token).split(".")
        if (parts.size != 3) return Result.Invalid
        val header = json(parts[0]) ?: return Result.Invalid
        val key = keys.firstOrNull { it.kid == header.optString("kid") } ?: return Result.Invalid
        // The key decides how the token is checked, never the token.
        if (header.optString("alg") != key.algorithm) return Result.Invalid
        val signature = decode(parts[2]) ?: return Result.Invalid
        if (!verify(key, "${parts[0]}.${parts[1]}".toByteArray(), signature)) return Result.Invalid

        val claims = json(parts[1]) ?: return Result.Invalid
        if (claims.optString("iss") != issuer || claims.optString("aud") != AUDIENCE) return Result.Invalid
        val expiry = claims.optLong("exp")
        if (expiry <= 0) return Result.Invalid
        if (partnerEmail.isEmpty()) return Result.NoPartner
        if (normaliseEmail(claims.optString(PARTNER_CLAIM)) != normaliseEmail(partnerEmail)) return Result.WrongPartner
        return if (now / 1000 >= expiry) Result.Expired else Result.Valid
    }

    /** The address in the form that's compared, or null if it isn't one. Must match NormaliseEmail in the API. */
    fun normaliseEmail(input: String): String? =
        input.trim().lowercase(Locale.ROOT).takeIf { it.length <= 254 && EMAIL.matches(it) }

    private fun verify(key: UnlockKey, data: ByteArray, signature: ByteArray): Boolean = runCatching {
        when (key) {
            is UnlockKey.Ec -> verify("SHA256withECDSA", publicKey(key), data, toDer(signature))
            is UnlockKey.Rsa -> verify("SHA256withRSA", publicKey(key), data, signature)
        }
    }.getOrDefault(false)

    private fun verify(algorithm: String, key: PublicKey, data: ByteArray, signature: ByteArray): Boolean =
        Signature.getInstance(algorithm).run {
            initVerify(key)
            update(data)
            verify(signature)
        }

    private fun publicKey(key: UnlockKey.Rsa): PublicKey {
        val modulus = BigInteger(1, requireNotNull(decode(key.n)))
        require(modulus.bitLength() >= 2048)
        return KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(modulus, BigInteger(1, requireNotNull(decode(key.e)))))
    }

    /** ECPublicKeySpec would need the curve's parameters, which Android can only look up by name from version 8. */
    private fun publicKey(key: UnlockKey.Ec): PublicKey {
        val x = requireNotNull(decode(key.x))
        val y = requireNotNull(decode(key.y))
        require(x.size == 32 && y.size == 32)
        return KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(P256_PREFIX + x + y))
    }

    /** JWTs hold an ES256 signature's two numbers side by side. Java expects them as an ASN.1 sequence. */
    private fun toDer(signature: ByteArray): ByteArray {
        require(signature.size == 64)
        val numbers = listOf(signature.copyOfRange(0, 32), signature.copyOfRange(32, 64)).map { BigInteger(1, it) }
        require(numbers.all { it.signum() > 0 })
        val body = numbers.map { it.toByteArray() }.fold(ByteArray(0)) { out, n -> out + byteArrayOf(0x02, n.size.toByte()) + n }
        return byteArrayOf(0x30, body.size.toByte()) + body
    }

    private fun clean(token: String) = token.filterNot { it.isWhitespace() } // messaging apps can wrap long lines

    private fun json(part: String): JSONObject? = runCatching { JSONObject(decode(part)!!.decodeToString()) }.getOrNull()

    private fun decode(text: String): ByteArray? =
        runCatching { Base64.UrlSafe.decode(text.padEnd((text.length + 3) / 4 * 4, '=')) }.getOrNull()

    private val ALGORITHMS = setOf("ES256", "RS256")
    private const val AUDIENCE = "incognito-away-unlock"
    private const val PARTNER_CLAIM = "accountability-partner"
    private val EMAIL = Regex("""[^\s@"\\<>,;]+@[^\s@"\\<>,;]+\.[^\s@"\\<>,;]+""")

    /** Everything that comes before x and y in an encoded P-256 public key. It's the same for every key. */
    private val P256_PREFIX = "3059301306072a8648ce3d020106082a8648ce3d03010703420004"
        .chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
