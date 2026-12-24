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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.input.ControllerProfile
import com.example.input.ControllerSnapshot
import com.example.settings.ControllerPromptMode
import com.example.ui.components.ControllerButtonBadge
import com.example.ui.components.ControllerButtonKind
import com.example.ui.components.ServerStatusDial
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ServerStatusScreen(
    uiState: ServerStatusUiState,
    controllerSnapshot: ControllerSnapshot = ControllerSnapshot(),
    onDialTap: () -> Unit,
    onIncrementMewo: () -> Unit,
    onResetMewo: () -> Unit,
    onToggleAutoShowcase: () -> Unit,
    onStopApp: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMewoTab: () -> Unit = {},
    onNyanSecretTriggered: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var previousVisualState by remember { mutableStateOf<ConnectionVisualState?>(null) }
    var rapidDialTapCount by remember { mutableStateOf(0) }
    var lastDialTapAtMs by remember { mutableStateOf(0L) }
    var furryPillIndex by remember { mutableStateOf(0) }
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
        Box(modifier = Modifier.fillMaxSize()) {
            if (uiState.furryModeEnabled) {
                FurryPawBackgroundOverlay(modifier = Modifier.fillMaxSize())
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
            val haptics = LocalHapticFeedback.current
            val handleDialTap = remember(uiState.hapticsEnabled, haptics, onNyanSecretTriggered, onDialTap) {
                {
                    if (uiState.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (now - lastDialTapAtMs <= 850L) {
                        rapidDialTapCount++
                    } else {
                        rapidDialTapCount = 1
                    }
                    lastDialTapAtMs = now
                    if (rapidDialTapCount >= 10) {
                        rapidDialTapCount = 0
                        onNyanSecretTriggered()
                    }
                    onDialTap()
                }
            }
            val handleMewoTap = remember(
                uiState.hapticsEnabled,
                uiState.mewoSoundOnTapEnabled,
                uiState.randomMewoVoicesEnabled,
                haptics,
                onIncrementMewo
            ) {
                {
                    if (uiState.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    if (uiState.mewoSoundOnTapEnabled) {
                        MewoAudioPlayer.playTapSound(uiState.randomMewoVoicesEnabled)
                    }
                    onIncrementMewo()
                }
            }
            val isLandscape = maxWidth > maxHeight && maxWidth >= 480.dp
            val showButtonPrompts = uiState.showControllerHud && when (uiState.controllerPromptMode) {
                ControllerPromptMode.OFF -> false
                ControllerPromptMode.AUTO -> controllerSnapshot.isConnected
                ControllerPromptMode.PLAYSTATION, ControllerPromptMode.XBOX -> true
            }
            val effectiveProfile = when {
                controllerSnapshot.isConnected -> controllerSnapshot.activeProfile
                uiState.controllerPromptMode == ControllerPromptMode.XBOX -> ControllerProfile.XBOX
                else -> ControllerProfile.PLAYSTATION
            }

            if (isLandscape) {
                val baseDialSize = min(maxHeight * 0.68f, maxWidth * 0.39f).coerceIn(155.dp, 280.dp)
                val dialSize = (baseDialSize * uiState.dialScalePreset.factor).coerceIn(135.dp, 310.dp)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                    ) {
                        ServerStatusDial(
                            uiState = uiState,
                            dialSize = dialSize,
                            onDialClick = handleDialTap
                        )
                        if (showButtonPrompts) {
                            ControllerButtonBadge(
                                profile = effectiveProfile,
                                kind = ControllerButtonKind.SOUTH,
                                size = 26.dp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val showTopModePill = !(uiState.showDialTelemetry &&
                                uiState.visualState == ConnectionVisualState.ONLINE)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showTopModePill,
                                    enter = fadeIn(tween(200)),
                                    exit = fadeOut(tween(200))
                                ) {
                                    ModeIndicatorPill(uiState = uiState)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                if (uiState.showMewoCornerButton) {
                                    MewoCornerButton(
                                        onClick = onOpenMewoTab,
                                        showButtonPrompt = showButtonPrompts,
                                        controllerProfile = effectiveProfile
                                    )
                                }
                                SettingsCornerButton(
                                    onClick = onOpenSettings,
                                    showButtonPrompt = showButtonPrompts,
                                    controllerProfile = effectiveProfile
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (uiState.showMewoCounter) {
                                MewoCounterRow(
                                    count = uiState.mewoCount,
                                    tapStep = uiState.mewoTapStep,
                                    showResetButton = uiState.showHomeResetButton,
                                    furryModeEnabled = uiState.furryModeEnabled,
                                    onIncrement = handleMewoTap,
                                    onReset = onResetMewo,
                                    showButtonPrompts = showButtonPrompts,
                                    controllerProfile = effectiveProfile
                                )
                            }
                            if (uiState.showHomeGradeChip && uiState.visualState == ConnectionVisualState.ONLINE) {
                                HomeGradeChip(
                                    wifiSpeedMbps = uiState.wifiSpeedMbps,
                                    pingMs = uiState.googlePingMs,
                                    furryModeEnabled = uiState.furryModeEnabled
                                )
                            }
                            if (uiState.showHomeMoodBanner) {
                                HomeMoodPill(
                                    treatHappiness = uiState.treatHappiness,
                                    furryModeEnabled = uiState.furryModeEnabled,
                                    onClick = onOpenMewoTab
                                )
                            }
                            if (uiState.furryModeEnabled) {
                                SectorFurryPill(
                                    phraseIndex = furryPillIndex,
                                    onClick = {
                                        furryPillIndex++
                                        if (uiState.hapticsEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        if (uiState.mewoSoundOnTapEnabled) {
                                            MewoAudioPlayer.playTapSound(uiState.randomMewoVoicesEnabled)
                                        }
                                    }
                                )
                            }
                        }

                        ControlsFooter(
                            isAutoShowcase = uiState.controlMode == ControlMode.AUTO,
                            isStopped = uiState.isServiceStopped,
                            furryModeEnabled = uiState.furryModeEnabled,
                            onToggleAutoShowcase = onToggleAutoShowcase,
                            onStopApp = onStopApp,
                            showButtonPrompts = showButtonPrompts,
                            controllerProfile = effectiveProfile
                        )
                    }
                }
            } else {
                val baseDialSize = min(maxWidth - 24.dp, maxHeight * 0.42f).coerceIn(150.dp, 300.dp)
                val dialSize = (baseDialSize * uiState.dialScalePreset.factor).coerceIn(132.dp, 326.dp)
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
                        if (uiState.showMewoCornerButton) {
                            MewoCornerButton(
                                onClick = onOpenMewoTab,
                                showButtonPrompt = showButtonPrompts,
                                controllerProfile = effectiveProfile,
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                        }

                        val showTopModePill = !(uiState.showDialTelemetry &&
                            uiState.visualState == ConnectionVisualState.ONLINE)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 60.dp)
                                .padding(top = 8.dp)
                                .align(Alignment.TopCenter),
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
                            showButtonPrompt = showButtonPrompts,
                            controllerProfile = effectiveProfile,
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ServerStatusDial(
                                uiState = uiState,
                                dialSize = dialSize,
                                onDialClick = handleDialTap
                            )
                            if (showButtonPrompts) {
                                ControllerButtonBadge(
                                    profile = effectiveProfile,
                                    kind = ControllerButtonKind.SOUTH,
                                    size = 26.dp
                                )
                            }
                        }

                        if (uiState.showMewoCounter) {
                            MewoCounterRow(
                                count = uiState.mewoCount,
                                tapStep = uiState.mewoTapStep,
                                showResetButton = uiState.showHomeResetButton,
                                furryModeEnabled = uiState.furryModeEnabled,
                                onIncrement = handleMewoTap,
                                onReset = onResetMewo,
                                showButtonPrompts = showButtonPrompts,
                                controllerProfile = effectiveProfile
                            )
                        }
                        if (uiState.showHomeGradeChip && uiState.visualState == ConnectionVisualState.ONLINE) {
                            HomeGradeChip(
                                wifiSpeedMbps = uiState.wifiSpeedMbps,
                                pingMs = uiState.googlePingMs,
                                furryModeEnabled = uiState.furryModeEnabled
                            )
                        }
                        if (uiState.showHomeMoodBanner) {
                            HomeMoodPill(
                                treatHappiness = uiState.treatHappiness,
                                furryModeEnabled = uiState.furryModeEnabled,
                                onClick = onOpenMewoTab
                            )
                        }
                        if (uiState.furryModeEnabled) {
                            SectorFurryPill(
                                phraseIndex = furryPillIndex,
                                onClick = {
                                    furryPillIndex++
                                    if (uiState.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    if (uiState.mewoSoundOnTapEnabled) {
                                        MewoAudioPlayer.playTapSound(uiState.randomMewoVoicesEnabled)
                                    }
                                }
                            )
                        }
                    }

                    ControlsFooter(
                        isAutoShowcase = uiState.controlMode == ControlMode.AUTO,
                        isStopped = uiState.isServiceStopped,
                        furryModeEnabled = uiState.furryModeEnabled,
                        onToggleAutoShowcase = onToggleAutoShowcase,
                        onStopApp = onStopApp,
                        showButtonPrompts = showButtonPrompts,
                        controllerProfile = effectiveProfile,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun MewoCounterRow(
    count: Int,
    tapStep: Int = 1,
    showResetButton: Boolean = true,
    furryModeEnabled: Boolean = false,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    showButtonPrompts: Boolean = false,
    controllerProfile: ControllerProfile = ControllerProfile.PLAYSTATION,
    modifier: Modifier = Modifier
) {
    val baseMewoLabel = stringResource(
        if (furryModeEnabled) R.string.boop_counter_label else R.string.mewo_counter_label,
        count
    )
    val mewoLabel = if (tapStep > 1) "$baseMewoLabel (+$tapStep)" else baseMewoLabel
    val mewoCd = stringResource(R.string.cd_mewo_counter, count)
    val resetCd = stringResource(R.string.cd_mewo_reset)
    val burstProgress = remember { Animatable(1f) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val sparkleColor = MaterialTheme.colorScheme.onBackground

    LaunchedEffect(count) {
        val isMilestone = count > 0 && (count == 1 || count == 10 || count % 25 == 0)
        if (count > 0 && (furryModeEnabled || isMilestone)) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                1f,
                animationSpec = tween(
                    durationMillis = if (furryModeEnabled) 780 else 650,
                    easing = androidx.compose.animation.core.LinearEasing
                )
            )
        }
    }

    val reusableBurstHeartPath = remember { Path() }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (burstProgress.value < 0.99f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val t = burstProgress.value
                val fade = ((1f - t) * (1f - t * 0.25f)).coerceIn(0f, 1f)
                val origin = Offset(size.width * 0.34f, size.height * 0.48f)
                val gravity = 290.dp.toPx()
                val seedShift = (count % 5) * 9f
                val particleCount = if (furryModeEnabled) 14 else 10
                for (i in 0 until particleCount) {
                    val spreadDeg = -148f + i * (116f / (particleCount - 1)) + seedShift * (if (i % 2 == 0) 0.4f else -0.4f)
                    val rad = Math.toRadians(spreadDeg.toDouble())
                    val speed = (82f + (i % 4) * 28f).dp.toPx()
                    val sway = sin((t * Math.PI * 2.5 + i * 1.1).toDouble()).toFloat() * 10.dp.toPx()
                    val vx = cos(rad).toFloat() * speed
                    val vy = sin(rad).toFloat() * speed - 36.dp.toPx()
                    val px = origin.x + vx * t + sway
                    val py = origin.y + vy * t + 0.5f * gravity * t * t
                    val col = (if (i % 3 == 0) sparkleColor else primaryColor).copy(alpha = fade)
                    val spinDeg = (if (i % 2 == 0) 1f else -1f) * t * 180f + i * 25f
                    when (i % 4) {
                        0 -> {
                            // Mini heart
                            val hs = (5.5f * (1f - t * 0.3f)).dp.toPx()
                            rotate(degrees = spinDeg * 0.25f, pivot = Offset(px, py)) {
                                reusableBurstHeartPath.reset()
                                reusableBurstHeartPath.moveTo(px, py + hs * 0.9f)
                                reusableBurstHeartPath.cubicTo(px - hs * 1.4f, py + hs * 0.1f, px - hs * 1.1f, py - hs * 1.0f, px, py - hs * 0.3f)
                                reusableBurstHeartPath.cubicTo(px + hs * 1.1f, py - hs * 1.0f, px + hs * 1.4f, py + hs * 0.1f, px, py + hs * 0.9f)
                                reusableBurstHeartPath.close()
                                drawPath(reusableBurstHeartPath, color = col)
                            }
                        }
                        1 -> {
                            // 4-point sparkle
                            val arm = (6.5f * (1f - t * 0.35f)).dp.toPx()
                            rotate(degrees = spinDeg * 0.5f, pivot = Offset(px, py)) {
                                drawLine(col, Offset(px - arm, py), Offset(px + arm, py), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(col, Offset(px, py - arm), Offset(px, py + arm), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                            }
                        }
                        2 -> {
                            // Tumbling confetti ribbon
                            val len = 6.dp.toPx()
                            rotate(degrees = spinDeg, pivot = Offset(px, py)) {
                                drawLine(col, Offset(px - len * 0.5f, py), Offset(px + len * 0.5f, py), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                            }
                        }
                        else -> {
                            // Tiny bouncing paw
                            val pr = (3.4f * (1f - t * 0.3f)).dp.toPx()
                            drawCircle(col, radius = pr, center = Offset(px, py))
                            drawCircle(col, radius = pr * 0.5f, center = Offset(px - pr * 0.9f, py - pr * 1.1f))
                            drawCircle(col, radius = pr * 0.5f, center = Offset(px + pr * 0.9f, py - pr * 1.1f))
                        }
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                if (showButtonPrompts) {
                    ControllerButtonBadge(
                        profile = controllerProfile,
                        kind = ControllerButtonKind.WEST,
                        size = 22.dp
                    )
                }
            }

            if (showResetButton) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                            text = stringResource(
                                if (furryModeEnabled) R.string.boop_reset_label else R.string.mewo_reset_label
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                    if (showButtonPrompts) {
                        ControllerButtonBadge(
                            profile = controllerProfile,
                            kind = ControllerButtonKind.EAST,
                            size = 22.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCornerButton(
    onClick: () -> Unit,
    showButtonPrompt: Boolean = false,
    controllerProfile: ControllerProfile = ControllerProfile.PLAYSTATION,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.minimumInteractiveComponentSize(),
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
        if (showButtonPrompt) {
            ControllerButtonBadge(
                profile = controllerProfile,
                kind = ControllerButtonKind.NORTH,
                size = 20.dp
            )
        }
    }
}

@Composable
private fun MewoCornerButton(
    onClick: () -> Unit,
    showButtonPrompt: Boolean = false,
    controllerProfile: ControllerProfile = ControllerProfile.PLAYSTATION,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.minimumInteractiveComponentSize(),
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
                    .testTag("mewo_corner_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Pets,
                    contentDescription = stringResource(R.string.cd_open_mewo)
                )
            }
        }
        if (showButtonPrompt) {
            ControllerButtonBadge(
                profile = controllerProfile,
                kind = ControllerButtonKind.RIGHT_BUMPER,
                size = 20.dp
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
        ControlMode.AUTO -> stringResource(
            if (uiState.furryModeEnabled) R.string.mode_furry_auto else R.string.mode_auto_loop_active
        )
        ControlMode.LIVE -> when {
            isStopped -> stringResource(
                if (uiState.furryModeEnabled) R.string.mode_furry_stopped else R.string.mode_service_stopped
            )
            uiState.wifiSpeedMbps > 0 || uiState.googlePingMs != null ->
                stringResource(
                    if (uiState.furryModeEnabled) R.string.mode_furry_live_speed else R.string.mode_live_speed,
                    uiState.wifiSpeedMbps,
                    pingText
                )
            else -> stringResource(
                if (uiState.furryModeEnabled) R.string.mode_furry_live else R.string.mode_live_monitor
            )
        }
    }

    val blinkAlphaState = if (!isStopped) {
        val infiniteTransition = rememberInfiniteTransition(label = "live_dot_blink")
        infiniteTransition.animateFloat(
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
    } else null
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
                    .graphicsLayer { alpha = blinkAlphaState?.value ?: 0.35f }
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
    furryModeEnabled: Boolean = false,
    onToggleAutoShowcase: () -> Unit,
    onStopApp: () -> Unit,
    showButtonPrompts: Boolean = false,
    controllerProfile: ControllerProfile = ControllerProfile.PLAYSTATION,
    modifier: Modifier = Modifier
) {
    val groupDescription = stringResource(R.string.cd_controls_group)
    val stopDescription = stringResource(R.string.cd_stop_button)
    val helperText = when {
        isAutoShowcase -> stringResource(
            if (furryModeEnabled) R.string.helper_furry_auto else R.string.helper_auto_showcase
        )
        isStopped -> stringResource(
            if (furryModeEnabled) R.string.helper_furry_stopped else R.string.helper_service_stopped
        )
        furryModeEnabled -> stringResource(R.string.helper_furry_mode)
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
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AutoShowcaseButton(
                        label = stringResource(R.string.control_auto_mode),
                        isSelected = isAutoShowcase,
                        testTag = "control_auto",
                        onClick = onToggleAutoShowcase
                    )
                    if (showButtonPrompts) {
                        ControllerButtonBadge(
                            profile = controllerProfile,
                            kind = ControllerButtonKind.LEFT_BUMPER,
                            size = 18.dp,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !isStopped,
                    enter = fadeIn(tween(180)) + expandHorizontally(),
                    exit = fadeOut(tween(180)) + shrinkHorizontally()
                ) {
                    Row(verticalAlignment = Alignment.Top) {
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
    furryModeEnabled: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moodLabel = when {
        treatHappiness <= 40 -> stringResource(
            if (furryModeEnabled) R.string.home_furry_mood_hungry else R.string.home_mood_hungry
        )
        treatHappiness >= 80 -> stringResource(
            if (furryModeEnabled) R.string.home_furry_mood_cozy else R.string.home_mood_cozy
        )
        else -> stringResource(
            if (furryModeEnabled) R.string.home_furry_mood_happy else R.string.home_mood_happy
        )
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
                text = stringResource(
                    if (furryModeEnabled) R.string.home_furry_mood_pill_text else R.string.home_mood_pill_text,
                    treatHappiness,
                    moodLabel
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun HomeGradeChip(
    wifiSpeedMbps: Int,
    pingMs: Long?,
    furryModeEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val grade = when {
        wifiSpeedMbps >= 100 && (pingMs ?: 999L) <= 35L -> "A+"
        wifiSpeedMbps >= 65 && (pingMs ?: 999L) <= 75L -> "A"
        wifiSpeedMbps >= 45 && (pingMs ?: 999L) <= 120L -> "B"
        else -> "C"
    }
    val pingText = pingMs?.let { "${it} ms" } ?: "--"
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
        modifier = modifier.testTag("home_grade_chip")
    ) {
        Text(
            text = stringResource(
                if (furryModeEnabled) R.string.home_furry_grade_chip else R.string.home_grade_chip_text,
                grade,
                pingText
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SectorFurryPill(
    phraseIndex: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phrases = listOf(
        "(>^ω^<) • Sector Furry Mode",
        "UwU • Tail wagging",
        "=^._.^= • Soft paws online",
        "ฅ^•ﻌ•^ฅ • Ready for headpats",
        "OwO • Purr engine humming",
        ":3 • Stay pawsitive!"
    )
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("home_furry_mode_pill")
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .animateContentSize(),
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
                text = phrases[phraseIndex % phrases.size],
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class BgParticleSpec(
    val x: Float,
    val y: Float,
    val speedY: Float,
    val swayAmp: Float,
    val kind: Int
)

private val BG_PARTICLE_SPECS = arrayOf(
    BgParticleSpec(0.12f, 0.14f, 0.22f, 0.055f, 0),
    BgParticleSpec(0.84f, 0.18f, 0.18f, 0.048f, 1),
    BgParticleSpec(0.20f, 0.44f, 0.25f, 0.060f, 2),
    BgParticleSpec(0.86f, 0.50f, 0.16f, 0.050f, 0),
    BgParticleSpec(0.14f, 0.78f, 0.20f, 0.065f, 1),
    BgParticleSpec(0.80f, 0.84f, 0.24f, 0.052f, 2),
    BgParticleSpec(0.46f, 0.08f, 0.14f, 0.045f, 2),
    BgParticleSpec(0.55f, 0.90f, 0.19f, 0.058f, 0),
    BgParticleSpec(0.32f, 0.26f, 0.21f, 0.040f, 1),
    BgParticleSpec(0.68f, 0.34f, 0.23f, 0.046f, 2),
    BgParticleSpec(0.30f, 0.68f, 0.17f, 0.052f, 0),
    BgParticleSpec(0.70f, 0.64f, 0.26f, 0.044f, 1)
)

@Composable
private fun FurryPawBackgroundOverlay(
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val sparkleColor = MaterialTheme.colorScheme.onBackground
    val driftTransition = rememberInfiniteTransition(label = "furry_paw_bg_drift")
    val phaseState = driftTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "furry_paw_bg_phase"
    )
    val reusableHeartPath = remember { Path() }
    Canvas(modifier = modifier) {
        val phase = phaseState.value
        val w = size.width
        val h = size.height
        val baseR = (size.minDimension * 0.025f).coerceIn(9.dp.toPx(), 16.dp.toPx())
        val strokeW = 2.dp.toPx()
        for (idx in BG_PARTICLE_SPECS.indices) {
            val spec = BG_PARTICLE_SPECS[idx]
            val t = ((phase * spec.speedY * 4f) + idx * 0.13f) % 1f
            val wave = sin((t * Math.PI * 2.0 + idx * 1.3).toDouble()).toFloat()
            val cx = w * ((spec.x + wave * spec.swayAmp + t * (if (idx % 2 == 0) 0.04f else -0.04f)).coerceIn(0.05f, 0.95f))
            val cy = h * (((spec.y - phase * (0.15f + spec.speedY * 0.35f)) % 1f + 1f) % 1f)
            val tilt = wave * 20f + (idx * 17f % 40f - 20f)
            val pulseScale = 0.85f + 0.25f * ((cos((phase * Math.PI * 4.0 + idx).toDouble()).toFloat() + 1f) * 0.5f)
            val col = (if (spec.kind == 2 && idx % 4 == 2) sparkleColor else primaryColor).copy(
                alpha = (if (spec.kind == 2) 0.10f * pulseScale else 0.075f * pulseScale).coerceIn(0.03f, 0.16f)
            )
            val r = baseR * pulseScale
            when (spec.kind) {
                0 -> {
                    rotate(degrees = tilt, pivot = Offset(cx, cy)) {
                        drawCircle(color = col, radius = r * 0.95f, center = Offset(cx, cy))
                        drawCircle(color = col, radius = r * 0.48f, center = Offset(cx - r * 0.92f, cy - r * 0.95f))
                        drawCircle(color = col, radius = r * 0.48f, center = Offset(cx - r * 0.30f, cy - r * 1.32f))
                        drawCircle(color = col, radius = r * 0.48f, center = Offset(cx + r * 0.36f, cy - r * 1.32f))
                        drawCircle(color = col, radius = r * 0.48f, center = Offset(cx + r * 0.95f, cy - r * 0.92f))
                    }
                }
                1 -> {
                    val hs = r * 0.9f
                    rotate(degrees = tilt * 0.7f, pivot = Offset(cx, cy)) {
                        reusableHeartPath.reset()
                        reusableHeartPath.moveTo(cx, cy + hs * 0.9f)
                        reusableHeartPath.cubicTo(cx - hs * 1.4f, cy + hs * 0.1f, cx - hs * 1.1f, cy - hs * 1.0f, cx, cy - hs * 0.3f)
                        reusableHeartPath.cubicTo(cx + hs * 1.1f, cy - hs * 1.0f, cx + hs * 1.4f, cy + hs * 0.1f, cx, cy + hs * 0.9f)
                        reusableHeartPath.close()
                        drawPath(path = reusableHeartPath, color = col)
                    }
                }
                else -> {
                    val arm = r * 0.95f
                    rotate(degrees = phase * 180f + idx * 30f, pivot = Offset(cx, cy)) {
                        drawLine(col, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = strokeW, cap = StrokeCap.Round)
                        drawLine(col, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = strokeW, cap = StrokeCap.Round)
                    }
                }
            }
        }
    }
}
