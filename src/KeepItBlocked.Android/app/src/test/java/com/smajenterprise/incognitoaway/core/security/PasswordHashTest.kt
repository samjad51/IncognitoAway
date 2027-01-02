package com.smajenterprise.incognitoaway.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHashTest {
    private val hash = PasswordHash.create("Secret 1", iterations = 10)

    @Test
    fun onlyMatchesTheSamePassword() {
        assertTrue(PasswordHash.matches("Secret 1", hash))
        listOf("secret 1", "Secret 1 ", "", hash).forEach { assertFalse(it, PasswordHash.matches(it, hash)) }
    }

    @Test
    fun accentsMatchHoweverTheyWereTyped() {
        assertTrue(PasswordHash.matches("cafe\u0301", PasswordHash.create("caf\u00e9", iterations = 10)))
    }

    @Test
    fun theSamePasswordIsSavedDifferentlyEachTime() {
        assertNotEquals(hash, PasswordHash.create("Secret 1", iterations = 10))
        assertFalse("Secret" in hash)
    }

    @Test
    fun nothingMatchesAMissingOrBrokenHash() {
        listOf("", "1.2", "0.AAAA.AAAA", "x.AAAA.AAAA", "10.!.!").forEach { assertFalse(it, PasswordHash.matches("", it)) }
    }
}
