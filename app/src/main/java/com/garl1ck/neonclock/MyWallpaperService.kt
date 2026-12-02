package com.garl1ck.neonclock

import android.app.WallpaperColors
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import android.view.WindowManager
import com.garl1ck.neonclock.data.BackgroundRepository
import com.garl1ck.neonclock.data.ClockConfigRepository
import com.garl1ck.neonclock.model.ClockConfig
import com.garl1ck.neonclock.render.ClockTimeFormatter
import com.garl1ck.neonclock.render.FontRegistry
import com.garl1ck.neonclock.render.NeonClockRenderer
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MyWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = MyWallpaperEngine()

    private inner class MyWallpaperEngine : Engine(),
        SharedPreferences.OnSharedPreferenceChangeListener {

        private var prefs: SharedPreferences? = null
        private var config: ClockConfig = ClockConfig()
        private var isVisible = false
        private var isPowerSaveMode = false

        private var batteryLevel = 100
        private var isCharging = false

        private var backgroundBitmap: Bitmap? = null
        private val bgExecutor: ExecutorService = Executors.newSingleThreadExecutor()
        @Volatile
        private var bgLoadGeneration = 0

        private var sceneStyle = NeonClockRenderer.SceneStyle(
            timeTypeface = Typeface.DEFAULT_BOLD,
            dateTypeface = Typeface.DEFAULT_BOLD,
            customTextTypeface = Typeface.DEFAULT_BOLD,
            ffpNeonTypeface = null,
            timeTextColor = Color.WHITE,
            timeGlowColor = Color.RED,
            timeGradientEnd = Color.CYAN,
            dateTextColor = Color.WHITE,
            dateGlowColor = Color.CYAN,
            dateGradientEnd = Color.CYAN,
            customTextColor = Color.WHITE,
            customTextGlowColor = Color.MAGENTA,
            frameColor = Color.CYAN,
            batteryColor = Color.GREEN
        )

        private val renderer = NeonClockRenderer()
        private val calendar: Calendar = Calendar.getInstance()

        private var lastSecond = -1
        private var lastMinute = -1
        private var lastDay = -1
        private var cachedTimeDigits = ""
        private var cachedAmPmStr = ""
        private var cachedDateStr = ""

        private var lastXOffset = 0f
        private var screenWidth = 1080
        private var surfaceWidth = 1080
        private var surfaceHeight = 2400
        private var displayDensity = 2.5f

        private val handler = Handler(Looper.getMainLooper())

        private val systemEventReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_TIMEZONE_CHANGED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_DATE_CHANGED,
                    Intent.ACTION_LOCALE_CHANGED -> {
                        calendar.timeZone = TimeZone.getDefault()
                        invalidateTimeCache()
                        drawFrame()
                    }
                    Intent.ACTION_BATTERY_CHANGED -> {
                        updateBatteryFromIntent(intent)
                        if (config.showBattery && isVisible) {
                            drawFrame()
                        }
                    }
                    PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                        val pm = getSystemService(POWER_SERVICE) as? PowerManager
                        isPowerSaveMode = pm?.isPowerSaveMode == true
                        rescheduleTicks()
                        drawFrame()
                    }
                }
            }
        }

        private val tickRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (isVisible || isPreview) {
                    val now = System.currentTimeMillis()
                    val highFps = !isPowerSaveMode && (config.enableFlicker || config.colonStyle == 1)
                    val delay = if (highFps) {
                        1000L / config.flickerFps.coerceAtLeast(15)
                    } else if (config.showSeconds) {
                        1000L - (now % 1000L)
                    } else {
                        60_000L - (now % 60_000L) + 50L
                    }
                    handler.postDelayed(this, delay)
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)

            val sharedPrefs = getSharedPreferences(ClockConfigRepository.PREFS_NAME, MODE_PRIVATE)
            prefs = sharedPrefs
            sharedPrefs.registerOnSharedPreferenceChangeListener(this)

            val pm = getSystemService(POWER_SERVICE) as? PowerManager
            isPowerSaveMode = pm?.isPowerSaveMode == true

            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_LOCALE_CHANGED)
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            }
            val stickyBattery = registerReceiver(systemEventReceiver, filter)
            updateBatteryFromIntent(stickyBattery)

            updateWindowMetrics()
            loadPreferences()
        }

        private fun updateBatteryFromIntent(intent: Intent?) {
            if (intent == null) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            if (level >= 0) {
                batteryLevel = (level * 100) / scale
            }
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        }

        private fun updateWindowMetrics() {
            val wm = getSystemService(WINDOW_SERVICE) as? WindowManager ?: return
            val bounds = wm.maximumWindowMetrics.bounds
            if (bounds.width() > 0) {
                screenWidth = bounds.width()
            }
            displayDensity = resources.displayMetrics.density.coerceAtLeast(1f)
        }

        private fun invalidateTimeCache() {
            lastSecond = -1
            lastMinute = -1
            lastDay = -1
        }

        private fun loadPreferences() {
            val sharedPrefs = prefs ?: return
            val cfg = ClockConfigRepository.load(sharedPrefs)
            config = cfg

            val tColor = ClockTimeFormatter.parseColorSafe(cfg.timeTextColor, Color.WHITE)
            val tGlow = if (cfg.timeGlowInherit) tColor else ClockTimeFormatter.parseColorSafe(cfg.timeGlowColor, Color.RED)
            val tGradEnd = ClockTimeFormatter.parseColorSafe(cfg.timeGradientColorEnd, Color.CYAN)

            val dColor = ClockTimeFormatter.parseColorSafe(cfg.dateTextColor, Color.WHITE)
            val dGlow = if (cfg.dateGlowInherit) dColor else ClockTimeFormatter.parseColorSafe(cfg.dateGlowColor, Color.CYAN)
            val dGradEnd = ClockTimeFormatter.parseColorSafe(cfg.dateGradientColorEnd, Color.CYAN)

            val cColor = ClockTimeFormatter.parseColorSafe(cfg.customTextColor, Color.WHITE)
            val cGlow = if (cfg.customTextGlowInherit) cColor else ClockTimeFormatter.parseColorSafe(cfg.customTextGlowColor, Color.MAGENTA)

            val fColor = ClockTimeFormatter.parseColorSafe(cfg.frameColor, Color.CYAN)
            val bColor = ClockTimeFormatter.parseColorSafe(cfg.batteryColor, Color.GREEN)

            sceneStyle = NeonClockRenderer.SceneStyle(
                timeTypeface = FontRegistry.getTypeface(this@MyWallpaperService, cfg.timeFontStyle),
                dateTypeface = FontRegistry.getTypeface(this@MyWallpaperService, cfg.dateFontStyle),
                customTextTypeface = FontRegistry.getTypeface(this@MyWallpaperService, cfg.customTextFontStyle),
                ffpNeonTypeface = FontRegistry.getColonFallbackTypeface(this@MyWallpaperService),
                timeTextColor = tColor,
                timeGlowColor = tGlow,
                timeGradientEnd = tGradEnd,
                dateTextColor = dColor,
                dateGlowColor = dGlow,
                dateGradientEnd = dGradEnd,
                customTextColor = cColor,
                customTextGlowColor = cGlow,
                frameColor = fColor,
                batteryColor = bColor
            )

            invalidateTimeCache()
        }

        override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
            loadPreferences()
            if (ClockConfigRepository.KEY_BG_UPDATED_AT == key) {
                loadBackgroundAsync(surfaceWidth, surfaceHeight)
            }
            notifyColorsChanged()
            rescheduleTicks()
            drawFrame()
        }

        private fun loadBackgroundAsync(width: Int, height: Int) {
            if (width <= 0 || height <= 0) return
            val generation = ++bgLoadGeneration
            bgExecutor.execute {
                val loaded = BackgroundRepository.loadCurrentBackground(
                    context = this@MyWallpaperService,
                    targetWidth = width,
                    targetHeight = height
                )
                handler.post {
                    if (generation != bgLoadGeneration) {
                        loaded?.recycle()
                        return@post
                    }
                    val old = backgroundBitmap
                    backgroundBitmap = loaded
                    if (old != null && old !== loaded && !old.isRecycled) {
                        old.recycle()
                    }
                    notifyColorsChanged()
                    drawFrame()
                }
            }
        }

        private fun rescheduleTicks() {
            handler.removeCallbacks(tickRunnable)
            if (isVisible || isPreview) {
                handler.post(tickRunnable)
            }
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            super.onOffsetsChanged(xOffset, yOffset, xOffsetStep, yOffsetStep, xPixelOffset, yPixelOffset)
            lastXOffset = xOffset
            drawFrame()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            drawFrame()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width
            surfaceHeight = height
            updateWindowMetrics()
            loadBackgroundAsync(width, height)
            drawFrame()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isVisible = visible
            rescheduleTicks()
        }

        override fun onComputeColors(): WallpaperColors {
            return WallpaperColors(
                Color.valueOf(sceneStyle.timeGlowColor),
                Color.valueOf(sceneStyle.dateGlowColor),
                Color.valueOf(if (config.enableFrame) sceneStyle.frameColor else Color.BLACK),
                WallpaperColors.HINT_SUPPORTS_DARK_TEXT.inv() and 0
            )
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            bgLoadGeneration++
            backgroundBitmap?.recycle()
            backgroundBitmap = null
            renderer.release()
        }

        override fun onDestroy() {
            super.onDestroy()
            prefs?.unregisterOnSharedPreferenceChangeListener(this)
            try {
                unregisterReceiver(systemEventReceiver)
            } catch (_: IllegalArgumentException) {
            }
            handler.removeCallbacks(tickRunnable)
            bgExecutor.shutdownNow()
            renderer.release()
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas() ?: return
                val bg = backgroundBitmap
                if (bg != null && !bg.isRecycled) {
                    canvas.drawBitmap(bg, 0f, 0f, null)
                } else {
                    canvas.drawColor(Color.BLACK)
                }

                val alpha = ClockTimeFormatter.calculatePageAlpha(
                    isPreview = isPreview,
                    totalPages = config.totalPages,
                    targetPage = config.targetPage,
                    xOffset = lastXOffset
                )

                if (alpha <= 0.01f) return

                val now = System.currentTimeMillis()
                calendar.timeInMillis = now

                val currentSecond = calendar.get(Calendar.SECOND)
                val currentMinute = calendar.get(Calendar.MINUTE)
                val colonBlinking = !isPowerSaveMode && config.colonStyle == 1
                val timeChanged = colonBlinking ||
                    (if (config.showSeconds) currentSecond != lastSecond else currentMinute != lastMinute)

                if (timeChanged || cachedTimeDigits.isEmpty()) {
                    lastSecond = currentSecond
                    lastMinute = currentMinute
                    val colonChar = ClockTimeFormatter.getColonChar(
                        colonStyle = if (isPowerSaveMode && config.colonStyle == 1) 0 else config.colonStyle,
                        timeMillis = now
                    )
                    cachedTimeDigits = ClockTimeFormatter.formatTimeDigits(
                        hour24 = calendar.get(Calendar.HOUR_OF_DAY),
                        minute = currentMinute,
                        second = currentSecond,
                        is24Hour = config.is24Hour,
                        showSeconds = config.showSeconds,
                        colonChar = colonChar
                    )
                    cachedAmPmStr = ClockTimeFormatter.formatAmPm(
                        is24Hour = config.is24Hour,
                        showAmPm = config.showAmPm,
                        isPm = calendar.get(Calendar.AM_PM) == Calendar.PM
                    )
                }

                val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
                if (currentDay != lastDay || cachedDateStr.isEmpty()) {
                    lastDay = currentDay
                    val lang = ClockTimeFormatter.resolveLanguage(config.appLanguage)
                    cachedDateStr = ClockTimeFormatter.formatDate(
                        calendar = calendar,
                        lang = lang,
                        dateFontStyle = config.dateFontStyle,
                        dateFormat = config.dateFormat
                    )
                }

                val refWidth = if (surfaceWidth > screenWidth) screenWidth else surfaceWidth.coerceAtLeast(1)
                val screenLeft = if (surfaceWidth > screenWidth) {
                    (surfaceWidth - screenWidth) * lastXOffset
                } else {
                    0f
                }

                val (shiftX, shiftY) = ClockTimeFormatter.computePixelShift(
                    enablePixelShift = config.enablePixelShift && !isPreview,
                    timeMillis = now,
                    density = displayDensity
                )

                val effectiveConfig = if (isPowerSaveMode && config.enableFlicker) {
                    config.copy(enableFlicker = false)
                } else {
                    config
                }

                renderer.renderScene(
                    canvas = canvas,
                    config = effectiveConfig,
                    style = sceneStyle,
                    timeDigits = cachedTimeDigits,
                    amPmStr = cachedAmPmStr,
                    dateStr = cachedDateStr,
                    batteryLevel = batteryLevel,
                    isCharging = isCharging,
                    screenLeft = screenLeft,
                    refWidth = refWidth.toFloat(),
                    surfaceHeight = surfaceHeight.toFloat(),
                    density = displayDensity,
                    alphaFactor = alpha,
                    nowMillis = now,
                    pixelShiftX = shiftX,
                    pixelShiftY = shiftY
                )
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas)
                }
            }
        }
    }
}
