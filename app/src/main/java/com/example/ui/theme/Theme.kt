package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

val ServerStatusShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(50)
)

private val RainbowCyclePresets = listOf(
    AccentColorPreset.BERRY_BLUSH,
    AccentColorPreset.PEACH_SORBET,
    AccentColorPreset.SUNSET_GOLD,
    AccentColorPreset.CITRUS_LIME,
    AccentColorPreset.EMERALD_GLOW,
    AccentColorPreset.ELECTRIC_CYAN,
    AccentColorPreset.OCEAN_SKY,
    AccentColorPreset.NEBULA_VIOLET
)

@Composable
fun ServerStatusTheme(
    accentPreset: AccentColorPreset = AccentColorPreset.PURE_WHITE,
    backgroundStyle: BackgroundStyle = BackgroundStyle.AMOLED_BLACK,
    cardShapeStyle: CardShapeStyle = CardShapeStyle.ROUNDED,
    rainbowModeEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    var rainbowIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(rainbowModeEnabled) {
        if (rainbowModeEnabled) {
            while (true) {
                delay(1400L)
                rainbowIndex = (rainbowIndex + 1) % RainbowCyclePresets.size
            }
        }
    }

    val effectivePreset = if (rainbowModeEnabled) RainbowCyclePresets[rainbowIndex] else accentPreset
    val animDuration = if (rainbowModeEnabled) 1100 else 250

    val targetPrimary = effectivePreset.color
    val targetBackground = when (backgroundStyle) {
        BackgroundStyle.AMOLED_BLACK -> PureBlack
        BackgroundStyle.TINTED_DARK -> effectivePreset.darkBackground
        BackgroundStyle.SLATE_MIDNIGHT -> SlateMidnightBg
    }
    val targetSurface = when (backgroundStyle) {
        BackgroundStyle.AMOLED_BLACK -> DarkCharcoal
        BackgroundStyle.TINTED_DARK -> effectivePreset.darkSurface
        BackgroundStyle.SLATE_MIDNIGHT -> SlateMidnightSurface
    }
    val targetTrack = when (backgroundStyle) {
        BackgroundStyle.AMOLED_BLACK -> TrackGray
        BackgroundStyle.TINTED_DARK -> effectivePreset.darkTrack
        BackgroundStyle.SLATE_MIDNIGHT -> SlateMidnightTrack
    }
    val targetOutline = when (backgroundStyle) {
        BackgroundStyle.AMOLED_BLACK -> BorderGray
        BackgroundStyle.TINTED_DARK -> effectivePreset.darkOutline
        BackgroundStyle.SLATE_MIDNIGHT -> SlateMidnightOutline
    }
    val targetMutedText = when (backgroundStyle) {
        BackgroundStyle.AMOLED_BLACK -> MutedGray
        BackgroundStyle.TINTED_DARK -> effectivePreset.darkMutedText
        BackgroundStyle.SLATE_MIDNIGHT -> SlateMidnightMuted
    }

    val primary by animateColorAsState(targetPrimary, tween(animDuration), label = "theme_primary")
    val background by animateColorAsState(targetBackground, tween(animDuration), label = "theme_bg")
    val surface by animateColorAsState(targetSurface, tween(animDuration), label = "theme_surface")
    val track by animateColorAsState(targetTrack, tween(animDuration), label = "theme_track")
    val outline by animateColorAsState(targetOutline, tween(animDuration), label = "theme_outline")
    val mutedText by animateColorAsState(targetMutedText, tween(animDuration), label = "theme_muted")

    val dynamicShapes = remember(cardShapeStyle) {
        Shapes(
            small = RoundedCornerShape(cardShapeStyle.smallDp.dp),
            medium = RoundedCornerShape(cardShapeStyle.mediumDp.dp),
            large = RoundedCornerShape(cardShapeStyle.largeDp.dp),
            extraLarge = RoundedCornerShape(50)
        )
    }

    val colorScheme = remember(primary, background, surface, track, outline, mutedText) {
        darkColorScheme(
            primary = primary,
            onPrimary = PureBlack,
            primaryContainer = primary,
            onPrimaryContainer = PureBlack,
            secondary = primary,
            onSecondary = PureBlack,
            secondaryContainer = track,
            onSecondaryContainer = primary,
            tertiary = mutedText,
            onTertiary = PureWhite,
            background = background,
            onBackground = primary,
            surface = surface,
            onSurface = PureWhite,
            surfaceVariant = track,
            onSurfaceVariant = mutedText,
            surfaceContainer = surface,
            surfaceContainerLow = background,
            surfaceContainerHigh = track,
            outline = outline,
            outlineVariant = track
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = dynamicShapes,
        content = content
    )
}
