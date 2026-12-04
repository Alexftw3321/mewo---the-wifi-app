package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp

val ServerStatusShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(50)
)

@Composable
fun ServerStatusTheme(
    accentPreset: AccentColorPreset = AccentColorPreset.PURE_WHITE,
    backgroundStyle: BackgroundStyle = BackgroundStyle.AMOLED_BLACK,
    content: @Composable () -> Unit
) {
    val targetPrimary = accentPreset.color
    val targetBackground = when (backgroundStyle) {
        BackgroundStyle.AMOLED_BLACK -> PureBlack
        BackgroundStyle.TINTED_DARK -> accentPreset.darkBackground
    }
    val targetSurface = when (backgroundStyle) {
        BackgroundStyle.AMOLED_BLACK -> DarkCharcoal
        BackgroundStyle.TINTED_DARK -> accentPreset.darkSurface
    }
    val targetTrack = when (backgroundStyle) {
        BackgroundStyle.AMOLED_BLACK -> TrackGray
        BackgroundStyle.TINTED_DARK -> accentPreset.darkTrack
    }
    val targetOutline = when (backgroundStyle) {
        BackgroundStyle.AMOLED_BLACK -> BorderGray
        BackgroundStyle.TINTED_DARK -> accentPreset.darkOutline
    }
    val targetMutedText = when (backgroundStyle) {
        BackgroundStyle.AMOLED_BLACK -> MutedGray
        BackgroundStyle.TINTED_DARK -> accentPreset.darkMutedText
    }

    val primary by animateColorAsState(targetPrimary, tween(250), label = "theme_primary")
    val background by animateColorAsState(targetBackground, tween(250), label = "theme_bg")
    val surface by animateColorAsState(targetSurface, tween(250), label = "theme_surface")
    val track by animateColorAsState(targetTrack, tween(250), label = "theme_track")
    val outline by animateColorAsState(targetOutline, tween(250), label = "theme_outline")
    val mutedText by animateColorAsState(targetMutedText, tween(250), label = "theme_muted")

    val colorScheme = darkColorScheme(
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ServerStatusShapes,
        content = content
    )
}
