package com.example.crash

import android.content.Context
import android.os.Looper
import android.util.Log
import com.example.settings.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class CrashReport(
    val exceptionClass: String,
    val message: String,
    val timestampMs: Long,
    val threadName: String,
    val stackPreview: String,
    val isDevIntentionalCrash: Boolean,
    val activeDevFlagsSummary: String,
    val troubleshootingTips: List<String>
) {
    fun formattedTimestamp(): String {
        val fmt = SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault())
        return fmt.format(Date(timestampMs))
    }

    fun toShareableText(): String = buildString {
        appendLine("mewo Crash Report (${formattedTimestamp()})")
        appendLine("Exception: $exceptionClass")
        if (message.isNotBlank()) appendLine("Message: $message")
        appendLine("Thread: $threadName")
        appendLine("Intentional Dev Crash: $isDevIntentionalCrash")
        if (activeDevFlagsSummary.isNotBlank()) {
            appendLine("Active Overrides: $activeDevFlagsSummary")
        }
        if (stackPreview.isNotBlank()) {
            appendLine("Stack Trace:")
            appendLine(stackPreview)
        }
        appendLine("Recovery Tips:")
        troubleshootingTips.forEach { appendLine("- $it") }
    }
}

object CrashReporter {

    private const val PREFS_NAME = "mewo_crash_reporter"
    private const val KEY_PENDING = "pending_crash"
    private const val KEY_HAS_LAST = "has_last_crash"
    private const val KEY_EXCEPTION_CLASS = "exception_class"
    private const val KEY_MESSAGE = "message"
    private const val KEY_TIMESTAMP_MS = "timestamp_ms"
    private const val KEY_THREAD_NAME = "thread_name"
    private const val KEY_STACK_PREVIEW = "stack_preview"
    private const val KEY_IS_DEV_INTENTIONAL = "is_dev_intentional"
    private const val KEY_ACTIVE_FLAGS = "active_flags"
    private const val KEY_TIPS = "tips"
    private const val KEY_CRASH_COUNT = "crash_count"

    private val installed = AtomicBoolean(false)

    private val _pendingCrashFlow = MutableStateFlow<CrashReport?>(null)
    val pendingCrashFlow: StateFlow<CrashReport?> = _pendingCrashFlow.asStateFlow()

    private val _lastCrashFlow = MutableStateFlow<CrashReport?>(null)
    val lastCrashFlow: StateFlow<CrashReport?> = _lastCrashFlow.asStateFlow()

    private val _totalCrashCountFlow = MutableStateFlow(0)
    val totalCrashCountFlow: StateFlow<Int> = _totalCrashCountFlow.asStateFlow()

    fun syncFromStorage(context: Context) {
        val appContext = context.applicationContext
        _pendingCrashFlow.value = getPendingCrashReport(appContext)
        _lastCrashFlow.value = getLastCrashReport(appContext)
        _totalCrashCountFlow.value = getTotalCrashCount(appContext)
    }

    fun installGlobalHandler(
        context: Context,
        settingsProvider: () -> AppSettings
    ) {
        val appContext = context.applicationContext
        syncFromStorage(appContext)
        if (!installed.compareAndSet(false, true)) return
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val settings = runCatching { settingsProvider() }.getOrElse { AppSettings() }
                saveCrashSynchronously(
                    context = appContext,
                    threadName = thread.name,
                    throwable = throwable,
                    settings = settings,
                    markPending = true
                )
            }
            val isMainThread = runCatching { Looper.getMainLooper().thread === thread }.getOrDefault(true)
            if (isMainThread && previousHandler != null) {
                previousHandler.uncaughtException(thread, throwable)
            } else {
                Log.w("CrashReporter", "Captured non-main uncaught exception on ${thread.name}", throwable)
            }
        }
    }

    fun captureIntentionalTestCrash(
        context: Context,
        settings: AppSettings,
        trigger: () -> Unit
    ): CrashReport {
        val captured: Throwable = try {
            trigger()
            IllegalStateException("Mewo Dev Options intentional test crash")
        } catch (t: Throwable) {
            t
        }
        Log.i("CrashReporter", "Captured intentional Dev crash test: ${captured::class.java.simpleName}")
        return saveCrashSynchronously(
            context = context.applicationContext,
            threadName = Thread.currentThread().name,
            throwable = captured,
            settings = settings,
            markPending = true
        )
    }

    fun recordSimulatedCrashPopup(
        context: Context,
        settings: AppSettings
    ): CrashReport {
        val simulated = IllegalStateException("Mewo Dev Options simulated crash test (popup preview)")
        return saveCrashSynchronously(
            context = context.applicationContext,
            threadName = Thread.currentThread().name,
            throwable = simulated,
            settings = settings,
            markPending = true
        )
    }

    fun reopenLastCrashDialog(context: Context) {
        val appContext = context.applicationContext
        val last = getLastCrashReport(appContext)
        _lastCrashFlow.value = last
        _pendingCrashFlow.value = last
    }

    private fun saveCrashSynchronously(
        context: Context,
        threadName: String,
        throwable: Throwable,
        settings: AppSettings,
        markPending: Boolean
    ): CrashReport {
        val exceptionClass = throwable::class.java.simpleName.ifBlank { "Throwable" }
        val message = throwable.message?.take(260) ?: "(No error message)"
        val stackLines = Log.getStackTraceString(throwable)
            .lineSequence()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
            .take(8)
            .joinToString("\n")
        val isDevCrash = isDevOptionsCrash(message, stackLines)
        val flagsSummary = summarizeActiveRiskFlags(settings)
        val tips = buildTroubleshootingTips(
            exceptionClass = exceptionClass,
            message = message,
            stackPreview = stackLines,
            activeDevFlagsSummary = flagsSummary
        )
        val now = System.currentTimeMillis()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextCount = prefs.getInt(KEY_CRASH_COUNT, 0) + 1

        prefs.edit()
            .putBoolean(KEY_PENDING, markPending)
            .putBoolean(KEY_HAS_LAST, true)
            .putString(KEY_EXCEPTION_CLASS, exceptionClass)
            .putString(KEY_MESSAGE, message)
            .putLong(KEY_TIMESTAMP_MS, now)
            .putString(KEY_THREAD_NAME, threadName)
            .putString(KEY_STACK_PREVIEW, stackLines)
            .putBoolean(KEY_IS_DEV_INTENTIONAL, isDevCrash)
            .putString(KEY_ACTIVE_FLAGS, flagsSummary)
            .putString(KEY_TIPS, tips.joinToString("\n"))
            .putInt(KEY_CRASH_COUNT, nextCount)
            .commit()

        val report = CrashReport(
            exceptionClass = exceptionClass,
            message = message,
            timestampMs = now,
            threadName = threadName,
            stackPreview = stackLines,
            isDevIntentionalCrash = isDevCrash,
            activeDevFlagsSummary = flagsSummary,
            troubleshootingTips = tips
        )
        _lastCrashFlow.value = report
        _totalCrashCountFlow.value = nextCount
        if (markPending) {
            _pendingCrashFlow.value = report
        }
        return report
    }

    fun getPendingCrashReport(context: Context): CrashReport? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_PENDING, false)) return null
        return readReport(prefs)
    }

    fun getLastCrashReport(context: Context): CrashReport? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_HAS_LAST, false)) return null
        return readReport(prefs)
    }

    fun getTotalCrashCount(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_CRASH_COUNT, 0).coerceAtLeast(0)
    }

    fun dismissPendingCrashReport(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_PENDING, false).commit()
        _pendingCrashFlow.value = null
    }

    fun clearAllCrashHistory(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        _pendingCrashFlow.value = null
        _lastCrashFlow.value = null
        _totalCrashCountFlow.value = 0
    }

    private fun readReport(prefs: android.content.SharedPreferences): CrashReport? {
        val exceptionClass = prefs.getString(KEY_EXCEPTION_CLASS, null) ?: return null
        val message = prefs.getString(KEY_MESSAGE, "").orEmpty()
        val timestampMs = prefs.getLong(KEY_TIMESTAMP_MS, 0L)
        val threadName = prefs.getString(KEY_THREAD_NAME, "main").orEmpty()
        val stackPreview = prefs.getString(KEY_STACK_PREVIEW, "").orEmpty()
        val isDevCrash = prefs.getBoolean(KEY_IS_DEV_INTENTIONAL, false)
        val flagsSummary = prefs.getString(KEY_ACTIVE_FLAGS, "").orEmpty()
        val rawTips = prefs.getString(KEY_TIPS, "").orEmpty()
        val tips = rawTips.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        return CrashReport(
            exceptionClass = exceptionClass,
            message = message,
            timestampMs = timestampMs,
            threadName = threadName,
            stackPreview = stackPreview,
            isDevIntentionalCrash = isDevCrash,
            activeDevFlagsSummary = flagsSummary,
            troubleshootingTips = tips.ifEmpty {
                buildTroubleshootingTips(exceptionClass, message, stackPreview, flagsSummary)
            }
        )
    }

    internal fun isDevOptionsCrash(message: String, stackPreview: String): Boolean {
        val combined = "$message\n$stackPreview".lowercase(Locale.US)
        return combined.contains("dev options") ||
            combined.contains("devoptionstabcontent") ||
            combined.contains("intentional test crash") ||
            combined.contains("simulated crash") ||
            combined.contains("dev_crash")
    }

    internal fun summarizeActiveRiskFlags(settings: AppSettings): String {
        val active = ArrayList<String>()
        if (settings.devForceOffline) active.add("Force Offline")
        if (settings.devFlakyMode) active.add("Flaky Packet Loss")
        if (settings.pingIntervalSeconds < 3 || settings.pingIntervalSeconds > 60) {
            active.add("Poll=${settings.pingIntervalSeconds}s")
        }
        if (settings.pingTimeoutMs < 1000) {
            active.add("Timeout=${settings.pingTimeoutMs}ms")
        }
        if (settings.serviceStopped) active.add("Service Stopped")
        return active.joinToString(", ")
    }

    internal fun buildTroubleshootingTips(
        exceptionClass: String,
        message: String,
        stackPreview: String,
        activeDevFlagsSummary: String
    ): List<String> {
        val tips = ArrayList<String>()
        if (isDevOptionsCrash(message, stackPreview)) {
            tips.add("This crash was intentionally triggered from the secret Dev Options tab.")
            tips.add("Tap 'Reset Dev & Safe Defaults' below to restore stable polling (5s / 4s) and clear overrides.")
        } else {
            tips.add("Tap 'Reset Dev & Safe Defaults' to disable Force Offline, Flaky Mode, Chaos Loop, and extreme poll intervals.")
        }

        val combined = "$exceptionClass $message $stackPreview".lowercase(Locale.US)
        when {
            combined.contains("outofmemory") || combined.contains("audiotrack") || combined.contains("audio") -> {
                tips.add("Audio or memory pressure detected: avoid spamming rapid Chaos theme loops alongside synth/ambient playback.")
            }
            combined.contains("socket") || combined.contains("timeout") || combined.contains("network") || combined.contains("unknownhost") -> {
                tips.add("Network error detected: switch Ping Target back to Google 204 and set timeout to 4s in Networking.")
            }
            combined.contains("compose") || combined.contains("snapshot") || combined.contains("state") -> {
                tips.add("UI state mismatch detected: resetting Dev overrides or using Factory Reset App Data clears corrupted preferences.")
            }
        }

        if (activeDevFlagsSummary.isNotBlank()) {
            tips.add("Active risky settings at crash time: $activeDevFlagsSummary.")
        }
        tips.add("If crashes keep repeating on startup, open Dev Options -> Factory Reset App Data.")
        return tips.distinct()
    }
}
