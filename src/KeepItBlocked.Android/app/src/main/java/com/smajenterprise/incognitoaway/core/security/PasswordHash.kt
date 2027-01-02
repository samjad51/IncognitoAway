package com.smajenterprise.incognitoaway.core.security

import com.smajenterprise.incognitoaway.core.util.Base64Url
import java.security.MessageDigest
import java.security.SecureRandom

/** Lets a password be checked without saving it. Slow on purpose, so call it off the main thread. */
object PasswordHash {
    private const val ITERATIONS = 100_000
    private const val SALT_BYTES = 16

    /** The result is "iterations.salt.hash". */
    fun create(password: String, iterations: Int = ITERATIONS): String {
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        return "$iterations.${Base64Url.encode(salt)}.${Base64Url.encode(Pbkdf2.sha256(password, salt, iterations))}"
    }

    /** False if [hash] isn't one made by [create]. */
    fun matches(password: String, hash: String): Boolean {
        val parts = hash.split('.')
        if (password.isEmpty() || parts.size != 3) return false
        val iterations = parts[0].toIntOrNull()?.takeIf { it > 0 } ?: return false
        val salt = Base64Url.decodeOrNull(parts[1]) ?: return false
        val expected = Base64Url.decodeOrNull(parts[2]) ?: return false
        return MessageDigest.isEqual(expected, Pbkdf2.sha256(password, salt, iterations))
    }
}
