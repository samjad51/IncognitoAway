package com.smajenterprise.incognitoaway.feature.changelock.domain

import com.smajenterprise.incognitoaway.feature.changelock.domain.DelayToken.Clock
import com.smajenterprise.incognitoaway.feature.changelock.domain.DelayToken.Result
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class DelayTokenTest {
    private val hour = 60 * 60 * 1000L
    private val start = Clock(wall = 1_800_000_000_000, elapsed = 5 * hour, bootCount = 7)
    private val token = DelayToken.create("abc123", start, signer("key"))

    private fun signer(key: String): (ByteArray) -> ByteArray =
        { Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(key.toByteArray(), "HmacSHA256")); doFinal(it) } }

    private fun after(ms: Long) = start.copy(wall = start.wall + ms, elapsed = start.elapsed + ms)
    private fun check(clock: Clock, token: String = this.token, device: String = "abc123", key: String = "key") =
        DelayToken.check(token, device, clock, signer(key))

    @Test
    fun worksOnlyBetweenThreeAndFourDays() {
        val readyAt = start.wall + 72 * hour
        assertEquals(Result.NotYet(readyAt), check(start))
        assertEquals(Result.NotYet(readyAt), check(after(72 * hour - 1000)))
        assertEquals(Result.Valid, check(after(72 * hour)))
        assertEquals(Result.Valid, check(after(96 * hour - 1000)))
        assertEquals(Result.Expired, check(after(96 * hour)))
    }

    @Test
    fun movingTheDateForwardDoesNotHelp() {
        val moved = start.copy(wall = start.wall + 73 * hour, elapsed = start.elapsed + hour)
        assertTrue(check(moved) is Result.NotYet)
    }

    @Test
    fun worksAfterARestart() {
        assertEquals(Result.Valid, check(Clock(start.wall + 73 * hour, elapsed = hour, bootCount = 8)))
    }

    @Test
    fun rejectsOtherPhonesKeysAndEditedTokens() {
        val ready = after(73 * hour)
        assertEquals(Result.Invalid, check(ready, device = "other"))
        assertEquals(Result.Invalid, check(ready, key = "other"))
        val (header, claims, signature) = token.split(".")
        val edited = String(Base64.getUrlDecoder().decode(claims)).replace(Regex("\"nbf\":\\d+"), "\"nbf\":1")
        val forged = Base64.getUrlEncoder().withoutPadding().encodeToString(edited.toByteArray())
        assertEquals(Result.Invalid, check(ready, token = "$header.$forged.$signature"))
        listOf("", "abc", "a.b.c", "..", "$header.$claims.").forEach { assertEquals(it, Result.Invalid, check(ready, token = it)) }
    }

    @Test
    fun acceptsLineBreaksAddedByCopying() {
        assertEquals(Result.Valid, check(after(73 * hour), token = " " + token.chunked(40).joinToString("\n") + "\n"))
    }

    @Test
    fun usesStandardClaims() {
        val claims = String(Base64.getUrlDecoder().decode(token.split(".")[1]))
        assertTrue(claims, claims.contains("\"sub\":\"abc123\""))
        assertTrue(claims, claims.contains("\"nbf\":${start.wall / 1000 + 3 * 24 * 3600}"))
    }
}
