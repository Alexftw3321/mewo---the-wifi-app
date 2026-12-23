package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.DrawableCompat
import com.example.R
import com.example.monitor.LiveMonitorSnapshot
import com.example.settings.AppSettings
import com.example.ui.ConnectionVisualState
import com.example.ui.theme.BackgroundStyle
import com.example.ui.theme.DialRingStyle
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object MewoWidgetRenderer {

    private data class WidgetPalette(
        val cardBg: Int,
        val cardSurface: Int,
        val trackColor: Int,
        val outlineColor: Int,
        val accentColor: Int,
        val primaryText: Int,
        val mutedText: Int,
        val onAccent: Int
    )

    private fun resolvePalette(settings: AppSettings): WidgetPalette {
        val accent = settings.accentPreset.color.toArgb()
        return when (settings.backgroundStyle) {
            BackgroundStyle.TINTED_DARK -> WidgetPalette(
                cardBg = settings.accentPreset.darkBackground.toArgb(),
                cardSurface = settings.accentPreset.darkSurface.toArgb(),
                trackColor = settings.accentPreset.darkTrack.toArgb(),
                outlineColor = settings.accentPreset.darkOutline.toArgb(),
                accentColor = accent,
                primaryText = Color.WHITE,
                mutedText = settings.accentPreset.darkMutedText.toArgb(),
                onAccent = 0xFF0A0A0A.toInt()
            )
            BackgroundStyle.SLATE_MIDNIGHT -> WidgetPalette(
                cardBg = 0xFF090D14.toInt(),
                cardSurface = 0xFF121824.toInt(),
                trackColor = 0xFF1E2738.toInt(),
                outlineColor = 0xFF2C3950.toInt(),
                accentColor = accent,
                primaryText = Color.WHITE,
                mutedText = 0xFF8A99B3.toInt(),
                onAccent = 0xFF0A0A0A.toInt()
            )
            BackgroundStyle.AMOLED_BLACK -> WidgetPalette(
                cardBg = Color.BLACK,
                cardSurface = 0xFF141414.toInt(),
                trackColor = 0xFF292929.toInt(),
                outlineColor = 0xFF383838.toInt(),
                accentColor = accent,
                primaryText = Color.WHITE,
                mutedText = 0xFF949494.toInt(),
                onAccent = 0xFF0A0A0A.toInt()
            )
        }
    }

    private fun loadFredokaTypeface(context: Context): Typeface {
        return runCatching {
            ResourcesCompat.getFont(context, R.font.fredoka_one)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD
    }

    private fun effectiveVisualState(
        snapshot: LiveMonitorSnapshot,
        settings: AppSettings
    ): ConnectionVisualState {
        return if (settings.serviceStopped) ConnectionVisualState.STOPPED else snapshot.visualState
    }

    private fun statusTitle(context: Context, visualState: ConnectionVisualState): String {
        return when (visualState) {
            ConnectionVisualState.ONLINE -> context.getString(R.string.status_online_title)
            ConnectionVisualState.CONNECTING -> context.getString(R.string.status_connecting_title)
            ConnectionVisualState.OFFLINE -> context.getString(R.string.status_offline_title)
            ConnectionVisualState.STOPPED -> context.getString(R.string.status_stopped_title)
        }
    }

    private fun formatLiveLine(
        context: Context,
        visualState: ConnectionVisualState,
        snapshot: LiveMonitorSnapshot
    ): String {
        return when (visualState) {
            ConnectionVisualState.STOPPED -> context.getString(R.string.status_stopped_subtitle)
            ConnectionVisualState.CONNECTING -> context.getString(R.string.status_connecting_subtitle)
            else -> {
                val pingLabel = if (snapshot.lastPingLatencyMs != null) {
                    "${snapshot.lastPingLatencyMs} ms"
                } else {
                    "--"
                }
                context.getString(R.string.mode_live_speed, snapshot.wifiSpeedMbps, pingLabel)
            }
        }
    }

    fun renderDialWidget(
        context: Context,
        settings: AppSettings,
        snapshot: LiveMonitorSnapshot,
        widthDp: Int,
        heightDp: Int
    ): Bitmap {
        val safeWidthDp = widthDp.coerceIn(110, 420)
        val safeHeightDp = heightDp.coerceIn(110, 420)
        val scale = computePixelScale(safeWidthDp, safeHeightDp, maxPixelSide = 440f)
        val widthPx = (safeWidthDp * scale).roundToInt().coerceAtLeast(180)
        val heightPx = (safeHeightDp * scale).roundToInt().coerceAtLeast(180)

        val bitmap = createBitmap(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val palette = resolvePalette(settings)
        val typeface = loadFredokaTypeface(context)
        val visualState = effectiveVisualState(snapshot, settings)

        drawCardFrame(canvas, widthPx.toFloat(), heightPx.toFloat(), scale, palette)

        // Small refresh glyph in top-right 48dp hit target
        val refreshCenterX = widthPx - 26f * scale
        val refreshCenterY = 26f * scale
        val refreshRadius = 13f * scale
        drawRefreshGlyph(canvas, refreshCenterX, refreshCenterY, refreshRadius, scale, palette)

        // Dial geometry positioned cleanly above bottom telemetry label
        val bottomLabelReserve = 24f * scale
        val availW = widthPx - 24f * scale
        val availH = heightPx - bottomLabelReserve - 16f * scale
        val dialSize = min(availW, availH).coerceAtLeast(64f)
        val dialCx = widthPx / 2f
        val dialCy = 10f * scale + availH / 2f

        val ringScale = if (settings.catEarsEnabled || settings.dialKittyHaloEnabled) 0.87f else 1f
        val outerRadius = dialSize * (130f / 320f) * ringScale
        val outerStrokeFactor = when (settings.dialRingStyle) {
            DialRingStyle.CLASSIC -> 32f / 320f
            DialRingStyle.SLIM -> 16f / 320f
            DialRingStyle.SOFT_HALO -> 28f / 320f
            DialRingStyle.RADAR_SEGMENTS -> 24f / 320f
            DialRingStyle.ORBIT_DOTS -> 20f / 320f
            DialRingStyle.DOUBLE_PULSE -> 18f / 320f
            DialRingStyle.PAW_CROWN -> 26f / 320f
            DialRingStyle.COSMIC_NEBULA -> 22f / 320f
            DialRingStyle.HEARTBEAT_RING -> 20f / 320f
            DialRingStyle.CAT_PAW_TICKS -> 22f / 320f
            DialRingStyle.AURORA_DOUBLE -> 20f / 320f
            DialRingStyle.NEKO_CONSTELLATION -> 20f / 320f
            DialRingStyle.HEX_GRID -> 24f / 320f
            DialRingStyle.SONAR_RIPPLE -> 18f / 320f
            DialRingStyle.SOLAR_FLARE -> 20f / 320f
        }
        val outerStrokeWidth = dialSize * outerStrokeFactor * ringScale
        val outerProgress = if (visualState == ConnectionVisualState.STOPPED) {
            0f
        } else {
            snapshot.outerProgress.coerceIn(0f, 1f)
        }

        if (settings.catEarsEnabled) {
            drawCatEars(
                canvas = canvas,
                cx = dialCx,
                cy = dialCy,
                dialSize = dialSize,
                outerRadius = outerRadius,
                outerStrokeWidth = outerStrokeWidth,
                litFraction = outerProgress,
                trackColor = palette.trackColor,
                accentColor = palette.accentColor
            )
        }

        if (settings.dialWhiskersEnabled) {
            val wPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeWidth = (outerStrokeWidth * 0.24f).coerceAtLeast(2f)
                color = ColorUtils.blendARGB(palette.trackColor, palette.accentColor, outerProgress)
            }
            val r0 = outerRadius + outerStrokeWidth * 0.45f
            val r1 = (outerRadius + outerStrokeWidth * 1.05f).coerceAtMost(dialSize * 0.49f)
            listOf(-14.0, 0.0, 14.0, 166.0, 180.0, 194.0).forEach { deg ->
                val rad = Math.toRadians(deg)
                canvas.drawLine(
                    dialCx + (r0 * cos(rad)).toFloat(),
                    dialCy + (r0 * sin(rad)).toFloat(),
                    dialCx + (r1 * cos(rad)).toFloat(),
                    dialCy + (r1 * sin(rad)).toFloat(),
                    wPaint
                )
            }
        }

        if (settings.dialKittyHaloEnabled) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (outerStrokeWidth * 0.24f).coerceAtLeast(2f)
                color = ColorUtils.blendARGB(palette.trackColor, palette.accentColor, outerProgress)
            }
            val haloW = outerRadius * 0.72f
            val haloH = outerStrokeWidth * 0.62f
            val haloCy = dialCy - outerRadius - outerStrokeWidth * 1.12f
            canvas.drawOval(
                RectF(dialCx - haloW * 0.5f, haloCy - haloH * 0.5f, dialCx + haloW * 0.5f, haloCy + haloH * 0.5f),
                haloPaint
            )
        }

        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = outerStrokeWidth
        }

        val outerRect = RectF(
            dialCx - outerRadius,
            dialCy - outerRadius,
            dialCx + outerRadius,
            dialCy + outerRadius
        )
        val sweep = 360f * outerProgress
        when (settings.dialRingStyle) {
            DialRingStyle.RADAR_SEGMENTS -> {
                val tickCount = 24
                val stepDeg = 360f / tickCount
                val tickSweep = stepDeg * 0.54f
                arcPaint.strokeCap = Paint.Cap.BUTT
                arcPaint.strokeWidth = outerStrokeWidth
                for (i in 0 until tickCount) {
                    val tickStart = -90f + i * stepDeg
                    val isLit = (i.toFloat() / tickCount.toFloat()) < outerProgress && sweep > 0.5f
                    arcPaint.color = if (isLit) palette.accentColor else palette.trackColor
                    canvas.drawArc(outerRect, tickStart, tickSweep, false, arcPaint)
                }
                arcPaint.strokeCap = Paint.Cap.ROUND
            }

            DialRingStyle.ORBIT_DOTS -> {
                arcPaint.color = ColorUtils.setAlphaComponent(palette.trackColor, 140)
                arcPaint.strokeWidth = outerStrokeWidth * 0.35f
                canvas.drawCircle(dialCx, dialCy, outerRadius, arcPaint)
                val dotCount = 18
                val dotR = outerStrokeWidth * 0.44f
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                for (i in 0 until dotCount) {
                    val isLit = (i.toFloat() / dotCount.toFloat()) < outerProgress && sweep > 0.5f
                    val rad = Math.toRadians(-90.0 + i * (360.0 / dotCount))
                    dotPaint.color = if (isLit) palette.accentColor else palette.trackColor
                    canvas.drawCircle(
                        dialCx + (outerRadius * cos(rad)).toFloat(),
                        dialCy + (outerRadius * sin(rad)).toFloat(),
                        dotR,
                        dotPaint
                    )
                }
            }

            DialRingStyle.DOUBLE_PULSE -> {
                val ringGap = outerStrokeWidth * 0.72f
                val outerR = outerRadius + ringGap * 0.35f
                val innerR = outerRadius - ringGap * 0.48f
                arcPaint.color = palette.trackColor
                arcPaint.strokeWidth = outerStrokeWidth * 0.65f
                canvas.drawCircle(dialCx, dialCy, outerR, arcPaint)
                arcPaint.color = ColorUtils.setAlphaComponent(palette.trackColor, 178)
                arcPaint.strokeWidth = outerStrokeWidth * 0.45f
                canvas.drawCircle(dialCx, dialCy, innerR, arcPaint)
                if (sweep > 0.5f) {
                    arcPaint.color = palette.accentColor
                    arcPaint.strokeWidth = outerStrokeWidth * 0.65f
                    canvas.drawArc(
                        RectF(dialCx - outerR, dialCy - outerR, dialCx + outerR, dialCy + outerR),
                        -90f,
                        sweep,
                        false,
                        arcPaint
                    )
                    arcPaint.color = ColorUtils.setAlphaComponent(palette.accentColor, 160)
                    arcPaint.strokeWidth = outerStrokeWidth * 0.45f
                    canvas.drawArc(
                        RectF(dialCx - innerR, dialCy - innerR, dialCx + innerR, dialCy + innerR),
                        -90f,
                        sweep,
                        false,
                        arcPaint
                    )
                }
            }

            DialRingStyle.PAW_CROWN -> {
                arcPaint.color = palette.trackColor
                arcPaint.strokeWidth = outerStrokeWidth
                canvas.drawCircle(dialCx, dialCy, outerRadius, arcPaint)
                if (sweep > 0.5f) {
                    arcPaint.color = palette.accentColor
                    canvas.drawArc(outerRect, -90f, sweep, false, arcPaint)
                }
                val jewelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                val jewelBaseR = outerRadius + outerStrokeWidth * 0.55f
                for (i in 0 until 12) {
                    val isLit = (i.toFloat() / 12f) < outerProgress && sweep > 0.5f
                    val rad = Math.toRadians(-90.0 + i * 30.0)
                    jewelPaint.color = if (isLit) palette.accentColor else palette.trackColor
                    canvas.drawCircle(
                        dialCx + (jewelBaseR * cos(rad)).toFloat(),
                        dialCy + (jewelBaseR * sin(rad)).toFloat(),
                        outerStrokeWidth * 0.22f,
                        jewelPaint
                    )
                }
            }

            DialRingStyle.COSMIC_NEBULA -> {
                val arcCount = 6
                val gapDeg = 14f
                val sweepEach = (360f / arcCount) - gapDeg
                val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                arcPaint.strokeWidth = outerStrokeWidth * 0.85f
                for (i in 0 until arcCount) {
                    val startDeg = -90f + i * (360f / arcCount)
                    val isLit = (i.toFloat() / arcCount.toFloat()) < outerProgress && sweep > 0.5f
                    arcPaint.color = if (isLit) palette.accentColor else palette.trackColor
                    canvas.drawArc(outerRect, startDeg, sweepEach, false, arcPaint)
                    val nodeRad = Math.toRadians((startDeg + sweepEach + gapDeg * 0.5f).toDouble())
                    nodePaint.color = if (isLit) palette.accentColor else palette.trackColor
                    canvas.drawCircle(
                        dialCx + (outerRadius * cos(nodeRad)).toFloat(),
                        dialCy + (outerRadius * sin(nodeRad)).toFloat(),
                        outerStrokeWidth * 0.24f,
                        nodePaint
                    )
                }
            }

            DialRingStyle.HEARTBEAT_RING -> {
                val pulseCount = 36
                val stepDeg = 360.0 / pulseCount
                arcPaint.strokeCap = Paint.Cap.ROUND
                for (i in 0 until pulseCount) {
                    val isLit = (i.toFloat() / pulseCount.toFloat()) < outerProgress && sweep > 0.5f
                    val isPeak = i % 6 == 0 || i % 6 == 3
                    val rad = Math.toRadians(-90.0 + i * stepDeg)
                    val r0 = outerRadius - outerStrokeWidth * (if (isPeak) 0.58f else 0.24f)
                    val r1 = outerRadius + outerStrokeWidth * (if (isPeak) 0.62f else 0.24f)
                    arcPaint.color = if (isLit) palette.accentColor else palette.trackColor
                    arcPaint.strokeWidth = if (isPeak) outerStrokeWidth * 0.22f else outerStrokeWidth * 0.14f
                    canvas.drawLine(
                        dialCx + (r0 * cos(rad)).toFloat(),
                        dialCy + (r0 * sin(rad)).toFloat(),
                        dialCx + (r1 * cos(rad)).toFloat(),
                        dialCy + (r1 * sin(rad)).toFloat(),
                        arcPaint
                    )
                }
            }

            DialRingStyle.CAT_PAW_TICKS -> {
                val tickCount = 24
                val stepDeg = 360.0 / tickCount
                arcPaint.strokeCap = Paint.Cap.ROUND
                arcPaint.strokeWidth = outerStrokeWidth * 0.2f
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                for (i in 0 until tickCount) {
                    val isLit = (i.toFloat() / tickCount.toFloat()) < outerProgress && sweep > 0.5f
                    val deg = -90.0 + i * stepDeg
                    val rad = Math.toRadians(deg)
                    val r0 = outerRadius - outerStrokeWidth * 0.35f
                    val r1 = outerRadius + outerStrokeWidth * 0.35f
                    val col = if (isLit) palette.accentColor else palette.trackColor
                    arcPaint.color = col
                    canvas.drawLine(
                        dialCx + (r0 * cos(rad)).toFloat(),
                        dialCy + (r0 * sin(rad)).toFloat(),
                        dialCx + (r1 * cos(rad)).toFloat(),
                        dialCy + (r1 * sin(rad)).toFloat(),
                        arcPaint
                    )
                    if (i % 4 == 0) {
                        dotPaint.color = col
                        val pawR = outerRadius + outerStrokeWidth * 0.72f
                        canvas.drawCircle(
                            dialCx + (pawR * cos(rad)).toFloat(),
                            dialCy + (pawR * sin(rad)).toFloat(),
                            outerStrokeWidth * 0.16f,
                            dotPaint
                        )
                    }
                }
            }

            DialRingStyle.AURORA_DOUBLE -> {
                arcPaint.color = palette.trackColor
                arcPaint.strokeWidth = outerStrokeWidth * 0.8f
                canvas.drawCircle(dialCx, dialCy, outerRadius, arcPaint)
                val innerTraceR = outerRadius - outerStrokeWidth * 0.92f
                val innerTraceRect = RectF(
                    dialCx - innerTraceR,
                    dialCy - innerTraceR,
                    dialCx + innerTraceR,
                    dialCy + innerTraceR
                )
                arcPaint.strokeWidth = outerStrokeWidth * 0.24f
                for (i in 0 until 12) {
                    val isLit = (i.toFloat() / 12f) < outerProgress && sweep > 0.5f
                    arcPaint.color = if (isLit) {
                        ColorUtils.setAlphaComponent(palette.accentColor, 175)
                    } else {
                        ColorUtils.setAlphaComponent(palette.trackColor, 140)
                    }
                    canvas.drawArc(innerTraceRect, -90f + i * 30f, 14f, false, arcPaint)
                }
                if (sweep > 0.5f) {
                    arcPaint.color = ColorUtils.setAlphaComponent(palette.accentColor, 56)
                    arcPaint.strokeWidth = outerStrokeWidth * 1.65f
                    canvas.drawArc(outerRect, -90f, sweep, false, arcPaint)
                    arcPaint.color = palette.accentColor
                    arcPaint.strokeWidth = outerStrokeWidth * 0.8f
                    canvas.drawArc(outerRect, -90f, sweep, false, arcPaint)
                }
            }

            DialRingStyle.NEKO_CONSTELLATION -> {
                arcPaint.color = ColorUtils.setAlphaComponent(palette.trackColor, 115)
                arcPaint.strokeWidth = outerStrokeWidth * 0.28f
                canvas.drawCircle(dialCx, dialCy, outerRadius, arcPaint)
                val nodeCount = 6
                val pts = (0 until nodeCount).map { i ->
                    val rad = Math.toRadians(-90.0 + i * (360.0 / nodeCount))
                    val rScale = if (i % 2 == 0) 1.02f else 0.94f
                    Pair(
                        dialCx + (outerRadius * rScale * cos(rad)).toFloat(),
                        dialCy + (outerRadius * rScale * sin(rad)).toFloat()
                    )
                }
                val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                arcPaint.strokeCap = Paint.Cap.ROUND
                arcPaint.strokeWidth = outerStrokeWidth * 0.42f
                for (i in 0 until nodeCount) {
                    val isLit = (i.toFloat() / nodeCount.toFloat()) < outerProgress && sweep > 0.5f
                    val (x0, y0) = pts[i]
                    val (x1, y1) = pts[(i + 1) % nodeCount]
                    arcPaint.color = if (isLit) palette.accentColor else palette.trackColor
                    canvas.drawLine(x0, y0, x1, y1, arcPaint)
                }
                pts.forEachIndexed { i, (px, py) ->
                    val isLit = (i.toFloat() / nodeCount.toFloat()) < outerProgress && sweep > 0.5f
                    nodePaint.color = if (isLit) palette.accentColor else palette.trackColor
                    canvas.drawCircle(px, py, outerStrokeWidth * 0.36f, nodePaint)
                }
            }

            DialRingStyle.HEX_GRID -> {
                val blockCount = 12
                val stepDeg = 360f / blockCount
                val blockSweep = stepDeg * 0.72f
                arcPaint.strokeCap = Paint.Cap.BUTT
                arcPaint.strokeWidth = outerStrokeWidth * 0.92f
                for (i in 0 until blockCount) {
                    val isLit = (i.toFloat() / blockCount.toFloat()) < outerProgress && sweep > 0.5f
                    arcPaint.color = if (isLit) palette.accentColor else palette.trackColor
                    canvas.drawArc(outerRect, -90f + i * stepDeg, blockSweep, false, arcPaint)
                }
            }

            DialRingStyle.SONAR_RIPPLE -> {
                val ringScales = listOf(1.06f, 0.94f, 0.82f)
                ringScales.forEachIndexed { idx, scale ->
                    val r = outerRadius * scale
                    arcPaint.strokeWidth = outerStrokeWidth * (if (idx == 0) 0.55f else 0.35f)
                    arcPaint.color = ColorUtils.setAlphaComponent(palette.trackColor, 180 - idx * 45)
                    canvas.drawCircle(dialCx, dialCy, r, arcPaint)
                    if (sweep > 0.5f) {
                        val rect = RectF(dialCx - r, dialCy - r, dialCx + r, dialCy + r)
                        arcPaint.color = ColorUtils.setAlphaComponent(palette.accentColor, 240 - idx * 65)
                        canvas.drawArc(rect, -90f, sweep, false, arcPaint)
                    }
                }
            }

            DialRingStyle.SOLAR_FLARE -> {
                val rayCount = 28
                val stepDeg = 360.0 / rayCount
                arcPaint.strokeCap = Paint.Cap.ROUND
                for (i in 0 until rayCount) {
                    val isLit = (i.toFloat() / rayCount.toFloat()) < outerProgress && sweep > 0.5f
                    val isLong = i % 2 == 0
                    val rad = Math.toRadians(-90.0 + i * stepDeg)
                    val r0 = outerRadius - outerStrokeWidth * 0.28f
                    val r1 = outerRadius + outerStrokeWidth * (if (isLong) 0.65f else 0.32f)
                    arcPaint.strokeWidth = outerStrokeWidth * (if (isLong) 0.26f else 0.16f)
                    arcPaint.color = if (isLit) palette.accentColor else palette.trackColor
                    canvas.drawLine(
                        dialCx + (r0 * cos(rad)).toFloat(),
                        dialCy + (r0 * sin(rad)).toFloat(),
                        dialCx + (r1 * cos(rad)).toFloat(),
                        dialCy + (r1 * sin(rad)).toFloat(),
                        arcPaint
                    )
                }
            }

            DialRingStyle.CLASSIC,
            DialRingStyle.SLIM,
            DialRingStyle.SOFT_HALO -> {
                arcPaint.color = palette.trackColor
                canvas.drawCircle(dialCx, dialCy, outerRadius, arcPaint)
                if (sweep > 0.5f) {
                    if (settings.dialRingStyle == DialRingStyle.SOFT_HALO) {
                        arcPaint.color = ColorUtils.setAlphaComponent(palette.accentColor, 46)
                        arcPaint.strokeWidth = outerStrokeWidth * 1.85f
                        canvas.drawArc(outerRect, -90f, sweep, false, arcPaint)
                    }
                    arcPaint.color = palette.accentColor
                    arcPaint.strokeWidth = outerStrokeWidth
                    canvas.drawArc(outerRect, -90f, sweep, false, arcPaint)
                }
            }
        }

        // Inner 3 Wi-Fi signal arcs
        val innerRadius = dialSize * (96f / 320f) * ringScale
        val innerStrokeFactor = when (settings.dialRingStyle) {
            DialRingStyle.CLASSIC -> 7.5f / 320f
            DialRingStyle.SLIM -> 5.5f / 320f
            DialRingStyle.SOFT_HALO -> 8f / 320f
            DialRingStyle.RADAR_SEGMENTS -> 7f / 320f
            DialRingStyle.ORBIT_DOTS -> 6.5f / 320f
            DialRingStyle.DOUBLE_PULSE -> 6.5f / 320f
            DialRingStyle.PAW_CROWN -> 8f / 320f
            DialRingStyle.COSMIC_NEBULA -> 7f / 320f
            DialRingStyle.HEARTBEAT_RING -> 7f / 320f
            DialRingStyle.CAT_PAW_TICKS -> 7f / 320f
            DialRingStyle.AURORA_DOUBLE -> 7.5f / 320f
            DialRingStyle.NEKO_CONSTELLATION -> 7f / 320f
            DialRingStyle.HEX_GRID -> 7.5f / 320f
            DialRingStyle.SONAR_RIPPLE -> 6.5f / 320f
            DialRingStyle.SOLAR_FLARE -> 7f / 320f
        }
        val innerStrokeWidth = dialSize * innerStrokeFactor * ringScale
        val innerRect = RectF(
            dialCx - innerRadius,
            dialCy - innerRadius,
            dialCx + innerRadius,
            dialCy + innerRadius
        )
        val litSegments = if (visualState == ConnectionVisualState.STOPPED) {
            emptySet()
        } else {
            snapshot.litSegments
        }
        val segmentSpecs = listOf(
            Triple(1, -133f, 24f),
            Triple(2, -101f, 22f),
            Triple(3, -71f, 24f)
        )
        val glowAlpha = when (settings.dialRingStyle) {
            DialRingStyle.CLASSIC -> 64
            DialRingStyle.SLIM -> 26
            DialRingStyle.SOFT_HALO -> 108
            DialRingStyle.RADAR_SEGMENTS -> 44
            DialRingStyle.ORBIT_DOTS -> 76
            DialRingStyle.DOUBLE_PULSE -> 80
            DialRingStyle.PAW_CROWN -> 90
            DialRingStyle.COSMIC_NEBULA -> 90
            DialRingStyle.HEARTBEAT_RING -> 76
            DialRingStyle.CAT_PAW_TICKS -> 72
            DialRingStyle.AURORA_DOUBLE -> 96
            DialRingStyle.NEKO_CONSTELLATION -> 90
            DialRingStyle.HEX_GRID -> 74
            DialRingStyle.SONAR_RIPPLE -> 94
            DialRingStyle.SOLAR_FLARE -> 86
        }
        segmentSpecs.forEach { (idx, startDeg, sweepDeg) ->
            val lit = idx in litSegments
            if (lit) {
                arcPaint.color = ColorUtils.setAlphaComponent(palette.accentColor, glowAlpha)
                arcPaint.strokeWidth = innerStrokeWidth * 1.9f
                canvas.drawArc(innerRect, startDeg, sweepDeg, false, arcPaint)
            }
            arcPaint.color = if (lit) palette.accentColor else palette.trackColor
            arcPaint.strokeWidth = innerStrokeWidth
            canvas.drawArc(innerRect, startDeg, sweepDeg, false, arcPaint)
        }

        // Center status text inside dial
        val title = statusTitle(context, visualState)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = palette.primaryText
            textAlign = Paint.Align.CENTER
            textSize = (dialSize * 0.165f).coerceIn(14f * scale, 28f * scale)
        }
        val titleBaseline = dialCy + (dialSize * 0.06f) - ((titlePaint.descent() + titlePaint.ascent()) / 2f)
        canvas.drawText(title, dialCx, titleBaseline, titlePaint)

        // Compact bottom telemetry line
        val subText = when (visualState) {
            ConnectionVisualState.ONLINE -> {
                val ping = snapshot.lastPingLatencyMs?.let { "${it}ms" } ?: "--"
                "${snapshot.wifiSpeedMbps} Mbps • $ping"
            }
            ConnectionVisualState.CONNECTING -> context.getString(R.string.status_connecting_subtitle)
            ConnectionVisualState.OFFLINE -> context.getString(R.string.status_offline_subtitle)
            ConnectionVisualState.STOPPED -> context.getString(R.string.status_stopped_subtitle)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = if (visualState == ConnectionVisualState.ONLINE) palette.accentColor else palette.mutedText
            textAlign = Paint.Align.CENTER
            textSize = (11.5f * scale).coerceAtLeast(10f)
        }
        val clippedSub = TextUtils.ellipsize(subText, subPaint, widthPx - 20f * scale, TextUtils.TruncateAt.END).toString()
        val subBaseline = heightPx - 11f * scale
        canvas.drawText(clippedSub, dialCx, subBaseline, subPaint)

        return bitmap
    }

    fun renderStatusBarWidget(
        context: Context,
        settings: AppSettings,
        snapshot: LiveMonitorSnapshot,
        widthDp: Int,
        heightDp: Int
    ): Bitmap {
        val safeWidthDp = widthDp.coerceIn(200, 560)
        val safeHeightDp = heightDp.coerceIn(48, 180)
        val scale = computePixelScale(safeWidthDp, safeHeightDp, maxPixelSide = 600f)
        val widthPx = (safeWidthDp * scale).roundToInt().coerceAtLeast(280)
        val heightPx = (safeHeightDp * scale).roundToInt().coerceAtLeast(80)

        val bitmap = createBitmap(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val palette = resolvePalette(settings)
        val typeface = loadFredokaTypeface(context)
        val visualState = effectiveVisualState(snapshot, settings)

        drawCardFrame(canvas, widthPx.toFloat(), heightPx.toFloat(), scale, palette)

        // Exact layout alignment with widget_mewo_status_bar.xml:
        // [flex weight=1 open target] [104dp mewo pill target] [52dp refresh target]
        val refreshSlotW = 52f * scale
        val mewoSlotW = 104f * scale
        val rightTargetsStart = (widthPx - refreshSlotW - mewoSlotW).coerceAtLeast(widthPx * 0.45f)

        val centerY = heightPx / 2f

        // 1. Cat badge on the left
        val catSize = (min(heightPx * 0.48f, 28f * scale)).roundToInt().coerceAtLeast(22)
        val catLeft = 14f * scale
        drawCatDrawable(
            context = context,
            canvas = canvas,
            left = catLeft,
            top = centerY - catSize / 2f,
            sizePx = catSize,
            tintColor = if (visualState == ConnectionVisualState.ONLINE) palette.accentColor else palette.mutedText
        )

        // 2. Status + Live telemetry lines between cat icon and right pills
        val textStart = catLeft + catSize + 10f * scale
        val textMaxW = (rightTargetsStart - textStart - 8f * scale).coerceAtLeast(40f)

        val statusStr = statusTitle(context, visualState)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = palette.primaryText
            textSize = 15.5f * scale
        }
        val clippedTitle = TextUtils.ellipsize(statusStr, titlePaint, textMaxW, TextUtils.TruncateAt.END).toString()

        val liveStr = formatLiveLine(context, visualState, snapshot)
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = if (visualState == ConnectionVisualState.ONLINE) palette.accentColor else palette.mutedText
            textSize = 11f * scale
        }
        val clippedSub = TextUtils.ellipsize(liveStr, subPaint, textMaxW, TextUtils.TruncateAt.END).toString()

        canvas.drawText(clippedTitle, textStart, centerY - 2.5f * scale, titlePaint)
        canvas.drawText(clippedSub, textStart, centerY + 13.5f * scale, subPaint)

        // 3. mewo:X pill centered inside the 104dp hit target
        val pillCenterX = widthPx - refreshSlotW - mewoSlotW / 2f
        val pillW = (mewoSlotW - 10f * scale).coerceAtLeast(56f)
        val pillH = min(heightPx - 14f * scale, 34f * scale).coerceAtLeast(26f)
        val pillRect = RectF(
            pillCenterX - pillW / 2f,
            centerY - pillH / 2f,
            pillCenterX + pillW / 2f,
            centerY + pillH / 2f
        )
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = palette.accentColor
        }
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillPaint)

        val mewoLabel = context.getString(R.string.mewo_counter_label, settings.mewoCount)
        val mewoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = palette.onAccent
            textAlign = Paint.Align.CENTER
            textSize = 12f * scale
        }
        val fittedMewo = TextUtils.ellipsize(mewoLabel, mewoPaint, pillW - 12f * scale, TextUtils.TruncateAt.END).toString()
        val mewoBaseline = centerY - ((mewoPaint.descent() + mewoPaint.ascent()) / 2f)
        canvas.drawText(fittedMewo, pillCenterX, mewoBaseline, mewoPaint)

        // 4. Refresh icon centered inside the 52dp hit target
        val refreshCenterX = widthPx - refreshSlotW / 2f - 2f * scale
        val refreshRadius = (min(heightPx * 0.34f, 15f * scale))
        drawRefreshGlyph(canvas, refreshCenterX, centerY, refreshRadius, scale, palette)

        return bitmap
    }

    fun renderCounterWidget(
        context: Context,
        settings: AppSettings,
        snapshot: LiveMonitorSnapshot,
        widthDp: Int,
        heightDp: Int
    ): Bitmap {
        val safeWidthDp = widthDp.coerceIn(110, 420)
        val safeHeightDp = heightDp.coerceIn(48, 220)
        val scale = computePixelScale(safeWidthDp, safeHeightDp, maxPixelSide = 440f)
        val widthPx = (safeWidthDp * scale).roundToInt().coerceAtLeast(180)
        val heightPx = (safeHeightDp * scale).roundToInt().coerceAtLeast(84)

        val bitmap = createBitmap(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val palette = resolvePalette(settings)
        val typeface = loadFredokaTypeface(context)
        val visualState = effectiveVisualState(snapshot, settings)

        drawCardFrame(canvas, widthPx.toFloat(), heightPx.toFloat(), scale, palette)

        // Subtle open-app status dot + mini launch indicator in top-right 48dp hit target
        val cornerCx = widthPx - 18f * scale
        val cornerCy = 18f * scale
        val dotColor = when (visualState) {
            ConnectionVisualState.ONLINE -> palette.accentColor
            ConnectionVisualState.CONNECTING -> ColorUtils.setAlphaComponent(palette.accentColor, 150)
            ConnectionVisualState.OFFLINE,
            ConnectionVisualState.STOPPED -> palette.outlineColor
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = dotColor
        }
        canvas.drawCircle(cornerCx, cornerCy, 4.5f * scale, dotPaint)

        val centerY = heightPx / 2f
        val catSize = (min(heightPx * 0.52f, 34f * scale)).roundToInt().coerceAtLeast(24)
        val catLeft = 14f * scale
        drawCatDrawable(
            context = context,
            canvas = canvas,
            left = catLeft,
            top = centerY - catSize / 2f,
            sizePx = catSize,
            tintColor = palette.accentColor
        )

        val textStart = catLeft + catSize + 10f * scale
        val maxTextW = (widthPx - textStart - 22f * scale).coerceAtLeast(48f)

        val mewoLabel = context.getString(R.string.mewo_counter_label, settings.mewoCount)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = palette.primaryText
            textSize = 17f * scale
        }
        val clippedTitle = TextUtils.ellipsize(mewoLabel, titlePaint, maxTextW, TextUtils.TruncateAt.END).toString()

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = palette.mutedText
            textSize = 11f * scale
        }
        val tapHint = context.getString(R.string.widget_tap_to_meow)
        val clippedSub = TextUtils.ellipsize(tapHint, subPaint, maxTextW, TextUtils.TruncateAt.END).toString()

        canvas.drawText(clippedTitle, textStart, centerY - 2f * scale, titlePaint)
        canvas.drawText(clippedSub, textStart, centerY + 14f * scale, subPaint)

        return bitmap
    }

    fun renderTreatBowlWidget(
        context: Context,
        settings: AppSettings,
        widthDp: Int,
        heightDp: Int
    ): Bitmap {
        val safeWidthDp = widthDp.coerceIn(140, 520)
        val safeHeightDp = heightDp.coerceIn(48, 220)
        val scale = computePixelScale(safeWidthDp, safeHeightDp, maxPixelSide = 520f)
        val widthPx = (safeWidthDp * scale).roundToInt().coerceAtLeast(220)
        val heightPx = (safeHeightDp * scale).roundToInt().coerceAtLeast(88)

        val bitmap = createBitmap(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val palette = resolvePalette(settings)
        val typeface = loadFredokaTypeface(context)

        drawCardFrame(canvas, widthPx.toFloat(), heightPx.toFloat(), scale, palette)

        val feedSlotW = 88f * scale
        val rightEdge = (widthPx - feedSlotW).coerceAtLeast(widthPx * 0.5f)
        val centerY = heightPx / 2f

        val catSize = (min(heightPx * 0.48f, 28f * scale)).roundToInt().coerceAtLeast(22)
        val catLeft = 14f * scale
        drawCatDrawable(
            context = context,
            canvas = canvas,
            left = catLeft,
            top = centerY - catSize / 2f,
            sizePx = catSize,
            tintColor = palette.accentColor
        )

        val textStart = catLeft + catSize + 10f * scale
        val textMaxW = (rightEdge - textStart - 8f * scale).coerceAtLeast(48f)

        val happiness = settings.treatHappiness.coerceIn(0, 100)
        val isPaused = com.example.treats.TreatBowlManager.isNightTime(
            sleepStartMinutes = settings.treatSleepStartMinutes,
            sleepEndMinutes = settings.treatSleepEndMinutes
        )
        val titleStr = context.getString(R.string.widget_treats_level, happiness)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = palette.primaryText
            textSize = 14.5f * scale
        }
        val clippedTitle = TextUtils.ellipsize(titleStr, titlePaint, textMaxW, TextUtils.TruncateAt.END).toString()

        val statusStr = when {
            happiness <= 0 -> context.getString(R.string.widget_treats_empty)
            isPaused -> context.getString(
                R.string.widget_treats_paused,
                com.example.treats.TreatBowlManager.formatTimeAmPm(settings.treatSleepEndMinutes)
            )
            else -> "${com.example.treats.TreatBowlManager.formatTimeAmPm(settings.treatSleepStartMinutes)}–${com.example.treats.TreatBowlManager.formatTimeAmPm(settings.treatSleepEndMinutes)}"
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = if (happiness <= 0 || isPaused) palette.accentColor else palette.mutedText
            textSize = 10f * scale
        }
        val clippedSub = TextUtils.ellipsize(statusStr, subPaint, textMaxW, TextUtils.TruncateAt.END).toString()

        canvas.drawText(clippedTitle, textStart, centerY - 6f * scale, titlePaint)

        // Compact happiness bar between title and subtitle
        val barTop = centerY - 1f * scale
        val barH = 5f * scale
        val barRect = RectF(textStart, barTop, textStart + textMaxW, barTop + barH)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = palette.trackColor
        }
        canvas.drawRoundRect(barRect, barH / 2f, barH / 2f, trackPaint)
        if (happiness > 0) {
            val fillRect = RectF(
                textStart,
                barTop,
                textStart + textMaxW * (happiness / 100f),
                barTop + barH
            )
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = palette.accentColor
            }
            canvas.drawRoundRect(fillRect, barH / 2f, barH / 2f, fillPaint)
        }

        canvas.drawText(clippedSub, textStart, centerY + 15.5f * scale, subPaint)

        // Right pill button: Feed +8%
        val pillCenterX = widthPx - feedSlotW / 2f - 4f * scale
        val pillW = (feedSlotW - 14f * scale).coerceAtLeast(54f)
        val pillH = min(heightPx - 16f * scale, 34f * scale).coerceAtLeast(26f)
        val pillRect = RectF(
            pillCenterX - pillW / 2f,
            centerY - pillH / 2f,
            pillCenterX + pillW / 2f,
            centerY + pillH / 2f
        )
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = palette.accentColor
        }
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillPaint)

        val feedLabel = context.getString(R.string.widget_treats_feed_action)
        val feedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = palette.onAccent
            textAlign = Paint.Align.CENTER
            textSize = 11f * scale
        }
        val fittedFeed = TextUtils.ellipsize(feedLabel, feedPaint, pillW - 8f * scale, TextUtils.TruncateAt.END).toString()
        val feedBaseline = centerY - ((feedPaint.descent() + feedPaint.ascent()) / 2f)
        canvas.drawText(fittedFeed, pillCenterX, feedBaseline, feedPaint)

        return bitmap
    }

    private fun computePixelScale(widthDp: Int, heightDp: Int, maxPixelSide: Float): Float {
        val maxDp = maxOf(widthDp, heightDp).toFloat().coerceAtLeast(1f)
        return (maxPixelSide / maxDp).coerceIn(1.25f, 2.5f)
    }

    private fun drawCardFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        scale: Float,
        palette: WidgetPalette
    ) {
        val inset = 1.5f * scale
        val corner = 20f * scale
        val rect = RectF(inset, inset, width - inset, height - inset)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = palette.cardBg
        }
        canvas.drawRoundRect(rect, corner, corner, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.3f * scale
            color = palette.outlineColor
        }
        canvas.drawRoundRect(rect, corner, corner, borderPaint)
    }

    private fun drawCatEars(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        dialSize: Float,
        outerRadius: Float,
        outerStrokeWidth: Float,
        litFraction: Float,
        trackColor: Int,
        accentColor: Int
    ) {
        val earColor = ColorUtils.blendARGB(trackColor, accentColor, litFraction.coerceIn(0f, 1f))
        val earStrokeWidth = (outerStrokeWidth * 0.42f).coerceAtLeast(3f)
        val earBaseRadius = outerRadius + outerStrokeWidth * 0.28f
        val earTipRadius = dialSize * 0.486f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = ColorUtils.setAlphaComponent(earColor, (36f * litFraction.coerceAtLeast(0.35f)).roundToInt())
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = earStrokeWidth
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = earColor
        }

        listOf(-128.0, -52.0).forEach { midDeg ->
            val startRad = Math.toRadians(midDeg - 15.0)
            val tipRad = Math.toRadians(midDeg)
            val endRad = Math.toRadians(midDeg + 15.0)

            val path = Path().apply {
                moveTo(cx + (earBaseRadius * cos(startRad)).toFloat(), cy + (earBaseRadius * sin(startRad)).toFloat())
                lineTo(cx + (earTipRadius * cos(tipRad)).toFloat(), cy + (earTipRadius * sin(tipRad)).toFloat())
                lineTo(cx + (earBaseRadius * cos(endRad)).toFloat(), cy + (earBaseRadius * sin(endRad)).toFloat())
            }
            canvas.drawPath(path, fillPaint)
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun drawRefreshGlyph(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        scale: Float,
        palette: WidgetPalette
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = palette.cardSurface
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.1f * scale
            color = palette.outlineColor
        }
        canvas.drawCircle(cx, cy, radius, bgPaint)
        canvas.drawCircle(cx, cy, radius, strokePaint)

        val iconR = radius * 0.46f
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f * scale
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = palette.accentColor
        }
        val iconRect = RectF(cx - iconR, cy - iconR, cx + iconR, cy + iconR)
        canvas.drawArc(iconRect, -40f, 285f, false, iconPaint)

        // Small arrowhead at end of arc (~ -40 deg)
        val tipAngle = Math.toRadians(-40.0)
        val tipX = cx + (iconR * cos(tipAngle)).toFloat()
        val tipY = cy + (iconR * sin(tipAngle)).toFloat()
        val arrowLen = iconR * 0.55f
        val arrowPath = Path().apply {
            moveTo(tipX - arrowLen * 0.85f, tipY - arrowLen * 0.15f)
            lineTo(tipX, tipY)
            lineTo(tipX - arrowLen * 0.12f, tipY - arrowLen * 0.9f)
        }
        canvas.drawPath(arrowPath, iconPaint)
    }

    private fun drawCatDrawable(
        context: Context,
        canvas: Canvas,
        left: Float,
        top: Float,
        sizePx: Int,
        tintColor: Int
    ) {
        val drawable = ContextCompat.getDrawable(context, R.drawable.ic_stat_mewo_cat)?.mutate() ?: return
        DrawableCompat.setTint(drawable, tintColor)
        val l = left.roundToInt()
        val t = top.roundToInt()
        drawable.setBounds(l, t, l + sizePx, t + sizePx)
        drawable.draw(canvas)
    }
}
