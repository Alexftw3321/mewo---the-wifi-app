package com.example.settings

import com.example.badges.PianoVoice
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.BackgroundStyle
import com.example.ui.theme.DialRingStyle

enum class PingTarget(val label: String, val endpointDescription: String) {
    GOOGLE_204("Google 204", "www.google.com/generate_204"),
    CLIENTS3_GOOGLE("Clients3", "clients3.google.com/generate_204"),
    GOOGLE_DNS_TCP("DNS TCP", "8.8.8.8:53 & google.com:443")
}

data class AppSettings(
    val accentPreset: AccentColorPreset = AccentColorPreset.PURE_WHITE,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.AMOLED_BLACK,
    val dialRingStyle: DialRingStyle = DialRingStyle.CLASSIC,
    val dialBreathingEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val catEarsEnabled: Boolean = false,
    val dialWhiskersEnabled: Boolean = false,
    val dialStarlightAuraEnabled: Boolean = false,
    val dialKittyHaloEnabled: Boolean = false,
    val showDialTelemetry: Boolean = false,
    val showHomeMoodBanner: Boolean = false,
    val onlineChimeEnabled: Boolean = false,
    val showMewoCounter: Boolean = true,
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
    val memoryBestStreak: Int = 0,
    val bongoBeatsPlayed: Int = 0,
    val networkToolsUsed: Boolean = false,
    val pianoNotesPlayed: Int = 0,
    val pianoVoice: PianoVoice = PianoVoice.BELL_CHIME,
    val unlockedBadgeIds: Set<String> = emptySet(),
    val treatHappiness: Int = 65,
    val treatNextDecayAtMs: Long = 0L,
    val treatLowNotified: Boolean = false,
    val treatEmptyNotified: Boolean = false,
    val treatSleepStartMinutes: Int = 22 * 60,
    val treatSleepEndMinutes: Int = 7 * 60,
    val serviceStopped: Boolean = false
)
