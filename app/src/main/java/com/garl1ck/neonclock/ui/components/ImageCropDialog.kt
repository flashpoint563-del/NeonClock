package com.garl1ck.neonclock.ui.components

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.garl1ck.neonclock.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun ImageCropDialog(
    sourceBitmap: Bitmap,
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize(1080, 2400)) }
    val sourceImageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }
    val scope = rememberCoroutineScope()
    var isProcessing by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            window?.let { w ->
                w.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
                )
                w.setFlags(
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                )
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                w.navigationBarColor = android.graphics.Color.TRANSPARENT
                w.isStatusBarContrastEnforced = false
                w.isNavigationBarContrastEnforced = false
                w.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                WindowCompat.setDecorFitsSystemWindows(w, false)
            }
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(0.4f, 6f)
                            offset += pan
                        }
                    }
            ) {
                canvasSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                val srcWidth = sourceBitmap.width.toFloat()
                val srcHeight = sourceBitmap.height.toFloat()
                val baseScale = maxOf(size.width / srcWidth, size.height / srcHeight)
                val finalScale = baseScale * scale
                val scaledWidth = srcWidth * finalScale
                val scaledHeight = srcHeight * finalScale
                val left = (size.width - scaledWidth) / 2f + offset.x
                val top = (size.height - scaledHeight) / 2f + offset.y

                drawImage(
                    image = sourceImageBitmap,
                    dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                    dstSize = IntSize(scaledWidth.roundToInt(), scaledHeight.roundToInt())
                )
            }

            Text(
                text = stringResource(R.string.crop_hint),
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 16.dp)
                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp, start = 20.dp, end = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isProcessing,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text(stringResource(R.string.cancel))
                }

                Button(
                    enabled = !isProcessing,
                    onClick = {
                        isProcessing = true
                        val w = canvasSize.width.coerceAtLeast(720)
                        val h = canvasSize.height.coerceAtLeast(1280)
                        val currentScale = scale
                        val currentOffset = offset
                        scope.launch {
                            val resultBitmap = withContext(Dispatchers.Default) {
                                val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                val canvas = android.graphics.Canvas(out)
                                val srcWidth = sourceBitmap.width.toFloat()
                                val srcHeight = sourceBitmap.height.toFloat()
                                val baseScale = maxOf(w.toFloat() / srcWidth, h.toFloat() / srcHeight)
                                val finalScale = baseScale * currentScale
                                val matrix = Matrix().apply {
                                    postTranslate(-srcWidth / 2f, -srcHeight / 2f)
                                    postScale(finalScale, finalScale)
                                    postTranslate(w / 2f + currentOffset.x, h / 2f + currentOffset.y)
                                }
                                val paint = Paint(Paint.FILTER_BITMAP_FLAG)
                                canvas.drawBitmap(sourceBitmap, matrix, paint)
                                out
                            }
                            onConfirm(resultBitmap)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.save_bg))
                }
            }
        }
    }
}
