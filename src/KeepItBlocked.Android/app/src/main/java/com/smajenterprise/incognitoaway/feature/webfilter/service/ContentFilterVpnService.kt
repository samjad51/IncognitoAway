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
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.core.network.DnsRequest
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The Basic web filter: a VPN that only carries DNS lookups, so it can block or answer them. */
class ContentFilterVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    @Volatile
    private var isRunning = false
    /** Closing this wakes the packet thread, which otherwise sleeps until the next DNS request. */
    private var wakeSignal: FileDescriptor? = null
    private var processingThread: Thread? = null
    private val prefs by lazy { AppPreferences(applicationContext) }
    private val upstream = UpstreamDns(protect = { protect(it) }, protectUdp = { protect(it) })

    override fun onCreate() {
        super.onCreate()
        instance = this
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
        if (prefs.webFilterNotificationShown) {
            startForeground(VpnNotificationHelper.NOTIFICATION_ID, VpnNotificationHelper.createNotification(this))
        } else {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    private fun establishVpn() {
        try {
            vpnInterface = Builder()
                .setSession("${AppConstants.APP_NAME} web filter")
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
            prefs.contentFilterTurnedOffOutside = false
            _running.value = true
            _connected.value = true
            alwaysOn(prefs) // remember it, even if the app is never opened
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
        if (turnedOffOutside) prefs.contentFilterTurnedOffOutside = true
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
        val packet = ByteArray(MAX_PACKET_SIZE)

        while (isRunning) {
            try {
                Os.poll(polls, -1)
                if (!isRunning || polls[1].revents.toInt() != 0) break
                val length = inputStream.read(packet)
                if (length <= 0) {
                    Thread.sleep(10)
                    continue
                }
                val request = DnsRequest.parse(packet, length)
                // TCP only gets here if it's for another DNS service, or encrypted DNS to this one.
                val reply = if (request != null) answer(request.query)?.let(request::reply) else TcpReset.refuse(packet, length)
                reply?.let(outputStream::write)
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

    /** The DNS response to [query], or null if the DNS filter couldn't be reached. */
    private fun answer(query: ByteArray): ByteArray? {
        val domain = DnsRewrite.name(query) ?: return forward(query)
        if (PublicDns.matches(domain)) {
            AppLog.d(TAG, "Blocked DNS service: $domain")
            return DnsRewrite.nameNotFound(query)
        }
        val safeSearch = prefs.forceSafeSearch
        if (BlockedSites.matches(domain, BlockHours.hostsNow(prefs)) || safeSearch && SafeSearch.mustBlock(domain)) {
            AppLog.d(TAG, "Blocked: $domain")
            return DnsRewrite.blocked(query)
        }
        val safeHost = (if (safeSearch) SafeSearch.safeHostFor(domain) else null)
            ?: if (prefs.restrictYouTube) SafeSearch.restrictedYouTubeHostFor(domain) else null
        // The DNS filter decides everything else, including adult sites.
        val answer = (if (safeHost != null) DnsRewrite.answerAs(query, safeHost, ::forward) else forward(query)) ?: return null
        // A site on the list only gets here outside its hours. A short answer makes them start on time.
        return if (BlockedSites.matches(domain, prefs.webFilterBlockedHosts)) DnsRewrite.capTtl(answer, MAX_TTL_OUTSIDE_HOURS) else answer
    }

    /** Allowed lookups go to the chosen DNS filter (the same one Strict uses), encrypted where possible. */
    private fun forward(query: ByteArray): ByteArray? = upstream.query(prefs.dnsFilterHost, query)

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
        fun alwaysOn(prefs: AppPreferences): AlwaysOnVpn {
            val live = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) connectedInstance()?.isAlwaysOn else null
            if (live != null && live != prefs.alwaysOnVpnLastKnown) prefs.alwaysOnVpnLastKnown = live
            return AlwaysOnVpn.of(live, prefs.alwaysOnVpnLastKnown)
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

        fun status(prefs: AppPreferences): WebFilterStatus = WebFilterStatus.of(
            wanted = prefs.contentFilterEnabled,
            vpnRunning = running.value,
            turnedOffOutside = prefs.contentFilterTurnedOffOutside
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
