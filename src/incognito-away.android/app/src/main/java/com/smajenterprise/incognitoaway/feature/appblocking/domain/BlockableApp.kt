package com.smajenterprise.incognitoaway.feature.appblocking.domain

/** Popular apps offered as one-tap choices on the Blocked apps screen. One entry can cover several package names. */
enum class BlockableApp(val title: String, val packages: List<String>) {
    TIKTOK("TikTok", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go")),
    REDDIT("Reddit", listOf("com.reddit.frontpage")),
    INSTAGRAM("Instagram", listOf("com.instagram.android", "com.instagram.lite")),
    FACEBOOK("Facebook", listOf("com.facebook.katana", "com.facebook.lite")),
    SNAPCHAT("Snapchat", listOf("com.snapchat.android")),
    X("X (Twitter)", listOf("com.twitter.android")),
    DISCORD("Discord", listOf("com.discord")),
    TELEGRAM("Telegram", listOf("org.telegram.messenger", "org.telegram.messenger.web"));

    companion object {
        val ALL_PACKAGES: Set<String> = entries.flatMap { it.packages }.toSet()
    }
}
