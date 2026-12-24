package com.example.ui.components

import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.Window
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.input.ControllerProfile
import com.example.input.ControllerSnapshot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControllerPairingDialog(
    controllerSnapshot: ControllerSnapshot,
    hintsEnabled: Boolean = true,
    onEnableHints: () -> Unit = {},
    onDialogKeyEvent: (KeyEvent) -> Boolean = { false },
    onDialogMotionEvent: (MotionEvent) -> Boolean = { false },
    onSelectProfile: (ControllerProfile) -> Unit,
    onResetTest: () -> Unit,
    onUnpair: () -> Unit,
    onDismiss: () -> Unit
) {
    val activeProfile = controllerSnapshot.activeProfile
    val pressed = controllerSnapshot.activePressedKeyCodes
    val tested = controllerSnapshot.testedKeyCodes
    val pairedOrConnected = controllerSnapshot.isPaired
    val deviceName = controllerSnapshot.pairedControllerName
        ?: controllerSnapshot.primaryController?.name
        ?: "Gamepad"

    val pulseAlphaState = if (!pairedOrConnected) {
        val pulseTransition = rememberInfiniteTransition(label = "pair_pulse")
        pulseTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pair_alpha"
        )
    } else null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogView = LocalView.current
        val dialogWindow = remember(dialogView) {
            generateSequence(dialogView as View?) { it.parent as? View }
                .firstNotNullOfOrNull { (it as? DialogWindowProvider)?.window }
        }
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            runCatching { focusRequester.requestFocus() }
        }
        DisposableEffect(dialogWindow, onDialogKeyEvent, onDialogMotionEvent) {
            val window = dialogWindow ?: return@DisposableEffect onDispose { }
            val originalCallback = window.callback ?: return@DisposableEffect onDispose { }
            val wrappedCallback = object : Window.Callback by originalCallback {
                override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                    if (event.keyCode != KeyEvent.KEYCODE_BACK && onDialogKeyEvent(event)) {
                        return true
                    }
                    return originalCallback.dispatchKeyEvent(event)
                }

                override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
                    if (onDialogMotionEvent(event)) return true
                    return originalCallback.dispatchGenericMotionEvent(event)
                }
            }
            window.callback = wrappedCallback
            onDispose {
                if (window.callback === wrappedCallback) {
                    window.callback = originalCallback
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    native.keyCode != KeyEvent.KEYCODE_BACK && onDialogKeyEvent(native)
                }
                .testTag("controller_pairing_dialog"),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (pairedOrConnected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                }
            )
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SportsEsports,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.controller_pairing_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Live pairing status banner
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = Color.Black,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (pairedOrConnected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (pairedOrConnected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .graphicsLayer { alpha = pulseAlphaState?.value ?: 1f }
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        Text(
                            text = if (pairedOrConnected) {
                                stringResource(
                                    R.string.controller_pairing_ready,
                                    deviceName,
                                    activeProfile.displayName
                                )
                            } else {
                                stringResource(R.string.controller_pairing_waiting)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (pairedOrConnected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }

                if (pairedOrConnected && !hintsEnabled) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.controller_pairing_hints_disabled_note),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onEnableHints,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = stringResource(R.string.controller_pairing_enable_hints),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.controller_pairing_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Interactive Visual Controller Tester Deck
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Triggers + Bumpers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                TriggerMeterRow(
                                    label = "L2",
                                    fraction = controllerSnapshot.leftTrigger,
                                    tested = KeyEvent.KEYCODE_BUTTON_L2 in tested
                                )
                                ControllerButtonBadge(
                                    profile = activeProfile,
                                    kind = ControllerButtonKind.LEFT_BUMPER,
                                    size = 24.dp,
                                    isPressed = KeyEvent.KEYCODE_BUTTON_L1 in pressed,
                                    isTested = KeyEvent.KEYCODE_BUTTON_L1 in tested
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                TriggerMeterRow(
                                    label = "R2",
                                    fraction = controllerSnapshot.rightTrigger,
                                    tested = KeyEvent.KEYCODE_BUTTON_R2 in tested
                                )
                                ControllerButtonBadge(
                                    profile = activeProfile,
                                    kind = ControllerButtonKind.RIGHT_BUMPER,
                                    size = 24.dp,
                                    isPressed = KeyEvent.KEYCODE_BUTTON_R1 in pressed,
                                    isTested = KeyEvent.KEYCODE_BUTTON_R1 in tested
                                )
                            }
                        }

                        // D-Pad + Sticks + Face Diamond
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DpadTesterPad(
                                upPressed = KeyEvent.KEYCODE_DPAD_UP in pressed,
                                downPressed = KeyEvent.KEYCODE_DPAD_DOWN in pressed,
                                leftPressed = KeyEvent.KEYCODE_DPAD_LEFT in pressed,
                                rightPressed = KeyEvent.KEYCODE_DPAD_RIGHT in pressed,
                                upTested = KeyEvent.KEYCODE_DPAD_UP in tested,
                                downTested = KeyEvent.KEYCODE_DPAD_DOWN in tested,
                                leftTested = KeyEvent.KEYCODE_DPAD_LEFT in tested,
                                rightTested = KeyEvent.KEYCODE_DPAD_RIGHT in tested
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnalogStickPad(
                                    label = "L",
                                    x = controllerSnapshot.leftStickX,
                                    y = controllerSnapshot.leftStickY
                                )
                                AnalogStickPad(
                                    label = "R",
                                    x = controllerSnapshot.rightStickX,
                                    y = controllerSnapshot.rightStickY
                                )
                            }

                            FaceButtonDiamond(
                                profile = activeProfile,
                                pressedKeyCodes = pressed,
                                testedKeyCodes = tested
                            )
                        }

                        // Last Input Telemetry
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = controllerSnapshot.lastButtonLabel?.let { btn ->
                                    val act = controllerSnapshot.lastActionLabel ?: "Input"
                                    stringResource(R.string.controller_last_button, btn, act)
                                } ?: stringResource(R.string.controller_pairing_tested_count, tested.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.controller_pairing_tested_count, tested.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Icon Style Selector (PlayStation / Xbox / Nintendo)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.controller_pairing_style_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            ControllerProfile.PLAYSTATION,
                            ControllerProfile.XBOX,
                            ControllerProfile.NINTENDO
                        ).forEach { profileOption ->
                            val selected = activeProfile == profileOption
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectProfile(profileOption) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                label = {
                                    Text(
                                        text = profileOption.displayName,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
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
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = if (controllerSnapshot.isPaired) onUnpair else onResetTest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("controller_pairing_reset_button")
                    ) {
                        Text(
                            text = stringResource(
                                if (controllerSnapshot.isPaired) {
                                    R.string.controller_pairing_unpair
                                } else {
                                    R.string.controller_pairing_reset
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("controller_pairing_done_button")
                    ) {
                        Text(
                            text = stringResource(R.string.controller_pairing_done),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TriggerMeterRow(
    label: String,
    fraction: Float,
    tested: Boolean
) {
    val activeFrac = if (fraction > 0.05f) fraction else if (tested) 0.15f else 0f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (fraction > 0.15f) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        LinearProgressIndicator(
            progress = { activeFrac.coerceIn(0f, 1f) },
            modifier = Modifier
                .width(58.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.Black
        )
    }
}

@Composable
private fun DpadTesterPad(
    upPressed: Boolean,
    downPressed: Boolean,
    leftPressed: Boolean,
    rightPressed: Boolean,
    upTested: Boolean,
    downTested: Boolean,
    leftTested: Boolean,
    rightTested: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        DpadCell("▲", upPressed, upTested)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            DpadCell("◀", leftPressed, leftTested)
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black)
            )
            DpadCell("▶", rightPressed, rightTested)
        }
        DpadCell("▼", downPressed, downTested)
    }
}

@Composable
private fun DpadCell(
    glyph: String,
    isPressed: Boolean,
    isTested: Boolean
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            isPressed -> MaterialTheme.colorScheme.primary
            isTested -> Color(0xFF8C94A8)
            else -> Color(0xFF3A3E48)
        },
        label = "dpad_border"
    )
    Surface(
        modifier = Modifier.size(22.dp),
        shape = RoundedCornerShape(4.dp),
        color = Color.Black,
        border = BorderStroke(if (isPressed) 1.8.dp else 1.dp, borderColor)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = glyph,
                style = MaterialTheme.typography.labelSmall,
                color = if (isPressed) MaterialTheme.colorScheme.primary else Color(0xFFDCE1EC)
            )
        }
    }
}

@Composable
private fun AnalogStickPad(
    label: String,
    x: Float,
    y: Float
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Canvas(modifier = Modifier.size(48.dp)) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = Color.Black, radius = r - 1.dp.toPx(), center = center)
            drawCircle(
                color = Color(0xFF3A3E48),
                radius = r - 1.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawLine(
                color = Color(0xFF282B33),
                start = Offset(center.x - r * 0.7f, center.y),
                end = Offset(center.x + r * 0.7f, center.y),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color(0xFF282B33),
                start = Offset(center.x, center.y - r * 0.7f),
                end = Offset(center.x, center.y + r * 0.7f),
                strokeWidth = 1.dp.toPx()
            )
            val travel = r * 0.62f
            val dotPos = Offset(
                center.x + x.coerceIn(-1f, 1f) * travel,
                center.y + y.coerceIn(-1f, 1f) * travel
            )
            val moving = kotlin.math.abs(x) > 0.05f || kotlin.math.abs(y) > 0.05f
            drawCircle(
                color = if (moving) accent else Color(0xFF9EA6BA),
                radius = 5.5.dp.toPx(),
                center = dotPos
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FaceButtonDiamond(
    profile: ControllerProfile,
    pressedKeyCodes: Set<Int>,
    testedKeyCodes: Set<Int>
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ControllerButtonBadge(
            profile = profile,
            kind = ControllerButtonKind.NORTH,
            size = 24.dp,
            isPressed = KeyEvent.KEYCODE_BUTTON_Y in pressedKeyCodes,
            isTested = KeyEvent.KEYCODE_BUTTON_Y in testedKeyCodes
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ControllerButtonBadge(
                profile = profile,
                kind = ControllerButtonKind.WEST,
                size = 24.dp,
                isPressed = KeyEvent.KEYCODE_BUTTON_X in pressedKeyCodes,
                isTested = KeyEvent.KEYCODE_BUTTON_X in testedKeyCodes
            )
            ControllerButtonBadge(
                profile = profile,
                kind = ControllerButtonKind.EAST,
                size = 24.dp,
                isPressed = KeyEvent.KEYCODE_BUTTON_B in pressedKeyCodes,
                isTested = KeyEvent.KEYCODE_BUTTON_B in testedKeyCodes
            )
        }
        ControllerButtonBadge(
            profile = profile,
            kind = ControllerButtonKind.SOUTH,
            size = 24.dp,
            isPressed = KeyEvent.KEYCODE_BUTTON_A in pressedKeyCodes,
            isTested = KeyEvent.KEYCODE_BUTTON_A in testedKeyCodes
        )
    }
}
