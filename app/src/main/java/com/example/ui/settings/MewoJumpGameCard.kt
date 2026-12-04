package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarOutline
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.MewoAudioPlayer
import com.example.audio.MewoSound
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class JumpStage {
    IDLE,
    RUNNING,
    GAME_OVER
}

private data class JumpObstacle(
    val xNorm: Float,
    val radiusNorm: Float,
    val isTall: Boolean,
    val cleared: Boolean = false
)

private data class JumpStar(
    val xNorm: Float,
    val yAboveGroundNorm: Float,
    val collected: Boolean = false
)

@Composable
fun MewoJumpGameCard(
    bestScore: Int,
    onRecordScore: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var stage by remember { mutableStateOf(JumpStage.IDLE) }
    var score by remember { mutableIntStateOf(0) }
    var catY by remember { mutableFloatStateOf(0f) } // height above ground [0..1]
    var catVelocity by remember { mutableFloatStateOf(0f) }
    var jumpsUsed by remember { mutableIntStateOf(0) }
    var obstacles by remember { mutableStateOf<List<JumpObstacle>>(emptyList()) }
    var stars by remember { mutableStateOf<List<JumpStar>>(emptyList()) }
    var spawnCooldown by remember { mutableFloatStateOf(0.8f) }

    fun startRun() {
        score = 0
        catY = 0f
        catVelocity = 0f
        jumpsUsed = 0
        obstacles = listOf(JumpObstacle(xNorm = 0.95f, radiusNorm = 0.045f, isTall = false))
        stars = listOf(JumpStar(xNorm = 1.25f, yAboveGroundNorm = 0.34f))
        spawnCooldown = 0.7f
        stage = JumpStage.RUNNING
    }

    fun triggerJump() {
        when (stage) {
            JumpStage.IDLE, JumpStage.GAME_OVER -> startRun()
            JumpStage.RUNNING -> {
                if (jumpsUsed < 2) {
                    catVelocity = if (jumpsUsed == 0) 2.25f else 1.95f
                    jumpsUsed++
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    MewoAudioPlayer.playChime(if (jumpsUsed == 1) 1 else 3)
                }
            }
        }
    }

    LaunchedEffect(stage) {
        if (stage != JumpStage.RUNNING) return@LaunchedEffect
        val dt = 0.016f
        val gravity = 6.2f
        while (isActive && stage == JumpStage.RUNNING) {
            val speed = (0.68f + score * 0.018f).coerceAtMost(1.35f)
            catY += catVelocity * dt
            catVelocity -= gravity * dt
            if (catY <= 0f) {
                catY = 0f
                catVelocity = 0f
                jumpsUsed = 0
            }

            var currentScore = score
            val nextObstacles = ArrayList<JumpObstacle>(obstacles.size)
            var hit = false

            for (obs in obstacles) {
                val nx = obs.xNorm - speed * dt
                if (nx < -0.1f) continue
                var cleared = obs.cleared
                if (!cleared && nx < 0.14f) {
                    cleared = true
                    currentScore += 1
                }
                val obsHeight = if (obs.isTall) 0.24f else 0.16f
                if (kotlin.math.abs(nx - 0.20f) < 0.065f && catY < obsHeight) {
                    hit = true
                }
                nextObstacles.add(obs.copy(xNorm = nx, cleared = cleared))
            }

            val nextStars = ArrayList<JumpStar>(stars.size)
            for (star in stars) {
                val nx = star.xNorm - speed * 0.92f * dt
                if (nx < -0.1f || star.collected) continue
                val dy = kotlin.math.abs(catY + 0.10f - star.yAboveGroundNorm)
                if (kotlin.math.abs(nx - 0.20f) < 0.08f && dy < 0.16f) {
                    currentScore += 2
                    MewoAudioPlayer.playSound(MewoSound.CHIRP)
                } else {
                    nextStars.add(star.copy(xNorm = nx))
                }
            }

            spawnCooldown -= dt
            if (spawnCooldown <= 0f) {
                val tall = currentScore >= 4 && Random.nextBoolean()
                nextObstacles.add(
                    JumpObstacle(
                        xNorm = 1.10f,
                        radiusNorm = if (tall) 0.052f else 0.042f,
                        isTall = tall
                    )
                )
                if (Random.nextFloat() < 0.65f) {
                    nextStars.add(
                        JumpStar(
                            xNorm = 1.32f,
                            yAboveGroundNorm = if (Random.nextBoolean()) 0.36f else 0.50f
                        )
                    )
                }
                spawnCooldown = Random.nextFloat() * 0.55f + (0.95f - (currentScore * 0.012f)).coerceAtLeast(0.55f)
            }

            if (currentScore != score) {
                score = currentScore
                onRecordScore(currentScore)
            }
            obstacles = nextObstacles
            stars = nextStars

            if (hit) {
                onRecordScore(score)
                MewoAudioPlayer.playSound(MewoSound.MRRP)
                stage = JumpStage.GAME_OVER
                break
            }

            delay(16L)
        }
    }

    val accent = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceBg = MaterialTheme.colorScheme.background
    val starColor = MaterialTheme.colorScheme.tertiary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_jump_game_card"),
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
                        imageVector = Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mewo_jump_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(R.string.mewo_jump_best, maxOf(bestScore, score)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.mewo_jump_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(surfaceBg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { triggerJump() }
                    )
                    .testTag("mewo_jump_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val groundY = h * 0.80f

                    // Ground line
                    drawLine(
                        color = outlineColor,
                        start = Offset(0f, groundY),
                        end = Offset(w, groundY),
                        strokeWidth = 2.dp.toPx()
                    )

                    // Yarn obstacles
                    obstacles.forEach { obs ->
                        val cx = w * obs.xNorm
                        val radius = w * obs.radiusNorm
                        val cy = if (obs.isTall) groundY - radius * 1.4f else groundY - radius
                        drawCircle(
                            color = outlineColor.copy(alpha = 0.85f),
                            radius = radius,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                        drawLine(
                            color = accent.copy(alpha = 0.7f),
                            start = Offset(cx - radius * 0.6f, cy - radius * 0.3f),
                            end = Offset(cx + radius * 0.6f, cy + radius * 0.4f),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }

                    // Collectible stars
                    stars.forEach { star ->
                        val sx = w * star.xNorm
                        val sy = groundY - star.yAboveGroundNorm * (h * 0.65f)
                        val starPath = Path()
                        val outerR = 8.dp.toPx()
                        val innerR = 3.6.dp.toPx()
                        for (pt in 0 until 8) {
                            val r = if (pt % 2 == 0) outerR else innerR
                            val a = Math.toRadians(pt * 45.0 - 90.0)
                            val px = sx + (r * cos(a)).toFloat()
                            val py = sy + (r * sin(a)).toFloat()
                            if (pt == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                        }
                        starPath.close()
                        drawPath(starPath, color = starColor)
                    }

                    // Minimalist jumping cat at x = 0.20f
                    val catX = w * 0.20f
                    val catRadius = 15.dp.toPx()
                    val catBottomY = groundY - (catY * (h * 0.60f))
                    val catCy = catBottomY - catRadius

                    val head = Path().apply {
                        moveTo(catX - catRadius * 0.72f, catCy - catRadius * 0.2f)
                        lineTo(catX - catRadius * 0.68f, catCy - catRadius * 1.05f)
                        lineTo(catX - catRadius * 0.2f, catCy - catRadius * 0.58f)
                        lineTo(catX + catRadius * 0.2f, catCy - catRadius * 0.58f)
                        lineTo(catX + catRadius * 0.68f, catCy - catRadius * 1.05f)
                        lineTo(catX + catRadius * 0.72f, catCy - catRadius * 0.2f)
                        cubicTo(
                            catX + catRadius * 0.9f, catCy + catRadius * 0.65f,
                            catX + catRadius * 0.45f, catCy + catRadius * 0.9f,
                            catX, catCy + catRadius * 0.9f
                        )
                        cubicTo(
                            catX - catRadius * 0.45f, catCy + catRadius * 0.9f,
                            catX - catRadius * 0.9f, catCy + catRadius * 0.65f,
                            catX - catRadius * 0.72f, catCy - catRadius * 0.2f
                        )
                        close()
                    }
                    drawPath(head, color = accent.copy(alpha = 0.18f))
                    drawPath(
                        head,
                        color = accent,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawCircle(color = accent, radius = 2.dp.toPx(), center = Offset(catX - 4.5.dp.toPx(), catCy + 1.dp.toPx()))
                    drawCircle(color = accent, radius = 2.dp.toPx(), center = Offset(catX + 4.5.dp.toPx(), catCy + 1.dp.toPx()))
                }

                if (stage != JumpStage.RUNNING) {
                    Text(
                        text = if (stage == JumpStage.GAME_OVER) {
                            stringResource(R.string.mewo_jump_over, score)
                        } else {
                            stringResource(R.string.mewo_jump_idle)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.mewo_jump_score, score),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = { startRun() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("mewo_jump_start_button")
                ) {
                    Text(
                        text = stringResource(
                            if (stage == JumpStage.GAME_OVER) R.string.mewo_jump_retry else R.string.mewo_jump_start
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
