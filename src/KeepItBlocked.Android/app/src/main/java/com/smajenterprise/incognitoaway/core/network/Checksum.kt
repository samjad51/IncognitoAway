package com.smajenterprise.incognitoaway.core.network

import java.nio.ByteBuffer

/** The checksum that IPv4 and TCP headers carry, of [length] bytes from [start]. [length] has to be even. [initial] is added to the sum. */
internal fun checksum(bytes: ByteBuffer, start: Int, length: Int, initial: Int = 0): Short {
    var sum = (start until start + length step 2).sumOf { bytes.getShort(it).toInt() and 0xFFFF } + initial
    while (sum shr 16 != 0) sum = (sum and 0xFFFF) + (sum shr 16)
    return sum.inv().toShort()
}
