package com.garl1ck.neonclock

import com.garl1ck.neonclock.data.PresetRepository
import com.garl1ck.neonclock.model.ClockConfig
import com.garl1ck.neonclock.model.ClockPreset
import com.garl1ck.neonclock.render.ClockTimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

class NeonClockUnitTests {

    @Test
    fun formatTimeDigits_handles24hAnd12hProperly() {
        assertEquals("00:05", ClockTimeFormatter.formatTimeDigits(0, 5, 9, is24Hour = true, showSeconds = false, colonChar = ":"))
        assertEquals("12:05", ClockTimeFormatter.formatTimeDigits(0, 5, 9, is24Hour = false, showSeconds = false, colonChar = ":"))
        assertEquals("12:05:09", ClockTimeFormatter.formatTimeDigits(12, 5, 9, is24Hour = false, showSeconds = true, colonChar = ":"))
        assertEquals("01•30", ClockTimeFormatter.formatTimeDigits(13, 30, 0, is24Hour = false, showSeconds = false, colonChar = "•"))
    }

    @Test
    fun formatAmPm_respects24hAndToggle() {
        assertEquals("", ClockTimeFormatter.formatAmPm(is24Hour = true, showAmPm = true, isPm = true))
        assertEquals("", ClockTimeFormatter.formatAmPm(is24Hour = false, showAmPm = false, isPm = true))
        assertEquals("PM", ClockTimeFormatter.formatAmPm(is24Hour = false, showAmPm = true, isPm = true))
        assertEquals("AM", ClockTimeFormatter.formatAmPm(is24Hour = false, showAmPm = true, isPm = false))
    }

    @Test
    fun formatDate_supportsAllFormatsAndAaNeonSeparator() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 2, 10, 0, 0) // Wednesday
        }
        assertEquals("2__СР", ClockTimeFormatter.formatDate(cal, "ru", dateFontStyle = 1, dateFormat = 0))
        assertEquals("2 СР", ClockTimeFormatter.formatDate(cal, "ru", dateFontStyle = 0, dateFormat = 0))
        assertEquals("02.12 СР", ClockTimeFormatter.formatDate(cal, "ru", dateFontStyle = 0, dateFormat = 2))
        assertEquals("2026-12-02", ClockTimeFormatter.formatDate(cal, "en", dateFontStyle = 0, dateFormat = 3))
    }

    @Test
    fun calculatePageAlpha_computesExpectedVisibility() {
        assertEquals(1.0f, ClockTimeFormatter.calculatePageAlpha(isPreview = true, totalPages = 4, targetPage = 2, xOffset = 0.9f), 0.001f)
        assertEquals(1.0f, ClockTimeFormatter.calculatePageAlpha(isPreview = false, totalPages = 1, targetPage = 1, xOffset = 0.0f), 0.001f)
        assertEquals(1.0f, ClockTimeFormatter.calculatePageAlpha(isPreview = false, totalPages = 3, targetPage = 2, xOffset = 0.5f), 0.001f)
        assertEquals(0.0f, ClockTimeFormatter.calculatePageAlpha(isPreview = false, totalPages = 3, targetPage = 1, xOffset = 0.5f), 0.001f)
    }

    @Test
    fun computeFlickerFactor_allModesStayInBounds() {
        assertEquals(1.0f, ClockTimeFormatter.computeFlickerFactor(false, 80f, 5f, 123456L), 0.001f)
        for (mode in 0..2) {
            for (t in 0L..5000L step 100L) {
                val f = ClockTimeFormatter.computeFlickerFactor(true, 100f, 10f, t, flickerMode = mode, phaseOffsetMs = 370L)
                assertTrue("Mode $mode out of bounds: $f", f in 0.10f..1.0f)
            }
        }
        val tubeA = (0L..2000L step 50L).map {
            ClockTimeFormatter.computeFlickerFactor(true, 80f, 8f, it, flickerMode = 2, phaseOffsetMs = 0L)
        }
        val tubeB = (0L..2000L step 50L).map {
            ClockTimeFormatter.computeFlickerFactor(true, 80f, 8f, it, flickerMode = 2, phaseOffsetMs = 970L)
        }
        assertTrue("Independent tube mode should yield distinct phase sequences", tubeA != tubeB)
    }

    @Test
    fun computePixelShift_staysWithinMaxBounds() {
        val disabled = ClockTimeFormatter.computePixelShift(false, 120_000L, 3f)
        assertEquals(0f, disabled.first, 0.001f)
        assertEquals(0f, disabled.second, 0.001f)
        val density = 3f
        val maxPx = 3.5f * density + 0.001f
        for (min in 0L..20L) {
            val (dx, dy) = ClockTimeFormatter.computePixelShift(true, min * 60_000L, density)
            assertTrue("dx out of bounds: $dx", abs(dx) <= maxPx)
            assertTrue("dy out of bounds: $dy", abs(dy) <= maxPx)
        }
    }

    @Test
    fun formatBatteryText_handlesChargingAndClamping() {
        assertEquals("82%", ClockTimeFormatter.formatBatteryText(82, isCharging = false))
        assertEquals("⚡ 15%", ClockTimeFormatter.formatBatteryText(15, isCharging = true))
        assertEquals("0%", ClockTimeFormatter.formatBatteryText(-5, isCharging = false))
        assertEquals("100%", ClockTimeFormatter.formatBatteryText(120, isCharging = false))
    }

    @Test
    fun resolveLanguage_mapsSupportedAndFallbacks() {
        assertEquals("ru", ClockTimeFormatter.resolveLanguage("system", Locale.forLanguageTag("ru-RU")))
        assertEquals("en", ClockTimeFormatter.resolveLanguage("system", Locale.forLanguageTag("de-DE")))
        assertEquals("zh", ClockTimeFormatter.resolveLanguage("zh", Locale.US))
    }

    @Test
    fun clockConfig_syncDateStyleFromTimeAndPresetRoundTrip() {
        val styled = ClockConfig(
            timeTextColor = "#FFAA00",
            timeGlowColor = "#00FFCC",
            timeGlowInherit = false,
            timeInnerGlow = true,
            timeEnableGradient = true,
            timeGradientColorEnd = "#FF00FF",
            timeGradientDirection = 2,
            timeGlowGradient = true,
            timeFontStyle = 5,
            timeLetterSpacing = 0.25f,
            dateX = 25f,
            dateY = 77f
        ).syncingDateStyleFromTime()

        assertEquals("#FFAA00", styled.dateTextColor)
        assertEquals("#00FFCC", styled.dateGlowColor)
        assertEquals(true, styled.dateInnerGlow)
        assertEquals(true, styled.dateEnableGradient)
        assertEquals("#FF00FF", styled.dateGradientColorEnd)
        assertEquals(2, styled.dateGradientDirection)
        assertEquals(true, styled.dateGlowGradient)
        assertEquals(5, styled.dateFontStyle)
        assertEquals(25f, styled.dateX, 0.001f)
        assertEquals(77f, styled.dateY, 0.001f)

        val base = ClockConfig()
        val preset = PresetRepository.getDefaultPresets().first { it.id == "cyberpunk" }
        val applied = base.applyingPreset(preset)
        assertEquals(preset.timeGlowColor, applied.timeGlowColor)
        assertEquals(preset.timeEnableGradient, applied.timeEnableGradient)
        assertEquals(preset.timeFontStyle, applied.timeFontStyle)

        val exported = applied.toPreset("custom_1", "My Cyberpunk")
        assertEquals(preset.timeGlowColor, exported.timeGlowColor)
        assertEquals(preset.dateGradientColorEnd, exported.dateGradientColorEnd)
    }

    @Test
    fun presetRepository_generateRandomAndPresetFields() {
        val randomCfg = PresetRepository.generateRandomConfig(ClockConfig(), Random(42))
        assertTrue(randomCfg.timeGlowColor.matches(Regex("^#[0-9A-F]{6}$")))
        assertTrue(randomCfg.dateGlowColor.matches(Regex("^#[0-9A-F]{6}$")))
        assertTrue(randomCfg.timeFontStyle in 0..8)
        assertTrue(randomCfg.timeGradientDirection in 0..2)
        assertTrue(randomCfg.frameStyle in 0..3)

        val sample = ClockPreset(
            id = "test_fx",
            name = "FX Test",
            timeGradientDirection = 2,
            timeGlowGradient = true,
            dateGradientDirection = 1,
            dateGlowGradient = true,
            flickerMode = 2,
            enableDropShadow = true,
            dropShadowAlpha = 80,
            dropShadowOffset = 6.5f,
            enableFrame = true,
            frameStyle = 2,
            frameColor = "#FF00AA",
            frameBackplateAlpha = 45,
            framePadding = 30f,
            enableAmbientGlow = true,
            ambientGlowAlpha = 40,
            ambientGlowRadius = 150
        )
        val roundTripped = ClockConfig().applyingPreset(sample).toPreset("test_fx", "FX Test")
        assertEquals(2, roundTripped.timeGradientDirection)
        assertEquals(true, roundTripped.timeGlowGradient)
        assertEquals(1, roundTripped.dateGradientDirection)
        assertEquals(true, roundTripped.dateGlowGradient)
        assertEquals(2, roundTripped.flickerMode)
        assertEquals(true, roundTripped.enableDropShadow)
        assertEquals(80, roundTripped.dropShadowAlpha)
        assertEquals(6.5f, roundTripped.dropShadowOffset, 0.01f)
        assertEquals(true, roundTripped.enableFrame)
        assertEquals(2, roundTripped.frameStyle)
        assertEquals("#FF00AA", roundTripped.frameColor)
        assertEquals(45, roundTripped.frameBackplateAlpha)
        assertEquals(30f, roundTripped.framePadding, 0.01f)
        assertEquals(true, roundTripped.enableAmbientGlow)
        assertEquals(40, roundTripped.ambientGlowAlpha)
        assertEquals(150, roundTripped.ambientGlowRadius)
    }
}
