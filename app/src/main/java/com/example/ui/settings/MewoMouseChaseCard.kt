package com.example.ui.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PlayArrow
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.BongoSound
import com.example.audio.MewoAudioPlayer
import com.example.audio.MewoSound
import com.example.ui.theme.AccentColorPreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.random.Random

private enum class MouseGamePhase {
    IDLE,
    RUNNING,
    FINISHED
}

private enum class BurrowOccupant {
    EMPTY,
    PASTEL_MOUSE,
    GOLDEN_MOUSE,
    CACTUS_DECOY
}

private fun randomOccupant(): BurrowOccupant {
    val roll = Random.nextFloat()
    return when {
        roll < 0.18f -> BurrowOccupant.GOLDEN_MOUSE
        roll < 0.36f -> BurrowOccupant.CACTUS_DECOY
        else -> BurrowOccupant.PASTEL_MOUSE
    }
}

@Composable
fun MewoMouseChaseCard(
    bestScore: Int,
    onRecordScore: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var phase by remember { mutableStateOf(MouseGamePhase.IDLE) }
    var score by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(20) }
    var burrows by remember { mutableStateOf(List(9) { BurrowOccupant.EMPTY }) }
    var feedbackRes by remember { mutableIntStateOf(0) }

    LaunchedEffect(phase) {
        if (phase != MouseGamePhase.RUNNING) return@LaunchedEffect
        score = 0
        secondsLeft = 20
        feedbackRes = 0

        fun seedBurrows(): List<BurrowOccupant> {
            val next = MutableList(9) { BurrowOccupant.EMPTY }
            val chosen = (0 until 9).shuffled().take(Random.nextInt(2, 4))
            chosen.forEach { idx -> next[idx] = randomOccupant() }
            return next
        }

        burrows = seedBurrows()
        var elapsedMs = 0L
        var sinceSwapMs = 0L
        val tickMs = 200L
        while (isActive && elapsedMs < 20_000L) {
            delay(tickMs)
            elapsedMs += tickMs
            sinceSwapMs += tickMs
            secondsLeft = ((20_000L - elapsedMs + 999L) / 1000L).toInt().coerceAtLeast(0)
            if (sinceSwapMs >= 750L) {
                sinceSwapMs = 0L
                burrows = seedBurrows()
            }
        }
        if (isActive) {
            burrows = List(9) { BurrowOccupant.EMPTY }
            onRecordScore(score.coerceAtLeast(0))
            phase = MouseGamePhase.FINISHED
        }
    }

    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val pastelMouseColor = AccentColorPreset.PERIWINKLE.color
    val goldenMouseColor = AccentColorPreset.HONEY_BUTTER.color
    val cactusColor = AccentColorPreset.MATCHA_SAGE.color
    val cactusPrickleColor = AccentColorPreset.SAKURA_CORAL.color

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_mouse_chase_card"),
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
                        imageVector = Icons.Outlined.GridView,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mewo_mouse_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (phase == MouseGamePhase.RUNNING) {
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
                text = stringResource(R.string.mewo_mouse_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0 until 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until 3) {
                            val idx = row * 3 + col
                            val occupant = burrows[idx]
                            val occupied = phase == MouseGamePhase.RUNNING && occupant != BurrowOccupant.EMPTY
                            val popScale by animateFloatAsState(
                                targetValue = if (occupied) 1.0f else 0.85f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "mouse_burrow_scale_$idx"
                            )

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(72.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable(
                                        enabled = occupied,
                                        role = Role.Button,
                                        onClick = {
                                            when (occupant) {
                                                BurrowOccupant.PASTEL_MOUSE -> {
                                                    score += 1
                                                    feedbackRes = R.string.mewo_mouse_hit_mouse
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    MewoAudioPlayer.playSound(MewoSound.CHIRP)
                                                }
                                                BurrowOccupant.GOLDEN_MOUSE -> {
                                                    score += 3
                                                    feedbackRes = R.string.mewo_mouse_hit_golden
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    MewoAudioPlayer.playChime(3)
                                                }
                                                BurrowOccupant.CACTUS_DECOY -> {
                                                    score = (score - 2).coerceAtLeast(0)
                                                    feedbackRes = R.string.mewo_mouse_hit_cactus
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    MewoAudioPlayer.playBongo(BongoSound.LEFT_BONGO)
                                                }
                                                BurrowOccupant.EMPTY -> Unit
                                            }
                                            val updated = burrows.toMutableList()
                                            updated[idx] = BurrowOccupant.EMPTY
                                            // Keep at least 1 occupant visible during active hunt
                                            if (updated.none { it != BurrowOccupant.EMPTY }) {
                                                val nextSlot = (0 until 9).filter { it != idx }.random()
                                                updated[nextSlot] = randomOccupant()
                                            }
                                            burrows = updated
                                        }
                                    )
                                    .testTag("mewo_mouse_cell_$idx"),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    width = if (occupied) 1.5.dp else 1.dp,
                                    color = when {
                                        !occupied -> MaterialTheme.colorScheme.outline
                                        occupant == BurrowOccupant.GOLDEN_MOUSE -> goldenMouseColor
                                        occupant == BurrowOccupant.CACTUS_DECOY -> cactusPrickleColor
                                        else -> accent
                                    }
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = popScale
                                            scaleY = popScale
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val cx = size.width / 2f
                                        val burrowY = size.height * 0.72f
                                        val burrowW = size.width * 0.56f
                                        val burrowH = size.height * 0.22f

                                        // Burrow rim
                                        drawOval(
                                            color = track.copy(alpha = 0.75f),
                                            topLeft = Offset(cx - burrowW / 2f, burrowY - burrowH / 2f),
                                            size = Size(burrowW, burrowH)
                                        )

                                        if (occupied) {
                                            when (occupant) {
                                                BurrowOccupant.PASTEL_MOUSE,
                                                BurrowOccupant.GOLDEN_MOUSE -> {
                                                    val isGold = occupant == BurrowOccupant.GOLDEN_MOUSE
                                                    val bodyCol = if (isGold) goldenMouseColor else pastelMouseColor
                                                    val headR = size.minDimension * 0.20f
                                                    val headCy = size.height * 0.45f

                                                    if (isGold) {
                                                        drawCircle(
                                                            color = goldenMouseColor.copy(alpha = 0.22f),
                                                            radius = headR * 1.55f,
                                                            center = Offset(cx, headCy)
                                                        )
                                                    }
                                                    // Ears
                                                    drawCircle(
                                                        color = bodyCol,
                                                        radius = headR * 0.52f,
                                                        center = Offset(cx - headR * 0.78f, headCy - headR * 0.72f)
                                                    )
                                                    drawCircle(
                                                        color = bodyCol,
                                                        radius = headR * 0.52f,
                                                        center = Offset(cx + headR * 0.78f, headCy - headR * 0.72f)
                                                    )
                                                    // Head
                                                    drawCircle(
                                                        color = bodyCol,
                                                        radius = headR,
                                                        center = Offset(cx, headCy)
                                                    )
                                                    // Pink nose + eyes
                                                    drawCircle(
                                                        color = accent.copy(alpha = 0.25f),
                                                        radius = 2.dp.toPx(),
                                                        center = Offset(cx - headR * 0.35f, headCy - headR * 0.15f)
                                                    )
                                                    drawCircle(
                                                        color = accent.copy(alpha = 0.25f),
                                                        radius = 2.dp.toPx(),
                                                        center = Offset(cx + headR * 0.35f, headCy - headR * 0.15f)
                                                    )
                                                    drawCircle(
                                                        color = cactusPrickleColor,
                                                        radius = 2.4.dp.toPx(),
                                                        center = Offset(cx, headCy + headR * 0.28f)
                                                    )
                                                }

                                                BurrowOccupant.CACTUS_DECOY -> {
                                                    val stemW = size.minDimension * 0.20f
                                                    val stemH = size.height * 0.42f
                                                    val stemTop = size.height * 0.25f
                                                    drawRoundRect(
                                                        color = cactusColor,
                                                        topLeft = Offset(cx - stemW / 2f, stemTop),
                                                        size = Size(stemW, stemH),
                                                        cornerRadius = CornerRadius(stemW / 2f, stemW / 2f)
                                                    )
                                                    // Left & right cactus arms
                                                    drawLine(
                                                        color = cactusColor,
                                                        start = Offset(cx - stemW * 0.4f, stemTop + stemH * 0.45f),
                                                        end = Offset(cx - stemW * 1.15f, stemTop + stemH * 0.22f),
                                                        strokeWidth = stemW * 0.45f,
                                                        cap = StrokeCap.Round
                                                    )
                                                    drawLine(
                                                        color = cactusColor,
                                                        start = Offset(cx + stemW * 0.4f, stemTop + stemH * 0.55f),
                                                        end = Offset(cx + stemW * 1.15f, stemTop + stemH * 0.32f),
                                                        strokeWidth = stemW * 0.45f,
                                                        cap = StrokeCap.Round
                                                    )
                                                    // Prickle border indicator
                                                    drawCircle(
                                                        color = cactusPrickleColor.copy(alpha = 0.7f),
                                                        radius = size.minDimension * 0.28f,
                                                        center = Offset(cx, stemTop + stemH * 0.45f),
                                                        style = Stroke(width = 1.4.dp.toPx())
                                                    )
                                                }

                                                BurrowOccupant.EMPTY -> Unit
                                            }
                                        }
                                    }
                                }
                            }
                        }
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
                val statusMessage = when {
                    phase == MouseGamePhase.IDLE -> stringResource(R.string.mewo_mouse_idle)
                    phase == MouseGamePhase.FINISHED -> stringResource(R.string.mewo_mouse_done, score)
                    feedbackRes != 0 -> stringResource(feedbackRes)
                    else -> stringResource(R.string.mewo_laser_best, bestScore)
                }
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (phase != MouseGamePhase.RUNNING) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        phase = MouseGamePhase.RUNNING
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("mewo_mouse_start_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (phase == MouseGamePhase.FINISHED) {
                                R.string.mewo_mouse_retry
                            } else {
                                R.string.mewo_mouse_start
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
