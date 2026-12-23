package com.example.ui.settings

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
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.BongoSound
import com.example.audio.MewoAudioPlayer
import com.example.audio.MewoSound
import com.example.ui.theme.AccentColorPreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private enum class FishCatchPhase {
    IDLE,
    RUNNING,
    FINISHED
}

private enum class PondTargetKind {
    SILVER_FISH,
    GOLDEN_KOI,
    OLD_BOOT
}

private data class PondTarget(
    val id: Int,
    val xNorm: Float,
    val yNorm: Float,
    val vx: Float,
    val vy: Float,
    val kind: PondTargetKind,
    val phaseOffset: Float
)

private fun randomPondTarget(id: Int): PondTarget {
    val roll = Random.nextFloat()
    val kind = when {
        roll < 0.18f -> PondTargetKind.GOLDEN_KOI
        roll < 0.38f -> PondTargetKind.OLD_BOOT
        else -> PondTargetKind.SILVER_FISH
    }
    val fromLeft = Random.nextBoolean()
    val speed = when (kind) {
        PondTargetKind.GOLDEN_KOI -> 0.34f + Random.nextFloat() * 0.14f
        PondTargetKind.SILVER_FISH -> 0.21f + Random.nextFloat() * 0.12f
        PondTargetKind.OLD_BOOT -> 0.14f + Random.nextFloat() * 0.08f
    }
    return PondTarget(
        id = id,
        xNorm = 0.16f + Random.nextFloat() * 0.68f,
        yNorm = 0.20f + Random.nextFloat() * 0.60f,
        vx = if (fromLeft) speed else -speed,
        vy = (Random.nextFloat() - 0.5f) * 0.14f,
        kind = kind,
        phaseOffset = Random.nextFloat() * 6.28f
    )
}

@Composable
fun MewoFishCatchCard(
    bestScore: Int,
    onRecordScore: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var phase by remember { mutableStateOf(FishCatchPhase.IDLE) }
    var score by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(20) }
    var targets by remember { mutableStateOf<List<PondTarget>>(emptyList()) }
    var nextTargetId by remember { mutableIntStateOf(1) }
    var splashXNorm by remember { mutableFloatStateOf(0.5f) }
    var splashYNorm by remember { mutableFloatStateOf(0.5f) }
    var splashAlpha by remember { mutableFloatStateOf(0f) }
    var splashIsPositive by remember { mutableStateOf(true) }
    var animClockSec by remember { mutableFloatStateOf(0f) }

    val currentPhase by rememberUpdatedState(phase)
    val currentTargets by rememberUpdatedState(targets)

    LaunchedEffect(phase) {
        if (phase != FishCatchPhase.RUNNING) return@LaunchedEffect
        score = 0
        secondsLeft = 20
        animClockSec = 0f
        targets = (1..4).map { idx -> randomPondTarget(idx) }
        nextTargetId = 5
        var elapsedMs = 0L
        val stepMs = 32L
        val dt = stepMs / 1000f
        while (isActive && elapsedMs < 20_000L) {
            delay(stepMs)
            elapsedMs += stepMs
            animClockSec += dt
            secondsLeft = ((20_000L - elapsedMs + 999L) / 1000L).toInt().coerceAtLeast(0)
            targets = targets.map { target ->
                var nx = target.xNorm + target.vx * dt
                var ny = target.yNorm + target.vy * dt
                var nvx = target.vx
                var nvy = target.vy
                if (nx < 0.12f) {
                    nx = 0.12f
                    nvx = kotlin.math.abs(nvx)
                } else if (nx > 0.88f) {
                    nx = 0.88f
                    nvx = -kotlin.math.abs(nvx)
                }
                if (ny < 0.18f) {
                    ny = 0.18f
                    nvy = kotlin.math.abs(nvy)
                } else if (ny > 0.82f) {
                    ny = 0.82f
                    nvy = -kotlin.math.abs(nvy)
                }
                target.copy(xNorm = nx, yNorm = ny, vx = nvx, vy = nvy)
            }
            if (splashAlpha > 0f) {
                splashAlpha = (splashAlpha - 0.12f).coerceAtLeast(0f)
            }
        }
        if (isActive) {
            onRecordScore(score.coerceAtLeast(0))
            phase = FishCatchPhase.FINISHED
        }
    }

    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val koiGold = AccentColorPreset.HONEY_BUTTER.color
    val silverFishColor = AccentColorPreset.SEAFOAM_MIST.color
    val bootColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_fish_pond_card"),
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
                        imageVector = Icons.Outlined.Water,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mewo_fish_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (phase == FishCatchPhase.RUNNING) {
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
                text = stringResource(R.string.mewo_fish_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                if (currentPhase != FishCatchPhase.RUNNING) return@detectTapGestures
                                val w = size.width.coerceAtLeast(1).toFloat()
                                val h = size.height.coerceAtLeast(1).toFloat()
                                val hitRadius = (w * 0.13f).coerceAtLeast(48f)
                                val hit = currentTargets
                                    .map { target ->
                                        val cx = w * target.xNorm
                                        val cy = h * target.yNorm
                                        target to hypot(offset.x - cx, offset.y - cy)
                                    }
                                    .filter { it.second <= hitRadius }
                                    .minByOrNull { it.second }
                                    ?.first
                                if (hit != null) {
                                    when (hit.kind) {
                                        PondTargetKind.SILVER_FISH -> {
                                            score += 1
                                            splashIsPositive = true
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            MewoAudioPlayer.playSound(MewoSound.CHIRP)
                                        }
                                        PondTargetKind.GOLDEN_KOI -> {
                                            score += 3
                                            splashIsPositive = true
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            MewoAudioPlayer.playChime(3)
                                        }
                                        PondTargetKind.OLD_BOOT -> {
                                            score = (score - 2).coerceAtLeast(0)
                                            splashIsPositive = false
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            MewoAudioPlayer.playBongo(BongoSound.LEFT_BONGO)
                                        }
                                    }
                                    splashXNorm = hit.xNorm
                                    splashYNorm = hit.yNorm
                                    splashAlpha = 1f
                                    val replacementId = nextTargetId++
                                    targets = currentTargets.map { existing ->
                                        if (existing.id == hit.id) {
                                            randomPondTarget(replacementId)
                                        } else {
                                            existing
                                        }
                                    }
                                }
                            }
                        }
                        .testTag("mewo_fish_pond_arena"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Gentle pond water ripples
                        drawCircle(
                            color = track.copy(alpha = 0.55f),
                            radius = size.minDimension * 0.24f,
                            center = Offset(size.width * 0.28f, size.height * 0.38f),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        drawCircle(
                            color = track.copy(alpha = 0.45f),
                            radius = size.minDimension * 0.30f,
                            center = Offset(size.width * 0.72f, size.height * 0.65f),
                            style = Stroke(width = 1.5.dp.toPx())
                        )

                        if (splashAlpha > 0f) {
                            val sx = size.width * splashXNorm
                            val sy = size.height * splashYNorm
                            val rippleColor = if (splashIsPositive) accent else bootColor
                            drawCircle(
                                color = rippleColor.copy(alpha = splashAlpha * 0.75f),
                                radius = (1f - splashAlpha) * 34.dp.toPx() + 10.dp.toPx(),
                                center = Offset(sx, sy),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }

                        if (phase == FishCatchPhase.RUNNING) {
                            targets.forEach { target ->
                                val cx = size.width * target.xNorm
                                val bob = sin(animClockSec * 4.2f + target.phaseOffset) * 3.dp.toPx()
                                val cy = size.height * target.yNorm + bob
                                val dir = if (target.vx >= 0f) 1f else -1f

                                when (target.kind) {
                                    PondTargetKind.SILVER_FISH,
                                    PondTargetKind.GOLDEN_KOI -> {
                                        val isKoi = target.kind == PondTargetKind.GOLDEN_KOI
                                        val bodyColor = if (isKoi) koiGold else silverFishColor
                                        val bodyW = if (isKoi) 32.dp.toPx() else 26.dp.toPx()
                                        val bodyH = if (isKoi) 16.dp.toPx() else 13.dp.toPx()

                                        if (isKoi) {
                                            drawCircle(
                                                color = koiGold.copy(alpha = 0.22f),
                                                radius = 22.dp.toPx(),
                                                center = Offset(cx, cy)
                                            )
                                        }

                                        // Tail fin
                                        val tailPath = Path().apply {
                                            val tailBaseX = cx - dir * (bodyW * 0.42f)
                                            val tailTipX = cx - dir * (bodyW * 0.78f)
                                            moveTo(tailBaseX, cy)
                                            lineTo(tailTipX, cy - bodyH * 0.48f)
                                            lineTo(tailTipX, cy + bodyH * 0.48f)
                                            close()
                                        }
                                        drawPath(tailPath, color = bodyColor.copy(alpha = 0.85f))

                                        // Fish body
                                        drawOval(
                                            color = bodyColor,
                                            topLeft = Offset(cx - bodyW / 2f, cy - bodyH / 2f),
                                            size = Size(bodyW, bodyH)
                                        )

                                        // Eye
                                        drawCircle(
                                            color = accent.copy(alpha = 0.2f),
                                            radius = 2.4.dp.toPx(),
                                            center = Offset(cx + dir * bodyW * 0.24f, cy - bodyH * 0.14f)
                                        )
                                    }

                                    PondTargetKind.OLD_BOOT -> {
                                        val bw = 18.dp.toPx()
                                        val bh = 22.dp.toPx()
                                        drawRoundRect(
                                            color = bootColor.copy(alpha = 0.28f),
                                            topLeft = Offset(cx - bw * 0.4f, cy - bh * 0.5f),
                                            size = Size(bw * 0.55f, bh * 0.85f),
                                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                        )
                                        drawRoundRect(
                                            color = bootColor.copy(alpha = 0.45f),
                                            topLeft = Offset(cx - bw * 0.4f, cy + bh * 0.10f),
                                            size = Size(bw * 0.95f, bh * 0.35f),
                                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                        )
                                        drawLine(
                                            color = bootColor.copy(alpha = 0.75f),
                                            start = Offset(cx - 5.dp.toPx(), cy - 4.dp.toPx()),
                                            end = Offset(cx + 5.dp.toPx(), cy + 4.dp.toPx()),
                                            strokeWidth = 1.6.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                        } else {
                            // Idle cute fish outline
                            val fishPath = Path().apply {
                                moveTo(center.x - 16.dp.toPx(), center.y)
                                lineTo(center.x - 28.dp.toPx(), center.y - 9.dp.toPx())
                                lineTo(center.x - 28.dp.toPx(), center.y + 9.dp.toPx())
                                close()
                            }
                            drawPath(
                                path = fishPath,
                                color = track,
                                style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                            )
                            drawOval(
                                color = track,
                                topLeft = Offset(center.x - 14.dp.toPx(), center.y - 9.dp.toPx()),
                                size = Size(28.dp.toPx(), 18.dp.toPx()),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }

                    if (phase != FishCatchPhase.RUNNING) {
                        Text(
                            text = when (phase) {
                                FishCatchPhase.IDLE -> stringResource(R.string.mewo_fish_idle)
                                FishCatchPhase.FINISHED -> stringResource(R.string.mewo_fish_done, score)
                                FishCatchPhase.RUNNING -> ""
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 68.dp)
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

            if (phase != FishCatchPhase.RUNNING) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        phase = FishCatchPhase.RUNNING
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("mewo_fish_start_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (phase == FishCatchPhase.FINISHED) {
                                R.string.mewo_fish_retry
                            } else {
                                R.string.mewo_fish_start
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
