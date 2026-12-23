package com.example.monitor

import android.net.Network
import com.example.settings.PingTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URL

data class PingResult(
    val ok: Boolean,
    val latencyMs: Long? = null,
    val detail: String = ""
)

data class DnsResolverResult(
    val name: String,
    val address: String,
    val latencyMs: Long?
)

data class JitterBurstReport(
    val samplesMs: List<Long?>,
    val minMs: Long?,
    val avgMs: Long?,
    val maxMs: Long?,
    val jitterMs: Long?,
    val lossPercent: Int,
    val targetLabel: String
)

data class CustomHostProbeResult(
    val host: String,
    val port: Int,
    val resolvedIp: String?,
    val dnsMs: Long?,
    val tcpConnectMs: Long?,
    val ok: Boolean,
    val error: String? = null
)

fun interface GooglePinger {
    suspend fun pingGoogle(
        wifiNetwork: Network?,
        vpnFallbackNetwork: Network?,
        target: PingTarget,
        timeoutMs: Int
    ): PingResult
}

class DefaultGooglePinger : GooglePinger {

    override suspend fun pingGoogle(
        wifiNetwork: Network?,
        vpnFallbackNetwork: Network?,
        target: PingTarget,
        timeoutMs: Int
    ): PingResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()

        if (wifiNetwork != null) {
            val directOk = when (target) {
                PingTarget.GOOGLE_204 -> {
                    checkHttpsReachability(wifiNetwork, "https://www.google.com/generate_204", timeoutMs) ||
                        checkHttpsReachability(wifiNetwork, "https://clients3.google.com/generate_204", timeoutMs) ||
                        checkTcpHostReachability(wifiNetwork, "www.google.com", 443, timeoutMs)
                }

                PingTarget.CLIENTS3_GOOGLE -> {
                    checkHttpsReachability(wifiNetwork, "https://clients3.google.com/generate_204", timeoutMs) ||
                        checkTcpHostReachability(wifiNetwork, "clients3.google.com", 443, timeoutMs)
                }

                PingTarget.GOOGLE_DNS_TCP -> {
                    checkTcpIpReachability(wifiNetwork, "8.8.8.8", 53, timeoutMs) ||
                        checkTcpHostReachability(wifiNetwork, "www.google.com", 443, timeoutMs)
                }

                PingTarget.CLOUDFLARE_1111 -> {
                    checkHttpsReachability(wifiNetwork, "https://cp.cloudflare.com/generate_204", timeoutMs) ||
                        checkTcpIpReachability(wifiNetwork, "1.1.1.1", 53, timeoutMs)
                }

                PingTarget.QUAD9_DNS -> {
                    checkTcpIpReachability(wifiNetwork, "9.9.9.9", 53, timeoutMs) ||
                        checkTcpHostReachability(wifiNetwork, "dns.quad9.net", 443, timeoutMs)
                }
            }
            if (directOk) {
                return@withContext PingResult(
                    ok = true,
                    latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
                    detail = target.endpointDescription
                )
            }
        }

        if (vpnFallbackNetwork != null) {
            val vpnStartMs = System.currentTimeMillis()
            val vpnOk = when (target) {
                PingTarget.GOOGLE_204 -> {
                    checkHttpsReachability(vpnFallbackNetwork, "https://www.google.com/generate_204", timeoutMs) ||
                        checkTcpHostReachability(vpnFallbackNetwork, "www.google.com", 443, timeoutMs)
                }

                PingTarget.CLIENTS3_GOOGLE -> {
                    checkHttpsReachability(vpnFallbackNetwork, "https://clients3.google.com/generate_204", timeoutMs)
                }

                PingTarget.GOOGLE_DNS_TCP -> {
                    checkTcpIpReachability(vpnFallbackNetwork, "8.8.8.8", 53, timeoutMs) ||
                        checkTcpHostReachability(vpnFallbackNetwork, "www.google.com", 443, timeoutMs)
                }

                PingTarget.CLOUDFLARE_1111 -> {
                    checkHttpsReachability(vpnFallbackNetwork, "https://cp.cloudflare.com/generate_204", timeoutMs) ||
                        checkTcpIpReachability(vpnFallbackNetwork, "1.1.1.1", 53, timeoutMs)
                }

                PingTarget.QUAD9_DNS -> {
                    checkTcpIpReachability(vpnFallbackNetwork, "9.9.9.9", 53, timeoutMs) ||
                        checkTcpHostReachability(vpnFallbackNetwork, "dns.quad9.net", 443, timeoutMs)
                }
            }
            if (vpnOk) {
                return@withContext PingResult(
                    ok = true,
                    latencyMs = (System.currentTimeMillis() - vpnStartMs).coerceAtLeast(1L),
                    detail = "VPN • ${target.endpointDescription}"
                )
            }
        }

        PingResult(
            ok = false,
            latencyMs = null,
            detail = "No response from ${target.endpointDescription}"
        )
    }

    private fun checkHttpsReachability(network: Network, urlString: String, timeoutMs: Int): Boolean {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = network.openConnection(url) as HttpURLConnection
            connection.apply {
                instanceFollowRedirects = false
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                requestMethod = "GET"
                useCaches = false
            }
            val code = connection.responseCode
            code == HttpURLConnection.HTTP_NO_CONTENT || code == HttpURLConnection.HTTP_OK
        } catch (_: Exception) {
            false
        } finally {
            connection?.disconnect()
        }
    }

    private fun checkTcpHostReachability(
        network: Network,
        host: String,
        port: Int,
        timeoutMs: Int
    ): Boolean {
        return try {
            val address = network.getAllByName(host).firstOrNull() ?: return false
            val socket = network.socketFactory.createSocket()
            socket.use {
                it.connect(InetSocketAddress(address, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun checkTcpIpReachability(
        network: Network,
        ip: String,
        port: Int,
        timeoutMs: Int
    ): Boolean {
        return try {
            val socket = network.socketFactory.createSocket()
            socket.use {
                it.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun measureDnsTcpLatencyMs(
        wifiNetwork: Network?,
        vpnFallbackNetwork: Network?,
        ip: String,
        timeoutMs: Int
    ): Long? = withContext(Dispatchers.IO) {
        val candidates = listOfNotNull(wifiNetwork, vpnFallbackNetwork)
        for (net in candidates) {
            val startNs = System.nanoTime()
            if (checkTcpIpReachability(net, ip, 53, timeoutMs)) {
                return@withContext ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            }
        }
        null
    }

    suspend fun probeCustomTcpHost(
        wifiNetwork: Network?,
        vpnFallbackNetwork: Network?,
        host: String,
        port: Int,
        timeoutMs: Int
    ): CustomHostProbeResult = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
        val safePort = port.coerceIn(1, 65535)
        if (cleanHost.isEmpty()) {
            return@withContext CustomHostProbeResult(
                host = cleanHost,
                port = safePort,
                resolvedIp = null,
                dnsMs = null,
                tcpConnectMs = null,
                ok = false,
                error = "Enter a host or IP"
            )
        }
        val candidates = listOfNotNull(wifiNetwork, vpnFallbackNetwork)
        if (candidates.isEmpty()) {
            return@withContext CustomHostProbeResult(
                host = cleanHost,
                port = safePort,
                resolvedIp = null,
                dnsMs = null,
                tcpConnectMs = null,
                ok = false,
                error = "No active Wi-Fi network"
            )
        }
        var lastError: String? = null
        for (net in candidates) {
            try {
                val dnsStartNs = System.nanoTime()
                val address = net.getAllByName(cleanHost).firstOrNull()
                val dnsMs = ((System.nanoTime() - dnsStartNs) / 1_000_000L).coerceAtLeast(1L)
                if (address == null) {
                    lastError = "DNS resolution returned no address"
                    continue
                }
                val resolvedIp = address.hostAddress ?: cleanHost
                val tcpStartNs = System.nanoTime()
                val socket = net.socketFactory.createSocket()
                socket.use {
                    it.connect(InetSocketAddress(address, safePort), timeoutMs)
                }
                val tcpMs = ((System.nanoTime() - tcpStartNs) / 1_000_000L).coerceAtLeast(1L)
                return@withContext CustomHostProbeResult(
                    host = cleanHost,
                    port = safePort,
                    resolvedIp = resolvedIp,
                    dnsMs = dnsMs,
                    tcpConnectMs = tcpMs,
                    ok = true,
                    error = null
                )
            } catch (e: Exception) {
                lastError = e.message ?: e::class.java.simpleName
            }
        }
        CustomHostProbeResult(
            host = cleanHost,
            port = safePort,
            resolvedIp = null,
            dnsMs = null,
            tcpConnectMs = null,
            ok = false,
            error = lastError ?: "Connection failed"
        )
    }
}
