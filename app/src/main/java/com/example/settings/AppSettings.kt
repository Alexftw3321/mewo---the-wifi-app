package com.example.settings

import com.example.badges.PianoVoice
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.AnimationSpeedMode
import com.example.ui.theme.BackgroundStyle
import com.example.ui.theme.CardShapeStyle
import com.example.ui.theme.DialRingStyle
import com.example.ui.theme.DialScalePreset
import com.example.ui.theme.StatusLabelMode

enum class PingTarget(val label: String, val endpointDescription: String) {
    GOOGLE_204("Google 204", "www.google.com/generate_204"),
    CLIENTS3_GOOGLE("Clients3", "clients3.google.com/generate_204"),
    GOOGLE_DNS_TCP("Google DNS", "8.8.8.8:53 & google.com:443"),
    CLOUDFLARE_1111("Cloudflare", "cp.cloudflare.com/generate_204 & 1.1.1.1:53"),
    QUAD9_DNS("Quad9", "9.9.9.9:53 & dns.quad9.net:443")
}

enum class ControllerPromptMode(val label: String) {
    AUTO("Only When Connected"),
    PLAYSTATION("Always PS (△✕□○)"),
    XBOX("Always Xbox (YABX)"),
    OFF("Hidden")
}

data class AppSettings(
    val accentPreset: AccentColorPreset = AccentColorPreset.PURE_WHITE,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.AMOLED_BLACK,
    val cardShapeStyle: CardShapeStyle = CardShapeStyle.ROUNDED,
    val dialRingStyle: DialRingStyle = DialRingStyle.CLASSIC,
    val dialScalePreset: DialScalePreset = DialScalePreset.STANDARD,
    val animationSpeedMode: AnimationSpeedMode = AnimationSpeedMode.NORMAL,
    val statusLabelMode: StatusLabelMode = StatusLabelMode.CLASSIC,
    val dialBreathingEnabled: Boolean = false,
    val dialCenterGlowEnabled: Boolean = false,
    val rainbowModeEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val keepScreenOnEnabled: Boolean = false,
    val autoPingOnResume: Boolean = true,
    val lowDataMode: Boolean = false,
    val showControllerHud: Boolean = true,
    val controllerPromptMode: ControllerPromptMode = ControllerPromptMode.AUTO,
    val catEarsEnabled: Boolean = false,
    val dialWhiskersEnabled: Boolean = false,
    val dialStarlightAuraEnabled: Boolean = false,
    val dialKittyHaloEnabled: Boolean = false,
    val dialPawWatermarkEnabled: Boolean = false,
    val showDialTelemetry: Boolean = false,
    val showHomeGradeChip: Boolean = false,
    val showHomeMoodBanner: Boolean = false,
    val onlineChimeEnabled: Boolean = false,
    val showMewoCounter: Boolean = true,
    val showHomeResetButton: Boolean = true,
    val showMewoCornerButton: Boolean = false,
    val mewoTapStep: Int = 1,
    val mewoSoundOnTapEnabled: Boolean = false,
    val randomMewoVoicesEnabled: Boolean = false,
    val pingIntervalSeconds: Int = 5,
    val pingTimeoutMs: Int = 4000,
    val pingTarget: PingTarget = PingTarget.GOOGLE_204,
    val allowVpnFallback: Boolean = true,
    val backgroundServiceEnabled: Boolean = true,
    val mewoCount: Int = 0,
    val laserBestScore: Int = 0,
    val turboLaserEnabled: Boolean = false,
    val jumpBestScore: Int = 0,
    val fishBestScore: Int = 0,
    val mouseBestScore: Int = 0,
    val memoryBestStreak: Int = 0,
    val bongoBeatsPlayed: Int = 0,
    val networkToolsUsed: Boolean = false,
    val pianoNotesPlayed: Int = 0,
    val pianoVoice: PianoVoice = PianoVoice.BELL_CHIME,
    val unlockedBadgeIds: Set<String> = emptySet(),
    val unlockedSecretIds: Set<String> = emptySet(),
    val treatHappiness: Int = 65,
    val treatNextDecayAtMs: Long = 0L,
    val treatLowNotified: Boolean = false,
    val treatEmptyNotified: Boolean = false,
    val treatSleepStartMinutes: Int = 22 * 60,
    val treatSleepEndMinutes: Int = 7 * 60,
    val serviceStopped: Boolean = false,
    val devForceOffline: Boolean = false,
    val devFlakyMode: Boolean = false,
    val furryModeUnlocked: Boolean = false,
    val furryModeEnabled: Boolean = false,
    val autoCheckUpdatesEnabled: Boolean = true,
    val updateRepoOverride: String = "",
    val skippedUpdateVersionCode: Int = 0
)
