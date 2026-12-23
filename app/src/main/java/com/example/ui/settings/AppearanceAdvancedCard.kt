package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AnimationSpeedMode
import com.example.ui.theme.CardShapeStyle
import com.example.ui.theme.DialScalePreset
import com.example.ui.theme.StatusLabelMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceAdvancedCard(
    cardShapeStyle: CardShapeStyle,
    dialScalePreset: DialScalePreset,
    animationSpeedMode: AnimationSpeedMode,
    statusLabelMode: StatusLabelMode,
    dialCenterGlowEnabled: Boolean,
    rainbowModeEnabled: Boolean,
    rainbowSecretUnlocked: Boolean,
    onSelectCardShape: (CardShapeStyle) -> Unit,
    onSelectDialScale: (DialScalePreset) -> Unit,
    onSelectAnimationSpeed: (AnimationSpeedMode) -> Unit,
    onSelectStatusLabelMode: (StatusLabelMode) -> Unit,
    onToggleDialCenterGlow: (Boolean) -> Unit,
    onToggleRainbowMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("appearance_advanced_card"),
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
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.appearance_advanced_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.appearance_advanced_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))
            ChipGroupLabel(stringResource(R.string.appearance_card_shape_label))
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CardShapeStyle.entries.forEach { shape ->
                    val selected = shape == cardShapeStyle
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCardShape(shape) },
                        label = { Text(shape.displayName, style = MaterialTheme.typography.labelMedium) },
                        colors = advancedChipColors(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("card_shape_${shape.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            ChipGroupLabel(stringResource(R.string.appearance_dial_scale_label))
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DialScalePreset.entries.forEach { scale ->
                    val selected = scale == dialScalePreset
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectDialScale(scale) },
                        label = { Text(scale.displayName, style = MaterialTheme.typography.labelMedium) },
                        colors = advancedChipColors(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dial_scale_${scale.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            ChipGroupLabel(stringResource(R.string.appearance_anim_speed_label))
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimationSpeedMode.entries.forEach { mode ->
                    val selected = mode == animationSpeedMode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectAnimationSpeed(mode) },
                        label = { Text(mode.displayName, style = MaterialTheme.typography.labelMedium) },
                        colors = advancedChipColors(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("anim_speed_${mode.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            ChipGroupLabel(stringResource(R.string.appearance_status_label_mode))
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusLabelMode.entries.forEach { mode ->
                    val selected = mode == statusLabelMode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectStatusLabelMode(mode) },
                        label = { Text(mode.displayName, style = MaterialTheme.typography.labelMedium) },
                        colors = advancedChipColors(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("label_mode_${mode.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            AdvancedSwitchRow(
                title = stringResource(R.string.appearance_center_glow_title),
                subtitle = stringResource(R.string.appearance_center_glow_desc),
                checked = dialCenterGlowEnabled,
                enabled = true,
                showLock = false,
                onCheckedChange = onToggleDialCenterGlow,
                testTag = "switch_dial_center_glow"
            )

            Spacer(modifier = Modifier.height(8.dp))
            AdvancedSwitchRow(
                title = stringResource(R.string.appearance_rainbow_mode_title),
                subtitle = if (rainbowSecretUnlocked) {
                    stringResource(R.string.appearance_rainbow_mode_desc)
                } else {
                    stringResource(R.string.appearance_rainbow_mode_locked)
                },
                checked = rainbowModeEnabled,
                enabled = true,
                showLock = !rainbowSecretUnlocked && !rainbowModeEnabled,
                onCheckedChange = onToggleRainbowMode,
                testTag = "switch_rainbow_mode"
            )
        }
    }
}

@Composable
private fun ChipGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun advancedChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    containerColor = MaterialTheme.colorScheme.background,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun AdvancedSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    showLock: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 58.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .testTag(testTag),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (showLock) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    } else if (testTag == "switch_rainbow_mode") {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }
    }
}
