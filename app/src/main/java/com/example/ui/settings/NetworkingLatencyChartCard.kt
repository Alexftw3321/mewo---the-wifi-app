package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun NetworkingLatencyChartCard(
    recentPingHistory: List<Long?>,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val validSamples = recentPingHistory.filterNotNull()
    val maxLatency = (validSamples.maxOrNull() ?: 100L).coerceAtLeast(40L)
    val stabilityPct = if (recentPingHistory.isEmpty()) {
        100
    } else {
        ((validSamples.size * 100f) / recentPingHistory.size).toInt().coerceIn(0, 100)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("networking_latency_chart_card"),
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
                        imageVector = Icons.Outlined.Timeline,
                        contentDescription = null,
                        tint = primaryColor
                    )
                    Text(
                        text = stringResource(R.string.networking_chart_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (recentPingHistory.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.networking_chart_stability, stabilityPct),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (stabilityPct >= 80) primaryColor else errorColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (recentPingHistory.isEmpty()) {
                Text(
                    text = stringResource(R.string.networking_history_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                ) {
                    val slotCount = recentPingHistory.size.coerceAtLeast(1)
                    val gap = 6.dp.toPx()
                    val barWidth = ((size.width - gap * (slotCount - 1)) / slotCount).coerceAtLeast(6.dp.toPx())
                    recentPingHistory.forEachIndexed { index, sample ->
                        val left = index * (barWidth + gap)
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        if (sample != null) {
                            val ratio = (sample.toFloat() / maxLatency.toFloat()).coerceIn(0.14f, 1f)
                            val barHeight = size.height * ratio
                            drawRoundRect(
                                color = primaryColor,
                                topLeft = Offset(left, size.height - barHeight),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        } else {
                            val dropHeight = size.height * 0.25f
                            drawRoundRect(
                                color = errorColor,
                                topLeft = Offset(left, size.height - dropHeight),
                                size = Size(barWidth, dropHeight),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        R.string.networking_chart_scale,
                        recentPingHistory.size,
                        maxLatency
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
