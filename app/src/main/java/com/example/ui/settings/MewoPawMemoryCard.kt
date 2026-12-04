package com.example.ui.settings

import com.example.audio.MewoAudioPlayer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Pets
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private enum class MemoryGamePhase {
    IDLE,
    SHOWING,
    INPUT,
    GAME_OVER
}

@Composable
fun MewoPawMemoryCard(
    bestStreak: Int = 0,
    onRecordStreak: (Int) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    var phase by remember { mutableStateOf(MemoryGamePhase.IDLE) }
    val sequence = remember { mutableStateListOf<Int>() }
    var inputIndex by remember { mutableIntStateOf(0) }
    var litPad by remember { mutableIntStateOf(-1) }
    var roundTrigger by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var sessionBestStreak by remember(bestStreak) { mutableIntStateOf(bestStreak) }

    LaunchedEffect(phase, roundTrigger) {
        if (phase == MemoryGamePhase.SHOWING && sequence.isNotEmpty()) {
            delay(380L)
            for (step in sequence) {
                litPad = step
                MewoAudioPlayer.playChime(step)
                delay(360L)
                litPad = -1
                delay(160L)
            }
            inputIndex = 0
            phase = MemoryGamePhase.INPUT
        }
    }

    fun startNewGame() {
        sequence.clear()
        sequence.add(Random.nextInt(4))
        streak = 0
        inputIndex = 0
        litPad = -1
        phase = MemoryGamePhase.SHOWING
        roundTrigger++
    }

    fun onPadTap(padIndex: Int) {
        if (phase != MemoryGamePhase.INPUT) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            litPad = padIndex
            MewoAudioPlayer.playChime(padIndex)
            delay(180L)
            if (litPad == padIndex) litPad = -1
        }

        if (sequence.getOrNull(inputIndex) == padIndex) {
            inputIndex++
            if (inputIndex >= sequence.size) {
                streak = sequence.size
                if (streak > sessionBestStreak) {
                    sessionBestStreak = streak
                }
                onRecordStreak(streak)
                sequence.add(Random.nextInt(4))
                phase = MemoryGamePhase.SHOWING
                roundTrigger++
            }
        } else {
            phase = MemoryGamePhase.GAME_OVER
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_paw_memory_card"),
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
                        imageVector = Icons.Outlined.Extension,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mewo_memory_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = stringResource(R.string.mewo_memory_best, sessionBestStreak),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when (phase) {
                    MemoryGamePhase.IDLE -> stringResource(R.string.mewo_memory_desc)
                    MemoryGamePhase.SHOWING -> stringResource(R.string.mewo_memory_watching)
                    MemoryGamePhase.INPUT -> stringResource(R.string.mewo_memory_your_turn)
                    MemoryGamePhase.GAME_OVER -> stringResource(R.string.mewo_memory_gameover, streak)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (phase == MemoryGamePhase.INPUT) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (rowIdx in 0..1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (colIdx in 0..1) {
                            val padIndex = rowIdx * 2 + colIdx
                            val isLit = litPad == padIndex
                            val padBg by animateColorAsState(
                                targetValue = if (isLit) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.background
                                },
                                animationSpec = tween(130),
                                label = "paw_pad_$padIndex"
                            )
                            val padIconColor = if (isLit) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }

                            Surface(
                                onClick = { onPadTap(padIndex) },
                                enabled = phase == MemoryGamePhase.INPUT,
                                shape = RoundedCornerShape(14.dp),
                                color = padBg,
                                border = BorderStroke(
                                    width = if (isLit) 2.dp else 1.dp,
                                    color = if (isLit) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(64.dp)
                                    .testTag("paw_memory_pad_$padIndex")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Pets,
                                        contentDescription = null,
                                        tint = padIconColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.mewo_memory_streak, streak),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = { startNewGame() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("paw_memory_start_button")
                ) {
                    Text(
                        text = stringResource(R.string.mewo_memory_start),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
