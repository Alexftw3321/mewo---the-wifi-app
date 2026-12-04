package com.example.treats

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.settings.AppSettingsStore
import java.util.Calendar
import java.util.TimeZone
import kotlin.random.Random

enum class TreatNotificationResult {
    SENT,
    PERMISSION_REQUIRED,
    BLOCKED_IN_SETTINGS
}

data class TreatDecayStep(
    val happiness: Int,
    val nextDecayAtMs: Long,
    val lowNotified: Boolean,
    val emptyNotified: Boolean,
    val shouldSendLowNotification: Boolean,
    val shouldSendEmptyNotification: Boolean,
    val changed: Boolean
)

object TreatBowlManager {

    const val EXTRA_OPEN_SETTINGS_TAB = "extra_open_settings_tab"
    const val MEWO_TAB_INDEX = 2

    private const val TAG = "TreatBowlManager"
    private const val CHANNEL_ID = "mewo_treat_bowl_alerts_v3"
    private const val NOTIFICATION_ID = 2002
    private const val TEST_NOTIFICATION_ID = 2003
    private const val ALARM_REQUEST_CODE = 4401
    internal const val ACTION_TREAT_DECAY_CHECK = "com.example.treats.ACTION_TREAT_DECAY_CHECK"

    internal const val LOW_BOWL_THRESHOLD = 40
    internal const val DEFAULT_SLEEP_START_MINUTES = 22 * 60 // 10:00 PM
    internal const val DEFAULT_SLEEP_END_MINUTES = 7 * 60    // 7:00 AM
    internal const val MIN_DECAY_DELAY_MS = 90_000L // 1.5 minutes
    internal const val MAX_DECAY_DELAY_MS = 7L * 60_000L // 7 minutes
    private const val MIN_DECAY_DROP = 10
    private const val MAX_DECAY_DROP = 18
    private const val MAX_CATCHUP_STEPS = 48

    private val lock = Any()

    fun formatTimeAmPm(totalMinutes: Int): String {
        val safe = ((totalMinutes % 1440) + 1440) % 1440
        val hour24 = safe / 60
        val minute = safe % 60
        val period = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(java.util.Locale.US, "%d:%02d %s", hour12, minute, period)
    }

    fun isNightTime(
        nowMs: Long = System.currentTimeMillis(),
        sleepStartMinutes: Int = DEFAULT_SLEEP_START_MINUTES,
        sleepEndMinutes: Int = DEFAULT_SLEEP_END_MINUTES,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val start = sleepStartMinutes.coerceIn(0, 1439)
        val end = sleepEndMinutes.coerceIn(0, 1439)
        if (start == end) return false
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (start > end) {
            minuteOfDay >= start || minuteOfDay < end
        } else {
            minuteOfDay in start until end
        }
    }

    internal fun nextMorningTimestamp(
        epochMs: Long,
        sleepEndMinutes: Int = DEFAULT_SLEEP_END_MINUTES,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val safeEnd = sleepEndMinutes.coerceIn(0, 1439)
        val endHour = safeEnd / 60
        val endMinute = safeEnd % 60
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, endHour)
            set(Calendar.MINUTE, endMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= epochMs) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    private fun ensureDaytimeTimestamp(
        candidateMs: Long,
        sleepStartMinutes: Int,
        sleepEndMinutes: Int,
        random: Random,
        timeZone: TimeZone
    ): Long {
        return if (isNightTime(candidateMs, sleepStartMinutes, sleepEndMinutes, timeZone)) {
            nextMorningTimestamp(candidateMs, sleepEndMinutes, timeZone) + randomDelayMs(random)
        } else {
            candidateMs
        }
    }

    fun updateSleepSchedule(
        context: Context,
        startMinutes: Int,
        endMinutes: Int,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val store = AppSettingsStore.getInstance(appContext)
        val safeStart = startMinutes.coerceIn(0, 1439)
        val safeEnd = endMinutes.coerceIn(0, 1439)
        synchronized(lock) {
            store.setTreatSleepSchedule(safeStart, safeEnd)
            val current = store.settings.value
            if (current.treatHappiness > 0) {
                val activeNow = !isNightTime(nowMs, safeStart, safeEnd)
                val updatedNext = if (activeNow && current.treatNextDecayAtMs > nowMs + MAX_DECAY_DELAY_MS) {
                    nowMs + randomDelayMs()
                } else {
                    current.treatNextDecayAtMs
                }
                if (updatedNext != current.treatNextDecayAtMs) {
                    store.setTreatState(
                        happiness = current.treatHappiness,
                        nextDecayAtMs = updatedNext,
                        lowNotified = current.treatLowNotified,
                        emptyNotified = current.treatEmptyNotified
                    )
                }
            }
        }
        evaluateAndCatchUp(appContext, nowMs)
    }

    fun evaluateAndCatchUp(
        context: Context,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val store = AppSettingsStore.getInstance(appContext)
        val stepResult = synchronized(lock) {
            val current = store.settings.value
            val step = computeTreatDecayStep(
                currentHappiness = current.treatHappiness,
                nextDecayAtMs = current.treatNextDecayAtMs,
                alreadyLowNotified = current.treatLowNotified,
                alreadyEmptyNotified = current.treatEmptyNotified,
                nowMs = nowMs,
                sleepStartMinutes = current.treatSleepStartMinutes,
                sleepEndMinutes = current.treatSleepEndMinutes
            )
            if (step.changed) {
                store.setTreatState(
                    happiness = step.happiness,
                    nextDecayAtMs = step.nextDecayAtMs,
                    lowNotified = if (step.shouldSendLowNotification) {
                        current.treatLowNotified
                    } else {
                        step.lowNotified
                    },
                    emptyNotified = if (step.shouldSendEmptyNotification) {
                        current.treatEmptyNotified
                    } else {
                        step.emptyNotified
                    }
                )
            }
            step
        }

        if (stepResult.shouldSendEmptyNotification) {
            val result = postEmptyBowlNotification(appContext, NOTIFICATION_ID)
            if (result == TreatNotificationResult.SENT) {
                synchronized(lock) {
                    val latest = store.settings.value
                    if (latest.treatHappiness == 0) {
                        store.setTreatState(
                            happiness = 0,
                            nextDecayAtMs = latest.treatNextDecayAtMs,
                            lowNotified = latest.treatLowNotified,
                            emptyNotified = true
                        )
                    }
                }
            }
        } else if (stepResult.shouldSendLowNotification) {
            val result = postLowBowlNotification(appContext, stepResult.happiness)
            if (result == TreatNotificationResult.SENT) {
                synchronized(lock) {
                    val latest = store.settings.value
                    if (latest.treatHappiness in 1..LOW_BOWL_THRESHOLD) {
                        store.setTreatState(
                            happiness = latest.treatHappiness,
                            nextDecayAtMs = latest.treatNextDecayAtMs,
                            lowNotified = true,
                            emptyNotified = latest.treatEmptyNotified
                        )
                    }
                }
            }
        }

        if (stepResult.happiness > 0 && stepResult.nextDecayAtMs > 0L) {
            scheduleDecayAlarm(appContext, stepResult.nextDecayAtMs)
        } else {
            cancelDecayAlarm(appContext)
        }
    }

    fun feed(
        context: Context,
        boost: Int,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val nextTrigger = synchronized(lock) {
            val store = AppSettingsStore.getInstance(appContext)
            val current = store.settings.value
            val caughtUp = computeTreatDecayStep(
                currentHappiness = current.treatHappiness,
                nextDecayAtMs = current.treatNextDecayAtMs,
                alreadyLowNotified = current.treatLowNotified,
                alreadyEmptyNotified = current.treatEmptyNotified,
                nowMs = nowMs,
                sleepStartMinutes = current.treatSleepStartMinutes,
                sleepEndMinutes = current.treatSleepEndMinutes
            )
            val updatedHappiness = (caughtUp.happiness + boost).coerceIn(0, 100)
            val candidateDecay = if (caughtUp.nextDecayAtMs > nowMs) {
                caughtUp.nextDecayAtMs
            } else {
                nowMs + randomDelayMs()
            }
            val nextDecay = ensureDaytimeTimestamp(
                candidateMs = candidateDecay,
                sleepStartMinutes = current.treatSleepStartMinutes,
                sleepEndMinutes = current.treatSleepEndMinutes,
                random = Random.Default,
                timeZone = TimeZone.getDefault()
            )
            store.setTreatState(
                happiness = updatedHappiness,
                nextDecayAtMs = nextDecay,
                lowNotified = updatedHappiness <= LOW_BOWL_THRESHOLD,
                emptyNotified = false
            )
            nextDecay
        }
        dismissEmptyBowlNotification(appContext)
        scheduleDecayAlarm(appContext, nextTrigger)
    }

    fun sendTestNotification(context: Context): TreatNotificationResult {
        val appContext = context.applicationContext
        val happiness = AppSettingsStore.getInstance(appContext).settings.value.treatHappiness
        return when {
            happiness <= 0 -> postEmptyBowlNotification(appContext, TEST_NOTIFICATION_ID)
            else -> postLowBowlNotification(appContext, happiness, TEST_NOTIFICATION_ID)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = manager?.getNotificationChannel(CHANNEL_ID)
            if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) {
                return false
            }
        }
        return true
    }

    internal fun computeTreatDecayStep(
        currentHappiness: Int,
        nextDecayAtMs: Long,
        alreadyLowNotified: Boolean,
        alreadyEmptyNotified: Boolean,
        nowMs: Long,
        sleepStartMinutes: Int = DEFAULT_SLEEP_START_MINUTES,
        sleepEndMinutes: Int = DEFAULT_SLEEP_END_MINUTES,
        random: Random = Random.Default,
        timeZone: TimeZone = TimeZone.getDefault()
    ): TreatDecayStep {
        val safeHappiness = currentHappiness.coerceIn(0, 100)
        val startMin = sleepStartMinutes.coerceIn(0, 1439)
        val endMin = sleepEndMinutes.coerceIn(0, 1439)
        if (safeHappiness <= 0) {
            return TreatDecayStep(
                happiness = 0,
                nextDecayAtMs = 0L,
                lowNotified = true,
                emptyNotified = true,
                shouldSendLowNotification = false,
                shouldSendEmptyNotification = !alreadyEmptyNotified,
                changed = nextDecayAtMs != 0L || !alreadyEmptyNotified || !alreadyLowNotified
            )
        }

        if (nextDecayAtMs <= 0L) {
            val initialNext = ensureDaytimeTimestamp(
                candidateMs = nowMs + randomDelayMs(random),
                sleepStartMinutes = startMin,
                sleepEndMinutes = endMin,
                random = random,
                timeZone = timeZone
            )
            return TreatDecayStep(
                happiness = safeHappiness,
                nextDecayAtMs = initialNext,
                lowNotified = alreadyLowNotified,
                emptyNotified = false,
                shouldSendLowNotification = false,
                shouldSendEmptyNotification = false,
                changed = true
            )
        }

        if (isNightTime(nowMs, startMin, endMin, timeZone)) {
            val needsReschedule = nextDecayAtMs <= nowMs ||
                isNightTime(nextDecayAtMs, startMin, endMin, timeZone)
            val morningNext = if (needsReschedule) {
                nextMorningTimestamp(nowMs, endMin, timeZone) + randomDelayMs(random)
            } else {
                nextDecayAtMs
            }
            return TreatDecayStep(
                happiness = safeHappiness,
                nextDecayAtMs = morningNext,
                lowNotified = alreadyLowNotified,
                emptyNotified = alreadyEmptyNotified,
                shouldSendLowNotification = false,
                shouldSendEmptyNotification = false,
                changed = morningNext != nextDecayAtMs
            )
        }

        if (nowMs < nextDecayAtMs) {
            val shouldLow = safeHappiness <= LOW_BOWL_THRESHOLD && !alreadyLowNotified
            return TreatDecayStep(
                happiness = safeHappiness,
                nextDecayAtMs = nextDecayAtMs,
                lowNotified = alreadyLowNotified || shouldLow,
                emptyNotified = alreadyEmptyNotified,
                shouldSendLowNotification = shouldLow,
                shouldSendEmptyNotification = false,
                changed = shouldLow
            )
        }

        var happiness = safeHappiness
        var scheduledAt = nextDecayAtMs
        var steps = 0
        var guard = 0
        while (happiness > 0 && scheduledAt <= nowMs && steps < MAX_CATCHUP_STEPS && guard < MAX_CATCHUP_STEPS * 4) {
            guard++
            if (isNightTime(scheduledAt, startMin, endMin, timeZone)) {
                scheduledAt = nextMorningTimestamp(scheduledAt, endMin, timeZone) + randomDelayMs(random)
                continue
            }
            val drop = random.nextInt(MIN_DECAY_DROP, MAX_DECAY_DROP + 1)
            happiness = (happiness - drop).coerceAtLeast(0)
            steps++
            if (happiness == 0) break
            scheduledAt = ensureDaytimeTimestamp(
                candidateMs = scheduledAt + randomDelayMs(random),
                sleepStartMinutes = startMin,
                sleepEndMinutes = endMin,
                random = random,
                timeZone = timeZone
            )
        }

        return if (happiness == 0) {
            TreatDecayStep(
                happiness = 0,
                nextDecayAtMs = 0L,
                lowNotified = true,
                emptyNotified = true,
                shouldSendLowNotification = false,
                shouldSendEmptyNotification = !alreadyEmptyNotified,
                changed = true
            )
        } else {
            val candidateNext = if (scheduledAt > nowMs) scheduledAt else nowMs + randomDelayMs(random)
            val finalNext = ensureDaytimeTimestamp(candidateNext, startMin, endMin, random, timeZone)
            val shouldLow = happiness <= LOW_BOWL_THRESHOLD && !alreadyLowNotified
            TreatDecayStep(
                happiness = happiness,
                nextDecayAtMs = finalNext,
                lowNotified = alreadyLowNotified || shouldLow,
                emptyNotified = false,
                shouldSendLowNotification = shouldLow,
                shouldSendEmptyNotification = false,
                changed = true
            )
        }
    }

    internal fun randomDelayMs(random: Random = Random.Default): Long {
        return random.nextLong(MIN_DECAY_DELAY_MS, MAX_DECAY_DELAY_MS + 1L)
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val soundAttrs = android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_treat_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_treat_channel_desc)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 180L, 90L, 180L)
                    enableLights(true)
                    setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI, soundAttrs)
                    setShowBadge(true)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun postLowBowlNotification(
        context: Context,
        happiness: Int,
        notificationId: Int = NOTIFICATION_ID
    ): TreatNotificationResult {
        return postTreatNotification(
            context = context,
            notificationId = notificationId,
            title = context.getString(R.string.notification_treat_low_title),
            body = context.getString(R.string.notification_treat_low_body, happiness)
        )
    }

    private fun postEmptyBowlNotification(
        context: Context,
        notificationId: Int = NOTIFICATION_ID
    ): TreatNotificationResult {
        val bodies = listOf(
            context.getString(R.string.notification_treat_empty_body_1),
            context.getString(R.string.notification_treat_empty_body_2),
            context.getString(R.string.notification_treat_empty_body_3)
        )
        return postTreatNotification(
            context = context,
            notificationId = notificationId,
            title = context.getString(R.string.notification_treat_empty_title),
            body = bodies[Random.nextInt(bodies.size)]
        )
    }

    private fun postTreatNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ): TreatNotificationResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Log.w(TAG, "POST_NOTIFICATIONS permission missing; skipping notification")
                return TreatNotificationResult.PERMISSION_REQUIRED
            }
        }

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            Log.w(TAG, "Notifications are disabled for app in system settings")
            return TreatNotificationResult.BLOCKED_IN_SETTINGS
        }

        ensureNotificationChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return TreatNotificationResult.BLOCKED_IN_SETTINGS

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = manager.getNotificationChannel(CHANNEL_ID)
            if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) {
                Log.w(TAG, "Treat Bowl notification channel is blocked")
                return TreatNotificationResult.BLOCKED_IN_SETTINGS
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SETTINGS_TAB, MEWO_TAB_INDEX)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            ALARM_REQUEST_CODE + notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mewo_cat)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentIntent)
            .build()

        return try {
            manager.notify(notificationId, notification)
            TreatNotificationResult.SENT
        } catch (t: Throwable) {
            Log.w(TAG, "Failed posting Treat Bowl notification", t)
            TreatNotificationResult.BLOCKED_IN_SETTINGS
        }
    }

    private fun dismissEmptyBowlNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        runCatching { manager.cancel(NOTIFICATION_ID) }
    }

    private fun scheduleDecayAlarm(context: Context, triggerAtMs: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context)
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
    }

    private fun cancelDecayAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context)
        runCatching { alarmManager.cancel(pendingIntent) }
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, TreatBowlReceiver::class.java).apply {
            action = ACTION_TREAT_DECAY_CHECK
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class TreatBowlReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != TreatBowlManager.ACTION_TREAT_DECAY_CHECK &&
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        Thread {
            try {
                TreatBowlManager.evaluateAndCatchUp(appContext)
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
