package com.smajenterprise.incognitoaway.core.model

import java.util.Calendar

/**
 * Daily hours when something is blocked, in minutes since midnight. The end is exclusive, and an end
 * before the start means it runs overnight, e.g. 21:00 to 07:00.
 */
data class BlockingSchedule(val start: Int, val end: Int) {
    init {
        require(start in 0 until MINUTES_PER_DAY && end in 0 until MINUTES_PER_DAY)
    }

    val overnight: Boolean get() = end < start

    fun contains(minuteOfDay: Int): Boolean = when {
        start == end -> true // the app doesn't let this be saved; block rather than never blocking
        overnight -> minuteOfDay >= start || minuteOfDay < end
        else -> minuteOfDay in start until end
    }

    /** In the form [parse] reads, e.g. "21:00-07:00". */
    fun format(): String = "${formatTime(start)}-${formatTime(end)}"

    companion object {
        const val MINUTES_PER_DAY = 24 * 60
        private val TIME = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")

        val DEFAULT = BlockingSchedule(start = 21 * 60, end = 7 * 60)

        /** The time now, in minutes since midnight. */
        fun minuteNow(): Int =
            Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }

        /** Whether [new] leaves any minute unblocked that [old] covered. Null means blocking all day. */
        fun reducesHours(old: BlockingSchedule?, new: BlockingSchedule?): Boolean =
            (0 until MINUTES_PER_DAY).any { old?.contains(it) != false && new?.contains(it) == false }

        /** Reads what [format] writes, or returns null if it's anything else. */
        fun parse(hours: String): BlockingSchedule? {
            val start = parseTime(hours.substringBefore('-')) ?: return null
            val end = parseTime(hours.substringAfter('-', missingDelimiterValue = "")) ?: return null
            return BlockingSchedule(start, end)
        }

        fun parseTime(time: String): Int? =
            TIME.find(time)?.let { it.groupValues[1].toInt() * 60 + it.groupValues[2].toInt() }

        fun formatTime(minuteOfDay: Int): String =
            "${(minuteOfDay / 60).toString().padStart(2, '0')}:${(minuteOfDay % 60).toString().padStart(2, '0')}"
    }
}
