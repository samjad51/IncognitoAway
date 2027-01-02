package com.smajenterprise.incognitoaway.feature.partneralerts.domain

import com.smajenterprise.incognitoaway.core.model.DnsProvider
import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.feature.partneralerts.data.PartnerAlertsApi
import java.io.IOException
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class PartnerAlertsTest {
    private val hour = 60 * 60 * 1000L
    private fun event(id: Int) = QueuedEvent("id-$id", "protectionReduced", "webFilter", id.toLong())

    @Test fun readsTheTokenFromRegistration() {
        assertEquals("aa.b-b.c_c", PartnerAlertsApi.parseToken("""{"token":"aa.b-b.c_c"}"""))
        listOf("<html>", "{}", """{"token":""}""", """{"token":"a.b"}""").forEach {
            assertThrows(IOException::class.java) { PartnerAlertsApi.parseToken(it) }
        }
    }

    @Test fun sendsTimesInThePhonesTimeZone() {
        fun sent(at: Long, zone: String) =
            PartnerAlertsApi.eventsJson(listOf(QueuedEvent("id", "T", "D", at)), TimeZone.getTimeZone(zone)).getJSONObject(0).getString("at")
        val newYear = 1_798_795_800_000L // 2027-01-01T09:30:00Z
        assertEquals("2027-01-01T09:30:00+00:00", sent(newYear, "UTC"))
        assertEquals("2027-01-01T20:30:00+11:00", sent(newYear, "Australia/Sydney"))
        assertEquals("2027-01-01T06:00:00-03:30", sent(newYear, "America/St_Johns"))
        assertEquals("1970-01-01T00:00:00+00:00", sent(Long.MIN_VALUE, "UTC"))
        assertEquals("2100-01-01T00:00:00+00:00", sent(Long.MAX_VALUE, "UTC"))
    }

    @Test fun warnsOnlyIfThePartnerHasAccepted() {
        val partner = "sam@example.com"
        assertEquals(
            "Your accountability partner will be emailed about this, at $partner.",
            PartnerAlerts.emailWarning(partner, PartnerStatus.CONFIRMED, SetupFor.SELF)
        )
        listOf(PartnerStatus.PENDING, PartnerStatus.STOPPED, null).forEach { assertNull(PartnerAlerts.emailWarning(partner, it, SetupFor.SELF)) }
        assertNull(PartnerAlerts.emailWarning("", PartnerStatus.CONFIRMED, SetupFor.SELF))
    }

    @Test fun eachSettingHasItsOwnEvent() {
        assertEquals(PartnerEvent.entries.size, PartnerEvent.entries.map { it.category to it.detail }.toSet().size)
        assertEquals(MediaBlock.entries.size, MediaBlock.entries.map(PartnerEvent::mediaShown).toSet().size)
        assertEquals(DnsProvider.entries.size, DnsProvider.entries.map(PartnerEvent::filterChangedTo).toSet().size)
    }

    @Test fun queueSurvivesSaving() {
        val queue = listOf(event(1), event(2))
        assertEquals(queue, EventQueue.parse(EventQueue.toJson(queue).toString()))
    }

    @Test fun damagedQueueIsEmpty() {
        assertEquals(emptyList<QueuedEvent>(), EventQueue.parse(""))
        assertEquals(emptyList<QueuedEvent>(), EventQueue.parse("[{\"id\":1}]"))
    }

    @Test fun fullQueueDropsTheOldest() {
        val queue = (1..EventQueue.MAX + 1).fold(emptyList<QueuedEvent>()) { queue, i -> EventQueue.add(queue, event(i)) }
        assertEquals(EventQueue.MAX, queue.size)
        assertEquals("id-2", queue.first().id)
    }

    @Test fun reportsAProblemOnceWhileItLasts() {
        val (first, reports) = ProblemReports().update(setOf("VPN"), 0)
        assertEquals(setOf("VPN"), first)
        assertEquals(emptySet<String>(), reports.update(setOf("VPN"), 48 * hour).first)
        assertEquals(setOf("APPS"), reports.update(setOf("VPN", "APPS"), hour).first)
    }

    @Test fun aReturningProblemIsReportedOnceADay() {
        val broken = ProblemReports().update(setOf("VPN"), 0).second
        val fixed = broken.update(emptySet(), hour).second
        val (tooSoon, back) = fixed.update(setOf("VPN"), 2 * hour)
        assertEquals(emptySet<String>(), tooSoon)
        assertEquals(setOf("VPN"), back.update(setOf("VPN"), 24 * hour).first)
    }

    @Test fun movingTheClockBackDoesntHideProblems() {
        val fixed = ProblemReports().update(setOf("VPN"), 100 * hour).second.update(emptySet(), 100 * hour).second
        assertEquals(setOf("VPN"), fixed.update(setOf("VPN"), 0).first)
    }

    @Test fun names() {
        assertEquals("Zoë O’Brien-Lee", PartnerAlerts.normaliseName(" Zoë O’Brien-Lee "))
        listOf("", "evil.com", "a/b", "-x", "a\nb", "a".repeat(41)).forEach { assertNull(it, PartnerAlerts.normaliseName(it)) }
    }

    @Test fun readsTheWebsitesAnswer() {
        assertEquals(PartnerStatus.CONFIRMED, PartnerAlertsApi.parseStatus("""{"status":"confirmed"}"""))
        assertNull(PartnerAlertsApi.parseStatus("""{"status":"none"}"""))
        listOf("<html>", "{}", """{"status":"other"}""").forEach {
            assertThrows(IOException::class.java) { PartnerAlertsApi.parseStatus(it) }
        }
    }
}
