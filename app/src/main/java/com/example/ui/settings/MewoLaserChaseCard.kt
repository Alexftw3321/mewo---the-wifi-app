package com.example.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.badges.BadgeUnlocks
import com.example.badges.MewoBadgeId
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.hypot
import kotlin.random.Random

private enum class LaserGamePhase {
    IDLE,
    RUNNING,
    FINISHED
}

@Composable
fun MewoLaserChaseCard(
    bestScore: Int,
    turboLaserEnabled: Boolean,
    unlockedBadgeIds: Set<String>,
    onToggleTurboLaser: (Boolean) -> Unit,
    onRecordScore: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var phase by remember { mutableStateOf(LaserGamePhase.IDLE) }
    var score by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(20) }
    var dotXFraction by remember { mutableFloatStateOf(0.5f) }
    var dotYFraction by remember { mutableFloatStateOf(0.5f) }
    var burstAlpha by remember { mutableFloatStateOf(0f) }
    var burstXFraction by remember { mutableFloatStateOf(0.5f) }
    var burstYFraction by remember { mutableFloatStateOf(0.5f) }
    var previewTurbo by remember { mutableStateOf(false) }
    var startedAsLockedTest by remember { mutableStateOf(false) }
    var showTurboLockHint by remember { mutableStateOf(false) }

    val turboUnlocked = BadgeUnlocks.isTurboLaserUnlocked(unlockedBadgeIds)
    val isTestingLockedTurbo = !turboUnlocked && previewTurbo
    val effectiveTurbo = (turboUnlocked && turboLaserEnabled) || isTestingLockedTurbo
    val currentTurbo by rememberUpdatedState(effectiveTurbo)

    LaunchedEffect(phase) {
        if (phase != LaserGamePhase.RUNNING) return@LaunchedEffect
        secondsLeft = 20
        score = 0
        var elapsedMs = 0L
        var stepCount = 0
        while (isActive && elapsedMs < 20_000L) {
            val stepDelayMs = if (currentTurbo) 850L else 1000L
            delay(stepDelayMs)
            elapsedMs += stepDelayMs
            stepCount++
            secondsLeft = ((20_000L - elapsedMs + 999L) / 1000L).toInt().coerceAtLeast(0)
            if (currentTurbo || stepCount % 2 == 0) {
                dotXFraction = Random.nextFloat() * 0.72f + 0.14f
                dotYFraction = Random.nextFloat() * 0.66f + 0.17f
            }
        }
        if (isActive) {
            if (!startedAsLockedTest) {
                onRecordScore(score)
            }
            phase = LaserGamePhase.FINISHED
        }
    }

    LaunchedEffect(burstAlpha) {
        if (burstAlpha > 0f) {
            delay(45L)
            burstAlpha = (burstAlpha - 0.25f).coerceAtLeast(0f)
        }
    }

    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_laser_chase_card"),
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
                        text = stringResource(R.string.mewo_laser_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (phase == LaserGamePhase.RUNNING) {
                        stringResource(R.string.mewo_laser_time, secondsLeft)
                    } else {
                        stringResource(R.string.mewo_laser_best, bestScore)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.mewo_laser_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !effectiveTurbo,
                    onClick = {
                        previewTurbo = false
                        showTurboLockHint = false
                        onToggleTurboLaser(false)
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.mewo_laser_mode_classic),
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = !effectiveTurbo,
                        borderColor = MaterialTheme.colorScheme.outline,
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
                )

                val savedTurboSelected = turboUnlocked && turboLaserEnabled
                FilterChip(
                    selected = savedTurboSelected,
                    onClick = {
                        if (turboUnlocked) {
                            previewTurbo = false
                            showTurboLockHint = false
                            onToggleTurboLaser(true)
                        } else {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            previewTurbo = !previewTurbo
                            showTurboLockHint = previewTurbo
                        }
                    },
                    leadingIcon = if (!turboUnlocked) {
                        {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    } else null,
                    label = {
                        Text(
                            text = stringResource(R.string.mewo_laser_mode_turbo),
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = if (isTestingLockedTurbo) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.background
                        },
                        labelColor = if (isTestingLockedTurbo) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = savedTurboSelected || isTestingLockedTurbo,
                        borderColor = MaterialTheme.colorScheme.outline,
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("laser_mode_turbo")
                )
            }

            AnimatedVisibility(visible = (showTurboLockHint || isTestingLockedTurbo) && !turboUnlocked) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = stringResource(R.string.mewo_laser_testing_turbo),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(
                            R.string.badge_locked_hint,
                            MewoBadgeId.LASER_CHAMPION.title,
                            MewoBadgeId.LASER_CHAMPION.requirement
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(phase) {
                            detectTapGestures { offset ->
                                if (phase != LaserGamePhase.RUNNING) return@detectTapGestures
                                val target = Offset(
                                    size.width * dotXFraction,
                                    size.height * dotYFraction
                                )
                                val dist = hypot(offset.x - target.x, offset.y - target.y)
                                val hitRadius = (size.width.coerceAtLeast(1) * 0.14f).coerceAtLeast(48f)
                                if (dist <= hitRadius) {
                                    score++
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    burstXFraction = dotXFraction
                                    burstYFraction = dotYFraction
                                    burstAlpha = 1f
                                    dotXFraction = Random.nextFloat() * 0.72f + 0.14f
                                    dotYFraction = Random.nextFloat() * 0.66f + 0.17f
                                }
                            }
                        }
                        .testTag("mewo_laser_arena"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (burstAlpha > 0f) {
                            val bx = size.width * burstXFraction
                            val by = size.height * burstYFraction
                            drawCircle(
                                color = accent.copy(alpha = burstAlpha * 0.65f),
                                radius = (1f - burstAlpha) * 42.dp.toPx() + 12.dp.toPx(),
                                center = Offset(bx, by),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }

                        if (phase == LaserGamePhase.RUNNING) {
                            val cx = size.width * dotXFraction
                            val cy = size.height * dotYFraction
                            drawCircle(
                                color = accent.copy(alpha = if (effectiveTurbo) 0.25f else 0.18f),
                                radius = if (effectiveTurbo) 28.dp.toPx() else 24.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = accent.copy(alpha = 0.42f),
                                radius = 14.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = accent,
                                radius = 7.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                        } else {
                            drawCircle(
                                color = track,
                                radius = 20.dp.toPx(),
                                center = center,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }

                    if (phase != LaserGamePhase.RUNNING) {
                        Text(
                            text = when (phase) {
                                LaserGamePhase.IDLE -> stringResource(R.string.mewo_laser_idle)
                                LaserGamePhase.FINISHED -> stringResource(R.string.mewo_laser_done, score)
                                LaserGamePhase.RUNNING -> ""
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 66.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.mewo_laser_score, score),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.mewo_laser_best, bestScore),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (phase != LaserGamePhase.RUNNING) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        startedAsLockedTest = isTestingLockedTurbo
                        dotXFraction = Random.nextFloat() * 0.68f + 0.16f
                        dotYFraction = Random.nextFloat() * 0.62f + 0.19f
                        phase = LaserGamePhase.RUNNING
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("mewo_laser_start_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (phase == LaserGamePhase.FINISHED) {
                                R.string.mewo_laser_retry
                            } else {
                                R.string.mewo_laser_start
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

