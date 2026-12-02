package com.garl1ck.neonclock.data

import android.content.SharedPreferences
import androidx.core.content.edit
import com.garl1ck.neonclock.model.ClockConfig

object ClockConfigRepository {

    const val PREFS_NAME = "neon_clock_prefs"
    const val CUSTOM_BG_FILENAME = "custom_wallpaper_bg.jpg"
    const val KEY_BG_UPDATED_AT = "bg_updated_at"

    private fun getCompatFloat(prefs: SharedPreferences, key: String, default: Float): Float {
        return try {
            prefs.getFloat(key, default)
        } catch (_: ClassCastException) {
            try {
                prefs.getInt(key, default.toInt()).toFloat()
            } catch (_: ClassCastException) {
                default
            }
        }
    }

    private fun getCompatInt(prefs: SharedPreferences, key: String, default: Int): Int {
        return try {
            prefs.getInt(key, default)
        } catch (_: ClassCastException) {
            try {
                prefs.getFloat(key, default.toFloat()).toInt()
            } catch (_: ClassCastException) {
                default
            }
        }
    }

    fun load(prefs: SharedPreferences): ClockConfig {
        val fallbackTimeColor = prefs.getString("time_color", "#FF003C") ?: "#FF003C"
        val fallbackDateColor = prefs.getString("date_color", "#2695FF") ?: "#2695FF"
        val fallbackGradient = prefs.getBoolean("enable_gradient", false)
        val fallbackGradientEnd = prefs.getString("gradient_color_end", "#00F0FF") ?: "#00F0FF"

        return ClockConfig(
            appLanguage = prefs.getString("app_language", "system") ?: "system",
            totalPages = prefs.getInt("total_pages", 4).coerceIn(1, 6),
            targetPage = prefs.getInt("target_page", 1).coerceIn(1, 6),
            enablePixelShift = prefs.getBoolean("enable_pixel_shift", false),
            showTime = prefs.getBoolean("show_time", true),
            is24Hour = prefs.getBoolean("is_24_hour", true),
            showAmPm = prefs.getBoolean("show_ampm", true),
            showSeconds = prefs.getBoolean("show_seconds", false),
            timeSize = getCompatFloat(prefs, "time_size", 20f).coerceIn(2f, 60f),
            timeX = getCompatFloat(prefs, "time_x", 50f).coerceIn(0f, 100f),
            timeY = getCompatFloat(prefs, "time_y", 42f).coerceIn(0f, 100f),
            timeTextColor = prefs.getString("time_text_color", "#FFFFFF") ?: "#FFFFFF",
            timeGlowInherit = prefs.getBoolean("time_glow_inherit", false),
            timeGlowColor = prefs.getString("time_glow_color", fallbackTimeColor) ?: fallbackTimeColor,
            timeInnerGlow = prefs.getBoolean("time_inner_glow", false),
            timeInnerGlowIntensity = getCompatInt(prefs, "time_inner_glow_intensity", 100).toFloat(),
            timeOuterGlowIntensity = getCompatInt(prefs, "time_outer_glow_intensity", 100).toFloat(),
            timeOuterGlowSize = getCompatFloat(prefs, "time_outer_glow_size", 100f),
            timeLetterSpacing = getCompatFloat(prefs, "time_letter_spacing", 0f),
            timeEnableGradient = prefs.getBoolean("time_enable_gradient", fallbackGradient),
            timeGradientColorEnd = prefs.getString("time_gradient_color_end", fallbackGradientEnd) ?: fallbackGradientEnd,
            timeGradientDirection = prefs.getInt("time_gradient_direction", 0).coerceIn(0, 2),
            timeGlowGradient = prefs.getBoolean("time_glow_gradient", false),
            timeFontStyle = prefs.getInt("time_font_style", 0),
            colonStyle = prefs.getInt("colon_style", 0),
            showDate = prefs.getBoolean("show_date", true),
            dateFormat = prefs.getInt("date_format", 0),
            dateSize = getCompatFloat(prefs, "date_size", 8f).coerceIn(1f, 35f),
            dateX = getCompatFloat(prefs, "date_x", 50f).coerceIn(0f, 100f),
            dateY = getCompatFloat(prefs, "date_y", 54f).coerceIn(0f, 100f),
            dateTextColor = prefs.getString("date_text_color", "#FFFFFF") ?: "#FFFFFF",
            dateGlowInherit = prefs.getBoolean("date_glow_inherit", false),
            dateGlowColor = prefs.getString("date_glow_color", fallbackDateColor) ?: fallbackDateColor,
            dateInnerGlow = prefs.getBoolean("date_inner_glow", false),
            dateInnerGlowIntensity = getCompatInt(prefs, "date_inner_glow_intensity", 100).toFloat(),
            dateOuterGlowIntensity = getCompatInt(prefs, "date_outer_glow_intensity", 100).toFloat(),
            dateOuterGlowSize = getCompatFloat(prefs, "date_outer_glow_size", 100f),
            dateLetterSpacing = getCompatFloat(prefs, "date_letter_spacing", 0f),
            dateEnableGradient = prefs.getBoolean("date_enable_gradient", fallbackGradient),
            dateGradientColorEnd = prefs.getString("date_gradient_color_end", fallbackGradientEnd) ?: fallbackGradientEnd,
            dateGradientDirection = prefs.getInt("date_gradient_direction", 0).coerceIn(0, 2),
            dateGlowGradient = prefs.getBoolean("date_glow_gradient", false),
            dateFontStyle = prefs.getInt("date_font_style", 1),
            enableGlassTube = prefs.getBoolean("enable_glass_tube", false),
            glassTubeAlpha = getCompatInt(prefs, "glass_tube_alpha", 30).toFloat(),
            glassTubeSize = getCompatFloat(prefs, "glass_tube_size", 3.5f),
            enableFlicker = prefs.getBoolean("enable_flicker", false),
            flickerMode = prefs.getInt("flicker_mode", 0).coerceIn(0, 2),
            flickerIntensity = getCompatInt(prefs, "flicker_intensity", 20).toFloat(),
            flickerSpeed = getCompatInt(prefs, "flicker_speed", 5).toFloat(),
            flickerFps = prefs.getInt("flicker_fps", 30),
            enableDropShadow = prefs.getBoolean("enable_drop_shadow", false),
            dropShadowAlpha = getCompatFloat(prefs, "drop_shadow_alpha", 65f).coerceIn(0f, 100f),
            dropShadowOffset = getCompatFloat(prefs, "drop_shadow_offset", 4f).coerceIn(1f, 16f),
            enableFrame = prefs.getBoolean("enable_frame", false),
            frameStyle = prefs.getInt("frame_style", 0).coerceIn(0, 3),
            frameColor = prefs.getString("frame_color", "#00F0FF") ?: "#00F0FF",
            frameBackplateAlpha = getCompatFloat(prefs, "frame_backplate_alpha", 35f).coerceIn(0f, 90f),
            framePadding = getCompatFloat(prefs, "frame_padding", 24f).coerceIn(8f, 64f),
            enableAmbientGlow = prefs.getBoolean("enable_ambient_glow", false),
            ambientGlowAlpha = getCompatFloat(prefs, "ambient_glow_alpha", 30f).coerceIn(5f, 80f),
            ambientGlowRadius = getCompatFloat(prefs, "ambient_glow_radius", 120f).coerceIn(50f, 250f),
            showBattery = prefs.getBoolean("show_battery", false),
            batteryStyle = prefs.getInt("battery_style", 0).coerceIn(0, 2),
            batteryX = getCompatFloat(prefs, "battery_x", 50f).coerceIn(0f, 100f),
            batteryY = getCompatFloat(prefs, "battery_y", 63f).coerceIn(0f, 100f),
            batterySize = getCompatFloat(prefs, "battery_size", 5f).coerceIn(2f, 20f),
            batteryColor = prefs.getString("battery_color", "#34C759") ?: "#34C759",
            batteryLowWarning = prefs.getBoolean("battery_low_warning", true),
            showCustomText = prefs.getBoolean("show_custom_text", false),
            customText = prefs.getString("custom_text", "NEON") ?: "NEON",
            customTextX = getCompatFloat(prefs, "custom_text_x", 50f).coerceIn(0f, 100f),
            customTextY = getCompatFloat(prefs, "custom_text_y", 30f).coerceIn(0f, 100f),
            customTextSize = getCompatFloat(prefs, "custom_text_size", 7f).coerceIn(2f, 30f),
            customTextColor = prefs.getString("custom_text_color", "#FFFFFF") ?: "#FFFFFF",
            customTextGlowInherit = prefs.getBoolean("custom_text_glow_inherit", false),
            customTextGlowColor = prefs.getString("custom_text_glow_color", "#FF00FF") ?: "#FF00FF",
            customTextFontStyle = prefs.getInt("custom_text_font_style", 2),
            sheetHeightFraction = getCompatFloat(prefs, "sheet_height", 0.45f).coerceIn(0.25f, 0.85f)
        )
    }

    fun save(prefs: SharedPreferences, config: ClockConfig) {
        prefs.edit {
            putBoolean("show_time", config.showTime)
            putBoolean("is_24_hour", config.is24Hour)
            putBoolean("show_ampm", config.showAmPm)
            putBoolean("show_seconds", config.showSeconds)
            putBoolean("show_date", config.showDate)
            putInt("date_format", config.dateFormat)
            putString("app_language", config.appLanguage)
            putInt("total_pages", config.totalPages)
            putInt("target_page", config.targetPage.coerceAtMost(config.totalPages))
            putBoolean("enable_pixel_shift", config.enablePixelShift)
            putFloat("time_size", config.timeSize)
            putFloat("time_x", config.timeX)
            putFloat("time_y", config.timeY)
            putString("time_text_color", config.timeTextColor)
            putBoolean("time_glow_inherit", config.timeGlowInherit)
            putString("time_glow_color", config.timeGlowColor)
            putBoolean("time_inner_glow", config.timeInnerGlow)
            putInt("time_inner_glow_intensity", config.timeInnerGlowIntensity.toInt())
            putInt("time_outer_glow_intensity", config.timeOuterGlowIntensity.toInt())
            putFloat("time_outer_glow_size", config.timeOuterGlowSize)
            putFloat("time_letter_spacing", config.timeLetterSpacing)
            putBoolean("time_enable_gradient", config.timeEnableGradient)
            putString("time_gradient_color_end", config.timeGradientColorEnd)
            putInt("time_gradient_direction", config.timeGradientDirection)
            putBoolean("time_glow_gradient", config.timeGlowGradient)
            putFloat("date_size", config.dateSize)
            putFloat("date_x", config.dateX)
            putFloat("date_y", config.dateY)
            putString("date_text_color", config.dateTextColor)
            putBoolean("date_glow_inherit", config.dateGlowInherit)
            putString("date_glow_color", config.dateGlowColor)
            putBoolean("date_inner_glow", config.dateInnerGlow)
            putInt("date_inner_glow_intensity", config.dateInnerGlowIntensity.toInt())
            putInt("date_outer_glow_intensity", config.dateOuterGlowIntensity.toInt())
            putFloat("date_outer_glow_size", config.dateOuterGlowSize)
            putFloat("date_letter_spacing", config.dateLetterSpacing)
            putBoolean("date_enable_gradient", config.dateEnableGradient)
            putString("date_gradient_color_end", config.dateGradientColorEnd)
            putInt("date_gradient_direction", config.dateGradientDirection)
            putBoolean("date_glow_gradient", config.dateGlowGradient)
            putBoolean("enable_glass_tube", config.enableGlassTube)
            putInt("glass_tube_alpha", config.glassTubeAlpha.toInt())
            putFloat("glass_tube_size", config.glassTubeSize)
            putBoolean("enable_flicker", config.enableFlicker)
            putInt("flicker_mode", config.flickerMode)
            putInt("flicker_intensity", config.flickerIntensity.toInt())
            putInt("flicker_speed", config.flickerSpeed.toInt())
            putInt("flicker_fps", config.flickerFps)
            putBoolean("enable_drop_shadow", config.enableDropShadow)
            putFloat("drop_shadow_alpha", config.dropShadowAlpha)
            putFloat("drop_shadow_offset", config.dropShadowOffset)
            putBoolean("enable_frame", config.enableFrame)
            putInt("frame_style", config.frameStyle)
            putString("frame_color", config.frameColor)
            putFloat("frame_backplate_alpha", config.frameBackplateAlpha)
            putFloat("frame_padding", config.framePadding)
            putBoolean("enable_ambient_glow", config.enableAmbientGlow)
            putFloat("ambient_glow_alpha", config.ambientGlowAlpha)
            putFloat("ambient_glow_radius", config.ambientGlowRadius)
            putBoolean("show_battery", config.showBattery)
            putInt("battery_style", config.batteryStyle)
            putFloat("battery_x", config.batteryX)
            putFloat("battery_y", config.batteryY)
            putFloat("battery_size", config.batterySize)
            putString("battery_color", config.batteryColor)
            putBoolean("battery_low_warning", config.batteryLowWarning)
            putBoolean("show_custom_text", config.showCustomText)
            putString("custom_text", config.customText)
            putFloat("custom_text_x", config.customTextX)
            putFloat("custom_text_y", config.customTextY)
            putFloat("custom_text_size", config.customTextSize)
            putString("custom_text_color", config.customTextColor)
            putBoolean("custom_text_glow_inherit", config.customTextGlowInherit)
            putString("custom_text_glow_color", config.customTextGlowColor)
            putInt("custom_text_font_style", config.customTextFontStyle)
            putInt("time_font_style", config.timeFontStyle)
            putInt("date_font_style", config.dateFontStyle)
            putInt("colon_style", config.colonStyle)
            putFloat("sheet_height", config.sheetHeightFraction)
        }
    }

    fun loadCustomColors(prefs: SharedPreferences): List<String> {
        val raw = prefs.getString("custom_colors", "") ?: ""
        return raw.split(",").filter { it.isNotEmpty() }
    }

    fun saveCustomColors(prefs: SharedPreferences, colors: List<String>) {
        prefs.edit { putString("custom_colors", colors.joinToString(",")) }
    }
}
