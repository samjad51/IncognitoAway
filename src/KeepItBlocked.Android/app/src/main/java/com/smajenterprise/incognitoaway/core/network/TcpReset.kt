package com.smajenterprise.incognitoaway.core.network

import java.nio.ByteBuffer

/** Refuses TCP connections, so an app finds out straight away instead of waiting for a reply. */
object TcpReset {
    private const val IP_HEADER = 20
    private const val TCP_HEADER = 20
    private const val TCP = 6
    private const val SYN = 0x02
    private const val RST_ACK = 0x14
    private const val SYN_MASK = 0x12

    /** The IPv4 packet that refuses the connection [packet] asks for, or null if it isn't asking for one. */
    fun refuse(packet: ByteArray, length: Int): ByteArray? {
        if (length < IP_HEADER) return null
        val tcp = (packet[0].toInt() and 0xF) * 4
        if (packet[9].toInt() != TCP || length < tcp + TCP_HEADER) return null
        if (packet[tcp + 13].toInt() and SYN_MASK != SYN) return null

        val request = ByteBuffer.wrap(packet)
        val reply = ByteBuffer.allocate(IP_HEADER + TCP_HEADER)
        reply.put(0, 0x45.toByte()) // IPv4, 20-byte header
        reply.putShort(2, reply.capacity().toShort())
        reply.put(8, 64.toByte()) // time to live
        reply.put(9, TCP.toByte())
        reply.putInt(12, request.getInt(16)) // from the address it was sent to
        reply.putInt(16, request.getInt(12))
        reply.putShort(10, checksum(reply, 0, IP_HEADER, 0))

        reply.putShort(IP_HEADER, request.getShort(tcp + 2))
        reply.putShort(IP_HEADER + 2, request.getShort(tcp))
        reply.putInt(IP_HEADER + 8, request.getInt(tcp + 4) + 1) // acknowledges the request
        reply.put(IP_HEADER + 12, 0x50.toByte()) // 20-byte header
        reply.put(IP_HEADER + 13, RST_ACK.toByte())
        // The checksum also covers the addresses, protocol and length.
        val pseudoHeader = (12 until 20 step 2).sumOf { reply.getShort(it).toInt() and 0xFFFF } + TCP + TCP_HEADER
        reply.putShort(IP_HEADER + 16, checksum(reply, IP_HEADER, TCP_HEADER, pseudoHeader))
        return reply.array()
    }

    private fun checksum(bytes: ByteBuffer, start: Int, length: Int, initial: Int): Short {
        var sum = (start until start + length step 2).sumOf { bytes.getShort(it).toInt() and 0xFFFF } + initial
        while (sum shr 16 != 0) sum = (sum and 0xFFFF) + (sum shr 16)
        return sum.inv().toShort()
    }
}
