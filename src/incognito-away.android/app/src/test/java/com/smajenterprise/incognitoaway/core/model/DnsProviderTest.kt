package com.smajenterprise.incognitoaway.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsProviderTest {
    private fun ok(input: String) = DnsProvider.parseCustom(input).getOrThrow()
    private fun fails(input: String) = assertTrue(input, DnsProvider.parseCustom(input).isFailure)

    @Test fun bareHostname() = assertEquals("family.cloudflare-dns.com", ok("  Family.Cloudflare-DNS.com "))
    @Test fun tlsScheme() = assertEquals("dns.example.org", ok("tls://dns.example.org:853"))
    @Test fun nextDnsDohUrl() = assertEquals("abc123.dns.nextdns.io", ok("https://dns.nextdns.io/abc123"))
    @Test fun controlDDohUrl() = assertEquals("xyz.dns.controld.com", ok("https://freedns.controld.com/xyz"))
    @Test fun nextDnsDotHost() = assertEquals("abc123.dns.nextdns.io", ok("abc123.dns.nextdns.io"))
    @Test fun rejectsOtherDohUrl() = fails("https://cloudflare-dns.com/dns-query")
    @Test fun rejectsIp() { fails("1.1.1.1"); fails("2606:4700::1111") }
    @Test fun rejectsJunk() { fails(""); fails("localhost"); fails("not a host"); fails("-bad.com") }
    @Test fun presetLookup() {
        assertEquals(DnsProvider.CLEANBROWSING_FAMILY, DnsProvider.forHost("family-filter-dns.cleanbrowsing.org"))
        assertEquals(DnsProvider.CUSTOM, DnsProvider.forHost("abc.dns.nextdns.io"))
    }
    @Test fun flagsUnfiltered() = assertTrue(DnsProvider.isKnownUnfiltered(ok("dns.google")))
    /** People's saved choice is the hostname, so each one must keep matching its tier. */
    @Test fun presetHostsStayTheSame() = assertEquals(
        mapOf(
            "adult-filter-dns.cleanbrowsing.org" to "Adult content only",
            "family.adguard-dns.com" to "Adult + ads",
            "family.freedns.controld.com" to "Adult + ads + drugs",
            "family-filter-dns.cleanbrowsing.org" to "Adult + sites with some adult content",
            "family.cloudflare-dns.com" to "Adult content only (backup)"
        ),
        DnsProvider.entries.filter { it.host != null }.associate { it.host to it.tier }
    )
}
