package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.MewoAudioPlayer
import com.example.audio.MewoSound
import com.example.ui.components.ServerStatusDial
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ServerStatusScreen(
    uiState: ServerStatusUiState,
    onDialTap: () -> Unit,
    onIncrementMewo: () -> Unit,
    onResetMewo: () -> Unit,
    onToggleAutoShowcase: () -> Unit,
    onStopApp: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMewoTab: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var previousVisualState by remember { mutableStateOf<ConnectionVisualState?>(null) }
    LaunchedEffect(uiState.visualState, uiState.onlineChimeEnabled, uiState.controlMode) {
        val prev = previousVisualState
        previousVisualState = uiState.visualState
        if (uiState.onlineChimeEnabled &&
            uiState.controlMode == ControlMode.LIVE &&
            prev != null &&
            (prev == ConnectionVisualState.CONNECTING || prev == ConnectionVisualState.OFFLINE) &&
            uiState.visualState == ConnectionVisualState.ONLINE
        ) {
            MewoAudioPlayer.playOnlineChime()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val haptics = LocalHapticFeedback.current
            val handleDialTap = {
                if (uiState.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onDialTap()
            }
            val handleMewoTap = {
                if (uiState.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                if (uiState.mewoSoundOnTapEnabled) {
                    MewoAudioPlayer.playTapSound(uiState.randomMewoVoicesEnabled)
                }
                onIncrementMewo()
            }
            val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp

            if (isCompactLandscape) {
                val dialSize = min(maxHeight * 0.68f, maxWidth * 0.40f).coerceIn(180.dp, 280.dp)
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                        ) {
                            ServerStatusDial(
                                uiState = uiState,
                                dialSize = dialSize,
                                onDialClick = handleDialTap
                            )
                            if (uiState.showMewoCounter) {
                                MewoCounterRow(
                                    count = uiState.mewoCount,
                                    onIncrement = handleMewoTap,
                                    onReset = onResetMewo
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 16.dp, end = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
                        ) {
                            val showTopModePill = !(uiState.showDialTelemetry &&
                                uiState.visualState == ConnectionVisualState.ONLINE)
                            AnimatedVisibility(
                                visible = showTopModePill,
                                enter = fadeIn(tween(200)),
                                exit = fadeOut(tween(200))
                            ) {
                                ModeIndicatorPill(uiState = uiState)
                            }
                            ControlsFooter(
                                isAutoShowcase = uiState.controlMode == ControlMode.AUTO,
                                isStopped = uiState.isServiceStopped,
                                onToggleAutoShowcase = onToggleAutoShowcase,
                                onStopApp = onStopApp
                            )
                        }
                    }

                    SettingsCornerButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            } else {
                val dialSize = min(maxWidth - 24.dp, maxHeight * 0.48f).coerceIn(210.dp, 320.dp)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        val showTopModePill = !(uiState.showDialTelemetry &&
                            uiState.visualState == ConnectionVisualState.ONLINE)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 56.dp)
                                .align(Alignment.Center),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showTopModePill,
                                enter = fadeIn(tween(200)),
                                exit = fadeOut(tween(200))
                            ) {
                                ModeIndicatorPill(uiState = uiState)
                            }
                        }
                        SettingsCornerButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)
                    ) {
                        ServerStatusDial(
                            uiState = uiState,
                            dialSize = dialSize,
                            onDialClick = handleDialTap
                        )
                        if (uiState.showMewoCounter) {
                            MewoCounterRow(
                                count = uiState.mewoCount,
                                onIncrement = handleMewoTap,
                                onReset = onResetMewo
                            )
                        }
                        if (uiState.showHomeMoodBanner) {
                            HomeMoodPill(
                                treatHappiness = uiState.treatHappiness,
                                onClick = onOpenMewoTab
                            )
                        }
                    }

                    ControlsFooter(
                        isAutoShowcase = uiState.controlMode == ControlMode.AUTO,
                        isStopped = uiState.isServiceStopped,
                        onToggleAutoShowcase = onToggleAutoShowcase,
                        onStopApp = onStopApp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MewoCounterRow(
    count: Int,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mewoLabel = stringResource(R.string.mewo_counter_label, count)
    val mewoCd = stringResource(R.string.cd_mewo_counter, count)
    val resetCd = stringResource(R.string.cd_mewo_reset)
    val burstProgress = remember { Animatable(1f) }
    val primaryColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(count) {
        val isMilestone = count > 0 && (count == 1 || count == 10 || count % 25 == 0)
        if (isMilestone) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, animationSpec = tween(durationMillis = 520))
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (burstProgress.value < 0.99f) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = 1f - burstProgress.value }
            ) {
                val center = Offset(size.width * 0.35f, size.height * 0.5f)
                val maxR = size.minDimension * 0.95f
                val radius = maxR * (0.35f + burstProgress.value * 0.85f)
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val px = center.x + (radius * cos(angle)).toFloat()
                    val py = center.y + (radius * sin(angle)).toFloat()
                    drawCircle(
                        color = primaryColor,
                        radius = (1f - burstProgress.value * 0.5f) * 4.5.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
        Button(
            onClick = onIncrement,
            shape = MaterialTheme.shapes.extraLarge,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .animateContentSize()
                .semantics { contentDescription = mewoCd }
                .testTag("mewo_counter_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Pets,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = mewoLabel,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }

        OutlinedButton(
            onClick = onReset,
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(
                width = 1.dp,
                color = if (count > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                }
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = if (count > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .semantics { contentDescription = resetCd }
                .testTag("mewo_reset_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.mewo_reset_label),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
        }
    }
}

@Composable
private fun SettingsCornerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        IconButton(
            onClick = onClick,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .size(48.dp)
                .testTag("settings_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.cd_open_settings)
            )
        }
    }
}

@Composable
private fun ModeIndicatorPill(
    uiState: ServerStatusUiState,
    modifier: Modifier = Modifier
) {
    val isStopped = uiState.controlMode == ControlMode.LIVE &&
        uiState.visualState == ConnectionVisualState.STOPPED

    val pingText = uiState.googlePingMs?.let { "${it} ms" } ?: "--"

    val badgeText = when (uiState.controlMode) {
        ControlMode.AUTO -> stringResource(R.string.mode_auto_loop_active)
        ControlMode.LIVE -> when {
            isStopped -> stringResource(R.string.mode_service_stopped)
            uiState.wifiSpeedMbps > 0 || uiState.googlePingMs != null ->
                stringResource(R.string.mode_live_speed, uiState.wifiSpeedMbps, pingText)
            else -> stringResource(R.string.mode_live_monitor)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "live_dot_blink")
    val blinkAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1000
                1f at 0
                1f at 490
                0.15f at 500
                0.15f at 990
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_alpha"
    )
    val badgeCd = stringResource(R.string.cd_mode_badge, badgeText)

    Surface(
        modifier = modifier
            .semantics { contentDescription = badgeCd }
            .testTag("mode_indicator_pill"),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .graphicsLayer { alpha = if (isStopped) 0.35f else blinkAlpha }
                    .clip(CircleShape)
                    .background(
                        if (isStopped) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
            )
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    letterSpacing = 0.25.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ControlsFooter(
    isAutoShowcase: Boolean,
    isStopped: Boolean,
    onToggleAutoShowcase: () -> Unit,
    onStopApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val groupDescription = stringResource(R.string.cd_controls_group)
    val stopDescription = stringResource(R.string.cd_stop_button)
    val helperText = when {
        isAutoShowcase -> stringResource(R.string.helper_auto_showcase)
        isStopped -> stringResource(R.string.helper_service_stopped)
        else -> stringResource(R.string.helper_live_monitor)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier
                .semantics { contentDescription = groupDescription }
                .testTag("controls_group"),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .padding(6.dp)
                    .animateContentSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutoShowcaseButton(
                    label = stringResource(R.string.control_auto_mode),
                    isSelected = isAutoShowcase,
                    testTag = "control_auto",
                    onClick = onToggleAutoShowcase
                )

                AnimatedVisibility(
                    visible = !isStopped,
                    enter = fadeIn(tween(180)) + expandHorizontally(),
                    exit = fadeOut(tween(180)) + shrinkHorizontally()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(6.dp))
                        StopServiceButton(
                            label = stringResource(R.string.control_stop),
                            description = stopDescription,
                            onClick = onStopApp
                        )
                    }
                }
            }
        }

        Text(
            text = helperText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("helper_text")
        )
    }
}

@Composable
private fun StopServiceButton(
    label: String,
    description: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = MaterialTheme.colorScheme.onSurface),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = description }
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("control_stop"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun AutoShowcaseButton(
    label: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "btn_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 200),
        label = "btn_fg"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = MaterialTheme.colorScheme.onSurface),
                role = Role.Switch,
                onClick = onClick
            )
            .semantics {
                selected = isSelected
            }
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun HomeMoodPill(
    treatHappiness: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moodLabel = when {
        treatHappiness <= 40 -> stringResource(R.string.home_mood_hungry)
        treatHappiness >= 80 -> stringResource(R.string.home_mood_cozy)
        else -> stringResource(R.string.home_mood_happy)
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("home_mood_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Pets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.home_mood_pill_text, treatHappiness, moodLabel),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
