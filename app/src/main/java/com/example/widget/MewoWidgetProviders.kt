package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.monitor.LiveMonitorSnapshot
import com.example.monitor.ServerMonitorRepository
import com.example.monitor.ServerMonitorService
import com.example.settings.AppSettings
import com.example.settings.AppSettingsStore

object MewoWidgetActions {
    const val ACTION_MEWO_TAP = "com.example.widget.ACTION_MEWO_TAP"
    const val ACTION_PING_OR_START = "com.example.widget.ACTION_PING_OR_START"
    const val ACTION_FEED_TREAT = "com.example.widget.ACTION_FEED_TREAT"
}

sealed class MewoWidgetKind(
    val idOffset: Int,
    val defaultWidthDp: Int,
    val defaultHeightDp: Int
) {
    data object Dial : MewoWidgetKind(idOffset = 0, defaultWidthDp = 150, defaultHeightDp = 150)
    data object StatusBar : MewoWidgetKind(idOffset = 1, defaultWidthDp = 310, defaultHeightDp = 72)
    data object Counter : MewoWidgetKind(idOffset = 2, defaultWidthDp = 160, defaultHeightDp = 72)
    data object TreatBowl : MewoWidgetKind(idOffset = 3, defaultWidthDp = 210, defaultHeightDp = 76)
}

object MewoWidgetUpdater {

    fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return
        val settings = AppSettingsStore.getInstance(appContext).settings.value
        val snapshot = ServerMonitorRepository.getInstance(appContext).liveState.value

        updateProviderWidgets(
            context = appContext,
            manager = manager,
            providerClass = MewoDialWidgetProvider::class.java,
            kind = MewoWidgetKind.Dial,
            settings = settings,
            snapshot = snapshot
        )
        updateProviderWidgets(
            context = appContext,
            manager = manager,
            providerClass = MewoStatusBarWidgetProvider::class.java,
            kind = MewoWidgetKind.StatusBar,
            settings = settings,
            snapshot = snapshot
        )
        updateProviderWidgets(
            context = appContext,
            manager = manager,
            providerClass = MewoCounterWidgetProvider::class.java,
            kind = MewoWidgetKind.Counter,
            settings = settings,
            snapshot = snapshot
        )
        updateProviderWidgets(
            context = appContext,
            manager = manager,
            providerClass = MewoTreatBowlWidgetProvider::class.java,
            kind = MewoWidgetKind.TreatBowl,
            settings = settings,
            snapshot = snapshot
        )
    }

    fun updateWidgetsForProvider(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray,
        providerClass: Class<out AppWidgetProvider>,
        kind: MewoWidgetKind
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext
        val settings = AppSettingsStore.getInstance(appContext).settings.value
        val snapshot = ServerMonitorRepository.getInstance(appContext).liveState.value
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(
                context = appContext,
                manager = manager,
                widgetId = widgetId,
                options = manager.getAppWidgetOptions(widgetId),
                providerClass = providerClass,
                kind = kind,
                settings = settings,
                snapshot = snapshot
            )
        }
    }

    fun updateWidgetOptions(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        newOptions: Bundle,
        providerClass: Class<out AppWidgetProvider>,
        kind: MewoWidgetKind
    ) {
        val appContext = context.applicationContext
        val settings = AppSettingsStore.getInstance(appContext).settings.value
        val snapshot = ServerMonitorRepository.getInstance(appContext).liveState.value
        updateSingleWidget(
            context = appContext,
            manager = manager,
            widgetId = widgetId,
            options = newOptions,
            providerClass = providerClass,
            kind = kind,
            settings = settings,
            snapshot = snapshot
        )
    }

    fun isRequestPinSupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return false
        return runCatching { manager.isRequestPinAppWidgetSupported }.getOrDefault(false)
    }

    fun requestPinWidget(context: Context, providerClass: Class<out AppWidgetProvider>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return false
        if (!runCatching { manager.isRequestPinAppWidgetSupported }.getOrDefault(false)) return false
        return runCatching {
            manager.requestPinAppWidget(ComponentName(context, providerClass), null, null)
        }.getOrDefault(false)
    }

    private fun updateProviderWidgets(
        context: Context,
        manager: AppWidgetManager,
        providerClass: Class<out AppWidgetProvider>,
        kind: MewoWidgetKind,
        settings: AppSettings,
        snapshot: LiveMonitorSnapshot
    ) {
        val ids = runCatching {
            manager.getAppWidgetIds(ComponentName(context, providerClass))
        }.getOrNull() ?: return
        if (ids.isEmpty()) return

        ids.forEach { widgetId ->
            updateSingleWidget(
                context = context,
                manager = manager,
                widgetId = widgetId,
                options = manager.getAppWidgetOptions(widgetId),
                providerClass = providerClass,
                kind = kind,
                settings = settings,
                snapshot = snapshot
            )
        }
    }

    private fun updateSingleWidget(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        options: Bundle?,
        providerClass: Class<out AppWidgetProvider>,
        kind: MewoWidgetKind,
        settings: AppSettings,
        snapshot: LiveMonitorSnapshot
    ) {
        val (widthDp, heightDp) = resolveWidgetSizeDp(context, options, kind)
        val openPendingIntent = buildOpenAppPendingIntent(context)
        val mewoTapIntent = buildBroadcastPendingIntent(
            context = context,
            providerClass = providerClass,
            action = MewoWidgetActions.ACTION_MEWO_TAP,
            requestCode = 2000 + kind.idOffset
        )
        val pingIntent = buildBroadcastPendingIntent(
            context = context,
            providerClass = providerClass,
            action = MewoWidgetActions.ACTION_PING_OR_START,
            requestCode = 3000 + kind.idOffset
        )

        val remoteViews = when (kind) {
            MewoWidgetKind.Dial -> {
                val bitmap = MewoWidgetRenderer.renderDialWidget(
                    context = context,
                    settings = settings,
                    snapshot = snapshot,
                    widthDp = widthDp,
                    heightDp = heightDp
                )
                RemoteViews(context.packageName, R.layout.widget_mewo_dial).apply {
                    setImageViewBitmap(R.id.widget_dial_image, bitmap)
                    setOnClickPendingIntent(R.id.widget_dial_open_target, openPendingIntent)
                    setOnClickPendingIntent(R.id.widget_dial_refresh_target, pingIntent)
                }
            }

            MewoWidgetKind.StatusBar -> {
                val bitmap = MewoWidgetRenderer.renderStatusBarWidget(
                    context = context,
                    settings = settings,
                    snapshot = snapshot,
                    widthDp = widthDp,
                    heightDp = heightDp
                )
                RemoteViews(context.packageName, R.layout.widget_mewo_status_bar).apply {
                    setImageViewBitmap(R.id.widget_bar_image, bitmap)
                    setOnClickPendingIntent(R.id.widget_bar_open_target, openPendingIntent)
                    setOnClickPendingIntent(R.id.widget_bar_mewo_target, mewoTapIntent)
                    setOnClickPendingIntent(R.id.widget_bar_refresh_target, pingIntent)
                }
            }

            MewoWidgetKind.Counter -> {
                val bitmap = MewoWidgetRenderer.renderCounterWidget(
                    context = context,
                    settings = settings,
                    snapshot = snapshot,
                    widthDp = widthDp,
                    heightDp = heightDp
                )
                RemoteViews(context.packageName, R.layout.widget_mewo_counter).apply {
                    setImageViewBitmap(R.id.widget_counter_image, bitmap)
                    setOnClickPendingIntent(R.id.widget_counter_tap_target, mewoTapIntent)
                    setOnClickPendingIntent(R.id.widget_counter_open_target, openPendingIntent)
                }
            }

            MewoWidgetKind.TreatBowl -> {
                val openMewoTabIntent = buildOpenAppPendingIntent(
                    context = context,
                    openTabIndex = com.example.treats.TreatBowlManager.MEWO_TAB_INDEX
                )
                val feedTreatIntent = buildBroadcastPendingIntent(
                    context = context,
                    providerClass = providerClass,
                    action = MewoWidgetActions.ACTION_FEED_TREAT,
                    requestCode = 4000 + kind.idOffset
                )
                val bitmap = MewoWidgetRenderer.renderTreatBowlWidget(
                    context = context,
                    settings = settings,
                    widthDp = widthDp,
                    heightDp = heightDp
                )
                RemoteViews(context.packageName, R.layout.widget_mewo_treat_bowl).apply {
                    setImageViewBitmap(R.id.widget_treats_image, bitmap)
                    setOnClickPendingIntent(R.id.widget_treats_open_target, openMewoTabIntent)
                    setOnClickPendingIntent(R.id.widget_treats_feed_target, feedTreatIntent)
                }
            }
        }

        runCatching {
            manager.updateAppWidget(widgetId, remoteViews)
        }
    }

    private fun resolveWidgetSizeDp(
        context: Context,
        options: Bundle?,
        kind: MewoWidgetKind
    ): Pair<Int, Int> {
        if (options == null) return kind.defaultWidthDp to kind.defaultHeightDp
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val w = if (isLandscape) {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        } else {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        }
        val h = if (isLandscape) {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        } else {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        }
        val resolvedW = if (w > 0) w else kind.defaultWidthDp
        val resolvedH = if (h > 0) h else kind.defaultHeightDp
        return resolvedW to resolvedH
    }

    private fun buildOpenAppPendingIntent(
        context: Context,
        openTabIndex: Int? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openTabIndex != null) {
                putExtra(com.example.treats.TreatBowlManager.EXTRA_OPEN_SETTINGS_TAB, openTabIndex)
            }
        }
        return PendingIntent.getActivity(
            context,
            if (openTabIndex != null) 1100 + openTabIndex else 1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildBroadcastPendingIntent(
        context: Context,
        providerClass: Class<out AppWidgetProvider>,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, providerClass).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

abstract class BaseMewoWidgetProvider(
    private val kind: MewoWidgetKind
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        MewoWidgetUpdater.updateWidgetsForProvider(
            context = context,
            manager = appWidgetManager,
            appWidgetIds = appWidgetIds,
            providerClass = this::class.java,
            kind = kind
        )
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        MewoWidgetUpdater.updateWidgetOptions(
            context = context,
            manager = appWidgetManager,
            widgetId = appWidgetId,
            newOptions = newOptions,
            providerClass = this::class.java,
            kind = kind
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appContext = context.applicationContext
        when (intent.action) {
            MewoWidgetActions.ACTION_MEWO_TAP -> {
                AppSettingsStore.getInstance(appContext).incrementMewoFromWidget()
            }

            MewoWidgetActions.ACTION_PING_OR_START -> {
                val store = AppSettingsStore.getInstance(appContext)
                val repo = ServerMonitorRepository.getInstance(appContext)
                if (store.settings.value.serviceStopped) {
                    store.setServiceStopped(false)
                    store.setBackgroundServiceEnabled(true)
                    repo.startMonitoring()
                    ServerMonitorService.start(appContext)
                } else {
                    repo.refreshNow()
                }
            }

            MewoWidgetActions.ACTION_FEED_TREAT -> {
                com.example.treats.TreatBowlManager.feed(appContext, 8)
            }
        }
    }
}

class MewoDialWidgetProvider : BaseMewoWidgetProvider(MewoWidgetKind.Dial)

class MewoStatusBarWidgetProvider : BaseMewoWidgetProvider(MewoWidgetKind.StatusBar)

class MewoCounterWidgetProvider : BaseMewoWidgetProvider(MewoWidgetKind.Counter)

class MewoTreatBowlWidgetProvider : BaseMewoWidgetProvider(MewoWidgetKind.TreatBowl)
