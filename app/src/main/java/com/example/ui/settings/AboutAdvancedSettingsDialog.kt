package com.example.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AppSettingsAlt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.settings.AppSettings
import kotlinx.coroutines.delay

enum class HiddenAboutPanel {
    APP_ADVANCED,
    SDK_ADVANCED
}

@Composable
fun AboutAdvancedSettingsDialog(
    panel: HiddenAboutPanel,
    appSettings: AppSettings,
    onToggleAutoPingOnResume: (Boolean) -> Unit,
    onToggleLowDataMode: (Boolean) -> Unit,
    onToggleVpnFallback: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    onToggleDialTelemetry: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onApplyMatrixPreset: () -> Unit,
    onApplyGhostPreset: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedAppId by remember(panel) { mutableStateOf(false) }

    LaunchedEffect(copiedAppId) {
        if (copiedAppId) {
            delay(1800L)
            copiedAppId = false
        }
    }

    val isAppPanel = panel == HiddenAboutPanel.APP_ADVANCED
    val dialogShape = RoundedCornerShape(minOf(appSettings.cardShapeStyle.mediumDp, 10).dp)
    val innerShape = RoundedCornerShape(minOf(appSettings.cardShapeStyle.smallDp, 8).dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = dialogShape,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag(
            if (isAppPanel) "about_app_advanced_dialog" else "about_sdk_advanced_dialog"
        ),
        icon = {
            Icon(
                imageVector = if (isAppPanel) Icons.Outlined.AppSettingsAlt else Icons.Outlined.Android,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(
                        if (isAppPanel) R.string.about_adv_app_title else R.string.about_adv_sdk_title
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.about_adv_badge_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = innerShape,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isAppPanel) {
                            DialogMetaLine(
                                label = stringResource(R.string.about_package_label),
                                value = BuildConfig.APPLICATION_ID
                            )
                            DialogMetaLine(
                                label = stringResource(R.string.about_version_label),
                                value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                            )
                        } else {
                            DialogMetaLine(
                                label = stringResource(R.string.about_android_sdk_label),
                                value = "API ${Build.VERSION.SDK_INT}"
                            )
                            DialogMetaLine(
                                label = stringResource(R.string.about_adv_release_label),
                                value = "Android ${Build.VERSION.RELEASE}"
                            )
                            DialogMetaLine(
                                label = stringResource(R.string.about_adv_device_label),
                                value = "${Build.MANUFACTURER} ${Build.MODEL}"
                            )
                            val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull()
                            if (!primaryAbi.isNullOrBlank()) {
                                DialogMetaLine(
                                    label = stringResource(R.string.about_adv_abi_label),
                                    value = primaryAbi
                                )
                            }
                        }
                    }
                }

                if (isAppPanel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(BuildConfig.APPLICATION_ID))
                                copiedAppId = true
                            },
                            shape = innerShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("about_adv_copy_app_id_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(
                                    if (copiedAppId) R.string.about_adv_copied else R.string.about_adv_copy_id
                                ),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", BuildConfig.APPLICATION_ID, null)
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                }
                            },
                            shape = innerShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("about_adv_open_app_info_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.about_adv_app_info),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    DialogSwitchRow(
                        label = stringResource(R.string.about_adv_auto_ping),
                        subtitle = stringResource(R.string.about_adv_auto_ping_desc),
                        checked = appSettings.autoPingOnResume,
                        onCheckedChange = onToggleAutoPingOnResume,
                        testTag = "about_adv_auto_ping_switch"
                    )
                    DialogSwitchRow(
                        label = stringResource(R.string.about_adv_low_data),
                        subtitle = stringResource(R.string.about_adv_low_data_desc),
                        checked = appSettings.lowDataMode,
                        onCheckedChange = onToggleLowDataMode,
                        testTag = "about_adv_low_data_switch"
                    )
                    DialogSwitchRow(
                        label = stringResource(R.string.about_adv_vpn_fallback),
                        subtitle = stringResource(R.string.about_adv_vpn_fallback_desc),
                        checked = appSettings.allowVpnFallback,
                        onCheckedChange = onToggleVpnFallback,
                        testTag = "about_adv_vpn_fallback_switch"
                    )
                    DialogSwitchRow(
                        label = stringResource(R.string.about_adv_keep_screen_on),
                        subtitle = stringResource(R.string.about_adv_keep_screen_on_desc),
                        checked = appSettings.keepScreenOnEnabled,
                        onCheckedChange = onToggleKeepScreenOn,
                        testTag = "about_adv_keep_screen_on_switch"
                    )

                    OutlinedButton(
                        onClick = onApplyMatrixPreset,
                        shape = innerShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("about_adv_apply_matrix_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Terminal,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.secrets_apply_matrix),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Settings.ACTION_WIFI_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }
                        },
                        shape = innerShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("about_adv_open_wifi_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.about_adv_wifi_settings),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    DialogSwitchRow(
                        label = stringResource(R.string.about_adv_bg_service),
                        subtitle = stringResource(R.string.about_adv_bg_service_desc),
                        checked = appSettings.backgroundServiceEnabled,
                        onCheckedChange = onToggleBackgroundService,
                        testTag = "about_adv_bg_service_switch"
                    )
                    DialogSwitchRow(
                        label = stringResource(R.string.about_adv_telemetry),
                        subtitle = stringResource(R.string.about_adv_telemetry_desc),
                        checked = appSettings.showDialTelemetry,
                        onCheckedChange = onToggleDialTelemetry,
                        testTag = "about_adv_telemetry_switch"
                    )
                    DialogSwitchRow(
                        label = stringResource(R.string.about_adv_haptics),
                        subtitle = stringResource(R.string.about_adv_haptics_desc),
                        checked = appSettings.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        testTag = "about_adv_haptics_switch"
                    )

                    OutlinedButton(
                        onClick = onApplyGhostPreset,
                        shape = innerShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("about_adv_apply_ghost_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.secrets_apply_ghost),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                shape = innerShape,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("about_adv_done_button")
            ) {
                Text(stringResource(R.string.about_adv_done))
            }
        }
    )
}

@Composable
private fun DialogMetaLine(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DialogSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
