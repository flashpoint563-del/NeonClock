package com.garl1ck.neonclock.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color as AndroidColor
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.garl1ck.neonclock.model.ClockConfig
import com.garl1ck.neonclock.render.ClockTimeFormatter
import com.garl1ck.neonclock.render.FontRegistry
import com.garl1ck.neonclock.render.NeonClockRenderer
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun NeonClockPreviewCanvas(
    config: ClockConfig,
    effectiveLang: String,
    isManualPreviewActive: Boolean,
    onToggleManualPreview: () -> Unit,
    onShowSettings: () -> Unit,
    onDragStateChange: (Boolean) -> Unit,
    onConfigLiveChange: (ClockConfig) -> Unit,
    onConfigCommit: (ClockConfig) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current

    val renderer = remember { NeonClockRenderer() }
    DisposableEffect(Unit) {
        onDispose { renderer.release() }
    }

    var batteryLevel by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val updateBattery: (Intent?) -> Unit = { intent ->
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                if (level >= 0) {
                    batteryLevel = (level * 100) / scale
                }
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                updateBattery(intent)
            }
        }
        val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        updateBattery(sticky)
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    val latestConfig by rememberUpdatedState(config)
    val latestIsManualPreview by rememberUpdatedState(isManualPreviewActive)
    val latestOnTogglePreview by rememberUpdatedState(onToggleManualPreview)
    val latestOnShowSettings by rememberUpdatedState(onShowSettings)
    val latestOnDragStateChange by rememberUpdatedState(onDragStateChange)
    val latestOnConfigLiveChange by rememberUpdatedState(onConfigLiveChange)
    val latestOnConfigCommit by rememberUpdatedState(onConfigCommit)

    var isDraggingText by remember { mutableStateOf(false) }
    var dragTarget by remember { mutableIntStateOf(0) }

    val timeTypeface = remember(config.timeFontStyle) {
        FontRegistry.getTypeface(context, config.timeFontStyle)
    }
    val dateTypeface = remember(config.dateFontStyle) {
        FontRegistry.getTypeface(context, config.dateFontStyle)
    }
    val customTextTypeface = remember(config.customTextFontStyle) {
        FontRegistry.getTypeface(context, config.customTextFontStyle)
    }
    val ffpNeonTypeface = remember {
        FontRegistry.getColonFallbackTypeface(context)
    }

    val parsedTimeTextColor = remember(config.timeTextColor) {
        ClockTimeFormatter.parseColorSafe(config.timeTextColor, AndroidColor.WHITE)
    }
    val parsedTimeGlowColor = remember(config.timeGlowColor, config.timeGlowInherit, parsedTimeTextColor) {
        if (config.timeGlowInherit) parsedTimeTextColor
        else ClockTimeFormatter.parseColorSafe(config.timeGlowColor, AndroidColor.RED)
    }
    val parsedTimeGradientEnd = remember(config.timeGradientColorEnd) {
        ClockTimeFormatter.parseColorSafe(config.timeGradientColorEnd, AndroidColor.CYAN)
    }

    val parsedDateTextColor = remember(config.dateTextColor) {
        ClockTimeFormatter.parseColorSafe(config.dateTextColor, AndroidColor.WHITE)
    }
    val parsedDateGlowColor = remember(config.dateGlowColor, config.dateGlowInherit, parsedDateTextColor) {
        if (config.dateGlowInherit) parsedDateTextColor
        else ClockTimeFormatter.parseColorSafe(config.dateGlowColor, AndroidColor.CYAN)
    }
    val parsedDateGradientEnd = remember(config.dateGradientColorEnd) {
        ClockTimeFormatter.parseColorSafe(config.dateGradientColorEnd, AndroidColor.CYAN)
    }

    val parsedCustomTextColor = remember(config.customTextColor) {
        ClockTimeFormatter.parseColorSafe(config.customTextColor, AndroidColor.WHITE)
    }
    val parsedCustomTextGlowColor = remember(config.customTextGlowColor, config.customTextGlowInherit, parsedCustomTextColor) {
        if (config.customTextGlowInherit) parsedCustomTextColor
        else ClockTimeFormatter.parseColorSafe(config.customTextGlowColor, AndroidColor.MAGENTA)
    }
    val parsedFrameColor = remember(config.frameColor) {
        ClockTimeFormatter.parseColorSafe(config.frameColor, AndroidColor.CYAN)
    }
    val parsedBatteryColor = remember(config.batteryColor) {
        ClockTimeFormatter.parseColorSafe(config.batteryColor, AndroidColor.GREEN)
    }

    val sceneStyle = remember(
        timeTypeface,
        dateTypeface,
        customTextTypeface,
        ffpNeonTypeface,
        parsedTimeTextColor,
        parsedTimeGlowColor,
        parsedTimeGradientEnd,
        parsedDateTextColor,
        parsedDateGlowColor,
        parsedDateGradientEnd,
        parsedCustomTextColor,
        parsedCustomTextGlowColor,
        parsedFrameColor,
        parsedBatteryColor
    ) {
        NeonClockRenderer.SceneStyle(
            timeTypeface = timeTypeface,
            dateTypeface = dateTypeface,
            customTextTypeface = customTextTypeface,
            ffpNeonTypeface = ffpNeonTypeface,
            timeTextColor = parsedTimeTextColor,
            timeGlowColor = parsedTimeGlowColor,
            timeGradientEnd = parsedTimeGradientEnd,
            dateTextColor = parsedDateTextColor,
            dateGlowColor = parsedDateGlowColor,
            dateGradientEnd = parsedDateGradientEnd,
            customTextColor = parsedCustomTextColor,
            customTextGlowColor = parsedCustomTextGlowColor,
            frameColor = parsedFrameColor,
            batteryColor = parsedBatteryColor
        )
    }

    // Isolated draw-phase tick state: never read in composition!
    val drawTick = remember { mutableLongStateOf(System.currentTimeMillis()) }
    val calendar = remember { Calendar.getInstance() }

    LaunchedEffect(
        config.enableFlicker,
        config.colonStyle,
        config.flickerFps,
        config.showSeconds
    ) {
        if (config.enableFlicker || config.colonStyle == 1) {
            val frameDelay = 1000L / config.flickerFps.coerceAtLeast(15)
            while (true) {
                withFrameMillis {
                    drawTick.longValue = System.currentTimeMillis()
                }
                delay(frameDelay)
            }
        } else {
            while (true) {
                val now = System.currentTimeMillis()
                drawTick.longValue = now
                val delayMs = if (config.showSeconds) {
                    (1000L - (now % 1000L)).coerceAtLeast(16L)
                } else {
                    (60_000L - (now % 60_000L) + 50L).coerceAtLeast(100L)
                }
                delay(delayMs)
            }
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { offset ->
                        val sheetTop = size.height * (1f - latestConfig.sheetHeightFraction)
                        if (!latestIsManualPreview && offset.y > sheetTop) return@detectTapGestures
                        latestOnTogglePreview()
                    }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cfgAtDown = latestConfig
                    val sheetTop = size.height * (1f - cfgAtDown.sheetHeightFraction)
                    if (!latestIsManualPreview && down.position.y > sheetTop) return@awaitEachGesture

                    val threshold = 110.dp.toPx()
                    val canvasW = size.width.toFloat()
                    val canvasH = size.height.toFloat()

                    val candidates = buildList {
                        if (cfgAtDown.showTime) {
                            add(1 to hypot(down.position.x - canvasW * (cfgAtDown.timeX / 100f), down.position.y - canvasH * (cfgAtDown.timeY / 100f)))
                        }
                        if (cfgAtDown.showDate) {
                            add(2 to hypot(down.position.x - canvasW * (cfgAtDown.dateX / 100f), down.position.y - canvasH * (cfgAtDown.dateY / 100f)))
                        }
                        if (cfgAtDown.showBattery) {
                            add(3 to hypot(down.position.x - canvasW * (cfgAtDown.batteryX / 100f), down.position.y - canvasH * (cfgAtDown.batteryY / 100f)))
                        }
                        if (cfgAtDown.showCustomText && cfgAtDown.customText.isNotBlank()) {
                            add(4 to hypot(down.position.x - canvasW * (cfgAtDown.customTextX / 100f), down.position.y - canvasH * (cfgAtDown.customTextY / 100f)))
                        }
                    }

                    val best = candidates.filter { it.second < threshold }.minByOrNull { it.second }
                    val activeTarget = best?.first ?: 0

                    if (activeTarget != 0) {
                        var rawDragX = when (activeTarget) {
                            1 -> cfgAtDown.timeX
                            2 -> cfgAtDown.dateX
                            3 -> cfgAtDown.batteryX
                            else -> cfgAtDown.customTextX
                        }
                        var rawDragY = when (activeTarget) {
                            1 -> cfgAtDown.timeY
                            2 -> cfgAtDown.dateY
                            3 -> cfgAtDown.batteryY
                            else -> cfgAtDown.customTextY
                        }

                        dragTarget = activeTarget
                        isDraggingText = true
                        latestOnDragStateChange(true)

                        do {
                            val event = awaitPointerEvent()
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()

                            if (zoom != 1f || pan != Offset.Zero) {
                                val current = latestConfig
                                rawDragX = (rawDragX + (pan.x / size.width) * 100f).coerceIn(0f, 100f)
                                rawDragY = (rawDragY + (pan.y / size.height) * 100f).coerceIn(0f, 100f)

                                val curX = when (activeTarget) {
                                    1 -> current.timeX
                                    2 -> current.dateX
                                    3 -> current.batteryX
                                    else -> current.customTextX
                                }
                                val curY = when (activeTarget) {
                                    1 -> current.timeY
                                    2 -> current.dateY
                                    3 -> current.batteryY
                                    else -> current.customTextY
                                }

                                val snapCenterX = abs(rawDragX - 50f) < 2f
                                val snapOtherX = activeTarget != 1 && current.showTime && abs(rawDragX - current.timeX) < 2f
                                val snapDateX = activeTarget != 2 && current.showDate && abs(rawDragX - current.dateX) < 2f

                                if ((abs(curX - 50f) >= 0.1f && snapCenterX) ||
                                    (activeTarget != 1 && current.showTime && abs(curX - current.timeX) >= 0.1f && snapOtherX) ||
                                    (activeTarget != 2 && current.showDate && abs(curX - current.dateX) >= 0.1f && snapDateX)
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }

                                val snapCenterY = abs(rawDragY - 50f) < 2f
                                if (abs(curY - 50f) >= 0.1f && snapCenterY) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }

                                val finalX = when {
                                    snapCenterX -> 50f
                                    snapOtherX -> current.timeX
                                    snapDateX -> current.dateX
                                    else -> rawDragX
                                }
                                val finalY = if (snapCenterY) 50f else rawDragY

                                val updated = when (activeTarget) {
                                    1 -> current.copy(
                                        timeSize = (current.timeSize * zoom).coerceIn(2f, 60f),
                                        timeX = finalX,
                                        timeY = finalY
                                    )
                                    2 -> current.copy(
                                        dateSize = (current.dateSize * zoom).coerceIn(1f, 35f),
                                        dateX = finalX,
                                        dateY = finalY
                                    )
                                    3 -> current.copy(
                                        batterySize = (current.batterySize * zoom).coerceIn(2f, 20f),
                                        batteryX = finalX,
                                        batteryY = finalY
                                    )
                                    else -> current.copy(
                                        customTextSize = (current.customTextSize * zoom).coerceIn(2f, 30f),
                                        customTextX = finalX,
                                        customTextY = finalY
                                    )
                                }
                                latestOnConfigLiveChange(updated)
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } while (event.changes.any { it.pressed })

                        isDraggingText = false
                        dragTarget = 0
                        latestOnDragStateChange(false)
                        latestOnConfigCommit(latestConfig)
                    } else if (latestIsManualPreview && down.position.y >= size.height * 0.65f) {
                        var totalDy = 0f
                        val swipeThresholdPx = 28.dp.toPx()
                        do {
                            val event = awaitPointerEvent()
                            val pan = event.calculatePan()
                            totalDy += pan.y
                            if (totalDy < -swipeThresholdPx) {
                                event.changes.forEach { it.consume() }
                                latestOnShowSettings()
                                break
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
            }
    ) {
        val screenW = size.width
        val screenH = size.height

        if (isDraggingText) {
            val lineColor = Color.White.copy(alpha = 0.2f)
            val strokeWidth = 1.dp.toPx()

            drawLine(lineColor, Offset(screenW / 2f, 0f), Offset(screenW / 2f, screenH), strokeWidth)
            drawLine(lineColor, Offset(0f, screenH / 2f), Offset(screenW, screenH / 2f), strokeWidth)

            if (dragTarget != 2 && config.showDate) {
                val dx = screenW * (config.dateX / 100f)
                val dy = screenH * (config.dateY / 100f)
                drawLine(Color(0xFF0A84FF).copy(alpha = 0.3f), Offset(dx, 0f), Offset(dx, screenH), strokeWidth)
                drawLine(Color(0xFF0A84FF).copy(alpha = 0.3f), Offset(0f, dy), Offset(screenW, dy), strokeWidth)
            }
            if (dragTarget != 1 && config.showTime) {
                val tx = screenW * (config.timeX / 100f)
                val ty = screenH * (config.timeY / 100f)
                drawLine(Color(0xFF34C759).copy(alpha = 0.3f), Offset(tx, 0f), Offset(tx, screenH), strokeWidth)
                drawLine(Color(0xFF34C759).copy(alpha = 0.3f), Offset(0f, ty), Offset(screenW, ty), strokeWidth)
            }
        }

        val now = drawTick.longValue
        calendar.timeInMillis = now

        val colonChar = ClockTimeFormatter.getColonChar(config.colonStyle, now)
        val currentTimeDigits = ClockTimeFormatter.formatTimeDigits(
            hour24 = calendar.get(Calendar.HOUR_OF_DAY),
            minute = calendar.get(Calendar.MINUTE),
            second = calendar.get(Calendar.SECOND),
            is24Hour = config.is24Hour,
            showSeconds = config.showSeconds,
            colonChar = colonChar
        )
        val currentAmPm = ClockTimeFormatter.formatAmPm(
            is24Hour = config.is24Hour,
            showAmPm = config.showAmPm,
            isPm = calendar.get(Calendar.AM_PM) == Calendar.PM
        )
        val currentDateStr = ClockTimeFormatter.formatDate(
            calendar = calendar,
            lang = effectiveLang,
            dateFontStyle = config.dateFontStyle,
            dateFormat = config.dateFormat
        )

        drawIntoCanvas { canvas ->
            renderer.renderScene(
                canvas = canvas.nativeCanvas,
                config = config,
                style = sceneStyle,
                timeDigits = currentTimeDigits,
                amPmStr = currentAmPm,
                dateStr = currentDateStr,
                batteryLevel = batteryLevel,
                isCharging = isCharging,
                screenLeft = 0f,
                refWidth = screenW,
                surfaceHeight = screenH,
                density = density,
                alphaFactor = 1f,
                nowMillis = now
            )
        }
    }
}
