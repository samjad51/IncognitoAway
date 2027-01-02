package com.smajenterprise.incognitoaway.feature.webfilter.service

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.network.DnsRewrite
import com.smajenterprise.incognitoaway.core.network.TcpReset
import com.smajenterprise.incognitoaway.core.network.UpstreamDns
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.blocklist.domain.BlockHours
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import com.smajenterprise.incognitoaway.feature.webfilter.domain.AlwaysOnVpn
import com.smajenterprise.incognitoaway.feature.webfilter.domain.BlockedSites
import com.smajenterprise.incognitoaway.feature.webfilter.domain.PublicDns
import com.smajenterprise.incognitoaway.feature.webfilter.domain.SafeSearch
import com.smajenterprise.incognitoaway.feature.webfilter.domain.WebFilterStatus
import java.io.FileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ContentFilterVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    @Volatile
    private var isRunning = false
    /** Closing this wakes the packet thread, which otherwise sleeps until the next DNS request. */
    private var wakeSignal: FileDescriptor? = null
    private var processingThread: Thread? = null
    private lateinit var prefConfig: AppPreferences
    private val upstream = UpstreamDns(protect = { protect(it) }, protectUdp = { protect(it) })

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefConfig = AppPreferences(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopFilter(turnedOffOutside = false) // only the app itself sends this
            return START_NOT_STICKY
        }

        // Android requires this for a service started in the background, even if the notification is then hidden.
        startForeground(VpnNotificationHelper.NOTIFICATION_ID, VpnNotificationHelper.createNotification(this))

        if (!isRunning) {
            establishVpn()
        }
        if (isRunning) updateNotification()

        return START_STICKY
    }

    /**
     * Shows or hides the notification, as chosen. Without it this is no longer a foreground service, but while the
     * VPN is up Android stays bound to it with foreground priority, so it isn't stopped in the background.
     */
    private fun updateNotification() {
        if (prefConfig.webFilterNotificationShown) {
            startForeground(VpnNotificationHelper.NOTIFICATION_ID, VpnNotificationHelper.createNotification(this))
        } else {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    private fun establishVpn() {
        try {
            vpnInterface = Builder()
                .setSession("Keep It Blocked web filter")
                .addAddress(VPN_ADDRESS, 32)
                .addRoute(VPN_DNS, 32) // only DNS packets enter the VPN, and traffic to other DNS services
                .apply { PublicDns.ADDRESSES.forEach { (address, prefix) -> addRoute(address, prefix) } }
                .addDnsServer(VPN_DNS)
                // Keep this app's own traffic out of the VPN, so it can reach the DNS filter (and resolve its hostname) directly.
                .apply { runCatching { addDisallowedApplication(packageName) } }
                .setBlocking(true)
                .establish()

            if (vpnInterface == null) {
                AppLog.d(TAG, "Failed to establish VPN interface")
                stopFilter(turnedOffOutside = false)
                return
            }

            val (wakeRead, wakeWrite) = Os.pipe()
            wakeSignal = wakeWrite
            isRunning = true
            val tun = vpnInterface!!.fileDescriptor
            processingThread = Thread { processPackets(tun, wakeRead) }
            processingThread?.start()
            prefConfig.contentFilterTurnedOffOutside = false
            _running.value = true
            _connected.value = true
            alwaysOn(prefConfig) // remember it, even if the app is never opened
            AppLog.d(TAG, "VPN established successfully")
        } catch (e: Exception) {
            AppLog.d(TAG, "Error establishing VPN: ${e.message}")
            stopFilter(turnedOffOutside = false)
        }
    }

    /**
     * Closes the VPN and stops the service. The interface has to be closed first: Android stays
     * bound to a VpnService while its interface is open, so stopSelf() alone leaves it running.
     */
    private fun stopFilter(turnedOffOutside: Boolean) {
        if (turnedOffOutside) prefConfig.contentFilterTurnedOffOutside = true
        closeVpn()
        stopSelf()
    }

    private fun closeVpn() {
        isRunning = false
        wakeSignal?.let { runCatching { Os.close(it) } }
        wakeSignal = null
        processingThread = null
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        _running.value = false
        _connected.value = false
    }

    private fun processPackets(tun: FileDescriptor, wakeRead: FileDescriptor) {
        val inputStream = FileInputStream(tun)
        val outputStream = FileOutputStream(tun)
        val polls = arrayOf(tun, wakeRead).map { descriptor ->
            StructPollfd().apply { fd = descriptor; events = OsConstants.POLLIN.toShort() }
        }.toTypedArray()
        val packet = ByteBuffer.allocate(MAX_PACKET_SIZE)

        while (isRunning) {
            try {
                Os.poll(polls, -1)
                if (!isRunning || polls[1].revents.toInt() != 0) break
                packet.clear()
                val length = inputStream.read(packet.array())
                if (length <= 0) {
                    Thread.sleep(10)
                    continue
                }
                packet.limit(length)

                val ipVersion = (packet.get(0).toInt() shr 4) and 0xF
                if (ipVersion != 4) continue // Only handle IPv4

                val protocol = packet.get(9).toInt() and 0xFF
                if (protocol != 17) { // Not UDP
                    // Only other DNS services' addresses, and encrypted DNS to this one, get here
                    TcpReset.refuse(packet.array(), length)?.let(outputStream::write)
                    continue
                }

                val ipHeaderLength = (packet.get(0).toInt() and 0xF) * 4
                val destPort = ((packet.get(ipHeaderLength + 2).toInt() and 0xFF) shl 8) or
                        (packet.get(ipHeaderLength + 3).toInt() and 0xFF)

                if (destPort != 53) continue // Not DNS

                val udpDataOffset = ipHeaderLength + 8
                val dnsData = ByteArray(length - udpDataOffset)
                System.arraycopy(packet.array(), udpDataOffset, dnsData, 0, dnsData.size)

                val domain = extractDomainFromDns(dnsData)
                val safeSearch = prefConfig.forceSafeSearch
                if (domain != null && PublicDns.matches(domain)) {
                    AppLog.d(TAG, "Blocked DNS service: $domain")
                    buildDnsResponsePacket(packet.array(), length, ipHeaderLength, DnsRewrite.nameNotFound(dnsData))?.let(outputStream::write)
                } else if (domain != null && (BlockedSites.matches(domain, BlockHours.hostsNow(prefConfig)) || safeSearch && SafeSearch.mustBlock(domain))) {
                    AppLog.d(TAG, "Blocked: $domain")
                    val response = buildBlockedDnsResponse(packet.array(), length, ipHeaderLength, dnsData)
                    if (response != null) {
                        outputStream.write(response)
                    }
                } else {
                    val safeHost = domain?.let {
                        (if (safeSearch) SafeSearch.safeHostFor(it) else null)
                            ?: if (prefConfig.restrictYouTube) SafeSearch.restrictedYouTubeHostFor(it) else null
                    }
                    // The DNS filter decides everything else, including adult sites
                    val answer = if (safeHost != null) DnsRewrite.answerAs(dnsData, safeHost, ::forwardDnsQuery)
                    else forwardDnsQuery(dnsData)
                    // A site on the list only gets here outside its hours. A short answer makes them start on time.
                    val response = if (answer != null && domain != null && BlockedSites.matches(domain, prefConfig.webFilterBlockedHosts))
                        DnsRewrite.capTtl(answer, MAX_TTL_OUTSIDE_HOURS) else answer
                    if (response != null) {
                        val fullResponse = buildDnsResponsePacket(packet.array(), length, ipHeaderLength, response)
                        if (fullResponse != null) {
                            outputStream.write(fullResponse)
                        }
                    }
                }
            } catch (e: InterruptedException) {
                break
            } catch (e: Exception) {
                if (isRunning) {
                    AppLog.d(TAG, "Error processing packet: ${e.message}")
                }
            }
        }

        runCatching { Os.close(wakeRead) }
    }

    /** Allowed lookups go to the chosen DNS filter (the same one Strict uses), encrypted where possible. */
    private fun forwardDnsQuery(dnsData: ByteArray): ByteArray? = upstream.query(prefConfig.dnsFilterHost, dnsData)

    private fun extractDomainFromDns(data: ByteArray): String? {
        try {
            if (data.size < 12) return null
            // Skip DNS header (12 bytes), parse question section
            var offset = 12
            val domainParts = mutableListOf<String>()

            while (offset < data.size) {
                val labelLength = data[offset].toInt() and 0xFF
                if (labelLength == 0) break
                if (offset + 1 + labelLength > data.size) return null

                domainParts.add(String(data, offset + 1, labelLength))
                offset += 1 + labelLength
            }

            return if (domainParts.isNotEmpty()) domainParts.joinToString(".").lowercase() else null
        } catch (e: Exception) {
            return null
        }
    }

    private fun buildBlockedDnsResponse(originalPacket: ByteArray, length: Int, ipHeaderLength: Int, dnsQuery: ByteArray): ByteArray? {
        try {
            // Build DNS response with 0.0.0.0
            val dnsResponse = dnsQuery.copyOf()
            // Set QR bit (response), keep ID
            dnsResponse[2] = (dnsResponse[2].toInt() or 0x80).toByte() // QR = 1
            dnsResponse[3] = (dnsResponse[3].toInt() and 0xF0.toByte().toInt() or 0x00).toByte() // RCODE = 0

            // Set answer count to 1
            dnsResponse[6] = 0
            dnsResponse[7] = 1

            // Find end of question section
            var qOffset = 12
            while (qOffset < dnsResponse.size && dnsResponse[qOffset].toInt() != 0) {
                qOffset += 1 + (dnsResponse[qOffset].toInt() and 0xFF)
            }
            qOffset += 5 // null byte + QTYPE(2) + QCLASS(2)

            // Append answer: pointer to name, type A, class IN, TTL 60, RDLENGTH 4, 0.0.0.0
            val answer = byteArrayOf(
                0xC0.toByte(), 0x0C, // Pointer to domain name
                0x00, 0x01,         // Type A
                0x00, 0x01,         // Class IN
                0x00, 0x00, 0x00, 0x3C, // TTL 60
                0x00, 0x04,         // RDLENGTH 4
                0x00, 0x00, 0x00, 0x00  // 0.0.0.0
            )

            val fullDns = ByteArray(qOffset + answer.size)
            System.arraycopy(dnsResponse, 0, fullDns, 0, qOffset)
            System.arraycopy(answer, 0, fullDns, qOffset, answer.size)

            return buildDnsResponsePacket(originalPacket, length, ipHeaderLength, fullDns)
        } catch (e: Exception) {
            AppLog.d(TAG, "Error building blocked response: ${e.message}")
            return null
        }
    }

    private fun buildDnsResponsePacket(originalPacket: ByteArray, originalLength: Int, ipHeaderLength: Int, dnsResponse: ByteArray): ByteArray? {
        try {
            val udpLength = 8 + dnsResponse.size
            val totalLength = ipHeaderLength + udpLength
            val response = ByteArray(totalLength)

            // Copy IP header
            System.arraycopy(originalPacket, 0, response, 0, ipHeaderLength)

            // Swap source and destination IP
            System.arraycopy(originalPacket, 16, response, 12, 4) // dest -> src
            System.arraycopy(originalPacket, 12, response, 16, 4) // src -> dest

            // Update total length
            response[2] = ((totalLength shr 8) and 0xFF).toByte()
            response[3] = (totalLength and 0xFF).toByte()

            // Clear IP checksum and recalculate
            response[10] = 0
            response[11] = 0
            val ipChecksum = calculateChecksum(response, 0, ipHeaderLength)
            response[10] = ((ipChecksum shr 8) and 0xFF).toByte()
            response[11] = (ipChecksum and 0xFF).toByte()

            // Swap source and destination port
            response[ipHeaderLength] = originalPacket[ipHeaderLength + 2]
            response[ipHeaderLength + 1] = originalPacket[ipHeaderLength + 3]
            response[ipHeaderLength + 2] = originalPacket[ipHeaderLength]
            response[ipHeaderLength + 3] = originalPacket[ipHeaderLength + 1]

            // UDP length
            response[ipHeaderLength + 4] = ((udpLength shr 8) and 0xFF).toByte()
            response[ipHeaderLength + 5] = (udpLength and 0xFF).toByte()

            // Zero UDP checksum (optional for IPv4)
            response[ipHeaderLength + 6] = 0
            response[ipHeaderLength + 7] = 0

            // Copy DNS response data
            System.arraycopy(dnsResponse, 0, response, ipHeaderLength + 8, dnsResponse.size)

            return response
        } catch (e: Exception) {
            AppLog.d(TAG, "Error building response packet: ${e.message}")
            return null
        }
    }

    private fun calculateChecksum(data: ByteArray, offset: Int, length: Int): Int {
        var sum = 0
        var i = offset
        while (i < offset + length - 1) {
            sum += ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            i += 2
        }
        if (length % 2 != 0) {
            sum += (data[offset + length - 1].toInt() and 0xFF) shl 8
        }
        while (sum shr 16 != 0) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        return sum.inv() and 0xFFFF
    }

    /** Android calls this when the VPN is disconnected in Settings or another VPN app takes over. */
    override fun onRevoke() {
        stopFilter(turnedOffOutside = true)
        HealthAlerts.alertNow(this, ProtectionProblem.Kind.WEB_FILTER_STOPPED)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        closeVpn()
        Thread { upstream.close() }.start()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        HealthCheckWorker.runSoon(this)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ContentFilterVPN"
        const val ACTION_STOP = "com.smajenterprise.incognitoaway.STOP_VPN"
        private const val VPN_ADDRESS = "10.0.0.2"
        private const val VPN_DNS = "10.0.0.1"
        private const val MAX_TTL_OUTSIDE_HOURS = 30
        private const val MAX_PACKET_SIZE = 32767

        @Volatile
        private var instance: ContentFilterVpnService? = null

        /**
         * Whether the user has set this app as Android's Always-on VPN, so Android starts the filter
         * after a restart and brings it back if it stops. Android only answers while the VPN is
         * connected (and only from Android 10), so the last answer is remembered for when it isn't.
         */
        fun alwaysOn(prefConfig: AppPreferences): AlwaysOnVpn {
            val live = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) connectedInstance()?.isAlwaysOn else null
            if (live != null && live != prefConfig.alwaysOnVpnLastKnown) prefConfig.alwaysOnVpnLastKnown = live
            return AlwaysOnVpn.of(live, prefConfig.alwaysOnVpnLastKnown)
        }

        /** Whether "Block connections without VPN" is on. It cuts off the internet, because this VPN only carries DNS. */
        fun isLockdown(): Boolean? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) connectedInstance()?.isLockdownEnabled else null

        /** Applies a change to the notification settings. Call from a screen: Android may refuse it from the background. */
        fun refreshNotification() {
            connectedInstance()?.updateNotification()
        }

        private fun connectedInstance() = instance?.takeIf { connected.value }

        private val _connected = MutableStateFlow(false)
        /** Whether the VPN is actually up. [running] is already true while it's still connecting. */
        val connected: StateFlow<Boolean> = _connected.asStateFlow()

        private val _running = MutableStateFlow(false)
        /** Whether the filter is up (or coming up). Starts false whenever the app's process restarts. */
        val running: StateFlow<Boolean> = _running.asStateFlow()

        fun status(prefConfig: AppPreferences): WebFilterStatus = WebFilterStatus.of(
            wanted = prefConfig.contentFilterEnabled,
            vpnRunning = running.value,
            turnedOffOutside = prefConfig.contentFilterTurnedOffOutside
        )

        fun start(context: Context) {
            _running.value = true // corrected by the service if it can't connect
            ContextCompat.startForegroundService(context, Intent(context, ContentFilterVpnService::class.java))
        }

        /** Clear contentFilterEnabled first, so this counts as switched off in the app. */
        fun stop(context: Context) {
            try {
                context.startService(Intent(context, ContentFilterVpnService::class.java).apply { action = ACTION_STOP })
            } catch (e: Exception) {
                AppLog.d(TAG, "Could not stop VPN service: ${e.message}")
            }
        }
    }
}
