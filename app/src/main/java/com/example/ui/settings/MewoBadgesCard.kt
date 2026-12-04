package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.MewoAudioPlayer
import com.example.audio.MewoSound
import com.example.badges.BadgeUnlocks
import com.example.badges.MewoBadgeId

private fun iconForBadge(badge: MewoBadgeId): ImageVector = when (badge) {
    MewoBadgeId.FIRST_PET -> Icons.Outlined.Pets
    MewoBadgeId.FULL_TUMMY -> Icons.Outlined.Restaurant
    MewoBadgeId.LASER_POUNCER -> Icons.Outlined.AutoAwesome
    MewoBadgeId.NIGHT_OWL -> Icons.Outlined.Bedtime
    MewoBadgeId.SPEEDY_WIFI -> Icons.Outlined.Speed
    MewoBadgeId.PIANO_MAESTRO -> Icons.Outlined.MusicNote
    MewoBadgeId.LASER_CHAMPION -> Icons.Outlined.FlashOn
    MewoBadgeId.CENTURY_CLUB -> Icons.Outlined.Bolt
    MewoBadgeId.NETWORK_EXPLORER -> Icons.Outlined.Public
    MewoBadgeId.MEMORY_GENIUS -> Icons.Outlined.Psychology
    MewoBadgeId.WHISKER_JUMPER -> Icons.Outlined.StarOutline
    MewoBadgeId.DRUMMER_PAW -> Icons.Outlined.SportsEsports
}

@Composable
fun MewoBadgesCard(
    unlockedBadgeIds: Set<String>
) {
    val haptics = LocalHapticFeedback.current
    val badges = MewoBadgeId.entries
    val unlockedCount = badges.count { BadgeUnlocks.isBadgeUnlocked(it, unlockedBadgeIds) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_badges_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mewo_badges_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = stringResource(R.string.mewo_badges_progress, unlockedCount, badges.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.mewo_badges_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            badges.chunked(2).forEachIndexed { rowIndex, rowItems ->
                if (rowIndex > 0) Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { badge ->
                        val unlocked = BadgeUnlocks.isBadgeUnlocked(badge, unlockedBadgeIds)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 84.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable(
                                    enabled = unlocked,
                                    role = Role.Button,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        MewoAudioPlayer.playSound(MewoSound.CHIRP)
                                    }
                                )
                                .testTag("mewo_badge_${badge.id}"),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(
                                width = if (unlocked) 1.5.dp else 1.dp,
                                color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (unlocked) iconForBadge(badge) else Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = badge.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (unlocked) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = badge.requirement,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = badge.rewardSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (unlocked) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

