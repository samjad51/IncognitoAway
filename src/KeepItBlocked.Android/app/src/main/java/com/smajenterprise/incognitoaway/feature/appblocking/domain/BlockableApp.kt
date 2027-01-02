package com.smajenterprise.incognitoaway.feature.appblocking.domain

import com.smajenterprise.incognitoaway.core.model.MediaBlock

/**
 * Popular services offered as one-tap choices on the Block list screen. One entry can cover several package names.
 * Names are saved in preferences, so don't rename them.
 *
 * @param site the service's website, or null if only its app can be chosen.
 * @param media set if the website's pictures and videos can be blocked without blocking the website.
 */
enum class BlockableApp(val title: String, val packages: List<String>, val site: String? = null, val media: MediaBlock? = null) {
    TIKTOK("TikTok", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go"), "tiktok.com"),
    REDDIT("Reddit", listOf("com.reddit.frontpage"), "reddit.com", MediaBlock.REDDIT),
    INSTAGRAM("Instagram", listOf("com.instagram.android", "com.instagram.lite"), "instagram.com"),
    YOUTUBE("YouTube", listOf("com.google.android.youtube"), "youtube.com"),
    FACEBOOK("Facebook", listOf("com.facebook.katana", "com.facebook.lite"), "facebook.com"),
    SNAPCHAT("Snapchat", listOf("com.snapchat.android"), "snapchat.com"),
    X("X (Twitter)", listOf("com.twitter.android"), "x.com", MediaBlock.X),
    DISCORD("Discord", listOf("com.discord"), "discord.com"),
    TELEGRAM("Telegram", listOf("org.telegram.messenger", "org.telegram.messenger.web"));

    /** Whether it has a Restricted Mode that the web filter can turn on. */
    val canBeRestricted: Boolean get() = this == YOUTUBE

    companion object {
        val ALL_PACKAGES: Set<String> = entries.flatMap { it.packages }.toSet()
    }
}
