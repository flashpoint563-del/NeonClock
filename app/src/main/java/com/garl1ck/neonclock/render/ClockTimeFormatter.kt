package com.garl1ck.neonclock.render

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object ClockTimeFormatter {

    fun resolveLanguage(prefLang: String, systemLocale: Locale = Locale.getDefault()): String {
        if (prefLang != "system") return prefLang
        return when (systemLocale.language.lowercase(Locale.ROOT)) {
            "ru" -> "ru"
            "es" -> "es"
            "fr" -> "fr"
            "zh" -> "zh"
            "ar" -> "ar"
            else -> "en"
        }
    }

    fun getLocalizedWeekdays(lang: String): Array<String> = when (lang) {
        "ru" -> arrayOf("Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб")
        "es" -> arrayOf("Do", "Lu", "Ma", "Mi", "Ju", "Vi", "Sá")
        "fr" -> arrayOf("Di", "Lu", "Ma", "Me", "Je", "Ve", "Sa")
        "zh" -> arrayOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")
        "ar" -> arrayOf("أحد", "إثن", "ثلا", "أرب", "خمي", "جمع", "سبت")
        else -> arrayOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
    }

    fun getLocalizedMonths(lang: String): Array<String> = when (lang) {
        "ru" -> arrayOf("Янв", "Фев", "Мар", "Апр", "Май", "Июн", "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек")
        "es" -> arrayOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")
        "fr" -> arrayOf("Jan", "Fév", "Mar", "Avr", "Mai", "Juin", "Juil", "Aoû", "Sep", "Oct", "Nov", "Déc")
        "zh" -> arrayOf("1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月")
        "ar" -> arrayOf("ينا", "فبر", "مار", "أبر", "ماي", "يون", "يول", "أغس", "سبت", "أكت", "نوف", "ديس")
        else -> arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    }

    fun getColonChar(colonStyle: Int, timeMillis: Long = System.currentTimeMillis()): String = when (colonStyle) {
        1 -> if ((timeMillis / 500L) % 2L == 0L) ":" else " "
        2 -> "•"
        3 -> "-"
        4 -> " "
        else -> ":"
    }

    fun formatTimeDigits(
        hour24: Int,
        minute: Int,
        second: Int,
        is24Hour: Boolean,
        showSeconds: Boolean,
        colonChar: String
    ): String {
        val h = if (is24Hour) {
            hour24
        } else {
            val h12 = hour24 % 12
            if (h12 == 0) 12 else h12
        }
        return if (showSeconds) {
            String.format(Locale.US, "%02d%s%02d%s%02d", h, colonChar, minute, colonChar, second)
        } else {
            String.format(Locale.US, "%02d%s%02d", h, colonChar, minute)
        }
    }

    fun formatAmPm(is24Hour: Boolean, showAmPm: Boolean, isPm: Boolean): String {
        return if (!is24Hour && showAmPm) {
            if (isPm) "PM" else "AM"
        } else {
            ""
        }
    }

    fun formatDate(
        calendar: Calendar,
        lang: String,
        dateFontStyle: Int,
        dateFormat: Int
    ): String {
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val monthIdx = calendar.get(Calendar.MONTH).coerceIn(0, 11)
        val year = calendar.get(Calendar.YEAR)
        val weekdayIdx = (calendar.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
        val weekday = getLocalizedWeekdays(lang)[weekdayIdx].uppercase(Locale.getDefault())
        val sep = if (dateFontStyle == 1) "__" else " "

        return when (dateFormat) {
            1 -> {
                val month = getLocalizedMonths(lang)[monthIdx].uppercase(Locale.getDefault())
                if (lang == "zh") {
                    "${month}${day}日${sep}${weekday}"
                } else {
                    "${day}${sep}${month},${sep}${weekday}"
                }
            }
            2 -> String.format(Locale.US, "%02d.%02d%s%s", day, monthIdx + 1, sep, weekday)
            3 -> String.format(Locale.US, "%04d-%02d-%02d", year, monthIdx + 1, day)
            else -> "${day}${sep}${weekday}"
        }
    }

    fun calculatePageAlpha(
        isPreview: Boolean,
        totalPages: Int,
        targetPage: Int,
        xOffset: Float
    ): Float {
        if (isPreview || totalPages <= 1) return 1.0f
        val clampedTarget = targetPage.coerceIn(1, totalPages)
        val targetOffset = (clampedTarget - 1).toFloat() / (totalPages - 1).toFloat()
        val step = 1.0f / (totalPages - 1).toFloat()
        val distance = abs(xOffset - targetOffset)
        val alpha = 1.0f - (distance / (step * 0.45f))
        return alpha.coerceIn(0f, 1f)
    }

    fun computeFlickerFactor(
        enableFlicker: Boolean,
        flickerIntensity: Float,
        flickerSpeed: Float,
        timeMillis: Long,
        flickerMode: Int = 0,
        phaseOffsetMs: Long = 0L
    ): Float {
        if (!enableFlicker) return 1.0f
        val depth = (flickerIntensity / 100f).coerceIn(0f, 1f) * 0.80f
        val effectiveTime = (timeMillis + phaseOffsetMs) % 10_000_000L

        return when (flickerMode) {
            1 -> {
                // Smooth breathing mode
                val rad = effectiveTime.toDouble() * (flickerSpeed * 0.0028)
                val wave = (0.5 + 0.5 * sin(rad)).toFloat()
                (1.0f - depth * 0.75f * wave).coerceIn(0.10f, 1.0f)
            }
            else -> {
                // Realistic gas-discharge fault / starter stutter (0 = unified, 2 = independent phase)
                val stepMs = (55L - (flickerSpeed.toLong().coerceIn(1L, 10L) * 3L)).coerceAtLeast(18L)
                val step = (effectiveTime / stepMs) + (if (flickerMode == 2) phaseOffsetMs * 7L else 0L)
                var h = step * 1103515245L + 12345L
                h = (h xor (h ushr 16)) * 0x45d9f3bL
                val rand01 = ((h ushr 16) and 0xFFFFL).toFloat() / 65535f

                // Occasional deeper starter dropout (~12% of steps) + subtle electric buzz
                val dropout = when {
                    rand01 < 0.06f -> 1.0f
                    rand01 < 0.16f -> 0.55f
                    else -> 0.08f * sin(effectiveTime.toDouble() * 0.08).toFloat().let { abs(it) }
                }
                val extraPhaseNoise = if (flickerMode == 2) {
                    (0.15f * abs(cos(effectiveTime.toDouble() * 0.031).toFloat())).coerceAtMost(0.2f)
                } else {
                    0f
                }
                (1.0f - depth * (dropout + extraPhaseNoise)).coerceIn(0.10f, 1.0f)
            }
        }
    }

    fun computePixelShift(
        enablePixelShift: Boolean,
        timeMillis: Long,
        density: Float
    ): Pair<Float, Float> {
        if (!enablePixelShift) return 0f to 0f
        val minuteSlot = (timeMillis / 60_000L) % 16L
        val angle = (minuteSlot.toDouble() / 16.0) * Math.PI * 2.0
        val maxShiftPx = 3.5f * density
        val dx = (sin(angle) * maxShiftPx).toFloat()
        val dy = (cos(angle * 2.0) * maxShiftPx).toFloat()
        return dx to dy
    }

    fun formatBatteryText(level: Int, isCharging: Boolean): String {
        val clamped = level.coerceIn(0, 100)
        return if (isCharging) "⚡ $clamped%" else "$clamped%"
    }

    fun parseColorSafe(hex: String, fallback: Int): Int {
        return try {
            android.graphics.Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }
    }
}
