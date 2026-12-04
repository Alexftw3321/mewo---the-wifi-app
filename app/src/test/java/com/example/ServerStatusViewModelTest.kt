package com.example

import com.example.monitor.LiveMonitorSnapshot
import com.example.monitor.WifiSpeedUtils
import com.example.settings.AppSettings
import com.example.ui.ConnectionVisualState
import com.example.ui.ControlMode
import com.example.ui.ServerStatusViewModel
import com.example.ui.theme.AccentColorPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class ServerStatusViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun wifiMbpsMapsToExpectedSignalArcs() {
        assertEquals(setOf(1, 2, 3), WifiSpeedUtils.wifiMbpsToSignalArcs(65))
        assertEquals(setOf(1, 2, 3), WifiSpeedUtils.wifiMbpsToSignalArcs(144))
        assertEquals(setOf(1, 2), WifiSpeedUtils.wifiMbpsToSignalArcs(45))
        assertEquals(setOf(1, 2), WifiSpeedUtils.wifiMbpsToSignalArcs(64))
        assertEquals(setOf(1), WifiSpeedUtils.wifiMbpsToSignalArcs(39))
        assertEquals(setOf(1), WifiSpeedUtils.wifiMbpsToSignalArcs(20))
    }

    @Test
    fun liveModeReflectsBackgroundMonitorSnapshots() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot())
        val settingsFlow = MutableStateFlow(AppSettings())
        var refreshCount = 0
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = { refreshCount++ },
            random = Random(0)
        )
        runCurrent()

        assertEquals(ControlMode.LIVE, viewModel.uiState.value.controlMode)
        assertEquals(ConnectionVisualState.OFFLINE, viewModel.uiState.value.visualState)

        liveFlow.value = LiveMonitorSnapshot(
            visualState = ConnectionVisualState.CONNECTING,
            outerProgress = 0.75f,
            litSegments = setOf(1, 2)
        )
        runCurrent()
        assertEquals(ConnectionVisualState.CONNECTING, viewModel.uiState.value.visualState)
        assertEquals(0.75f, viewModel.uiState.value.outerProgress)

        liveFlow.value = LiveMonitorSnapshot(
            visualState = ConnectionVisualState.ONLINE,
            outerProgress = 1.0f,
            litSegments = WifiSpeedUtils.wifiMbpsToSignalArcs(72),
            onlinePulseEnabled = false,
            wifiSpeedMbps = 72,
            lastPingLatencyMs = 34L
        )
        runCurrent()
        assertEquals(ConnectionVisualState.ONLINE, viewModel.uiState.value.visualState)
        assertEquals(setOf(1, 2, 3), viewModel.uiState.value.litSegments)
        assertEquals(72, viewModel.uiState.value.wifiSpeedMbps)
        assertEquals(34L, viewModel.uiState.value.googlePingMs)

        viewModel.onDialTapped()
        runCurrent()
        assertEquals(1, refreshCount)
    }

    @Test
    fun autoShowcaseTogglesAndCyclesWithoutBreakingLiveState() = runTest {
        val liveFlow = MutableStateFlow(
            LiveMonitorSnapshot(
                visualState = ConnectionVisualState.ONLINE,
                outerProgress = 1.0f,
                litSegments = setOf(1, 2),
                onlinePulseEnabled = false,
                wifiSpeedMbps = 45
            )
        )
        val settingsFlow = MutableStateFlow(AppSettings())
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            random = Random(0)
        )
        runCurrent()

        assertEquals(ControlMode.LIVE, viewModel.uiState.value.controlMode)
        assertEquals(ConnectionVisualState.ONLINE, viewModel.uiState.value.visualState)
        assertEquals(setOf(1, 2), viewModel.uiState.value.litSegments)

        viewModel.toggleAutoShowcase()
        runCurrent()
        assertEquals(ControlMode.AUTO, viewModel.uiState.value.controlMode)
        assertEquals(ConnectionVisualState.OFFLINE, viewModel.uiState.value.visualState)

        advanceTimeBy(1100L)
        runCurrent()
        assertEquals(ConnectionVisualState.CONNECTING, viewModel.uiState.value.visualState)

        advanceTimeBy(3520L)
        runCurrent()
        assertEquals(ConnectionVisualState.ONLINE, viewModel.uiState.value.visualState)
        assertTrue(viewModel.uiState.value.onlinePulseEnabled)

        viewModel.toggleAutoShowcase()
        runCurrent()
        assertEquals(ControlMode.LIVE, viewModel.uiState.value.controlMode)
        assertEquals(ConnectionVisualState.ONLINE, viewModel.uiState.value.visualState)
        assertEquals(45, viewModel.uiState.value.wifiSpeedMbps)
    }

    @Test
    fun settingsNavigationAndAccentUpdatesWork() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot())
        val settingsFlow = MutableStateFlow(AppSettings())
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onSetAccentPreset = { preset ->
                settingsFlow.value = settingsFlow.value.copy(accentPreset = preset)
            },
            onSetBackgroundStyle = { style ->
                settingsFlow.value = settingsFlow.value.copy(backgroundStyle = style)
            },
            onSetDialRingStyle = { style ->
                settingsFlow.value = settingsFlow.value.copy(dialRingStyle = style)
            }
        )
        runCurrent()

        assertFalse(viewModel.showSettings.value)
        viewModel.openSettings()
        assertTrue(viewModel.showSettings.value)

        viewModel.setAccentPreset(AccentColorPreset.SOFT_MINT)
        assertEquals(AccentColorPreset.SOFT_MINT, viewModel.settings.value.accentPreset)

        viewModel.setBackgroundStyle(com.example.ui.theme.BackgroundStyle.TINTED_DARK)
        assertEquals(
            com.example.ui.theme.BackgroundStyle.TINTED_DARK,
            viewModel.settings.value.backgroundStyle
        )

        viewModel.setDialRingStyle(com.example.ui.theme.DialRingStyle.SOFT_HALO)
        runCurrent()
        assertEquals(
            com.example.ui.theme.DialRingStyle.SOFT_HALO,
            viewModel.uiState.value.dialRingStyle
        )

        viewModel.closeSettings()
        assertFalse(viewModel.showSettings.value)
    }

    @Test
    fun mewoCounterIncrementsAndResets() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot())
        val settingsFlow = MutableStateFlow(AppSettings(mewoCount = 2))
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onSetMewoCount = { count ->
                settingsFlow.value = settingsFlow.value.copy(mewoCount = count)
            }
        )
        runCurrent()

        assertEquals(2, viewModel.uiState.value.mewoCount)

        viewModel.incrementMewoCount()
        runCurrent()
        assertEquals(3, viewModel.uiState.value.mewoCount)
        assertEquals(3, viewModel.settings.value.mewoCount)

        viewModel.resetMewoCount()
        runCurrent()
        assertEquals(0, viewModel.uiState.value.mewoCount)
        assertEquals(0, viewModel.settings.value.mewoCount)
    }

    @Test
    fun stopShowsServiceStoppedAndTapStartsServiceAndConnects() = runTest {
        val liveFlow = MutableStateFlow(
            LiveMonitorSnapshot(
                visualState = ConnectionVisualState.ONLINE,
                outerProgress = 1.0f,
                litSegments = setOf(1, 2, 3),
                wifiSpeedMbps = 80
            )
        )
        val settingsFlow = MutableStateFlow(AppSettings(serviceStopped = false))
        var startCalls = 0
        var stopCalls = 0
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onStartServiceAndConnect = {
                startCalls++
                settingsFlow.value = settingsFlow.value.copy(serviceStopped = false)
                liveFlow.value = LiveMonitorSnapshot(
                    visualState = ConnectionVisualState.CONNECTING,
                    outerProgress = 0.75f,
                    litSegments = setOf(1)
                )
            },
            onStopServiceAndClose = {
                stopCalls++
                settingsFlow.value = settingsFlow.value.copy(serviceStopped = true)
                liveFlow.value = LiveMonitorSnapshot(
                    visualState = ConnectionVisualState.STOPPED,
                    outerProgress = 0f,
                    litSegments = emptySet(),
                    instantOff = true
                )
            }
        )
        runCurrent()
        assertEquals(ConnectionVisualState.ONLINE, viewModel.uiState.value.visualState)
        assertFalse(viewModel.uiState.value.isServiceStopped)

        viewModel.stopServiceAndClose()
        runCurrent()
        assertEquals(1, stopCalls)
        assertTrue(viewModel.settings.value.serviceStopped)
        assertTrue(viewModel.uiState.value.isServiceStopped)
        assertEquals(ConnectionVisualState.STOPPED, viewModel.uiState.value.visualState)

        viewModel.onDialTapped()
        runCurrent()
        assertEquals(1, startCalls)
        assertFalse(viewModel.settings.value.serviceStopped)
        assertFalse(viewModel.uiState.value.isServiceStopped)
        assertEquals(ConnectionVisualState.CONNECTING, viewModel.uiState.value.visualState)

        // Turning off Wi-Fi while service is running still transitions to OFFLINE
        liveFlow.value = LiveMonitorSnapshot(
            visualState = ConnectionVisualState.OFFLINE,
            outerProgress = 0f,
            litSegments = emptySet(),
            instantOff = true
        )
        runCurrent()
        assertEquals(ConnectionVisualState.OFFLINE, viewModel.uiState.value.visualState)
    }

    @Test
    fun secretCatUnlockResetsOnReopen() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot())
        val settingsFlow = MutableStateFlow(AppSettings())
        val firstSession = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {}
        )
        runCurrent()

        assertFalse(firstSession.secretCatUnlocked.value)
        firstSession.unlockSecretCat()
        runCurrent()
        assertTrue(firstSession.secretCatUnlocked.value)

        // Simulates reopening the app
        val reopenedSession = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {}
        )
        runCurrent()
        assertFalse(reopenedSession.secretCatUnlocked.value)
    }

    @Test
    fun accentColorsFollowRainbowOrderWithApricotMist() {
        assertEquals(
            listOf(
                AccentColorPreset.SOFT_ROSE,
                AccentColorPreset.APRICOT_MIST,
                AccentColorPreset.WARM_CREAM,
                AccentColorPreset.SOFT_MINT,
                AccentColorPreset.ICE_BLUE,
                AccentColorPreset.LAVENDER,
                AccentColorPreset.PURE_WHITE
            ),
            AccentColorPreset.entries
        )
        assertEquals("Apricot Mist", AccentColorPreset.APRICOT_MIST.displayName)
    }

    @Test
    fun connectionQualityEvaluatorGradesOnlineOfflineAndStopped() {
        val stopped = com.example.ui.settings.ConnectionQualityEvaluator.evaluate(
            LiveMonitorSnapshot(visualState = ConnectionVisualState.STOPPED)
        )
        assertEquals("--", stopped.grade)

        val offline = com.example.ui.settings.ConnectionQualityEvaluator.evaluate(
            LiveMonitorSnapshot(visualState = ConnectionVisualState.OFFLINE)
        )
        assertEquals("D", offline.grade)

        val crispOnline = com.example.ui.settings.ConnectionQualityEvaluator.evaluate(
            LiveMonitorSnapshot(
                visualState = ConnectionVisualState.ONLINE,
                wifiSpeedMbps = 120,
                lastPingLatencyMs = 18L,
                recentPingHistory = listOf(18L, 20L, 19L),
                totalPingsSent = 10,
                successfulPings = 10
            )
        )
        assertEquals("A+", crispOnline.grade)

        val sluggishOnline = com.example.ui.settings.ConnectionQualityEvaluator.evaluate(
            LiveMonitorSnapshot(
                visualState = ConnectionVisualState.ONLINE,
                wifiSpeedMbps = 12,
                lastPingLatencyMs = 220L,
                recentPingHistory = listOf(140L, 240L, 170L),
                totalPingsSent = 10,
                successfulPings = 7
            )
        )
        assertEquals("C-", sluggishOnline.grade)
    }

    @Test
    fun mewoTapSoundLaserScoreAndDnsBenchmarkUpdateState() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot())
        val settingsFlow = MutableStateFlow(AppSettings())
        val dnsMock = listOf(
            com.example.monitor.DnsResolverResult("Google DNS", "8.8.8.8", 22L),
            com.example.monitor.DnsResolverResult("Cloudflare DNS", "1.1.1.1", 15L)
        )
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onSetMewoSoundOnTapEnabled = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(mewoSoundOnTapEnabled = enabled)
            },
            onRecordLaserScore = { score ->
                if (score > settingsFlow.value.laserBestScore) {
                    settingsFlow.value = settingsFlow.value.copy(laserBestScore = score)
                }
            },
            onBenchmarkDnsResolvers = { dnsMock }
        )
        runCurrent()

        assertFalse(viewModel.uiState.value.mewoSoundOnTapEnabled)
        viewModel.setMewoSoundOnTapEnabled(true)
        runCurrent()
        assertTrue(viewModel.uiState.value.mewoSoundOnTapEnabled)

        viewModel.recordLaserScore(14)
        viewModel.recordLaserScore(9)
        assertEquals(14, viewModel.settings.value.laserBestScore)

        viewModel.runDnsBenchmark()
        runCurrent()
        assertEquals(dnsMock, viewModel.dnsBenchmarkResults.value)
        assertFalse(viewModel.isBenchmarkingDns.value)
    }

    @Test
    fun badgeUnlocksGateOptionsAndLatchPermanently() {
        val baseline = AppSettings(
            mewoCount = 0,
            treatHappiness = 50,
            laserBestScore = 0,
            pianoNotesPlayed = 0
        )
        val emptyUnlocked = com.example.badges.BadgeUnlocks.effectiveUnlockedBadgeIds(
            settings = baseline,
            peakWifiMbps = 30,
            isNightNow = false
        )
        assertTrue(emptyUnlocked.isEmpty())
        assertTrue(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.CLASSIC,
                emptyUnlocked
            )
        )
        assertFalse(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.ORBIT_DOTS,
                emptyUnlocked
            )
        )
        assertFalse(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.DOUBLE_PULSE,
                emptyUnlocked
            )
        )
        assertFalse(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.PAW_CROWN,
                emptyUnlocked
            )
        )
        assertFalse(com.example.badges.BadgeUnlocks.isDialWhiskersUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isDialStarlightAuraUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isDialKittyHaloUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isRandomCatVoiceUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isOnlineChimeUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isHomeMoodBannerUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isBongoDiscoUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isTurboLaserUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isPianoWaltzUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isPianoNyanUnlocked(emptyUnlocked))
        assertFalse(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.COSMIC_NEBULA,
                emptyUnlocked
            )
        )
        assertFalse(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.HEARTBEAT_RING,
                emptyUnlocked
            )
        )
        assertTrue(
            com.example.badges.BadgeUnlocks.isPianoVoiceUnlocked(
                com.example.badges.PianoVoice.BELL_CHIME,
                emptyUnlocked
            )
        )
        assertFalse(
            com.example.badges.BadgeUnlocks.isPianoVoiceUnlocked(
                com.example.badges.PianoVoice.PURR_ORGAN,
                emptyUnlocked
            )
        )
        assertFalse(
            com.example.badges.BadgeUnlocks.isPianoVoiceUnlocked(
                com.example.badges.PianoVoice.CHIP_ARCADE,
                emptyUnlocked
            )
        )
        assertFalse(
            com.example.badges.BadgeUnlocks.isPianoVoiceUnlocked(
                com.example.badges.PianoVoice.MEOW_SYNTH,
                emptyUnlocked
            )
        )

        // Earning milestones unlocks corresponding rewards, and persisted badges latch permanently
        val progressed = AppSettings(
            mewoCount = 100,
            treatHappiness = 25, // dropped below 90 after previously earning FULL_TUMMY
            laserBestScore = 15,
            pianoNotesPlayed = 15,
            jumpBestScore = 10,
            memoryBestStreak = 5,
            bongoBeatsPlayed = 25,
            networkToolsUsed = true,
            unlockedBadgeIds = setOf(com.example.badges.MewoBadgeId.FULL_TUMMY.id)
        )
        val fullUnlocked = com.example.badges.BadgeUnlocks.effectiveUnlockedBadgeIds(
            settings = progressed,
            peakWifiMbps = 80,
            isNightNow = true
        )
        assertEquals(12, com.example.badges.MewoBadgeId.entries.size)
        assertEquals(com.example.badges.MewoBadgeId.entries.size, fullUnlocked.size)
        assertTrue(com.example.badges.BadgeUnlocks.isRandomCatVoiceUnlocked(fullUnlocked))
        assertTrue(com.example.badges.BadgeUnlocks.isPianoWaltzUnlocked(fullUnlocked))
        assertTrue(com.example.badges.BadgeUnlocks.isPianoNyanUnlocked(fullUnlocked))
        assertTrue(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.PAW_CROWN,
                fullUnlocked
            )
        )
        assertTrue(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.COSMIC_NEBULA,
                fullUnlocked
            )
        )
        assertTrue(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.HEARTBEAT_RING,
                fullUnlocked
            )
        )
        assertTrue(com.example.badges.BadgeUnlocks.isTurboLaserUnlocked(fullUnlocked))
        assertTrue(com.example.badges.BadgeUnlocks.isDialKittyHaloUnlocked(fullUnlocked))
        assertTrue(com.example.badges.BadgeUnlocks.isOnlineChimeUnlocked(fullUnlocked))
        assertTrue(com.example.badges.BadgeUnlocks.isHomeMoodBannerUnlocked(fullUnlocked))
        assertTrue(com.example.badges.BadgeUnlocks.isBongoDiscoUnlocked(fullUnlocked))
        assertTrue(
            com.example.badges.BadgeUnlocks.isPianoVoiceUnlocked(
                com.example.badges.PianoVoice.PURR_ORGAN,
                fullUnlocked
            )
        )
        assertTrue(
            com.example.badges.BadgeUnlocks.isPianoVoiceUnlocked(
                com.example.badges.PianoVoice.CHIP_ARCADE,
                fullUnlocked
            )
        )
        assertTrue(
            com.example.badges.BadgeUnlocks.isPianoVoiceUnlocked(
                com.example.badges.PianoVoice.MEOW_SYNTH,
                fullUnlocked
            )
        )
        assertTrue(com.example.badges.BadgeUnlocks.isDialWhiskersUnlocked(fullUnlocked))
        assertTrue(com.example.badges.BadgeUnlocks.isDialStarlightAuraUnlocked(fullUnlocked))
    }

    @Test
    fun viewModelBlocksLockedOptionsUntilBadgesAreUnlocked() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot())
        val settingsFlow = MutableStateFlow(AppSettings())
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onSetDialRingStyle = { style ->
                settingsFlow.value = settingsFlow.value.copy(dialRingStyle = style)
            },
            onSetDialWhiskersEnabled = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(dialWhiskersEnabled = enabled)
            },
            onSetDialKittyHaloEnabled = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(dialKittyHaloEnabled = enabled)
            },
            onSetShowHomeMoodBanner = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(showHomeMoodBanner = enabled)
            },
            onSetOnlineChimeEnabled = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(onlineChimeEnabled = enabled)
            },
            onSetPianoVoice = { voice ->
                settingsFlow.value = settingsFlow.value.copy(pianoVoice = voice)
            },
            onSetTurboLaserEnabled = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(turboLaserEnabled = enabled)
            }
        )
        runCurrent()

        // Attempt to enable locked options while badges are not earned
        viewModel.setDialRingStyle(com.example.ui.theme.DialRingStyle.PAW_CROWN)
        viewModel.setDialWhiskersEnabled(true)
        viewModel.setDialKittyHaloEnabled(true)
        viewModel.setShowHomeMoodBanner(true)
        viewModel.setOnlineChimeEnabled(true)
        viewModel.setPianoVoice(com.example.badges.PianoVoice.PURR_ORGAN)
        viewModel.setTurboLaserEnabled(true)
        runCurrent()

        assertEquals(com.example.ui.theme.DialRingStyle.CLASSIC, viewModel.settings.value.dialRingStyle)
        assertFalse(viewModel.settings.value.dialWhiskersEnabled)
        assertFalse(viewModel.settings.value.dialKittyHaloEnabled)
        assertFalse(viewModel.settings.value.showHomeMoodBanner)
        assertFalse(viewModel.settings.value.onlineChimeEnabled)
        assertEquals(com.example.badges.PianoVoice.BELL_CHIME, viewModel.settings.value.pianoVoice)
        assertFalse(viewModel.settings.value.turboLaserEnabled)

        // Earn required badges & milestones
        settingsFlow.value = settingsFlow.value.copy(
            mewoCount = 100,
            laserBestScore = 15,
            pianoNotesPlayed = 15,
            jumpBestScore = 12,
            bongoBeatsPlayed = 30,
            networkToolsUsed = true,
            unlockedBadgeIds = setOf(com.example.badges.MewoBadgeId.NIGHT_OWL.id)
        )
        runCurrent()

        viewModel.setDialRingStyle(com.example.ui.theme.DialRingStyle.PAW_CROWN)
        viewModel.setDialWhiskersEnabled(true)
        viewModel.setDialKittyHaloEnabled(true)
        viewModel.setShowHomeMoodBanner(true)
        viewModel.setOnlineChimeEnabled(true)
        viewModel.setPianoVoice(com.example.badges.PianoVoice.PURR_ORGAN)
        viewModel.setTurboLaserEnabled(true)
        runCurrent()

        assertEquals(com.example.ui.theme.DialRingStyle.PAW_CROWN, viewModel.settings.value.dialRingStyle)
        assertTrue(viewModel.uiState.value.dialWhiskersEnabled)
        assertTrue(viewModel.uiState.value.dialKittyHaloEnabled)
        assertTrue(viewModel.uiState.value.showHomeMoodBanner)
        assertTrue(viewModel.uiState.value.onlineChimeEnabled)
        assertEquals(com.example.badges.PianoVoice.PURR_ORGAN, viewModel.settings.value.pianoVoice)
        assertTrue(viewModel.settings.value.turboLaserEnabled)
    }

    @Test
    fun jitterBurstCustomHostProbeAndNewGameMilestonesUpdateState() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot())
        val settingsFlow = MutableStateFlow(AppSettings())
        val mockBurst = com.example.monitor.JitterBurstReport(
            samplesMs = listOf(12L, 14L, 13L, 15L, 16L),
            minMs = 12L,
            avgMs = 14L,
            maxMs = 16L,
            jitterMs = 1L,
            lossPercent = 0,
            targetLabel = "Google 204"
        )
        val mockHostProbe = com.example.monitor.CustomHostProbeResult(
            host = "cloudflare.com",
            port = 443,
            resolvedIp = "104.16.132.229",
            dnsMs = 6L,
            tcpConnectMs = 11L,
            ok = true
        )
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onSetShowDialTelemetry = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(showDialTelemetry = enabled)
            },
            onRecordJumpScore = { s ->
                if (s > settingsFlow.value.jumpBestScore) {
                    settingsFlow.value = settingsFlow.value.copy(jumpBestScore = s)
                }
            },
            onRecordMemoryStreak = { s ->
                if (s > settingsFlow.value.memoryBestStreak) {
                    settingsFlow.value = settingsFlow.value.copy(memoryBestStreak = s)
                }
            },
            onRecordBongoBeats = { d ->
                settingsFlow.value = settingsFlow.value.copy(bongoBeatsPlayed = settingsFlow.value.bongoBeatsPlayed + d)
            },
            onMarkNetworkToolsUsed = {
                settingsFlow.value = settingsFlow.value.copy(networkToolsUsed = true)
            },
            onRunJitterBurstTest = { mockBurst },
            onProbeCustomHost = { _, _ -> mockHostProbe }
        )
        runCurrent()

        viewModel.setShowDialTelemetry(true)
        viewModel.recordJumpScore(14)
        viewModel.recordMemoryStreak(7)
        viewModel.recordBongoBeats(5)
        viewModel.runJitterBurstTest()
        viewModel.probeCustomHost("cloudflare.com", 443)
        runCurrent()

        assertTrue(viewModel.uiState.value.showDialTelemetry)
        assertEquals(14, viewModel.settings.value.jumpBestScore)
        assertEquals(7, viewModel.settings.value.memoryBestStreak)
        assertEquals(5, viewModel.settings.value.bongoBeatsPlayed)
        assertTrue(viewModel.settings.value.networkToolsUsed)
        assertEquals(mockBurst, viewModel.jitterBurstReport.value)
        assertEquals(mockHostProbe, viewModel.customHostProbeResult.value)
        assertFalse(viewModel.isRunningJitterBurst.value)
        assertFalse(viewModel.isProbingCustomHost.value)
    }

    @Test
    fun stoppedStateOverridesUiStateEvenAfterSettingChanges() = runTest {
        val liveFlow = MutableStateFlow(
            LiveMonitorSnapshot(
                visualState = ConnectionVisualState.ONLINE,
                outerProgress = 1.0f,
                litSegments = setOf(1, 2, 3),
                wifiSpeedMbps = 85,
                lastPingLatencyMs = 19L
            )
        )
        val settingsFlow = MutableStateFlow(AppSettings(serviceStopped = false, dialBreathingEnabled = true))
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onStopServiceAndClose = {
                settingsFlow.value = settingsFlow.value.copy(serviceStopped = true)
            }
        )
        runCurrent()
        assertEquals(ConnectionVisualState.ONLINE, viewModel.uiState.value.visualState)
        assertTrue(viewModel.uiState.value.onlinePulseEnabled)

        viewModel.stopServiceAndClose()
        runCurrent()
        assertEquals(ConnectionVisualState.STOPPED, viewModel.uiState.value.visualState)
        assertTrue(viewModel.uiState.value.isServiceStopped)
        assertFalse(viewModel.uiState.value.onlinePulseEnabled)
    }
}
