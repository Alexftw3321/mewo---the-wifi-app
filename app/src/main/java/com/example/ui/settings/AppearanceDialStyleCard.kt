package com.example.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RadioButtonChecked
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.badges.BadgeUnlocks
import com.example.badges.MewoBadgeId
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.DialRingStyle
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AppearanceDialStyleCard(
    selectedPreset: AccentColorPreset,
    selectedDialRingStyle: DialRingStyle,
    catEarsEnabled: Boolean,
    dialWhiskersEnabled: Boolean,
    dialStarlightAuraEnabled: Boolean,
    dialKittyHaloEnabled: Boolean,
    dialPawWatermarkEnabled: Boolean = false,
    hasLockedEffectsPreview: Boolean = false,
    onClearEffectsPreview: () -> Unit = {},
    unlockedBadgeIds: Set<String>,
    onSelectDialRingStyle: (DialRingStyle) -> Unit,
    onNavigateToBadges: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var previewSignalLines by remember { mutableIntStateOf(3) }
    var previewDialRingStyle by remember { mutableStateOf<DialRingStyle?>(null) }
    var lockedNoticeBadge by remember { mutableStateOf<MewoBadgeId?>(null) }

    val effectivePreviewDialStyle = previewDialRingStyle?.takeIf {
        !BadgeUnlocks.isDialStyleUnlocked(it, unlockedBadgeIds)
    } ?: selectedDialRingStyle
    val isTestingAnyPreview = previewDialRingStyle != null || hasLockedEffectsPreview

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.RadioButtonChecked,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.appearance_dial_style_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.appearance_dial_style_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Live Mini Dial Preview Box
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(
                        role = Role.Button,
                        onClick = {
                            previewSignalLines = if (previewSignalLines >= 3) 1 else previewSignalLines + 1
                        }
                    )
                    .testTag("appearance_live_dial_preview"),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(
                    width = if (isTestingAnyPreview) 1.5.dp else 1.dp,
                    color = if (isTestingAnyPreview) selectedPreset.color else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(visible = isTestingAnyPreview) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.appearance_preview_testing_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = selectedPreset.color
                            )
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, selectedPreset.color),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(MaterialTheme.shapes.extraLarge)
                                    .clickable(role = Role.Button) {
                                        previewDialRingStyle = null
                                        lockedNoticeBadge = null
                                        onClearEffectsPreview()
                                    }
                                    .testTag("dial_preview_reset_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.appearance_clear_preview),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = selectedPreset.color,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    MiniDialPreview(
                        dialRingStyle = effectivePreviewDialStyle,
                        accentColor = selectedPreset.color,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        catEarsEnabled = catEarsEnabled,
                        dialWhiskersEnabled = dialWhiskersEnabled,
                        dialStarlightAuraEnabled = dialStarlightAuraEnabled,
                        dialKittyHaloEnabled = dialKittyHaloEnabled,
                        dialPawWatermarkEnabled = dialPawWatermarkEnabled,
                        signalLines = previewSignalLines
                    )
                }
            }

            AnimatedVisibility(visible = lockedNoticeBadge != null) {
                val reqBadge = lockedNoticeBadge
                if (reqBadge != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.badge_locked_hint,
                                    reqBadge.title,
                                    reqBadge.requirement
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            OutlinedButton(
                                onClick = onNavigateToBadges,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = stringResource(R.string.badge_go_to_badges),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DialRingStyle.entries.forEach { style ->
                    val isUnlocked = BadgeUnlocks.isDialStyleUnlocked(style, unlockedBadgeIds)
                    val requiredBadge = BadgeUnlocks.requiredBadgeForDialStyle(style)
                    val isSelected = style == selectedDialRingStyle && isUnlocked
                    val isPreviewing = !isUnlocked && style == previewDialRingStyle
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 56.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(
                                role = Role.RadioButton,
                                onClick = {
                                    if (isUnlocked) {
                                        previewDialRingStyle = null
                                        lockedNoticeBadge = null
                                        onSelectDialRingStyle(style)
                                    } else {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (previewDialRingStyle == style) {
                                            previewDialRingStyle = null
                                            lockedNoticeBadge = null
                                        } else {
                                            previewDialRingStyle = style
                                            lockedNoticeBadge = requiredBadge
                                        }
                                    }
                                }
                            )
                            .testTag("dial_style_${style.name.lowercase()}"),
                        shape = MaterialTheme.shapes.small,
                        color = if (isSelected || isPreviewing) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.background
                        },
                        border = BorderStroke(
                            width = if (isSelected || isPreviewing) 1.5.dp else 1.dp,
                            color = if (isSelected || isPreviewing) selectedPreset.color else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MiniStyleSwatch(
                                    style = style,
                                    accentColor = if (isUnlocked || isPreviewing) {
                                        selectedPreset.color
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Column {
                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isUnlocked || isPreviewing) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = if (isUnlocked || requiredBadge == null) {
                                            style.description
                                        } else {
                                            stringResource(
                                                R.string.badge_locked_hint,
                                                requiredBadge.title,
                                                requiredBadge.requirement
                                            )
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (!isUnlocked) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.extraLarge,
                                        color = if (isPreviewing) {
                                            selectedPreset.color
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isPreviewing) selectedPreset.color else MaterialTheme.colorScheme.outline
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (isPreviewing) {
                                                    R.string.appearance_testing_active_button
                                                } else {
                                                    R.string.appearance_test_button
                                                }
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isPreviewing) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                selectedPreset.color
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = if (isPreviewing) {
                                            selectedPreset.color
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = selectedPreset.color
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val PREVIEW_EAR_ANGLES = doubleArrayOf(-128.0, -52.0)
private val PREVIEW_WHISKER_ANGLES = doubleArrayOf(-14.0, 0.0, 14.0, 166.0, 180.0, 194.0)
private val PREVIEW_GLINT_ANGLES = doubleArrayOf(-155.0, -90.0, -25.0, 28.0, 152.0)
private val PREVIEW_PAW_DOTS = arrayOf(
    -0.085f to -0.045f,
    -0.032f to -0.075f,
    0.032f to -0.075f,
    0.085f to -0.045f
)
private val PREVIEW_SONAR_SCALES = floatArrayOf(1.06f, 0.94f, 0.82f)
private val PREVIEW_MINI_SONAR_SCALES = floatArrayOf(1.1f, 0.84f, 0.58f)
private val PREVIEW_NEKO_UNIT_X = FloatArray(6) { i ->
    val rad = Math.toRadians(-90.0 + i * 60.0)
    val rScale = if (i % 2 == 0) 1.02f else 0.94f
    (rScale * cos(rad)).toFloat()
}
private val PREVIEW_NEKO_UNIT_Y = FloatArray(6) { i ->
    val rad = Math.toRadians(-90.0 + i * 60.0)
    val rScale = if (i % 2 == 0) 1.02f else 0.94f
    (rScale * sin(rad)).toFloat()
}

@Composable
private fun MiniDialPreview(
    dialRingStyle: DialRingStyle,
    accentColor: androidx.compose.ui.graphics.Color,
    trackColor: androidx.compose.ui.graphics.Color,
    catEarsEnabled: Boolean,
    dialWhiskersEnabled: Boolean,
    dialStarlightAuraEnabled: Boolean,
    dialKittyHaloEnabled: Boolean,
    dialPawWatermarkEnabled: Boolean,
    signalLines: Int
) {
    val infiniteTransition = rememberInfiniteTransition(label = "preview_dial_pulse")
    val pulseAlphaState = infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.84f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "preview_pulse_alpha"
    )
    val reusableEarPath = remember { Path() }
    Box(
        modifier = Modifier
            .size(124.dp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pulseAlpha = pulseAlphaState.value
            val canvasSize = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val ringScale = if (catEarsEnabled || dialKittyHaloEnabled) 0.87f else 1f

            val outerRadius = canvasSize * (130f / 320f) * ringScale
            val outerStroke = canvasSize * when (dialRingStyle) {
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
            } * ringScale
            val outerTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            val outerArcSize = Size(outerRadius * 2f, outerRadius * 2f)

            if (catEarsEnabled) {
                val earStrokeWidth = (outerStroke * 0.42f).coerceAtLeast(2.dp.toPx())
                val earBaseRadius = outerRadius + outerStroke * 0.28f
                val earTipRadius = canvasSize * 0.486f
                for (midDeg in PREVIEW_EAR_ANGLES) {
                    val startRad = Math.toRadians(midDeg - 15.0)
                    val tipRad = Math.toRadians(midDeg)
                    val endRad = Math.toRadians(midDeg + 15.0)
                    reusableEarPath.reset()
                    reusableEarPath.moveTo(
                        center.x + (earBaseRadius * cos(startRad)).toFloat(),
                        center.y + (earBaseRadius * sin(startRad)).toFloat()
                    )
                    reusableEarPath.lineTo(
                        center.x + (earTipRadius * cos(tipRad)).toFloat(),
                        center.y + (earTipRadius * sin(tipRad)).toFloat()
                    )
                    reusableEarPath.lineTo(
                        center.x + (earBaseRadius * cos(endRad)).toFloat(),
                        center.y + (earBaseRadius * sin(endRad)).toFloat()
                    )
                    drawPath(path = reusableEarPath, color = accentColor.copy(alpha = 0.14f))
                    drawPath(
                        path = reusableEarPath,
                        color = accentColor,
                        style = Stroke(
                            width = earStrokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            if (dialWhiskersEnabled) {
                val whiskerW = (outerStroke * 0.24f).coerceAtLeast(1.5.dp.toPx())
                val r0 = outerRadius + outerStroke * 0.45f
                val r1 = (outerRadius + outerStroke * 1.05f).coerceAtMost(canvasSize * 0.49f)
                for (deg in PREVIEW_WHISKER_ANGLES) {
                    val rad = Math.toRadians(deg)
                    drawLine(
                        color = accentColor.copy(alpha = 0.85f),
                        start = Offset(
                            center.x + (r0 * cos(rad)).toFloat(),
                            center.y + (r0 * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (r1 * cos(rad)).toFloat(),
                            center.y + (r1 * sin(rad)).toFloat()
                        ),
                        strokeWidth = whiskerW,
                        cap = StrokeCap.Round
                    )
                }
            }

            if (dialKittyHaloEnabled) {
                val haloW = outerRadius * 0.72f
                val haloH = outerStroke * 0.62f
                val haloTop = center.y - outerRadius - outerStroke * 1.12f
                drawOval(
                    color = accentColor.copy(alpha = 0.88f * pulseAlpha),
                    topLeft = Offset(center.x - haloW * 0.5f, haloTop - haloH * 0.5f),
                    size = Size(haloW, haloH),
                    style = Stroke(width = (outerStroke * 0.24f).coerceAtLeast(1.4.dp.toPx()))
                )
            }

            if (dialStarlightAuraEnabled) {
                val glintR = (outerRadius + outerStroke * 0.9f).coerceAtMost(canvasSize * 0.485f)
                val starSize = canvasSize * 0.025f
                for (deg in PREVIEW_GLINT_ANGLES) {
                    val rad = Math.toRadians(deg)
                    val sx = center.x + (glintR * cos(rad)).toFloat()
                    val sy = center.y + (glintR * sin(rad)).toFloat()
                    val glintColor = accentColor.copy(alpha = 0.72f * pulseAlpha)
                    drawLine(
                        color = glintColor,
                        start = Offset(sx - starSize, sy),
                        end = Offset(sx + starSize, sy),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = glintColor,
                        start = Offset(sx, sy - starSize),
                        end = Offset(sx, sy + starSize),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            if (dialPawWatermarkEnabled) {
                val pawColor = accentColor.copy(alpha = 0.14f * pulseAlpha)
                val padY = center.y + canvasSize * 0.055f
                drawOval(
                    color = pawColor,
                    topLeft = Offset(center.x - canvasSize * 0.07f, padY - canvasSize * 0.05f),
                    size = Size(canvasSize * 0.14f, canvasSize * 0.11f)
                )
                for ((dxF, dyF) in PREVIEW_PAW_DOTS) {
                        drawCircle(
                            color = pawColor,
                            radius = canvasSize * 0.025f,
                            center = Offset(center.x + canvasSize * dxF, padY + canvasSize * dyF)
                        )
                    }
            }

            when (dialRingStyle) {
                DialRingStyle.RADAR_SEGMENTS -> {
                    val tickCount = 24
                    val stepDeg = 360f / tickCount
                    val tickSweep = stepDeg * 0.54f
                    for (i in 0 until tickCount) {
                        drawArc(
                            color = accentColor,
                            startAngle = -90f + i * stepDeg,
                            sweepAngle = tickSweep,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStroke, cap = StrokeCap.Butt)
                        )
                    }
                }

                DialRingStyle.ORBIT_DOTS -> {
                    drawCircle(
                        color = trackColor.copy(alpha = 0.55f),
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = outerStroke * 0.35f)
                    )
                    val dotCount = 18
                    val dotR = outerStroke * 0.44f
                    for (i in 0 until dotCount) {
                        val rad = Math.toRadians(-90.0 + i * (360.0 / dotCount))
                        drawCircle(
                            color = accentColor,
                            radius = dotR,
                            center = Offset(
                                center.x + (outerRadius * cos(rad)).toFloat(),
                                center.y + (outerRadius * sin(rad)).toFloat()
                            )
                        )
                    }
                }

                DialRingStyle.DOUBLE_PULSE -> {
                    val gap = outerStroke * 0.72f
                    val outerRingR = outerRadius + gap * 0.35f
                    val innerRingR = outerRadius - gap * 0.48f
                    drawCircle(
                        color = accentColor,
                        radius = outerRingR,
                        center = center,
                        style = Stroke(width = outerStroke * 0.65f)
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = 0.62f * pulseAlpha),
                        radius = innerRingR,
                        center = center,
                        style = Stroke(width = outerStroke * 0.45f)
                    )
                }

                DialRingStyle.PAW_CROWN -> {
                    drawCircle(
                        color = accentColor,
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = outerStroke)
                    )
                    val jewelBaseR = outerRadius + outerStroke * 0.55f
                    for (i in 0 until 12) {
                        val rad = Math.toRadians(-90.0 + i * 30.0)
                        drawCircle(
                            color = accentColor,
                            radius = outerStroke * 0.22f,
                            center = Offset(
                                center.x + (jewelBaseR * cos(rad)).toFloat(),
                                center.y + (jewelBaseR * sin(rad)).toFloat()
                            )
                        )
                    }
                }

                DialRingStyle.COSMIC_NEBULA -> {
                    val arcCount = 6
                    val gapDeg = 14f
                    val sweepEach = (360f / arcCount) - gapDeg
                    for (i in 0 until arcCount) {
                        val startDeg = -90f + i * (360f / arcCount)
                        drawArc(
                            color = accentColor,
                            startAngle = startDeg,
                            sweepAngle = sweepEach,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStroke * 0.85f, cap = StrokeCap.Round)
                        )
                    }
                }

                DialRingStyle.HEARTBEAT_RING -> {
                    val pulseCount = 24
                    val stepDeg = 360.0 / pulseCount
                    for (i in 0 until pulseCount) {
                        val isPeak = i % 4 == 0
                        val rad = Math.toRadians(-90.0 + i * stepDeg)
                        val r0 = outerRadius - outerStroke * (if (isPeak) 0.55f else 0.24f)
                        val r1 = outerRadius + outerStroke * (if (isPeak) 0.6f else 0.24f)
                        drawLine(
                            color = accentColor,
                            start = Offset(
                                center.x + (r0 * cos(rad)).toFloat(),
                                center.y + (r0 * sin(rad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (r1 * cos(rad)).toFloat(),
                                center.y + (r1 * sin(rad)).toFloat()
                            ),
                            strokeWidth = outerStroke * (if (isPeak) 0.22f else 0.14f),
                            cap = StrokeCap.Round
                        )
                    }
                }

                DialRingStyle.CAT_PAW_TICKS -> {
                    val tickCount = 20
                    val stepDeg = 360.0 / tickCount
                    for (i in 0 until tickCount) {
                        val deg = -90.0 + i * stepDeg
                        val rad = Math.toRadians(deg)
                        val r0 = outerRadius - outerStroke * 0.34f
                        val r1 = outerRadius + outerStroke * 0.34f
                        drawLine(
                            color = accentColor,
                            start = Offset(center.x + (r0 * cos(rad)).toFloat(), center.y + (r0 * sin(rad)).toFloat()),
                            end = Offset(center.x + (r1 * cos(rad)).toFloat(), center.y + (r1 * sin(rad)).toFloat()),
                            strokeWidth = outerStroke * 0.2f,
                            cap = StrokeCap.Round
                        )
                        if (i % 4 == 0) {
                            drawCircle(
                                color = accentColor,
                                radius = outerStroke * 0.17f,
                                center = Offset(
                                    center.x + ((outerRadius + outerStroke * 0.68f) * cos(rad)).toFloat(),
                                    center.y + ((outerRadius + outerStroke * 0.68f) * sin(rad)).toFloat()
                                )
                            )
                        }
                    }
                }

                DialRingStyle.AURORA_DOUBLE -> {
                    val innerTraceR = outerRadius - outerStroke * 0.9f
                    for (i in 0 until 10) {
                        drawArc(
                            color = accentColor.copy(alpha = 0.6f * pulseAlpha),
                            startAngle = -90f + i * 36f,
                            sweepAngle = 18f,
                            useCenter = false,
                            topLeft = Offset(center.x - innerTraceR, center.y - innerTraceR),
                            size = Size(innerTraceR * 2f, innerTraceR * 2f),
                            style = Stroke(width = outerStroke * 0.24f, cap = StrokeCap.Round)
                        )
                    }
                    drawCircle(
                        color = accentColor.copy(alpha = 0.2f * pulseAlpha),
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = outerStroke * 1.55f)
                    )
                    drawCircle(
                        color = accentColor,
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = outerStroke * 0.8f)
                    )
                }

                DialRingStyle.NEKO_CONSTELLATION -> {
                    drawCircle(
                        color = trackColor.copy(alpha = 0.45f),
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = outerStroke * 0.28f)
                    )
                    val nodeCount = 6
                    for (i in 0 until nodeCount) {
                        val next = (i + 1) % nodeCount
                        val startPt = Offset(
                            center.x + outerRadius * PREVIEW_NEKO_UNIT_X[i],
                            center.y + outerRadius * PREVIEW_NEKO_UNIT_Y[i]
                        )
                        val endPt = Offset(
                            center.x + outerRadius * PREVIEW_NEKO_UNIT_X[next],
                            center.y + outerRadius * PREVIEW_NEKO_UNIT_Y[next]
                        )
                        drawLine(
                            color = accentColor.copy(alpha = 0.22f * pulseAlpha),
                            start = startPt,
                            end = endPt,
                            strokeWidth = outerStroke * 0.95f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = accentColor,
                            start = startPt,
                            end = endPt,
                            strokeWidth = outerStroke * 0.42f,
                            cap = StrokeCap.Round
                        )
                    }
                    for (i in 0 until nodeCount) {
                        drawCircle(
                            color = accentColor,
                            radius = outerStroke * 0.36f,
                            center = Offset(
                                center.x + outerRadius * PREVIEW_NEKO_UNIT_X[i],
                                center.y + outerRadius * PREVIEW_NEKO_UNIT_Y[i]
                            )
                        )
                    }
                }

                DialRingStyle.HEX_GRID -> {
                    val blockCount = 12
                    val stepDeg = 360f / blockCount
                    val blockSweep = stepDeg * 0.72f
                    for (i in 0 until blockCount) {
                        val startDeg = -90f + i * stepDeg
                        drawArc(
                            color = accentColor.copy(alpha = 0.16f * pulseAlpha),
                            startAngle = startDeg,
                            sweepAngle = blockSweep,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStroke * 1.28f, cap = StrokeCap.Butt)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = startDeg,
                            sweepAngle = blockSweep,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStroke * 0.9f, cap = StrokeCap.Butt)
                        )
                    }
                }

                DialRingStyle.SONAR_RIPPLE -> {
                    for (idx in PREVIEW_SONAR_SCALES.indices) {
                        val r = outerRadius * PREVIEW_SONAR_SCALES[idx]
                        drawCircle(
                            color = accentColor.copy(alpha = (0.95f - idx * 0.28f) * pulseAlpha),
                            radius = r,
                            center = center,
                            style = Stroke(width = outerStroke * (if (idx == 0) 0.56f else 0.34f))
                        )
                    }
                }

                DialRingStyle.SOLAR_FLARE -> {
                    val rayCount = 28
                    val stepDeg = 360.0 / rayCount
                    for (i in 0 until rayCount) {
                        val isLong = i % 2 == 0
                        val rad = Math.toRadians(-90.0 + i * stepDeg)
                        val r0 = outerRadius - outerStroke * 0.28f
                        val r1 = outerRadius + outerStroke * (if (isLong) 0.65f else 0.32f)
                        drawLine(
                            color = accentColor.copy(alpha = if (isLong) 1f else 0.72f * pulseAlpha),
                            start = Offset(
                                center.x + (r0 * cos(rad)).toFloat(),
                                center.y + (r0 * sin(rad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (r1 * cos(rad)).toFloat(),
                                center.y + (r1 * sin(rad)).toFloat()
                            ),
                            strokeWidth = outerStroke * (if (isLong) 0.26f else 0.16f),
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
                        style = Stroke(width = outerStroke)
                    )
                    if (dialRingStyle == DialRingStyle.SOFT_HALO) {
                        drawArc(
                            color = accentColor.copy(alpha = 0.20f * pulseAlpha),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerArcSize,
                            style = Stroke(width = outerStroke * 1.85f, cap = StrokeCap.Round)
                        )
                    }
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = outerTopLeft,
                        size = outerArcSize,
                        style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                    )
                }
            }

            val innerRadius = canvasSize * (96f / 320f) * ringScale
            val innerStroke = canvasSize * when (dialRingStyle) {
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
            } * ringScale
            val innerTopLeft = Offset(center.x - innerRadius, center.y - innerRadius)
            val innerArcSize = Size(innerRadius * 2f, innerRadius * 2f)
            val arcGlowAlpha = when (dialRingStyle) {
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

            val glowStroke = Stroke(width = innerStroke * 1.95f, cap = StrokeCap.Round)
            val baseStroke = Stroke(width = innerStroke, cap = StrokeCap.Round)
            for (segIdx in 1..3) {
                val startAngle = when (segIdx) {
                    1 -> -133f
                    2 -> -101f
                    else -> -71f
                }
                val sweepAngle = if (segIdx == 2) 22f else 24f
                val lit = segIdx <= signalLines
                if (lit) {
                    drawArc(
                        color = accentColor.copy(alpha = arcGlowAlpha * pulseAlpha),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = innerTopLeft,
                        size = innerArcSize,
                        style = glowStroke
                    )
                }
                drawArc(
                    color = lerp(trackColor, accentColor, if (lit) 1f else 0f)
                        .copy(alpha = if (lit) pulseAlpha else 1f),
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerArcSize,
                    style = baseStroke
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.appearance_preview_status),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.appearance_preview_sub),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MiniStyleSwatch(
    style: DialRingStyle,
    accentColor: androidx.compose.ui.graphics.Color,
    trackColor: androidx.compose.ui.graphics.Color
) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val radius = size.minDimension * 0.38f
        val stroke = when (style) {
            DialRingStyle.CLASSIC -> 4.dp.toPx()
            DialRingStyle.SLIM -> 2.dp.toPx()
            DialRingStyle.SOFT_HALO -> 3.5.dp.toPx()
            DialRingStyle.RADAR_SEGMENTS -> 3.5.dp.toPx()
            DialRingStyle.ORBIT_DOTS -> 3.dp.toPx()
            DialRingStyle.DOUBLE_PULSE -> 2.4.dp.toPx()
            DialRingStyle.PAW_CROWN -> 3.5.dp.toPx()
            DialRingStyle.COSMIC_NEBULA -> 2.8.dp.toPx()
            DialRingStyle.HEARTBEAT_RING -> 2.5.dp.toPx()
            DialRingStyle.CAT_PAW_TICKS -> 2.6.dp.toPx()
            DialRingStyle.AURORA_DOUBLE -> 2.6.dp.toPx()
            DialRingStyle.NEKO_CONSTELLATION -> 2.4.dp.toPx()
            DialRingStyle.HEX_GRID -> 3.dp.toPx()
            DialRingStyle.SONAR_RIPPLE -> 2.2.dp.toPx()
            DialRingStyle.SOLAR_FLARE -> 2.4.dp.toPx()
        }
        when (style) {
            DialRingStyle.RADAR_SEGMENTS -> {
                for (i in 0 until 8) {
                    drawArc(
                        color = if (i < 6) accentColor else trackColor,
                        startAngle = -90f + i * 45f,
                        sweepAngle = 26f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                }
            }

            DialRingStyle.ORBIT_DOTS -> {
                val center = Offset(size.width / 2f, size.height / 2f)
                for (i in 0 until 8) {
                    val rad = Math.toRadians(-90.0 + i * 45.0)
                    drawCircle(
                        color = if (i < 6) accentColor else trackColor,
                        radius = 2.dp.toPx(),
                        center = Offset(
                            center.x + (radius * cos(rad)).toFloat(),
                            center.y + (radius * sin(rad)).toFloat()
                        )
                    )
                }
            }

            DialRingStyle.DOUBLE_PULSE -> {
                drawCircle(
                    color = accentColor,
                    radius = radius * 1.05f,
                    style = Stroke(width = stroke * 0.8f)
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.6f),
                    radius = radius * 0.72f,
                    style = Stroke(width = stroke * 0.65f)
                )
            }

            DialRingStyle.PAW_CROWN -> {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = accentColor,
                    radius = radius * 0.88f,
                    style = Stroke(width = stroke * 0.85f)
                )
                for (i in 0 until 6) {
                    val rad = Math.toRadians(-90.0 + i * 60.0)
                    drawCircle(
                        color = accentColor,
                        radius = 1.6.dp.toPx(),
                        center = Offset(
                            center.x + (radius * 1.18f * cos(rad)).toFloat(),
                            center.y + (radius * 1.18f * sin(rad)).toFloat()
                        )
                    )
                }
            }

            DialRingStyle.COSMIC_NEBULA -> {
                for (i in 0 until 4) {
                    drawArc(
                        color = accentColor,
                        startAngle = -90f + i * 90f,
                        sweepAngle = 62f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            DialRingStyle.HEARTBEAT_RING -> {
                val center = Offset(size.width / 2f, size.height / 2f)
                for (i in 0 until 12) {
                    val isPeak = i % 3 == 0
                    val rad = Math.toRadians(-90.0 + i * 30.0)
                    val r0 = radius * (if (isPeak) 0.72f else 0.86f)
                    val r1 = radius * (if (isPeak) 1.18f else 1.04f)
                    drawLine(
                        color = accentColor,
                        start = Offset(
                            center.x + (r0 * cos(rad)).toFloat(),
                            center.y + (r0 * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (r1 * cos(rad)).toFloat(),
                            center.y + (r1 * sin(rad)).toFloat()
                        ),
                        strokeWidth = stroke * 0.6f,
                        cap = StrokeCap.Round
                    )
                }
            }

            DialRingStyle.CAT_PAW_TICKS -> {
                val center = Offset(size.width / 2f, size.height / 2f)
                for (i in 0 until 8) {
                    val rad = Math.toRadians(-90.0 + i * 45.0)
                    val r0 = radius * 0.78f
                    val r1 = radius * 1.1f
                    drawLine(
                        color = accentColor,
                        start = Offset(center.x + (r0 * cos(rad)).toFloat(), center.y + (r0 * sin(rad)).toFloat()),
                        end = Offset(center.x + (r1 * cos(rad)).toFloat(), center.y + (r1 * sin(rad)).toFloat()),
                        strokeWidth = stroke * 0.65f,
                        cap = StrokeCap.Round
                    )
                    if (i % 2 == 0) {
                        drawCircle(
                            color = accentColor,
                            radius = 1.4.dp.toPx(),
                            center = Offset(
                                center.x + (radius * 1.28f * cos(rad)).toFloat(),
                                center.y + (radius * 1.28f * sin(rad)).toFloat()
                            )
                        )
                    }
                }
            }

            DialRingStyle.AURORA_DOUBLE -> {
                drawCircle(
                    color = accentColor,
                    radius = radius,
                    style = Stroke(width = stroke * 0.85f)
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.55f),
                    radius = radius * 0.66f,
                    style = Stroke(width = stroke * 0.5f)
                )
            }

            DialRingStyle.NEKO_CONSTELLATION -> {
                val center = Offset(size.width / 2f, size.height / 2f)
                val pts = (0 until 6).map { i ->
                    val rad = Math.toRadians(-90.0 + i * 60.0)
                    val rScale = if (i % 2 == 0) 1.05f else 0.9f
                    Offset(
                        center.x + (radius * rScale * cos(rad)).toFloat(),
                        center.y + (radius * rScale * sin(rad)).toFloat()
                    )
                }
                for (i in 0 until 6) {
                    drawLine(
                        color = accentColor,
                        start = pts[i],
                        end = pts[(i + 1) % 6],
                        strokeWidth = stroke * 0.5f,
                        cap = StrokeCap.Round
                    )
                }
                pts.forEach { pt ->
                    drawCircle(color = accentColor, radius = 1.6.dp.toPx(), center = pt)
                }
            }

            DialRingStyle.HEX_GRID -> {
                for (i in 0 until 6) {
                    drawArc(
                        color = accentColor,
                        startAngle = -90f + i * 60f,
                        sweepAngle = 42f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                }
            }

            DialRingStyle.SONAR_RIPPLE -> {
                for (idx in PREVIEW_MINI_SONAR_SCALES.indices) {
                    drawCircle(
                        color = accentColor.copy(alpha = 1f - idx * 0.25f),
                        radius = radius * PREVIEW_MINI_SONAR_SCALES[idx],
                        style = Stroke(width = stroke * (if (idx == 0) 0.7f else 0.45f))
                    )
                }
            }

            DialRingStyle.SOLAR_FLARE -> {
                val center = Offset(size.width / 2f, size.height / 2f)
                for (i in 0 until 12) {
                    val isLong = i % 2 == 0
                    val rad = Math.toRadians(-90.0 + i * 30.0)
                    val r0 = radius * 0.78f
                    val r1 = radius * (if (isLong) 1.24f else 1.04f)
                    drawLine(
                        color = accentColor,
                        start = Offset(center.x + (r0 * cos(rad)).toFloat(), center.y + (r0 * sin(rad)).toFloat()),
                        end = Offset(center.x + (r1 * cos(rad)).toFloat(), center.y + (r1 * sin(rad)).toFloat()),
                        strokeWidth = stroke * 0.55f,
                        cap = StrokeCap.Round
                    )
                }
            }

            DialRingStyle.CLASSIC,
            DialRingStyle.SLIM,
            DialRingStyle.SOFT_HALO -> {
                drawCircle(
                    color = trackColor,
                    radius = radius,
                    style = Stroke(width = stroke)
                )
                if (style == DialRingStyle.SOFT_HALO) {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.28f),
                        radius = radius,
                        style = Stroke(width = stroke * 1.9f)
                    )
                }
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 250f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
    }
}

