package com.garl1ck.neonclock.render

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import com.garl1ck.neonclock.model.ClockConfig
import kotlin.math.ceil

class NeonClockRenderer {

    data class SceneStyle(
        val timeTypeface: Typeface,
        val dateTypeface: Typeface,
        val customTextTypeface: Typeface,
        val ffpNeonTypeface: Typeface?,
        val timeTextColor: Int,
        val timeGlowColor: Int,
        val timeGradientEnd: Int,
        val dateTextColor: Int,
        val dateGlowColor: Int,
        val dateGradientEnd: Int,
        val customTextColor: Int,
        val customTextGlowColor: Int,
        val frameColor: Int,
        val batteryColor: Int
    )

    private data class TimeCacheKey(
        val timeDigits: String,
        val amPmStr: String,
        val textSizePx: Float,
        val textColorInt: Int,
        val glowColorInt: Int,
        val fontStyle: Int,
        val density: Float,
        val outerGlowIntensity: Float,
        val outerGlowSize: Float,
        val innerGlow: Boolean,
        val innerGlowIntensity: Float,
        val enableGlassTube: Boolean,
        val glassTubeAlpha: Int,
        val glassTubeSize: Float,
        val enableGradient: Boolean,
        val gradientColorEnd: Int,
        val gradientDirection: Int,
        val glowGradient: Boolean,
        val enableDropShadow: Boolean,
        val dropShadowAlpha: Float,
        val dropShadowOffset: Float,
        val letterSpacing: Float
    )

    private data class TextCacheKey(
        val text: String,
        val textSizePx: Float,
        val textColorInt: Int,
        val glowColorInt: Int,
        val fontStyle: Int,
        val density: Float,
        val outerGlowIntensity: Float,
        val outerGlowSize: Float,
        val innerGlow: Boolean,
        val innerGlowIntensity: Float,
        val enableGlassTube: Boolean,
        val glassTubeAlpha: Int,
        val glassTubeSize: Float,
        val enableGradient: Boolean,
        val gradientColorEnd: Int,
        val gradientDirection: Int,
        val glowGradient: Boolean,
        val enableDropShadow: Boolean,
        val dropShadowAlpha: Float,
        val dropShadowOffset: Float,
        val letterSpacing: Float
    )

    private class TextCacheSlot {
        var key: TextCacheKey? = null
        var litBitmap: Bitmap? = null
        var litCanvas: Canvas? = null
        var tubeBitmap: Bitmap? = null
        var tubeCanvas: Canvas? = null
        var originX: Float = 0f
        var originY: Float = 0f

        fun release() {
            litBitmap?.recycle()
            litBitmap = null
            litCanvas = null
            tubeBitmap?.recycle()
            tubeBitmap = null
            tubeCanvas = null
            key = null
        }
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val innerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dropShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glassBackingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val glassHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val ambientPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val frameFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val frameStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val batteryPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val textBounds = Rect()
    private val frameRect = RectF()
    private val innerFrameRect = RectF()
    private val batteryRect = RectF()
    private val batteryFillRect = RectF()
    private val batteryTipRect = RectF()

    // Cached BlurMaskFilters to avoid per-frame native allocations
    private var cachedInnerRadius = -1f
    private var cachedInnerMask: BlurMaskFilter? = null
    private val normalBlurCache = HashMap<Int, BlurMaskFilter>()

    private var cachedAmbientKey: Long = 0L
    private var cachedAmbientShader: RadialGradient? = null

    private var timeCacheKey: TimeCacheKey? = null
    private var timeLitBitmap: Bitmap? = null
    private var timeLitCanvas: Canvas? = null
    private var timeTubeBitmap: Bitmap? = null
    private var timeTubeCanvas: Canvas? = null
    private var timeCacheOriginX: Float = 0f
    private var timeCacheOriginY: Float = 0f

    private val dateCacheSlot = TextCacheSlot()
    private val customTextCacheSlot = TextCacheSlot()

    fun release() {
        timeLitBitmap?.recycle()
        timeLitBitmap = null
        timeLitCanvas = null
        timeTubeBitmap?.recycle()
        timeTubeBitmap = null
        timeTubeCanvas = null
        timeCacheKey = null

        dateCacheSlot.release()
        customTextCacheSlot.release()

        cachedInnerMask = null
        cachedInnerRadius = -1f
        normalBlurCache.clear()
        cachedAmbientShader = null
        cachedAmbientKey = 0L
    }

    private fun getInnerBlurMask(radius: Float): BlurMaskFilter {
        val clamped = maxOf(0.5f, radius)
        if (cachedInnerMask == null || kotlin.math.abs(cachedInnerRadius - clamped) > 0.25f) {
            cachedInnerRadius = clamped
            cachedInnerMask = BlurMaskFilter(clamped, BlurMaskFilter.Blur.INNER)
        }
        return cachedInnerMask!!
    }

    private fun getNormalBlurMask(radius: Float): BlurMaskFilter {
        val key = (maxOf(0.5f, radius) * 2f).toInt().coerceAtLeast(1)
        return normalBlurCache.getOrPut(key) {
            BlurMaskFilter(key / 2f, BlurMaskFilter.Blur.NORMAL)
        }
    }

    fun renderScene(
        canvas: Canvas,
        config: ClockConfig,
        style: SceneStyle,
        timeDigits: String,
        amPmStr: String,
        dateStr: String,
        batteryLevel: Int,
        isCharging: Boolean,
        screenLeft: Float,
        refWidth: Float,
        surfaceHeight: Float,
        density: Float,
        alphaFactor: Float,
        nowMillis: Long,
        pixelShiftX: Float = 0f,
        pixelShiftY: Float = 0f
    ) {
        if (alphaFactor <= 0.01f) return

        val timeFlicker = ClockTimeFormatter.computeFlickerFactor(
            enableFlicker = config.enableFlicker,
            flickerIntensity = config.flickerIntensity,
            flickerSpeed = config.flickerSpeed,
            timeMillis = nowMillis,
            flickerMode = config.flickerMode,
            phaseOffsetMs = 0L
        )
        val dateFlicker = ClockTimeFormatter.computeFlickerFactor(
            enableFlicker = config.enableFlicker,
            flickerIntensity = config.flickerIntensity,
            flickerSpeed = config.flickerSpeed,
            timeMillis = nowMillis,
            flickerMode = config.flickerMode,
            phaseOffsetMs = 1370L
        )
        val extraFlicker = ClockTimeFormatter.computeFlickerFactor(
            enableFlicker = config.enableFlicker,
            flickerIntensity = config.flickerIntensity,
            flickerSpeed = config.flickerSpeed,
            timeMillis = nowMillis,
            flickerMode = config.flickerMode,
            phaseOffsetMs = 2740L
        )

        val timeCenterX = screenLeft + refWidth * (config.timeX / 100f) + pixelShiftX
        val timeCenterY = surfaceHeight * (config.timeY / 100f) + pixelShiftY
        val timeSizePx = refWidth * (config.timeSize / 100f)

        val dateCenterX = screenLeft + refWidth * (config.dateX / 100f) + pixelShiftX
        val dateCenterY = surfaceHeight * (config.dateY / 100f) + pixelShiftY
        val dateSizePx = refWidth * (config.dateSize / 100f)

        val customCenterX = screenLeft + refWidth * (config.customTextX / 100f) + pixelShiftX
        val customCenterY = surfaceHeight * (config.customTextY / 100f) + pixelShiftY
        val customSizePx = refWidth * (config.customTextSize / 100f)

        val batteryCenterX = screenLeft + refWidth * (config.batteryX / 100f) + pixelShiftX
        val batteryCenterY = surfaceHeight * (config.batteryY / 100f) + pixelShiftY
        val batterySizePx = refWidth * (config.batterySize / 100f)

        // 1. Ambient Wall Glow behind clock/date
        if (config.enableAmbientGlow) {
            if (config.showTime && timeDigits.isNotEmpty()) {
                val baseRadius = maxOf(timeSizePx * 2.1f, refWidth * 0.40f) * (config.ambientGlowRadius / 100f)
                drawAmbientGlow(
                    canvas = canvas,
                    centerX = timeCenterX,
                    centerY = timeCenterY,
                    radiusX = baseRadius,
                    radiusY = baseRadius * 0.68f,
                    glowColorInt = style.timeGlowColor,
                    alphaPercent = config.ambientGlowAlpha,
                    alphaFactor = alphaFactor * timeFlicker
                )
            }
            if (config.showDate && dateStr.isNotEmpty()) {
                val baseRadius = maxOf(dateSizePx * 2.5f, refWidth * 0.28f) * (config.ambientGlowRadius / 100f)
                drawAmbientGlow(
                    canvas = canvas,
                    centerX = dateCenterX,
                    centerY = dateCenterY,
                    radiusX = baseRadius,
                    radiusY = baseRadius * 0.65f,
                    glowColorInt = style.dateGlowColor,
                    alphaPercent = config.ambientGlowAlpha * 0.85f,
                    alphaFactor = alphaFactor * dateFlicker
                )
            }
        }

        // 2. Neon Sign Frame / Backplate enclosing main elements
        if (config.enableFrame) {
            drawNeonFrame(
                canvas = canvas,
                config = config,
                style = style,
                timeDigits = timeDigits,
                amPmStr = amPmStr,
                dateStr = dateStr,
                timeCenterX = timeCenterX,
                timeCenterY = timeCenterY,
                timeSizePx = timeSizePx,
                dateCenterX = dateCenterX,
                dateCenterY = dateCenterY,
                dateSizePx = dateSizePx,
                customCenterX = customCenterX,
                customCenterY = customCenterY,
                customSizePx = customSizePx,
                density = density,
                alphaFactor = alphaFactor,
                flickerFactor = timeFlicker
            )
        }

        // 3. Time
        if (config.showTime && timeDigits.isNotEmpty()) {
            drawTime(
                canvas = canvas,
                timeDigits = timeDigits,
                amPmStr = amPmStr,
                centerX = timeCenterX,
                centerY = timeCenterY,
                textSizePx = timeSizePx,
                textColorInt = style.timeTextColor,
                glowColorInt = style.timeGlowColor,
                typeface = style.timeTypeface,
                density = density,
                alphaFactor = alphaFactor,
                outerGlowIntensity = config.timeOuterGlowIntensity,
                outerGlowSize = config.timeOuterGlowSize,
                innerGlow = config.timeInnerGlow,
                innerGlowIntensity = config.timeInnerGlowIntensity,
                enableGlassTube = config.enableGlassTube,
                glassTubeAlpha = config.glassTubeAlpha.toInt(),
                glassTubeSize = config.glassTubeSize,
                flickerFactor = timeFlicker,
                enableGradient = config.timeEnableGradient,
                gradientColorEnd = style.timeGradientEnd,
                gradientDirection = config.timeGradientDirection,
                glowGradient = config.timeGlowGradient,
                enableDropShadow = config.enableDropShadow,
                dropShadowAlpha = config.dropShadowAlpha,
                dropShadowOffset = config.dropShadowOffset,
                letterSpacing = config.timeLetterSpacing,
                fontStyle = config.timeFontStyle,
                ffpNeonTypeface = style.ffpNeonTypeface
            )
        }

        // 4. Date
        if (config.showDate && dateStr.isNotEmpty()) {
            drawTextCached(
                slot = dateCacheSlot,
                canvas = canvas,
                text = dateStr,
                centerX = dateCenterX,
                centerY = dateCenterY,
                textSizePx = dateSizePx,
                textColorInt = style.dateTextColor,
                glowColorInt = style.dateGlowColor,
                typeface = style.dateTypeface,
                density = density,
                alphaFactor = alphaFactor,
                outerGlowIntensity = config.dateOuterGlowIntensity,
                outerGlowSize = config.dateOuterGlowSize,
                innerGlow = config.dateInnerGlow,
                innerGlowIntensity = config.dateInnerGlowIntensity,
                enableGlassTube = config.enableGlassTube,
                glassTubeAlpha = config.glassTubeAlpha.toInt(),
                glassTubeSize = config.glassTubeSize,
                flickerFactor = dateFlicker,
                enableGradient = config.dateEnableGradient,
                gradientColorEnd = style.dateGradientEnd,
                gradientDirection = config.dateGradientDirection,
                glowGradient = config.dateGlowGradient,
                enableDropShadow = config.enableDropShadow,
                dropShadowAlpha = config.dropShadowAlpha,
                dropShadowOffset = config.dropShadowOffset,
                letterSpacing = config.dateLetterSpacing,
                fontStyle = config.dateFontStyle,
                useCache = true
            )
        }

        // 5. Custom Text Sign
        val trimmedCustom = config.customText.trim()
        if (config.showCustomText && trimmedCustom.isNotEmpty()) {
            drawTextCached(
                slot = customTextCacheSlot,
                canvas = canvas,
                text = trimmedCustom,
                centerX = customCenterX,
                centerY = customCenterY,
                textSizePx = customSizePx,
                textColorInt = style.customTextColor,
                glowColorInt = style.customTextGlowColor,
                typeface = style.customTextTypeface,
                density = density,
                alphaFactor = alphaFactor,
                outerGlowIntensity = config.timeOuterGlowIntensity,
                outerGlowSize = config.timeOuterGlowSize * 0.85f,
                innerGlow = config.timeInnerGlow,
                innerGlowIntensity = config.timeInnerGlowIntensity,
                enableGlassTube = config.enableGlassTube,
                glassTubeAlpha = config.glassTubeAlpha.toInt(),
                glassTubeSize = config.glassTubeSize * 0.8f,
                flickerFactor = extraFlicker,
                enableGradient = false,
                gradientColorEnd = style.customTextGlowColor,
                gradientDirection = 0,
                glowGradient = false,
                enableDropShadow = config.enableDropShadow,
                dropShadowAlpha = config.dropShadowAlpha,
                dropShadowOffset = config.dropShadowOffset,
                letterSpacing = 0.05f,
                fontStyle = config.customTextFontStyle,
                useCache = true
            )
        }

        // 6. Battery Indicator
        if (config.showBattery) {
            val effectiveBatteryColor = if (config.batteryLowWarning && batteryLevel <= 20 && !isCharging) {
                Color.parseColor("#FF3B30")
            } else {
                style.batteryColor
            }
            drawBatteryIndicator(
                canvas = canvas,
                batteryLevel = batteryLevel,
                isCharging = isCharging,
                batteryStyle = config.batteryStyle,
                centerX = batteryCenterX,
                centerY = batteryCenterY,
                sizePx = batterySizePx,
                colorInt = effectiveBatteryColor,
                typeface = style.dateTypeface,
                density = density,
                alphaFactor = alphaFactor,
                flickerFactor = extraFlicker
            )
        }
    }

    private fun drawAmbientGlow(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radiusX: Float,
        radiusY: Float,
        glowColorInt: Int,
        alphaPercent: Float,
        alphaFactor: Float
    ) {
        if (radiusX <= 1f || radiusY <= 1f || alphaFactor <= 0.01f) return
        val peakAlpha = (255f * (alphaPercent / 100f) * alphaFactor).toInt().coerceIn(0, 220)
        if (peakAlpha <= 0) return

        val r = Color.red(glowColorInt)
        val g = Color.green(glowColorInt)
        val b = Color.blue(glowColorInt)
        val cCenter = Color.argb(peakAlpha, r, g, b)
        val cMid = Color.argb((peakAlpha * 0.35f).toInt(), r, g, b)
        val cEdge = Color.argb(0, r, g, b)

        val key = (glowColorInt.toLong() shl 32) xor
            (peakAlpha.toLong() shl 16) xor
            (radiusX.toInt().toLong() shl 4) xor
            centerX.toInt().toLong() xor
            (centerY.toInt().toLong() shl 8)

        if (cachedAmbientShader == null || cachedAmbientKey != key) {
            cachedAmbientKey = key
            cachedAmbientShader = RadialGradient(
                centerX,
                centerY,
                maxOf(radiusX, radiusY),
                intArrayOf(cCenter, cMid, cEdge),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        ambientPaint.shader = cachedAmbientShader
        canvas.save()
        canvas.scale(1f, radiusY / radiusX, centerX, centerY)
        canvas.drawCircle(centerX, centerY, radiusX, ambientPaint)
        canvas.restore()
    }

    private fun drawNeonFrame(
        canvas: Canvas,
        config: ClockConfig,
        style: SceneStyle,
        timeDigits: String,
        amPmStr: String,
        dateStr: String,
        timeCenterX: Float,
        timeCenterY: Float,
        timeSizePx: Float,
        dateCenterX: Float,
        dateCenterY: Float,
        dateSizePx: Float,
        customCenterX: Float,
        customCenterY: Float,
        customSizePx: Float,
        density: Float,
        alphaFactor: Float,
        flickerFactor: Float
    ) {
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        if (config.showTime && timeDigits.isNotEmpty()) {
            val m = measureTimeLayout(timeDigits, amPmStr, timeSizePx, style.timeTypeface, config.timeLetterSpacing)
            minX = minOf(minX, timeCenterX - m.totalWidth / 2f)
            maxX = maxOf(maxX, timeCenterX + m.totalWidth / 2f)
            minY = minOf(minY, timeCenterY - m.contentHeight * 0.48f)
            maxY = maxOf(maxY, timeCenterY + m.contentHeight * 0.48f)
        }
        if (config.showDate && dateStr.isNotEmpty()) {
            measurePaint.isFakeBoldText = false
            measurePaint.letterSpacing = config.dateLetterSpacing
            measurePaint.typeface = style.dateTypeface
            measurePaint.textSize = dateSizePx
            val w = measurePaint.measureText(dateStr)
            minX = minOf(minX, dateCenterX - w / 2f)
            maxX = maxOf(maxX, dateCenterX + w / 2f)
            minY = minOf(minY, dateCenterY - dateSizePx * 0.65f)
            maxY = maxOf(maxY, dateCenterY + dateSizePx * 0.65f)
        }
        val trimmedCustom = config.customText.trim()
        if (config.showCustomText && trimmedCustom.isNotEmpty()) {
            measurePaint.isFakeBoldText = false
            measurePaint.letterSpacing = 0.05f
            measurePaint.typeface = style.customTextTypeface
            measurePaint.textSize = customSizePx
            val w = measurePaint.measureText(trimmedCustom)
            minX = minOf(minX, customCenterX - w / 2f)
            maxX = maxOf(maxX, customCenterX + w / 2f)
            minY = minOf(minY, customCenterY - customSizePx * 0.65f)
            maxY = maxOf(maxY, customCenterY + customSizePx * 0.65f)
        }

        if (!minX.isFinite() || !minY.isFinite()) return

        val padPx = config.framePadding * density
        frameRect.set(minX - padPx, minY - padPx * 0.8f, maxX + padPx, maxY + padPx * 0.8f)

        val cornerRadius = when (config.frameStyle) {
            1 -> minOf(frameRect.width(), frameRect.height()) * 0.5f
            else -> 20f * density
        }

        val backplateAlpha = (255f * (config.frameBackplateAlpha / 100f) * alphaFactor).toInt().coerceIn(0, 240)
        if (backplateAlpha > 0) {
            frameFillPaint.color = Color.argb(backplateAlpha, 10, 10, 14)
            canvas.drawRoundRect(frameRect, cornerRadius, cornerRadius, frameFillPaint)
        }

        if (config.frameStyle == 3) return // Backplate Only

        val r = Color.red(style.frameColor)
        val g = Color.green(style.frameColor)
        val b = Color.blue(style.frameColor)
        val litAlpha = (255f * alphaFactor * flickerFactor).toInt().coerceIn(0, 255)
        val glowAlpha = (180f * alphaFactor * flickerFactor).toInt().coerceIn(0, 255)

        // Outer neon border glow
        frameStrokePaint.strokeWidth = 3.2f * density
        frameStrokePaint.color = Color.argb(glowAlpha, r, g, b)
        frameStrokePaint.maskFilter = getNormalBlurMask(12f * density)
        canvas.drawRoundRect(frameRect, cornerRadius, cornerRadius, frameStrokePaint)

        // Crisp neon border core
        frameStrokePaint.maskFilter = null
        frameStrokePaint.strokeWidth = 1.8f * density
        frameStrokePaint.color = Color.argb(litAlpha, r, g, b)
        canvas.drawRoundRect(frameRect, cornerRadius, cornerRadius, frameStrokePaint)

        // White hot center line
        frameStrokePaint.strokeWidth = 0.8f * density
        frameStrokePaint.color = Color.argb((litAlpha * 0.85f).toInt(), 255, 255, 255)
        canvas.drawRoundRect(frameRect, cornerRadius, cornerRadius, frameStrokePaint)

        if (config.frameStyle == 2) {
            // Double border inner ring
            val inset = 6f * density
            innerFrameRect.set(
                frameRect.left + inset,
                frameRect.top + inset,
                frameRect.right - inset,
                frameRect.bottom - inset
            )
            val innerCorner = (cornerRadius - inset).coerceAtLeast(4f * density)
            frameStrokePaint.strokeWidth = 1.2f * density
            frameStrokePaint.color = Color.argb((litAlpha * 0.7f).toInt(), r, g, b)
            canvas.drawRoundRect(innerFrameRect, innerCorner, innerCorner, frameStrokePaint)
        }
    }

    private fun drawBatteryIndicator(
        canvas: Canvas,
        batteryLevel: Int,
        isCharging: Boolean,
        batteryStyle: Int,
        centerX: Float,
        centerY: Float,
        sizePx: Float,
        colorInt: Int,
        typeface: Typeface,
        density: Float,
        alphaFactor: Float,
        flickerFactor: Float
    ) {
        val clamped = batteryLevel.coerceIn(0, 100)
        val r = Color.red(colorInt)
        val g = Color.green(colorInt)
        val b = Color.blue(colorInt)
        val litAlpha = (255f * alphaFactor * flickerFactor).toInt().coerceIn(0, 255)
        val glowAlpha = (180f * alphaFactor * flickerFactor).toInt().coerceIn(0, 255)

        val textStr = ClockTimeFormatter.formatBatteryText(clamped, isCharging)

        if (batteryStyle == 0 || batteryStyle == 2) {
            batteryPaint.style = Paint.Style.FILL
            batteryPaint.typeface = typeface
            batteryPaint.textSize = sizePx
            batteryPaint.textAlign = Paint.Align.CENTER
            batteryPaint.letterSpacing = 0.04f

            batteryPaint.getTextBounds(textStr, 0, textStr.length, textBounds)
            val textOffsetY = if (batteryStyle == 2) -sizePx * 0.55f else 0f
            val baselineY = centerY + textOffsetY - textBounds.exactCenterY()

            // Glow
            batteryPaint.color = Color.argb(glowAlpha, r, g, b)
            batteryPaint.maskFilter = getNormalBlurMask(8f * density)
            canvas.drawText(textStr, centerX, baselineY, batteryPaint)

            // White-tinted core
            batteryPaint.maskFilter = null
            batteryPaint.color = Color.argb(litAlpha, 255, 255, 255)
            canvas.drawText(textStr, centerX, baselineY, batteryPaint)
        }

        if (batteryStyle == 1 || batteryStyle == 2) {
            val barWidth = maxOf(sizePx * 3.2f, 64f * density)
            val barHeight = maxOf(sizePx * 0.65f, 12f * density)
            val barCenterY = if (batteryStyle == 2) centerY + sizePx * 0.60f else centerY
            val left = centerX - barWidth / 2f
            val top = barCenterY - barHeight / 2f
            val right = centerX + barWidth / 2f
            val bottom = barCenterY + barHeight / 2f
            val corner = barHeight * 0.35f

            batteryRect.set(left, top, right, bottom)
            val tipW = maxOf(3f * density, barHeight * 0.22f)
            batteryTipRect.set(
                right + 2f * density,
                barCenterY - barHeight * 0.24f,
                right + 2f * density + tipW,
                barCenterY + barHeight * 0.24f
            )

            // Dark backing
            batteryPaint.style = Paint.Style.FILL
            batteryPaint.maskFilter = null
            batteryPaint.color = Color.argb((120f * alphaFactor).toInt().coerceIn(0, 255), 10, 12, 16)
            canvas.drawRoundRect(batteryRect, corner, corner, batteryPaint)

            // Neon fill
            val inset = 2.5f * density
            val usableW = (barWidth - inset * 2f).coerceAtLeast(1f)
            val fillW = (usableW * (clamped / 100f)).coerceAtLeast(if (clamped > 0) 3f * density else 0f)
            if (fillW > 0f) {
                batteryFillRect.set(left + inset, top + inset, left + inset + fillW, bottom - inset)
                batteryPaint.style = Paint.Style.FILL
                batteryPaint.color = Color.argb(glowAlpha, r, g, b)
                batteryPaint.maskFilter = getNormalBlurMask(6f * density)
                canvas.drawRoundRect(batteryFillRect, corner * 0.6f, corner * 0.6f, batteryPaint)

                batteryPaint.maskFilter = null
                batteryPaint.color = Color.argb(litAlpha, r, g, b)
                canvas.drawRoundRect(batteryFillRect, corner * 0.6f, corner * 0.6f, batteryPaint)
            }

            // Neon outline + terminal nub
            batteryPaint.style = Paint.Style.STROKE
            batteryPaint.strokeWidth = 1.6f * density
            batteryPaint.maskFilter = getNormalBlurMask(4f * density)
            batteryPaint.color = Color.argb(glowAlpha, r, g, b)
            canvas.drawRoundRect(batteryRect, corner, corner, batteryPaint)

            batteryPaint.maskFilter = null
            batteryPaint.color = Color.argb(litAlpha, 255, 255, 255)
            batteryPaint.strokeWidth = 1.0f * density
            canvas.drawRoundRect(batteryRect, corner, corner, batteryPaint)

            batteryPaint.style = Paint.Style.FILL
            canvas.drawRoundRect(batteryTipRect, 2f * density, 2f * density, batteryPaint)
        }
    }

    fun drawTime(
        canvas: Canvas,
        timeDigits: String,
        amPmStr: String,
        centerX: Float,
        centerY: Float,
        textSizePx: Float,
        textColorInt: Int,
        glowColorInt: Int,
        typeface: Typeface,
        density: Float,
        alphaFactor: Float,
        outerGlowIntensity: Float,
        outerGlowSize: Float,
        innerGlow: Boolean,
        innerGlowIntensity: Float,
        enableGlassTube: Boolean,
        glassTubeAlpha: Int,
        glassTubeSize: Float,
        flickerFactor: Float,
        enableGradient: Boolean,
        gradientColorEnd: Int,
        letterSpacing: Float,
        fontStyle: Int,
        ffpNeonTypeface: Typeface?,
        useCache: Boolean = true,
        gradientDirection: Int = 0,
        glowGradient: Boolean = false,
        enableDropShadow: Boolean = false,
        dropShadowAlpha: Float = 65f,
        dropShadowOffset: Float = 4f
    ) {
        if (timeDigits.isEmpty() || textSizePx <= 0f || alphaFactor <= 0.01f) return

        val key = TimeCacheKey(
            timeDigits = timeDigits,
            amPmStr = amPmStr,
            textSizePx = textSizePx,
            textColorInt = textColorInt,
            glowColorInt = glowColorInt,
            fontStyle = fontStyle,
            density = density,
            outerGlowIntensity = outerGlowIntensity,
            outerGlowSize = outerGlowSize,
            innerGlow = innerGlow,
            innerGlowIntensity = innerGlowIntensity,
            enableGlassTube = enableGlassTube,
            glassTubeAlpha = glassTubeAlpha,
            glassTubeSize = glassTubeSize,
            enableGradient = enableGradient,
            gradientColorEnd = gradientColorEnd,
            gradientDirection = gradientDirection,
            glowGradient = glowGradient,
            enableDropShadow = enableDropShadow,
            dropShadowAlpha = dropShadowAlpha,
            dropShadowOffset = dropShadowOffset,
            letterSpacing = letterSpacing
        )

        if (!useCache) {
            drawTimeInternal(
                litCanvas = canvas,
                tubeCanvas = if (enableGlassTube) canvas else null,
                key = key,
                centerX = centerX,
                centerY = centerY,
                typeface = typeface,
                ffpNeonTypeface = ffpNeonTypeface,
                alphaFactor = alphaFactor,
                flickerFactor = flickerFactor
            )
            return
        }

        if (key != timeCacheKey || timeLitBitmap == null || timeLitBitmap!!.isRecycled) {
            val metrics = measureTimeLayout(timeDigits, amPmStr, textSizePx, typeface, letterSpacing)
            val pad = computeGlowPadding(
                density = density,
                outerGlowSize = outerGlowSize,
                glassTubeSize = glassTubeSize,
                textSizePx = textSizePx,
                dropShadowOffset = if (enableDropShadow) dropShadowOffset else 0f
            )
            val bmpW = ceil(metrics.totalWidth + pad * 2f).toInt().coerceAtLeast(1)
            val bmpH = ceil(metrics.contentHeight + pad * 2f).toInt().coerceAtLeast(1)

            if (bmpW > MAX_CACHE_WIDTH || bmpH > MAX_CACHE_HEIGHT) {
                drawTimeInternal(
                    litCanvas = canvas,
                    tubeCanvas = if (enableGlassTube) canvas else null,
                    key = key,
                    centerX = centerX,
                    centerY = centerY,
                    typeface = typeface,
                    ffpNeonTypeface = ffpNeonTypeface,
                    alphaFactor = alphaFactor,
                    flickerFactor = flickerFactor
                )
                return
            }

            val existingLit = timeLitBitmap
            val targetLit = if (existingLit != null && !existingLit.isRecycled && existingLit.width == bmpW && existingLit.height == bmpH) {
                existingLit.eraseColor(Color.TRANSPARENT)
                existingLit
            } else {
                existingLit?.recycle()
                createBitmap(bmpW, bmpH)
            }
            val litCanvas = if (targetLit === existingLit && timeLitCanvas != null) {
                timeLitCanvas!!
            } else {
                Canvas(targetLit)
            }
            timeLitBitmap = targetLit
            timeLitCanvas = litCanvas

            var tubeCanvas: Canvas? = null
            if (enableGlassTube) {
                val existingTube = timeTubeBitmap
                val targetTube = if (existingTube != null && !existingTube.isRecycled && existingTube.width == bmpW && existingTube.height == bmpH) {
                    existingTube.eraseColor(Color.TRANSPARENT)
                    existingTube
                } else {
                    existingTube?.recycle()
                    createBitmap(bmpW, bmpH)
                }
                tubeCanvas = if (targetTube === existingTube && timeTubeCanvas != null) {
                    timeTubeCanvas!!
                } else {
                    Canvas(targetTube)
                }
                timeTubeBitmap = targetTube
                timeTubeCanvas = tubeCanvas
            } else {
                timeTubeBitmap?.recycle()
                timeTubeBitmap = null
                timeTubeCanvas = null
            }

            timeCacheOriginX = bmpW / 2f
            timeCacheOriginY = bmpH / 2f
            timeCacheKey = key

            drawTimeInternal(
                litCanvas = litCanvas,
                tubeCanvas = tubeCanvas,
                key = key,
                centerX = timeCacheOriginX,
                centerY = timeCacheOriginY,
                typeface = typeface,
                ffpNeonTypeface = ffpNeonTypeface,
                alphaFactor = 1f,
                flickerFactor = 1f
            )
        }

        if (enableGlassTube) {
            val tubeBmp = timeTubeBitmap
            if (tubeBmp != null && !tubeBmp.isRecycled) {
                bitmapPaint.alpha = (255f * alphaFactor).toInt().coerceIn(0, 255)
                canvas.drawBitmap(tubeBmp, centerX - timeCacheOriginX, centerY - timeCacheOriginY, bitmapPaint)
            }
        }

        val bmp = timeLitBitmap ?: return
        bitmapPaint.alpha = (255f * alphaFactor * flickerFactor).toInt().coerceIn(0, 255)
        canvas.drawBitmap(bmp, centerX - timeCacheOriginX, centerY - timeCacheOriginY, bitmapPaint)
    }

    fun drawDate(
        canvas: Canvas,
        text: String,
        centerX: Float,
        centerY: Float,
        textSizePx: Float,
        textColorInt: Int,
        glowColorInt: Int,
        typeface: Typeface,
        density: Float,
        alphaFactor: Float,
        outerGlowIntensity: Float,
        outerGlowSize: Float,
        innerGlow: Boolean,
        innerGlowIntensity: Float,
        enableGlassTube: Boolean,
        glassTubeAlpha: Int,
        glassTubeSize: Float,
        flickerFactor: Float,
        enableGradient: Boolean,
        gradientColorEnd: Int,
        letterSpacing: Float,
        fontStyle: Int,
        useCache: Boolean = true,
        gradientDirection: Int = 0,
        glowGradient: Boolean = false,
        enableDropShadow: Boolean = false,
        dropShadowAlpha: Float = 65f,
        dropShadowOffset: Float = 4f
    ) {
        drawTextCached(
            slot = dateCacheSlot,
            canvas = canvas,
            text = text,
            centerX = centerX,
            centerY = centerY,
            textSizePx = textSizePx,
            textColorInt = textColorInt,
            glowColorInt = glowColorInt,
            typeface = typeface,
            density = density,
            alphaFactor = alphaFactor,
            outerGlowIntensity = outerGlowIntensity,
            outerGlowSize = outerGlowSize,
            innerGlow = innerGlow,
            innerGlowIntensity = innerGlowIntensity,
            enableGlassTube = enableGlassTube,
            glassTubeAlpha = glassTubeAlpha,
            glassTubeSize = glassTubeSize,
            flickerFactor = flickerFactor,
            enableGradient = enableGradient,
            gradientColorEnd = gradientColorEnd,
            gradientDirection = gradientDirection,
            glowGradient = glowGradient,
            enableDropShadow = enableDropShadow,
            dropShadowAlpha = dropShadowAlpha,
            dropShadowOffset = dropShadowOffset,
            letterSpacing = letterSpacing,
            fontStyle = fontStyle,
            useCache = useCache
        )
    }

    private fun drawTextCached(
        slot: TextCacheSlot,
        canvas: Canvas,
        text: String,
        centerX: Float,
        centerY: Float,
        textSizePx: Float,
        textColorInt: Int,
        glowColorInt: Int,
        typeface: Typeface,
        density: Float,
        alphaFactor: Float,
        outerGlowIntensity: Float,
        outerGlowSize: Float,
        innerGlow: Boolean,
        innerGlowIntensity: Float,
        enableGlassTube: Boolean,
        glassTubeAlpha: Int,
        glassTubeSize: Float,
        flickerFactor: Float,
        enableGradient: Boolean,
        gradientColorEnd: Int,
        gradientDirection: Int,
        glowGradient: Boolean,
        enableDropShadow: Boolean,
        dropShadowAlpha: Float,
        dropShadowOffset: Float,
        letterSpacing: Float,
        fontStyle: Int,
        useCache: Boolean
    ) {
        if (text.isEmpty() || textSizePx <= 0f || alphaFactor <= 0.01f) return

        val key = TextCacheKey(
            text = text,
            textSizePx = textSizePx,
            textColorInt = textColorInt,
            glowColorInt = glowColorInt,
            fontStyle = fontStyle,
            density = density,
            outerGlowIntensity = outerGlowIntensity,
            outerGlowSize = outerGlowSize,
            innerGlow = innerGlow,
            innerGlowIntensity = innerGlowIntensity,
            enableGlassTube = enableGlassTube,
            glassTubeAlpha = glassTubeAlpha,
            glassTubeSize = glassTubeSize,
            enableGradient = enableGradient,
            gradientColorEnd = gradientColorEnd,
            gradientDirection = gradientDirection,
            glowGradient = glowGradient,
            enableDropShadow = enableDropShadow,
            dropShadowAlpha = dropShadowAlpha,
            dropShadowOffset = dropShadowOffset,
            letterSpacing = letterSpacing
        )

        if (!useCache) {
            drawTextInternal(
                litCanvas = canvas,
                tubeCanvas = if (enableGlassTube) canvas else null,
                key = key,
                centerX = centerX,
                centerY = centerY,
                typeface = typeface,
                alphaFactor = alphaFactor,
                flickerFactor = flickerFactor
            )
            return
        }

        if (key != slot.key || slot.litBitmap == null || slot.litBitmap!!.isRecycled) {
            measurePaint.isFakeBoldText = false
            measurePaint.letterSpacing = letterSpacing
            measurePaint.typeface = typeface
            measurePaint.textSize = textSizePx
            measurePaint.getTextBounds(text, 0, text.length, textBounds)
            val measuredWidth = maxOf(measurePaint.measureText(text), textBounds.width().toFloat())
            val measuredHeight = maxOf(textSizePx * 1.4f, textBounds.height().toFloat() * 1.3f)

            val pad = computeGlowPadding(
                density = density,
                outerGlowSize = outerGlowSize,
                glassTubeSize = glassTubeSize,
                textSizePx = textSizePx,
                dropShadowOffset = if (enableDropShadow) dropShadowOffset else 0f
            )
            val bmpW = ceil(measuredWidth + pad * 2f).toInt().coerceAtLeast(1)
            val bmpH = ceil(measuredHeight + pad * 2f).toInt().coerceAtLeast(1)

            if (bmpW > MAX_CACHE_WIDTH || bmpH > MAX_CACHE_HEIGHT) {
                drawTextInternal(
                    litCanvas = canvas,
                    tubeCanvas = if (enableGlassTube) canvas else null,
                    key = key,
                    centerX = centerX,
                    centerY = centerY,
                    typeface = typeface,
                    alphaFactor = alphaFactor,
                    flickerFactor = flickerFactor
                )
                return
            }

            val existingLit = slot.litBitmap
            val targetLit = if (existingLit != null && !existingLit.isRecycled && existingLit.width == bmpW && existingLit.height == bmpH) {
                existingLit.eraseColor(Color.TRANSPARENT)
                existingLit
            } else {
                existingLit?.recycle()
                createBitmap(bmpW, bmpH)
            }
            val litCanvas = if (targetLit === existingLit && slot.litCanvas != null) {
                slot.litCanvas!!
            } else {
                Canvas(targetLit)
            }
            slot.litBitmap = targetLit
            slot.litCanvas = litCanvas

            var tubeCanvas: Canvas? = null
            if (enableGlassTube) {
                val existingTube = slot.tubeBitmap
                val targetTube = if (existingTube != null && !existingTube.isRecycled && existingTube.width == bmpW && existingTube.height == bmpH) {
                    existingTube.eraseColor(Color.TRANSPARENT)
                    existingTube
                } else {
                    existingTube?.recycle()
                    createBitmap(bmpW, bmpH)
                }
                tubeCanvas = if (targetTube === existingTube && slot.tubeCanvas != null) {
                    slot.tubeCanvas!!
                } else {
                    Canvas(targetTube)
                }
                slot.tubeBitmap = targetTube
                slot.tubeCanvas = tubeCanvas
            } else {
                slot.tubeBitmap?.recycle()
                slot.tubeBitmap = null
                slot.tubeCanvas = null
            }

            slot.originX = bmpW / 2f
            slot.originY = bmpH / 2f
            slot.key = key

            drawTextInternal(
                litCanvas = litCanvas,
                tubeCanvas = tubeCanvas,
                key = key,
                centerX = slot.originX,
                centerY = slot.originY,
                typeface = typeface,
                alphaFactor = 1f,
                flickerFactor = 1f
            )
        }

        if (enableGlassTube) {
            val tubeBmp = slot.tubeBitmap
            if (tubeBmp != null && !tubeBmp.isRecycled) {
                bitmapPaint.alpha = (255f * alphaFactor).toInt().coerceIn(0, 255)
                canvas.drawBitmap(tubeBmp, centerX - slot.originX, centerY - slot.originY, bitmapPaint)
            }
        }

        val bmp = slot.litBitmap ?: return
        bitmapPaint.alpha = (255f * alphaFactor * flickerFactor).toInt().coerceIn(0, 255)
        canvas.drawBitmap(bmp, centerX - slot.originX, centerY - slot.originY, bitmapPaint)
    }

    private data class TimeLayoutMetrics(
        val digitSlotWidth: Float,
        val colonSlotWidth: Float,
        val digitsWidth: Float,
        val hasAmPm: Boolean,
        val amPmSizePx: Float,
        val amPmGap: Float,
        val amPmSlotWidth: Float,
        val totalWidth: Float,
        val contentHeight: Float
    )

    private fun measureTimeLayout(
        timeDigits: String,
        amPmStr: String,
        textSizePx: Float,
        typeface: Typeface,
        letterSpacing: Float
    ): TimeLayoutMetrics {
        measurePaint.isFakeBoldText = false
        measurePaint.letterSpacing = letterSpacing
        measurePaint.typeface = typeface
        measurePaint.textSize = textSizePx

        var maxDigitWidth = textSizePx * 0.44f
        for (d in '0'..'9') {
            val w = measurePaint.measureText(d.toString())
            if (w > maxDigitWidth) maxDigitWidth = w
        }
        val digitSlotWidth = maxDigitWidth * (1f + letterSpacing.coerceAtLeast(-0.12f) * 0.35f)
        val colonSampleW = maxOf(
            measurePaint.measureText(":"),
            measurePaint.measureText("•"),
            textSizePx * 0.24f
        )
        val colonSlotWidth = colonSampleW * (1f + letterSpacing.coerceAtLeast(-0.12f) * 0.35f)

        var digitsWidth = 0f
        for (i in timeDigits.indices) {
            val ch = timeDigits[i]
            digitsWidth += if (ch == ':' || ch == '•' || ch == '-' || ch == ' ') colonSlotWidth else digitSlotWidth
        }

        val hasAmPm = amPmStr.isNotEmpty()
        val amPmSizePx = textSizePx * 0.5f
        val amPmGap = if (hasAmPm) textSizePx * 0.14f else 0f
        val amPmSlotWidth = if (hasAmPm) {
            measurePaint.textSize = amPmSizePx
            maxOf(measurePaint.measureText("AM"), measurePaint.measureText("PM"))
        } else {
            0f
        }

        val totalWidth = digitsWidth + amPmGap + amPmSlotWidth
        return TimeLayoutMetrics(
            digitSlotWidth = digitSlotWidth,
            colonSlotWidth = colonSlotWidth,
            digitsWidth = digitsWidth,
            hasAmPm = hasAmPm,
            amPmSizePx = amPmSizePx,
            amPmGap = amPmGap,
            amPmSlotWidth = amPmSlotWidth,
            totalWidth = totalWidth,
            contentHeight = textSizePx * 1.45f
        )
    }

    private fun computeGlowPadding(
        density: Float,
        outerGlowSize: Float,
        glassTubeSize: Float,
        textSizePx: Float,
        dropShadowOffset: Float
    ): Float {
        val radiusMult = outerGlowSize / 100f
        return 56f * density * radiusMult +
            glassTubeSize * density * 1.5f +
            dropShadowOffset * density * 2.2f +
            textSizePx * 0.18f +
            12f * density
    }

    private fun createGradientShader(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        startColor: Int,
        endColor: Int,
        direction: Int
    ): LinearGradient {
        return when (direction) {
            1 -> LinearGradient(left, (top + bottom) * 0.5f, right, (top + bottom) * 0.5f, startColor, endColor, Shader.TileMode.CLAMP)
            2 -> LinearGradient((left + right) * 0.5f, top, (left + right) * 0.5f, bottom, startColor, endColor, Shader.TileMode.CLAMP)
            else -> LinearGradient(left, top, right, bottom, startColor, endColor, Shader.TileMode.CLAMP)
        }
    }

    private fun drawTimeInternal(
        litCanvas: Canvas,
        tubeCanvas: Canvas?,
        key: TimeCacheKey,
        centerX: Float,
        centerY: Float,
        typeface: Typeface,
        ffpNeonTypeface: Typeface?,
        alphaFactor: Float,
        flickerFactor: Float
    ) {
        val effectiveOuterGlow = key.outerGlowIntensity * flickerFactor
        val textSizePx = key.textSizePx
        val density = key.density

        glowPaint.isFakeBoldText = false
        corePaint.isFakeBoldText = false
        innerGlowPaint.isFakeBoldText = false
        dropShadowPaint.isFakeBoldText = false
        measurePaint.isFakeBoldText = false
        glassBackingPaint.isFakeBoldText = false
        glassHighlightPaint.isFakeBoldText = false

        if (key.fontStyle == 7) {
            corePaint.style = Paint.Style.FILL_AND_STROKE
            corePaint.strokeWidth = maxOf(0.5f, textSizePx * 0.015f)
            innerGlowPaint.style = Paint.Style.FILL_AND_STROKE
            innerGlowPaint.strokeWidth = corePaint.strokeWidth
        } else {
            corePaint.style = Paint.Style.FILL
            corePaint.strokeWidth = 0f
            innerGlowPaint.style = Paint.Style.FILL
            innerGlowPaint.strokeWidth = 0f
        }

        measurePaint.letterSpacing = key.letterSpacing
        glowPaint.letterSpacing = key.letterSpacing
        corePaint.letterSpacing = key.letterSpacing
        innerGlowPaint.letterSpacing = key.letterSpacing
        dropShadowPaint.letterSpacing = key.letterSpacing
        glassBackingPaint.letterSpacing = key.letterSpacing
        glassHighlightPaint.letterSpacing = key.letterSpacing

        val metrics = measureTimeLayout(key.timeDigits, key.amPmStr, textSizePx, typeface, key.letterSpacing)
        val startX = centerX - metrics.totalWidth / 2f

        measurePaint.typeface = typeface
        measurePaint.textSize = textSizePx
        measurePaint.getTextBounds("8", 0, 1, textBounds)
        val baselineY = centerY - textBounds.exactCenterY()

        var amPmBaselineY = baselineY
        if (metrics.hasAmPm) {
            measurePaint.textSize = metrics.amPmSizePx
            measurePaint.getTextBounds("A", 0, 1, textBounds)
            amPmBaselineY = (centerY - textSizePx * 0.08f) - textBounds.exactCenterY()
        }

        // 1. Unlit dark glass tube casing (stays visible when flickering!)
        if (key.enableGlassTube && tubeCanvas != null) {
            glassBackingPaint.textSize = textSizePx
            glassBackingPaint.textAlign = Paint.Align.CENTER
            glassBackingPaint.strokeWidth = key.glassTubeSize * density * 1.25f
            val casingAlpha = (180f * alphaFactor * (key.glassTubeAlpha / 100f)).toInt().coerceIn(0, 230)
            glassBackingPaint.color = Color.argb(casingAlpha, 12, 14, 18)

            var tubeX = startX
            for (i in key.timeDigits.indices) {
                val ch = key.timeDigits[i]
                val isColon = (ch == ':' || ch == '•' || ch == '-')
                glassBackingPaint.typeface = if (isColon && key.fontStyle == 3 && ffpNeonTypeface != null) ffpNeonTypeface else typeface
                val slotWidth = if (isColon || ch == ' ') metrics.colonSlotWidth else metrics.digitSlotWidth
                val colonOffsetX = if (isColon && key.fontStyle == 3) textSizePx * 0.15f else 0f
                val charCenterX = tubeX + slotWidth / 2f + colonOffsetX
                tubeCanvas.drawText(ch.toString(), charCenterX, baselineY, glassBackingPaint)
                tubeX += slotWidth
            }
            if (metrics.hasAmPm) {
                glassBackingPaint.typeface = typeface
                glassBackingPaint.textSize = metrics.amPmSizePx
                val amPmCenterX = tubeX + metrics.amPmGap + metrics.amPmSlotWidth / 2f
                tubeCanvas.drawText(key.amPmStr, amPmCenterX, amPmBaselineY, glassBackingPaint)
            }
        }

        // 2. 3D Drop Shadow
        if (key.enableDropShadow && key.dropShadowAlpha > 0f) {
            val dsAlpha = (255f * (key.dropShadowAlpha / 100f) * alphaFactor).toInt().coerceIn(0, 255)
            val dsOffsetPx = key.dropShadowOffset * density
            dropShadowPaint.textSize = textSizePx
            dropShadowPaint.textAlign = Paint.Align.CENTER
            dropShadowPaint.color = Color.argb(dsAlpha, 0, 0, 0)
            dropShadowPaint.maskFilter = getNormalBlurMask(maxOf(1f, dsOffsetPx * 0.85f))

            var dsX = startX
            for (i in key.timeDigits.indices) {
                val ch = key.timeDigits[i]
                val isColon = (ch == ':' || ch == '•' || ch == '-')
                dropShadowPaint.typeface = if (isColon && key.fontStyle == 3 && ffpNeonTypeface != null) ffpNeonTypeface else typeface
                val slotWidth = if (isColon || ch == ' ') metrics.colonSlotWidth else metrics.digitSlotWidth
                val colonOffsetX = if (isColon && key.fontStyle == 3) textSizePx * 0.15f else 0f
                val charCenterX = dsX + slotWidth / 2f + colonOffsetX
                litCanvas.drawText(ch.toString(), charCenterX + dsOffsetPx, baselineY + dsOffsetPx, dropShadowPaint)
                dsX += slotWidth
            }
            if (metrics.hasAmPm) {
                dropShadowPaint.typeface = typeface
                dropShadowPaint.textSize = metrics.amPmSizePx
                val amPmCenterX = dsX + metrics.amPmGap + metrics.amPmSlotWidth / 2f
                litCanvas.drawText(key.amPmStr, amPmCenterX + dsOffsetPx, amPmBaselineY + dsOffsetPx, dropShadowPaint)
            }
        }

        // 3. Core shader/color setup
        val textGradShader = if (key.enableGradient) {
            createGradientShader(
                left = startX,
                top = baselineY - textSizePx,
                right = startX + metrics.totalWidth,
                bottom = baselineY,
                startColor = key.textColorInt,
                endColor = key.gradientColorEnd,
                direction = key.gradientDirection
            )
        } else null

        if (textGradShader != null) {
            corePaint.shader = textGradShader
        } else {
            corePaint.shader = null
            corePaint.color = key.textColorInt
        }

        corePaint.textSize = textSizePx
        corePaint.textAlign = Paint.Align.CENTER
        corePaint.alpha = (255f * alphaFactor * flickerFactor).toInt().coerceIn(0, 255)
        if (effectiveOuterGlow > 0.5f) {
            corePaint.setShadowLayer(
                maxOf(0.5f, 3f * density * (effectiveOuterGlow / 100f)),
                0f,
                0f,
                key.glowColorInt
            )
        } else {
            corePaint.clearShadowLayer()
        }

        // 4. Outer Glow passes (skipped cleanly if intensity == 0)
        if (effectiveOuterGlow > 0.5f) {
            glowPaint.textSize = textSizePx
            glowPaint.textAlign = Paint.Align.CENTER

            val radiusMult = key.outerGlowSize / 100f
            val blur1 = maxOf(0.5f, 35f * density * radiusMult)
            val blur2 = maxOf(0.5f, 15f * density * radiusMult)
            val blur3 = maxOf(0.5f, 6f * density * radiusMult)

            val alpha1 = (140f * alphaFactor * (effectiveOuterGlow / 100f)).toInt().coerceIn(0, 255)
            val alpha2 = (200f * alphaFactor * (effectiveOuterGlow / 100f)).toInt().coerceIn(0, 255)
            val alpha3 = (255f * alphaFactor * (effectiveOuterGlow / 100f)).toInt().coerceIn(0, 255)

            if (key.enableGradient && key.glowGradient) {
                glowPaint.clearShadowLayer()
                glowPaint.shader = createGradientShader(
                    left = startX,
                    top = baselineY - textSizePx,
                    right = startX + metrics.totalWidth,
                    bottom = baselineY,
                    startColor = key.glowColorInt,
                    endColor = key.gradientColorEnd,
                    direction = key.gradientDirection
                )
            } else {
                glowPaint.shader = null
                glowPaint.maskFilter = null
            }

            val r = Color.red(key.glowColorInt)
            val g = Color.green(key.glowColorInt)
            val b = Color.blue(key.glowColorInt)
            val shadowColor1 = Color.argb(alpha1, r, g, b)
            val shadowColor2 = Color.argb(alpha2, r, g, b)
            val shadowColor3 = Color.argb(alpha3, r, g, b)

            var currentX = startX
            for (i in key.timeDigits.indices) {
                val ch = key.timeDigits[i]
                val isColon = (ch == ':' || ch == '•' || ch == '-')
                glowPaint.typeface = if (isColon && key.fontStyle == 3 && ffpNeonTypeface != null) ffpNeonTypeface else typeface
                val slotWidth = if (isColon || ch == ' ') metrics.colonSlotWidth else metrics.digitSlotWidth
                val colonOffsetX = if (isColon && key.fontStyle == 3) textSizePx * 0.15f else 0f
                val charCenterX = currentX + slotWidth / 2f + colonOffsetX
                val charStr = ch.toString()

                if (key.enableGradient && key.glowGradient) {
                    glowPaint.alpha = alpha1
                    glowPaint.maskFilter = getNormalBlurMask(blur1 * 0.7f)
                    litCanvas.drawText(charStr, charCenterX, baselineY, glowPaint)

                    glowPaint.alpha = alpha2
                    glowPaint.maskFilter = getNormalBlurMask(blur2 * 0.7f)
                    litCanvas.drawText(charStr, charCenterX, baselineY, glowPaint)

                    glowPaint.alpha = alpha3
                    glowPaint.maskFilter = getNormalBlurMask(blur3 * 0.7f)
                    litCanvas.drawText(charStr, charCenterX, baselineY, glowPaint)
                } else {
                    glowPaint.color = shadowColor1
                    glowPaint.setShadowLayer(blur1, 0f, 0f, shadowColor1)
                    litCanvas.drawText(charStr, charCenterX, baselineY, glowPaint)

                    glowPaint.color = shadowColor2
                    glowPaint.setShadowLayer(blur2, 0f, 0f, shadowColor2)
                    litCanvas.drawText(charStr, charCenterX, baselineY, glowPaint)

                    glowPaint.color = shadowColor3
                    glowPaint.setShadowLayer(blur3, 0f, 0f, shadowColor3)
                    litCanvas.drawText(charStr, charCenterX, baselineY, glowPaint)
                }

                currentX += slotWidth
            }

            if (metrics.hasAmPm) {
                glowPaint.typeface = typeface
                glowPaint.textSize = metrics.amPmSizePx
                val amPmCenterX = currentX + metrics.amPmGap + metrics.amPmSlotWidth / 2f

                if (key.enableGradient && key.glowGradient) {
                    glowPaint.alpha = alpha1
                    glowPaint.maskFilter = getNormalBlurMask(maxOf(1f, 14f * density * radiusMult))
                    litCanvas.drawText(key.amPmStr, amPmCenterX, amPmBaselineY, glowPaint)

                    glowPaint.alpha = alpha2
                    glowPaint.maskFilter = getNormalBlurMask(maxOf(1f, 7f * density * radiusMult))
                    litCanvas.drawText(key.amPmStr, amPmCenterX, amPmBaselineY, glowPaint)
                } else {
                    glowPaint.color = shadowColor1
                    glowPaint.setShadowLayer(maxOf(0.5f, 20f * density * radiusMult), 0f, 0f, shadowColor1)
                    litCanvas.drawText(key.amPmStr, amPmCenterX, amPmBaselineY, glowPaint)

                    glowPaint.color = shadowColor2
                    glowPaint.setShadowLayer(maxOf(0.5f, 10f * density * radiusMult), 0f, 0f, shadowColor2)
                    litCanvas.drawText(key.amPmStr, amPmCenterX, amPmBaselineY, glowPaint)

                    glowPaint.color = shadowColor3
                    glowPaint.setShadowLayer(maxOf(0.5f, 4f * density * radiusMult), 0f, 0f, shadowColor3)
                    litCanvas.drawText(key.amPmStr, amPmCenterX, amPmBaselineY, glowPaint)
                }
            }
        }

        // 5. Core + Genuine Inner White Hot-Core Glow (Blur.INNER keeps colored/gradient rim intact!)
        val innerMask = if (key.innerGlow && key.innerGlowIntensity > 0f) {
            val innerRadius = maxOf(1f, minOf(textSizePx * 0.085f, (key.innerGlowIntensity / 100f) * density * 4.5f))
            getInnerBlurMask(innerRadius)
        } else null
        val innerAlpha = (255f * alphaFactor * (key.innerGlowIntensity / 100f) * flickerFactor).toInt().coerceIn(0, 255)

        var currentX = startX
        for (i in key.timeDigits.indices) {
            val ch = key.timeDigits[i]
            val isColon = (ch == ':' || ch == '•' || ch == '-')
            val charTypeface = if (isColon && key.fontStyle == 3 && ffpNeonTypeface != null) ffpNeonTypeface else typeface
            corePaint.typeface = charTypeface
            val slotWidth = if (isColon || ch == ' ') metrics.colonSlotWidth else metrics.digitSlotWidth
            val colonOffsetX = if (isColon && key.fontStyle == 3) textSizePx * 0.15f else 0f
            val charCenterX = currentX + slotWidth / 2f + colonOffsetX
            val charStr = ch.toString()

            litCanvas.drawText(charStr, charCenterX, baselineY, corePaint)

            if (innerMask != null && innerAlpha > 0) {
                innerGlowPaint.typeface = charTypeface
                innerGlowPaint.textSize = textSizePx
                innerGlowPaint.textAlign = Paint.Align.CENTER
                innerGlowPaint.color = Color.argb(innerAlpha, 255, 255, 255)
                innerGlowPaint.maskFilter = innerMask
                litCanvas.drawText(charStr, charCenterX, baselineY, innerGlowPaint)
            }

            currentX += slotWidth
        }

        if (metrics.hasAmPm) {
            corePaint.typeface = typeface
            corePaint.textSize = metrics.amPmSizePx
            val amPmCenterX = currentX + metrics.amPmGap + metrics.amPmSlotWidth / 2f
            if (effectiveOuterGlow > 0.5f) {
                corePaint.setShadowLayer(maxOf(0.5f, 2f * density * (effectiveOuterGlow / 100f)), 0f, 0f, key.glowColorInt)
            }
            litCanvas.drawText(key.amPmStr, amPmCenterX, amPmBaselineY, corePaint)

            if (innerMask != null && innerAlpha > 0) {
                innerGlowPaint.typeface = typeface
                innerGlowPaint.textSize = metrics.amPmSizePx
                innerGlowPaint.textAlign = Paint.Align.CENTER
                innerGlowPaint.color = Color.argb(innerAlpha, 255, 255, 255)
                innerGlowPaint.maskFilter = innerMask
                litCanvas.drawText(key.amPmStr, amPmCenterX, amPmBaselineY, innerGlowPaint)
            }
        }

        // 6. Specular Glass Tube Highlight on top
        if (key.enableGlassTube) {
            glassHighlightPaint.textSize = textSizePx
            glassHighlightPaint.textAlign = Paint.Align.CENTER
            glassHighlightPaint.strokeWidth = maxOf(0.8f, key.glassTubeSize * density * 0.28f)
            val hiAlpha = (120f * alphaFactor * (key.glassTubeAlpha / 100f) * flickerFactor).toInt().coerceIn(0, 200)
            glassHighlightPaint.color = Color.argb(hiAlpha, 255, 255, 255)
            val shift = -0.75f * density

            var hiX = startX
            for (i in key.timeDigits.indices) {
                val ch = key.timeDigits[i]
                val isColon = (ch == ':' || ch == '•' || ch == '-')
                glassHighlightPaint.typeface = if (isColon && key.fontStyle == 3 && ffpNeonTypeface != null) ffpNeonTypeface else typeface
                val slotWidth = if (isColon || ch == ' ') metrics.colonSlotWidth else metrics.digitSlotWidth
                val colonOffsetX = if (isColon && key.fontStyle == 3) textSizePx * 0.15f else 0f
                val charCenterX = hiX + slotWidth / 2f + colonOffsetX
                litCanvas.drawText(ch.toString(), charCenterX + shift, baselineY + shift, glassHighlightPaint)
                hiX += slotWidth
            }
            if (metrics.hasAmPm) {
                glassHighlightPaint.typeface = typeface
                glassHighlightPaint.textSize = metrics.amPmSizePx
                val amPmCenterX = hiX + metrics.amPmGap + metrics.amPmSlotWidth / 2f
                litCanvas.drawText(key.amPmStr, amPmCenterX + shift, amPmBaselineY + shift, glassHighlightPaint)
            }
        }
    }

    private fun drawTextInternal(
        litCanvas: Canvas,
        tubeCanvas: Canvas?,
        key: TextCacheKey,
        centerX: Float,
        centerY: Float,
        typeface: Typeface,
        alphaFactor: Float,
        flickerFactor: Float
    ) {
        val effectiveOuterGlow = key.outerGlowIntensity * flickerFactor
        val textSizePx = key.textSizePx
        val density = key.density

        glowPaint.isFakeBoldText = false
        corePaint.isFakeBoldText = false
        innerGlowPaint.isFakeBoldText = false
        dropShadowPaint.isFakeBoldText = false
        measurePaint.isFakeBoldText = false
        glassBackingPaint.isFakeBoldText = false
        glassHighlightPaint.isFakeBoldText = false

        if (key.fontStyle == 7) {
            corePaint.style = Paint.Style.FILL_AND_STROKE
            corePaint.strokeWidth = maxOf(0.5f, textSizePx * 0.015f)
            innerGlowPaint.style = Paint.Style.FILL_AND_STROKE
            innerGlowPaint.strokeWidth = corePaint.strokeWidth
        } else {
            corePaint.style = Paint.Style.FILL
            corePaint.strokeWidth = 0f
            innerGlowPaint.style = Paint.Style.FILL
            innerGlowPaint.strokeWidth = 0f
        }

        measurePaint.letterSpacing = key.letterSpacing
        glowPaint.letterSpacing = key.letterSpacing
        corePaint.letterSpacing = key.letterSpacing
        innerGlowPaint.letterSpacing = key.letterSpacing
        dropShadowPaint.letterSpacing = key.letterSpacing
        glassBackingPaint.letterSpacing = key.letterSpacing
        glassHighlightPaint.letterSpacing = key.letterSpacing

        measurePaint.typeface = typeface
        measurePaint.textSize = textSizePx
        measurePaint.getTextBounds(key.text, 0, key.text.length, textBounds)
        val baselineY = centerY - textBounds.exactCenterY()
        val textWidth = measurePaint.measureText(key.text)

        // 1. Unlit dark glass tube casing
        if (key.enableGlassTube && tubeCanvas != null) {
            glassBackingPaint.typeface = typeface
            glassBackingPaint.textSize = textSizePx
            glassBackingPaint.textAlign = Paint.Align.CENTER
            glassBackingPaint.strokeWidth = key.glassTubeSize * density * 1.25f
            val casingAlpha = (180f * alphaFactor * (key.glassTubeAlpha / 100f)).toInt().coerceIn(0, 230)
            glassBackingPaint.color = Color.argb(casingAlpha, 12, 14, 18)
            tubeCanvas.drawText(key.text, centerX, baselineY, glassBackingPaint)
        }

        // 2. 3D Drop Shadow
        if (key.enableDropShadow && key.dropShadowAlpha > 0f) {
            val dsAlpha = (255f * (key.dropShadowAlpha / 100f) * alphaFactor).toInt().coerceIn(0, 255)
            val dsOffsetPx = key.dropShadowOffset * density
            dropShadowPaint.typeface = typeface
            dropShadowPaint.textSize = textSizePx
            dropShadowPaint.textAlign = Paint.Align.CENTER
            dropShadowPaint.color = Color.argb(dsAlpha, 0, 0, 0)
            dropShadowPaint.maskFilter = getNormalBlurMask(maxOf(1f, dsOffsetPx * 0.85f))
            litCanvas.drawText(key.text, centerX + dsOffsetPx, baselineY + dsOffsetPx, dropShadowPaint)
        }

        // 3. Core paint
        if (key.enableGradient) {
            corePaint.shader = createGradientShader(
                left = centerX - textWidth / 2f,
                top = baselineY - textSizePx,
                right = centerX + textWidth / 2f,
                bottom = baselineY,
                startColor = key.textColorInt,
                endColor = key.gradientColorEnd,
                direction = key.gradientDirection
            )
        } else {
            corePaint.shader = null
            corePaint.color = key.textColorInt
        }

        corePaint.typeface = typeface
        corePaint.textSize = textSizePx
        corePaint.textAlign = Paint.Align.CENTER
        corePaint.alpha = (255f * alphaFactor * flickerFactor).toInt().coerceIn(0, 255)
        if (effectiveOuterGlow > 0.5f) {
            corePaint.setShadowLayer(
                maxOf(0.5f, 3f * density * (effectiveOuterGlow / 100f)),
                0f,
                0f,
                key.glowColorInt
            )
        } else {
            corePaint.clearShadowLayer()
        }

        // 4. Outer Glow
        if (effectiveOuterGlow > 0.5f) {
            glowPaint.typeface = typeface
            glowPaint.textSize = textSizePx
            glowPaint.textAlign = Paint.Align.CENTER

            val radiusMult = key.outerGlowSize / 100f
            val blur1 = maxOf(0.5f, 35f * density * radiusMult)
            val blur2 = maxOf(0.5f, 15f * density * radiusMult)
            val blur3 = maxOf(0.5f, 6f * density * radiusMult)

            val alpha1 = (140f * alphaFactor * (effectiveOuterGlow / 100f)).toInt().coerceIn(0, 255)
            val alpha2 = (200f * alphaFactor * (effectiveOuterGlow / 100f)).toInt().coerceIn(0, 255)
            val alpha3 = (255f * alphaFactor * (effectiveOuterGlow / 100f)).toInt().coerceIn(0, 255)

            if (key.enableGradient && key.glowGradient) {
                glowPaint.clearShadowLayer()
                glowPaint.shader = createGradientShader(
                    left = centerX - textWidth / 2f,
                    top = baselineY - textSizePx,
                    right = centerX + textWidth / 2f,
                    bottom = baselineY,
                    startColor = key.glowColorInt,
                    endColor = key.gradientColorEnd,
                    direction = key.gradientDirection
                )
                glowPaint.alpha = alpha1
                glowPaint.maskFilter = getNormalBlurMask(blur1 * 0.7f)
                litCanvas.drawText(key.text, centerX, baselineY, glowPaint)

                glowPaint.alpha = alpha2
                glowPaint.maskFilter = getNormalBlurMask(blur2 * 0.7f)
                litCanvas.drawText(key.text, centerX, baselineY, glowPaint)

                glowPaint.alpha = alpha3
                glowPaint.maskFilter = getNormalBlurMask(blur3 * 0.7f)
                litCanvas.drawText(key.text, centerX, baselineY, glowPaint)
            } else {
                glowPaint.shader = null
                glowPaint.maskFilter = null
                val r = Color.red(key.glowColorInt)
                val g = Color.green(key.glowColorInt)
                val b = Color.blue(key.glowColorInt)

                val shadowColor1 = Color.argb(alpha1, r, g, b)
                glowPaint.color = shadowColor1
                glowPaint.setShadowLayer(blur1, 0f, 0f, shadowColor1)
                litCanvas.drawText(key.text, centerX, baselineY, glowPaint)

                val shadowColor2 = Color.argb(alpha2, r, g, b)
                glowPaint.color = shadowColor2
                glowPaint.setShadowLayer(blur2, 0f, 0f, shadowColor2)
                litCanvas.drawText(key.text, centerX, baselineY, glowPaint)

                val shadowColor3 = Color.argb(alpha3, r, g, b)
                glowPaint.color = shadowColor3
                glowPaint.setShadowLayer(blur3, 0f, 0f, shadowColor3)
                litCanvas.drawText(key.text, centerX, baselineY, glowPaint)
            }
        }

        // 5. Core + Genuine Inner Glow
        litCanvas.drawText(key.text, centerX, baselineY, corePaint)

        if (key.innerGlow && key.innerGlowIntensity > 0f) {
            val innerRadius = maxOf(1f, minOf(textSizePx * 0.085f, (key.innerGlowIntensity / 100f) * density * 4.5f))
            val innerAlpha = (255f * alphaFactor * (key.innerGlowIntensity / 100f) * flickerFactor).toInt().coerceIn(0, 255)
            innerGlowPaint.typeface = typeface
            innerGlowPaint.textSize = textSizePx
            innerGlowPaint.textAlign = Paint.Align.CENTER
            innerGlowPaint.color = Color.argb(innerAlpha, 255, 255, 255)
            innerGlowPaint.maskFilter = getInnerBlurMask(innerRadius)
            litCanvas.drawText(key.text, centerX, baselineY, innerGlowPaint)
        }

        // 6. Specular Glass Highlight
        if (key.enableGlassTube) {
            glassHighlightPaint.typeface = typeface
            glassHighlightPaint.textSize = textSizePx
            glassHighlightPaint.textAlign = Paint.Align.CENTER
            glassHighlightPaint.strokeWidth = maxOf(0.8f, key.glassTubeSize * density * 0.28f)
            val hiAlpha = (120f * alphaFactor * (key.glassTubeAlpha / 100f) * flickerFactor).toInt().coerceIn(0, 200)
            glassHighlightPaint.color = Color.argb(hiAlpha, 255, 255, 255)
            val shift = -0.75f * density
            litCanvas.drawText(key.text, centerX + shift, baselineY + shift, glassHighlightPaint)
        }
    }

    companion object {
        private const val MAX_CACHE_WIDTH = 2560
        private const val MAX_CACHE_HEIGHT = 1600
    }
}
