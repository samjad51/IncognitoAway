package com.smajenterprise.incognitoaway.core.model

/** Browsers whose incognito tabs can be closed, by package name. */
object Browsers {
    val CHROME = listOf("com.android.chrome", "com.chrome.beta", "com.chrome.dev", "com.chrome.canary")

    /** Brave and Edge, which call incognito tabs "private". */
    val PRIVATE_TABS = listOf("com.brave.browser", "com.microsoft.emmx", "com.microsoft.edge")

    /** Others built on Chromium that keep Chrome's wording. */
    val CHROMIUM = listOf("org.iron.srware", "com.ecosia.android", "com.mokee.yubrowser", "fyi.start.web.browser")

    val SUPPORTED = (CHROME + PRIVATE_TABS + CHROMIUM).toSet()
}
