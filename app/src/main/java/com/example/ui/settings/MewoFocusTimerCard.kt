package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Stop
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.MewoAudioPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private enum class BreathPreset(
    val label: String,
    val inhaleSec: Int,
    val holdSec: Int,
    val exhaleSec: Int,
    val restSec: Int
) {
    COZY("Cozy 4-4-6", 4, 4, 6, 0),
    BOX("Box 4-4-4-4", 4, 4, 4, 4),
    PURR("Purr 3-2-5", 3, 2, 5, 0)
}

private enum class BreathStage(val label: String) {
    INHALE("Inhale"),
    HOLD("Hold"),
    EXHALE("Purr out"),
    REST("Rest")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MewoFocusTimerCard() {
    val haptics = LocalHapticFeedback.current
    var selectedPreset by remember { mutableStateOf(BreathPreset.COZY) }
    var isRunning by remember { mutableStateOf(false) }
    var chimesEnabled by remember { mutableStateOf(true) }
    var stage by remember { mutableStateOf(BreathStage.INHALE) }
    var stageSecondsLeft by remember { mutableIntStateOf(0) }
    var cyclesCompleted by remember { mutableIntStateOf(0) }
    var breathScale by remember { mutableFloatStateOf(0.46f) }

    val currentChimesEnabled by rememberUpdatedState(chimesEnabled)

    LaunchedEffect(isRunning, selectedPreset) {
        if (!isRunning) {
            breathScale = 0.46f
            stageSecondsLeft = 0
            return@LaunchedEffect
        }
        cyclesCompleted = 0
        val stepMs = 50L
        while (isActive) {
            val phases = buildList {
                add(BreathStage.INHALE to selectedPreset.inhaleSec)
                if (selectedPreset.holdSec > 0) add(BreathStage.HOLD to selectedPreset.holdSec)
                add(BreathStage.EXHALE to selectedPreset.exhaleSec)
                if (selectedPreset.restSec > 0) add(BreathStage.REST to selectedPreset.restSec)
            }
            for ((phaseStage, durationSec) in phases) {
                if (!isActive) break
                stage = phaseStage
                if (currentChimesEnabled) {
                    val pad = when (phaseStage) {
                        BreathStage.INHALE -> 2
                        BreathStage.HOLD, BreathStage.REST -> 1
                        BreathStage.EXHALE -> 0
                    }
                    MewoAudioPlayer.playChime(pad)
                }
                val totalMs = durationSec * 1000L
                var elapsedMs = 0L
                while (isActive && elapsedMs < totalMs) {
                    stageSecondsLeft = ((totalMs - elapsedMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                    val progress = (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                    breathScale = when (phaseStage) {
                        BreathStage.INHALE -> 0.46f + 0.54f * progress
                        BreathStage.HOLD -> 1.0f
                        BreathStage.EXHALE -> 1.0f - 0.54f * progress
                        BreathStage.REST -> 0.46f
                    }
                    delay(stepMs)
                    elapsedMs += stepMs
                }
            }
            if (isActive) {
                cyclesCompleted++
            }
        }
    }

    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_breathe_card"),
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
                        imageVector = Icons.Outlined.SelfImprovement,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mewo_breathe_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = stringResource(R.string.mewo_breathe_cycles, cyclesCompleted),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.mewo_breathe_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BreathPreset.entries.forEach { preset ->
                    val selected = preset == selectedPreset
                    FilterChip(
                        selected = selected,
                        onClick = { selectedPreset = preset },
                        label = {
                            Text(
                                text = preset.label,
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
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("breathe_preset_${preset.name.lowercase()}")
                    )
                }

                FilterChip(
                    selected = chimesEnabled,
                    onClick = { chimesEnabled = !chimesEnabled },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.mewo_breathe_chimes),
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
                        selected = chimesEnabled,
                        borderColor = MaterialTheme.colorScheme.outline,
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("breathe_chimes_toggle")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(140.dp)) {
                    val maxRadius = size.minDimension * 0.44f
                    val currentRadius = maxRadius * breathScale

                    // Outer pace ring
                    drawCircle(
                        color = track,
                        radius = maxRadius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Soft breathing glow
                    drawCircle(
                        color = accent.copy(alpha = if (isRunning) 0.22f else 0.10f),
                        radius = currentRadius,
                        center = center
                    )

                    drawCircle(
                        color = accent,
                        radius = currentRadius,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )

                    // Minimalist sleeping cat ears crest on the breathing circle
                    val earW = currentRadius * 0.34f
                    val earH = currentRadius * 0.28f
                    val leftEar = Path().apply {
                        moveTo(center.x - earW * 1.1f, center.y - currentRadius * 0.72f)
                        lineTo(center.x - earW * 0.7f, center.y - currentRadius - earH * 0.55f)
                        lineTo(center.x - earW * 0.18f, center.y - currentRadius * 0.88f)
                    }
                    val rightEar = Path().apply {
                        moveTo(center.x + earW * 0.18f, center.y - currentRadius * 0.88f)
                        lineTo(center.x + earW * 0.7f, center.y - currentRadius - earH * 0.55f)
                        lineTo(center.x + earW * 1.1f, center.y - currentRadius * 0.72f)
                    }
                    val earStroke = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                    drawPath(leftEar, color = accent.copy(alpha = 0.8f), style = earStroke)
                    drawPath(rightEar, color = accent.copy(alpha = 0.8f), style = earStroke)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isRunning) {
                            "${stage.label} • ${stageSecondsLeft}s"
                        } else {
                            stringResource(R.string.mewo_breathe_ready)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("mewo_breathe_status")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isRunning = !isRunning
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("mewo_breathe_toggle_button")
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (isRunning) R.string.mewo_breathe_stop else R.string.mewo_breathe_start
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
