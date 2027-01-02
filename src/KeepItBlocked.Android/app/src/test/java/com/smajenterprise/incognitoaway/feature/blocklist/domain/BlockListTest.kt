package com.smajenterprise.incognitoaway.feature.blocklist.domain

import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.feature.appblocking.domain.BlockableApp
import com.smajenterprise.incognitoaway.feature.webfilter.domain.BlockedSites
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockListTest {
    @Test
    fun aServicesWebsiteAndAppAreOneItem() {
        val items = BlockList.items(setOf("reddit.com"), setOf("com.reddit.frontpage"), emptySet(), restrictYouTube = false)
        assertEquals(listOf(BlockListItem.Service(BlockableApp.REDDIT, Blocks(site = true, app = true))), items)
    }

    @Test
    fun anyOfAServicesPackagesCounts() {
        val blocks = BlockList.blocksFor(BlockableApp.INSTAGRAM, emptySet(), setOf("com.instagram.lite"), emptySet(), restrictYouTube = false)
        assertEquals(Blocks(app = true), blocks)
    }

    @Test
    fun servicesWithoutAWebsiteOrMediaDontMatchOnThem() {
        assertFalse(BlockList.blocksFor(BlockableApp.TELEGRAM, setOf("reddit.com"), emptySet(), setOf(MediaBlock.X), restrictYouTube = true).any)
    }

    @Test
    fun nothingBlockedIsLeftOut() {
        val items = BlockList.items(
            setOf("zebra.com", "apple.com", "old.reddit.com", "x.com"),
            setOf("com.example.game", "com.discord"),
            setOf(MediaBlock.REDDIT),
            restrictYouTube = false
        )
        assertEquals(
            listOf(
                BlockListItem.Service(BlockableApp.REDDIT, Blocks(media = true)),
                BlockListItem.Service(BlockableApp.X, Blocks(site = true)),
                BlockListItem.Service(BlockableApp.DISCORD, Blocks(app = true)),
                BlockListItem.Site("apple.com"),
                BlockListItem.Site("old.reddit.com"),
                BlockListItem.Site("zebra.com"),
                BlockListItem.App("com.example.game")
            ),
            items
        )
    }

    @Test
    fun onlyWhatIsTakenAwayNeedsApproval() {
        val before = Blocks(site = true, app = true)
        assertFalse((before - before.copy(media = true)).any)
        assertEquals(Blocks(site = true), before - Blocks(app = true, media = true))
        assertFalse((Blocks() - before).any)
    }

    @Test
    fun statusSaysWhatIsNotWorking() {
        val both = Blocks(site = true, app = true)
        assertEquals("Website and app", BlockList.status(both, Blocks(site = true, app = true, media = true)))
        assertEquals("App not blocked yet", BlockList.status(both, Blocks(site = true, media = true)))
        assertEquals("Not blocked yet", BlockList.status(both, Blocks()))
    }

    @Test
    fun restrictedModeListsOnlyYouTube() {
        val items = BlockList.items(emptySet(), emptySet(), emptySet(), restrictYouTube = true)
        assertEquals(listOf(BlockListItem.Service(BlockableApp.YOUTUBE, Blocks(restricted = true))), items)
        assertFalse(items.single().blocks.blocking)
    }

    @Test
    fun restrictedModeHasItsOwnStatus() {
        val filter = Blocks(site = true, media = true, restricted = true)
        val restricted = Blocks(restricted = true)
        assertEquals("Restricted Mode", BlockList.status(restricted, filter))
        assertEquals("Restricted Mode isn't on yet", BlockList.status(restricted, Blocks()))
        assertEquals("Restricted Mode isn't on yet", BlockList.status(Blocks(app = true, restricted = true), Blocks(app = true)))
        assertEquals("Website not blocked yet", BlockList.status(Blocks(site = true, app = true, restricted = true), Blocks(app = true)))
        assertEquals("Not blocked yet", BlockList.status(Blocks(site = true, app = true, restricted = true), Blocks()))
    }

    @Test
    fun servicesWebsitesAreValidSites() {
        BlockableApp.entries.mapNotNull { it.site }.forEach { assertTrue(it, BlockedSites.parse(it).getOrNull() == it) }
    }
}
