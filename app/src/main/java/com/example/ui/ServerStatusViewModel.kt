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
import com.example.settings.PingTarget
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.BackgroundStyle
import com.example.ui.theme.DialRingStyle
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
    private val onSetCatEarsEnabled: (Boolean) -> Unit = {},
    private val onSetDialWhiskersEnabled: (Boolean) -> Unit = {},
    private val onSetDialStarlightAuraEnabled: (Boolean) -> Unit = {},
    private val onSetDialKittyHaloEnabled: (Boolean) -> Unit = {},
    private val onSetShowDialTelemetry: (Boolean) -> Unit = {},
    private val onSetShowHomeMoodBanner: (Boolean) -> Unit = {},
    private val onSetOnlineChimeEnabled: (Boolean) -> Unit = {},
    private val onSetShowMewoCounter: (Boolean) -> Unit = {},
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
            showDialTelemetry = settings.value.showDialTelemetry,
            showHomeMoodBanner = settings.value.showHomeMoodBanner,
            onlineChimeEnabled = settings.value.onlineChimeEnabled,
            treatHappiness = settings.value.treatHappiness,
            showMewoCounter = settings.value.showMewoCounter,
            mewoSoundOnTapEnabled = settings.value.mewoSoundOnTapEnabled,
            randomMewoVoicesEnabled = settings.value.randomMewoVoicesEnabled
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

    private var showcaseJob: Job? = null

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
                    val updatedVisual = if (appSettings.serviceStopped &&
                        current.controlMode == ControlMode.LIVE
                    ) {
                        ConnectionVisualState.STOPPED
                    } else {
                        current.visualState
                    }
                    val updatedPulse = when {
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
                        showDialTelemetry = appSettings.showDialTelemetry,
                        showHomeMoodBanner = appSettings.showHomeMoodBanner &&
                            BadgeUnlocks.isHomeMoodBannerUnlocked(effectiveUnlocked),
                        onlineChimeEnabled = appSettings.onlineChimeEnabled &&
                            BadgeUnlocks.isOnlineChimeUnlocked(effectiveUnlocked),
                        treatHappiness = appSettings.treatHappiness,
                        showMewoCounter = appSettings.showMewoCounter,
                        mewoSoundOnTapEnabled = appSettings.mewoSoundOnTapEnabled,
                        randomMewoVoicesEnabled = appSettings.randomMewoVoicesEnabled &&
                            BadgeUnlocks.isRandomCatVoiceUnlocked(effectiveUnlocked),
                        onlinePulseEnabled = updatedPulse,
                        visualState = updatedVisual
                    )
                }
            }
        }
    }

    fun openSettings(tabIndex: Int = 0) {
        _requestedSettingsTab.value = tabIndex.coerceIn(0, 3)
        _showSettings.value = true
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
        val next = _uiState.value.mewoCount + 1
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
                onSetCatEarsEnabled = { store.setCatEarsEnabled(it) },
                onSetDialWhiskersEnabled = { store.setDialWhiskersEnabled(it) },
                onSetDialStarlightAuraEnabled = { store.setDialStarlightAuraEnabled(it) },
                onSetDialKittyHaloEnabled = { store.setDialKittyHaloEnabled(it) },
                onSetShowDialTelemetry = { store.setShowDialTelemetry(it) },
                onSetShowHomeMoodBanner = { store.setShowHomeMoodBanner(it) },
                onSetOnlineChimeEnabled = { store.setOnlineChimeEnabled(it) },
                onSetShowMewoCounter = { store.setShowMewoCounter(it) },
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
                }
            ) as T
        }
    }
}
