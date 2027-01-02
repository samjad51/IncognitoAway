package com.smajenterprise.incognitoaway.core.network

import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TcpResetTest {
    private fun packet(flags: Int, protocol: Int = 6): ByteArray = ByteBuffer.allocate(40).apply {
        put(0, 0x45); put(9, protocol.toByte())
        putInt(12, 0x0A000002); putInt(16, 0x01010101)
        putShort(20, 40000.toShort()); putShort(22, 443); putInt(24, 1000); put(32, 0x50); put(33, flags.toByte())
    }.array()

    private fun sum(b: ByteBuffer, from: Int, to: Int) = (from until to step 2).sumOf { b.getShort(it).toInt() and 0xFFFF }
    private fun fold(sum: Int) = (sum and 0xFFFF) + (sum shr 16)

    @Test fun refusesANewConnection() {
        val reply = ByteBuffer.wrap(TcpReset.refuse(packet(0x02), 40)!!)
        assertEquals(0x01010101, reply.getInt(12))
        assertEquals(0x0A000002, reply.getInt(16))
        assertEquals(443, reply.getShort(20).toInt())
        assertEquals(40000, reply.getShort(22).toInt() and 0xFFFF)
        assertEquals(1001, reply.getInt(28))
        assertEquals(0x14, reply.get(33).toInt())
    }

    /** Adding up everything a correct checksum covers, including the checksum, gives all ones. */
    @Test fun checksumsAreCorrect() {
        val reply = ByteBuffer.wrap(TcpReset.refuse(packet(0x02), 40)!!)
        assertEquals(0xFFFF, fold(sum(reply, 0, 20)))
        assertEquals(0xFFFF, fold(sum(reply, 12, 40) + 6 + 20))
    }

    @Test fun ignoresEverythingElse() {
        assertNull(TcpReset.refuse(packet(0x10), 40)) // an acknowledgement
        assertNull(TcpReset.refuse(packet(0x04), 40)) // a reset
        assertNull(TcpReset.refuse(packet(0x02, protocol = 1), 40)) // a ping
        assertNull(TcpReset.refuse(packet(0x02), 30)) // cut short
    }
}
