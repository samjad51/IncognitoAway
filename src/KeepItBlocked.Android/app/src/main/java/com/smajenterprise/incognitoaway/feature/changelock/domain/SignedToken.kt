package com.smajenterprise.incognitoaway.feature.changelock.domain

import com.smajenterprise.incognitoaway.core.network.UnlockKey
import com.smajenterprise.incognitoaway.core.util.Base64Url
import java.math.BigInteger
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.RSAPublicKeySpec
import java.security.spec.X509EncodedKeySpec
import org.json.JSONObject

/** Reads codes made by the API, which are JWTs signed with ES256 or RS256. */
internal object SignedToken {
    /** Whether [token] says it's signed by the API. Doesn't check that it is. */
    fun matches(token: String): Boolean = json(clean(token).substringBefore('.'))?.optString("alg") in ALGORITHMS

    /**
     * What [token] says, or null if it isn't a real code for [audience]. It may have expired: see [isExpired].
     *
     * @param issuer the address of the API that the app uses. It must match tokenSigningOptions:issuer in the API's settings.
     */
    fun claims(token: String, audience: String, keys: List<UnlockKey>, issuer: String): JSONObject? {
        val parts = clean(token).split(".")
        if (parts.size != 3) return null
        val header = json(parts[0]) ?: return null
        val key = keys.firstOrNull { it.kid == header.optString("kid") } ?: return null
        // The key decides how the token is checked, never the token.
        if (header.optString("alg") != key.algorithm) return null
        val signature = Base64Url.decodeOrNull(parts[2]) ?: return null
        if (!verify(key, "${parts[0]}.${parts[1]}".toByteArray(), signature)) return null
        return json(parts[1])?.takeIf { it.optString("iss") == issuer && it.optString("aud") == audience && it.optLong("exp") > 0 }
    }

    fun isExpired(claims: JSONObject, now: Long): Boolean = now / 1000 >= claims.optLong("exp")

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
        val modulus = BigInteger(1, requireNotNull(Base64Url.decodeOrNull(key.n)))
        require(modulus.bitLength() >= 2048)
        return KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(modulus, BigInteger(1, requireNotNull(Base64Url.decodeOrNull(key.e)))))
    }

    /** ECPublicKeySpec would need the curve's parameters, which Android can only look up by name from version 8. */
    private fun publicKey(key: UnlockKey.Ec): PublicKey {
        val x = requireNotNull(Base64Url.decodeOrNull(key.x))
        val y = requireNotNull(Base64Url.decodeOrNull(key.y))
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

    private fun json(part: String): JSONObject? = runCatching { JSONObject(Base64Url.decodeOrNull(part)!!.decodeToString()) }.getOrNull()

    private val ALGORITHMS = setOf("ES256", "RS256")

    /** Everything that comes before x and y in an encoded P-256 public key. It's the same for every key. */
    private val P256_PREFIX = "3059301306072a8648ce3d020106082a8648ce3d03010703420004"
        .chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
