package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.monitor.LiveMonitorSnapshot
import kotlinx.coroutines.delay

@Composable
fun NetworkingSessionCard(
    liveSnapshot: LiveMonitorSnapshot,
    onResetSession: (() -> Unit)? = null
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val onlineSince = liveSnapshot.onlineSinceEpochMs
    LaunchedEffect(onlineSince) {
        if (onlineSince != null) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val uptimeText = if (onlineSince != null) {
        val elapsedSec = ((nowMs - onlineSince) / 1000L).coerceAtLeast(0L)
        val hours = elapsedSec / 3600L
        val mins = (elapsedSec % 3600L) / 60L
        val secs = elapsedSec % 60L
        when {
            hours > 0 -> "${hours}h ${mins}m ${secs}s"
            mins > 0 -> "${mins}m ${secs}s"
            else -> "${secs}s"
        }
    } else {
        stringResource(R.string.networking_session_uptime_offline)
    }

    val successRateText = if (liveSnapshot.totalPingsSent > 0) {
        val pct = ((liveSnapshot.successfulPings * 100f) / liveSnapshot.totalPingsSent).toInt().coerceIn(0, 100)
        "$pct% (${liveSnapshot.successfulPings}/${liveSnapshot.totalPingsSent})"
    } else {
        "--"
    }

    val peakSpeedText = if (liveSnapshot.peakWifiMbps > 0) {
        "${liveSnapshot.peakWifiMbps} Mbps"
    } else {
        "--"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("networking_session_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QueryStats,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.networking_session_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (onResetSession != null) {
                    OutlinedButton(
                        onClick = onResetSession,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(
                            horizontal = 10.dp,
                            vertical = 4.dp
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("networking_reset_session_button")
                    ) {
                        Text(
                            text = stringResource(R.string.networking_session_reset),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SessionStatRow(stringResource(R.string.networking_session_uptime), uptimeText)
            SessionStatRow(stringResource(R.string.networking_session_reliability), successRateText)
            SessionStatRow(stringResource(R.string.networking_session_checks), liveSnapshot.totalPingsSent.toString())
            SessionStatRow(stringResource(R.string.networking_session_peak), peakSpeedText)
        }
    }
}

@Composable
private fun SessionStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
