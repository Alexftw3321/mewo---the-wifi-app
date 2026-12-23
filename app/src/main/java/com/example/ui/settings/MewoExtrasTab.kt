package com.example.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.MewoAudioPlayer
import com.example.audio.MewoSound
import com.example.monitor.LiveMonitorSnapshot
import com.example.ui.ConnectionVisualState
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class PingGameStage {
    IDLE,
    WAITING,
    READY,
    TOO_EARLY,
    RESULT
}

private data class MewoRank(
    val title: String,
    val nextThreshold: Int?,
    val prevThreshold: Int
)

private fun rankForCount(count: Int): MewoRank = when {
    count >= 100 -> MewoRank("Supreme Mewo", nextThreshold = null, prevThreshold = 100)
    count >= 50 -> MewoRank("Bandwidth Boss", nextThreshold = 100, prevThreshold = 50)
    count >= 25 -> MewoRank("Router Guardian", nextThreshold = 50, prevThreshold = 25)
    count >= 10 -> MewoRank("Packet Chaser", nextThreshold = 25, prevThreshold = 10)
    count >= 1 -> MewoRank("Curious Paw", nextThreshold = 10, prevThreshold = 1)
    else -> MewoRank("Sleepy Kitten", nextThreshold = 1, prevThreshold = 0)
}

@Composable
fun MewoExtrasTabContent(
    appSettings: com.example.settings.AppSettings,
    unlockedBadgeIds: Set<String>,
    liveSnapshot: LiveMonitorSnapshot,
    onPetMewo: () -> Unit,
    onResetMewo: () -> Unit,
    onFeedTreatBowl: (Int) -> Unit,
    onSyncTreatBowl: () -> Unit,
    onUpdateTreatSleepSchedule: (Int, Int) -> Unit,
    onRecordLaserScore: (Int) -> Unit,
    onRecordJumpScore: (Int) -> Unit,
    onRecordFishScore: (Int) -> Unit,
    onRecordMouseScore: (Int) -> Unit,
    onRecordMemoryStreak: (Int) -> Unit,
    onRecordBongoBeats: (Int) -> Unit,
    onToggleTurboLaser: (Boolean) -> Unit,
    onSelectPianoVoice: (com.example.badges.PianoVoice) -> Unit,
    onPianoNotePlayed: (Int) -> Unit
) {
    MewoCompanionCard(
        mewoCount = appSettings.mewoCount,
        mewoSoundOnTapEnabled = appSettings.mewoSoundOnTapEnabled,
        randomMewoVoicesEnabled = appSettings.randomMewoVoicesEnabled,
        liveSnapshot = liveSnapshot,
        onPetMewo = onPetMewo
    )

    MewoMilestonesCard(
        mewoCount = appSettings.mewoCount,
        onResetMewo = onResetMewo
    )

    MewoBadgesCard(
        unlockedBadgeIds = unlockedBadgeIds
    )

    MewoStatsPassportCard(
        appSettings = appSettings,
        liveSnapshot = liveSnapshot,
        unlockedCount = unlockedBadgeIds.size
    )

    MewoTreatBowlCard(
        happiness = appSettings.treatHappiness,
        nextDecayAtMs = appSettings.treatNextDecayAtMs,
        sleepStartMinutes = appSettings.treatSleepStartMinutes,
        sleepEndMinutes = appSettings.treatSleepEndMinutes,
        onFeed = onFeedTreatBowl,
        onSyncTreatBowl = onSyncTreatBowl,
        onUpdateSleepSchedule = onUpdateTreatSleepSchedule
    )

    MewoJumpGameCard(
        bestScore = appSettings.jumpBestScore,
        onRecordScore = onRecordJumpScore
    )

    MewoFishCatchCard(
        bestScore = appSettings.fishBestScore,
        onRecordScore = onRecordFishScore
    )

    MewoMouseChaseCard(
        bestScore = appSettings.mouseBestScore,
        onRecordScore = onRecordMouseScore
    )

    MewoLaserChaseCard(
        bestScore = appSettings.laserBestScore,
        turboLaserEnabled = appSettings.turboLaserEnabled,
        unlockedBadgeIds = unlockedBadgeIds,
        onToggleTurboLaser = onToggleTurboLaser,
        onRecordScore = onRecordLaserScore
    )

    MewoPianoCard(
        totalNotesPlayed = appSettings.pianoNotesPlayed,
        selectedVoice = appSettings.pianoVoice,
        unlockedBadgeIds = unlockedBadgeIds,
        onSelectVoice = onSelectPianoVoice,
        onNotePlayed = onPianoNotePlayed
    )

    MewoBongoMixerCard(
        totalBeatsPlayed = appSettings.bongoBeatsPlayed,
        unlockedBadgeIds = unlockedBadgeIds,
        onRecordBeats = onRecordBongoBeats
    )

    MewoSleepMixerCard()

    MewoFocusTimerCard()

    MewoTranslatorCard()

    MewoSoundboardCard()

    MewoYarnToyCard()

    CatchThePingCard(liveSnapshot = liveSnapshot)

    MewoPawMemoryCard(
        bestStreak = appSettings.memoryBestStreak,
        onRecordStreak = onRecordMemoryStreak
    )
}

@Composable
private fun MewoCompanionCard(
    mewoCount: Int,
    mewoSoundOnTapEnabled: Boolean,
    randomMewoVoicesEnabled: Boolean,
    liveSnapshot: LiveMonitorSnapshot,
    onPetMewo: () -> Unit
) {
    val catQuotes = remember {
        listOf(
            "meow!",
            "purr~",
            "mrrp!",
            ">^.^<",
            "ping looks cozy!"
        )
    }
    var quoteIndex by remember { mutableIntStateOf(0) }
    var bounceTrigger by remember { mutableIntStateOf(0) }

    val petScale by animateFloatAsState(
        targetValue = if (bounceTrigger % 2 == 1) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "mewo_pet_scale"
    )

    LaunchedEffect(bounceTrigger) {
        if (bounceTrigger % 2 == 1) {
            delay(140L)
            bounceTrigger++
        }
    }

    val moodSummary = when (liveSnapshot.visualState) {
        ConnectionVisualState.ONLINE -> {
            if (liveSnapshot.wifiSpeedMbps > 0) {
                stringResource(R.string.mewo_mood_online_speed, liveSnapshot.wifiSpeedMbps)
            } else {
                stringResource(R.string.mewo_mood_online)
            }
        }
        ConnectionVisualState.CONNECTING -> stringResource(R.string.mewo_mood_connecting)
        ConnectionVisualState.OFFLINE -> stringResource(R.string.mewo_mood_offline)
        ConnectionVisualState.STOPPED -> stringResource(R.string.mewo_mood_stopped)
    }

    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
                        imageVector = Icons.Outlined.Pets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mewo_tab_companion_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = if (mewoCount == 0) {
                            stringResource(R.string.mewo_tap_hint)
                        } else {
                            catQuotes[quoteIndex]
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .size(116.dp)
                    .graphicsLayer {
                        scaleX = petScale
                        scaleY = petScale
                    }
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = MaterialTheme.colorScheme.primary),
                        role = Role.Button,
                        onClick = {
                            quoteIndex = (quoteIndex + 1) % catQuotes.size
                            if (bounceTrigger % 2 == 0) bounceTrigger++
                            if (mewoSoundOnTapEnabled) {
                                MewoAudioPlayer.playTapSound(randomMewoVoicesEnabled)
                            }
                            onPetMewo()
                        }
                    )
                    .testTag("mewo_pet_canvas"),
                contentAlignment = Alignment.Center
            ) {
                MewoAvatarCanvas(visualState = liveSnapshot.visualState)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = moodSummary,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.mewo_pet_desc, mewoCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MewoAvatarCanvas(visualState: ConnectionVisualState) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val bg = MaterialTheme.colorScheme.background

    Canvas(modifier = Modifier.size(104.dp)) {
        val w = size.width
        val h = size.height

        drawCircle(
            color = bg,
            radius = w * 0.48f,
            center = Offset(w / 2f, h / 2f)
        )
        drawCircle(
            color = track,
            radius = w * 0.48f,
            center = Offset(w / 2f, h / 2f),
            style = Stroke(width = w * 0.04f)
        )

        val headPath = Path().apply {
            moveTo(w * 0.25f, h * 0.46f)
            lineTo(w * 0.27f, h * 0.22f)
            lineTo(w * 0.42f, h * 0.35f)
            lineTo(w * 0.58f, h * 0.35f)
            lineTo(w * 0.73f, h * 0.22f)
            lineTo(w * 0.75f, h * 0.46f)
            cubicTo(
                w * 0.80f, h * 0.68f,
                w * 0.68f, h * 0.79f,
                w * 0.50f, h * 0.79f
            )
            cubicTo(
                w * 0.32f, h * 0.79f,
                w * 0.20f, h * 0.68f,
                w * 0.25f, h * 0.46f
            )
            close()
        }

        drawPath(
            path = headPath,
            color = accent.copy(alpha = 0.14f)
        )
        drawPath(
            path = headPath,
            color = accent,
            style = Stroke(
                width = w * 0.045f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        val eyeStroke = Stroke(width = w * 0.042f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (visualState) {
            ConnectionVisualState.ONLINE -> {
                // Happy ^ ^ eyes
                val leftEye = Path().apply {
                    moveTo(w * 0.34f, h * 0.54f)
                    lineTo(w * 0.39f, h * 0.49f)
                    lineTo(w * 0.44f, h * 0.54f)
                }
                val rightEye = Path().apply {
                    moveTo(w * 0.56f, h * 0.54f)
                    lineTo(w * 0.61f, h * 0.49f)
                    lineTo(w * 0.66f, h * 0.54f)
                }
                drawPath(leftEye, accent, style = eyeStroke)
                drawPath(rightEye, accent, style = eyeStroke)
            }

            ConnectionVisualState.CONNECTING -> {
                // Curious wide eyes
                drawCircle(color = accent, radius = w * 0.045f, center = Offset(w * 0.39f, h * 0.52f))
                drawCircle(color = accent, radius = w * 0.045f, center = Offset(w * 0.61f, h * 0.52f))
            }

            ConnectionVisualState.OFFLINE,
            ConnectionVisualState.STOPPED -> {
                // Sleepy closed eyes
                drawLine(
                    color = accent,
                    start = Offset(w * 0.34f, h * 0.53f),
                    end = Offset(w * 0.44f, h * 0.53f),
                    strokeWidth = w * 0.042f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accent,
                    start = Offset(w * 0.56f, h * 0.53f),
                    end = Offset(w * 0.66f, h * 0.53f),
                    strokeWidth = w * 0.042f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Cute nose + whiskers
        drawOval(
            color = accent,
            topLeft = Offset(w * 0.47f, h * 0.59f),
            size = Size(w * 0.06f, h * 0.04f)
        )
        drawLine(
            color = accent.copy(alpha = 0.7f),
            start = Offset(w * 0.16f, h * 0.58f),
            end = Offset(w * 0.29f, h * 0.60f),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent.copy(alpha = 0.7f),
            start = Offset(w * 0.16f, h * 0.65f),
            end = Offset(w * 0.29f, h * 0.64f),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent.copy(alpha = 0.7f),
            start = Offset(w * 0.84f, h * 0.58f),
            end = Offset(w * 0.71f, h * 0.60f),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent.copy(alpha = 0.7f),
            start = Offset(w * 0.84f, h * 0.65f),
            end = Offset(w * 0.71f, h * 0.64f),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun MewoMilestonesCard(
    mewoCount: Int,
    onResetMewo: () -> Unit
) {
    val rank = rankForCount(mewoCount)
    val progress = if (rank.nextThreshold == null) {
        1f
    } else {
        val span = (rank.nextThreshold - rank.prevThreshold).coerceAtLeast(1)
        ((mewoCount - rank.prevThreshold).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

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
                        imageVector = Icons.Outlined.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mewo_tab_rank_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = stringResource(R.string.mewo_counter_label, mewoCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = rank.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (rank.nextThreshold != null) {
                    stringResource(R.string.mewo_rank_next, rank.nextThreshold - mewoCount)
                } else {
                    stringResource(R.string.mewo_rank_max)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(MaterialTheme.shapes.extraLarge),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onResetMewo,
                enabled = mewoCount > 0,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("mewo_tab_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.mewo_reset_label),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun CatchThePingCard(liveSnapshot: LiveMonitorSnapshot) {
    var stage by remember { mutableStateOf(PingGameStage.IDLE) }
    var roundId by remember { mutableIntStateOf(0) }
    var readyTimestampNs by remember { mutableLongStateOf(0L) }
    var lastReactionMs by remember { mutableStateOf<Long?>(null) }
    var bestReactionMs by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(stage, roundId) {
        if (stage == PingGameStage.WAITING) {
            delay(Random.nextLong(1200L, 3000L))
            readyTimestampNs = System.nanoTime()
            stage = PingGameStage.READY
        }
    }

    val boxColor by animateColorAsState(
        targetValue = when (stage) {
            PingGameStage.READY -> MaterialTheme.colorScheme.primary
            PingGameStage.WAITING -> MaterialTheme.colorScheme.surfaceVariant
            else -> MaterialTheme.colorScheme.background
        },
        animationSpec = tween(160),
        label = "ping_game_bg"
    )
    val boxTextColor = if (stage == PingGameStage.READY) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.mewo_ping_game_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.mewo_ping_game_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 84.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(
                        role = Role.Button,
                        onClick = {
                            when (stage) {
                                PingGameStage.IDLE,
                                PingGameStage.TOO_EARLY,
                                PingGameStage.RESULT -> {
                                    roundId++
                                    stage = PingGameStage.WAITING
                                }

                                PingGameStage.WAITING -> {
                                    stage = PingGameStage.TOO_EARLY
                                }

                                PingGameStage.READY -> {
                                    val elapsedMs = ((System.nanoTime() - readyTimestampNs) / 1_000_000L)
                                        .coerceAtLeast(1L)
                                    lastReactionMs = elapsedMs
                                    val currentBest = bestReactionMs
                                    if (currentBest == null || elapsedMs < currentBest) {
                                        bestReactionMs = elapsedMs
                                    }
                                    stage = PingGameStage.RESULT
                                }
                            }
                        }
                    )
                    .testTag("catch_ping_pad"),
                shape = MaterialTheme.shapes.small,
                color = boxColor,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (stage == PingGameStage.READY) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                )
            ) {
                Box(
                    modifier = Modifier.padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val prompt = when (stage) {
                        PingGameStage.IDLE -> stringResource(R.string.mewo_ping_game_idle)
                        PingGameStage.WAITING -> stringResource(R.string.mewo_ping_game_wait)
                        PingGameStage.READY -> stringResource(R.string.mewo_ping_game_tap)
                        PingGameStage.TOO_EARLY -> stringResource(R.string.mewo_ping_game_early)
                        PingGameStage.RESULT -> stringResource(
                            R.string.mewo_ping_game_result,
                            lastReactionMs ?: 0L
                        )
                    }
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.titleMedium,
                        color = boxTextColor,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (bestReactionMs != null || liveSnapshot.lastPingLatencyMs != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = bestReactionMs?.let {
                            stringResource(R.string.mewo_ping_game_best, it)
                        } ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = liveSnapshot.lastPingLatencyMs?.let {
                            stringResource(R.string.mewo_ping_game_google_ref, it)
                        } ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (stage == PingGameStage.RESULT || stage == PingGameStage.TOO_EARLY) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        roundId++
                        stage = PingGameStage.WAITING
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("catch_ping_retry")
                ) {
                    Text(
                        text = stringResource(R.string.mewo_ping_game_retry),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
