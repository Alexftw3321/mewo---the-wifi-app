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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SettingsSuggest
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsUsefulControlsCard(
    autoPingOnResume: Boolean,
    lowDataMode: Boolean,
    showHomeGradeChip: Boolean,
    showHomeResetButton: Boolean,
    mewoTapStep: Int,
    onToggleAutoPingOnResume: (Boolean) -> Unit,
    onToggleLowDataMode: (Boolean) -> Unit,
    onToggleShowHomeGradeChip: (Boolean) -> Unit,
    onToggleShowHomeResetButton: (Boolean) -> Unit,
    onSelectMewoTapStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_useful_controls_card"),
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
                    imageVector = Icons.Outlined.SettingsSuggest,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.useful_settings_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.useful_settings_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            UsefulSwitchRow(
                title = stringResource(R.string.useful_auto_ping_title),
                subtitle = stringResource(R.string.useful_auto_ping_desc),
                checked = autoPingOnResume,
                onCheckedChange = onToggleAutoPingOnResume,
                testTag = "switch_auto_ping_resume"
            )
            Spacer(modifier = Modifier.height(8.dp))
            UsefulSwitchRow(
                title = stringResource(R.string.useful_low_data_title),
                subtitle = stringResource(R.string.useful_low_data_desc),
                checked = lowDataMode,
                onCheckedChange = onToggleLowDataMode,
                testTag = "switch_low_data_mode"
            )
            Spacer(modifier = Modifier.height(8.dp))
            UsefulSwitchRow(
                title = stringResource(R.string.useful_home_grade_title),
                subtitle = stringResource(R.string.useful_home_grade_desc),
                checked = showHomeGradeChip,
                onCheckedChange = onToggleShowHomeGradeChip,
                testTag = "switch_home_grade_chip"
            )
            Spacer(modifier = Modifier.height(8.dp))
            UsefulSwitchRow(
                title = stringResource(R.string.useful_home_reset_title),
                subtitle = stringResource(R.string.useful_home_reset_desc),
                checked = showHomeResetButton,
                onCheckedChange = onToggleShowHomeResetButton,
                testTag = "switch_home_reset_button"
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.useful_mewo_step_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.useful_mewo_step_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(1, 5, 10).forEach { step ->
                    val selected = mewoTapStep == step
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMewoTapStep(step) },
                        label = { Text("+$step", style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.background,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mewo_step_$step")
                    )
                }
            }
        }
    }
}

@Composable
private fun UsefulSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 58.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Switch, onClick = { onCheckedChange(!checked) })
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
