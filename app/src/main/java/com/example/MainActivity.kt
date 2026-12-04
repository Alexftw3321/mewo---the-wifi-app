package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.monitor.ServerMonitorRepository
import com.example.monitor.ServerMonitorService
import com.example.settings.AppSettingsStore
import com.example.treats.TreatBowlManager
import com.example.ui.ServerStatusScreen
import com.example.ui.ServerStatusViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.ServerStatusTheme

class MainActivity : ComponentActivity() {

    private var pendingSettingsTab by mutableStateOf<Int?>(null)
    private var intentLaunchSeq by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val settingsStore = AppSettingsStore.getInstance(applicationContext)
        val repository = ServerMonitorRepository.getInstance(applicationContext)
        ServerMonitorService.ensureNotificationChannel(applicationContext)
        TreatBowlManager.ensureNotificationChannel(applicationContext)
        TreatBowlManager.evaluateAndCatchUp(applicationContext)

        consumeDeepLink(intent)

        if (settingsStore.settings.value.serviceStopped) {
            repository.markStopped()
        } else {
            repository.startMonitoring()
            if (settingsStore.settings.value.backgroundServiceEnabled) {
                ServerMonitorService.start(applicationContext)
            }
        }

        setContent {
            val context = LocalContext.current
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                val current = settingsStore.settings.value
                if (!current.serviceStopped && current.backgroundServiceEnabled) {
                    ServerMonitorService.start(context)
                }
                if (granted) {
                    TreatBowlManager.evaluateAndCatchUp(context)
                }
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            val viewModel: ServerStatusViewModel = viewModel(
                factory = ServerStatusViewModel.Factory(applicationContext)
            )

            LaunchedEffect(intentLaunchSeq, pendingSettingsTab) {
                val targetTab = pendingSettingsTab
                if (targetTab != null) {
                    viewModel.openSettings(targetTab)
                    pendingSettingsTab = null
                }
            }

            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val appSettings by viewModel.settings.collectAsStateWithLifecycle()
            val liveSnapshot by viewModel.liveSnapshot.collectAsStateWithLifecycle()
            val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
            val requestedSettingsTab by viewModel.requestedSettingsTab.collectAsStateWithLifecycle()
            val secretCatUnlocked by viewModel.secretCatUnlocked.collectAsStateWithLifecycle()
            val endpointProbeResults by viewModel.endpointProbeResults.collectAsStateWithLifecycle()
            val isProbingEndpoints by viewModel.isProbingEndpoints.collectAsStateWithLifecycle()
            val dnsBenchmarkResults by viewModel.dnsBenchmarkResults.collectAsStateWithLifecycle()
            val isBenchmarkingDns by viewModel.isBenchmarkingDns.collectAsStateWithLifecycle()
            val jitterBurstReport by viewModel.jitterBurstReport.collectAsStateWithLifecycle()
            val isRunningJitterBurst by viewModel.isRunningJitterBurst.collectAsStateWithLifecycle()
            val customHostProbeResult by viewModel.customHostProbeResult.collectAsStateWithLifecycle()
            val isProbingCustomHost by viewModel.isProbingCustomHost.collectAsStateWithLifecycle()

            ServerStatusTheme(
                accentPreset = appSettings.accentPreset,
                backgroundStyle = appSettings.backgroundStyle
            ) {
                AnimatedContent(
                    targetState = showSettings,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "main_settings_nav"
                ) { inSettings ->
                    if (inSettings) {
                        SettingsScreen(
                            appSettings = appSettings,
                            liveSnapshot = liveSnapshot,
                            initialTabIndex = requestedSettingsTab,
                            onSelectAccent = viewModel::setAccentPreset,
                            onSelectBackgroundStyle = viewModel::setBackgroundStyle,
                            onSelectDialRingStyle = viewModel::setDialRingStyle,
                            onToggleDialBreathing = viewModel::setDialBreathingEnabled,
                            onToggleHaptics = viewModel::setHapticsEnabled,
                            onToggleCatEars = viewModel::setCatEarsEnabled,
                            onToggleDialWhiskers = viewModel::setDialWhiskersEnabled,
                            onToggleDialStarlightAura = viewModel::setDialStarlightAuraEnabled,
                            onToggleDialKittyHalo = viewModel::setDialKittyHaloEnabled,
                            onToggleDialTelemetry = viewModel::setShowDialTelemetry,
                            onToggleHomeMoodBanner = viewModel::setShowHomeMoodBanner,
                            onToggleOnlineChime = viewModel::setOnlineChimeEnabled,
                            onToggleShowMewoCounter = viewModel::setShowMewoCounter,
                            onToggleMewoSoundOnTap = viewModel::setMewoSoundOnTapEnabled,
                            onToggleRandomMewoVoices = viewModel::setRandomMewoVoicesEnabled,
                            endpointProbeResults = endpointProbeResults,
                            isProbingEndpoints = isProbingEndpoints,
                            onRunEndpointProbe = viewModel::runEndpointProbe,
                            dnsBenchmarkResults = dnsBenchmarkResults,
                            isBenchmarkingDns = isBenchmarkingDns,
                            onRunDnsBenchmark = viewModel::runDnsBenchmark,
                            jitterBurstReport = jitterBurstReport,
                            isRunningJitterBurst = isRunningJitterBurst,
                            onRunJitterBurst = viewModel::runJitterBurstTest,
                            customHostProbeResult = customHostProbeResult,
                            isProbingCustomHost = isProbingCustomHost,
                            onProbeCustomHost = viewModel::probeCustomHost,
                            onSelectPingInterval = viewModel::setPingIntervalSeconds,
                            onSelectPingTimeout = viewModel::setPingTimeoutMs,
                            onSelectPingTarget = viewModel::setPingTarget,
                            onToggleVpnFallback = viewModel::setAllowVpnFallback,
                            onToggleBackgroundService = viewModel::setBackgroundServiceEnabled,
                            onPingNow = viewModel::pingNow,
                            onIncrementMewo = viewModel::incrementMewoCount,
                            onResetMewo = viewModel::resetMewoCount,
                            onFeedTreatBowl = viewModel::feedTreatBowl,
                            onSyncTreatBowl = viewModel::syncTreatBowl,
                            onUpdateTreatSleepSchedule = viewModel::updateTreatSleepSchedule,
                            onRecordLaserScore = viewModel::recordLaserScore,
                            onRecordJumpScore = viewModel::recordJumpScore,
                            onRecordMemoryStreak = viewModel::recordMemoryStreak,
                            onRecordBongoBeats = viewModel::recordBongoBeats,
                            onToggleTurboLaser = viewModel::setTurboLaserEnabled,
                            onSelectPianoVoice = viewModel::setPianoVoice,
                            onPianoNotePlayed = viewModel::recordPianoNotesPlayed,
                            secretCatUnlocked = secretCatUnlocked,
                            onUnlockSecretCat = viewModel::unlockSecretCat,
                            onBack = viewModel::closeSettings
                        )
                    } else {
                        ServerStatusScreen(
                            uiState = uiState,
                            onDialTap = viewModel::onDialTapped,
                            onIncrementMewo = viewModel::incrementMewoCount,
                            onResetMewo = viewModel::resetMewoCount,
                            onToggleAutoShowcase = viewModel::toggleAutoShowcase,
                            onStopApp = {
                                viewModel.stopServiceAndClose()
                                finishAndRemoveTask()
                            },
                            onOpenSettings = { viewModel.openSettings(0) },
                            onOpenMewoTab = { viewModel.openSettings(2) }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        TreatBowlManager.evaluateAndCatchUp(applicationContext)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeDeepLink(intent)
        TreatBowlManager.evaluateAndCatchUp(applicationContext)
    }

    private fun consumeDeepLink(intent: Intent?) {
        val tab = intent?.getIntExtra(TreatBowlManager.EXTRA_OPEN_SETTINGS_TAB, -1) ?: -1
        if (tab in 0..3) {
            pendingSettingsTab = tab
            intentLaunchSeq++
            intent?.removeExtra(TreatBowlManager.EXTRA_OPEN_SETTINGS_TAB)
        }
    }

    override fun onDestroy() {
        if (!isChangingConfigurations) {
            com.example.audio.MewoAudioPlayer.stopAll()
        }
        super.onDestroy()
    }
}
