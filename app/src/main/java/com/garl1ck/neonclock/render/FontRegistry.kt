package com.garl1ck.neonclock.render

import android.content.Context
import android.graphics.Typeface
import java.util.concurrent.ConcurrentHashMap

object FontRegistry {

    val fontNames: List<String> = listOf(
        "NeonTubes",
        "AA-Neon",
        "FFP Neon",
        "Iron Russian",
        "Neon DL",
        "Neon OL",
        "LCD Nova",
        "AmazDoom",
        "Vectroid",
        "Monospace"
    )

    private val assetPaths = arrayOf(
        "fonts/neontubes-webfont.ttf",
        "fonts/AA-Neon.ttf",
        "fonts/ffp-neon.ttf",
        "fonts/ironrussian.ttf",
        "fonts/neondl.ttf",
        "fonts/neonol.ttf",
        "fonts/lcdnova.ttf",
        "fonts/amazdoom.ttf",
        "fonts/kbvectroid.ttf"
    )

    private val cache = ConcurrentHashMap<Int, Typeface>()

    fun getTypeface(context: Context, styleIndex: Int): Typeface {
        cache[styleIndex]?.let { return it }

        val loaded = try {
            when {
                styleIndex in assetPaths.indices ->
                    Typeface.createFromAsset(context.assets, assetPaths[styleIndex])
                styleIndex == 9 -> Typeface.MONOSPACE
                else -> Typeface.createFromAsset(context.assets, assetPaths[0])
            }
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }

        cache.putIfAbsent(styleIndex, loaded)
        return cache[styleIndex] ?: loaded
    }

    fun getColonFallbackTypeface(context: Context): Typeface? {
        return try {
            getTypeface(context, 2)
        } catch (_: Exception) {
            null
        }
    }
}
