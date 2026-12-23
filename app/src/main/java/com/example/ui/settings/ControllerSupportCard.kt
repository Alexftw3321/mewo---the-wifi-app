package com.example.ui.settings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SportsEsports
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.input.ControllerProfile
import com.example.input.ControllerSnapshot
import com.example.settings.ControllerPromptMode
import com.example.ui.components.ControllerButtonBadge
import com.example.ui.components.ControllerButtonKind

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControllerSupportCard(
    controllerSnapshot: ControllerSnapshot,
    showControllerHud: Boolean = true,
    promptMode: ControllerPromptMode = ControllerPromptMode.AUTO,
    onSelectPromptMode: (ControllerPromptMode) -> Unit = {},
    onOpenPairingDialog: () -> Unit = {},
    onRefreshDevices: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showButtonPrompts = showControllerHud && when (promptMode) {
        ControllerPromptMode.OFF -> false
        ControllerPromptMode.AUTO -> controllerSnapshot.isConnected
        ControllerPromptMode.PLAYSTATION, ControllerPromptMode.XBOX -> true
    }
    val effectiveProfile = when {
        controllerSnapshot.isConnected -> controllerSnapshot.activeProfile
        promptMode == ControllerPromptMode.XBOX -> ControllerProfile.XBOX
        else -> ControllerProfile.PLAYSTATION
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("controller_support_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (controllerSnapshot.isConnected) 1.5.dp else 1.dp,
            color = if (controllerSnapshot.isConnected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SportsEsports,
                        contentDescription = null,
                        tint = if (controllerSnapshot.isConnected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = stringResource(R.string.controller_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                OutlinedButton(
                    onClick = onRefreshDevices,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("controller_rescan_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = stringResource(R.string.controller_rescan),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (controllerSnapshot.controllers.isNotEmpty()) {
                controllerSnapshot.controllers.forEach { pad ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = pad.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val batteryText = pad.batteryPercent?.let { "Battery $it%" } ?: "USB / BT Active"
                            val rumbleText = if (pad.hasRumble) "Rumble Ready" else "Standard Input"
                            Text(
                                text = "${pad.profile.displayName} • $batteryText • $rumbleText",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (controllerSnapshot.isPaired) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = controllerSnapshot.pairedControllerName ?: "Paired Controller",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${controllerSnapshot.activeProfile.displayName} • Paired via Button Push • ${controllerSnapshot.testedKeyCodes.size} inputs tested",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.controller_none_connected),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onOpenPairingDialog,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("controller_pair_test_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.SportsEsports,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.controller_pair_test_button),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (controllerSnapshot.lastButtonLabel != null || controllerSnapshot.lastAxisSummary != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        controllerSnapshot.lastButtonLabel?.let { btn ->
                            val act = controllerSnapshot.lastActionLabel ?: "Input"
                            Text(
                                text = stringResource(R.string.controller_last_button, btn, act),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        controllerSnapshot.lastAxisSummary?.let { axis ->
                            Text(
                                text = stringResource(R.string.controller_last_axis, axis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.controller_prompt_mode_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ControllerPromptMode.entries.forEach { mode ->
                    val selected = promptMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPromptMode(mode) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("controller_prompt_mode_${mode.name.lowercase()}"),
                        label = {
                            Text(
                                text = mode.label,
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

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.controller_bindings_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (showButtonPrompts) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ControllerBindingChip(effectiveProfile, ControllerButtonKind.NORTH, "Settings")
                    ControllerBindingChip(effectiveProfile, ControllerButtonKind.SOUTH, "Ping / Tap")
                    ControllerBindingChip(effectiveProfile, ControllerButtonKind.WEST, "Pet Mewo")
                    ControllerBindingChip(effectiveProfile, ControllerButtonKind.EAST, "Reset / Back")
                    ControllerBindingChip(effectiveProfile, ControllerButtonKind.LEFT_BUMPER, "Auto / Prev Tab")
                    ControllerBindingChip(effectiveProfile, ControllerButtonKind.RIGHT_BUMPER, "Mewo / Next Tab")
                }
            } else {
                Text(
                    text = stringResource(
                        if (!showControllerHud || promptMode == ControllerPromptMode.OFF) {
                            R.string.controller_shortcuts_hidden_hint
                        } else {
                            R.string.controller_shortcuts_controller_only_hint
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("controller_shortcuts_hidden_note")
                )
            }
        }
    }
}

@Composable
private fun ControllerBindingChip(
    profile: ControllerProfile,
    kind: ControllerButtonKind,
    actionLabel: String
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ControllerButtonBadge(
                profile = profile,
                kind = kind,
                size = 18.dp
            )
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
