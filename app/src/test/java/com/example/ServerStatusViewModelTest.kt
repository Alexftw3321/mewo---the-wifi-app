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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
                AccentColorPreset.SAKURA_CORAL,
                AccentColorPreset.BERRY_BLUSH,
                AccentColorPreset.PEACH_SORBET,
                AccentColorPreset.APRICOT_MIST,
                AccentColorPreset.HONEY_BUTTER,
                AccentColorPreset.SUNSET_GOLD,
                AccentColorPreset.WARM_CREAM,
                AccentColorPreset.CITRUS_LIME,
                AccentColorPreset.SOFT_MINT,
                AccentColorPreset.EMERALD_GLOW,
                AccentColorPreset.MATCHA_SAGE,
                AccentColorPreset.SEAFOAM_MIST,
                AccentColorPreset.ELECTRIC_CYAN,
                AccentColorPreset.OCEAN_SKY,
                AccentColorPreset.ICE_BLUE,
                AccentColorPreset.PASTEL_BLUE,
                AccentColorPreset.PERIWINKLE,
                AccentColorPreset.NEBULA_VIOLET,
                AccentColorPreset.LAVENDER,
                AccentColorPreset.LILAC_MAUVE,
                AccentColorPreset.PURE_WHITE
            ),
            AccentColorPreset.entries
        )
        assertEquals("Apricot Mist", AccentColorPreset.APRICOT_MIST.displayName)
        assertEquals("Bluebell", AccentColorPreset.PASTEL_BLUE.displayName)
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
        assertFalse(com.example.badges.BadgeUnlocks.isDialPawWatermarkUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isRandomCatVoiceUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isOnlineChimeUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isHomeMoodBannerUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isBongoDiscoUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isTurboLaserUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isPianoWaltzUnlocked(emptyUnlocked))
        assertFalse(com.example.badges.BadgeUnlocks.isPianoNyanUnlocked(emptyUnlocked))
        assertTrue(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.CAT_PAW_TICKS,
                emptyUnlocked
            )
        )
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
        assertFalse(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.AURORA_DOUBLE,
                emptyUnlocked
            )
        )
        assertFalse(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.NEKO_CONSTELLATION,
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
            accentPreset = AccentColorPreset.SAKURA_CORAL,
            mewoCount = 100,
            treatHappiness = 25, // dropped below 90 after previously earning FULL_TUMMY
            laserBestScore = 15,
            pianoNotesPlayed = 15,
            jumpBestScore = 10,
            fishBestScore = 12,
            mouseBestScore = 15,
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
        assertEquals(15, com.example.badges.MewoBadgeId.entries.size)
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
        assertTrue(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.AURORA_DOUBLE,
                fullUnlocked
            )
        )
        assertTrue(
            com.example.badges.BadgeUnlocks.isDialStyleUnlocked(
                com.example.ui.theme.DialRingStyle.NEKO_CONSTELLATION,
                fullUnlocked
            )
        )
        assertTrue(com.example.badges.BadgeUnlocks.isDialPawWatermarkUnlocked(fullUnlocked))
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
            onSetDialPawWatermarkEnabled = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(dialPawWatermarkEnabled = enabled)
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
        viewModel.setDialRingStyle(com.example.ui.theme.DialRingStyle.AURORA_DOUBLE)
        viewModel.setDialWhiskersEnabled(true)
        viewModel.setDialKittyHaloEnabled(true)
        viewModel.setDialPawWatermarkEnabled(true)
        viewModel.setShowHomeMoodBanner(true)
        viewModel.setOnlineChimeEnabled(true)
        viewModel.setPianoVoice(com.example.badges.PianoVoice.PURR_ORGAN)
        viewModel.setTurboLaserEnabled(true)
        runCurrent()

        assertEquals(com.example.ui.theme.DialRingStyle.CLASSIC, viewModel.settings.value.dialRingStyle)
        assertFalse(viewModel.settings.value.dialWhiskersEnabled)
        assertFalse(viewModel.settings.value.dialKittyHaloEnabled)
        assertFalse(viewModel.settings.value.dialPawWatermarkEnabled)
        assertFalse(viewModel.settings.value.showHomeMoodBanner)
        assertFalse(viewModel.settings.value.onlineChimeEnabled)
        assertEquals(com.example.badges.PianoVoice.BELL_CHIME, viewModel.settings.value.pianoVoice)
        assertFalse(viewModel.settings.value.turboLaserEnabled)

        // Earn required badges & milestones
        settingsFlow.value = settingsFlow.value.copy(
            accentPreset = AccentColorPreset.SAKURA_CORAL,
            mewoCount = 100,
            laserBestScore = 15,
            pianoNotesPlayed = 15,
            jumpBestScore = 12,
            fishBestScore = 12,
            bongoBeatsPlayed = 30,
            networkToolsUsed = true,
            unlockedBadgeIds = setOf(com.example.badges.MewoBadgeId.NIGHT_OWL.id)
        )
        runCurrent()

        viewModel.setDialRingStyle(com.example.ui.theme.DialRingStyle.AURORA_DOUBLE)
        viewModel.setDialWhiskersEnabled(true)
        viewModel.setDialKittyHaloEnabled(true)
        viewModel.setDialPawWatermarkEnabled(true)
        viewModel.setShowHomeMoodBanner(true)
        viewModel.setOnlineChimeEnabled(true)
        viewModel.setPianoVoice(com.example.badges.PianoVoice.PURR_ORGAN)
        viewModel.setTurboLaserEnabled(true)
        runCurrent()

        assertEquals(com.example.ui.theme.DialRingStyle.AURORA_DOUBLE, viewModel.settings.value.dialRingStyle)
        assertTrue(viewModel.uiState.value.dialWhiskersEnabled)
        assertTrue(viewModel.uiState.value.dialKittyHaloEnabled)
        assertTrue(viewModel.uiState.value.dialPawWatermarkEnabled)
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

    @Test
    fun moreColorsSelectionAndFishScoreUnlockBadgesAndOptions() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot())
        val settingsFlow = MutableStateFlow(AppSettings())
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onSetAccentPreset = { preset ->
                val updated = settingsFlow.value.copy(accentPreset = preset)
                val unlocked = com.example.badges.BadgeUnlocks.effectiveUnlockedBadgeIds(updated, 0)
                settingsFlow.value = updated.copy(
                    unlockedBadgeIds = updated.unlockedBadgeIds + unlocked
                )
            },
            onSetDialRingStyle = { style ->
                settingsFlow.value = settingsFlow.value.copy(dialRingStyle = style)
            },
            onSetDialPawWatermarkEnabled = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(dialPawWatermarkEnabled = enabled)
            },
            onRecordFishScore = { score ->
                if (score > settingsFlow.value.fishBestScore) {
                    val updated = settingsFlow.value.copy(fishBestScore = score)
                    val unlocked = com.example.badges.BadgeUnlocks.effectiveUnlockedBadgeIds(updated, 0)
                    settingsFlow.value = updated.copy(
                        unlockedBadgeIds = updated.unlockedBadgeIds + unlocked
                    )
                }
            }
        )
        runCurrent()

        // Selecting a More Color unlocks COLOR_COLLECTOR and Dial Paw Emblem
        viewModel.setAccentPreset(AccentColorPreset.PERIWINKLE)
        runCurrent()
        assertTrue(com.example.badges.MewoBadgeId.COLOR_COLLECTOR.id in viewModel.settings.value.unlockedBadgeIds)

        viewModel.setDialPawWatermarkEnabled(true)
        runCurrent()
        assertTrue(viewModel.uiState.value.dialPawWatermarkEnabled)

        // Scoring >= 12 in Fish Pond unlocks FISH_ANGLER and Aurora Prism dial ring
        viewModel.recordFishScore(15)
        runCurrent()
        assertEquals(15, viewModel.settings.value.fishBestScore)
        assertTrue(com.example.badges.MewoBadgeId.FISH_ANGLER.id in viewModel.settings.value.unlockedBadgeIds)

        viewModel.setDialRingStyle(com.example.ui.theme.DialRingStyle.AURORA_DOUBLE)
        runCurrent()
        assertEquals(com.example.ui.theme.DialRingStyle.AURORA_DOUBLE, viewModel.uiState.value.dialRingStyle)
    }

    @Test
    fun mousePopScoreAndCatTranslatorWorkAsExpected() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot())
        val settingsFlow = MutableStateFlow(AppSettings())
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onSetDialRingStyle = { style ->
                settingsFlow.value = settingsFlow.value.copy(dialRingStyle = style)
            },
            onRecordMouseScore = { score ->
                if (score > settingsFlow.value.mouseBestScore) {
                    val updated = settingsFlow.value.copy(mouseBestScore = score)
                    val unlocked = com.example.badges.BadgeUnlocks.effectiveUnlockedBadgeIds(updated, 0)
                    settingsFlow.value = updated.copy(
                        unlockedBadgeIds = updated.unlockedBadgeIds + unlocked
                    )
                }
            }
        )
        runCurrent()

        viewModel.setDialRingStyle(com.example.ui.theme.DialRingStyle.NEKO_CONSTELLATION)
        runCurrent()
        assertEquals(com.example.ui.theme.DialRingStyle.CLASSIC, viewModel.settings.value.dialRingStyle)

        viewModel.recordMouseScore(16)
        runCurrent()
        assertEquals(16, viewModel.settings.value.mouseBestScore)
        assertTrue(com.example.badges.MewoBadgeId.MOUSE_HUNTER.id in viewModel.settings.value.unlockedBadgeIds)

        viewModel.setDialRingStyle(com.example.ui.theme.DialRingStyle.NEKO_CONSTELLATION)
        runCurrent()
        assertEquals(com.example.ui.theme.DialRingStyle.NEKO_CONSTELLATION, viewModel.uiState.value.dialRingStyle)

        val snackTranslation = com.example.ui.settings.translateToMewoCatSpeak("Want snacks?")
        assertTrue(snackTranslation.catSpeak.isNotBlank())
        assertTrue(snackTranslation.sounds.isNotEmpty())
        val customTranslation = com.example.ui.settings.translateToMewoCatSpeak("Hello fluffy world!")
        assertTrue(customTranslation.catSpeak.endsWith("! >^.^<"))
        assertEquals(3, customTranslation.sounds.size)
    }

    @Test
    fun devOptionsUnlockOverridesAndLockWorkAsExpected() = runTest {
        val liveFlow = MutableStateFlow(
            LiveMonitorSnapshot(
                visualState = ConnectionVisualState.ONLINE,
                outerProgress = 1.0f,
                litSegments = setOf(1, 2, 3),
                wifiSpeedMbps = 65,
                lastPingLatencyMs = 20L
            )
        )
        val settingsFlow = MutableStateFlow(AppSettings())
        var factoryResetCalls = 0
        var refreshCalls = 0
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = { refreshCalls++ },
            onSetAccentPreset = { preset ->
                settingsFlow.value = settingsFlow.value.copy(accentPreset = preset)
            },
            onSetDevForceOffline = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(devForceOffline = enabled)
            },
            onDevFactoryReset = {
                factoryResetCalls++
                settingsFlow.value = AppSettings()
            }
        )
        runCurrent()

        assertFalse(viewModel.devOptionsUnlocked.value)
        viewModel.unlockDevOptions()
        assertTrue(viewModel.devOptionsUnlocked.value)

        // Forced dial visual state overrides live monitor snapshot
        viewModel.setDevForcedVisualState(ConnectionVisualState.OFFLINE)
        runCurrent()
        assertEquals(ConnectionVisualState.OFFLINE, viewModel.uiState.value.visualState)
        assertEquals(0, viewModel.uiState.value.wifiSpeedMbps)

        viewModel.setDevForcedVisualState(ConnectionVisualState.ONLINE)
        runCurrent()
        assertEquals(ConnectionVisualState.ONLINE, viewModel.uiState.value.visualState)
        assertEquals(999, viewModel.uiState.value.wifiSpeedMbps)

        // Force offline persists and refreshes live monitor
        viewModel.setDevForceOffline(true)
        runCurrent()
        assertTrue(viewModel.settings.value.devForceOffline)
        assertTrue(refreshCalls >= 1)

        // Chaos mode cycles accent presets rapidly
        viewModel.setDevChaosMode(true)
        runCurrent()
        assertTrue(viewModel.devChaosMode.value)
        advanceTimeBy(300L)
        runCurrent()
        assertEquals(AccentColorPreset.SAKURA_CORAL, viewModel.settings.value.accentPreset)

        // Factory reset clears overrides & calls reset hook
        viewModel.devFactoryReset()
        runCurrent()
        assertEquals(1, factoryResetCalls)
        assertFalse(viewModel.devChaosMode.value)
        assertEquals(null, viewModel.devForcedVisualState.value)
        assertEquals(ConnectionVisualState.ONLINE, viewModel.uiState.value.visualState)

        // Hiding/locking Dev Options clears active overrides
        viewModel.setDevForcedVisualState(ConnectionVisualState.STOPPED)
        viewModel.setDevForceOffline(true)
        viewModel.setDevChaosMode(true)
        viewModel.lockDevOptions()
        runCurrent()

        assertFalse(viewModel.devOptionsUnlocked.value)
        assertFalse(viewModel.devChaosMode.value)
        assertEquals(null, viewModel.devForcedVisualState.value)
        assertFalse(viewModel.settings.value.devForceOffline)
        assertEquals(ConnectionVisualState.ONLINE, viewModel.uiState.value.visualState)
    }

    @Test
    fun crashReporterClassifiesDevCrashesAndGeneratesActionableTips() {
        assertTrue(
            com.example.crash.CrashReporter.isDevOptionsCrash(
                message = "Intentional test crash from Mewo Dev Options",
                stackPreview = ""
            )
        )
        assertTrue(
            com.example.crash.CrashReporter.isDevOptionsCrash(
                message = "boom",
                stackPreview = "at com.example.ui.settings.DevOptionsTabContentKt.invoke"
            )
        )
        assertFalse(
            com.example.crash.CrashReporter.isDevOptionsCrash(
                message = "Socket timeout",
                stackPreview = "at com.example.monitor.GooglePinger.ping"
            )
        )

        val riskySummary = com.example.crash.CrashReporter.summarizeActiveRiskFlags(
            AppSettings(
                devForceOffline = true,
                devFlakyMode = true,
                pingIntervalSeconds = 1,
                pingTimeoutMs = 500,
                serviceStopped = true
            )
        )
        assertTrue(riskySummary.contains("Force Offline"))
        assertTrue(riskySummary.contains("Flaky Packet Loss"))
        assertTrue(riskySummary.contains("Poll=1s"))
        assertTrue(riskySummary.contains("Timeout=500ms"))

        val devTips = com.example.crash.CrashReporter.buildTroubleshootingTips(
            exceptionClass = "IllegalStateException",
            message = "Intentional test crash from Mewo Dev Options",
            stackPreview = "",
            activeDevFlagsSummary = riskySummary
        )
        assertTrue(devTips.any { it.contains("intentionally triggered") })
        assertTrue(devTips.any { it.contains("Reset Dev & Safe Defaults") })
        assertTrue(devTips.any { it.contains("Active risky settings") })

        val networkTips = com.example.crash.CrashReporter.buildTroubleshootingTips(
            exceptionClass = "SocketTimeoutException",
            message = "Socket read timeout",
            stackPreview = "",
            activeDevFlagsSummary = ""
        )
        assertTrue(networkTips.any { it.contains("Ping Target back to Google 204") })
    }

    @Test
    fun expandedAppearanceNetworkingAndDevControlsWork() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot())
        val settingsFlow = MutableStateFlow(AppSettings())
        var clearSafeCalls = 0
        var resetSessionCalls = 0
        var refreshCalls = 0

        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = { refreshCalls++ },
            onSetKeepScreenOnEnabled = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(keepScreenOnEnabled = enabled)
            },
            onSetDevFlakyMode = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(devFlakyMode = enabled)
            },
            onSetPingTarget = { target ->
                settingsFlow.value = settingsFlow.value.copy(pingTarget = target)
            },
            onClearDevSafeDefaults = {
                clearSafeCalls++
                settingsFlow.value = settingsFlow.value.copy(
                    devForceOffline = false,
                    devFlakyMode = false,
                    pingIntervalSeconds = 5,
                    pingTimeoutMs = 4000
                )
            },
            onResetSessionStats = {
                resetSessionCalls++
                liveFlow.value = liveFlow.value.copy(totalPingsSent = 0, successfulPings = 0)
            }
        )
        runCurrent()

        assertTrue(com.example.settings.PingTarget.CLOUDFLARE_1111 in com.example.settings.PingTarget.entries)
        assertTrue(com.example.settings.PingTarget.QUAD9_DNS in com.example.settings.PingTarget.entries)

        viewModel.setKeepScreenOnEnabled(true)
        viewModel.setPingTarget(com.example.settings.PingTarget.CLOUDFLARE_1111)
        viewModel.setDevFlakyMode(true)
        viewModel.setDevChaosMode(true)
        viewModel.setDevForcedVisualState(ConnectionVisualState.CONNECTING)
        viewModel.resetSessionStats()
        runCurrent()

        assertTrue(viewModel.settings.value.keepScreenOnEnabled)
        assertEquals(com.example.settings.PingTarget.CLOUDFLARE_1111, viewModel.settings.value.pingTarget)
        assertTrue(viewModel.settings.value.devFlakyMode)
        assertEquals(1, resetSessionCalls)

        viewModel.clearDevSafeDefaults()
        runCurrent()
        assertEquals(1, clearSafeCalls)
        assertFalse(viewModel.settings.value.devFlakyMode)
        assertFalse(viewModel.devChaosMode.value)
        assertEquals(null, viewModel.devForcedVisualState.value)
        assertTrue(refreshCalls >= 2)
    }

    @Test
    fun controllerDetectorProfilesAndKeyMappingsWork() {
        assertEquals(
            com.example.input.ControllerProfile.PLAYSTATION,
            com.example.input.ControllerDetector.detectProfile("DualSense Wireless Controller", 0x054C)
        )
        assertEquals(
            com.example.input.ControllerProfile.XBOX,
            com.example.input.ControllerDetector.detectProfile("Xbox Wireless Controller", 0x045E)
        )
        assertEquals(
            com.example.input.ControllerProfile.NINTENDO,
            com.example.input.ControllerDetector.detectProfile("Nintendo Switch Pro Controller", 0x057E)
        )
        assertEquals(
            com.example.input.ControllerProfile.GENERIC,
            com.example.input.ControllerDetector.detectProfile("8BitDo Pro", 0x2DC8)
        )

        assertTrue(
            com.example.input.ControllerDetector.isGamepadSource(
                android.view.InputDevice.SOURCE_GAMEPAD,
                isVirtual = false
            )
        )
        assertFalse(
            com.example.input.ControllerDetector.isGamepadSource(
                android.view.InputDevice.SOURCE_GAMEPAD,
                isVirtual = true
            )
        )

        assertEquals(
            com.example.input.ControllerAction.OPEN_OR_TOGGLE_SETTINGS,
            com.example.input.ControllerDetector.mapKeyCodeToAction(android.view.KeyEvent.KEYCODE_BUTTON_Y)
        )
        assertEquals(
            com.example.input.ControllerAction.PING_OR_SELECT,
            com.example.input.ControllerDetector.mapKeyCodeToAction(android.view.KeyEvent.KEYCODE_BUTTON_A)
        )
        assertEquals(
            com.example.input.ControllerAction.PET_MEWO,
            com.example.input.ControllerDetector.mapKeyCodeToAction(android.view.KeyEvent.KEYCODE_BUTTON_X)
        )
        assertEquals(
            com.example.input.ControllerAction.BACK_OR_RESET_MEWO,
            com.example.input.ControllerDetector.mapKeyCodeToAction(android.view.KeyEvent.KEYCODE_BUTTON_B)
        )
        assertEquals(
            "Triangle (△)",
            com.example.input.ControllerDetector.formatButtonLabel(
                android.view.KeyEvent.KEYCODE_BUTTON_Y,
                com.example.input.ControllerProfile.PLAYSTATION
            )
        )
        assertEquals(
            "Y",
            com.example.input.ControllerDetector.formatButtonLabel(
                android.view.KeyEvent.KEYCODE_BUTTON_Y,
                com.example.input.ControllerProfile.XBOX
            )
        )
    }

    @Test
    fun controllerHudSettingAndTabSteppingWork() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot())
        val settingsFlow = MutableStateFlow(AppSettings())
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onSetShowControllerHud = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(showControllerHud = enabled)
            },
            onSetControllerPromptMode = { mode ->
                settingsFlow.value = settingsFlow.value.copy(controllerPromptMode = mode)
            },
            onSetShowMewoCornerButton = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(showMewoCornerButton = enabled)
            }
        )
        runCurrent()

        assertTrue(viewModel.uiState.value.showControllerHud)
        assertFalse(viewModel.uiState.value.showMewoCornerButton)
        assertEquals(
            com.example.settings.ControllerPromptMode.AUTO,
            viewModel.uiState.value.controllerPromptMode
        )

        viewModel.setShowMewoCornerButton(true)
        runCurrent()
        assertTrue(viewModel.uiState.value.showMewoCornerButton)

        val disconnected = com.example.input.ControllerSnapshot()
        assertFalse(disconnected.isConnected)
        assertFalse(disconnected.isPaired)

        val pairedSnapshot = disconnected.copy(
            isPaired = true,
            pairedControllerName = "DualSense Wireless Controller",
            pairedProfile = com.example.input.ControllerProfile.PLAYSTATION,
            testedKeyCodes = setOf(android.view.KeyEvent.KEYCODE_BUTTON_A)
        )
        assertTrue(pairedSnapshot.isConnected)
        assertEquals(com.example.input.ControllerProfile.PLAYSTATION, pairedSnapshot.activeProfile)

        viewModel.setControllerPromptMode(com.example.settings.ControllerPromptMode.XBOX)
        runCurrent()
        assertEquals(
            com.example.settings.ControllerPromptMode.XBOX,
            viewModel.uiState.value.controllerPromptMode
        )

        viewModel.setControllerPromptMode(com.example.settings.ControllerPromptMode.PLAYSTATION)
        runCurrent()
        assertEquals(
            com.example.settings.ControllerPromptMode.PLAYSTATION,
            viewModel.uiState.value.controllerPromptMode
        )

        viewModel.setShowControllerHud(false)
        runCurrent()
        assertFalse(viewModel.uiState.value.showControllerHud)

        viewModel.openSettings(0)
        assertEquals(0, viewModel.requestedSettingsTab.value)
        viewModel.stepSettingsTab(1)
        assertEquals(1, viewModel.requestedSettingsTab.value)
        viewModel.stepSettingsTab(-2)
        assertEquals(3, viewModel.requestedSettingsTab.value)

        viewModel.unlockDevOptions()
        viewModel.stepSettingsTab(1)
        assertEquals(4, viewModel.requestedSettingsTab.value)
    }

    @Test
    fun secretsVaultPasscodesAndBackupCodecRoundTrip() = runTest {
        assertEquals(
            com.example.settings.MewoSecretId.MYSTICAT_SHRINE,
            com.example.settings.MewoSecretCodes.resolvePasscode(" mewo ")
        )
        assertEquals(
            com.example.settings.MewoSecretId.NYAN_BOOST,
            com.example.settings.MewoSecretCodes.resolvePasscode("NYAN")
        )
        assertEquals(
            com.example.settings.MewoSecretId.RAINBOW_CHROMA,
            com.example.settings.MewoSecretCodes.resolvePasscode("prism")
        )
        assertEquals(
            com.example.settings.MewoSecretId.MATRIX_HACKER,
            com.example.settings.MewoSecretCodes.resolvePasscode("matrix")
        )
        assertEquals(
            com.example.settings.MewoSecretId.GHOST_MINIMAL,
            com.example.settings.MewoSecretCodes.resolvePasscode("stealth")
        )
        assertNull(com.example.settings.MewoSecretCodes.resolvePasscode("unknown_xyz"))
        assertEquals(8, com.example.settings.MewoSecretCodes.KONAMI_SEQUENCE.size)

        val custom = AppSettings(
            accentPreset = AccentColorPreset.EMERALD_GLOW,
            backgroundStyle = com.example.ui.theme.BackgroundStyle.SLATE_MIDNIGHT,
            cardShapeStyle = com.example.ui.theme.CardShapeStyle.SHARP,
            dialRingStyle = com.example.ui.theme.DialRingStyle.HEX_GRID,
            dialScalePreset = com.example.ui.theme.DialScalePreset.LARGE,
            animationSpeedMode = com.example.ui.theme.AnimationSpeedMode.SNAPPY,
            statusLabelMode = com.example.ui.theme.StatusLabelMode.CAT,
            dialCenterGlowEnabled = false,
            rainbowModeEnabled = true,
            autoPingOnResume = false,
            lowDataMode = true,
            showHomeGradeChip = true,
            showHomeResetButton = false,
            mewoTapStep = 5
        )
        val json = com.example.settings.SettingsBackupCodec.encode(custom)
        val decoded = com.example.settings.SettingsBackupCodec.decode(json, AppSettings())
        assertNotNull(decoded)
        assertEquals(custom.accentPreset, decoded?.accentPreset)
        assertEquals(custom.backgroundStyle, decoded?.backgroundStyle)
        assertEquals(custom.cardShapeStyle, decoded?.cardShapeStyle)
        assertEquals(custom.dialRingStyle, decoded?.dialRingStyle)
        assertEquals(custom.dialScalePreset, decoded?.dialScalePreset)
        assertEquals(custom.animationSpeedMode, decoded?.animationSpeedMode)
        assertEquals(custom.statusLabelMode, decoded?.statusLabelMode)
        assertEquals(custom.dialCenterGlowEnabled, decoded?.dialCenterGlowEnabled)
        assertEquals(custom.rainbowModeEnabled, decoded?.rainbowModeEnabled)
        assertEquals(custom.autoPingOnResume, decoded?.autoPingOnResume)
        assertEquals(custom.lowDataMode, decoded?.lowDataMode)
        assertEquals(custom.showHomeGradeChip, decoded?.showHomeGradeChip)
        assertEquals(custom.showHomeResetButton, decoded?.showHomeResetButton)
        assertEquals(custom.mewoTapStep, decoded?.mewoTapStep)
        assertNull(com.example.settings.SettingsBackupCodec.decode("not json", AppSettings()))

        val liveFlow = MutableStateFlow(LiveMonitorSnapshot(visualState = ConnectionVisualState.ONLINE))
        val settingsFlow = MutableStateFlow(AppSettings())
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onSetMewoCount = { c -> settingsFlow.value = settingsFlow.value.copy(mewoCount = c) },
            onSetMewoTapStep = { s -> settingsFlow.value = settingsFlow.value.copy(mewoTapStep = s) },
            onUnlockSecret = { id ->
                settingsFlow.value = settingsFlow.value.copy(
                    unlockedSecretIds = settingsFlow.value.unlockedSecretIds + id
                )
            },
            onSetRainbowModeEnabled = { e -> settingsFlow.value = settingsFlow.value.copy(rainbowModeEnabled = e) },
            onSetAccentPreset = { p -> settingsFlow.value = settingsFlow.value.copy(accentPreset = p) },
            onSetBackgroundStyle = { b -> settingsFlow.value = settingsFlow.value.copy(backgroundStyle = b) },
            onSetDialRingStyle = { d -> settingsFlow.value = settingsFlow.value.copy(dialRingStyle = d) },
            onSetCardShapeStyle = { s -> settingsFlow.value = settingsFlow.value.copy(cardShapeStyle = s) }
        )
        runCurrent()

        viewModel.setMewoTapStep(5)
        runCurrent()
        viewModel.incrementMewoCount()
        assertEquals(5, viewModel.uiState.value.mewoCount)

        // First NYAN_BOOST unlock awards +77 bonus mewos; second unlock does not double-award.
        assertTrue(viewModel.unlockSecret(com.example.settings.MewoSecretId.NYAN_BOOST))
        assertEquals(82, viewModel.uiState.value.mewoCount)
        assertFalse(viewModel.unlockSecret(com.example.settings.MewoSecretId.NYAN_BOOST))
        assertEquals(82, viewModel.uiState.value.mewoCount)

        assertTrue(viewModel.unlockSecret(com.example.settings.MewoSecretId.MATRIX_HACKER))
        runCurrent()
        assertEquals(AccentColorPreset.EMERALD_GLOW, settingsFlow.value.accentPreset)
        assertEquals(com.example.ui.theme.DialRingStyle.HEX_GRID, settingsFlow.value.dialRingStyle)
        assertEquals(com.example.ui.theme.CardShapeStyle.SHARP, settingsFlow.value.cardShapeStyle)

        assertTrue(viewModel.unlockSecret(com.example.settings.MewoSecretId.RAINBOW_CHROMA))
        runCurrent()
        assertTrue(settingsFlow.value.rainbowModeEnabled)
    }

    @Test
    fun devUnlockEverythingUnlocksBadgesSecretsAndHiddenFlags() = runTest {
        val liveFlow = MutableStateFlow(LiveMonitorSnapshot(visualState = ConnectionVisualState.ONLINE))
        val settingsFlow = MutableStateFlow(AppSettings())
        var unlockCalled = false
        val viewModel = ServerStatusViewModel(
            liveSnapshot = liveFlow,
            settings = settingsFlow,
            onRefreshLive = {},
            onDevUnlockEverything = {
                unlockCalled = true
                settingsFlow.value = settingsFlow.value.copy(
                    unlockedBadgeIds = com.example.badges.MewoBadgeId.entries.map { it.id }.toSet(),
                    unlockedSecretIds = com.example.settings.MewoSecretId.entries.map { it.id }.toSet()
                )
            },
            onUnlockSectorFurryMode = {
                settingsFlow.value = settingsFlow.value.copy(
                    furryModeUnlocked = true,
                    furryModeEnabled = true,
                    catEarsEnabled = true,
                    dialWhiskersEnabled = true,
                    dialPawWatermarkEnabled = true,
                    statusLabelMode = com.example.ui.theme.StatusLabelMode.CAT
                )
            },
            onSetFurryModeEnabled = { enabled ->
                settingsFlow.value = settingsFlow.value.copy(furryModeEnabled = enabled)
            },
            onApplyMaxFloofPreset = {
                settingsFlow.value = settingsFlow.value.copy(
                    furryModeEnabled = true,
                    accentPreset = AccentColorPreset.SAKURA_CORAL,
                    dialRingStyle = com.example.ui.theme.DialRingStyle.PAW_CROWN,
                    catEarsEnabled = true,
                    dialWhiskersEnabled = true,
                    dialStarlightAuraEnabled = true,
                    dialKittyHaloEnabled = true,
                    dialPawWatermarkEnabled = true,
                    dialCenterGlowEnabled = true
                )
            }
        )
        runCurrent()

        assertFalse(viewModel.secretCatUnlocked.value)
        assertFalse(viewModel.devOptionsUnlocked.value)
        assertFalse(viewModel.uiState.value.furryModeEnabled)

        assertFalse(com.example.settings.MewoSecretCodes.isDevUnlockEverythingCode("cat"))
        assertFalse(com.example.settings.MewoSecretCodes.isDevUnlockEverythingCode(""))
        assertTrue(com.example.settings.MewoSecretCodes.isDevUnlockEverythingCode("furry"))
        assertTrue(com.example.settings.MewoSecretCodes.isDevUnlockEverythingCode("  FuRrY "))
        assertTrue(com.example.settings.MewoSecretCodes.isDevUnlockEverythingCode("furryy"))
        assertTrue(com.example.settings.MewoSecretCodes.isDevUnlockEverythingCode("  FuRrYy "))
        assertFalse(com.example.settings.MewoSecretCodes.isSectorFurryUnlockCode("furry"))
        assertTrue(com.example.settings.MewoSecretCodes.isSectorFurryUnlockCode("furryy"))
        assertTrue(com.example.settings.MewoSecretCodes.isSectorFurryUnlockCode("  FuRrYy "))

        viewModel.devUnlockEverything()
        runCurrent()

        assertTrue(unlockCalled)
        assertTrue(viewModel.secretCatUnlocked.value)
        assertTrue(viewModel.devOptionsUnlocked.value)
        assertFalse(settingsFlow.value.furryModeUnlocked)
        assertFalse(viewModel.uiState.value.furryModeEnabled)
        assertEquals(com.example.badges.MewoBadgeId.entries.size, settingsFlow.value.unlockedBadgeIds.size)
        assertEquals(com.example.settings.MewoSecretId.entries.size, settingsFlow.value.unlockedSecretIds.size)

        viewModel.unlockSectorFurryMode()
        runCurrent()

        assertTrue(settingsFlow.value.furryModeUnlocked)
        assertTrue(settingsFlow.value.furryModeEnabled)
        assertTrue(viewModel.uiState.value.furryModeEnabled)
        assertTrue(viewModel.uiState.value.catEarsEnabled)
        assertEquals(com.example.ui.theme.StatusLabelMode.CAT, viewModel.uiState.value.statusLabelMode)

        viewModel.setFurryModeEnabled(false)
        runCurrent()
        assertFalse(settingsFlow.value.furryModeEnabled)
        assertFalse(viewModel.uiState.value.furryModeEnabled)

        viewModel.setFurryModeEnabled(true)
        runCurrent()
        assertTrue(settingsFlow.value.furryModeEnabled)
        assertTrue(viewModel.uiState.value.furryModeEnabled)

        viewModel.applyMaxFloofPreset()
        runCurrent()
        assertEquals(AccentColorPreset.SAKURA_CORAL, settingsFlow.value.accentPreset)
        assertEquals(com.example.ui.theme.DialRingStyle.PAW_CROWN, settingsFlow.value.dialRingStyle)
        assertTrue(viewModel.uiState.value.dialStarlightAuraEnabled)
        assertTrue(viewModel.uiState.value.dialKittyHaloEnabled)
    }
}
