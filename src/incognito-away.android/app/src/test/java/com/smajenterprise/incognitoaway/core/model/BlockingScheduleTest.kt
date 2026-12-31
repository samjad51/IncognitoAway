package com.smajenterprise.incognitoaway.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockingScheduleTest {
    private fun at(time: String) = BlockingSchedule.parseTime(time)!!

    @Test
    fun overnight() {
        val s = BlockingSchedule.parse("21:00", "07:00")!!
        listOf("21:00", "22:00", "23:59", "00:00", "06:00", "06:59").forEach { assertTrue(it, s.contains(at(it))) }
        listOf("07:00", "12:00", "20:00", "20:59").forEach { assertFalse(it, s.contains(at(it))) }
    }

    @Test
    fun sameDay() {
        val s = BlockingSchedule.parse("10:00", "17:00")!!
        listOf("10:00", "12:00", "16:59").forEach { assertTrue(it, s.contains(at(it))) }
        listOf("07:00", "09:59", "17:00", "23:00").forEach { assertFalse(it, s.contains(at(it))) }
    }

    @Test
    fun untilMidnight() {
        val s = BlockingSchedule.parse("18:00", "00:00")!!
        assertTrue(s.contains(at("23:59")))
        assertFalse(s.contains(at("00:00")))
    }

    @Test
    fun readsTimesSavedByOlderVersions() {
        assertEquals(BlockingSchedule(7 * 60, 21 * 60 + 5), BlockingSchedule.parse("7:00", "21:05"))
        listOf(null, "", "24:00", "7", "12:60", "ab:cd").forEach { assertNull(BlockingSchedule.parse(it, "07:00")) }
    }

    @Test
    fun formatRoundTrips() {
        listOf("00:00", "07:05", "23:59").forEach { assertEquals(it, BlockingSchedule.formatTime(at(it))) }
    }

    @Test
    fun noticesWhenHoursAreReduced() {
        val night = BlockingSchedule(21 * 60, 7 * 60)
        val longer = BlockingSchedule(20 * 60, 8 * 60)
        val day = BlockingSchedule(9 * 60, 17 * 60)
        assertTrue(BlockingSchedule.reducesHours(null, night))
        assertTrue(BlockingSchedule.reducesHours(longer, night))
        assertTrue(BlockingSchedule.reducesHours(night, day))
        assertFalse(BlockingSchedule.reducesHours(night, longer))
        assertFalse(BlockingSchedule.reducesHours(night, night))
        assertFalse(BlockingSchedule.reducesHours(night, null))
    }
}
