package com.smajenterprise.incognitoaway.core.util

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Unpadded base64url, as used in JWTs. */
@OptIn(ExperimentalEncodingApi::class)
object Base64Url {
    fun encode(bytes: ByteArray): String = Base64.UrlSafe.encode(bytes).trimEnd('=')

    /** @throws IllegalArgumentException if [text] isn't base64url. */
    fun decode(text: String): ByteArray = Base64.UrlSafe.decode(text.padEnd((text.length + 3) / 4 * 4, '='))

    fun decodeOrNull(text: String): ByteArray? = runCatching { decode(text) }.getOrNull()
}
