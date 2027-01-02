package com.smajenterprise.incognitoaway.feature.blocklist.domain

import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.feature.appblocking.domain.BlockableApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockHoursTest {
    private val day = BlockingSchedule(9 * 60, 17 * 60)
    private val night = BlockingSchedule(21 * 60, 7 * 60)

    @Test
    fun aServicesWebsiteAndAppsShareAKey() {
        val key = BlockHours.key(BlockableApp.TIKTOK)
        assertEquals(key, BlockHours.keyForSite("tiktok.com"))
        BlockableApp.TIKTOK.packages.forEach { assertEquals(key, BlockHours.keyForApp(it)) }
    }

    @Test
    fun otherSitesAndAppsHaveTheirOwnKeys() {
        val keys = listOf(
            BlockHours.keyForSite("example.com"), BlockHours.keyForApp("example.com"), BlockHours.keyForSite("old.reddit.com"),
            BlockHours.keyForSite("reddit.com")
        )
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun blockedOnlyDuringItsHours() {
        val hours = mapOf("site:a.com" to day)
        assertTrue(BlockHours.isBlocked("site:a.com", hours, 12 * 60))
        assertFalse(BlockHours.isBlocked("site:a.com", hours, 17 * 60))
        assertTrue("no hours means all day", BlockHours.isBlocked("site:b.com", hours, 17 * 60))
    }

    @Test
    fun blockedAllDayWhileTheClockIsSetByHand() {
        val hours = mapOf("site:a.com" to day)
        assertFalse(BlockHours.isBlocked("site:a.com", BlockHours.inForce(hours, clockIsAutomatic = true), 17 * 60))
        assertTrue(BlockHours.isBlocked("site:a.com", BlockHours.inForce(hours, clockIsAutomatic = false), 17 * 60))
    }

    @Test
    fun findsTheNextStartOrEnd() {
        val both = listOf(day, night)
        assertEquals(9 * 60, BlockHours.nextChange(both, 8 * 60))
        assertEquals("not the one that just happened", 17 * 60, BlockHours.nextChange(both, 9 * 60))
        assertEquals("the next morning", 7 * 60, BlockHours.nextChange(both, 23 * 60))
        assertNull(BlockHours.nextChange(emptyList(), 0))
    }
}
