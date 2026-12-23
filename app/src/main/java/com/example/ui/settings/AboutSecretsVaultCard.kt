package com.example.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.monitor.LiveMonitorSnapshot
import com.example.settings.MewoSecretCodes
import com.example.settings.MewoSecretId

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutSecretsVaultCard(
    unlockedSecretIds: Set<String>,
    liveSnapshot: LiveMonitorSnapshot,
    onUnlockSecret: (MewoSecretId) -> Boolean,
    onApplyMatrixPreset: () -> Unit,
    onApplyGhostPreset: () -> Unit,
    modifier: Modifier = Modifier
) {
    var passcode by remember { mutableStateOf("") }
    var feedbackText by remember { mutableStateOf<String?>(null) }
    var feedbackIsPositive by remember { mutableStateOf(true) }
    val konamiBuffer = remember { mutableStateListOf<String>() }

    val unlockedCount = MewoSecretId.entries.count { it.id in unlockedSecretIds }
    val totalCount = MewoSecretId.entries.size

    fun handleDirection(dir: String) {
        konamiBuffer.add(dir)
        while (konamiBuffer.size > MewoSecretCodes.KONAMI_SEQUENCE.size) {
            konamiBuffer.removeAt(0)
        }
        if (konamiBuffer.toList() == MewoSecretCodes.KONAMI_SEQUENCE) {
            konamiBuffer.clear()
            val fresh = onUnlockSecret(MewoSecretId.RAINBOW_CHROMA)
            feedbackIsPositive = true
            feedbackText = if (fresh) {
                "Konami code accepted! Rainbow Chroma unlocked!"
            } else {
                "Konami code accepted! Rainbow Chroma is ready in Appearance."
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("about_secrets_vault_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (unlockedCount > 0) 1.5.dp else 1.dp,
            color = if (unlockedCount == totalCount) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.secrets_vault_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = "$unlockedCount / $totalCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.secrets_vault_desc),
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
                    value = passcode,
                    onValueChange = { passcode = it },
                    label = { Text(stringResource(R.string.secrets_passcode_label)) },
                    placeholder = { Text(stringResource(R.string.secrets_passcode_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("secrets_passcode_input")
                )
                Button(
                    onClick = {
                        val matched = MewoSecretCodes.resolvePasscode(passcode)
                        if (matched != null) {
                            val fresh = onUnlockSecret(matched)
                            feedbackIsPositive = true
                            feedbackText = if (fresh) {
                                "Unlocked ${matched.title}! ${matched.reward}"
                            } else {
                                "${matched.title} is already unlocked."
                            }
                            passcode = ""
                        } else {
                            feedbackIsPositive = false
                            feedbackText = "No secret matched that code. Check the clues below!"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 52.dp)
                        .testTag("secrets_unlock_button")
                ) {
                    Text(stringResource(R.string.secrets_unlock_button))
                }
            }

            AnimatedVisibility(visible = feedbackText != null) {
                Text(
                    text = feedbackText.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (feedbackIsPositive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.secrets_konami_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (konamiBuffer.isEmpty()) {
                    stringResource(R.string.secrets_konami_hint)
                } else {
                    "Entered: ${konamiBuffer.size} / ${MewoSecretCodes.KONAMI_SEQUENCE.size}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                KonamiPadButton(
                    dir = "UP",
                    icon = Icons.Filled.KeyboardArrowUp,
                    contentDesc = stringResource(R.string.cd_konami_up),
                    onClick = { handleDirection("UP") }
                )
                KonamiPadButton(
                    dir = "DOWN",
                    icon = Icons.Filled.KeyboardArrowDown,
                    contentDesc = stringResource(R.string.cd_konami_down),
                    onClick = { handleDirection("DOWN") }
                )
                KonamiPadButton(
                    dir = "LEFT",
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDesc = stringResource(R.string.cd_konami_left),
                    onClick = { handleDirection("LEFT") }
                )
                KonamiPadButton(
                    dir = "RIGHT",
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDesc = stringResource(R.string.cd_konami_right),
                    onClick = { handleDirection("RIGHT") }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MewoSecretId.entries.forEach { secret ->
                    val unlocked = secret.id in unlockedSecretIds
                    SecretRow(secret = secret, unlocked = unlocked)
                }
            }

            AnimatedVisibility(
                visible = MewoSecretId.MYSTICAT_SHRINE.id in unlockedSecretIds,
                enter = fadeIn() + expandVertically()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .testTag("secret_mysticat_shrine"),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Pets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Mysticat Shrine",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = " /\\_/\\\n( o.o )\n > ^ <  mewo!",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = MewoSecretId.MATRIX_HACKER.id in unlockedSecretIds,
                enter = fadeIn() + expandVertically()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("secret_matrix_terminal"),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Terminal,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Net Matrix Terminal",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "> state=${liveSnapshot.visualState.name}  link=${liveSnapshot.wifiSpeedMbps}Mbps  rtt=${liveSnapshot.lastPingLatencyMs ?: -1}ms",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onApplyMatrixPreset,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("secret_apply_matrix_button")
                        ) {
                            Text(
                                text = stringResource(R.string.secrets_apply_matrix),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = MewoSecretId.GHOST_MINIMAL.id in unlockedSecretIds ||
                    MewoSecretId.NYAN_BOOST.id in unlockedSecretIds,
                enter = fadeIn() + expandVertically()
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (MewoSecretId.GHOST_MINIMAL.id in unlockedSecretIds) {
                        OutlinedButton(
                            onClick = onApplyGhostPreset,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("secret_apply_ghost_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VisibilityOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.secrets_apply_ghost),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    if (MewoSecretId.NYAN_BOOST.id in unlockedSecretIds) {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.secrets_nyan_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KonamiPadButton(
    dir: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    onClick: () -> Unit
) {
    OutlinedIconButton(
        onClick = onClick,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = IconButtonDefaults.outlinedIconButtonColors(
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier
            .size(48.dp)
            .testTag("konami_${dir.lowercase()}")
    ) {
        Icon(imageVector = icon, contentDescription = contentDesc)
    }
}

@Composable
private fun SecretRow(
    secret: MewoSecretId,
    unlocked: Boolean
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = 1.dp,
            color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("secret_row_${secret.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Outlined.Lock,
                contentDescription = null,
                tint = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = secret.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (unlocked) secret.reward else secret.clue,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
