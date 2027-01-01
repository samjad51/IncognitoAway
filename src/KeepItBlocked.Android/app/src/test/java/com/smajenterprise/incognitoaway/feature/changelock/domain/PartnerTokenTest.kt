package com.smajenterprise.incognitoaway.feature.changelock.domain

import com.smajenterprise.incognitoaway.core.network.UnlockKey
import com.smajenterprise.incognitoaway.feature.changelock.domain.PartnerToken.Result
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.ECGenParameterSpec
import java.util.Base64

class PartnerTokenTest {
    private val now = 1_800_000_000_000
    private val email = "partner@example.com"
    private val pair = keyPair()
    private val keys = listOf(publicKey(pair, "k1"))
    private val claims = claims()
    private val token = sign(claims)

    private fun keyPair(): KeyPair =
        KeyPairGenerator.getInstance("EC").run { initialize(ECGenParameterSpec("secp256r1")); generateKeyPair() }

    private fun encode(bytes: ByteArray) = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    private fun fixed(n: BigInteger) = n.toByteArray().let { b -> ByteArray(32).also { val s = b.takeLast(32); s.toByteArray().copyInto(it, 32 - s.size) } }
    private fun publicKey(pair: KeyPair, kid: String) =
        (pair.public as ECPublicKey).w.let { UnlockKey.Ec(kid, encode(fixed(it.affineX)), encode(fixed(it.affineY))) }

    private fun claims(iss: String = "https://api.prod.keepitblocked.com", aud: String = "incognito-away-unlock", exp: Long = now / 1000 + 86400) =
        """{"accountability-partner":"$email","iss":"$iss","aud":"$aud","iat":${now / 1000},"exp":$exp}"""

    private fun sign(claims: String, alg: String = "ES256", kid: String = "k1", pair: KeyPair = this.pair): String {
        val body = encode("""{"alg":"$alg","typ":"JWT","kid":"$kid"}""".toByteArray()) + "." + encode(claims.toByteArray())
        val der = Signature.getInstance("SHA256withECDSA").run { initSign(pair.private); update(body.toByteArray()); sign() }
        val rSize = der[3].toInt()
        val r = BigInteger(1, der.copyOfRange(4, 4 + rSize))
        val s = BigInteger(1, der.copyOfRange(6 + rSize, der.size))
        return body + "." + encode(fixed(r) + fixed(s))
    }

    private fun check(token: String = this.token, partner: String = email, at: Long = now, keys: List<UnlockKey> = this.keys) =
        PartnerToken.check(token, partner, at, keys, issuer = "https://api.prod.keepitblocked.com")

    /** Made by the API's UnlockCodesService.cs with a throwaway key. Fails if the two stop agreeing. */
    @Test
    fun acceptsACodeFromTheApi() {
        val code = "eyJhbGciOiJFUzI1NiIsImtpZCI6InRlc3QiLCJ0eXAiOiJKV1QifQ.eyJhdWQiOiJpbmNvZ25pdG8tYXdheS11bmxvY2siLCJpc3MiOiJodHRwczovL2FwaS5wcm9kLmtlZXBpdGJsb2NrZWQuY29tIiwiZXhwIjoxNzk4ODgyMjAwLCJpYXQiOjE3OTg3OTU4MDAsImFjY291bnRhYmlsaXR5LXBhcnRuZXIiOiJhQGV4YW1wbGUuY29tIn0.c50JbB9y-jJXB-gbrMcqlSa6CATPbItG0nB_5h4u6ThmXxkPH-4xlLyFmBr4Mrkwk2qk70zALsRBy3S1_PiC5g"
        val keys = listOf(UnlockKey.Ec(
            kid = "test",
            x = "DuZlsWZKQgGaU_-6eb3YSgZuOTEJYCc47EpCVvb4Ico",
            y = "nL89uIcskNFol3xqWWLUOS_wwiZDlB25S8yFpy67a1E"
        ))
        val requested = 1_798_795_800_000
        assertTrue(PartnerToken.matches(code))
        assertEquals(Result.Valid, check(code, partner = "a@example.com", at = requested, keys = keys))
        assertEquals(Result.Expired, check(code, partner = "a@example.com", at = requested + 24 * 60 * 60 * 1000, keys = keys))
    }

    private fun rsaKeyPair(bits: Int = 2048): KeyPair = KeyPairGenerator.getInstance("RSA").run { initialize(bits); generateKeyPair() }

    private fun rsaPublicKey(pair: KeyPair, kid: String) =
        (pair.public as RSAPublicKey).let { UnlockKey.Rsa(kid, encode(it.modulus.toByteArray()), encode(it.publicExponent.toByteArray())) }

    private fun signRsa(pair: KeyPair, alg: String = "RS256", kid: String = "r1"): String {
        val body = encode("""{"alg":"$alg","typ":"JWT","kid":"$kid"}""".toByteArray()) + "." + encode(claims.toByteArray())
        return body + "." + encode(Signature.getInstance("SHA256withRSA").run { initSign(pair.private); update(body.toByteArray()); sign() })
    }

    @Test
    fun acceptsRsaKeys() {
        val rsa = rsaKeyPair()
        val both = keys + rsaPublicKey(rsa, "r1")
        assertTrue(PartnerToken.matches(signRsa(rsa)))
        assertEquals(Result.Valid, check(signRsa(rsa), keys = both))
        assertEquals(Result.Valid, check(keys = both))
        assertEquals(Result.Invalid, check(signRsa(rsaKeyPair()), keys = both))
    }

    @Test
    fun theKeyDecidesTheAlgorithm() {
        val rsa = rsaKeyPair()
        val both = keys + rsaPublicKey(rsa, "r1")
        listOf("ES256", "HS256", "none").forEach { assertEquals(it, Result.Invalid, check(signRsa(rsa, alg = it), keys = both)) }
        assertEquals(Result.Invalid, check(signRsa(rsa, kid = "k1"), keys = both))
        assertEquals(Result.Invalid, check(sign(claims, alg = "RS256"), keys = both))
        assertEquals(Result.Invalid, check(sign(claims, kid = "r1"), keys = both))
    }

    @Test
    fun rejectsShortRsaKeys() {
        val short = rsaKeyPair(bits = 1024)
        assertEquals(Result.Invalid, check(signRsa(short), keys = listOf(rsaPublicKey(short, "r1"))))
    }

    @Test
    fun worksStraightAwayUntilItExpires() {
        // Signatures vary in length once encoded for Java, so try plenty.
        repeat(300) { assertEquals(Result.Valid, check(sign(claims))) }
        assertEquals(Result.Valid, check(at = now + 86_399_000))
        assertEquals(Result.Expired, check(at = now + 86_400_000))
    }

    @Test
    fun partnerMustMatch() {
        assertEquals(Result.Valid, check(partner = " Partner@Example.COM "))
        assertEquals(Result.WrongPartner, check(partner = "me@example.com"))
        assertEquals(Result.NoPartner, check(partner = ""))
    }

    @Test
    fun rejectsForgedAndEditedCodes() {
        val (header, _, signature) = token.split(".")
        val forged = encode(claims.replace(email, "me@example.com").toByteArray())
        assertEquals(Result.Invalid, check("$header.$forged.$signature", partner = "me@example.com"))
        assertEquals(Result.Invalid, check(sign(claims, pair = keyPair())))
        assertEquals(Result.Invalid, check(sign(claims, kid = "other")))
        assertEquals(Result.Invalid, check(keys = emptyList()))
        assertEquals(Result.Invalid, check(sign(claims, alg = "HS256")))
        assertEquals(Result.Invalid, check(sign(claims, alg = "none")))
        assertEquals(Result.Invalid, check(sign(claims(iss = "https://example.com"))))
        assertEquals(Result.Invalid, check(sign(claims(aud = "other"))))
        val body = token.substringBeforeLast('.')
        listOf("", "abc", "a.b.c", "..", "$body.", "$body.${encode(ByteArray(64))}").forEach { assertEquals(it, Result.Invalid, check(it)) }
    }

    @Test
    fun acceptsLineBreaksAddedByCopying() {
        val wrapped = " " + token.chunked(40).joinToString("\n") + "\n"
        assertTrue(PartnerToken.matches(wrapped))
        assertEquals(Result.Valid, check(wrapped))
    }

    @Test
    fun codesMadeInTheAppAreNotPartnerCodes() {
        val delay = DelayToken.create("abc", DelayToken.Clock(now, 0, 1)) { ByteArray(32) }
        assertFalse(PartnerToken.matches(delay))
        assertFalse(PartnerToken.matches("nonsense"))
    }

    @Test
    fun checksEmails() {
        assertEquals(email, PartnerToken.normaliseEmail(" Partner@Example.com\n"))
        listOf("", "partner", "partner@example", "a b@example.com", "a@b@example.com").forEach { assertNull(it, PartnerToken.normaliseEmail(it)) }
    }
}
