package com.example.input

import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.abs

enum class ControllerProfile(
    val displayName: String,
    val southLabel: String,
    val eastLabel: String,
    val westLabel: String,
    val northLabel: String,
    val leftBumperLabel: String,
    val rightBumperLabel: String
) {
    PLAYSTATION(
        displayName = "PlayStation",
        southLabel = "Cross (✕)",
        eastLabel = "Circle (○)",
        westLabel = "Square (□)",
        northLabel = "Triangle (△)",
        leftBumperLabel = "L1",
        rightBumperLabel = "R1"
    ),
    XBOX(
        displayName = "Xbox",
        southLabel = "A",
        eastLabel = "B",
        westLabel = "X",
        northLabel = "Y",
        leftBumperLabel = "LB",
        rightBumperLabel = "RB"
    ),
    NINTENDO(
        displayName = "Nintendo",
        southLabel = "B",
        eastLabel = "A",
        westLabel = "Y",
        northLabel = "X",
        leftBumperLabel = "L",
        rightBumperLabel = "R"
    ),
    GENERIC(
        displayName = "Gamepad",
        southLabel = "A / ✕",
        eastLabel = "B / ○",
        westLabel = "X / □",
        northLabel = "Y / △",
        leftBumperLabel = "L1 / LB",
        rightBumperLabel = "R1 / RB"
    )
}

enum class ControllerAction {
    OPEN_OR_TOGGLE_SETTINGS,
    PING_OR_SELECT,
    PET_MEWO,
    BACK_OR_RESET_MEWO,
    PREV_TAB_OR_AUTO,
    NEXT_TAB_OR_MEWO
}

data class ConnectedControllerInfo(
    val deviceId: Int,
    val name: String,
    val vendorId: Int,
    val productId: Int,
    val profile: ControllerProfile,
    val batteryPercent: Int? = null,
    val hasRumble: Boolean = false
)

data class ControllerSnapshot(
    val controllers: List<ConnectedControllerInfo> = emptyList(),
    val isPaired: Boolean = false,
    val pairedControllerName: String? = null,
    val pairedProfile: ControllerProfile? = null,
    val activePressedKeyCodes: Set<Int> = emptySet(),
    val testedKeyCodes: Set<Int> = emptySet(),
    val leftStickX: Float = 0f,
    val leftStickY: Float = 0f,
    val rightStickX: Float = 0f,
    val rightStickY: Float = 0f,
    val leftTrigger: Float = 0f,
    val rightTrigger: Float = 0f,
    val hatX: Float = 0f,
    val hatY: Float = 0f,
    val lastButtonLabel: String? = null,
    val lastActionLabel: String? = null,
    val lastAxisSummary: String? = null,
    val lastInputTimestampMs: Long = 0L
) {
    val isConnected: Boolean get() = controllers.isNotEmpty() || isPaired
    val primaryController: ConnectedControllerInfo? get() = controllers.firstOrNull()
    val activeProfile: ControllerProfile
        get() = pairedProfile ?: primaryController?.profile ?: ControllerProfile.PLAYSTATION
}

class ControllerDetector private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val inputManager = appContext.getSystemService(Context.INPUT_SERVICE) as InputManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var listenerRegistered = false

    private val _snapshot = MutableStateFlow(ControllerSnapshot())
    val snapshot: StateFlow<ControllerSnapshot> = _snapshot.asStateFlow()

    private val deviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = refreshDevices()
        override fun onInputDeviceRemoved(deviceId: Int) = refreshDevices()
        override fun onInputDeviceChanged(deviceId: Int) = refreshDevices()
    }

    fun start() {
        if (!listenerRegistered) {
            listenerRegistered = true
            inputManager.registerInputDeviceListener(deviceListener, mainHandler)
        }
        refreshDevices()
    }

    fun stop() {
        if (listenerRegistered) {
            listenerRegistered = false
            runCatching { inputManager.unregisterInputDeviceListener(deviceListener) }
        }
    }

    fun refreshDevices() {
        val detected = mutableListOf<ConnectedControllerInfo>()
        for (id in inputManager.inputDeviceIds) {
            val device = InputDevice.getDevice(id) ?: continue
            if (!isControllerDevice(device)) continue
            val battery = readBatteryPercent(device)
            val rumble = hasControllerVibrator(device)
            detected.add(
                ConnectedControllerInfo(
                    deviceId = device.id,
                    name = device.name?.takeIf { it.isNotBlank() } ?: "Wireless Controller",
                    vendorId = device.vendorId,
                    productId = device.productId,
                    profile = detectProfile(device.name.orEmpty(), device.vendorId),
                    batteryPercent = battery,
                    hasRumble = rumble
                )
            )
        }
        val prev = _snapshot.value
        val disconnectedPhysical = prev.controllers.isNotEmpty() && detected.isEmpty()
        _snapshot.value = prev.copy(
            controllers = detected,
            isPaired = if (disconnectedPhysical) false else prev.isPaired,
            pairedControllerName = if (disconnectedPhysical) null else prev.pairedControllerName,
            pairedProfile = if (disconnectedPhysical) null else prev.pairedProfile,
            activePressedKeyCodes = if (disconnectedPhysical) emptySet() else prev.activePressedKeyCodes
        )
    }

    fun recordKeyInput(event: KeyEvent, forcePair: Boolean = false): ControllerAction? {
        val device = event.device
        val fromGamepad = device != null && isControllerDevice(device)
        if (fromGamepad && _snapshot.value.controllers.none { it.deviceId == device.id }) {
            refreshDevices()
        }
        val detectedDeviceProfile = if (device != null && isGamepadKeyOrDevice(event.keyCode, fromGamepad)) {
            detectProfile(device.name.orEmpty(), device.vendorId)
        } else {
            null
        }
        val prev = _snapshot.value
        val activeProfile = prev.pairedProfile
            ?: detectedDeviceProfile
            ?: prev.primaryController?.profile
            ?: ControllerProfile.PLAYSTATION

        val label = formatButtonLabel(event.keyCode, activeProfile)
        val action = mapKeyCodeToAction(event.keyCode)

        if (event.action == KeyEvent.ACTION_DOWN) {
            val actionLabel = when (action) {
                ControllerAction.OPEN_OR_TOGGLE_SETTINGS -> "Settings"
                ControllerAction.PING_OR_SELECT -> "Ping / Select"
                ControllerAction.PET_MEWO -> "Pet Mewo"
                ControllerAction.BACK_OR_RESET_MEWO -> "Reset / Back"
                ControllerAction.PREV_TAB_OR_AUTO -> "Auto / Prev Tab"
                ControllerAction.NEXT_TAB_OR_MEWO -> "Mewo / Next Tab"
                null -> "Tested"
            }
            val shouldPair = forcePair || fromGamepad || KeyEvent.isGamepadButton(event.keyCode)
            val updatedPairedName = if (shouldPair) {
                device?.name?.takeIf { it.isNotBlank() }
                    ?: prev.pairedControllerName
                    ?: prev.primaryController?.name
                    ?: "Wireless Controller"
            } else {
                prev.pairedControllerName
            }
            val updatedProfile = if (shouldPair) {
                prev.pairedProfile
                    ?: detectedDeviceProfile?.takeIf { it != ControllerProfile.GENERIC }
                    ?: ControllerProfile.PLAYSTATION
            } else {
                prev.pairedProfile
            }
            _snapshot.value = prev.copy(
                isPaired = prev.isPaired || shouldPair,
                pairedControllerName = updatedPairedName,
                pairedProfile = updatedProfile,
                activePressedKeyCodes = prev.activePressedKeyCodes + event.keyCode,
                testedKeyCodes = prev.testedKeyCodes + event.keyCode,
                lastButtonLabel = label,
                lastActionLabel = actionLabel,
                lastInputTimestampMs = System.currentTimeMillis()
            )
        } else if (event.action == KeyEvent.ACTION_UP) {
            _snapshot.value = prev.copy(
                activePressedKeyCodes = prev.activePressedKeyCodes - event.keyCode
            )
        }
        return action
    }

    fun recordMotionEvent(event: MotionEvent, forcePair: Boolean = false) {
        val device = event.device
        val fromGamepad = (device != null && isControllerDevice(device)) ||
            isGamepadSource(event.source, isVirtual = false)
        if (!fromGamepad) return
        if (device != null && _snapshot.value.controllers.none { it.deviceId == device.id }) {
            refreshDevices()
        }
        val lx = deadzone(event.getAxisValue(MotionEvent.AXIS_X))
        val ly = deadzone(event.getAxisValue(MotionEvent.AXIS_Y))
        val rx = deadzone(event.getAxisValue(MotionEvent.AXIS_Z))
        val ry = deadzone(event.getAxisValue(MotionEvent.AXIS_RZ))
        val lt = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE)
        ).coerceIn(0f, 1f)
        val rt = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS)
        ).coerceIn(0f, 1f)
        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)

        val dpadKeys = setOf(
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN
        )
        val hatPressed = buildSet {
            if (hatX <= -0.5f) add(KeyEvent.KEYCODE_DPAD_LEFT)
            if (hatX >= 0.5f) add(KeyEvent.KEYCODE_DPAD_RIGHT)
            if (hatY <= -0.5f) add(KeyEvent.KEYCODE_DPAD_UP)
            if (hatY >= 0.5f) add(KeyEvent.KEYCODE_DPAD_DOWN)
        }

        val parts = mutableListOf<String>()
        if (lx != 0f || ly != 0f) {
            parts.add("L(${"%.1f".format(Locale.US, lx)}, ${"%.1f".format(Locale.US, ly)})")
        }
        if (rx != 0f || ry != 0f) {
            parts.add("R(${"%.1f".format(Locale.US, rx)}, ${"%.1f".format(Locale.US, ry)})")
        }
        if (lt > 0.1f) parts.add("L2(${(lt * 100).toInt()}%)")
        if (rt > 0.1f) parts.add("R2(${(rt * 100).toInt()}%)")
        if (hatPressed.isNotEmpty()) {
            parts.add("D-Pad(${hatX.toInt()}, ${hatY.toInt()})")
        }

        val hasMotionActivity = lx != 0f || ly != 0f || rx != 0f || ry != 0f ||
            lt > 0.1f || rt > 0.1f || hatPressed.isNotEmpty()
        val prev = _snapshot.value
        val updatedActiveKeys = (prev.activePressedKeyCodes - dpadKeys) + hatPressed
        val updatedTestedKeys = prev.testedKeyCodes + hatPressed + buildSet {
            if (lt > 0.25f) add(KeyEvent.KEYCODE_BUTTON_L2)
            if (rt > 0.25f) add(KeyEvent.KEYCODE_BUTTON_R2)
        }

        _snapshot.value = prev.copy(
            activePressedKeyCodes = updatedActiveKeys,
            testedKeyCodes = updatedTestedKeys,
            leftStickX = lx,
            leftStickY = ly,
            rightStickX = rx,
            rightStickY = ry,
            leftTrigger = lt,
            rightTrigger = rt,
            hatX = hatX,
            hatY = hatY,
            lastAxisSummary = parts.takeIf { it.isNotEmpty() }?.joinToString(" • ") ?: prev.lastAxisSummary,
            lastInputTimestampMs = if (hasMotionActivity) System.currentTimeMillis() else prev.lastInputTimestampMs
        )
    }

    fun setPairedProfile(profile: ControllerProfile) {
        _snapshot.value = _snapshot.value.copy(pairedProfile = profile)
    }

    fun clearTesterHistory() {
        _snapshot.value = _snapshot.value.copy(
            activePressedKeyCodes = emptySet(),
            testedKeyCodes = emptySet(),
            leftStickX = 0f,
            leftStickY = 0f,
            rightStickX = 0f,
            rightStickY = 0f,
            leftTrigger = 0f,
            rightTrigger = 0f,
            hatX = 0f,
            hatY = 0f,
            lastButtonLabel = null,
            lastActionLabel = null,
            lastAxisSummary = null
        )
    }

    fun unpairController() {
        _snapshot.value = ControllerSnapshot()
        refreshDevices()
    }

    private fun deadzone(value: Float): Float = if (abs(value) < 0.12f) 0f else value.coerceIn(-1f, 1f)

    private fun isGamepadKeyOrDevice(keyCode: Int, fromGamepad: Boolean): Boolean {
        return fromGamepad || KeyEvent.isGamepadButton(keyCode)
    }

    private fun isVirtualDevice(device: InputDevice): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            device.isVirtual
        } else {
            device.id <= 0
        }
    }

    private fun readBatteryPercent(device: InputDevice): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return runCatching {
            val state = device.batteryState
            if (state.isPresent && state.capacity >= 0f) {
                (state.capacity * 100f).toInt().coerceIn(0, 100)
            } else {
                null
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun hasControllerVibrator(device: InputDevice): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                device.vibratorManager.vibratorIds.isNotEmpty()
            } else {
                device.vibrator.hasVibrator()
            }
        }.getOrDefault(false)
    }

    companion object {
        private const val VENDOR_SONY = 0x054C
        private const val VENDOR_MICROSOFT = 0x045E
        private const val VENDOR_NINTENDO = 0x057E

        @Volatile
        private var instance: ControllerDetector? = null

        fun getInstance(context: Context): ControllerDetector {
            return instance ?: synchronized(this) {
                instance ?: ControllerDetector(context.applicationContext).also {
                    instance = it
                }
            }
        }

        fun isControllerDevice(device: InputDevice): Boolean {
            if (device.id < 0) return false
            val isVirtual = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                device.isVirtual
            } else {
                false
            }
            if (isVirtual) return false
            val name = device.name.orEmpty().lowercase(Locale.US)
            if (name == "virtual" ||
                name.contains("touchscreen") ||
                name.contains("fingerprint") ||
                name.contains("accelerometer") ||
                name.contains("gyroscope") ||
                name.contains("sensor")
            ) {
                return false
            }
            val sources = device.sources
            return (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        }

        fun isGamepadSource(sources: Int, isVirtual: Boolean): Boolean {
            if (isVirtual) return false
            val hasGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
            val hasJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            return hasGamepad || hasJoystick
        }

        fun detectProfile(deviceName: String, vendorId: Int): ControllerProfile {
            val lower = deviceName.lowercase(Locale.US)
            return when {
                vendorId == VENDOR_SONY ||
                    lower.contains("dualsense") ||
                    lower.contains("dualshock") ||
                    lower.contains("playstation") ||
                    lower.contains("ps5") ||
                    lower.contains("ps4") -> ControllerProfile.PLAYSTATION

                vendorId == VENDOR_MICROSOFT ||
                    lower.contains("xbox") ||
                    lower.contains("xinput") -> ControllerProfile.XBOX

                vendorId == VENDOR_NINTENDO ||
                    lower.contains("nintendo") ||
                    lower.contains("joy-con") ||
                    lower.contains("switch pro") -> ControllerProfile.NINTENDO

                else -> ControllerProfile.GENERIC
            }
        }

        fun mapKeyCodeToAction(keyCode: Int): ControllerAction? {
            return when (keyCode) {
                KeyEvent.KEYCODE_BUTTON_Y,
                KeyEvent.KEYCODE_BUTTON_START -> ControllerAction.OPEN_OR_TOGGLE_SETTINGS

                KeyEvent.KEYCODE_BUTTON_A -> ControllerAction.PING_OR_SELECT

                KeyEvent.KEYCODE_BUTTON_X -> ControllerAction.PET_MEWO

                KeyEvent.KEYCODE_BUTTON_B -> ControllerAction.BACK_OR_RESET_MEWO

                KeyEvent.KEYCODE_BUTTON_L1 -> ControllerAction.PREV_TAB_OR_AUTO

                KeyEvent.KEYCODE_BUTTON_R1 -> ControllerAction.NEXT_TAB_OR_MEWO

                else -> null
            }
        }

        fun formatButtonLabel(keyCode: Int, profile: ControllerProfile): String {
            return when (keyCode) {
                KeyEvent.KEYCODE_BUTTON_A -> profile.southLabel
                KeyEvent.KEYCODE_BUTTON_B -> profile.eastLabel
                KeyEvent.KEYCODE_BUTTON_X -> profile.westLabel
                KeyEvent.KEYCODE_BUTTON_Y -> profile.northLabel
                KeyEvent.KEYCODE_BUTTON_L1 -> profile.leftBumperLabel
                KeyEvent.KEYCODE_BUTTON_R1 -> profile.rightBumperLabel
                KeyEvent.KEYCODE_BUTTON_L2 -> "L2 / LT"
                KeyEvent.KEYCODE_BUTTON_R2 -> "R2 / RT"
                KeyEvent.KEYCODE_BUTTON_START -> "Start / Options"
                KeyEvent.KEYCODE_BUTTON_SELECT -> "Select / Share"
                KeyEvent.KEYCODE_DPAD_UP -> "D-Pad Up"
                KeyEvent.KEYCODE_DPAD_DOWN -> "D-Pad Down"
                KeyEvent.KEYCODE_DPAD_LEFT -> "D-Pad Left"
                KeyEvent.KEYCODE_DPAD_RIGHT -> "D-Pad Right"
                KeyEvent.KEYCODE_DPAD_CENTER -> "D-Pad Center"
                else -> KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
            }
        }
    }
}
