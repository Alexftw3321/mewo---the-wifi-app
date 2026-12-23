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
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Shuffle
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
import com.example.badges.BadgeUnlocks
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.BackgroundStyle
import com.example.ui.theme.DialRingStyle
import kotlin.random.Random

private data class ThemeVibeBundle(
    val id: String,
    val label: String,
    val accent: AccentColorPreset,
    val background: BackgroundStyle,
    val dialStyle: DialRingStyle
)

private val THEME_VIBE_BUNDLES = listOf(
    ThemeVibeBundle(
        id = "pastel_kitty",
        label = "Pastel Kitty",
        accent = AccentColorPreset.SOFT_ROSE,
        background = BackgroundStyle.TINTED_DARK,
        dialStyle = DialRingStyle.SOFT_HALO
    ),
    ThemeVibeBundle(
        id = "cyber_mint",
        label = "Cyber Mint",
        accent = AccentColorPreset.SOFT_MINT,
        background = BackgroundStyle.AMOLED_BLACK,
        dialStyle = DialRingStyle.RADAR_SEGMENTS
    ),
    ThemeVibeBundle(
        id = "midnight_lavender",
        label = "Midnight Lavender",
        accent = AccentColorPreset.LAVENDER,
        background = BackgroundStyle.TINTED_DARK,
        dialStyle = DialRingStyle.CAT_PAW_TICKS
    ),
    ThemeVibeBundle(
        id = "warm_honey",
        label = "Warm Honey",
        accent = AccentColorPreset.HONEY_BUTTER,
        background = BackgroundStyle.AMOLED_BLACK,
        dialStyle = DialRingStyle.CLASSIC
    ),
    ThemeVibeBundle(
        id = "mono_sleek",
        label = "Mono Sleek",
        accent = AccentColorPreset.PURE_WHITE,
        background = BackgroundStyle.AMOLED_BLACK,
        dialStyle = DialRingStyle.SLIM
    ),
    ThemeVibeBundle(
        id = "emerald_terminal",
        label = "Emerald Terminal",
        accent = AccentColorPreset.EMERALD_GLOW,
        background = BackgroundStyle.AMOLED_BLACK,
        dialStyle = DialRingStyle.HEX_GRID
    ),
    ThemeVibeBundle(
        id = "ocean_drift",
        label = "Ocean Drift",
        accent = AccentColorPreset.OCEAN_SKY,
        background = BackgroundStyle.SLATE_MIDNIGHT,
        dialStyle = DialRingStyle.SONAR_RIPPLE
    ),
    ThemeVibeBundle(
        id = "sunset_arcade",
        label = "Sunset Arcade",
        accent = AccentColorPreset.PEACH_SORBET,
        background = BackgroundStyle.TINTED_DARK,
        dialStyle = DialRingStyle.SOLAR_FLARE
    ),
    ThemeVibeBundle(
        id = "berry_fizz",
        label = "Berry Fizz",
        accent = AccentColorPreset.BERRY_BLUSH,
        background = BackgroundStyle.AMOLED_BLACK,
        dialStyle = DialRingStyle.SOFT_HALO
    ),
    ThemeVibeBundle(
        id = "nebula_dream",
        label = "Nebula Dream",
        accent = AccentColorPreset.NEBULA_VIOLET,
        background = BackgroundStyle.SLATE_MIDNIGHT,
        dialStyle = DialRingStyle.HEX_GRID
    ),
    ThemeVibeBundle(
        id = "electric_ice",
        label = "Electric Cyan",
        accent = AccentColorPreset.ELECTRIC_CYAN,
        background = BackgroundStyle.SLATE_MIDNIGHT,
        dialStyle = DialRingStyle.RADAR_SEGMENTS
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceThemeBundlesCard(
    selectedPreset: AccentColorPreset,
    selectedBackgroundStyle: BackgroundStyle,
    unlockedBadgeIds: Set<String>,
    onApplyThemeBundle: (AccentColorPreset, BackgroundStyle, DialRingStyle) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("appearance_vibes_card"),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.appearance_vibes_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                OutlinedButton(
                    onClick = {
                        val unlockedStyles = DialRingStyle.entries.filter {
                            BadgeUnlocks.isDialStyleUnlocked(it, unlockedBadgeIds)
                        }
                        val nextAccent = AccentColorPreset.entries
                            .filter { it != selectedPreset }
                            .ifEmpty { AccentColorPreset.entries }
                            .random(Random)
                        val nextBg = BackgroundStyle.entries.random(Random)
                        val nextDial = unlockedStyles.ifEmpty { listOf(DialRingStyle.CLASSIC) }.random(Random)
                        onApplyThemeBundle(nextAccent, nextBg, nextDial)
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("appearance_shuffle_theme_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shuffle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.appearance_shuffle_theme),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.appearance_vibes_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                THEME_VIBE_BUNDLES.forEach { bundle ->
                    val active = selectedPreset == bundle.accent &&
                        selectedBackgroundStyle == bundle.background
                    OutlinedButton(
                        onClick = {
                            val resolvedDial = if (BadgeUnlocks.isDialStyleUnlocked(bundle.dialStyle, unlockedBadgeIds)) {
                                bundle.dialStyle
                            } else {
                                DialRingStyle.CLASSIC
                            }
                            onApplyThemeBundle(bundle.accent, bundle.background, resolvedDial)
                        },
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) bundle.accent.color else MaterialTheme.colorScheme.outline
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("appearance_vibe_${bundle.id}")
                    ) {
                        Text(
                            text = bundle.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) bundle.accent.color else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
