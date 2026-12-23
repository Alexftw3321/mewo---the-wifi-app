package com.example.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.BongoSound
import com.example.audio.MewoAudioPlayer
import com.example.badges.BadgeUnlocks
import com.example.badges.MewoBadgeId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val LOFI_PRESET = listOf(
    listOf(true, false, false, true, false, false, true, false),   // Kick
    listOf(false, false, true, false, false, true, false, false),  // Left bongo
    listOf(false, true, false, false, true, false, false, true)    // Sparkle/right
)

private val DISCO_PRESET = listOf(
    listOf(true, false, true, false, true, false, true, false),    // Four-on-the-floor kick
    listOf(false, true, false, true, false, true, false, true),    // Alternating bongo
    listOf(true, false, false, true, false, true, true, false)     // Syncopated sparkle
)

private val ZOOMIES_PRESET = listOf(
    listOf(true, false, true, true, false, true, true, false),     // Speedy kick
    listOf(false, true, false, true, true, false, true, true),     // Energetic bongo
    listOf(true, true, false, false, true, true, false, true)      // Sparkle bell burst
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MewoBongoMixerCard(
    totalBeatsPlayed: Int,
    unlockedBadgeIds: Set<String>,
    onRecordBeats: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tracks = remember {
        listOf(BongoSound.PURR_KICK, BongoSound.LEFT_BONGO, BongoSound.SPARKLE_BELL)
    }
    val pattern = remember {
        mutableStateListOf(
            LOFI_PRESET[0].toMutableList(),
            LOFI_PRESET[1].toMutableList(),
            LOFI_PRESET[2].toMutableList()
        )
    }
    var isPlaying by remember { mutableStateOf(false) }
    var isTestingDisco by remember { mutableStateOf(false) }
    var previewJob by remember { mutableStateOf<Job?>(null) }
    var currentStep by remember { mutableIntStateOf(-1) }
    var bpm by remember { mutableIntStateOf(110) }
    var activePad by remember { mutableStateOf<BongoSound?>(null) }
    var lockedDiscoHint by remember { mutableStateOf(false) }
    var gridVersion by remember { mutableIntStateOf(0) }

    val discoUnlocked = BadgeUnlocks.isBongoDiscoUnlocked(unlockedBadgeIds)

    fun cancelDiscoPreview() {
        previewJob?.cancel()
        previewJob = null
        if (isTestingDisco) {
            isTestingDisco = false
            currentStep = -1
        }
    }

    LaunchedEffect(isPlaying, bpm) {
        if (!isPlaying) {
            if (!isTestingDisco) currentStep = -1
            return@LaunchedEffect
        }
        val stepMs = (60_000L / bpm / 2L).coerceIn(140L, 450L)
        var step = 0
        while (isActive && isPlaying) {
            currentStep = step
            var hits = 0
            for (rowIdx in tracks.indices) {
                if (pattern[rowIdx][step]) {
                    MewoAudioPlayer.playBongo(tracks[rowIdx])
                    hits++
                }
            }
            if (hits > 0) onRecordBeats(hits)
            step = (step + 1) % 8
            delay(stepMs)
        }
    }

    LaunchedEffect(activePad) {
        if (activePad != null) {
            delay(130L)
            activePad = null
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_bongo_card"),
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
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mewo_bongo_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(R.string.mewo_bongo_beats_count, totalBeatsPlayed),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.mewo_bongo_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 4 live tactile drum pads
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BongoSound.entries.forEach { sound ->
                    val isLit = activePad == sound
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activePad = sound
                            MewoAudioPlayer.playBongo(sound)
                            onRecordBeats(1)
                        },
                        border = BorderStroke(
                            if (isLit) 1.5.dp else 1.dp,
                            if (isLit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isLit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                            contentColor = if (isLit) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("bongo_pad_${sound.name.lowercase()}")
                    ) {
                        Text(
                            text = sound.label.substringBefore(' '),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3x8 step sequencer grid (referenced via gridVersion to force recompose cleanly)
            @Suppress("UNUSED_EXPRESSION")
            gridVersion
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tracks.forEachIndexed { rowIdx, sound ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = sound.label.substringBefore(' ').take(4),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(34.dp)
                        )
                        for (col in 0 until 8) {
                            val enabled = pattern[rowIdx][col]
                            val isCursor = currentStep == col && (isPlaying || isTestingDisco)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            enabled && isCursor -> MaterialTheme.colorScheme.primary
                                            enabled -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                            isCursor -> MaterialTheme.colorScheme.surfaceVariant
                                            else -> MaterialTheme.colorScheme.background
                                        }
                                    )
                                    .clickable(role = Role.Switch) {
                                        pattern[rowIdx][col] = !pattern[rowIdx][col]
                                        gridVersion++
                                    }
                                    .testTag("bongo_cell_${rowIdx}_$col")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(90, 110, 130).forEach { speed ->
                    val selected = bpm == speed
                    FilterChip(
                        selected = selected,
                        onClick = { bpm = speed },
                        label = { Text("$speed BPM", style = MaterialTheme.typography.labelSmall) },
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
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }

                OutlinedButton(
                    onClick = {
                        cancelDiscoPreview()
                        lockedDiscoHint = false
                        for (r in 0..2) {
                            pattern[r] = LOFI_PRESET[r].toMutableList()
                        }
                        gridVersion++
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = stringResource(R.string.mewo_bongo_preset_lofi),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (!discoUnlocked) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isTestingDisco) {
                                cancelDiscoPreview()
                                lockedDiscoHint = false
                            } else {
                                isPlaying = false
                                cancelDiscoPreview()
                                lockedDiscoHint = true
                                isTestingDisco = true
                                previewJob = scope.launch {
                                    try {
                                        val stepMs = (60_000L / bpm / 2L).coerceIn(140L, 450L)
                                        for (step in 0 until 8) {
                                            currentStep = step
                                            for (rowIdx in tracks.indices) {
                                                if (DISCO_PRESET[rowIdx][step]) {
                                                    MewoAudioPlayer.playBongo(tracks[rowIdx])
                                                }
                                            }
                                            delay(stepMs)
                                        }
                                    } finally {
                                        isTestingDisco = false
                                        currentStep = -1
                                    }
                                }
                            }
                        } else {
                            cancelDiscoPreview()
                            lockedDiscoHint = false
                            for (r in 0..2) {
                                pattern[r] = DISCO_PRESET[r].toMutableList()
                            }
                            gridVersion++
                        }
                    },
                    border = BorderStroke(
                        width = if (isTestingDisco) 1.5.dp else 1.dp,
                        color = if (discoUnlocked || isTestingDisco) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bongo_disco_preset_button")
                ) {
                    if (!discoUnlocked) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = stringResource(R.string.mewo_bongo_preset_disco),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                OutlinedButton(
                    onClick = {
                        cancelDiscoPreview()
                        lockedDiscoHint = false
                        bpm = 130
                        for (r in 0..2) {
                            pattern[r] = ZOOMIES_PRESET[r].toMutableList()
                        }
                        gridVersion++
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bongo_preset_zoomies")
                ) {
                    Text(
                        text = stringResource(R.string.mewo_bongo_preset_zoomies),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            AnimatedVisibility(visible = lockedDiscoHint && !discoUnlocked) {
                val req = MewoBadgeId.DRUMMER_PAW
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = stringResource(R.string.mewo_bongo_testing_disco),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.badge_locked_hint, req.title, req.requirement),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        cancelDiscoPreview()
                        isPlaying = !isPlaying
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("bongo_play_stop_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(if (isPlaying) R.string.mewo_bongo_stop else R.string.mewo_bongo_play),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = {
                        cancelDiscoPreview()
                        isPlaying = false
                        for (r in 0..2) {
                            pattern[r] = MutableList(8) { false }
                        }
                        gridVersion++
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mewo_bongo_clear),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
