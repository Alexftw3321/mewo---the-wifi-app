package com.example.monitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build

import java.net.Inet4Address

data class WifiRadioDetails(
    val frequencyLabel: String? = null,
    val rssiLabel: String? = null,
    val localIp: String? = null,
    val dnsServers: List<String> = emptyList(),
    val downstreamKbps: Int = 0,
    val upstreamKbps: Int = 0,
    val isMetered: Boolean = false,
    val isValidated: Boolean = false
)

object WifiSpeedUtils {

    /**
     * Maps Wi-Fi link speed in Mbps to lit inner signal arcs:
     * - >= 65 Mbps -> 3 lines
     * - >= 45 Mbps -> 2 lines
     * - < 45 Mbps (including < 40 Mbps) -> 1 line
     */
    fun wifiMbpsToSignalArcs(speedMbps: Int): Set<Int> {
        return when {
            speedMbps >= 65 -> setOf(1, 2, 3)
            speedMbps >= 45 -> setOf(1, 2)
            else -> setOf(1)
        }
    }

    fun readWifiLinkSpeedMbps(
        context: Context,
        connectivityManager: ConnectivityManager,
        wifiNetwork: Network?
    ): Int {
        val capabilities = wifiNetwork?.let { connectivityManager.getNetworkCapabilities(it) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val transportWifi = capabilities?.transportInfo as? WifiInfo
            if (transportWifi != null) {
                val speed = extractSpeedFromWifiInfo(transportWifi)
                if (speed > 0) return speed
            }
        }

        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (wifiManager != null) {
            @Suppress("DEPRECATION")
            val connectionInfo = wifiManager.connectionInfo
            if (connectionInfo != null) {
                val speed = extractSpeedFromWifiInfo(connectionInfo)
                if (speed > 0) return speed
            }
        }

        val downstreamKbps = capabilities?.linkDownstreamBandwidthKbps ?: 0
        if (downstreamKbps > 0) {
            return (downstreamKbps / 1000).coerceAtLeast(1)
        }

        return 0
    }

    fun readWifiRadioDetails(
        context: Context,
        connectivityManager: ConnectivityManager,
        wifiNetwork: Network?
    ): WifiRadioDetails {
        val wifiInfo = resolveWifiInfo(context, connectivityManager, wifiNetwork)
        val freqLabel = wifiInfo?.frequency?.takeIf { it > 0 }?.let { freq ->
            val band = when {
                freq >= 5925 -> "6 GHz"
                freq >= 4900 -> "5 GHz"
                freq >= 2400 -> "2.4 GHz"
                else -> "Wi-Fi"
            }
            "$band ($freq MHz)"
        }
        val rssiLabel = wifiInfo?.rssi?.takeIf { it in -126..0 }?.let { rssi ->
            val quality = when {
                rssi >= -55 -> "Excellent"
                rssi >= -67 -> "Good"
                rssi >= -78 -> "Fair"
                else -> "Weak"
            }
            "$rssi dBm ($quality)"
        }
        val capabilities = wifiNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val linkProps = wifiNetwork?.let { connectivityManager.getLinkProperties(it) }
        val localIp = linkProps?.linkAddresses
            ?.map { it.address }
            ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress
            ?: linkProps?.linkAddresses
                ?.map { it.address }
                ?.firstOrNull { !it.isLoopbackAddress }
                ?.hostAddress
        val dnsList = linkProps?.dnsServers
            ?.mapNotNull { it.hostAddress }
            ?.distinct()
            ?.take(3)
            .orEmpty()
        val downstreamKbps = (capabilities?.linkDownstreamBandwidthKbps ?: 0).coerceAtLeast(0)
        val upstreamKbps = (capabilities?.linkUpstreamBandwidthKbps ?: 0).coerceAtLeast(0)
        val isValidated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val isMetered = capabilities != null &&
            !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

        return WifiRadioDetails(
            frequencyLabel = freqLabel,
            rssiLabel = rssiLabel,
            localIp = localIp,
            dnsServers = dnsList,
            downstreamKbps = downstreamKbps,
            upstreamKbps = upstreamKbps,
            isMetered = isMetered,
            isValidated = isValidated
        )
    }

    private fun resolveWifiInfo(
        context: Context,
        connectivityManager: ConnectivityManager,
        wifiNetwork: Network?
    ): WifiInfo? {
        val capabilities = wifiNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val transportWifi = capabilities?.transportInfo as? WifiInfo
            if (transportWifi != null) return transportWifi
        }
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        @Suppress("DEPRECATION")
        return wifiManager?.connectionInfo
    }

    private fun extractSpeedFromWifiInfo(wifiInfo: WifiInfo): Int {
        val linkSpeed = wifiInfo.linkSpeed
        if (linkSpeed > 0) return linkSpeed

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rx = wifiInfo.rxLinkSpeedMbps
            if (rx > 0) return rx
            val tx = wifiInfo.txLinkSpeedMbps
            if (tx > 0) return tx
        }
        return 0
    }
}
