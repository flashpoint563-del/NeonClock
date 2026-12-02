package com.garl1ck.neonclock.data

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.util.Log
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object BackgroundRepository {

    private const val TAG = "BackgroundRepository"
    private const val DEFAULT_ASSET_BG = "images/1.jpg"

    fun hasCustomBackground(context: Context): Boolean {
        return File(context.filesDir, ClockConfigRepository.CUSTOM_BG_FILENAME).exists()
    }

    fun decodeUriForDisplay(context: Context, uri: Uri, maxDimension: Int = 2560): Bitmap? {
        return try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val largest = maxOf(w, h)
                if (largest > maxDimension && largest > 0) {
                    val scale = maxDimension.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode URI bitmap", e)
            null
        }
    }

    fun loadCurrentBackground(
        context: Context,
        targetWidth: Int = 0,
        targetHeight: Int = 0
    ): Bitmap? {
        return try {
            val customFile = File(context.filesDir, ClockConfigRepository.CUSTOM_BG_FILENAME)
            val source = if (customFile.exists()) {
                ImageDecoder.createSource(customFile)
            } else {
                ImageDecoder.createSource(context.assets, DEFAULT_ASSET_BG)
            }

            var croppedInDecoder = false
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val srcW = info.size.width
                val srcH = info.size.height
                if (targetWidth > 0 && targetHeight > 0 && srcW > 0 && srcH > 0) {
                    val scale = maxOf(
                        targetWidth.toFloat() / srcW.toFloat(),
                        targetHeight.toFloat() / srcH.toFloat()
                    )
                    if (scale < 1f) {
                        val scaledW = (srcW * scale).roundToInt().coerceAtLeast(targetWidth)
                        val scaledH = (srcH * scale).roundToInt().coerceAtLeast(targetHeight)
                        val left = ((scaledW - targetWidth) / 2).coerceAtLeast(0)
                        val top = ((scaledH - targetHeight) / 2).coerceAtLeast(0)
                        decoder.setTargetSize(scaledW, scaledH)
                        decoder.crop = Rect(left, top, left + targetWidth, top + targetHeight)
                        croppedInDecoder = true
                    }
                }
            }

            if (targetWidth > 0 && targetHeight > 0 && !croppedInDecoder &&
                (decoded.width != targetWidth || decoded.height != targetHeight)
            ) {
                val cropped = createCenterCropBitmap(decoded, targetWidth, targetHeight)
                if (cropped !== decoded && !decoded.isRecycled) {
                    decoded.recycle()
                }
                cropped
            } else {
                decoded
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load background bitmap", e)
            null
        }
    }

    fun createCenterCropBitmap(source: Bitmap, dstWidth: Int, dstHeight: Int): Bitmap {
        val srcW = source.width
        val srcH = source.height
        if (srcW == dstWidth && srcH == dstHeight) return source
        if (srcW <= 0 || srcH <= 0 || dstWidth <= 0 || dstHeight <= 0) return source

        val srcRatio = srcW.toFloat() / srcH.toFloat()
        val dstRatio = dstWidth.toFloat() / dstHeight.toFloat()

        val cropW: Int
        val cropH: Int
        val left: Int
        val top: Int
        if (srcRatio > dstRatio) {
            cropH = srcH
            cropW = (srcH * dstRatio).roundToInt().coerceIn(1, srcW)
            left = (srcW - cropW) / 2
            top = 0
        } else {
            cropW = srcW
            cropH = (srcW / dstRatio).roundToInt().coerceIn(1, srcH)
            left = 0
            top = (srcH - cropH) / 2
        }

        val out = createBitmap(dstWidth, dstHeight)
        val canvas = Canvas(out)
        val srcRect = Rect(left, top, left + cropW, top + cropH)
        val dstRect = Rect(0, 0, dstWidth, dstHeight)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return out
    }

    fun saveCustomBackground(context: Context, prefs: SharedPreferences, bitmap: Bitmap) {
        val file = File(context.filesDir, ClockConfigRepository.CUSTOM_BG_FILENAME)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        prefs.edit { putLong(ClockConfigRepository.KEY_BG_UPDATED_AT, System.currentTimeMillis()) }
    }

    fun resetCustomBackground(context: Context, prefs: SharedPreferences) {
        val file = File(context.filesDir, ClockConfigRepository.CUSTOM_BG_FILENAME)
        if (file.exists()) {
            file.delete()
        }
        prefs.edit { putLong(ClockConfigRepository.KEY_BG_UPDATED_AT, System.currentTimeMillis()) }
    }
}
