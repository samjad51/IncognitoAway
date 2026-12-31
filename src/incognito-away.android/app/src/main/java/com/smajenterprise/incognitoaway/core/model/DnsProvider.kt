package com.smajenterprise.incognitoaway.core.model

import com.smajenterprise.incognitoaway.core.AppConstants

/**
 * DNS filters, used by Strict (Private DNS) and the Basic web filter (VPN). Private DNS only speaks DNS-over-TLS, so each
 * provider is a DoT hostname (not an https:// DoH URL or an IP address).
 */
enum class DnsProvider(
    /** The service's own name. */
    val title: String,
    /** What it blocks, in a few words. This is how the choice is offered. */
    val tier: String,
    val summary: String,
    val host: String?,
    /**
     * Plain DNS addresses for the same filter: used to reach the server, and as a fallback when port 853 is blocked.
     * Leave empty unless they've been seen to filter, otherwise the fallback would let everything through.
     */
    val plainAddresses: List<String> = emptyList(),
    /** False for choices listed apart from the tiers. */
    val isTier: Boolean = true
) {
    CLEANBROWSING_ADULT(
        "CleanBrowsing Adult",
        "Adult content only",
        "Blocks adult sites, and known scam and malware sites. Recommended.",
        AppConstants.DEVICE_OWNER_DNS_HOST,
        listOf("185.228.168.10", "185.228.169.11")
    ),
    ADGUARD_FAMILY(
        "AdGuard Family",
        "Adult + ads",
        "Also blocks ads and trackers in apps and on websites.",
        "family.adguard-dns.com",
        listOf("94.140.14.15", "94.140.15.16")
    ),
    CONTROLD_FAMILY(
        "Control D Family",
        "Adult + ads + drugs",
        "Also blocks ads, trackers and sites about drugs.",
        "family.freedns.controld.com"
    ),
    CLEANBROWSING_FAMILY(
        "CleanBrowsing Family",
        "Adult + VPNs + mixed sites",
        "Also blocks VPN and proxy sites that get around filters, and sites with some adult content, like Reddit and Imgur.",
        "family-filter-dns.cleanbrowsing.org",
        listOf("185.228.168.168", "185.228.169.168")
    ),
    CLOUDFLARE_FAMILY(
        "Cloudflare for Families",
        "Adult content only (Cloudflare)",
        "Similar to the first option, from a different provider. Try it if websites are slow to load.",
        "family.cloudflare-dns.com",
        listOf("1.1.1.3", "1.0.0.3"),
        isTier = false
    ),
    CUSTOM(
        "Custom",
        "Custom",
        "Use your own NextDNS or Control D profile to choose exactly what's blocked, such as adult, ads and VPNs together.",
        null,
        isTier = false
    );

    companion object {
        val DEFAULT = CLEANBROWSING_ADULT

        private val HOSTNAME = Regex("^(?=.{4,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z][a-z0-9-]{0,61}[a-z0-9]$")
        private val IPV4 = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

        /**
         * Turns what a user pastes into a Private DNS hostname, or explains why it can't be used.
         * Accepts a bare hostname, a tls:// address, or a NextDNS / Control D DoH URL (which we
         * convert to the matching DoT hostname).
         */
        fun parseCustom(input: String): Result<String> {
            var s = input.trim().lowercase()
            if (s.isEmpty()) return Result.failure(IllegalArgumentException("Enter a DNS server address"))

            val scheme = s.substringBefore("://", missingDelimiterValue = "")
            if (scheme.isNotEmpty()) s = s.substringAfter("://")
            val host = s.substringBefore('/').substringBefore('?').substringBefore(':')
            val path = s.substringAfter('/', missingDelimiterValue = "").trim('/').substringBefore('/')

            // DoH profile URLs that have a DoT equivalent.
            if (path.isNotEmpty()) {
                when (host) {
                    "dns.nextdns.io" -> return validate("$path.dns.nextdns.io")
                    "freedns.controld.com", "dns.controld.com" -> return validate("$path.dns.controld.com")
                }
                if (scheme == "https") return Result.failure(
                    IllegalArgumentException("Android needs a DNS-over-TLS hostname, not an https:// address. Check your provider's \"Android\" or \"DoT\" setup page.")
                )
            }
            return validate(host)
        }

        private fun validate(host: String): Result<String> = when {
            IPV4.matches(host) || host.contains(':') || host.startsWith('[') ->
                Result.failure(IllegalArgumentException("Android needs a hostname, not an IP address"))
            !HOSTNAME.matches(host) ->
                Result.failure(IllegalArgumentException("That doesn't look like a valid hostname"))
            else -> Result.success(host)
        }

        /** Hosts that resolve everything, so would switch the filter off. */
        private val UNFILTERED = setOf(
            "dns.google", "one.one.one.one", "1dot1dot1dot1.cloudflare-dns.com", "cloudflare-dns.com",
            "dns.quad9.net", "dns.adguard-dns.com", "unfiltered.adguard-dns.com", "security-filter-dns.cleanbrowsing.org"
        )

        fun isKnownUnfiltered(host: String) = host in UNFILTERED

        fun forHost(host: String?): DnsProvider = entries.firstOrNull { it.host != null && it.host == host } ?: CUSTOM
    }
}
