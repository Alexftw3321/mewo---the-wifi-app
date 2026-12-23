package com.example.settings

import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.AnimationSpeedMode
import com.example.ui.theme.BackgroundStyle
import com.example.ui.theme.CardShapeStyle
import com.example.ui.theme.DialRingStyle
import com.example.ui.theme.DialScalePreset
import com.example.ui.theme.StatusLabelMode

object SettingsBackupCodec {
    private const val FORMAT_VERSION = 1

    fun encode(settings: AppSettings): String {
        val entries = listOf(
            "v" to FORMAT_VERSION.toString(),
            "accent" to quote(settings.accentPreset.name),
            "bg" to quote(settings.backgroundStyle.name),
            "shape" to quote(settings.cardShapeStyle.name),
            "dial" to quote(settings.dialRingStyle.name),
            "dialScale" to quote(settings.dialScalePreset.name),
            "animSpeed" to quote(settings.animationSpeedMode.name),
            "labelMode" to quote(settings.statusLabelMode.name),
            "breathing" to settings.dialBreathingEnabled.toString(),
            "centerGlow" to settings.dialCenterGlowEnabled.toString(),
            "rainbow" to settings.rainbowModeEnabled.toString(),
            "haptics" to settings.hapticsEnabled.toString(),
            "keepScreenOn" to settings.keepScreenOnEnabled.toString(),
            "autoPingResume" to settings.autoPingOnResume.toString(),
            "lowData" to settings.lowDataMode.toString(),
            "catEars" to settings.catEarsEnabled.toString(),
            "telemetry" to settings.showDialTelemetry.toString(),
            "gradeChip" to settings.showHomeGradeChip.toString(),
            "showCounter" to settings.showMewoCounter.toString(),
            "showReset" to settings.showHomeResetButton.toString(),
            "showCorner" to settings.showMewoCornerButton.toString(),
            "tapStep" to settings.mewoTapStep.toString(),
            "soundTap" to settings.mewoSoundOnTapEnabled.toString(),
            "pingSec" to settings.pingIntervalSeconds.toString(),
            "pingTimeout" to settings.pingTimeoutMs.toString(),
            "pingTarget" to quote(settings.pingTarget.name),
            "vpnFallback" to settings.allowVpnFallback.toString(),
            "controllerHud" to settings.showControllerHud.toString(),
            "promptMode" to quote(settings.controllerPromptMode.name)
        )
        return entries.joinToString(separator = ",", prefix = "{", postfix = "}") { (k, v) ->
            "${quote(k)}:$v"
        }
    }

    fun decode(raw: String, current: AppSettings): AppSettings? {
        return runCatching {
            val map = parseFlatJsonObject(raw) ?: return null
            current.copy(
                accentPreset = enumByName(map["accent"], AccentColorPreset.entries, current.accentPreset),
                backgroundStyle = enumByName(map["bg"], BackgroundStyle.entries, current.backgroundStyle),
                cardShapeStyle = enumByName(map["shape"], CardShapeStyle.entries, current.cardShapeStyle),
                dialRingStyle = enumByName(map["dial"], DialRingStyle.entries, current.dialRingStyle),
                dialScalePreset = enumByName(map["dialScale"], DialScalePreset.entries, current.dialScalePreset),
                animationSpeedMode = enumByName(map["animSpeed"], AnimationSpeedMode.entries, current.animationSpeedMode),
                statusLabelMode = enumByName(map["labelMode"], StatusLabelMode.entries, current.statusLabelMode),
                dialBreathingEnabled = map["breathing"]?.toBooleanStrictOrNull() ?: current.dialBreathingEnabled,
                dialCenterGlowEnabled = map["centerGlow"]?.toBooleanStrictOrNull() ?: current.dialCenterGlowEnabled,
                rainbowModeEnabled = map["rainbow"]?.toBooleanStrictOrNull() ?: current.rainbowModeEnabled,
                hapticsEnabled = map["haptics"]?.toBooleanStrictOrNull() ?: current.hapticsEnabled,
                keepScreenOnEnabled = map["keepScreenOn"]?.toBooleanStrictOrNull() ?: current.keepScreenOnEnabled,
                autoPingOnResume = map["autoPingResume"]?.toBooleanStrictOrNull() ?: current.autoPingOnResume,
                lowDataMode = map["lowData"]?.toBooleanStrictOrNull() ?: current.lowDataMode,
                catEarsEnabled = map["catEars"]?.toBooleanStrictOrNull() ?: current.catEarsEnabled,
                showDialTelemetry = map["telemetry"]?.toBooleanStrictOrNull() ?: current.showDialTelemetry,
                showHomeGradeChip = map["gradeChip"]?.toBooleanStrictOrNull() ?: current.showHomeGradeChip,
                showMewoCounter = map["showCounter"]?.toBooleanStrictOrNull() ?: current.showMewoCounter,
                showHomeResetButton = map["showReset"]?.toBooleanStrictOrNull() ?: current.showHomeResetButton,
                showMewoCornerButton = map["showCorner"]?.toBooleanStrictOrNull() ?: current.showMewoCornerButton,
                mewoTapStep = (map["tapStep"]?.toIntOrNull() ?: current.mewoTapStep)
                    .let { if (it in listOf(1, 5, 10)) it else 1 },
                mewoSoundOnTapEnabled = map["soundTap"]?.toBooleanStrictOrNull() ?: current.mewoSoundOnTapEnabled,
                pingIntervalSeconds = (map["pingSec"]?.toIntOrNull() ?: current.pingIntervalSeconds).coerceIn(3, 60),
                pingTimeoutMs = (map["pingTimeout"]?.toIntOrNull() ?: current.pingTimeoutMs).coerceIn(1500, 15000),
                pingTarget = enumByName(map["pingTarget"], PingTarget.entries, current.pingTarget),
                allowVpnFallback = map["vpnFallback"]?.toBooleanStrictOrNull() ?: current.allowVpnFallback,
                showControllerHud = map["controllerHud"]?.toBooleanStrictOrNull() ?: current.showControllerHud,
                controllerPromptMode = enumByName(map["promptMode"], ControllerPromptMode.entries, current.controllerPromptMode)
            )
        }.getOrNull()
    }

    private fun parseFlatJsonObject(raw: String): Map<String, String>? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null
        val body = trimmed.substring(1, trimmed.length - 1).trim()
        if (body.isEmpty()) return emptyMap()
        val result = mutableMapOf<String, String>()
        val pairRegex = Regex("\"([A-Za-z0-9_]+)\"\\s*:\\s*(\"([^\"]*)\"|true|false|-?\\d+)")
        for (match in pairRegex.findAll(body)) {
            val key = match.groupValues[1]
            val rawVal = match.groupValues[2]
            val value = if (rawVal.startsWith("\"") && rawVal.endsWith("\"")) {
                match.groupValues[3]
            } else {
                rawVal
            }
            result[key] = value
        }
        return if (result.isEmpty()) null else result
    }

    private fun quote(value: String): String {
        val escaped = value.replace("\\", "\\\\").replace("\"", "\\\"")
        return "\"$escaped\""
    }

    private fun <T : Enum<T>> enumByName(name: String?, entries: List<T>, fallback: T): T {
        if (name.isNullOrBlank()) return fallback
        return entries.firstOrNull { it.name == name } ?: fallback
    }
}
