package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShowChart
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.abs
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetworkingPingHistoryCard(recentPingHistory: List<Long?>) {
    val validSamples = recentPingHistory.filterNotNull()
    val avgPing = if (validSamples.isNotEmpty()) validSamples.average().roundToLong() else null
    val bestPing = validSamples.minOrNull()
    val jitterMs = if (validSamples.size >= 2) {
        validSamples.zipWithNext { a, b -> abs(a - b) }.average().roundToLong()
    } else {
        null
    }

    val accentColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("networking_ping_history_card"),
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
                    imageVector = Icons.Outlined.ShowChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.networking_history_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (recentPingHistory.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = stringResource(R.string.networking_history_empty),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 22.dp)
                    )
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        val maxSlots = 14
                        val maxLatency = (validSamples.maxOrNull() ?: 100L).coerceAtLeast(40L).toFloat()
                        val slotWidth = size.width / maxSlots
                        val barWidth = (slotWidth * 0.56f).coerceIn(6f, 18f)
                        val offset = maxSlots - recentPingHistory.size

                        // Subtle baseline
                        drawLine(
                            color = trackColor,
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 2f
                        )

                        val linePoints = mutableListOf<Offset>()
                        recentPingHistory.forEachIndexed { index, sample ->
                            val xCenter = (offset + index + 0.5f) * slotWidth
                            if (sample == null) {
                                // Dropped/offline marker at bottom
                                drawRoundRect(
                                    color = mutedColor.copy(alpha = 0.45f),
                                    topLeft = Offset(xCenter - barWidth / 2f, size.height - 8f),
                                    size = Size(barWidth, 8f),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            } else {
                                val ratio = (sample.toFloat() / maxLatency).coerceIn(0.14f, 1f)
                                val barHeight = (size.height - 6f) * ratio
                                val topY = size.height - barHeight
                                drawRoundRect(
                                    color = accentColor.copy(alpha = 0.28f),
                                    topLeft = Offset(xCenter - barWidth / 2f, topY),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                                linePoints.add(Offset(xCenter, topY))
                            }
                        }

                        if (linePoints.size >= 2) {
                            val path = Path().apply {
                                moveTo(linePoints.first().x, linePoints.first().y)
                                for (i in 1 until linePoints.size) {
                                    lineTo(linePoints[i].x, linePoints[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = accentColor,
                                style = Stroke(
                                    width = 3.2f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                        linePoints.forEach { pt ->
                            drawCircle(
                                color = accentColor,
                                radius = 4.5f,
                                center = pt
                            )
                        }
                    }
                }

                if (avgPing != null && bestPing != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HistoryStatBadge(stringResource(R.string.networking_history_avg, avgPing))
                        HistoryStatBadge(stringResource(R.string.networking_history_best, bestPing))
                        if (jitterMs != null) {
                            HistoryStatBadge(stringResource(R.string.networking_history_jitter, jitterMs))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryStatBadge(text: String) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
