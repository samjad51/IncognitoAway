package com.smajenterprise.incognitoaway.feature.webfilter.domain

/**
 * Well-known DNS services that a browser or app could use instead of the web filter. This app's own traffic doesn't go
 * through the VPN, so it can still reach the filter the user chose, even if it's listed here.
 */
object PublicDns {
    /** Subdomains are included. Only names used for lookups, so the services' own websites still open where they're separate. */
    private val HOSTS = setOf(
        // Google and Cloudflare
        "dns.google", "dns64.dns.google", "cloudflare-dns.com", "one.one.one.one", "cloudflare-gateway.com",
        // Others offered by browsers
        "dns.nextdns.io", "doh.opendns.com", "doh.familyshield.opendns.com", "doh.sandbox.opendns.com", "dns.umbrella.com",
        "doh.cleanbrowsing.org", "dns.quad9.net", "dns9.quad9.net", "dns10.quad9.net", "dns11.quad9.net", "dns12.quad9.net",
        "doh.xfinity.com", "doh.cox.net", "dot.cox.net", "odvr.nic.cz", "public.dns.iij.jp", "dns.switch.ch",
        "canadianshield.cira.ca",
        // Popular alternatives
        "adguard-dns.com", "dns.adguard.com", "dns-family.adguard.com", "dns-unfiltered.adguard.com",
        "dns.controld.com", "freedns.controld.com", "dns.mullvad.net", "doh.mullvad.net", "dns0.eu", "dns4all.eu", "joindns4.eu",
        "doh.dns.sb", "dot.sb", "doh.sb", "rethinkdns.com", "blahdns.com", "doh.libredns.gr", "dns.njal.la", "ordns.he.net",
        "wikimedia-dns.org", "doh.applied-privacy.net", "dns.digitale-gesellschaft.ch", "doh.ffmuc.net", "doh.tiar.app",
        "jp.tiar.app", "dnsforge.de", "dns.alidns.com", "doh.pub", "dot.pub", "dns.pub", "doh.360.cn", "dns.twnic.tw",
        // Firefox looks this up, and doesn't use its own DNS by default if it's missing
        "use-application-dns.net"
    )

    /** IPv4 addresses, as the network address and prefix length. IPv6 is already unreachable while the VPN is on. */
    val ADDRESSES: List<Pair<String, Int>> = listOf(
        // Cloudflare, then the servers behind its DNS host names
        "1.1.1.1", "1.0.0.1", "1.1.1.2", "1.0.0.2", "1.1.1.3", "1.0.0.3",
        "104.16.248.249", "104.16.249.249", "162.159.61.3", "172.64.41.3",
        // Google
        "8.8.8.8", "8.8.4.4",
        // Quad9
        "9.9.9.9", "149.112.112.112", "9.9.9.10", "149.112.112.10", "9.9.9.11", "149.112.112.11", "9.9.9.12", "149.112.112.12",
        // OpenDNS
        "208.67.222.222", "208.67.220.220", "208.67.222.123", "208.67.220.123", "208.67.222.2", "208.67.220.2",
        // AdGuard
        "94.140.14.14", "94.140.15.15", "94.140.14.15", "94.140.15.16", "94.140.14.140", "94.140.14.141",
        // CleanBrowsing
        "185.228.168.9", "185.228.169.9", "185.228.168.10", "185.228.169.11", "185.228.168.168", "185.228.169.168",
        // DNS.SB, AliDNS and DNSPod
        "185.222.222.222", "45.11.45.11", "223.5.5.5", "223.6.6.6", "1.12.12.12", "120.53.53.53"
    ).map { it to 32 } + listOf(
        "45.90.28.0" to 24, "45.90.30.0" to 24, // NextDNS
        "76.76.2.0" to 24, "76.76.10.0" to 24, // Control D
        "194.242.2.0" to 24 // Mullvad
    )

    fun matches(domain: String): Boolean = BlockedSites.matches(domain, HOSTS)
}
