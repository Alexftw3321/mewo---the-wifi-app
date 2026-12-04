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
import androidx.compose.runtime.remember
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
import kotlin.math.cos
import kotlin.math.sin

private val DialEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun ServerStatusDial(
    uiState: ServerStatusUiState,
    dialSize: Dp,
    onDialClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = tween(durationMillis = 200, easing = DialEaseOut),
        label = "dial_press_scale"
    )

    val animatedOuterProgress by animateFloatAsState(
        targetValue = uiState.outerProgress,
        animationSpec = tween(durationMillis = 700, easing = DialEaseOut),
        label = "outer_progress"
    )

    val seg1Lit = 1 in uiState.litSegments
    val seg2Lit = 2 in uiState.litSegments
    val seg3Lit = 3 in uiState.litSegments

    val seg1Progress by animateFloatAsState(
        targetValue = if (seg1Lit) 1f else 0f,
        animationSpec = if (!seg1Lit && uiState.instantOff) snap() else tween(160, easing = FastOutSlowInEasing),
        label = "seg1_lit"
    )
    val seg2Progress by animateFloatAsState(
        targetValue = if (seg2Lit) 1f else 0f,
        animationSpec = if (!seg2Lit && uiState.instantOff) snap() else tween(160, easing = FastOutSlowInEasing),
        label = "seg2_lit"
    )
    val seg3Progress by animateFloatAsState(
        targetValue = if (seg3Lit) 1f else 0f,
        animationSpec = if (!seg3Lit && uiState.instantOff) snap() else tween(160, easing = FastOutSlowInEasing),
        label = "seg3_lit"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "online_segment_glow")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val effectivePulse = if (uiState.onlinePulseEnabled) pulseAlpha else 1f

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = MaterialTheme.colorScheme.primary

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
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = activeColor),
                role = Role.Button,
                onClick = onDialClick
            )
            .semantics {
                contentDescription = dialContentDescription
            }
            .testTag("status_dial"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasSize = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val ringScale = if (uiState.catEarsEnabled || uiState.dialKittyHaloEnabled) 0.87f else 1f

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
            }
            val outerStrokeWidth = canvasSize * outerStrokeFactor * ringScale
            val outerTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            val outerArcSize = Size(outerRadius * 2f, outerRadius * 2f)

            if (uiState.catEarsEnabled) {
                val earLit = animatedOuterProgress.coerceIn(0f, 1f)
                val earStrokeColor = lerp(trackColor, activeColor, earLit)
                val earStrokeWidth = (outerStrokeWidth * 0.42f).coerceAtLeast(3.dp.toPx())
                val earBaseRadius = outerRadius + outerStrokeWidth * 0.28f
                val earTipRadius = canvasSize * 0.486f

                listOf(-128.0, -52.0).forEach { midDeg ->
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
                    val earPath = Path().apply {
                        moveTo(startPt.x, startPt.y)
                        lineTo(tipPt.x, tipPt.y)
                        lineTo(endPt.x, endPt.y)
                    }
                    drawPath(
                        path = earPath,
                        color = earStrokeColor.copy(alpha = 0.14f * earLit.coerceAtLeast(0.35f))
                    )
                    drawPath(
                        path = earPath,
                        color = earStrokeColor,
                        style = Stroke(
                            width = earStrokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            if (uiState.dialWhiskersEnabled) {
                val whiskerLit = animatedOuterProgress.coerceIn(0f, 1f)
                val whiskerColor = lerp(trackColor, activeColor, whiskerLit)
                val whiskerWidth = (outerStrokeWidth * 0.24f).coerceAtLeast(2.dp.toPx())
                val innerEdgeR = outerRadius + outerStrokeWidth * 0.45f
                val outerEdgeR = (outerRadius + outerStrokeWidth * 1.05f).coerceAtMost(canvasSize * 0.49f)
                listOf(-14.0, 0.0, 14.0, 166.0, 180.0, 194.0).forEach { deg ->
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
                listOf(-155.0, -90.0, -25.0, 28.0, 152.0).forEach { deg ->
                    val rad = Math.toRadians(deg)
                    val sx = center.x + (glintR * cos(rad)).toFloat()
                    val sy = center.y + (glintR * sin(rad)).toFloat()
                    val glintColor = activeColor.copy(alpha = 0.72f * effectivePulse)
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
            }
            val innerStrokeWidth = canvasSize * innerStrokeFactor * ringScale
            val innerTopLeft = Offset(center.x - innerRadius, center.y - innerRadius)
            val innerArcSize = Size(innerRadius * 2f, innerRadius * 2f)

            val segmentSpecs = listOf(
                Triple(-133f, 24f, seg1Progress),
                Triple(-101f, 22f, seg2Progress),
                Triple(-71f, 24f, seg3Progress)
            )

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
            }

            segmentSpecs.forEach { (startAngle, sweepAngle, litProgress) ->
                val clampedLit = litProgress.coerceIn(0f, 1f)

                if (clampedLit > 0.01f) {
                    drawArc(
                        color = activeColor.copy(alpha = arcGlowAlpha * clampedLit * effectivePulse),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = innerTopLeft,
                        size = innerArcSize,
                        style = Stroke(width = innerStrokeWidth * 1.95f, cap = StrokeCap.Round)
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
                    style = Stroke(width = innerStrokeWidth, cap = StrokeCap.Round)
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
                        Text(
                            text = stringResource(R.string.status_offline_title),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.status_offline_subtitle),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    ConnectionVisualState.CONNECTING -> {
                        Text(
                            text = stringResource(R.string.status_connecting_title),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.status_connecting_subtitle),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    ConnectionVisualState.ONLINE -> {
                        Text(
                            text = stringResource(R.string.status_online_eyebrow),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.status_online_title),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.status_online_subtitle),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    ConnectionVisualState.STOPPED -> {
                        Text(
                            text = stringResource(R.string.status_stopped_title),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.status_stopped_subtitle),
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
