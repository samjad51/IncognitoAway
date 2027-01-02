package com.smajenterprise.incognitoaway.core.network

import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.model.DnsProvider
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.random.Random

/**
 * Sends DNS queries to the chosen DNS filter, the same one Strict locks Private DNS to.
 *
 * Uses DNS-over-TLS (port 853) over one reused connection, so lookups are encrypted. For the preset
 * providers it falls back to their plain DNS addresses if TLS can't be reached (some networks block 853).
 * A custom server has no plain fallback: if it can't be reached the lookup fails, rather than going unfiltered.
 *
 * [protect] keeps sockets out of the VPN; the caller's app must also be excluded from the VPN so the
 * filter's own hostname can be resolved.
 */
class UpstreamDns(private val protect: (Socket) -> Boolean = { true }, private val protectUdp: (DatagramSocket) -> Boolean = { true }) {
    private var connectedHost: String? = null
    private var socket: SSLSocket? = null
    private var input: DataInputStream? = null
    private var output: DataOutputStream? = null

    /** Returns the raw DNS response for [message], or null if the filter couldn't be reached. */
    @Synchronized
    fun query(host: String, message: ByteArray, allowPlainFallback: Boolean = true): ByteArray? {
        repeat(2) { attempt ->
            try {
                connect(host)
                output!!.writeShort(message.size)
                output!!.write(message)
                output!!.flush()
                val length = input!!.readUnsignedShort()
                return ByteArray(length).also { input!!.readFully(it) }
            } catch (e: Exception) {
                // The server may have closed an idle connection: reconnect once.
                AppLog.d(TAG, "DoT to $host failed (attempt ${attempt + 1}): ${e.message}")
                close()
            }
        }
        if (!allowPlainFallback) return null
        return DnsProvider.forHost(host).plainAddresses.firstNotNullOfOrNull { plainQuery(it, message) }
    }

    @Synchronized
    fun close() {
        runCatching { socket?.close() }
        socket = null
        input = null
        output = null
        connectedHost = null
    }

    private fun connect(host: String) {
        if (socket?.isConnected == true && !socket!!.isClosed && connectedHost == host) return
        close()
        val addresses = (runCatching { InetAddress.getAllByName(host).toList() }.getOrDefault(emptyList()) +
                DnsProvider.forHost(host).plainAddresses.map { InetAddress.getByName(it) }).distinct()
        var lastError: Exception = IllegalStateException("No address for $host")
        for (address in addresses) {
            try {
                val raw = Socket()
                protect(raw)
                raw.connect(InetSocketAddress(address, DOT_PORT), TIMEOUT_MS)
                raw.soTimeout = TIMEOUT_MS
                val tls = (SSLSocketFactory.getDefault() as SSLSocketFactory)
                    .createSocket(raw, host, DOT_PORT, true) as SSLSocket
                tls.startHandshake()
                if (!HttpsURLConnection.getDefaultHostnameVerifier().verify(host, tls.session)) {
                    tls.close()
                    throw SecurityException("Certificate doesn't match $host")
                }
                socket = tls
                input = DataInputStream(tls.inputStream)
                output = DataOutputStream(tls.outputStream.buffered())
                connectedHost = host
                return
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError
    }

    private fun plainQuery(address: String, message: ByteArray): ByteArray? = try {
        DatagramSocket().use { udp ->
            protectUdp(udp)
            udp.soTimeout = TIMEOUT_MS
            udp.send(DatagramPacket(message, message.size, InetAddress.getByName(address), 53))
            val buffer = ByteArray(4096)
            val response = DatagramPacket(buffer, buffer.size)
            udp.receive(response)
            buffer.copyOf(response.length)
        }
    } catch (e: Exception) {
        AppLog.d(TAG, "Plain DNS to $address failed: ${e.message}")
        null
    }

    companion object {
        private const val TAG = "UpstreamDns"
        private const val DOT_PORT = 853
        private const val TIMEOUT_MS = 4000

        /**
         * Checks [host] answers DNS-over-TLS by looking up example.com. Blocks: call off the main thread.
         * Used before saving a custom filter when Android's own Private DNS check isn't available (Basic).
         */
        fun test(host: String): Boolean {
            val client = UpstreamDns()
            return try {
                val id = Random.nextInt(0, 0xFFFF)
                val response = client.query(host, buildQuery(id, "example.com"), allowPlainFallback = false) ?: return false
                response.size >= 12 &&
                        ((response[0].toInt() and 0xFF) shl 8 or (response[1].toInt() and 0xFF)) == id &&
                        (response[2].toInt() and 0x80) != 0 // QR bit: it's a response
            } finally {
                client.close()
            }
        }

        /** A minimal DNS query, for an A record unless [type] says otherwise. */
        fun buildQuery(id: Int, name: String, type: Int = DnsRewrite.TYPE_A): ByteArray {
            val out = ByteArrayOutputStream()
            out.write(id shr 8); out.write(id and 0xFF)
            out.write(0x01); out.write(0x00) // recursion desired
            out.write(0); out.write(1)       // 1 question
            repeat(6) { out.write(0) }       // no answer/authority/additional records
            name.split('.').forEach { label ->
                out.write(label.length)
                out.write(label.toByteArray(Charsets.US_ASCII))
            }
            out.write(0)
            out.write(type shr 8); out.write(type and 0xFF)
            out.write(0); out.write(1) // class IN
            return out.toByteArray()
        }
    }
}
