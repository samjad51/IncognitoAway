package com.smajenterprise.incognitoaway.feature.webfilter.domain

import com.smajenterprise.incognitoaway.core.model.MediaBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaBlockTest {
    private fun blocks(media: MediaBlock, vararg domains: String) =
        domains.forEach { assertTrue(it, BlockedSites.matches(it, media.hosts)) }

    private fun allows(media: MediaBlock, vararg domains: String) =
        domains.forEach { assertFalse(it, BlockedSites.matches(it, media.hosts)) }

    @Test fun redditMediaIsBlocked() =
        blocks(MediaBlock.REDDIT, "i.redd.it", "preview.redd.it", "v.redd.it", "b.thumbs.redditmedia.com", "styles.redditmedia.com")

    @Test fun redditItselfWorks() =
        allows(MediaBlock.REDDIT, "www.reddit.com", "oauth.reddit.com", "www.redditstatic.com", "redd.it")

    @Test fun xMediaIsBlocked() = blocks(MediaBlock.X, "pbs.twimg.com", "video.twimg.com", "ton.x.com")

    @Test fun xItselfWorks() = allows(MediaBlock.X, "x.com", "api.x.com", "twitter.com", "abs.twimg.com", "t.co")

    @Test fun names() {
        assertNull(MediaBlock.names(emptySet()))
        assertEquals("X", MediaBlock.names(setOf(MediaBlock.X)))
        assertEquals("Reddit and X", MediaBlock.names(setOf(MediaBlock.X, MediaBlock.REDDIT)))
    }
}
