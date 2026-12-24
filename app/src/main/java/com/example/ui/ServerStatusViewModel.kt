package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.badges.BadgeUnlocks
import com.example.badges.PianoVoice
import com.example.monitor.CustomHostProbeResult
import com.example.monitor.DnsResolverResult
import com.example.monitor.JitterBurstReport
import com.example.monitor.LiveMonitorSnapshot
import com.example.monitor.PingResult
import com.example.monitor.ServerMonitorRepository
import com.example.monitor.ServerMonitorService
import com.example.settings.AppSettings
import com.example.settings.AppSettingsStore
import com.example.BuildConfig
import com.example.settings.MewoSecretId
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateParser
import com.example.update.AppUpdateRelease
import com.example.update.UpdateCheckState
import com.example.settings.PingTarget
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.AnimationSpeedMode
import com.example.ui.theme.BackgroundStyle
import com.example.ui.theme.CardShapeStyle
import com.example.ui.theme.DialRingStyle
import com.example.ui.theme.DialScalePreset
import com.example.ui.theme.StatusLabelMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class ServerStatusViewModel(
    val liveSnapshot: StateFlow<LiveMonitorSnapshot>,
    val settings: StateFlow<AppSettings>,
    private val onRefreshLive: () -> Unit,
    private val onSetAccentPreset: (AccentColorPreset) -> Unit = {},
    private val onSetBackgroundStyle: (BackgroundStyle) -> Unit = {},
    private val onSetDialRingStyle: (DialRingStyle) -> Unit = {},
    private val onSetDialBreathingEnabled: (Boolean) -> Unit = {},
    private val onSetHapticsEnabled: (Boolean) -> Unit = {},
    private val onSetKeepScreenOnEnabled: (Boolean) -> Unit = {},
    private val onSetShowControllerHud: (Boolean) -> Unit = {},
    private val onSetControllerPromptMode: (com.example.settings.ControllerPromptMode) -> Unit = {},
    private val onSetCatEarsEnabled: (Boolean) -> Unit = {},
    private val onSetDialWhiskersEnabled: (Boolean) -> Unit = {},
    private val onSetDialStarlightAuraEnabled: (Boolean) -> Unit = {},
    private val onSetDialKittyHaloEnabled: (Boolean) -> Unit = {},
    private val onSetDialPawWatermarkEnabled: (Boolean) -> Unit = {},
    private val onSetShowDialTelemetry: (Boolean) -> Unit = {},
    private val onSetShowHomeMoodBanner: (Boolean) -> Unit = {},
    private val onSetOnlineChimeEnabled: (Boolean) -> Unit = {},
    private val onSetShowMewoCounter: (Boolean) -> Unit = {},
    private val onSetShowMewoCornerButton: (Boolean) -> Unit = {},
    private val onSetCardShapeStyle: (CardShapeStyle) -> Unit = {},
    private val onSetDialScalePreset: (DialScalePreset) -> Unit = {},
    private val onSetAnimationSpeedMode: (AnimationSpeedMode) -> Unit = {},
    private val onSetStatusLabelMode: (StatusLabelMode) -> Unit = {},
    private val onSetDialCenterGlowEnabled: (Boolean) -> Unit = {},
    private val onSetRainbowModeEnabled: (Boolean) -> Unit = {},
    private val onSetAutoPingOnResume: (Boolean) -> Unit = {},
    private val onSetLowDataMode: (Boolean) -> Unit = {},
    private val onSetShowHomeGradeChip: (Boolean) -> Unit = {},
    private val onSetShowHomeResetButton: (Boolean) -> Unit = {},
    private val onSetMewoTapStep: (Int) -> Unit = {},
    private val onUnlockSecret: (String) -> Unit = {},
    private val onApplyImportedSettings: (AppSettings) -> Unit = {},
    private val onSetMewoSoundOnTapEnabled: (Boolean) -> Unit = {},
    private val onSetRandomMewoVoicesEnabled: (Boolean) -> Unit = {},
    private val onSetPingInterval: (Int) -> Unit = {},
    private val onSetPingTimeout: (Int) -> Unit = {},
    private val onSetPingTarget: (PingTarget) -> Unit = {},
    private val onSetAllowVpnFallback: (Boolean) -> Unit = {},
    private val onSetBackgroundServiceEnabled: (Boolean) -> Unit = {},
    private val onSetMewoCount: (Int) -> Unit = {},
    private val onRecordLaserScore: (Int) -> Unit = {},
    private val onRecordJumpScore: (Int) -> Unit = {},
    private val onRecordFishScore: (Int) -> Unit = {},
    private val onRecordMouseScore: (Int) -> Unit = {},
    private val onRecordMemoryStreak: (Int) -> Unit = {},
    private val onRecordBongoBeats: (Int) -> Unit = {},
    private val onMarkNetworkToolsUsed: () -> Unit = {},
    private val onSetTurboLaserEnabled: (Boolean) -> Unit = {},
    private val onSetPianoVoice: (PianoVoice) -> Unit = {},
    private val onRecordPianoNotesPlayed: (Int) -> Unit = {},
    private val onSyncUnlockedBadges: (Int) -> Unit = {},
    private val onStartServiceAndConnect: () -> Unit = {},
    private val onStopServiceAndClose: () -> Unit = {},
    private val onProbeAllEndpoints: suspend () -> List<Pair<PingTarget, PingResult>> = { emptyList() },
    private val onBenchmarkDnsResolvers: suspend () -> List<DnsResolverResult> = { emptyList() },
    private val onRunJitterBurstTest: suspend () -> JitterBurstReport? = { null },
    private val onProbeCustomHost: suspend (String, Int) -> CustomHostProbeResult? = { _, _ -> null },
    private val onFeedTreatBowl: (Int) -> Unit = {},
    private val onSyncTreatBowl: () -> Unit = {},
    private val onUpdateTreatSleepSchedule: (Int, Int) -> Unit = { _, _ -> },
    private val onSetDevForceOffline: (Boolean) -> Unit = {},
    private val onSetDevFlakyMode: (Boolean) -> Unit = {},
    private val onClearDevSafeDefaults: () -> Unit = {},
    private val onResetSessionStats: () -> Unit = {},
    private val onDevUnlockAllBadges: () -> Unit = {},
    private val onDevUnlockEverything: () -> Unit = {},
    private val onUnlockSectorFurryMode: () -> Unit = {},
    private val onSetFurryModeEnabled: (Boolean) -> Unit = {},
    private val onApplyMaxFloofPreset: () -> Unit = {},
    private val onSetAutoCheckUpdatesEnabled: (Boolean) -> Unit = {},
    private val onSetUpdateRepoOverride: (String) -> Unit = {},
    private val onSetSkippedUpdateVersionCode: (Int) -> Unit = {},
    private val onCheckForUpdate: suspend (String, Int) -> UpdateCheckState = { repo, code ->
        AppUpdateChecker().checkLatestRelease(repo, code)
    },
    private val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    private val defaultUpdateRepo: String = BuildConfig.UPDATE_REPO,
    private val onDevWipeProgress: () -> Unit = {},
    private val onDevSetTreatLevel: (Int) -> Unit = {},
    private val onDevFactoryReset: () -> Unit = {},
    private val random: Random = Random.Default
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ServerStatusUiState(
            visualState = if (settings.value.serviceStopped) {
                ConnectionVisualState.STOPPED
            } else {
                liveSnapshot.value.visualState
            },
            wifiSpeedMbps = if (settings.value.serviceStopped) 0 else liveSnapshot.value.wifiSpeedMbps,
            googlePingMs = if (settings.value.serviceStopped) null else liveSnapshot.value.lastPingLatencyMs,
            mewoCount = settings.value.mewoCount,
            isServiceStopped = settings.value.serviceStopped,
            dialRingStyle = settings.value.dialRingStyle,
            hapticsEnabled = settings.value.hapticsEnabled,
            catEarsEnabled = settings.value.catEarsEnabled,
            dialWhiskersEnabled = settings.value.dialWhiskersEnabled,
            dialStarlightAuraEnabled = settings.value.dialStarlightAuraEnabled,
            dialKittyHaloEnabled = settings.value.dialKittyHaloEnabled,
            dialPawWatermarkEnabled = settings.value.dialPawWatermarkEnabled,
            showDialTelemetry = settings.value.showDialTelemetry,
            showHomeMoodBanner = settings.value.showHomeMoodBanner,
            onlineChimeEnabled = settings.value.onlineChimeEnabled,
            treatHappiness = settings.value.treatHappiness,
            showMewoCounter = settings.value.showMewoCounter,
            showMewoCornerButton = settings.value.showMewoCornerButton,
            dialScalePreset = settings.value.dialScalePreset,
            animationSpeedMode = settings.value.animationSpeedMode,
            statusLabelMode = settings.value.statusLabelMode,
            dialCenterGlowEnabled = settings.value.dialCenterGlowEnabled,
            showHomeGradeChip = settings.value.showHomeGradeChip,
            showHomeResetButton = settings.value.showHomeResetButton,
            mewoTapStep = settings.value.mewoTapStep,
            showControllerHud = settings.value.showControllerHud,
            controllerPromptMode = settings.value.controllerPromptMode,
            mewoSoundOnTapEnabled = settings.value.mewoSoundOnTapEnabled,
            randomMewoVoicesEnabled = settings.value.randomMewoVoicesEnabled,
            furryModeEnabled = settings.value.furryModeEnabled
        )
    )
    val uiState: StateFlow<ServerStatusUiState> = _uiState.asStateFlow()

    private val _endpointProbeResults = MutableStateFlow<List<Pair<PingTarget, PingResult>>>(emptyList())
    val endpointProbeResults: StateFlow<List<Pair<PingTarget, PingResult>>> = _endpointProbeResults.asStateFlow()

    private val _isProbingEndpoints = MutableStateFlow(false)
    val isProbingEndpoints: StateFlow<Boolean> = _isProbingEndpoints.asStateFlow()

    private val _dnsBenchmarkResults = MutableStateFlow<List<DnsResolverResult>>(emptyList())
    val dnsBenchmarkResults: StateFlow<List<DnsResolverResult>> = _dnsBenchmarkResults.asStateFlow()

    private val _isBenchmarkingDns = MutableStateFlow(false)
    val isBenchmarkingDns: StateFlow<Boolean> = _isBenchmarkingDns.asStateFlow()

    private val _jitterBurstReport = MutableStateFlow<JitterBurstReport?>(null)
    val jitterBurstReport: StateFlow<JitterBurstReport?> = _jitterBurstReport.asStateFlow()

    private val _isRunningJitterBurst = MutableStateFlow(false)
    val isRunningJitterBurst: StateFlow<Boolean> = _isRunningJitterBurst.asStateFlow()

    private val _updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateCheckState: StateFlow<UpdateCheckState> = _updateCheckState.asStateFlow()

    private val _pendingUpdateDialog = MutableStateFlow<AppUpdateRelease?>(null)
    val pendingUpdateDialog: StateFlow<AppUpdateRelease?> = _pendingUpdateDialog.asStateFlow()

    private var didAutoCheckThisSession = false

    private val _customHostProbeResult = MutableStateFlow<CustomHostProbeResult?>(null)
    val customHostProbeResult: StateFlow<CustomHostProbeResult?> = _customHostProbeResult.asStateFlow()

    private val _isProbingCustomHost = MutableStateFlow(false)
    val isProbingCustomHost: StateFlow<Boolean> = _isProbingCustomHost.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _requestedSettingsTab = MutableStateFlow(0)
    val requestedSettingsTab: StateFlow<Int> = _requestedSettingsTab.asStateFlow()

    private val _secretCatUnlocked = MutableStateFlow(false)
    val secretCatUnlocked: StateFlow<Boolean> = _secretCatUnlocked.asStateFlow()

    private val _devOptionsUnlocked = MutableStateFlow(false)
    val devOptionsUnlocked: StateFlow<Boolean> = _devOptionsUnlocked.asStateFlow()

    private val _devForcedVisualState = MutableStateFlow<ConnectionVisualState?>(null)
    val devForcedVisualState: StateFlow<ConnectionVisualState?> = _devForcedVisualState.asStateFlow()

    private val _devChaosMode = MutableStateFlow(false)
    val devChaosMode: StateFlow<Boolean> = _devChaosMode.asStateFlow()

    private var showcaseJob: Job? = null
    private var devChaosJob: Job? = null

    init {
        viewModelScope.launch {
            liveSnapshot.collectLatest { snapshot ->
                onSyncUnlockedBadges(snapshot.peakWifiMbps)
                if (_uiState.value.controlMode == ControlMode.LIVE) {
                    applyLiveSnapshot(snapshot)
                }
            }
        }
        viewModelScope.launch {
            settings.collectLatest { appSettings ->
                _uiState.update { current ->
                    val forcedState = _devForcedVisualState.value
                    val updatedVisual = forcedState ?: if (appSettings.serviceStopped &&
                        current.controlMode == ControlMode.LIVE
                    ) {
                        ConnectionVisualState.STOPPED
                    } else {
                        current.visualState
                    }
                    val updatedPulse = when {
                        forcedState == ConnectionVisualState.ONLINE -> true
                        forcedState != null -> false
                        current.controlMode == ControlMode.AUTO -> current.onlinePulseEnabled
                        updatedVisual == ConnectionVisualState.ONLINE -> appSettings.dialBreathingEnabled
                        else -> false
                    }
                    val effectiveUnlocked = BadgeUnlocks.effectiveUnlockedBadgeIds(
                        settings = appSettings,
                        peakWifiMbps = liveSnapshot.value.peakWifiMbps
                    )
                    current.copy(
                        mewoCount = appSettings.mewoCount,
                        isServiceStopped = appSettings.serviceStopped,
                        dialRingStyle = if (BadgeUnlocks.isDialStyleUnlocked(appSettings.dialRingStyle, effectiveUnlocked)) {
                            appSettings.dialRingStyle
                        } else {
                            DialRingStyle.CLASSIC
                        },
                        hapticsEnabled = appSettings.hapticsEnabled,
                        catEarsEnabled = appSettings.catEarsEnabled,
                        dialWhiskersEnabled = appSettings.dialWhiskersEnabled &&
                            BadgeUnlocks.isDialWhiskersUnlocked(effectiveUnlocked),
                        dialStarlightAuraEnabled = appSettings.dialStarlightAuraEnabled &&
                            BadgeUnlocks.isDialStarlightAuraUnlocked(effectiveUnlocked),
                        dialKittyHaloEnabled = appSettings.dialKittyHaloEnabled &&
                            BadgeUnlocks.isDialKittyHaloUnlocked(effectiveUnlocked),
                        dialPawWatermarkEnabled = appSettings.dialPawWatermarkEnabled &&
                            BadgeUnlocks.isDialPawWatermarkUnlocked(effectiveUnlocked),
                        showDialTelemetry = appSettings.showDialTelemetry,
                        showHomeMoodBanner = appSettings.showHomeMoodBanner &&
                            BadgeUnlocks.isHomeMoodBannerUnlocked(effectiveUnlocked),
                        onlineChimeEnabled = appSettings.onlineChimeEnabled &&
                            BadgeUnlocks.isOnlineChimeUnlocked(effectiveUnlocked),
                        treatHappiness = appSettings.treatHappiness,
                        showMewoCounter = appSettings.showMewoCounter,
                        showMewoCornerButton = appSettings.showMewoCornerButton,
                        dialScalePreset = appSettings.dialScalePreset,
                        animationSpeedMode = appSettings.animationSpeedMode,
                        statusLabelMode = appSettings.statusLabelMode,
                        dialCenterGlowEnabled = appSettings.dialCenterGlowEnabled,
                        showHomeGradeChip = appSettings.showHomeGradeChip,
                        showHomeResetButton = appSettings.showHomeResetButton,
                        mewoTapStep = appSettings.mewoTapStep,
                        showControllerHud = appSettings.showControllerHud,
                        controllerPromptMode = appSettings.controllerPromptMode,
                        mewoSoundOnTapEnabled = appSettings.mewoSoundOnTapEnabled,
                        randomMewoVoicesEnabled = appSettings.randomMewoVoicesEnabled &&
                            BadgeUnlocks.isRandomCatVoiceUnlocked(effectiveUnlocked),
                        furryModeEnabled = appSettings.furryModeEnabled,
                        onlinePulseEnabled = updatedPulse,
                        visualState = updatedVisual
                    )
                }
            }
        }
    }

    fun openSettings(tabIndex: Int = 0) {
        val maxTab = if (_devOptionsUnlocked.value) 4 else 3
        _requestedSettingsTab.value = tabIndex.coerceIn(0, maxTab)
        _showSettings.value = true
    }

    fun selectSettingsTab(tabIndex: Int) {
        val maxTab = if (_devOptionsUnlocked.value) 4 else 3
        _requestedSettingsTab.value = tabIndex.coerceIn(0, maxTab)
    }

    fun stepSettingsTab(delta: Int) {
        val tabCount = if (_devOptionsUnlocked.value) 5 else 4
        val next = (_requestedSettingsTab.value + delta + tabCount) % tabCount
        _requestedSettingsTab.value = next
    }

    fun closeSettings() {
        _showSettings.value = false
    }

    fun feedTreatBowl(boost: Int) = onFeedTreatBowl(boost)

    fun syncTreatBowl() = onSyncTreatBowl()

    fun updateTreatSleepSchedule(startMinutes: Int, endMinutes: Int) =
        onUpdateTreatSleepSchedule(startMinutes, endMinutes)

    fun setAccentPreset(preset: AccentColorPreset) = onSetAccentPreset(preset)

    fun setBackgroundStyle(style: BackgroundStyle) = onSetBackgroundStyle(style)

    private fun currentUnlockedBadges(): Set<String> = BadgeUnlocks.effectiveUnlockedBadgeIds(
        settings = settings.value,
        peakWifiMbps = liveSnapshot.value.peakWifiMbps
    )

    fun setDialRingStyle(style: DialRingStyle) {
        if (BadgeUnlocks.isDialStyleUnlocked(style, currentUnlockedBadges())) {
            onSetDialRingStyle(style)
        }
    }

    fun setDialBreathingEnabled(enabled: Boolean) = onSetDialBreathingEnabled(enabled)

    fun setHapticsEnabled(enabled: Boolean) = onSetHapticsEnabled(enabled)

    fun setKeepScreenOnEnabled(enabled: Boolean) = onSetKeepScreenOnEnabled(enabled)

    fun setShowControllerHud(enabled: Boolean) = onSetShowControllerHud(enabled)

    fun setControllerPromptMode(mode: com.example.settings.ControllerPromptMode) =
        onSetControllerPromptMode(mode)

    fun setCatEarsEnabled(enabled: Boolean) = onSetCatEarsEnabled(enabled)

    fun setDialWhiskersEnabled(enabled: Boolean) {
        if (!enabled || BadgeUnlocks.isDialWhiskersUnlocked(currentUnlockedBadges())) {
            onSetDialWhiskersEnabled(enabled)
        }
    }

    fun setDialStarlightAuraEnabled(enabled: Boolean) {
        if (!enabled || BadgeUnlocks.isDialStarlightAuraUnlocked(currentUnlockedBadges())) {
            onSetDialStarlightAuraEnabled(enabled)
        }
    }

    fun setDialKittyHaloEnabled(enabled: Boolean) {
        if (!enabled || BadgeUnlocks.isDialKittyHaloUnlocked(currentUnlockedBadges())) {
            onSetDialKittyHaloEnabled(enabled)
        }
    }

    fun setDialPawWatermarkEnabled(enabled: Boolean) {
        if (!enabled || BadgeUnlocks.isDialPawWatermarkUnlocked(currentUnlockedBadges())) {
            onSetDialPawWatermarkEnabled(enabled)
        }
    }

    fun setShowDialTelemetry(enabled: Boolean) = onSetShowDialTelemetry(enabled)

    fun setShowHomeMoodBanner(enabled: Boolean) {
        if (!enabled || BadgeUnlocks.isHomeMoodBannerUnlocked(currentUnlockedBadges())) {
            onSetShowHomeMoodBanner(enabled)
        }
    }

    fun setOnlineChimeEnabled(enabled: Boolean) {
        if (!enabled || BadgeUnlocks.isOnlineChimeUnlocked(currentUnlockedBadges())) {
            onSetOnlineChimeEnabled(enabled)
        }
    }

    fun setShowMewoCounter(enabled: Boolean) = onSetShowMewoCounter(enabled)

    fun setShowMewoCornerButton(enabled: Boolean) = onSetShowMewoCornerButton(enabled)

    fun setCardShapeStyle(style: CardShapeStyle) = onSetCardShapeStyle(style)

    fun setDialScalePreset(preset: DialScalePreset) = onSetDialScalePreset(preset)

    fun setAnimationSpeedMode(mode: AnimationSpeedMode) = onSetAnimationSpeedMode(mode)

    fun setStatusLabelMode(mode: StatusLabelMode) = onSetStatusLabelMode(mode)

    fun setDialCenterGlowEnabled(enabled: Boolean) = onSetDialCenterGlowEnabled(enabled)

    fun setRainbowModeEnabled(enabled: Boolean) = onSetRainbowModeEnabled(enabled)

    fun setAutoPingOnResume(enabled: Boolean) = onSetAutoPingOnResume(enabled)

    fun setLowDataMode(enabled: Boolean) = onSetLowDataMode(enabled)

    fun setShowHomeGradeChip(enabled: Boolean) = onSetShowHomeGradeChip(enabled)

    fun setShowHomeResetButton(enabled: Boolean) = onSetShowHomeResetButton(enabled)

    fun setMewoTapStep(step: Int) = onSetMewoTapStep(if (step in listOf(1, 5, 10)) step else 1)

    fun effectiveUpdateRepo(): String {
        val override = settings.value.updateRepoOverride.trim()
        return if (override.isNotEmpty()) override else defaultUpdateRepo.trim()
    }

    fun setAutoCheckUpdatesEnabled(enabled: Boolean) = onSetAutoCheckUpdatesEnabled(enabled)

    fun setUpdateRepoOverride(rawRepo: String): Boolean {
        val trimmed = rawRepo.trim()
        if (trimmed.isEmpty()) {
            onSetUpdateRepoOverride("")
            _updateCheckState.value = UpdateCheckState.NoRepoConfigured
            return true
        }
        val normalized = AppUpdateParser.normalizeRepo(trimmed) ?: return false
        onSetUpdateRepoOverride(normalized)
        return true
    }

    fun maybeAutoCheckForUpdates() {
        if (didAutoCheckThisSession) return
        if (!settings.value.autoCheckUpdatesEnabled) return
        val repo = effectiveUpdateRepo()
        if (AppUpdateParser.normalizeRepo(repo) == null) return
        didAutoCheckThisSession = true
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_updateCheckState.value is UpdateCheckState.Checking) return
        val repo = effectiveUpdateRepo()
        if (AppUpdateParser.normalizeRepo(repo) == null) {
            if (manual) {
                _updateCheckState.value = UpdateCheckState.NoRepoConfigured
            }
            return
        }
        viewModelScope.launch {
            _updateCheckState.value = UpdateCheckState.Checking
            val result = onCheckForUpdate(repo, currentVersionCode)
            _updateCheckState.value = result
            if (result is UpdateCheckState.UpdateAvailable) {
                val skipped = settings.value.skippedUpdateVersionCode
                if (manual || result.release.versionCode > skipped) {
                    _pendingUpdateDialog.value = result.release
                }
            }
        }
    }

    fun showUpdateDialog(release: AppUpdateRelease) {
        _pendingUpdateDialog.value = release
    }

    fun dismissUpdateDialog() {
        _pendingUpdateDialog.value = null
    }

    fun skipUpdateVersion(versionCode: Int) {
        onSetSkippedUpdateVersionCode(versionCode)
        _pendingUpdateDialog.value = null
    }

    fun applyImportedSettings(imported: AppSettings) = onApplyImportedSettings(imported)

    fun unlockSecret(secret: MewoSecretId): Boolean {
        val alreadyUnlocked = secret.id in settings.value.unlockedSecretIds
        onUnlockSecret(secret.id)
        when (secret) {
            MewoSecretId.CLASSIC_CAT -> _secretCatUnlocked.value = true
            MewoSecretId.DEV_MODE -> _devOptionsUnlocked.value = true
            MewoSecretId.NYAN_BOOST -> if (!alreadyUnlocked) {
                val next = _uiState.value.mewoCount + 77
                _uiState.update { it.copy(mewoCount = next) }
                onSetMewoCount(next)
            }
            MewoSecretId.MATRIX_HACKER -> if (!alreadyUnlocked) {
                applyMatrixHackerPreset()
            }
            MewoSecretId.RAINBOW_CHROMA -> if (!alreadyUnlocked) {
                onSetRainbowModeEnabled(true)
            }
            MewoSecretId.MYSTICAT_SHRINE,
            MewoSecretId.GHOST_MINIMAL -> Unit
        }
        return !alreadyUnlocked
    }

    fun applyMatrixHackerPreset() {
        onSetRainbowModeEnabled(false)
        onSetAccentPreset(AccentColorPreset.EMERALD_GLOW)
        onSetBackgroundStyle(BackgroundStyle.AMOLED_BLACK)
        onSetDialRingStyle(DialRingStyle.HEX_GRID)
        onSetCardShapeStyle(CardShapeStyle.SHARP)
    }

    fun applyGhostMinimalPreset() {
        onSetRainbowModeEnabled(false)
        onSetAccentPreset(AccentColorPreset.PURE_WHITE)
        onSetBackgroundStyle(BackgroundStyle.AMOLED_BLACK)
        onSetDialRingStyle(DialRingStyle.SLIM)
        onSetStatusLabelMode(StatusLabelMode.COMPACT)
        onSetShowMewoCounter(false)
        onSetShowMewoCornerButton(false)
        onSetShowHomeGradeChip(false)
    }

    fun setMewoSoundOnTapEnabled(enabled: Boolean) = onSetMewoSoundOnTapEnabled(enabled)

    fun setRandomMewoVoicesEnabled(enabled: Boolean) {
        if (!enabled || BadgeUnlocks.isRandomCatVoiceUnlocked(currentUnlockedBadges())) {
            onSetRandomMewoVoicesEnabled(enabled)
        }
    }

    fun setPianoVoice(voice: PianoVoice) {
        if (BadgeUnlocks.isPianoVoiceUnlocked(voice, currentUnlockedBadges())) {
            onSetPianoVoice(voice)
        }
    }

    fun recordPianoNotesPlayed(delta: Int = 1) = onRecordPianoNotesPlayed(delta)

    fun setTurboLaserEnabled(enabled: Boolean) {
        if (!enabled || BadgeUnlocks.isTurboLaserUnlocked(currentUnlockedBadges())) {
            onSetTurboLaserEnabled(enabled)
        }
    }

    fun recordLaserScore(score: Int) = onRecordLaserScore(score)

    fun recordJumpScore(score: Int) = onRecordJumpScore(score)

    fun recordFishScore(score: Int) = onRecordFishScore(score)

    fun recordMouseScore(score: Int) = onRecordMouseScore(score)

    fun recordMemoryStreak(streak: Int) = onRecordMemoryStreak(streak)

    fun recordBongoBeats(delta: Int = 1) = onRecordBongoBeats(delta)

    fun runEndpointProbe() {
        if (_isProbingEndpoints.value) return
        onMarkNetworkToolsUsed()
        viewModelScope.launch {
            _isProbingEndpoints.value = true
            try {
                _endpointProbeResults.value = onProbeAllEndpoints()
            } finally {
                _isProbingEndpoints.value = false
            }
        }
    }

    fun runDnsBenchmark() {
        if (_isBenchmarkingDns.value) return
        onMarkNetworkToolsUsed()
        viewModelScope.launch {
            _isBenchmarkingDns.value = true
            try {
                _dnsBenchmarkResults.value = onBenchmarkDnsResolvers()
            } finally {
                _isBenchmarkingDns.value = false
            }
        }
    }

    fun runJitterBurstTest() {
        if (_isRunningJitterBurst.value) return
        onMarkNetworkToolsUsed()
        viewModelScope.launch {
            _isRunningJitterBurst.value = true
            try {
                _jitterBurstReport.value = onRunJitterBurstTest()
            } finally {
                _isRunningJitterBurst.value = false
            }
        }
    }

    fun probeCustomHost(host: String, port: Int) {
        if (_isProbingCustomHost.value || host.isBlank()) return
        onMarkNetworkToolsUsed()
        viewModelScope.launch {
            _isProbingCustomHost.value = true
            try {
                _customHostProbeResult.value = onProbeCustomHost(host, port)
            } finally {
                _isProbingCustomHost.value = false
            }
        }
    }

    fun setPingIntervalSeconds(seconds: Int) {
        onSetPingInterval(seconds)
    }

    fun setPingTimeoutMs(timeoutMs: Int) {
        onSetPingTimeout(timeoutMs)
        onRefreshLive()
    }

    fun setPingTarget(target: PingTarget) {
        onSetPingTarget(target)
        onRefreshLive()
    }

    fun setAllowVpnFallback(enabled: Boolean) {
        onSetAllowVpnFallback(enabled)
        onRefreshLive()
    }

    fun setBackgroundServiceEnabled(enabled: Boolean) {
        onSetBackgroundServiceEnabled(enabled)
    }

    fun unlockSecretCat() {
        _secretCatUnlocked.value = true
        onUnlockSecret(MewoSecretId.CLASSIC_CAT.id)
    }

    fun unlockDevOptions() {
        _devOptionsUnlocked.value = true
        onUnlockSecret(MewoSecretId.DEV_MODE.id)
    }

    fun lockDevOptions() {
        setDevChaosMode(false)
        setDevForcedVisualState(null)
        setDevForceOffline(false)
        setDevFlakyMode(false)
        _devOptionsUnlocked.value = false
    }

    fun setDevForceOffline(enabled: Boolean) {
        onSetDevForceOffline(enabled)
        onRefreshLive()
    }

    fun setDevFlakyMode(enabled: Boolean) {
        onSetDevFlakyMode(enabled)
        onRefreshLive()
    }

    fun clearDevSafeDefaults() {
        setDevChaosMode(false)
        setDevForcedVisualState(null)
        onClearDevSafeDefaults()
        onRefreshLive()
    }

    fun resetSessionStats() = onResetSessionStats()

    fun setDevForcedVisualState(forced: ConnectionVisualState?) {
        _devForcedVisualState.value = forced
        if (forced == null) {
            applyLiveSnapshot(liveSnapshot.value)
        } else {
            applyForcedVisualState(forced)
        }
    }

    private fun applyForcedVisualState(forced: ConnectionVisualState) {
        _uiState.update {
            when (forced) {
                ConnectionVisualState.OFFLINE -> it.copy(
                    visualState = ConnectionVisualState.OFFLINE,
                    outerProgress = 0f,
                    litSegments = emptySet(),
                    instantOff = true,
                    onlinePulseEnabled = false,
                    wifiSpeedMbps = 0,
                    googlePingMs = null
                )
                ConnectionVisualState.CONNECTING -> it.copy(
                    visualState = ConnectionVisualState.CONNECTING,
                    outerProgress = 0.75f,
                    litSegments = setOf(1, 2),
                    instantOff = false,
                    onlinePulseEnabled = false
                )
                ConnectionVisualState.ONLINE -> it.copy(
                    visualState = ConnectionVisualState.ONLINE,
                    outerProgress = 1.0f,
                    litSegments = setOf(1, 2, 3),
                    instantOff = false,
                    onlinePulseEnabled = true,
                    wifiSpeedMbps = 999,
                    googlePingMs = 1L,
                    isServiceStopped = false
                )
                ConnectionVisualState.STOPPED -> it.copy(
                    visualState = ConnectionVisualState.STOPPED,
                    outerProgress = 0f,
                    litSegments = emptySet(),
                    instantOff = true,
                    onlinePulseEnabled = false,
                    wifiSpeedMbps = 0,
                    googlePingMs = null,
                    isServiceStopped = true
                )
            }
        }
    }

    fun setDevChaosMode(enabled: Boolean) {
        devChaosJob?.cancel()
        _devChaosMode.value = enabled
        if (!enabled) return
        devChaosJob = viewModelScope.launch {
            val presets = AccentColorPreset.entries
            var idx = 0
            while (isActive) {
                setAccentPreset(presets[idx % presets.size])
                idx++
                delay(280L)
            }
        }
    }

    fun devUnlockAllBadges() = onDevUnlockAllBadges()

    fun devUnlockEverything() {
        _secretCatUnlocked.value = true
        _devOptionsUnlocked.value = true
        onDevUnlockEverything()
    }

    fun unlockSectorFurryMode() {
        onUnlockSectorFurryMode()
    }

    fun setFurryModeEnabled(enabled: Boolean) {
        onSetFurryModeEnabled(enabled)
    }

    fun applyMaxFloofPreset() {
        onApplyMaxFloofPreset()
    }

    fun devWipeProgress() = onDevWipeProgress()

    fun devSetTreatLevel(level: Int) = onDevSetTreatLevel(level)

    fun devSetMewoCount(count: Int) {
        val safe = count.coerceAtLeast(0)
        _uiState.update { it.copy(mewoCount = safe) }
        onSetMewoCount(safe)
    }

    fun devFactoryReset() {
        setDevChaosMode(false)
        setDevForcedVisualState(null)
        onDevFactoryReset()
    }

    fun pingNow() {
        if (settings.value.serviceStopped) {
            startServiceAndConnect()
        } else {
            onRefreshLive()
        }
    }

    fun startServiceAndConnect() {
        showcaseJob?.cancel()
        _uiState.update {
            it.copy(
                controlMode = ControlMode.LIVE,
                visualState = ConnectionVisualState.CONNECTING,
                outerProgress = 0.75f,
                onlinePulseEnabled = false,
                isServiceStopped = false
            )
        }
        onStartServiceAndConnect()
    }

    fun stopServiceAndClose() {
        showcaseJob?.cancel()
        _uiState.update {
            it.copy(
                controlMode = ControlMode.LIVE,
                visualState = ConnectionVisualState.STOPPED,
                outerProgress = 0f,
                litSegments = emptySet(),
                instantOff = true,
                onlinePulseEnabled = false,
                wifiSpeedMbps = 0,
                googlePingMs = null,
                isServiceStopped = true
            )
        }
        onStopServiceAndClose()
    }

    fun incrementMewoCount() {
        val step = settings.value.mewoTapStep.coerceAtLeast(1)
        val next = _uiState.value.mewoCount + step
        _uiState.update { it.copy(mewoCount = next) }
        onSetMewoCount(next)
    }

    fun resetMewoCount() {
        _uiState.update { it.copy(mewoCount = 0) }
        onSetMewoCount(0)
    }

    fun toggleAutoShowcase() {
        val nextMode = if (_uiState.value.controlMode == ControlMode.AUTO) {
            ControlMode.LIVE
        } else {
            ControlMode.AUTO
        }
        setMode(nextMode)
    }

    fun setMode(newMode: ControlMode) {
        showcaseJob?.cancel()
        _uiState.update { it.copy(controlMode = newMode) }

        if (newMode == ControlMode.AUTO) {
            showcaseJob = viewModelScope.launch {
                runAutoShowcaseLoop()
            }
        } else {
            applyLiveSnapshot(liveSnapshot.value)
            if (!settings.value.serviceStopped) {
                onRefreshLive()
            }
        }
    }

    fun onDialTapped() {
        if (_uiState.value.controlMode == ControlMode.AUTO) {
            setMode(ControlMode.LIVE)
        } else if (settings.value.serviceStopped ||
            _uiState.value.visualState == ConnectionVisualState.STOPPED
        ) {
            startServiceAndConnect()
        } else {
            onRefreshLive()
        }
    }

    private fun applyLiveSnapshot(snapshot: LiveMonitorSnapshot) {
        val forced = _devForcedVisualState.value
        if (forced != null) {
            applyForcedVisualState(forced)
            return
        }
        val targetVisual = if (settings.value.serviceStopped) {
            ConnectionVisualState.STOPPED
        } else {
            snapshot.visualState
        }
        _uiState.update {
            it.copy(
                controlMode = ControlMode.LIVE,
                visualState = targetVisual,
                outerProgress = if (targetVisual == ConnectionVisualState.STOPPED) 0f else snapshot.outerProgress,
                litSegments = if (targetVisual == ConnectionVisualState.STOPPED) emptySet() else snapshot.litSegments,
                instantOff = if (targetVisual == ConnectionVisualState.STOPPED) true else snapshot.instantOff,
                onlinePulseEnabled = if (targetVisual == ConnectionVisualState.ONLINE) {
                    settings.value.dialBreathingEnabled
                } else {
                    false
                },
                wifiSpeedMbps = if (targetVisual == ConnectionVisualState.STOPPED) 0 else snapshot.wifiSpeedMbps,
                googlePingMs = if (targetVisual == ConnectionVisualState.STOPPED) null else snapshot.lastPingLatencyMs,
                isServiceStopped = settings.value.serviceStopped
            )
        }
    }

    private suspend fun runAutoShowcaseLoop() = coroutineScope {
        while (isActive) {
            setOfflineShowcaseVisuals()
            delay(1100L)

            val connectingJob = launch { runConnectingShowcase() }
            delay(3520L)
            connectingJob.cancel()

            runOnlineShowcase()
            delay(2600L)

            val disconnectJob = launch { runDisconnectFlashShowcase() }
            delay(1600L)
            disconnectJob.cancel()
        }
    }

    private fun setOfflineShowcaseVisuals() {
        _uiState.update {
            it.copy(
                visualState = ConnectionVisualState.OFFLINE,
                outerProgress = 0f,
                litSegments = emptySet(),
                instantOff = true,
                onlinePulseEnabled = false,
                wifiSpeedMbps = 0
            )
        }
    }

    private suspend fun runDisconnectFlashShowcase() {
        setOfflineShowcaseVisuals()
        _uiState.update { it.copy(litSegments = setOf(1, 2, 3), instantOff = true) }
        delay(150L)
        _uiState.update { it.copy(litSegments = emptySet(), instantOff = true) }
        delay(150L)
        _uiState.update { it.copy(litSegments = setOf(1, 2, 3), instantOff = true) }
        delay(150L)
        _uiState.update { it.copy(litSegments = emptySet(), instantOff = true) }
    }

    private suspend fun runConnectingShowcase() = coroutineScope {
        _uiState.update {
            it.copy(
                visualState = ConnectionVisualState.CONNECTING,
                outerProgress = 0.75f,
                onlinePulseEnabled = false,
                wifiSpeedMbps = 0
            )
        }

        while (isActive) {
            _uiState.update { it.copy(litSegments = emptySet(), instantOff = true) }
            delay(16L)
            _uiState.update { it.copy(litSegments = setOf(1), instantOff = false) }
            delay(234L)
            _uiState.update { it.copy(litSegments = setOf(1, 2), instantOff = false) }
            delay(250L)
            _uiState.update { it.copy(litSegments = setOf(1, 2, 3), instantOff = false) }
            delay(380L)
        }
    }

    private fun runOnlineShowcase() {
        val showcaseArcs = if (random.nextBoolean()) setOf(1, 2, 3) else setOf(1, 2)
        _uiState.update {
            it.copy(
                visualState = ConnectionVisualState.ONLINE,
                outerProgress = 1.0f,
                litSegments = showcaseArcs,
                instantOff = false,
                onlinePulseEnabled = true,
                wifiSpeedMbps = 0
            )
        }
    }

    override fun onCleared() {
        showcaseJob?.cancel()
        devChaosJob?.cancel()
        super.onCleared()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContext = context.applicationContext
            val repository = ServerMonitorRepository.getInstance(appContext)
            val store = AppSettingsStore.getInstance(appContext)
            return ServerStatusViewModel(
                liveSnapshot = repository.liveState,
                settings = store.settings,
                onRefreshLive = { repository.refreshNow() },
                onSetAccentPreset = { store.setAccentPreset(it) },
                onSetBackgroundStyle = { store.setBackgroundStyle(it) },
                onSetDialRingStyle = { store.setDialRingStyle(it) },
                onSetDialBreathingEnabled = { store.setDialBreathingEnabled(it) },
                onSetHapticsEnabled = { store.setHapticsEnabled(it) },
                onSetKeepScreenOnEnabled = { store.setKeepScreenOnEnabled(it) },
                onSetShowControllerHud = { store.setShowControllerHud(it) },
                onSetControllerPromptMode = { store.setControllerPromptMode(it) },
                onSetCatEarsEnabled = { store.setCatEarsEnabled(it) },
                onSetDialWhiskersEnabled = { store.setDialWhiskersEnabled(it) },
                onSetDialStarlightAuraEnabled = { store.setDialStarlightAuraEnabled(it) },
                onSetDialKittyHaloEnabled = { store.setDialKittyHaloEnabled(it) },
                onSetDialPawWatermarkEnabled = { store.setDialPawWatermarkEnabled(it) },
                onSetShowDialTelemetry = { store.setShowDialTelemetry(it) },
                onSetShowHomeMoodBanner = { store.setShowHomeMoodBanner(it) },
                onSetOnlineChimeEnabled = { store.setOnlineChimeEnabled(it) },
                onSetShowMewoCounter = { store.setShowMewoCounter(it) },
                onSetShowMewoCornerButton = { store.setShowMewoCornerButton(it) },
                onSetCardShapeStyle = { store.setCardShapeStyle(it) },
                onSetDialScalePreset = { store.setDialScalePreset(it) },
                onSetAnimationSpeedMode = { store.setAnimationSpeedMode(it) },
                onSetStatusLabelMode = { store.setStatusLabelMode(it) },
                onSetDialCenterGlowEnabled = { store.setDialCenterGlowEnabled(it) },
                onSetRainbowModeEnabled = { store.setRainbowModeEnabled(it) },
                onSetAutoPingOnResume = { store.setAutoPingOnResume(it) },
                onSetLowDataMode = { store.setLowDataMode(it) },
                onSetShowHomeGradeChip = { store.setShowHomeGradeChip(it) },
                onSetShowHomeResetButton = { store.setShowHomeResetButton(it) },
                onSetMewoTapStep = { store.setMewoTapStep(it) },
                onUnlockSecret = { store.unlockSecret(it) },
                onApplyImportedSettings = { store.applyImportedSettings(it) },
                onSetMewoSoundOnTapEnabled = { store.setMewoSoundOnTapEnabled(it) },
                onSetRandomMewoVoicesEnabled = { store.setRandomMewoVoicesEnabled(it) },
                onSetPingInterval = { store.setPingIntervalSeconds(it) },
                onSetPingTimeout = { store.setPingTimeoutMs(it) },
                onSetPingTarget = { store.setPingTarget(it) },
                onSetAllowVpnFallback = { store.setAllowVpnFallback(it) },
                onSetBackgroundServiceEnabled = { enabled ->
                    store.setBackgroundServiceEnabled(enabled)
                    if (enabled && !store.settings.value.serviceStopped) {
                        ServerMonitorService.start(appContext)
                    } else {
                        ServerMonitorService.stopServiceOnly(appContext)
                    }
                },
                onSetMewoCount = { store.setMewoCount(it) },
                onRecordLaserScore = { store.updateLaserBestScoreIfHigher(it) },
                onRecordJumpScore = { store.updateJumpBestScoreIfHigher(it) },
                onRecordFishScore = { store.updateFishBestScoreIfHigher(it) },
                onRecordMouseScore = { store.updateMouseBestScoreIfHigher(it) },
                onRecordMemoryStreak = { store.updateMemoryBestStreakIfHigher(it) },
                onRecordBongoBeats = { store.incrementBongoBeatsPlayed(it) },
                onMarkNetworkToolsUsed = { store.markNetworkToolsUsed() },
                onSetTurboLaserEnabled = { store.setTurboLaserEnabled(it) },
                onSetPianoVoice = { store.setPianoVoice(it) },
                onRecordPianoNotesPlayed = { store.incrementPianoNotesPlayed(it) },
                onSyncUnlockedBadges = { store.syncUnlockedBadges(it) },
                onStartServiceAndConnect = {
                    store.setServiceStopped(false)
                    store.setBackgroundServiceEnabled(true)
                    repository.startMonitoring()
                    ServerMonitorService.start(appContext)
                },
                onStopServiceAndClose = {
                    com.example.audio.MewoAudioPlayer.stopAll()
                    store.setServiceStopped(true)
                    repository.stopMonitoring(markAsStopped = true)
                    ServerMonitorService.stopAppService(appContext)
                },
                onProbeAllEndpoints = { repository.probeAllEndpoints() },
                onBenchmarkDnsResolvers = { repository.benchmarkDnsResolvers() },
                onRunJitterBurstTest = { repository.runJitterBurstTest() },
                onProbeCustomHost = { host, port -> repository.probeCustomHost(host, port) },
                onFeedTreatBowl = { boost ->
                    com.example.treats.TreatBowlManager.feed(appContext, boost)
                },
                onSyncTreatBowl = {
                    com.example.treats.TreatBowlManager.evaluateAndCatchUp(appContext)
                },
                onUpdateTreatSleepSchedule = { startMinutes, endMinutes ->
                    com.example.treats.TreatBowlManager.updateSleepSchedule(
                        context = appContext,
                        startMinutes = startMinutes,
                        endMinutes = endMinutes
                    )
                },
                onSetDevForceOffline = { store.setDevForceOffline(it) },
                onSetDevFlakyMode = { store.setDevFlakyMode(it) },
                onClearDevSafeDefaults = { store.clearDevOverridesAndRestoreSafeMonitorDefaults() },
                onResetSessionStats = { repository.resetSessionStats() },
                onDevUnlockAllBadges = { store.devUnlockAllBadges() },
                onDevUnlockEverything = { store.devUnlockEverything() },
                onUnlockSectorFurryMode = { store.unlockSectorFurryMode() },
                onSetFurryModeEnabled = { store.setFurryModeEnabled(it) },
                onApplyMaxFloofPreset = { store.applyMaxFloofPreset() },
                onSetAutoCheckUpdatesEnabled = { store.setAutoCheckUpdatesEnabled(it) },
                onSetUpdateRepoOverride = { store.setUpdateRepoOverride(it) },
                onSetSkippedUpdateVersionCode = { store.setSkippedUpdateVersionCode(it) },
                onDevWipeProgress = { store.devWipeBadgesAndScores() },
                onDevSetTreatLevel = { level ->
                    store.setTreatState(
                        happiness = level.coerceIn(0, 100),
                        nextDecayAtMs = System.currentTimeMillis() + 60_000L,
                        lowNotified = level <= 40,
                        emptyNotified = level <= 0
                    )
                },
                onDevFactoryReset = { store.devFactoryResetAll() }
            ) as T
        }
    }
}
