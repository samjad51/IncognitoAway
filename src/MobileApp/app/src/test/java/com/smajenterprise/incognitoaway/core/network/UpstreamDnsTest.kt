package com.smajenterprise.incognitoaway.core.network

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class UpstreamDnsTest {
    @Test fun buildsStandardAQuery() {
        val q = UpstreamDns.buildQuery(0x1234, "example.com")
        // header: id, RD flag, 1 question, 0 other records
        assertArrayEquals(byteArrayOf(0x12, 0x34, 0x01, 0x00, 0, 1, 0, 0, 0, 0, 0, 0), q.copyOfRange(0, 12))
        // 7"example" 3"com" 0, type A, class IN
        val name = byteArrayOf(7) + "example".toByteArray() + byteArrayOf(3) + "com".toByteArray() + byteArrayOf(0)
        assertArrayEquals(name, q.copyOfRange(12, 12 + name.size))
        assertArrayEquals(byteArrayOf(0, 1, 0, 1), q.copyOfRange(12 + name.size, q.size))
        assertEquals(12 + name.size + 4, q.size)
    }
}
