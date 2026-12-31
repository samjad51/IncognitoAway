package com.smajenterprise.incognitoaway.core.network

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class UnlockKeysTest {
    private val key = """{"kty":"EC","crv":"P-256","x":"xx","y":"yy","kid":"new","alg":"ES256","use":"sig"}"""

    @Test
    fun websiteKeysReplaceTheBuiltInOne() {
        assertEquals(listOf(UnlockKey("new", "xx", "yy")), UnlockKeys.current { """{"keys":[$key,{"kty":"RSA","kid":"r"}]}""" })
        assertEquals(emptyList<UnlockKey>(), UnlockKeys.current { """{"keys":[]}""" })
    }

    @Test
    fun usesTheBuiltInKeyIfTheWebsiteCannotBeReached() {
        assertEquals(UnlockKeys.BUILT_IN, UnlockKeys.current { throw IOException("offline") })
        listOf("", "<html>Sign in to Wi-Fi</html>", "{}", """{"keys":[{"kty":"EC","crv":"P-256"}]}""")
            .forEach { body -> assertEquals(body, UnlockKeys.BUILT_IN, UnlockKeys.current { body }) }
    }
}
