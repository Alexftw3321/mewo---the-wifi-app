package com.example.badges

import com.example.settings.AppSettings
import com.example.treats.TreatBowlManager
import com.example.ui.theme.DialRingStyle

enum class PianoVoice(
    val displayName: String,
    val description: String
) {
    BELL_CHIME("Bell Chime", "Warm pastel glass chime"),
    PURR_ORGAN("Purr Organ", "Cozy sub-octave harmonic organ"),
    CHIP_ARCADE("Chip Arcade", "Playful retro 8-bit synth tone"),
    MEOW_SYNTH("Meow Synth", "Expressive formant-swept cat synth")
}

enum class MewoBadgeId(
    val id: String,
    val title: String,
    val requirement: String,
    val rewardSummary: String
) {
    FIRST_PET(
        id = "first_pet",
        title = "First Meow",
        requirement = "Pet Mewo once",
        rewardSummary = "Unlocks Starlight Orbit dial"
    ),
    FULL_TUMMY(
        id = "full_tummy",
        title = "Happy Bowl",
        requirement = "Fill bowl to 90%+",
        rewardSummary = "Unlocks Mixed Cat Voices & Piano Waltz"
    ),
    LASER_POUNCER(
        id = "laser_pouncer",
        title = "Laser Pouncer",
        requirement = "Score 8+ in Laser Chase",
        rewardSummary = "Unlocks Starlight Aura & Chip Arcade voice"
    ),
    NIGHT_OWL(
        id = "night_owl",
        title = "Cozy Rest",
        requirement = "Set or use Quiet Hours",
        rewardSummary = "Unlocks Dial Whiskers"
    ),
    SPEEDY_WIFI(
        id = "speedy_wifi",
        title = "3-Arc Speed",
        requirement = "Hit 65+ Mbps Wi-Fi",
        rewardSummary = "Unlocks Twin Harmonic dial"
    ),
    PIANO_MAESTRO(
        id = "piano_maestro",
        title = "Piano Maestro",
        requirement = "Play 15+ piano notes",
        rewardSummary = "Unlocks Purr Organ synth voice"
    ),
    LASER_CHAMPION(
        id = "laser_champion",
        title = "Laser Champion",
        requirement = "Score 15+ in Laser Chase",
        rewardSummary = "Unlocks Turbo Frenzy laser mode"
    ),
    CENTURY_CLUB(
        id = "century_club",
        title = "Century Club",
        requirement = "Reach 100 mewos",
        rewardSummary = "Unlocks Royal Crown dial"
    ),
    NETWORK_EXPLORER(
        id = "network_explorer",
        title = "Net Sleuth",
        requirement = "Run a network probe or burst test",
        rewardSummary = "Unlocks Cosmic Nebula dial & Online Chime"
    ),
    MEMORY_GENIUS(
        id = "memory_genius",
        title = "Memory Wiz",
        requirement = "Reach Paw Memory streak 5+",
        rewardSummary = "Unlocks Pulse Wave dial & Meow Synth voice"
    ),
    WHISKER_JUMPER(
        id = "whisker_jumper",
        title = "Star Jumper",
        requirement = "Score 10+ in Mewo Star Jump",
        rewardSummary = "Unlocks Kitty Halo & Nyan Dash song"
    ),
    DRUMMER_PAW(
        id = "drummer_paw",
        title = "Bongo Cat",
        requirement = "Play 25+ beats in Bongo Studio",
        rewardSummary = "Unlocks Home Mood Pill & Neko Disco beat"
    ),
    COLOR_COLLECTOR(
        id = "color_collector",
        title = "Prism Cat",
        requirement = "Switch to any non-default accent color",
        rewardSummary = "Unlocks Dial Paw Emblem"
    ),
    FISH_ANGLER(
        id = "fish_angler",
        title = "Pond Angler",
        requirement = "Score 12+ in Fish Pond",
        rewardSummary = "Unlocks Aurora Prism dial"
    ),
    MOUSE_HUNTER(
        id = "mouse_hunter",
        title = "Burrow Champ",
        requirement = "Score 15+ in Mouse Pop",
        rewardSummary = "Unlocks Neko Stars dial"
    )
}

object BadgeUnlocks {

    fun evaluateCurrentlySatisfied(
        settings: AppSettings,
        peakWifiMbps: Int,
        isNightNow: Boolean = TreatBowlManager.isNightTime(
            sleepStartMinutes = settings.treatSleepStartMinutes,
            sleepEndMinutes = settings.treatSleepEndMinutes
        )
    ): Set<String> {
        val earned = LinkedHashSet<String>()
        if (settings.mewoCount >= 1) earned.add(MewoBadgeId.FIRST_PET.id)
        if (settings.treatHappiness >= 90) earned.add(MewoBadgeId.FULL_TUMMY.id)
        if (settings.laserBestScore >= 8) earned.add(MewoBadgeId.LASER_POUNCER.id)
        val customScheduleSet =
            settings.treatSleepStartMinutes != TreatBowlManager.DEFAULT_SLEEP_START_MINUTES ||
                settings.treatSleepEndMinutes != TreatBowlManager.DEFAULT_SLEEP_END_MINUTES ||
                isNightNow
        if (customScheduleSet) earned.add(MewoBadgeId.NIGHT_OWL.id)
        if (peakWifiMbps >= 65) earned.add(MewoBadgeId.SPEEDY_WIFI.id)
        if (settings.pianoNotesPlayed >= 15) earned.add(MewoBadgeId.PIANO_MAESTRO.id)
        if (settings.laserBestScore >= 15) earned.add(MewoBadgeId.LASER_CHAMPION.id)
        if (settings.mewoCount >= 100) earned.add(MewoBadgeId.CENTURY_CLUB.id)
        if (settings.networkToolsUsed) earned.add(MewoBadgeId.NETWORK_EXPLORER.id)
        if (settings.memoryBestStreak >= 5) earned.add(MewoBadgeId.MEMORY_GENIUS.id)
        if (settings.jumpBestScore >= 10) earned.add(MewoBadgeId.WHISKER_JUMPER.id)
        if (settings.bongoBeatsPlayed >= 25) earned.add(MewoBadgeId.DRUMMER_PAW.id)
        if (settings.accentPreset != com.example.ui.theme.AccentColorPreset.PURE_WHITE) {
            earned.add(MewoBadgeId.COLOR_COLLECTOR.id)
        }
        if (settings.fishBestScore >= 12) earned.add(MewoBadgeId.FISH_ANGLER.id)
        if (settings.mouseBestScore >= 15) earned.add(MewoBadgeId.MOUSE_HUNTER.id)
        return earned
    }

    fun effectiveUnlockedBadgeIds(
        settings: AppSettings,
        peakWifiMbps: Int,
        isNightNow: Boolean = TreatBowlManager.isNightTime(
            sleepStartMinutes = settings.treatSleepStartMinutes,
            sleepEndMinutes = settings.treatSleepEndMinutes
        )
    ): Set<String> {
        return settings.unlockedBadgeIds + evaluateCurrentlySatisfied(
            settings = settings,
            peakWifiMbps = peakWifiMbps,
            isNightNow = isNightNow
        )
    }

    fun isBadgeUnlocked(badge: MewoBadgeId, unlockedIds: Set<String>): Boolean {
        return badge.id in unlockedIds
    }

    fun requiredBadgeForDialStyle(style: DialRingStyle): MewoBadgeId? = when (style) {
        DialRingStyle.CLASSIC,
        DialRingStyle.SLIM,
        DialRingStyle.SOFT_HALO,
        DialRingStyle.RADAR_SEGMENTS,
        DialRingStyle.CAT_PAW_TICKS,
        DialRingStyle.HEX_GRID,
        DialRingStyle.SONAR_RIPPLE,
        DialRingStyle.SOLAR_FLARE -> null
        DialRingStyle.ORBIT_DOTS -> MewoBadgeId.FIRST_PET
        DialRingStyle.DOUBLE_PULSE -> MewoBadgeId.SPEEDY_WIFI
        DialRingStyle.PAW_CROWN -> MewoBadgeId.CENTURY_CLUB
        DialRingStyle.COSMIC_NEBULA -> MewoBadgeId.NETWORK_EXPLORER
        DialRingStyle.HEARTBEAT_RING -> MewoBadgeId.MEMORY_GENIUS
        DialRingStyle.AURORA_DOUBLE -> MewoBadgeId.FISH_ANGLER
        DialRingStyle.NEKO_CONSTELLATION -> MewoBadgeId.MOUSE_HUNTER
    }

    fun isDialStyleUnlocked(style: DialRingStyle, unlockedIds: Set<String>): Boolean {
        val req = requiredBadgeForDialStyle(style) ?: return true
        return req.id in unlockedIds
    }

    fun requiredBadgeForPianoVoice(voice: PianoVoice): MewoBadgeId? = when (voice) {
        PianoVoice.BELL_CHIME -> null
        PianoVoice.PURR_ORGAN -> MewoBadgeId.PIANO_MAESTRO
        PianoVoice.CHIP_ARCADE -> MewoBadgeId.LASER_POUNCER
        PianoVoice.MEOW_SYNTH -> MewoBadgeId.MEMORY_GENIUS
    }

    fun isPianoVoiceUnlocked(voice: PianoVoice, unlockedIds: Set<String>): Boolean {
        val req = requiredBadgeForPianoVoice(voice) ?: return true
        return req.id in unlockedIds
    }

    fun isPianoWaltzUnlocked(unlockedIds: Set<String>): Boolean {
        return MewoBadgeId.FULL_TUMMY.id in unlockedIds
    }

    fun isPianoNyanUnlocked(unlockedIds: Set<String>): Boolean {
        return MewoBadgeId.WHISKER_JUMPER.id in unlockedIds
    }

    fun isTurboLaserUnlocked(unlockedIds: Set<String>): Boolean {
        return MewoBadgeId.LASER_CHAMPION.id in unlockedIds
    }

    fun isDialWhiskersUnlocked(unlockedIds: Set<String>): Boolean {
        return MewoBadgeId.NIGHT_OWL.id in unlockedIds
    }

    fun isDialStarlightAuraUnlocked(unlockedIds: Set<String>): Boolean {
        return MewoBadgeId.LASER_POUNCER.id in unlockedIds
    }

    fun isDialKittyHaloUnlocked(unlockedIds: Set<String>): Boolean {
        return MewoBadgeId.WHISKER_JUMPER.id in unlockedIds
    }

    fun isDialPawWatermarkUnlocked(unlockedIds: Set<String>): Boolean {
        return MewoBadgeId.COLOR_COLLECTOR.id in unlockedIds
    }

    fun isRandomCatVoiceUnlocked(unlockedIds: Set<String>): Boolean {
        return MewoBadgeId.FULL_TUMMY.id in unlockedIds
    }

    fun isOnlineChimeUnlocked(unlockedIds: Set<String>): Boolean {
        return MewoBadgeId.NETWORK_EXPLORER.id in unlockedIds
    }

    fun isHomeMoodBannerUnlocked(unlockedIds: Set<String>): Boolean {
        return MewoBadgeId.DRUMMER_PAW.id in unlockedIds
    }

    fun isBongoDiscoUnlocked(unlockedIds: Set<String>): Boolean {
        return MewoBadgeId.DRUMMER_PAW.id in unlockedIds
    }
}
