package com.smajenterprise.incognitoaway.feature.activityweb.domain

import com.smajenterprise.incognitoaway.core.util.Base64Url
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import javax.crypto.AEADBadTagException

/** The expected values were made with WebCrypto, in the same way as the website's activity-crypto.ts. */
class ActivityCryptoTest {
    private val deviceId = "7c9e6679-7425-40de-944b-e07fc1f90ae7"

    @Test
    fun matchesTheWebsite() {
        assertMatches(
            "correct horse battery", 1000,
            "DHAPZ7Z_ho7RDHGWd-yHwQ4OnfVOQYvs8D9eykCTPRg", "BwcHBwcHBwcHBwcHe3Ga-QOFh5O7KUjUbDnp5tk0WwrzSJg"
        )
        assertMatches(
            "correct horse battery", 600_000,
            "mLrG0omOSkldn_aahfeYXPQaIEI1lDBNhldzJbv6Zrk", "BwcHBwcHBwcHBwcHB2Yisy_afUj2136q_L-y-rxlX9aP65s"
        )
    }

    @Test
    fun matchesTheWebsiteHoweverAccentsAreTyped() {
        listOf("Pas\u0301sword pässwörd 密码", "Pa\u015Bsword pa\u0308sswo\u0308rd 密码").forEach {
            assertMatches(it, 1000, "utUJ2NsUIjOXEjPCUrc4xab0ab6NezF_yBgCHhNImLo", "BwcHBwcHBwcHBwcHhtt5P8hrb4FidNzH-0DX5K4GZDGv-hY")
        }
    }

    private fun assertMatches(password: String, iterations: Int, expectedKey: String, ciphertext: String) {
        val key = ActivityCrypto.deriveKey(password, deviceId, iterations)
        assertEquals(expectedKey, Base64Url.encode(key))
        assertEquals("""{"v":1}""", String(ActivityCrypto.decryptEntry(key, deviceId, "entry-1", ciphertext)))
    }

    @Test
    fun refusesTheWrongPasswordAndEntriesThatWereChangedOrSwapped() {
        val key = ActivityCrypto.deriveKey("correct horse battery", deviceId, 1)
        val wrongKey = ActivityCrypto.deriveKey("correct horse batter", deviceId, 1)
        val text = "{}".toByteArray()
        val ciphertext = ActivityCrypto.encryptEntry(key, deviceId, "entry-1", text)
        val changed = Base64Url.encode(Base64Url.decode(ciphertext).also { it[12] = (it[12] + 1).toByte() })

        assertArrayEquals(text, ActivityCrypto.decryptEntry(key, deviceId, "entry-1", ciphertext))
        assertNotEquals(ciphertext, ActivityCrypto.encryptEntry(key, deviceId, "entry-1", text))
        assertThrows(AEADBadTagException::class.java) { ActivityCrypto.decryptEntry(wrongKey, deviceId, "entry-1", ciphertext) }
        assertThrows(AEADBadTagException::class.java) { ActivityCrypto.decryptEntry(key, deviceId, "entry-2", ciphertext) }
        assertThrows(AEADBadTagException::class.java) { ActivityCrypto.decryptEntry(key, deviceId, "entry-1", changed) }
    }
}
