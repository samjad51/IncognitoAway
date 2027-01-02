package com.smajenterprise.incognitoaway.feature.blocklist.domain

import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.appblocking.domain.BlockableApp

/** The ways something can be blocked, and which of them apply. */
data class Blocks(val site: Boolean = false, val app: Boolean = false, val media: Boolean = false) {
    val any: Boolean get() = site || app || media

    /** The parts of this that aren't in [other]. */
    operator fun minus(other: Blocks) = Blocks(site && !other.site, app && !other.app, media && !other.media)

    /** "Website and app", or "Not blocked" if nothing is. Blocking the website covers its pictures and videos. */
    val summary: String
        get() = when {
            site && app -> "Website and app"
            site -> "Website"
            app && media -> "App, pictures and videos"
            app -> "App"
            media -> "Pictures and videos"
            else -> "Not blocked"
        }
}

/** One thing the user has chosen to block. */
sealed interface BlockListItem {
    val blocks: Blocks

    data class Service(val service: BlockableApp, override val blocks: Blocks) : BlockListItem

    data class Site(val site: String) : BlockListItem {
        override val blocks get() = Blocks(site = true)
    }

    data class App(val packageName: String) : BlockListItem {
        override val blocks get() = Blocks(app = true)
    }
}

/** Joins the blocked sites, apps and media, which are saved separately, into one list. */
object BlockList {
    fun blocksFor(service: BlockableApp, sites: Set<String>, apps: Set<String>, media: Set<MediaBlock>) = Blocks(
        site = service.site in sites,
        app = service.packages.any { it in apps },
        media = service.media in media
    )

    /** Popular services first, then other websites, then other apps. */
    fun items(sites: Set<String>, apps: Set<String>, media: Set<MediaBlock>): List<BlockListItem> {
        val services = BlockableApp.entries
            .map { BlockListItem.Service(it, blocksFor(it, sites, apps, media)) }
            .filter { it.blocks.any }
        val serviceSites = BlockableApp.entries.mapNotNull { it.site }.toSet()
        return services +
                (sites - serviceSites).sorted().map { BlockListItem.Site(it) } +
                (apps - BlockableApp.ALL_PACKAGES).sorted().map { BlockListItem.App(it) }
    }

    fun items(prefs: AppPreferences): List<BlockListItem> = items(prefs.customBlockedSites, prefs.blockedApps, prefs.blockedMedia)

    /** What to say under an item, given which kinds of blocking are [working]. */
    fun status(blocks: Blocks, working: Blocks): String {
        val gaps = blocks - working
        return when {
            !gaps.any -> blocks.summary
            gaps == blocks -> "Not blocked yet"
            else -> "${gaps.summary} not blocked yet"
        }
    }
}
