package com.example.ui

import com.example.settings.ControllerPromptMode
import com.example.ui.theme.AnimationSpeedMode
import com.example.ui.theme.DialRingStyle
import com.example.ui.theme.DialScalePreset
import com.example.ui.theme.StatusLabelMode

enum class ControlMode {
    LIVE,
    AUTO
}

enum class ConnectionVisualState {
    OFFLINE,
    CONNECTING,
    ONLINE,
    STOPPED
}

data class ServerStatusUiState(
    val controlMode: ControlMode = ControlMode.LIVE,
    val visualState: ConnectionVisualState = ConnectionVisualState.OFFLINE,
    val outerProgress: Float = 0f,
    val litSegments: Set<Int> = emptySet(),
    val instantOff: Boolean = false,
    val onlinePulseEnabled: Boolean = false,
    val wifiSpeedMbps: Int = 0,
    val googlePingMs: Long? = null,
    val mewoCount: Int = 0,
    val isServiceStopped: Boolean = false,
    val dialRingStyle: DialRingStyle = DialRingStyle.CLASSIC,
    val dialScalePreset: DialScalePreset = DialScalePreset.STANDARD,
    val animationSpeedMode: AnimationSpeedMode = AnimationSpeedMode.NORMAL,
    val statusLabelMode: StatusLabelMode = StatusLabelMode.CLASSIC,
    val dialCenterGlowEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val catEarsEnabled: Boolean = false,
    val dialWhiskersEnabled: Boolean = false,
    val dialStarlightAuraEnabled: Boolean = false,
    val dialKittyHaloEnabled: Boolean = false,
    val dialPawWatermarkEnabled: Boolean = false,
    val showDialTelemetry: Boolean = false,
    val showHomeGradeChip: Boolean = false,
    val showHomeMoodBanner: Boolean = false,
    val onlineChimeEnabled: Boolean = false,
    val treatHappiness: Int = 65,
    val showMewoCounter: Boolean = true,
    val showHomeResetButton: Boolean = true,
    val showMewoCornerButton: Boolean = false,
    val mewoTapStep: Int = 1,
    val showControllerHud: Boolean = true,
    val controllerPromptMode: ControllerPromptMode = ControllerPromptMode.AUTO,
    val mewoSoundOnTapEnabled: Boolean = false,
    val randomMewoVoicesEnabled: Boolean = false,
    val furryModeEnabled: Boolean = false
)
