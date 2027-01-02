package com.smajenterprise.incognitoaway.core.network

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.util.Locale

/** Answers DNS queries on the phone: with the addresses of another name, or by blocking it. */
object DnsRewrite {
    const val TYPE_A = 1
    const val TYPE_AAAA = 28
    private const val HEADER = 12
    private const val NAME_NOT_FOUND = 3
    /** Short, so turning the setting on or off takes effect within a few minutes. */
    private const val MAX_TTL = 300L
    private const val BLOCKED_TTL = 60L

    /**
     * The reply to [query] as if its name were [otherHost]. [lookup] sends a query and returns the raw response.
     * Returns null if the lookup failed, so the name isn't resolved at all rather than going to its normal server.
     */
    fun answerAs(query: ByteArray, otherHost: String, lookup: (ByteArray) -> ByteArray?): ByteArray? {
        val questionEnd = questionEnd(query)
        val type = type(query, questionEnd)
        // Other types (such as HTTPS) can carry the normal server's address, so they get an empty answer.
        if (type != TYPE_A && type != TYPE_AAAA) return reply(query, questionEnd, type, 0, emptyList(), 0)

        val id = ByteBuffer.wrap(query).short.toInt() and 0xFFFF
        val response = lookup(UpstreamDns.buildQuery(id, otherHost, type)) ?: return null
        val rcode = response[3].toInt() and 0x0F
        val records = addresses(response, type)
        return reply(query, questionEnd, type, rcode, records.map { it.second }, records.minOfOrNull { it.first } ?: 0)
    }

    /** [response] with every answer kept for at most [seconds], so that a change to what's blocked soon takes effect. */
    fun capTtl(response: ByteArray, seconds: Int): ByteArray {
        val capped = ByteBuffer.wrap(response.copyOf())
        var pos = HEADER
        repeat(capped.getShort(4).toInt() and 0xFFFF) { pos = skipName(response, pos) + 4 }
        repeat(capped.getShort(6).toInt() and 0xFFFF) {
            pos = skipName(response, pos)
            if ((capped.getInt(pos + 4).toLong() and 0xFFFFFFFFL) > seconds) capped.putInt(pos + 4, seconds)
            pos += 10 + (capped.getShort(pos + 8).toInt() and 0xFFFF)
        }
        return capped.array()
    }

    /** The reply to [query] that gives an address nothing answers at. Kept for [BLOCKED_TTL] seconds. */
    fun blocked(query: ByteArray): ByteArray {
        val questionEnd = questionEnd(query)
        val type = type(query, questionEnd)
        val addresses = when (type) {
            TYPE_A -> listOf(ByteArray(4))
            TYPE_AAAA -> listOf(ByteArray(16))
            else -> emptyList()
        }
        return reply(query, questionEnd, type, 0, addresses, BLOCKED_TTL)
    }

    /** The name [query] asks about, in lower case, or null if it can't be read. */
    fun name(query: ByteArray): String? = runCatching {
        var pos = HEADER
        buildList {
            while (query[pos].toInt() != 0) {
                val length = query[pos].toInt() and 0xFF
                add(String(query, pos + 1, length))
                pos += 1 + length
            }
        }.joinToString(".").lowercase(Locale.ROOT).ifEmpty { null }
    }.getOrNull()

    /** The reply to [query] that says its name doesn't exist. */
    fun nameNotFound(query: ByteArray): ByteArray = reply(query, questionEnd(query), 0, NAME_NOT_FOUND, emptyList(), 0)

    /** The (TTL, address) of every record of [type] in [response]. */
    private fun addresses(response: ByteArray, type: Int): List<Pair<Long, ByteArray>> {
        val b = ByteBuffer.wrap(response)
        val questions = b.getShort(4).toInt() and 0xFFFF
        val answers = b.getShort(6).toInt() and 0xFFFF
        var pos = HEADER
        repeat(questions) { pos = skipName(response, pos) + 4 }
        return buildList {
            repeat(answers) {
                pos = skipName(response, pos)
                val recordType = b.getShort(pos).toInt() and 0xFFFF
                val ttl = b.getInt(pos + 4).toLong() and 0xFFFFFFFFL
                val length = b.getShort(pos + 8).toInt() and 0xFFFF
                pos += 10
                if (recordType == type) add(ttl to response.copyOfRange(pos, pos + length))
                pos += length
            }
        }
    }

    private fun reply(query: ByteArray, questionEnd: Int, type: Int, rcode: Int, addresses: List<ByteArray>, ttl: Long): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).run {
            write(query, 0, 2)           // id
            writeByte(0x80 or (query[2].toInt() and 0x01)) // response, and whether recursion was asked for
            writeByte(0x80 or rcode)     // recursion available
            writeShort(1)                // questions
            writeShort(addresses.size)
            writeInt(0)                  // authority and additional records
            write(query, HEADER, questionEnd - HEADER)
            addresses.forEach {
                writeShort(0xC000 or HEADER) // the name in the question
                writeShort(type)
                writeShort(1)            // class IN
                writeInt(ttl.coerceAtMost(MAX_TTL).toInt())
                writeShort(it.size)
                write(it)
            }
        }
        return bytes.toByteArray()
    }

    private fun type(query: ByteArray, questionEnd: Int) = ByteBuffer.wrap(query).getShort(questionEnd - 4).toInt() and 0xFFFF

    private fun questionEnd(query: ByteArray) = skipName(query, HEADER) + 4

    /** The position after the name at [start], which may end in a pointer to an earlier name. */
    private fun skipName(message: ByteArray, start: Int): Int {
        var pos = start
        while (true) {
            val length = message[pos].toInt() and 0xFF
            when {
                length == 0 -> return pos + 1
                length >= 0xC0 -> return pos + 2
                else -> pos += 1 + length
            }
        }
    }
}
