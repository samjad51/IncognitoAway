package com.smajenterprise.incognitoaway.feature.activityweb.domain

import com.smajenterprise.incognitoaway.core.security.Pbkdf2
import com.smajenterprise.incognitoaway.core.util.Base64Url
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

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
        Pbkdf2.sha256(password, deviceId.toByteArray(), iterations)

    /** AES-256-GCM. The result starts with the IV and ends with the tag. */
    fun encryptEntry(key: ByteArray, deviceId: String, entryId: String, json: ByteArray): String {
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        return Base64Url.encode(iv + cipher(Cipher.ENCRYPT_MODE, key, iv, deviceId, entryId).doFinal(json))
    }

    /** @throws javax.crypto.AEADBadTagException if the key or an ID is wrong, or [ciphertext] was changed. */
    fun decryptEntry(key: ByteArray, deviceId: String, entryId: String, ciphertext: String): ByteArray {
        val bytes = Base64Url.decode(ciphertext)
        return cipher(Cipher.DECRYPT_MODE, key, bytes.copyOf(IV_BYTES), deviceId, entryId).doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES)
    }

    private fun cipher(mode: Int, key: ByteArray, iv: ByteArray, deviceId: String, entryId: String): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv))
            updateAAD("$deviceId:$entryId".toByteArray())
        }
}
