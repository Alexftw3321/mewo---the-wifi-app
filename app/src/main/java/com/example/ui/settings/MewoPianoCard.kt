package com.example.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.audio.MewoAudioPlayer
import com.example.badges.BadgeUnlocks
import com.example.badges.MewoBadgeId
import com.example.badges.PianoVoice
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class CatPianoKey(
    val label: String,
    val freqHz: Float
)

internal data class MelodyStep(
    val keyIndex: Int,
    val freqHz: Float,
    val durationMs: Long,
    val delayMs: Long
)

private val CAT_PIANO_KEYS = listOf(
    CatPianoKey("C5", 523.25f),
    CatPianoKey("D5", 587.33f),
    CatPianoKey("E5", 659.25f),
    CatPianoKey("G5", 783.99f),
    CatPianoKey("A5", 880.00f),
    CatPianoKey("C6", 1046.50f),
    CatPianoKey("D6", 1174.66f),
    CatPianoKey("E6", 1318.51f)
)

private val LULLABY_SEQUENCE = listOf(0, 2, 3, 5, 4, 3, 2, 0)
private val WALTZ_SEQUENCE = listOf(0, 2, 3, 4, 5, 7, 6, 5, 4, 3, 2, 0)
private val SWING_SEQUENCE = listOf(0, 2, 4, 5, 7, 5, 4, 2, 3, 4, 5, 3, 2, 0)

// Authentic opening bars of Nyan Cat (B major, ~142 BPM)
internal val NYAN_CAT_MELODY: List<MelodyStep> = listOf(
    // Bar 1: D#5 E5 F#5 B5 | D#5 E5 F#5 B5 C#6 D#6 C#6 A#5 B5
    MelodyStep(1, 622.25f, 98L, 105L),
    MelodyStep(2, 659.25f, 98L, 105L),
    MelodyStep(3, 739.99f, 195L, 210L),
    MelodyStep(5, 987.77f, 195L, 210L),
    MelodyStep(1, 622.25f, 98L, 105L),
    MelodyStep(2, 659.25f, 98L, 105L),
    MelodyStep(3, 739.99f, 98L, 105L),
    MelodyStep(5, 987.77f, 98L, 105L),
    MelodyStep(6, 1108.73f, 98L, 105L),
    MelodyStep(7, 1244.51f, 98L, 105L),
    MelodyStep(6, 1108.73f, 98L, 105L),
    MelodyStep(4, 932.33f, 98L, 105L),
    MelodyStep(5, 987.77f, 195L, 210L),
    // Bar 2: F#5 D#5 E5 F#5 B5 | C#6 A#5 B5 C#6 E6 D#6 E6 C#6
    MelodyStep(3, 739.99f, 195L, 210L),
    MelodyStep(1, 622.25f, 98L, 105L),
    MelodyStep(2, 659.25f, 98L, 105L),
    MelodyStep(3, 739.99f, 195L, 210L),
    MelodyStep(5, 987.77f, 195L, 210L),
    MelodyStep(6, 1108.73f, 98L, 105L),
    MelodyStep(4, 932.33f, 98L, 105L),
    MelodyStep(5, 987.77f, 98L, 105L),
    MelodyStep(6, 1108.73f, 98L, 105L),
    MelodyStep(7, 1318.51f, 98L, 105L),
    MelodyStep(6, 1244.51f, 98L, 105L),
    MelodyStep(7, 1318.51f, 98L, 105L),
    MelodyStep(5, 1108.73f, 98L, 105L),
    // First hook phrase & tonic landing: F#5 G#5 D#5 D#5 E5 D5 C#5 B4
    MelodyStep(3, 739.99f, 195L, 210L),
    MelodyStep(4, 830.61f, 195L, 210L),
    MelodyStep(1, 622.25f, 195L, 210L),
    MelodyStep(1, 622.25f, 98L, 105L),
    MelodyStep(2, 659.25f, 98L, 105L),
    MelodyStep(1, 587.33f, 98L, 105L),
    MelodyStep(0, 554.37f, 98L, 105L),
    MelodyStep(0, 493.88f, 320L, 340L)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MewoPianoCard(
    totalNotesPlayed: Int,
    selectedVoice: PianoVoice,
    unlockedBadgeIds: Set<String>,
    onSelectVoice: (PianoVoice) -> Unit,
    onNotePlayed: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var activeKeyIndex by remember { mutableIntStateOf(-1) }
    var isPlayingSong by remember { mutableStateOf(false) }
    var isTestingLockedSong by remember { mutableStateOf(false) }
    var songJob by remember { mutableStateOf<Job?>(null) }
    var previewVoice by remember { mutableStateOf<PianoVoice?>(null) }
    var lockedPromptBadge by remember { mutableStateOf<MewoBadgeId?>(null) }

    val activeVoice = if (BadgeUnlocks.isPianoVoiceUnlocked(selectedVoice, unlockedBadgeIds)) {
        selectedVoice
    } else {
        PianoVoice.BELL_CHIME
    }
    val activePreviewVoice = previewVoice?.takeIf {
        !BadgeUnlocks.isPianoVoiceUnlocked(it, unlockedBadgeIds)
    }
    val effectiveVoice = activePreviewVoice ?: activeVoice
    val waltzUnlocked = BadgeUnlocks.isPianoWaltzUnlocked(unlockedBadgeIds)
    val nyanUnlocked = BadgeUnlocks.isPianoNyanUnlocked(unlockedBadgeIds)

    fun playSteps(
        steps: List<MelodyStep>,
        isLockedSong: Boolean,
        requiredBadge: MewoBadgeId?
    ) {
        if (isPlayingSong) return
        songJob?.cancel()
        lockedPromptBadge = requiredBadge ?: activePreviewVoice?.let {
            BadgeUnlocks.requiredBadgeForPianoVoice(it)
        }
        isTestingLockedSong = isLockedSong
        isPlayingSong = true
        val countNotes = !isLockedSong && activePreviewVoice == null
        songJob = scope.launch {
            try {
                steps.forEach { step ->
                    activeKeyIndex = step.keyIndex
                    if (countNotes) onNotePlayed(1)
                    MewoAudioPlayer.playPianoNote(
                        step.freqHz,
                        step.durationMs,
                        effectiveVoice
                    )
                    delay(step.delayMs)
                }
            } finally {
                activeKeyIndex = -1
                isPlayingSong = false
                isTestingLockedSong = false
            }
        }
    }

    fun playMelody(
        sequence: List<Int>,
        isLockedSong: Boolean,
        requiredBadge: MewoBadgeId?,
        noteDurationAt: (Int) -> Long,
        stepDelayAt: (Int) -> Long
    ) {
        val steps = sequence.mapIndexed { step, idx ->
            MelodyStep(
                keyIndex = idx,
                freqHz = CAT_PIANO_KEYS[idx].freqHz,
                durationMs = noteDurationAt(step),
                delayMs = stepDelayAt(step)
            )
        }
        playSteps(steps, isLockedSong, requiredBadge)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_piano_card"),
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
                        text = stringResource(R.string.mewo_piano_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(R.string.mewo_piano_notes, totalNotesPlayed),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.mewo_piano_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PianoVoice.entries.forEach { voice ->
                    val unlocked = BadgeUnlocks.isPianoVoiceUnlocked(voice, unlockedBadgeIds)
                    val requiredBadge = BadgeUnlocks.requiredBadgeForPianoVoice(voice)
                    val isSelected = voice == activeVoice && unlocked
                    val isTestingVoice = !unlocked && activePreviewVoice == voice
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (unlocked) {
                                previewVoice = null
                                if (!isTestingLockedSong) lockedPromptBadge = null
                                onSelectVoice(voice)
                            } else {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (activePreviewVoice == voice) {
                                    previewVoice = null
                                    if (!isTestingLockedSong) lockedPromptBadge = null
                                } else {
                                    previewVoice = voice
                                    lockedPromptBadge = requiredBadge
                                    MewoAudioPlayer.playPianoNote(523.25f, 260L, voice)
                                }
                            }
                        },
                        leadingIcon = if (!unlocked) {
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
                                text = voice.displayName,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = if (isTestingVoice) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.background
                            },
                            labelColor = if (isTestingVoice) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected || isTestingVoice,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("piano_voice_${voice.name.lowercase()}")
                    )
                }
            }

            AnimatedVisibility(visible = activePreviewVoice != null || lockedPromptBadge != null || isTestingLockedSong) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    if (activePreviewVoice != null) {
                        Text(
                            text = stringResource(R.string.mewo_piano_testing_voice, activePreviewVoice.displayName),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (isTestingLockedSong) {
                        Text(
                            text = stringResource(R.string.mewo_piano_testing_song),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    val req = lockedPromptBadge ?: activePreviewVoice?.let {
                        BadgeUnlocks.requiredBadgeForPianoVoice(it)
                    }
                    if (req != null) {
                        Text(
                            text = stringResource(R.string.badge_locked_hint, req.title, req.requirement),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            listOf(0..3, 4..7).forEachIndexed { rowIdx, range ->
                if (rowIdx > 0) Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    range.forEach { keyIndex ->
                        val key = CAT_PIANO_KEYS[keyIndex]
                        val isLit = activeKeyIndex == keyIndex
                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activeKeyIndex = keyIndex
                                if (activePreviewVoice == null) {
                                    onNotePlayed(1)
                                }
                                MewoAudioPlayer.playPianoNote(key.freqHz, 260L, effectiveVoice)
                                scope.launch {
                                    delay(160L)
                                    if (activeKeyIndex == keyIndex) activeKeyIndex = -1
                                }
                            },
                            border = BorderStroke(
                                width = if (isLit) 1.5.dp else 1.dp,
                                color = if (isLit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isLit) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.background
                                },
                                contentColor = if (isLit) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            ),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 52.dp)
                                .testTag("mewo_piano_key_${key.label.lowercase()}")
                        ) {
                            Text(
                                text = key.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        playMelody(
                            sequence = LULLABY_SEQUENCE,
                            isLockedSong = false,
                            requiredBadge = null,
                            noteDurationAt = { 260L },
                            stepDelayAt = { 280L }
                        )
                    },
                    enabled = !isPlayingSong,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("mewo_piano_lullaby_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (isPlayingSong) {
                                R.string.mewo_piano_playing_song
                            } else {
                                R.string.mewo_piano_play_song
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        playMelody(
                            sequence = WALTZ_SEQUENCE,
                            isLockedSong = !waltzUnlocked,
                            requiredBadge = if (!waltzUnlocked) MewoBadgeId.FULL_TUMMY else null,
                            noteDurationAt = { 230L },
                            stepDelayAt = { 235L }
                        )
                    },
                    enabled = !isPlayingSong,
                    border = BorderStroke(
                        1.dp,
                        if (waltzUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (waltzUnlocked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("mewo_piano_waltz_button")
                ) {
                    Icon(
                        imageVector = if (waltzUnlocked) Icons.Outlined.PlayArrow else Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.mewo_piano_play_waltz),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        playSteps(
                            steps = NYAN_CAT_MELODY,
                            isLockedSong = !nyanUnlocked,
                            requiredBadge = if (!nyanUnlocked) MewoBadgeId.WHISKER_JUMPER else null
                        )
                    },
                    enabled = !isPlayingSong,
                    border = BorderStroke(
                        1.dp,
                        if (nyanUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (nyanUnlocked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("mewo_piano_nyan_button")
                ) {
                    Icon(
                        imageVector = if (nyanUnlocked) Icons.Outlined.PlayArrow else Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.mewo_piano_play_nyan),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = {
                        playMelody(
                            sequence = SWING_SEQUENCE,
                            isLockedSong = false,
                            requiredBadge = null,
                            noteDurationAt = { step -> if (step % 2 == 0) 210L else 155L },
                            stepDelayAt = { step -> if (step % 2 == 0) 240L else 170L }
                        )
                    },
                    enabled = !isPlayingSong,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("mewo_piano_swing_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.mewo_piano_play_swing),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

