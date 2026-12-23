package com.example.ui.settings

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.badges.MewoBadgeId
import com.example.crash.CrashReport
import com.example.crash.CrashReporter
import com.example.monitor.LiveMonitorSnapshot
import com.example.settings.AppSettings
import com.example.settings.MewoSecretCodes
import com.example.settings.MewoSecretId
import com.example.ui.ConnectionVisualState
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DevOptionsTabContent(
    appSettings: AppSettings,
    liveSnapshot: LiveMonitorSnapshot,
    forcedVisualState: ConnectionVisualState?,
    chaosModeEnabled: Boolean,
    lastCrashReport: CrashReport? = null,
    totalCrashCount: Int = 0,
    onSetForceOffline: (Boolean) -> Unit,
    onSetFlakyMode: (Boolean) -> Unit = {},
    onSetForcedVisualState: (ConnectionVisualState?) -> Unit,
    onSelectPingInterval: (Int) -> Unit,
    onSelectPingTimeout: (Int) -> Unit,
    onClearDevOverrides: () -> Unit = {},
    onResetSessionStats: () -> Unit = {},
    onSetChaosMode: (Boolean) -> Unit,
    onUnlockAllBadges: () -> Unit,
    onUnlockEverything: () -> Unit = {},
    onUnlockSectorFurryMode: () -> Unit = {},
    onToggleFurryMode: (Boolean) -> Unit = {},
    onApplyMaxFloofPreset: () -> Unit = {},
    onWipeProgress: () -> Unit,
    onSetTreatLevel: (Int) -> Unit,
    onSetMewoCount: (Int) -> Unit,
    onSimulateCrashPopup: () -> Unit = {},
    onOpenLastCrashReport: () -> Unit = {},
    onClearCrashLogs: () -> Unit = {},
    onFactoryReset: () -> Unit,
    onHideDevTab: () -> Unit
) {
    val context = LocalContext.current
    var confirmResetPending by remember { mutableStateOf(false) }
    var confirmCrashPending by remember { mutableStateOf(false) }
    var confirmNpePending by remember { mutableStateOf(false) }
    var unlockedEverythingNotice by remember { mutableStateOf(false) }
    var unlockedFurryNotice by remember { mutableStateOf(false) }
    var furryVibeIndex by remember { mutableStateOf(0) }
    var unlockCodeInput by remember { mutableStateOf("") }
    var unlockCodeError by remember { mutableStateOf(false) }

    LaunchedEffect(confirmResetPending) {
        if (confirmResetPending) {
            delay(3500L)
            confirmResetPending = false
        }
    }
    LaunchedEffect(confirmCrashPending) {
        if (confirmCrashPending) {
            delay(3500L)
            confirmCrashPending = false
        }
    }
    LaunchedEffect(confirmNpePending) {
        if (confirmNpePending) {
            delay(3500L)
            confirmNpePending = false
        }
    }
    LaunchedEffect(unlockedEverythingNotice) {
        if (unlockedEverythingNotice) {
            delay(3000L)
            unlockedEverythingNotice = false
            unlockedFurryNotice = false
        }
    }

    val dangerColor = MaterialTheme.colorScheme.error

    // Prominent Warning Banner
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dev_warning_banner"),
        shape = MaterialTheme.shapes.medium,
        color = dangerColor.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, dangerColor)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = dangerColor,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(24.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.dev_warning_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = dangerColor
                )
                Text(
                    text = stringResource(R.string.dev_warning_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    // Monitor & Dial Overrides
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
                    imageVector = Icons.Outlined.BugReport,
                    contentDescription = null,
                    tint = dangerColor
                )
                Text(
                    text = stringResource(R.string.dev_network_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.dev_network_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dev_force_offline_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (appSettings.devForceOffline) dangerColor else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.dev_force_offline_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = appSettings.devForceOffline,
                    onCheckedChange = onSetForceOffline,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onError,
                        checkedTrackColor = dangerColor,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = MaterialTheme.colorScheme.background,
                        uncheckedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.testTag("dev_force_offline_switch")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dev_flaky_mode_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (appSettings.devFlakyMode) dangerColor else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.dev_flaky_mode_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = appSettings.devFlakyMode,
                    onCheckedChange = onSetFlakyMode,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onError,
                        checkedTrackColor = dangerColor,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = MaterialTheme.colorScheme.background,
                        uncheckedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.testTag("dev_flaky_mode_switch")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.dev_force_state_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            val stateChoices = listOf(
                null to stringResource(R.string.dev_state_live),
                ConnectionVisualState.OFFLINE to stringResource(R.string.dev_state_offline),
                ConnectionVisualState.CONNECTING to stringResource(R.string.dev_state_wait),
                ConnectionVisualState.ONLINE to stringResource(R.string.dev_state_online),
                ConnectionVisualState.STOPPED to stringResource(R.string.dev_state_stopped)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stateChoices.forEach { (state, label) ->
                    val selected = forcedVisualState == state
                    FilterChip(
                        selected = selected,
                        onClick = { onSetForcedVisualState(state) },
                        label = { Text(text = label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = if (state != null) dangerColor else MaterialTheme.colorScheme.primary,
                            selectedLabelColor = if (state != null) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = if (state != null) dangerColor else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dev_force_state_${state?.name?.lowercase() ?: "live"}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onSelectPingInterval(1) },
                    border = BorderStroke(
                        1.dp,
                        if (appSettings.pingIntervalSeconds == 1) dangerColor else MaterialTheme.colorScheme.outline
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_interval_1s_button")
                ) {
                    Text(
                        text = stringResource(R.string.dev_extreme_interval_1s),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (appSettings.pingIntervalSeconds == 1) dangerColor else MaterialTheme.colorScheme.onSurface
                    )
                }
                OutlinedButton(
                    onClick = { onSelectPingInterval(120) },
                    border = BorderStroke(
                        1.dp,
                        if (appSettings.pingIntervalSeconds == 120) dangerColor else MaterialTheme.colorScheme.outline
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_interval_120s_button")
                ) {
                    Text(
                        text = stringResource(R.string.dev_extreme_interval_120s),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (appSettings.pingIntervalSeconds == 120) dangerColor else MaterialTheme.colorScheme.onSurface
                    )
                }
                OutlinedButton(
                    onClick = { onSelectPingTimeout(150) },
                    border = BorderStroke(
                        1.dp,
                        if (appSettings.pingTimeoutMs == 150) dangerColor else MaterialTheme.colorScheme.outline
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_timeout_150ms_button")
                ) {
                    Text(
                        text = stringResource(R.string.dev_extreme_timeout_150),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (appSettings.pingTimeoutMs == 150) dangerColor else MaterialTheme.colorScheme.onSurface
                    )
                }
                OutlinedButton(
                    onClick = onClearDevOverrides,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_clear_overrides_button")
                ) {
                    Text(
                        text = stringResource(R.string.dev_clear_overrides),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedButton(
                    onClick = onResetSessionStats,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_reset_session_button")
                ) {
                    Text(
                        text = stringResource(R.string.dev_reset_session),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Poll: ${appSettings.pingIntervalSeconds}s • Timeout: ${appSettings.pingTimeoutMs}ms • Peak: ${liveSnapshot.peakWifiMbps} Mbps • Sent: ${liveSnapshot.totalPingsSent}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // State & Storage Mutations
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
                    imageVector = Icons.Outlined.Storage,
                    contentDescription = null,
                    tint = dangerColor
                )
                Text(
                    text = stringResource(R.string.dev_data_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.dev_data_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = unlockCodeInput,
                    onValueChange = {
                        unlockCodeInput = it
                        unlockCodeError = false
                    },
                    label = { Text(stringResource(R.string.dev_unlock_code_label)) },
                    placeholder = { Text(stringResource(R.string.dev_unlock_code_hint)) },
                    isError = unlockCodeError,
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dev_unlock_everything_input")
                )
                Button(
                    onClick = {
                        if (MewoSecretCodes.isDevUnlockEverythingCode(unlockCodeInput)) {
                            val unlockFurry = MewoSecretCodes.isSectorFurryUnlockCode(unlockCodeInput)
                            onUnlockEverything()
                            if (unlockFurry) {
                                onUnlockSectorFurryMode()
                            }
                            unlockCodeInput = ""
                            unlockCodeError = false
                            unlockedFurryNotice = unlockFurry
                            unlockedEverythingNotice = true
                        } else {
                            unlockCodeError = true
                            unlockedEverythingNotice = false
                            unlockedFurryNotice = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 52.dp)
                        .testTag("dev_unlock_everything_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.dev_unlock_everything),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            if (unlockCodeError) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.dev_unlock_code_wrong),
                    style = MaterialTheme.typography.labelSmall,
                    color = dangerColor
                )
            } else if (unlockedEverythingNotice) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        if (unlockedFurryNotice) {
                            R.string.dev_unlock_everything_done
                        } else {
                            R.string.dev_unlock_everything_done_base
                        },
                        MewoBadgeId.entries.size,
                        MewoSecretId.entries.size
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    R.string.dev_unlock_status,
                    appSettings.unlockedBadgeIds.size,
                    MewoBadgeId.entries.size,
                    appSettings.unlockedSecretIds.size,
                    MewoSecretId.entries.size
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = appSettings.furryModeUnlocked) {
                val furryVibes = listOf(
                    "(=^･ω･^=)  Maximum Floof",
                    "(>^ω^<)  Tail wagging!",
                    "ฅ^•ﻌ•^ฅ  Soft paws online",
                    "OwO  Purr engine humming",
                    "UwU  Headpats accepted",
                    ":3  Stay pawsitive!"
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Pets,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.dev_furry_mode_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = stringResource(
                                            if (appSettings.furryModeEnabled) {
                                                R.string.dev_furry_mode_desc_on
                                            } else {
                                                R.string.dev_furry_mode_desc_off
                                            }
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = appSettings.furryModeEnabled,
                                onCheckedChange = onToggleFurryMode,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.background,
                                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.testTag("dev_furry_mode_switch")
                            )
                        }
                        Text(
                            text = furryVibes[furryVibeIndex % furryVibes.size],
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onApplyMaxFloofPreset()
                                    furryVibeIndex = 0
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dev_furry_max_floof_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.dev_furry_max_floof_button),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            OutlinedButton(
                                onClick = { furryVibeIndex = (furryVibeIndex + 1) % furryVibes.size },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dev_furry_vibe_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.dev_furry_vibe_button),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onUnlockAllBadges,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_unlock_all_badges_button")
                ) {
                    Text(
                        text = stringResource(R.string.dev_unlock_all_badges),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedButton(
                    onClick = onWipeProgress,
                    border = BorderStroke(1.dp, dangerColor),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_wipe_progress_button")
                ) {
                    Text(
                        text = stringResource(R.string.dev_wipe_progress),
                        style = MaterialTheme.typography.labelSmall,
                        color = dangerColor
                    )
                }
                OutlinedButton(
                    onClick = { onSetTreatLevel(0) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = stringResource(R.string.dev_treats_zero),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                OutlinedButton(
                    onClick = { onSetTreatLevel(20) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = stringResource(R.string.dev_treat_low_20),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                OutlinedButton(
                    onClick = { onSetTreatLevel(100) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = stringResource(R.string.dev_treats_full),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                OutlinedButton(
                    onClick = { onSetMewoCount(appSettings.mewoCount + 1000) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = stringResource(R.string.dev_mewo_plus_1000),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                OutlinedButton(
                    onClick = { onSetMewoCount(999_999) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = stringResource(R.string.dev_mewo_999999),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                OutlinedButton(
                    onClick = { onSetMewoCount(0) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = stringResource(R.string.dev_mewo_zero),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }

    // Crash & Recovery Lab
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, dangerColor.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ReportProblem,
                    contentDescription = null,
                    tint = dangerColor
                )
                Text(
                    text = stringResource(R.string.dev_crash_lab_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = dangerColor
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.dev_crash_lab_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (lastCrashReport != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Recorded crashes: $totalCrashCount • Last: ${lastCrashReport.exceptionClass} (${lastCrashReport.formattedTimestamp()})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSimulateCrashPopup,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_simulate_crash_popup_button")
                ) {
                    Text(
                        text = stringResource(R.string.dev_simulate_crash_popup),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (lastCrashReport != null) {
                    OutlinedButton(
                        onClick = onOpenLastCrashReport,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dev_view_last_crash_button")
                    ) {
                        Text(
                            text = stringResource(R.string.dev_view_last_crash),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    OutlinedButton(
                        onClick = onClearCrashLogs,
                        border = BorderStroke(1.dp, dangerColor),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dev_clear_crashes_button")
                    ) {
                        Text(
                            text = stringResource(R.string.dev_clear_crashes),
                            style = MaterialTheme.typography.labelSmall,
                            color = dangerColor
                        )
                    }
                }
            }
        }
    }

    // Unstable & Crash Controls
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, dangerColor.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = null,
                    tint = dangerColor
                )
                Text(
                    text = stringResource(R.string.dev_danger_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = dangerColor
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.dev_danger_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dev_chaos_mode_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (chaosModeEnabled) dangerColor else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.dev_chaos_mode_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = chaosModeEnabled,
                    onCheckedChange = onSetChaosMode,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onError,
                        checkedTrackColor = dangerColor,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = MaterialTheme.colorScheme.background,
                        uncheckedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.testTag("dev_chaos_mode_switch")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    if (confirmResetPending) {
                        confirmResetPending = false
                        onFactoryReset()
                    } else {
                        confirmResetPending = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (confirmResetPending) dangerColor else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (confirmResetPending) MaterialTheme.colorScheme.onError else dangerColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("dev_factory_reset_button")
            ) {
                Text(
                    text = stringResource(
                        if (confirmResetPending) R.string.dev_factory_reset_confirm else R.string.dev_factory_reset
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (confirmCrashPending) {
                        confirmCrashPending = false
                        CrashReporter.captureIntentionalTestCrash(context, appSettings) {
                            throw IllegalStateException("Mewo Dev Options intentional test crash")
                        }
                    } else {
                        confirmCrashPending = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = dangerColor,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("dev_crash_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (confirmCrashPending) R.string.dev_crash_confirm else R.string.dev_crash_button
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (confirmNpePending) {
                        confirmNpePending = false
                        CrashReporter.captureIntentionalTestCrash(context, appSettings) {
                            val broken: String? = null
                            @Suppress("ALWAYS_NULL")
                            throw NullPointerException("Dev Options forced null crash (${broken!!.length})")
                        }
                    } else {
                        confirmNpePending = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = dangerColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("dev_npe_crash_button")
            ) {
                Text(
                    text = stringResource(
                        if (confirmNpePending) R.string.dev_npe_crash_confirm else R.string.dev_npe_crash_button
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onHideDevTab,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("dev_hide_tab_button")
            ) {
                Text(
                    text = stringResource(R.string.dev_hide_tab),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
