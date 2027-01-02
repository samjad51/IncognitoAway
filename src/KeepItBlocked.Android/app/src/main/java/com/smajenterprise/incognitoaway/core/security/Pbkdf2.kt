package com.smajenterprise.incognitoaway.core.security

import java.text.Normalizer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.experimental.xor

object Pbkdf2 {
    /** PBKDF2-HMAC-SHA256 with a 32-byte result, which is one block. Android's own needs Android 8. */
    fun sha256(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val secret = Normalizer.normalize(password, Normalizer.Form.NFC).toByteArray()
        val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(secret, "HmacSHA256")) }
        var block = mac.doFinal(salt + byteArrayOf(0, 0, 0, 1))
        val result = block.copyOf()
        repeat(iterations - 1) {
            block = mac.doFinal(block)
            for (i in result.indices) result[i] = result[i] xor block[i]
        }
        return result
    }
}
