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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Refresh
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
import com.example.badges.BadgeUnlocks
import com.example.badges.MewoBadgeId
import com.example.badges.PianoVoice
import com.example.monitor.CustomHostProbeResult
import com.example.monitor.DnsResolverResult
import com.example.monitor.JitterBurstReport
import com.example.monitor.LiveMonitorSnapshot
import com.example.monitor.PingResult
import com.example.monitor.WifiSpeedUtils
import com.example.settings.AppSettings
import com.example.settings.PingTarget
import com.example.ui.ConnectionVisualState
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.BackgroundStyle
import com.example.ui.theme.DialRingStyle
import com.example.ui.theme.PureBlack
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
    onToggleCatEars: (Boolean) -> Unit,
    onToggleDialWhiskers: (Boolean) -> Unit,
    onToggleDialStarlightAura: (Boolean) -> Unit,
    onToggleDialKittyHalo: (Boolean) -> Unit,
    onToggleDialTelemetry: (Boolean) -> Unit,
    onToggleHomeMoodBanner: (Boolean) -> Unit,
    onToggleOnlineChime: (Boolean) -> Unit,
    onToggleShowMewoCounter: (Boolean) -> Unit,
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
    onRecordMemoryStreak: (Int) -> Unit,
    onRecordBongoBeats: (Int) -> Unit,
    onToggleTurboLaser: (Boolean) -> Unit,
    onSelectPianoVoice: (PianoVoice) -> Unit,
    onPianoNotePlayed: (Int) -> Unit,
    secretCatUnlocked: Boolean,
    onUnlockSecretCat: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedTab by rememberSaveable(initialTabIndex) { mutableIntStateOf(initialTabIndex.coerceIn(0, 3)) }
    var versionTapCount by rememberSaveable { mutableIntStateOf(0) }
    var justUnlocked by rememberSaveable { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()
    val unlockedBadgeIds = BadgeUnlocks.effectiveUnlockedBadgeIds(
        settings = appSettings,
        peakWifiMbps = liveSnapshot.peakWifiMbps
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                divider = {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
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
                    onClick = { selectedTab = 1 },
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
                    onClick = { selectedTab = 2 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("tab_mewo"),
                    text = {
                        Text(
                            text = stringResource(R.string.tab_mewo),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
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
            }

            LaunchedEffect(selectedTab, justUnlocked) {
                if (selectedTab == 3 && justUnlocked > 0) {
                    scrollState.animateScrollTo(scrollState.maxValue)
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
                when (selectedTab) {
                    0 -> AppearanceTabContent(
                        selectedPreset = appSettings.accentPreset,
                        selectedBackgroundStyle = appSettings.backgroundStyle,
                        selectedDialRingStyle = appSettings.dialRingStyle,
                        dialBreathingEnabled = appSettings.dialBreathingEnabled,
                        hapticsEnabled = appSettings.hapticsEnabled,
                        catEarsEnabled = appSettings.catEarsEnabled,
                        dialWhiskersEnabled = appSettings.dialWhiskersEnabled,
                        dialStarlightAuraEnabled = appSettings.dialStarlightAuraEnabled,
                        dialKittyHaloEnabled = appSettings.dialKittyHaloEnabled,
                        showDialTelemetry = appSettings.showDialTelemetry,
                        showHomeMoodBanner = appSettings.showHomeMoodBanner,
                        onlineChimeEnabled = appSettings.onlineChimeEnabled,
                        showMewoCounter = appSettings.showMewoCounter,
                        mewoSoundOnTapEnabled = appSettings.mewoSoundOnTapEnabled,
                        randomMewoVoicesEnabled = appSettings.randomMewoVoicesEnabled,
                        unlockedBadgeIds = unlockedBadgeIds,
                        onSelectPreset = onSelectAccent,
                        onSelectBackgroundStyle = onSelectBackgroundStyle,
                        onSelectDialRingStyle = onSelectDialRingStyle,
                        onToggleDialBreathing = onToggleDialBreathing,
                        onToggleHaptics = onToggleHaptics,
                        onToggleCatEars = onToggleCatEars,
                        onToggleDialWhiskers = onToggleDialWhiskers,
                        onToggleDialStarlightAura = onToggleDialStarlightAura,
                        onToggleDialKittyHalo = onToggleDialKittyHalo,
                        onToggleDialTelemetry = onToggleDialTelemetry,
                        onToggleHomeMoodBanner = onToggleHomeMoodBanner,
                        onToggleOnlineChime = onToggleOnlineChime,
                        onToggleShowMewoCounter = onToggleShowMewoCounter,
                        onToggleMewoSoundOnTap = onToggleMewoSoundOnTap,
                        onToggleRandomMewoVoices = onToggleRandomMewoVoices,
                        onNavigateToBadges = { selectedTab = 2 }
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
                        onRecordMemoryStreak = onRecordMemoryStreak,
                        onRecordBongoBeats = onRecordBongoBeats,
                        onToggleTurboLaser = onToggleTurboLaser,
                        onSelectPianoVoice = onSelectPianoVoice,
                        onPianoNotePlayed = onPianoNotePlayed
                    )

                    3 -> VersionTabContent(
                        liveSnapshot = liveSnapshot,
                        secretUnlocked = secretCatUnlocked || versionTapCount >= 15,
                        onTapVersion = {
                            if (!secretCatUnlocked && versionTapCount < 15) {
                                versionTapCount++
                                if (versionTapCount >= 15) {
                                    onUnlockSecretCat()
                                    justUnlocked++
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceTabContent(
    selectedPreset: AccentColorPreset,
    selectedBackgroundStyle: BackgroundStyle,
    selectedDialRingStyle: DialRingStyle,
    dialBreathingEnabled: Boolean,
    hapticsEnabled: Boolean,
    catEarsEnabled: Boolean,
    dialWhiskersEnabled: Boolean,
    dialStarlightAuraEnabled: Boolean,
    dialKittyHaloEnabled: Boolean,
    showDialTelemetry: Boolean,
    showHomeMoodBanner: Boolean,
    onlineChimeEnabled: Boolean,
    showMewoCounter: Boolean,
    mewoSoundOnTapEnabled: Boolean,
    randomMewoVoicesEnabled: Boolean,
    unlockedBadgeIds: Set<String>,
    onSelectPreset: (AccentColorPreset) -> Unit,
    onSelectBackgroundStyle: (BackgroundStyle) -> Unit,
    onSelectDialRingStyle: (DialRingStyle) -> Unit,
    onToggleDialBreathing: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleCatEars: (Boolean) -> Unit,
    onToggleDialWhiskers: (Boolean) -> Unit,
    onToggleDialStarlightAura: (Boolean) -> Unit,
    onToggleDialKittyHalo: (Boolean) -> Unit,
    onToggleDialTelemetry: (Boolean) -> Unit,
    onToggleHomeMoodBanner: (Boolean) -> Unit,
    onToggleOnlineChime: (Boolean) -> Unit,
    onToggleShowMewoCounter: (Boolean) -> Unit,
    onToggleMewoSoundOnTap: (Boolean) -> Unit,
    onToggleRandomMewoVoices: (Boolean) -> Unit,
    onNavigateToBadges: () -> Unit
) {
    val whiskersUnlocked = BadgeUnlocks.isDialWhiskersUnlocked(unlockedBadgeIds)
    val starlightUnlocked = BadgeUnlocks.isDialStarlightAuraUnlocked(unlockedBadgeIds)
    val kittyHaloUnlocked = BadgeUnlocks.isDialKittyHaloUnlocked(unlockedBadgeIds)
    val randomVoicesUnlocked = BadgeUnlocks.isRandomCatVoiceUnlocked(unlockedBadgeIds)
    val homeMoodUnlocked = BadgeUnlocks.isHomeMoodBannerUnlocked(unlockedBadgeIds)
    val onlineChimeUnlocked = BadgeUnlocks.isOnlineChimeUnlocked(unlockedBadgeIds)
    val haptics = LocalHapticFeedback.current
    var lockedEffectBadge by remember { mutableStateOf<MewoBadgeId?>(null) }

    AppearanceDialStyleCard(
        selectedPreset = selectedPreset,
        selectedDialRingStyle = selectedDialRingStyle,
        catEarsEnabled = catEarsEnabled,
        dialWhiskersEnabled = dialWhiskersEnabled && whiskersUnlocked,
        dialStarlightAuraEnabled = dialStarlightAuraEnabled && starlightUnlocked,
        dialKittyHaloEnabled = dialKittyHaloEnabled && kittyHaloUnlocked,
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
            requiredBadge = MewoBadgeId.NIGHT_OWL,
            onCheckedChange = onToggleDialWhiskers,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                lockedEffectBadge = MewoBadgeId.NIGHT_OWL
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        LockedCapableSwitchRow(
            title = stringResource(R.string.appearance_starlight_aura_title),
            subtitle = stringResource(R.string.appearance_starlight_aura_desc),
            checked = dialStarlightAuraEnabled && starlightUnlocked,
            unlocked = starlightUnlocked,
            requiredBadge = MewoBadgeId.LASER_POUNCER,
            onCheckedChange = onToggleDialStarlightAura,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                lockedEffectBadge = MewoBadgeId.LASER_POUNCER
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        LockedCapableSwitchRow(
            title = stringResource(R.string.appearance_kitty_halo_title),
            subtitle = stringResource(R.string.appearance_kitty_halo_desc),
            checked = dialKittyHaloEnabled && kittyHaloUnlocked,
            unlocked = kittyHaloUnlocked,
            requiredBadge = MewoBadgeId.WHISKER_JUMPER,
            onCheckedChange = onToggleDialKittyHalo,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                lockedEffectBadge = MewoBadgeId.WHISKER_JUMPER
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
            title = stringResource(R.string.appearance_show_mewo_title),
            subtitle = stringResource(R.string.appearance_show_mewo_desc),
            checked = showMewoCounter,
            onCheckedChange = onToggleShowMewoCounter
        )
        Spacer(modifier = Modifier.height(8.dp))
        LockedCapableSwitchRow(
            title = stringResource(R.string.appearance_home_mood_title),
            subtitle = stringResource(R.string.appearance_home_mood_desc),
            checked = showHomeMoodBanner && homeMoodUnlocked,
            unlocked = homeMoodUnlocked,
            requiredBadge = MewoBadgeId.DRUMMER_PAW,
            onCheckedChange = onToggleHomeMoodBanner,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                lockedEffectBadge = MewoBadgeId.DRUMMER_PAW
            }
        )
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
            requiredBadge = MewoBadgeId.FULL_TUMMY,
            onCheckedChange = onToggleRandomMewoVoices,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                lockedEffectBadge = MewoBadgeId.FULL_TUMMY
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        LockedCapableSwitchRow(
            title = stringResource(R.string.appearance_online_chime_title),
            subtitle = stringResource(R.string.appearance_online_chime_desc),
            checked = onlineChimeEnabled && onlineChimeUnlocked,
            unlocked = onlineChimeUnlocked,
            requiredBadge = MewoBadgeId.NETWORK_EXPLORER,
            onCheckedChange = onToggleOnlineChime,
            onLockedClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AccentColorPreset.entries.forEach { preset ->
                val isSelected = preset == selectedPreset
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 56.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(
                            role = Role.RadioButton,
                            onClick = { onSelectPreset(preset) }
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

    NetworkingSessionCard(liveSnapshot = liveSnapshot)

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
    liveSnapshot: LiveMonitorSnapshot,
    secretUnlocked: Boolean,
    onTapVersion: () -> Unit
) {
    val appName = stringResource(R.string.app_name)
    val clipboardManager = LocalClipboardManager.current
    var copiedDiagnostics by remember { mutableStateOf(false) }

    LaunchedEffect(copiedDiagnostics) {
        if (copiedDiagnostics) {
            delay(2000L)
            copiedDiagnostics = false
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
        DiagnosticRow(stringResource(R.string.about_build_label), BuildConfig.VERSION_CODE.toString())
        DiagnosticRow(stringResource(R.string.about_package_label), BuildConfig.APPLICATION_ID)
        DiagnosticRow("Android SDK", "API ${Build.VERSION.SDK_INT}")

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
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                color = if (unlocked) {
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
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(20.dp)
            )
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
