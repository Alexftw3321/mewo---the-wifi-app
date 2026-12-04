package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.SignalWifiStatusbar4Bar
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.monitor.DnsResolverResult
import com.example.monitor.LiveMonitorSnapshot
import com.example.ui.ConnectionVisualState
import kotlin.math.abs

data class ConnectionQualityAssessment(
    val grade: String,
    val headline: String,
    val detail: String
)

object ConnectionQualityEvaluator {
    fun evaluate(snapshot: LiveMonitorSnapshot): ConnectionQualityAssessment {
        if (snapshot.visualState == ConnectionVisualState.STOPPED) {
            return ConnectionQualityAssessment(
                grade = "--",
                headline = "Monitor Paused",
                detail = "Tap the dial or turn on Background Service to resume checks."
            )
        }
        if (snapshot.visualState == ConnectionVisualState.OFFLINE) {
            return ConnectionQualityAssessment(
                grade = "D",
                headline = "Offline",
                detail = "Waiting for Wi-Fi and Google reachability."
            )
        }
        if (snapshot.visualState == ConnectionVisualState.CONNECTING) {
            return ConnectionQualityAssessment(
                grade = "…",
                headline = "Connecting",
                detail = "Measuring Wi-Fi link speed and Google response time."
            )
        }

        val samples = snapshot.recentPingHistory.filterNotNull()
        val avgPing = if (samples.isNotEmpty()) samples.average() else (snapshot.lastPingLatencyMs?.toDouble() ?: 80.0)
        val jitter = if (samples.size >= 2) {
            samples.zipWithNext { a, b -> abs(a - b) }.average()
        } else {
            0.0
        }
        val speed = snapshot.wifiSpeedMbps
        val reliability = if (snapshot.totalPingsSent > 0) {
            snapshot.successfulPings.toDouble() / snapshot.totalPingsSent.toDouble()
        } else {
            1.0
        }

        var score = 100
        if (avgPing > 180) score -= 28 else if (avgPing > 100) score -= 16 else if (avgPing > 55) score -= 7
        if (jitter > 50) score -= 18 else if (jitter > 25) score -= 9 else if (jitter > 10) score -= 4
        if (speed in 1 until 20) score -= 18 else if (speed in 20 until 45) score -= 10 else if (speed in 45 until 65) score -= 4
        if (reliability < 0.8) score -= 22 else if (reliability < 0.95) score -= 10

        val grade = when {
            score >= 92 -> "A+"
            score >= 82 -> "A"
            score >= 68 -> "B"
            score >= 52 -> "C"
            else -> "C-"
        }
        val headline = when (grade) {
            "A+" -> "Ultra Crisp"
            "A" -> "Great for Calls & Streaming"
            "B" -> "Smooth Everyday Wi-Fi"
            else -> "Noticeable Latency"
        }
        val detail = "${avgPing.toInt()} ms avg • ${jitter.toInt()} ms jitter • ${if (speed > 0) "$speed Mbps" else "Speed n/a"}"
        return ConnectionQualityAssessment(
            grade = grade,
            headline = headline,
            detail = detail
        )
    }
}

@Composable
fun NetworkingQualityDnsCard(
    liveSnapshot: LiveMonitorSnapshot,
    dnsResults: List<DnsResolverResult>,
    isBenchmarkingDns: Boolean,
    onRunDnsBenchmark: () -> Unit
) {
    val quality = ConnectionQualityEvaluator.evaluate(liveSnapshot)
    val fastestIp = dnsResults
        .filter { it.latencyMs != null }
        .minByOrNull { it.latencyMs ?: Long.MAX_VALUE }
        ?.address

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("networking_quality_dns_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.SignalWifiStatusbar4Bar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.networking_quality_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(52.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = quality.grade,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stringResource(R.string.networking_quality_grade_label)}: ${quality.headline}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = quality.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.networking_dns_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (dnsResults.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dnsResults.forEach { res ->
                        val isFastest = res.address == fastestIp
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(
                                width = if (isFastest) 1.5.dp else 1.dp,
                                color = if (isFastest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isFastest) "${res.name} • Fastest" else res.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isFastest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${res.address}:53",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = res.latencyMs?.let { "$it ms" }
                                        ?: stringResource(R.string.networking_dns_unreachable),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (res.latencyMs != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onRunDnsBenchmark,
                enabled = !isBenchmarkingDns,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("networking_dns_button")
            ) {
                if (isBenchmarkingDns) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.networking_dns_running),
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Dns,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.networking_dns_run),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
