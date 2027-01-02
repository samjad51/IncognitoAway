package com.smajenterprise.incognitoaway.feature.webfilter.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeSearchTest {
    private fun safe(expected: String, vararg domains: String) =
        domains.forEach { assertEquals(it, expected, SafeSearch.safeHostFor(it)) }

    private fun untouched(vararg domains: String) = domains.forEach { assertNull(it, SafeSearch.safeHostFor(it)) }

    @Test fun google() = safe(
        "forcesafesearch.google.com",
        "www.google.com", "WWW.Google.com.", "www.google.de", "www.google.co.uk", "www.google.com.au", "www.google.cat"
    )
    @Test fun otherGoogleServicesWork() =
        untouched("mail.google.com", "accounts.google.com", "play.google.com", "www.googleapis.com", "www.google.com.example.org", "www.google.evil.com")

    @Test fun bing() = safe("strict.bing.com", "www.bing.com")
    @Test fun youtubeIsSeparate() {
        val hosts = arrayOf("www.youtube.com", "WWW.YouTube.com.", "m.youtube.com", "youtubei.googleapis.com", "youtube.googleapis.com", "www.youtube-nocookie.com")
        hosts.forEach { assertEquals(it, "restrict.youtube.com", SafeSearch.restrictedYouTubeHostFor(it)) }
        untouched(*hosts)
    }
    @Test fun onlyYoutubeIsRestricted() =
        listOf("www.google.com", "www.bing.com", "i.ytimg.com", "restrict.youtube.com").forEach { assertNull(it, SafeSearch.restrictedYouTubeHostFor(it)) }
    @Test fun duckDuckGo() = safe("safe.duckduckgo.com", "duckduckgo.com", "www.duckduckgo.com", "html.duckduckgo.com", "lite.duckduckgo.com")
    @Test fun brave() = safe("forcesafe.search.brave.com", "search.brave.com")
    @Test fun startpage() = safe("safe.startpage.com", "startpage.com", "www.startpage.com", "app.startpage.com")
    @Test fun yandex() = safe("familysearch.yandex.ru", "yandex.com", "www.yandex.com", "yandex.ru", "yandex.kz", "yandex.com.tr", "ya.ru")
    @Test fun otherYandexServicesWork() = untouched("mail.yandex.com", "familysearch.yandex.ru", "yandex.example.com", "maya.ru")

    @Test fun yahooSearchIsBlocked() =
        listOf("search.yahoo.com", "au.search.yahoo.com", "images.search.yahoo.com", "search.yahoo.co.jp").forEach { assertTrue(it, SafeSearch.mustBlock(it)) }
    @Test fun searchSitesWithoutASafeServerAreBlocked() =
        listOf("kagi.com", "www.kagi.com", "xprivo.com", "www.xprivo.com", "fynd.bot", "www.fynd.bot").forEach { assertTrue(it, SafeSearch.mustBlock(it)) }
    @Test fun waysAroundSafeStartpageAreBlocked() =
        listOf("eu.startpage.com", "us.startpage.com", "us-browse.startpage.com").forEach { assertTrue(it, SafeSearch.mustBlock(it)) }
    @Test fun nothingElseIsBlocked() =
        listOf("www.startpage.com", "safe.startpage.com", "cdn.startpage.com", "www.yahoo.com", "mail.yahoo.com", "www.google.com", "yandex.com").forEach { assertFalse(it, SafeSearch.mustBlock(it)) }

    /** The safe servers don't serve these, so they'd break. */
    @Test fun imagesAndScriptsWork() =
        untouched("i.ytimg.com", "imgs.search.brave.com", "cdn.search.brave.com", "external-content.duckduckgo.com", "cdn.startpage.com", "example.com")

    /** Brave sends people on to this one. */
    @Test fun safeServersThemselvesWork() =
        untouched("safe.search.brave.com", "forcesafe.search.brave.com", "safe.duckduckgo.com", "strict.bing.com", "safe.startpage.com", "restrict.youtube.com")
}
