package com.smajenterprise.incognitoaway.core.network

import java.nio.ByteBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DnsRequestTest {
    private val query = UpstreamDns.buildQuery(0x1234, "www.reddit.com")

    private fun packet(version: Int = 4, protocol: Int = 17, port: Int = 53): ByteArray = ByteBuffer.allocate(28 + query.size).apply {
        put(0, (version shl 4 or 5).toByte()); putShort(2, capacity().toShort()); put(8, 64); put(9, protocol.toByte())
        putInt(12, 0x0A000002); putInt(16, 0x0A000001)
        putShort(20, 40000.toShort()); putShort(22, port.toShort()); putShort(24, (8 + query.size).toShort()); putShort(26, 0x7777)
        position(28); put(query)
    }.array()

    @Test fun readsTheQuery() {
        val padded = packet() + ByteArray(100)
        assertArrayEquals(query, DnsRequest.parse(padded, packet().size)!!.query)
    }

    @Test fun repliesToTheSender() {
        val response = ByteArray(301) { it.toByte() }
        val reply = ByteBuffer.wrap(DnsRequest.parse(packet(), packet().size)!!.reply(response))
        assertEquals(28 + response.size, reply.capacity())
        assertEquals(reply.capacity(), reply.getShort(2).toInt())
        assertEquals(0x0A000001, reply.getInt(12))
        assertEquals(0x0A000002, reply.getInt(16))
        assertEquals(53, reply.getShort(20).toInt())
        assertEquals(40000, reply.getShort(22).toInt() and 0xFFFF)
        assertEquals(8 + response.size, reply.getShort(24).toInt())
        assertEquals(0, reply.getShort(26).toInt())
        assertArrayEquals(response, reply.array().copyOfRange(28, reply.capacity()))
        assertEquals("the header's checksum is right", 0, checksum(reply, 0, 20).toInt())
    }

    @Test fun ignoresEverythingElse() {
        assertNull(DnsRequest.parse(packet(version = 6), packet().size))
        assertNull(DnsRequest.parse(packet(protocol = 6), packet().size))
        assertNull(DnsRequest.parse(packet(port = 443), packet().size))
        assertNull(DnsRequest.parse(packet(), 30))
        assertNull(DnsRequest.parse(packet(), 0))
    }
}
