package com.example.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DinnerDining
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SetMeal
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import com.example.R
import com.example.audio.MewoAudioPlayer
import com.example.audio.MewoSound
import com.example.treats.TreatBowlManager
import com.example.treats.TreatNotificationResult
import com.example.ui.theme.AccentColorPreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.random.Random

private enum class MewoFoodKind(
    val tagKey: String,
    val labelResId: Int,
    val boost: Int,
    val particleCount: Int,
    val sound: MewoSound,
    val icon: ImageVector,
    val tintColor: Color
) {
    FISH(
        tagKey = "mewo_give_fish_button",
        labelResId = R.string.mewo_treats_fish,
        boost = 8,
        particleCount = 1,
        sound = MewoSound.CHIRP,
        icon = Icons.Outlined.Restaurant,
        tintColor = AccentColorPreset.SEAFOAM_MIST.color
    ),
    MILK(
        tagKey = "mewo_give_milk_button",
        labelResId = R.string.mewo_treats_milk,
        boost = 10,
        particleCount = 2,
        sound = MewoSound.MRRP,
        icon = Icons.Outlined.LocalCafe,
        tintColor = AccentColorPreset.WARM_CREAM.color
    ),
    SALMON(
        tagKey = "mewo_give_salmon_button",
        labelResId = R.string.mewo_treats_salmon,
        boost = 12,
        particleCount = 2,
        sound = MewoSound.MEOW,
        icon = Icons.Outlined.SetMeal,
        tintColor = AccentColorPreset.SAKURA_CORAL.color
    ),
    TUNA(
        tagKey = "mewo_give_tuna_button",
        labelResId = R.string.mewo_treats_tuna,
        boost = 14,
        particleCount = 2,
        sound = MewoSound.PURR,
        icon = Icons.Outlined.DinnerDining,
        tintColor = AccentColorPreset.PERIWINKLE.color
    ),
    CATNIP(
        tagKey = "mewo_give_catnip_button",
        labelResId = R.string.mewo_treats_catnip,
        boost = 15,
        particleCount = 3,
        sound = MewoSound.PURR,
        icon = Icons.Outlined.Spa,
        tintColor = AccentColorPreset.MATCHA_SAGE.color
    ),
    SHRIMP(
        tagKey = "mewo_give_shrimp_button",
        labelResId = R.string.mewo_treats_shrimp,
        boost = 18,
        particleCount = 2,
        sound = MewoSound.CHIRP,
        icon = Icons.Outlined.BakeryDining,
        tintColor = AccentColorPreset.HONEY_BUTTER.color
    )
}

private data class FallingTreat(
    val xFraction: Float,
    var yFraction: Float,
    val food: MewoFoodKind
)

private fun openAppNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", context.packageName, null)
        }
    }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private enum class SleepTimePickerTarget {
    STOP_UPDATING,
    START_AGAIN
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MewoTreatBowlCard(
    happiness: Int,
    nextDecayAtMs: Long,
    sleepStartMinutes: Int,
    sleepEndMinutes: Int,
    onFeed: (Int) -> Unit,
    onSyncTreatBowl: () -> Unit,
    onUpdateSleepSchedule: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    var tipIndex by remember { mutableIntStateOf(0) }
    var lastFedFood by remember { mutableStateOf<MewoFoodKind?>(null) }
    val treats = remember { mutableStateListOf<FallingTreat>() }
    var notifFeedback by remember { mutableStateOf<TreatNotificationResult?>(null) }
    var canNotify by remember { mutableStateOf(TreatBowlManager.canPostNotifications(context)) }
    var isNightResting by remember(sleepStartMinutes, sleepEndMinutes) {
        mutableStateOf(
            TreatBowlManager.isNightTime(
                sleepStartMinutes = sleepStartMinutes,
                sleepEndMinutes = sleepEndMinutes
            )
        )
    }
    var activePickerTarget by remember { mutableStateOf<SleepTimePickerTarget?>(null) }

    DisposableEffect(lifecycleOwner, context, sleepStartMinutes, sleepEndMinutes) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canNotify = TreatBowlManager.canPostNotifications(context)
                isNightResting = TreatBowlManager.isNightTime(
                    sleepStartMinutes = sleepStartMinutes,
                    sleepEndMinutes = sleepEndMinutes
                )
                if (canNotify && notifFeedback == TreatNotificationResult.BLOCKED_IN_SETTINGS) {
                    notifFeedback = null
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        canNotify = TreatBowlManager.canPostNotifications(context)
        if (granted && canNotify) {
            notifFeedback = TreatBowlManager.sendTestNotification(context)
        } else {
            notifFeedback = TreatNotificationResult.BLOCKED_IN_SETTINGS
            openAppNotificationSettings(context)
        }
    }

    LaunchedEffect(notifFeedback) {
        if (notifFeedback == TreatNotificationResult.SENT) {
            delay(3500L)
            notifFeedback = null
        }
    }

    val wisdomList = remember {
        listOf(
            "Cats spend ~70% of their lives sleeping — almost as much as idle Wi-Fi!",
            "A cat's purr vibrates around 25–150 Hz, very soothing for low-ping nights.",
            "Every fish snack boosts Mewo's packet-sniffing morale!",
            "Warm milk and tuna bites keep Mewo's whiskers extra glossy.",
            "Golden shrimp treats are Mewo's favorite midnight router snack.",
            "Mysticat approves of high-speed 5 GHz cat naps.",
            "Soft pastel themes are scientifically cozier on cat eyes."
        )
    }

    LaunchedEffect(nextDecayAtMs, happiness, sleepStartMinutes, sleepEndMinutes) {
        isNightResting = TreatBowlManager.isNightTime(
            sleepStartMinutes = sleepStartMinutes,
            sleepEndMinutes = sleepEndMinutes
        )
        if (happiness <= 0) return@LaunchedEffect
        while (isActive) {
            val now = System.currentTimeMillis()
            isNightResting = TreatBowlManager.isNightTime(
                nowMs = now,
                sleepStartMinutes = sleepStartMinutes,
                sleepEndMinutes = sleepEndMinutes
            )
            if (nextDecayAtMs <= 0L || now >= nextDecayAtMs) {
                onSyncTreatBowl()
                break
            }
            val waitMs = (nextDecayAtMs - now).coerceIn(1_000L, 60_000L)
            delay(waitMs)
        }
    }

    val animatedHappiness by animateFloatAsState(
        targetValue = (happiness.coerceIn(0, 100)) / 100f,
        animationSpec = tween(280),
        label = "treat_happiness"
    )

    LaunchedEffect(treats.isNotEmpty()) {
        if (treats.isEmpty()) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (treats.isNotEmpty()) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
            lastNanos = nowNanos

            val iterator = treats.listIterator()
            while (iterator.hasNext()) {
                val item = iterator.next()
                val nextY = item.yFraction + dt * 1.45f
                if (nextY >= 0.72f) {
                    iterator.remove()
                } else {
                    iterator.set(item.copy(yFraction = nextY))
                }
            }
        }
    }

    val accentColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_treat_bowl_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Restaurant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mewo_treats_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = stringResource(R.string.mewo_treats_happiness, happiness),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            val formattedStop = remember(sleepStartMinutes) {
                TreatBowlManager.formatTimeAmPm(sleepStartMinutes)
            }
            val formattedStart = remember(sleepEndMinutes) {
                TreatBowlManager.formatTimeAmPm(sleepEndMinutes)
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when {
                    happiness == 0 -> stringResource(R.string.mewo_treats_empty_hint)
                    isNightResting -> stringResource(R.string.mewo_treats_night_resting, formattedStop, formattedStart)
                    sleepStartMinutes == sleepEndMinutes -> stringResource(R.string.mewo_treats_desc_always)
                    else -> stringResource(R.string.mewo_treats_desc, formattedStop, formattedStart)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (happiness == 0 || isNightResting) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { animatedHappiness },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(MaterialTheme.shapes.extraLarge),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    // Falling treats
                    treats.forEach { treat ->
                        val tx = w * treat.xFraction
                        val ty = h * treat.yFraction
                        val foodColor = treat.food.tintColor
                        when (treat.food) {
                            MewoFoodKind.FISH -> {
                                drawOval(
                                    color = foodColor,
                                    topLeft = Offset(tx - 10f, ty - 5.5f),
                                    size = Size(20f, 11f)
                                )
                                val tail = Path().apply {
                                    moveTo(tx + 9f, ty)
                                    lineTo(tx + 16f, ty - 5f)
                                    lineTo(tx + 16f, ty + 5f)
                                    close()
                                }
                                drawPath(tail, color = foodColor)
                            }
                            MewoFoodKind.MILK -> {
                                val dropPath = Path().apply {
                                    moveTo(tx, ty - 9f)
                                    quadraticTo(tx + 8f, ty + 2f, tx, ty + 8f)
                                    quadraticTo(tx - 8f, ty + 2f, tx, ty - 9f)
                                    close()
                                }
                                drawPath(dropPath, color = foodColor)
                            }
                            MewoFoodKind.SALMON -> {
                                val slice = Path().apply {
                                    moveTo(tx - 11f, ty + 5f)
                                    lineTo(tx, ty - 7f)
                                    lineTo(tx + 11f, ty + 5f)
                                    close()
                                }
                                drawPath(slice, color = foodColor)
                                drawLine(
                                    color = accentColor.copy(alpha = 0.65f),
                                    start = Offset(tx - 5f, ty + 1f),
                                    end = Offset(tx + 5f, ty + 1f),
                                    strokeWidth = 2f,
                                    cap = StrokeCap.Round
                                )
                            }
                            MewoFoodKind.TUNA -> {
                                drawRoundRect(
                                    color = foodColor,
                                    topLeft = Offset(tx - 8f, ty - 6f),
                                    size = Size(16f, 12f),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                                )
                            }
                            MewoFoodKind.CATNIP -> {
                                drawCircle(
                                    color = foodColor,
                                    radius = 6.5f,
                                    center = Offset(tx, ty)
                                )
                            }
                            MewoFoodKind.SHRIMP -> {
                                drawArc(
                                    color = foodColor,
                                    startAngle = -35f,
                                    sweepAngle = 210f,
                                    useCenter = false,
                                    topLeft = Offset(tx - 8f, ty - 8f),
                                    size = Size(16f, 16f),
                                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                    // Treat mound inside bowl scaled by current happiness
                    val bowlLeft = w * 0.28f
                    val bowlRight = w * 0.72f
                    val bowlTop = h * 0.62f
                    val bowlBottom = h * 0.92f
                    if (animatedHappiness > 0.02f) {
                        val moundPeak = bowlTop - (h * 0.22f * animatedHappiness)
                        val moundPath = Path().apply {
                            moveTo(bowlLeft + w * 0.03f, bowlTop + 2f)
                            quadraticTo(w * 0.50f, moundPeak, bowlRight - w * 0.03f, bowlTop + 2f)
                            close()
                        }
                        drawPath(path = moundPath, color = accentColor.copy(alpha = 0.85f))
                    }

                    // Cute bowl outline at bottom center
                    val bowlPath = Path().apply {
                        moveTo(bowlLeft, bowlTop)
                        lineTo(bowlRight, bowlTop)
                        lineTo(w * 0.66f, bowlBottom)
                        lineTo(w * 0.34f, bowlBottom)
                        close()
                    }
                    drawPath(path = bowlPath, color = trackColor)
                    drawPath(
                        path = bowlPath,
                        color = accentColor.copy(alpha = 0.75f),
                        style = Stroke(width = 3f, join = StrokeJoin.Round, cap = StrokeCap.Round)
                    )
                    drawLine(
                        color = mutedColor.copy(alpha = 0.65f),
                        start = Offset(w * 0.43f, h * 0.77f),
                        end = Offset(w * 0.57f, h * 0.77f),
                        strokeWidth = 2.5f,
                        cap = StrokeCap.Round
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                val fed = lastFedFood
                Text(
                    text = if (fed != null) {
                        stringResource(
                            R.string.mewo_treats_fed_feedback,
                            stringResource(fed.labelResId),
                            fed.boost
                        )
                    } else {
                        wisdomList[tipIndex]
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (fed != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MewoFoodKind.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { food ->
                            val isLastFed = lastFedFood == food
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 52.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable(
                                        role = Role.Button,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            MewoAudioPlayer.playSound(food.sound)
                                            repeat(food.particleCount) { idx ->
                                                treats.add(
                                                    FallingTreat(
                                                        xFraction = Random.nextFloat() * 0.36f + 0.32f,
                                                        yFraction = 0.05f + idx * 0.07f,
                                                        food = food
                                                    )
                                                )
                                            }
                                            lastFedFood = food
                                            onFeed(food.boost)
                                            tipIndex = (tipIndex + 1) % wisdomList.size
                                        }
                                    )
                                    .testTag(food.tagKey),
                                shape = MaterialTheme.shapes.small,
                                color = if (isLastFed) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.background
                                },
                                border = BorderStroke(
                                    width = if (isLastFed) 1.5.dp else 1.dp,
                                    color = if (isLastFed) {
                                        food.tintColor
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(food.tintColor.copy(alpha = 0.20f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = food.icon,
                                            contentDescription = null,
                                            tint = food.tintColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(food.labelResId),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(R.string.mewo_treats_boost, food.boost),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = food.tintColor,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bedtime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.mewo_treats_quiet_hours_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activePickerTarget = SleepTimePickerTarget.STOP_UPDATING
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 56.dp)
                                .testTag("treat_sleep_start_button")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = stringResource(R.string.mewo_treats_stop_at_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = formattedStop,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activePickerTarget = SleepTimePickerTarget.START_AGAIN
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 56.dp)
                                .testTag("treat_sleep_end_button")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = stringResource(R.string.mewo_treats_start_at_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = formattedStart,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val result = TreatBowlManager.sendTestNotification(context)
                    canNotify = TreatBowlManager.canPostNotifications(context)
                    when (result) {
                        TreatNotificationResult.PERMISSION_REQUIRED -> {
                            notifFeedback = result
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }

                        TreatNotificationResult.BLOCKED_IN_SETTINGS -> {
                            notifFeedback = result
                            openAppNotificationSettings(context)
                        }

                        TreatNotificationResult.SENT -> {
                            notifFeedback = result
                        }
                    }
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("mewo_test_notification_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.mewo_treats_test_notification),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            val statusText = when {
                notifFeedback == TreatNotificationResult.SENT ->
                    stringResource(R.string.mewo_treats_test_sent)
                notifFeedback == TreatNotificationResult.PERMISSION_REQUIRED ->
                    stringResource(R.string.mewo_treats_notif_permission_needed)
                notifFeedback == TreatNotificationResult.BLOCKED_IN_SETTINGS || !canNotify ->
                    stringResource(R.string.mewo_treats_notif_blocked)
                else -> null
            }

            if (statusText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(enabled = !canNotify || notifFeedback == TreatNotificationResult.BLOCKED_IN_SETTINGS) {
                            openAppNotificationSettings(context)
                        }
                        .padding(vertical = 4.dp)
                )
            }
        }
    }

    val target = activePickerTarget
    if (target != null) {
        val initialMinutes = when (target) {
            SleepTimePickerTarget.STOP_UPDATING -> sleepStartMinutes
            SleepTimePickerTarget.START_AGAIN -> sleepEndMinutes
        }.coerceIn(0, 1439)

        key(target, initialMinutes) {
            QuietHoursTimePickerDialog(
                title = stringResource(
                    when (target) {
                        SleepTimePickerTarget.STOP_UPDATING -> R.string.mewo_treats_pick_stop_title
                        SleepTimePickerTarget.START_AGAIN -> R.string.mewo_treats_pick_start_title
                    }
                ),
                initialMinutes = initialMinutes,
                onDismiss = { activePickerTarget = null },
                onConfirm = { selectedMinutes ->
                    when (target) {
                        SleepTimePickerTarget.STOP_UPDATING ->
                            onUpdateSleepSchedule(selectedMinutes, sleepEndMinutes)
                        SleepTimePickerTarget.START_AGAIN ->
                            onUpdateSleepSchedule(sleepStartMinutes, selectedMinutes)
                    }
                    activePickerTarget = null
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuietHoursTimePickerDialog(
    title: String,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = false
    )
    var useKeyboardInput by remember { mutableStateOf(false) }

    val selectedMinutes = (timePickerState.hour * 60 + timePickerState.minute).coerceIn(0, 1439)
    val previewTime = TreatBowlManager.formatTimeAmPm(selectedMinutes)

    val pickerColors = TimePickerDefaults.colors(
        clockDialColor = MaterialTheme.colorScheme.background,
        clockDialSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
        clockDialUnselectedContentColor = MaterialTheme.colorScheme.onSurface,
        selectorColor = MaterialTheme.colorScheme.primary,
        containerColor = MaterialTheme.colorScheme.surface,
        periodSelectorBorderColor = MaterialTheme.colorScheme.outline,
        periodSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
        periodSelectorUnselectedContainerColor = MaterialTheme.colorScheme.background,
        periodSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
        periodSelectorUnselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
        timeSelectorUnselectedContainerColor = MaterialTheme.colorScheme.background,
        timeSelectorSelectedContentColor = MaterialTheme.colorScheme.primary,
        timeSelectorUnselectedContentColor = MaterialTheme.colorScheme.onSurface
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 384.dp)
                .fillMaxWidth()
                .imePadding(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = previewTime,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = { useKeyboardInput = !useKeyboardInput },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("treat_sleep_picker_mode_toggle")
                    ) {
                        Icon(
                            imageVector = if (useKeyboardInput) {
                                Icons.Outlined.Schedule
                            } else {
                                Icons.Outlined.Keyboard
                            },
                            contentDescription = stringResource(
                                if (useKeyboardInput) {
                                    R.string.mewo_treats_time_use_clock
                                } else {
                                    R.string.mewo_treats_time_use_keyboard
                                }
                            ),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    if (useKeyboardInput) {
                        TimeInput(
                            state = timePickerState,
                            colors = pickerColors
                        )
                    } else {
                        TimePicker(
                            state = timePickerState,
                            colors = pickerColors,
                            layoutType = TimePickerLayoutType.Vertical
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("treat_sleep_picker_cancel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.mewo_treats_time_cancel),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = { onConfirm(selectedMinutes) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("treat_sleep_picker_save_button")
                    ) {
                        Text(
                            text = stringResource(R.string.mewo_treats_time_save),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
