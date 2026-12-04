package com.example.monitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.settings.AppSettingsStore
import com.example.ui.ConnectionVisualState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ServerMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectJob: Job? = null
    private var treatCheckJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel(this)
        com.example.treats.TreatBowlManager.ensureNotificationChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || intent?.action == ACTION_STOP_SERVICE_ONLY) {
            if (intent.action == ACTION_STOP) {
                AppSettingsStore.getInstance(applicationContext).setServiceStopped(true)
                ServerMonitorRepository.getInstance(applicationContext)
                    .stopMonitoring(markAsStopped = true)
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent == null) {
            val currentSettings = AppSettingsStore.getInstance(applicationContext).settings.value
            if (currentSettings.serviceStopped || !currentSettings.backgroundServiceEnabled) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val repository = ServerMonitorRepository.getInstance(applicationContext)
        repository.startMonitoring()

        val initialNotification = buildNotification(repository.liveState.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        collectJob?.cancel()
        collectJob = serviceScope.launch {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            repository.liveState.collectLatest { snapshot ->
                runCatching {
                    manager.notify(NOTIFICATION_ID, buildNotification(snapshot))
                }
            }
        }

        treatCheckJob?.cancel()
        treatCheckJob = serviceScope.launch(Dispatchers.IO) {
            while (isActive) {
                com.example.treats.TreatBowlManager.evaluateAndCatchUp(applicationContext)
                delay(30_000L)
            }
        }

        return START_STICKY
    }

    private fun buildNotification(snapshot: LiveMonitorSnapshot): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, ServerMonitorService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (title, text) = when (snapshot.visualState) {
            ConnectionVisualState.ONLINE -> {
                val body = if (snapshot.wifiSpeedMbps > 0) {
                    getString(R.string.notification_text_online_speed, snapshot.wifiSpeedMbps)
                } else {
                    getString(R.string.notification_text_online)
                }
                getString(R.string.notification_title_online) to body
            }

            ConnectionVisualState.CONNECTING -> {
                getString(R.string.notification_title_connecting) to
                    getString(R.string.notification_text_connecting)
            }

            ConnectionVisualState.OFFLINE -> {
                getString(R.string.notification_title_offline) to
                    getString(R.string.notification_text_offline)
            }

            ConnectionVisualState.STOPPED -> {
                getString(R.string.status_stopped_title) to
                    getString(R.string.status_stopped_subtitle)
            }
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mewo_cat)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPendingIntent)
            .addAction(0, getString(R.string.notification_action_stop), stopPendingIntent)
            .build()
    }

    override fun onDestroy() {
        collectJob?.cancel()
        treatCheckJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "mewo_server_monitor"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.example.monitor.action.STOP"
        private const val ACTION_STOP_SERVICE_ONLY = "com.example.monitor.action.STOP_SERVICE_ONLY"

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, ServerMonitorService::class.java)
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stopServiceOnly(context: Context) {
            runCatching {
                context.stopService(Intent(context, ServerMonitorService::class.java))
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(NOTIFICATION_ID)
            }
        }

        fun stopAppService(context: Context) {
            stopServiceOnly(context)
        }

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.notification_channel_name),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = context.getString(R.string.notification_channel_description)
                        setShowBadge(false)
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}
