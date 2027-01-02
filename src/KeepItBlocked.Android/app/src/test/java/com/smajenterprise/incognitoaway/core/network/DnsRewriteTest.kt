package com.smajenterprise.incognitoaway.core.network

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class DnsRewriteTest {
    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    /** A response to [query] with the given answer records. */
    private fun response(query: ByteArray, count: Int, records: ByteArray) =
        query.copyOf().also { it[2] = 0x81.toByte(); it[3] = 0x80.toByte(); it[7] = count.toByte() } + records

    private val cname = bytes(0xC0, 12, 0, 5, 0, 1, 0, 0, 0, 60, 0, 4, 1, 'x'.code, 0xC0, 12)
    private fun a(last: Int, ttl: Int) = bytes(0xC0, 12, 0, 1, 0, 1, 0, 0, ttl shr 8, ttl and 0xFF, 0, 4, 216, 239, 38, last)

    @Test fun usesTheOtherHostsAddressesUnderTheOriginalName() {
        val query = UpstreamDns.buildQuery(0x1234, "www.google.com")
        val reply = DnsRewrite.answerAs(query, "forcesafesearch.google.com") { sent ->
            assertArrayEquals(UpstreamDns.buildQuery(0x1234, "forcesafesearch.google.com"), sent)
            response(sent, 3, cname + a(120, 60) + a(121, 90))
        }!!
        assertArrayEquals(bytes(0x12, 0x34, 0x81, 0x80, 0, 1, 0, 2, 0, 0, 0, 0), reply.copyOf(12))
        assertArrayEquals(query.copyOfRange(12, query.size), reply.copyOfRange(12, query.size))
        assertArrayEquals(a(120, 60) + a(121, 60), reply.copyOfRange(query.size, reply.size))
    }

    @Test fun capsHowLongTheAnswerIsKept() {
        val query = UpstreamDns.buildQuery(1, "www.bing.com")
        val reply = DnsRewrite.answerAs(query, "strict.bing.com") { response(it, 1, a(1, 3600)) }!!
        assertArrayEquals(a(1, 300), reply.copyOfRange(query.size, reply.size))
    }

    @Test fun looksUpIpv6AsIpv6() {
        val query = UpstreamDns.buildQuery(1, "www.bing.com", DnsRewrite.TYPE_AAAA)
        DnsRewrite.answerAs(query, "strict.bing.com") {
            assertArrayEquals(UpstreamDns.buildQuery(1, "strict.bing.com", DnsRewrite.TYPE_AAAA), it)
            response(it, 0, bytes())
        }
    }

    @Test fun otherTypesGetAnEmptyAnswerWithoutALookup() {
        val query = UpstreamDns.buildQuery(1, "www.google.com", type = 65)
        val reply = DnsRewrite.answerAs(query, "forcesafesearch.google.com") { fail("looked up"); null }!!
        assertEquals(query.size, reply.size)
        assertEquals(0, reply[7].toInt())
        assertEquals(0, reply[3].toInt() and 0x0F)
    }

    @Test fun ignoresExtraRecordsInTheQuery() {
        val plain = UpstreamDns.buildQuery(1, "www.google.com")
        val query = plain.copyOf().also { it[11] = 1 } + bytes(0, 0, 41, 4, 208, 0, 0, 0, 0, 0, 0) // EDNS
        val reply = DnsRewrite.answerAs(query, "forcesafesearch.google.com") { response(it, 1, a(120, 60)) }!!
        assertEquals(plain.size + 16, reply.size)
        assertEquals(0, reply[11].toInt())
    }

    @Test fun nameNotFoundRepeatsTheQuestionWithoutAnswers() {
        val query = UpstreamDns.buildQuery(0x1234, "dns.google")
        val reply = DnsRewrite.nameNotFound(query)
        assertArrayEquals(bytes(0x12, 0x34, 0x81, 0x83, 0, 1, 0, 0, 0, 0, 0, 0), reply.copyOf(12))
        assertArrayEquals(query.copyOfRange(12, query.size), reply.copyOfRange(12, reply.size))
    }

    @Test fun blockedNamesGetAnAddressNothingAnswersAt() {
        fun blocked(type: Int): Pair<ByteArray, ByteArray> {
            val plain = UpstreamDns.buildQuery(0x1234, "www.reddit.com", type)
            val query = plain.copyOf().also { it[11] = 1 } + bytes(0, 0, 41, 4, 208, 0, 0, 0, 0, 0, 0) // EDNS
            val reply = DnsRewrite.blocked(query)
            assertArrayEquals(plain.copyOfRange(12, plain.size), reply.copyOfRange(12, plain.size))
            return reply.copyOf(12) to reply.copyOfRange(plain.size, reply.size)
        }
        val (header, a) = blocked(DnsRewrite.TYPE_A)
        assertArrayEquals(bytes(0x12, 0x34, 0x81, 0x80, 0, 1, 0, 1, 0, 0, 0, 0), header)
        assertArrayEquals(bytes(0xC0, 12, 0, 1, 0, 1, 0, 0, 0, 60, 0, 4, 0, 0, 0, 0), a)
        assertArrayEquals(bytes(0xC0, 12, 0, 28, 0, 1, 0, 0, 0, 60, 0, 16) + ByteArray(16), blocked(DnsRewrite.TYPE_AAAA).second)
        assertEquals(0, blocked(65).second.size)
    }

    @Test fun readsTheName() {
        assertEquals("www.reddit.com", DnsRewrite.name(UpstreamDns.buildQuery(1, "WWW.Reddit.com")))
        assertNull(DnsRewrite.name(ByteArray(12)))
        assertNull(DnsRewrite.name(UpstreamDns.buildQuery(1, "www.reddit.com").copyOf(20)))
    }

    @Test fun capTtlOnlyShortensLongerAnswers() {
        val query = UpstreamDns.buildQuery(1, "www.reddit.com")
        val original = response(query, 3, cname + a(1, 3600) + a(2, 20))
        val capped = cname.copyOf().also { it[9] = 30 } + a(1, 30) + a(2, 20)
        assertArrayEquals(response(query, 3, capped), DnsRewrite.capTtl(original, 30))
        assertArrayEquals(response(query, 3, cname + a(1, 3600) + a(2, 20)), original)
    }

    @Test fun failedLookupIsNotAnswered() =
        assertNull(DnsRewrite.answerAs(UpstreamDns.buildQuery(1, "www.google.com"), "forcesafesearch.google.com") { null })
}
