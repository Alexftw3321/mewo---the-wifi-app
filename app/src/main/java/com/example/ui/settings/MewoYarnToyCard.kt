package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun MewoYarnToyCard() {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val ballRadiusPx = with(density) { 18.dp.toPx() }

    var arenaSize by remember { mutableStateOf(IntSize.Zero) }
    var swatCount by remember { mutableIntStateOf(0) }
    var activeMotion by remember { mutableStateOf(false) }

    var posX by remember { mutableFloatStateOf(0f) }
    var posY by remember { mutableFloatStateOf(0f) }
    var velX by remember { mutableFloatStateOf(0f) }
    var velY by remember { mutableFloatStateOf(0f) }
    var angleDeg by remember { mutableFloatStateOf(0f) }
    var tailX by remember { mutableFloatStateOf(0f) }
    var tailY by remember { mutableFloatStateOf(0f) }
    var pawTapPos by remember { mutableStateOf<Offset?>(null) }
    var pawAlpha by remember { mutableFloatStateOf(0f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(arenaSize) {
        if (arenaSize.width > 0 && arenaSize.height > 0 && !initialized) {
            posX = arenaSize.width * 0.5f
            posY = arenaSize.height - ballRadiusPx - 6f
            tailX = posX - ballRadiusPx * 1.4f
            tailY = posY
            initialized = true
        }
    }

    LaunchedEffect(activeMotion, arenaSize) {
        if (!activeMotion || arenaSize.width <= 0 || arenaSize.height <= 0) return@LaunchedEffect

        var lastNanos = withFrameNanos { it }
        val maxX = (arenaSize.width - ballRadiusPx - 4f).coerceAtLeast(ballRadiusPx + 4f)
        val minX = (ballRadiusPx + 4f).coerceAtMost(maxX)
        val maxY = (arenaSize.height - ballRadiusPx - 4f).coerceAtLeast(ballRadiusPx + 4f)
        val minY = (ballRadiusPx + 4f).coerceAtMost(maxY)

        while (activeMotion) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
            lastNanos = nowNanos

            velY += 1350f * dt
            posX += velX * dt
            posY += velY * dt

            if (posX < minX) {
                posX = minX
                velX = abs(velX) * 0.80f
            } else if (posX > maxX) {
                posX = maxX
                velX = -abs(velX) * 0.80f
            }

            if (posY < minY) {
                posY = minY
                velY = abs(velY) * 0.78f
            } else if (posY > maxY) {
                posY = maxY
                velY = if (abs(velY) > 120f) -abs(velY) * 0.72f else 0f
                velX *= 0.94f
            }

            angleDeg = (angleDeg + velX * dt * 1.4f) % 360f
            tailX += (posX - tailX) * (dt * 12f).coerceAtMost(1f)
            tailY += (posY - tailY) * (dt * 12f).coerceAtMost(1f)
            if (pawAlpha > 0f) {
                pawAlpha = (pawAlpha - dt * 2.6f).coerceAtLeast(0f)
            }

            val settledOnFloor = posY >= maxY - 1f && abs(velX) < 12f && abs(velY) < 12f
            val tailSettled = hypot(posX - tailX, posY - tailY) < 3f
            if (settledOnFloor && tailSettled && pawAlpha <= 0f) {
                velX = 0f
                velY = 0f
                posY = maxY
                activeMotion = false
            }
        }
    }

    val accentColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val bgColor = MaterialTheme.colorScheme.background
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary

    Surface(
        modifier = Modifier.fillMaxWidth(),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mewo_yarn_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = stringResource(R.string.mewo_yarn_swats, swatCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("mewo_yarn_swat_count")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.mewo_yarn_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .onSizeChanged { arenaSize = it }
                    .clip(MaterialTheme.shapes.small)
                    .pointerInput(Unit) {
                        detectTapGestures { tap ->
                            val dx = tap.x - posX
                            val dy = tap.y - posY
                            val dist = hypot(dx, dy)
                            if (dist < ballRadiusPx * 2.2f) {
                                // Direct swat pushes ball upward and slightly away from tap
                                val awayX = if (abs(dx) < 8f) {
                                    Random.nextFloat() * 520f - 260f
                                } else {
                                    (-dx / dist.coerceAtLeast(1f)) * 460f
                                }
                                velX = awayX
                                velY = -680f
                            } else {
                                // Tapping elsewhere beckons/bats the yarn toward that spot
                                val scale = (620f / dist.coerceAtLeast(1f)).coerceAtMost(2.5f)
                                velX = dx * scale * 0.9f
                                velY = (dy * scale * 0.7f - 460f).coerceIn(-860f, -320f)
                            }
                            pawTapPos = tap
                            pawAlpha = 1f
                            swatCount++
                            activeMotion = true
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                    .testTag("mewo_yarn_arena"),
                shape = MaterialTheme.shapes.small,
                color = bgColor,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val floorY = size.height - 4f
                        drawLine(
                            color = trackColor.copy(alpha = 0.65f),
                            start = Offset(12f, floorY),
                            end = Offset(size.width - 12f, floorY),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )

                        if (initialized) {
                            val stringStart = Offset(tailX - ballRadiusPx * 1.1f, (tailY + ballRadiusPx * 0.7f).coerceAtMost(floorY))
                            val control = Offset((tailX + posX) * 0.5f, (tailY + posY) * 0.5f + 18f)
                            val yarnPath = Path().apply {
                                moveTo(posX, posY)
                                quadraticTo(control.x, control.y, stringStart.x, stringStart.y)
                            }
                            drawPath(
                                path = yarnPath,
                                color = accentColor.copy(alpha = 0.6f),
                                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                            )

                            val ballCenter = Offset(posX, posY)
                            drawCircle(
                                color = accentColor,
                                radius = ballRadiusPx,
                                center = ballCenter
                            )

                            rotate(degrees = angleDeg, pivot = ballCenter) {
                                val r = ballRadiusPx * 0.72f
                                drawArc(
                                    color = onPrimaryColor.copy(alpha = 0.65f),
                                    startAngle = -35f,
                                    sweepAngle = 140f,
                                    useCenter = false,
                                    topLeft = Offset(ballCenter.x - r, ballCenter.y - r),
                                    size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                                    style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = onPrimaryColor.copy(alpha = 0.65f),
                                    startAngle = 145f,
                                    sweepAngle = 135f,
                                    useCenter = false,
                                    topLeft = Offset(ballCenter.x - r * 0.7f, ballCenter.y - r * 0.7f),
                                    size = androidx.compose.ui.geometry.Size(r * 1.4f, r * 1.4f),
                                    style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                                )
                                drawLine(
                                    color = onPrimaryColor.copy(alpha = 0.55f),
                                    start = Offset(ballCenter.x - ballRadiusPx * 0.6f, ballCenter.y - ballRadiusPx * 0.35f),
                                    end = Offset(ballCenter.x + ballRadiusPx * 0.55f, ballCenter.y + ballRadiusPx * 0.4f),
                                    strokeWidth = 2.4f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        val tap = pawTapPos
                        if (tap != null && pawAlpha > 0.01f) {
                            val pawColor = accentColor.copy(alpha = pawAlpha * 0.55f)
                            drawCircle(color = pawColor, radius = 9f, center = tap)
                            drawCircle(color = pawColor, radius = 4f, center = Offset(tap.x - 11f, tap.y - 12f))
                            drawCircle(color = pawColor, radius = 4.5f, center = Offset(tap.x, tap.y - 15f))
                            drawCircle(color = pawColor, radius = 4f, center = Offset(tap.x + 11f, tap.y - 12f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    if (arenaSize.width > 0 && arenaSize.height > 0) {
                        velX = (if (Random.nextBoolean()) 1f else -1f) * Random.nextInt(260, 520).toFloat()
                        velY = -Random.nextInt(580, 820).toFloat()
                        swatCount++
                        activeMotion = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("mewo_yarn_toss_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Pets,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.mewo_yarn_toss),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
