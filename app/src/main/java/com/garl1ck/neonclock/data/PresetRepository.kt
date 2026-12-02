package com.garl1ck.neonclock.data

import android.content.SharedPreferences
import androidx.core.content.edit
import com.garl1ck.neonclock.model.ClockConfig
import com.garl1ck.neonclock.model.ClockPreset
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

object PresetRepository {

    private const val KEY_CUSTOM_PRESETS = "custom_presets_data"

    fun getDefaultPresets(): List<ClockPreset> = listOf(
        ClockPreset(
            id = "classic_neon",
            name = "Classic Neon",
            isBuiltIn = true,
            timeTextColor = "#FFFFFF",
            timeGlowColor = "#FF0000",
            timeGradientColorEnd = "#FF2600",
            dateTextColor = "#FFFFFF",
            dateGlowColor = "#2695FF",
            dateGradientColorEnd = "#2695FF",
            timeFontStyle = 0,
            dateFontStyle = 1
        ),
        ClockPreset(
            id = "black_gold_dark",
            name = "Black & Gold (Dark Core)",
            isBuiltIn = true,
            timeTextColor = "#000000",
            timeGlowColor = "#FFD700",
            timeGradientColorEnd = "#FFD700",
            timeLetterSpacing = 0.15f,
            dateTextColor = "#000000",
            dateGlowColor = "#FFD700",
            dateGradientColorEnd = "#FFD700",
            glassTubeAlpha = 45,
            timeFontStyle = 8,
            dateFontStyle = 3
        ),
        ClockPreset(
            id = "gold_black_core",
            name = "Gold & Black (Gold Core)",
            isBuiltIn = true,
            timeTextColor = "#FFD700",
            timeGlowColor = "#000000",
            timeGradientColorEnd = "#000000",
            dateTextColor = "#FFD700",
            dateGlowColor = "#000000",
            dateGradientColorEnd = "#000000",
            glassTubeAlpha = 35,
            timeFontStyle = 3,
            dateFontStyle = 1
        ),
        ClockPreset(
            id = "synthwave_neon",
            name = "Synthwave Neon",
            isBuiltIn = true,
            timeTextColor = "#FFFFFF",
            timeGlowColor = "#BD00FF",
            timeEnableGradient = true,
            timeGradientColorEnd = "#FF007F",
            timeLetterSpacing = 0.08f,
            dateTextColor = "#FF007F",
            dateGlowColor = "#BD00FF",
            dateEnableGradient = true,
            dateGradientColorEnd = "#00F0FF",
            dateLetterSpacing = 0.05f,
            glassTubeAlpha = 35,
            timeFontStyle = 2,
            dateFontStyle = 4
        ),
        ClockPreset(
            id = "doom_slayer",
            name = "Doom Slayer",
            isBuiltIn = true,
            timeTextColor = "#FFAA00",
            timeGlowColor = "#FF2200",
            timeGradientColorEnd = "#FF5500",
            dateTextColor = "#FFAA00",
            dateGlowColor = "#FF2200",
            dateGradientColorEnd = "#FF2200",
            dateLetterSpacing = 0.10f,
            glassTubeAlpha = 35,
            timeFontStyle = 7,
            dateFontStyle = 7
        ),
        ClockPreset(
            id = "sunset_pulse",
            name = "Sunset Pulse",
            isBuiltIn = true,
            timeTextColor = "#FFF200",
            timeGlowColor = "#FF3300",
            timeEnableGradient = true,
            timeGradientColorEnd = "#FF0055",
            timeLetterSpacing = 0.05f,
            dateTextColor = "#FF5500",
            dateGlowColor = "#FF9900",
            dateGradientColorEnd = "#FF9900",
            timeFontStyle = 0,
            dateFontStyle = 1
        ),
        ClockPreset(
            id = "ultra_violet",
            name = "Ultra Violet",
            isBuiltIn = true,
            timeTextColor = "#E0C3FC",
            timeGlowColor = "#8A2BE2",
            timeEnableGradient = true,
            timeGradientColorEnd = "#E056FD",
            timeLetterSpacing = 0.08f,
            dateTextColor = "#F3A6FF",
            dateGlowColor = "#8A2BE2",
            dateGradientColorEnd = "#8A2BE2",
            timeFontStyle = 5,
            dateFontStyle = 5
        ),
        ClockPreset(
            id = "tokyo_cyber",
            name = "Tokyo Cyber",
            isBuiltIn = true,
            timeTextColor = "#FFFFFF",
            timeGlowColor = "#FF3131",
            timeEnableGradient = true,
            timeGradientColorEnd = "#FF9100",
            dateTextColor = "#FF9100",
            dateGlowColor = "#FF3131",
            dateGradientColorEnd = "#FF3131",
            glassTubeAlpha = 40,
            timeFontStyle = 3,
            dateFontStyle = 6,
            colonStyle = 1
        ),
        ClockPreset(
            id = "cyberpunk",
            name = "Cyberpunk 2077",
            isBuiltIn = true,
            timeTextColor = "#FFFFFF",
            timeGlowColor = "#FF007F",
            timeEnableGradient = true,
            timeGradientColorEnd = "#00F0FF",
            timeLetterSpacing = 0.08f,
            dateTextColor = "#FFFFFF",
            dateGlowColor = "#00F0FF",
            dateEnableGradient = true,
            dateGradientColorEnd = "#FF007F",
            glassTubeAlpha = 35,
            timeFontStyle = 8,
            dateFontStyle = 1
        ),
        ClockPreset(
            id = "matrix",
            name = "Matrix LCD",
            isBuiltIn = true,
            timeTextColor = "#CCFFCC",
            timeGlowColor = "#00FF41",
            timeGradientColorEnd = "#00FF41",
            dateTextColor = "#AAFFAA",
            dateGlowColor = "#008011",
            dateGradientColorEnd = "#008011",
            glassTubeAlpha = 40,
            enableFlicker = true,
            flickerIntensity = 25,
            flickerSpeed = 6,
            timeFontStyle = 6,
            dateFontStyle = 6,
            colonStyle = 1
        ),
        ClockPreset(
            id = "toxic_lime",
            name = "Toxic Lime",
            isBuiltIn = true,
            timeTextColor = "#E6FF00",
            timeGlowColor = "#39FF14",
            timeGradientColorEnd = "#39FF14",
            dateTextColor = "#E6FF00",
            dateGlowColor = "#39FF14",
            dateGradientColorEnd = "#00FF88",
            glassTubeAlpha = 40,
            enableFlicker = true,
            flickerIntensity = 20,
            flickerSpeed = 5,
            timeFontStyle = 7,
            dateFontStyle = 8
        ),
        ClockPreset(
            id = "iron_russian",
            name = "Iron Russian",
            isBuiltIn = true,
            timeTextColor = "#E0E0E0",
            timeGlowColor = "#FF2600",
            timeGradientColorEnd = "#FF2600",
            dateTextColor = "#FFFFFF",
            dateGlowColor = "#2695FF",
            dateGradientColorEnd = "#2695FF",
            timeFontStyle = 3,
            dateFontStyle = 3
        ),
        ClockPreset(
            id = "neon_outline",
            name = "Neon Outline",
            isBuiltIn = true,
            timeTextColor = "#00FFFF",
            timeGlowColor = "#00E5FF",
            timeGradientColorEnd = "#00E5FF",
            timeLetterSpacing = 0.08f,
            dateTextColor = "#FF00FF",
            dateGlowColor = "#FF007F",
            dateGradientColorEnd = "#FF007F",
            timeFontStyle = 5,
            dateFontStyle = 5
        ),
        ClockPreset(
            id = "retrowave",
            name = "Retrowave Sunset",
            isBuiltIn = true,
            timeTextColor = "#FFF0AA",
            timeGlowColor = "#FF5E00",
            timeEnableGradient = true,
            timeGradientColorEnd = "#FF007F",
            dateTextColor = "#FFCCEE",
            dateGlowColor = "#A100FF",
            dateEnableGradient = true,
            dateGradientColorEnd = "#FF007F",
            timeFontStyle = 2,
            dateFontStyle = 4
        ),
        ClockPreset(
            id = "ice_cyan",
            name = "Ice & Cyan",
            isBuiltIn = true,
            timeTextColor = "#E0F7FA",
            timeGlowColor = "#00E5FF",
            timeGradientColorEnd = "#00E5FF",
            dateTextColor = "#FFFFFF",
            dateGlowColor = "#2979FF",
            dateGradientColorEnd = "#2979FF",
            timeFontStyle = 0,
            dateFontStyle = 1
        )
    )

    fun loadPresets(prefs: SharedPreferences): List<ClockPreset> {
        val defaults = getDefaultPresets()
        val jsonStr = prefs.getString(KEY_CUSTOM_PRESETS, null) ?: return defaults
        return try {
            defaults + parsePresetsJson(jsonStr, skipBuiltIn = true)
        } catch (_: Exception) {
            defaults
        }
    }

    fun saveUserPresets(prefs: SharedPreferences, presets: List<ClockPreset>) {
        val userOnly = presets.filter { !it.isBuiltIn }
        prefs.edit { putString(KEY_CUSTOM_PRESETS, serializePresetsToJson(userOnly)) }
    }

    fun generateRandomConfig(
        current: ClockConfig,
        random: Random = Random.Default
    ): ClockConfig {
        val baseHue = random.nextFloat() * 360f
        val accentHue = (baseHue + 35f + random.nextFloat() * 140f) % 360f
        val thirdHue = (accentHue + 45f + random.nextFloat() * 90f) % 360f

        val primaryNeon = hsvToHex(baseHue, 0.92f)
        val secondaryNeon = hsvToHex(accentHue, 0.90f)
        val tertiaryNeon = hsvToHex(thirdHue, 0.88f)
        val useColoredCore = random.nextFloat() < 0.35f
        val useGradient = random.nextFloat() < 0.65f
        val useFrame = random.nextFloat() < 0.30f

        return current.copy(
            timeTextColor = if (useColoredCore) hsvToHex(baseHue, 0.25f) else "#FFFFFF",
            timeGlowInherit = false,
            timeGlowColor = primaryNeon,
            timeInnerGlow = random.nextBoolean(),
            timeEnableGradient = useGradient,
            timeGradientColorEnd = secondaryNeon,
            timeGradientDirection = random.nextInt(3),
            timeGlowGradient = useGradient && random.nextBoolean(),
            dateTextColor = if (useColoredCore) hsvToHex(accentHue, 0.20f) else "#FFFFFF",
            dateGlowInherit = false,
            dateGlowColor = secondaryNeon,
            dateInnerGlow = random.nextBoolean(),
            dateEnableGradient = useGradient && random.nextBoolean(),
            dateGradientColorEnd = tertiaryNeon,
            dateGradientDirection = random.nextInt(3),
            dateGlowGradient = false,
            timeFontStyle = random.nextInt(9),
            dateFontStyle = random.nextInt(9),
            colonStyle = random.nextInt(4),
            enableGlassTube = random.nextFloat() < 0.45f,
            enableDropShadow = random.nextFloat() < 0.40f,
            enableAmbientGlow = random.nextFloat() < 0.50f,
            enableFrame = useFrame,
            frameColor = primaryNeon,
            frameStyle = random.nextInt(3),
            customTextColor = "#FFFFFF",
            customTextGlowColor = tertiaryNeon,
            batteryColor = secondaryNeon
        )
    }

    private fun hsvToHex(h: Float, s: Float): String {
        val v = 1.0f
        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).toInt().coerceIn(0, 255)
        return String.format(Locale.US, "#%02X%02X%02X", r, g, b)
    }

    fun serializePresetsToJson(presets: List<ClockPreset>): String {
        val array = JSONArray()
        for (p in presets) {
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            obj.put("isBuiltIn", p.isBuiltIn)
            obj.put("timeTextColor", p.timeTextColor)
            obj.put("timeGlowColor", p.timeGlowColor)
            obj.put("timeGlowInherit", p.timeGlowInherit)
            obj.put("timeInnerGlow", p.timeInnerGlow)
            obj.put("timeEnableGradient", p.timeEnableGradient)
            obj.put("timeGradientColorEnd", p.timeGradientColorEnd)
            obj.put("timeGradientDirection", p.timeGradientDirection)
            obj.put("timeGlowGradient", p.timeGlowGradient)
            obj.put("timeLetterSpacing", p.timeLetterSpacing.toDouble())
            obj.put("dateTextColor", p.dateTextColor)
            obj.put("dateGlowColor", p.dateGlowColor)
            obj.put("dateGlowInherit", p.dateGlowInherit)
            obj.put("dateInnerGlow", p.dateInnerGlow)
            obj.put("dateEnableGradient", p.dateEnableGradient)
            obj.put("dateGradientColorEnd", p.dateGradientColorEnd)
            obj.put("dateGradientDirection", p.dateGradientDirection)
            obj.put("dateGlowGradient", p.dateGlowGradient)
            obj.put("dateLetterSpacing", p.dateLetterSpacing.toDouble())
            obj.put("enableGlassTube", p.enableGlassTube)
            obj.put("glassTubeAlpha", p.glassTubeAlpha)
            obj.put("glassTubeSize", p.glassTubeSize.toDouble())
            obj.put("enableFlicker", p.enableFlicker)
            obj.put("flickerMode", p.flickerMode)
            obj.put("flickerIntensity", p.flickerIntensity)
            obj.put("flickerSpeed", p.flickerSpeed)
            obj.put("enableDropShadow", p.enableDropShadow)
            obj.put("dropShadowAlpha", p.dropShadowAlpha)
            obj.put("dropShadowOffset", p.dropShadowOffset.toDouble())
            obj.put("enableFrame", p.enableFrame)
            obj.put("frameStyle", p.frameStyle)
            obj.put("frameColor", p.frameColor)
            obj.put("frameBackplateAlpha", p.frameBackplateAlpha)
            obj.put("framePadding", p.framePadding.toDouble())
            obj.put("enableAmbientGlow", p.enableAmbientGlow)
            obj.put("ambientGlowAlpha", p.ambientGlowAlpha)
            obj.put("ambientGlowRadius", p.ambientGlowRadius)
            obj.put("timeFontStyle", p.timeFontStyle)
            obj.put("dateFontStyle", p.dateFontStyle)
            obj.put("colonStyle", p.colonStyle)
            array.put(obj)
        }
        return array.toString()
    }

    fun parsePresetsJson(jsonStr: String, skipBuiltIn: Boolean = false): List<ClockPreset> {
        val array = JSONArray(jsonStr)
        val result = mutableListOf<ClockPreset>()
        val now = System.currentTimeMillis()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val isBuiltIn = obj.optBoolean("isBuiltIn", false)
            if (skipBuiltIn && isBuiltIn) continue
            val fallbackGradient = obj.optBoolean("enableGradient", false)
            val fallbackGradientEnd = obj.optString("gradientColorEnd", "#00F0FF")
            result.add(
                ClockPreset(
                    id = if (skipBuiltIn) obj.optString("id", "user_${now}_$i") else "user_${now}_$i",
                    name = obj.optString("name", "Preset"),
                    isBuiltIn = false,
                    timeTextColor = obj.optString("timeTextColor", "#FFFFFF"),
                    timeGlowColor = obj.optString("timeGlowColor", "#FF003C"),
                    timeGlowInherit = obj.optBoolean("timeGlowInherit", false),
                    timeInnerGlow = obj.optBoolean("timeInnerGlow", false),
                    timeEnableGradient = obj.optBoolean("timeEnableGradient", fallbackGradient),
                    timeGradientColorEnd = obj.optString("timeGradientColorEnd", fallbackGradientEnd),
                    timeGradientDirection = obj.optInt("timeGradientDirection", 0).coerceIn(0, 2),
                    timeGlowGradient = obj.optBoolean("timeGlowGradient", false),
                    timeLetterSpacing = obj.optDouble("timeLetterSpacing", 0.0).toFloat(),
                    dateTextColor = obj.optString("dateTextColor", "#FFFFFF"),
                    dateGlowColor = obj.optString("dateGlowColor", "#2695FF"),
                    dateGlowInherit = obj.optBoolean("dateGlowInherit", false),
                    dateInnerGlow = obj.optBoolean("dateInnerGlow", false),
                    dateEnableGradient = obj.optBoolean("dateEnableGradient", fallbackGradient),
                    dateGradientColorEnd = obj.optString("dateGradientColorEnd", fallbackGradientEnd),
                    dateGradientDirection = obj.optInt("dateGradientDirection", 0).coerceIn(0, 2),
                    dateGlowGradient = obj.optBoolean("dateGlowGradient", false),
                    dateLetterSpacing = obj.optDouble("dateLetterSpacing", 0.0).toFloat(),
                    enableGlassTube = obj.optBoolean("enableGlassTube", false),
                    glassTubeAlpha = obj.optInt("glassTubeAlpha", 30),
                    glassTubeSize = obj.optDouble("glassTubeSize", 3.5).toFloat(),
                    enableFlicker = obj.optBoolean("enableFlicker", false),
                    flickerMode = obj.optInt("flickerMode", 0).coerceIn(0, 2),
                    flickerIntensity = obj.optInt("flickerIntensity", 20),
                    flickerSpeed = obj.optInt("flickerSpeed", 5),
                    enableDropShadow = obj.optBoolean("enableDropShadow", false),
                    dropShadowAlpha = obj.optInt("dropShadowAlpha", 65),
                    dropShadowOffset = obj.optDouble("dropShadowOffset", 4.0).toFloat(),
                    enableFrame = obj.optBoolean("enableFrame", false),
                    frameStyle = obj.optInt("frameStyle", 0).coerceIn(0, 3),
                    frameColor = obj.optString("frameColor", "#00F0FF"),
                    frameBackplateAlpha = obj.optInt("frameBackplateAlpha", 35),
                    framePadding = obj.optDouble("framePadding", 24.0).toFloat(),
                    enableAmbientGlow = obj.optBoolean("enableAmbientGlow", false),
                    ambientGlowAlpha = obj.optInt("ambientGlowAlpha", 30),
                    ambientGlowRadius = obj.optInt("ambientGlowRadius", 120),
                    timeFontStyle = obj.optInt("timeFontStyle", 0),
                    dateFontStyle = obj.optInt("dateFontStyle", 1),
                    colonStyle = obj.optInt("colonStyle", 0)
                )
            )
        }
        return result
    }
}
