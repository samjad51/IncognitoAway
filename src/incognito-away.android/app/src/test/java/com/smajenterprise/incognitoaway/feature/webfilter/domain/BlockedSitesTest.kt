package com.smajenterprise.incognitoaway.feature.webfilter.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockedSitesTest {
    private fun ok(input: String) = BlockedSites.parse(input).getOrThrow()

    @Test fun bareDomain() = assertEquals("reddit.com", ok(" Reddit.com "))
    @Test fun fullUrl() = assertEquals("reddit.com", ok("https://www.reddit.com/r/all?x=1"))
    @Test fun mobileSubdomain() = assertEquals("tiktok.com", ok("m.tiktok.com"))
    @Test fun keepsOtherSubdomains() = assertEquals("old.reddit.com", ok("old.reddit.com"))
    @Test fun bareWordGetsCom() = assertEquals("instagram.com", ok("instagram"))
    @Test fun withPort() = assertEquals("example.org", ok("http://example.org:8080/"))
    @Test fun rejectsJunk() {
        assertTrue(BlockedSites.parse("").isFailure)
        assertTrue(BlockedSites.parse("not a site").isFailure)
        assertTrue(BlockedSites.parse("1.2.3.4").isFailure)
    }
    @Test fun matchesSubdomains() {
        val sites = setOf("reddit.com")
        assertTrue(BlockedSites.matches("reddit.com", sites))
        assertTrue(BlockedSites.matches("www.reddit.com.", sites))
        assertTrue(BlockedSites.matches("i.redd.it.reddit.com", sites))
        assertFalse(BlockedSites.matches("notreddit.com", sites))
        assertFalse(BlockedSites.matches("reddit.com.evil.net", sites))
    }
}
