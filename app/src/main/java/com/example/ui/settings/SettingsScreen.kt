package com.example.ui.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.BuildConfig
import com.example.R
import com.example.audio.MewoAudioPlayer
import com.example.badges.BadgeUnlocks
import com.example.badges.MewoBadgeId
import com.example.badges.PianoVoice
import com.example.crash.CrashReport
import com.example.input.ControllerProfile
import com.example.input.ControllerSnapshot
import com.example.monitor.CustomHostProbeResult
import com.example.monitor.DnsResolverResult
import com.example.monitor.JitterBurstReport
import com.example.monitor.LiveMonitorSnapshot
import com.example.monitor.PingResult
import com.example.monitor.WifiSpeedUtils
import com.example.settings.AppSettings
import com.example.settings.ControllerPromptMode
import com.example.settings.MewoSecretId
import com.example.settings.PingTarget
import com.example.update.AppUpdateRelease
import com.example.update.UpdateCheckState
import com.example.ui.ConnectionVisualState
import com.example.ui.components.ControllerButtonBadge
import com.example.ui.components.ControllerButtonKind
import com.example.ui.theme.AccentColorCategory
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.AnimationSpeedMode
import com.example.ui.theme.BackgroundStyle
import com.example.ui.theme.CardShapeStyle
import com.example.ui.theme.DialRingStyle
import com.example.ui.theme.DialScalePreset
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SlateMidnightBg
import com.example.ui.theme.StatusLabelMode
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    appSettings: AppSettings,
    liveSnapshot: LiveMonitorSnapshot,
    initialTabIndex: Int = 0,
    onSelectAccent: (AccentColorPreset) -> Unit,
    onSelectBackgroundStyle: (BackgroundStyle) -> Unit,
    onSelectDialRingStyle: (DialRingStyle) -> Unit,
    onToggleDialBreathing: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit = {},
    onToggleControllerHud: (Boolean) -> Unit = {},
    onSelectControllerPromptMode: (ControllerPromptMode) -> Unit = {},
    onToggleCatEars: (Boolean) -> Unit,
    onToggleDialWhiskers: (Boolean) -> Unit,
    onToggleDialStarlightAura: (Boolean) -> Unit,
    onToggleDialKittyHalo: (Boolean) -> Unit,
    onToggleDialPawWatermark: (Boolean) -> Unit,
    onToggleDialTelemetry: (Boolean) -> Unit,
    onToggleHomeMoodBanner: (Boolean) -> Unit,
    onToggleOnlineChime: (Boolean) -> Unit,
    onToggleShowMewoCounter: (Boolean) -> Unit,
    onToggleShowMewoCornerButton: (Boolean) -> Unit = {},
    onSelectCardShape: (CardShapeStyle) -> Unit = {},
    onSelectDialScale: (DialScalePreset) -> Unit = {},
    onSelectAnimationSpeed: (AnimationSpeedMode) -> Unit = {},
    onSelectStatusLabelMode: (StatusLabelMode) -> Unit = {},
    onToggleDialCenterGlow: (Boolean) -> Unit = {},
    onToggleRainbowMode: (Boolean) -> Unit = {},
    onToggleAutoPingOnResume: (Boolean) -> Unit = {},
    onToggleLowDataMode: (Boolean) -> Unit = {},
    onToggleShowHomeGradeChip: (Boolean) -> Unit = {},
    onToggleShowHomeResetButton: (Boolean) -> Unit = {},
    onSelectMewoTapStep: (Int) -> Unit = {},
    onUnlockSecret: (MewoSecretId) -> Boolean = { false },
    onApplyMatrixPreset: () -> Unit = {},
    onApplyGhostPreset: () -> Unit = {},
    onApplyImportedSettings: (AppSettings) -> Unit = {},
    effectiveUpdateRepo: String = "",
    updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    onToggleAutoCheckUpdates: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onSaveUpdateRepoOverride: (String) -> Boolean = { false },
    onOpenUpdateDialog: (AppUpdateRelease) -> Unit = {},
    onToggleMewoSoundOnTap: (Boolean) -> Unit,
    onToggleRandomMewoVoices: (Boolean) -> Unit,
    endpointProbeResults: List<Pair<PingTarget, PingResult>>,
    isProbingEndpoints: Boolean,
    onRunEndpointProbe: () -> Unit,
    dnsBenchmarkResults: List<DnsResolverResult>,
    isBenchmarkingDns: Boolean,
    onRunDnsBenchmark: () -> Unit,
    jitterBurstReport: JitterBurstReport?,
    isRunningJitterBurst: Boolean,
    onRunJitterBurst: () -> Unit,
    customHostProbeResult: CustomHostProbeResult?,
    isProbingCustomHost: Boolean,
    onProbeCustomHost: (String, Int) -> Unit,
    onSelectPingInterval: (Int) -> Unit,
    onSelectPingTimeout: (Int) -> Unit,
    onSelectPingTarget: (PingTarget) -> Unit,
    onToggleVpnFallback: (Boolean) -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    onPingNow: () -> Unit,
    onIncrementMewo: () -> Unit,
    onResetMewo: () -> Unit,
    onFeedTreatBowl: (Int) -> Unit,
    onSyncTreatBowl: () -> Unit,
    onUpdateTreatSleepSchedule: (Int, Int) -> Unit,
    onRecordLaserScore: (Int) -> Unit,
    onRecordJumpScore: (Int) -> Unit,
    onRecordFishScore: (Int) -> Unit,
    onRecordMouseScore: (Int) -> Unit,
    onRecordMemoryStreak: (Int) -> Unit,
    onRecordBongoBeats: (Int) -> Unit,
    onToggleTurboLaser: (Boolean) -> Unit,
    onSelectPianoVoice: (PianoVoice) -> Unit,
    onPianoNotePlayed: (Int) -> Unit,
    secretCatUnlocked: Boolean,
    onUnlockSecretCat: () -> Unit,
    devOptionsUnlocked: Boolean = false,
    devForcedVisualState: ConnectionVisualState? = null,
    devChaosMode: Boolean = false,
    lastCrashReport: CrashReport? = null,
    totalCrashCount: Int = 0,
    onUnlockDevOptions: () -> Unit = {},
    onLockDevOptions: () -> Unit = {},
    onSetDevForceOffline: (Boolean) -> Unit = {},
    onSetDevFlakyMode: (Boolean) -> Unit = {},
    onSetDevForcedVisualState: (ConnectionVisualState?) -> Unit = {},
    onClearDevOverrides: () -> Unit = {},
    onResetSessionStats: () -> Unit = {},
    onSetDevChaosMode: (Boolean) -> Unit = {},
    onDevUnlockAllBadges: () -> Unit = {},
    onDevUnlockEverything: () -> Unit = {},
    onUnlockSectorFurryMode: () -> Unit = {},
    onToggleFurryMode: (Boolean) -> Unit = {},
    onApplyMaxFloofPreset: () -> Unit = {},
    onDevWipeProgress: () -> Unit = {},
    onDevSetTreatLevel: (Int) -> Unit = {},
    onDevSetMewoCount: (Int) -> Unit = {},
    onSimulateCrashPopup: () -> Unit = {},
    onOpenLastCrashReport: () -> Unit = {},
    onClearCrashLogs: () -> Unit = {},
    onDevFactoryReset: () -> Unit = {},
    controllerSnapshot: ControllerSnapshot = ControllerSnapshot(),
    onOpenControllerPairing: () -> Unit = {},
    onRefreshControllers: () -> Unit = {},
    onSelectSettingsTab: (Int) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val maxTabIndex = if (devOptionsUnlocked) 4 else 3
    var selectedTab by rememberSaveable(initialTabIndex) { mutableIntStateOf(initialTabIndex.coerceIn(0, maxTabIndex)) }
    var versionTapCount by rememberSaveable { mutableIntStateOf(0) }
    var buildTapCount by rememberSaveable { mutableIntStateOf(0) }
    var justUnlocked by rememberSaveable { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()
    val unlockedBadgeIds = remember(appSettings, liveSnapshot.peakWifiMbps) {
        BadgeUnlocks.effectiveUnlockedBadgeIds(
            settings = appSettings,
            peakWifiMbps = liveSnapshot.peakWifiMbps
        )
    }

    LaunchedEffect(devOptionsUnlocked) {
        if (!devOptionsUnlocked && selectedTab > 3) {
            selectedTab = 3
            buildTapCount = 0
        }
    }

    val showButtonPrompts = appSettings.showControllerHud && when (appSettings.controllerPromptMode) {
        ControllerPromptMode.OFF -> false
        ControllerPromptMode.AUTO -> controllerSnapshot.isConnected
        ControllerPromptMode.PLAYSTATION, ControllerPromptMode.XBOX -> true
    }
    val effectiveProfile = when {
        controllerSnapshot.isConnected -> controllerSnapshot.activeProfile
        appSettings.controllerPromptMode == ControllerPromptMode.XBOX -> ControllerProfile.XBOX
        else -> ControllerProfile.PLAYSTATION
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showButtonPrompts) {
                            ControllerButtonBadge(
                                profile = effectiveProfile,
                                kind = ControllerButtonKind.EAST,
                                size = 18.dp
                            )
                        }
                        if (appSettings.furryModeEnabled) {
                            Icon(
                                imageVector = Icons.Outlined.Pets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(
                                if (appSettings.furryModeEnabled) {
                                    R.string.settings_title_furry
                                } else {
                                    R.string.settings_title
                                }
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    if (showButtonPrompts) {
                        Row(
                            modifier = Modifier.padding(end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ControllerButtonBadge(
                                profile = effectiveProfile,
                                kind = ControllerButtonKind.LEFT_BUMPER,
                                size = 18.dp
                            )
                            ControllerButtonBadge(
                                profile = effectiveProfile,
                                kind = ControllerButtonKind.RIGHT_BUMPER,
                                size = 18.dp
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenControllerPairing,
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (controllerSnapshot.isPaired) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        ),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("settings_controller_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SportsEsports,
                                contentDescription = stringResource(R.string.controller_pair_test_button),
                                tint = if (controllerSnapshot.isPaired) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (controllerSnapshot.isPaired) {
                                    controllerSnapshot.activeProfile.displayName
                                } else {
                                    stringResource(R.string.controller_top_pair_chip)
                                },
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (controllerSnapshot.isPaired) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp

            LaunchedEffect(selectedTab, justUnlocked) {
                if (selectedTab == 3 && justUnlocked > 0) {
                    scrollState.animateScrollTo(scrollState.maxValue)
                }
            }

            val updateTab: (Int) -> Unit = remember(onSelectSettingsTab) {
                { tabIdx ->
                    selectedTab = tabIdx
                    onSelectSettingsTab(tabIdx)
                }
            }

            @Composable
            fun RenderTabContent() {
                when (selectedTab) {
                    0 -> AppearanceTabContent(
                        selectedPreset = appSettings.accentPreset,
                        selectedBackgroundStyle = appSettings.backgroundStyle,
                        selectedDialRingStyle = appSettings.dialRingStyle,
                        dialBreathingEnabled = appSettings.dialBreathingEnabled,
                        hapticsEnabled = appSettings.hapticsEnabled,
                        keepScreenOnEnabled = appSettings.keepScreenOnEnabled,
                        showControllerHud = appSettings.showControllerHud,
                        catEarsEnabled = appSettings.catEarsEnabled,
                        dialWhiskersEnabled = appSettings.dialWhiskersEnabled,
                        dialStarlightAuraEnabled = appSettings.dialStarlightAuraEnabled,
                        dialKittyHaloEnabled = appSettings.dialKittyHaloEnabled,
                        dialPawWatermarkEnabled = appSettings.dialPawWatermarkEnabled,
                        showDialTelemetry = appSettings.showDialTelemetry,
                        showHomeMoodBanner = appSettings.showHomeMoodBanner,
                        treatHappiness = appSettings.treatHappiness,
                        onlineChimeEnabled = appSettings.onlineChimeEnabled,
                        showMewoCounter = appSettings.showMewoCounter,
                        showMewoCornerButton = appSettings.showMewoCornerButton,
                        cardShapeStyle = appSettings.cardShapeStyle,
                        dialScalePreset = appSettings.dialScalePreset,
                        animationSpeedMode = appSettings.animationSpeedMode,
                        statusLabelMode = appSettings.statusLabelMode,
                        dialCenterGlowEnabled = appSettings.dialCenterGlowEnabled,
                        rainbowModeEnabled = appSettings.rainbowModeEnabled,
                        rainbowSecretUnlocked = MewoSecretId.RAINBOW_CHROMA.id in appSettings.unlockedSecretIds,
                        autoPingOnResume = appSettings.autoPingOnResume,
                        lowDataMode = appSettings.lowDataMode,
                        showHomeGradeChip = appSettings.showHomeGradeChip,
                        showHomeResetButton = appSettings.showHomeResetButton,
                        mewoTapStep = appSettings.mewoTapStep,
                        mewoSoundOnTapEnabled = appSettings.mewoSoundOnTapEnabled,
                        randomMewoVoicesEnabled = appSettings.randomMewoVoicesEnabled,
                        unlockedBadgeIds = unlockedBadgeIds,
                        onSelectPreset = onSelectAccent,
                        onSelectBackgroundStyle = onSelectBackgroundStyle,
                        onSelectDialRingStyle = onSelectDialRingStyle,
                        onToggleDialBreathing = onToggleDialBreathing,
                        onToggleHaptics = onToggleHaptics,
                        onToggleKeepScreenOn = onToggleKeepScreenOn,
                        onToggleControllerHud = onToggleControllerHud,
                        onToggleCatEars = onToggleCatEars,
                        onToggleDialWhiskers = onToggleDialWhiskers,
                        onToggleDialStarlightAura = onToggleDialStarlightAura,
                        onToggleDialKittyHalo = onToggleDialKittyHalo,
                        onToggleDialPawWatermark = onToggleDialPawWatermark,
                        onToggleDialTelemetry = onToggleDialTelemetry,
                        onToggleHomeMoodBanner = onToggleHomeMoodBanner,
                        onToggleOnlineChime = onToggleOnlineChime,
                        onToggleShowMewoCounter = onToggleShowMewoCounter,
                        onToggleShowMewoCornerButton = onToggleShowMewoCornerButton,
                        onSelectCardShape = onSelectCardShape,
                        onSelectDialScale = onSelectDialScale,
                        onSelectAnimationSpeed = onSelectAnimationSpeed,
                        onSelectStatusLabelMode = onSelectStatusLabelMode,
                        onToggleDialCenterGlow = onToggleDialCenterGlow,
                        onToggleRainbowMode = onToggleRainbowMode,
                        onToggleAutoPingOnResume = onToggleAutoPingOnResume,
                        onToggleLowDataMode = onToggleLowDataMode,
                        onToggleShowHomeGradeChip = onToggleShowHomeGradeChip,
                        onToggleShowHomeResetButton = onToggleShowHomeResetButton,
                        onSelectMewoTapStep = onSelectMewoTapStep,
                        onToggleMewoSoundOnTap = onToggleMewoSoundOnTap,
                        onToggleRandomMewoVoices = onToggleRandomMewoVoices,
                        onNavigateToBadges = { updateTab(2) }
                    )

                    1 -> NetworkingTabContent(
                        appSettings = appSettings,
                        liveSnapshot = liveSnapshot,
                        endpointProbeResults = endpointProbeResults,
                        isProbingEndpoints = isProbingEndpoints,
                        onRunEndpointProbe = onRunEndpointProbe,
                        dnsBenchmarkResults = dnsBenchmarkResults,
                        isBenchmarkingDns = isBenchmarkingDns,
                        onRunDnsBenchmark = onRunDnsBenchmark,
                        jitterBurstReport = jitterBurstReport,
                        isRunningJitterBurst = isRunningJitterBurst,
                        onRunJitterBurst = onRunJitterBurst,
                        customHostProbeResult = customHostProbeResult,
                        isProbingCustomHost = isProbingCustomHost,
                        onProbeCustomHost = onProbeCustomHost,
                        onSelectPingInterval = onSelectPingInterval,
                        onSelectPingTimeout = onSelectPingTimeout,
                        onSelectPingTarget = onSelectPingTarget,
                        onToggleVpnFallback = onToggleVpnFallback,
                        onToggleBackgroundService = onToggleBackgroundService,
                        onResetSessionStats = onResetSessionStats,
                        onPingNow = onPingNow
                    )

                    2 -> MewoExtrasTabContent(
                        appSettings = appSettings,
                        unlockedBadgeIds = unlockedBadgeIds,
                        liveSnapshot = liveSnapshot,
                        onPetMewo = onIncrementMewo,
                        onResetMewo = onResetMewo,
                        onFeedTreatBowl = onFeedTreatBowl,
                        onSyncTreatBowl = onSyncTreatBowl,
                        onUpdateTreatSleepSchedule = onUpdateTreatSleepSchedule,
                        onRecordLaserScore = onRecordLaserScore,
                        onRecordJumpScore = onRecordJumpScore,
                        onRecordFishScore = onRecordFishScore,
                        onRecordMouseScore = onRecordMouseScore,
                        onRecordMemoryStreak = onRecordMemoryStreak,
                        onRecordBongoBeats = onRecordBongoBeats,
                        onToggleTurboLaser = onToggleTurboLaser,
                        onSelectPianoVoice = onSelectPianoVoice,
                        onPianoNotePlayed = onPianoNotePlayed
                    )

                    3 -> VersionTabContent(
                        appSettings = appSettings,
                        unlockedBadgeCount = unlockedBadgeIds.size,
                        liveSnapshot = liveSnapshot,
                        lastCrashReport = lastCrashReport,
                        totalCrashCount = totalCrashCount,
                        controllerSnapshot = controllerSnapshot,
                        isLandscapeLayout = isLandscape,
                        onSelectControllerPromptMode = onSelectControllerPromptMode,
                        onOpenControllerPairing = onOpenControllerPairing,
                        onRefreshControllers = onRefreshControllers,
                        secretUnlocked = secretCatUnlocked ||
                            versionTapCount >= 15 ||
                            MewoSecretId.CLASSIC_CAT.id in appSettings.unlockedSecretIds,
                        devOptionsUnlocked = devOptionsUnlocked,
                        buildTapCount = buildTapCount,
                        onTapVersion = {
                            if (!secretCatUnlocked && versionTapCount < 15) {
                                versionTapCount++
                                if (versionTapCount >= 15) {
                                    onUnlockSecretCat()
                                    justUnlocked++
                                }
                            }
                        },
                        onTapBuild = {
                            if (!devOptionsUnlocked) {
                                buildTapCount++
                                if (buildTapCount >= 7) {
                                    onUnlockDevOptions()
                                }
                            }
                        },
                        onUnlockSecret = onUnlockSecret,
                        onApplyMatrixPreset = onApplyMatrixPreset,
                        onApplyGhostPreset = onApplyGhostPreset,
                        onApplyImportedSettings = onApplyImportedSettings,
                        effectiveUpdateRepo = effectiveUpdateRepo,
                        updateCheckState = updateCheckState,
                        onToggleAutoCheckUpdates = onToggleAutoCheckUpdates,
                        onCheckForUpdates = onCheckForUpdates,
                        onSaveUpdateRepoOverride = onSaveUpdateRepoOverride,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onToggleAutoPingOnResume = onToggleAutoPingOnResume,
                        onToggleLowDataMode = onToggleLowDataMode,
                        onToggleVpnFallback = onToggleVpnFallback,
                        onToggleKeepScreenOn = onToggleKeepScreenOn,
                        onToggleBackgroundService = onToggleBackgroundService,
                        onToggleDialTelemetry = onToggleDialTelemetry,
                        onToggleHaptics = onToggleHaptics,
                        onOpenDevTab = {
                            if (devOptionsUnlocked) {
                                updateTab(4)
                            }
                        },
                        onOpenLastCrashReport = onOpenLastCrashReport
                    )

                    4 -> if (devOptionsUnlocked) {
                        DevOptionsTabContent(
                            appSettings = appSettings,
                            liveSnapshot = liveSnapshot,
                            forcedVisualState = devForcedVisualState,
                            chaosModeEnabled = devChaosMode,
                            lastCrashReport = lastCrashReport,
                            totalCrashCount = totalCrashCount,
                            onSetForceOffline = onSetDevForceOffline,
                            onSetFlakyMode = onSetDevFlakyMode,
                            onSetForcedVisualState = onSetDevForcedVisualState,
                            onSelectPingInterval = onSelectPingInterval,
                            onSelectPingTimeout = onSelectPingTimeout,
                            onClearDevOverrides = onClearDevOverrides,
                            onResetSessionStats = onResetSessionStats,
                            onSetChaosMode = onSetDevChaosMode,
                            onUnlockAllBadges = onDevUnlockAllBadges,
                            onUnlockEverything = onDevUnlockEverything,
                            onUnlockSectorFurryMode = onUnlockSectorFurryMode,
                            onToggleFurryMode = onToggleFurryMode,
                            onApplyMaxFloofPreset = onApplyMaxFloofPreset,
                            onWipeProgress = onDevWipeProgress,
                            onSetTreatLevel = onDevSetTreatLevel,
                            onSetMewoCount = onDevSetMewoCount,
                            onSimulateCrashPopup = onSimulateCrashPopup,
                            onOpenLastCrashReport = onOpenLastCrashReport,
                            onClearCrashLogs = onClearCrashLogs,
                            onFactoryReset = onDevFactoryReset,
                            onHideDevTab = {
                                buildTapCount = 0
                                onLockDevOptions()
                                updateTab(3)
                            }
                        )
                    }
                }
            }

            if (isLandscape) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxHeight()
                            .testTag("settings_nav_rail")
                    ) {
                        val railColors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { updateTab(0) },
                            icon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_appearance), maxLines = 1) },
                            colors = railColors,
                            modifier = Modifier.testTag("tab_appearance")
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { updateTab(1) },
                            icon = { Icon(Icons.Outlined.NetworkCheck, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_networking), maxLines = 1) },
                            colors = railColors,
                            modifier = Modifier.testTag("tab_networking")
                        )
                        NavigationRailItem(
                            selected = selectedTab == 2,
                            onClick = { updateTab(2) },
                            icon = { Icon(Icons.Outlined.Pets, contentDescription = null) },
                            label = {
                                Text(
                                    stringResource(
                                        if (appSettings.furryModeEnabled) R.string.tab_mewo_furry else R.string.tab_mewo
                                    ),
                                    maxLines = 1
                                )
                            },
                            colors = railColors,
                            modifier = Modifier.testTag("tab_mewo")
                        )
                        NavigationRailItem(
                            selected = selectedTab == 3,
                            onClick = { updateTab(3) },
                            icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_about), maxLines = 1) },
                            colors = railColors,
                            modifier = Modifier.testTag("tab_about")
                        )
                        if (devOptionsUnlocked) {
                            NavigationRailItem(
                                selected = selectedTab == 4,
                                onClick = { updateTab(4) },
                                icon = {
                                    Icon(
                                        Icons.Outlined.BugReport,
                                        contentDescription = null,
                                        tint = if (selectedTab == 4) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.error
                                    )
                                },
                                label = {
                                    Text(
                                        stringResource(R.string.tab_dev),
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.testTag("tab_dev")
                            )
                        }
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outline)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                                .verticalScroll(scrollState)
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            RenderTabContent()
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.primary,
                        edgePadding = 12.dp,
                        indicator = { tabPositions ->
                            if (selectedTab in tabPositions.indices) {
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                    color = if (selectedTab == 4) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        divider = {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { updateTab(0) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("tab_appearance"),
                            text = {
                                Text(
                                    text = stringResource(R.string.tab_appearance),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { updateTab(1) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("tab_networking"),
                            text = {
                                Text(
                                    text = stringResource(R.string.tab_networking),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { updateTab(2) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("tab_mewo"),
                            text = {
                                Text(
                                    text = stringResource(
                                        if (appSettings.furryModeEnabled) R.string.tab_mewo_furry else R.string.tab_mewo
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 3,
                            onClick = { updateTab(3) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("tab_about"),
                            text = {
                                Text(
                                    text = stringResource(R.string.tab_about),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        )
                        if (devOptionsUnlocked) {
                            Tab(
                                selected = selectedTab == 4,
                                onClick = { updateTab(4) },
                                selectedContentColor = MaterialTheme.colorScheme.error,
                                unselectedContentColor = MaterialTheme.colorScheme.error.copy(alpha = 0.78f),
                                modifier = Modifier.testTag("tab_dev"),
                                text = {
                                    Text(
                                        text = stringResource(R.string.tab_dev),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        RenderTabContent()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceTabContent(
    selectedPreset: AccentColorPreset,
    selectedBackgroundStyle: BackgroundStyle,
    selectedDialRingStyle: DialRingStyle,
    dialBreathingEnabled: Boolean,
    hapticsEnabled: Boolean,
    keepScreenOnEnabled: Boolean,
    showControllerHud: Boolean,
    catEarsEnabled: Boolean,
    dialWhiskersEnabled: Boolean,
    dialStarlightAuraEnabled: Boolean,
    dialKittyHaloEnabled: Boolean,
    dialPawWatermarkEnabled: Boolean,
    showDialTelemetry: Boolean,
    showHomeMoodBanner: Boolean,
    treatHappiness: Int,
    onlineChimeEnabled: Boolean,
    showMewoCounter: Boolean,
    showMewoCornerButton: Boolean,
    cardShapeStyle: CardShapeStyle,
    dialScalePreset: DialScalePreset,
    animationSpeedMode: AnimationSpeedMode,
    statusLabelMode: StatusLabelMode,
    dialCenterGlowEnabled: Boolean,
    rainbowModeEnabled: Boolean,
    rainbowSecretUnlocked: Boolean,
    autoPingOnResume: Boolean,
    lowDataMode: Boolean,
    showHomeGradeChip: Boolean,
    showHomeResetButton: Boolean,
    mewoTapStep: Int,
    mewoSoundOnTapEnabled: Boolean,
    randomMewoVoicesEnabled: Boolean,
    unlockedBadgeIds: Set<String>,
    onSelectPreset: (AccentColorPreset) -> Unit,
    onSelectBackgroundStyle: (BackgroundStyle) -> Unit,
    onSelectDialRingStyle: (DialRingStyle) -> Unit,
    onToggleDialBreathing: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleControllerHud: (Boolean) -> Unit,
    onToggleCatEars: (Boolean) -> Unit,
    onToggleDialWhiskers: (Boolean) -> Unit,
    onToggleDialStarlightAura: (Boolean) -> Unit,
    onToggleDialKittyHalo: (Boolean) -> Unit,
    onToggleDialPawWatermark: (Boolean) -> Unit,
    onToggleDialTelemetry: (Boolean) -> Unit,
    onToggleHomeMoodBanner: (Boolean) -> Unit,
    onToggleOnlineChime: (Boolean) -> Unit,
    onToggleShowMewoCounter: (Boolean) -> Unit,
    onToggleShowMewoCornerButton: (Boolean) -> Unit,
    onSelectCardShape: (CardShapeStyle) -> Unit,
    onSelectDialScale: (DialScalePreset) -> Unit,
    onSelectAnimationSpeed: (AnimationSpeedMode) -> Unit,
    onSelectStatusLabelMode: (StatusLabelMode) -> Unit,
    onToggleDialCenterGlow: (Boolean) -> Unit,
    onToggleRainbowMode: (Boolean) -> Unit,
    onToggleAutoPingOnResume: (Boolean) -> Unit,
    onToggleLowDataMode: (Boolean) -> Unit,
    onToggleShowHomeGradeChip: (Boolean) -> Unit,
    onToggleShowHomeResetButton: (Boolean) -> Unit,
    onSelectMewoTapStep: (Int) -> Unit,
    onToggleMewoSoundOnTap: (Boolean) -> Unit,
    onToggleRandomMewoVoices: (Boolean) -> Unit,
    onNavigateToBadges: () -> Unit
) {
    val whiskersUnlocked = BadgeUnlocks.isDialWhiskersUnlocked(unlockedBadgeIds)
    val starlightUnlocked = BadgeUnlocks.isDialStarlightAuraUnlocked(unlockedBadgeIds)
    val kittyHaloUnlocked = BadgeUnlocks.isDialKittyHaloUnlocked(unlockedBadgeIds)
    val pawWatermarkUnlocked = BadgeUnlocks.isDialPawWatermarkUnlocked(unlockedBadgeIds)
    val randomVoicesUnlocked = BadgeUnlocks.isRandomCatVoiceUnlocked(unlockedBadgeIds)
    val homeMoodUnlocked = BadgeUnlocks.isHomeMoodBannerUnlocked(unlockedBadgeIds)
    val onlineChimeUnlocked = BadgeUnlocks.isOnlineChimeUnlocked(unlockedBadgeIds)
    val haptics = LocalHapticFeedback.current
    var lockedEffectBadge by remember { mutableStateOf<MewoBadgeId?>(null) }

    var previewWhiskers by remember { mutableStateOf(false) }
    var previewStarlightAura by remember { mutableStateOf(false) }
    var previewKittyHalo by remember { mutableStateOf(false) }
    var previewPawWatermark by remember { mutableStateOf(false) }
    var previewHomeMood by remember { mutableStateOf(false) }

    val effectivePreviewWhiskers = (dialWhiskersEnabled && whiskersUnlocked) || (!whiskersUnlocked && previewWhiskers)
    val effectivePreviewStarlight = (dialStarlightAuraEnabled && starlightUnlocked) || (!starlightUnlocked && previewStarlightAura)
    val effectivePreviewHalo = (dialKittyHaloEnabled && kittyHaloUnlocked) || (!kittyHaloUnlocked && previewKittyHalo)
    val effectivePreviewPaw = (dialPawWatermarkEnabled && pawWatermarkUnlocked) || (!pawWatermarkUnlocked && previewPawWatermark)
    val hasLockedEffectsPreview = (!whiskersUnlocked && previewWhiskers) ||
        (!starlightUnlocked && previewStarlightAura) ||
        (!kittyHaloUnlocked && previewKittyHalo) ||
        (!pawWatermarkUnlocked && previewPawWatermark)

    AppearanceDialStyleCard(
        selectedPreset = selectedPreset,
        selectedDialRingStyle = selectedDialRingStyle,
        catEarsEnabled = catEarsEnabled,
        dialWhiskersEnabled = effectivePreviewWhiskers,
        dialStarlightAuraEnabled = effectivePreviewStarlight,
        dialKittyHaloEnabled = effectivePreviewHalo,
        dialPawWatermarkEnabled = effectivePreviewPaw,
        hasLockedEffectsPreview = hasLockedEffectsPreview,
        onClearEffectsPreview = {
            previewWhiskers = false
            previewStarlightAura = false
            previewKittyHalo = false
            previewPawWatermark = false
        },
        unlockedBadgeIds = unlockedBadgeIds,
        onSelectDialRingStyle = onSelectDialRingStyle,
        onNavigateToBadges = onNavigateToBadges
    )

    AppearanceWidgetsCard()

    SettingsCard {
        Text(
            text = stringResource(R.string.appearance_effects_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingSwitchRow(
            title = stringResource(R.string.appearance_cat_ears_title),
            subtitle = stringResource(R.string.appearance_cat_ears_desc),
            checked = catEarsEnabled,
            onCheckedChange = onToggleCatEars
        )
        Spacer(modifier = Modifier.height(8.dp))
        LockedCapableSwitchRow(
            title = stringResource(R.string.appearance_whiskers_title),
            subtitle = stringResource(R.string.appearance_whiskers_desc),
            checked = dialWhiskersEnabled && whiskersUnlocked,
            unlocked = whiskersUnlocked,
            isTesting = !whiskersUnlocked && previewWhiskers,
            requiredBadge = MewoBadgeId.NIGHT_OWL,
            onCheckedChange = onToggleDialWhiskers,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                previewWhiskers = !previewWhiskers
                lockedEffectBadge = MewoBadgeId.NIGHT_OWL
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        LockedCapableSwitchRow(
            title = stringResource(R.string.appearance_starlight_aura_title),
            subtitle = stringResource(R.string.appearance_starlight_aura_desc),
            checked = dialStarlightAuraEnabled && starlightUnlocked,
            unlocked = starlightUnlocked,
            isTesting = !starlightUnlocked && previewStarlightAura,
            requiredBadge = MewoBadgeId.LASER_POUNCER,
            onCheckedChange = onToggleDialStarlightAura,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                previewStarlightAura = !previewStarlightAura
                lockedEffectBadge = MewoBadgeId.LASER_POUNCER
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        LockedCapableSwitchRow(
            title = stringResource(R.string.appearance_kitty_halo_title),
            subtitle = stringResource(R.string.appearance_kitty_halo_desc),
            checked = dialKittyHaloEnabled && kittyHaloUnlocked,
            unlocked = kittyHaloUnlocked,
            isTesting = !kittyHaloUnlocked && previewKittyHalo,
            requiredBadge = MewoBadgeId.WHISKER_JUMPER,
            onCheckedChange = onToggleDialKittyHalo,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                previewKittyHalo = !previewKittyHalo
                lockedEffectBadge = MewoBadgeId.WHISKER_JUMPER
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        LockedCapableSwitchRow(
            title = stringResource(R.string.appearance_paw_watermark_title),
            subtitle = stringResource(R.string.appearance_paw_watermark_desc),
            checked = dialPawWatermarkEnabled && pawWatermarkUnlocked,
            unlocked = pawWatermarkUnlocked,
            isTesting = !pawWatermarkUnlocked && previewPawWatermark,
            requiredBadge = MewoBadgeId.COLOR_COLLECTOR,
            onCheckedChange = onToggleDialPawWatermark,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                previewPawWatermark = !previewPawWatermark
                lockedEffectBadge = MewoBadgeId.COLOR_COLLECTOR
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingSwitchRow(
            title = stringResource(R.string.appearance_dial_telemetry_title),
            subtitle = stringResource(R.string.appearance_dial_telemetry_desc),
            checked = showDialTelemetry,
            onCheckedChange = onToggleDialTelemetry
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingSwitchRow(
            title = stringResource(R.string.appearance_breathing_title),
            subtitle = stringResource(R.string.appearance_breathing_desc),
            checked = dialBreathingEnabled,
            onCheckedChange = onToggleDialBreathing
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingSwitchRow(
            title = stringResource(R.string.appearance_haptics_title),
            subtitle = stringResource(R.string.appearance_haptics_desc),
            checked = hapticsEnabled,
            onCheckedChange = onToggleHaptics
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingSwitchRow(
            title = stringResource(R.string.appearance_keep_screen_on_title),
            subtitle = stringResource(R.string.appearance_keep_screen_on_desc),
            checked = keepScreenOnEnabled,
            onCheckedChange = onToggleKeepScreenOn
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingSwitchRow(
            title = stringResource(R.string.appearance_controller_hud_title),
            subtitle = stringResource(R.string.appearance_controller_hud_desc),
            checked = showControllerHud,
            onCheckedChange = onToggleControllerHud
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingSwitchRow(
            title = stringResource(R.string.appearance_show_mewo_title),
            subtitle = stringResource(R.string.appearance_show_mewo_desc),
            checked = showMewoCounter,
            onCheckedChange = onToggleShowMewoCounter
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingSwitchRow(
            title = stringResource(R.string.appearance_mewo_corner_title),
            subtitle = stringResource(R.string.appearance_mewo_corner_desc),
            checked = showMewoCornerButton,
            onCheckedChange = onToggleShowMewoCornerButton
        )
        Spacer(modifier = Modifier.height(8.dp))
        LockedCapableSwitchRow(
            title = stringResource(R.string.appearance_home_mood_title),
            subtitle = stringResource(R.string.appearance_home_mood_desc),
            checked = showHomeMoodBanner && homeMoodUnlocked,
            unlocked = homeMoodUnlocked,
            isTesting = !homeMoodUnlocked && previewHomeMood,
            requiredBadge = MewoBadgeId.DRUMMER_PAW,
            onCheckedChange = onToggleHomeMoodBanner,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                previewHomeMood = !previewHomeMood
                lockedEffectBadge = MewoBadgeId.DRUMMER_PAW
            }
        )
        AnimatedVisibility(visible = !homeMoodUnlocked && previewHomeMood) {
            val moodLabel = when {
                treatHappiness <= 40 -> stringResource(R.string.home_mood_hungry)
                treatHappiness >= 80 -> stringResource(R.string.home_mood_happy)
                else -> stringResource(R.string.home_mood_cozy)
            }
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .padding(vertical = 6.dp)
                    .testTag("home_mood_pill_preview")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Pets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.home_mood_pill_text, treatHappiness, moodLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        SettingSwitchRow(
            title = stringResource(R.string.appearance_sound_tap_title),
            subtitle = stringResource(R.string.appearance_sound_tap_desc),
            checked = mewoSoundOnTapEnabled,
            onCheckedChange = onToggleMewoSoundOnTap
        )
        Spacer(modifier = Modifier.height(8.dp))
        LockedCapableSwitchRow(
            title = stringResource(R.string.appearance_random_voices_title),
            subtitle = stringResource(R.string.appearance_random_voices_desc),
            checked = randomMewoVoicesEnabled && randomVoicesUnlocked,
            unlocked = randomVoicesUnlocked,
            isTesting = false,
            requiredBadge = MewoBadgeId.FULL_TUMMY,
            onCheckedChange = onToggleRandomMewoVoices,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                MewoAudioPlayer.playTapSound(randomVoicesEnabled = true)
                lockedEffectBadge = MewoBadgeId.FULL_TUMMY
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        LockedCapableSwitchRow(
            title = stringResource(R.string.appearance_online_chime_title),
            subtitle = stringResource(R.string.appearance_online_chime_desc),
            checked = onlineChimeEnabled && onlineChimeUnlocked,
            unlocked = onlineChimeUnlocked,
            isTesting = false,
            requiredBadge = MewoBadgeId.NETWORK_EXPLORER,
            onCheckedChange = onToggleOnlineChime,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                MewoAudioPlayer.playOnlineChime()
                lockedEffectBadge = MewoBadgeId.NETWORK_EXPLORER
            }
        )

        AnimatedVisibility(visible = lockedEffectBadge != null) {
            val req = lockedEffectBadge
            if (req != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                R.string.badge_locked_hint,
                                req.title,
                                req.requirement
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        OutlinedButton(
                            onClick = onNavigateToBadges,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = stringResource(R.string.badge_go_to_badges),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    SettingsCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.appearance_background_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.appearance_background_desc),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BackgroundStyle.entries.forEach { style ->
                val isSelected = style == selectedBackgroundStyle
                val previewBg = when (style) {
                    BackgroundStyle.TINTED_DARK -> selectedPreset.darkBackground
                    BackgroundStyle.AMOLED_BLACK -> PureBlack
                    BackgroundStyle.SLATE_MIDNIGHT -> SlateMidnightBg
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 56.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(
                            role = Role.RadioButton,
                            onClick = { onSelectBackgroundStyle(style) }
                        )
                        .testTag("bg_style_${style.name.lowercase()}"),
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        MaterialTheme.colorScheme.background
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) selectedPreset.color else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(26.dp),
                                shape = CircleShape,
                                color = previewBg,
                                border = BorderStroke(1.5.dp, selectedPreset.color)
                            ) {}
                            Column {
                                Text(
                                    text = style.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = style.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = selectedPreset.color
                            )
                        }
                    }
                }
            }
        }
    }

    AppearanceThemeBundlesCard(
        selectedPreset = selectedPreset,
        selectedBackgroundStyle = selectedBackgroundStyle,
        unlockedBadgeIds = unlockedBadgeIds,
        onApplyThemeBundle = { accent, bg, dialStyle ->
            onSelectPreset(accent)
            onSelectBackgroundStyle(bg)
            onSelectDialRingStyle(dialStyle)
        }
    )

    AppearanceAdvancedCard(
        cardShapeStyle = cardShapeStyle,
        dialScalePreset = dialScalePreset,
        animationSpeedMode = animationSpeedMode,
        statusLabelMode = statusLabelMode,
        dialCenterGlowEnabled = dialCenterGlowEnabled,
        rainbowModeEnabled = rainbowModeEnabled,
        rainbowSecretUnlocked = rainbowSecretUnlocked,
        onSelectCardShape = onSelectCardShape,
        onSelectDialScale = onSelectDialScale,
        onSelectAnimationSpeed = onSelectAnimationSpeed,
        onSelectStatusLabelMode = onSelectStatusLabelMode,
        onToggleDialCenterGlow = onToggleDialCenterGlow,
        onToggleRainbowMode = onToggleRainbowMode
    )

    SettingsUsefulControlsCard(
        autoPingOnResume = autoPingOnResume,
        lowDataMode = lowDataMode,
        showHomeGradeChip = showHomeGradeChip,
        showHomeResetButton = showHomeResetButton,
        mewoTapStep = mewoTapStep,
        onToggleAutoPingOnResume = onToggleAutoPingOnResume,
        onToggleLowDataMode = onToggleLowDataMode,
        onToggleShowHomeGradeChip = onToggleShowHomeGradeChip,
        onToggleShowHomeResetButton = onToggleShowHomeResetButton,
        onSelectMewoTapStep = onSelectMewoTapStep
    )

    var selectedCategory by remember { mutableStateOf(AccentColorCategory.ALL) }
    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == AccentColorCategory.ALL) {
            AccentColorPreset.entries
        } else {
            AccentColorPreset.entries.filter { it.category == selectedCategory }
        }
    }

    SettingsCard {
        Text(
            text = stringResource(R.string.appearance_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.appearance_section_desc),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AccentColorCategory.entries.forEach { category ->
                val isCatSelected = category == selectedCategory
                FilterChip(
                    selected = isCatSelected,
                    onClick = { selectedCategory = category },
                    label = {
                        Text(
                            text = category.displayName,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.background,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("color_cat_${category.name.lowercase()}")
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            filteredPresets.forEach { preset ->
                AccentColorOptionRow(
                    preset = preset,
                    isSelected = preset == selectedPreset,
                    onClick = { onSelectPreset(preset) }
                )
            }
        }
    }
}

@Composable
private fun AccentColorOptionRow(
    preset: AccentColorPreset,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(
                role = Role.RadioButton,
                onClick = onClick
            )
            .testTag("accent_${preset.name.lowercase()}"),
        shape = MaterialTheme.shapes.small,
        color = if (isSelected) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.background
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) preset.color else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(preset.color)
                )
                Column {
                    Text(
                        text = preset.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = preset.hexLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = preset.color
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetworkingTabContent(
    appSettings: AppSettings,
    liveSnapshot: LiveMonitorSnapshot,
    endpointProbeResults: List<Pair<PingTarget, PingResult>>,
    isProbingEndpoints: Boolean,
    onRunEndpointProbe: () -> Unit,
    dnsBenchmarkResults: List<DnsResolverResult>,
    isBenchmarkingDns: Boolean,
    onRunDnsBenchmark: () -> Unit,
    jitterBurstReport: JitterBurstReport?,
    isRunningJitterBurst: Boolean,
    onRunJitterBurst: () -> Unit,
    customHostProbeResult: CustomHostProbeResult?,
    isProbingCustomHost: Boolean,
    onProbeCustomHost: (String, Int) -> Unit,
    onSelectPingInterval: (Int) -> Unit,
    onSelectPingTimeout: (Int) -> Unit,
    onSelectPingTarget: (PingTarget) -> Unit,
    onToggleVpnFallback: (Boolean) -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    onResetSessionStats: () -> Unit,
    onPingNow: () -> Unit
) {
    val context = LocalContext.current

    SettingsCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.NetworkCheck,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.networking_diagnostics_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(14.dp))

        val statusLabel = when (liveSnapshot.visualState) {
            ConnectionVisualState.ONLINE -> stringResource(R.string.status_online_title)
            ConnectionVisualState.CONNECTING -> stringResource(R.string.status_connecting_subtitle)
            ConnectionVisualState.OFFLINE -> stringResource(R.string.status_offline_title)
            ConnectionVisualState.STOPPED -> stringResource(R.string.status_stopped_subtitle)
        }
        val speedValue = if (liveSnapshot.wifiSpeedMbps > 0) {
            val lines = WifiSpeedUtils.wifiMbpsToSignalArcs(liveSnapshot.wifiSpeedMbps).size
            stringResource(R.string.networking_speed_value, liveSnapshot.wifiSpeedMbps, lines)
        } else {
            stringResource(R.string.networking_speed_none)
        }
        val pingValue = when {
            liveSnapshot.visualState == ConnectionVisualState.STOPPED ->
                stringResource(R.string.status_stopped_title)

            liveSnapshot.visualState == ConnectionVisualState.CONNECTING ->
                stringResource(R.string.networking_ping_pending)

            liveSnapshot.lastPingLatencyMs != null ->
                stringResource(R.string.networking_ping_ok, liveSnapshot.lastPingLatencyMs)

            else -> stringResource(R.string.networking_ping_fail)
        }

        DiagnosticRow(stringResource(R.string.networking_status_label), statusLabel)
        DiagnosticRow(stringResource(R.string.networking_wifi_speed_label), speedValue)
        DiagnosticRow(stringResource(R.string.networking_ping_label), pingValue)
        liveSnapshot.wifiDetails.frequencyLabel?.let { band ->
            DiagnosticRow(stringResource(R.string.networking_band_label), band)
        }
        liveSnapshot.wifiDetails.rssiLabel?.let { rssi ->
            DiagnosticRow(stringResource(R.string.networking_rssi_label), rssi)
        }
        liveSnapshot.wifiDetails.localIp?.let { ip ->
            DiagnosticRow(stringResource(R.string.networking_ip_label), ip)
        }
        if (liveSnapshot.lastPingDetail.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = liveSnapshot.lastPingDetail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPingNow,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("ping_now_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = stringResource(R.string.action_ping_now),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                    }
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("wifi_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Wifi,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = stringResource(R.string.action_wifi_settings),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    NetworkingPingHistoryCard(recentPingHistory = liveSnapshot.recentPingHistory)

    NetworkingLatencyChartCard(recentPingHistory = liveSnapshot.recentPingHistory)

    NetworkingSessionCard(
        liveSnapshot = liveSnapshot,
        onResetSession = onResetSessionStats
    )

    NetworkingInspectorCard(liveSnapshot = liveSnapshot)

    NetworkingQualityDnsCard(
        liveSnapshot = liveSnapshot,
        dnsResults = dnsBenchmarkResults,
        isBenchmarkingDns = isBenchmarkingDns,
        onRunDnsBenchmark = onRunDnsBenchmark
    )

    NetworkingEndpointProbeCard(
        probeResults = endpointProbeResults,
        isProbing = isProbingEndpoints,
        onRunProbe = onRunEndpointProbe
    )

    NetworkingSpeedBurstCard(
        liveSnapshot = liveSnapshot,
        burstReport = jitterBurstReport,
        isRunningBurst = isRunningJitterBurst,
        onRunBurst = onRunJitterBurst
    )

    NetworkingHostPingCard(
        probeResult = customHostProbeResult,
        isProbing = isProbingCustomHost,
        onProbeHost = onProbeCustomHost
    )

    SettingsCard {
        Text(
            text = stringResource(R.string.networking_controls_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.networking_interval_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(3, 5, 10, 15).forEach { seconds ->
                val selected = appSettings.pingIntervalSeconds == seconds
                SettingChoiceChip(
                    label = "${seconds}s",
                    selected = selected,
                    onClick = { onSelectPingInterval(seconds) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.networking_target_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PingTarget.entries.forEach { target ->
                SettingChoiceChip(
                    label = target.label,
                    selected = appSettings.pingTarget == target,
                    onClick = { onSelectPingTarget(target) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.networking_timeout_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(2500 to "2.5s", 4000 to "4s", 6000 to "6s").forEach { (ms, label) ->
                SettingChoiceChip(
                    label = label,
                    selected = appSettings.pingTimeoutMs == ms,
                    onClick = { onSelectPingTimeout(ms) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(modifier = Modifier.height(10.dp))

        SettingSwitchRow(
            title = stringResource(R.string.networking_vpn_fallback_title),
            subtitle = stringResource(R.string.networking_vpn_fallback_desc),
            checked = appSettings.allowVpnFallback,
            onCheckedChange = onToggleVpnFallback
        )

        Spacer(modifier = Modifier.height(10.dp))

        SettingSwitchRow(
            title = stringResource(R.string.networking_bg_service_title),
            subtitle = stringResource(R.string.networking_bg_service_desc),
            checked = appSettings.backgroundServiceEnabled,
            onCheckedChange = onToggleBackgroundService
        )
    }
}

@Composable
private fun VersionTabContent(
    appSettings: AppSettings,
    unlockedBadgeCount: Int,
    liveSnapshot: LiveMonitorSnapshot,
    lastCrashReport: CrashReport?,
    totalCrashCount: Int,
    controllerSnapshot: ControllerSnapshot,
    isLandscapeLayout: Boolean,
    onSelectControllerPromptMode: (ControllerPromptMode) -> Unit,
    onOpenControllerPairing: () -> Unit,
    onRefreshControllers: () -> Unit,
    secretUnlocked: Boolean,
    devOptionsUnlocked: Boolean,
    buildTapCount: Int,
    onTapVersion: () -> Unit,
    onTapBuild: () -> Unit,
    onUnlockSecret: (MewoSecretId) -> Boolean = { false },
    onApplyMatrixPreset: () -> Unit = {},
    onApplyGhostPreset: () -> Unit = {},
    onApplyImportedSettings: (AppSettings) -> Unit = {},
    effectiveUpdateRepo: String = "",
    updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    onToggleAutoCheckUpdates: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onSaveUpdateRepoOverride: (String) -> Boolean = { false },
    onOpenUpdateDialog: (AppUpdateRelease) -> Unit = {},
    onToggleAutoPingOnResume: (Boolean) -> Unit = {},
    onToggleLowDataMode: (Boolean) -> Unit = {},
    onToggleVpnFallback: (Boolean) -> Unit = {},
    onToggleKeepScreenOn: (Boolean) -> Unit = {},
    onToggleBackgroundService: (Boolean) -> Unit = {},
    onToggleDialTelemetry: (Boolean) -> Unit = {},
    onToggleHaptics: (Boolean) -> Unit = {},
    onOpenDevTab: () -> Unit,
    onOpenLastCrashReport: () -> Unit
) {
    val appName = stringResource(R.string.app_name)
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    var copiedDiagnostics by remember { mutableStateOf(false) }
    var thanksTapCount by remember { mutableIntStateOf(0) }
    var appIdTapCount by rememberSaveable { mutableIntStateOf(0) }
    var sdkTapCount by rememberSaveable { mutableIntStateOf(0) }
    var rowSecretFeedback by remember { mutableStateOf<String?>(null) }
    var activeHiddenPanel by remember { mutableStateOf<HiddenAboutPanel?>(null) }

    val matrixUnlockedText = stringResource(R.string.about_app_id_secret_unlocked)
    val ghostUnlockedText = stringResource(R.string.about_sdk_secret_unlocked)

    LaunchedEffect(copiedDiagnostics) {
        if (copiedDiagnostics) {
            delay(2000L)
            copiedDiagnostics = false
        }
    }

    LaunchedEffect(rowSecretFeedback) {
        if (rowSecretFeedback != null) {
            delay(3200L)
            rowSecretFeedback = null
        }
    }

    SettingsCard {
        Row(
            modifier = Modifier.testTag("about_thank_you_card"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Pets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.about_thank_you, appName),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    SettingsCard {
        Column(modifier = Modifier.testTag("about_crash_guard_card")) {
            Text(
                text = stringResource(R.string.about_crash_guard_title),
                style = MaterialTheme.typography.titleMedium,
                color = if (lastCrashReport != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (lastCrashReport == null) {
                    stringResource(R.string.about_crash_guard_clean)
                } else {
                    stringResource(
                        R.string.about_crash_guard_recorded,
                        totalCrashCount.coerceAtLeast(1),
                        lastCrashReport.exceptionClass,
                        lastCrashReport.formattedTimestamp()
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (lastCrashReport != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenLastCrashReport,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("about_open_crash_guide_button")
                ) {
                    Text(
                        text = stringResource(R.string.about_crash_guard_open_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    SettingsCard {
        Column(modifier = Modifier.testTag("about_snapshot_card")) {
            Text(
                text = stringResource(R.string.about_snapshot_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            DiagnosticRow(
                stringResource(R.string.about_snapshot_badges),
                "$unlockedBadgeCount / ${MewoBadgeId.entries.size}"
            )
            DiagnosticRow(
                stringResource(R.string.about_snapshot_mewos),
                appSettings.mewoCount.toString()
            )
            DiagnosticRow(
                stringResource(R.string.about_snapshot_target),
                appSettings.pingTarget.label
            )
        }
    }

    ControllerSupportCard(
        controllerSnapshot = controllerSnapshot,
        showControllerHud = appSettings.showControllerHud,
        promptMode = appSettings.controllerPromptMode,
        onSelectPromptMode = onSelectControllerPromptMode,
        onOpenPairingDialog = onOpenControllerPairing,
        onRefreshDevices = onRefreshControllers
    )

    SettingsCard {
        Column(modifier = Modifier.testTag("about_layout_status_card")) {
            Text(
                text = stringResource(R.string.about_device_layout_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            DiagnosticRow(
                stringResource(R.string.about_layout_mode_label),
                stringResource(
                    if (isLandscapeLayout) R.string.about_layout_landscape else R.string.about_layout_portrait
                )
            )
            DiagnosticRow(
                stringResource(R.string.about_controllers_label),
                controllerSnapshot.controllers.size.toString()
            )
        }
    }

    SettingsCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.about_app_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        DiagnosticRow(
            label = stringResource(R.string.about_version_label),
            value = BuildConfig.VERSION_NAME,
            onClick = onTapVersion,
            testTag = "about_version_row"
        )
        DiagnosticRow(
            label = stringResource(R.string.about_build_label),
            value = BuildConfig.VERSION_CODE.toString(),
            onClick = onTapBuild,
            testTag = "about_build_row"
        )
        DiagnosticRow(
            label = stringResource(R.string.about_package_label),
            value = BuildConfig.APPLICATION_ID,
            onClick = {
                appIdTapCount++
                if (appIdTapCount >= 7) {
                    appIdTapCount = 0
                    val fresh = onUnlockSecret(MewoSecretId.MATRIX_HACKER)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (fresh) {
                        rowSecretFeedback = matrixUnlockedText
                    }
                    activeHiddenPanel = HiddenAboutPanel.APP_ADVANCED
                }
            },
            testTag = "about_package_row"
        )
        DiagnosticRow(
            label = stringResource(R.string.about_android_sdk_label),
            value = "API ${Build.VERSION.SDK_INT}",
            onClick = {
                sdkTapCount++
                if (sdkTapCount >= 7) {
                    sdkTapCount = 0
                    val fresh = onUnlockSecret(MewoSecretId.GHOST_MINIMAL)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (fresh) {
                        rowSecretFeedback = ghostUnlockedText
                    }
                    activeHiddenPanel = HiddenAboutPanel.SDK_ADVANCED
                }
            },
            testTag = "about_android_sdk_row"
        )
        activeHiddenPanel?.let { panel ->
            AboutAdvancedSettingsDialog(
                panel = panel,
                appSettings = appSettings,
                onToggleAutoPingOnResume = onToggleAutoPingOnResume,
                onToggleLowDataMode = onToggleLowDataMode,
                onToggleVpnFallback = onToggleVpnFallback,
                onToggleKeepScreenOn = onToggleKeepScreenOn,
                onToggleBackgroundService = onToggleBackgroundService,
                onToggleDialTelemetry = onToggleDialTelemetry,
                onToggleHaptics = onToggleHaptics,
                onApplyMatrixPreset = onApplyMatrixPreset,
                onApplyGhostPreset = onApplyGhostPreset,
                onDismiss = { activeHiddenPanel = null }
            )
        }
        AnimatedVisibility(visible = devOptionsUnlocked) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.about_dev_unlocked_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                OutlinedButton(
                    onClick = onOpenDevTab,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("about_open_dev_tab_button")
                ) {
                    Text(
                        text = stringResource(R.string.about_dev_open_button),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        AnimatedVisibility(visible = rowSecretFeedback != null) {
            Text(
                text = rowSecretFeedback.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .testTag("about_row_secret_feedback")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                val summary = buildString {
                    appendLine("mewo Diagnostics")
                    appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine("Status: ${liveSnapshot.visualState.name}")
                    appendLine("Wi-Fi Speed: ${liveSnapshot.wifiSpeedMbps} Mbps")
                    appendLine("Google Ping: ${liveSnapshot.lastPingLatencyMs?.let { "$it ms" } ?: "--"}")
                    liveSnapshot.wifiDetails.frequencyLabel?.let { appendLine("Band: $it") }
                    liveSnapshot.wifiDetails.rssiLabel?.let { appendLine("Signal: $it") }
                    liveSnapshot.wifiDetails.localIp?.let { appendLine("Local IP: $it") }
                    append("Android SDK: API ${Build.VERSION.SDK_INT}")
                }
                clipboardManager.setText(AnnotatedString(summary))
                copiedDiagnostics = true
            },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .testTag("about_copy_diagnostics_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = if (copiedDiagnostics) {
                    stringResource(R.string.about_copied_diagnostics)
                } else {
                    stringResource(R.string.about_copy_diagnostics)
                },
                style = MaterialTheme.typography.labelLarge
            )
        }
    }

    AboutAppUpdatesCard(
        appSettings = appSettings,
        effectiveRepo = effectiveUpdateRepo,
        updateCheckState = updateCheckState,
        onToggleAutoCheck = onToggleAutoCheckUpdates,
        onCheckNow = onCheckForUpdates,
        onSaveRepoOverride = onSaveUpdateRepoOverride,
        onOpenUpdateDialog = onOpenUpdateDialog
    )

    SettingsCard {
        Text(
            text = stringResource(R.string.about_rules_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RuleLine(stringResource(R.string.about_rule_3_lines))
            RuleLine(stringResource(R.string.about_rule_2_lines))
            RuleLine(stringResource(R.string.about_rule_1_line))
            RuleLine(stringResource(R.string.about_rule_wait))
            RuleLine(stringResource(R.string.about_rule_ping))
        }
    }

    SettingsCard {
        Text(
            text = stringResource(R.string.about_developers_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        DiagnosticRow(
            stringResource(R.string.about_creator_label),
            stringResource(R.string.about_dev_alexutu)
        )
        DiagnosticRow(
            stringResource(R.string.about_co_dev_label),
            stringResource(R.string.about_dev_gemini)
        )
        DiagnosticRow(
            stringResource(R.string.about_inspirator_label),
            stringResource(R.string.about_dev_mysticat)
        )
    }

    SettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        thanksTapCount++
                        if (thanksTapCount >= 7) {
                            thanksTapCount = 0
                            onUnlockSecret(MewoSecretId.MYSTICAT_SHRINE)
                        }
                    }
                )
                .testTag("about_special_thanks_card")
        ) {
            Text(
                text = stringResource(R.string.about_special_thanks_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.about_special_thanks_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("about_special_thanks_body")
            )
        }
    }

    AboutSecretsVaultCard(
        unlockedSecretIds = appSettings.unlockedSecretIds,
        liveSnapshot = liveSnapshot,
        onUnlockSecret = onUnlockSecret,
        onApplyMatrixPreset = onApplyMatrixPreset,
        onApplyGhostPreset = onApplyGhostPreset
    )

    SettingsBackupCard(
        appSettings = appSettings,
        onApplyImportedSettings = onApplyImportedSettings
    )

    AnimatedVisibility(
        visible = secretUnlocked,
        enter = fadeIn() + expandVertically()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("about_secret_cat_card"),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Pets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.about_secret_cat),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
    testTag: String? = null
) {
    val rowModifier = Modifier
        .fillMaxWidth()
        .let { base ->
            if (onClick != null) {
                base.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
            } else {
                base
            }
        }
        .let { base ->
            if (testTag != null) base.testTag(testTag) else base
        }
        .padding(vertical = 4.dp)

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SettingChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.minimumInteractiveComponentSize(),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.background,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline,
            selectedBorderColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.background,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

@Composable
private fun LockedCapableSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    unlocked: Boolean,
    isTesting: Boolean = false,
    requiredBadge: MewoBadgeId,
    onCheckedChange: (Boolean) -> Unit,
    onLockedClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .let { base ->
                if (!unlocked) {
                    base
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button, onClick = onLockedClick)
                } else {
                    base
                }
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (unlocked || isTesting) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = if (unlocked) {
                    subtitle
                } else {
                    stringResource(
                        R.string.badge_locked_hint,
                        requiredBadge.title,
                        requiredBadge.requirement
                    )
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (unlocked) {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.background,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = if (isTesting) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isTesting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Text(
                        text = stringResource(
                            if (isTesting) {
                                R.string.appearance_testing_active_button
                            } else {
                                R.string.appearance_test_button
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isTesting) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = if (isTesting) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun RuleLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
