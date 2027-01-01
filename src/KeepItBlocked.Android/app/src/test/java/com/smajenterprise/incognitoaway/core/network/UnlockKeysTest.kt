package com.smajenterprise.incognitoaway.core.network

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class UnlockKeysTest {
    private val key = """{"kty":"EC","crv":"P-256","x":"xx","y":"yy","kid":"new","alg":"ES256","use":"sig"}"""

    @Test
    fun websiteKeysReplaceTheBuiltInOne() {
        val rsa = """{"kty":"RSA","n":"nn","e":"AQAB","kid":"r","alg":"RS256","use":"sig"}"""
        assertEquals(
            listOf(UnlockKey.Ec("new", "xx", "yy"), UnlockKey.Rsa("r", "nn", "AQAB")),
            UnlockKeys.current { """{"keys":[$key,{"kty":"OKP","kid":"o"},$rsa]}""" }
        )
        assertEquals(emptyList<UnlockKey>(), UnlockKeys.current { """{"keys":[]}""" })
    }

    @Test
    fun usesTheBuiltInKeyIfTheWebsiteCannotBeReached() {
        assertEquals(UnlockKeys.BUILT_IN, UnlockKeys.current { throw IOException("offline") })
        listOf("", "<html>Sign in to Wi-Fi</html>", "{}", """{"keys":[{"kty":"EC","crv":"P-256"}]}""")
            .forEach { body -> assertEquals(body, UnlockKeys.BUILT_IN, UnlockKeys.current { body }) }
    }
}
