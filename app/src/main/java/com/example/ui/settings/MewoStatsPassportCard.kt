package com.example.ui.settings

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
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.MewoAudioPlayer
import com.example.audio.MewoSound
import com.example.badges.MewoBadgeId
import com.example.monitor.LiveMonitorSnapshot
import com.example.settings.AppSettings

private val CAT_FORTUNES = listOf(
    "A crisp 1ms packet brings cozy good news today!",
    "Keep the treat bowl topped up — lucky whiskers await.",
    "Tonight's moon favors double-jump high scores.",
    "Your Wi-Fi channels look extra fluffy and clear.",
    "A purring cat beside the router boosts morale +100%.",
    "Play three piano notes to summon cosmic focus.",
    "Golden koi bring extra luck when the pond sparkles.",
    "Take one deep whisker breath between pings for calm vibes."
)

@Composable
fun MewoStatsPassportCard(
    appSettings: AppSettings,
    liveSnapshot: LiveMonitorSnapshot,
    unlockedCount: Int
) {
    val haptics = LocalHapticFeedback.current
    var fortuneIndex by remember { mutableIntStateOf(0) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_passport_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Badge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.mewo_passport_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.mewo_passport_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            val rows = listOf(
                stringResource(R.string.mewo_passport_label_pets) to "${appSettings.mewoCount}",
                stringResource(R.string.mewo_passport_label_badges) to "$unlockedCount / ${MewoBadgeId.entries.size}",
                stringResource(R.string.mewo_passport_label_laser) to "${appSettings.laserBestScore}",
                stringResource(R.string.mewo_passport_label_jump) to "${appSettings.jumpBestScore}",
                stringResource(R.string.mewo_passport_label_memory) to "${appSettings.memoryBestStreak}",
                stringResource(R.string.mewo_passport_label_piano) to "${appSettings.pianoNotesPlayed}",
                stringResource(R.string.mewo_passport_label_beats) to "${appSettings.bongoBeatsPlayed}",
                stringResource(R.string.mewo_passport_label_fish) to "${appSettings.fishBestScore}",
                stringResource(R.string.mewo_passport_label_mouse) to "${appSettings.mouseBestScore}",
                stringResource(R.string.mewo_passport_label_peak_wifi) to "${liveSnapshot.peakWifiMbps} Mbps"
            )

            rows.chunked(2).forEachIndexed { rowIdx, pair ->
                if (rowIdx > 0) Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { (label, value) ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = CAT_FORTUNES[fortuneIndex],
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("mewo_fortune_text")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    MewoAudioPlayer.playSound(MewoSound.PURR)
                    fortuneIndex = (fortuneIndex + 1) % CAT_FORTUNES.size
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("mewo_draw_fortune_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.mewo_passport_draw_fortune),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
