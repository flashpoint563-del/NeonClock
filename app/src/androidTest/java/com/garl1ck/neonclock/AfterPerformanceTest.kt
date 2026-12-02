package com.garl1ck.neonclock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.garl1ck.neonclock.data.BackgroundRepository
import com.garl1ck.neonclock.data.ClockConfigRepository
import com.garl1ck.neonclock.data.PresetRepository
import com.garl1ck.neonclock.model.ClockConfig
import com.garl1ck.neonclock.render.ClockTimeFormatter
import com.garl1ck.neonclock.render.FontRegistry
import com.garl1ck.neonclock.render.NeonClockRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.system.measureNanoTime

@RunWith(AndroidJUnit4::class)
class AfterPerformanceTest {

    private fun report(metric: String, value: String) {
        val b = Bundle().apply {
            putString("stream", "\n[PERF_AFTER] $metric = $value")
        }
        InstrumentationRegistry.getInstrumentation().sendStatus(0, b)
        android.util.Log.i("PerfBenchmark", "[PERF_AFTER] $metric = $value")
    }

    @Test
    fun verifyRepositoriesAndCompatMigration() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("repo_test_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .clear()
            .putInt("time_size", 24)
            .putInt("time_x", 48)
            .putInt("time_y", 40)
            .putInt("date_size", 9)
            .putInt("date_x", 50)
            .putInt("date_y", 55)
            .commit()

        val loaded = ClockConfigRepository.load(prefs)
        assertEquals(24f, loaded.timeSize, 0.01f)
        assertEquals(48f, loaded.timeX, 0.01f)

        val updated = loaded.copy(
            timeX = 48.75f,
            timeY = 40.25f,
            dateFormat = 1,
            flickerMode = 2,
            enableDropShadow = true,
            enableFrame = true,
            frameStyle = 2,
            frameColor = "#FF00AA",
            enableAmbientGlow = true,
            showBattery = true,
            showCustomText = true,
            customText = "CYBER 2077",
            enablePixelShift = true
        )
        ClockConfigRepository.save(prefs, updated)
        val reloaded = ClockConfigRepository.load(prefs)
        assertEquals(48.75f, reloaded.timeX, 0.001f)
        assertEquals(40.25f, reloaded.timeY, 0.001f)
        assertEquals(1, reloaded.dateFormat)
        assertEquals(2, reloaded.flickerMode)
        assertEquals(true, reloaded.enableDropShadow)
        assertEquals(true, reloaded.enableFrame)
        assertEquals(2, reloaded.frameStyle)
        assertEquals("#FF00AA", reloaded.frameColor)
        assertEquals(true, reloaded.enableAmbientGlow)
        assertEquals(true, reloaded.showBattery)
        assertEquals(true, reloaded.showCustomText)
        assertEquals("CYBER 2077", reloaded.customText)
        assertEquals(true, reloaded.enablePixelShift)

        val userPreset = updated.toPreset("u1", "Test Preset")
        val allPresets = PresetRepository.getDefaultPresets() + userPreset
        PresetRepository.saveUserPresets(prefs, allPresets)
        val loadedPresets = PresetRepository.loadPresets(prefs)
        assertEquals(PresetRepository.getDefaultPresets().size + 1, loadedPresets.size)
        assertTrue(loadedPresets.last().name == "Test Preset")

        val json = PresetRepository.serializePresetsToJson(listOf(userPreset))
        val parsed = PresetRepository.parsePresetsJson(json)
        assertEquals(1, parsed.size)
        assertEquals("Test Preset", parsed[0].name)
        assertEquals(2, parsed[0].flickerMode)
        assertEquals(true, parsed[0].enableDropShadow)
        assertEquals(true, parsed[0].enableFrame)
        assertEquals("#FF00AA", parsed[0].frameColor)
        assertEquals(true, parsed[0].enableAmbientGlow)

        prefs.edit().clear().commit()
    }

    @Test
    fun measureAfterRenderingAndIo() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("perf_after_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val width = 1080
        val height = 2400
        val density = context.resources.displayMetrics.density
        val surfaceBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(surfaceBitmap)

        val renderer = NeonClockRenderer()
        val timeTf = FontRegistry.getTypeface(context, 0)
        val dateTf = FontRegistry.getTypeface(context, 1)
        val ffpTf = FontRegistry.getColonFallbackTypeface(context)

        // Warmup (populates offscreen cache for both static and flicker strings as in steady-state rendering)
        repeat(3) {
            renderer.drawTime(
                canvas = canvas,
                timeDigits = "12:34",
                amPmStr = "",
                centerX = width * 0.5f,
                centerY = height * 0.42f,
                textSizePx = width * 0.20f,
                textColorInt = Color.WHITE,
                glowColorInt = Color.RED,
                typeface = timeTf,
                density = density,
                alphaFactor = 1f,
                outerGlowIntensity = 100f,
                outerGlowSize = 100f,
                innerGlow = true,
                innerGlowIntensity = 100f,
                enableGlassTube = true,
                glassTubeAlpha = 30,
                glassTubeSize = 3.5f,
                flickerFactor = 1f,
                enableGradient = true,
                gradientColorEnd = Color.CYAN,
                letterSpacing = 0f,
                fontStyle = 0,
                ffpNeonTypeface = ffpTf
            )
            renderer.drawDate(
                canvas = canvas,
                text = "2__СР",
                centerX = width * 0.5f,
                centerY = height * 0.54f,
                textSizePx = width * 0.08f,
                textColorInt = Color.WHITE,
                glowColorInt = Color.CYAN,
                typeface = dateTf,
                density = density,
                alphaFactor = 1f,
                outerGlowIntensity = 100f,
                outerGlowSize = 100f,
                innerGlow = true,
                innerGlowIntensity = 100f,
                enableGlassTube = true,
                glassTubeAlpha = 30,
                glassTubeSize = 3.5f,
                flickerFactor = 1f,
                enableGradient = true,
                gradientColorEnd = Color.MAGENTA,
                letterSpacing = 0f,
                fontStyle = 1
            )
        }

        // 1. Static frame render (HH:MM, glow + glass + innerGlow) - 30 frames
        val staticRenderNs = measureNanoTime {
            repeat(30) {
                canvas.drawColor(Color.BLACK)
                renderer.drawTime(
                    canvas = canvas,
                    timeDigits = "12:34",
                    amPmStr = "",
                    centerX = width * 0.5f,
                    centerY = height * 0.42f,
                    textSizePx = width * 0.20f,
                    textColorInt = Color.WHITE,
                    glowColorInt = Color.RED,
                    typeface = timeTf,
                    density = density,
                    alphaFactor = 1f,
                    outerGlowIntensity = 100f,
                    outerGlowSize = 100f,
                    innerGlow = true,
                    innerGlowIntensity = 100f,
                    enableGlassTube = true,
                    glassTubeAlpha = 30,
                    glassTubeSize = 3.5f,
                    flickerFactor = 1f,
                    enableGradient = true,
                    gradientColorEnd = Color.CYAN,
                    letterSpacing = 0f,
                    fontStyle = 0,
                    ffpNeonTypeface = ffpTf
                )
                renderer.drawDate(
                    canvas = canvas,
                    text = "2__СР",
                    centerX = width * 0.5f,
                    centerY = height * 0.54f,
                    textSizePx = width * 0.08f,
                    textColorInt = Color.WHITE,
                    glowColorInt = Color.CYAN,
                    typeface = dateTf,
                    density = density,
                    alphaFactor = 1f,
                    outerGlowIntensity = 100f,
                    outerGlowSize = 100f,
                    innerGlow = true,
                    innerGlowIntensity = 100f,
                    enableGlassTube = true,
                    glassTubeAlpha = 30,
                    glassTubeSize = 3.5f,
                    flickerFactor = 1f,
                    enableGradient = true,
                    gradientColorEnd = Color.MAGENTA,
                    letterSpacing = 0f,
                    fontStyle = 1
                )
            }
        }
        report("static_frame_avg_ms", String.format("%.2f", staticRenderNs / 30.0 / 1_000_000.0))

        // Warmup HH:MM:SS cache key before steady-state 60fps flicker measurement
        renderer.drawTime(
            canvas = canvas,
            timeDigits = "12:34:56",
            amPmStr = "",
            centerX = width * 0.5f,
            centerY = height * 0.42f,
            textSizePx = width * 0.20f,
            textColorInt = Color.WHITE,
            glowColorInt = Color.RED,
            typeface = timeTf,
            density = density,
            alphaFactor = 1f,
            outerGlowIntensity = 100f,
            outerGlowSize = 100f,
            innerGlow = true,
            innerGlowIntensity = 100f,
            enableGlassTube = true,
            glassTubeAlpha = 30,
            glassTubeSize = 3.5f,
            flickerFactor = 1f,
            enableGradient = true,
            gradientColorEnd = Color.CYAN,
            letterSpacing = 0f,
            fontStyle = 0,
            ffpNeonTypeface = ffpTf
        )

        // 2. Flicker + seconds render (HH:MM:SS, 60 frames)
        val flickerRenderNs = measureNanoTime {
            repeat(60) { i ->
                val flicker = ClockTimeFormatter.computeFlickerFactor(true, 20f, 5f, i * 16L)
                canvas.drawColor(Color.BLACK)
                renderer.drawTime(
                    canvas = canvas,
                    timeDigits = "12:34:56",
                    amPmStr = "",
                    centerX = width * 0.5f,
                    centerY = height * 0.42f,
                    textSizePx = width * 0.20f,
                    textColorInt = Color.WHITE,
                    glowColorInt = Color.RED,
                    typeface = timeTf,
                    density = density,
                    alphaFactor = 1f,
                    outerGlowIntensity = 100f,
                    outerGlowSize = 100f,
                    innerGlow = true,
                    innerGlowIntensity = 100f,
                    enableGlassTube = true,
                    glassTubeAlpha = 30,
                    glassTubeSize = 3.5f,
                    flickerFactor = flicker,
                    enableGradient = true,
                    gradientColorEnd = Color.CYAN,
                    letterSpacing = 0f,
                    fontStyle = 0,
                    ffpNeonTypeface = ffpTf
                )
                renderer.drawDate(
                    canvas = canvas,
                    text = "2__СР",
                    centerX = width * 0.5f,
                    centerY = height * 0.54f,
                    textSizePx = width * 0.08f,
                    textColorInt = Color.WHITE,
                    glowColorInt = Color.CYAN,
                    typeface = dateTf,
                    density = density,
                    alphaFactor = 1f,
                    outerGlowIntensity = 100f,
                    outerGlowSize = 100f,
                    innerGlow = true,
                    innerGlowIntensity = 100f,
                    enableGlassTube = true,
                    glassTubeAlpha = 30,
                    glassTubeSize = 3.5f,
                    flickerFactor = flicker,
                    enableGradient = true,
                    gradientColorEnd = Color.MAGENTA,
                    letterSpacing = 0f,
                    fontStyle = 1
                )
            }
        }
        report("flicker_60_frames_total_ms", String.format("%.2f", flickerRenderNs / 1_000_000.0))
        report("flicker_frame_avg_ms", String.format("%.2f", flickerRenderNs / 60.0 / 1_000_000.0))

        // 3. Cached font lookup (3 fonts x 50 times)
        val fontReloadNs = measureNanoTime {
            repeat(50) {
                FontRegistry.getTypeface(context, 0)
                FontRegistry.getTypeface(context, 1)
                FontRegistry.getTypeface(context, 2)
            }
        }
        report("font_reload_3x_avg_ms", String.format("%.4f", fontReloadNs / 50.0 / 1_000_000.0))

        // 4a. Background bitmap raw decode (10 times, direct comparison to Baseline)
        val bgDecodeRawNs = measureNanoTime {
            repeat(10) {
                val bmp = BackgroundRepository.loadCurrentBackground(context)
                assertNotNull(bmp)
                bmp?.recycle()
            }
        }
        report("bg_decode_raw_avg_ms", String.format("%.2f", bgDecodeRawNs / 10.0 / 1_000_000.0))

        // 4b. Background bitmap decode + center-crop to 1080x2400 (10 times)
        val bgDecodeCropNs = measureNanoTime {
            repeat(10) {
                val bmp = BackgroundRepository.loadCurrentBackground(context, width, height)
                assertNotNull(bmp)
                assertEquals(width, bmp!!.width)
                assertEquals(height, bmp.height)
                bmp.recycle()
            }
        }
        report("bg_decode_crop_avg_ms", String.format("%.2f", bgDecodeCropNs / 10.0 / 1_000_000.0))

        // 5. Presets serialize + deserialize (user-only presets, 100 times)
        val userPresets = listOf(ClockConfig().toPreset("u1", "Custom 1"))
        val presetsNs = measureNanoTime {
            repeat(100) {
                PresetRepository.saveUserPresets(prefs, userPresets)
                PresetRepository.loadPresets(prefs)
            }
        }
        report("presets_io_100x_ms", String.format("%.2f", presetsNs / 1_000_000.0))

        renderer.release()
        surfaceBitmap.recycle()
        prefs.edit().clear().commit()
    }
}
