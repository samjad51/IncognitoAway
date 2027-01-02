package com.smajenterprise.incognitoaway.feature.webfilter.domain

import java.net.InetAddress
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicDnsTest {
    @Test fun dnsServicesAreMatched() =
        listOf("dns.google", "cloudflare-dns.com", "chrome.cloudflare-dns.com", "abc123.dns.nextdns.io", "DNS.Quad9.net.", "use-application-dns.net")
            .forEach { assertTrue(it, PublicDns.matches(it)) }

    @Test fun ordinarySitesAreNot() =
        listOf("www.google.com", "google", "nextdns.io", "www.cloudflare.com", "controld.com", "mullvad.net", "opendns.com", "quad9.net")
            .forEach { assertFalse(it, PublicDns.matches(it)) }

    /** Android refuses to start a VPN with a route that has bits set after its prefix. */
    @Test fun addressesAreValidRoutes() = PublicDns.ADDRESSES.forEach { (address, prefix) ->
        val bits = ByteBuffer.wrap(InetAddress.getByName(address).address).int
        assertEquals(address, 0, if (prefix == 32) 0 else bits and (-1 ushr prefix))
    }

    @Test fun noAddressIsListedTwice() = assertEquals(PublicDns.ADDRESSES.size, PublicDns.ADDRESSES.toSet().size)
}
