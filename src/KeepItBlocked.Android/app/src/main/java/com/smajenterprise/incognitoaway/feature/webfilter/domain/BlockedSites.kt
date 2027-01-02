package com.smajenterprise.incognitoaway.feature.webfilter.domain

import com.smajenterprise.incognitoaway.core.util.Hostname

/** Parsing and matching for user-chosen blocked websites. */
object BlockedSites {
    /**
     * Turns what the user typed into a domain: "https://www.Reddit.com/r/foo" -> "reddit.com".
     * A bare word like "reddit" becomes "reddit.com".
     */
    fun parse(input: String): Result<String> {
        var s = input.trim().lowercase()
        if (s.isEmpty()) return Result.failure(IllegalArgumentException("Enter a website"))
        s = s.substringAfter("://")
            .substringBefore('/').substringBefore('?').substringBefore('#')
            .substringAfter('@').substringBefore(':')
            .trimEnd('.')
            .removePrefix("www.").removePrefix("m.")
        if (!s.contains('.') && s.matches(Regex("[a-z0-9-]+"))) s = "$s.com"
        return if (Hostname.isValid(s)) Result.success(s)
        else Result.failure(IllegalArgumentException("That doesn't look like a website address"))
    }

    /** True if [domain] is one of [sites] or a subdomain of one. */
    fun matches(domain: String, sites: Set<String>): Boolean {
        if (sites.isEmpty()) return false
        var d = domain.lowercase().trimEnd('.')
        while (true) {
            if (d in sites) return true
            val dot = d.indexOf('.')
            if (dot < 0) return false
            d = d.substring(dot + 1)
        }
    }
}
