package com.smajenterprise.incognitoaway.feature.webfilter.domain

/**
 * Forces SafeSearch, and Restricted Mode on YouTube, by answering lookups for a site with the address of its "safe"
 * server. Each company runs one for this purpose, and it ignores the visitor's own setting. The browser still sees the normal
 * site name, so certificates keep working.
 */
object SafeSearch {
    /** For showing to the user. */
    const val SITES = "Google, Bing, DuckDuckGo, Brave Search, Startpage and Yandex"
    const val BLOCKED_SITES = "Yahoo Search, Kagi, xPrivo and Fynd"

    private const val GOOGLE = "forcesafesearch.google.com"
    private const val BING = "strict.bing.com"
    /** The strict one. Some block lists already use it, so the moderate one would loosen them. */
    private const val YOUTUBE = "restrict.youtube.com"
    private const val DUCKDUCKGO = "safe.duckduckgo.com"
    private const val BRAVE = "forcesafe.search.brave.com"
    private const val STARTPAGE = "safe.startpage.com"
    private const val YANDEX = "familysearch.yandex.ru"

    /** Exact names only: other subdomains serve things like images, which the safe servers don't have. */
    private val HOSTS = mapOf(
        "www.bing.com" to BING,
        "duckduckgo.com" to DUCKDUCKGO,
        "www.duckduckgo.com" to DUCKDUCKGO,
        "html.duckduckgo.com" to DUCKDUCKGO,
        "lite.duckduckgo.com" to DUCKDUCKGO,
        "search.brave.com" to BRAVE,
        "startpage.com" to STARTPAGE,
        "www.startpage.com" to STARTPAGE,
        "app.startpage.com" to STARTPAGE
    )

    private val YOUTUBE_HOSTS = setOf(
        "www.youtube.com",
        "m.youtube.com",
        "youtubei.googleapis.com", // the YouTube app
        "youtube.googleapis.com",
        "www.youtube-nocookie.com"
    )

    /** www.google.com and the country versions, such as www.google.de, www.google.co.uk and www.google.com.au. */
    private val GOOGLE_SEARCH = Regex("^www\\.google\\.(com|cat|[a-z]{2}|(com|co)\\.[a-z]{2})$")

    /** Yandex search in each country, such as yandex.com, yandex.ru and yandex.com.tr, and its short name ya.ru. */
    private val YANDEX_SEARCH = Regex("^(www\\.)?(yandex\\.(com|[a-z]{2}|com\\.[a-z]{2})|ya\\.ru)$")

    /**
     * Search sites with no safe server. Mail, News and the rest of Yahoo still work. Startpage's safe server doesn't
     * answer for its regional sites, or for the one that shows other websites through it.
     */
    private val BLOCKED = setOf(
        "search.yahoo.com", "search.yahoo.co.jp",
        "kagi.com", "xprivo.com", "fynd.bot",
        "eu.startpage.com", "us.startpage.com", "us-browse.startpage.com"
    )

    /** True for a search site that can't be made safe, including its country and image versions. */
    fun mustBlock(domain: String): Boolean = BlockedSites.matches(domain, BLOCKED)

    /** The safe server to use instead of [domain], or null if it isn't a search site. */
    fun safeHostFor(domain: String): String? {
        val d = normalise(domain)
        return HOSTS[d] ?: when {
            GOOGLE_SEARCH.matches(d) -> GOOGLE
            YANDEX_SEARCH.matches(d) -> YANDEX
            else -> null
        }
    }

    /** The Restricted Mode server to use instead of [domain], or null if it isn't YouTube. */
    fun restrictedYouTubeHostFor(domain: String): String? = YOUTUBE.takeIf { normalise(domain) in YOUTUBE_HOSTS }

    private fun normalise(domain: String) = domain.lowercase().trimEnd('.')
}
