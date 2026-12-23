package com.example.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkInfo
import android.net.NetworkRequest
import android.net.wifi.SupplicantState
import android.net.wifi.WifiManager
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.example.settings.AppSettings
import com.example.settings.AppSettingsStore
import com.example.settings.PingTarget
import com.example.ui.ConnectionVisualState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean

data class LiveMonitorSnapshot(
    val visualState: ConnectionVisualState = ConnectionVisualState.OFFLINE,
    val outerProgress: Float = 0f,
    val litSegments: Set<Int> = emptySet(),
    val instantOff: Boolean = false,
    val onlinePulseEnabled: Boolean = false,
    val wifiSpeedMbps: Int = 0,
    val lastPingLatencyMs: Long? = null,
    val lastPingDetail: String = "",
    val recentPingHistory: List<Long?> = emptyList(),
    val wifiDetails: WifiRadioDetails = WifiRadioDetails(),
    val totalPingsSent: Int = 0,
    val successfulPings: Int = 0,
    val peakWifiMbps: Int = 0,
    val onlineSinceEpochMs: Long? = null
)

class ServerMonitorRepository(
    context: Context,
    private val settingsFlow: StateFlow<AppSettings> = AppSettingsStore.getInstance(context).settings,
    private val pinger: GooglePinger = DefaultGooglePinger()
) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val started = AtomicBoolean(false)
    private val evalMutex = Mutex()
    private val stateLock = Any()

    private val _liveState = MutableStateFlow(
        if (settingsFlow.value.serviceStopped) {
            stoppedSnapshot()
        } else {
            LiveMonitorSnapshot()
        }
    )
    val liveState: StateFlow<LiveMonitorSnapshot> = _liveState.asStateFlow()

    @Volatile
    private var activeWifiNetwork: Network? = null

    @Volatile
    private var isWifiAssociating: Boolean = false

    private var monitorLoopJob: Job? = null
    private var immediateEvalJob: Job? = null
    private var animationJob: Job? = null
    private var stateGeneration: Long = 0L

    private fun isMonitoringActive(): Boolean =
        started.get() && !settingsFlow.value.serviceStopped

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (!isMonitoringActive()) return
            activeWifiNetwork = network
            isWifiAssociating = false
            triggerEvaluation(showConnectingIfOffline = true)
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            if (!isMonitoringActive()) return
            activeWifiNetwork = network
            if (_liveState.value.visualState != ConnectionVisualState.ONLINE &&
                linkProperties.dnsServers.isNotEmpty()
            ) {
                triggerEvaluation(showConnectingIfOffline = false)
            }
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            if (!isMonitoringActive()) return
            activeWifiNetwork = network
            val current = _liveState.value
            val hasValidated =
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

            if (current.visualState == ConnectionVisualState.ONLINE) {
                val speed = WifiSpeedUtils.readWifiLinkSpeedMbps(
                    appContext,
                    connectivityManager,
                    network
                )
                if (speed > 0 && speed != current.wifiSpeedMbps) {
                    var updated = false
                    synchronized(stateLock) {
                        if (isMonitoringActive() &&
                            _liveState.value.visualState == ConnectionVisualState.ONLINE
                        ) {
                            _liveState.update {
                                it.copy(
                                    wifiSpeedMbps = speed,
                                    litSegments = WifiSpeedUtils.wifiMbpsToSignalArcs(speed)
                                )
                            }
                            updated = true
                        }
                    }
                    if (updated) {
                        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
                    }
                }
            } else if (hasValidated) {
                isWifiAssociating = false
                triggerEvaluation(showConnectingIfOffline = false)
            } else if (current.visualState == ConnectionVisualState.OFFLINE) {
                enterConnectingState()
            }
        }

        override fun onLost(network: Network) {
            if (!isMonitoringActive()) return
            if (activeWifiNetwork == network) {
                activeWifiNetwork = findExistingWifiNetwork()
            }
            if (activeWifiNetwork == null && !isWifiAssociating) {
                enterOfflineState(shouldFlashDisconnect = true, detail = "Wi-Fi disconnected")
            } else {
                triggerEvaluation(showConnectingIfOffline = false)
            }
        }
    }

    private val wifiBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!isMonitoringActive()) return
            when (intent?.action) {
                WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                    val wifiState = intent.getIntExtra(
                        WifiManager.EXTRA_WIFI_STATE,
                        WifiManager.WIFI_STATE_UNKNOWN
                    )
                    when (wifiState) {
                        WifiManager.WIFI_STATE_ENABLING -> {
                            isWifiAssociating = true
                            enterConnectingState()
                        }

                        WifiManager.WIFI_STATE_ENABLED -> {
                            triggerEvaluation(showConnectingIfOffline = true)
                        }

                        WifiManager.WIFI_STATE_DISABLING,
                        WifiManager.WIFI_STATE_DISABLED -> {
                            isWifiAssociating = false
                            activeWifiNetwork = null
                            enterOfflineState(shouldFlashDisconnect = true, detail = "Wi-Fi is off")
                        }
                    }
                }

                WifiManager.NETWORK_STATE_CHANGED_ACTION -> {
                    @Suppress("DEPRECATION")
                    val info = IntentCompat.getParcelableExtra(
                        intent,
                        WifiManager.EXTRA_NETWORK_INFO,
                        NetworkInfo::class.java
                    )
                    @Suppress("DEPRECATION")
                    val detailed = info?.detailedState
                    val connectingStates = setOf(
                        NetworkInfo.DetailedState.CONNECTING,
                        NetworkInfo.DetailedState.AUTHENTICATING,
                        NetworkInfo.DetailedState.OBTAINING_IPADDR,
                        NetworkInfo.DetailedState.VERIFYING_POOR_LINK,
                        NetworkInfo.DetailedState.CAPTIVE_PORTAL_CHECK
                    )
                    if (detailed in connectingStates) {
                        isWifiAssociating = true
                        enterConnectingState()
                    } else if (detailed == NetworkInfo.DetailedState.CONNECTED) {
                        isWifiAssociating = false
                        if (activeWifiNetwork == null) {
                            activeWifiNetwork = findExistingWifiNetwork()
                        }
                        triggerEvaluation(showConnectingIfOffline = true)
                    } else if (detailed == NetworkInfo.DetailedState.DISCONNECTED) {
                        isWifiAssociating = false
                        if (findExistingWifiNetwork() == null) {
                            activeWifiNetwork = null
                            enterOfflineState(shouldFlashDisconnect = true, detail = "Wi-Fi disconnected")
                        }
                    }
                }

                WifiManager.SUPPLICANT_STATE_CHANGED_ACTION -> {
                    val state = IntentCompat.getParcelableExtra(
                        intent,
                        WifiManager.EXTRA_NEW_STATE,
                        SupplicantState::class.java
                    )
                    when (state) {
                        SupplicantState.ASSOCIATING,
                        SupplicantState.ASSOCIATED,
                        SupplicantState.FOUR_WAY_HANDSHAKE,
                        SupplicantState.GROUP_HANDSHAKE -> {
                            isWifiAssociating = true
                            enterConnectingState()
                        }

                        SupplicantState.COMPLETED -> {
                            isWifiAssociating = false
                            triggerEvaluation(showConnectingIfOffline = true)
                        }

                        SupplicantState.DISCONNECTED,
                        SupplicantState.INACTIVE,
                        SupplicantState.INTERFACE_DISABLED -> {
                            isWifiAssociating = false
                            if (findExistingWifiNetwork() == null) {
                                activeWifiNetwork = null
                                enterOfflineState(shouldFlashDisconnect = false, detail = "Wi-Fi disconnected")
                            }
                        }

                        else -> Unit
                    }
                }
            }
        }
    }

    fun startMonitoring() {
        if (!started.compareAndSet(false, true)) {
            refreshNow()
            return
        }

        activeWifiNetwork = findExistingWifiNetwork()

        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        connectivityManager.registerNetworkCallback(request, wifiCallback)

        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(WifiManager.SUPPLICANT_STATE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(
            appContext,
            wifiBroadcastReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        monitorLoopJob = scope.launch {
            settingsFlow.collectLatest { settings ->
                if (settings.serviceStopped) {
                    markStopped()
                    return@collectLatest
                }
                evaluateConnection(showConnectingIfOffline = activeWifiNetwork != null)
                val pollDelayMs = settings.pingIntervalSeconds.coerceIn(1, 120) * 1000L
                while (isActive && isMonitoringActive()) {
                    delay(pollDelayMs)
                    evaluateConnection(showConnectingIfOffline = false)
                }
            }
        }
    }

    fun stopMonitoring(markAsStopped: Boolean = false) {
        val wasStarted = started.compareAndSet(true, false)
        if (wasStarted) {
            monitorLoopJob?.cancel()
            immediateEvalJob?.cancel()
            synchronized(stateLock) {
                stateGeneration++
                animationJob?.cancel()
                animationJob = null
            }
            runCatching { connectivityManager.unregisterNetworkCallback(wifiCallback) }
            runCatching { appContext.unregisterReceiver(wifiBroadcastReceiver) }
        }
        if (markAsStopped) {
            markStopped()
        }
    }

    fun markStopped() {
        synchronized(stateLock) {
            animationJob?.cancel()
            animationJob = null
            stateGeneration++
            isWifiAssociating = false
            _liveState.value = stoppedSnapshot()
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
    }

    fun refreshNow() {
        if (!started.get()) {
            startMonitoring()
            return
        }
        triggerEvaluation(showConnectingIfOffline = true)
    }

    fun resetSessionStats() {
        synchronized(stateLock) {
            _liveState.update { current ->
                current.copy(
                    recentPingHistory = emptyList(),
                    totalPingsSent = 0,
                    successfulPings = 0,
                    peakWifiMbps = if (current.visualState == ConnectionVisualState.ONLINE) current.wifiSpeedMbps else 0,
                    onlineSinceEpochMs = if (current.visualState == ConnectionVisualState.ONLINE) System.currentTimeMillis() else null
                )
            }
        }
    }

    suspend fun probeAllEndpoints(): List<Pair<PingTarget, PingResult>> = coroutineScope {
        val settings = settingsFlow.value
        val wifiNetwork = activeWifiNetwork ?: findExistingWifiNetwork()
        val vpnFallback = if (settings.allowVpnFallback) findVpnFallbackIfWifiActive() else null
        PingTarget.entries.map { target ->
            async {
                val res = pinger.pingGoogle(
                    wifiNetwork = wifiNetwork,
                    vpnFallbackNetwork = vpnFallback,
                    target = target,
                    timeoutMs = settings.pingTimeoutMs
                )
                target to res
            }
        }.awaitAll()
    }

    suspend fun benchmarkDnsResolvers(): List<DnsResolverResult> = coroutineScope {
        val settings = settingsFlow.value
        val wifiNetwork = activeWifiNetwork ?: findExistingWifiNetwork()
        val vpnFallback = if (settings.allowVpnFallback) findVpnFallbackIfWifiActive() else null
        val dnsPinger = DefaultGooglePinger()
        val resolvers = listOf(
            "Google DNS" to "8.8.8.8",
            "Cloudflare" to "1.1.1.1",
            "Quad9" to "9.9.9.9"
        )
        resolvers.map { (name, ip) ->
            async {
                val latency = dnsPinger.measureDnsTcpLatencyMs(
                    wifiNetwork = wifiNetwork,
                    vpnFallbackNetwork = vpnFallback,
                    ip = ip,
                    timeoutMs = settings.pingTimeoutMs.coerceAtMost(3500)
                )
                DnsResolverResult(name = name, address = ip, latencyMs = latency)
            }
        }.awaitAll()
    }

    suspend fun runJitterBurstTest(): JitterBurstReport {
        val settings = settingsFlow.value
        val wifiNetwork = activeWifiNetwork ?: findExistingWifiNetwork()
        val vpnFallback = if (settings.allowVpnFallback) findVpnFallbackIfWifiActive() else null
        val samples = ArrayList<Long?>(5)
        repeat(5) { idx ->
            val res = pinger.pingGoogle(
                wifiNetwork = wifiNetwork,
                vpnFallbackNetwork = vpnFallback,
                target = settings.pingTarget,
                timeoutMs = settings.pingTimeoutMs
            )
            samples.add(if (res.ok) res.latencyMs else null)
            if (idx < 4) delay(120L)
        }
        val valid = samples.filterNotNull()
        val minMs = valid.minOrNull()
        val maxMs = valid.maxOrNull()
        val avgMs = if (valid.isNotEmpty()) valid.sum() / valid.size else null
        val jitterMs = if (valid.size >= 2) {
            var diffs = 0L
            for (i in 1 until valid.size) {
                diffs += kotlin.math.abs(valid[i] - valid[i - 1])
            }
            diffs / (valid.size - 1)
        } else {
            null
        }
        val lost = samples.count { it == null }
        val lossPct = (lost * 100) / samples.size.coerceAtLeast(1)
        return JitterBurstReport(
            samplesMs = samples,
            minMs = minMs,
            avgMs = avgMs,
            maxMs = maxMs,
            jitterMs = jitterMs,
            lossPercent = lossPct,
            targetLabel = settings.pingTarget.label
        )
    }

    suspend fun probeCustomHost(host: String, port: Int): CustomHostProbeResult {
        val settings = settingsFlow.value
        val wifiNetwork = activeWifiNetwork ?: findExistingWifiNetwork()
        val vpnFallback = if (settings.allowVpnFallback) findVpnFallbackIfWifiActive() else null
        return DefaultGooglePinger().probeCustomTcpHost(
            wifiNetwork = wifiNetwork,
            vpnFallbackNetwork = vpnFallback,
            host = host,
            port = port,
            timeoutMs = settings.pingTimeoutMs
        )
    }

    private fun stoppedSnapshot(): LiveMonitorSnapshot = LiveMonitorSnapshot(
        visualState = ConnectionVisualState.STOPPED,
        outerProgress = 0f,
        litSegments = emptySet(),
        instantOff = true,
        onlinePulseEnabled = false,
        wifiSpeedMbps = 0,
        lastPingLatencyMs = null,
        lastPingDetail = "Service is stopped",
        recentPingHistory = emptyList(),
        wifiDetails = WifiRadioDetails(),
        onlineSinceEpochMs = null
    )

    private fun triggerEvaluation(showConnectingIfOffline: Boolean) {
        if (!isMonitoringActive()) return
        immediateEvalJob?.cancel()
        immediateEvalJob = scope.launch {
            evaluateConnection(showConnectingIfOffline = showConnectingIfOffline)
        }
    }

    internal suspend fun evaluateConnection(showConnectingIfOffline: Boolean) {
        evalMutex.withLock {
            if (!isMonitoringActive()) return
            val settings = settingsFlow.value
            if (settings.devForceOffline) {
                enterOfflineState(
                    shouldFlashDisconnect = true,
                    detail = "Dev Override: Forced Offline",
                    recordFailureSample = true
                )
                return
            }
            val wifiNetwork = activeWifiNetwork ?: findExistingWifiNetwork().also {
                activeWifiNetwork = it
            }

            if (isWifiAssociating && wifiNetwork == null) {
                enterConnectingState()
                return
            }

            if (wifiNetwork == null) {
                enterOfflineState(shouldFlashDisconnect = true, detail = "No active Wi-Fi network")
                return
            }

            val currentVisual = _liveState.value.visualState
            if (showConnectingIfOffline && currentVisual != ConnectionVisualState.ONLINE) {
                enterConnectingState()
            }

            val vpnFallback = if (settings.allowVpnFallback) findVpnFallbackIfWifiActive() else null
            val pingResult = pinger.pingGoogle(
                wifiNetwork = wifiNetwork,
                vpnFallbackNetwork = vpnFallback,
                target = settings.pingTarget,
                timeoutMs = settings.pingTimeoutMs
            )

            if (!isMonitoringActive()) return

            if (isWifiAssociating && activeWifiNetwork == null) {
                enterConnectingState()
                return
            }

            if (settings.devFlakyMode && kotlin.random.Random.nextInt(100) < 50) {
                enterOfflineState(
                    shouldFlashDisconnect = true,
                    detail = "Dev Override: Simulated Packet Drop",
                    recordFailureSample = true
                )
                return
            }

            if (!pingResult.ok) {
                enterOfflineState(
                    shouldFlashDisconnect = true,
                    detail = pingResult.detail,
                    recordFailureSample = true
                )
                return
            }

            val reportedLatency = if (settings.devFlakyMode) {
                (pingResult.latencyMs ?: 20L) + kotlin.random.Random.nextLong(140L, 380L)
            } else {
                pingResult.latencyMs
            }

            isWifiAssociating = false
            val speedMbps = WifiSpeedUtils.readWifiLinkSpeedMbps(
                appContext,
                connectivityManager,
                wifiNetwork
            )
            val radioDetails = WifiSpeedUtils.readWifiRadioDetails(
                appContext,
                connectivityManager,
                wifiNetwork
            )
            enterOnlineState(
                speedMbps = speedMbps,
                latencyMs = reportedLatency,
                detail = if (settings.devFlakyMode) "Flaky Mode • ${pingResult.detail}" else pingResult.detail,
                radioDetails = radioDetails
            )
        }
    }

    private fun findVpnFallbackIfWifiActive(): Network? {
        val active = connectivityManager.activeNetwork ?: return null
        val caps = connectivityManager.getNetworkCapabilities(active) ?: return null
        return if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        ) {
            active
        } else {
            null
        }
    }

    private fun findExistingWifiNetwork(): Network? {
        val active = connectivityManager.activeNetwork
        if (active != null) {
            val caps = connectivityManager.getNetworkCapabilities(active)
            if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                return active
            }
        }
        @Suppress("DEPRECATION")
        val allNetworks = connectivityManager.allNetworks
        return allNetworks.firstOrNull { network ->
            val caps = connectivityManager.getNetworkCapabilities(network)
            caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
    }

    private fun enterConnectingState() {
        val myGen: Long
        synchronized(stateLock) {
            if (!isMonitoringActive()) return
            if (_liveState.value.visualState == ConnectionVisualState.CONNECTING &&
                animationJob?.isActive == true
            ) {
                return
            }
            animationJob?.cancel()
            stateGeneration++
            myGen = stateGeneration

            _liveState.update {
                it.copy(
                    visualState = ConnectionVisualState.CONNECTING,
                    outerProgress = 0.75f,
                    onlinePulseEnabled = false,
                    lastPingLatencyMs = null
                )
            }

            animationJob = scope.launch {
                while (isActive) {
                    if (!updateSegmentsIfGeneration(myGen, emptySet(), instantOff = true)) break
                    delay(16L)
                    if (!updateSegmentsIfGeneration(myGen, setOf(1), instantOff = false)) break
                    delay(234L)
                    if (!updateSegmentsIfGeneration(myGen, setOf(1, 2), instantOff = false)) break
                    delay(250L)
                    if (!updateSegmentsIfGeneration(myGen, setOf(1, 2, 3), instantOff = false)) break
                    delay(380L)
                }
            }
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
    }

    private fun enterOnlineState(
        speedMbps: Int,
        latencyMs: Long?,
        detail: String,
        radioDetails: WifiRadioDetails
    ) {
        val arcs = WifiSpeedUtils.wifiMbpsToSignalArcs(speedMbps)
        synchronized(stateLock) {
            if (!isMonitoringActive()) return
            animationJob?.cancel()
            animationJob = null
            stateGeneration++
            _liveState.update { current ->
                val updatedHistory = if (latencyMs != null) {
                    (current.recentPingHistory + latencyMs).takeLast(MAX_PING_HISTORY)
                } else {
                    current.recentPingHistory
                }
                current.copy(
                    visualState = ConnectionVisualState.ONLINE,
                    outerProgress = 1.0f,
                    litSegments = arcs,
                    instantOff = false,
                    onlinePulseEnabled = false,
                    wifiSpeedMbps = speedMbps,
                    lastPingLatencyMs = latencyMs,
                    lastPingDetail = detail,
                    recentPingHistory = updatedHistory,
                    wifiDetails = radioDetails,
                    totalPingsSent = current.totalPingsSent + 1,
                    successfulPings = current.successfulPings + 1,
                    peakWifiMbps = maxOf(current.peakWifiMbps, speedMbps),
                    onlineSinceEpochMs = current.onlineSinceEpochMs ?: System.currentTimeMillis()
                )
            }
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
    }

    private fun enterOfflineState(
        shouldFlashDisconnect: Boolean,
        detail: String,
        recordFailureSample: Boolean = false
    ) {
        synchronized(stateLock) {
            if (!isMonitoringActive()) return
            val prev = _liveState.value.visualState
            val doFlash = shouldFlashDisconnect &&
                (prev == ConnectionVisualState.CONNECTING || prev == ConnectionVisualState.ONLINE)

            if (prev == ConnectionVisualState.OFFLINE && !doFlash) {
                _liveState.update { current ->
                    val updatedHistory = if (recordFailureSample) {
                        (current.recentPingHistory + null).takeLast(MAX_PING_HISTORY)
                    } else {
                        current.recentPingHistory
                    }
                    current.copy(
                        lastPingDetail = detail,
                        lastPingLatencyMs = null,
                        recentPingHistory = updatedHistory,
                        wifiDetails = WifiRadioDetails(),
                        totalPingsSent = if (recordFailureSample) current.totalPingsSent + 1 else current.totalPingsSent,
                        onlineSinceEpochMs = null
                    )
                }
                return
            }

            animationJob?.cancel()
            animationJob = null
            stateGeneration++
            val myGen = stateGeneration

            _liveState.update { current ->
                val updatedHistory = if (recordFailureSample) {
                    (current.recentPingHistory + null).takeLast(MAX_PING_HISTORY)
                } else {
                    current.recentPingHistory
                }
                current.copy(
                    visualState = ConnectionVisualState.OFFLINE,
                    outerProgress = 0f,
                    litSegments = emptySet(),
                    instantOff = true,
                    onlinePulseEnabled = false,
                    wifiSpeedMbps = 0,
                    lastPingLatencyMs = null,
                    lastPingDetail = detail,
                    recentPingHistory = updatedHistory,
                    wifiDetails = WifiRadioDetails(),
                    totalPingsSent = if (recordFailureSample) current.totalPingsSent + 1 else current.totalPingsSent,
                    onlineSinceEpochMs = null
                )
            }

            if (doFlash) {
                animationJob = scope.launch {
                    if (!updateSegmentsIfGeneration(myGen, setOf(1, 2, 3), instantOff = true)) return@launch
                    delay(150L)
                    if (!updateSegmentsIfGeneration(myGen, emptySet(), instantOff = true)) return@launch
                    delay(150L)
                    if (!updateSegmentsIfGeneration(myGen, setOf(1, 2, 3), instantOff = true)) return@launch
                    delay(150L)
                    updateSegmentsIfGeneration(myGen, emptySet(), instantOff = true)
                }
            }
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
    }

    private fun updateSegmentsIfGeneration(
        expectedGen: Long,
        segments: Set<Int>,
        instantOff: Boolean
    ): Boolean {
        synchronized(stateLock) {
            if (stateGeneration != expectedGen) return false
            _liveState.update {
                it.copy(litSegments = segments, instantOff = instantOff)
            }
            return true
        }
    }

    companion object {
        private const val MAX_PING_HISTORY = 14

        @Volatile
        private var instance: ServerMonitorRepository? = null

        fun getInstance(context: Context): ServerMonitorRepository {
            return instance ?: synchronized(this) {
                instance ?: ServerMonitorRepository(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
