package com.smajenterprise.incognitoaway.core.network

import java.nio.ByteBuffer

/** A DNS query sent in an IPv4 UDP packet. */
class DnsRequest private constructor(private val header: ByteArray, private val ipHeaderLength: Int, val query: ByteArray) {
    /** The packet that answers this one with the DNS message [response]. */
    fun reply(response: ByteArray): ByteArray {
        val request = ByteBuffer.wrap(header)
        val reply = ByteBuffer.allocate(header.size + response.size)
        reply.put(header).put(response)

        reply.putShort(2, reply.capacity().toShort())
        reply.putInt(12, request.getInt(16)) // from the address it was sent to
        reply.putInt(16, request.getInt(12))
        reply.putShort(10, 0)
        reply.putShort(10, checksum(reply, 0, ipHeaderLength))

        reply.putShort(ipHeaderLength, request.getShort(ipHeaderLength + 2))
        reply.putShort(ipHeaderLength + 2, request.getShort(ipHeaderLength))
        reply.putShort(ipHeaderLength + 4, (UDP_HEADER + response.size).toShort())
        reply.putShort(ipHeaderLength + 6, 0) // IPv4 doesn't need a UDP checksum
        return reply.array()
    }

    companion object {
        private const val MIN_IP_HEADER = 20
        private const val UDP_HEADER = 8
        private const val DNS_HEADER = 12
        private const val UDP = 17
        private const val DNS_PORT = 53

        /** Null if the first [length] bytes of [packet] are anything else. */
        fun parse(packet: ByteArray, length: Int): DnsRequest? {
            if (length < MIN_IP_HEADER || (packet[0].toInt() shr 4) and 0xF != 4 || packet[9].toInt() != UDP) return null
            val ipHeaderLength = (packet[0].toInt() and 0xF) * 4
            val queryStart = ipHeaderLength + UDP_HEADER
            if (ipHeaderLength < MIN_IP_HEADER || length < queryStart + DNS_HEADER) return null
            if (ByteBuffer.wrap(packet).getShort(ipHeaderLength + 2).toInt() != DNS_PORT) return null
            return DnsRequest(packet.copyOf(queryStart), ipHeaderLength, packet.copyOfRange(queryStart, length))
        }
    }
}
