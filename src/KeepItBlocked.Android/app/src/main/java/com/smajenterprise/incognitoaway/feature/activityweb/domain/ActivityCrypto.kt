package com.smajenterprise.incognitoaway.feature.activityweb.domain

import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.experimental.xor
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Encrypts activity for the website. Must match activity-crypto.ts there. Binary values are unpadded base64url. */
object ActivityCrypto {
    const val ITERATIONS = 600_000
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private val random = SecureRandom()

    /**
     * Makes the key that encrypts entries. Slow on purpose, to make passwords hard to guess. [deviceId] is the salt, so phones
     * with the same password have different keys.
     */
    fun deriveKey(password: String, deviceId: String, iterations: Int = ITERATIONS): ByteArray =
        pbkdf2(Normalizer.normalize(password, Normalizer.Form.NFC).toByteArray(), deviceId.toByteArray(), iterations)

    /** AES-256-GCM. The result starts with the IV and ends with the tag. */
    fun encryptEntry(key: ByteArray, deviceId: String, entryId: String, json: ByteArray): String {
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        return encode(iv + cipher(Cipher.ENCRYPT_MODE, key, iv, deviceId, entryId).doFinal(json))
    }

    /** @throws javax.crypto.AEADBadTagException if the key or an ID is wrong, or [ciphertext] was changed. */
    fun decryptEntry(key: ByteArray, deviceId: String, entryId: String, ciphertext: String): ByteArray {
        val bytes = decode(ciphertext)
        return cipher(Cipher.DECRYPT_MODE, key, bytes.copyOf(IV_BYTES), deviceId, entryId).doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES)
    }

    private fun cipher(mode: Int, key: ByteArray, iv: ByteArray, deviceId: String, entryId: String): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv))
            updateAAD("$deviceId:$entryId".toByteArray())
        }

    /** PBKDF2-HMAC-SHA256 with a 32-byte result, which is one block. Android's own needs Android 8. */
    private fun pbkdf2(password: ByteArray, salt: ByteArray, iterations: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(password, "HmacSHA256")) }
        var block = mac.doFinal(salt + byteArrayOf(0, 0, 0, 1))
        val result = block.copyOf()
        repeat(iterations - 1) {
            block = mac.doFinal(block)
            for (i in result.indices) result[i] = result[i] xor block[i]
        }
        return result
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun encode(bytes: ByteArray): String = Base64.UrlSafe.encode(bytes).trimEnd('=')

    @OptIn(ExperimentalEncodingApi::class)
    fun decode(text: String): ByteArray = Base64.UrlSafe.decode(text.padEnd((text.length + 3) / 4 * 4, '='))
}
