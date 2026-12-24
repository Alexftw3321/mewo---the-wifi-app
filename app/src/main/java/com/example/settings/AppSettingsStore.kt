package com.example.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.badges.BadgeUnlocks
import com.example.badges.MewoBadgeId
import com.example.badges.PianoVoice
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.AnimationSpeedMode
import com.example.ui.theme.BackgroundStyle
import com.example.ui.theme.CardShapeStyle
import com.example.ui.theme.DialRingStyle
import com.example.ui.theme.DialScalePreset
import com.example.ui.theme.StatusLabelMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.mewoDataStore: DataStore<Preferences> by preferencesDataStore(name = "mewo_settings")

class AppSettingsStore(context: Context) {

    private val appContext = context.applicationContext
    private val servicePrefs = appContext.getSharedPreferences(SERVICE_PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _settings = MutableStateFlow(readQuickPrefs())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        scope.launch {
            appContext.mewoDataStore.data
                .map { prefs ->
                    val presetName = prefs[KEY_ACCENT_PRESET]
                    val preset = AccentColorPreset.entries.firstOrNull { it.name == presetName }
                        ?: readEnumPref(PREF_ACCENT_PRESET, AccentColorPreset.entries, AccentColorPreset.PURE_WHITE)

                    val bgStyleName = prefs[KEY_BACKGROUND_STYLE]
                    val bgStyle = BackgroundStyle.entries.firstOrNull { it.name == bgStyleName }
                        ?: readEnumPref(PREF_BACKGROUND_STYLE, BackgroundStyle.entries, BackgroundStyle.AMOLED_BLACK)

                    val dialStyleName = prefs[KEY_DIAL_RING_STYLE]
                    val dialStyle = DialRingStyle.entries.firstOrNull { it.name == dialStyleName }
                        ?: readEnumPref(PREF_DIAL_RING_STYLE, DialRingStyle.entries, DialRingStyle.CLASSIC)

                    val targetName = prefs[KEY_PING_TARGET]
                    val target = PingTarget.entries.firstOrNull { it.name == targetName }
                        ?: PingTarget.GOOGLE_204

                    val stopped = prefs[KEY_SERVICE_STOPPED]
                        ?: servicePrefs.getBoolean(PREF_SERVICE_STOPPED, false)

                    val hasTreatPrefs = servicePrefs.contains(PREF_TREAT_HAPPINESS)
                    val treatHappiness = if (hasTreatPrefs) {
                        servicePrefs.getInt(PREF_TREAT_HAPPINESS, 65).coerceIn(0, 100)
                    } else {
                        (prefs[KEY_TREAT_HAPPINESS] ?: 65).coerceIn(0, 100)
                    }
                    val treatNextDecay = if (hasTreatPrefs) {
                        servicePrefs.getLong(PREF_TREAT_NEXT_DECAY_AT, 0L).coerceAtLeast(0L)
                    } else {
                        (prefs[KEY_TREAT_NEXT_DECAY_AT] ?: 0L).coerceAtLeast(0L)
                    }
                    val treatLowNotified = if (hasTreatPrefs) {
                        servicePrefs.getBoolean(PREF_TREAT_LOW_NOTIFIED, false)
                    } else {
                        prefs[KEY_TREAT_LOW_NOTIFIED] ?: false
                    }
                    val treatNotified = if (hasTreatPrefs) {
                        servicePrefs.getBoolean(PREF_TREAT_EMPTY_NOTIFIED, false)
                    } else {
                        prefs[KEY_TREAT_EMPTY_NOTIFIED] ?: false
                    }
                    val hasSleepPrefs = servicePrefs.contains(PREF_TREAT_SLEEP_START)
                    val treatSleepStart = if (hasSleepPrefs) {
                        servicePrefs.getInt(PREF_TREAT_SLEEP_START, DEFAULT_SLEEP_START_MINUTES).coerceIn(0, 1439)
                    } else {
                        (prefs[KEY_TREAT_SLEEP_START] ?: DEFAULT_SLEEP_START_MINUTES).coerceIn(0, 1439)
                    }
                    val treatSleepEnd = if (hasSleepPrefs) {
                        servicePrefs.getInt(PREF_TREAT_SLEEP_END, DEFAULT_SLEEP_END_MINUTES).coerceIn(0, 1439)
                    } else {
                        (prefs[KEY_TREAT_SLEEP_END] ?: DEFAULT_SLEEP_END_MINUTES).coerceIn(0, 1439)
                    }

                    val pianoVoiceName = prefs[KEY_PIANO_VOICE]
                    val pianoVoice = PianoVoice.entries.firstOrNull { it.name == pianoVoiceName }
                        ?: readEnumPref(PREF_PIANO_VOICE, PianoVoice.entries, PianoVoice.BELL_CHIME)

                    val storedBadges = parseBadgeSet(prefs[KEY_UNLOCKED_BADGES]) +
                        parseBadgeSet(servicePrefs.getString(PREF_UNLOCKED_BADGES, null))
                    val storedSecrets = parseBadgeSet(prefs[KEY_UNLOCKED_SECRETS]) +
                        parseBadgeSet(servicePrefs.getString(PREF_UNLOCKED_SECRETS, null))

                    val baseLoaded = AppSettings(
                        accentPreset = preset,
                        backgroundStyle = bgStyle,
                        cardShapeStyle = CardShapeStyle.entries.firstOrNull {
                            it.name == prefs[KEY_CARD_SHAPE_STYLE]
                        } ?: CardShapeStyle.ROUNDED,
                        dialRingStyle = dialStyle,
                        dialScalePreset = DialScalePreset.entries.firstOrNull {
                            it.name == prefs[KEY_DIAL_SCALE_PRESET]
                        } ?: DialScalePreset.STANDARD,
                        animationSpeedMode = AnimationSpeedMode.entries.firstOrNull {
                            it.name == prefs[KEY_ANIMATION_SPEED_MODE]
                        } ?: AnimationSpeedMode.NORMAL,
                        statusLabelMode = StatusLabelMode.entries.firstOrNull {
                            it.name == prefs[KEY_STATUS_LABEL_MODE]
                        } ?: StatusLabelMode.CLASSIC,
                        dialBreathingEnabled = prefs[KEY_DIAL_BREATHING] ?: false,
                        dialCenterGlowEnabled = prefs[KEY_DIAL_CENTER_GLOW] ?: false,
                        rainbowModeEnabled = prefs[KEY_RAINBOW_MODE] ?: false,
                        hapticsEnabled = prefs[KEY_HAPTICS_ENABLED] ?: true,
                        keepScreenOnEnabled = prefs[KEY_KEEP_SCREEN_ON] ?: false,
                        autoPingOnResume = prefs[KEY_AUTO_PING_ON_RESUME] ?: true,
                        lowDataMode = prefs[KEY_LOW_DATA_MODE] ?: false,
                        showControllerHud = prefs[KEY_SHOW_CONTROLLER_HUD] ?: true,
                        controllerPromptMode = ControllerPromptMode.entries.firstOrNull {
                            it.name == prefs[KEY_CONTROLLER_PROMPT_MODE]
                        } ?: ControllerPromptMode.AUTO,
                        catEarsEnabled = prefs[KEY_CAT_EARS_ENABLED]
                            ?: servicePrefs.getBoolean(PREF_CAT_EARS_ENABLED, false),
                        dialWhiskersEnabled = prefs[KEY_DIAL_WHISKERS]
                            ?: servicePrefs.getBoolean(PREF_DIAL_WHISKERS, false),
                        dialStarlightAuraEnabled = prefs[KEY_DIAL_STARLIGHT_AURA]
                            ?: servicePrefs.getBoolean(PREF_DIAL_STARLIGHT_AURA, false),
                        dialKittyHaloEnabled = prefs[KEY_DIAL_KITTY_HALO]
                            ?: servicePrefs.getBoolean(PREF_DIAL_KITTY_HALO, false),
                        dialPawWatermarkEnabled = prefs[KEY_DIAL_PAW_WATERMARK]
                            ?: servicePrefs.getBoolean(PREF_DIAL_PAW_WATERMARK, false),
                        showDialTelemetry = prefs[KEY_SHOW_DIAL_TELEMETRY] ?: false,
                        showHomeGradeChip = prefs[KEY_SHOW_HOME_GRADE_CHIP] ?: false,
                        showHomeMoodBanner = prefs[KEY_SHOW_HOME_MOOD_BANNER] ?: false,
                        onlineChimeEnabled = prefs[KEY_ONLINE_CHIME] ?: false,
                        showMewoCounter = prefs[KEY_SHOW_MEWO_COUNTER] ?: true,
                        showHomeResetButton = prefs[KEY_SHOW_HOME_RESET_BUTTON] ?: true,
                        showMewoCornerButton = prefs[KEY_SHOW_MEWO_CORNER_BUTTON] ?: false,
                        mewoTapStep = (prefs[KEY_MEWO_TAP_STEP] ?: 1).let { if (it in listOf(1, 5, 10)) it else 1 },
                        mewoSoundOnTapEnabled = prefs[KEY_MEWO_SOUND_ON_TAP] ?: false,
                        randomMewoVoicesEnabled = prefs[KEY_RANDOM_MEWO_VOICES] ?: false,
                        pingIntervalSeconds = prefs[KEY_PING_INTERVAL_SECONDS] ?: 5,
                        pingTimeoutMs = prefs[KEY_PING_TIMEOUT_MS] ?: 4000,
                        pingTarget = target,
                        allowVpnFallback = prefs[KEY_ALLOW_VPN_FALLBACK] ?: true,
                        backgroundServiceEnabled = prefs[KEY_BG_SERVICE_ENABLED] ?: true,
                        mewoCount = (prefs[KEY_MEWO_COUNT]
                            ?: servicePrefs.getInt(PREF_MEWO_COUNT, 0)).coerceAtLeast(0),
                        laserBestScore = maxOf(
                            prefs[KEY_LASER_BEST_SCORE] ?: 0,
                            servicePrefs.getInt(PREF_LASER_BEST_SCORE, 0)
                        ).coerceAtLeast(0),
                        turboLaserEnabled = prefs[KEY_TURBO_LASER] ?: false,
                        jumpBestScore = maxOf(
                            prefs[KEY_JUMP_BEST_SCORE] ?: 0,
                            servicePrefs.getInt(PREF_JUMP_BEST_SCORE, 0)
                        ).coerceAtLeast(0),
                        fishBestScore = maxOf(
                            prefs[KEY_FISH_BEST_SCORE] ?: 0,
                            servicePrefs.getInt(PREF_FISH_BEST_SCORE, 0)
                        ).coerceAtLeast(0),
                        mouseBestScore = maxOf(
                            prefs[KEY_MOUSE_BEST_SCORE] ?: 0,
                            servicePrefs.getInt(PREF_MOUSE_BEST_SCORE, 0)
                        ).coerceAtLeast(0),
                        memoryBestStreak = maxOf(
                            prefs[KEY_MEMORY_BEST_STREAK] ?: 0,
                            servicePrefs.getInt(PREF_MEMORY_BEST_STREAK, 0)
                        ).coerceAtLeast(0),
                        bongoBeatsPlayed = maxOf(
                            prefs[KEY_BONGO_BEATS_PLAYED] ?: 0,
                            servicePrefs.getInt(PREF_BONGO_BEATS_PLAYED, 0)
                        ).coerceAtLeast(0),
                        networkToolsUsed = (prefs[KEY_NETWORK_TOOLS_USED] ?: false) ||
                            servicePrefs.getBoolean(PREF_NETWORK_TOOLS_USED, false),
                        pianoNotesPlayed = maxOf(
                            prefs[KEY_PIANO_NOTES_PLAYED] ?: 0,
                            servicePrefs.getInt(PREF_PIANO_NOTES_PLAYED, 0)
                        ).coerceAtLeast(0),
                        pianoVoice = pianoVoice,
                        unlockedBadgeIds = storedBadges,
                        unlockedSecretIds = storedSecrets,
                        treatHappiness = treatHappiness,
                        treatNextDecayAtMs = treatNextDecay,
                        treatLowNotified = treatLowNotified,
                        treatEmptyNotified = treatNotified,
                        treatSleepStartMinutes = treatSleepStart,
                        treatSleepEndMinutes = treatSleepEnd,
                        serviceStopped = stopped,
                        devForceOffline = prefs[KEY_DEV_FORCE_OFFLINE]
                            ?: servicePrefs.getBoolean(PREF_DEV_FORCE_OFFLINE, false),
                        devFlakyMode = prefs[KEY_DEV_FLAKY_MODE]
                            ?: servicePrefs.getBoolean(PREF_DEV_FLAKY_MODE, false),
                        furryModeUnlocked = prefs[KEY_FURRY_MODE_UNLOCKED]
                            ?: servicePrefs.getBoolean(PREF_FURRY_MODE_UNLOCKED, false),
                        furryModeEnabled = prefs[KEY_FURRY_MODE_ENABLED]
                            ?: servicePrefs.getBoolean(PREF_FURRY_MODE_ENABLED, false),
                        autoCheckUpdatesEnabled = prefs[KEY_AUTO_CHECK_UPDATES]
                            ?: servicePrefs.getBoolean(PREF_AUTO_CHECK_UPDATES, true),
                        updateRepoOverride = prefs[KEY_UPDATE_REPO_OVERRIDE]
                            ?: servicePrefs.getString(PREF_UPDATE_REPO_OVERRIDE, "").orEmpty(),
                        skippedUpdateVersionCode = prefs[KEY_SKIPPED_UPDATE_VERSION]
                            ?: servicePrefs.getInt(PREF_SKIPPED_UPDATE_VERSION, 0)
                    )
                    val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(baseLoaded, peakWifiMbps = 0)
                    baseLoaded.copy(unlockedBadgeIds = mergedBadges)
                }
                .collect { loaded ->
                    synchronized(this@AppSettingsStore) {
                        val merged = mergeAuthoritativeQuickPrefs(loaded)
                        mirrorQuickPrefs(merged)
                        _settings.value = merged
                    }
                    com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
                }
        }
    }

    private fun mergeAuthoritativeQuickPrefs(loaded: AppSettings): AppSettings {
        val hasTreatPrefs = servicePrefs.contains(PREF_TREAT_HAPPINESS)
        val hasSleepPrefs = servicePrefs.contains(PREF_TREAT_SLEEP_START)
        val mergedBadges = loaded.unlockedBadgeIds +
            parseBadgeSet(servicePrefs.getString(PREF_UNLOCKED_BADGES, null))
        val mergedSecrets = loaded.unlockedSecretIds +
            parseBadgeSet(servicePrefs.getString(PREF_UNLOCKED_SECRETS, null))
        val updated = loaded.copy(
            accentPreset = if (servicePrefs.contains(PREF_ACCENT_PRESET)) {
                readEnumPref(PREF_ACCENT_PRESET, AccentColorPreset.entries, loaded.accentPreset)
            } else {
                loaded.accentPreset
            },
            backgroundStyle = if (servicePrefs.contains(PREF_BACKGROUND_STYLE)) {
                readEnumPref(PREF_BACKGROUND_STYLE, BackgroundStyle.entries, loaded.backgroundStyle)
            } else {
                loaded.backgroundStyle
            },
            dialRingStyle = if (servicePrefs.contains(PREF_DIAL_RING_STYLE)) {
                readEnumPref(PREF_DIAL_RING_STYLE, DialRingStyle.entries, loaded.dialRingStyle)
            } else {
                loaded.dialRingStyle
            },
            catEarsEnabled = if (servicePrefs.contains(PREF_CAT_EARS_ENABLED)) {
                servicePrefs.getBoolean(PREF_CAT_EARS_ENABLED, loaded.catEarsEnabled)
            } else {
                loaded.catEarsEnabled
            },
            dialWhiskersEnabled = if (servicePrefs.contains(PREF_DIAL_WHISKERS)) {
                servicePrefs.getBoolean(PREF_DIAL_WHISKERS, loaded.dialWhiskersEnabled)
            } else {
                loaded.dialWhiskersEnabled
            },
            dialStarlightAuraEnabled = if (servicePrefs.contains(PREF_DIAL_STARLIGHT_AURA)) {
                servicePrefs.getBoolean(PREF_DIAL_STARLIGHT_AURA, loaded.dialStarlightAuraEnabled)
            } else {
                loaded.dialStarlightAuraEnabled
            },
            dialKittyHaloEnabled = if (servicePrefs.contains(PREF_DIAL_KITTY_HALO)) {
                servicePrefs.getBoolean(PREF_DIAL_KITTY_HALO, loaded.dialKittyHaloEnabled)
            } else {
                loaded.dialKittyHaloEnabled
            },
            dialPawWatermarkEnabled = if (servicePrefs.contains(PREF_DIAL_PAW_WATERMARK)) {
                servicePrefs.getBoolean(PREF_DIAL_PAW_WATERMARK, loaded.dialPawWatermarkEnabled)
            } else {
                loaded.dialPawWatermarkEnabled
            },
            mewoCount = if (servicePrefs.contains(PREF_MEWO_COUNT)) {
                servicePrefs.getInt(PREF_MEWO_COUNT, loaded.mewoCount).coerceAtLeast(0)
            } else {
                loaded.mewoCount
            },
            laserBestScore = maxOf(
                loaded.laserBestScore,
                servicePrefs.getInt(PREF_LASER_BEST_SCORE, 0)
            ).coerceAtLeast(0),
            jumpBestScore = maxOf(
                loaded.jumpBestScore,
                servicePrefs.getInt(PREF_JUMP_BEST_SCORE, 0)
            ).coerceAtLeast(0),
            fishBestScore = maxOf(
                loaded.fishBestScore,
                servicePrefs.getInt(PREF_FISH_BEST_SCORE, 0)
            ).coerceAtLeast(0),
            mouseBestScore = maxOf(
                loaded.mouseBestScore,
                servicePrefs.getInt(PREF_MOUSE_BEST_SCORE, 0)
            ).coerceAtLeast(0),
            memoryBestStreak = maxOf(
                loaded.memoryBestStreak,
                servicePrefs.getInt(PREF_MEMORY_BEST_STREAK, 0)
            ).coerceAtLeast(0),
            bongoBeatsPlayed = maxOf(
                loaded.bongoBeatsPlayed,
                servicePrefs.getInt(PREF_BONGO_BEATS_PLAYED, 0)
            ).coerceAtLeast(0),
            networkToolsUsed = loaded.networkToolsUsed ||
                servicePrefs.getBoolean(PREF_NETWORK_TOOLS_USED, false),
            pianoNotesPlayed = maxOf(
                loaded.pianoNotesPlayed,
                servicePrefs.getInt(PREF_PIANO_NOTES_PLAYED, 0)
            ).coerceAtLeast(0),
            pianoVoice = if (servicePrefs.contains(PREF_PIANO_VOICE)) {
                readEnumPref(PREF_PIANO_VOICE, PianoVoice.entries, loaded.pianoVoice)
            } else {
                loaded.pianoVoice
            },
            treatHappiness = if (hasTreatPrefs) {
                servicePrefs.getInt(PREF_TREAT_HAPPINESS, loaded.treatHappiness).coerceIn(0, 100)
            } else {
                loaded.treatHappiness
            },
            treatNextDecayAtMs = if (hasTreatPrefs) {
                servicePrefs.getLong(PREF_TREAT_NEXT_DECAY_AT, loaded.treatNextDecayAtMs).coerceAtLeast(0L)
            } else {
                loaded.treatNextDecayAtMs
            },
            treatLowNotified = if (hasTreatPrefs) {
                servicePrefs.getBoolean(PREF_TREAT_LOW_NOTIFIED, loaded.treatLowNotified)
            } else {
                loaded.treatLowNotified
            },
            treatEmptyNotified = if (hasTreatPrefs) {
                servicePrefs.getBoolean(PREF_TREAT_EMPTY_NOTIFIED, loaded.treatEmptyNotified)
            } else {
                loaded.treatEmptyNotified
            },
            treatSleepStartMinutes = if (hasSleepPrefs) {
                servicePrefs.getInt(PREF_TREAT_SLEEP_START, loaded.treatSleepStartMinutes).coerceIn(0, 1439)
            } else {
                loaded.treatSleepStartMinutes
            },
            treatSleepEndMinutes = if (hasSleepPrefs) {
                servicePrefs.getInt(PREF_TREAT_SLEEP_END, loaded.treatSleepEndMinutes).coerceIn(0, 1439)
            } else {
                loaded.treatSleepEndMinutes
            },
            serviceStopped = if (servicePrefs.contains(PREF_SERVICE_STOPPED)) {
                servicePrefs.getBoolean(PREF_SERVICE_STOPPED, loaded.serviceStopped)
            } else {
                loaded.serviceStopped
            },
            devForceOffline = if (servicePrefs.contains(PREF_DEV_FORCE_OFFLINE)) {
                servicePrefs.getBoolean(PREF_DEV_FORCE_OFFLINE, loaded.devForceOffline)
            } else {
                loaded.devForceOffline
            },
            devFlakyMode = if (servicePrefs.contains(PREF_DEV_FLAKY_MODE)) {
                servicePrefs.getBoolean(PREF_DEV_FLAKY_MODE, loaded.devFlakyMode)
            } else {
                loaded.devFlakyMode
            },
            furryModeUnlocked = if (servicePrefs.contains(PREF_FURRY_MODE_UNLOCKED)) {
                servicePrefs.getBoolean(PREF_FURRY_MODE_UNLOCKED, loaded.furryModeUnlocked)
            } else {
                loaded.furryModeUnlocked
            },
            furryModeEnabled = if (servicePrefs.contains(PREF_FURRY_MODE_ENABLED)) {
                servicePrefs.getBoolean(PREF_FURRY_MODE_ENABLED, loaded.furryModeEnabled)
            } else {
                loaded.furryModeEnabled
            },
            autoCheckUpdatesEnabled = if (servicePrefs.contains(PREF_AUTO_CHECK_UPDATES)) {
                servicePrefs.getBoolean(PREF_AUTO_CHECK_UPDATES, loaded.autoCheckUpdatesEnabled)
            } else {
                loaded.autoCheckUpdatesEnabled
            },
            updateRepoOverride = if (servicePrefs.contains(PREF_UPDATE_REPO_OVERRIDE)) {
                servicePrefs.getString(PREF_UPDATE_REPO_OVERRIDE, loaded.updateRepoOverride).orEmpty()
            } else {
                loaded.updateRepoOverride
            },
            skippedUpdateVersionCode = if (servicePrefs.contains(PREF_SKIPPED_UPDATE_VERSION)) {
                servicePrefs.getInt(PREF_SKIPPED_UPDATE_VERSION, loaded.skippedUpdateVersionCode)
            } else {
                loaded.skippedUpdateVersionCode
            },
            unlockedBadgeIds = mergedBadges,
            unlockedSecretIds = mergedSecrets
        )
        return updated.copy(
            unlockedBadgeIds = BadgeUnlocks.effectiveUnlockedBadgeIds(updated, peakWifiMbps = 0)
        )
    }

    private fun readQuickPrefs(): AppSettings {
        val base = AppSettings(
            accentPreset = readEnumPref(PREF_ACCENT_PRESET, AccentColorPreset.entries, AccentColorPreset.PURE_WHITE),
            backgroundStyle = readEnumPref(PREF_BACKGROUND_STYLE, BackgroundStyle.entries, BackgroundStyle.AMOLED_BLACK),
            dialRingStyle = readEnumPref(PREF_DIAL_RING_STYLE, DialRingStyle.entries, DialRingStyle.CLASSIC),
            catEarsEnabled = servicePrefs.getBoolean(PREF_CAT_EARS_ENABLED, false),
            dialWhiskersEnabled = servicePrefs.getBoolean(PREF_DIAL_WHISKERS, false),
            dialStarlightAuraEnabled = servicePrefs.getBoolean(PREF_DIAL_STARLIGHT_AURA, false),
            dialKittyHaloEnabled = servicePrefs.getBoolean(PREF_DIAL_KITTY_HALO, false),
            dialPawWatermarkEnabled = servicePrefs.getBoolean(PREF_DIAL_PAW_WATERMARK, false),
            mewoCount = servicePrefs.getInt(PREF_MEWO_COUNT, 0).coerceAtLeast(0),
            laserBestScore = servicePrefs.getInt(PREF_LASER_BEST_SCORE, 0).coerceAtLeast(0),
            jumpBestScore = servicePrefs.getInt(PREF_JUMP_BEST_SCORE, 0).coerceAtLeast(0),
            fishBestScore = servicePrefs.getInt(PREF_FISH_BEST_SCORE, 0).coerceAtLeast(0),
            mouseBestScore = servicePrefs.getInt(PREF_MOUSE_BEST_SCORE, 0).coerceAtLeast(0),
            memoryBestStreak = servicePrefs.getInt(PREF_MEMORY_BEST_STREAK, 0).coerceAtLeast(0),
            bongoBeatsPlayed = servicePrefs.getInt(PREF_BONGO_BEATS_PLAYED, 0).coerceAtLeast(0),
            networkToolsUsed = servicePrefs.getBoolean(PREF_NETWORK_TOOLS_USED, false),
            pianoNotesPlayed = servicePrefs.getInt(PREF_PIANO_NOTES_PLAYED, 0).coerceAtLeast(0),
            pianoVoice = readEnumPref(PREF_PIANO_VOICE, PianoVoice.entries, PianoVoice.BELL_CHIME),
            unlockedBadgeIds = parseBadgeSet(servicePrefs.getString(PREF_UNLOCKED_BADGES, null)),
            unlockedSecretIds = parseBadgeSet(servicePrefs.getString(PREF_UNLOCKED_SECRETS, null)),
            treatHappiness = servicePrefs.getInt(PREF_TREAT_HAPPINESS, 65).coerceIn(0, 100),
            treatNextDecayAtMs = servicePrefs.getLong(PREF_TREAT_NEXT_DECAY_AT, 0L).coerceAtLeast(0L),
            treatLowNotified = servicePrefs.getBoolean(PREF_TREAT_LOW_NOTIFIED, false),
            treatEmptyNotified = servicePrefs.getBoolean(PREF_TREAT_EMPTY_NOTIFIED, false),
            treatSleepStartMinutes = servicePrefs.getInt(PREF_TREAT_SLEEP_START, DEFAULT_SLEEP_START_MINUTES).coerceIn(0, 1439),
            treatSleepEndMinutes = servicePrefs.getInt(PREF_TREAT_SLEEP_END, DEFAULT_SLEEP_END_MINUTES).coerceIn(0, 1439),
            serviceStopped = servicePrefs.getBoolean(PREF_SERVICE_STOPPED, false),
            devForceOffline = servicePrefs.getBoolean(PREF_DEV_FORCE_OFFLINE, false),
            devFlakyMode = servicePrefs.getBoolean(PREF_DEV_FLAKY_MODE, false),
            furryModeUnlocked = servicePrefs.getBoolean(PREF_FURRY_MODE_UNLOCKED, false),
            furryModeEnabled = servicePrefs.getBoolean(PREF_FURRY_MODE_ENABLED, false),
            autoCheckUpdatesEnabled = servicePrefs.getBoolean(PREF_AUTO_CHECK_UPDATES, true),
            updateRepoOverride = servicePrefs.getString(PREF_UPDATE_REPO_OVERRIDE, "").orEmpty(),
            skippedUpdateVersionCode = servicePrefs.getInt(PREF_SKIPPED_UPDATE_VERSION, 0).coerceAtLeast(0)
        )
        return base.copy(
            unlockedBadgeIds = BadgeUnlocks.effectiveUnlockedBadgeIds(base, peakWifiMbps = 0)
        )
    }

    private fun <T : Enum<T>> readEnumPref(key: String, entries: List<T>, fallback: T): T {
        val raw = servicePrefs.getString(key, null) ?: return fallback
        return entries.firstOrNull { it.name == raw } ?: fallback
    }

    private fun parseBadgeSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(',').mapNotNull { it.trim().takeIf(String::isNotEmpty) }.toSet()
    }

    private fun mirrorQuickPrefs(settings: AppSettings) {
        servicePrefs.edit()
            .putString(PREF_ACCENT_PRESET, settings.accentPreset.name)
            .putString(PREF_BACKGROUND_STYLE, settings.backgroundStyle.name)
            .putString(PREF_DIAL_RING_STYLE, settings.dialRingStyle.name)
            .putBoolean(PREF_CAT_EARS_ENABLED, settings.catEarsEnabled)
            .putBoolean(PREF_DIAL_WHISKERS, settings.dialWhiskersEnabled)
            .putBoolean(PREF_DIAL_STARLIGHT_AURA, settings.dialStarlightAuraEnabled)
            .putBoolean(PREF_DIAL_KITTY_HALO, settings.dialKittyHaloEnabled)
            .putBoolean(PREF_DIAL_PAW_WATERMARK, settings.dialPawWatermarkEnabled)
            .putInt(PREF_MEWO_COUNT, settings.mewoCount)
            .putInt(PREF_LASER_BEST_SCORE, settings.laserBestScore)
            .putInt(PREF_JUMP_BEST_SCORE, settings.jumpBestScore)
            .putInt(PREF_FISH_BEST_SCORE, settings.fishBestScore)
            .putInt(PREF_MOUSE_BEST_SCORE, settings.mouseBestScore)
            .putInt(PREF_MEMORY_BEST_STREAK, settings.memoryBestStreak)
            .putInt(PREF_BONGO_BEATS_PLAYED, settings.bongoBeatsPlayed)
            .putBoolean(PREF_NETWORK_TOOLS_USED, settings.networkToolsUsed)
            .putInt(PREF_PIANO_NOTES_PLAYED, settings.pianoNotesPlayed)
            .putString(PREF_PIANO_VOICE, settings.pianoVoice.name)
            .putString(PREF_UNLOCKED_BADGES, settings.unlockedBadgeIds.sorted().joinToString(","))
            .putString(PREF_UNLOCKED_SECRETS, settings.unlockedSecretIds.sorted().joinToString(","))
            .putInt(PREF_TREAT_HAPPINESS, settings.treatHappiness)
            .putLong(PREF_TREAT_NEXT_DECAY_AT, settings.treatNextDecayAtMs)
            .putBoolean(PREF_TREAT_LOW_NOTIFIED, settings.treatLowNotified)
            .putBoolean(PREF_TREAT_EMPTY_NOTIFIED, settings.treatEmptyNotified)
            .putInt(PREF_TREAT_SLEEP_START, settings.treatSleepStartMinutes)
            .putInt(PREF_TREAT_SLEEP_END, settings.treatSleepEndMinutes)
            .putBoolean(PREF_SERVICE_STOPPED, settings.serviceStopped)
            .putBoolean(PREF_DEV_FORCE_OFFLINE, settings.devForceOffline)
            .putBoolean(PREF_DEV_FLAKY_MODE, settings.devFlakyMode)
            .putBoolean(PREF_FURRY_MODE_UNLOCKED, settings.furryModeUnlocked)
            .putBoolean(PREF_FURRY_MODE_ENABLED, settings.furryModeEnabled)
            .putBoolean(PREF_AUTO_CHECK_UPDATES, settings.autoCheckUpdatesEnabled)
            .putString(PREF_UPDATE_REPO_OVERRIDE, settings.updateRepoOverride)
            .putInt(PREF_SKIPPED_UPDATE_VERSION, settings.skippedUpdateVersionCode)
            .apply()
    }

    fun setAccentPreset(preset: AccentColorPreset) {
        val encoded = synchronized(this) {
            val temp = _settings.value.copy(accentPreset = preset)
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putString(PREF_ACCENT_PRESET, preset.name)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            encodedBadges
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_ACCENT_PRESET] = preset.name
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun setBackgroundStyle(style: BackgroundStyle) {
        synchronized(this) {
            servicePrefs.edit().putString(PREF_BACKGROUND_STYLE, style.name).apply()
            _settings.value = _settings.value.copy(backgroundStyle = style)
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_BACKGROUND_STYLE] = style.name
            }
        }
    }

    fun setDialRingStyle(style: DialRingStyle) {
        synchronized(this) {
            servicePrefs.edit().putString(PREF_DIAL_RING_STYLE, style.name).apply()
            _settings.value = _settings.value.copy(dialRingStyle = style)
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DIAL_RING_STYLE] = style.name
            }
        }
    }

    fun setDialBreathingEnabled(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(dialBreathingEnabled = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DIAL_BREATHING] = enabled
            }
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(hapticsEnabled = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_HAPTICS_ENABLED] = enabled
            }
        }
    }

    fun setKeepScreenOnEnabled(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(keepScreenOnEnabled = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_KEEP_SCREEN_ON] = enabled
            }
        }
    }

    fun setShowControllerHud(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(showControllerHud = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_SHOW_CONTROLLER_HUD] = enabled
            }
        }
    }

    fun setControllerPromptMode(mode: ControllerPromptMode) {
        synchronized(this) {
            _settings.value = _settings.value.copy(controllerPromptMode = mode)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_CONTROLLER_PROMPT_MODE] = mode.name
            }
        }
    }

    fun setCatEarsEnabled(enabled: Boolean) {
        synchronized(this) {
            servicePrefs.edit().putBoolean(PREF_CAT_EARS_ENABLED, enabled).apply()
            _settings.value = _settings.value.copy(catEarsEnabled = enabled)
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_CAT_EARS_ENABLED] = enabled
            }
        }
    }

    fun setDialWhiskersEnabled(enabled: Boolean) {
        synchronized(this) {
            servicePrefs.edit().putBoolean(PREF_DIAL_WHISKERS, enabled).apply()
            _settings.value = _settings.value.copy(dialWhiskersEnabled = enabled)
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DIAL_WHISKERS] = enabled
            }
        }
    }

    fun setDialStarlightAuraEnabled(enabled: Boolean) {
        synchronized(this) {
            servicePrefs.edit().putBoolean(PREF_DIAL_STARLIGHT_AURA, enabled).apply()
            _settings.value = _settings.value.copy(dialStarlightAuraEnabled = enabled)
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DIAL_STARLIGHT_AURA] = enabled
            }
        }
    }

    fun setDialKittyHaloEnabled(enabled: Boolean) {
        synchronized(this) {
            servicePrefs.edit().putBoolean(PREF_DIAL_KITTY_HALO, enabled).apply()
            _settings.value = _settings.value.copy(dialKittyHaloEnabled = enabled)
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DIAL_KITTY_HALO] = enabled
            }
        }
    }

    fun setDialPawWatermarkEnabled(enabled: Boolean) {
        synchronized(this) {
            servicePrefs.edit().putBoolean(PREF_DIAL_PAW_WATERMARK, enabled).apply()
            _settings.value = _settings.value.copy(dialPawWatermarkEnabled = enabled)
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DIAL_PAW_WATERMARK] = enabled
            }
        }
    }

    fun setShowDialTelemetry(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(showDialTelemetry = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_SHOW_DIAL_TELEMETRY] = enabled
            }
        }
    }

    fun setShowHomeMoodBanner(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(showHomeMoodBanner = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_SHOW_HOME_MOOD_BANNER] = enabled
            }
        }
    }

    fun setOnlineChimeEnabled(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(onlineChimeEnabled = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_ONLINE_CHIME] = enabled
            }
        }
    }

    fun setShowMewoCounter(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(showMewoCounter = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_SHOW_MEWO_COUNTER] = enabled
            }
        }
    }

    fun setShowMewoCornerButton(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(showMewoCornerButton = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_SHOW_MEWO_CORNER_BUTTON] = enabled
            }
        }
    }

    fun setCardShapeStyle(style: CardShapeStyle) {
        synchronized(this) {
            _settings.value = _settings.value.copy(cardShapeStyle = style)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_CARD_SHAPE_STYLE] = style.name
            }
        }
    }

    fun setDialScalePreset(preset: DialScalePreset) {
        synchronized(this) {
            _settings.value = _settings.value.copy(dialScalePreset = preset)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DIAL_SCALE_PRESET] = preset.name
            }
        }
    }

    fun setAnimationSpeedMode(mode: AnimationSpeedMode) {
        synchronized(this) {
            _settings.value = _settings.value.copy(animationSpeedMode = mode)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_ANIMATION_SPEED_MODE] = mode.name
            }
        }
    }

    fun setStatusLabelMode(mode: StatusLabelMode) {
        synchronized(this) {
            _settings.value = _settings.value.copy(statusLabelMode = mode)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_STATUS_LABEL_MODE] = mode.name
            }
        }
    }

    fun setDialCenterGlowEnabled(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(dialCenterGlowEnabled = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DIAL_CENTER_GLOW] = enabled
            }
        }
    }

    fun setRainbowModeEnabled(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(rainbowModeEnabled = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_RAINBOW_MODE] = enabled
            }
        }
    }

    fun setAutoPingOnResume(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(autoPingOnResume = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_AUTO_PING_ON_RESUME] = enabled
            }
        }
    }

    fun setLowDataMode(enabled: Boolean) {
        synchronized(this) {
            val nextInterval = if (enabled && _settings.value.pingIntervalSeconds < 15) 15 else _settings.value.pingIntervalSeconds
            _settings.value = _settings.value.copy(lowDataMode = enabled, pingIntervalSeconds = nextInterval)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_LOW_DATA_MODE] = enabled
                if (enabled) {
                    val cur = prefs[KEY_PING_INTERVAL_SECONDS] ?: 5
                    if (cur < 15) prefs[KEY_PING_INTERVAL_SECONDS] = 15
                }
            }
        }
    }

    fun setShowHomeGradeChip(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(showHomeGradeChip = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_SHOW_HOME_GRADE_CHIP] = enabled
            }
        }
    }

    fun setShowHomeResetButton(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(showHomeResetButton = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_SHOW_HOME_RESET_BUTTON] = enabled
            }
        }
    }

    fun setMewoTapStep(step: Int) {
        val safeStep = if (step in listOf(1, 5, 10)) step else 1
        synchronized(this) {
            _settings.value = _settings.value.copy(mewoTapStep = safeStep)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_MEWO_TAP_STEP] = safeStep
            }
        }
    }

    fun unlockSecret(secretId: String) {
        val encoded = synchronized(this) {
            val updated = _settings.value.unlockedSecretIds + secretId
            if (updated == _settings.value.unlockedSecretIds) return
            val encodedSecrets = updated.sorted().joinToString(",")
            servicePrefs.edit().putString(PREF_UNLOCKED_SECRETS, encodedSecrets).apply()
            _settings.value = _settings.value.copy(unlockedSecretIds = updated)
            encodedSecrets
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_UNLOCKED_SECRETS] = encoded
            }
        }
    }

    fun applyImportedSettings(imported: AppSettings) {
        synchronized(this) {
            mirrorQuickPrefs(imported)
            _settings.value = imported
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_ACCENT_PRESET] = imported.accentPreset.name
                prefs[KEY_BACKGROUND_STYLE] = imported.backgroundStyle.name
                prefs[KEY_CARD_SHAPE_STYLE] = imported.cardShapeStyle.name
                prefs[KEY_DIAL_RING_STYLE] = imported.dialRingStyle.name
                prefs[KEY_DIAL_SCALE_PRESET] = imported.dialScalePreset.name
                prefs[KEY_ANIMATION_SPEED_MODE] = imported.animationSpeedMode.name
                prefs[KEY_STATUS_LABEL_MODE] = imported.statusLabelMode.name
                prefs[KEY_DIAL_BREATHING] = imported.dialBreathingEnabled
                prefs[KEY_DIAL_CENTER_GLOW] = imported.dialCenterGlowEnabled
                prefs[KEY_RAINBOW_MODE] = imported.rainbowModeEnabled
                prefs[KEY_HAPTICS_ENABLED] = imported.hapticsEnabled
                prefs[KEY_KEEP_SCREEN_ON] = imported.keepScreenOnEnabled
                prefs[KEY_AUTO_PING_ON_RESUME] = imported.autoPingOnResume
                prefs[KEY_LOW_DATA_MODE] = imported.lowDataMode
                prefs[KEY_CAT_EARS_ENABLED] = imported.catEarsEnabled
                prefs[KEY_SHOW_DIAL_TELEMETRY] = imported.showDialTelemetry
                prefs[KEY_SHOW_HOME_GRADE_CHIP] = imported.showHomeGradeChip
                prefs[KEY_SHOW_MEWO_COUNTER] = imported.showMewoCounter
                prefs[KEY_SHOW_HOME_RESET_BUTTON] = imported.showHomeResetButton
                prefs[KEY_SHOW_MEWO_CORNER_BUTTON] = imported.showMewoCornerButton
                prefs[KEY_MEWO_TAP_STEP] = imported.mewoTapStep
                prefs[KEY_MEWO_SOUND_ON_TAP] = imported.mewoSoundOnTapEnabled
                prefs[KEY_PING_INTERVAL_SECONDS] = imported.pingIntervalSeconds
                prefs[KEY_PING_TIMEOUT_MS] = imported.pingTimeoutMs
                prefs[KEY_PING_TARGET] = imported.pingTarget.name
                prefs[KEY_ALLOW_VPN_FALLBACK] = imported.allowVpnFallback
                prefs[KEY_SHOW_CONTROLLER_HUD] = imported.showControllerHud
                prefs[KEY_CONTROLLER_PROMPT_MODE] = imported.controllerPromptMode.name
            }
        }
    }

    fun setMewoSoundOnTapEnabled(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(mewoSoundOnTapEnabled = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_MEWO_SOUND_ON_TAP] = enabled
            }
        }
    }

    fun setRandomMewoVoicesEnabled(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(randomMewoVoicesEnabled = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_RANDOM_MEWO_VOICES] = enabled
            }
        }
    }

    fun setPianoVoice(voice: PianoVoice) {
        synchronized(this) {
            servicePrefs.edit().putString(PREF_PIANO_VOICE, voice.name).apply()
            _settings.value = _settings.value.copy(pianoVoice = voice)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_PIANO_VOICE] = voice.name
            }
        }
    }

    fun setTurboLaserEnabled(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(turboLaserEnabled = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_TURBO_LASER] = enabled
            }
        }
    }

    fun incrementPianoNotesPlayed(delta: Int = 1) {
        val (updatedCount, encoded) = synchronized(this) {
            val next = (_settings.value.pianoNotesPlayed + delta.coerceAtLeast(1)).coerceAtLeast(0)
            val temp = _settings.value.copy(pianoNotesPlayed = next)
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putInt(PREF_PIANO_NOTES_PLAYED, next)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            next to encodedBadges
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_PIANO_NOTES_PLAYED] = updatedCount
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun syncUnlockedBadges(peakWifiMbps: Int) {
        val encoded = synchronized(this) {
            val current = _settings.value
            val merged = BadgeUnlocks.effectiveUnlockedBadgeIds(current, peakWifiMbps = peakWifiMbps)
            if (merged == current.unlockedBadgeIds) return
            val encodedBadges = merged.sorted().joinToString(",")
            servicePrefs.edit().putString(PREF_UNLOCKED_BADGES, encodedBadges).apply()
            _settings.value = current.copy(unlockedBadgeIds = merged)
            encodedBadges
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun setPingIntervalSeconds(seconds: Int) {
        synchronized(this) {
            _settings.value = _settings.value.copy(pingIntervalSeconds = seconds)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_PING_INTERVAL_SECONDS] = seconds
            }
        }
    }

    fun setPingTimeoutMs(timeoutMs: Int) {
        synchronized(this) {
            _settings.value = _settings.value.copy(pingTimeoutMs = timeoutMs)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_PING_TIMEOUT_MS] = timeoutMs
            }
        }
    }

    fun setPingTarget(target: PingTarget) {
        synchronized(this) {
            _settings.value = _settings.value.copy(pingTarget = target)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_PING_TARGET] = target.name
            }
        }
    }

    fun setAllowVpnFallback(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(allowVpnFallback = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_ALLOW_VPN_FALLBACK] = enabled
            }
        }
    }

    fun setBackgroundServiceEnabled(enabled: Boolean) {
        synchronized(this) {
            _settings.value = _settings.value.copy(backgroundServiceEnabled = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_BG_SERVICE_ENABLED] = enabled
            }
        }
    }

    fun setMewoCount(count: Int) {
        val safeCount = count.coerceAtLeast(0)
        val encoded = synchronized(this) {
            val temp = _settings.value.copy(mewoCount = safeCount)
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putInt(PREF_MEWO_COUNT, safeCount)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            encodedBadges
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_MEWO_COUNT] = safeCount
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun incrementMewoFromWidget() {
        val (nextCount, encoded) = synchronized(this) {
            val updated = (_settings.value.mewoCount + 1).coerceAtLeast(1)
            val temp = _settings.value.copy(mewoCount = updated)
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putInt(PREF_MEWO_COUNT, updated)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            updated to encodedBadges
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_MEWO_COUNT] = nextCount
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun updateLaserBestScoreIfHigher(score: Int) {
        val (best, encoded) = synchronized(this) {
            val current = _settings.value
            val updatedBest = maxOf(current.laserBestScore, score).coerceAtLeast(0)
            if (updatedBest <= current.laserBestScore) return
            val temp = current.copy(laserBestScore = updatedBest)
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putInt(PREF_LASER_BEST_SCORE, updatedBest)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            updatedBest to encodedBadges
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_LASER_BEST_SCORE] = best
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun updateJumpBestScoreIfHigher(score: Int) {
        val (best, encoded) = synchronized(this) {
            val current = _settings.value
            val updatedBest = maxOf(current.jumpBestScore, score).coerceAtLeast(0)
            if (updatedBest <= current.jumpBestScore) return
            val temp = current.copy(jumpBestScore = updatedBest)
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putInt(PREF_JUMP_BEST_SCORE, updatedBest)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            updatedBest to encodedBadges
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_JUMP_BEST_SCORE] = best
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun updateFishBestScoreIfHigher(score: Int) {
        val (best, encoded) = synchronized(this) {
            val current = _settings.value
            val updatedBest = maxOf(current.fishBestScore, score).coerceAtLeast(0)
            if (updatedBest <= current.fishBestScore) return
            val temp = current.copy(fishBestScore = updatedBest)
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putInt(PREF_FISH_BEST_SCORE, updatedBest)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            updatedBest to encodedBadges
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_FISH_BEST_SCORE] = best
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun updateMouseBestScoreIfHigher(score: Int) {
        val (best, encoded) = synchronized(this) {
            val current = _settings.value
            val updatedBest = maxOf(current.mouseBestScore, score).coerceAtLeast(0)
            if (updatedBest <= current.mouseBestScore) return
            val temp = current.copy(mouseBestScore = updatedBest)
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putInt(PREF_MOUSE_BEST_SCORE, updatedBest)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            updatedBest to encodedBadges
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_MOUSE_BEST_SCORE] = best
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun updateMemoryBestStreakIfHigher(streak: Int) {
        val (best, encoded) = synchronized(this) {
            val current = _settings.value
            val updatedBest = maxOf(current.memoryBestStreak, streak).coerceAtLeast(0)
            if (updatedBest <= current.memoryBestStreak) return
            val temp = current.copy(memoryBestStreak = updatedBest)
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putInt(PREF_MEMORY_BEST_STREAK, updatedBest)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            updatedBest to encodedBadges
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_MEMORY_BEST_STREAK] = best
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun incrementBongoBeatsPlayed(delta: Int = 1) {
        val (updated, encoded) = synchronized(this) {
            val next = (_settings.value.bongoBeatsPlayed + delta.coerceAtLeast(1)).coerceAtLeast(0)
            val temp = _settings.value.copy(bongoBeatsPlayed = next)
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putInt(PREF_BONGO_BEATS_PLAYED, next)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            next to encodedBadges
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_BONGO_BEATS_PLAYED] = updated
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun markNetworkToolsUsed() {
        val encoded = synchronized(this) {
            val current = _settings.value
            if (current.networkToolsUsed) return
            val temp = current.copy(networkToolsUsed = true)
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putBoolean(PREF_NETWORK_TOOLS_USED, true)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            encodedBadges
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_NETWORK_TOOLS_USED] = true
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun setTreatState(
        happiness: Int,
        nextDecayAtMs: Long,
        lowNotified: Boolean,
        emptyNotified: Boolean
    ) {
        val safeHappiness = happiness.coerceIn(0, 100)
        val safeNext = nextDecayAtMs.coerceAtLeast(0L)
        val encoded = synchronized(this) {
            val temp = _settings.value.copy(
                treatHappiness = safeHappiness,
                treatNextDecayAtMs = safeNext,
                treatLowNotified = lowNotified,
                treatEmptyNotified = emptyNotified
            )
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putInt(PREF_TREAT_HAPPINESS, safeHappiness)
                .putLong(PREF_TREAT_NEXT_DECAY_AT, safeNext)
                .putBoolean(PREF_TREAT_LOW_NOTIFIED, lowNotified)
                .putBoolean(PREF_TREAT_EMPTY_NOTIFIED, emptyNotified)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            encodedBadges
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_TREAT_HAPPINESS] = safeHappiness
                prefs[KEY_TREAT_NEXT_DECAY_AT] = safeNext
                prefs[KEY_TREAT_LOW_NOTIFIED] = lowNotified
                prefs[KEY_TREAT_EMPTY_NOTIFIED] = emptyNotified
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun setTreatSleepSchedule(startMinutes: Int, endMinutes: Int) {
        val safeStart = startMinutes.coerceIn(0, 1439)
        val safeEnd = endMinutes.coerceIn(0, 1439)
        val encoded = synchronized(this) {
            val temp = _settings.value.copy(
                treatSleepStartMinutes = safeStart,
                treatSleepEndMinutes = safeEnd
            )
            val mergedBadges = BadgeUnlocks.effectiveUnlockedBadgeIds(temp, peakWifiMbps = 0)
            val encodedBadges = mergedBadges.sorted().joinToString(",")
            servicePrefs.edit()
                .putInt(PREF_TREAT_SLEEP_START, safeStart)
                .putInt(PREF_TREAT_SLEEP_END, safeEnd)
                .putString(PREF_UNLOCKED_BADGES, encodedBadges)
                .apply()
            _settings.value = temp.copy(unlockedBadgeIds = mergedBadges)
            encodedBadges
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_TREAT_SLEEP_START] = safeStart
                prefs[KEY_TREAT_SLEEP_END] = safeEnd
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun setServiceStopped(stopped: Boolean) {
        synchronized(this) {
            servicePrefs.edit().putBoolean(PREF_SERVICE_STOPPED, stopped).apply()
            _settings.value = _settings.value.copy(serviceStopped = stopped)
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_SERVICE_STOPPED] = stopped
            }
        }
    }

    fun setDevForceOffline(enabled: Boolean) {
        synchronized(this) {
            servicePrefs.edit().putBoolean(PREF_DEV_FORCE_OFFLINE, enabled).apply()
            _settings.value = _settings.value.copy(devForceOffline = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DEV_FORCE_OFFLINE] = enabled
            }
        }
    }

    fun setDevFlakyMode(enabled: Boolean) {
        synchronized(this) {
            servicePrefs.edit().putBoolean(PREF_DEV_FLAKY_MODE, enabled).apply()
            _settings.value = _settings.value.copy(devFlakyMode = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DEV_FLAKY_MODE] = enabled
            }
        }
    }

    fun clearDevOverridesAndRestoreSafeMonitorDefaults() {
        synchronized(this) {
            val current = _settings.value
            val safeInterval = if (current.pingIntervalSeconds < 3 || current.pingIntervalSeconds > 60) {
                5
            } else {
                current.pingIntervalSeconds
            }
            val safeTimeout = if (current.pingTimeoutMs < 1500) {
                4000
            } else {
                current.pingTimeoutMs
            }
            servicePrefs.edit()
                .putBoolean(PREF_DEV_FORCE_OFFLINE, false)
                .putBoolean(PREF_DEV_FLAKY_MODE, false)
                .apply()
            _settings.value = current.copy(
                devForceOffline = false,
                devFlakyMode = false,
                pingIntervalSeconds = safeInterval,
                pingTimeoutMs = safeTimeout
            )
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DEV_FORCE_OFFLINE] = false
                prefs[KEY_DEV_FLAKY_MODE] = false
                val curInterval = prefs[KEY_PING_INTERVAL_SECONDS] ?: 5
                if (curInterval < 3 || curInterval > 60) {
                    prefs[KEY_PING_INTERVAL_SECONDS] = 5
                }
                val curTimeout = prefs[KEY_PING_TIMEOUT_MS] ?: 4000
                if (curTimeout < 1500) {
                    prefs[KEY_PING_TIMEOUT_MS] = 4000
                }
            }
        }
    }

    fun devUnlockAllBadges() {
        val allIds = MewoBadgeId.entries.map { it.id }.toSet()
        val encoded = synchronized(this) {
            val encodedBadges = allIds.sorted().joinToString(",")
            servicePrefs.edit().putString(PREF_UNLOCKED_BADGES, encodedBadges).apply()
            _settings.value = _settings.value.copy(unlockedBadgeIds = allIds)
            encodedBadges
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_UNLOCKED_BADGES] = encoded
            }
        }
    }

    fun setFurryModeEnabled(enabled: Boolean) {
        val effectiveEnabled = synchronized(this) {
            if (!_settings.value.furryModeUnlocked && enabled) {
                false
            } else {
                servicePrefs.edit().putBoolean(PREF_FURRY_MODE_ENABLED, enabled).apply()
                _settings.value = _settings.value.copy(furryModeEnabled = enabled)
                enabled
            }
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_FURRY_MODE_ENABLED] = effectiveEnabled
            }
        }
    }

    fun setAutoCheckUpdatesEnabled(enabled: Boolean) {
        synchronized(this) {
            servicePrefs.edit().putBoolean(PREF_AUTO_CHECK_UPDATES, enabled).apply()
            _settings.value = _settings.value.copy(autoCheckUpdatesEnabled = enabled)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_AUTO_CHECK_UPDATES] = enabled
            }
        }
    }

    fun setUpdateRepoOverride(repo: String) {
        val clean = repo.trim()
        synchronized(this) {
            servicePrefs.edit().putString(PREF_UPDATE_REPO_OVERRIDE, clean).apply()
            _settings.value = _settings.value.copy(updateRepoOverride = clean)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_UPDATE_REPO_OVERRIDE] = clean
            }
        }
    }

    fun setSkippedUpdateVersionCode(versionCode: Int) {
        val safe = versionCode.coerceAtLeast(0)
        synchronized(this) {
            servicePrefs.edit().putInt(PREF_SKIPPED_UPDATE_VERSION, safe).apply()
            _settings.value = _settings.value.copy(skippedUpdateVersionCode = safe)
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_SKIPPED_UPDATE_VERSION] = safe
            }
        }
    }

    fun unlockSectorFurryMode() {
        synchronized(this) {
            val updated = _settings.value.copy(
                furryModeUnlocked = true,
                furryModeEnabled = true,
                catEarsEnabled = true,
                dialWhiskersEnabled = true,
                dialStarlightAuraEnabled = true,
                dialKittyHaloEnabled = true,
                dialPawWatermarkEnabled = true,
                dialCenterGlowEnabled = true,
                statusLabelMode = StatusLabelMode.CAT
            )
            mirrorQuickPrefs(updated)
            _settings.value = updated
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_FURRY_MODE_UNLOCKED] = true
                prefs[KEY_FURRY_MODE_ENABLED] = true
                prefs[KEY_CAT_EARS_ENABLED] = true
                prefs[KEY_DIAL_WHISKERS] = true
                prefs[KEY_DIAL_STARLIGHT_AURA] = true
                prefs[KEY_DIAL_KITTY_HALO] = true
                prefs[KEY_DIAL_PAW_WATERMARK] = true
                prefs[KEY_DIAL_CENTER_GLOW] = true
                prefs[KEY_STATUS_LABEL_MODE] = StatusLabelMode.CAT.name
            }
        }
    }

    fun applyMaxFloofPreset() {
        val didApply = synchronized(this) {
            if (!_settings.value.furryModeUnlocked) {
                false
            } else {
                val updated = _settings.value.copy(
                    furryModeEnabled = true,
                    accentPreset = AccentColorPreset.SAKURA_CORAL,
                    dialRingStyle = DialRingStyle.PAW_CROWN,
                    catEarsEnabled = true,
                    dialWhiskersEnabled = true,
                    dialStarlightAuraEnabled = true,
                    dialKittyHaloEnabled = true,
                    dialPawWatermarkEnabled = true,
                    dialCenterGlowEnabled = true,
                    dialBreathingEnabled = true,
                    showHomeMoodBanner = true,
                    mewoSoundOnTapEnabled = true,
                    randomMewoVoicesEnabled = true,
                    statusLabelMode = StatusLabelMode.CAT
                )
                mirrorQuickPrefs(updated)
                _settings.value = updated
                true
            }
        }
        if (!didApply) return
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_FURRY_MODE_ENABLED] = true
                prefs[KEY_ACCENT_PRESET] = AccentColorPreset.SAKURA_CORAL.name
                prefs[KEY_DIAL_RING_STYLE] = DialRingStyle.PAW_CROWN.name
                prefs[KEY_CAT_EARS_ENABLED] = true
                prefs[KEY_DIAL_WHISKERS] = true
                prefs[KEY_DIAL_STARLIGHT_AURA] = true
                prefs[KEY_DIAL_KITTY_HALO] = true
                prefs[KEY_DIAL_PAW_WATERMARK] = true
                prefs[KEY_DIAL_CENTER_GLOW] = true
                prefs[KEY_DIAL_BREATHING] = true
                prefs[KEY_SHOW_HOME_MOOD_BANNER] = true
                prefs[KEY_MEWO_SOUND_ON_TAP] = true
                prefs[KEY_RANDOM_MEWO_VOICES] = true
                prefs[KEY_STATUS_LABEL_MODE] = StatusLabelMode.CAT.name
            }
        }
    }

    fun devUnlockEverything() {
        val allBadgeIds = MewoBadgeId.entries.map { it.id }.toSet()
        val allSecretIds = MewoSecretId.entries.map { it.id }.toSet()
        val (encodedBadges, encodedSecrets) = synchronized(this) {
            val badgesStr = allBadgeIds.sorted().joinToString(",")
            val secretsStr = allSecretIds.sorted().joinToString(",")
            val updated = _settings.value.copy(
                unlockedBadgeIds = allBadgeIds,
                unlockedSecretIds = allSecretIds
            )
            mirrorQuickPrefs(updated)
            _settings.value = updated
            badgesStr to secretsStr
        }
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_UNLOCKED_BADGES] = encodedBadges
                prefs[KEY_UNLOCKED_SECRETS] = encodedSecrets
            }
        }
    }

    fun devWipeBadgesAndScores() {
        synchronized(this) {
            val cleared = _settings.value.copy(
                dialRingStyle = DialRingStyle.CLASSIC,
                dialWhiskersEnabled = false,
                dialStarlightAuraEnabled = false,
                dialKittyHaloEnabled = false,
                dialPawWatermarkEnabled = false,
                showHomeMoodBanner = false,
                onlineChimeEnabled = false,
                randomMewoVoicesEnabled = false,
                mewoCount = 0,
                laserBestScore = 0,
                turboLaserEnabled = false,
                jumpBestScore = 0,
                fishBestScore = 0,
                mouseBestScore = 0,
                memoryBestStreak = 0,
                bongoBeatsPlayed = 0,
                networkToolsUsed = false,
                pianoNotesPlayed = 0,
                pianoVoice = PianoVoice.BELL_CHIME,
                unlockedBadgeIds = emptySet()
            )
            mirrorQuickPrefs(cleared)
            _settings.value = cleared
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs[KEY_DIAL_RING_STYLE] = DialRingStyle.CLASSIC.name
                prefs[KEY_DIAL_WHISKERS] = false
                prefs[KEY_DIAL_STARLIGHT_AURA] = false
                prefs[KEY_DIAL_KITTY_HALO] = false
                prefs[KEY_DIAL_PAW_WATERMARK] = false
                prefs[KEY_SHOW_HOME_MOOD_BANNER] = false
                prefs[KEY_ONLINE_CHIME] = false
                prefs[KEY_RANDOM_MEWO_VOICES] = false
                prefs[KEY_MEWO_COUNT] = 0
                prefs[KEY_LASER_BEST_SCORE] = 0
                prefs[KEY_TURBO_LASER] = false
                prefs[KEY_JUMP_BEST_SCORE] = 0
                prefs[KEY_FISH_BEST_SCORE] = 0
                prefs[KEY_MOUSE_BEST_SCORE] = 0
                prefs[KEY_MEMORY_BEST_STREAK] = 0
                prefs[KEY_BONGO_BEATS_PLAYED] = 0
                prefs[KEY_NETWORK_TOOLS_USED] = false
                prefs[KEY_PIANO_NOTES_PLAYED] = 0
                prefs[KEY_PIANO_VOICE] = PianoVoice.BELL_CHIME.name
                prefs[KEY_UNLOCKED_BADGES] = ""
            }
        }
    }

    fun devFactoryResetAll() {
        synchronized(this) {
            val defaults = AppSettings()
            servicePrefs.edit().clear().apply()
            mirrorQuickPrefs(defaults)
            _settings.value = defaults
        }
        com.example.widget.MewoWidgetUpdater.updateAllWidgets(appContext)
        scope.launch {
            appContext.mewoDataStore.edit { prefs ->
                prefs.clear()
            }
        }
    }

    companion object {
        private const val DEFAULT_SLEEP_START_MINUTES = 22 * 60
        private const val DEFAULT_SLEEP_END_MINUTES = 7 * 60
        private const val SERVICE_PREFS_NAME = "mewo_service_prefs"
        private const val PREF_ACCENT_PRESET = "accent_preset"
        private const val PREF_BACKGROUND_STYLE = "background_style"
        private const val PREF_DIAL_RING_STYLE = "dial_ring_style"
        private const val PREF_CAT_EARS_ENABLED = "cat_ears_enabled"
        private const val PREF_DIAL_WHISKERS = "dial_whiskers_enabled"
        private const val PREF_DIAL_STARLIGHT_AURA = "dial_starlight_aura_enabled"
        private const val PREF_DIAL_KITTY_HALO = "dial_kitty_halo_enabled"
        private const val PREF_DIAL_PAW_WATERMARK = "dial_paw_watermark_enabled"
        private const val PREF_MEWO_COUNT = "mewo_count"
        private const val PREF_LASER_BEST_SCORE = "laser_best_score"
        private const val PREF_JUMP_BEST_SCORE = "jump_best_score"
        private const val PREF_FISH_BEST_SCORE = "fish_best_score"
        private const val PREF_MOUSE_BEST_SCORE = "mouse_best_score"
        private const val PREF_MEMORY_BEST_STREAK = "memory_best_streak"
        private const val PREF_BONGO_BEATS_PLAYED = "bongo_beats_played"
        private const val PREF_NETWORK_TOOLS_USED = "network_tools_used"
        private const val PREF_PIANO_NOTES_PLAYED = "piano_notes_played"
        private const val PREF_PIANO_VOICE = "piano_voice"
        private const val PREF_UNLOCKED_BADGES = "unlocked_badges"
        private const val PREF_UNLOCKED_SECRETS = "unlocked_secrets"
        private const val PREF_TREAT_HAPPINESS = "treat_happiness"
        private const val PREF_TREAT_NEXT_DECAY_AT = "treat_next_decay_at"
        private const val PREF_TREAT_LOW_NOTIFIED = "treat_low_notified"
        private const val PREF_TREAT_EMPTY_NOTIFIED = "treat_empty_notified"
        private const val PREF_TREAT_SLEEP_START = "treat_sleep_start_minutes"
        private const val PREF_TREAT_SLEEP_END = "treat_sleep_end_minutes"
        private const val PREF_SERVICE_STOPPED = "service_stopped"
        private const val PREF_DEV_FORCE_OFFLINE = "dev_force_offline"
        private const val PREF_DEV_FLAKY_MODE = "dev_flaky_mode"
        private const val PREF_FURRY_MODE_UNLOCKED = "furry_mode_unlocked"
        private const val PREF_FURRY_MODE_ENABLED = "furry_mode_enabled"
        private const val PREF_AUTO_CHECK_UPDATES = "auto_check_updates_enabled"
        private const val PREF_UPDATE_REPO_OVERRIDE = "update_repo_override"
        private const val PREF_SKIPPED_UPDATE_VERSION = "skipped_update_version_code"

        private val KEY_ACCENT_PRESET = stringPreferencesKey("accent_preset")
        private val KEY_BACKGROUND_STYLE = stringPreferencesKey("background_style")
        private val KEY_CARD_SHAPE_STYLE = stringPreferencesKey("card_shape_style")
        private val KEY_DIAL_RING_STYLE = stringPreferencesKey("dial_ring_style")
        private val KEY_DIAL_SCALE_PRESET = stringPreferencesKey("dial_scale_preset")
        private val KEY_ANIMATION_SPEED_MODE = stringPreferencesKey("animation_speed_mode")
        private val KEY_STATUS_LABEL_MODE = stringPreferencesKey("status_label_mode")
        private val KEY_DIAL_BREATHING = booleanPreferencesKey("dial_breathing")
        private val KEY_DIAL_CENTER_GLOW = booleanPreferencesKey("dial_center_glow")
        private val KEY_RAINBOW_MODE = booleanPreferencesKey("rainbow_mode")
        private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        private val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        private val KEY_AUTO_PING_ON_RESUME = booleanPreferencesKey("auto_ping_on_resume")
        private val KEY_LOW_DATA_MODE = booleanPreferencesKey("low_data_mode")
        private val KEY_SHOW_CONTROLLER_HUD = booleanPreferencesKey("show_controller_hud")
        private val KEY_CONTROLLER_PROMPT_MODE = stringPreferencesKey("controller_prompt_mode")
        private val KEY_CAT_EARS_ENABLED = booleanPreferencesKey("cat_ears_enabled")
        private val KEY_DIAL_WHISKERS = booleanPreferencesKey("dial_whiskers_enabled")
        private val KEY_DIAL_STARLIGHT_AURA = booleanPreferencesKey("dial_starlight_aura_enabled")
        private val KEY_DIAL_KITTY_HALO = booleanPreferencesKey("dial_kitty_halo_enabled")
        private val KEY_DIAL_PAW_WATERMARK = booleanPreferencesKey("dial_paw_watermark_enabled")
        private val KEY_SHOW_DIAL_TELEMETRY = booleanPreferencesKey("show_dial_telemetry")
        private val KEY_SHOW_HOME_GRADE_CHIP = booleanPreferencesKey("show_home_grade_chip")
        private val KEY_SHOW_HOME_MOOD_BANNER = booleanPreferencesKey("show_home_mood_banner")
        private val KEY_ONLINE_CHIME = booleanPreferencesKey("online_chime_enabled")
        private val KEY_SHOW_MEWO_COUNTER = booleanPreferencesKey("show_mewo_counter")
        private val KEY_SHOW_HOME_RESET_BUTTON = booleanPreferencesKey("show_home_reset_button")
        private val KEY_SHOW_MEWO_CORNER_BUTTON = booleanPreferencesKey("show_mewo_corner_button")
        private val KEY_MEWO_TAP_STEP = intPreferencesKey("mewo_tap_step")
        private val KEY_MEWO_SOUND_ON_TAP = booleanPreferencesKey("mewo_sound_on_tap")
        private val KEY_RANDOM_MEWO_VOICES = booleanPreferencesKey("random_mewo_voices")
        private val KEY_PING_INTERVAL_SECONDS = intPreferencesKey("ping_interval_seconds")
        private val KEY_PING_TIMEOUT_MS = intPreferencesKey("ping_timeout_ms")
        private val KEY_PING_TARGET = stringPreferencesKey("ping_target")
        private val KEY_ALLOW_VPN_FALLBACK = booleanPreferencesKey("allow_vpn_fallback")
        private val KEY_BG_SERVICE_ENABLED = booleanPreferencesKey("bg_service_enabled")
        private val KEY_MEWO_COUNT = intPreferencesKey("mewo_count")
        private val KEY_LASER_BEST_SCORE = intPreferencesKey("laser_best_score")
        private val KEY_TURBO_LASER = booleanPreferencesKey("turbo_laser_enabled")
        private val KEY_JUMP_BEST_SCORE = intPreferencesKey("jump_best_score")
        private val KEY_FISH_BEST_SCORE = intPreferencesKey("fish_best_score")
        private val KEY_MOUSE_BEST_SCORE = intPreferencesKey("mouse_best_score")
        private val KEY_MEMORY_BEST_STREAK = intPreferencesKey("memory_best_streak")
        private val KEY_BONGO_BEATS_PLAYED = intPreferencesKey("bongo_beats_played")
        private val KEY_NETWORK_TOOLS_USED = booleanPreferencesKey("network_tools_used")
        private val KEY_PIANO_NOTES_PLAYED = intPreferencesKey("piano_notes_played")
        private val KEY_PIANO_VOICE = stringPreferencesKey("piano_voice")
        private val KEY_UNLOCKED_BADGES = stringPreferencesKey("unlocked_badges")
        private val KEY_UNLOCKED_SECRETS = stringPreferencesKey("unlocked_secrets")
        private val KEY_TREAT_HAPPINESS = intPreferencesKey("treat_happiness")
        private val KEY_TREAT_NEXT_DECAY_AT = longPreferencesKey("treat_next_decay_at")
        private val KEY_TREAT_LOW_NOTIFIED = booleanPreferencesKey("treat_low_notified")
        private val KEY_TREAT_EMPTY_NOTIFIED = booleanPreferencesKey("treat_empty_notified")
        private val KEY_TREAT_SLEEP_START = intPreferencesKey("treat_sleep_start_minutes")
        private val KEY_TREAT_SLEEP_END = intPreferencesKey("treat_sleep_end_minutes")
        private val KEY_SERVICE_STOPPED = booleanPreferencesKey("service_stopped")
        private val KEY_DEV_FORCE_OFFLINE = booleanPreferencesKey("dev_force_offline")
        private val KEY_DEV_FLAKY_MODE = booleanPreferencesKey("dev_flaky_mode")
        private val KEY_FURRY_MODE_UNLOCKED = booleanPreferencesKey("furry_mode_unlocked")
        private val KEY_FURRY_MODE_ENABLED = booleanPreferencesKey("furry_mode_enabled")
        private val KEY_AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates_enabled")
        private val KEY_UPDATE_REPO_OVERRIDE = stringPreferencesKey("update_repo_override")
        private val KEY_SKIPPED_UPDATE_VERSION = intPreferencesKey("skipped_update_version_code")

        @Volatile
        private var instance: AppSettingsStore? = null

        fun getInstance(context: Context): AppSettingsStore {
            return instance ?: synchronized(this) {
                instance ?: AppSettingsStore(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
