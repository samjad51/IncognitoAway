package com.smajenterprise.incognitoaway.feature.webfilter.domain

/**
 * Forces SafeSearch by answering lookups for a search site with the address of its "safe" server. Each company
 * runs one for this purpose, and it ignores the visitor's own SafeSearch setting. The browser still sees the normal
 * site name, so certificates keep working.
 */
object SafeSearch {
    /** For showing to the user. */
    const val SITES = "Google, Bing, YouTube, DuckDuckGo, Brave Search and Yandex"

    private const val GOOGLE = "forcesafesearch.google.com"
    private const val BING = "strict.bing.com"
    /** The strict one. Some block lists already use it, so the moderate one would loosen them. */
    private const val YOUTUBE = "restrict.youtube.com"
    private const val DUCKDUCKGO = "safe.duckduckgo.com"
    private const val BRAVE = "forcesafe.search.brave.com"
    private const val YANDEX = "familysearch.yandex.ru"

    /** Exact names only: other subdomains serve things like images, which the safe servers don't have. */
    private val HOSTS = mapOf(
        "www.bing.com" to BING,
        "www.youtube.com" to YOUTUBE,
        "m.youtube.com" to YOUTUBE,
        "youtubei.googleapis.com" to YOUTUBE, // the YouTube app
        "youtube.googleapis.com" to YOUTUBE,
        "www.youtube-nocookie.com" to YOUTUBE,
        "duckduckgo.com" to DUCKDUCKGO,
        "www.duckduckgo.com" to DUCKDUCKGO,
        "html.duckduckgo.com" to DUCKDUCKGO,
        "lite.duckduckgo.com" to DUCKDUCKGO,
        "search.brave.com" to BRAVE
    )

    /** www.google.com and the country versions, such as www.google.de, www.google.co.uk and www.google.com.au. */
    private val GOOGLE_SEARCH = Regex("^www\\.google\\.(com|cat|[a-z]{2}|(com|co)\\.[a-z]{2})$")

    /** Yandex search in each country, such as yandex.com, yandex.ru and yandex.com.tr, and its short name ya.ru. */
    private val YANDEX_SEARCH = Regex("^(www\\.)?(yandex\\.(com|[a-z]{2}|com\\.[a-z]{2})|ya\\.ru)$")

    /** Yahoo has no safe server, so its search is blocked instead. Mail, News and the rest of Yahoo still work. */
    private val BLOCKED = setOf("search.yahoo.com", "search.yahoo.co.jp")

    /** True for a search site that can't be made safe, including its country and image versions. */
    fun mustBlock(domain: String): Boolean = BlockedSites.matches(domain, BLOCKED)

    /** The safe server to use instead of [domain], or null if it isn't a search site. */
    fun safeHostFor(domain: String): String? {
        val d = domain.lowercase().trimEnd('.')
        return HOSTS[d] ?: when {
            GOOGLE_SEARCH.matches(d) -> GOOGLE
            YANDEX_SEARCH.matches(d) -> YANDEX
            else -> null
        }
    }
}
