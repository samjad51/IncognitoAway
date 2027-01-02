package com.smajenterprise.incognitoaway.core.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HostnameTest {
    @Test
    fun acceptsFullNames() =
        listOf("reddit.com", "abc123.dns.nextdns.io", "xn--bcher-kva.example").forEach { assertTrue(it, Hostname.isValid(it)) }

    @Test
    fun rejectsEverythingElse() =
        listOf("", "reddit", "Reddit.com", "a b.com", "-a.com", "1.1.1.1", "https://reddit.com", "a..com").forEach { assertFalse(it, Hostname.isValid(it)) }
}
