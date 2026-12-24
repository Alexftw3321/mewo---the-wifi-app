package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ConnectionVisualState
import com.example.ui.ServerStatusUiState
import com.example.ui.theme.DialRingStyle
import com.example.ui.theme.StatusLabelMode
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val DialEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val EAR_MID_ANGLES = doubleArrayOf(-128.0, -52.0)
private val BLUSH_SIDES = floatArrayOf(-1f, 1f)
private val WHISKER_ANGLES = doubleArrayOf(-14.0, 0.0, 14.0, 166.0, 180.0, 194.0)
private val GLINT_ANGLES = doubleArrayOf(-155.0, -90.0, -25.0, 28.0, 152.0)
private val SPARK_SPOTS = arrayOf(
    -0.37f to -0.26f,
    0.38f to -0.22f,
    -0.42f to 0.08f,
    0.41f to -0.02f,
    -0.28f to 0.35f,
    0.22f to -0.39f
)
private val PAW_DOT_SPECS = arrayOf(
    Triple(-0.085f, -0.045f, 0.025f),
    Triple(-0.032f, -0.075f, 0.027f),
    Triple(0.032f, -0.075f, 0.027f),
    Triple(0.085f, -0.045f, 0.025f)
)
private val PAW_TICK_OFFSETS = doubleArrayOf(-4.5, 0.0, 4.5)
private val SONAR_SCALES = floatArrayOf(1.06f, 0.94f, 0.82f)
private val NEKO_UNIT_X = FloatArray(6) { i ->
    val rad = Math.toRadians(-90.0 + i * 60.0)
    val rScale = if (i % 2 == 0) 1.02f else 0.94f
    (rScale * cos(rad)).toFloat()
}
private val NEKO_UNIT_Y = FloatArray(6) { i ->
    val rad = Math.toRadians(-90.0 + i * 60.0)
    val rScale = if (i % 2 == 0) 1.02f else 0.94f
    (rScale * sin(rad)).toFloat()
}

@Composable
fun ServerStatusDial(
    uiState: ServerStatusUiState,
    dialSize: Dp,
    onDialClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val speedMult = uiState.animationSpeedMode.durationMultiplier
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = tween(durationMillis = (200f * speedMult).roundToInt().coerceAtLeast(60), easing = DialEaseOut),
        label = "dial_press_scale"
    )

    val outerProgressState = animateFloatAsState(
        targetValue = uiState.outerProgress,
        animationSpec = tween(durationMillis = (700f * speedMult).roundToInt().coerceAtLeast(180), easing = DialEaseOut),
        label = "outer_progress"
    )

    val seg1Lit = 1 in uiState.litSegments
    val seg2Lit = 2 in uiState.litSegments
    val seg3Lit = 3 in uiState.litSegments

    val segDuration = (160f * speedMult).roundToInt().coerceAtLeast(60)
    val seg1ProgressState = animateFloatAsState(
        targetValue = if (seg1Lit) 1f else 0f,
        animationSpec = if (!seg1Lit && uiState.instantOff) snap() else tween(segDuration, easing = FastOutSlowInEasing),
        label = "seg1_lit"
    )
    val seg2ProgressState = animateFloatAsState(
        targetValue = if (seg2Lit) 1f else 0f,
        animationSpec = if (!seg2Lit && uiState.instantOff) snap() else tween(segDuration, easing = FastOutSlowInEasing),
        label = "seg2_lit"
    )
    val seg3ProgressState = animateFloatAsState(
        targetValue = if (seg3Lit) 1f else 0f,
        animationSpec = if (!seg3Lit && uiState.instantOff) snap() else tween(segDuration, easing = FastOutSlowInEasing),
        label = "seg3_lit"
    )

    val pulseAlphaState = if (uiState.onlinePulseEnabled) {
        val pulseTransition = rememberInfiniteTransition(label = "online_segment_glow")
        pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.88f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = (1100f * speedMult).roundToInt().coerceAtLeast(350), easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )
    } else null

    val furryTransition = if (uiState.furryModeEnabled) {
        rememberInfiniteTransition(label = "furry_dial_motion")
    } else null
    val tailWagState = furryTransition?.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (900f * speedMult).roundToInt().coerceAtLeast(320), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "furry_tail_wag"
    )
    val particlePhaseState = if (furryTransition != null &&
        (uiState.visualState == ConnectionVisualState.ONLINE || uiState.visualState == ConnectionVisualState.CONNECTING)
    ) {
        furryTransition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = (12000f * speedMult).roundToInt().coerceAtLeast(4500), easing = androidx.compose.animation.core.LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "furry_particle_phase"
        )
    } else null

    val reusableEarPath = remember { Path() }
    val reusableInnerEarPath = remember { Path() }
    val reusableTailPath = remember { Path() }
    val reusableHeartPath = remember { Path() }

    val burstProgress = remember { androidx.compose.animation.core.Animatable(1f) }
    var burstCount by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(burstCount) {
        if (burstCount > 0) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 760, easing = androidx.compose.animation.core.LinearEasing)
            )
        }
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = MaterialTheme.colorScheme.primary
    val accentSparkleColor = MaterialTheme.colorScheme.onBackground

    val statusDescriptionLabel = when (uiState.visualState) {
        ConnectionVisualState.OFFLINE -> stringResource(R.string.status_offline_title)
        ConnectionVisualState.CONNECTING -> stringResource(R.string.status_connecting_subtitle)
        ConnectionVisualState.ONLINE -> stringResource(R.string.status_online_title)
        ConnectionVisualState.STOPPED -> stringResource(R.string.status_stopped_subtitle)
    }
    val dialContentDescription = stringResource(R.string.cd_status_dial, statusDescriptionLabel)

    Box(
        modifier = modifier
            .size(dialSize)
            .graphicsLayer {
                val scale = pressScaleState.value
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = activeColor),
                role = Role.Button,
                onClick = {
                    if (uiState.furryModeEnabled) {
                        burstCount++
                    }
                    onDialClick()
                }
            )
            .semantics {
                contentDescription = dialContentDescription
            }
            .testTag("status_dial"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val animatedOuterProgress = outerProgressState.value
            val seg1Progress = seg1ProgressState.value
            val seg2Progress = seg2ProgressState.value
            val seg3Progress = seg3ProgressState.value
            val effectivePulse = pulseAlphaState?.value ?: 1f
            val tailWag = tailWagState?.value ?: 0f
            val particlePhase = particlePhaseState?.value ?: 0f
            val canvasSize = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val ringScale = when {
                uiState.furryModeEnabled -> 0.82f
                uiState.catEarsEnabled || uiState.dialKittyHaloEnabled -> 0.87f
                else -> 1f
            }

            val outerRadius = canvasSize * (130f / 320f) * ringScale
            val outerStrokeFactor = when (uiState.dialRingStyle) {
                DialRingStyle.CLASSIC -> 32f / 320f
                DialRingStyle.SLIM -> 16f / 320f
                DialRingStyle.SOFT_HALO -> 28f / 320f
                DialRingStyle.RADAR_SEGMENTS -> 24f / 320f
                DialRingStyle.ORBIT_DOTS -> 20f / 320f
                DialRingStyle.DOUBLE_PULSE -> 18f / 320f
                DialRingStyle.PAW_CROWN -> 26f / 320f
                DialRingStyle.COSMIC_NEBULA -> 22f / 320f
                DialRingStyle.HEARTBEAT_RING -> 20f / 320f
                DialRingStyle.CAT_PAW_TICKS -> 22f / 320f
                DialRingStyle.AURORA_DOUBLE -> 20f / 320f
                DialRingStyle.NEKO_CONSTELLATION -> 20f / 320f
                DialRingStyle.HEX_GRID -> 24f / 320f
                DialRingStyle.SONAR_RIPPLE -> 18f / 320f
                DialRingStyle.SOLAR_FLARE -> 20f / 320f
            }
            val outerStrokeWidth = canvasSize * outerStrokeFactor * ringScale
            val outerTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            val outerArcSize = Size(outerRadius * 2f, outerRadius * 2f)

            if (uiState.catEarsEnabled || uiState.furryModeEnabled) {
                val earLit = animatedOuterProgress.coerceIn(0f, 1f)
                val earStrokeColor = lerp(trackColor, activeColor, earLit)
                val earStrokeWidth = (outerStrokeWidth * 0.42f).coerceAtLeast(3.dp.toPx())
                val earBaseRadius = outerRadius + outerStrokeWidth * 0.28f
                val earTipRadius = canvasSize * (if (uiState.furryModeEnabled) 0.468f else 0.486f)

                for (midDeg in EAR_MID_ANGLES) {
                    val startRad = Math.toRadians(midDeg - 15.0)
                    val tipRad = Math.toRadians(midDeg)
                    val endRad = Math.toRadians(midDeg + 15.0)

                    val startPt = Offset(
                        center.x + (earBaseRadius * cos(startRad)).toFloat(),
                        center.y + (earBaseRadius * sin(startRad)).toFloat()
                    )
                    val tipPt = Offset(
                        center.x + (earTipRadius * cos(tipRad)).toFloat(),
                        center.y + (earTipRadius * sin(tipRad)).toFloat()
                    )
                    val endPt = Offset(
                        center.x + (earBaseRadius * cos(endRad)).toFloat(),
                        center.y + (earBaseRadius * sin(endRad)).toFloat()
                    )
                    reusableEarPath.reset()
                    reusableEarPath.moveTo(startPt.x, startPt.y)
                    reusableEarPath.lineTo(tipPt.x, tipPt.y)
                    reusableEarPath.lineTo(endPt.x, endPt.y)
                    drawPath(
                        path = reusableEarPath,
                        color = earStrokeColor.copy(alpha = 0.14f * earLit.coerceAtLeast(0.35f))
                    )
                    drawPath(
                        path = reusableEarPath,
                        color = earStrokeColor,
                        style = Stroke(
                            width = earStrokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    if (uiState.furryModeEnabled) {
                        val innerStart = Offset(
                            center.x + ((earBaseRadius + outerStrokeWidth * 0.12f) * cos(Math.toRadians(midDeg - 8.5))).toFloat(),
                            center.y + ((earBaseRadius + outerStrokeWidth * 0.12f) * sin(Math.toRadians(midDeg - 8.5))).toFloat()
                        )
                        val innerTip = Offset(
                            center.x + ((earTipRadius - outerStrokeWidth * 0.65f) * cos(tipRad)).toFloat(),
                            center.y + ((earTipRadius - outerStrokeWidth * 0.65f) * sin(tipRad)).toFloat()
                        )
                        val innerEnd = Offset(
                            center.x + ((earBaseRadius + outerStrokeWidth * 0.12f) * cos(Math.toRadians(midDeg + 8.5))).toFloat(),
                            center.y + ((earBaseRadius + outerStrokeWidth * 0.12f) * sin(Math.toRadians(midDeg + 8.5))).toFloat()
                        )
                        reusableInnerEarPath.reset()
                        reusableInnerEarPath.moveTo(innerStart.x, innerStart.y)
                        reusableInnerEarPath.lineTo(innerTip.x, innerTip.y)
                        reusableInnerEarPath.lineTo(innerEnd.x, innerEnd.y)
                        reusableInnerEarPath.close()
                        drawPath(
                            path = reusableInnerEarPath,
                            color = activeColor.copy(alpha = (0.34f + 0.2f * earLit) * effectivePulse)
                        )
                    }
                }
            }

            if (uiState.furryModeEnabled) {
                val tailLit = animatedOuterProgress.coerceIn(0.35f, 1f)
                val tailColor = lerp(trackColor, activeColor, tailLit)
                val baseRad = Math.toRadians(52.0)
                val baseR = outerRadius + outerStrokeWidth * 0.35f
                val tailStart = Offset(
                    center.x + (baseR * cos(baseRad)).toFloat(),
                    center.y + (baseR * sin(baseRad)).toFloat()
                )
                val wagPx = canvasSize * 0.048f * tailWag
                val tailCtrl = Offset(
                    center.x + canvasSize * 0.39f + wagPx * 0.45f,
                    center.y + canvasSize * 0.35f - wagPx * 0.5f
                )
                val tailTip = Offset(
                    center.x + canvasSize * 0.455f + wagPx * 0.35f,
                    center.y + canvasSize * 0.145f - wagPx * 0.7f
                )
                reusableTailPath.reset()
                reusableTailPath.moveTo(tailStart.x, tailStart.y)
                reusableTailPath.quadraticTo(tailCtrl.x, tailCtrl.y, tailTip.x, tailTip.y)
                drawPath(
                    path = reusableTailPath,
                    color = tailColor,
                    style = Stroke(
                        width = (outerStrokeWidth * 0.46f).coerceAtLeast(5.dp.toPx()),
                        cap = StrokeCap.Round
                    )
                )
                drawCircle(
                    color = activeColor.copy(alpha = 0.85f * effectivePulse),
                    radius = (outerStrokeWidth * 0.24f).coerceAtLeast(3.dp.toPx()),
                    center = tailTip
                )

                // Cute blush marks on left/right inside the dial face
                val blushColor = activeColor.copy(alpha = 0.28f * effectivePulse)
                val blushY = center.y + canvasSize * 0.03f
                val blushDx = canvasSize * 0.19f
                val blushLen = canvasSize * 0.034f
                for (side in BLUSH_SIDES) {
                    val bx = center.x + side * blushDx
                    drawLine(
                        color = blushColor,
                        start = Offset(bx - blushLen, blushY + canvasSize * 0.006f),
                        end = Offset(bx + blushLen, blushY - canvasSize * 0.006f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Dynamic non-circular furry particles (Lissajous paws, rising swaying hearts, twinkling sparkles)
                if (uiState.visualState == ConnectionVisualState.ONLINE || uiState.visualState == ConnectionVisualState.CONNECTING) {
                    val pawDotR = (canvasSize * 0.011f).coerceAtLeast(2.dp.toPx())
                    // Layer 1: Figure-8 / Lissajous weaving paws
                    for (i in 0 until 3) {
                        val phase = particlePhase + i * 2.094f
                        val weaveX = sin(phase.toDouble()).toFloat() * canvasSize * 0.415f
                        val weaveY = (sin((phase * 2.0).toDouble()).toFloat() * canvasSize * 0.16f) +
                            (cos((phase * 3.0).toDouble()).toFloat() * canvasSize * 0.045f)
                        val px = center.x + weaveX
                        val py = center.y + weaveY + (if (i == 1) -canvasSize * 0.19f else canvasSize * 0.14f)
                        val alphaWave = (0.35f + 0.42f * ((cos((phase * 2.0).toDouble()).toFloat() + 1f) * 0.5f)) * effectivePulse
                        val miniColor = activeColor.copy(alpha = alphaWave.coerceIn(0.18f, 0.85f))
                        val scalePop = 0.85f + 0.35f * ((sin((phase * 3.0).toDouble()).toFloat() + 1f) * 0.5f)
                        val r = pawDotR * scalePop
                        drawCircle(color = miniColor, radius = r * 1.25f, center = Offset(px, py))
                        drawCircle(color = miniColor, radius = r * 0.6f, center = Offset(px - r * 1.1f, py - r * 1.2f))
                        drawCircle(color = miniColor, radius = r * 0.6f, center = Offset(px, py - r * 1.5f))
                        drawCircle(color = miniColor, radius = r * 0.6f, center = Offset(px + r * 1.1f, py - r * 1.2f))
                    }

                    // Layer 2: Floating swaying hearts rising along S-curves
                    val heartBaseR = (canvasSize * 0.017f).coerceAtLeast(3.5.dp.toPx())
                    for (i in 0 until 4) {
                        val life = ((particlePhase / (Math.PI * 2.0).toFloat()) * (if (i % 2 == 0) 2f else 1f) + i * 0.27f) % 1f
                        val startX = center.x + (if (i % 2 == 0) -1f else 1f) * canvasSize * (0.28f + (i / 2) * 0.11f)
                        val swayX = sin((life * Math.PI * 3.0 + i * 1.4).toDouble()).toFloat() * canvasSize * 0.055f
                        val hx = startX + swayX
                        val hy = center.y + canvasSize * 0.33f - life * canvasSize * 0.68f
                        val fade = sin((life * Math.PI).toDouble()).toFloat().coerceIn(0f, 1f)
                        val hs = heartBaseR * (0.65f + 0.55f * fade)
                        val heartColor = activeColor.copy(alpha = 0.72f * fade * effectivePulse)
                        reusableHeartPath.reset()
                        reusableHeartPath.moveTo(hx, hy + hs * 0.9f)
                        reusableHeartPath.cubicTo(hx - hs * 1.4f, hy + hs * 0.1f, hx - hs * 1.1f, hy - hs * 1.0f, hx, hy - hs * 0.3f)
                        reusableHeartPath.cubicTo(hx + hs * 1.1f, hy - hs * 1.0f, hx + hs * 1.4f, hy + hs * 0.1f, hx, hy + hs * 0.9f)
                        reusableHeartPath.close()
                        drawPath(path = reusableHeartPath, color = heartColor)
                    }

                    // Layer 3: Twinkling 4-point sparkles popping at varied spots
                    for (idx in SPARK_SPOTS.indices) {
                        val (xf, yf) = SPARK_SPOTS[idx]
                        val localT = ((particlePhase / (Math.PI * 2.0).toFloat()) * 3f + idx * 0.19f) % 1f
                        val twinkle = sin((localT * Math.PI).toDouble()).toFloat().coerceIn(0f, 1f)
                        if (twinkle > 0.06f) {
                            val sx = center.x + xf * canvasSize
                            val sy = center.y + yf * canvasSize
                            val arm = canvasSize * (0.012f + 0.020f * twinkle)
                            val sc = (if (idx % 2 == 0) activeColor else accentSparkleColor)
                                .copy(alpha = 0.85f * twinkle)
                            drawLine(sc, Offset(sx - arm, sy), Offset(sx + arm, sy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(sc, Offset(sx, sy - arm), Offset(sx, sy + arm), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(sc, radius = 1.6.dp.toPx() * twinkle, center = Offset(sx, sy))
                        }
                    }
                }

                // Ballistic tap/boop burst with gravity & varied shapes
                if (burstProgress.value < 0.99f) {
                    val t = burstProgress.value
                    val fade = (1f - t) * (1f - t * 0.3f)
                    val burstR = (canvasSize * 0.014f).coerceAtLeast(3.dp.toPx())
                    for (i in 0 until 12) {
                        val angleDeg = -155f + (i * 29f) + (burstCount % 3) * 7f
                        val rad = Math.toRadians(angleDeg.toDouble())
                        val speed = canvasSize * (0.30f + (i % 4) * 0.075f)
                        val vx = cos(rad).toFloat() * speed
                        val vy = sin(rad).toFloat() * speed - canvasSize * 0.08f
                        val gravity = canvasSize * 0.52f
                        val bx = center.x + vx * t
                        val by = center.y + vy * t + 0.5f * gravity * t * t
                        val col = (if (i % 3 == 0) accentSparkleColor else activeColor).copy(alpha = fade.coerceIn(0f, 1f))
                        when (i % 3) {
                            0 -> {
                                // Mini heart
                                val hs = burstR * (1f - t * 0.3f)
                                reusableHeartPath.reset()
                                reusableHeartPath.moveTo(bx, by + hs * 0.9f)
                                reusableHeartPath.cubicTo(bx - hs * 1.4f, by + hs * 0.1f, bx - hs * 1.1f, by - hs * 1.0f, bx, by - hs * 0.3f)
                                reusableHeartPath.cubicTo(bx + hs * 1.1f, by - hs * 1.0f, bx + hs * 1.4f, by + hs * 0.1f, bx, by + hs * 0.9f)
                                reusableHeartPath.close()
                                drawPath(reusableHeartPath, color = col)
                            }
                            1 -> {
                                // 4-point star
                                val arm = burstR * 1.35f * (1f - t * 0.25f)
                                drawLine(col, Offset(bx - arm, by), Offset(bx + arm, by), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(col, Offset(bx, by - arm), Offset(bx, by + arm), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                            }
                            else -> {
                                // Mini paw dot
                                val pr = burstR * 0.72f * (1f - t * 0.35f)
                                drawCircle(col, radius = pr, center = Offset(bx, by))
                                drawCircle(col, radius = pr * 0.5f, center = Offset(bx - pr * 0.9f, by - pr * 1.1f))
                                drawCircle(col, radius = pr * 0.5f, center = Offset(bx + pr * 0.9f, by - pr * 1.1f))
                            }
                        }
                    }
                }
            }

            if (uiState.dialWhiskersEnabled) {
                val whiskerLit = animatedOuterProgress.coerceIn(0f, 1f)
                val whiskerColor = lerp(trackColor, activeColor, whiskerLit)
                val whiskerWidth = (outerStrokeWidth * 0.24f).coerceAtLeast(2.dp.toPx())
                val innerEdgeR = outerRadius + outerStrokeWidth * 0.45f
                val outerEdgeR = (outerRadius + outerStrokeWidth * 1.05f).coerceAtMost(canvasSize * 0.49f)
                for (deg in WHISKER_ANGLES) {
                    val rad = Math.toRadians(deg)
                    drawLine(
                        color = whiskerColor.copy(alpha = 0.85f),
                        start = Offset(
                            center.x + (innerEdgeR * cos(rad)).toFloat(),
                            center.y + (innerEdgeR * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (outerEdgeR * cos(rad)).toFloat(),
                            center.y + (outerEdgeR * sin(rad)).toFloat()
                        ),
                        strokeWidth = whiskerWidth,
                        cap = StrokeCap.Round
                    )
                }
            }

            if (uiState.dialKittyHaloEnabled) {
                val haloLit = animatedOuterProgress.coerceIn(0f, 1f)
                val haloColor = lerp(trackColor, activeColor, haloLit)
                val haloW = outerRadius * 0.72f
                val haloH = outerStrokeWidth * 0.62f
                val haloTop = center.y - outerRadius - outerStrokeWidth * 1.12f
                drawOval(
                    color = haloColor.copy(alpha = 0.20f * effectivePulse),
                    topLeft = Offset(center.x - haloW * 0.5f, haloTop - haloH * 0.5f),
                    size = Size(haloW, haloH),
                    style = Stroke(width = (outerStrokeWidth * 0.42f).coerceAtLeast(3.dp.toPx()))
                )
                drawOval(
                    color = haloColor.copy(alpha = 0.92f * effectivePulse),
                    topLeft = Offset(center.x - haloW * 0.5f, haloTop - haloH * 0.5f),
                    size = Size(haloW, haloH),
                    style = Stroke(width = (outerStrokeWidth * 0.22f).coerceAtLeast(1.8.dp.toPx()))
                )
            }

            if (uiState.dialStarlightAuraEnabled && animatedOuterProgress > 0.1f) {
                val glintR = (outerRadius + outerStrokeWidth * 0.9f).coerceAtMost(canvasSize * 0.485f)
                val starSize = (canvasSize * 0.022f)
                val glintColor = activeColor.copy(alpha = 0.72f * effectivePulse)
                for (deg in GLINT_ANGLES) {
                    val rad = Math.toRadians(deg)
                    val sx = center.x + (glintR * cos(rad)).toFloat()
                    val sy = center.y + (glintR * sin(rad)).toFloat()
                    drawLine(
                        color = glintColor,
                        start = Offset(sx - starSize, sy),
                        end = Offset(sx + starSize, sy),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = glintColor,
                        start = Offset(sx, sy - starSize),
                        end = Offset(sx, sy + starSize),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            if (uiState.dialCenterGlowEnabled && uiState.visualState != ConnectionVisualState.STOPPED) {
                val glowStrength = when (uiState.visualState) {
                    ConnectionVisualState.ONLINE -> 0.24f * effectivePulse
                    ConnectionVisualState.CONNECTING -> 0.14f
                    else -> 0.08f
                }
                val glowR = canvasSize * 0.34f * ringScale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeColor.copy(alpha = glowStrength),
                            Color.Transparent
                        ),
                        center = center,
                        radius = glowR
                    ),
                    radius = glowR,
                    center = center
                )
            }

            if (uiState.dialPawWatermarkEnabled) {
                val pawAlpha = if (uiState.visualState == ConnectionVisualState.STOPPED) 0.05f else 0.11f * effectivePulse
                val pawColor = activeColor.copy(alpha = pawAlpha)
                val padCenterY = center.y + canvasSize * 0.055f
                drawOval(
                    color = pawColor,
                    topLeft = Offset(center.x - canvasSize * 0.07f, padCenterY - canvasSize * 0.05f),
                    size = Size(canvasSize * 0.14f, canvasSize * 0.11f)
                )
                for ((dxF, dyF, rF) in PAW_DOT_SPECS) {
                    drawCircle(
                        color = pawColor,
                        radius = canvasSize * rF,
                        center = Offset(center.x + canvasSize * dxF, padCenterY + canvasSize * dyF)
                    )
                }
            }

            val outerSweep = 360f * animatedOuterProgress.coerceIn(0f, 1f)
            when (uiState.dialRingStyle) {
                DialRingStyle.RADAR_SEGMENTS -> {
                    val tickCount = 24
                    val stepDeg = 360f / tickCount
                    val tickSweep = stepDeg * 0.54f
                    for (i in 0 until tickCount) {
                        val tickStart = -90f + i * stepDeg
                        val lit = (i.toFloat() / tickCount.toFloat()) < animatedOuterProgress && outerSweep > 0.1f
                        drawArc(
                            color = if (lit) activeColor else trackColor,
                            startAngle = tickStart,
                            sweepAngle = tickSweep,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStrokeWidth, cap = StrokeCap.Butt)
                        )
                    }
                }

                DialRingStyle.ORBIT_DOTS -> {
                    drawCircle(
                        color = trackColor.copy(alpha = 0.55f),
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = outerStrokeWidth * 0.35f)
                    )
                    val dotCount = 18
                    val dotR = outerStrokeWidth * 0.44f
                    for (i in 0 until dotCount) {
                        val lit = (i.toFloat() / dotCount.toFloat()) < animatedOuterProgress && outerSweep > 0.1f
                        val deg = -90.0 + i * (360.0 / dotCount)
                        val rad = Math.toRadians(deg)
                        val dx = center.x + (outerRadius * cos(rad)).toFloat()
                        val dy = center.y + (outerRadius * sin(rad)).toFloat()
                        if (lit) {
                            drawCircle(
                                color = activeColor.copy(alpha = 0.22f * effectivePulse),
                                radius = dotR * 1.6f,
                                center = Offset(dx, dy)
                            )
                        }
                        drawCircle(
                            color = if (lit) activeColor else trackColor,
                            radius = dotR,
                            center = Offset(dx, dy)
                        )
                    }
                }

                DialRingStyle.DOUBLE_PULSE -> {
                    val ringGap = outerStrokeWidth * 0.72f
                    val outerRingR = outerRadius + ringGap * 0.35f
                    val innerRingR = outerRadius - ringGap * 0.48f
                    drawCircle(
                        color = trackColor,
                        radius = outerRingR,
                        center = center,
                        style = Stroke(width = outerStrokeWidth * 0.65f)
                    )
                    drawCircle(
                        color = trackColor.copy(alpha = 0.7f),
                        radius = innerRingR,
                        center = center,
                        style = Stroke(width = outerStrokeWidth * 0.45f)
                    )
                    if (outerSweep > 0.1f) {
                        drawArc(
                            color = activeColor,
                            startAngle = -90f,
                            sweepAngle = outerSweep,
                            useCenter = false,
                            topLeft = Offset(center.x - outerRingR, center.y - outerRingR),
                            size = Size(outerRingR * 2f, outerRingR * 2f),
                            style = Stroke(width = outerStrokeWidth * 0.65f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = activeColor.copy(alpha = 0.62f * effectivePulse),
                            startAngle = -90f,
                            sweepAngle = outerSweep,
                            useCenter = false,
                            topLeft = Offset(center.x - innerRingR, center.y - innerRingR),
                            size = Size(innerRingR * 2f, innerRingR * 2f),
                            style = Stroke(width = outerStrokeWidth * 0.45f, cap = StrokeCap.Round)
                        )
                    }
                }

                DialRingStyle.PAW_CROWN -> {
                    drawCircle(
                        color = trackColor,
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = outerStrokeWidth)
                    )
                    if (outerSweep > 0.1f) {
                        drawArc(
                            color = activeColor,
                            startAngle = -90f,
                            sweepAngle = outerSweep,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStrokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    val jewelCount = 12
                    val jewelBaseR = outerRadius + outerStrokeWidth * 0.55f
                    for (i in 0 until jewelCount) {
                        val lit = (i.toFloat() / jewelCount.toFloat()) < animatedOuterProgress && outerSweep > 0.1f
                        val rad = Math.toRadians(-90.0 + i * (360.0 / jewelCount))
                        val jx = center.x + (jewelBaseR * cos(rad)).toFloat()
                        val jy = center.y + (jewelBaseR * sin(rad)).toFloat()
                        drawCircle(
                            color = if (lit) activeColor else trackColor,
                            radius = outerStrokeWidth * 0.22f,
                            center = Offset(jx, jy)
                        )
                    }
                }

                DialRingStyle.COSMIC_NEBULA -> {
                    val arcCount = 6
                    val gapDeg = 14f
                    val sweepEach = (360f / arcCount) - gapDeg
                    for (i in 0 until arcCount) {
                        val startDeg = -90f + i * (360f / arcCount)
                        val lit = (i.toFloat() / arcCount.toFloat()) < animatedOuterProgress && outerSweep > 0.1f
                        if (lit) {
                            drawArc(
                                color = activeColor.copy(alpha = 0.22f * effectivePulse),
                                startAngle = startDeg,
                                sweepAngle = sweepEach,
                                useCenter = false,
                                topLeft = outerTopLeft,
                                size = outerArcSize,
                                style = Stroke(width = outerStrokeWidth * 1.75f, cap = StrokeCap.Round)
                            )
                        }
                        drawArc(
                            color = if (lit) activeColor else trackColor,
                            startAngle = startDeg,
                            sweepAngle = sweepEach,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStrokeWidth * 0.85f, cap = StrokeCap.Round)
                        )
                        val nodeRad = Math.toRadians((startDeg + sweepEach + gapDeg * 0.5f).toDouble())
                        val nx = center.x + (outerRadius * cos(nodeRad)).toFloat()
                        val ny = center.y + (outerRadius * sin(nodeRad)).toFloat()
                        drawCircle(
                            color = if (lit) activeColor else trackColor,
                            radius = outerStrokeWidth * 0.24f,
                            center = Offset(nx, ny)
                        )
                    }
                }

                DialRingStyle.HEARTBEAT_RING -> {
                    val pulseCount = 36
                    val stepDeg = 360.0 / pulseCount
                    for (i in 0 until pulseCount) {
                        val lit = (i.toFloat() / pulseCount.toFloat()) < animatedOuterProgress && outerSweep > 0.1f
                        val isPeak = i % 6 == 0 || i % 6 == 3
                        val rad = Math.toRadians(-90.0 + i * stepDeg)
                        val innerTickR = outerRadius - outerStrokeWidth * (if (isPeak) 0.58f else 0.24f)
                        val outerTickR = outerRadius + outerStrokeWidth * (if (isPeak) 0.62f else 0.24f)
                        drawLine(
                            color = if (lit) activeColor else trackColor,
                            start = Offset(
                                center.x + (innerTickR * cos(rad)).toFloat(),
                                center.y + (innerTickR * sin(rad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (outerTickR * cos(rad)).toFloat(),
                                center.y + (outerTickR * sin(rad)).toFloat()
                            ),
                            strokeWidth = if (isPeak) outerStrokeWidth * 0.22f else outerStrokeWidth * 0.14f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                DialRingStyle.CAT_PAW_TICKS -> {
                    val tickCount = 24
                    val stepDeg = 360.0 / tickCount
                    for (i in 0 until tickCount) {
                        val lit = (i.toFloat() / tickCount.toFloat()) < animatedOuterProgress && outerSweep > 0.1f
                        val deg = -90.0 + i * stepDeg
                        val rad = Math.toRadians(deg)
                        val r0 = outerRadius - outerStrokeWidth * 0.35f
                        val r1 = outerRadius + outerStrokeWidth * 0.35f
                        drawLine(
                            color = if (lit) activeColor else trackColor,
                            start = Offset(center.x + (r0 * cos(rad)).toFloat(), center.y + (r0 * sin(rad)).toFloat()),
                            end = Offset(center.x + (r1 * cos(rad)).toFloat(), center.y + (r1 * sin(rad)).toFloat()),
                            strokeWidth = outerStrokeWidth * 0.2f,
                            cap = StrokeCap.Round
                        )
                        if (i % 4 == 0) {
                            val pawColor = if (lit) activeColor else trackColor
                            val pawR = outerRadius + outerStrokeWidth * 0.72f
                            for (offsetDeg in PAW_TICK_OFFSETS) {
                                val padRad = Math.toRadians(deg + offsetDeg)
                                val padRadius = if (offsetDeg == 0.0) outerStrokeWidth * 0.16f else outerStrokeWidth * 0.12f
                                drawCircle(
                                    color = pawColor,
                                    radius = padRadius,
                                    center = Offset(
                                        center.x + (pawR * cos(padRad)).toFloat(),
                                        center.y + (pawR * sin(padRad)).toFloat()
                                    )
                                )
                            }
                        }
                    }
                }

                DialRingStyle.AURORA_DOUBLE -> {
                    drawCircle(
                        color = trackColor,
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = outerStrokeWidth * 0.8f)
                    )
                    val innerTraceR = outerRadius - outerStrokeWidth * 0.92f
                    val traceCount = 12
                    val traceStep = 360f / traceCount
                    for (i in 0 until traceCount) {
                        val lit = (i.toFloat() / traceCount.toFloat()) < animatedOuterProgress && outerSweep > 0.1f
                        drawArc(
                            color = if (lit) activeColor.copy(alpha = 0.65f * effectivePulse) else trackColor.copy(alpha = 0.55f),
                            startAngle = -90f + i * traceStep,
                            sweepAngle = traceStep * 0.48f,
                            useCenter = false,
                            topLeft = Offset(center.x - innerTraceR, center.y - innerTraceR),
                            size = Size(innerTraceR * 2f, innerTraceR * 2f),
                            style = Stroke(width = outerStrokeWidth * 0.24f, cap = StrokeCap.Round)
                        )
                    }
                    if (outerSweep > 0.1f) {
                        drawArc(
                            color = activeColor.copy(alpha = 0.22f * effectivePulse),
                            startAngle = -90f,
                            sweepAngle = outerSweep,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStrokeWidth * 1.65f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = activeColor,
                            startAngle = -90f,
                            sweepAngle = outerSweep,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStrokeWidth * 0.8f, cap = StrokeCap.Round)
                        )
                    }
                }

                DialRingStyle.NEKO_CONSTELLATION -> {
                    drawCircle(
                        color = trackColor.copy(alpha = 0.45f),
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = outerStrokeWidth * 0.28f)
                    )
                    val nodeCount = 6
                    for (i in 0 until nodeCount) {
                        val next = (i + 1) % nodeCount
                        val lit = (i.toFloat() / nodeCount.toFloat()) < animatedOuterProgress && outerSweep > 0.1f
                        val startPt = Offset(
                            center.x + outerRadius * NEKO_UNIT_X[i],
                            center.y + outerRadius * NEKO_UNIT_Y[i]
                        )
                        val endPt = Offset(
                            center.x + outerRadius * NEKO_UNIT_X[next],
                            center.y + outerRadius * NEKO_UNIT_Y[next]
                        )
                        if (lit) {
                            drawLine(
                                color = activeColor.copy(alpha = 0.24f * effectivePulse),
                                start = startPt,
                                end = endPt,
                                strokeWidth = outerStrokeWidth * 0.95f,
                                cap = StrokeCap.Round
                            )
                        }
                        drawLine(
                            color = if (lit) activeColor else trackColor,
                            start = startPt,
                            end = endPt,
                            strokeWidth = outerStrokeWidth * 0.42f,
                            cap = StrokeCap.Round
                        )
                    }
                    for (i in 0 until nodeCount) {
                        val lit = (i.toFloat() / nodeCount.toFloat()) < animatedOuterProgress && outerSweep > 0.1f
                        val pt = Offset(
                            center.x + outerRadius * NEKO_UNIT_X[i],
                            center.y + outerRadius * NEKO_UNIT_Y[i]
                        )
                        if (lit) {
                            drawCircle(
                                color = activeColor.copy(alpha = 0.28f * effectivePulse),
                                radius = outerStrokeWidth * 0.68f,
                                center = pt
                            )
                        }
                        drawCircle(
                            color = if (lit) activeColor else trackColor,
                            radius = outerStrokeWidth * 0.36f,
                            center = pt
                        )
                    }
                }

                DialRingStyle.HEX_GRID -> {
                    val blockCount = 12
                    val stepDeg = 360f / blockCount
                    val blockSweep = stepDeg * 0.72f
                    for (i in 0 until blockCount) {
                        val startDeg = -90f + i * stepDeg
                        val lit = (i.toFloat() / blockCount.toFloat()) < animatedOuterProgress && outerSweep > 0.1f
                        if (lit) {
                            drawArc(
                                color = activeColor.copy(alpha = 0.18f * effectivePulse),
                                startAngle = startDeg,
                                sweepAngle = blockSweep,
                                useCenter = false,
                                topLeft = outerTopLeft,
                                size = outerArcSize,
                                style = Stroke(width = outerStrokeWidth * 1.28f, cap = StrokeCap.Butt)
                            )
                        }
                        drawArc(
                            color = if (lit) activeColor else trackColor,
                            startAngle = startDeg,
                            sweepAngle = blockSweep,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStrokeWidth * 0.9f, cap = StrokeCap.Butt)
                        )
                    }
                }

                DialRingStyle.SONAR_RIPPLE -> {
                    for (idx in SONAR_SCALES.indices) {
                        val r = outerRadius * SONAR_SCALES[idx]
                        drawCircle(
                            color = trackColor.copy(alpha = 0.7f - idx * 0.18f),
                            radius = r,
                            center = center,
                            style = Stroke(width = outerStrokeWidth * (if (idx == 0) 0.56f else 0.34f))
                        )
                        if (outerSweep > 0.1f) {
                            drawArc(
                                color = activeColor.copy(alpha = (0.95f - idx * 0.28f) * effectivePulse),
                                startAngle = -90f,
                                sweepAngle = outerSweep,
                                useCenter = false,
                                topLeft = Offset(center.x - r, center.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(
                                    width = outerStrokeWidth * (if (idx == 0) 0.56f else 0.34f),
                                    cap = StrokeCap.Round
                                )
                            )
                        }
                    }
                }

                DialRingStyle.SOLAR_FLARE -> {
                    val rayCount = 28
                    val stepDeg = 360.0 / rayCount
                    for (i in 0 until rayCount) {
                        val lit = (i.toFloat() / rayCount.toFloat()) < animatedOuterProgress && outerSweep > 0.1f
                        val isLong = i % 2 == 0
                        val rad = Math.toRadians(-90.0 + i * stepDeg)
                        val r0 = outerRadius - outerStrokeWidth * 0.28f
                        val r1 = outerRadius + outerStrokeWidth * (if (isLong) 0.65f else 0.32f)
                        drawLine(
                            color = if (lit) {
                                activeColor.copy(alpha = if (isLong) 1f else 0.75f * effectivePulse)
                            } else {
                                trackColor
                            },
                            start = Offset(
                                center.x + (r0 * cos(rad)).toFloat(),
                                center.y + (r0 * sin(rad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (r1 * cos(rad)).toFloat(),
                                center.y + (r1 * sin(rad)).toFloat()
                            ),
                            strokeWidth = outerStrokeWidth * (if (isLong) 0.26f else 0.16f),
                            cap = StrokeCap.Round
                        )
                    }
                }

                DialRingStyle.CLASSIC,
                DialRingStyle.SLIM,
                DialRingStyle.SOFT_HALO -> {
                    drawCircle(
                        color = trackColor,
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = outerStrokeWidth)
                    )
                    if (outerSweep > 0.1f) {
                        if (uiState.dialRingStyle == DialRingStyle.SOFT_HALO) {
                            drawArc(
                                color = activeColor.copy(alpha = 0.18f * effectivePulse),
                                startAngle = -90f,
                                sweepAngle = outerSweep,
                                useCenter = false,
                                topLeft = outerTopLeft,
                                size = outerArcSize,
                                style = Stroke(width = outerStrokeWidth * 1.85f, cap = StrokeCap.Round)
                            )
                        }
                        drawArc(
                            color = activeColor,
                            startAngle = -90f,
                            sweepAngle = outerSweep,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStrokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Inner Signal Arcs
            val innerRadius = canvasSize * (96f / 320f) * ringScale
            val innerStrokeFactor = when (uiState.dialRingStyle) {
                DialRingStyle.CLASSIC -> 7.5f / 320f
                DialRingStyle.SLIM -> 5.5f / 320f
                DialRingStyle.SOFT_HALO -> 8f / 320f
                DialRingStyle.RADAR_SEGMENTS -> 7f / 320f
                DialRingStyle.ORBIT_DOTS -> 6.5f / 320f
                DialRingStyle.DOUBLE_PULSE -> 6.5f / 320f
                DialRingStyle.PAW_CROWN -> 8f / 320f
                DialRingStyle.COSMIC_NEBULA -> 7f / 320f
                DialRingStyle.HEARTBEAT_RING -> 7f / 320f
                DialRingStyle.CAT_PAW_TICKS -> 7f / 320f
                DialRingStyle.AURORA_DOUBLE -> 7.5f / 320f
                DialRingStyle.NEKO_CONSTELLATION -> 7f / 320f
                DialRingStyle.HEX_GRID -> 7.5f / 320f
                DialRingStyle.SONAR_RIPPLE -> 6.5f / 320f
                DialRingStyle.SOLAR_FLARE -> 7f / 320f
            }
            val innerStrokeWidth = canvasSize * innerStrokeFactor * ringScale
            val innerTopLeft = Offset(center.x - innerRadius, center.y - innerRadius)
            val innerArcSize = Size(innerRadius * 2f, innerRadius * 2f)

            val arcGlowAlpha = when (uiState.dialRingStyle) {
                DialRingStyle.CLASSIC -> 0.25f
                DialRingStyle.SLIM -> 0.10f
                DialRingStyle.SOFT_HALO -> 0.42f
                DialRingStyle.RADAR_SEGMENTS -> 0.18f
                DialRingStyle.ORBIT_DOTS -> 0.30f
                DialRingStyle.DOUBLE_PULSE -> 0.32f
                DialRingStyle.PAW_CROWN -> 0.36f
                DialRingStyle.COSMIC_NEBULA -> 0.36f
                DialRingStyle.HEARTBEAT_RING -> 0.30f
                DialRingStyle.CAT_PAW_TICKS -> 0.28f
                DialRingStyle.AURORA_DOUBLE -> 0.38f
                DialRingStyle.NEKO_CONSTELLATION -> 0.36f
                DialRingStyle.HEX_GRID -> 0.30f
                DialRingStyle.SONAR_RIPPLE -> 0.38f
                DialRingStyle.SOLAR_FLARE -> 0.34f
            }

            val glowStroke = Stroke(width = innerStrokeWidth * 1.95f, cap = StrokeCap.Round)
            val baseStroke = Stroke(width = innerStrokeWidth, cap = StrokeCap.Round)
            for (segIdx in 0..2) {
                val startAngle = when (segIdx) {
                    0 -> -133f
                    1 -> -101f
                    else -> -71f
                }
                val sweepAngle = if (segIdx == 1) 22f else 24f
                val litProgress = when (segIdx) {
                    0 -> seg1Progress
                    1 -> seg2Progress
                    else -> seg3Progress
                }
                val clampedLit = litProgress.coerceIn(0f, 1f)

                if (clampedLit > 0.01f) {
                    drawArc(
                        color = activeColor.copy(alpha = arcGlowAlpha * clampedLit * effectivePulse),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = innerTopLeft,
                        size = innerArcSize,
                        style = glowStroke
                    )
                }

                val segmentColor = lerp(trackColor, activeColor, clampedLit)
                    .copy(alpha = if (clampedLit > 0.01f) effectivePulse else 1f)

                drawArc(
                    color = segmentColor,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerArcSize,
                    style = baseStroke
                )
            }
        }

        // Center Typography Layer
        AnimatedContent(
            targetState = uiState.visualState,
            transitionSpec = {
                (fadeIn(tween(250, easing = DialEaseOut)) +
                    scaleIn(initialScale = 0.94f, animationSpec = tween(280, easing = DialEaseOut)))
                    .togetherWith(
                        fadeOut(tween(200, easing = DialEaseOut)) +
                            scaleOut(targetScale = 0.94f, animationSpec = tween(200, easing = DialEaseOut))
                    )
            },
            label = "dial_center_text",
            modifier = Modifier.padding(horizontal = 32.dp)
        ) { state ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                when (state) {
                    ConnectionVisualState.OFFLINE -> {
                        val title = when {
                            uiState.furryModeEnabled -> "Napping"
                            uiState.statusLabelMode == StatusLabelMode.CLASSIC -> stringResource(R.string.status_offline_title)
                            uiState.statusLabelMode == StatusLabelMode.COMPACT -> "OFF"
                            else -> "Nap"
                        }
                        val sub = when {
                            uiState.furryModeEnabled -> "Zzz… no link T_T"
                            uiState.statusLabelMode == StatusLabelMode.CLASSIC -> stringResource(R.string.status_offline_subtitle)
                            uiState.statusLabelMode == StatusLabelMode.COMPACT -> "No link"
                            else -> "Zzz…"
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    ConnectionVisualState.CONNECTING -> {
                        val title = when {
                            uiState.furryModeEnabled -> "Sniff…"
                            uiState.statusLabelMode == StatusLabelMode.CLASSIC -> stringResource(R.string.status_connecting_title)
                            uiState.statusLabelMode == StatusLabelMode.COMPACT -> "SYNC"
                            else -> "Sniff"
                        }
                        val sub = when {
                            uiState.furryModeEnabled -> "Tracking Wi-Fi"
                            uiState.statusLabelMode == StatusLabelMode.CLASSIC -> stringResource(R.string.status_connecting_subtitle)
                            uiState.statusLabelMode == StatusLabelMode.COMPACT -> "Pinging"
                            else -> "Checking…"
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    ConnectionVisualState.ONLINE -> {
                        if (uiState.furryModeEnabled || uiState.statusLabelMode != StatusLabelMode.COMPACT) {
                            Text(
                                text = when {
                                    uiState.furryModeEnabled -> "~purr purr~"
                                    uiState.statusLabelMode == StatusLabelMode.CAT -> "Mewo"
                                    else -> stringResource(R.string.status_online_eyebrow)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        val title = when {
                            uiState.furryModeEnabled -> "OwO"
                            uiState.statusLabelMode == StatusLabelMode.CLASSIC -> stringResource(R.string.status_online_title)
                            uiState.statusLabelMode == StatusLabelMode.COMPACT -> "OK"
                            else -> "Purr!"
                        }
                        val sub = when {
                            uiState.furryModeEnabled -> "Paw-fect link :3"
                            uiState.statusLabelMode == StatusLabelMode.CLASSIC -> stringResource(R.string.status_online_subtitle)
                            uiState.statusLabelMode == StatusLabelMode.COMPACT -> "Live"
                            else -> "Happy link"
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    ConnectionVisualState.STOPPED -> {
                        val title = when {
                            uiState.furryModeEnabled -> "Sleepy"
                            uiState.statusLabelMode == StatusLabelMode.CLASSIC -> stringResource(R.string.status_stopped_title)
                            uiState.statusLabelMode == StatusLabelMode.COMPACT -> "IDLE"
                            else -> "Asleep"
                        }
                        val sub = when {
                            uiState.furryModeEnabled -> "Boop to wake :3"
                            uiState.statusLabelMode == StatusLabelMode.CLASSIC -> stringResource(R.string.status_stopped_subtitle)
                            uiState.statusLabelMode == StatusLabelMode.COMPACT -> "Paused"
                            else -> "Tap to wake"
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (uiState.showDialTelemetry && state == ConnectionVisualState.ONLINE) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val pingStr = uiState.googlePingMs?.let { "${it}ms" } ?: "--"
                    Text(
                        text = "${uiState.wifiSpeedMbps} Mbps • $pingStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("dial_telemetry_text")
                    )
                }
            }
        }
    }
}
